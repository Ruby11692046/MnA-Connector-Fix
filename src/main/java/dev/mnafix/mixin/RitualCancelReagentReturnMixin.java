package dev.mnafix.mixin;

import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ritual integrity-failure cancel must not swallow manualReturn reagents.
 * v3, addressing the v2 hold points.
 *
 * <p>Scope is manualReturn only: consumed reagents not returning on a
 * failed ritual matches the other original cancel/failure paths (failure
 * penalty), and non-consumed copies keep their original on the rune.
 * manualReturn stacks (consume=false, effect-side return expected) are
 * the inconsistent case: collection clears their rune slot and
 * {@code cancelRitual(true)} discards the entity without returning them.
 *
 * <p>Snapshot timing: classification and the on-rune subtraction are
 * fixed at {@code checkForExplosion} HEAD, before cancel/explosion can
 * break runes or drop rune contents, so the position-to-reagent mapping
 * and rune remainder cannot change under us. The snapshot is only
 * dropped at RETURN when the cancel actually succeeded (return false
 * and entity removed, i.e. after the explosion, so no invulnerability
 * is needed). If integrity holds or no cancel happened, the snapshot is
 * discarded and {@code collectedReagents} is untouched. A non-null
 * snapshot also guards re-entry/repeat calls against double drops;
 * entries are removed from {@code collectedReagents} only after their
 * drop actually spawned.
 *
 * <p>Classification root: {@code getRitualData((byte) 0)} returns every
 * BLOCK_LOCATIONS entry; byte 1 filters index&lt;0 and byte 2 filters
 * displayIndex&lt;0, byte 0 applies neither filter (verified in the
 * MnA 3.1.11 bytecode). A collected position with no matching location
 * or no reagent is not returned (no guessed returns); that can only
 * happen for entries the ritual itself did not define.
 *
 * <p>On-rune subtraction reads slot 0 only: ChalkRuneTile has
 * MAX_ITEMS=1, INVENTORY_SLOT_INDEX=0, and a 1-slot inventory.
 *
 * <p>spawnAtLocation returns null only for an empty stack in vanilla
 * (filtered out here); if it ever returns null anyway, an explicit
 * ItemEntity spawn is tried, and if that also fails the entry is kept
 * in {@code collectedReagents} rather than cleared.
 *
 * <p>MnA types are reached reflectively so this mixin needs no
 * compile-time dependency on the legacy mod classes.
 */
@Mixin(targets = "com.mna.entities.rituals.Ritual")
public abstract class RitualCancelReagentReturnMixin extends Entity {
    @Shadow
    private NonNullList<Pair<BlockPos, ItemStack>> collectedReagents;

    /** Classified, subtraction-applied return copies; null = no snapshot. */
    @Unique
    private List<Pair<BlockPos, ItemStack>> mnafix$returnSnapshot;

    protected RitualCancelReagentReturnMixin(net.minecraft.world.entity.EntityType<?> type, Level level) {
        super(type, level);
    }

    @Inject(method = "checkForExplosion(Z)Z", at = @At("HEAD"))
    private void mnafix$snapshotReturns(boolean force, CallbackInfoReturnable<Boolean> cir) {
        if (mnafix$returnSnapshot != null || level().isClientSide
                || collectedReagents == null || collectedReagents.isEmpty()) {
            return;
        }
        List<Pair<BlockPos, ItemStack>> snapshot = new ArrayList<>();
        for (Pair<BlockPos, ItemStack> entry : collectedReagents) {
            ItemStack stack = entry.getSecond();
            if (stack == null || stack.isEmpty() || !mnafix$isManualReturn(entry.getFirst())) {
                continue;
            }
            int toReturn = stack.getCount() - mnafix$countOnRune(entry.getFirst(), stack);
            if (toReturn <= 0) {
                continue;
            }
            ItemStack copy = stack.copy();
            copy.setCount(toReturn);
            snapshot.add(Pair.of(entry.getFirst(), copy));
        }
        mnafix$returnSnapshot = snapshot;
    }

    @Inject(method = "checkForExplosion(Z)Z", at = @At("RETURN"))
    private void mnafix$dropSnapshot(boolean force, CallbackInfoReturnable<Boolean> cir) {
        List<Pair<BlockPos, ItemStack>> snapshot = mnafix$returnSnapshot;
        // Always clear the snapshot first: repeat/re-entrant calls and
        // later integrity checks must not re-drop or reuse stale data.
        mnafix$returnSnapshot = null;
        // Return true = integrity intact. Return false with the entity
        // not removed = PROCESSING/COMPLETING/not-alive early-out, no
        // cancel. Only false + removed means cancelRitual(true) ran and
        // discarded this entity (and the explosion is already over).
        if (snapshot == null || snapshot.isEmpty() || cir.getReturnValue()
                || level().isClientSide || !isRemoved()) {
            return;
        }
        for (Pair<BlockPos, ItemStack> entry : snapshot) {
            ItemStack dropStack = entry.getSecond();
            ItemEntity drop = spawnAtLocation(dropStack.copy(), 1.0f);
            if (drop == null) {
                // Alternative spawn path; keep the collected entry if
                // even this fails instead of clearing material.
                drop = new ItemEntity(level(), getX(), getY() + 1.0, getZ(), dropStack.copy());
                if (!level().addFreshEntity(drop)) {
                    continue;
                }
            }
            drop.setPickUpDelay(10);
            mnafix$removeCollected(entry.getFirst(), dropStack);
        }
    }

    /** Remove one collected entry at this position after a real drop. */
    @Unique
    private void mnafix$removeCollected(BlockPos pos, ItemStack dropped) {
        if (collectedReagents == null) {
            return;
        }
        for (int i = 0; i < collectedReagents.size(); i++) {
            Pair<BlockPos, ItemStack> entry = collectedReagents.get(i);
            if (pos != null && pos.equals(entry.getFirst()) && entry.getSecond() != null
                    && ItemStack.isSameItemSameComponents(entry.getSecond(), dropped)) {
                collectedReagents.remove(i);
                return;
            }
        }
    }

    /**
     * manualReturn reagent at this position, per the ritual's own
     * block-location definitions (getRitualData(0) = all locations).
     * getReagentForPosition cannot be used: it only answers in
     * GUIDING_REAGENT_PLACEMENT state.
     */
    @Unique
    private boolean mnafix$isManualReturn(BlockPos pos) {
        if (pos == null) {
            return false;
        }
        try {
            Object locations = getClass().getMethod("getRitualData", byte.class)
                    .invoke(this, (byte) 0);
            for (Object loc : (Iterable<?>) locations) {
                Object locPos = loc.getClass().getMethod("getBlockPos").invoke(loc);
                if (!pos.equals(locPos)) {
                    continue;
                }
                Object reagent = loc.getClass().getMethod("getReagent").invoke(loc);
                return reagent != null && (Boolean) reagent.getClass()
                        .getMethod("isManualReturn").invoke(reagent);
            }
            return false;
        } catch (ReflectiveOperationException | ClassCastException e) {
            return false;
        }
    }

    @Unique
    private int mnafix$countOnRune(BlockPos pos, ItemStack collected) {
        if (pos == null) {
            return 0;
        }
        BlockEntity be = level().getBlockEntity(pos);
        if (be instanceof Container container && container.getContainerSize() > 0) {
            ItemStack s = container.getItem(0);
            if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, collected)) {
                return s.getCount();
            }
        }
        return 0;
    }
}

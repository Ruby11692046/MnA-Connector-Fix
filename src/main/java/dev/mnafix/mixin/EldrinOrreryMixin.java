package dev.mnafix.mixin;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iteration 17: Magichem {@code eldrin_orrery} placed without a player
 * (setblock, structure, or any path that never calls
 * {@code setPlacedBy}) crashed the server on the first chunk broadcast
 * and again on save: {@code getUpdateTag}/{@code saveAdditional}
 * unconditionally call {@code placedBy.toString()} while
 * {@code placedBy} is still null (bytecode-verified on magichem
 * 0.5.2; the same NPE exists upstream in 1.20.1 for non-player
 * placement). Player placement is unaffected because
 * {@code EldrinOrreryBlock.setPlacedBy} sets the owner first.
 *
 * <p>The orphan state itself is meaningful and must be preserved, not
 * papered over with a fake owner: {@code canInjectPower()} already
 * returns false when {@code placedBy == null}, i.e. an ownerless
 * orrery is inert by design. So this mixin only makes serialization
 * round-trip that state: during save/update-tag the null owner is
 * written as the nil UUID and immediately restored to null in memory;
 * on load, a missing/empty/nil {@code uuid} is normalized back to
 * null (the original {@code UUID.fromString(tag.getString("uuid"))}
 * also throws on a missing key). A real owner UUID is never touched.
 *
 * <p>Target descriptors are the legacy 1.20.1 ones on purpose: the
 * LC-translated class keeps {@code saveAdditional(CompoundTag)} /
 * {@code load(CompoundTag)} / {@code getUpdateTag()} and LC generates
 * the 1.21.1 bridges around them. The first attempt at this fix
 * (Iteration 16) used the 1.21.1 handler signature
 * {@code (CompoundTag, HolderLookup.Provider, CallbackInfo)} and
 * failed mixin apply with InvalidInjectionException ("Expected
 * (CompoundTag, CallbackInfo)"), which is how the legacy descriptor
 * was identified. {@code @Pseudo} + string target keeps mnafix
 * loadable when Magichem is absent (no compile-time dependency).
 */
@Pseudo
@Mixin(targets = "com.aranaira.magichem.block.entity.EldrinOrreryBlockEntity", remap = false)
public abstract class EldrinOrreryMixin {

    private static final UUID MNAFIX$NIL_UUID = new UUID(0L, 0L);

    @Shadow(remap = false)
    private UUID placedBy;

    @Inject(method = "saveAdditional(Lnet/minecraft/nbt/CompoundTag;)V",
            at = @At("HEAD"), remap = false)
    private void mnafix$saveOrphanHead(CompoundTag tag, CallbackInfo ci) {
        if (placedBy == null) {
            placedBy = MNAFIX$NIL_UUID;
        }
    }

    @Inject(method = "saveAdditional(Lnet/minecraft/nbt/CompoundTag;)V",
            at = @At("TAIL"), remap = false)
    private void mnafix$saveOrphanTail(CompoundTag tag, CallbackInfo ci) {
        if (MNAFIX$NIL_UUID.equals(placedBy)) {
            placedBy = null;
        }
    }

    @Inject(method = "getUpdateTag()Lnet/minecraft/nbt/CompoundTag;",
            at = @At("HEAD"), remap = false)
    private void mnafix$updateTagOrphanHead(CallbackInfoReturnable<CompoundTag> cir) {
        if (placedBy == null) {
            placedBy = MNAFIX$NIL_UUID;
        }
    }

    @Inject(method = "getUpdateTag()Lnet/minecraft/nbt/CompoundTag;",
            at = @At("TAIL"), remap = false)
    private void mnafix$updateTagOrphanTail(CallbackInfoReturnable<CompoundTag> cir) {
        if (MNAFIX$NIL_UUID.equals(placedBy)) {
            placedBy = null;
        }
    }

    @Inject(method = "load(Lnet/minecraft/nbt/CompoundTag;)V",
            at = @At("HEAD"), remap = false)
    private void mnafix$loadOrphanHead(CompoundTag tag, CallbackInfo ci) {
        // Original: UUID.fromString(tag.getString("uuid")) -- throws on
        // a missing/empty key. Feed it the nil sentinel instead; the
        // TAIL handler below turns that back into the null owner.
        if (tag.getString("uuid").isEmpty()) {
            tag.putString("uuid", MNAFIX$NIL_UUID.toString());
        }
    }

    @Inject(method = "load(Lnet/minecraft/nbt/CompoundTag;)V",
            at = @At("TAIL"), remap = false)
    private void mnafix$loadOrphanTail(CompoundTag tag, CallbackInfo ci) {
        if (MNAFIX$NIL_UUID.equals(placedBy)) {
            placedBy = null;
        }
    }

    /**
     * Tick path (found by the Iteration 17 probe once serialization
     * stopped crashing first): the server tick's doWorldDataWrite
     * branch resolves the owner with
     * {@code level.getPlayerByUUID(placedBy)} unguarded. The 1.20.1
     * lookup tolerated a null owner (orphan stayed inert); the
     * 1.21.1 {@code EntityGetter.getPlayerByUUID} dereferences the
     * argument ({@code uniqueId.equals}) and NPEs, crashing the
     * server on the first tick. Returning null for a null owner
     * restores the 1.20.1 outcome exactly: playerRef stays null,
     * the limiter registration is skipped by the original null
     * branch, and canInjectPower() keeps the orphan inert.
     */
    @Redirect(method = "tick(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/world/level/block/entity/BlockEntity;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;getPlayerByUUID(Ljava/util/UUID;)"
                            + "Lnet/minecraft/world/entity/player/Player;"),
            remap = false, require = 0)
    private static Player mnafix$playerByUuidOrNull(Level level, UUID uuid) {
        return uuid == null ? null : level.getPlayerByUUID(uuid);
    }
}

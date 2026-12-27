package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.MateriaJarQuadBlockEntity;
import com.aranaira.magichem.item.MateriaJarItem;
import com.aranaira.magichem.item.MateriaVesselItem;
import dev.mnafix.RightClickFixes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.ItemStackNbt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * B1 + B3 (item side) for MateriaJarItem / MateriaVesselItem
 * (guest1, card 0my5drq6i1g040a060q65445i1b3o).
 *
 * <p>B1 -- original (magichem 0.5.2 source, both files' {@code useOn},
 * quad empty-slot branch, {@code spawnNew} i.e. hand count &gt; 1):
 * the code spawns a new jar/vessel holding {@code remaining} but
 * never calls {@code itemInHand.shrink(1)}, and it also writes
 * {@code remaining} into the hand stack's own tag. The spawned
 * entity and the hand stack then both carry {@code remaining}, so
 * materia is duplicated (and, for a stack, the tag write also eats
 * {@code (count - 1) * inserted} from the other items in the stack).
 * Every other branch shrinks the hand stack when spawning, or
 * rewrites the single item's tag when not spawning.
 *
 * <p>Fix: redirect the {@code CompoundTag.putInt} calls in
 * {@code useOn}. The single call that writes {@code "amount"} into
 * the hand stack's live tag while the hand still holds more than one
 * item is the buggy one (see {@link RightClickFixes} -- the fresh
 * tags built for the spawned entity fail the identity check, and the
 * legitimate single-item writes fail the count check). For that call
 * the write is skipped and the used item is shrunk instead, which
 * restores the invariant of the other branches: hand keeps
 * {@code count - 1} items at the original amount, the spawned entity
 * carries {@code remaining}, the quad receives {@code inserted}.
 * Adding only the shrink would still lose {@code (count - 1) *
 * inserted} through the tag write, so the skip is part of the same
 * fix, not a separate change.
 *
 * <p>B3 (item side) -- original: {@code useOn} calls
 * {@code quad.getSlotFromWorldCoord(click)} and then
 * {@code quad.getMateriaTypeInSlot(slot)} etc. When the click is
 * outside every cell (or above the lids) the slot is -1. The
 * block-entity guard (see {@code MateriaStorageSlotGuardMixin})
 * stops the crash, but with the guard alone the empty-slot branch
 * would still run for slot -1: {@code setContents(-1, ...)} is a
 * no-op, so the {@code inserted} part of the used item would
 * silently vanish (and for a single jar the tag is removed outright,
 * emptying it). So a -1 slot is a no-op here: server side, filled
 * item, not crouching, return SUCCESS like the client side already
 * does for storage blocks, and never reach the transfer branch.
 * The debug orb needs no such hook: with the block-entity guard it
 * reads a null type for -1 and returns {@code super.useOn}.
 *
 * <p>Method names are the Mojang names ({@code useOn}), remap =
 * false, following the 45rrm2 / Tier precedents. SRG names are NOT
 * used: the 2026-12-26 LegacyConnector incident showed SRG names in
 * {@code @Inject}/{@code @Accessor} targets fail at runtime with
 * InvalidInjectionException and quarantine the jar. Register in the
 * common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Pseudo
@Mixin(value = {MateriaJarItem.class, MateriaVesselItem.class}, remap = false)
public abstract class MateriaJarVesselQuadMixin {

    private static final String USE_ON =
            "useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;";

    @Inject(method = USE_ON, at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$noOpOnInvalidQuadSlot(UseOnContext pContext,
            CallbackInfoReturnable<InteractionResult> cir) {
        if (pContext.getLevel().isClientSide()) {
            return;
        }
        Player player = pContext.getPlayer();
        if (player == null || player.isCrouching()) {
            return;
        }
        BlockEntity be = pContext.getLevel().getBlockEntity(pContext.getClickedPos());
        if (!(be instanceof MateriaJarQuadBlockEntity quad)) {
            return;
        }
        ItemStack hand = pContext.getItemInHand();
        if (!ItemStackNbt.hasTag(hand) || !ItemStackNbt.getTag(hand).contains("type")) {
            return;
        }
        if (quad.getSlotFromWorldCoord(pContext.getClickLocation()) < 0) {
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }

    @Redirect(method = USE_ON,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/nbt/CompoundTag;putInt(Ljava/lang/String;I)V"),
            remap = false)
    private void mnafix$fixQuadEmptySlotSpawn(CompoundTag tag, String key, int value,
            UseOnContext pContext) {
        ItemStack hand = pContext.getItemInHand();
        // LC 0.5.8: the translated useOn writes into a LiveItemTag
        // wrapping the hand stack; a fresh getTag(hand) is a different
        // wrapper object, so identity is checked via the wrapper's
        // stack field (reflection; LiveItemTag is package-private).
        if ("amount".equals(key) && hand.getCount() > 1 && mnafix$isLiveTagOf(tag, hand)) {
            hand.shrink(1);
            return;
        }
        tag.putInt(key, value);
    }

    private static boolean mnafix$isLiveTagOf(CompoundTag tag, ItemStack stack) {
        if (tag == ItemStackNbt.getTag(stack)) {
            return true;
        }
        try {
            java.lang.reflect.Field f = tag.getClass().getDeclaredField("stack");
            f.setAccessible(true);
            return f.get(tag) == stack;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }
}

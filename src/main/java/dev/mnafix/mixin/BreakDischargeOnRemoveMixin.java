package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.ColoringCauldronBlockEntity;
import com.aranaira.magichem.block.entity.MateriaManifestBlockEntity;
import dev.mnafix.BreakDischargeGate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Break discharge for ColoringCauldron and MateriaManifest (guest1,
 * card 0my45rrm26c205i6w4p6d5n5n2c4v, suspects 2 and 3).
 *
 * <p>Original (source re-verified by guest1 2026-12-26):
 * {@code ColoringCauldronBlock} has no {@code onRemove} /
 * {@code dropContents} / {@code packData} at all, while
 * {@code ColoringCauldronBlockEntity:58} holds the dyeing target in
 * {@code private ItemStack containedItem}; {@code MateriaManifestBlock}
 * likewise has no {@code onRemove}, while
 * {@code MateriaManifestBlockEntity:48} holds the rune marking pair
 * in a 1-slot {@code private ItemStackHandler itemHandler} (and has
 * no {@code getCapability} override, so no hopper rescue either).
 * Breaking either device loses the item. The pre-fix behaviour is
 * E1 evidence only; real-client reproduction was not confirmed
 * (see README Unverified).
 *
 * <p>Fix: at HEAD of {@code BlockBehaviour.onRemove} (the 1.21.1
 * home of the 1.20.1 {@code Block.m_6810_}; its body removes the
 * block entity, so HEAD still sees it), server side only and only
 * when the block really changed -- the same two conditions the
 * Nexus / PrimeAggregator {@code onRemove} bodies use -- drop the
 * contents with {@code Containers.dropItemStack} and clear the
 * slot, then let the original body run.
 * <ul>
 *   <li>Cauldron: the {@code containedItem} (via
 *       {@code ColoringCauldronBlockEntityAccessor}); the dye
 *       progress ({@code bitpackedColors} / {@code progress} /
 *       {@code recipe}) cannot be itemised, so only the target item
 *       is discharged -- progress handling is deferred to eldest
 *       judgement after E2.</li>
 *   <li>Manifest: slot 0 of the 1-slot handler (via
 *       {@code MateriaManifestBlockEntityAccessor}), cleared after
 *       the drop.</li>
 * </ul>
 *
 * <p>Why the mixin targets vanilla {@code BlockBehaviour} instead
 * of the two block classes: neither block declares
 * {@code onRemove}, so a subclass-targeted injection would resolve
 * to the inherited method. Targeting the declaring class directly
 * with the Mojang name, remap = false, follows the Tier precedent
 * (RecipeManagerTierCacheMixin, vanilla target, common side) and
 * the {@code instanceof} guard confines the behaviour to the two
 * blocks. Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(value = BlockBehaviour.class, remap = false)
public class BreakDischargeOnRemoveMixin {

    @Inject(
            method = "onRemove(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Z)V",
            at = @At("HEAD"), remap = false)
    private void mnafix$dropBreakContents(
            BlockState pState, Level pLevel, BlockPos pPos, BlockState pNewState, boolean pIsMoving,
            CallbackInfo ci) {
        if (!BreakDischargeGate.shouldDischargeOnRemove(pLevel.isClientSide(),
                pState.getBlock() != pNewState.getBlock())) {
            return;
        }
        BlockEntity be = pLevel.getBlockEntity(pPos);
        if (be instanceof ColoringCauldronBlockEntity ccbe) {
            ItemStack contained = ((ColoringCauldronBlockEntityAccessor) ccbe).mnafix$getContainedItem();
            if (!contained.isEmpty()) {
                Containers.dropItemStack(pLevel, pPos.getX(), pPos.getY(), pPos.getZ(), contained.copy());
                ((ColoringCauldronBlockEntityAccessor) ccbe).mnafix$setContainedItem(ItemStack.EMPTY);
            }
        } else if (be instanceof MateriaManifestBlockEntity mmbe) {
            ItemStackHandler handler = ((MateriaManifestBlockEntityAccessor) mmbe).mnafix$getItemHandler();
            ItemStack slot0 = handler.getStackInSlot(0);
            if (!slot0.isEmpty()) {
                Containers.dropItemStack(pLevel, pPos.getX(), pPos.getY(), pPos.getZ(), slot0.copy());
                handler.setStackInSlot(0, ItemStack.EMPTY);
            }
        }
    }
}

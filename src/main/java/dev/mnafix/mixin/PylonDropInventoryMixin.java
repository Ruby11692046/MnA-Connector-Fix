package dev.mnafix.mixin;

import com.mna.api.blocks.tile.pylon.PylonTileBase;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Pylon break-drop fix (card 0my4srrdn1a0k4m3h1j4o456k2j1l).
 *
 * <p>Original (MnA 3.1.11, javap-verified): every functional pylon
 * block (mana / freeze / light / recharge / interdiction and the
 * potion-effect family) extends {@code com.mna.api.blocks.PylonBlock},
 * whose tile is a {@code PylonTileBase} holding a 2-slot rune
 * inventory ({@code TileEntityWithInventory}). No class in the chain
 * drops that inventory on break: {@code PylonBlock} declares no
 * {@code onRemove}, the inherited
 * {@code WaterloggableBlockWithOffset.onRemove} only removes offset
 * filler blocks, {@code InterdictionPylonBlock.onRemove} only calls
 * {@code RemoveInterdiction} and super, and the loot tables contain
 * only the pylon item itself. E2-measured on bundle20261226: a mana
 * pylon holding emerald + diamond dropped only {@code mna:pylon/mana}
 * and the contents vanished. {@code InertPylonBlock} has no tile
 * entity / inventory and is out of scope.
 *
 * <p>Fix: at HEAD of {@code BlockBehaviour.onRemove} (the 1.21.1
 * home of the 1.20.1 {@code Block.m_6810_}; its body removes the
 * block entity, so HEAD still sees it), server side only and only
 * when the block really changed, if the block entity is a
 * {@code PylonTileBase} drop its container contents with
 * {@code Containers.dropContents} and clear the slots so a repeated
 * call cannot duplicate them, then let the original body run.
 * Targeting the declaring vanilla class with the Mojang name,
 * remap = false, follows the BreakDischargeOnRemoveMixin precedent;
 * the {@code instanceof} guard confines the behaviour to pylons.
 * Register in the common {@code mixins} list (server-side break).
 */
@Mixin(value = BlockBehaviour.class, remap = false)
public class PylonDropInventoryMixin {

    @Inject(
            method = "onRemove(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Z)V",
            at = @At("HEAD"), remap = false)
    private void mnafix$dropPylonContents(
            BlockState pState, Level pLevel, BlockPos pPos, BlockState pNewState, boolean pIsMoving,
            CallbackInfo ci) {
        if (pLevel.isClientSide() || pState.getBlock() == pNewState.getBlock()) {
            return;
        }
        BlockEntity be = pLevel.getBlockEntity(pPos);
        if (!(be instanceof PylonTileBase pylon)) {
            return;
        }
        Containers.dropContents(pLevel, pPos, pylon);
        for (int i = 0; i < pylon.getContainerSize(); i++) {
            pylon.removeItemNoUpdate(i);
        }
    }
}

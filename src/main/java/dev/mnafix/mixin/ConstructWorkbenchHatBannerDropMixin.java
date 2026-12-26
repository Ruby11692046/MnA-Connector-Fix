package dev.mnafix.mixin;

import com.mna.api.entities.construct.IConstructConstruction;
import com.mna.blocks.artifice.ConstructWorkbenchBlock;
import com.mna.blocks.tileentities.ConstructWorkbenchTile;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Drops a leftover hat/banner when the construct workbench is broken.
 *
 * dropInventory only drops the five part slots, so a hat/banner left
 * in the tile (see ConstructWorkbenchHatBannerPopMixin) was deleted
 * with the block. Drop both stacks after the original part drops.
 */
@Mixin(value = ConstructWorkbenchBlock.class, remap = false)
public abstract class ConstructWorkbenchHatBannerDropMixin {

    @Inject(method = "dropInventory(Lnet/minecraft/world/level/Level;"
        + "Lnet/minecraft/core/BlockPos;"
        + "Lnet/minecraft/world/level/block/entity/BlockEntity;)V",
        at = @At("RETURN"), remap = false)
    private void mnafix$dropHatBanner(Level level, BlockPos pos, BlockEntity entity,
                                      CallbackInfo ci) {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockEntity be = entity != null ? entity : level.getBlockEntity(pos);
        if (!(be instanceof ConstructWorkbenchTile tile)) {
            return;
        }
        IConstructConstruction construct = tile.getConstruct();
        if (construct == null) {
            return;
        }
        ItemStack hat = construct.getHat();
        if (hat != null && !hat.isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), hat);
            construct.setHat(ItemStack.EMPTY);
        }
        ItemStack banner = construct.getBanner();
        if (banner != null && !banner.isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), banner);
            construct.setBanner(ItemStack.EMPTY);
        }
    }
}

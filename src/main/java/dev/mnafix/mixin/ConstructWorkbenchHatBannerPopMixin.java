package dev.mnafix.mixin;

import com.mna.api.entities.construct.IConstructConstruction;
import com.mna.blocks.artifice.ConstructWorkbenchBlock;
import com.mna.blocks.tileentities.ConstructWorkbenchTile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Returns a leftover hat/banner from the construct workbench.
 *
 * ConstructConstruction.isEmpty()/popPart() only cover the five part
 * slots, so after popping every part of a returned construct the hat
 * and banner stayed inside the tile with no way to retrieve them,
 * and the next setConstructData overwrote (deleted) them or carried
 * them onto a different construct. Once no parts remain, popPart
 * now returns the hat first and then the banner, mirroring the
 * normal part-pop sync (setChanged + block update, HAS_PART false).
 *
 * Part stack component/NBT preservation is out of scope here.
 */
@Mixin(value = ConstructWorkbenchTile.class, remap = false)
public abstract class ConstructWorkbenchHatBannerPopMixin {

    @Shadow(remap = false)
    IConstructConstruction construct;

    @Shadow(remap = false)
    private boolean crafting;

    @Inject(method = "popPart()Lnet/minecraft/world/item/ItemStack;",
        at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$popHatBanner(CallbackInfoReturnable<ItemStack> cir) {
        if (this.crafting || this.construct == null || !this.construct.isEmpty()) {
            return;
        }
        ItemStack hat = this.construct.getHat();
        ItemStack banner = this.construct.getBanner();
        ItemStack popped;
        if (hat != null && !hat.isEmpty()) {
            popped = hat;
            this.construct.setHat(ItemStack.EMPTY);
        } else if (banner != null && !banner.isEmpty()) {
            popped = banner;
            this.construct.setBanner(ItemStack.EMPTY);
        } else {
            return;
        }
        ConstructWorkbenchTile tile = (ConstructWorkbenchTile) (Object) this;
        Level level = tile.getLevel();
        if (level != null && !level.isClientSide()) {
            tile.setChanged();
            level.sendBlockUpdated(tile.getBlockPos(),
                tile.getBlockState().setValue(ConstructWorkbenchBlock.HAS_PART, false),
                tile.getBlockState().setValue(ConstructWorkbenchBlock.HAS_PART, false), 3);
            level.setBlock(tile.getBlockPos(),
                tile.getBlockState().setValue(ConstructWorkbenchBlock.HAS_PART, false), 3);
        }
        cir.setReturnValue(popped);
    }
}

package dev.mnafix.mixin;

import com.mna.blocks.tileentities.wizard_lab.MagiciansWorkbenchTile;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * hasComponents passes RememberedRecipe.getRecipe(level) straight to
 * StackedContents.canCraft, which NPEs when the remembered recipe id
 * no longer resolves (deleted/renamed recipe). setRecipeItemsToGrid
 * already guards recipe == null; this is the missing counterpart.
 * An unresolvable remembered recipe simply has no components
 * available, so the hover label takes the red (uncraftable) path.
 */
@Mixin(targets = "com.mna.gui.containers.block.ContainerMagiciansWorkbench",
        remap = false)
public abstract class ContainerMagiciansWorkbenchHasComponentsGuardMixin {

    @Shadow(remap = false)
    private MagiciansWorkbenchTile table;

    @Inject(method = "hasComponents(I)Z", at = @At("HEAD"),
            cancellable = true, remap = false)
    private void mnafix$unresolvedRecipeHasNoComponents(
            int index, CallbackInfoReturnable<Boolean> cir) {
        try {
            if (table == null) {
                cir.setReturnValue(false);
                return;
            }
            Level level = table.getLevel();
            if (level == null
                    || table.getRememberedRecipeItems().get(index)
                            .getRecipe(level) == null) {
                cir.setReturnValue(false);
            }
        } catch (IndexOutOfBoundsException e) {
            // Preserve the original behaviour for a bad index.
        }
    }
}

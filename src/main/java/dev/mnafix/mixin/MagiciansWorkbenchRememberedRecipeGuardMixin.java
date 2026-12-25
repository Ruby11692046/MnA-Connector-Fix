package dev.mnafix.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A remembered recipe whose id no longer resolves (datapack reload
 * removed it, or a mod update renamed it) leaves output/ingredients
 * null in the original code: the constructor never stores its output
 * argument and resolveRecipe sets hasResolved=true even when the
 * recipe lookup is empty. GuiMagiciansWorkbench.IndexButton then
 * passes the null output to renderItem and dereferences it on hover.
 *
 * <p>Return EMPTY / an empty ingredient array instead of null so the
 * remembered slot renders as an empty (red, uncraftable) entry.
 * Resolved recipes take the original path unchanged. The remembered
 * entry itself is not deleted; if the recipe id comes back in a
 * later session it resolves again (hasResolved is not persisted).
 */
@Mixin(targets = "com.mna.blocks.tileentities.wizard_lab.MagiciansWorkbenchTile$RememberedRecipe",
        remap = false)
public abstract class MagiciansWorkbenchRememberedRecipeGuardMixin {

    @Inject(method = "getOutput(Lnet/minecraft/world/level/Level;)"
                    + "Lnet/minecraft/world/item/ItemStack;",
            at = @At("RETURN"), cancellable = true, remap = false)
    private void mnafix$outputOrEmpty(Level level,
                                      CallbackInfoReturnable<ItemStack> cir) {
        if (cir.getReturnValue() == null) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }

    @Inject(method = "getComponents(Lnet/minecraft/world/level/Level;)"
                    + "[Lnet/minecraft/world/item/crafting/Ingredient;",
            at = @At("RETURN"), cancellable = true, remap = false)
    private void mnafix$componentsOrEmpty(Level level,
                                          CallbackInfoReturnable<Ingredient[]> cir) {
        if (cir.getReturnValue() == null) {
            cir.setReturnValue(new Ingredient[0]);
        }
    }
}

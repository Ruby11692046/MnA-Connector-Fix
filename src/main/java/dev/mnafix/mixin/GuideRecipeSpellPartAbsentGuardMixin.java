package dev.mnafix.mixin;

import com.mna.api.spells.base.ISpellComponent;
import com.mna.recipes.ItemAndPatternRecipe;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Output spell part in no registry: output stays null and
 *  drawForeground dereferences it. Render nothing instead. */
@Mixin(targets = "com.mna.guide.recipe.RecipeSpellPart", remap = false)
public abstract class GuideRecipeSpellPartAbsentGuardMixin {
    @Shadow(remap = false) ItemAndPatternRecipe recipe;
    @Shadow(remap = false) ISpellComponent output;
    @Inject(method = "drawForeground(Lnet/minecraft/client/gui/GuiGraphics;IIIIF)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$drawAbsent(GuiGraphics g, int a, int b, int c, int d, float f, CallbackInfo ci) {
        if (recipe == null || output == null) ci.cancel();
    }
}

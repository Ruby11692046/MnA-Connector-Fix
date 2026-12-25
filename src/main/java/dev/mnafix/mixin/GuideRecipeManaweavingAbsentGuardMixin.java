package dev.mnafix.mixin;

import com.mna.recipes.manaweaving.ManaweavingRecipe;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Codex absent-data guard: single-location init leaves patterns null
 *  (or [null] on type mismatch) when the referenced recipe is deleted;
 *  drawForeground/countRecipes dereferenced .length unguarded. */
@Mixin(targets = "com.mna.guide.recipe.RecipeManaweaving", remap = false)
public abstract class GuideRecipeManaweavingAbsentGuardMixin {
    @Shadow(remap = false) private ManaweavingRecipe[] patterns;
    private boolean mnafix$absent() {
        if (patterns == null) return true;
        for (Object o : patterns) if (o != null) return false;
        return true;
    }
    @Inject(method = "drawForeground(Lnet/minecraft/client/gui/GuiGraphics;IIIIF)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$drawAbsent(GuiGraphics g, int a, int b, int c, int d, float f, CallbackInfo ci) {
        if (mnafix$absent()) ci.cancel();
    }
    @Inject(method = "countRecipes()I", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$countAbsent(CallbackInfoReturnable<Integer> cir) {
        if (mnafix$absent()) cir.setReturnValue(0);
    }
}

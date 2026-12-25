package dev.mnafix.mixin;

import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Codex absent-data guard: single-location init leaves recipes null
 *  (or [null] on type mismatch) when the referenced recipe is deleted;
 *  drawForeground/countRecipes dereferenced .length unguarded. */
@Mixin(targets = "com.mna.guide.recipe.Recipe3x3", remap = false)
public abstract class GuideRecipe3x3AbsentGuardMixin {
    @Shadow(remap = false) private CraftingRecipe[] recipes;
    private boolean mnafix$absent() {
        if (recipes == null) return true;
        for (Object o : recipes) if (o != null) return false;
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

    // Type mismatch: Optional holds a non-crafting recipe; the original
    // checkcast to CraftingRecipe throws. Substitute null and let the
    // draw/count guards below render nothing.
    @Redirect(method = "init_internal(Lnet/minecraft/resources/ResourceLocation;)V",
            at = @At(value = "INVOKE", target = "Ljava/util/Optional;get()Ljava/lang/Object;"),
            remap = false)
    private Object mnafix$craftingOrNull(java.util.Optional<?> opt) {
        Object v = opt.orElse(null);
        return v instanceof CraftingRecipe ? v : null;
    }
}

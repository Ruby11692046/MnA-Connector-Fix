package dev.mnafix.mixin;

import com.mna.api.guidebook.RecipeRendererBase;
import com.mna.guide.RelatedRecipe;
import com.mna.guide.recipe.RecipeBlank;
import java.util.function.Consumer;
import java.util.List;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Unregistered recipeType: constructRenderer is @Nullable; getWidgets
 *  dereferenced it (setScale) unguarded. Fall back to the blank renderer. */
@Mixin(targets = "com.mna.guide.sections.RecipeSection", remap = false)
public abstract class GuideRecipeSectionAbsentGuardMixin {
    @Redirect(method = "getWidgets",
            at = @At(value = "INVOKE",
                    target = "Lcom/mna/guide/RelatedRecipe;constructRenderer(IILjava/util/function/Consumer;)Lcom/mna/api/guidebook/RecipeRendererBase;"),
            remap = false)
    private RecipeRendererBase mnafix$rendererOrBlank(RelatedRecipe rr, int x, int y,
            Consumer<List<Component>> tooltip) {
        RecipeRendererBase r = rr == null ? null : rr.constructRenderer(x, y, tooltip);
        return r != null ? r : new RecipeBlank(x, y);
    }
}

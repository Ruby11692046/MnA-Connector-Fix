package dev.mnafix.mixin;

import dev.mnafix.CodexRecipeAliases;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Exact-id-first runtime alias for the 16 Codex related_recipes refs
 * that have no recipe under the referenced id (see
 * {@link CodexRecipeAliases}).
 *
 * <p>Every guide lookup path (GuiGuideBook tab setup,
 * RelatedRecipe.getOutputItems, Recipe3x3 and the other recipe
 * renderers) resolves through {@code RecipeManager.byKey}, so this is
 * the single choke point. The inject runs at RETURN and only acts
 * when the exact lookup came back empty and the id is in the alias
 * table; it then re-looks-up the alias target. Alias targets are
 * never themselves keys in the table, so the recursive call
 * terminates after one hop. Ids outside the table are untouched.
 *
 * <p>Register in legacyconnector.mnafix.mixins.json under "mixins"
 * (common, not client-only: RecipeManager exists on both sides and
 * the alias is harmless server-side, where these ids likewise do not
 * resolve today).
 *
 * <p>Vanilla target, so LC's mixin gate keeps this mixin (the gate
 * only filters mixins on legacy classes).
 */
@Mixin(value = RecipeManager.class, remap = false)
public class RecipeManagerAliasMixin {

    @Inject(
            method = "byKey(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;",
            at = @At("RETURN"),
            cancellable = true,
            remap = false)
    private void mnafix$aliasCodexRecipeId(ResourceLocation id,
            CallbackInfoReturnable<Optional<RecipeHolder<?>>> cir) {
        if (cir.getReturnValue().isPresent()) {
            return;
        }
        ResourceLocation alias = CodexRecipeAliases.aliasFor(id);
        if (alias != null) {
            cir.setReturnValue(((RecipeManager) (Object) this).byKey(alias));
        }
    }
}

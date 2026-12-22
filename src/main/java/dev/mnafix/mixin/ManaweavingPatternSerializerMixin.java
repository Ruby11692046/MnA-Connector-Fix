package dev.mnafix.mixin;

import com.google.gson.JsonObject;
import com.mna.recipes.manaweaving.ManaweavingPattern;
import com.mna.recipes.manaweaving.ManaweavingPatternSerializer;
import dev.mnafix.DecodeContext;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;

/**
 * Re-keys {@code ManaweavingPatternSerializer.ALL_RECIPES} under the real id.
 *
 * <p>{@code readExtra} registers the parsed pattern under whatever id the
 * codec gave it -- {@code legacyconnector:unknown} under LC's decode path,
 * so all 17 patterns collapse onto one key. After the call returns, this
 * moves the entry to the real id of the current decode (see
 * {@link RecipeManagerApplyMixin}), dropping the unknown-keyed entry.
 * Consumers of {@code ALL_RECIPES} (WanderingWizard, ItemManaweaveBottle,
 * ManaweavingPatternPaper, RunescribingRecipePaper, the recipe serializers,
 * ComponentTransmute) then see the patterns under their real
 * {@code mna:manaweave_patterns/*} ids, as in 1.20.1.
 */
@Mixin(value = ManaweavingPatternSerializer.class, remap = false)
public class ManaweavingPatternSerializerMixin {

    @Shadow
    public static HashMap<ResourceLocation, ManaweavingPattern> ALL_RECIPES;

    @Inject(
            method = "readExtra(Lnet/minecraft/resources/ResourceLocation;Lcom/google/gson/JsonObject;)Lcom/mna/recipes/manaweaving/ManaweavingPattern;",
            at = @At("RETURN"),
            remap = false)
    private void mnafix$rekeyAllRecipes(ResourceLocation id, JsonObject json,
            CallbackInfoReturnable<ManaweavingPattern> cir) {
        ManaweavingPattern result = cir.getReturnValue();
        ResourceLocation current = DecodeContext.CURRENT_RECIPE_ID.get();
        if (result != null && current != null && !current.equals(id)) {
            ALL_RECIPES.values().removeIf(v -> v == result);
            ALL_RECIPES.put(current, result);
        }
    }
}

package dev.mnafix.mixin;

import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import dev.mnafix.DecodeContext;
import dev.mnafix.RecipeIdCache;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

/**
 * Carries the real recipe id across a single synchronous recipe decode.
 *
 * <p>Why this hook exists: in NeoForge 1.21.1 {@code RecipeManager.apply}
 * decodes each recipe inline via {@code Recipe.CONDITIONAL_CODEC.parse(...)}
 * -- it never calls {@code RecipeManager.fromJson}, so there is no call
 * site that hands the id to the codec. Legacy Connector's codec
 * ({@code RecipeCompat$1.decode}) then invokes the legacy serializer with
 * {@code UNKNOWN_ID} in place of the real id, so M&amp;A's
 * {@code ManaweavingPattern.parseJSON} runs with a null {@code getId()} and
 * NPEs in {@code RecognitionEngine.registerTrainingDataSample}. The real id
 * only exists as a loop local in {@code apply}, so this captures it when
 * the loop stores it ({@code @ModifyVariable} on the single
 * {@code ResourceLocation} store in {@code apply}) into
 * {@link DecodeContext#CURRENT_RECIPE_ID} for the duration of that one
 * decode. The decode is synchronous inside the parse call, and the next
 * recipe overwrites the id, so a stale value cannot leak into a later
 * decode; the value is also cleared when {@code apply} returns.
 *
 * <p>(Locals capture at the {@code Codec.parse} call was tried first and
 * fails: the enhanced-for iterator local has no LocalVariableTable entry,
 * so Mixin rejects the capture. The single-store {@code @ModifyVariable}
 * does not need the LVT.)
 *
 * <p>Vanilla target, so LC's mixin gate keeps this mixin (the gate only
 * filters mixins on legacy classes).
 */
@Mixin(value = RecipeManager.class, remap = false)
public class RecipeManagerApplyMixin {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation UNKNOWN_ID =
            ResourceLocation.fromNamespaceAndPath("legacyconnector", "unknown");

    @ModifyVariable(
            method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("STORE"),
            ordinal = 0,
            remap = false)
    private ResourceLocation mnafix$captureRecipeId(ResourceLocation recipeId) {
        DecodeContext.CURRENT_RECIPE_ID.set(recipeId);
        return recipeId;
    }

    @Inject(
            method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("RETURN"),
            remap = false)
    private void mnafix$clearRecipeId(Map<ResourceLocation, JsonElement> recipes,
            ResourceManager resourceManager, ProfilerFiller profiler, CallbackInfo ci) {
        DecodeContext.CURRENT_RECIPE_ID.remove();
        RecipeIdCache.rebuild((RecipeManager) (Object) this);
    }

    /**
     * Iteration 10 (0.9.0): repair client-side manaweave training data
     * after recipe sync. The network decode path
     * ({@code ManaweavingPatternSerializer.readExtra(id, buf)}) also
     * receives LC's {@code legacyconnector:unknown} placeholder, so on
     * a connected client all 17 pattern samples register under that
     * one key and {@code RecognitionEngine.recognize} can only ever
     * answer {@code legacyconnector:unknown} -- air drawing then
     * always reports "pattern not recognized" even for a clean shape
     * (measured: scripted backslash grid matching the training
     * pattern, recognized=legacyconnector:unknown, match=null).
     * The real ids exist here, as the {@link RecipeHolder} ids, so
     * after the sync lands, drop the unknown-keyed samples and
     * re-register each pattern under its real id (and re-key
     * {@code ALL_RECIPES} the same way). Clearing each id first makes
     * repeated syncs idempotent.
     */
    @Inject(method = "replaceRecipes", at = @At("RETURN"), remap = false)
    private void mnafix$repairSyncedManaweave(Iterable<RecipeHolder<?>> recipes,
            CallbackInfo ci) {
        // The M&A types are reached reflectively, by name only. This mixin
        // targets a vanilla class, so it is applied when RecipeManager
        // loads -- potentially before Legacy Connector has (re)translated
        // the legacy mod into its cache, when the translated com.mna
        // classes do not exist yet for Mixin's metadata resolution or for
        // verification of the merged handler. Direct references here are
        // the same shape as the LivingEntity/EffectSoaked cold-cache
        // ClassMetadataNotFound FATAL. By the time replaceRecipes runs,
        // the synced recipes (and therefore the legacy classes) are
        // present, so resolving the names here is safe; if M&A is absent
        // entirely there is nothing to repair and this is a no-op.
        try {
            ClassLoader loader = getClass().getClassLoader();
            Class<?> engineClass = Class.forName(
                    "com.mna.tools.manaweave.RecognitionEngine", true, loader);
            Class<?> patternClass = Class.forName(
                    "com.mna.recipes.manaweaving.ManaweavingPattern", false, loader);
            Class<?> serializerClass = Class.forName(
                    "com.mna.recipes.manaweaving.ManaweavingPatternSerializer",
                    false, loader);
            Object engine = engineClass.getField("instance").get(null);
            Field f = engineClass.getDeclaredField("trainingData");
            f.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<ResourceLocation, ?> trainingData =
                    (Map<ResourceLocation, ?>) f.get(engine);
            @SuppressWarnings("unchecked")
            Map<ResourceLocation, Object> allRecipes =
                    (Map<ResourceLocation, Object>) serializerClass
                            .getField("ALL_RECIPES").get(null);
            Method patternGet = patternClass.getMethod("get");
            Method register = engineClass.getMethod(
                    "registerTrainingDataSample",
                    ResourceLocation.class, byte[][].class);
            int repaired = 0;
            for (RecipeHolder<?> holder : recipes) {
                if (patternClass.isInstance(holder.value())
                        && !UNKNOWN_ID.equals(holder.id())) {
                    trainingData.remove(holder.id());
                    register.invoke(engine, holder.id(),
                            patternGet.invoke(holder.value()));
                    allRecipes.put(holder.id(), holder.value());
                    repaired++;
                }
            }
            if (repaired > 0) {
                trainingData.remove(UNKNOWN_ID);
                allRecipes.remove(UNKNOWN_ID);
                LOGGER.info("[mnafix] repaired {} synced manaweave patterns "
                        + "(training data re-registered under real ids)", repaired);
            }
        } catch (ClassNotFoundException e) {
            LOGGER.warn("[mnafix] manaweave classes not present ({}), "
                    + "skipping synced pattern repair", e.getMessage());
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.error("[mnafix] synced manaweave repair failed", e);
        }
    }
}

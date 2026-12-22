package dev.mnafix.mixin;

import com.google.gson.JsonElement;
import dev.mnafix.TierCacheReset;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * Resets cached item tiers whenever the recipe set is replaced: datapack
 * reload / world load on the server side ({@code apply}) and recipe sync to
 * the client ({@code replaceRecipes}). See {@link TierCacheReset} for why.
 *
 * <p>Vanilla target, common side. Register in the common {@code mixins} list
 * of {@code legacyconnector.mnafix.mixins.json}. If the current tree already
 * hooks {@code RecipeManager.apply} (RecipeManagerApplyMixin), these two
 * handlers can instead be merged into that class; do not register both
 * copies of the same handler.
 */
@Mixin(value = RecipeManager.class, remap = false)
public class RecipeManagerTierCacheMixin {

    @Inject(
            method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("RETURN"),
            remap = false)
    private void mnafix$resetTierCacheOnApply(Map<ResourceLocation, JsonElement> recipes,
            ResourceManager resourceManager, ProfilerFiller profiler, CallbackInfo ci) {
        TierCacheReset.resetAll();
    }

    @Inject(
            method = "replaceRecipes(Ljava/lang/Iterable;)V",
            at = @At("RETURN"),
            remap = false)
    private void mnafix$resetTierCacheOnSync(Iterable<RecipeHolder<?>> recipes,
            CallbackInfo ci) {
        TierCacheReset.resetAll();
    }
}

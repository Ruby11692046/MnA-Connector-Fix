package dev.mnafix.mixin;

import com.mna.tools.manaweave.RecognitionEngine;
import com.mna.tools.manaweave.SampleData;
import com.mojang.logging.LogUtils;
import dev.mnafix.DecodeContext;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * Repairs the null/unknown pattern id at manaweave training-data registration.
 *
 * <p>The original body does
 * {@code LOGGER.info("Received new training data for " + pattern.toString())}
 * on its first line, so a null id NPEs before the sample is stored -- this
 * is the exact throw behind all 17 manaweave parse failures under LC. When
 * the id is null (dedicated server: {@code RecipeCompat.getId} returns null
 * during decode) or LC's {@code legacyconnector:unknown} placeholder
 * (client: {@code getId} falls back to {@code UNKNOWN_ID}), and the real id
 * is known from the current decode (see {@link RecipeManagerApplyMixin}),
 * the sample is registered under the real id instead, replicating the
 * original body line for line. Anything else is left to the original.
 */
@Mixin(value = RecognitionEngine.class, remap = false)
public class RecognitionEngineMixin {

    private static final Logger LOGGER = LogUtils.getLogger();

    @Shadow
    private HashMap<ResourceLocation, ArrayList<SampleData>> trainingData;

    @Inject(method = "registerTrainingDataSample", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$repairNullId(ResourceLocation pattern, byte[][] data, CallbackInfo ci) {
        ResourceLocation current = DecodeContext.CURRENT_RECIPE_ID.get();
        boolean unknown = pattern != null && "legacyconnector:unknown".equals(pattern.toString());
        if ((pattern == null || unknown) && current != null) {
            // Original body, with the real id substituted for the null/unknown one.
            ArrayList<SampleData> samples = trainingData.getOrDefault(current, new ArrayList<>());
            SampleData ds = new SampleData(current, 11, 11);
            ds.setGrid(data);
            samples.add(ds);
            trainingData.put(current, samples);
            LOGGER.info("Received new training data for {}", current);
            ci.cancel();
        }
        // Otherwise (real id present, or no decode in progress): original runs.
    }
}

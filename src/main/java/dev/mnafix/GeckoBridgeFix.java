package dev.mnafix;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.slf4j.Logger;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Iteration 14 (0.11.0): GeckoLib render-bridge double-render fix.
 *
 * <p>Root cause (verified by javap of the translated M&amp;A jar and
 * GeckoLib 4.9.6): M&amp;A's custom Gecko renderers override the
 * GeckoLib 4.4.9 (1.20.1) 14-arg
 * {@code actuallyRender}/{@code renderRecursively}
 * (…, packedLight, packedOverlay, red, green, blue, alpha). GeckoLib
 * 4.9.6 (1.21.1) replaced those with 11-arg versions ending in a
 * single packed colour int, and Legacy Connector generated bridge
 * methods for the new signatures whose body is:
 * <pre>
 *   super.actuallyRender/renderRecursively(11-arg);   // full default render
 *   this.actuallyRender/renderRecursively(14-arg);    // M&amp;A custom render
 * </pre>
 * So every affected renderer draws twice: once with GeckoLib's
 * default bone/texture handling (before M&amp;A's override has set up
 * its state), then again with M&amp;A's custom handling. User-visible
 * results on 0.10.0:
 * <ul>
 *   <li>delegation_station / lodestar: the lodestar model and texture
 *       rendered overlapped with the delegation-station model/texture
 *       (LodestarRenderer's custom bone/texture selection only runs in
 *       the second pass);</li>
 *   <li>construct_workbench: client crash on placement --
 *       {@code NullPointerException: IConstructConstruction.getPart
 *       because this.construction is null} at
 *       {@code ConstructWorkbenchRenderer.renderConstructPart:147},
 *       because the first (super) pass reaches the custom
 *       renderRecursively before the 14-arg actuallyRender has copied
 *       {@code tile.getConstruct()} into the renderer's
 *       {@code construction} field;</li>
 *   <li>the same double-draw on every other renderer that overrides
 *       either method (runic anvil, spectral, wizard-lab family,
 *       construct/faction/boss entity renderers, runic malus / ender
 *       disc item renderers -- full list in the two bridge mixins).</li>
 * </ul>
 *
 * <p>Fix: overwrite the LC-generated 11-arg bridges so they call ONLY
 * M&amp;A's 14-arg override, exactly the 1.20.1 entry point (the
 * override itself calls {@code super} where 1.20.1 did). The colour
 * int is unpacked to r/g/b/a floats the same way LC's bridge did
 * (GeckoCompat.red/green/blue/alpha). This helper resolves the
 * 14-arg method reflectively because its second parameter is each
 * renderer's specific tile/entity/item type.
 */
public final class GeckoBridgeFix {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<String, Method> CACHE = new ConcurrentHashMap<>();

    private GeckoBridgeFix() {
    }

    public static void actuallyRender(Object renderer, PoseStack pose, Object animatable,
                                      BakedGeoModel model, RenderType renderType,
                                      MultiBufferSource buffer, VertexConsumer consumer,
                                      boolean isReRender, float partialTick,
                                      int packedLight, int packedOverlay, int colour) {
        invoke(renderer, "actuallyRender", BakedGeoModel.class, pose, animatable, model,
            renderType, buffer, consumer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }

    public static void renderRecursively(Object renderer, PoseStack pose, Object animatable,
                                         GeoBone bone, RenderType renderType,
                                         MultiBufferSource buffer, VertexConsumer consumer,
                                         boolean isReRender, float partialTick,
                                         int packedLight, int packedOverlay, int colour) {
        invoke(renderer, "renderRecursively", GeoBone.class, pose, animatable, bone,
            renderType, buffer, consumer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }

    private static void invoke(Object renderer, String name, Class<?> thirdParam,
                               PoseStack pose, Object animatable, Object modelOrBone,
                               RenderType renderType, MultiBufferSource buffer,
                               VertexConsumer consumer, boolean isReRender, float partialTick,
                               int packedLight, int packedOverlay, int colour) {
        Method method = resolve(renderer.getClass(), name, thirdParam, animatable);
        if (method == null) {
            LOGGER.error("[mnafix] no 14-arg {} on {}; skipping render to avoid double-draw",
                name, renderer.getClass().getName());
            return;
        }
        float a = ((colour >>> 24) & 0xFF) / 255.0f;
        float r = ((colour >>> 16) & 0xFF) / 255.0f;
        float g = ((colour >>> 8) & 0xFF) / 255.0f;
        float b = (colour & 0xFF) / 255.0f;
        try {
            method.invoke(renderer, pose, animatable, modelOrBone, renderType, buffer, consumer,
                isReRender, partialTick, packedLight, packedOverlay, r, g, b, a);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException re) throw re;
            if (cause instanceof Error err) throw err;
            throw new RuntimeException(cause);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    private static Method resolve(Class<?> rendererClass, String name, Class<?> thirdParam,
                                  Object animatable) {
        String key = rendererClass.getName() + '#' + name;
        Method cached = CACHE.get(key);
        if (cached != null) return cached;
        List<Class<?>> candidates = new ArrayList<>();
        for (Class<?> c = animatable.getClass(); c != null; c = c.getSuperclass()) {
            candidates.add(c);
        }
        candidates.add(GeoAnimatable.class);
        for (Class<?> second : candidates) {
            try {
                Method m = rendererClass.getMethod(name, PoseStack.class, second, thirdParam,
                    RenderType.class, MultiBufferSource.class, VertexConsumer.class,
                    boolean.class, float.class, int.class, int.class,
                    float.class, float.class, float.class, float.class);
                CACHE.put(key, m);
                return m;
            } catch (NoSuchMethodException ignored) {
                // try next candidate type for the animatable parameter
            }
        }
        return null;
    }
}

package dev.mnafix.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.mnafix.GeckoBridgeFix;
import com.mna.entities.renderers.construct.ConstructRenderer;
import com.mna.entities.renderers.living.WanderingWizardRenderer;
import com.mna.entities.renderers.faction.WitchHunterRenderer;
import com.mna.entities.renderers.faction.MAGeckoFactionRenderer;
import com.mna.entities.renderers.boss.OdinRenderer;
import com.mna.entities.renderers.boss.DemonLordRenderer;
import com.mna.entities.renderers.boss.CouncilWardenRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.GeoBone;

/**
 * Iteration 14 (0.11.0): entity-renderer half of the GeckoLib bridge
 * fix -- see {@link GeckoBridgeFix}. Targets are exactly the M&amp;A
 * entity renderers that override the 14-arg renderRecursively
 * (javap sweep of the translated jar).
 */
@Mixin(value = {ConstructRenderer.class, WanderingWizardRenderer.class, WitchHunterRenderer.class, MAGeckoFactionRenderer.class, OdinRenderer.class, DemonLordRenderer.class, CouncilWardenRenderer.class}, remap = false)
public class GeckoRecursiveEntityBridgeMixin {

    /**
     * @author mnafix
     * @reason LC bridge renders super first (double-draw); call only
     *         the 14-arg override as in 1.20.1.
     */
    @Inject(method = "renderRecursively(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/Entity;Lsoftware/bernie/geckolib/cache/object/GeoBone;Lnet/minecraft/client/renderer/RenderType;Lnet/minecraft/client/renderer/MultiBufferSource;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZFIII)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$renderRecursivelyEntity(PoseStack pose, Entity animatable, GeoBone bone,
                                  RenderType renderType, MultiBufferSource buffer,
                                  VertexConsumer consumer, boolean isReRender, float partialTick,
                                  int packedLight, int packedOverlay, int colour, CallbackInfo ci) {
        GeckoBridgeFix.renderRecursively(this, pose, animatable, bone, renderType, buffer,
            consumer, isReRender, partialTick, packedLight, packedOverlay, colour);
        ci.cancel();
    }

    /**
     * @author mnafix
     * @reason LC bridge renders super first (double-draw); call only
     *         the 14-arg override as in 1.20.1.
     */
    @Inject(method = "renderRecursively(Lcom/mojang/blaze3d/vertex/PoseStack;Lsoftware/bernie/geckolib/animatable/GeoAnimatable;Lsoftware/bernie/geckolib/cache/object/GeoBone;Lnet/minecraft/client/renderer/RenderType;Lnet/minecraft/client/renderer/MultiBufferSource;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZFIII)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$renderRecursivelyGeoAnimatable(PoseStack pose, GeoAnimatable animatable, GeoBone bone,
                                  RenderType renderType, MultiBufferSource buffer,
                                  VertexConsumer consumer, boolean isReRender, float partialTick,
                                  int packedLight, int packedOverlay, int colour, CallbackInfo ci) {
        GeckoBridgeFix.renderRecursively(this, pose, animatable, bone, renderType, buffer,
            consumer, isReRender, partialTick, packedLight, packedOverlay, colour);
        ci.cancel();
    }
}

package dev.mnafix.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.mnafix.GeckoBridgeFix;
import com.mna.blocks.tileentities.renderers.ConstructWorkbenchRenderer;
import com.mna.blocks.tileentities.renderers.RunicAnvilRenderer;
import com.mna.blocks.tileentities.renderers.wizard_lab.InscriptionTableRenderer;
import com.mna.blocks.tileentities.renderers.wizard_lab.FumeBellowsRenderer;
import com.mna.blocks.tileentities.renderers.wizard_lab.DisenchanterRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/**
 * Iteration 14 (0.11.0): replace LC's super-first 11-arg
 * {@code actuallyRender} bridges with a direct call to M&amp;A's
 * 14-arg override (the 1.20.1 entry point). See
 * {@link GeckoBridgeFix} for the root cause. Targets are exactly the
 * M&amp;A renderers that override the 14-arg actuallyRender
 * (verified by javap sweep of the translated jar).
 */
@Mixin(value = {ConstructWorkbenchRenderer.class, RunicAnvilRenderer.class, InscriptionTableRenderer.class, FumeBellowsRenderer.class, DisenchanterRenderer.class}, remap = false)
public class GeckoActuallyRenderBridgeMixin {

    /**
     * @author mnafix
     * @reason LC bridge renders super first (double-draw / workbench
     *         NPE); call only the 14-arg override as in 1.20.1.
     */
    @Inject(method = "actuallyRender(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/level/block/entity/BlockEntity;Lsoftware/bernie/geckolib/cache/object/BakedGeoModel;Lnet/minecraft/client/renderer/RenderType;Lnet/minecraft/client/renderer/MultiBufferSource;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZFIII)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$actuallyRenderBlockEntity(PoseStack pose, BlockEntity animatable, BakedGeoModel model,
                               RenderType renderType, MultiBufferSource buffer,
                               VertexConsumer consumer, boolean isReRender, float partialTick,
                               int packedLight, int packedOverlay, int colour, CallbackInfo ci) {
        GeckoBridgeFix.actuallyRender(this, pose, animatable, model, renderType, buffer,
            consumer, isReRender, partialTick, packedLight, packedOverlay, colour);
        ci.cancel();
    }

    /**
     * @author mnafix
     * @reason LC bridge renders super first (double-draw / workbench
     *         NPE); call only the 14-arg override as in 1.20.1.
     */
    @Inject(method = "actuallyRender(Lcom/mojang/blaze3d/vertex/PoseStack;Lsoftware/bernie/geckolib/animatable/GeoAnimatable;Lsoftware/bernie/geckolib/cache/object/BakedGeoModel;Lnet/minecraft/client/renderer/RenderType;Lnet/minecraft/client/renderer/MultiBufferSource;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZFIII)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$actuallyRenderGeoAnimatable(PoseStack pose, GeoAnimatable animatable, BakedGeoModel model,
                               RenderType renderType, MultiBufferSource buffer,
                               VertexConsumer consumer, boolean isReRender, float partialTick,
                               int packedLight, int packedOverlay, int colour, CallbackInfo ci) {
        GeckoBridgeFix.actuallyRender(this, pose, animatable, model, renderType, buffer,
            consumer, isReRender, partialTick, packedLight, packedOverlay, colour);
        ci.cancel();
    }
}

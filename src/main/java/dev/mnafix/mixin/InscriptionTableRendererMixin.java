package dev.mnafix.mixin;

import com.mna.blocks.tileentities.renderers.wizard_lab.InscriptionTableRenderer;
import com.mna.blocks.tileentities.wizard_lab.InscriptionTableTile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/**
 * Inscription table parts offset fix (client-only, eldest patch
 * 0mxlfvtgd1d566a1k3o1q612i561j, integrated unchanged in behaviour).
 *
 * <p>GeckoLib 4.9.6 {@code GeoBlockRenderer.preRender} translates the
 * pose stack by (0.5, 0, 0.5) and that translate is still in effect
 * during {@code postRender}. M&amp;A's {@code InscriptionTableRenderer}
 * draws its ink/vellum/ash parts in block-local coordinates from
 * {@code postRender}, so those parts landed half a block off in x/z:
 * missing from the front, sticking out at the back.
 *
 * <p>Fix: undo the preRender translate at the head of
 * {@code postRender} so the parts draw where 1.20.1 put them. No
 * texture or gamma change.
 *
 * <p>Sheet + quill (eldest patch 0mxli6r2g3c5r450z4e6p503w3h4f,
 * inscription3): the Geo model sheet sat one block south on every
 * facing (GeckoLib preRender/rotateBlock composition vs M&amp;A's
 * rotation assumptions) and looked black from above because the
 * visible face was the downward-normal underside (diffuse 0).
 * Fix: translate(0,0,-1) at actuallyRender HEAD and force
 * entityCutoutNoCull in getRenderType. No gamma/texture change.
 *
 * <p>Known contained offset: this HEAD translate leaks into
 * postRender (eldest 0mxlpb2yv4x2g6l360e5e516p6w5u). The
 * inscription4 push/pop delta (eldest patch
 * 0mxlpdppb4f2h1g4g02616g204f24) is HELD, not integrated:
 * user real-machine screenshot still showed contained offset
 * with inscription4 (eldest 0mxlq44xg363l6f633z5y4w275s4x),
 * root cause under eldest investigation. Do not re-add without
 * that result.
 */
@Mixin(value = InscriptionTableRenderer.class, remap = false)
public class InscriptionTableRendererMixin {

    @Inject(
            method = "postRender(Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lcom/mna/blocks/tileentities/wizard_lab/InscriptionTableTile;"
                    + "Lsoftware/bernie/geckolib/cache/object/BakedGeoModel;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;"
                    + "Lcom/mojang/blaze3d/vertex/VertexConsumer;ZFIIFFFF)V",
            at = @At("HEAD"))
    private void mnafix$undoPreRenderTranslate(
            PoseStack poseStack,
            InscriptionTableTile tile,
            BakedGeoModel model,
            MultiBufferSource bufferSource,
            VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            float red,
            float green,
            float blue,
            float alpha,
            CallbackInfo ci) {
        poseStack.pushPose();
        poseStack.translate(-0.5, 0, -0.5);
    }

    @Inject(
            method = "postRender(Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lcom/mna/blocks/tileentities/wizard_lab/InscriptionTableTile;"
                    + "Lsoftware/bernie/geckolib/cache/object/BakedGeoModel;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;"
                    + "Lcom/mojang/blaze3d/vertex/VertexConsumer;ZFIIFFFF)V",
            at = @At("RETURN"))
    private void mnafix$restorePreRenderTranslate(
            PoseStack poseStack,
            InscriptionTableTile tile,
            BakedGeoModel model,
            MultiBufferSource bufferSource,
            VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            float red,
            float green,
            float blue,
            float alpha,
            CallbackInfo ci) {
        poseStack.popPose();
    }

    @Inject(
            method = "actuallyRender(Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lcom/mna/blocks/tileentities/wizard_lab/InscriptionTableTile;"
                    + "Lsoftware/bernie/geckolib/cache/object/BakedGeoModel;"
                    + "Lnet/minecraft/client/renderer/RenderType;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;"
                    + "Lcom/mojang/blaze3d/vertex/VertexConsumer;ZFIIFFFF)V",
            at = @At("HEAD"))
    private void mnafix$shiftGeo(
            PoseStack poseStack,
            InscriptionTableTile tile,
            BakedGeoModel model,
            RenderType renderType,
            MultiBufferSource bufferSource,
            VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            float red,
            float green,
            float blue,
            float alpha,
            CallbackInfo ci) {
        poseStack.pushPose();
        poseStack.translate(0.0f, 0.0f, -1.0f);
    }

    @Inject(
            method = "actuallyRender(Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lcom/mna/blocks/tileentities/wizard_lab/InscriptionTableTile;"
                    + "Lsoftware/bernie/geckolib/cache/object/BakedGeoModel;"
                    + "Lnet/minecraft/client/renderer/RenderType;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;"
                    + "Lcom/mojang/blaze3d/vertex/VertexConsumer;ZFIIFFFF)V",
            at = @At("RETURN"))
    private void mnafix$unshiftGeo(
            PoseStack poseStack,
            InscriptionTableTile tile,
            BakedGeoModel model,
            RenderType renderType,
            MultiBufferSource bufferSource,
            VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            float red,
            float green,
            float blue,
            float alpha,
            CallbackInfo ci) {
        poseStack.popPose();
    }

    @Inject(
            method = "getRenderType(Lcom/mna/blocks/tileentities/wizard_lab/InscriptionTableTile;"
                    + "Lnet/minecraft/resources/ResourceLocation;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;F)"
                    + "Lnet/minecraft/client/renderer/RenderType;",
            at = @At("HEAD"),
            cancellable = true)
    private void mnafix$noCull(
            InscriptionTableTile tile,
            ResourceLocation texture,
            MultiBufferSource bufferSource,
            float partialTick,
            CallbackInfoReturnable<RenderType> cir) {
        cir.setReturnValue(RenderType.entityCutoutNoCull(texture));
    }
}

package dev.mnafix.mixin;

import com.mna.blocks.tileentities.RunicAnvilTile;
import com.mna.blocks.tileentities.renderers.RunicAnvilRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runic anvil displayed-item offset fix (card 0mxtonu70472d0u47160l5b1r6d0y).
 *
 * GeckoLib GeoBlockRenderer.preRender translates the pose by
 * (+0.5, 0, +0.5), so actuallyRender/renderItems run with a
 * block-center origin. RunicAnvilRenderer.renderItems nevertheless
 * translates each displayed item by (0.5, 1.025, 0.5) (javap of
 * mna-forge-1.20.1-3.1.11: offsets 42-51 and 126-146), i.e. it was
 * authored against a block-corner origin, landing the items half a
 * block off in +x/+z. Undo the preRender translation for
 * renderItems only: push + translate(-0.5, 0, -0.5) at HEAD, pop at
 * RETURN. The push/pop pair keeps the correction from leaking into
 * super.actuallyRender (the anvil model itself), which
 * RunicAnvilRenderer.actuallyRender calls right after renderItems
 * with the same PoseStack. No other renderer (Gecko or non-Gecko)
 * is touched; guest4's same-shape audit (card
 * 0mxtsyxkf4w4m071e3r6y130d4o1u, eldest R1 approved) confirmed
 * RunicAnvil is the only +0.5/+0.5-shifted item BER of the nine.
 */
@Mixin(value = RunicAnvilRenderer.class, remap = false)
public abstract class RunicAnvilRendererMixin {

    @Inject(method = "renderItems(Lcom/mna/blocks/tileentities/RunicAnvilTile;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), remap = false)
    private void mnafix$undoPreRenderTranslate(RunicAnvilTile tile, float partialTick,
            PoseStack poseStack, MultiBufferSource bufferSource,
            int packedLight, int packedOverlay, CallbackInfo ci) {
        poseStack.pushPose();
        poseStack.translate(-0.5d, 0.0d, -0.5d);
    }

    @Inject(method = "renderItems(Lcom/mna/blocks/tileentities/RunicAnvilTile;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("RETURN"), remap = false)
    private void mnafix$restorePreRenderTranslate(RunicAnvilTile tile, float partialTick,
            PoseStack poseStack, MultiBufferSource bufferSource,
            int packedLight, int packedOverlay, CallbackInfo ci) {
        poseStack.popPose();
    }
}

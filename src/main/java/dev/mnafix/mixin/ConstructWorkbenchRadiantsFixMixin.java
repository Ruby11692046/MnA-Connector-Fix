package dev.mnafix.mixin;

import com.mna.blocks.tileentities.ConstructWorkbenchTile;
import com.mna.blocks.tileentities.renderers.ConstructWorkbenchRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cancel GeckoLib 4.9.6's block-centre frame for the workbench
 * summon (crafting) radiant effect only.
 *
 * <p>Upstream renderVerticalRadiants translates (0.5, 0.25, 0.5)
 * itself, i.e. it assumes the incoming pose is the block origin.
 * GeckoLib 4.9.6 GeoBlockRenderer.preRender has already translated
 * (0.5, 0, 0.5) before actuallyRender, so the radiants were drawn
 * half a block south-east of the arch in every facing. The geo
 * parts/hooks are drawn by super in the centred frame and are
 * correct, so only this method is wrapped (push/translate/pop),
 * never actuallyRender as a whole.
 */
@Mixin(value = ConstructWorkbenchRenderer.class, remap = false)
public abstract class ConstructWorkbenchRadiantsFixMixin {
    @Inject(method = "renderVerticalRadiants(Lcom/mna/blocks/tileentities/ConstructWorkbenchTile;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), remap = false)
    private void mnafix$radiantsPush(ConstructWorkbenchTile tile, float partialTick, PoseStack pose,
                                     MultiBufferSource buffer, int packedLight, int packedOverlay,
                                     CallbackInfo ci) {
        pose.pushPose();
        pose.translate(-0.5, 0.0, -0.5);
    }

    @Inject(method = "renderVerticalRadiants(Lcom/mna/blocks/tileentities/ConstructWorkbenchTile;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("RETURN"), remap = false)
    private void mnafix$radiantsPop(ConstructWorkbenchTile tile, float partialTick, PoseStack pose,
                                    MultiBufferSource buffer, int packedLight, int packedOverlay,
                                    CallbackInfo ci) {
        pose.popPose();
    }
}

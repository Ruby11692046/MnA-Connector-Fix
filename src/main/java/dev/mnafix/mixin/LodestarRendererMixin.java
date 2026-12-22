package dev.mnafix.mixin;

import com.mna.blocks.artifice.LodestarBlock;
import com.mna.blocks.tileentities.LodestarTile;
import com.mna.blocks.tileentities.renderers.LodestarRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.GeoBone;

/**
 * Iteration 15: delegation station (low_tier) drew its table twice,
 * offset — once as the baked blockstate MODEL (LodestarBlock
 * getRenderShape returns MODEL for low_tier) and once from
 * LodestarRenderer's ROOT bone branch. Adopted fix (sister-b plan,
 * eldest converged): cancel the block-entity draw when LOW_TIER is
 * set, leaving the baked MODEL as the single draw. The lodestar
 * (non-low-tier) path is untouched: ENTITYBLOCK_ANIMATED plus the
 * renderer drawing base/crystals as before.
 */
@Mixin(value = LodestarRenderer.class, remap = false)
public class LodestarRendererMixin {

    @Inject(method = "renderRecursively(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lcom/mna/blocks/tileentities/LodestarTile;"
            + "Lsoftware/bernie/geckolib/cache/object/GeoBone;"
            + "Lnet/minecraft/client/renderer/RenderType;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource;"
            + "Lcom/mojang/blaze3d/vertex/VertexConsumer;ZFIIFFFF)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$skipLowTierBeDraw(PoseStack pose, LodestarTile tile, GeoBone bone,
            RenderType renderType, MultiBufferSource buffer, VertexConsumer consumer,
            boolean isReRender, float partialTick, int packedLight, int packedOverlay,
            float red, float green, float blue, float alpha, CallbackInfo ci) {
        if (tile.getBlockState().hasProperty(LodestarBlock.LOW_TIER)
                && tile.getBlockState().getValue(LodestarBlock.LOW_TIER)) {
            ci.cancel();
        }
    }
}

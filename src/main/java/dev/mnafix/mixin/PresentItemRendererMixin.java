package dev.mnafix.mixin;

import com.mna.entities.renderers.item.PresentItemRenderer;
import com.mna.tools.render.WorldRenderUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.common.NeoForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Iteration 7 (0.7.0): take over {@code PresentItemRenderer.render}.
 *
 * <p>What broke (verified by javap, see ITERATION-LOG.md Iteration 7):
 * LC soft-linked the renderer's {@code shouldBob()} call -- the translated
 * {@code render} calls {@code SoftLink1201Runtime.fail(...)} where the
 * original called {@code this.shouldBob()}, so rendering any present item
 * entity throws {@code UnsupportedOperationException} on the client. The
 * call site was rewritten, so supplying the method would NOT re-link it
 * (the Iteration 2 lesson) -- the whole render must be taken over, as in
 * Iteration 2's packet handlers.
 *
 * <p>What {@code shouldBob} decided in 1.20.1 (Forge 1.20.1 sources jar,
 * {@code patches/net/minecraft/client/renderer/entity/ItemEntityRenderer.java.patch}):
 * Forge added {@code public boolean shouldBob() { return true; }} to
 * {@code ItemEntityRenderer}, used in vanilla render as
 * {@code shouldBob() ? sin((age + partialTicks) / 10 + bobOffset) * 0.1F + 0.1F : 0}.
 * {@code PresentItemRenderer} never overrides it, so in 1.20.1 it is
 * always {@code true}. In M&amp;A's render that gates only the second
 * term: {@code f1} (the sine bob) is computed unconditionally, and
 * {@code f2 = shouldBob() ? model GROUND translation.y : 0} -- so with
 * {@code shouldBob() == true}, {@code f2} is the GROUND translation.y.
 *
 * <p>This takeover replicates the 1.20.1 body exactly, against the 1.21.1
 * rendering API:
 * <ul>
 *   <li>M&amp;A part: push, {@code getModel(stack, level, null, 0)},
 *       {@code f1 = sin((age + partialTicks) / 10 + bobOffs) * 0.1 + 0.1},
 *       {@code f2 = GROUND translation.y} (the 1.20.1 {@code shouldBob()}
 *       value), {@code translate(0, f1 + 0.5 * f2, 0)},
 *       {@code WorldRenderUtils.renderRadiant(..., 128, 0.1F)}, pop.
 *       {@code renderRadiant} pushes/pops balanced (verified: 1 pushPose
 *       / 1 popPose in the translated method), so a single pop restores
 *       the stack -- exactly the original's defensive loop in practice.
 *   <li>Vanilla 1.21.1 {@code ItemEntityRenderer.render} part (the
 *       original's {@code super.render(...)}): push, bob gated by
 *       {@code IClientItemExtensions.shouldBobAsEntity(stack)} (the
 *       1.21.1 successor of {@code shouldBob()}, public default
 *       {@code true}), {@code translate(0, bob + 0.25 * GROUND scale.y, 0)},
 *       spin via {@code getSpin}, {@code renderMultipleFromCount} (public
 *       static in 1.21.1), pop. A fresh {@code RandomSource} seeded with
 *       {@code getSeedForItemStack} matches the renderer's own
 *       re-seeded-every-render random.
 *   <li>Vanilla 1.21.1 {@code EntityRenderer.render} part: the leash
 *       branch is skipped -- an {@code ItemEntity} is never
 *       {@code Leashable}, so that check is false by construction -- and
 *       the nametag is posted through {@code RenderNameTagEvent} exactly
 *       as vanilla does, via {@code EntityRendererInvoker} (the two
 *       methods are protected on the declaring class, so {@code @Invoker}
 *       resolves here -- unlike Iteration 4's superclass-member
 *       failures).
 * </ul>
 *
 * <p>The present therefore renders with the 1.20.1 bobbing: the M&amp;A
 * sine lift plus the vanilla bob, i.e. a total vertical offset of
 * {@code 2 * f1 + 0.75 * f2} (same formula, same inputs, as 1.20.1).
 * Client-only: listed in the {@code "client"} section of the mixin
 * config, as {@code ClientPacketListenerFixMixin} is.
 */
@Mixin(value = PresentItemRenderer.class, remap = false)
public class PresentItemRendererMixin {

    @Inject(method = "render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), cancellable = true)
    private void mnafix$renderPresent(ItemEntity entity, float entityYaw, float partialTicks,
            PoseStack poseStack, MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        // --- M&A 1.20.1 part (PresentItemRenderer.render lines 26-44) ---
        int[] innerColor = new int[]{156, 56, 207};
        int[] outerColor = new int[]{42, 90, 173};
        poseStack.pushPose();
        ItemRenderer itemRenderer = Minecraft.getInstance().getItemRenderer();
        BakedModel bakedModel = itemRenderer.getModel(entity.getItem(), entity.level(), null, 0);
        float f1 = Mth.sin((entity.getAge() + partialTicks) / 10.0F + entity.bobOffs) * 0.1F + 0.1F;
        // 1.20.1 shouldBob() == true (Forge default, never overridden here).
        float f2 = bakedModel.getTransforms().getTransform(ItemDisplayContext.GROUND).translation.y();
        poseStack.translate(0.0, f1 + 0.5F * f2, 0.0);
        WorldRenderUtils.renderRadiant(entity, poseStack, buffer, innerColor, outerColor, 128, 0.1F);
        poseStack.popPose();

        // --- vanilla 1.21.1 ItemEntityRenderer.render part ---
        ItemStack stack = entity.getItem();
        RandomSource random = RandomSource.create();
        random.setSeed(ItemEntityRenderer.getSeedForItemStack(stack));
        BakedModel model = itemRenderer.getModel(stack, entity.level(), null, entity.getId());
        boolean gui3d = model.isGui3d();
        boolean shouldBob = IClientItemExtensions.of(stack).shouldBobAsEntity(stack);
        float bob = shouldBob
                ? Mth.sin((entity.getAge() + partialTicks) / 10.0F + entity.bobOffs) * 0.1F + 0.1F
                : 0.0F;
        float scaleY = model.getTransforms().getTransform(ItemDisplayContext.GROUND).scale.y();
        poseStack.pushPose();
        poseStack.translate(0.0F, bob + 0.25F * scaleY, 0.0F);
        poseStack.mulPose(Axis.YP.rotation(entity.getSpin(partialTicks)));
        ItemEntityRenderer.renderMultipleFromCount(itemRenderer, poseStack, buffer, packedLight, stack, model, gui3d, random);
        poseStack.popPose();

        // --- vanilla 1.21.1 EntityRenderer.render part ---
        EntityRenderer<?> renderer = (EntityRenderer<?>) (Object) this;
        RenderNameTagEvent event = new RenderNameTagEvent(entity, entity.getDisplayName(), renderer,
                poseStack, buffer, packedLight, partialTicks);
        NeoForge.EVENT_BUS.post(event);
        EntityRendererInvoker self = (EntityRendererInvoker) (Object) this;
        if (event.canRender().isTrue()
                || (event.canRender().isDefault() && self.mnafix$shouldShowName(entity))) {
            self.mnafix$renderNameTag(entity, event.getContent(), poseStack, buffer, packedLight, partialTicks);
        }
        ci.cancel();
    }
}

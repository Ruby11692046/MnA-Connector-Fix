package dev.mnafix.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Iteration 7 (0.7.0): invoke access to {@code EntityRenderer}'s
 * protected nametag methods, for the {@code EntityRenderer.render} part
 * of the {@code PresentItemRendererMixin} takeover.
 *
 * <p>Both methods are declared on {@code EntityRenderer} itself, so
 * {@code @Invoker} resolves here -- unlike Iteration 4's {@code @Invoker}
 * failures, which were for members of the mixin target's superclass.
 */
@Mixin(value = EntityRenderer.class, remap = false)
public interface EntityRendererInvoker {
    @Invoker(value = "shouldShowName", remap = false)
    boolean mnafix$shouldShowName(Entity entity);

    @Invoker(value = "renderNameTag", remap = false)
    void mnafix$renderNameTag(Entity entity, Component displayName, PoseStack poseStack,
            MultiBufferSource buffer, int packedLight, float partialTick);
}

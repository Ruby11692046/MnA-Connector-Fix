package dev.mnafix.mixin;

import com.mna.api.entities.construct.ConstructMaterial;
import com.mna.api.entities.construct.ConstructSlot;
import com.mna.entities.constructs.animated.Construct;
import com.mna.entities.renderers.construct.ConstructRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.GeoBone;

import java.lang.reflect.Field;

/**
 * Bone-local held-item capture.
 *
 * <p>M&amp;A's ConstructRenderer captures held-item poses by storing a
 * reference to the live PoseStack top Pose
 * ({@code new PoseStack(); stack.poseStack.add(pose.last())}) inside
 * renderRecursively at the LEFT/RIGHT_GRAB_POINT bones, then renders
 * the items from those stacks in renderHeldItems. In the 1.21.1
 * LegacyConnector/GeckoLib 4.9.6 environment that stored reference
 * does not retain the grab-point transform: measured on 0.14.33,
 * mainHandStack and offHandStack end up aliasing the same Pose
 * object whose matrix is the entity-origin pose (identity rotation,
 * feet-centre translation, no grab offset, no 0.7 scale). Writing
 * m30 on mainHand therefore also moves offHand, which is why the
 * earlier static-offset heldfix4 (+0.53 main / -0.53 off on the
 * aliased matrix) cancelled out on screen and its Y lift applied
 * twice. Items rendered at body centre (or above the head with the
 * old +1.04 lift) and never followed arm animation.
 *
 * <p>Fix: capture by value at the grab bone. At renderRecursively
 * HEAD for LEFT_GRAB_POINT (main hand, left arm) and
 * RIGHT_GRAB_POINT (off hand, right arm) the incoming PoseStack
 * already carries the ancestor bone transforms (ROOT/TORSO/SHOULDER,
 * including shoulder swing rotation around its pivot, applied by
 * the parent recursion). Copy that matrix, apply M&amp;A's authored
 * grab offset (wickerwood arm: x -/+0.38, y 0.2; other arms:
 * x -/+0.53, y 0.23; z -0.05) and 0.7 scale, and store the copy.
 * At renderHeldItems HEAD, replace the renderer's captured stacks
 * with fresh PoseStacks set to the copies. Because the copy is
 * taken every frame from the animated ancestor chain, items stay
 * at the grabber hand and follow walk/swing animation.
 *
 * <p>HAT and BANNER use the same reference-capture pattern in
 * M&amp;A and are captured by value the same way, replicating their
 * authored transforms.
 *
 * <p>Guard hardening (heldguard6, candidate only, on top of
 * heldfix5 as integrated in 0.14.36): (1) null-safe bone handling
 * -- a null bone or null bone name returns instead of throwing an
 * uncaught NPE out of the render recursion; (2) per-construct
 * pose ownership -- captured poses are tagged with the construct
 * instance they came from, cleared when capture switches to a
 * different construct, and cleared again after renderHeldItems
 * applies them, so one construct's poses can never leak onto the
 * next construct rendered (or persist across frames when a grab
 * bone / hat / banner is absent). No behaviour change for the
 * normal single-construct path verified in 0.14.36.
 */
@Mixin(value = ConstructRenderer.class, remap = false)
public abstract class ConstructHeldFixMixin {
    private static Matrix4f mnafix$mainPose;
    private static Matrix3f mnafix$mainNormal;
    private static Matrix4f mnafix$offPose;
    private static Matrix3f mnafix$offNormal;
    private static Matrix4f mnafix$hatPose;
    private static Matrix3f mnafix$hatNormal;
    private static Matrix4f mnafix$bannerPose;
    private static Matrix3f mnafix$bannerNormal;
    private static boolean mnafix$logged;
    /** Construct instance the captured poses belong to (identity). */
    private static java.lang.ref.WeakReference<Object> mnafix$poseOwner;

    private static void mnafix$clearPoses() {
        mnafix$mainPose = null;
        mnafix$mainNormal = null;
        mnafix$offPose = null;
        mnafix$offNormal = null;
        mnafix$hatPose = null;
        mnafix$hatNormal = null;
        mnafix$bannerPose = null;
        mnafix$bannerNormal = null;
        mnafix$poseOwner = null;
    }

    private static PoseStack mnafix$copyWith(PoseStack pose, java.util.function.Consumer<PoseStack> transform) {
        PoseStack copy = new PoseStack();
        copy.last().pose().set(pose.last().pose());
        copy.last().normal().set(pose.last().normal());
        transform.accept(copy);
        return copy;
    }

    @Inject(method = "renderRecursively(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mna/entities/constructs/animated/Construct;Lsoftware/bernie/geckolib/cache/object/GeoBone;Lnet/minecraft/client/renderer/RenderType;Lnet/minecraft/client/renderer/MultiBufferSource;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZFIIFFFF)V",
            at = @At("HEAD"), remap = false)
    private void mnafix$captureBoneLocal(PoseStack pose, Construct construct, GeoBone bone, RenderType renderType,
                                         MultiBufferSource buffer, VertexConsumer consumer, boolean isReRender,
                                         float partialTick, int packedLight, int packedOverlay,
                                         float r, float g, float b, float a, CallbackInfo ci) {
        try {
            if (bone == null || pose == null || construct == null) return;
            String name = bone.getName();
            if (name == null) return;
            // Per-construct ownership: poses captured for a different
            // construct must not carry over to this one.
            Object owner = mnafix$poseOwner == null ? null : mnafix$poseOwner.get();
            if (owner != construct) {
                mnafix$clearPoses();
                mnafix$poseOwner = new java.lang.ref.WeakReference<>((Object) construct);
            }
            boolean left = "LEFT_GRAB_POINT".equals(name);
            boolean right = "RIGHT_GRAB_POINT".equals(name);
            if (left || right) {
                ConstructSlot slot = left ? ConstructSlot.LEFT_ARM : ConstructSlot.RIGHT_ARM;
                boolean wicker = false;
                try {
                    Object data = ((Object) construct).getClass().getMethod("getConstructData").invoke(construct);
                    Object material = data.getClass().getMethod("getSlotMaterial", ConstructSlot.class).invoke(data, slot);
                    wicker = material == ConstructMaterial.WICKERWOOD;
                } catch (Exception ignored) {
                }
                double x = (left ? -1.0 : 1.0) * (wicker ? 0.38 : 0.53);
                double y = wicker ? 0.2 : 0.23;
                PoseStack copy = mnafix$copyWith(pose, p -> {
                    p.translate(x, y, -0.05);
                    p.scale(0.7f, 0.7f, 0.7f);
                });
                if (left) {
                    mnafix$mainPose = new Matrix4f(copy.last().pose());
                    mnafix$mainNormal = new Matrix3f(copy.last().normal());
                } else {
                    mnafix$offPose = new Matrix4f(copy.last().pose());
                    mnafix$offNormal = new Matrix3f(copy.last().normal());
                }
                if (!mnafix$logged) {
                    mnafix$logged = true;
                    Matrix4f m = copy.last().pose();
                    System.out.println("[heldfix5] capture " + name + " wicker=" + wicker
                        + " m30=" + m.m30() + " m31=" + m.m31() + " m32=" + m.m32()
                        + " m00=" + m.m00() + " m11=" + m.m11());
                }
            } else if ("HAT".equals(name)) {
                ItemStack hat;
                try {
                    Object data = ((Object) construct).getClass().getMethod("getConstructData").invoke(construct);
                    hat = (ItemStack) data.getClass().getMethod("getHat").invoke(data);
                } catch (Exception e) {
                    return;
                }
                if (hat == null || hat.isEmpty()) {
                    mnafix$hatPose = null;
                    mnafix$hatNormal = null;
                    return;
                }
                PoseStack copy = mnafix$copyWith(pose, p -> {
                    p.translate(0.0f, 1.775f, 0.0f);
                    if (hat.getItem() instanceof BlockItem) {
                        p.translate(0.0, -0.05, 0.0);
                        p.scale(0.5f, 0.5f, 0.5f);
                    } else if (hat.getItem() instanceof com.mna.api.entities.construct.ItemConstructPart) {
                        p.translate(0.0, 0.0, 0.125);
                        p.scale(0.5f, 0.5f, 0.5f);
                    } else {
                        p.translate(0.0, -0.125, 0.0);
                        p.mulPose(Axis.XP.rotationDegrees(90.0f));
                        p.scale(0.5f, 0.5f, 0.5f);
                    }
                });
                mnafix$hatPose = new Matrix4f(copy.last().pose());
                mnafix$hatNormal = new Matrix3f(copy.last().normal());
            } else if ("BANNER".equals(name)) {
                ItemStack banner;
                try {
                    Object data = ((Object) construct).getClass().getMethod("getConstructData").invoke(construct);
                    banner = (ItemStack) data.getClass().getMethod("getBanner").invoke(data);
                } catch (Exception e) {
                    return;
                }
                if (banner == null || banner.isEmpty()) {
                    mnafix$bannerPose = null;
                    mnafix$bannerNormal = null;
                    return;
                }
                PoseStack copy = mnafix$copyWith(pose, p -> {
                    p.translate(0.0f, 1.35f, 0.25f);
                    p.mulPose(Axis.YP.rotationDegrees(180.0f));
                    p.scale(1.5f, 1.5f, 1.5f);
                });
                mnafix$bannerPose = new Matrix4f(copy.last().pose());
                mnafix$bannerNormal = new Matrix3f(copy.last().normal());
            }
        } catch (Exception ignored) {
        }
    }

    private void mnafix$replace(Object renderStack, String fieldName, Matrix4f matrix, Matrix3f normal) {
        if (matrix == null) return;
        try {
            Field f = renderStack.getClass().getDeclaredField(fieldName);
            f.setAccessible(true);
            if (f.get(renderStack) == null) return;
            PoseStack fresh = new PoseStack();
            fresh.last().pose().set(matrix);
            if (normal != null) fresh.last().normal().set(normal);
            f.set(renderStack, fresh);
        } catch (Exception ignored) {
        }
    }

    @Inject(method = "renderHeldItems(Lnet/minecraft/client/renderer/MultiBufferSource;)V",
            at = @At("HEAD"), remap = false)
    private void mnafix$applyBoneLocal(MultiBufferSource buffer, CallbackInfo ci) {
        try {
            Field rsf = ConstructRenderer.class.getDeclaredField("renderStack");
            rsf.setAccessible(true);
            Object renderStack = rsf.get(this);
            if (renderStack == null) return;
            mnafix$replace(renderStack, "mainHandStack", mnafix$mainPose, mnafix$mainNormal);
            mnafix$replace(renderStack, "offHandStack", mnafix$offPose, mnafix$offNormal);
            mnafix$replace(renderStack, "hatStack", mnafix$hatPose, mnafix$hatNormal);
            mnafix$replace(renderStack, "bannerStack", mnafix$bannerPose, mnafix$bannerNormal);
        } catch (Exception ignored) {
        } finally {
            // Poses are single-use: never let them survive into the
            // next construct or the next frame.
            mnafix$clearPoses();
        }
    }
}

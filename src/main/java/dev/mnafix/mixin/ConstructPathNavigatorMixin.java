package dev.mnafix.mixin;

import com.mna.entities.constructs.animated.Construct;
import com.mna.entities.constructs.movement.ConstructPathNavigator;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iteration 4 (0.4.0): re-implements the two
 * {@code ConstructPathNavigator} methods whose {@code isInLiquid()} call
 * LC replaced with a soft-link throw. In 1.20.1
 * {@code PathNavigation.isInLiquid()} was exactly
 * {@code mob.isInWaterOrBubble() || mob.isInLava()}, byte-identical to
 * 1.21.1 {@code Entity.isInLiquid()} (verified against both jars), so
 * the live check is substituted and the rest of each method is M&amp;A's
 * original logic verbatim (decoded from the original 1.20.1 jar's SRG
 * bytecode: {@code canUpdatePath} = {@code m_7632_},
 * {@code canMoveDirectly} = {@code m_183431_}).
 *
 * <p>Both are HEAD injects, not overwrites: {@code canUpdatePath}'s
 * non-flying path is just {@code super.canUpdatePath()}, which a plain
 * mixin cannot call (and an invoker for it would recurse into the
 * overwrite), so the inject only cancels in the flying branch and lets
 * the original body run otherwise. {@code canMoveDirectly}'s whole body
 * is the soft-linked branch, so the inject always answers. The
 * {@code construct} field is the navigator's mob, so no parent-class
 * {@code mob} access is needed; {@code isClearForMovementBetween} is
 * re-implemented below from vanilla 1.21.1 bytecode (its
 * {@code @Invoker} does not resolve superclass methods in this lane).
 *
 * <p>{@code canMoveDirectly} is called from
 * {@code PathNavigation.shouldTargetNextNodeInDirection} during path
 * following, so it matters for any construct with an active path, not
 * only flying ones; {@code canUpdatePath} gates path recomputation for
 * flying constructs off the ground.
 */
@Mixin(value = ConstructPathNavigator.class, remap = false)
public abstract class ConstructPathNavigatorMixin {

    @Shadow(remap = false)
    private Construct construct;

    @Inject(method = "canUpdatePath", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$canUpdatePath(CallbackInfoReturnable<Boolean> cir) {
        if (construct.canFly() && !construct.onGround()) {
            if (((PathNavigation) (Object) this).canFloat() && construct.isInLiquid()) {
                cir.setReturnValue(true);
                return;
            }
            cir.setReturnValue(!construct.isPassenger());
        }
        // Otherwise the original body is exactly super.canUpdatePath();
        // do not cancel.
    }

    @Inject(method = "canMoveDirectly", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$canMoveDirectly(Vec3 from, Vec3 to, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(construct.isInLiquid()
            ? mnafix$isClearForMovementBetween(construct, from, to, true)
            : false);
    }

    /**
     * Vanilla 1.21.1 {@code PathNavigation.isClearForMovementBetween},
     * re-implemented from its merged-jar bytecode: clip from {@code
     * from} to {@code to} raised by half the mob's height, block mode
     * COLLIDER, fluid ANY when {@code includeFluids} else NONE; clear
     * when the clip misses. Only public vanilla APIs are used.
     */
    private static boolean mnafix$isClearForMovementBetween(Mob mob, Vec3 from, Vec3 to, boolean includeFluids) {
        Vec3 raisedTo = new Vec3(to.x, to.y + (double) mob.getBbHeight() * 0.5, to.z);
        ClipContext context = new ClipContext(from, raisedTo, ClipContext.Block.COLLIDER,
            includeFluids ? ClipContext.Fluid.ANY : ClipContext.Fluid.NONE, mob);
        return mob.level().clip(context).getType() == HitResult.Type.MISS;
    }
}

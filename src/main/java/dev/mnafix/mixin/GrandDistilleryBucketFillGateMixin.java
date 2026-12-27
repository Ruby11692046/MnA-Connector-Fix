package dev.mnafix.mixin;

import com.aranaira.magichem.block.GrandDistilleryBlock;
import dev.mnafix.RightClickFixes;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * B4 -- bucket fluid vanishes when the tank has less than 1000 mB
 * free, GrandDistillery (guest1, card
 * 0my5drq6i1g040a060q65445i1b3o).
 *
 * <p>Same bug and same fix as {@code BucketFillGateMixin} (which
 * covers Alembic / Distillery). GrandDistillery's {@code use} has
 * extra locals before the fluid handling, so its
 * {@code insertionQuery} stores live in local slot 18 instead of
 * 15; it therefore needs its own mixin class.
 *
 * <p>Injection method (revised 2026-12-27, same reason as
 * {@code BucketFillGateMixin}): the previous version used
 * {@code @ModifyVariable(method = USE, at = @At("STORE"), index = 18,
 * ordinal = 0/1/2)}, which cannot work -- in Mixin 0.16.4+mixin.0.8.7
 * the {@code ordinal} of {@code @ModifyVariable} selects the N-th
 * live local <em>of the handler's type</em> at the store point, not
 * the N-th store of the indexed slot (and {@code index} is ignored
 * once {@code ordinal} is set). The four {@code insertionQuery}
 * declarations share slot 18 in disjoint scopes, so at every store
 * the only live {@code int} local is {@code insertionQuery} itself
 * (per-type ordinal 0 at all four stores); {@code ordinal = 1} and
 * {@code 2} can never match. This version uses {@code @Redirect} on
 * the {@code IFluidHandler.fill} SIMULATE calls instead. Verified
 * against the LC-converted bytecode, the eight {@code fill} calls in
 * {@code use} are, in order, SIMULATE water (0), EXECUTE water (1),
 * SIMULATE lava (2), EXECUTE lava (3), SIMULATE milk (4), EXECUTE
 * milk (5), SIMULATE generic (6), EXECUTE generic (7). Only
 * ordinals 0, 2, 4 are redirected; the generic SIMULATE (6) and
 * every EXECUTE are untouched. Each redirect re-runs the SIMULATE
 * (side-effect free) and gates its result (see
 * {@link RightClickFixes#gateBucketSimulate}).
 *
 * <p>Method names are the Mojang names ({@code use}), remap = false.
 * SRG names are NOT used (see {@code MateriaJarVesselQuadMixin}).
 * Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Pseudo
@Mixin(value = GrandDistilleryBlock.class, remap = false)
public abstract class GrandDistilleryBucketFillGateMixin {

    private static final String USE =
            "use(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;";
    private static final String FILL =
            "Lnet/neoforged/neoforge/fluids/capability/IFluidHandler;fill(Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)I";

    @Redirect(method = USE, at = @At(value = "INVOKE", target = FILL, ordinal = 0), remap = false)
    private int mnafix$gateWaterBucketFill(IFluidHandler handler, FluidStack stack, IFluidHandler.FluidAction action) {
        return RightClickFixes.gateBucketSimulate(handler.fill(stack, action), 1000);
    }

    @Redirect(method = USE, at = @At(value = "INVOKE", target = FILL, ordinal = 2), remap = false)
    private int mnafix$gateLavaBucketFill(IFluidHandler handler, FluidStack stack, IFluidHandler.FluidAction action) {
        return RightClickFixes.gateBucketSimulate(handler.fill(stack, action), 1000);
    }

    @Redirect(method = USE, at = @At(value = "INVOKE", target = FILL, ordinal = 4), remap = false)
    private int mnafix$gateMilkBucketFill(IFluidHandler handler, FluidStack stack, IFluidHandler.FluidAction action) {
        return RightClickFixes.gateBucketSimulate(handler.fill(stack, action), 1000);
    }
}

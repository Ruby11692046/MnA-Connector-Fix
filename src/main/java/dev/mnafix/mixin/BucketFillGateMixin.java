package dev.mnafix.mixin;

import com.aranaira.magichem.block.AlembicBlock;
import com.aranaira.magichem.block.DistilleryBlock;
import dev.mnafix.RightClickFixes;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * B4 -- bucket fluid vanishes when the tank has less than 1000 mB
 * free, Alembic / Distillery (guest1, card
 * 0my5drq6i1g040a060q65445i1b3o).
 *
 * <p>Original (magichem 0.5.2 source, both files' {@code use}):
 * the water / lava / milk bucket branches test
 * {@code insertionQuery > 0} and then fill the full 1000 mB and hand
 * back an empty bucket. When the tank has less than 1000 mB free,
 * the fill only accepts the free part and the rest of the bucket
 * vanishes. The correct pattern is the one AlchemicalNexus /
 * PrimeAggregator use for slurry buckets:
 * {@code insertionQuery == 1000} -- only accept the bucket when the
 * whole 1000 mB fits, otherwise leave the bucket untouched (the
 * player can try again when there is room).
 *
 * <p>Fix: gate the three bucket-branch SIMULATE fills to
 * all-or-nothing (see {@link RightClickFixes#gateBucketSimulate}).
 * The generic-container branch is NOT gated: it drains only
 * {@code insertionQuery} from the item, so a partial fill there is
 * correct and must keep working.
 *
 * <p>Injection method (revised 2026-12-27, after the 0.15.0
 * candidate boot failure): the previous version used
 * {@code @ModifyVariable(method = USE, at = @At("STORE"), index = 15,
 * ordinal = 0/1/2)}. That failed at boot with
 * {@code mnafix$gateLavaBucketFill ... (0/1) succeeded. Scanned 0
 * target(s)} even though the LC-converted classes contain the four
 * {@code istore 15} stores and a full LocalVariableTable. Root cause,
 * confirmed against the Mixin 0.16.4+mixin.0.8.7 bytecode
 * ({@code ModifyVariableInjector} /
 * {@code LocalVariableDiscriminator} / {@code BeforeLoadLocal}): the
 * {@code ordinal} of {@code @ModifyVariable} is NOT the N-th store of
 * the indexed slot. When {@code ordinal} is set, {@code index} is
 * ignored for matching; the ordinal selects the N-th live local
 * <em>of the handler's type</em> at the store point (per-type ordinal
 * from the LVT), and the injection-point ordinal then counts matching
 * stores. The four {@code insertionQuery} declarations share slot 15
 * in disjoint scopes, so at every store the only live {@code int}
 * local is {@code insertionQuery} itself -- its per-type ordinal is 0
 * at all four stores. Hence {@code ordinal = 0} (water) can match
 * while {@code ordinal = 1} (lava) and {@code ordinal = 2} (milk)
 * can never match. Method name / descriptor / LVT presence were all
 * verified identical between the LC cache jar and the shipped jar, so
 * the failure is in the discriminator semantics, not in the target
 * classes.
 *
 * <p>This version therefore uses {@code @Redirect} on the
 * {@code IFluidHandler.fill} SIMULATE calls instead. INVOKE ordinals
 * count matching invocations in source order, which is robust:
 * verified against the LC-converted bytecode of both classes, the
 * eight {@code fill} calls in {@code use} are, in order, SIMULATE
 * water (0), EXECUTE water (1), SIMULATE lava (2), EXECUTE lava (3),
 * SIMULATE milk (4), EXECUTE milk (5), SIMULATE generic (6),
 * EXECUTE generic (7). Only ordinals 0, 2, 4 are redirected; the
 * generic SIMULATE (6) and every EXECUTE are untouched. Each
 * redirect re-runs the SIMULATE (side-effect free) and gates its
 * result, so the downstream {@code insertionQuery > 0} check and the
 * EXECUTE fill keep their original behaviour for the accepted case.
 *
 * <p>Method names are the Mojang names ({@code use}), remap = false,
 * following the 45rrm2 / Tier precedents. SRG names are NOT used
 * (see {@code MateriaJarVesselQuadMixin}). Register in the common
 * {@code mixins} list of {@code legacyconnector.mnafix.mixins.json}.
 */
@Pseudo
@Mixin(value = {AlembicBlock.class, DistilleryBlock.class}, remap = false)
public abstract class BucketFillGateMixin {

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

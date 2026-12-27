package dev.mnafix.mixin;

import com.aranaira.magichem.block.AcidBasinRouterBlock;
import com.aranaira.magichem.block.entity.AcidBasinBlockEntity;
import dev.mnafix.RightClickFixes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import legacyconnector.v1_20_1.Caps1201;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.ForgeCapabilities;
import legacyconnector.v1_20_1.net.minecraftforge.common.util.LazyOptional;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * B4 (MAIN_TANK water / lava) + B5 (MAIN_TANK generic-container
 * extraction) for AcidBasinRouterBlock (guest1, card
 * 0my5drq6i1g040a060q65445i1b3o).
 *
 * <p>B4 -- original (magichem 0.5.2 source, {@code use}, MAIN_TANK
 * branch): the water / lava bucket branches test
 * {@code insertionQuery > 0} and then fill the full 1000 mB and hand
 * back an empty bucket, so a tank with less than 1000 mB free eats
 * the rest of the bucket. Same fix as {@code BucketFillGateMixin}:
 * gate the two bucket-branch SIMULATE fills to all-or-nothing. There
 * is no milk branch here (milk falls into the generic branch, which
 * drains only what fits and is correct), so only the water and lava
 * SIMULATEs are gated; the generic SIMULATE and every EXECUTE are
 * untouched.
 *
 * <p>B4 injection method (revised 2026-12-27, same reason as
 * {@code BucketFillGateMixin}): the previous version used
 * {@code @ModifyVariable(method = USE, at = @At("STORE"), index = 17,
 * ordinal = 0/1)}, which cannot work -- in Mixin 0.16.4+mixin.0.8.7
 * the {@code ordinal} of {@code @ModifyVariable} selects the N-th
 * live local <em>of the handler's type</em> at the store point, not
 * the N-th store of the indexed slot (and {@code index} is ignored
 * once {@code ordinal} is set). The {@code insertionQuery}
 * declarations share slot 17 in disjoint scopes, so at every store
 * the only live {@code int} local is {@code insertionQuery} itself
 * (per-type ordinal 0 at all stores); {@code ordinal = 1} can never
 * match (this is what failed the 0.15.0 candidate boot at
 * {@code mnafix$gateLavaBucketFill} with "Scanned 0 target(s)").
 * This version uses {@code @Redirect} on the
 * {@code IFluidHandler.fill} SIMULATE calls instead. Verified
 * against the LC-converted bytecode, the six {@code fill} calls in
 * {@code use} are, in order, SIMULATE water (0), EXECUTE water (1),
 * SIMULATE lava (2), EXECUTE lava (3), SIMULATE generic (4),
 * EXECUTE generic (5). Only ordinals 0 and 2 are redirected; each
 * redirect re-runs the SIMULATE (side-effect free) and gates its
 * result (see {@link RightClickFixes#gateBucketSimulate}).
 *
 * <p>B5 -- original (same method, MAIN_TANK generic-container
 * extraction): the code drains the tank by the container's full
 * capacity and only then fills the container, so whatever does not
 * fit in the container vanishes:
 * {@code basin.drainFromTank(TANK_INPUT, iCap.getTankCapacity(0), EXECUTE);
 * iCap.fill(extractionQuery, EXECUTE);}. The OUTPUT side of the same
 * method does it correctly (fill first, drain only
 * {@code actualFill}). Fix: redirect the MAIN_TANK extraction drain
 * (the 4th {@code drainFromTank} call in {@code use}, ordinal 3) and
 * drain only what the container accepts -- re-simulate the fill
 * (side-effect free, same inputs as the original SIMULATE) and drain
 * exactly that amount, after which the original
 * {@code iCap.fill(extractionQuery, EXECUTE)} fills the same amount.
 * The OUTPUT side, the bucket branches and the SIMULATE drains are
 * not redirected.
 *
 * <p>Method names are the Mojang names ({@code use}), remap = false,
 * following the 45rrm2 / Tier precedents. SRG names are NOT used
 * (see {@code MateriaJarVesselQuadMixin}). Register in the common
 * {@code mixins} list of {@code legacyconnector.mnafix.mixins.json}.
 */
@Pseudo
@Mixin(value = AcidBasinRouterBlock.class, remap = false)
public abstract class AcidBasinRouterFluidMixin {

    private static final String USE =
            "use(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;";
    private static final String FILL =
            "Lnet/neoforged/neoforge/fluids/capability/IFluidHandler;fill(Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)I";
    private static final String DRAIN_FROM_TANK =
            "Lcom/aranaira/magichem/block/entity/AcidBasinBlockEntity;drainFromTank(IILnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)Lnet/neoforged/neoforge/fluids/FluidStack;";

    @Redirect(method = USE, at = @At(value = "INVOKE", target = FILL, ordinal = 0), remap = false)
    private int mnafix$gateWaterBucketFill(IFluidHandler handler, FluidStack stack, IFluidHandler.FluidAction action) {
        return RightClickFixes.gateBucketSimulate(handler.fill(stack, action), 1000);
    }

    @Redirect(method = USE, at = @At(value = "INVOKE", target = FILL, ordinal = 2), remap = false)
    private int mnafix$gateLavaBucketFill(IFluidHandler handler, FluidStack stack, IFluidHandler.FluidAction action) {
        return RightClickFixes.gateBucketSimulate(handler.fill(stack, action), 1000);
    }

    @Redirect(method = USE,
            at = @At(value = "INVOKE", target = DRAIN_FROM_TANK, ordinal = 3),
            remap = false)
    private FluidStack mnafix$drainOnlyWhatFits(AcidBasinBlockEntity basin, int tank, int maxDrain,
            IFluidHandler.FluidAction action,
            BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, InteractionHand pHand,
            BlockHitResult pHit) {
        ItemStack hand = pPlayer.getItemInHand(pHand);
        LazyOptional<IFluidHandlerItem> cap = Caps1201.getCapability(hand, ForgeCapabilities.FLUID_HANDLER_ITEM);
        if (cap.isPresent()) {
            IFluidHandlerItem iCap = cap.resolve().get();
            FluidStack sim = basin.drainFromTank(tank, iCap.getTankCapacity(0),
                    IFluidHandler.FluidAction.SIMULATE);
            int fits = iCap.fill(sim, IFluidHandler.FluidAction.SIMULATE);
            return basin.drainFromTank(tank, fits, IFluidHandler.FluidAction.EXECUTE);
        }
        return basin.drainFromTank(tank, maxDrain, action);
    }
}

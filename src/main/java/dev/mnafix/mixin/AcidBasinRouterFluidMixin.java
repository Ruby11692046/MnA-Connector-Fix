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
import org.spongepowered.asm.mixin.injection.ModifyVariable;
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
 * gate the two bucket-branch stores of {@code insertionQuery} to
 * all-or-nothing. There is no milk branch here (milk falls into the
 * generic branch, which drains only what fits and is correct), so
 * only ordinals 0 (water) and 1 (lava) are gated; the generic store
 * (ordinal 2) and the extraction re-assignment (ordinal 3) are
 * untouched. Verified against magichem-0.5.2.jar bytecode: the
 * slot-17 stores are water (406), lava (499), generic (570),
 * extraction (713), item-insert (868), in that order.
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
    private static final String DRAIN_FROM_TANK =
            "Lcom/aranaira/magichem/block/entity/AcidBasinBlockEntity;drainFromTank(IILnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)Lnet/neoforged/neoforge/fluids/FluidStack;";

    @ModifyVariable(method = USE, at = @At("STORE"), index = 17, ordinal = 0, remap = false)
    private int mnafix$gateWaterBucketFill(int insertionQuery) {
        return RightClickFixes.gateBucketSimulate(insertionQuery, 1000);
    }

    @ModifyVariable(method = USE, at = @At("STORE"), index = 17, ordinal = 1, remap = false)
    private int mnafix$gateLavaBucketFill(int insertionQuery) {
        return RightClickFixes.gateBucketSimulate(insertionQuery, 1000);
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

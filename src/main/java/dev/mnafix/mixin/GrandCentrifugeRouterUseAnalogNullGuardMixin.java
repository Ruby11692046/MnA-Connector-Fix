package dev.mnafix.mixin;

import com.aranaira.magichem.block.GrandCentrifugeRouterBlock;
import com.aranaira.magichem.block.entity.routers.GrandCentrifugeRouterBlockEntity;
import com.aranaira.magichem.block.entity.GrandCentrifugeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Orphan-router guard for GrandCentrifugeRouterBlock (see README).
 *
 * <p>Original (magichem-0.5.2.jar, source + javap -p, SHA-256 391ff5d6...):
 * {@code use} ({@code m_6227_}) dereferences {@code getMaster()} with no
 * null check, so right-clicking an orphan router throws NPE. This mixin
 * cancels at HEAD when the router at the clicked position has no master and
 * returns {@link InteractionResult#PASS} (no GUI, no mechanism, no swing --
 * the swing is cosmetic and is skipped with the rest of the body).
 * {@code getAnalogOutputSignal} ({@code m_6782_}) likewise calls
 * {@code getMaster().getBlockState()} with no null check, so a
 * comparator reading an orphan router throws NPE. The analog handler
 * below cancels at HEAD and returns 0 (no signal is the orphan's
 * natural state).

 * <p>Guard condition (changed 2026-12-16, card
 * 0mxpew1gx1o5e296u0z2e5w3g0o6c): do NOT call {@code getMaster()} here.
 * Magichem's {@code getMaster()} turns the router itself to AIR (no drop)
 * when the master cannot be resolved, so the previous
 * {@code router.getMaster() == null} check made right-clicking (or a
 * comparator reading) an unconnected router delete it. Instead this
 * guard reads the cached {@code master} field through
 * {@code GrandCentrifugeRouterMasterAccessor} and, when that is null, checks
 * whether {@code masterPos} still points at a GrandCentrifugeBlockEntity block entity
 * (the re-discovery case {@code getMaster()} would have resolved).
 * Only when neither holds is the router treated as orphaned and the
 * call cancelled, leaving the block in place. When a master exists
 * the original body runs unchanged. Method names are the SRG names in
 * the 0.5.2 class file, remap = false. Register in the common
 * {@code mixins} list of {@code legacyconnector.mnafix.mixins.json}
 * (the guard already is; the accessor must be added, see README).
 */
@Mixin(value = GrandCentrifugeRouterBlock.class, remap = false)
public abstract class GrandCentrifugeRouterUseAnalogNullGuardMixin {

    @Inject(method = "use(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardOrphanUse(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, InteractionHand pHand, BlockHitResult pHit, CallbackInfoReturnable<InteractionResult> cir) {
        if (pLevel.getBlockEntity(pPos) instanceof GrandCentrifugeRouterBlockEntity router
                && ((GrandCentrifugeRouterMasterAccessor) router).mnafix$getCachedMaster() == null
                && !(router.getMasterPos() != null
                        && pLevel.getBlockEntity(router.getMasterPos()) instanceof GrandCentrifugeBlockEntity)) {
            cir.setReturnValue(InteractionResult.PASS);
            cir.cancel();
        }
    }

    @Inject(method = "getAnalogOutputSignal(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)I", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardOrphanAnalog(BlockState pState, Level pLevel, BlockPos pPos, CallbackInfoReturnable<Integer> cir) {
        if (pLevel.getBlockEntity(pPos) instanceof GrandCentrifugeRouterBlockEntity router
                && ((GrandCentrifugeRouterMasterAccessor) router).mnafix$getCachedMaster() == null
                && !(router.getMasterPos() != null
                        && pLevel.getBlockEntity(router.getMasterPos()) instanceof GrandCentrifugeBlockEntity)) {
            cir.setReturnValue(0);
            cir.cancel();
        }
    }

}

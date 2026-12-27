package dev.mnafix.mixin;

import com.aranaira.magichem.block.BaseActuatorRouterBlock;
import com.aranaira.magichem.block.entity.routers.BaseActuatorRouterBlockEntity;
import dev.mnafix.RouterMasterRefresh;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Orphan-router guard for BaseActuatorRouterBlock (see README).
 *
 * <p>Original (magichem-0.5.2.jar, source + javap -p, SHA-256 391ff5d6...):
 * {@code use} ({@code m_6227_}) dereferences {@code getMaster()} with no
 * null check, so right-clicking an orphan router throws NPE. This mixin
 * cancels at HEAD when the router at the clicked position has no master and
 * returns {@link InteractionResult#PASS} (no GUI, no mechanism, no swing --
 * the swing is cosmetic and is skipped with the rest of the body).

 * <p>Guard condition (changed 2026-12-16, card
 * 0mxpew1gx1o5e296u0z2e5w3g0o6c): do NOT call {@code getMaster()} here.
 * Magichem's {@code getMaster()} turns the router itself to AIR (no drop)
 * when the master cannot be resolved, so the previous
 * {@code router.getMaster() == null} check made right-clicking (or a
 * comparator reading) an unconnected router delete it. Instead this
 * guard reads the cached {@code master} field through
 * {@code BaseActuatorRouterMasterAccessor} and, when that is null, checks
 * whether {@code masterPos} still points at a BlockEntity block entity
 * (the re-discovery case {@code getMaster()} would have resolved).
 * Only when neither holds is the router treated as orphaned and the
 * call cancelled, leaving the block in place. When a master exists
 * the original body runs unchanged. Method names are the SRG names in
 * the 0.5.2 class file, remap = false. Register in the common
 * {@code mixins} list of {@code legacyconnector.mnafix.mixins.json}
 * (the guard already is; the accessor must be added, see README).
 *
 * <p>Guard condition (changed 2026-12-27, card 0my5drq6i, B6 click1):
 * the cached {@code master} may be a stale non-null reference after the
 * master was destroyed -- the StaleRefresh mixin only clears it inside
 * {@code getMaster()}, which runs after this guard. The old
 * {@code cachedMaster == null} test therefore let the call through, and
 * the original body threw NPE at {@code master.getBlockState()} after
 * {@code getMaster()} had already removed the router (Family B
 * self-delete). The orphan test is now stale-aware (see
 * {@code mnafix$isOrphan}), and for a confirmed orphan this guard
 * replicates the self-delete {@code getMaster()} would have performed
 * (setBlock AIR, flags 3), but only when {@code masterPos} is set and
 * its chunk is loaded, so a never-connected router or one whose master
 * chunk is merely unloaded is left in place.
 */
@Mixin(value = BaseActuatorRouterBlock.class, remap = false)
public abstract class BaseActuatorRouterUseNullGuardMixin {

    @Inject(method = "use(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardOrphanUse(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, InteractionHand pHand, BlockHitResult pHit, CallbackInfoReturnable<InteractionResult> cir) {
        if (pLevel.getBlockEntity(pPos) instanceof BaseActuatorRouterBlockEntity router
                && mnafix$isOrphan(pLevel, router)) {
            BlockPos masterPos = router.getMasterPos();
            if (masterPos != null && pLevel.isLoaded(masterPos)) {
                pLevel.setBlock(pPos, Blocks.AIR.defaultBlockState(), 3);
            }
            cir.setReturnValue(InteractionResult.PASS);
            cir.cancel();
        }
    }

    /**
     * Stale-aware orphan test: a null cache, or a cached master that
     * {@link RouterMasterRefresh#isStale} reports as removed/replaced,
     * counts as unusable. A live master at {@code masterPos} (the
     * re-discovery case {@code getMaster()} would have resolved) still
     * lets the original body run. The master type check stays the
     * pre-existing {@code instanceof BlockEntity}: the base actuator
     * router's master field is typed as a plain BlockEntity.
     */
    private static boolean mnafix$isOrphan(Level level, BaseActuatorRouterBlockEntity router) {
        BlockEntity cached =
                ((BaseActuatorRouterMasterAccessor) router).mnafix$getCachedMaster();
        boolean cacheUnusable = cached == null
                || RouterMasterRefresh.isStale(level, router.getMasterPos(), cached);
        return cacheUnusable
                && !(router.getMasterPos() != null
                        && level.getBlockEntity(router.getMasterPos()) instanceof BlockEntity);
    }

}

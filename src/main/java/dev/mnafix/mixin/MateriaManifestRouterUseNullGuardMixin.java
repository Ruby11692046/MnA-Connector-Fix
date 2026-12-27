package dev.mnafix.mixin;

import com.aranaira.magichem.block.MateriaManifestRouterBlock;
import com.aranaira.magichem.block.entity.routers.MateriaManifestRouterBlockEntity;
import com.aranaira.magichem.block.entity.MateriaManifestBlockEntity;
import dev.mnafix.RouterMasterRefresh;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Orphan-router guard for MateriaManifestRouterBlock (see README).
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
 * {@code MateriaManifestRouterMasterAccessor} and, when that is null, checks
 * whether {@code masterPos} still points at a MateriaManifestBlockEntity block entity
 * (the re-discovery case {@code getMaster()} would have resolved).
 * Only when neither holds is the router treated as orphaned and the
 * call cancelled, leaving the block in place. When a master exists
 * the original body runs unchanged. Method names are the SRG names in
 * the 0.5.2 class file, remap = false. Register in the common
 * {@code mixins} list of {@code legacyconnector.mnafix.mixins.json}
 * (the guard already is; the accessor must be added, see README).
 *
 * <p>Self-delete (changed 2026-12-27, card 0my5drq6i, B6 click1): this
 * router is Family B -- {@code getMaster()} removes the router itself
 * (setBlock AIR) when the master cannot be resolved. The stale-aware
 * guard already prevented the NPE, but by cancelling before
 * {@code getMaster()} ran it also prevented the self-delete, so the
 * orphan router stayed in place (B6 click1 FAIL: expected AIR). For a
 * confirmed orphan the guard now replicates the self-delete (setBlock
 * AIR, flags 3), but only when {@code masterPos} is set and its chunk
 * is loaded, so a never-connected router or one whose master chunk is
 * merely unloaded is left in place.
 */
@Mixin(value = MateriaManifestRouterBlock.class, remap = false)
public abstract class MateriaManifestRouterUseNullGuardMixin {

    @Inject(method = "use(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardOrphanUse(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, InteractionHand pHand, BlockHitResult pHit, CallbackInfoReturnable<InteractionResult> cir) {
        if (pLevel.getBlockEntity(pPos) instanceof MateriaManifestRouterBlockEntity router
                && mnafix$cachedMasterUnusable(pLevel, router)
                && !(router.getMasterPos() != null
                        && pLevel.getBlockEntity(router.getMasterPos()) instanceof MateriaManifestBlockEntity)) {
            BlockPos masterPos = router.getMasterPos();
            if (masterPos != null && pLevel.isLoaded(masterPos)) {
                pLevel.setBlock(pPos, Blocks.AIR.defaultBlockState(), 3);
            }
            cir.setReturnValue(InteractionResult.PASS);
            cir.cancel();
        }
    }

    /** Cached master absent or stale (removed/replaced at masterPos). */
    private static boolean mnafix$cachedMasterUnusable(Level level,
            MateriaManifestRouterBlockEntity router) {
        MateriaManifestBlockEntity cached =
                ((MateriaManifestRouterMasterAccessor) router).mnafix$getCachedMaster();
        return cached == null
                || RouterMasterRefresh.isStale(level, router.getMasterPos(), cached);
    }
}

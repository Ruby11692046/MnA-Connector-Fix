package dev.mnafix;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Stale-master refresh for Magichem router BlockEntities (card
 * {@code 0mxyontax022r210a4m0a2m1j2m1f}).
 *
 * <p>Magichem 0.5.2 {@code getMaster()} only re-resolves when {@code master}
 * is null (Family B) or {@code master == null || masterPos == null}
 * (Family A). A cached non-null {@code master} is returned forever, even
 * after the master BlockEntity was removed or replaced at the same
 * position. This helper detects that staleness so a mixin can clear the
 * cache ({@code master = null}, {@code masterPos} kept) and let the
 * existing lazy-resolution logic pick up the live BlockEntity.
 *
 * <p>Decision rule (see {@link #shouldInvalidate} truth table):
 * invalidate only when the master chunk is loaded and the cached master
 * is removed or is no longer the BlockEntity at {@code masterPos}.
 * The {@code isLoaded} guard is essential: with an unloaded master chunk
 * {@code getBlockEntity} returns null, and invalidating then would push
 * Family B {@code getMaster()} into its self-delete branch
 * ({@code level.setBlock(routerPos, AIR)}) by mistake.
 */
public final class RouterMasterRefresh {

    private RouterMasterRefresh() {
    }

    /**
     * Pure decision table, unit-testable without Minecraft types.
     *
     * @param loaded       {@code level.isLoaded(masterPos)}
     * @param removed      {@code master.isRemoved()}
     * @param sameInstance {@code level.getBlockEntity(masterPos) == master}
     * @return true iff the cached master must be invalidated
     */
    public static boolean shouldInvalidate(boolean loaded, boolean removed, boolean sameInstance) {
        return loaded && (removed || !sameInstance);
    }

    /**
     * Returns true iff the cached {@code master} is stale and must be
     * cleared. Returns false (leave the existing logic alone) when the
     * cache is empty, the position/level is unknown, or the master chunk
     * is not loaded.
     */
    public static boolean isStale(Level level, BlockPos masterPos, BlockEntity master) {
        if (master == null || masterPos == null || level == null) {
            return false;
        }
        return shouldInvalidate(level.isLoaded(masterPos), master.isRemoved(),
                level.getBlockEntity(masterPos) == master);
    }
}

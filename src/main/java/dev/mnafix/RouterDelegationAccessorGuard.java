package dev.mnafix;

/**
 * Pure orphan-decision logic for the accessor-based delegation null
 * guard (card 0mxq2d2qw3e6c193m5e2y5t05605i). No Minecraft types, so the
 * truth table is unit-tested by RouterDelegationAccessorGuardTest.
 *
 * <p>The mixin-side lookup (cached master via
 * {@code mnafix$getCachedMaster()}, {@code getMasterPos()},
 * {@code Level#getBlockEntity(masterPos)} re-resolution) stays in each
 * mixin file's {@code mnafix$isDelegationOrphaned()}; this class only
 * answers the decision, so the guard never calls {@code getMaster()}
 * and therefore never fires the orphan self-delete
 * ({@code level.setBlock(pos, AIR, 3)}).
 */
public final class RouterDelegationAccessorGuard {

    private RouterDelegationAccessorGuard() {
    }

    /**
     * True when the router is orphaned and the delegating method must
     * not run its body.
     *
     * @param cachedMasterNull true when the accessor
     *        {@code mnafix$getCachedMaster()} returned null
     * @param masterPosNull true when {@code getMasterPos()} is null
     * @param masterPosResolves true when the block entity at masterPos
     *        is the expected master (typed routers: {@code instanceof
     *        <Master>BlockEntity}; actuators: any block entity, since
     *        their {@code getMaster()} resolves without a type check)
     * @return false when a cached master exists (connected, run the
     *         body); true when there is no cached master and either no
     *         masterPos or nothing resolvable at masterPos; false when
     *         a master resolves at masterPos (the original body will
     *         re-resolve it through its own {@code getMaster()} call)
     */
    public static boolean isOrphaned(boolean cachedMasterNull,
            boolean masterPosNull, boolean masterPosResolves) {
        return isOrphaned(cachedMasterNull, false, masterPosNull, masterPosResolves);
    }

    /**
     * Stale-aware form (card 0my21oncr5f0m3m1b2s6k400p6842). A cached
     * master that RouterMasterRefresh.isStale() reports as removed or
     * replaced at masterPos (loaded chunk only; unloaded chunks never
     * report stale) must not count as connected: treat it exactly like
     * an empty cache, so a live same-type replacement still resolves
     * (the original body re-resolves it after the getMaster() HEAD
     * refresh clears the cache), while a removed/wrong-type master is
     * orphaned and the guard cancels before the original body can
     * checkcast or self-delete the router.
     */
    public static boolean isOrphaned(boolean cachedMasterNull, boolean cachedMasterStale,
            boolean masterPosNull, boolean masterPosResolves) {
        if (!cachedMasterNull && !cachedMasterStale) {
            return false;
        }
        if (masterPosNull) {
            return true;
        }
        return !masterPosResolves;
    }
}

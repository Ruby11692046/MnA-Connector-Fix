package dev.mnafix;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Bookkeeping for the load() (0,0,0)-residue guard (see README).
 *
 * <p>The load() handlers arm an instance at method HEAD by recording
 * whether the tag being loaded contains the {@code "masterPos"} key, and
 * disarm it at method TAIL (restoring {@code masterPos} to null iff the
 * key was absent). The map is identity-based: two different router
 * BlockEntities never share an entry, even if they are equal by value.
 *
 * <p>HEAD always overwrites the recorded value for the instance, so a
 * stale entry left behind by a load() that threw before TAIL can never
 * affect a later load: the later HEAD replaces it with the fresh
 * contains() answer before its TAIL reads it. Entries are removed on
 * disarm, so no entry is left behind on the normal path.
 */
public final class RouterLoadGuard {

    private static final Map<Object, Boolean> HAS_MASTER_POS_KEY =
            Collections.synchronizedMap(new IdentityHashMap<>());

    private RouterLoadGuard() {
    }

    /** Record whether the tag of the load() now starting has the key. */
    public static void noteHasMasterPosKey(Object self, boolean hasKey) {
        HAS_MASTER_POS_KEY.put(self, hasKey);
    }

    /**
     * Returns true iff the load() now finishing had no
     * {@code "masterPos"} key (the caller then restores masterPos to
     * null). Always removes the entry. Returns false when nothing was
     * recorded (defensive: a TAIL without a HEAD never restores).
     */
    public static boolean restoreNullIfKeyAbsent(Object self) {
        Boolean hasKey = HAS_MASTER_POS_KEY.remove(self);
        return hasKey != null && !hasKey;
    }

    public static boolean isNoted(Object self) {
        return HAS_MASTER_POS_KEY.containsKey(self);
    }
}

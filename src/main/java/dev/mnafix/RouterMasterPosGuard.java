package dev.mnafix;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Bookkeeping for the AcidBasin-type masterPos null guard (see README).
 *
 * <p>Mixin handlers arm an instance at method HEAD when its {@code masterPos}
 * is null (the handler then temporarily substitutes {@code BlockPos.ZERO} so
 * the original body runs without NPE) and disarm it at method TAIL / RETURN
 * (removing the {@code "masterPos"} key the original body just wrote and
 * restoring {@code masterPos} to null). The set is identity-based and
 * weak-keyed in spirit: entries are removed on disarm, and an instance is
 * only ever in the set between its own HEAD and TAIL/RETURN on the same
 * server thread. No entry is left behind on the normal path.
 */
public final class RouterMasterPosGuard {

    private static final Set<Object> ARMED =
            Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));

    private RouterMasterPosGuard() {
    }

    public static void arm(Object self) {
        ARMED.add(self);
    }

    /** Returns true iff this instance was armed (i.e. its masterPos was null). */
    public static boolean disarm(Object self) {
        return ARMED.remove(self);
    }

    public static boolean isArmed(Object self) {
        return ARMED.contains(self);
    }
}

package dev.mnafix;

import com.mna.api.affinity.Affinity;

import java.util.HashMap;
import java.util.Map;

/**
 * Pure helper for {@code EldrinCapacitorSetChangedMixin}: decides whether
 * the capacitor's power map changed between a HEAD snapshot and the
 * RETURN state, so the mixin only calls {@code setChanged()} on a real
 * change. Kept free of Minecraft / Mixin types so it is unit-testable
 * with plain javac/java.
 */
public final class EldrinCapacitorSetChanged {

    private EldrinCapacitorSetChanged() {
    }

    /**
     * Returns true when {@code after} differs from the {@code before}
     * snapshot: a different affinity set, or any affinity whose stored
     * float value differs (including a null-vs-value change).
     * A null snapshot counts as changed only when {@code after} is
     * non-null and non-empty; identical maps (including two empty maps)
     * return false.
     */
    public static boolean powerChanged(Map<Affinity, Float> before, Map<Affinity, Float> after) {
        if (before == null) {
            return after != null && !after.isEmpty();
        }
        if (after == null) {
            return !before.isEmpty();
        }
        if (before.size() != after.size()) {
            return true;
        }
        for (Map.Entry<Affinity, Float> e : before.entrySet()) {
            Float afterValue = after.get(e.getKey());
            if (afterValue == null || !afterValue.equals(e.getValue())) {
                return true;
            }
        }
        return false;
    }

    /** Defensive copy helper used by the mixin snapshot path. */
    public static HashMap<Affinity, Float> copyOf(Map<Affinity, Float> power) {
        return power == null ? new HashMap<>() : new HashMap<>(power);
    }
}

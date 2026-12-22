package dev.mnafix;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Iteration 10 (0.9.0): bridge for the 1.20.1
 * {@code Item.getUseDuration(ItemStack)} override that Legacy
 * Connector does not forward to the 1.21.1
 * {@code Item.getUseDuration(ItemStack, LivingEntity)} entry point.
 *
 * <p>Measured on the translated M&amp;A jar: 109 of 927 mna items
 * declare a positive legacy duration (manaweaver wands 999999,
 * grimoires / book of rote / mana gems / rings 9999, stone runes
 * 99999, dowsing rod 999999, hellfire trident 72000, healing
 * poultice 20, ...) while the 1.21.1 entry point returns 0 for
 * every one of them. With duration 0, {@code startUsingItem}
 * finishes in the same tick: {@code onUseTick} never runs (no
 * manaweave points, no sparkle particles, no mana drain) and
 * {@code releaseUsing} fires immediately with nothing drawn --
 * exactly the user's report (a use motion, no effects, no
 * Manaweaving). Items whose 1.21.1 duration comes from a vanilla
 * superclass override (BoundBow via BowItem, 72000) are unaffected.
 *
 * <p>The lookup is reflective because the legacy method does not
 * exist on the 1.21.1 {@code Item} class; it only exists on
 * translated legacy item classes. Results (including "no such
 * method") are cached per item class.
 */
public final class LegacyUseDuration {
    private static final Map<Class<?>, Method> CACHE = new ConcurrentHashMap<>();
    private static final Method NONE;

    static {
        Method none;
        try {
            none = LegacyUseDuration.class.getDeclaredMethod("noneMarker");
        } catch (NoSuchMethodException e) {
            throw new AssertionError(e);
        }
        NONE = none;
    }

    @SuppressWarnings("unused")
    private static void noneMarker() {
    }

    private LegacyUseDuration() {
    }

    /**
     * The legacy 1-arg use duration for this stack, or 0 when the
     * item class declares no legacy override (or it returns 0).
     */
    public static int legacyDuration(Item item, ItemStack stack) {
        Method m = CACHE.computeIfAbsent(item.getClass(), cls -> {
            try {
                return cls.getMethod("getUseDuration", ItemStack.class);
            } catch (NoSuchMethodException e) {
                return NONE;
            }
        });
        if (m == NONE) {
            return 0;
        }
        try {
            Object v = m.invoke(item, stack);
            return v instanceof Integer i ? i : 0;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return 0;
        }
    }
}

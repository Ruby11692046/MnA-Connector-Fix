package dev.mnafix;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Hub card 0my4bvryb484d1u305x5u2p1y4n5a: channeled spell casting
 * does not end cleanly when the player switches hotbar slot or
 * changes dimension (sister-c E2, card 0my46lwhc2h036l0w6y4q3m3m4i3f).
 * {@code ItemSpell.canContinueUsing} always returns true, so after
 * a hotbar switch the use state lingers with mana consumption
 * stopped and no cooldown at the end; after a dimension change
 * mana keeps being consumed in the new dimension.
 *
 * <p>This helper holds the shared state for the two mixins:
 * the dimension each player started channeling in, and a
 * re-entrancy guard so converting {@code stopUsingItem} into
 * {@code releaseUsingItem} (which itself calls
 * {@code stopUsingItem}) does not recurse.
 *
 * <p>Spell items are recognised by class-name walk instead of a
 * direct {@code com.mna} reference from the vanilla
 * {@code LivingEntity} mixin (same fragility lesson as the Soaked
 * particle mixin: a vanilla-target mixin must not hard-reference
 * legacy classes).
 */
public final class ChanneledCastStop {

    private static final WeakHashMap<Player, ResourceKey<Level>> START_DIM =
        new WeakHashMap<>();
    private static final Set<Player> RELEASING =
        Collections.newSetFromMap(new WeakHashMap<>());

    private ChanneledCastStop() {
    }

    public static boolean isSpellItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Class<?> c = stack.getItem().getClass();
        while (c != null) {
            if (c.getName().equals("com.mna.items.sorcery.ItemSpell")) {
                return true;
            }
            c = c.getSuperclass();
        }
        return false;
    }

    /** Record/refresh the channeling dimension; true if it changed. */
    public static boolean dimensionChanged(Player player) {
        ResourceKey<Level> now = player.level().dimension();
        ResourceKey<Level> start = START_DIM.get(player);
        if (start == null) {
            START_DIM.put(player, now);
            return false;
        }
        return !start.equals(now);
    }

    public static void forget(Player player) {
        START_DIM.remove(player);
    }

    /**
     * Release the current use (applying the normal release path,
     * including cooldown) unless already releasing.
     *
     * @return true if this call performed the release
     */
    public static boolean releaseOnce(Player player) {
        if (!RELEASING.add(player)) {
            return false;
        }
        try {
            player.releaseUsingItem();
        } finally {
            RELEASING.remove(player);
            forget(player);
        }
        return true;
    }

    public static boolean isReleasing(Player player) {
        return RELEASING.contains(player);
    }
}

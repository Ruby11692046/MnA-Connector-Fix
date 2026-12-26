package dev.mnafix;

import com.mna.api.affinity.Affinity;
import net.minecraft.nbt.CompoundTag;

import java.util.HashMap;

import static com.mna.api.affinity.Affinity.*;

/**
 * Pure tag logic for the PrimeAggregator partial-deliveries fix
 * (guest1, card 0my3zgcro442i33313j2m2o5d3l2v).
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6..., source
 * PrimeAggregatorBlockEntity.saveAdditional, lines ~405-412): the six
 * {@code partial*} floats are put into {@code deliveryTag} while the
 * compound actually stored under {@code "partialDeliveries"} is the
 * empty {@code partialDeliveryTag}, so {@code load} (lines ~462-470)
 * always reads 0 for every partial value. {@code getUpdateTag} (lines
 * ~490-515) does not write {@code "partialDeliveries"} at all, so the
 * client side is 0 as well.
 *
 * <p>This helper builds the correct {@code "partialDeliveries"} compound
 * from the live map, using exactly the keys {@code load} reads
 * ({@code partialEnder / partialEarth / partialWater / partialAir /
 * partialFire / partialArcane}), and strips the stray partial floats
 * the buggy body left inside {@code "deliveries"} (load only reads ints
 * there, and no other code in magichem reads those float keys, so
 * removing them only makes the saved form identical to a corrected
 * source build). No Minecraft logic beyond CompoundTag is used, so this
 * class is unit-tested without a client.
 */
public final class PartialDeliveriesTag {

    private PartialDeliveriesTag() {
    }

    public static CompoundTag build(HashMap<Affinity, Float> partialEldrinDelivered) {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("partialEnder", partialEldrinDelivered.getOrDefault(ENDER, 0f));
        tag.putFloat("partialEarth", partialEldrinDelivered.getOrDefault(EARTH, 0f));
        tag.putFloat("partialWater", partialEldrinDelivered.getOrDefault(WATER, 0f));
        tag.putFloat("partialAir", partialEldrinDelivered.getOrDefault(WIND, 0f));
        tag.putFloat("partialFire", partialEldrinDelivered.getOrDefault(FIRE, 0f));
        tag.putFloat("partialArcane", partialEldrinDelivered.getOrDefault(ARCANE, 0f));
        return tag;
    }

    public static void stripStrays(CompoundTag deliveriesTag) {
        deliveriesTag.remove("partialEnder");
        deliveriesTag.remove("partialEarth");
        deliveriesTag.remove("partialWater");
        deliveriesTag.remove("partialAir");
        deliveriesTag.remove("partialFire");
        deliveriesTag.remove("partialArcane");
    }
}

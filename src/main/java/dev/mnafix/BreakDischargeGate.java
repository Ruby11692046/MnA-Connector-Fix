package dev.mnafix;

import net.minecraft.nbt.CompoundTag;

/**
 * Pure decision / tag logic for the break-discharge fix (guest1, card
 * 0my45rrm26c205i6w4p6d5n5n2c4v). No Level / BlockEntity / ItemStack
 * use, so it is unit-tested by BreakDischargeGateTest with only the
 * real CompoundTag on the classpath.
 *
 * <p>Three discharge sites, one gate each:
 * <ul>
 *   <li>PrimeAggregator pack/unpack: the pack tag is
 *       {@code {"inventory": <ItemStackHandler NBT>}} (same shape the
 *       AlchemicalNexus / Centrifuge pack methods write); unpack
 *       restores it only when the recorded {@code Size} matches the
 *       handler's slot count, exactly like the Nexus unpack guard.</li>
 *   <li>ColoringCauldron / MateriaManifest onRemove: discharge only on
 *       the server side and only when the block really changed
 *       (same two conditions the Nexus / PrimeAggregator
 *       {@code onRemove} bodies already use).</li>
 *   <li>PrimeAggregator loot: the vanilla loot drop is suppressed
 *       because the pack drop replaces it (see
 *       PrimeAggregatorLootSuppressMixin).</li>
 * </ul>
 */
public final class BreakDischargeGate {

    /** Key the pack methods use for the serialized handler. */
    public static final String KEY_INVENTORY = "inventory";

    /** Key inside the serialized handler NBT holding the slot count. */
    public static final String KEY_SIZE = "Size";

    private BreakDischargeGate() {
    }

    /**
     * True when a block break must discharge block-entity contents:
     * server side only, and only when the block really changed.
     * (State-only changes do not discharge. pIsMoving is not judged here;
     * block-entity blocks are normally piston-immovable.)
     */
    public static boolean shouldDischargeOnRemove(boolean isClientSide, boolean blockChanged) {
        return !isClientSide && blockChanged;
    }

    /**
     * True when a packed block item's tag may be restored into a
     * handler of {@code expectedSlots} slots: the tag carries an
     * {@code "inventory"} compound whose {@code Size} matches.
     * A missing tag, a missing {@code "inventory"} key, or a size
     * mismatch all refuse the restore (the Nexus unpack guard).
     */
    public static boolean shouldRestoreInventory(CompoundTag packTag, int expectedSlots) {
        return packedInventorySize(packTag) == expectedSlots;
    }

    /**
     * Size recorded in the packed tag's {@code "inventory"} compound,
     * or -1 when the tag or the key is absent.
     */
    public static int packedInventorySize(CompoundTag packTag) {
        if (packTag == null || !packTag.contains(KEY_INVENTORY)) {
            return -1;
        }
        return packTag.getCompound(KEY_INVENTORY).getInt(KEY_SIZE);
    }

    /** Build the pack tag a block item carries: {@code {"inventory": <handler NBT>}}. */
    public static CompoundTag buildPackTag(CompoundTag inventoryNbt) {
        CompoundTag tag = new CompoundTag();
        tag.put(KEY_INVENTORY, inventoryNbt);
        return tag;
    }

    /**
     * True when the vanilla loot drop for this block must be
     * suppressed because the pack drop replaces it.
     */
    public static boolean shouldSuppressLootDrop(boolean blockIsPrimeAggregator) {
        return blockIsPrimeAggregator;
    }
}

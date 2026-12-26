package dev.mnafix;

import com.aranaira.magichem.block.entity.GrandCentrifugeBlockEntity;
import com.aranaira.magichem.block.entity.GrandCircleFabricationBlockEntity;

/**
 * Pure slot-guard decisions for the hopper auto-input/output fix
 * (guest1, card 0my46210r5h4x2011181l1q3g333w).
 *
 * <p>Both constants are the real slot numbers from magichem-0.5.2.jar
 * (SHA-256 391ff5d6...053, re-verified by guest1 2026-12-26 with
 * {@code javap -p -constants} on the jar classes):
 * {@code GrandCircleFabricationBlockEntity.SLOT_WISDOM = 21} and
 * {@code GrandCentrifugeBlockEntity.SLOT_BOTTLES_OUTPUT = 1}.
 * They are {@code public static final int} compile-time constants, so
 * javac inlines the values here (ConstantValue 21 / 1). The built class
 * has no {@code <clinit>} and no field/method reference to the Magichem
 * classes — only unused constant-pool Class entries left over from
 * compile-time resolution (verified with {@code javap -v} on the built
 * class; see README).
 *
 * <p>Fix 1 — GrandCircleFabrication wisdom slot (E1 疑い1):
 * the anonymous {@code ItemStackHandler} ({@code ...$1}) overrides
 * {@code insertItem} so that slot 21 unconditionally runs
 * {@code setStackInSlot(slot, stack)} and returns {@code EMPTY},
 * bypassing the {@code isItemValid} check (which returns {@code false}
 * for slot 21) and ignoring the {@code simulate} flag. Any item
 * pushed in by a hopper can therefore never be pulled back out
 * ({@code extractItem} returns {@code EMPTY} for slot 21).
 *
 * <p>Fix 2 — GrandCentrifuge bottles-output slot (E1 疑い2):
 * {@code isItemValid} returns {@code true} for a glass bottle in
 * slot 1 ({@code SLOT_BOTTLES_OUTPUT}), while Centrifuge, Fusery and
 * GrandFusery all return {@code false} for their bottles-output slot
 * (source re-verified 2026-12-26: CentrifugeBlockEntity.java:122-123,
 * FuseryBlockEntity.java:133-134, GrandFuseryBlockEntity.java:158-159).
 * Slot 1 is where finished bottled product sits, so it must not
 * accept hopper input, matching the other three machines.
 *
 * <p>No Minecraft logic is used here, so this class is unit-tested
 * without a client.
 */
public final class HopperSlotGuards {

    private HopperSlotGuards() {
    }

    /** GrandCircleFabrication wisdom slot (SLOT_WISDOM). */
    public static final int GRAND_CIRCLE_FABRICATION_SLOT_WISDOM =
            GrandCircleFabricationBlockEntity.SLOT_WISDOM;

    /** GrandCentrifuge bottles-output slot (SLOT_BOTTLES_OUTPUT). */
    public static final int GRAND_CENTRIFUGE_SLOT_BOTTLES_OUTPUT =
            GrandCentrifugeBlockEntity.SLOT_BOTTLES_OUTPUT;

    /**
     * True when an {@code insertItem} call into the GrandCircleFabrication
     * handler must be rejected outright: the stack is returned unchanged
     * and nothing is mutated, for both {@code simulate=true} and
     * {@code simulate=false}. All other slots fall through to the
     * original body (which honours {@code isItemValid} and
     * {@code simulate} via {@code super.insertItem}).
     */
    public static boolean rejectWisdomInsert(int slot) {
        return slot == GRAND_CIRCLE_FABRICATION_SLOT_WISDOM;
    }

    /**
     * True when {@code isItemValid} on the GrandCentrifuge handler must
     * answer {@code false}: slot 1 is the bottled-product output slot,
     * never an input slot. All other slots fall through to the original
     * body (bottles slot 0 still accepts glass bottles, inputs 2-7
     * still accept AdmixtureItem, outputs 8-22 still return false).
     */
    public static boolean rejectBottlesOutputInsert(int slot) {
        return slot == GRAND_CENTRIFUGE_SLOT_BOTTLES_OUTPUT;
    }
}

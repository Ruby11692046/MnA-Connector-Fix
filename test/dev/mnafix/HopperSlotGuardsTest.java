package dev.mnafix;

/**
 * Plain javac/java test for HopperSlotGuards (no client needed, no
 * Minecraft classes on the runtime classpath — only the helper's
 * inlined int constants). Run:
 * java -cp &lt;out&gt; dev.mnafix.HopperSlotGuardsTest
 */
public final class HopperSlotGuardsTest {

    private static int checks = 0;
    private static int failures = 0;

    private static void check(String name, boolean cond) {
        checks++;
        if (!cond) {
            failures++;
            System.out.println("FAIL: " + name);
        }
    }

    public static void main(String[] args) {
        // Constants are the jar values (javap -p -constants, 2026-12-26).
        check("SLOT_WISDOM is 21", HopperSlotGuards.GRAND_CIRCLE_FABRICATION_SLOT_WISDOM == 21);
        check("SLOT_BOTTLES_OUTPUT is 1",
                HopperSlotGuards.GRAND_CENTRIFUGE_SLOT_BOTTLES_OUTPUT == 1);

        // Fix 1: only slot 21 is rejected; every other slot of the
        // 22-slot GrandCircleFabrication handler passes through
        // (bottles 0, inputs 1-10, outputs 11-20).
        check("wisdom 21 rejected", HopperSlotGuards.rejectWisdomInsert(21));
        check("wisdom: bottles 0 passes", !HopperSlotGuards.rejectWisdomInsert(0));
        check("wisdom: input 1 passes", !HopperSlotGuards.rejectWisdomInsert(1));
        check("wisdom: input 10 passes", !HopperSlotGuards.rejectWisdomInsert(10));
        check("wisdom: output 11 passes", !HopperSlotGuards.rejectWisdomInsert(11));
        check("wisdom: output 20 passes", !HopperSlotGuards.rejectWisdomInsert(20));
        check("wisdom: neighbour 20/22 pass",
                !HopperSlotGuards.rejectWisdomInsert(20) && !HopperSlotGuards.rejectWisdomInsert(22));
        check("wisdom: negative passes", !HopperSlotGuards.rejectWisdomInsert(-1));

        // Fix 2: only slot 1 is rejected; every other slot of the
        // 23-slot GrandCentrifuge handler passes through
        // (bottles 0, inputs 2-7, outputs 8-22).
        check("bottles-output 1 rejected", HopperSlotGuards.rejectBottlesOutputInsert(1));
        check("bottles-output: bottles 0 passes", !HopperSlotGuards.rejectBottlesOutputInsert(0));
        check("bottles-output: input 2 passes", !HopperSlotGuards.rejectBottlesOutputInsert(2));
        check("bottles-output: input 7 passes", !HopperSlotGuards.rejectBottlesOutputInsert(7));
        check("bottles-output: output 8 passes", !HopperSlotGuards.rejectBottlesOutputInsert(8));
        check("bottles-output: output 22 passes", !HopperSlotGuards.rejectBottlesOutputInsert(22));
        check("bottles-output: neighbours 0/2 pass",
                !HopperSlotGuards.rejectBottlesOutputInsert(0)
                        && !HopperSlotGuards.rejectBottlesOutputInsert(2));
        check("bottles-output: negative passes", !HopperSlotGuards.rejectBottlesOutputInsert(-1));

        // The two guards are independent: each rejects exactly its own slot.
        check("guards independent (21 vs 1)",
                HopperSlotGuards.rejectWisdomInsert(21)
                        && !HopperSlotGuards.rejectBottlesOutputInsert(21)
                        && HopperSlotGuards.rejectBottlesOutputInsert(1)
                        && !HopperSlotGuards.rejectWisdomInsert(1));

        System.out.println("HopperSlotGuardsTest: " + checks + " checks, " + failures + " failures");
        if (failures > 0) {
            System.exit(1);
        }
    }
}

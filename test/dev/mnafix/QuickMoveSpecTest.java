package dev.mnafix;

import com.mojang.datafixers.util.Pair;
import org.joml.Vector2i;

/**
 * Plain javac/java test for QuickMoveSpec (no client needed, only the
 * real Vector2i / Pair classes on the classpath).
 * Run: java -cp &lt;out&gt;:&lt;client-1.21.1-mojang.jar&gt;:&lt;libs&gt; dev.mnafix.QuickMoveSpecTest
 *
 * <p>Ranges are half-open [min, max), as InventoryHelper.isInRange
 * treats them. Each check names the menu slot it covers, using the
 * addSlot order verified from the 0.5.2 source and jar:
 * Centrifuge 36=bottle, 37=bottle-output, 38-40=input, 41-49=output;
 * Fusery/GrandFusery 36=bottle, 37=bottle-output, 38-47=input,
 * 48-56=output; Orrery 36-38=input, 39-41=output, 42-43=input,
 * 44-45=output.
 */
public final class QuickMoveSpecTest {

    private static int checks = 0;
    private static int failures = 0;

    private static void check(String name, boolean cond) {
        checks++;
        if (!cond) {
            failures++;
            System.out.println("FAIL: " + name);
        }
    }

    /** True iff the half-open ranges cover exactly the given slots. */
    private static boolean coversExactly(Vector2i[] specs, int... slots) {
        boolean[] covered = new boolean[60];
        for (Vector2i spec : specs) {
            for (int i = spec.x; i < spec.y; i++) {
                covered[i] = true;
            }
        }
        for (int slot : slots) {
            if (!covered[slot]) {
                return false;
            }
        }
        int expected = slots.length;
        int actual = 0;
        for (boolean b : covered) {
            if (b) {
                actual++;
            }
        }
        return actual == expected;
    }

    /** True iff the half-open range covers exactly lo..hi inclusive. */
    private static boolean rangeCovers(Vector2i range, int lo, int hi) {
        return range.x == lo && range.y == hi + 1;
    }

    public static void main(String[] args) {
        // ---- Centrifuge ----
        Vector2i[] centrifugeFrom = QuickMoveSpec.centrifugeFromInventory();
        check("centrifuge FROM covers input1-3 (38-40) only",
                coversExactly(centrifugeFrom, 38, 39, 40, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9,
                        10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25,
                        26, 27, 28, 29, 30, 31, 32, 33, 34, 35));
        check("centrifuge FROM excludes bottle-output 37",
                !coversExactly(new Vector2i[]{centrifugeFrom[0]}, 37));
        Pair<Integer, Vector2i> centrifugeContainer = QuickMoveSpec.centrifugeContainer();
        check("centrifuge CONTAINER bottle-count slot is 36", centrifugeContainer.getFirst() == 36);
        check("centrifuge CONTAINER range covers output1-9 (41-49)",
                rangeCovers(centrifugeContainer.getSecond(), 41, 49));

        // ---- Fusery / GrandFusery ----
        check("fusery DIRSPEC bottle target slot is 36 (not 56)",
                QuickMoveSpec.FUSERY_DIR_SPEC_BOTTLE_SLOT == 36);
        Vector2i[] fuseryFrom = QuickMoveSpec.fuseryFromInventory();
        check("fusery FROM covers input1-10 (38-47) + player inventory",
                coversExactly(fuseryFrom, 38, 39, 40, 41, 42, 43, 44, 45, 46, 47, 0, 1, 2, 3, 4, 5,
                        6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25,
                        26, 27, 28, 29, 30, 31, 32, 33, 34, 35));
        check("fusery FROM excludes bottle-output 37",
                !coversExactly(new Vector2i[]{fuseryFrom[0]}, 37));
        Pair<Integer, Vector2i> fuseryContainer = QuickMoveSpec.fuseryContainer();
        check("fusery CONTAINER bottle-count slot is 36", fuseryContainer.getFirst() == 36);
        check("fusery CONTAINER range covers output1-9 (48-56)",
                rangeCovers(fuseryContainer.getSecond(), 48, 56));

        // ---- EldrinOrrery ----
        Vector2i[] orreryFrom = QuickMoveSpec.orreryFromInventory();
        check("orrery FROM covers the 5 inputs (36-38, 42-43) + player inventory",
                coversExactly(orreryFrom, 36, 37, 38, 42, 43, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10,
                        11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28,
                        29, 30, 31, 32, 33, 34, 35));
        check("orrery FROM excludes SOLAR/LUNAR outputs 39-40",
                !coversExactly(new Vector2i[]{orreryFrom[0], orreryFrom[1]}, 39, 40));
        check("orrery FROM has 3 ranges (2 input ranges + player inventory)",
                orreryFrom.length == 3);

        // ---- Old (buggy) values must NOT match the fixed specs ----
        check("fixed centrifuge FROM differs from old (37,40)",
                !(centrifugeFrom[0].x == 37 && centrifugeFrom[0].y == 40));
        check("fixed fusery DIRSPEC slot differs from old 56",
                QuickMoveSpec.FUSERY_DIR_SPEC_BOTTLE_SLOT != 56);
        check("fixed orrery FROM differs from old single (36,41)",
                !(orreryFrom.length == 2 && orreryFrom[0].x == 36 && orreryFrom[0].y == 41));

        System.out.println("QuickMoveSpecTest: " + checks + " checks, " + failures + " failures");
        if (failures > 0) {
            System.exit(1);
        }
    }
}

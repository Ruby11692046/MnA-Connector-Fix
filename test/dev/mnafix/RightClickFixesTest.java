package dev.mnafix;

import net.minecraft.nbt.CompoundTag;

/**
 * Plain javac/java test for RightClickFixes (no client needed, only
 * the real CompoundTag on the classpath).
 * Run: java -cp &lt;out&gt;:&lt;unsigned-client-1.21.1-mojang.jar&gt; dev.mnafix.RightClickFixesTest
 */
public final class RightClickFixesTest {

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
        // --- B1: shouldSkipHandTagPutInt truth table ---
        // The buggy call: "amount" written into the hand stack's own
        // live tag while the hand still holds more than one item.
        CompoundTag handTag = new CompoundTag();
        handTag.putString("type", "test_materia");
        handTag.putInt("amount", 500);
        check("B1: hand tag + amount + count 2 -> skip",
                RightClickFixes.shouldSkipHandTagPutInt(handTag, "amount", handTag, 2));
        check("B1: hand tag + amount + count 64 -> skip",
                RightClickFixes.shouldSkipHandTagPutInt(handTag, "amount", handTag, 64));

        // Single item: the write is the legitimate remaining update.
        check("B1: hand tag + amount + count 1 -> do not skip",
                !RightClickFixes.shouldSkipHandTagPutInt(handTag, "amount", handTag, 1));
        check("B1: hand tag + amount + count 0 -> do not skip",
                !RightClickFixes.shouldSkipHandTagPutInt(handTag, "amount", handTag, 0));

        // Fresh tag built for the spawned entity: a different object,
        // never the hand stack's tag.
        CompoundTag freshTag = new CompoundTag();
        freshTag.putString("type", "test_materia");
        check("B1: fresh tag + amount + count 2 -> do not skip",
                !RightClickFixes.shouldSkipHandTagPutInt(freshTag, "amount", handTag, 2));

        // Other keys on the hand tag are untouched.
        check("B1: hand tag + type + count 2 -> do not skip",
                !RightClickFixes.shouldSkipHandTagPutInt(handTag, "type", handTag, 2));

        // No hand tag at all (empty hand stack): nothing to skip.
        check("B1: null hand tag -> do not skip",
                !RightClickFixes.shouldSkipHandTagPutInt(handTag, "amount", null, 2));

        // --- B4: gateBucketSimulate truth table ---
        check("B4: full 1000 accepted -> 1000",
                RightClickFixes.gateBucketSimulate(1000, 1000) == 1000);
        check("B4: 999 free -> 0 (bucket untouched)",
                RightClickFixes.gateBucketSimulate(999, 1000) == 0);
        check("B4: 500 free -> 0 (bucket untouched)",
                RightClickFixes.gateBucketSimulate(500, 1000) == 0);
        check("B4: 1 free -> 0 (bucket untouched)",
                RightClickFixes.gateBucketSimulate(1, 1000) == 0);
        check("B4: 0 free -> 0",
                RightClickFixes.gateBucketSimulate(0, 1000) == 0);
        check("B4: simulated more than requested never happens -> 0",
                RightClickFixes.gateBucketSimulate(1500, 1000) == 0);

        // --- B6: shouldInvalidateMasterCache truth table ---
        // No cached master: nothing to drop.
        check("B6: cached null + air -> keep",
                !RightClickFixes.shouldInvalidateMasterCache(true, null, null));
        check("B6: cached null + block present -> keep",
                !RightClickFixes.shouldInvalidateMasterCache(false, null, null));

        Object cached = new Object();
        Object other = new Object();
        // Master block destroyed: AIR at masterPos -> drop the cache.
        check("B6: air + cached master -> drop",
                RightClickFixes.shouldInvalidateMasterCache(true, null, cached));
        check("B6: air + other BE present -> drop",
                RightClickFixes.shouldInvalidateMasterCache(true, other, cached));
        // A different block entity now sits at masterPos -> drop.
        check("B6: block present + different BE -> drop",
                RightClickFixes.shouldInvalidateMasterCache(false, other, cached));
        // Same block entity still there -> keep.
        check("B6: block present + same BE -> keep",
                !RightClickFixes.shouldInvalidateMasterCache(false, cached, cached));
        // Block still there but its BE is temporarily null (chunk edge)
        // -> keep the cache, the original body re-resolves next call.
        check("B6: block present + BE null -> keep",
                !RightClickFixes.shouldInvalidateMasterCache(false, null, cached));

        System.out.println("RightClickFixesTest: " + checks + " checks, " + failures + " failures");
        if (failures > 0) {
            System.exit(1);
        }
    }
}

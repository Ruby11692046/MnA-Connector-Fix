package dev.mnafix;

import net.minecraft.nbt.CompoundTag;

/**
 * Pure decision logic for the Magichem right-click B1-B5 fix
 * (guest1, card 0my5drq6i1g040a060q65445i1b3o).
 *
 * <p>Kept free of game state so it can be unit-tested with plain
 * javac/java against the real {@link CompoundTag}; the mixins only
 * call these predicates and perform the resulting action.
 */
public final class RightClickFixes {

    private RightClickFixes() {
    }

    /**
     * B1: should a {@code CompoundTag.putInt} call inside
     * {@code MateriaJarItem.useOn} / {@code MateriaVesselItem.useOn}
     * be skipped (and the used item shrunk instead)?
     *
     * <p>Original (magichem 0.5.2 source): in the quad empty-slot
     * branch, when the hand stack has more than one item
     * ({@code spawnNew}), the code spawns a new jar/vessel holding
     * {@code remaining} but neither shrinks the hand stack nor leaves
     * its tag alone -- it also writes {@code remaining} into the hand
     * stack's tag. The spawned entity and the hand stack then both
     * carry {@code remaining}, duplicating materia (and, when the
     * inserted amount exceeds what the remaining covers, the tag
     * write eats {@code (count - 1) * inserted} from the other items
     * in the stack). Every other branch either shrinks the hand stack
     * (spawnNew) or rewrites the single item's tag (count == 1).
     *
     * <p>The call to skip is exactly the one that writes
     * {@code "amount"} into the hand stack's own live tag while the
     * hand still holds more than one item. The fresh tags built for
     * the spawned entity fail the identity check (they are new
     * objects, not the hand stack's tag), and the legitimate
     * single-item writes fail the count check.
     *
     * @param tag       the receiver of the {@code putInt} call
     * @param key       the key being written
     * @param handTag   the hand stack's live tag ({@code null} if the
     *                  hand stack has no tag)
     * @param handCount the hand stack's item count
     * @return true only for the buggy quad empty-slot spawnNew write
     */
    public static boolean shouldSkipHandTagPutInt(CompoundTag tag, String key, CompoundTag handTag, int handCount) {
        return "amount".equals(key) && handTag != null && tag == handTag && handCount > 1;
    }

    /**
     * B6: should the cached {@code master} of a router block entity be
     * dropped, so the original {@code getMaster()} body re-resolves it?
     *
     * <p>Original (magichem 0.5.2 source, all 17 router block
     * entities): {@code getMaster()} returns the cached {@code master}
     * without re-checking the world, so after the master block is
     * destroyed the router keeps delegating to a stale block entity
     * and the master block's {@code use()} throws
     * IllegalStateException ("container provider is missing!"). The
     * mixin only calls this when the master position is loaded
     * ({@code level.isLoaded(masterPos)}); an unloaded chunk keeps the
     * cache, because {@code getBlockState} would read AIR there.
     *
     * <p>Drop the cache when the block at the master position is AIR,
     * or when a different block entity now sits there. When the block
     * is still there but its block entity is temporarily null (chunk
     * edge), keep the cache -- the original body re-resolves from
     * {@code masterPos} on the next call anyway.
     *
     * <p>Parameters are plain objects on purpose so the truth table
     * stays unit-testable without a game instance; callers pass the
     * block state / block entity they just read.
     *
     * @param blockIsAir whether the block at the master position is AIR
     * @param currentBe  the block entity currently at the master
     *                   position ({@code null} if there is none)
     * @param cachedMaster the router's cached master ({@code null} if
     *                   there is none)
     * @return true when the cached master must be dropped
     */
    public static boolean shouldInvalidateMasterCache(boolean blockIsAir, Object currentBe, Object cachedMaster) {
        if (cachedMaster == null) {
            return false;
        }
        if (blockIsAir) {
            return true;
        }
        return currentBe != null && currentBe != cachedMaster;
    }

    /**
     * B4: gate a bucket-branch SIMULATE fill result to all-or-nothing.
     *
     * <p>Original (Alembic / Distillery / GrandDistillery, water /
     * lava / milk; AcidBasinRouterBlock MAIN_TANK, water / lava): the
     * bucket branches test {@code insertionQuery > 0} and then fill
     * the full 1000 mB and hand back an empty bucket. When the tank
     * has less than 1000 mB free, the fill only accepts the free part
     * and the rest of the bucket vanishes. The correct pattern (used
     * by AlchemicalNexus / PrimeAggregator for slurry buckets) is
     * {@code insertionQuery == 1000}: only accept the bucket when the
     * whole 1000 mB fits, otherwise leave the bucket untouched.
     *
     * @param simulated the SIMULATE fill result for the 1000 mB stack
     * @param requested the amount offered (1000 for a bucket)
     * @return {@code requested} if the tank accepts all of it, else 0
     */
    public static int gateBucketSimulate(int simulated, int requested) {
        return simulated == requested ? requested : 0;
    }
}

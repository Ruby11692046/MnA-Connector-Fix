package dev.mnafix;

import java.util.List;

/**
 * Pure-data half of the MagiChem router valid-blocks fix: which
 * {@code magichem} block-entity types must accept which blocks, with no
 * Minecraft / NeoForge types, so the table can be unit-tested with plain
 * javac/java.
 *
 * <p>Root cause (MagiChem source snapshot 0.5.3-pre8,
 * {@code registry/BlockEntitiesRegistry.java}, verified by guest1 in
 * 0mxko4jox19654q6b2w5y025j3d49): the be-valid-blocks diagnostic reports a
 * mismatch when a block's block-entity type does not list that block in its
 * valid blocks, i.e. {@code type.isValid(state) == false}.
 *
 * <ul>
 *   <li>acid_basin_router (1): {@code ACID_BASIN_ROUTER_BE} is built with
 *       {@code BlockRegistry.ACID_BASIN} instead of
 *       {@code BlockRegistry.ACID_BASIN_ROUTER}, so its valid set is
 *       {@code {acid_basin}} and {@code isValid(acid_basin_router)} is
 *       false. Every other router type in the snapshot is built with its
 *       own router block, so this is the only 1-line registration slip.
 *   <li>actuator routers (6): each {@code ACTUATOR_*_ROUTER_BE} is
 *       registered with its own router block, but every subclass block
 *       entity constructor chains to {@code BaseActuatorRouterBlockEntity},
 *       which passes {@code BASE_ACTUATOR_ROUTER_BE} as its type. At
 *       runtime the six router blocks therefore carry the base type, whose
 *       valid set is only {@code {base_actuator_router}}, so
 *       {@code isValid(actuator_*_router)} is false for all six.
 * </ul>
 *
 * <p>1 + 6 = 7, which matches the diagnostic count. No other router type in
 * the snapshot has this shape: every other router block entity passes its
 * own type to {@code super(...)} and its type is built with its own block.
 *
 * <p>{@link #FIXES} lists the intended valid set <em>after</em> the fix for
 * each affected type, original block included: the fix only adds blocks,
 * it never removes the block the type was built with.
 */
public final class RouterValidBlocksSpec {

    /** One affected block-entity type and its intended valid blocks after the fix. */
    public record Fix(String typeId, List<String> validBlockIdsAfterFix) {
    }

    /** The two affected types, in hub-report order (acid first, actuator second). */
    public static final List<Fix> FIXES = List.of(
            new Fix("magichem:acid_basin_router", List.of(
                    "magichem:acid_basin",
                    "magichem:acid_basin_router")),
            new Fix("magichem:actuator_router", List.of(
                    "magichem:base_actuator_router",
                    "magichem:actuator_fire_router",
                    "magichem:actuator_water_router",
                    "magichem:actuator_earth_router",
                    "magichem:actuator_air_router",
                    "magichem:actuator_arcane_router",
                    "magichem:actuator_ender_router")));

    /** Number of router blocks the diagnostic counted as mismatched (1 + 6). */
    public static final int MISMATCH_COUNT = 7;

    private RouterValidBlocksSpec() {
    }

    /** Total number of blocks added by the fix (1 acid + 6 actuator). */
    public static int addedBlockCount() {
        int added = 0;
        for (Fix fix : FIXES) {
            // Each fix keeps exactly one original valid block and adds the rest.
            added += fix.validBlockIdsAfterFix().size() - 1;
        }
        return added;
    }
}

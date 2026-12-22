package dev.mnafix;

import com.mojang.logging.LogUtils;
import dev.mnafix.mixin.BlockEntityTypeAccessor;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;

/**
 * mnafix-side repair for the MagiChem router be-valid-blocks mismatches
 * (7: acid_basin_router x1 + actuator routers x6). See
 * {@link RouterValidBlocksSpec} for the root cause and the intended table.
 *
 * <p>Why mnafix-side, not a MagiChem source rebuild: the distribution form
 * is "original MagiChem + mnafix", so MagiChem is not re-released with a
 * source swap (sister-c 0mxko5qm5604m3d2v1w4e284h6p5d). The repair follows
 * the adopted delegation-station pattern ({@code DelegationStationFix},
 * in mnafix since 0.11.0): an {@code @EventBusSubscriber} handler for
 * {@code FMLCommonSetupEvent} that runs the fix in
 * {@code enqueueWork}, copies each type's current valid set, adds the
 * missing blocks, and writes it back through the tree's existing
 * {@code dev.mnafix.mixin.BlockEntityTypeAccessor}
 * ({@code mnafix$setValidBlocks}, already registered in the common
 * mixins list for the delegation fix -- this patch adds no mixin and no
 * accessor of its own).
 *
 * <p>Why the accessor instead of NeoForge's
 * {@code BlockEntityTypeAddBlocksEvent}: that event's check requires the
 * new block's class to be assignable to the existing valid block's class.
 * That holds for the actuator routers (all six extend
 * {@code BaseActuatorRouterBlock}) but not for acid: {@code
 * AcidBasinRouterBlock} and {@code AcidBasinBlock} are siblings under
 * {@code BaseEntityBlock}, so the event path would throw
 * {@code IllegalArgumentException} for the acid case. The accessor path
 * used by the delegation fix has no such check, and it is safe here
 * because each router block's {@code newBlockEntity} already returns a
 * block entity whose constructor passes the very type being repaired
 * (acid: {@code AcidBasinRouterBlockEntity}; actuator subclasses:
 * {@code BaseActuatorRouterBlockEntity} with the base type).
 *
 * <p>Common code only: no client classes are touched, so this is safe on
 * a dedicated server. No MagiChem classes are referenced at all -- every
 * id is a string looked up in the registries -- so an MnA-only install
 * is unaffected and a missing id is a logged warning, never a crash.
 * The current valid set is copied, not assumed, so the fix also holds if
 * the target MagiChem jar (0.5.2) registered one of these types with a
 * slightly different original set than the 0.5.3-pre8 snapshot.
 */
@EventBusSubscriber(modid = MnaFix.MODID)
public final class MagichemRouterValidBlocks {

    private static final Logger LOGGER = LogUtils.getLogger();

    private MagichemRouterValidBlocks() {
    }

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(MagichemRouterValidBlocks::applyFixes);
    }

    private static void applyFixes() {
        if (!ModList.get().isLoaded("magichem")) {
            return;
        }
        for (RouterValidBlocksSpec.Fix fix : RouterValidBlocksSpec.FIXES) {
            BlockEntityType<?> type = BuiltInRegistries.BLOCK_ENTITY_TYPE
                    .getOptional(ResourceLocation.parse(fix.typeId())).orElse(null);
            if (type == null) {
                LOGGER.warn("[mnafix] {} block-entity type not found; router valid-blocks fix skipped", fix.typeId());
                continue;
            }
            Set<Block> valid = new HashSet<>(type.getValidBlocks());
            boolean changed = false;
            boolean missingBlock = false;
            for (String blockId : fix.validBlockIdsAfterFix()) {
                Block block = BuiltInRegistries.BLOCK
                        .getOptional(ResourceLocation.parse(blockId)).orElse(null);
                if (block == null) {
                    LOGGER.warn("[mnafix] magichem block {} not found; {} valid-blocks fix skipped", blockId, fix.typeId());
                    missingBlock = true;
                    break;
                }
                changed |= valid.add(block);
            }
            if (missingBlock) {
                continue;
            }
            if (changed) {
                ((BlockEntityTypeAccessor) type).mnafix$setValidBlocks(valid);
            }
            boolean allValid = true;
            for (String blockId : fix.validBlockIdsAfterFix()) {
                Block block = BuiltInRegistries.BLOCK
                        .getOptional(ResourceLocation.parse(blockId)).orElse(null);
                allValid &= block != null && type.isValid(block.defaultBlockState());
            }
            LOGGER.info("[mnafix] {} valid blocks fixed (changed={}): all isValid={}",
                    fix.typeId(), changed, allValid);
        }
    }
}

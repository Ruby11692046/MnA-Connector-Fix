package dev.mnafix;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import dev.mnafix.mixin.BlockEntityTypeAccessor;

import java.util.HashSet;
import java.util.Set;

/**
 * Iteration 12 (0.10.0): delegation_station placement crash.
 *
 * <p>M&amp;A registers both {@code mna:lodestar} and
 * {@code mna:delegation_station} as {@code LodestarBlock} (the latter
 * with the low-tier flag), and both create a {@code LodestarTile}.
 * But the {@code mna:lodestar} block-entity type's valid-blocks set
 * contains only the lodestar block -- the delegation station was left
 * out upstream. In 1.20.1 that only affected {@code isValid} queries;
 * 1.21.1's {@code BlockEntity} constructor calls
 * {@code validateBlockState}, which throws
 * {@code IllegalStateException: Invalid block entity mna:lodestar
 * state, got Block{mna:delegation_station}[...]} the moment the block
 * is placed (client prediction first, so the client crashes).
 *
 * <p>Fix: during common setup, add {@code mna:delegation_station} to
 * the {@code mna:lodestar} type's valid blocks, replacing the set
 * with a copy so an immutable upstream set is safe. This restores the
 * 1.20.1 behaviour (the tile is created and works for both blocks)
 * and also fixes {@code isValid} for chunk loading of already-placed
 * delegation stations. No M&amp;A classes are referenced; if either
 * registry entry is absent the fix logs a warning and does nothing.
 *
 * <p>Direction verified against sister-b's hub patch entry
 * {@code 0mxjw54ek2r434z0i25721u1z242d} and eldest's candidate
 * {@code 0mxjw004u0m544z5u0f703u0v3t2v} (both: add the delegation
 * station to the lodestar type's valid blocks); implemented here
 * with an accessor mixin instead of reflection.
 */
@EventBusSubscriber(modid = MnaFix.MODID)
public final class DelegationStationFix {

    private DelegationStationFix() {
    }

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            BlockEntityType<?> lodestarType = BuiltInRegistries.BLOCK_ENTITY_TYPE
                    .getOptional(ResourceLocation.parse("mna:lodestar")).orElse(null);
            Block delegationStation = BuiltInRegistries.BLOCK
                    .getOptional(ResourceLocation.parse("mna:delegation_station")).orElse(null);
            if (lodestarType == null || delegationStation == null) {
                MnaFix.LOGGER.warn("[mnafix] delegation_station fix skipped: "
                        + "mna:lodestar type or mna:delegation_station block not registered");
                return;
            }
            Set<Block> valid = new HashSet<>(lodestarType.getValidBlocks());
            if (valid.add(delegationStation)) {
                ((BlockEntityTypeAccessor) lodestarType).mnafix$setValidBlocks(valid);
                MnaFix.LOGGER.info("[mnafix] added mna:delegation_station to "
                        + "valid blocks of mna:lodestar");
            }
        });
    }
}

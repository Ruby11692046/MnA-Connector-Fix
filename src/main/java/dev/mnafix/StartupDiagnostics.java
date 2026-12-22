package dev.mnafix;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

/**
 * Iteration 19: startup diagnostics (user suggestion, for triaging
 * other-environment crashes like the HUD early-tick crash).
 *
 * <p>Shipped in the distributable jar, not diag-only: the whole point
 * is that a crash log from an environment we cannot reproduce already
 * contains the summary, without asking the user to install a special
 * build and reproduce again. Cost is a handful of summary lines once
 * per startup; disable with {@code -Dmnafix.diagnostics=false}.
 *
 * <p>What is recorded (allowlist only, no player/world names, no
 * paths, no full mod list): versions of mnafix / Minecraft /
 * NeoForge / Legacy Connector / M&amp;A / Magichem and the known
 * interaction-relevant mods (curios, geckolib, pehkui, terrablender,
 * jei, sodium, sinytra connector, sable); block-entity validBlocks
 * mismatches among mna/magichem blocks (the delegation_station /
 * actuator-router family); advancement counts at server start plus
 * how many empty-requirements advancements the constructor fix
 * repaired. HUD/GuiInit timing is logged client-side by
 * {@link HudInstanceFix} (early-ensure breadcrumb + client-setup
 * summary).
 *
 * <p>Diagnostics must never become a crash cause: every entry point
 * catches Throwable and only logs. The BE sweep constructs block
 * entities at a dummy position (same probe the regression diag used)
 * restricted to mna/magichem namespaces, each in its own try/catch.
 */
@EventBusSubscriber(modid = MnaFix.MODID)
public final class StartupDiagnostics {

    private static final String[] WATCHED_MODS = {
        "minecraft", "neoforge", "legacyconnector", "mna", "magichem",
        "curios", "geckolib", "pehkui", "terrablender", "jei", "sodium",
        "connector", "sable"
    };

    private static final AtomicInteger ADVANCEMENTS_REPAIRED = new AtomicInteger();
    private static volatile boolean versionsLogged;

    private StartupDiagnostics() {
    }

    public static boolean enabled() {
        return !"false".equalsIgnoreCase(System.getProperty("mnafix.diagnostics", "true"));
    }

    /** Called by AdvancementMixin for each empty-requirements repair. */
    public static void noteAdvancementRepaired() {
        ADVANCEMENTS_REPAIRED.incrementAndGet();
    }

    public static int advancementsRepaired() {
        return ADVANCEMENTS_REPAIRED.get();
    }

    private static String modVersion(String modId) {
        try {
            return ModList.get().getModContainerById(modId)
                    .map(c -> c.getModInfo().getVersion().toString())
                    .orElse("absent");
        } catch (Throwable t) {
            return "unknown";
        }
    }

    /** One summary line; safe to call from the mod constructor. */
    public static void logVersionsOnce(String phase) {
        if (!enabled() || versionsLogged) {
            return;
        }
        versionsLogged = true;
        try {
            StringBuilder sb = new StringBuilder("[mnafix] startup-diagnostics phase=")
                    .append(phase).append(" mnafix=").append(modVersion(MnaFix.MODID));
            for (String modId : WATCHED_MODS) {
                sb.append(' ').append(modId).append('=').append(modVersion(modId));
            }
            MnaFix.LOGGER.info(sb.toString());
        } catch (Throwable t) {
            MnaFix.LOGGER.warn("[mnafix] startup-diagnostics version summary failed: {}", t.toString());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        if (!enabled()) {
            return;
        }
        event.enqueueWork(() -> {
            logVersionsOnce("common-setup");
            logBlockEntityValidBlocks();
        });
    }

    /** mna/magichem EntityBlocks whose BE type rejects their own block. */
    private static void logBlockEntityValidBlocks() {
        try {
            int checked = 0;
            List<String> mismatches = new ArrayList<>();
            int constructionThrows = 0;
            for (var entry : BuiltInRegistries.BLOCK.entrySet()) {
                ResourceLocation id = entry.getKey().location();
                if (!id.getNamespace().equals("mna") && !id.getNamespace().equals("magichem")) {
                    continue;
                }
                if (!(entry.getValue() instanceof EntityBlock entityBlock)) {
                    continue;
                }
                checked++;
                try {
                    BlockEntity be = entityBlock.newBlockEntity(
                            BlockPos.ZERO, entry.getValue().defaultBlockState());
                    if (be != null && !be.getType().isValid(entry.getValue().defaultBlockState())) {
                        mismatches.add(id + "->" + BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()));
                    }
                } catch (IllegalStateException t) {
                    // BlockEntity.validateBlockState: the validBlocks
                    // mismatch family (delegation_station, routers).
                    mismatches.add(id + "->invalid-state");
                } catch (Throwable t) {
                    // Other construction throws at a dummy position
                    // (e.g. pylon tiles expecting a level) are not
                    // validBlocks evidence; count separately.
                    constructionThrows++;
                }
            }
            MnaFix.LOGGER.info("[mnafix] startup-diagnostics be-valid-blocks checked={} mismatches={} "
                            + "construction-throws-other={} {}",
                    checked, mismatches.size(), constructionThrows,
                    mismatches.size() <= 8 ? mismatches : mismatches.subList(0, 8) + "...");
        } catch (Throwable t) {
            MnaFix.LOGGER.warn("[mnafix] startup-diagnostics be-valid-blocks failed: {}", t.toString());
        }
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        if (!enabled()) {
            return;
        }
        try {
            logVersionsOnce("server-starting");
            int total = 0;
            int mna = 0;
            int magichem = 0;
            for (var holder : event.getServer().getAdvancements().getAllAdvancements()) {
                total++;
                String ns = holder.id().getNamespace();
                if (ns.equals("mna")) {
                    mna++;
                } else if (ns.equals("magichem")) {
                    magichem++;
                }
            }
            MnaFix.LOGGER.info("[mnafix] startup-diagnostics advancements loaded={} mna={} magichem={} "
                            + "empty-requirements-repaired={}",
                    total, mna, magichem, ADVANCEMENTS_REPAIRED.get());
        } catch (Throwable t) {
            MnaFix.LOGGER.warn("[mnafix] startup-diagnostics advancements failed: {}", t.toString());
        }
    }
}

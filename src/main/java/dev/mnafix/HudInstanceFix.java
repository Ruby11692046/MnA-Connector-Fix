package dev.mnafix;

import com.mna.gui.HUDOverlayRenderer;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Iteration 18: HUDOverlayRenderer.instance null crash on startup
 * (user real machine, Sinytra Connector + Sable environment,
 * NeoForge 21.1.266, LC 0.5.6, mnafix 0.13.0).
 *
 * <p>Upstream creates {@code HUDOverlayRenderer.instance} only at
 * the very end of {@code GuiInit.onClientSetupEvent}
 * (FMLClientSetupEvent, after 38 menu-screen registrations), but
 * registers the class's tick/render handlers on
 * {@code NeoForge.EVENT_BUS} in the mod constructor. In a normal
 * environment client setup completes before the first client tick
 * reaches the handler. In the crashing environment client ticks
 * started during the initial resource reload, before client setup
 * reached GuiInit ("M&A -> Gui Screens Registered" never logged),
 * so {@code onClientTick} dereferenced a null instance every tick
 * until the client crashed. The same null instance is dereferenced
 * by ClientEventHandler.handleKeys/onRenderWorldLast/
 * onInventoryGuiInit and by every HudOverlayRegistration overlay
 * lambda (mana bar included).
 *
 * <p>The fix is to create the real instance idempotently at the
 * earliest entry points, exactly as GuiInit does -- not to guard
 * the HUD off. {@link #ensure()} is called from a HIGHEST-priority
 * FMLClientSetupEvent listener here and from mixin HEAD injects on
 * the tick/render/key handlers (HUDOverlayRendererMixin,
 * ClientEventHandlerMixin), so whichever runs first performs the
 * initialization upstream intended. The constructor only captures
 * {@code Minecraft.getInstance()}; if Minecraft is not up yet,
 * ensure() returns false and the caller skips that one tick (all
 * HUD timers are zero before setup, so nothing is lost). When
 * GuiInit later runs it overwrites the field with a fresh instance,
 * as upstream intended.
 */
@EventBusSubscriber(modid = MnaFix.MODID, value = Dist.CLIENT)
public class HudInstanceFix {

    // Startup-diagnostics state (Iteration 19): how HUD init raced.
    private static volatile boolean clientSetupReached;
    private static volatile boolean ensuredBeforeClientSetup;
    private static volatile boolean ensuredAtClientSetup;

    /** Create HUDOverlayRenderer.instance if absent. True if present. */
    public static boolean ensure() {
        if (HUDOverlayRenderer.instance != null) {
            return true;
        }
        if (Minecraft.getInstance() == null) {
            return false;
        }
        HUDOverlayRenderer.instance = new HUDOverlayRenderer();
        if (clientSetupReached) {
            ensuredAtClientSetup = true;
        } else {
            ensuredBeforeClientSetup = true;
        }
        MnaFix.LOGGER.info("[mnafix] HUDOverlayRenderer instance initialized early (before GuiInit client setup)");
        return true;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onClientSetup(FMLClientSetupEvent event) {
        clientSetupReached = true;
        ensure();
    }

    /** Diagnostics summary after all client-setup listeners (GuiInit
     *  included) had their chance. Never throws. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClientSetupDiagnostics(FMLClientSetupEvent event) {
        if (!StartupDiagnostics.enabled()) {
            return;
        }
        try {
            StartupDiagnostics.logVersionsOnce("client-setup");
            MnaFix.LOGGER.info("[mnafix] startup-diagnostics hud instancePresent={} "
                            + "ensuredBeforeClientSetup={} ensuredAtClientSetup={} "
                            + "(ensuredBeforeClientSetup=true means ticks/render ran before GuiInit, "
                            + "the other-environment crash shape)",
                    HUDOverlayRenderer.instance != null,
                    ensuredBeforeClientSetup, ensuredAtClientSetup);
        } catch (Throwable t) {
            MnaFix.LOGGER.warn("[mnafix] startup-diagnostics hud summary failed: {}", t.toString());
        }
    }
}

package dev.mnafix.mixin;

import com.mna.events.ClientEventHandler;
import dev.mnafix.HudInstanceFix;
import legacyconnector.v1_20_1.net.minecraftforge.event.TickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Iteration 18 (client-only), same-type sweep companion to
 * {@link HUDOverlayRendererMixin}: ClientEventHandler's tick/render/
 * screen handlers also dereference HUDOverlayRenderer.instance
 * (handleKeys -> handleSpellBookChordsKeyDown reads/writes
 * isRenderingSpellBookChords; onRenderWorldLast diagnostics and
 * onInventoryGuiInit read the pinned recipe/tracked construct).
 * In an early-tick environment any of them can run before
 * GuiInit's client setup creates the instance, so each entry point
 * ensures the real instance first. See {@link HudInstanceFix}.
 */
@Mixin(value = ClientEventHandler.class, remap = false)
public abstract class ClientEventHandlerMixin {

    @Inject(method = "handleKeys", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$ensureInstanceKeys(TickEvent.ClientTickEvent event, CallbackInfo ci) {
        if (!HudInstanceFix.ensure()) {
            ci.cancel();
        }
    }

    @Inject(method = "onRenderWorldLast", at = @At("HEAD"), remap = false)
    private static void mnafix$ensureInstanceRenderWorld(RenderLevelStageEvent event, CallbackInfo ci) {
        HudInstanceFix.ensure();
    }

    @Inject(method = "onInventoryGuiInit", at = @At("HEAD"), remap = false)
    private static void mnafix$ensureInstanceInventory(ScreenEvent.Init.Post event, CallbackInfo ci) {
        HudInstanceFix.ensure();
    }
}

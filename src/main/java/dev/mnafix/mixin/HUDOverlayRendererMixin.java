package dev.mnafix.mixin;

import com.mna.gui.HUDOverlayRenderer;
import dev.mnafix.HudInstanceFix;
import legacyconnector.v1_20_1.net.minecraftforge.event.TickEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Iteration 18 (client-only): initialize HUDOverlayRenderer.instance
 * before its tick/render handlers dereference it. See
 * {@link HudInstanceFix} for the full root-cause split. The HEAD
 * injects create the real instance (HUD/mana bar render exactly as
 * upstream); cancellation happens only in the not-yet-possible
 * state where Minecraft itself does not exist yet and the original
 * body would NPE on the null instance.
 */
@Mixin(value = HUDOverlayRenderer.class, remap = false)
public abstract class HUDOverlayRendererMixin {

    @Inject(method = "onClientTick", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$ensureInstanceTick(TickEvent.ClientTickEvent event, CallbackInfo ci) {
        if (!HudInstanceFix.ensure()) {
            ci.cancel();
        }
    }

    @Inject(method = "onRenderGameOverlay", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$ensureInstanceRender(RenderGuiLayerEvent.Pre event, CallbackInfo ci) {
        if (!HudInstanceFix.ensure()) {
            ci.cancel();
        }
    }
}

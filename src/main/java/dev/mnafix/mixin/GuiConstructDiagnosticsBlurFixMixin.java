package dev.mnafix.mixin;

import com.mna.gui.constructs.GuiConstructDiagnostics;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Diagnostics blur fix (card 0mxn40kar0s6v0x4r1e0v0l405s3s).
 *
 * Cause (guest3 E1, R1 approved): render() draws panels/text, then the
 * trailing super.render() triggers the LC-injected renderBackground
 * override; because ClientCompat.renderBackground only set a flag at
 * render() head, the override then calls Screen.renderBackground,
 * applying the 1.21.1 fullscreen blur over the already-drawn UI.
 *
 * Fix: redirect the ClientCompat.renderBackground call to a no-op so
 * the flag is never set (override stays a natural no-op, no flag
 * leak), and draw the blurred/menu background at render() HEAD,
 * before the panels, matching vanilla Screen order.
 */
@Mixin(value = GuiConstructDiagnostics.class, remap = false)
public abstract class GuiConstructDiagnosticsBlurFixMixin {

    @Mixin(Screen.class)
    interface ScreenInvoker {
        @Invoker("renderBlurredBackground")
        void mnafix$renderBlurredBackground(float partialTick);

        @Invoker("renderMenuBackground")
        void mnafix$renderMenuBackground(GuiGraphics guiGraphics);
    }

    @Redirect(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V",
            at = @At(value = "INVOKE",
                    target = "Lorg/kylepitcock/legacyconnector/v1_20_1/migrate/ClientCompat;renderBackground(Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/client/gui/GuiGraphics;)V"),
            remap = false)
    private void mnafix$suppressLateBackground(Screen screen, GuiGraphics guiGraphics) {
        // no-op: background is drawn at HEAD below instead
    }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V",
            at = @At("HEAD"), remap = false)
    private void mnafix$drawBackgroundFirst(GuiGraphics guiGraphics, int mouseX, int mouseY,
                                            float partialTick, CallbackInfo ci) {
        ScreenInvoker invoker = (ScreenInvoker) (Object) this;
        invoker.mnafix$renderBlurredBackground(partialTick);
        invoker.mnafix$renderMenuBackground(guiGraphics);
    }
}

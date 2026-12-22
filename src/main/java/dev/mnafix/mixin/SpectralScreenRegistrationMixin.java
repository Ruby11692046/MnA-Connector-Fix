package dev.mnafix.mixin;

// RECONSTRUCTED (v7, 2026-12-23, guest3): the original source of the
// direct-registration version shipped in the final 0.15.0 jar was not in
// the v6 tree (v6 carried the newer reflection v2, which is NOT in the
// final jar and must not be mixed into the public tree). This file was
// reconstructed from the final 0.15.0 jar class
// (dev/mnafix/mixin/SpectralScreenRegistrationMixin.class, 2,990B) via
// javap -p -c -v: @Mixin(targets = "com/mna/gui/GuiInit", remap = false),
// one TAIL inject on onClientSetupEvent(FMLClientSetupEvent) registering
// AnvilScreen for ContainerInit.SPECTRAL_ANVIL and StonecutterScreen for
// ContainerInit.SPECTRAL_STONECUTTER via MenuScreens.register with
// constructor references. It is a reconstruction, not the original source.

import com.mna.gui.containers.ContainerInit;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com/mna/gui/GuiInit", remap = false)
public abstract class SpectralScreenRegistrationMixin {

    @Inject(method = "onClientSetupEvent(Lnet/neoforged/fml/event/lifecycle/FMLClientSetupEvent;)V",
            at = @At("TAIL"), remap = false)
    private static void mnafix$registerSpectralScreens(FMLClientSetupEvent event, CallbackInfo ci) {
        MenuScreens.register((MenuType) ContainerInit.SPECTRAL_ANVIL.get(), AnvilScreen::new);
        MenuScreens.register((MenuType) ContainerInit.SPECTRAL_STONECUTTER.get(), StonecutterScreen::new);
    }
}

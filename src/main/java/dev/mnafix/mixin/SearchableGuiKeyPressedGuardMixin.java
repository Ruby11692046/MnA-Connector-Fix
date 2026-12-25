package dev.mnafix.mixin;

import com.mna.gui.base.SearchableGui;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SearchableGui keyPressed NPE guard
 * (card 0my27hxbc6b094w6q3p5s4g5d0i0a, from GUI null audit
 * 0my20rbyb564c6t0u0l2j0y4h2d02).
 *
 * Cause (verified on the LC-translated mna-translated-3.1.11.jar,
 * SHA-256 bd3a4d59..., javap): SearchableGui.render and mouseClicked
 * both null-guard searchBox, but keyPressed dereferences it
 * unconditionally for every non-ESC key (EditBox.keyPressed, then
 * isFocused/isVisible). GuiWanderingWizard only calls initSearch
 * from initialize(), which runs after the container isFinalized()
 * (offer sync complete), so pressing e.g. E while the trade screen
 * is still syncing crashes the client with an NPE.
 *
 * Fix: while searchBox is still null, delegate non-ESC keys to
 * AbstractContainerScreen.keyPressed (inventory-key close etc.
 * keep working). ESC keeps the original SearchableGui path
 * (onClose), and once initSearch has run the original method is
 * untouched, so search-box typing is unchanged.
 */
@Mixin(value = SearchableGui.class, remap = false)
public abstract class SearchableGuiKeyPressedGuardMixin
        extends AbstractContainerScreen<AbstractContainerMenu> {

    @Shadow
    protected EditBox searchBox;

    protected SearchableGuiKeyPressedGuardMixin(AbstractContainerMenu menu,
                                                Inventory inventory,
                                                Component title) {
        super(menu, inventory, title);
    }

    @Inject(method = "keyPressed(III)Z", at = @At("HEAD"),
            cancellable = true, remap = false)
    private void mnafix$guardUninitializedSearchBox(
            int keyCode, int scanCode, int modifiers,
            CallbackInfoReturnable<Boolean> cir) {
        if (searchBox == null && keyCode != 256) {
            cir.setReturnValue(super.keyPressed(keyCode, scanCode, modifiers));
        }
    }
}

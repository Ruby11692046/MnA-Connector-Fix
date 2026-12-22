package dev.mnafix.mixin;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Iteration 10 (0.9.0, sister-b A/B finding): several M&amp;A screens
 * pass a never-assigned {@code Component} field as the EditBox title
 * ({@code GuiSpellNaming.nameValue} first among them; same shape in
 * GuiRoteBook / GuiEnderDisc / GuiLodestarV2 / SearchableGui). In
 * 1.20.1 the narration message tolerated the null; in 1.21.1
 * {@code EditBox.createNarrationMessage} builds
 * {@code gui.narrate.editBox} with the title as an argument and
 * {@code TranslatableContents} rejects null arguments, so opening
 * the spell naming screen (right-click a spell with no icon) kills
 * the client with "Network Protocol Error". Substituting
 * {@code Component.empty()} for a null title restores the 1.20.1
 * behaviour (an unnamed edit box) for every such screen at once.
 */
@Mixin(value = EditBox.class, remap = false)
public abstract class EditBoxTitleMixin {

    @ModifyVariable(
            method = "<init>(Lnet/minecraft/client/gui/Font;IIIILnet/minecraft/network/chat/Component;)V",
            at = @At("HEAD"), index = 6, argsOnly = true, remap = false)
    private static Component mnafix$nonNullTitle(Component title) {
        return title == null ? Component.empty() : title;
    }

    @ModifyVariable(
            method = "<init>(Lnet/minecraft/client/gui/Font;IILnet/minecraft/network/chat/Component;)V",
            at = @At("HEAD"), index = 4, argsOnly = true, remap = false)
    private static Component mnafix$nonNullTitleShort(Component title) {
        return title == null ? Component.empty() : title;
    }

    @ModifyVariable(
            method = "<init>(Lnet/minecraft/client/gui/Font;IIIILnet/minecraft/client/gui/components/EditBox;Lnet/minecraft/network/chat/Component;)V",
            at = @At("HEAD"), index = 7, argsOnly = true, remap = false)
    private static Component mnafix$nonNullTitleCopy(Component title) {
        return title == null ? Component.empty() : title;
    }
}

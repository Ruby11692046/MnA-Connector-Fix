package dev.mnafix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Wandering wizard GUI villager2.png warning fix
 * (guest4, card 0mxpjmuy74e1t166t4m38104u5342).
 *
 * <p>MnA's {@code GuiWanderingWizard$WanderingWizardOffersList}
 * builds the scrollbar texture inline in its renderWidget method
 * (the 1.21.1 / LegacyConnector-transformed runtime name; the
 * original guest4 patch wrongly used {@code render}, which caused
 * an InvalidInjectionException in snapshot 0.14.33 — corrected
 * here per guest1 R1 review 0mxpq97fz634w3z044y731u124o3p and
 * eldest question 0mxpu3up50o3e0a4p3l0n321d4c2v) with the
 * pre-1.14 vanilla path
 * {@code textures/gui/container/villager2.png}, which no longer
 * exists in 1.21.1, so every GUI open logs a missing-texture
 * warning (eldest javap -c -p confirmation on
 * mna-forge-1.20.1-3.1.11-all.jar, question
 * 0mxpjr1za2o125f22626571632r1n: the string occurs in exactly this
 * one class/method, no static field). This replaces only that
 * string constant with the current vanilla trade GUI texture
 * {@code textures/gui/container/villager.png}; the blit position,
 * UV (u=25, v=20), size (3 x scrollbar length) and texture size
 * (512x256) are unchanged. No vanilla texture is copied or
 * redistributed.
 *
 * <p>Register in the {@code client} list of
 * {@code legacyconnector.mnafix.mixins.json} (GUI-only target).
 * Whether the sampled (25,20) strip of villager.png looks right as
 * a scrollbar thumb is not statically verified; that is for the
 * E2 real-client check (warning gone + screenshot) on the
 * integration card.
 */
@Mixin(targets = "com.mna.gui.entity.GuiWanderingWizard$WanderingWizardOffersList",
        remap = false)
public abstract class WanderingWizardVillagerTextureMixin {

    @ModifyConstant(
            method = "renderWidget(Lnet/minecraft/client/gui/GuiGraphics;IIF)V",
            constant = @Constant(
                    stringValue = "textures/gui/container/villager2.png"),
            remap = false)
    private String mnafix$useVillagerTexture(String original) {
        return "textures/gui/container/villager.png";
    }
}

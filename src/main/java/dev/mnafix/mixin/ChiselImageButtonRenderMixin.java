package dev.mnafix.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;

/**
 * Runescribing table chisel button StackOverflow fix.
 *
 * <p>MnA 1.20.1 {@code GuiRunescribingTable$ChiselImageButton} overrides
 * {@code AbstractWidget.render} (SRG m_88315_) and, when hovered or set,
 * calls {@code renderWidget} (SRG m_87963_, inherited from ImageButton)
 * via invokevirtual on itself.
 *
 * <p>In 1.21.1 {@code AbstractWidget.render} is final and delegates to
 * {@code renderWidget}. LegacyConnector therefore remaps the render
 * override onto {@code renderWidget} and replaces the parent with
 * {@code LegacyImageButton}; the inner m_87963_ call also becomes
 * {@code renderWidget} invokevirtual on the same class, i.e. unbounded
 * self-recursion (user crash: renderWidget:351->353, 1021 frames).
 *
 * <p>This overwrite restores the original render() body as the
 * renderWidget implementation, delegating the actual drawing to
 * {@code LegacyImageButton.renderWidget} with invokespecial semantics
 * (MethodHandles unreflectSpecial) so virtual dispatch does not re-enter
 * this method. Reflection only: no compile-time LC dependency.
 *
 * <p>Same-type sweep (MnA 3.1.11 + Magichem 0.5.2 class files containing
 * both m_88315_ and m_87963_): only this class and
 * {@code GuiGuideBook$CategoryItemButton}, which defines both render and
 * renderWidget and calls super.render via invokespecial, so it does not
 * self-recurse.
 */
@Mixin(targets = "com.mna.gui.block.GuiRunescribingTable$ChiselImageButton", remap = false)
public abstract class ChiselImageButtonRenderMixin extends ImageButton {

    @Shadow
    private boolean isSet;

    protected ChiselImageButtonRenderMixin() {
        super(0, 0, 0, 0, null, null);
    }

    /**
     * @author mnafix
     * @reason LC remapped render override onto renderWidget, making the
     *         inner renderWidget call self-recursive; restore original
     *         body with special dispatch to LegacyImageButton.
     */
    @Overwrite(remap = false)
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (!this.visible) {
            return;
        }
        this.isHovered = this.isMouseOver(mouseX, mouseY) || this.isSet;
        if (this.isHovered) {
            mnafix$legacyRenderWidget(graphics, mouseX, mouseY, partialTick);
        }
    }

    private void mnafix$legacyRenderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        try {
            Class<?> legacy = Class.forName(
                "org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyImageButton");
            Method m = legacy.getMethod("renderWidget",
                GuiGraphics.class, int.class, int.class, float.class);
            MethodHandles.privateLookupIn(legacy, MethodHandles.lookup())
                .unreflectSpecial(m, legacy)
                .bindTo(this)
                .invoke(graphics, mouseX, mouseY, partialTick);
        } catch (Throwable t) {
            throw new IllegalStateException("LegacyImageButton.renderWidget dispatch failed", t);
        }
    }
}

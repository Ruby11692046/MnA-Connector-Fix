package dev.mnafix.mixin;

import com.mna.api.spells.base.ISpellComponent;
import com.mna.gui.containers.item.ContainerSpellAdjustments;
import com.mna.spells.crafting.ModifiedSpellPart;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Iteration 22 (user real-machine 0.14.2): Ctrl+right-click on a
 * creative-tab spell crashes the client with NPE at
 * {@code GuiSpellAdjust.init:110} ("getShape() is null").
 *
 * <p>Bytecode split, original 1.20.1 jar and LC-translated jar
 * identical in shape: {@code FillCreativeTabs} accepts the SPELL
 * item as a plain {@code ItemLike}, i.e. a stack with no spell NBT.
 * {@code ContainerSpellAdjustments} builds its recipe with
 * {@code SpellRecipe.fromNBT(emptyTag)}, so shape and component are
 * both null. {@code GuiSpellAdjust.init} then dereferences
 * {@code getShape().getPart()} / {@code getComponent().getPart()}
 * unconditionally, even though
 * {@code setupShapeAttributeButtons} /
 * {@code setupComponentAttributeButtons} already null-guard their
 * argument. {@code renderLabels} dereferences shape/component
 * repeatedly (icon, contained attributes, values).
 *
 * <p>Fix, keeping the screen open and usable (colour picker, name
 * button) instead of hiding it: in {@code init}, a null part is
 * passed through as null so the existing guards skip that part's
 * attribute buttons (the other part, if present, still gets its
 * buttons); in {@code renderLabels}, when either part is missing
 * only the spell name is drawn. {@code removed()} already sends an
 * adjustment only when {@code recipe.isValid()}, so an empty spell
 * is never written back. Spells with shape+component take the
 * original path unchanged.
 *
 * <p>{@code menu} lives on {@code AbstractContainerScreen}; Mixin
 * {@code @Shadow} does not resolve superclass members in this
 * setup (see ConstructNodeEvaluatorMixin), so it is read by
 * reflection, cached, with all failures treated as "parts present"
 * (original behaviour).
 */
@Mixin(targets = "com.mna.gui.item.GuiSpellAdjust", remap = false)
public abstract class GuiSpellAdjustMixin {

    @Shadow(remap = false)
    String spellName;

    @Unique
    private ContainerSpellAdjustments mnafix$cachedMenu;

    @Unique
    private ContainerSpellAdjustments mnafix$menu() {
        if (mnafix$cachedMenu == null) {
            try {
                Class<?> cls = getClass();
                while (cls != null) {
                    try {
                        Field f = cls.getDeclaredField("menu");
                        f.setAccessible(true);
                        Object value = f.get(this);
                        if (value instanceof ContainerSpellAdjustments container) {
                            mnafix$cachedMenu = container;
                        }
                        break;
                    } catch (NoSuchFieldException e) {
                        cls = cls.getSuperclass();
                    }
                }
            } catch (Throwable ignored) {
                // Fall through: original renderLabels path.
            }
        }
        return mnafix$cachedMenu;
    }

    @Redirect(method = "init()V",
            at = @At(value = "INVOKE",
                    target = "Lcom/mna/spells/crafting/ModifiedSpellPart;"
                            + "getPart()Lcom/mna/api/spells/base/ISpellComponent;"),
            remap = false)
    private ISpellComponent mnafix$partOrNull(ModifiedSpellPart part) {
        return part == null ? null : part.getPart();
    }

    @Inject(method = "renderLabels(Lnet/minecraft/client/gui/GuiGraphics;II)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$labelsWithoutParts(GuiGraphics graphics, int mouseX, int mouseY,
                                           CallbackInfo ci) {
        ContainerSpellAdjustments container = mnafix$menu();
        // Predicate resolves to getPart(): a ModifiedSpellPart wrapper
        // can exist while its part does not (unresolved id), and
        // renderLabels dereferences the part, not just the wrapper.
        if (container != null
                && (container.getShape() == null || container.getShape().getPart() == null
                    || container.getComponent() == null
                    || container.getComponent().getPart() == null)) {
            if (spellName != null) {
                // renderLabels runs with the pose already translated
                // by leftPos/topPos, so local coordinates are right.
                graphics.drawString(Minecraft.getInstance().font, spellName,
                        8, 6, 0x404040, false);
            }
            ci.cancel();
        }
    }
}

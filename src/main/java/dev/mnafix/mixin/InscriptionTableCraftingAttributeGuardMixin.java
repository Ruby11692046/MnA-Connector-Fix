package dev.mnafix.mixin;

import com.mna.api.spells.attributes.Attribute;
import com.mna.blocks.tileentities.wizard_lab.InscriptionTableTile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hub card 0my33esnu5p0b1x3k6v6l496g4r00: changing a spell attribute
 * while the inscription table is crafting resets the remaining
 * paper/ink requirements to the full amount
 * ({@code calculateMaterialRequirements} at the end of
 * {@code changeShapeAttributeValue} /
 * {@code changeComponentAttributeValue}), so materials already
 * consumed are consumed a second time. The client container guards
 * its increase/decrease paths with {@code isBuilding()}, but the
 * server packet handler
 * ({@code InscriptionTableTile.handleAttributeValueChange}) does
 * not, so a modified client (or a race) can reach it mid-craft.
 *
 * <p>Fix: reject attribute changes while crafting, mirroring the
 * existing {@code isCrafting} early-return in
 * {@code setCurrentShape} / {@code setCurrentComponent} /
 * {@code setCurrentModifier} in the same class. The packet
 * handler's only effects are these two methods, so this also
 * closes the server packet path; pre-craft changes and normal
 * crafting are untouched.
 *
 * <p>Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(value = InscriptionTableTile.class, remap = false)
public abstract class InscriptionTableCraftingAttributeGuardMixin {

    @Inject(
        method = "changeShapeAttributeValue("
            + "Lcom/mna/api/spells/attributes/Attribute;F)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false)
    private void mnafix$rejectShapeAttributeChangeWhileCrafting(
            Attribute attribute, float value, CallbackInfo ci) {
        if (((InscriptionTableTile) (Object) this).isBuilding()) {
            ci.cancel();
        }
    }

    @Inject(
        method = "changeComponentAttributeValue("
            + "Lcom/mna/api/spells/attributes/Attribute;F)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false)
    private void mnafix$rejectComponentAttributeChangeWhileCrafting(
            Attribute attribute, float value, CallbackInfo ci) {
        if (((InscriptionTableTile) (Object) this).isBuilding()) {
            ci.cancel();
        }
    }
}

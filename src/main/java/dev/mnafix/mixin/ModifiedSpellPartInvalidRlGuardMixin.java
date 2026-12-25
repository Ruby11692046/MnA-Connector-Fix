package dev.mnafix.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Spell casting audit follow-up (hub card
 * 0my2gfoh71x6a1h6h5p0p2n4a6x1p, found by card
 * 0my2fs5ab06276a5x5f1h29343x4n): an unregistered shape/component
 * id in spell NBT is handled safely upstream --
 * {@code ModifiedSpellPart.fromNBT} returns null when the registry
 * does not contain the id, and the spell then fails validity as
 * INVALID_RECIPE or drops the component. A syntactically invalid
 * {@code resource_location} string (uppercase, spaces, {@code !},
 * ...) instead throws {@code ResourceLocationException} out of
 * {@code new ResourceLocation(String)} before that check, which
 * degrades {@code SpellCaster.PlayerCast} to EXCEPTION_THROWN and
 * propagates uncaught out of entry points such as
 * {@code ItemSpell.castSpellOnRightClickEntity}.
 *
 * <p>Fix: redirect the {@code getString} reads inside
 * {@code fromNBT}; for the {@code resource_location} key only, a
 * value that does not parse as a {@link ResourceLocation} is
 * replaced with a syntactically valid id that no spell-part
 * registry contains, so upstream takes its existing unregistered
 * path and returns null. Every other key (attribute names etc.)
 * and every parseable value passes through unchanged, and the
 * stored NBT itself is never modified.
 *
 * <p>Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(targets = "com.mna.spells.crafting.ModifiedSpellPart", remap = false)
public abstract class ModifiedSpellPartInvalidRlGuardMixin {

    @Redirect(method = "fromNBT",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/nbt/CompoundTag;"
                            + "getString(Ljava/lang/String;)"
                            + "Ljava/lang/String;"),
            remap = false)
    private static String mnafix$guardResourceLocation(
            CompoundTag tag, String key) {
        String value = tag.getString(key);
        if ("resource_location".equals(key)
                && ResourceLocation.tryParse(value) == null) {
            return "mnafix:invalid_spell_part";
        }
        return value;
    }
}

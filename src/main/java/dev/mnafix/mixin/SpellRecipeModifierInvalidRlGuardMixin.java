package dev.mnafix.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Spell casting audit follow-up (hub card
 * 0my2gfoh71x6a1h6h5p0p2n4a6x1p, found by card
 * 0my2fs5ab06276a5x5f1h29343x4n): modifier ids in spell NBT are
 * resolved in {@code SpellRecipe.fromNBT} by
 * {@code Registries.Modifier.getValue(new ResourceLocation(
 * modifiers.getString("modifier_" + i)))}. An unregistered id
 * resolves to null and the modifier is dropped, but a
 * syntactically invalid string throws
 * {@code ResourceLocationException} out of {@code fromNBT},
 * degrading {@code SpellCaster.PlayerCast} to EXCEPTION_THROWN
 * and propagating uncaught out of entry points such as
 * {@code ItemSpell.castSpellOnRightClickEntity}. Shape/component
 * ids are covered by {@code ModifiedSpellPartInvalidRlGuardMixin}.
 *
 * <p>Fix: redirect the {@code getString} reads inside
 * {@code fromNBT}; for {@code modifier_*} keys only, a value that
 * does not parse as a {@link ResourceLocation} is replaced with a
 * syntactically valid id the modifier registry does not contain,
 * so upstream resolves it to null exactly like an unregistered
 * modifier. Every other key (overrideAffinity etc.) and every
 * parseable value -- including the empty string read for absent
 * modifier slots -- passes through unchanged, and the stored NBT
 * itself is never modified.
 *
 * <p>Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(targets = "com.mna.spells.crafting.SpellRecipe", remap = false)
public abstract class SpellRecipeModifierInvalidRlGuardMixin {

    @Redirect(method = "fromNBT",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/nbt/CompoundTag;"
                            + "getString(Ljava/lang/String;)"
                            + "Ljava/lang/String;"),
            remap = false)
    private static String mnafix$guardModifier(
            CompoundTag tag, String key) {
        String value = tag.getString(key);
        if (key.startsWith("modifier_")
                && ResourceLocation.tryParse(value) == null) {
            return "mnafix:invalid_spell_part";
        }
        return value;
    }
}

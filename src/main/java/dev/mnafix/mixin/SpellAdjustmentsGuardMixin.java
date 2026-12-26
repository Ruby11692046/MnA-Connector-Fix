package dev.mnafix.mixin;

import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.faction.IFaction;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.base.IModifiedSpellPart;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.items.sorcery.ItemSpell;
import com.mna.items.sorcery.SpellBook;
import com.mna.network.messages.to_server.SpellAdjustmentsMessage;
import com.mna.spells.crafting.SpellRecipe;
import java.util.List;
import java.util.Objects;
import legacyconnector.v1_20_1.Caps1201;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Spell-adjustment message server-side validation
 * (card 0my4seuoe242e5y4e53211o33295b).
 *
 * <p>Original (MnA 3.1.11, javap-verified): {@code Handle} only
 * checks {@code SpellRecipe.isValid()} (structure) and that the
 * held item is an {@code ItemSpell} but not a {@code SpellBook},
 * then writes the whole client-sent recipe NBT over the held
 * stack. {@code SpellRecipe.fromNBT} /
 * {@code ModifiedSpellPart.fromNBT} / {@code AttributeValuePair}
 * {@code setValue}/{@code setMultiplier} apply no clamping, so a
 * modified client can rewrite a cheap/empty spell into any
 * shape/component/modifier combination with arbitrary attribute
 * values and multipliers, a forged {@code overrideManaCost}, or a
 * cleared {@code mysterious} flag, for free.
 *
 * <p>The normal adjustment GUI ({@code ContainerSpellAdjustments})
 * only steps attribute values of the existing shape/component
 * (clamped to {@code [min - bonus, max + bonus]}, where bonus is
 * the allied faction's {@code getMaxModifierBonus}) and changes
 * the particle colour. This guard therefore accepts an incoming
 * recipe only when it is the same spell as the one already on the
 * held stack: same shape, same components in the same order, same
 * modifiers, same mysterious/override-affinity/override-mana-cost
 * state, attribute values inside the GUI-reachable range, and
 * multipliers unchanged. Anything else is rejected with the
 * original error message and the held stack is left untouched.
 * Particle colour stays free, as in the GUI.
 */
@Mixin(targets = "com.mna.network.messages.to_server.SpellAdjustmentsMessage", remap = false)
public abstract class SpellAdjustmentsGuardMixin {

    @Inject(method = "Handle(Lnet/minecraft/server/level/ServerLevel;"
            + "Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$validateAdjustment(ServerLevel level, ServerPlayer player,
            CallbackInfo ci) {
        SpellAdjustmentsMessage self = (SpellAdjustmentsMessage) (Object) this;
        ItemStack held = player.getItemInHand(self.getHand());
        if (!(held.getItem() instanceof ItemSpell) || held.getItem() instanceof SpellBook) {
            return; // original error path
        }
        SpellRecipe incoming;
        SpellRecipe original;
        try {
            incoming = SpellRecipe.fromNBT(self.getData());
            CompoundTag tag = held.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                    .copyTag();
            original = SpellRecipe.fromNBT(tag);
        } catch (Throwable t) {
            mnafix$reject(player, ci);
            return;
        }
        if (!incoming.isValid() || !original.isValid()
                || !mnafix$sameSpell(player, original, incoming)) {
            mnafix$reject(player, ci);
        }
    }

    @Unique
    private static void mnafix$reject(ServerPlayer player, CallbackInfo ci) {
        player.sendSystemMessage(Component
                .literal("Error setting spell data values; serverside validation failed!")
                .withStyle(ChatFormatting.RED));
        ci.cancel();
    }

    @Unique
    private static boolean mnafix$sameSpell(ServerPlayer player, SpellRecipe original,
            SpellRecipe incoming) {
        if (original.isMysterious() != incoming.isMysterious()
                || original.hasOverrideAffinity() != incoming.hasOverrideAffinity()
                || original.hasOverrideManaCost() != incoming.hasOverrideManaCost()) {
            return false;
        }
        if (original.hasOverrideManaCost()
                && Float.compare(original.getManaCost(), incoming.getManaCost()) != 0) {
            return false;
        }
        if (original.hasOverrideAffinity()
                && original.getHighestAffinity() != incoming.getHighestAffinity()) {
            return false;
        }
        List<?> originalModifiers = original.getModifiers();
        List<?> incomingModifiers = incoming.getModifiers();
        if (originalModifiers.size() != incomingModifiers.size()) {
            return false;
        }
        for (int i = 0; i < originalModifiers.size(); i++) {
            if (!Objects.equals(originalModifiers.get(i), incomingModifiers.get(i))) {
                return false;
            }
        }
        if (!mnafix$samePart(player, original.getShape(), incoming.getShape())) {
            return false;
        }
        List<? extends IModifiedSpellPart<?>> originalComponents = original.getComponents();
        List<? extends IModifiedSpellPart<?>> incomingComponents = incoming.getComponents();
        if (originalComponents.size() != incomingComponents.size()) {
            return false;
        }
        for (int i = 0; i < originalComponents.size(); i++) {
            if (!mnafix$samePart(player, originalComponents.get(i), incomingComponents.get(i))) {
                return false;
            }
        }
        return true;
    }

    @Unique
    private static boolean mnafix$samePart(ServerPlayer player,
            IModifiedSpellPart<?> original, IModifiedSpellPart<?> incoming) {
        if (original == null || incoming == null
                || original.getPart() == null || incoming.getPart() == null) {
            return original == incoming;
        }
        if (!Objects.equals(original.getPart().getRegistryName(),
                incoming.getPart().getRegistryName())) {
            return false;
        }
        for (Attribute attribute : original.getContainedAttributes()) {
            float value = incoming.getValueWithoutMultipliers(attribute);
            float bonus = mnafix$factionBonus(player, attribute);
            float min = original.getMinimumValue(attribute) - bonus;
            float max = original.getMaximumValue(attribute) + bonus;
            // A value already outside the GUI range (pre-existing
            // spell) may be kept or moved back toward the range,
            // but never pushed further out.
            float originalValue = original.getValueWithoutMultipliers(attribute);
            float low = Math.min(min, originalValue);
            float high = Math.max(max, originalValue);
            if (!Float.isFinite(value) || value < low - 1.0E-4F || value > high + 1.0E-4F) {
                return false;
            }
            if (Float.compare(original.getMultiplier(attribute),
                    incoming.getMultiplier(attribute)) != 0) {
                return false;
            }
        }
        return true;
    }

    @Unique
    private static float mnafix$factionBonus(ServerPlayer player, Attribute attribute) {
        try {
            IPlayerProgression progression = Caps1201
                    .getCapability(player, PlayerProgressionProvider.PROGRESSION)
                    .orElse(null);
            if (progression == null) {
                return 0.0F;
            }
            IFaction faction = progression.getAlliedFaction();
            return faction == null ? 0.0F : Math.max(0.0F, faction.getMaxModifierBonus(attribute));
        } catch (Throwable t) {
            return 0.0F;
        }
    }
}

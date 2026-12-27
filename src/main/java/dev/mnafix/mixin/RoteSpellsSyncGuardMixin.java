package dev.mnafix.mixin;

import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.faction.IFaction;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.base.IModifiedSpellPart;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.items.ItemInit;
import com.mna.items.sorcery.ItemSpell;
import com.mna.items.sorcery.SpellBook;
import com.mna.network.messages.to_server.RoteSpellsSyncMessageToServer;
import com.mna.spells.crafting.SpellRecipe;
import java.util.List;
import legacyconnector.v1_20_1.Caps1201;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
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
 * Rote-spell sync message server-side validation
 * (card 0my4setyl1l0k6h4c240a3h2v432u).
 *
 * <p>Original (MnA 3.1.11, javap-verified): {@code Handle} reads
 * the player's tier into a variable it never uses, then stores
 * every client-sent stack whose recipe {@code isValid()} into the
 * rote inventory as-is, whatever the item type or count, and
 * replaces invalid recipes with an empty spell. The rote
 * inventory holds 16 slots ({@code SpellInventory(16)}; the
 * normal client also sends 16), so a 17th stack makes
 * {@code setItem(16)} throw. Attribute values and multipliers are
 * read from NBT without clamping, and complexity ignores
 * multipliers, so a forged multiplier bypasses complexity/mana
 * scaling.
 *
 * <p>Unlearned or tier-insufficient recipes are deliberately not
 * rejected here: casting is already closed server-side
 * ({@code BookOfRote.use} requires rote shape/components and rote
 * modifiers for changed attributes; {@code SpellCaster.PlayerCast}
 * checks unlock, tier, complexity, reagents and mana), and
 * rejecting at sync time would erase existing rote spells after a
 * rote reset when the GUI next syncs. What this guard closes is
 * what casting does not: list overflow, non-spell items, stacked
 * counts, out-of-range attribute values, forged multipliers, and
 * mysterious/override-affinity flags the rote GUI never produces.
 * Stored multipliers are 1 on every normal path: multiplier
 * adjusters run at CASTING/SPELL_TOOLTIP stage only, not at the
 * SPELLCRAFTING_MANA_COST_ESTIMATE stage the rote GUI uses, and
 * the GUI attribute stepping writes values within
 * {@code [min + minBonus, max + maxBonus]} of the allied faction.
 * Attribute-changed legitimate spells (including faction-bonus
 * values), particle colour, custom name and icon stay accepted.
 * Anything else becomes an empty spell, matching the original
 * invalid-recipe behaviour.
 */
@Mixin(targets = "com.mna.network.messages.to_server.RoteSpellsSyncMessageToServer",
        remap = false)
public abstract class RoteSpellsSyncGuardMixin {

    @Unique
    private static final int mnafix$ROTE_SLOTS = 16;

    @Inject(method = "Handle(Lnet/minecraft/server/level/ServerLevel;"
            + "Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At("HEAD"), remap = false)
    private void mnafix$sanitize(ServerLevel level, ServerPlayer player, CallbackInfo ci) {
        RoteSpellsSyncMessageToServer self =
                (RoteSpellsSyncMessageToServer) (Object) this;
        List<ItemStack> inventory = self.getInventory();
        if (inventory.size() > mnafix$ROTE_SLOTS) {
            inventory.subList(mnafix$ROTE_SLOTS, inventory.size()).clear();
        }
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.get(i);
            if (mnafix$acceptable(player, stack)) {
                stack.setCount(1);
            } else {
                inventory.set(i, new ItemStack(
                        (net.minecraft.world.item.Item) ItemInit.SPELL.get()));
            }
        }
    }

    @Unique
    private static boolean mnafix$acceptable(ServerPlayer player, ItemStack stack) {
        if (stack == null || stack.isEmpty()
                || !(stack.getItem() instanceof ItemSpell)
                || stack.getItem() instanceof SpellBook) {
            return false;
        }
        SpellRecipe recipe;
        try {
            CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                    .copyTag();
            recipe = SpellRecipe.fromNBT(tag);
        } catch (Throwable t) {
            return false;
        }
        if (!recipe.isValid() || recipe.isMysterious() || recipe.hasOverrideAffinity()) {
            return false;
        }
        if (!mnafix$partInRange(player, recipe.getShape())) {
            return false;
        }
        for (IModifiedSpellPart<?> component : recipe.getComponents()) {
            if (!mnafix$partInRange(player, component)) {
                return false;
            }
        }
        return true;
    }

    @Unique
    private static boolean mnafix$partInRange(ServerPlayer player,
            IModifiedSpellPart<?> part) {
        if (part == null || part.getPart() == null) {
            return false;
        }
        for (Attribute attribute : part.getContainedAttributes()) {
            float value = part.getValueWithoutMultipliers(attribute);
            float multiplier = part.getMultiplier(attribute);
            float low = part.getMinimumValue(attribute)
                    + mnafix$factionBonus(player, attribute, false);
            float high = part.getMaximumValue(attribute)
                    + mnafix$factionBonus(player, attribute, true);
            if (!Float.isFinite(value) || value < low - 1.0E-4F || value > high + 1.0E-4F
                    || Float.compare(multiplier, 1.0F) != 0) {
                return false;
            }
        }
        return true;
    }

    @Unique
    private static float mnafix$factionBonus(ServerPlayer player, Attribute attribute,
            boolean max) {
        try {
            IPlayerProgression progression = Caps1201
                    .getCapability(player, PlayerProgressionProvider.PROGRESSION)
                    .orElse(null);
            if (progression == null) {
                return 0.0F;
            }
            IFaction faction = progression.getAlliedFaction();
            if (faction == null) {
                return 0.0F;
            }
            return max ? Math.max(0.0F, faction.getMaxModifierBonus(attribute))
                    : Math.min(0.0F, faction.getMinModifierBonus(attribute));
        } catch (Throwable t) {
            return 0.0F;
        }
    }
}

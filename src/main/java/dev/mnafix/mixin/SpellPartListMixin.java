package dev.mnafix.mixin;

import com.mna.api.capabilities.IPlayerRoteSpells;
import com.mna.api.spells.SpellCraftingContext;
import com.mna.api.spells.base.ISpellComponent;
import com.mna.gui.widgets.SpellPartList;
import com.mna.recipes.ItemAndPatternRecipe;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iteration 16 (0.14.0): inscription table freeze with Magichem.
 *
 * <p>Root cause (jstack, LC 0.5.6 release + Magichem 0.5.2):
 * {@code GuiInscriptionTable.init -> SpellPartList.reInit ->
 * validParts} streams ALL client recipes per spell part and calls
 * LC's {@code RecipeCompat.getId(recipe)} on each -- itself a linear
 * scan of all recipes (the 1.21.1 stand-in for 1.20.1's O(1)
 * {@code Recipe.getId()}). With Magichem's ~10k recipes that is
 * parts x recipes x recipes on the render thread: minutes-long
 * freeze on open, exactly the user report. Without Magichem it was
 * merely slow. A mixin on LC's RecipeCompat itself is dropped by
 * LC's mixin gate (verified: still froze), so reimplement
 * {@code validParts} here with the O(1) holder lookup it actually
 * wants: the recipe whose id equals the component's registry name
 * ({@code RecipeManager.byKey}). Logic is otherwise byte-for-byte
 * the original (rote/silver/craftable/tier checks, same order).
 */
@Mixin(value = SpellPartList.class, remap = false)
public abstract class SpellPartListMixin {

    @Shadow(remap = false)
    @Final
    private int tier;

    @Shadow(remap = false)
    @Final
    private IPlayerRoteSpells rote;

    @Shadow(remap = false)
    @Final
    private boolean roteOnly;

    @Inject(method = "validParts", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$validPartsByKey(
            ISpellComponent component, CallbackInfoReturnable<Boolean> cir) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.player.isCreative() && roteOnly && !rote.isRote(component)) {
            cir.setReturnValue(false);
            return;
        }
        if (!roteOnly && component.isSilverSpell()) {
            cir.setReturnValue(false);
            return;
        }
        boolean craftable = component.isCraftable(new SpellCraftingContext(minecraft.player));
        var holder = minecraft.level.getRecipeManager().byKey(component.getRegistryName());
        if (holder.isPresent() && holder.get().value() instanceof ItemAndPatternRecipe recipe) {
            craftable = craftable && recipe.getTier() <= tier;
        }
        cir.setReturnValue(craftable);
    }
}

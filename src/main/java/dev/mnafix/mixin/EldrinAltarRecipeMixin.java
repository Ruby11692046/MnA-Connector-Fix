package dev.mnafix.mixin;

import dev.mnafix.PatternRecipeLookup;
import java.util.Optional;
import net.minecraft.world.Container;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Iteration 21: same lossy-bridge break as the manaweaving altar
 * (see {@link PatternRecipeLookup}), on the Eldrin altar's
 * {@code cacheRecipe} lookup, which also builds an
 * {@code ItemAndPatternCraftingInventory}. Fixed together because it
 * is the identical proven mechanism, not a guess.
 */
@Mixin(targets = "com.mna.blocks.tileentities.EldrinAltarTile", remap = false)
public abstract class EldrinAltarRecipeMixin {

    @Redirect(method = "cacheRecipe(Lnet/minecraft/world/entity/player/Player;Z)Z",
            at = @At(value = "INVOKE",
                    target = "Lorg/kylepitcock/legacyconnector/v1_20_1/migrate/RecipeCompat;"
                            + "getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeManager;"
                            + "Lnet/minecraft/world/item/crafting/RecipeType;"
                            + "Lnet/minecraft/world/Container;"
                            + "Lnet/minecraft/world/level/Level;)Ljava/util/Optional;"),
            remap = false)
    private static Optional mnafix$patternRecipeFor(RecipeManager manager, RecipeType type,
                                                    Container container, Level level) {
        return PatternRecipeLookup.getRecipeFor(manager, type, container, level);
    }
}

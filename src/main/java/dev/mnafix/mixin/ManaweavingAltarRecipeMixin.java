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
 * Iteration 21: route the altar's recipe lookup around LC's lossy
 * container bridge (see {@link PatternRecipeLookup}). Without this,
 * {@code MatchesRecipe} always sees an empty result and altar
 * crafting never starts, even with the exact 1.20.1 items+patterns.
 */
@Mixin(targets = "com.mna.blocks.tileentities.ManaweavingAltarTile", remap = false)
public abstract class ManaweavingAltarRecipeMixin {

    @Redirect(method = "MatchesRecipe(Lnet/minecraft/world/entity/player/Player;)Z",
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

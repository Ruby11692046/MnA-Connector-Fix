package dev.mnafix.mixin;

import java.util.Optional;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * RuneForge {@code cacheRecipe()} looks up arcane-furnace, then
 * campfire, smelting and blasting recipes, all with the same
 * temporary {@code CraftingContainer} holding the single input stack.
 * In 1.20.1 every one of those recipe types matched against a plain
 * {@code Container}. In 1.21.1 the three vanilla cooking types are
 * {@code AbstractCookingRecipe}, whose {@code matches} and
 * {@code assemble} take a {@code SingleRecipeInput}; LC's
 * {@code RecipeCompat} bridge converts the container to a
 * {@code CraftingInput}, so the first cooking recipe scanned throws
 * {@code ClassCastException: CraftingInput cannot be cast to
 * SingleRecipeInput} whenever the input has no arcane-furnace recipe
 * (measured with diamond in bundle20261226; bone, which has an
 * arcane-furnace recipe, never reaches the cooking lookups).
 *
 * <p>Both bridge calls in {@code cacheRecipe()} are redirected:
 * cooking types are searched and assembled with a
 * {@code SingleRecipeInput} of the same stack, restoring the 1.20.1
 * outcome (match or no match, never an exception). The
 * arcane-furnace lookup keeps the previous bridge semantics exactly:
 * the container as a {@code CraftingInput} through
 * {@code RecipeManager.getRecipeFor}, unwrapping the holder the way
 * {@code RecipeCompat} does.
 */
@Mixin(targets = "com.mna.blocks.tileentities.RuneForgeTile", remap = false)
public abstract class RuneForgeCookingRecipeMixin {

    @Redirect(method = "cacheRecipe()Z",
            at = @At(value = "INVOKE",
                    target = "Lorg/kylepitcock/legacyconnector/v1_20_1/migrate/RecipeCompat;"
                            + "getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeManager;"
                            + "Lnet/minecraft/world/item/crafting/RecipeType;"
                            + "Lnet/minecraft/world/Container;"
                            + "Lnet/minecraft/world/level/Level;)Ljava/util/Optional;"),
            remap = false)
    private static Optional mnafix$recipeFor(RecipeManager manager, RecipeType type,
                                              Container container, Level level) {
        if (type == RecipeType.CAMPFIRE_COOKING
                || type == RecipeType.SMELTING
                || type == RecipeType.BLASTING) {
            return manager.getRecipeFor(type,
                    new SingleRecipeInput(container.getItem(0)), level)
                    .map(holder -> ((RecipeHolder<?>) holder).value());
        }
        if (container instanceof CraftingContainer crafting) {
            return manager.getRecipeFor(type, crafting.asCraftInput(), level)
                    .map(holder -> ((RecipeHolder<?>) holder).value());
        }
        return Optional.empty();
    }

    @Redirect(method = "cacheRecipe()Z",
            at = @At(value = "INVOKE",
                    target = "Lorg/kylepitcock/legacyconnector/v1_20_1/migrate/RecipeCompat;"
                            + "assemble(Lnet/minecraft/world/item/crafting/Recipe;"
                            + "Lnet/minecraft/world/Container;"
                            + "Lnet/minecraft/core/RegistryAccess;)"
                            + "Lnet/minecraft/world/item/ItemStack;"),
            remap = false)
    private static ItemStack mnafix$assemble(Recipe recipe, Container container,
                                             RegistryAccess registryAccess) {
        if (recipe instanceof AbstractCookingRecipe cooking) {
            return cooking.assemble(
                    new SingleRecipeInput(container.getItem(0)), registryAccess);
        }
        // cacheRecipe only assembles the three cooking types; anything
        // else keeps the no-result outcome instead of guessing through
        // the lossy bridge.
        return ItemStack.EMPTY;
    }
}

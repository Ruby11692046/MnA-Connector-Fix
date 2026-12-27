package dev.mnafix.mixin;
import com.aranaira.magichem.block.entity.ext.AbstractDistillationBlockEntity;
import com.aranaira.magichem.recipe.DistillationFabricationRecipe;
import com.aranaira.magichem.recipe.FluidDistillationFabricationRecipe;
import dev.mnafix.MagichemOverflowDrop;
import java.util.function.Function;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
/** Q5: addItem remainder was discarded; drop it at the device. */
@Pseudo
@Mixin(targets = "com.aranaira.magichem.block.entity.ext.AbstractDistillationBlockEntity", remap = false)
public abstract class MagichemDistillationOverflowDropMixin {
    @Redirect(method = "craftItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/SimpleContainer;addItem(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;"),
        remap = false)
    private static ItemStack mnafix$craftItemOverflow(SimpleContainer c, ItemStack s,
            AbstractDistillationBlockEntity be, DistillationFabricationRecipe r, int slot, Function f) {
        return MagichemOverflowDrop.addOrDrop(c, s, be);
    }
    @Redirect(method = "craftFluid", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/SimpleContainer;addItem(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;"),
        remap = false)
    private static ItemStack mnafix$craftFluidOverflow(SimpleContainer c, ItemStack s,
            AbstractDistillationBlockEntity be, FluidDistillationFabricationRecipe r, Function f) {
        return MagichemOverflowDrop.addOrDrop(c, s, be);
    }
}

package dev.mnafix.mixin;

import com.mna.interop.jei.ingredients.ManaweavePatternIngredient;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Guard: pattern recipe absent (datapack removal) -> getPattern null -> NPE in JEI hover/render. */
@Mixin(targets = "com.mna.interop.jei.ingredients.ManaweavePatternIngredientRenderer", remap = false)
public abstract class ManaweavePatternRendererGuardMixin {
    @Inject(method = "getTooltip(Lcom/mna/interop/jei/ingredients/ManaweavePatternIngredient;Lnet/minecraft/world/item/TooltipFlag;)Ljava/util/List;",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$tooltipNullPattern(ManaweavePatternIngredient ingredient, TooltipFlag flag,
                                           CallbackInfoReturnable<List<Component>> cir) {
        if (ingredient != null && Minecraft.getInstance().level != null
                && ingredient.getPattern(Minecraft.getInstance().level) == null) {
            cir.setReturnValue(List.of(Component.literal(String.valueOf(ingredient.getWeaveId()))));
        }
    }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lcom/mna/interop/jei/ingredients/ManaweavePatternIngredient;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$renderNullPattern(net.minecraft.client.gui.GuiGraphics graphics,
                                          ManaweavePatternIngredient ingredient, CallbackInfo ci) {
        if (ingredient != null && Minecraft.getInstance().level != null
                && ingredient.getPattern(Minecraft.getInstance().level) == null) {
            ci.cancel();
        }
    }
}

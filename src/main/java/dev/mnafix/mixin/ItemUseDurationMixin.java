package dev.mnafix.mixin;

import dev.mnafix.LegacyUseDuration;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iteration 10 (0.9.0): when the 1.21.1
 * {@code Item.getUseDuration(ItemStack, LivingEntity)} returns 0,
 * fall back to the item's legacy 1.20.1
 * {@code getUseDuration(ItemStack)} override if it declares one
 * (see {@link LegacyUseDuration} for the measurement: 109 of 927
 * mna items, manaweaver wands first among them).
 *
 * <p>Injecting into {@code Item} itself means vanilla superclass
 * overrides (BowItem 72000, food durations, ...) are untouched:
 * they never execute this method body, and a non-zero return here
 * is never overridden. Vanilla items declare no legacy 1-arg
 * method, so they keep returning 0 exactly as in 1.21.1.
 */
@Mixin(value = Item.class, remap = false)
public abstract class ItemUseDurationMixin {

    @Inject(method = "getUseDuration(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)I",
            at = @At("RETURN"), cancellable = true, remap = false)
    private void mnafix$legacyUseDuration(ItemStack stack, LivingEntity entity,
                                          CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValue() == 0) {
            int legacy = LegacyUseDuration.legacyDuration((Item) (Object) this, stack);
            if (legacy > 0) {
                cir.setReturnValue(legacy);
            }
        }
    }
}

package dev.mnafix.mixin;

import com.mna.entities.constructs.ai.ConstructEatItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Eating must consume exactly one item from the eating hand
 * (card 0my466xwh3m395g5c0639252p5e1t, found by sister-c bug hunt
 * 0my456oz62p3d621i144514341a43: bread 10 in the main hand and
 * emerald 7 in the off hand both ended up empty).
 *
 * <p>Original ConstructEatItem.tick(), when the eat counter
 * finishes, copies the hand stack for ConstructEatItemEvent and
 * then sets the whole hand to ItemStack.EMPTY, deleting the
 * entire stack instead of one item. If the task runs again it
 * then empties the other hand the same way.
 *
 * <p>Fix: redirect that setItemInHand(hand, EMPTY) call so it
 * shrinks the current hand stack by one instead (clearing the
 * hand only when the last item is eaten). The other hand is
 * never touched. Mojmap names, remap = false (LegacyConnector).
 * The redirect target owner must be AbstractGolem, matching the
 * original invokevirtual owner (asEntity() returns AbstractGolem);
 * naming LivingEntity finds 0 targets and fails injection.
 */
@Mixin(value = ConstructEatItem.class, remap = false)
public abstract class ConstructEatItemConsumeMixin {

    @Redirect(method = "tick()V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/animal/AbstractGolem;setItemInHand("
                            + "Lnet/minecraft/world/InteractionHand;"
                            + "Lnet/minecraft/world/item/ItemStack;)V"),
            remap = false)
    private void mnafix$eatOne(AbstractGolem entity, InteractionHand hand,
                               ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            // Not the original clear-the-hand call; pass through.
            entity.setItemInHand(hand, stack);
            return;
        }
        ItemStack held = entity.getItemInHand(hand);
        if (held == null || held.isEmpty()) {
            entity.setItemInHand(hand, ItemStack.EMPTY);
        } else if (held.getCount() > 1) {
            held.shrink(1);
        } else {
            entity.setItemInHand(hand, ItemStack.EMPTY);
        }
    }
}

package dev.mnafix.mixin;

import com.mna.entities.constructs.ai.ConstructPlaceBlock;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * One placed block must consume exactly one item
 * (card 0my466xwh3m395g5c0639252p5e1t, found by sister-c bug hunt
 * 0my456oz62p3d621i144514341a43: dirt 10 -> 8 after one placement).
 *
 * <p>Original ConstructPlaceBlock.tick() passes the construct's
 * live hand stack into BlockPlaceContext and calls
 * BlockItem.place(context), which already shrinks the stack by one
 * on success (the fake player is not in creative mode). The task
 * then calls stack.shrink(1) again on SUCCESS/CONSUME, consuming
 * two items per placed block.
 *
 * <p>Fix: redirect the place() call so a consuming result leaves
 * the hand stack at exactly (count before - 1), whatever place()
 * itself did, and redirect the task's own shrink(1) to a no-op.
 * A non-consuming result (FAIL/PASS) leaves the stack untouched,
 * as before. Mojmap names, remap = false (LegacyConnector).
 */
@Mixin(value = ConstructPlaceBlock.class, remap = false)
public abstract class ConstructPlaceBlockConsumeMixin {

    @Redirect(method = "tick()V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/BlockItem;place("
                            + "Lnet/minecraft/world/item/context/BlockPlaceContext;)"
                            + "Lnet/minecraft/world/InteractionResult;"),
            remap = false)
    private InteractionResult mnafix$placeConsumingOne(BlockItem item,
                                                       BlockPlaceContext context) {
        ItemStack stack = context.getItemInHand();
        int before = stack == null ? 0 : stack.getCount();
        InteractionResult result = item.place(context);
        if (result != null && result.consumesAction() && stack != null && before > 0) {
            // Exactly one item for one placed block, regardless of
            // whether place() shrank the stack itself.
            stack.setCount(before - 1);
        }
        return result;
    }

    @Redirect(method = "tick()V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"),
            remap = false)
    private void mnafix$skipSecondShrink(ItemStack stack, int amount) {
        // Consumption is normalised in mnafix$placeConsumingOne;
        // the original extra shrink(1) is the double-consume bug.
    }
}

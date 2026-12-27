package dev.mnafix;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
/** Q3/Q5 (card 0my570yu): never silently discard a remainder. */
public final class MagichemOverflowDrop {
    private MagichemOverflowDrop() {}
    public static ItemStack addOrDrop(SimpleContainer container, ItemStack stack, BlockEntity be) {
        ItemStack remainder = container.addItem(stack);
        drop(remainder, be);
        return remainder;
    }
    public static void drop(ItemStack stack, BlockEntity be) {
        if (stack == null || stack.isEmpty() || be == null) return;
        Level level = be.getLevel();
        if (level == null || level.isClientSide()) return;
        ItemEntity e = new ItemEntity(level,
            be.getBlockPos().getX() + 0.5, be.getBlockPos().getY() + 1.0, be.getBlockPos().getZ() + 0.5,
            stack.copy());
        level.addFreshEntity(e);
    }
}

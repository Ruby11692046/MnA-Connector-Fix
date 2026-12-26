package dev.mnafix.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/**
 * Runescribing table quick-move source cleanup fix
 * (card 0my4iwdth0y323i2159136y6b2u08).
 *
 * <p>Original {@code ContainerRunescribingTable.quickMoveStack}
 * (MnA 3.1.11, javap-verified): menu slots 0-4 are hammer / chisel /
 * rune pattern / guide (recipe scrap, max 1) / paper, 5-29 are the
 * 5x5 pattern (recipe scrap) slots, 30+ are the player inventory.
 * When a pattern slot (5-29) shift-click successfully moves one scrap
 * into the empty guide slot (3), the original returns
 * {@code ItemStack.EMPTY} immediately, skipping the tail cleanup that
 * every other successful path runs: {@code slot.set(EMPTY)} when the
 * source stack is exhausted, otherwise {@code slot.setChanged()}.
 * A single scrap therefore leaves a count-0 stack in the pattern slot
 * (hasItem false, saved as empty, so no duplication or loss), and a
 * larger stack keeps the correct remainder but without the source
 * setChanged. The early EMPTY return also breaks the vanilla
 * convention of returning a copy of the moved stack.
 *
 * <p>This overwrite is the original body with that one early return
 * merged into the tail cleanup; all move ranges and fallbacks
 * (guide -&gt; pattern then player, pattern -&gt; guide then player,
 * other container slots -&gt; player, player -&gt; container) are
 * unchanged. Method name is the mojmap name LegacyConnector exposes
 * at runtime, remap = false, following the quick-move SPEC mixins.
 * Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(targets = "com.mna.gui.containers.block.ContainerRunescribingTable", remap = false)
public abstract class RunescribingTableQuickMoveMixin extends AbstractContainerMenu {

    protected RunescribingTableQuickMoveMixin() {
        super(null, -1);
    }

    /**
     * @author mnafix
     * @reason pattern -&gt; guide success returned EMPTY early and
     *         skipped the source set(EMPTY)/setChanged tail cleanup;
     *         run the same cleanup and return the moved copy.
     */
    @Overwrite(remap = false)
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index < 30) {
                if (index == 3) {
                    // guide -> pattern, then player inventory
                    if (!this.moveItemStackTo(stack, 5, 30, false)
                            && !this.moveItemStackTo(stack, 30, this.slots.size(), true)) {
                        return ItemStack.EMPTY;
                    }
                } else if (index >= 5 && index <= 29) {
                    // pattern -> guide, then player inventory.
                    // Original returned EMPTY on guide success here,
                    // skipping the cleanup below.
                    if (!this.moveItemStackTo(stack, 3, 4, true)
                            && !this.moveItemStackTo(stack, 30, this.slots.size(), true)) {
                        return ItemStack.EMPTY;
                    }
                } else {
                    // other container slots -> player inventory
                    if (!this.moveItemStackTo(stack, 30, this.slots.size(), true)) {
                        return ItemStack.EMPTY;
                    }
                }
            } else {
                // player inventory -> container
                if (!this.moveItemStackTo(stack, 0, 30, false)) {
                    return ItemStack.EMPTY;
                }
            }
            if (stack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }
}

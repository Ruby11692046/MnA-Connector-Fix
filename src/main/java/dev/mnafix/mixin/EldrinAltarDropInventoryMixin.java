package dev.mnafix.mixin;

import com.mna.blocks.tileentities.EldrinAltarTile;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * EldrinAltar break-drop fix (card 0my4nefnl34585a5a3z6c285y321q).
 *
 * <p>Original (MnA 3.1.11, javap-verified): {@code EldrinAltarBlock}
 * extends {@code PedestalBlock}, whose {@code onRemove} calls the
 * private {@code dropInventory(Level, BlockPos)} when the block
 * changes. That helper only drops contents when the block entity is
 * a {@code PedestalTile}; {@code EldrinAltarTile} is a
 * {@code MultiblockTile} (1-slot {@code Container}), so the altar's
 * slot-0 item silently vanishes on break (E2-measured on
 * bundle20261226: emerald inside, break drops only the altar item;
 * runeforge and altar_of_arcana contents do drop).
 *
 * <p>Fix: at HEAD of {@code dropInventory}, server side only, if the
 * block entity is an {@code EldrinAltarTile}, drop its container
 * contents exactly like the pedestal path
 * ({@code Containers.dropContents}), then also drop
 * {@code collectedItems} -- the physical stacks
 * {@code cacheRecipe} removed via {@code removeItem(0, 1)} from the
 * altar slot and surrounding pedestals -- and clear the list so a
 * repeated call cannot duplicate them. Scope judgement:
 * {@code consumedPower} is accumulated eldrin power with no item
 * form, and {@code lastCraft*} fields are a re-craft record (copies),
 * so neither is dropped; dropping them would duplicate items.
 * Pedestal behaviour is untouched (the original body still runs).
 *
 * <p>Target descriptor taken from the LC-translated MnA jar:
 * {@code dropInventory(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V}.
 * Register in the common {@code mixins} list (server-side break).
 */
@Mixin(targets = "com.mna.blocks.runeforging.PedestalBlock", remap = false)
public abstract class EldrinAltarDropInventoryMixin {

    @Inject(method = "dropInventory(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V",
            at = @At("HEAD"), remap = false)
    private void mnafix$dropEldrinAltarContents(Level level, BlockPos pos, CallbackInfo ci) {
        if (level.isClientSide()) {
            return;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof EldrinAltarTile altar)) {
            return;
        }
        Containers.dropContents(level, pos, altar);
        for (EldrinAltarTile.CollectedItem collected : altar.getCollectedItems()) {
            ItemStack stack = collected.stack;
            if (stack != null && !stack.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        altar.getCollectedItems().clear();
    }
}

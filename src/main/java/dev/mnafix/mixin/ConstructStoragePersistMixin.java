package dev.mnafix.mixin;

import com.mna.api.entities.construct.IConstructConstruction;
import com.mna.entities.constructs.animated.Construct;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Construct storage inventory persistence
 * (card 0my466kk930570t5l2x2e681k640v, found by sister-c bug hunt
 * 0my456oz62p3d621i144514341a43).
 *
 * <p>Original Construct.addAdditionalSaveData writes composition,
 * owner, currentGoal, mana and fluid, but never the storage
 * {@code inventory} NonNullList; saveAllItems/loadAllItems are only
 * used by the packet sync path (getPacketData/handlePacketData,
 * key {@code "inv"}). The 1.20.1 original is the same, so storage
 * contents vanished on chunk reload / server restart while hand
 * items and hat survived. E2 measured gold x13 + iron x5 in a
 * 9-slot storage torso becoming all empty after an NBT roundtrip.
 *
 * <p>Fix: at TAIL of addAdditionalSaveData, write the inventory
 * under the same {@code "inv"} key and ContainerHelper format the
 * packet path already uses. At TAIL of readAdditionalSaveData
 * (composition already read and recalculateAll already sized the
 * inventory), clear the slots and load it back. Saved slots beyond
 * the current size are kept by expanding the list instead of being
 * discarded, so they survive until the parts provide the slots
 * again or a later recalculateAll drops them (below); old saves
 * without {@code "inv"} load exactly as before.
 *
 * <p>recalculateAll also truncated the inventory to the new size
 * and silently discarded the excess. At HEAD of recalculateAll,
 * on the server side only, stacks in slots that are about to be
 * truncated are dropped at the construct instead. The client copy
 * is left alone (the server drops are the real ones, and the
 * packet sync rewrites the client inventory).
 *
 * <p>Mojmap names, remap = false (LegacyConnector runtime names).
 * Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(value = Construct.class, remap = false)
public abstract class ConstructStoragePersistMixin {

    @Shadow
    private NonNullList<ItemStack> inventory;

    @Shadow
    private IConstructConstruction constructCapabilities;

    @Inject(method = "addAdditionalSaveData(Lnet/minecraft/nbt/CompoundTag;)V",
            at = @At("TAIL"), remap = false)
    private void mnafix$saveStorage(CompoundTag tag, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        CompoundTag inv = new CompoundTag();
        ContainerHelper.saveAllItems(inv, this.inventory, self.registryAccess());
        tag.put("inv", inv);
    }

    @Inject(method = "readAdditionalSaveData(Lnet/minecraft/nbt/CompoundTag;)V",
            at = @At("TAIL"), remap = false)
    private void mnafix$loadStorage(CompoundTag tag, CallbackInfo ci) {
        if (!tag.contains("inv", Tag.TAG_COMPOUND)) {
            return;
        }
        Entity self = (Entity) (Object) this;
        CompoundTag inv = tag.getCompound("inv");
        // Size the temp list to the highest saved slot so nothing is
        // dropped by loadAllItems when the current parts give fewer
        // slots than the save had.
        int needed = this.inventory.size();
        ListTag items = inv.getList(ContainerHelper.TAG_ITEMS, Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); i++) {
            int slot = items.getCompound(i).getByte("Slot") & 255;
            needed = Math.max(needed, slot + 1);
        }
        NonNullList<ItemStack> loaded =
                NonNullList.withSize(needed, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(inv, loaded, self.registryAccess());
        for (int i = 0; i < loaded.size(); i++) {
            if (i < this.inventory.size()) {
                this.inventory.set(i, loaded.get(i));
            } else {
                this.inventory.add(loaded.get(i));
            }
        }
    }

    @Inject(method = "recalculateAll()V", at = @At("HEAD"), remap = false)
    private void mnafix$dropTruncatedStorage(CallbackInfo ci) {
        if (this.constructCapabilities == null || this.inventory == null) {
            return;
        }
        Entity self = (Entity) (Object) this;
        if (self.level() == null || self.level().isClientSide) {
            return;
        }
        int newSize = this.constructCapabilities.calculateInventorySize();
        for (int i = Math.max(newSize, 0); i < this.inventory.size(); i++) {
            ItemStack stack = this.inventory.get(i);
            if (stack != null && !stack.isEmpty()) {
                self.spawnAtLocation(stack.copy());
            }
        }
    }
}

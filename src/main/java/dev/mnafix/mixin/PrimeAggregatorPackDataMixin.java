package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.PrimeAggregatorBlockEntity;
import com.aranaira.magichem.registry.BlockRegistry;
import dev.mnafix.BreakDischargeGate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * PrimeAggregator pack/unpack implementation (guest1, card
 * 0my45rrm26c205i6w4p6d5n5n2c4v, suspect 1).
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6..., source
 * PrimeAggregatorBlockEntity.java:1491-1498, re-verified by guest1
 * 2026-12-26): {@code packDataToBlockItem()} and
 * {@code unpackDataFromNBT(CompoundTag)} are both empty bodies, while
 * the class implements {@code IKeepsInventoryOnBreak} and
 * PrimeAggregatorBlock.onRemove (m_6810_) calls pack on every block
 * change. Breaking the device therefore drops nothing of its 7-slot
 * inventory (SLOT_ITEM_INPUT 0, SLOT_MATERIA_INPUT 1,
 * SLOT_BOTTLES_OUTPUT 2, SLOT_PROGRESS_HOLDER 3, outputs 4-6).
 * The pre-fix behaviour is E1 evidence only; real-client
 * reproduction was not confirmed (see README Unverified).
 *
 * <p>Fix (the empty originals are cancelled; nothing else is skipped,
 * since the bodies were empty): pack follows the AlchemicalNexus /
 * Centrifuge precedent (AlchemicalNexusBlockEntity.java:549-588,
 * CentrifugeBlockEntity.java:278-289) -- a new
 * {@code ItemStack(BlockRegistry.PRIME_AGGREGATOR.get())} carrying
 * {@code {"inventory": itemHandler.serializeNBT()}} is dropped with
 * {@code Containers.dropItemStack}. Unpack restores it only when the
 * recorded {@code Size == SLOT_COUNT (7)}, the Nexus guard. The
 * holder tag is stamped onto the holder stack at pack time (see
 * below); without that stamp the serialized inventory carries no
 * craft tag, because the original never writes one onto the
 * in-progress holder during tick / save.
 *
 * <p>Placement path (verified in source):
 * {@code TooltipLoreBlockItem.place()} calls
 * {@code IKeepsInventoryOnBreak.unpackDataFromNBT(stack tag)} after
 * {@code super.place()}, and PrimeAggregator's block item is the
 * default TooltipLoreBlockItem, so implementing unpack is sufficient
 * -- no block-side change is needed for the restore.
 *
 * <p>Extension beyond the literal E1 steps (same file, same method):
 * {@code ItemStackHandler.deserializeNBT} does not fire
 * {@code onContentsChanged}, so restoring the inventory alone would
 * leave the holder tag in slot 3 inert -- the block entity's live
 * craft fields (currentRecipe, animStage, deliveries) would stay
 * empty even though the holder carries them. After a successful
 * restore this handler therefore also feeds the restored holder's
 * tag through {@code unpackCraftDataFromTag}, exactly what the block
 * entity itself does in {@code onContentsChanged(SLOT_PROGRESS_HOLDER)}.
 * If the holder has no tag the extra step is skipped, so a failure
 * of the tag read degrades to the prescribed inventory-only restore.
 *
 * <p>1.21.1 notes: {@code ItemStack.setTag} no longer exists, so the
 * pack tag is written as the {@code CUSTOM_DATA} component (the
 * 1.21.1 form of "the stack's tag", which the translated
 * {@code TooltipLoreBlockItem.place()} reads back as the tag). The
 * holder tag is read back the same way. Method names are the
 * mod-defined names present in the 0.5.2 class file
 * ({@code packDataToBlockItem} / {@code unpackDataFromNBT}), remap =
 * false, following the pseudo19 / partial-deliveries precedent.
 * Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Pseudo
@Mixin(value = PrimeAggregatorBlockEntity.class, remap = false)
public abstract class PrimeAggregatorPackDataMixin {

    @Shadow
    @Final
    private ItemStackHandler itemHandler;

    /**
     * Original private {@code packCraftDataToTag()} (magichem-0.5.2
     * {@code PrimeAggregatorBlockEntity.java:197-226}). Exposed via
     * {@code @Invoker} with {@code remap = false} so the mod-defined
     * name is used literally. Holder stamping at pack time (lead1
     * judgement 2026-12-27, option (a)): the original writes no tag
     * onto the in-progress holder during tick / save -- a tag appears
     * only via the extractItem bypass (:132) and clearRecipe()
     * (:337-339) -- so without stamping, the unpack-side feed below
     * never fires and currentRecipe stays null (E2, 3 of 3). The tag
     * carries recipeId / animStage / deliveries / preservedInput
     * only; {@code progress} is not written and unpack resets it to
     * 0, per the original design. Unpack is unchanged.
     */
    @Invoker(value = "packCraftDataToTag", remap = false)
    protected abstract CompoundTag mnafix$packCraftDataToTag();

    @Inject(method = "packDataToBlockItem()V", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$packDataToBlockItem(CallbackInfo ci) {
        BlockEntity self = (BlockEntity) (Object) this;
        Level level = self.getLevel();
        BlockPos pos = self.getBlockPos();
        if (level != null && pos != null) {
            // Stamp the craft tag onto the live holder before
            // serializing (same live-stamp pattern as the original
            // clearRecipe()); the block entity is being removed, so
            // the stamp does not outlive the break. No stamp when the
            // holder is empty or the craft tag is empty.
            ItemStack holder = this.itemHandler.getStackInSlot(PrimeAggregatorBlockEntity.SLOT_PROGRESS_HOLDER);
            if (!holder.isEmpty()) {
                CompoundTag craft = this.mnafix$packCraftDataToTag();
                if (!craft.isEmpty()) {
                    holder.set(DataComponents.CUSTOM_DATA, CustomData.of(craft));
                }
            }
            ItemStack stack = new ItemStack((ItemLike) BlockRegistry.PRIME_AGGREGATOR.get());
            stack.set(DataComponents.CUSTOM_DATA,
                    CustomData.of(BreakDischargeGate.buildPackTag(this.itemHandler.serializeNBT(level.registryAccess()))));
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
        ci.cancel();
    }

    @Inject(method = "unpackDataFromNBT(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$unpackDataFromNBT(CompoundTag pNBT, CallbackInfo ci) {
        PrimeAggregatorBlockEntity self = (PrimeAggregatorBlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level != null
                && BreakDischargeGate.shouldRestoreInventory(pNBT, PrimeAggregatorBlockEntity.SLOT_COUNT)) {
            this.itemHandler.deserializeNBT(level.registryAccess(),
                    pNBT.getCompound(BreakDischargeGate.KEY_INVENTORY));
            ItemStack holder = this.itemHandler.getStackInSlot(PrimeAggregatorBlockEntity.SLOT_PROGRESS_HOLDER);
            CustomData data = holder.get(DataComponents.CUSTOM_DATA);
            if (data != null) {
                self.unpackCraftDataFromTag(data.copyTag());
            }
        }
        ci.cancel();
    }
}

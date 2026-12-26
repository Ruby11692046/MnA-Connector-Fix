package dev.mnafix.mixin;

import dev.mnafix.HopperSlotGuards;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * GrandCircleFabrication wisdom-slot insert guard
 * (guest1, card 0my46210r5h4x2011181l1q3g333w, E1 疑い1).
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6..., source
 * GrandCircleFabricationBlockEntity.java:138-164, re-verified by
 * guest1 2026-12-26 from source and from the jar bytecode):
 * the anonymous {@code ItemStackHandler} subclass holds
 * {@code isItemValid} returning {@code false} for {@code SLOT_WISDOM}
 * (21) and {@code extractItem} returning {@code EMPTY} for slot 21,
 * but its {@code insertItem} override does
 * {@code if (slot == SLOT_WISDOM) { setStackInSlot(slot, stack);
 * return ItemStack.EMPTY; }} — no {@code isItemValid} check and no
 * regard for {@code simulate}. A hopper can therefore push any item
 * (e.g. dirt) into the wisdom slot, where it can never be pulled back
 * out, and a {@code simulate=true} probe from a pipe/automation
 * mutates the slot even when the insertion is then abandoned.
 * The wisdom slot is meant to be filled only internally, via
 * {@code setWisdomStone} (same file, {@code setStackInSlot} directly,
 * not through {@code insertItem}).
 *
 * <p>Fix: at HEAD of {@code insertItem}, cancel the call for slot 21
 * and return the incoming stack unchanged. Nothing is mutated, for
 * both {@code simulate=true} and {@code simulate=false}. All other
 * slots run the original body untouched, so input/output/bottle
 * behaviour is unchanged, and the internal {@code setWisdomStone}
 * path (which bypasses {@code insertItem}) keeps working.
 *
 * <p>Target: the anonymous handler class
 * {@code com.aranaira.magichem.block.entity.GrandCircleFabricationBlockEntity$1}
 * (verified with {@code javap}: {@code $1 extends
 * net.minecraftforge.items.ItemStackHandler} and carries the
 * {@code insertItem} override; {@code $2} is the energy storage,
 * {@code $3} is the switch-map class). Anonymous classes cannot be
 * named in Java source, so the mixin uses a {@code targets} string.
 * {@code insertItem}/{@code isItemValid} are Forge/NeoForge API names,
 * not SRG names, so {@code remap = false} on both the mixin and the
 * injection; the descriptor was taken from {@code javap -p -s} on the
 * 0.5.2 class file:
 * {@code insertItem(ILnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/item/ItemStack;}.
 * Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json} (not {@code client} —
 * the target is a common server-side block entity).
 */
@Pseudo
@Mixin(targets = "com.aranaira.magichem.block.entity.GrandCircleFabricationBlockEntity$1", remap = false)
public abstract class GrandCircleFabricationWisdomInsertGuardMixin {

    @Inject(method = "insertItem(ILnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$rejectWisdomInsert(int slot, ItemStack stack, boolean simulate,
            CallbackInfoReturnable<ItemStack> cir) {
        if (HopperSlotGuards.rejectWisdomInsert(slot)) {
            // Reject: return the stack untouched, mutate nothing.
            // simulate is deliberately ignored — no write happens either way.
            cir.setReturnValue(stack);
        }
    }
}

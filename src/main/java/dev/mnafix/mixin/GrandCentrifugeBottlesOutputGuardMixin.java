package dev.mnafix.mixin;

import dev.mnafix.HopperSlotGuards;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * GrandCentrifuge bottles-output slot input guard
 * (guest1, card 0my46210r5h4x2011181l1q3g333w, E1 疑い2).
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6..., source
 * GrandCentrifugeBlockEntity.java:147-158, re-verified by guest1
 * 2026-12-26 from source and from the jar bytecode): the anonymous
 * {@code ItemStackHandler} subclass answers
 * {@code if (slot == SLOT_BOTTLES_OUTPUT) return stack.getItem() ==
 * Items.GLASS_BOTTLE;} — slot 1 accepts glass bottles from a hopper
 * (and through the GUI, via the plain {@code SlotItemHandler}).
 * Slot 1 is the bottled-product output slot. Centrifuge
 * (CentrifugeBlockEntity.java:122-123), Fusery
 * (FuseryBlockEntity.java:133-134) and GrandFusery
 * (GrandFuseryBlockEntity.java:158-159) all return {@code false} for
 * their bottles-output slot, so GrandCentrifuge alone is inconsistent.
 * The bottle gate for output extraction reads {@code SLOT_BOTTLES}
 * (0), so the direct harm is small, but the output slot must not
 * double as a bottle store.
 *
 * <p>Fix: at HEAD of {@code isItemValid}, cancel the call for slot 1
 * and return {@code false}. All other slots run the original body
 * untouched (bottles slot 0 still accepts glass bottles / debug orb,
 * inputs 2-7 still accept AdmixtureItem, outputs 8-22 still return
 * {@code false}). The {@code extractItem} bottle gate is not touched.
 *
 * <p>Target: the anonymous handler class
 * {@code com.aranaira.magichem.block.entity.GrandCentrifugeBlockEntity$1}
 * (verified with {@code javap}: {@code $1 extends
 * net.minecraftforge.items.ItemStackHandler} and carries the
 * {@code isItemValid} override; {@code $2} is the ContainerData,
 * {@code $3} is the energy storage, {@code $4} is the switch-map
 * class). Anonymous classes cannot be named in Java source, so the
 * mixin uses a {@code targets} string. {@code isItemValid} is a
 * Forge/NeoForge API name, not an SRG name, so {@code remap = false}
 * on both the mixin and the injection; the descriptor was taken from
 * {@code javap -p -s} on the 0.5.2 class file:
 * {@code isItemValid(ILnet/minecraft/world/item/ItemStack;)Z}.
 * Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json} (not {@code client} —
 * the target is a common server-side block entity).
 */
@Pseudo
@Mixin(targets = "com.aranaira.magichem.block.entity.GrandCentrifugeBlockEntity$1", remap = false)
public abstract class GrandCentrifugeBottlesOutputGuardMixin {

    @Inject(method = "isItemValid(ILnet/minecraft/world/item/ItemStack;)Z",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$rejectBottlesOutputInsert(int slot, ItemStack stack,
            CallbackInfoReturnable<Boolean> cir) {
        if (HopperSlotGuards.rejectBottlesOutputInsert(slot)) {
            cir.setReturnValue(false);
        }
    }
}

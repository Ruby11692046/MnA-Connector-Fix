package dev.mnafix.mixin;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.theillusivec4.curios.api.SlotContext;

/**
 * SpellBook slot-change input validation
 * (card 0my4ppmjv5r2k001862370h370r1k).
 *
 * <p>Original (MnA 3.1.11, javap-verified):
 * {@code SpellBookSlotChangeMessage.decode} keeps the client-sent
 * slot as a raw {@code readInt} (only the hand is folded by
 * remainder), and {@code SpellBook.setSlot} stores that raw value
 * into the book's {@code active_slot} tag before calling
 * {@code getSpellCompound}, which reads
 * {@code inventory.getStackInSlot(active_slot * 5)} on the 54-slot
 * {@code InventorySpellBook}. {@code AbstractItemHandler}'s
 * validateSlotIndex throws RuntimeException for slot &gt;= 11 or
 * negative values. A normal client only sends 0-7, so this needs a
 * modified client / forged packet, or a book whose saved
 * {@code active_slot} is already out of range (NBT edit), which
 * then also breaks {@code getActiveSpellSlot} consumers such as
 * casting ({@code getActiveSpells()[active_slot]}).
 *
 * <p>Fix: ignore out-of-range slot changes in {@code setSlot}
 * (HEAD cancel, previous active slot kept, nothing stored), and
 * clamp {@code getActiveSpellSlot} reads to 0-7 so a book with a
 * corrupt saved value stays usable instead of throwing. Normal
 * 0-7 switching is untouched. Method names are the mojmap names
 * LegacyConnector exposes at runtime, remap = false. Register in
 * the common {@code mixins} list.
 */
@Mixin(targets = "com.mna.items.sorcery.SpellBook", remap = false)
public abstract class SpellBookSlotGuardMixin {

    @Inject(method = "setSlot(Lnet/minecraft/world/entity/player/Player;"
            + "Lnet/minecraft/world/item/ItemStack;I"
            + "Lnet/minecraft/world/InteractionHand;"
            + "Ltop/theillusivec4/curios/api/SlotContext;Z)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$ignoreOutOfRangeSlot(Player player, ItemStack stack, int slot,
            InteractionHand hand, SlotContext context, boolean sync, CallbackInfo ci) {
        if (slot < 0 || slot > 7) {
            ci.cancel();
        }
    }

    @Inject(method = "getActiveSpellSlot(Lnet/minecraft/world/item/ItemStack;)I",
            at = @At("RETURN"), cancellable = true, remap = false)
    private static void mnafix$clampActiveSpellSlot(ItemStack stack,
            CallbackInfoReturnable<Integer> cir) {
        int slot = cir.getReturnValueI();
        if (slot < 0) {
            cir.setReturnValue(0);
        } else if (slot > 7) {
            cir.setReturnValue(7);
        }
    }
}

package dev.mnafix.mixin;

import com.mna.network.ServerMessageDispatcher;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Fix the Wandering Wizard (magic peddler) trade-screen disconnect
 * (card 0mxn5acid6t0q3a6l0d0o64603i6v).
 *
 * <p>Reproduced 2026-12-15 on snapshot 0.14.19: right-clicking
 * {@code mna:wandering_wizard} opens the trade GUI with an empty offer
 * list, then the connection dies with
 * {@code EncoderException: Failed to encode packet
 * 'clientbound/minecraft:custom_payload'}, caused by
 * {@code ConcurrentModificationException} in
 * {@code PacketCompat1201.writeOffers} called from
 * {@code WanderingWizardInventoryMessage.encode}.
 *
 * <p>Cause: {@code WanderingWizard#openTradingScreen} chunks its
 * offers into groups of 10, reusing ONE {@code MerchantOffers} list:
 * it fills the list, sends it via
 * {@code ServerMessageDispatcher#sendWanderingWizardContainerMessage},
 * then {@code clear()}s and refills the same list for the next chunk.
 * On 1.21.1 the custom-payload encoding happens asynchronously on the
 * Netty thread, so it iterates the list while the server thread is
 * already clearing/refilling it for the next chunk — hence the
 * ConcurrentModificationException and the disconnect. (In the original
 * 1.20.1 Forge environment the encode evidently completed before the
 * list was mutated.)
 *
 * <p>Fix: copy the offers list at send time. Each message then owns a
 * private list that nothing mutates afterwards, so async encoding is
 * safe. Offer objects themselves are shared, which is fine — they are
 * not mutated by the chunking loop. Register in the common
 * {@code "mixins"} list (server-side send path).
 */
@Mixin(value = ServerMessageDispatcher.class, remap = false)
public abstract class WanderingWizardOffersCopyMixin {

    @ModifyVariable(
            method = "sendWanderingWizardContainerMessage",
            at = @At("HEAD"),
            argsOnly = true,
            remap = false)
    private static MerchantOffers mnafix$copyOffersBeforeSend(MerchantOffers offers) {
        if (offers == null) {
            return null;
        }
        MerchantOffers copy = new MerchantOffers();
        copy.addAll(offers);
        return copy;
    }
}

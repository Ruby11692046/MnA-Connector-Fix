package dev.mnafix.mixin;

import com.mna.ManaAndArtifice;
import com.mna.network.messages.BaseClientMessage;
import com.mna.network.messages.to_client.WanderingWizardInventoryMessage;

import dev.mnafix.WanderingWizardOffersCodec;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Fix the Wandering Wizard (magic peddler) trade-screen disconnect on
 * LegacyConnector release builds (card 0mxph6mic396e4o4r554k5d6v6w67,
 * snapshot 0.14.31, LC 0.5.6 release): opening the trade GUI dies with
 * {@code EncoderException ... NoSuchMethodError:
 * MerchantOffers.writeToStream(FriendlyByteBuf)} at
 * {@code WanderingWizardInventoryMessage.encode}.
 *
 * <p>Cause: MnA 1.20.1 encodes this message with
 * {@code MerchantOffers.writeToStream} and decodes with
 * {@code MerchantOffers.createFromStream}; neither method exists in 1.21.1
 * (offers use {@code MerchantOffers.STREAM_CODEC} over a
 * {@code RegistryFriendlyByteBuf}). LC nightly.372 rewrites both calls to
 * its {@code PacketCompat1201} shim, which is why our nightly E2 passed
 * (0.14.21 copy-on-send fix for the separate chunk-list race, still needed
 * and untouched). The LC release line (checked 0.5.5 jar: no
 * {@code PacketCompat1201}, no mc-calls rows for the two stream methods;
 * the 0.5.6 release error matches) leaves the calls unrewritten.
 *
 * <p>Fix: overwrite {@code encode}/{@code decode} wholesale with the same
 * field order as the 1.20.1 original
 * (varInt containerId, offers, varInt level, varInt xp, boolean hasXPBar,
 * boolean canRestock, boolean isFinalized) but serializing the offers via
 * {@link WanderingWizardOffersCodec} (1.21.1 STREAM_CODEC, same wire format
 * as the nightly shim). A whole-method overwrite is used instead of
 * {@code @Redirect} on the two calls because the call sites differ between
 * LC builds (raw {@code writeToStream} on release, rewritten
 * {@code PacketCompat1201.writeOffers} on nightly), so a redirect target
 * would fail to apply on one of them; the overwrite applies identically on
 * both and removes the LC-shim dependency entirely.
 *
 * <p>{@code Handle} is deliberately untouched: its
 * {@code MerchantOffers.createTag()} / {@code new MerchantOffers(CompoundTag)}
 * calls do have LC mc-calls shims in the 0.5.5 release jar
 * (Round5Compat/Round6Compat), unlike the stream pair.
 *
 * <p>Register in the common {@code "mixins"} list (encode is server-side,
 * decode is client-side, same class).
 */
@Mixin(value = WanderingWizardInventoryMessage.class, remap = false)
public abstract class WanderingWizardInventoryCodecMixin extends BaseClientMessage {

    @Shadow(remap = false)
    private int containerId;

    @Shadow(remap = false)
    private MerchantOffers offers;

    @Shadow(remap = false)
    private int level;

    @Shadow(remap = false)
    private int xp;

    @Shadow(remap = false)
    private boolean hasXPBar;

    @Shadow(remap = false)
    private boolean canRestock;

    @Shadow(remap = false)
    private boolean isFinalized;

    /**
     * @author mnafix
     * @reason 1.20.1 MerchantOffers.writeToStream does not exist in 1.21.1
     *         and LC release builds do not rewrite the call; serialize via
     *         MerchantOffers.STREAM_CODEC instead (same field order).
     */
    @Overwrite(remap = false)
    public static void encode(WanderingWizardInventoryMessage message, FriendlyByteBuf buf) {
        WanderingWizardInventoryCodecMixin self =
                (WanderingWizardInventoryCodecMixin) (Object) message;
        buf.writeVarInt(self.containerId);
        WanderingWizardOffersCodec.writeOffers(buf, self.offers);
        buf.writeVarInt(self.level);
        buf.writeVarInt(self.xp);
        buf.writeBoolean(self.hasXPBar);
        buf.writeBoolean(self.canRestock);
        buf.writeBoolean(self.isFinalized);
    }

    /**
     * @author mnafix
     * @reason 1.20.1 MerchantOffers.createFromStream does not exist in
     *         1.21.1 and LC release builds do not rewrite the call;
     *         deserialize via MerchantOffers.STREAM_CODEC instead (same
     *         field order, same invalid-message handling as the original).
     */
    @Overwrite(remap = false)
    public static WanderingWizardInventoryMessage decode(FriendlyByteBuf buf) {
        WanderingWizardInventoryMessage message = new WanderingWizardInventoryMessage();
        WanderingWizardInventoryCodecMixin self =
                (WanderingWizardInventoryCodecMixin) (Object) message;
        try {
            self.containerId = buf.readVarInt();
            self.offers = WanderingWizardOffersCodec.readOffers(buf);
            self.level = buf.readVarInt();
            self.xp = buf.readVarInt();
            self.hasXPBar = buf.readBoolean();
            self.canRestock = buf.readBoolean();
            self.isFinalized = buf.readBoolean();
        } catch (RuntimeException e) {
            // Widened from IllegalArgumentException | IndexOutOfBoundsException
            // (card 0my1us02l291z2a2t3i39145k3u0v): the STREAM_CODEC path in
            // WanderingWizardOffersCodec.readOffers can also fail with
            // netty DecoderException (malformed offers) or
            // IllegalStateException (registryView with no registry access),
            // which used to escape decode and drop the connection. The
            // original intent is "invalid message": log, return with
            // messageIsValid still false, let Handle ignore it. Errors
            // (OOM etc.) are deliberately not caught.
            ManaAndArtifice.LOGGER.error("Error decoding WanderingWizardInventoryMessage: " + e);
            return message;
        }
        self.messageIsValid = true;
        return message;
    }
}

package dev.mnafix.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Iteration 2, fix candidate (b): take over the two client mob-effect
 * packet handlers before M&amp;A's translated mixin runs.
 *
 * <p>Why this exists: M&amp;A's {@code ClientPacketListenerMixin} (translated
 * by Legacy Connector) calls
 * {@code ClientboundUpdateMobEffectPacket.getEffect()} returning
 * {@code MobEffect}; 1.21.1 changed the packet to hold a
 * {@code Holder<MobEffect>}, so LC soft-linked the call to
 * {@code SoftLink1201Runtime.fail(...)} and the handler throws
 * {@code UnsupportedOperationException} for <em>any</em> mob-effect packet
 * (water -&gt; Soaked is just the easiest trigger), kicking the client
 * with "Network Protocol Error". Candidate (a) (adding the old
 * {@code getEffect()} overload to the packet) was probed and FAILED: the
 * overload was verified applied at runtime, but the already-translated
 * call site still throws -- LC's baked soft-link is not re-linked.
 * The same mixin's remove-effect handler calls
 * {@code ClientboundRemoveMobEffectPacket.getEffect()} returning
 * {@code MobEffect}, a method 1.21.1 does not have at all (the packet is
 * a record with {@code effect()} returning {@code Holder<MobEffect>}) --
 * that call was NOT soft-linked, so it would throw
 * {@code NoSuchMethodError} when an effect expires or is cleared.
 *
 * <p>Both handlers here inject at HEAD with {@code cancellable = true}
 * and cancel, which skips both the vanilla body and M&amp;A's RETURN
 * injectors. Each handler therefore replicates the exact 1.21.1 vanilla
 * behaviour (verified by javap of
 * {@code ClientPacketListener.handleUpdateMobEffect} /
 * {@code handleRemoveMobEffect} in NeoForge 21.1.265) followed by
 * M&amp;A's own logic, which is only the REDUCE -&gt;
 * {@code refreshDimensions()} check -- the translated mixin's bytecode
 * shows no SOAKED handling here; Soaked is delivered by the vanilla
 * effect application itself. No other mod injects into these two methods
 * (verified: Sodium's ClientPacketListenerMixin only touches
 * {@code handleForgetLevelChunk}; Pehkui's only touches
 * {@code handleRespawn}), so cancelling skips no other mod's injector.
 *
 * <p>Note: the {@code minecraft} field is declared on the parent class
 * {@code ClientCommonPacketListenerImpl}, which Mixin's {@code @Shadow}
 * does not resolve from the target class -- so the handlers use
 * {@code Minecraft.getInstance()} instead (the field holds that same
 * singleton). {@code level} IS declared on {@code ClientPacketListener}
 * itself, so it stays a {@code @Shadow} (as in M&amp;A's mixin).
 *
 * <p>The REDUCE check is by registry name ({@code mna:reduced}, the id
 * {@code EffectInit.REDUCE} registers under), not by direct reference:
 * this mixin targets a vanilla class, so on a cold / re-translating
 * Legacy Connector cache the translated {@code com.mna} classes may not
 * exist yet when this handler is merged/verified -- the same
 * ClassMetadataNotFound shape as the LivingEntity/EffectSoaked and
 * RecipeManagerApplyMixin cold-cache FATALs. The packet's effect holder
 * comes from the synced mob-effect registry, so its key is present;
 * identity with the registered REDUCE effect and key equality coincide.
 */
@Mixin(value = ClientPacketListener.class, remap = false)
public class ClientPacketListenerFixMixin {

    @Shadow(remap = false)
    private ClientLevel level;

    @Unique
    private static final ResourceLocation MNAFIX$REDUCE_ID =
            ResourceLocation.fromNamespaceAndPath("mna", "reduced");

    @Unique
    private static boolean mnafix$isReduce(Holder<MobEffect> effect) {
        return effect.unwrapKey()
                .map(key -> key.location().equals(MNAFIX$REDUCE_ID))
                .orElse(false);
    }

    @Inject(method = "handleUpdateMobEffect", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$handleUpdateMobEffect(ClientboundUpdateMobEffectPacket packet, CallbackInfo ci) {
        PacketUtils.ensureRunningOnSameThread(packet, (ClientPacketListener) (Object) this, Minecraft.getInstance());
        Entity entity = this.level.getEntity(packet.getEntityId());
        if (entity instanceof LivingEntity living) {
            MobEffectInstance instance = new MobEffectInstance(
                    packet.getEffect(),
                    packet.getEffectDurationTicks(),
                    packet.getEffectAmplifier(),
                    packet.isEffectAmbient(),
                    packet.isEffectVisible(),
                    packet.effectShowsIcon(),
                    null);
            if (!packet.shouldBlend()) {
                instance.skipBlending();
            }
            living.forceAddEffect(instance, null);
            // M&A's translated handler: REDUCE -> refreshDimensions().
            if (mnafix$isReduce(packet.getEffect())) {
                living.refreshDimensions();
            }
        }
        ci.cancel();
    }

    @Inject(method = "handleRemoveMobEffect", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$handleRemoveMobEffect(ClientboundRemoveMobEffectPacket packet, CallbackInfo ci) {
        PacketUtils.ensureRunningOnSameThread(packet, (ClientPacketListener) (Object) this, Minecraft.getInstance());
        Entity entity = packet.getEntity(this.level);
        if (entity instanceof LivingEntity living) {
            living.removeEffectNoUpdate(packet.effect());
            // M&A's translated handler: REDUCE -> refreshDimensions().
            if (mnafix$isReduce(packet.effect())) {
                living.refreshDimensions();
            }
        }
        ci.cancel();
    }
}

package dev.mnafix.mixin;

import dev.mnafix.MagichemPacketRegistryGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Run-once guard for Magichem's {@code PacketRegistry.register()}
 * (card 0my1us02l291z2a2t3i39145k3u0v, sister-c network audit
 * 0my1qqegf6s423c5p00231c0d2g5m).
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6...):
 * {@code MagiChemMod.commonSetup(FMLCommonSetupEvent)} calls
 * {@code PacketRegistry.register()} directly (not via enqueueWork).
 * {@code register()} builds a fresh {@code SimpleChannel}
 * ({@code magichem:packets}), overwrites the static {@code INSTANCE},
 * and registers 22 packets with ids from a static post-increment
 * counter ({@code packetID}, clinit 0): ids 0-21 first call, 22-43
 * second call. A double commonSetup dispatch on one side only would
 * therefore shift every Magichem packet id on that side and decode
 * each packet as a different message; no double dispatch was observed
 * in the v8 E2, so this is a latent-risk guard, not a reproduced bug.
 *
 * <p>Fix: cancel {@code register()} at HEAD once a previous call has
 * completed (see {@link MagichemPacketRegistryGuard}); the first
 * registration, its channel and ids 0-21 stay authoritative, which is
 * exactly the single-dispatch behavior. {@code @Pseudo} + targets form
 * (matching the other Magichem-targeting mixins) so the mixin is
 * inert when Magichem is absent. {@code register} is Magichem's own
 * method name, remap = false. Register in the common {@code mixins}
 * list of {@code legacyconnector.mnafix.mixins.json} (commonSetup
 * runs on both sides).
 */
@Pseudo
@Mixin(targets = "com.aranaira.magichem.registry.PacketRegistry", remap = false)
public abstract class MagichemPacketRegistryRunOnceMixin {

    @Inject(method = "register()V", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$skipDuplicatePacketRegistration(CallbackInfo ci) {
        if (MagichemPacketRegistryGuard.shouldSkipRegistration()) {
            ci.cancel();
        }
    }

    @Inject(method = "register()V", at = @At("RETURN"), remap = false)
    private static void mnafix$markPacketRegistrationDone(CallbackInfo ci) {
        MagichemPacketRegistryGuard.markRegistered();
    }
}

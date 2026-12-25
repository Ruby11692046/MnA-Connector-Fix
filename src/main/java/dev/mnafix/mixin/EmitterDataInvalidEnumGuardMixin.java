package dev.mnafix.mixin;

import com.mna.particles.emitter.EmitterData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Particle absent-data audit follow-up (hub card
 * 0my2muk5t0j5j03354u365g081g26, found by card
 * 0my2me5z31l5j0y5k295c4o102t57): {@code EmitterData.fromTag}
 * converts the {@code controller} and {@code type} NBT strings with
 * {@code Enum.valueOf} unchecked. An invalid string, a type mismatch
 * (which {@code getString} reads as {@code ""}), or an enum value
 * removed in a newer MnA version throws
 * {@code IllegalArgumentException} uncaught out of
 * {@code ParticleEmitterTile.load} / {@code handleUpdateTag} /
 * {@code onDataPacket} / {@code setData} -- i.e. chunk load, client
 * sync and GUI save paths. Every other field already falls back to
 * a default when absent.
 *
 * <p>Fix: redirect both {@code valueOf} calls inside
 * {@code fromTag}; a parse failure falls back to the constructor
 * defaults ({@code VELOCITY} / {@code FLAME}), exactly as if the key
 * had been absent. Valid values pass through unchanged and the
 * stored NBT itself is never modified.
 *
 * <p>Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(targets = "com.mna.particles.emitter.EmitterData", remap = false)
public abstract class EmitterDataInvalidEnumGuardMixin {

    @Redirect(method = "fromTag",
            at = @At(value = "INVOKE",
                    target = "Lcom/mna/particles/emitter/EmitterData$ParticleControllerTypes;"
                            + "valueOf(Ljava/lang/String;)"
                            + "Lcom/mna/particles/emitter/EmitterData$ParticleControllerTypes;"),
            remap = false)
    private static EmitterData.ParticleControllerTypes mnafix$guardController(
            String name) {
        try {
            return EmitterData.ParticleControllerTypes.valueOf(name);
        } catch (IllegalArgumentException e) {
            return EmitterData.ParticleControllerTypes.VELOCITY;
        }
    }

    @Redirect(method = "fromTag",
            at = @At(value = "INVOKE",
                    target = "Lcom/mna/particles/emitter/EmitterData$ParticleTypes;"
                            + "valueOf(Ljava/lang/String;)"
                            + "Lcom/mna/particles/emitter/EmitterData$ParticleTypes;"),
            remap = false)
    private static EmitterData.ParticleTypes mnafix$guardType(
            String name) {
        try {
            return EmitterData.ParticleTypes.valueOf(name);
        } catch (IllegalArgumentException e) {
            return EmitterData.ParticleTypes.FLAME;
        }
    }
}

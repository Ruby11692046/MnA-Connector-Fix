package dev.mnafix;

import com.mna.api.particles.MAParticleType;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/**
 * Iteration 6 (0.6.0): 1.21.1 replacement for the removed
 * {@code ParticleOptions.writeToString()}.
 *
 * <p>1.20.1's {@code ParticleOptions} had {@code writeToString()}, used
 * by M&amp;A in exactly one place ({@code ThrownWeapon.writeSpawnData},
 * serialising the trail particle into the spawn packet as a string the
 * client parses back with {@code ParticleArgument.readParticle}). In
 * 1.21.1 the interface has only {@code getType()}; serialisation moved
 * to the type's {@code codec()} / {@code streamCodec()}, and there is
 * no vanilla string form at all -- so the string is built here.
 */
public final class ParticleStringHelper {
    private ParticleStringHelper() {
    }

    /**
     * The 1.20.1 string for a particle, as its client-side reader
     * ({@code ParticleArgument.readParticle}) expects it.
     */
    public static String toString(ParticleOptions options) {
        if (options == null) {
            // Cannot happen for ThrownWeapon (both constructors always
            // set a non-null trail); 1.20.1 would NPE here, but crashing
            // a spawn packet for it is never the right answer.
            return "minecraft:flame";
        }
        if (options instanceof MAParticleType ma) {
            // The translated class still declares writeToString() with
            // the byte-identical 1.20.1 body -- this is the exact
            // 1.20.1 string, including the fact that it does not
            // round-trip (its type token is Object.toString of the
            // ParticleType, which the client cannot parse, so the
            // client keeps its constructor-default FLAME trail --
            // exactly as in 1.20.1; see ITERATION-LOG.md Iteration 6).
            return ma.writeToString();
        }
        // Any other particle: the registry id of its type. In 1.20.1 a
        // simple vanilla particle's writeToString() was
        // getType().toString(), i.e. Object's hash string (1.20.1
        // ParticleType declares no toString), which the client could
        // not parse either; the registry id parses back, which is
        // strictly more faithful to the intent. Parameterised vanilla
        // types (dust, block, item, ...) lose their parameters here --
        // no M&amp;A code sets such a trail (only the two MAParticleType
        // setters exist), so this branch is best-effort only.
        ResourceLocation id = BuiltInRegistries.PARTICLE_TYPE.getKey(options.getType());
        return id == null ? "minecraft:flame" : id.toString();
    }
}

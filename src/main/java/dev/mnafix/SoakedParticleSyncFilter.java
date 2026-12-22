package dev.mnafix;

/**
 * Pure decision logic for the Soaked vanilla-particle suppression
 * (see README). Kept free of Minecraft types so it can be unit-tested
 * with plain javac/java.
 *
 * <p>An effect instance contributes its vanilla particle to the
 * synchronised list iff it is visible AND it is not an effect whose
 * particles are supplied by MNA's own client path. This patch scopes
 * the second condition to Soaked only (see README for why the other
 * {@code EffectWithCustomClientParticles} subclasses are not included).
 */
public final class SoakedParticleSyncFilter {

    private SoakedParticleSyncFilter() {
    }

    /**
     * @param visible {@code MobEffectInstance.isVisible()}
     * @param isSoaked true iff the instance's effect is {@code EffectSoaked}
     * @return true iff the instance's vanilla particle should be synchronised
     */
    public static boolean shouldSync(boolean visible, boolean isSoaked) {
        return visible && !isSoaked;
    }
}

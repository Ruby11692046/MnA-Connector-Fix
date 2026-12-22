package dev.mnafix;

/**
 * Pure guard-decision logic for the getMaster null-guard patch
 * (no Minecraft types; unit-tested by GetMasterGuardTest).
 *
 * <p>Each method answers one approved guard question: given what the
 * spell (or interaction) needs and whether the router's master /
 * masterPos is null, should the mixin cancel the original body?
 * The mixins hold the Minecraft-side lookups (getMasterPos(),
 * getMaster(), spell components) and call these methods with plain
 * booleans, so the decision table itself is testable without a game.
 */
public final class GetMasterGuard {

    private GetMasterGuard() {
    }

    /**
     * PowerSpikeItem useOn: block the bind when the clicked
     * CirclePower router has no masterPos (masterPos == null).
     * The mixin then sends log.magichem.powerspike.nosource, adds a
     * 20-tick cooldown and returns InteractionResult.PASS (no tag).
     */
    public static boolean shouldBlockPowerSpikeBind(boolean masterPosNull) {
        return masterPosNull;
    }

    /**
     * Actuator spawnDestroyParticles: fall back to the router's own
     * state (pState) for the destroy particles when the master is
     * null. Never a silent return: vanilla's default is to play the
     * particles for the broken block's own state.
     */
    public static boolean shouldUseRouterStateFallback(boolean masterNull) {
        return masterNull;
    }

    /**
     * ActuatorFire / Distillery FIRE_DAMAGE branch: return false
     * (spell not consumed, no fuel / heat) when the spell carries
     * FIRE_DAMAGE and the router's masterPos is null.
     */
    public static boolean shouldBlockFireSpell(boolean hasFireDamage, boolean masterPosNull) {
        return hasFireDamage && masterPosNull;
    }

    /**
     * Distillery / Centrifuge / Fusery SPLASH branch: return false
     * (spell not consumed, no waste generation) when the spell
     * carries SPLASH and getMaster() is null.
     */
    public static boolean shouldBlockSplashSpell(boolean hasSplash, boolean masterNull) {
        return hasSplash && masterNull;
    }

    /**
     * Centrifuge / Fusery ANIMUS / GREATER_ANIMUS branch: return
     * false (spell not consumed, no animus applied) when the spell
     * carries an animus component and getMaster() is null.
     */
    public static boolean shouldBlockAnimusSpell(boolean hasAnimus, boolean masterNull) {
        return hasAnimus && masterNull;
    }
}

package dev.mnafix.mixin;

import dev.mnafix.SoakedParticleSyncFilter;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.EffectParticleModificationEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppress the vanilla synchronised effect particles for the Soaked effect
 * only (card 0mxn3z0xo2f400a0y2k0u18340c1d).
 *
 * <p>Original (NeoForge 1.21.1, client-1.21.1-mojang.jar, javap -p -c):
 * {@code LivingEntity#updateSynchronizedMobEffectParticles} builds
 * {@code activeEffects.values().stream().filter(MobEffectInstance::isVisible)
 * .map(MobEffectInstance::getParticleOptions).toList()} and writes it to
 * {@code DATA_EFFECT_PARTICLES}, then writes
 * {@code DATA_EFFECT_AMBIENCE_ID} from
 * {@code areAllEffectsAmbient(activeEffects.values())}. Soaked instances
 * are created visible (3-arg {@code MobEffectInstance} constructor), and
 * the default particle factory returns {@code ENTITY_EFFECT} in the
 * effect's colour (0 = black), so the black vanilla particles are
 * synchronised alongside MNA's own drip particles for as long as Soaked
 * lasts. MNA has no mixin suppressing this path (verified: mna-all.jar
 * mixin list contains no particle-sync target; {@code EntityMixin} is
 * pose/sound only).
 *
 * <p>Design: HEAD inject, cancellable, reimplementing the whole method
 * with one extra filter term (Soaked instances are excluded from the
 * particle list). The ambience line is reproduced exactly: the original
 * calls {@code areAllEffectsAmbient(activeEffects.values())}, whose
 * bytecode is "for each instance: if isVisible() and !isAmbient(),
 * return false; return true", i.e. all <em>visible</em> instances are
 * ambient — inlined below as
 * {@code values().stream().filter(isVisible).allMatch(isAmbient)} over
 * the unfiltered {@code activeEffects.values()}, so ambience behaviour
 * is unchanged. (Inlining avoids shadowing the static helper, which
 * cannot be declared abstract.) Cancelling the whole method is safe
 * here because the method's only observable effects are the two
 * {@code getEntityData().set} calls, both reproduced below — unlike the
 * router save/tag methods, there are no other fields or super calls
 * to preserve.
 *
 * <p>Scope is deliberately Soaked-only, not every
 * {@code EffectWithCustomClientParticles} subclass: 13 classes extend
 * that base in mna-all.jar, and two of them (TrueInvisibility,
 * UndeadFrostWalker) have no particle branch in
 * {@code EffectParticleSpawner}, so suppressing their vanilla particles
 * would remove their only particle feedback — an unexamined behaviour
 * change. Generalising to the base class is a review decision for
 * eldest (see README).
 *
 * <p>The two {@code set} calls go through the public
 * {@code Entity#getEntityData()} instead of a {@code @Shadow} of the
 * parent-class field {@code entityData}: shadowing a parent-class
 * member was rejected by the runtime transformer in this lane before
 * (ConstructNodeEvaluatorMixin record), so the shadow is gone
 * (eldest review 0mxnbhwhp384h4p2k2e5m4j2x450v, hold). The
 * {@code activeEffects} and {@code DATA_EFFECT_*} shadows stay — they
 * are declared on {@code LivingEntity} itself.
 *
 * <p>Method name is the Mojang name in the 1.21.1 client jar,
 * {@code updateSynchronizedMobEffectParticles()V}, remap = true
 * (default). Register in the common {@code "mixins"} list of
 * {@code legacyconnector.mnafix.mixins.json} (server-side method).
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntitySoakedParticlesMixin {

    @Shadow
    private Map<Holder<MobEffect>, MobEffectInstance> activeEffects;

    @Shadow
    @Final
    private static EntityDataAccessor<List<ParticleOptions>> DATA_EFFECT_PARTICLES;

    @Shadow
    @Final
    private static EntityDataAccessor<Boolean> DATA_EFFECT_AMBIENCE_ID;

    @Inject(method = "updateSynchronizedMobEffectParticles", at = @At("HEAD"), cancellable = true)
    private void mnafix$suppressSoakedVanillaParticles(CallbackInfo ci) {
        // NeoForge 1.21.1 vanilla: map every instance to a posted
        // EffectParticleModificationEvent, filter event.isVisible(),
        // map event.getParticleOptions(). Reproduced exactly, with the
        // Soaked suppression applied AFTER the event: a listener that
        // setVisible(true) or setParticleOptions(...) on Soaked still
        // cannot resurrect its vanilla particles (that suppression is
        // this mixin's purpose), while every other effect honours the
        // listener's visibility/options changes.
        LivingEntity self = (LivingEntity) (Object) this;
        List<ParticleOptions> particles = this.activeEffects.values().stream()
                .map((instance) -> NeoForge.EVENT_BUS.post(
                        new EffectParticleModificationEvent(self, instance)))
                .filter((event) -> SoakedParticleSyncFilter.shouldSync(
                        event.isVisible(),
                        mnafix$isSoakedEffect(event.getEffect().getEffect().value().getClass())))
                .map(EffectParticleModificationEvent::getParticleOptions)
                .toList();
        ((Entity) (Object) this).getEntityData().set(DATA_EFFECT_PARTICLES, particles);
        // areAllEffectsAmbient(values): all visible instances are ambient.
        boolean allAmbient = this.activeEffects.values().stream()
                .filter(MobEffectInstance::isVisible)
                .allMatch(MobEffectInstance::isAmbient);
        ((Entity) (Object) this).getEntityData().set(DATA_EFFECT_AMBIENCE_ID, Boolean.valueOf(allAmbient));
        ci.cancel();
    }

    private static boolean mnafix$isSoakedEffect(Class<?> effectClass) {
        for (Class<?> c = effectClass; c != null; c = c.getSuperclass()) {
            if ("com.mna.effects.neutral.EffectSoaked".equals(c.getName())) {
                return true;
            }
        }
        return false;
    }
}

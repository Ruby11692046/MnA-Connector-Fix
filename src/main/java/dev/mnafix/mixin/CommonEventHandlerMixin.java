package dev.mnafix.mixin;

import com.mna.effects.interfaces.INoCreeperLingering;
import com.mna.events.CommonEventHandler;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Iteration 6 (0.6.0): take over the AreaEffectCloud branch of
 * {@code CommonEventHandler.onEntityJoinWorld}.
 *
 * <p>What the original does (verified in the 1.20.1 jar's SRG bytecode,
 * see ITERATION-LOG.md Iteration 6): if the joining entity is an
 * {@code AreaEffectCloud} and any of its effects implements
 * {@code INoCreeperLingering} (about 45 M&amp;A effects -- basically
 * all of them), deny the join (1.20.1: setResult(DENY) + setCanceled).
 * The translated handler reads {@code cloud.effects}, the 1.20.1
 * public list field that 1.21.1 removed; LC replaced the read with
 * null, so the original body NPEs on {@code List.stream()} for EVERY
 * cloud that joins, on both sides.
 *
 * <p>There is no field read left to redirect, so the cloud branch is
 * taken over wholesale (Iteration 2's pattern): this HEAD inject
 * answers the cloud case from the 1.21.1 representation --
 * {@code potionContents.getAllEffects()} via
 * {@link AreaEffectCloudAccessor} -- and cancels, skipping the broken
 * original body. The rest of the original method only initialises the
 * {@code mna_entity_scale} tag on LivingEntities, which a cloud never
 * is, so cancelling for clouds loses nothing. Non-cloud entities are
 * left entirely to the original method. The 1.20.1 setResult(DENY)
 * has no 1.21.1 counterpart (NeoForge dropped {@code Event.Result});
 * {@code EntityJoinLevelEvent} is {@code ICancellableEvent} and the
 * join path reads {@code isCanceled()}, so {@code setCanceled(true)}
 * is the operative call.
 */
@Mixin(value = CommonEventHandler.class, remap = false)
public class CommonEventHandlerMixin {

    @Inject(method = "onEntityJoinWorld", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$onEntityJoinWorld(EntityJoinLevelEvent event, CallbackInfo ci) {
        Entity entity = event.getEntity();
        if (!(entity instanceof AreaEffectCloud cloud)) {
            return;
        }
        boolean denied = false;
        PotionContents contents = ((AreaEffectCloudAccessor) cloud).mnafix$getPotionContents();
        if (contents != null) {
            for (MobEffectInstance instance : contents.getAllEffects()) {
                if (instance.getEffect().value() instanceof INoCreeperLingering) {
                    denied = true;
                    break;
                }
            }
        }
        if (denied) {
            event.setCanceled(true);
        }
        ci.cancel();
    }
}

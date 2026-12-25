package dev.mnafix.mixin;

import com.mna.capabilities.playerdata.magic.resources.CastingResourceRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Run-once guard for {@code CastingResourceRegistry.RegisterCastingResources}
 * (card 0mxzvf34s721z2r0g5s4x4b0r6h0k, eldest review
 * 0my09ukj00o6i5b4v5p4h1c5x640q, directive v13).
 *
 * <p>Static classification (remapped mna 3.1.11 class, javap): the listener
 * only calls {@code Instance.registerDefaults()}, which registers the same
 * fixed 6 entries (MANA/SOULS/COUNCIL_MANA/BRIMSTONE/SUMMER_FIRE/WINTER_ICE)
 * every time. {@code register} throws InvalidParameterException when the id
 * is already present, so a second FMLCommonSetupEvent dispatch always fails
 * at the first entry (Verified in E2: "mna:mana is already in use") and
 * skipping it cannot lose registrations. HEAD cancels the second run, TAIL
 * (normal return only) marks completion; if the first run throws, the flag
 * stays unset and a later dispatch retries as before.
 */
@Mixin(value = CastingResourceRegistry.class, remap = false)
public class CastingResourceRegistryGuardMixin {

    private static final Logger MNAFIX$LOGGER = LoggerFactory.getLogger("mnafix");

    private static final AtomicBoolean MNAFIX$CASTING_DONE = new AtomicBoolean(false);

    @Inject(method = "RegisterCastingResources(Lnet/neoforged/fml/event/lifecycle/FMLCommonSetupEvent;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$skipDuplicateCasting(FMLCommonSetupEvent event, CallbackInfo ci) {
        if (MNAFIX$CASTING_DONE.get()) {
            MNAFIX$LOGGER.info("[mnafix] CastingResourceRegistry.RegisterCastingResources skipped duplicate FMLCommonSetupEvent dispatch (run-once guard)");
            ci.cancel();
        }
    }

    @Inject(method = "RegisterCastingResources(Lnet/neoforged/fml/event/lifecycle/FMLCommonSetupEvent;)V",
            at = @At("TAIL"), remap = false)
    private static void mnafix$markCastingDone(FMLCommonSetupEvent event, CallbackInfo ci) {
        MNAFIX$CASTING_DONE.compareAndSet(false, true);
    }
}

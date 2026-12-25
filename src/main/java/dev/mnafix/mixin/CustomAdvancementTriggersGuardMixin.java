package dev.mnafix.mixin;

import com.mna.advancements.CustomAdvancementTriggers;
import java.util.concurrent.atomic.AtomicBoolean;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Run-once guard for {@code CustomAdvancementTriggers.commonLoad}
 * (card 0mxzvf34s721z2r0g5s4x4b0r6h0k, eldest review
 * 0my09ukj00o6i5b4v5p4h1c5x640q, directive v13).
 *
 * <p>Static classification (remapped mna 3.1.11 class + Legacy Connector
 * 0.5.8 runtime + NeoForge 21.1.268 MappedRegistry, javap): the listener
 * registers the same fixed 29 trigger instances via
 * {@code MiscCompat.registerTrigger} -> {@code registerLate} ->
 * {@code Registry.register} on BuiltInRegistries.TRIGGER_TYPES.
 * MappedRegistry.register throws IllegalStateException ("Adding duplicate
 * key") when the location is already present, so a second
 * FMLCommonSetupEvent dispatch always fails at the first trigger and
 * skipping it cannot lose registrations (ids derive deterministically from
 * each trigger's getId/class name). HEAD cancels the second run, TAIL
 * (normal return only) marks completion.
 */
@Mixin(value = CustomAdvancementTriggers.class, remap = false)
public class CustomAdvancementTriggersGuardMixin {

    private static final Logger MNAFIX$LOGGER = LoggerFactory.getLogger("mnafix");

    private static final AtomicBoolean MNAFIX$TRIGGERS_DONE = new AtomicBoolean(false);

    @Inject(method = "commonLoad(Lnet/neoforged/fml/event/lifecycle/FMLCommonSetupEvent;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$skipDuplicateTriggers(FMLCommonSetupEvent event, CallbackInfo ci) {
        if (MNAFIX$TRIGGERS_DONE.get()) {
            MNAFIX$LOGGER.info("[mnafix] CustomAdvancementTriggers.commonLoad skipped duplicate FMLCommonSetupEvent dispatch (run-once guard)");
            ci.cancel();
        }
    }

    @Inject(method = "commonLoad(Lnet/neoforged/fml/event/lifecycle/FMLCommonSetupEvent;)V",
            at = @At("TAIL"), remap = false)
    private static void mnafix$markTriggersDone(FMLCommonSetupEvent event, CallbackInfo ci) {
        MNAFIX$TRIGGERS_DONE.compareAndSet(false, true);
    }
}

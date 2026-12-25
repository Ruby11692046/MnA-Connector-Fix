package dev.mnafix.mixin;

import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Run-once guard for NeoForge {@code RegistrationEvents.init()}
 * (card 0mxzvf34s721z2r0g5s4x4b0r6h0k, eldest review
 * 0my0bze1g08335p021v5a1s5b0b5l, directive v13).
 *
 * <p>Static identification (NeoForge 21.1.268 sources, classification.md):
 * the "Registration events" init task is the third step of
 * {@code CommonModLoader.load()} after common/sided setup dispatch, not
 * {@code RegisterEvent}. Its sub-steps are not re-runnable:
 * {@code CauldronFluidContent.init()} throws on the duplicate vanilla
 * cauldron registration first, and {@code CapabilityHooks.init()} /
 * {@code ForcedChunkManager.init()} explicitly throw when called twice.
 * Under the duplicate load dispatch observed in E2, the second
 * {@code RegistrationEvents.init()} therefore always fails with one
 * loading error and no stack in the log (ModLoader.waitForFuture only
 * logs the error count).
 *
 * <p>Skipping the whole duplicate phase after a successful first run
 * loses nothing: every registration it performs (cauldron fluid content,
 * capabilities, ticket controllers, data map types, default component
 * modifications, POI type extensions) is fixed and already in effect
 * from the first run. If the first run throws, the completion flag stays
 * unset and a later dispatch retries exactly as before.
 *
 * <p>{@code @Pseudo} with a string target, same pattern as the other
 * run-once guards; no hard dependency on NeoForge internal classes at
 * compile time.
 */
@Pseudo
@Mixin(targets = "net.neoforged.neoforge.internal.RegistrationEvents", remap = false)
public class RegistrationEventsGuardMixin {

    private static final Logger MNAFIX$LOGGER = LoggerFactory.getLogger("mnafix");

    private static final AtomicBoolean MNAFIX$REGISTRATION_DONE = new AtomicBoolean(false);

    @Inject(method = "init()V", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$skipDuplicateRegistrationEvents(CallbackInfo ci) {
        if (MNAFIX$REGISTRATION_DONE.get()) {
            MNAFIX$LOGGER.info("[mnafix] RegistrationEvents.init skipped duplicate Registration events dispatch (run-once guard)");
            ci.cancel();
        }
    }

    @Inject(method = "init()V", at = @At("TAIL"), remap = false)
    private static void mnafix$markRegistrationEventsDone(CallbackInfo ci) {
        MNAFIX$REGISTRATION_DONE.compareAndSet(false, true);
    }
}

package dev.mnafix.mixin;

import java.util.concurrent.atomic.AtomicBoolean;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Run-once guard for thaumaturge {@code TTClientBindings.onClientSetup}
 * (card 0mxzvf34s721z2r0g5s4x4b0r6h0k, eldest review
 * 0my0bafnq1l461a38626e190k6f34, directive v13).
 *
 * <p>Static classification (thaumaturge 1.1.1, javap): onClientSetup only
 * binds three equivalent fresh instances (WandRenderers.bind,
 * AspectRendering.bind, AspectKnowledgeAccess.bind). WandRenderers.bind
 * throws IllegalStateException when already bound, so a second
 * FMLClientSetupEvent dispatch always fails (Verified in E2:
 * "WandRenderers already bound") and skipping the whole method after a
 * successful first run loses nothing.
 *
 * <p>Conditional application (eldest condition): {@code @Pseudo} with a
 * string target, so when thaumaturge is absent this mixin is skipped and
 * mnafix has no hard dependency on thaumaturge classes.
 */
@Pseudo
@Mixin(targets = "com.leclowndu93150.thaumaturge.client.TTClientBindings", remap = false)
public class TTClientBindingsGuardMixin {

    private static final Logger MNAFIX$LOGGER = LoggerFactory.getLogger("mnafix");

    private static final AtomicBoolean MNAFIX$TT_DONE = new AtomicBoolean(false);

    @Inject(method = "onClientSetup(Lnet/neoforged/fml/event/lifecycle/FMLClientSetupEvent;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$skipDuplicateTtBindings(FMLClientSetupEvent event, CallbackInfo ci) {
        if (MNAFIX$TT_DONE.get()) {
            MNAFIX$LOGGER.info("[mnafix] TTClientBindings.onClientSetup skipped duplicate FMLClientSetupEvent dispatch (run-once guard)");
            ci.cancel();
        }
    }

    @Inject(method = "onClientSetup(Lnet/neoforged/fml/event/lifecycle/FMLClientSetupEvent;)V",
            at = @At("TAIL"), remap = false)
    private static void mnafix$markTtBindingsDone(FMLClientSetupEvent event, CallbackInfo ci) {
        MNAFIX$TT_DONE.compareAndSet(false, true);
    }
}

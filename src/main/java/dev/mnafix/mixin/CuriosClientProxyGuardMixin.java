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
 * Run-once guard for curios {@code Curios$ClientProxy.setupClient}
 * (card 0mxzvf34s721z2r0g5s4x4b0r6h0k, eldest review
 * 0my0bafnq1l461a38626e190k6f34, directive v13).
 *
 * <p>Static classification (curios 9.6.1+1.21.1, javap): setupClient sets
 * the icon helper (overwrite, idempotent) and registers two new event
 * handler instances (ClientEventHandler, GuiEventHandler) on
 * NeoForge.EVENT_BUS. A second FMLClientSetupEvent dispatch therefore
 * accumulates duplicate handlers without failing; skipping it after a
 * successful first run keeps exactly one pair and loses nothing.
 *
 * <p>{@code @Pseudo} with a string target, so when curios is absent this
 * mixin is skipped and mnafix has no hard dependency on curios classes.
 */
@Pseudo
@Mixin(targets = "top.theillusivec4.curios.Curios$ClientProxy", remap = false)
public class CuriosClientProxyGuardMixin {

    private static final Logger MNAFIX$LOGGER = LoggerFactory.getLogger("mnafix");

    private static final AtomicBoolean MNAFIX$CURIOS_DONE = new AtomicBoolean(false);

    @Inject(method = "setupClient(Lnet/neoforged/fml/event/lifecycle/FMLClientSetupEvent;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$skipDuplicateCuriosSetup(FMLClientSetupEvent event, CallbackInfo ci) {
        if (MNAFIX$CURIOS_DONE.get()) {
            MNAFIX$LOGGER.info("[mnafix] Curios ClientProxy.setupClient skipped duplicate FMLClientSetupEvent dispatch (run-once guard)");
            ci.cancel();
        }
    }

    @Inject(method = "setupClient(Lnet/neoforged/fml/event/lifecycle/FMLClientSetupEvent;)V",
            at = @At("TAIL"), remap = false)
    private static void mnafix$markCuriosSetupDone(FMLClientSetupEvent event, CallbackInfo ci) {
        MNAFIX$CURIOS_DONE.compareAndSet(false, true);
    }
}

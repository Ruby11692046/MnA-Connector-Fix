package dev.mnafix.mixin;

import com.mna.capabilities.playerdata.magic.resources.CastingResourceGuiRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Run-once guard for {@code CastingResourceGuiRegistry.registerDefaults}
 * (card 0mxzvf34s721z2r0g5s4x4b0r6h0k, eldest review
 * 0my0bafnq1l461a38626e190k6f34, directive v13).
 *
 * <p>Static classification (remapped mna 3.1.11 class, javap):
 * registerDefaults registers the same fixed 6 GUI providers every time
 * (MANA first). registerResourceGui throws InvalidParameterException when
 * the id is already present, so a second FMLClientSetupEvent dispatch
 * always fails at the first entry (Verified in E2: "mna:mana is already
 * in use") and skipping it cannot lose registrations. HEAD cancels the
 * second run, TAIL (normal return only) marks completion; if the first
 * run throws, the flag stays unset and a later dispatch retries as before.
 */
@Mixin(value = CastingResourceGuiRegistry.class, remap = false)
public class CastingResourceGuiRegistryGuardMixin {

    private static final Logger MNAFIX$LOGGER = LoggerFactory.getLogger("mnafix");

    private static final AtomicBoolean MNAFIX$GUI_DONE = new AtomicBoolean(false);

    @Inject(method = "registerDefaults()V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$skipDuplicateGuiDefaults(CallbackInfo ci) {
        if (MNAFIX$GUI_DONE.get()) {
            MNAFIX$LOGGER.info("[mnafix] CastingResourceGuiRegistry.registerDefaults skipped duplicate FMLClientSetupEvent dispatch (run-once guard)");
            ci.cancel();
        }
    }

    @Inject(method = "registerDefaults()V",
            at = @At("TAIL"), remap = false)
    private void mnafix$markGuiDefaultsDone(CallbackInfo ci) {
        MNAFIX$GUI_DONE.compareAndSet(false, true);
    }
}

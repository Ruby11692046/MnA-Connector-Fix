package dev.mnafix.mixin;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hub card 0my48eyxr0c4k5e732g363m4r2x6o (minor companion issue):
 * {@code PlayerProgression.loadCodexUnlocks(long[], byte[])} resets
 * all codex unlock/read state <em>before</em> checking that the key
 * and value arrays have the same length, so malformed data wipes the
 * state (the CompoundTag overload instead aborts and keeps it).
 * Cancel the load on null/mismatched arrays so existing state is
 * preserved, matching the CompoundTag overload.
 *
 * <p>Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(targets = "com.mna.capabilities.playerdata.progression.PlayerProgression",
        remap = false)
public abstract class CodexUnlocksLoadGuardMixin {
    private static final Logger LOG = LoggerFactory.getLogger("mnafix/CodexUnlocksLoadGuard");

    @Inject(method = "loadCodexUnlocks([J[B)V", at = @At("HEAD"),
            cancellable = true, remap = false)
    private void mnafix$keepStateOnMismatch(long[] keys, byte[] values, CallbackInfo ci) {
        if (keys == null || values == null || keys.length != values.length) {
            LOG.warn("codex unlocks load aborted: key/value length mismatch "
                    + "(keys={}, values={}); keeping existing state",
                    keys == null ? null : keys.length,
                    values == null ? null : values.length);
            ci.cancel();
        }
    }
}

package dev.mnafix.mixin;

import dev.mnafix.CodexUnlockGuard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hub card 0my48eyxr0c4k5e732g363m4r2x6o: a client-sent codex read
 * hash for an unregistered or advancement-gated entry used to create
 * an unlock+read record out of thin air. Cancel the handler unless
 * the entry exists and is available to the player. See
 * {@link CodexUnlockGuard}.
 *
 * <p>Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(targets = "com.mna.network.messages.to_server.SendCodexEntryReadMessage", remap = false)
public abstract class SendCodexEntryReadGuardMixin {

    @Shadow(remap = false)
    long hash;

    @Inject(method = "Handle", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardReadHash(ServerLevel level, ServerPlayer player,
                                      CallbackInfo ci) {
        if (!CodexUnlockGuard.isAllowed(player, this.hash)) {
            ci.cancel();
        }
    }
}

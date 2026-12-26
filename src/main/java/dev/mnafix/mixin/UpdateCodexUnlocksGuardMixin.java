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
 * Hub card 0my48eyxr0c4k5e732g363m4r2x6o: filter client-sent codex
 * unlock hashes server-side (entry must exist in a loaded guidebook
 * and its required_advancement, if any, must be earned) before the
 * original handler stores them. See {@link CodexUnlockGuard}.
 *
 * <p>Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(targets = "com.mna.network.messages.to_server.UpdateCodexUnlocksMessage", remap = false)
public abstract class UpdateCodexUnlocksGuardMixin {

    @Shadow(remap = false)
    private long[] hashes;

    @Inject(method = "Handle", at = @At("HEAD"), remap = false)
    private void mnafix$filterUnlockHashes(ServerLevel level, ServerPlayer player,
                                           CallbackInfo ci) {
        this.hashes = CodexUnlockGuard.filterUnlocks(player, this.hashes);
    }
}

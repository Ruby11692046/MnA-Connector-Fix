package dev.mnafix.mixin;

import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Iteration 17 (continued): breaking an orphan eldrin_orrery
 * (placedBy == null, see {@link EldrinOrreryMixin}) threw NPE in
 * {@code EldrinOrreryBlock.onRemove}: it unconditionally calls
 * {@code getPlacedBy().toString()} to remove the owner from the
 * orrery limiter saved data. An orphan was never added to the
 * limiter (tick only registers when a player resolves), so
 * removing the nil-UUID string is a no-op and preserves the
 * intended outcome: packDataToBlockItem still runs, the block
 * breaks normally, no fake owner is invented. Found by the
 * Iteration 17 probe phase 2 (creative break of the reloaded
 * orphan; packet handler suppressed the error, block removal
 * aborted mid-onRemove).
 */
@Pseudo
@Mixin(targets = "com.aranaira.magichem.block.EldrinOrreryBlock", remap = false)
public abstract class EldrinOrreryBlockMixin {

    @Redirect(method = "onRemove(Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/level/block/state/BlockState;Z)V",
            at = @At(value = "INVOKE", target = "Ljava/util/UUID;toString()Ljava/lang/String;"),
            remap = false)
    private String mnafix$placedByStringOrNil(UUID uuid) {
        return uuid == null ? new UUID(0L, 0L).toString() : uuid.toString();
    }
}

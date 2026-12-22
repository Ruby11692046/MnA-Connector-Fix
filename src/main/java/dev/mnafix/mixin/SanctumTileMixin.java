package dev.mnafix.mixin;

import com.mna.api.blocks.tile.IMultiblockDefinition;
import com.mna.blocks.tileentities.SanctumTile;
import java.util.Optional;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iteration 14 (0.11.0): circle_of_power placed without an allied
 * faction (setblock, or a factionless player via setPlacedBy which
 * stores getAlliedFaction() == null) crashed the server every tick:
 * SanctumTile.getDefinition dereferences alignedFaction BEFORE its
 * own hasFaction() check. The intended logic is clear from the code
 * that follows (no faction -> Optional.empty), so restore that order.
 * With a faction set, behaviour is unchanged.
 */
@Mixin(value = SanctumTile.class, remap = false)
public abstract class SanctumTileMixin {

    @Shadow
    public abstract boolean hasFaction();

    @Inject(method = "getDefinition", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$noFactionNoDefinition(CallbackInfoReturnable<Optional<IMultiblockDefinition>> cir) {
        if (!hasFaction()) {
            cir.setReturnValue(Optional.empty());
        }
    }
}

package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.ext.AbstractMateriaStorageMultiTypeStaticBlockEntity;
import com.aranaira.magichem.item.MateriaItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * B3 -- quad slot -1 guard on the static multi-type storage
 * (guest1, card 0my5drq6i1g040a060q65445i1b3o).
 *
 * <p>Original (magichem 0.5.2 source,
 * {@code AbstractMateriaStorageMultiTypeStaticBlockEntity}):
 * {@code getMateriaTypeInSlot}, {@code getMateriaAmountInSlot} and
 * {@code setContents(int, MateriaItem, int)} only check
 * {@code pSlot < storedMateria.length}. {@code MateriaJarQuadBlockEntity
 * .getSlotFromWorldCoord} returns -1 for a click outside every cell
 * (or above the lids), and -1 passes the length check, so
 * {@code storedMateria[-1]} throws ArrayIndexOutOfBoundsException.
 * Reached by right-clicking a quad with a filled jar, a filled
 * vessel, or a debug orb (and by the client tooltip handler, which
 * already guards -1 itself).
 *
 * <p>Fix: reject a negative slot at the head of the three methods,
 * returning the same safe defaults the methods already return for
 * an out-of-range slot ({@code null} / {@code -1} / no-op). The
 * in-range behaviour is untouched. {@code fillSlot} needs no guard:
 * its only caller ({@code MateriaJarQuadBlock.use}) computes the
 * slot itself as 0-3. The item-side no-op for a -1 click (so the
 * guard's no-op {@code setContents} does not silently eat the
 * {@code inserted} part) is in {@code MateriaJarVesselQuadMixin};
 * the debug orb needs nothing more -- with this guard it reads a
 * null type for -1 and returns {@code super.useOn}.
 *
 * <p>Method names are the mod-defined names (identical in every
 * mapping), remap = false, following the 45rrm2 / Tier precedents.
 * SRG names are NOT used (see {@code MateriaJarVesselQuadMixin}).
 * Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Pseudo
@Mixin(value = AbstractMateriaStorageMultiTypeStaticBlockEntity.class, remap = false)
public abstract class MateriaStorageSlotGuardMixin {

    @Inject(method = "getMateriaTypeInSlot(I)Lcom/aranaira/magichem/item/MateriaItem;",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardNegativeSlotType(int pSlot,
            CallbackInfoReturnable<MateriaItem> cir) {
        if (pSlot < 0) {
            cir.setReturnValue(null);
        }
    }

    @Inject(method = "getMateriaAmountInSlot(I)I",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardNegativeSlotAmount(int pSlot,
            CallbackInfoReturnable<Integer> cir) {
        if (pSlot < 0) {
            cir.setReturnValue(-1);
        }
    }

    @Inject(method = "setContents(ILcom/aranaira/magichem/item/MateriaItem;I)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardNegativeSlotContents(int pSlot, MateriaItem pMateriaType,
            int pCount, CallbackInfo ci) {
        if (pSlot < 0) {
            ci.cancel();
        }
    }
}

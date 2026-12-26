package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.MateriaManifestBlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Read access to MateriaManifestBlockEntity's private 1-slot
 * {@code itemHandler} (guest1, card 0my45rrm26c205i6w4p6d5n5n2c4v,
 * suspect 3). The field is declared on the target class itself
 * (MateriaManifestBlockEntity.java:48, verified in the 0.5.2 class
 * file by javap), so @Accessor resolves here. The block entity
 * exposes no public getter for the handler (and no
 * {@code getCapability} override), so the accessor is used by
 * BreakDischargeOnRemoveMixin to drop slot 0 on break. Register in
 * the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Pseudo
@Mixin(value = MateriaManifestBlockEntity.class, remap = false)
public interface MateriaManifestBlockEntityAccessor {

    @Accessor(value = "itemHandler", remap = false)
    ItemStackHandler mnafix$getItemHandler();
}

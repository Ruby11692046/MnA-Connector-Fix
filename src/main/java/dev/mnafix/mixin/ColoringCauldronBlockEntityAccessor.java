package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.ColoringCauldronBlockEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Read / clear access to ColoringCauldronBlockEntity's private
 * {@code containedItem} (guest1, card 0my45rrm26c205i6w4p6d5n5n2c4v,
 * suspect 2). The field is declared on the target class itself
 * (ColoringCauldronBlockEntity.java:58, verified in the 0.5.2 class
 * file by javap), so @Accessor resolves here. The existing public
 * {@code getItem()} returns the live stack and cannot clear it, so
 * the accessor is used by BreakDischargeOnRemoveMixin for both the
 * read and the clear-after-drop. Register in the common
 * {@code mixins} list of {@code legacyconnector.mnafix.mixins.json}.
 */
@Pseudo
@Mixin(value = ColoringCauldronBlockEntity.class, remap = false)
public interface ColoringCauldronBlockEntityAccessor {

    @Accessor(value = "containedItem", remap = false)
    ItemStack mnafix$getContainedItem();

    @Accessor(value = "containedItem", remap = false)
    void mnafix$setContainedItem(ItemStack stack);
}

package dev.mnafix.mixin;

import com.aranaira.magichem.item.MateriaVesselItem;
import com.aranaira.magichem.registry.BlockRegistry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.ItemStackNbt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * B2 -- MateriaVesselItem spawns the wrong container from a quad
 * (guest1, card 0my5drq6i1g040a060q65445i1b3o).
 *
 * <p>Original (magichem 0.5.2 source, {@code MateriaVesselItem.useOn},
 * quad branches): the three spawn sites (same-type branch with
 * {@code remaining == 0}, same-type branch with {@code remaining > 0},
 * empty-slot branch) all build the spawned stack with
 * {@code BlockRegistry.MATERIA_JAR}, so the vessel's remainder comes
 * back as a jar. The single-type branches in the same file correctly
 * use {@code MATERIA_VESSEL}, and MateriaJarItem correctly uses
 * {@code MATERIA_JAR} everywhere, so only these three quad sites are
 * wrong (the amount itself is preserved -- only the container type
 * changes).
 *
 * <p>Fix: modify the {@code ItemStack} argument of the
 * {@code ItemEntity} construction in {@code useOn}. A stack built
 * from the jar item is rebuilt as a vessel with the same tag copied
 * over; every other spawned stack (already a vessel) passes through
 * unchanged. The tag copy preserves the {@code remaining} amount the
 * original code attached.
 *
 * <p>Method names are the Mojang names ({@code useOn}), remap =
 * false, following the 45rrm2 / Tier precedents. SRG names are NOT
 * used (see {@code MateriaJarVesselQuadMixin}). Register in the
 * common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Pseudo
@Mixin(value = MateriaVesselItem.class, remap = false)
public abstract class MateriaVesselQuadContainerMixin {

    private static final String USE_ON =
            "useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;";
    private static final String ITEM_ENTITY_INIT =
            "Lnet/minecraft/world/entity/item/ItemEntity;<init>(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/item/ItemStack;)V";

    @ModifyArg(method = USE_ON,
            at = @At(value = "INVOKE", target = ITEM_ENTITY_INIT),
            index = 4, remap = false)
    private ItemStack mnafix$fixSpawnedContainer(ItemStack stack) {
        if (stack.getItem() == ((ItemLike) BlockRegistry.MATERIA_JAR.get()).asItem()) {
            ItemStack fixed = new ItemStack(((ItemLike) BlockRegistry.MATERIA_VESSEL.get()).asItem());
            if (ItemStackNbt.hasTag(stack)) {
                ItemStackNbt.setTag(fixed, ItemStackNbt.getTag(stack).copy());
            }
            return fixed;
        }
        return stack;
    }
}

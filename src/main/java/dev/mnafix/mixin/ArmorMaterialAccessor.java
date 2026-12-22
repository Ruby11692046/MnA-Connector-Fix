package dev.mnafix.mixin;

import net.minecraft.world.item.ArmorMaterial;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/**
 * Iteration 13 (0.10.0): write access to {@code ArmorMaterial}'s
 * {@code layers} so {@code MageArmorFix} can restore the dyeable +
 * overlay layer pair LC's single-layer material conversion dropped.
 */
@Mixin(value = ArmorMaterial.class, remap = false)
public interface ArmorMaterialAccessor {
    @Mutable
    @Accessor(value = "layers", remap = false)
    void mnafix$setLayers(List<ArmorMaterial.Layer> layers);
}

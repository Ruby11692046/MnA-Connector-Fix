package dev.mnafix.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Set;

/**
 * Iteration 12 (0.10.0): write access to {@code BlockEntityType}'s
 * private final {@code validBlocks} set, so
 * {@code DelegationStationFix} can replace it with a copy that also
 * contains {@code mna:delegation_station}. The field is declared on
 * {@code BlockEntityType} itself, so {@code @Accessor} resolves here.
 */
@Mixin(value = BlockEntityType.class, remap = false)
public interface BlockEntityTypeAccessor {
    @Mutable
    @Accessor(value = "validBlocks", remap = false)
    void mnafix$setValidBlocks(Set<Block> validBlocks);
}

package dev.mnafix.mixin;

import com.aranaira.magichem.block.GrandDistilleryBlock;
import dev.mnafix.RightClickFixes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * B4 -- bucket fluid vanishes when the tank has less than 1000 mB
 * free, GrandDistillery (guest1, card
 * 0my5drq6i1g040a060q65445i1b3o).
 *
 * <p>Same bug and same fix as {@code BucketFillGateMixin} (which
 * covers Alembic / Distillery). GrandDistillery's {@code use} has
 * extra locals before the fluid handling, so its
 * {@code insertionQuery} stores live in local slot 18 instead of
 * 15; it therefore needs its own mixin class. Verified against
 * magichem-0.5.2.jar bytecode: the four slot-18 stores are in
 * source order water (ordinal 0), lava (ordinal 1), milk (ordinal
 * 2), generic (ordinal 3); only ordinals 0-2 are gated, the generic
 * branch keeps its correct partial fill.
 *
 * <p>Method names are the Mojang names ({@code use}), remap = false.
 * SRG names are NOT used (see {@code MateriaJarVesselQuadMixin}).
 * Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Pseudo
@Mixin(value = GrandDistilleryBlock.class, remap = false)
public abstract class GrandDistilleryBucketFillGateMixin {

    private static final String USE =
            "use(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;";

    @ModifyVariable(method = USE, at = @At("STORE"), index = 18, ordinal = 0, remap = false)
    private int mnafix$gateWaterBucketFill(int insertionQuery) {
        return RightClickFixes.gateBucketSimulate(insertionQuery, 1000);
    }

    @ModifyVariable(method = USE, at = @At("STORE"), index = 18, ordinal = 1, remap = false)
    private int mnafix$gateLavaBucketFill(int insertionQuery) {
        return RightClickFixes.gateBucketSimulate(insertionQuery, 1000);
    }

    @ModifyVariable(method = USE, at = @At("STORE"), index = 18, ordinal = 2, remap = false)
    private int mnafix$gateMilkBucketFill(int insertionQuery) {
        return RightClickFixes.gateBucketSimulate(insertionQuery, 1000);
    }
}

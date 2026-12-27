package dev.mnafix.mixin;

import com.aranaira.magichem.block.AlembicBlock;
import com.aranaira.magichem.block.DistilleryBlock;
import dev.mnafix.RightClickFixes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * B4 -- bucket fluid vanishes when the tank has less than 1000 mB
 * free, Alembic / Distillery (guest1, card
 * 0my5drq6i1g040a060q65445i1b3o).
 *
 * <p>Original (magichem 0.5.2 source, both files' {@code use}):
 * the water / lava / milk bucket branches test
 * {@code insertionQuery > 0} and then fill the full 1000 mB and hand
 * back an empty bucket. When the tank has less than 1000 mB free,
 * the fill only accepts the free part and the rest of the bucket
 * vanishes. The correct pattern is the one AlchemicalNexus /
 * PrimeAggregator use for slurry buckets:
 * {@code insertionQuery == 1000} -- only accept the bucket when the
 * whole 1000 mB fits, otherwise leave the bucket untouched (the
 * player can try again when there is room).
 *
 * <p>Fix: gate the three bucket-branch stores of the
 * {@code insertionQuery} local to all-or-nothing (see
 * {@link RightClickFixes#gateBucketSimulate}). The generic-container
 * branch is NOT gated: it drains only {@code insertionQuery} from
 * the item, so a partial fill there is correct and must keep working.
 *
 * <p>Targeting (verified by guest1 against magichem-0.5.2.jar
 * bytecode, both classes): the four {@code insertionQuery} stores
 * share local slot 15, in source order water (ordinal 0), lava
 * (ordinal 1), milk (ordinal 2), generic (ordinal 3); only ordinals
 * 0-2 are gated. The early boolean local in {@code use} is a
 * different slot, so the index pins the match.
 *
 * <p>Method names are the Mojang names ({@code use}), remap = false,
 * following the 45rrm2 / Tier precedents. SRG names are NOT used
 * (see {@code MateriaJarVesselQuadMixin}). Register in the common
 * {@code mixins} list of {@code legacyconnector.mnafix.mixins.json}.
 */
@Pseudo
@Mixin(value = {AlembicBlock.class, DistilleryBlock.class}, remap = false)
public abstract class BucketFillGateMixin {

    private static final String USE =
            "use(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;";

    @ModifyVariable(method = USE, at = @At("STORE"), index = 15, ordinal = 0, remap = false)
    private int mnafix$gateWaterBucketFill(int insertionQuery) {
        return RightClickFixes.gateBucketSimulate(insertionQuery, 1000);
    }

    @ModifyVariable(method = USE, at = @At("STORE"), index = 15, ordinal = 1, remap = false)
    private int mnafix$gateLavaBucketFill(int insertionQuery) {
        return RightClickFixes.gateBucketSimulate(insertionQuery, 1000);
    }

    @ModifyVariable(method = USE, at = @At("STORE"), index = 15, ordinal = 2, remap = false)
    private int mnafix$gateMilkBucketFill(int insertionQuery) {
        return RightClickFixes.gateBucketSimulate(insertionQuery, 1000);
    }
}

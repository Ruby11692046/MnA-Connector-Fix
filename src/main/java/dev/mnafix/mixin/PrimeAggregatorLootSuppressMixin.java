package dev.mnafix.mixin;

import com.aranaira.magichem.block.PrimeAggregatorBlock;
import dev.mnafix.BreakDischargeGate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * PrimeAggregator loot suppression (guest1, card
 * 0my45rrm26c205i6w4p6d5n5n2c4v, suspect 1 -- required companion
 * to PrimeAggregatorPackDataMixin).
 *
 * <p>Why this exists: PrimeAggregator is the only
 * {@code IKeepsInventoryOnBreak} block that HAS a loot table
 * ({@code data/magichem/loot_tables/blocks/prime_aggregator.json}
 * drops {@code magichem:prime_aggregator}). Every other pack/unpack
 * block (AlchemicalNexus, Centrifuge, Alembic, ...) has no loot
 * table, so its pack drop is its only drop. Adding the Nexus-style
 * pack drop to PrimeAggregator without touching the loot would drop
 * TWO blocks on every break -- the plain loot item plus the packed
 * item -- i.e. an item-duplication defect. Suppressing the loot drop
 * for this block alone restores the effective Nexus behaviour:
 * exactly one drop, the packed item.
 *
 * <p>Both {@code getDrops} overloads are suppressed: the 6-arg one
 * (called by {@code Block.dropResources}, verified in the 1.21.1
 * bytecode) and the 4-arg one (which builds its own loot params
 * instead of delegating). The loot only fires on paths where
 * {@code onRemove} also runs (player break / explosion via
 * {@code Level.destroyBlock}), so the pack drop always replaces it;
 * creative breaks never call the loot path at all. The mixin targets
 * the vanilla 1.21.1 {@code Block} class with the Mojang method
 * names, remap = false, following the Tier precedent
 * (RecipeManagerTierCacheMixin, vanilla target, common side).
 * Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 *
 * <p>This is a design decision beyond the literal E1 text (which
 * only prescribes the pack drop): it is flagged for eldest /
 * independent review, and E2 must confirm a break yields exactly
 * one item carrying the inventory.
 */
@Mixin(value = Block.class, remap = false)
public class PrimeAggregatorLootSuppressMixin {

    @Inject(
            method = "getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$suppressPrimeAggregatorLoot6(
            BlockState pState, ServerLevel pLevel, BlockPos pPos, BlockEntity pBlockEntity,
            Entity pEntity, ItemStack pTool, CallbackInfoReturnable<List<ItemStack>> cir) {
        if (BreakDischargeGate.shouldSuppressLootDrop(pState.getBlock() instanceof PrimeAggregatorBlock)) {
            cir.setReturnValue(List.of());
        }
    }

    @Inject(
            method = "getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;)Ljava/util/List;",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$suppressPrimeAggregatorLoot4(
            BlockState pState, ServerLevel pLevel, BlockPos pPos, BlockEntity pBlockEntity,
            CallbackInfoReturnable<List<ItemStack>> cir) {
        if (BreakDischargeGate.shouldSuppressLootDrop(pState.getBlock() instanceof PrimeAggregatorBlock)) {
            cir.setReturnValue(List.of());
        }
    }
}

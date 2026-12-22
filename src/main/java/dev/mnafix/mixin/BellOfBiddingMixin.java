package dev.mnafix.mixin;

import com.mna.entities.constructs.ai.ConstructCommandFollowAndGuard;
import com.mna.entities.constructs.ai.base.ConstructTasks;
import com.mna.entities.constructs.animated.Construct;
import java.util.List;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iteration 23: Tier1 {@code assign_delegation_station} can never
 * credit. The advancement is {@code minecraft:item_used_on_block}
 * (bell_of_bidding on delegation_station/lodestar), but the bell
 * handles block clicks in {@code onItemUseFirst} (INTERACT/MOVE/
 * WEAR commands return SUCCESS there), and NeoForge
 * {@code ServerPlayerGameMode.useItemOn} returns immediately when
 * {@code onItemUseFirst} is not PASS -- before either
 * {@code ITEM_USED_ON_BLOCK} trigger site (block useItemOn / item
 * useOn). Verified in-game fix67/fix68: bell index=2 (INTERACT),
 * raycast hit delegation_station, construct moved away, steps
 * stayed 23/30. Default command FOLLOW returns FAIL, so no bell
 * command path ever fires the trigger.
 *
 * <p>Fix: after a successful bell {@code onItemUseFirst} on the
 * server, fire the vanilla trigger exactly as useItemOn would
 * have for a consuming item use. The advancement predicate
 * (match_tool bell + location_check delegation_station/lodestar)
 * still decides credit, so bell use on other blocks is unchanged.
 * Same-shape audit: the only other item_used_on_block advancement
 * is tier_4 upgrade_runeforge (brimstone_charm, a normal useOn
 * item, trigger path intact); other onItemUseFirst items have no
 * such advancement.
 */
@Mixin(targets = "com.mna.items.constructs.BellOfBidding", remap = false)
public abstract class BellOfBiddingMixin {

    @Inject(method = "onItemUseFirst(Lnet/minecraft/world/item/ItemStack;"
                    + "Lnet/minecraft/world/item/context/UseOnContext;)"
                    + "Lnet/minecraft/world/InteractionResult;",
            at = @At("RETURN"), remap = false)
    private void mnafix$fireItemUsedOnBlock(ItemStack stack, UseOnContext context,
                                            CallbackInfoReturnable<InteractionResult> cir) {
        InteractionResult result = cir.getReturnValue();
        if (result != null && result.consumesAction()
                && context.getPlayer() instanceof ServerPlayer serverPlayer
                && !context.getLevel().isClientSide) {
            CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(
                    serverPlayer, context.getClickedPos(), stack.copy());
        }
    }

    /**
     * fix177 (0.14.12): bell ATTACK command never engages. Upstream
     * {@code lambda$issueAttackCommand$3} (verified identical in the
     * original 1.20.1 jar and the LC-translated jar) builds a
     * FOLLOW_DEFEND task, sets follow target + shouldGuard, calls
     * {@code construct.setTarget(victim)} -- and never calls
     * {@code setCurrentCommand}, unlike the FOLLOW/GUARD lambda.
     * In-game fix177: bell index=7, crosshair on a NoAI pig,
     * right-click, construct stayed on its previous command,
     * target=null, pig health 10.0 unchanged for 30 s.
     *
     * <p>Fix: after upstream {@code issueAttackCommand} runs on the
     * server, issue the task it built but dropped, to the same
     * commanding entities upstream resolved (bound construct, else
     * owned constructs following the player within 32 blocks --
     * upstream {@code getCommandingEntities} logic), and re-assert
     * the combat target after the command switch.
     */
    @Inject(method = "issueAttackCommand(Lnet/minecraft/world/item/ItemStack;"
                    + "Lnet/minecraft/world/entity/player/Player;"
                    + "Lnet/minecraft/world/entity/LivingEntity;"
                    + "Lnet/minecraft/world/InteractionHand;)"
                    + "Lnet/minecraft/world/InteractionResultHolder;",
            at = @At("RETURN"), remap = false)
    private void mnafix$issueAttackTask(ItemStack stack, Player player,
                                        LivingEntity victim, InteractionHand hand,
                                        CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        if (player.level().isClientSide) {
            return;
        }
        for (Construct construct : mnafix$commandingEntities(stack, player)) {
            ConstructCommandFollowAndGuard task = (ConstructCommandFollowAndGuard)
                    ConstructTasks.FOLLOW_DEFEND.instantiateTask(construct);
            task.setFollowTarget(player);
            task.setShouldGuard(true);
            construct.setCurrentCommand(player, task);
            construct.setTarget(victim);
        }
    }

    private static List<Construct> mnafix$commandingEntities(ItemStack stack, Player player) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag();
        Entity bound = player.level().getEntity(tag.getInt("commanding_entity"));
        if (bound instanceof Construct construct) {
            return List.of(construct);
        }
        return player.level().getEntitiesOfClass(Construct.class,
                player.getBoundingBox().inflate(32.0),
                construct -> construct.isFollowing(player));
    }
}

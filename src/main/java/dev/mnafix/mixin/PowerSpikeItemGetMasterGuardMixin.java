package dev.mnafix.mixin;

// Integration conversion (v5, 2026-12-22): SRG @Inject names converted to
// mojmap names (load/saveAdditional/getUpdateTag/useOn), Grand destroy
// INVOKE point converted to HEAD, and MasterPos mixins converted to
// @Pseudo + targets form, matching the final 0.15.0 jar annotations.

import com.aranaira.magichem.block.CirclePowerRouterBlock;
import com.aranaira.magichem.block.entity.routers.CirclePowerRouterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * getMaster guard for PowerSpikeItem (guest1, card 0mxolf63a2y0n4q1j3w2f2m325a1j).
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6...): {@code useOn}
 * ({@code m_6225_}) calls {@code cprbe.getMasterPos().asLong()} with no
 * null check, so right-clicking an orphan CirclePower router
 * (masterPos == null: configure not run yet, or the master is gone and
 * the router remains) with a PowerSpike throws NPE on the server thread.
 * The NBT path cannot NPE (load() turns a missing key into (0,0,0)),
 * so the live route is the in-memory null only.
 *
 * <p>Guard: at HEAD, when the clicked block is a CirclePower router
 * whose block entity has a null masterPos, behave exactly like the
 * existing no-source path in {@code place()} (same message, same
 * 20-tick cooldown, {@link InteractionResult#PASS}, no tag written, so
 * nothing is bound). Do NOT change {@code getMasterPos()} itself to
 * return (0,0,0): that would bind power to the origin by mistake.
 * When masterPos is non-null the handler does nothing and the original
 * bind runs unchanged.
 *
 * <p>Method name is the SRG name present in the 0.5.2 class file
 * ({@code m_6225_}), remap = false. Register in the common
 * {@code mixins} list of {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(value = com.aranaira.magichem.item.PowerSpikeItem.class, remap = false)
public abstract class PowerSpikeItemGetMasterGuardMixin {

    @Inject(method = "useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardOrphanPowerSpikeBind(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (!context.getLevel().isClientSide() && context.getPlayer() != null) {
            BlockPos pos = context.getClickedPos();
            if (context.getLevel().getBlockState(pos).getBlock() instanceof CirclePowerRouterBlock
                    && context.getLevel().getBlockEntity(pos) instanceof CirclePowerRouterBlockEntity cprbe
                    && cprbe.getMasterPos() == null) {
                context.getPlayer().sendSystemMessage(Component.translatable("log.magichem.powerspike.nosource"));
                context.getPlayer().getCooldowns().addCooldown(context.getItemInHand().getItem(), 20);
                cir.setReturnValue(InteractionResult.PASS);
                cir.cancel();
            }
        }
    }
}

package dev.mnafix.mixin;

import com.mna.items.sorcery.ItemSpell;
import dev.mnafix.ChanneledCastStop;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hub card 0my4bvryb484d1u305x5u2p1y4n5a (see
 * {@link ChanneledCastStop}).
 *
 * <p>{@code canContinueUsing} returning true unconditionally is
 * what lets the use state survive a hotbar switch / inventory
 * move; restore the vanilla same-item-same-components check so
 * the use ends. The companion {@code LivingEntity} mixin turns
 * that stop into a normal release so cooldown applies.
 *
 * <p>Dimension changes do not stop item use in vanilla, so
 * {@code onUseTick} compares the current dimension against the
 * one channeling started in and releases on mismatch, before
 * any further mana is consumed in the new dimension. The
 * channeled effect entity stays in the old dimension and
 * discards itself when its caster is no longer there.
 *
 * <p>Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(value = ItemSpell.class, remap = false)
public abstract class ItemSpellChanneledStopMixin {

    @Inject(
        method = "canContinueUsing(Lnet/minecraft/world/item/ItemStack;"
            + "Lnet/minecraft/world/item/ItemStack;)Z",
        at = @At("HEAD"),
        cancellable = true,
        remap = false)
    private void mnafix$canContinueUsingSameStack(
            ItemStack oldStack, ItemStack newStack,
            CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(
            ItemStack.isSameItemSameComponents(oldStack, newStack));
    }

    @Inject(
        method = "onUseTick(Lnet/minecraft/world/level/Level;"
            + "Lnet/minecraft/world/entity/LivingEntity;"
            + "Lnet/minecraft/world/item/ItemStack;I)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false)
    private void mnafix$stopChannelOnDimensionChange(
            Level level, LivingEntity entity, ItemStack stack,
            int remainingUseDuration, CallbackInfo ci) {
        if (level.isClientSide() || !(entity instanceof Player player)) {
            return;
        }
        if (ChanneledCastStop.dimensionChanged(player)) {
            ChanneledCastStop.releaseOnce(player);
            ci.cancel();
        }
    }

    @Inject(
        method = "releaseUsing(Lnet/minecraft/world/item/ItemStack;"
            + "Lnet/minecraft/world/level/Level;"
            + "Lnet/minecraft/world/entity/LivingEntity;I)V",
        at = @At("RETURN"),
        remap = false)
    private void mnafix$forgetChannelDimension(
            ItemStack stack, Level level, LivingEntity entity,
            int timeCharged, CallbackInfo ci) {
        if (entity instanceof Player player) {
            ChanneledCastStop.forget(player);
        }
    }
}

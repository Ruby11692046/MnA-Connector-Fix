package dev.mnafix.mixin;

import dev.mnafix.ChanneledCastStop;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hub card 0my4bvryb484d1u305x5u2p1y4n5a (see
 * {@link ChanneledCastStop}).
 *
 * <p>When vanilla stops item use because the held stack no
 * longer matches the use stack (hotbar switch, inventory move)
 * it calls {@code stopUsingItem} directly, skipping
 * {@code ItemSpell.releaseUsing} and therefore the cooldown.
 * For a channeled spell item in that situation, convert the
 * stop into a normal {@code releaseUsingItem} so the release
 * path (cooldown, mana-stunt cleanup, XP) runs exactly as for
 * a manual release. Stops while still holding the spell
 * (silence/mana-out, manual release's inner stop) pass through
 * without cooldown as before, but still forget the recorded
 * channeling dimension: otherwise a later cast started in a
 * different dimension would be released on its first tick as
 * a spurious dimension change. Non-spell items and the client
 * side pass through untouched.
 *
 * <p>Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityChanneledStopMixin {

    @Inject(method = "stopUsingItem()V", at = @At("HEAD"),
            cancellable = true)
    private void mnafix$releaseChanneledSpellOnSwitch(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide()
                || !(self instanceof Player player)
                || !player.isUsingItem()
                || ChanneledCastStop.isReleasing(player)) {
            return;
        }
        ItemStack useItem = player.getUseItem();
        if (!ChanneledCastStop.isSpellItem(useItem)) {
            return;
        }
        ItemStack held = player.getItemInHand(player.getUsedItemHand());
        if (ItemStack.isSameItemSameComponents(useItem, held)) {
            ChanneledCastStop.forget(player);
            return;
        }
        if (ChanneledCastStop.releaseOnce(player)) {
            ci.cancel();
        }
    }
}

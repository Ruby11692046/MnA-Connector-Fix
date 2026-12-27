package dev.mnafix.mixin;

import com.mna.entities.constructs.animated.Construct;
import com.mna.items.ItemInit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Conserves banners given to a construct by right-click.
 *
 * The original {@code Construct.mobInteract} stores a copy of the
 * player's whole banner stack via
 * {@code IConstructConstruction.setBanner} (which copies internally)
 * without shrinking the player's stack and without returning the
 * previously stored banner, so equipping duplicates the stack and
 * overwriting deletes the old banner. {@code dropAllItems} (and
 * therefore death loot) drops hands, hat and storage but never the
 * banner, so a stored banner vanishes on death.
 *
 * This mirrors the existing hat handling: {@code Construct.setHat}
 * drops the previous hat on the server before storing the new one,
 * and {@code dropAllItems} clears the hat through {@code setHat},
 * which drops it. Here {@code setBanner} gains the same
 * drop-the-previous behaviour, {@code dropAllItems} clears the
 * banner through it, and the banner branch of {@code mobInteract}
 * stores exactly one banner and consumes one from the player's hand
 * (not in creative). The bell/debug/repair-kit precedence of the
 * original mobInteract is preserved: if either hand holds one of
 * those, the original method runs unchanged. NBT load writes through
 * {@code IConstructConstruction.setBanner} directly, so loading a
 * stored banner never drops anything.
 */
@Mixin(Construct.class)
public abstract class ConstructBannerConservationMixin {

    @Unique
    private Construct mnafix$self() {
        return (Construct) (Object) this;
    }

    @Inject(method = "setBanner", at = @At("HEAD"))
    private void mnafix$dropPreviousBanner(ItemStack stack, CallbackInfo ci) {
        Construct self = mnafix$self();
        if (self.level().isClientSide()) {
            return;
        }
        ItemStack previous = self.getConstructData().getBanner();
        if (previous != null && !previous.isEmpty()) {
            self.spawnAtLocation(previous.copy());
        }
    }

    @Inject(method = "dropAllItems", at = @At("RETURN"))
    private void mnafix$dropBanner(CallbackInfo ci) {
        Construct self = mnafix$self();
        ItemStack banner = self.getConstructData().getBanner();
        if (banner != null && !banner.isEmpty()) {
            // setBanner drops the previous banner on the server,
            // the same path dropAllItems uses for the hat.
            self.setBanner(ItemStack.EMPTY);
        }
    }

    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void mnafix$equipBanner(Player player, InteractionHand hand,
                                     CallbackInfoReturnable<InteractionResult> cir) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        if (mnafix$isPrecedenceItem(main.getItem())
                || mnafix$isPrecedenceItem(off.getItem())) {
            return;
        }
        ItemStack held = null;
        if (main.getItem() instanceof BannerItem) {
            held = main;
        } else if (off.getItem() instanceof BannerItem) {
            held = off;
        }
        if (held == null) {
            return;
        }
        Construct self = mnafix$self();
        boolean client = self.level().isClientSide();
        self.setBanner(held.copyWithCount(1));
        if (!client && !player.getAbilities().instabuild) {
            held.shrink(1);
        }
        cir.setReturnValue(InteractionResult.sidedSuccess(!client));
    }

    @Unique
    private static boolean mnafix$isPrecedenceItem(Item item) {
        return item == ItemInit.BELL_OF_BIDDING.value()
                || item == ItemInit.__DEBUG.value()
                || item == ItemInit.CONSTRUCT_REPAIR_KIT.value();
    }
}

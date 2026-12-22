package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.GrandCircleFabricationBlockEntity;
import com.aranaira.magichem.block.entity.routers.GrandCircleFabricationRouterBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * masterPos partial-guard completion for
 * GrandCircleFabricationRouterBlockEntity (guest2, card
 * 0mxpbqzu13s574z2p0t4a5w4r026t; guest4 survey result
 * 0mxpbnb6x594x1e2f0d703u1f721k (iii)).
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6..., javap
 * verified): setRecipe / getRecipeItem x2 only check
 * masterPos != null and then dereference getMaster() unchecked,
 * so an orphan router NPEs. HEAD guards return the original
 * masterPos == null default for setRecipe (1 =
 * ERROR_CODE_NO_BLOCK_ENTITY) and, matching the eldest-adopted
 * deviation in card 0mxpbqzda1x38425n1n0p595n5k67,
 * ItemStack.EMPTY.copy() instead of null for getRecipeItem.
 * This router's getMaster() is the re-discovery type (offset
 * scan, no self-removal), so the guard calls it; when a master
 * resolves the original body runs unchanged. clearRecipe is
 * added as a merged method overriding the IHasDeviceRecipeSlot
 * default (unchecked dereference plus fall-through
 * NotImplementedException); the master overrides clearRecipe via
 * its abstract superclass, so no recursion. Normal GUI clear
 * sends the master position and never reaches it. Register in
 * the common mixins list of legacyconnector.mnafix.mixins.json;
 * remap = false follows the integrated Magichem-targeting mixins.
 */
@Mixin(value = GrandCircleFabricationRouterBlockEntity.class, remap = false)
public abstract class GrandCircleFabricationRouterRecipeGuardMixin {

    private boolean mnafix$orphaned() {
        return ((GrandCircleFabricationRouterBlockEntity) (Object) this).getMaster() == null;
    }

    public void clearRecipe() {
        GrandCircleFabricationBlockEntity master =
                ((GrandCircleFabricationRouterBlockEntity) (Object) this).getMaster();
        if (master != null) {
            master.clearRecipe();
        }
    }

    @Inject(method = "setRecipe(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;)B", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardSetRecipe(ItemStack stack, Player player, CallbackInfoReturnable<Byte> cir) {
        if (mnafix$orphaned()) {
            cir.setReturnValue((byte) 1);
        }
    }

    @Inject(method = "getRecipeItem()Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardGetRecipeItem(CallbackInfoReturnable<ItemStack> cir) {
        if (mnafix$orphaned()) {
            cir.setReturnValue(ItemStack.EMPTY.copy());
        }
    }

    @Inject(method = "getRecipeItem(Z)Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardGetRecipeItemBool(boolean flag, CallbackInfoReturnable<ItemStack> cir) {
        if (mnafix$orphaned()) {
            cir.setReturnValue(ItemStack.EMPTY.copy());
        }
    }
}

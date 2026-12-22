package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.AlchemicalNexusBlockEntity;
import com.aranaira.magichem.block.entity.routers.AlchemicalNexusRouterBlockEntity;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * masterPos partial-guard completion for
 * AlchemicalNexusRouterBlockEntity (guest2, card
 * 0mxpbqzu13s574z2p0t4a5w4r026t; guest4 survey result
 * 0mxpbnb6x594x1e2f0d703u1f721k (iii)).
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6..., javap
 * verified): setRecipe / getRecipeItem x2 / needsItemProvisioning /
 * needsAllItemsPresentForProvisioning / getItemProvisioningNeeds /
 * setItemProvisioningInProgress / cancelItemProvisioningInProgress /
 * provideItems only check masterPos != null and then dereference
 * getMaster() unchecked, so an orphan router (masterPos left in NBT,
 * master gone) NPEs when a construct task or recipe check reaches
 * it. HEAD guards return the same defaults as the original
 * masterPos == null branches (setRecipe 1 =
 * ERROR_CODE_NO_BLOCK_ENTITY, false, empty NonNullList, no-op),
 * with one deliberate deviation matching card
 * 0mxpbqzda1x38425n1n0p595n5k67 (eldest-adopted): getRecipeItem
 * returns ItemStack.EMPTY.copy() instead of the original null,
 * which would NPE in ConstructDeviceRecipeMatches.
 *
 * <p>This router's getMaster() is the re-discovery type (offset
 * scan, no self-removal), so the guard calls it and preserves
 * re-discovery; when a master resolves the original body runs
 * unchanged. clearRecipe is added as a merged method overriding
 * the IHasDeviceRecipeSlot default (unchecked getMaster()
 * dereference plus fall-through NotImplementedException); the
 * master class overrides clearRecipe, so no recursion. Normal GUI
 * clear sends the master position and never reaches it.
 * Register in the common mixins list of
 * legacyconnector.mnafix.mixins.json; remap = false follows the
 * integrated Magichem-targeting mixins.
 */
@Mixin(value = AlchemicalNexusRouterBlockEntity.class, remap = false)
public abstract class AlchemicalNexusRouterRecipeItemProvisioningGuardMixin {

    private boolean mnafix$orphaned() {
        return ((AlchemicalNexusRouterBlockEntity) (Object) this).getMaster() == null;
    }

    public void clearRecipe() {
        AlchemicalNexusBlockEntity master =
                ((AlchemicalNexusRouterBlockEntity) (Object) this).getMaster();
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

    @Inject(method = "needsItemProvisioning()Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardNeedsItemProvisioning(CallbackInfoReturnable<Boolean> cir) {
        if (mnafix$orphaned()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "needsAllItemsPresentForProvisioning()Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardNeedsAllItemsPresent(CallbackInfoReturnable<Boolean> cir) {
        if (mnafix$orphaned()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getItemProvisioningNeeds()Lnet/minecraft/core/NonNullList;", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardGetItemProvisioningNeeds(CallbackInfoReturnable<NonNullList<ItemStack>> cir) {
        if (mnafix$orphaned()) {
            cir.setReturnValue(NonNullList.create());
        }
    }

    @Inject(method = "setItemProvisioningInProgress()V", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardSetItemProvisioningInProgress(CallbackInfo ci) {
        if (mnafix$orphaned()) {
            ci.cancel();
        }
    }

    @Inject(method = "cancelItemProvisioningInProgress()V", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardCancelItemProvisioningInProgress(CallbackInfo ci) {
        if (mnafix$orphaned()) {
            ci.cancel();
        }
    }

    @Inject(method = "provideItems(Lnet/minecraft/core/NonNullList;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardProvideItems(NonNullList<ItemStack> stacks, CallbackInfo ci) {
        if (mnafix$orphaned()) {
            ci.cancel();
        }
    }
}

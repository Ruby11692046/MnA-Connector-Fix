package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.routers.GrandCentrifugeRouterBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * getMaster null guard for the router-internal delegation methods of
 * {@code GrandCentrifugeRouterBlockEntity} (guest3, card
 * 0mxpbqzda1x38425n1n0p595n5k67; guest4 survey result
 * 0mxpbnb6x594x1e2f0d703u1f721k, eldest R1 / assignment
 * 0mxpbrq6v38015b4y4t3s705u5i3c).
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6...): each method
 * below is a bare {@code getMaster().<method>(...)} delegation with
 * no null check (javap-verified: single getMaster call, no
 * ifnull/ifnonnull), so a construct task whose coordinate is an
 * unconnected router of this type NPEs. Guarded methods:
 * clean, getMaximumGrime, getRecipeItem, getRecipeItem (boolean).
 *
 * <p>Guard: at HEAD, only when {@code getMaster() == null}, return
 * the safe default and cancel the original body; otherwise the
 * handler is a no-op and the original delegation runs unchanged
 * (getMaster() is then called again and returns the same cached /
 * re-discovered master). Defaults match the already-guarded router
 * implementations in the same jar (Fusery / GrandCentrifuge /
 * GrandFusery / PrimeAggregator provisioning and insertStackFromShlorp:
 * false / empty HashMap / no-op / 0), with two deliberate deviations
 * documented in the patch README: getRecipeItem returns
 * ItemStack.EMPTY.copy() (the master classes' own no-recipe value;
 * the guarded routers' null would NPE in
 * ConstructDeviceRecipeMatches) and getMaximumGrime returns
 * Integer.MAX_VALUE (0 would make ConstructHasGrimeLevel compute
 * 0/0 = NaN and evaluate true). clean() returns 0 (no waste).
 *
 * <p>Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}. Magichem's own method
 * names are unchanged by LC conversion; remap = false follows the
 * integrated Magichem-targeting mixins.
 */
@Mixin(value = GrandCentrifugeRouterBlockEntity.class, remap = false)
public abstract class GrandCentrifugeRouterDelegationNullGuardMixin {


    @Inject(method = "clean()I", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardClean(CallbackInfoReturnable<Integer> cir) {
        if (((GrandCentrifugeRouterBlockEntity) (Object) this).getMaster() == null) {
            cir.setReturnValue(0);
        }
    }

    @Inject(method = "getMaximumGrime()I", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardGetMaximumGrime(CallbackInfoReturnable<Integer> cir) {
        if (((GrandCentrifugeRouterBlockEntity) (Object) this).getMaster() == null) {
            cir.setReturnValue(Integer.MAX_VALUE);
        }
    }

    @Inject(method = "getRecipeItem()Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardGetRecipeItem(CallbackInfoReturnable<ItemStack> cir) {
        if (((GrandCentrifugeRouterBlockEntity) (Object) this).getMaster() == null) {
            cir.setReturnValue(ItemStack.EMPTY.copy());
        }
    }

    @Inject(method = "getRecipeItem(Z)Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardGetRecipeItemBoolean(boolean flag, CallbackInfoReturnable<ItemStack> cir) {
        if (((GrandCentrifugeRouterBlockEntity) (Object) this).getMaster() == null) {
            cir.setReturnValue(ItemStack.EMPTY.copy());
        }
    }

    // setRecipe unconnected guard (guest4 patch 0my22om706f0l37082q6h135q4111):
    // original is a bare getMaster().setRecipe(...) delegation; when
    // unconnected return (byte) 1 like the other guarded routers.
    @Inject(method = "setRecipe(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;)B", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardSetRecipe(ItemStack stack, Player player, CallbackInfoReturnable<Byte> cir) {
        if (((GrandCentrifugeRouterBlockEntity) (Object) this).getMaster() == null) {
            cir.setReturnValue((byte) 1);
        }
    }
}

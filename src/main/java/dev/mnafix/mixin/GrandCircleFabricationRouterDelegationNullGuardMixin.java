package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.routers.GrandCircleFabricationRouterBlockEntity;
import com.aranaira.magichem.item.MateriaItem;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * getMaster null guard for the router-internal delegation methods of
 * {@code GrandCircleFabricationRouterBlockEntity} (guest3, card
 * 0mxpbqzda1x38425n1n0p595n5k67; guest4 survey result
 * 0mxpbnb6x594x1e2f0d703u1f721k, eldest R1 / assignment
 * 0mxpbrq6v38015b4y4t3s705u5i3c).
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6...): each method
 * below is a bare {@code getMaster().<method>(...)} delegation with
 * no null check (javap-verified: single getMaster call, no
 * ifnull/ifnonnull), so a construct task whose coordinate is an
 * unconnected router of this type NPEs. Guarded methods:
 * allowIncreasedDeliverySize, needsProvisioning, getProvisioningNeeds, setProvisioningInProgress, cancelProvisioningInProgress, provide, insertStackFromShlorp.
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
@Mixin(value = GrandCircleFabricationRouterBlockEntity.class, remap = false)
public abstract class GrandCircleFabricationRouterDelegationNullGuardMixin {


    @Inject(method = "allowIncreasedDeliverySize()Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardAllowIncreasedDeliverySize(CallbackInfoReturnable<Boolean> cir) {
        if (((GrandCircleFabricationRouterBlockEntity) (Object) this).getMaster() == null) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "needsProvisioning()Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardNeedsProvisioning(CallbackInfoReturnable<Boolean> cir) {
        if (((GrandCircleFabricationRouterBlockEntity) (Object) this).getMaster() == null) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getProvisioningNeeds()Ljava/util/Map;", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardGetProvisioningNeeds(CallbackInfoReturnable<Map<MateriaItem, Integer>> cir) {
        if (((GrandCircleFabricationRouterBlockEntity) (Object) this).getMaster() == null) {
            cir.setReturnValue(new HashMap<>());
        }
    }

    @Inject(method = "setProvisioningInProgress(Lcom/aranaira/magichem/item/MateriaItem;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardSetProvisioningInProgress(MateriaItem materia, CallbackInfo ci) {
        if (((GrandCircleFabricationRouterBlockEntity) (Object) this).getMaster() == null) {
            ci.cancel();
        }
    }

    @Inject(method = "cancelProvisioningInProgress(Lcom/aranaira/magichem/item/MateriaItem;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardCancelProvisioningInProgress(MateriaItem materia, CallbackInfo ci) {
        if (((GrandCircleFabricationRouterBlockEntity) (Object) this).getMaster() == null) {
            ci.cancel();
        }
    }

    @Inject(method = "provide(Lnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardProvide(ItemStack stack, CallbackInfo ci) {
        if (((GrandCircleFabricationRouterBlockEntity) (Object) this).getMaster() == null) {
            ci.cancel();
        }
    }

    @Inject(method = "insertStackFromShlorp(Lnet/minecraft/world/item/ItemStack;)I", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardInsertStackFromShlorp(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (((GrandCircleFabricationRouterBlockEntity) (Object) this).getMaster() == null) {
            cir.setReturnValue(0);
        }
    }
}

package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.VariegatorBlockEntity;
import com.aranaira.magichem.block.entity.routers.VariegatorRouterBlockEntity;
import com.aranaira.magichem.item.MateriaItem;
import dev.mnafix.RouterDelegationAccessorGuard;
import dev.mnafix.mixin.VariegatorRouterMasterAccessor;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Accessor-based delegation null guard for VariegatorRouterBlockEntity (guest1, card
 * 0mxq2d2qw3e6c193m5e2y5t05605i). Replacement of the 0.14.41 (ii)
 * {@code VariegatorRouterDelegationNullGuardMixin}: the old guard body called {@code getMaster()} to
 * test for null, which on an orphan router (master == null,
 * masterPos == null) fires Magichem's own self-delete
 * ({@code level.setBlock(pos, AIR, 3)}) before the guard can cancel.
 * Every handler below instead calls
 * {@code mnafix$isDelegationOrphaned()}, which reads the cached master
 * through {@code VariegatorRouterMasterAccessor#mnafix$getCachedMaster()} and re-resolves
 * {@code getMasterPos()} with {@code Level#getBlockEntity} -- it never
 * calls {@code getMaster()}.
 *
 * <p>Handlers marked (rewrite) replace an existing (ii) handler with
 * the same target and the same orphan default; handlers marked (new)
 * extend the (ii) coverage to a method the 0.14.41 (ii) mixin did not
 * guard. Orphan defaults (Verified from the 0.14.41 (ii) javap, or from
 * the target method's own null-master path -- see README):
 * boolean {@code false}, {@code getProvisioningNeeds} empty
 * {@code HashMap}, void methods cancelled, {@code insertStackFromShlorp}
 * / {@code clean} / {@code canAcceptStackFromShlorp} {@code 0},
 * {@code getMaximumGrime} {@code Integer.MAX_VALUE},
 * {@code getRecipeItem} {@code ItemStack.EMPTY.copy()},
 * {@code setRecipe} {@code (byte) 1}.
 *
 * <p>Method names are the deobfuscated names present in the 0.5.2 class
 * file, remap = false. The class is already registered in
 * {@code legacyconnector.mnafix.mixins.json}; replacing the file needs
 * no registration change.
 */
@Mixin(value = VariegatorRouterBlockEntity.class, remap = false)
public abstract class VariegatorRouterDelegationNullGuardMixin {

    /**
     * True when this router is orphaned: no cached master, and either
     * no masterPos or nothing of type VariegatorBlockEntity at masterPos.
     * Never calls {@code getMaster()}: same decision as the (i)
     * linkPlugins guard's {@code mnafix$isOrphaned()}, factored through
     * {@link RouterDelegationAccessorGuard} so the truth table is
     * unit-tested. Named {@code mnafix$isDelegationOrphaned} (not
     * {@code mnafix$isOrphaned}) so it cannot collide at merge time
     * with the (i) mixin's private helper of that name on the
     * Centrifuge / Distillery / Fusery targets.
     */
    private boolean mnafix$isDelegationOrphaned() {
        VariegatorRouterBlockEntity self = (VariegatorRouterBlockEntity) (Object) this;
        boolean cachedNull =
                ((VariegatorRouterMasterAccessor) self).mnafix$getCachedMaster() == null;
        BlockPos masterPos = self.getMasterPos();
        Level level = ((BlockEntity) (Object) this).getLevel();
        boolean resolves = level != null && masterPos != null
                && level.getBlockEntity(masterPos) instanceof VariegatorBlockEntity;
        return RouterDelegationAccessorGuard.isOrphaned(
                cachedNull, masterPos == null, resolves);
    }

    // (rewrite of the 0.14.41 (ii) handler)
    @Inject(method = "allowIncreasedDeliverySize()Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardAllowIncreasedDeliverySize(CallbackInfoReturnable<Boolean> cir) {
        if (this.mnafix$isDelegationOrphaned()) {
            cir.setReturnValue(false);
        }
    }

    // (rewrite of the 0.14.41 (ii) handler)
    @Inject(method = "needsProvisioning()Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardNeedsProvisioning(CallbackInfoReturnable<Boolean> cir) {
        if (this.mnafix$isDelegationOrphaned()) {
            cir.setReturnValue(false);
        }
    }

    // (rewrite of the 0.14.41 (ii) handler)
    @Inject(method = "getProvisioningNeeds()Ljava/util/Map;", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardGetProvisioningNeeds(CallbackInfoReturnable<Map<MateriaItem, Integer>> cir) {
        if (this.mnafix$isDelegationOrphaned()) {
            cir.setReturnValue(new HashMap<>());
        }
    }

    // (rewrite of the 0.14.41 (ii) handler)
    @Inject(method = "setProvisioningInProgress(Lcom/aranaira/magichem/item/MateriaItem;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardSetProvisioningInProgress(MateriaItem item, CallbackInfo ci) {
        if (this.mnafix$isDelegationOrphaned()) {
            ci.cancel();
        }
    }

    // (rewrite of the 0.14.41 (ii) handler)
    @Inject(method = "cancelProvisioningInProgress(Lcom/aranaira/magichem/item/MateriaItem;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardCancelProvisioningInProgress(MateriaItem item, CallbackInfo ci) {
        if (this.mnafix$isDelegationOrphaned()) {
            ci.cancel();
        }
    }

    // (rewrite of the 0.14.41 (ii) handler)
    @Inject(method = "provide(Lnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardProvide(ItemStack stack, CallbackInfo ci) {
        if (this.mnafix$isDelegationOrphaned()) {
            ci.cancel();
        }
    }

    // (rewrite of the 0.14.41 (ii) handler)
    @Inject(method = "insertStackFromShlorp(Lnet/minecraft/world/item/ItemStack;)I", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardInsertStackFromShlorp(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (this.mnafix$isDelegationOrphaned()) {
            cir.setReturnValue(0);
        }
    }

    // (new: extends (ii) coverage)
    @Inject(method = "canAcceptStackFromShlorp(Lnet/minecraft/world/item/ItemStack;)I", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardCanAcceptStackFromShlorp(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (this.mnafix$isDelegationOrphaned()) {
            cir.setReturnValue(0);
        }
    }

}

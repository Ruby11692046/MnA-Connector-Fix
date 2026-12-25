package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.CentrifugeBlockEntity;
import com.aranaira.magichem.block.entity.routers.CentrifugeRouterBlockEntity;
import com.aranaira.magichem.item.MateriaItem;
import dev.mnafix.RouterDelegationAccessorGuard;
import dev.mnafix.RouterMasterRefresh;
import dev.mnafix.mixin.CentrifugeRouterMasterAccessor;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.player.Player;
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
 * Accessor-based delegation null guard for CentrifugeRouterBlockEntity (guest1, card
 * 0mxq2d2qw3e6c193m5e2y5t05605i). Replacement of the 0.14.41 (ii)
 * {@code CentrifugeRouterDelegationNullGuardMixin}: the old guard body called {@code getMaster()} to
 * test for null, which on an orphan router (master == null,
 * masterPos == null) fires Magichem's own self-delete
 * ({@code level.setBlock(pos, AIR, 3)}) before the guard can cancel.
 * Every handler below instead calls
 * {@code mnafix$isDelegationOrphaned()}, which reads the cached master
 * through {@code CentrifugeRouterMasterAccessor#mnafix$getCachedMaster()} and re-resolves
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
@Mixin(value = CentrifugeRouterBlockEntity.class, remap = false)
public abstract class CentrifugeRouterDelegationNullGuardMixin {

    /**
     * True when this router is orphaned: no cached master, and either
     * no masterPos or nothing of type CentrifugeBlockEntity at masterPos.
     * Never calls {@code getMaster()}: same decision as the (i)
     * linkPlugins guard's {@code mnafix$isOrphaned()}, factored through
     * {@link RouterDelegationAccessorGuard} so the truth table is
     * unit-tested. Named {@code mnafix$isDelegationOrphaned} (not
     * {@code mnafix$isOrphaned}) so it cannot collide at merge time
     * with the (i) mixin's private helper of that name on the
     * Centrifuge / Distillery / Fusery targets.
     */
    private boolean mnafix$isDelegationOrphaned() {
        CentrifugeRouterBlockEntity self = (CentrifugeRouterBlockEntity) (Object) this;
        CentrifugeBlockEntity cached =
                ((CentrifugeRouterMasterAccessor) self).mnafix$getCachedMaster();
        BlockPos masterPos = self.getMasterPos();
        Level level = ((BlockEntity) (Object) this).getLevel();
        boolean cachedStale = RouterMasterRefresh.isStale(level, masterPos, cached);
        boolean resolves = level != null && masterPos != null
                && level.getBlockEntity(masterPos) instanceof CentrifugeBlockEntity;
        return RouterDelegationAccessorGuard.isOrphaned(
                cached == null, cachedStale, masterPos == null, resolves);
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

    // (rewrite of the 0.14.41 (ii) handler)
    @Inject(method = "clean()I", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardClean(CallbackInfoReturnable<Integer> cir) {
        if (this.mnafix$isDelegationOrphaned()) {
            cir.setReturnValue(0);
        }
    }

    // (rewrite of the 0.14.41 (ii) handler)
    @Inject(method = "getMaximumGrime()I", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardGetMaximumGrime(CallbackInfoReturnable<Integer> cir) {
        if (this.mnafix$isDelegationOrphaned()) {
            cir.setReturnValue(Integer.MAX_VALUE);
        }
    }

    // (rewrite of the 0.14.41 (ii) handler)
    @Inject(method = "getRecipeItem()Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardGetRecipeItem(CallbackInfoReturnable<ItemStack> cir) {
        if (this.mnafix$isDelegationOrphaned()) {
            cir.setReturnValue(ItemStack.EMPTY.copy());
        }
    }

    // (rewrite of the 0.14.41 (ii) handler)
    @Inject(method = "getRecipeItem(Z)Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardGetRecipeItemBoolean(boolean unused, CallbackInfoReturnable<ItemStack> cir) {
        if (this.mnafix$isDelegationOrphaned()) {
            cir.setReturnValue(ItemStack.EMPTY.copy());
        }
    }

    // (new: extends (ii) coverage)
    @Inject(method = "canAcceptStackFromShlorp(Lnet/minecraft/world/item/ItemStack;)I", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardCanAcceptStackFromShlorp(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (this.mnafix$isDelegationOrphaned()) {
            cir.setReturnValue(0);
        }
    }

    // (new: extends (ii) coverage)
    @Inject(method = "setRecipe(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;)B", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardSetRecipe(ItemStack stack, Player player, CallbackInfoReturnable<Byte> cir) {
        if (this.mnafix$isDelegationOrphaned()) {
            cir.setReturnValue((byte) 1);
        }
    }

}

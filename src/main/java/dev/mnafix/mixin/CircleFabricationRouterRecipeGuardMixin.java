package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.CircleFabricationBlockEntity;
import com.aranaira.magichem.block.entity.routers.CircleFabricationRouterBlockEntity;
import dev.mnafix.RouterMasterRefresh;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * masterPos partial-guard completion for
 * CircleFabricationRouterBlockEntity (guest2, card
 * 0mxpbqzu13s574z2p0t4a5w4r026t; guest4 survey result
 * 0mxpbnb6x594x1e2f0d703u1f721k (iii)).
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6..., javap
 * verified): setRecipe / getRecipeItem x2 only check
 * masterPos != null and then dereference getMaster() unchecked,
 * so an orphan router NPEs. This router is not an
 * IRouterBlockEntity, so the IHasDeviceRecipeSlot clearRecipe
 * default throws NotImplementedException for it outright.
 *
 * <p>The guard deliberately does NOT call getMaster(): this
 * router's getMaster() checkcasts the block entity at masterPos
 * (ClassCastException if another type sits there) and turns the
 * router itself to AIR when no master resolves. Instead it reads
 * the cached master through CircleFabricationRouterMasterAccessor
 * (guest4, card 0mxpew1gx1o5e296u0z2e5w3g0o6c; identical copy
 * included in this patch, skip if already integrated) and falls
 * back to a type-checked lookup at masterPos. Orphan defaults:
 * setRecipe 1 = ERROR_CODE_NO_BLOCK_ENTITY (original
 * masterPos == null branch), getRecipeItem
 * ItemStack.EMPTY.copy() (eldest-adopted deviation from card
 * 0mxpbqzda1x38425n1n0p595n5k67 instead of the original null).
 * When a master resolves the original body runs unchanged; note
 * the original body then calls getMaster(), which resolves the
 * same master (cached, or the type-checked masterPos lookup), so
 * no self-removal path is taken. clearRecipe is added as a
 * merged method delegating to the resolved master, or no-op when
 * orphaned; the master overrides clearRecipe via its abstract
 * superclass, so no recursion. Normal GUI clear sends the master
 * position and never reaches it. Register in the common mixins
 * list of legacyconnector.mnafix.mixins.json; remap = false
 * follows the integrated Magichem-targeting mixins.
 */
@Mixin(value = CircleFabricationRouterBlockEntity.class, remap = false)
public abstract class CircleFabricationRouterRecipeGuardMixin {

    private CircleFabricationBlockEntity mnafix$resolveMaster() {
        CircleFabricationRouterBlockEntity self =
                (CircleFabricationRouterBlockEntity) (Object) this;
        CircleFabricationBlockEntity master =
                ((CircleFabricationRouterMasterAccessor) self).mnafix$getCachedMaster();
        BlockPos masterPos = self.getMasterPos();
        Level level = ((BlockEntity) (Object) this).getLevel();
        // Drop a stale cached master (removed/replaced at masterPos)
        // before deciding: only a live same-type BlockEntity at
        // masterPos (or a non-stale cache = that same instance) may
        // receive clearRecipe / let setRecipe/getRecipeItem run.
        if (RouterMasterRefresh.isStale(level, masterPos, master)) {
            master = null;
        }
        if (master == null) {
            if (masterPos != null && level != null
                    && level.getBlockEntity(masterPos) instanceof CircleFabricationBlockEntity found) {
                master = found;
            }
        }
        return master;
    }

    public void clearRecipe() {
        CircleFabricationBlockEntity master = mnafix$resolveMaster();
        if (master != null) {
            master.clearRecipe();
        }
    }

    @Inject(method = "setRecipe(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;)B", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardSetRecipe(ItemStack stack, Player player, CallbackInfoReturnable<Byte> cir) {
        if (mnafix$resolveMaster() == null) {
            cir.setReturnValue((byte) 1);
        }
    }

    @Inject(method = "getRecipeItem()Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardGetRecipeItem(CallbackInfoReturnable<ItemStack> cir) {
        if (mnafix$resolveMaster() == null) {
            cir.setReturnValue(ItemStack.EMPTY.copy());
        }
    }

    @Inject(method = "getRecipeItem(Z)Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardGetRecipeItemBool(boolean flag, CallbackInfoReturnable<ItemStack> cir) {
        if (mnafix$resolveMaster() == null) {
            cir.setReturnValue(ItemStack.EMPTY.copy());
        }
    }
}

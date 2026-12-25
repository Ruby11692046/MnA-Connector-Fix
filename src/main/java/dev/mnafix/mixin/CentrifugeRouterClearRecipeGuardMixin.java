package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.CentrifugeBlockEntity;
import com.aranaira.magichem.block.entity.routers.CentrifugeRouterBlockEntity;
import dev.mnafix.RouterMasterRefresh;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * clearRecipe delegation for CentrifugeRouterBlockEntity (guest2, card
 * 0mxpbqzu13s574z2p0t4a5w4r026t; guest4 survey result
 * 0mxpbnb6x594x1e2f0d703u1f721k (iii)).
 *
 * <p>The router does not override clearRecipe, so the
 * IHasDeviceRecipeSlot default runs: it dereferences getMaster()
 * with no null check (NPE for an unconnected router reached via a
 * modified DeviceRecipeClearC2SPacket) and then falls through to
 * throw NotImplementedException even after a successful delegation.
 * This merged method overrides the default. It deliberately does
 * NOT call getMaster(): this router's getMaster() checkcasts the
 * block entity at masterPos (ClassCastException if another type
 * sits there) and turns the router itself to AIR when no master
 * resolves (javap verified on magichem-0.5.2.jar SHA-256
 * 391ff5d6...), the disappearance fixed for use/analog in card
 * 0mxpew1gx1o5e296u0z2e5w3g0o6c. Instead it reads the cached master
 * through the existing CentrifugeRouterMasterAccessor (already in
 * snapshot 0.14.30) and falls back to a type-checked lookup at
 * masterPos; with neither, it is a no-op and the router stays.
 * The master class overrides clearRecipe via its abstract
 * superclass, so delegation cannot recurse into the default.
 * Normal GUI clear sends the master position and never reaches
 * this method. Register in the common mixins list of
 * legacyconnector.mnafix.mixins.json; remap = false follows the
 * integrated Magichem-targeting mixins.
 */
@Mixin(value = CentrifugeRouterBlockEntity.class, remap = false)
public abstract class CentrifugeRouterClearRecipeGuardMixin {

    public void clearRecipe() {
        CentrifugeRouterBlockEntity self = (CentrifugeRouterBlockEntity) (Object) this;
        CentrifugeBlockEntity master =
                ((CentrifugeRouterMasterAccessor) self).mnafix$getCachedMaster();
        BlockPos masterPos = self.getMasterPos();
        Level level = ((BlockEntity) (Object) this).getLevel();
        // Stale cached master (removed/replaced at masterPos, loaded
        // chunk) must not receive the delegation: drop it and fall
        // back to the type-checked live lookup below, so clearRecipe
        // only ever delegates to the BlockEntity currently at
        // masterPos (or a non-stale cache, which is that same
        // instance). Unloaded master chunk: isStale is false and the
        // cache is kept, matching RouterMasterRefresh's guard.
        if (RouterMasterRefresh.isStale(level, masterPos, master)) {
            master = null;
        }
        if (master == null) {
            if (masterPos != null && level != null
                    && level.getBlockEntity(masterPos) instanceof CentrifugeBlockEntity found) {
                master = found;
            }
        }
        if (master != null) {
            master.clearRecipe();
        }
    }
}

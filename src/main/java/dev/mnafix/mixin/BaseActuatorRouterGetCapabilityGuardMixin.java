package dev.mnafix.mixin;

import net.minecraft.world.level.block.entity.BlockEntity;
import com.aranaira.magichem.block.entity.routers.BaseActuatorRouterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.Capability;
import legacyconnector.v1_20_1.net.minecraftforge.common.util.LazyOptional;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * getCapability guard for BaseActuatorRouterBlockEntity (guest2, card
 * 0mxq2d0xg4x3k4z4v1p1e694o435o; guest1 inventory result
 * 0mxq2b1gp0w1z4v123b3g0j3t6s5r (b)1, eldest split
 * 0mxq2dafi1e301t236v6w2x332c3a).
 *
 * <p>The original getCapability(Capability, Direction) calls
 * getMaster() twice with no prior check (javap-verified on
 * magichem-0.5.2.jar SHA-256 391ff5d6...). This router's
 * getMaster() is the self-removing kind: with no cached master and
 * no resolvable master at masterPos it setBlock(AIR)s the router
 * itself. Any capability query - a hopper, pipe, another mod, or
 * Forge itself - therefore deletes an unconnected router. This HEAD
 * guard returns LazyOptional.empty() (the same value the original
 * returns after the deletion) when the router is orphaned, without
 * ever calling getMaster(): the cached master is read through
 * BaseActuatorRouterMasterAccessor and masterPos is resolved with a
 * type-checked lookup, the same orphan-check shape as the
 * integrated linkPlugins guards. When a master is cached or
 * resolvable at masterPos the guard does nothing and the original
 * body runs unchanged, including its resolve-and-cache behaviour.
 * Side effects intentionally dropped for orphans: the self-removal,
 * the ClassCastException when a wrong-type block entity sits at
 * masterPos, and the NullPointerException when level is null.
 * Register in the common mixins list of
 * legacyconnector.mnafix.mixins.json; remap = false follows the
 * integrated Magichem-targeting mixins. This single implementation is inherited by all six Actuator*RouterBlockEntity subclasses (none overrides getCapability, javap-verified), so this one mixin covers the Actuator x6 share. Its master field is typed as plain BlockEntity and the original getMaster() assigns whatever block entity sits at masterPos without a checkcast, so the orphan test below likewise accepts any BlockEntity at masterPos.
 */
// Helper name mnafix$isOrphanedForCapability: deliberately distinct from
// mnafix$isOrphaned in the integrated linkPlugins guards - reusing that name
// caused Mixin method-overwrite-conflict warnings on Centrifuge/Distillery/
// Fusery (measured 2026-12-16, test3 client).
// Forge capability types must use the Legacy Connector prefixed name
// (legacyconnector.v1_20_1.net.minecraftforge.*): the unprefixed name does not
// exist at runtime and Mixin attach fails with ClassNotFoundException
// (measured 2026-12-16, first patched-client run).
@Mixin(value = BaseActuatorRouterBlockEntity.class, remap = false)
public abstract class BaseActuatorRouterGetCapabilityGuardMixin {

    @Inject(method = "getCapability(Llegacyconnector/v1_20_1/net/minecraftforge/common/capabilities/Capability;"
            + "Lnet/minecraft/core/Direction;)Llegacyconnector/v1_20_1/net/minecraftforge/common/util/LazyOptional;",
            at = @At("HEAD"), cancellable = true, remap = false)
    private <T> void mnafix$guardGetCapability(Capability<T> capability, Direction side,
            CallbackInfoReturnable<LazyOptional<T>> cir) {
        if (mnafix$isOrphanedForCapability()) {
            cir.setReturnValue(LazyOptional.empty());
        }
    }

    private boolean mnafix$isOrphanedForCapability() {
        BaseActuatorRouterBlockEntity self = (BaseActuatorRouterBlockEntity) (Object) this;
        if (((BaseActuatorRouterMasterAccessor) self).mnafix$getCachedMaster() != null) {
            return false;
        }
        Level level = ((BlockEntity) (Object) this).getLevel();
        BlockPos masterPos = self.getMasterPos();
        return level == null || masterPos == null
                || !(level.getBlockEntity(masterPos) instanceof BlockEntity);
    }
}

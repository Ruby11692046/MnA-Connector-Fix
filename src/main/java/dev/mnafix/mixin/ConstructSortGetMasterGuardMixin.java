package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.AcidBasinBlockEntity;
import com.aranaira.magichem.block.entity.CentrifugeBlockEntity;
import com.aranaira.magichem.block.entity.CircleFabricationBlockEntity;
import com.aranaira.magichem.block.entity.CirclePowerBlockEntity;
import com.aranaira.magichem.block.entity.ConjurerBlockEntity;
import com.aranaira.magichem.block.entity.DistilleryBlockEntity;
import com.aranaira.magichem.block.entity.FuseryBlockEntity;
import com.aranaira.magichem.block.entity.MateriaManifestBlockEntity;
import com.aranaira.magichem.block.entity.VariegatorBlockEntity;
import com.aranaira.magichem.block.entity.routers.AcidBasinRouterBlockEntity;
import com.aranaira.magichem.block.entity.routers.BaseActuatorRouterBlockEntity;
import com.aranaira.magichem.block.entity.routers.CentrifugeRouterBlockEntity;
import com.aranaira.magichem.block.entity.routers.CircleFabricationRouterBlockEntity;
import com.aranaira.magichem.block.entity.routers.CirclePowerRouterBlockEntity;
import com.aranaira.magichem.block.entity.routers.ConjurerRouterBlockEntity;
import com.aranaira.magichem.block.entity.routers.DistilleryRouterBlockEntity;
import com.aranaira.magichem.block.entity.routers.FuseryRouterBlockEntity;
import com.aranaira.magichem.block.entity.routers.MateriaManifestRouterBlockEntity;
import com.aranaira.magichem.block.entity.routers.VariegatorRouterBlockEntity;
import com.aranaira.magichem.block.entity.routers.IRouterBlockEntity;
import com.aranaira.magichem.entities.constructs.ai.ConstructSortMateriaFromDevice;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Orphan guard for
 * ConstructSortMateriaFromDevice#selectMateriaStackFromSource()
 * (guest4, card 0mxq2d1x11o3n4e4z3z5n1x036z3g; guest1 inventory
 * (b)8). New file: register in the common "mixins" list of
 * legacyconnector.mnafix.mixins.json.
 *
 * <p>Original (magichem-0.5.2.jar): when the source device is an
 * IRouterBlockEntity, it calls source.getMaster() (interface call)
 * and then instanceof-checks the result (distillation / separation
 * masters), so a null result is safe. But for the 10 self-deleting
 * getMaster() implementations (Centrifuge / Distillery / Fusery /
 * BaseActuator covering Actuator x6 / CircleFabrication /
 * CirclePower / Conjurer / Variegator / MateriaManifest /
 * AcidBasin) an unconnected source router deleted itself, and a
 * wrong-type masterPos threw ClassCastException.
 * IRouterBlockEntity declares no getMasterPos(), hence the
 * per-type branches.
 *
 * <p>Guard: redirect only that interface call. For a self-deleting
 * type, do NOT call getMaster() when orphaned (cached master via
 * the existing *RouterMasterAccessor -- AcidBasin via the new
 * accessor in this patch -- is null and masterPos does not resolve
 * to the expected master type); return null, which the original
 * instanceof chain treats as "no sortable contents". For
 * BaseActuator the cached-master accessor returns BlockEntity and
 * the concrete master type varies per actuator, so re-discovery is
 * accepted when masterPos points at any block entity (the original
 * checkcast behaviour is then unchanged from today). All other
 * router types have non-deleting getMaster() and pass through
 * unchanged, as do connected / re-discoverable cases.
 * Mojmap names, remap = false (LegacyConnector).
 */
@Mixin(value = ConstructSortMateriaFromDevice.class, remap = false)
public abstract class ConstructSortGetMasterGuardMixin {

    @Redirect(method = "selectMateriaStackFromSource()Z",
            at = @At(value = "INVOKE",
                    target = "Lcom/aranaira/magichem/block/entity/routers/"
                            + "IRouterBlockEntity;getMaster()"
                            + "Lnet/minecraft/world/level/block/entity/"
                            + "BlockEntity;"),
            remap = false)
    private BlockEntity mnafix$guardRouterGetMaster(
            IRouterBlockEntity source) {
        if (source instanceof CentrifugeRouterBlockEntity router) {
            if (((CentrifugeRouterMasterAccessor) router).mnafix$getCachedMaster() != null) {
                return source.getMaster();
            }
            Level level = ((BlockEntity) router).getLevel();
            if (level != null && router.getMasterPos() != null
                    && level.getBlockEntity(router.getMasterPos()) instanceof CentrifugeBlockEntity) {
                return source.getMaster();
            }
            return null;
        }
        if (source instanceof DistilleryRouterBlockEntity router) {
            if (((DistilleryRouterMasterAccessor) router).mnafix$getCachedMaster() != null) {
                return source.getMaster();
            }
            Level level = ((BlockEntity) router).getLevel();
            if (level != null && router.getMasterPos() != null
                    && level.getBlockEntity(router.getMasterPos()) instanceof DistilleryBlockEntity) {
                return source.getMaster();
            }
            return null;
        }
        if (source instanceof FuseryRouterBlockEntity router) {
            if (((FuseryRouterMasterAccessor) router).mnafix$getCachedMaster() != null) {
                return source.getMaster();
            }
            Level level = ((BlockEntity) router).getLevel();
            if (level != null && router.getMasterPos() != null
                    && level.getBlockEntity(router.getMasterPos()) instanceof FuseryBlockEntity) {
                return source.getMaster();
            }
            return null;
        }
        if (source instanceof BaseActuatorRouterBlockEntity router) {
            if (((BaseActuatorRouterMasterAccessor) router).mnafix$getCachedMaster() != null) {
                return source.getMaster();
            }
            Level level = ((BlockEntity) router).getLevel();
            if (level != null && router.getMasterPos() != null
                    && level.getBlockEntity(router.getMasterPos()) != null) {
                return source.getMaster();
            }
            return null;
        }
        if (source instanceof CircleFabricationRouterBlockEntity router) {
            if (((CircleFabricationRouterMasterAccessor) router).mnafix$getCachedMaster() != null) {
                return source.getMaster();
            }
            Level level = ((BlockEntity) router).getLevel();
            if (level != null && router.getMasterPos() != null
                    && level.getBlockEntity(router.getMasterPos()) instanceof CircleFabricationBlockEntity) {
                return source.getMaster();
            }
            return null;
        }
        if (source instanceof CirclePowerRouterBlockEntity router) {
            if (((CirclePowerRouterMasterAccessor) router).mnafix$getCachedMaster() != null) {
                return source.getMaster();
            }
            Level level = ((BlockEntity) router).getLevel();
            if (level != null && router.getMasterPos() != null
                    && level.getBlockEntity(router.getMasterPos()) instanceof CirclePowerBlockEntity) {
                return source.getMaster();
            }
            return null;
        }
        if (source instanceof ConjurerRouterBlockEntity router) {
            if (((ConjurerRouterMasterAccessor) router).mnafix$getCachedMaster() != null) {
                return source.getMaster();
            }
            Level level = ((BlockEntity) router).getLevel();
            if (level != null && router.getMasterPos() != null
                    && level.getBlockEntity(router.getMasterPos()) instanceof ConjurerBlockEntity) {
                return source.getMaster();
            }
            return null;
        }
        if (source instanceof VariegatorRouterBlockEntity router) {
            if (((VariegatorRouterMasterAccessor) router).mnafix$getCachedMaster() != null) {
                return source.getMaster();
            }
            Level level = ((BlockEntity) router).getLevel();
            if (level != null && router.getMasterPos() != null
                    && level.getBlockEntity(router.getMasterPos()) instanceof VariegatorBlockEntity) {
                return source.getMaster();
            }
            return null;
        }
        if (source instanceof MateriaManifestRouterBlockEntity router) {
            if (((MateriaManifestRouterMasterAccessor) router).mnafix$getCachedMaster() != null) {
                return source.getMaster();
            }
            Level level = ((BlockEntity) router).getLevel();
            if (level != null && router.getMasterPos() != null
                    && level.getBlockEntity(router.getMasterPos()) instanceof MateriaManifestBlockEntity) {
                return source.getMaster();
            }
            return null;
        }
        if (source instanceof AcidBasinRouterBlockEntity router) {
            if (((AcidBasinRouterMasterAccessor) router).mnafix$getCachedMaster() != null) {
                return source.getMaster();
            }
            Level level = ((BlockEntity) router).getLevel();
            if (level != null && router.getMasterPos() != null
                    && level.getBlockEntity(router.getMasterPos()) instanceof AcidBasinBlockEntity) {
                return source.getMaster();
            }
            return null;
        }
        return source.getMaster();
    }
}

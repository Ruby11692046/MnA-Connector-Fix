package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.DistilleryBlockEntity;
import com.aranaira.magichem.block.entity.routers.DistilleryRouterBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Orphan guard for the master-side plugin linking of
 * DistilleryBlockEntity#linkPlugins() (guest4, card
 * 0mxq2d1x11o3n4e4z3z5n1x036z3g; guest1 inventory (b)7, card
 * 0mxq0ox804l115a5y120a0x3w1k0m). New file: register in the common
 * "mixins" list of legacyconnector.mnafix.mixins.json.
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6...): when a
 * plugin's target machine is a DistilleryRouterBlockEntity,
 * linkPlugins() calls router.getMaster() and links the plugin only
 * when the result is this. For this router type getMaster()
 * replaces the router itself with AIR (no drop) when neither the
 * cached master nor masterPos resolves, and throws
 * ClassCastException when masterPos points at a wrong-type block
 * entity. linkPlugins() runs from the master's onLoad and tick, so
 * merely placing/loading a master next to an unconnected router at
 * a valid offset deleted that router.
 *
 * <p>Guard: redirect only that getMaster() call. Do NOT call
 * getMaster() when the router is orphaned -- cached master (via the
 * existing DistilleryRouterMasterAccessor, registered in 0.14.41)
 * is null AND masterPos does not point at a DistilleryBlockEntity
 * -- and return null instead; the original master == this
 * comparison then simply does not link the plugin, exactly as for
 * a router connected to another master. When a master is cached or
 * re-discoverable from masterPos, the original getMaster() runs
 * unchanged, so connected linking (including re-discovery) is
 * behaviour-identical. Mojmap names, remap = false.
 */
@Mixin(value = DistilleryBlockEntity.class, remap = false)
public abstract class DistilleryMasterLinkPluginsGetMasterGuardMixin {

    @Redirect(method = "linkPlugins()V",
            at = @At(value = "INVOKE",
                    target = "Lcom/aranaira/magichem/block/entity/routers/"
                            + "DistilleryRouterBlockEntity;getMaster()"
                            + "Lcom/aranaira/magichem/block/entity/"
                            + "DistilleryBlockEntity;"),
            remap = false)
    private DistilleryBlockEntity mnafix$guardRouterGetMaster(
            DistilleryRouterBlockEntity router) {
        if (((DistilleryRouterMasterAccessor) router)
                .mnafix$getCachedMaster() != null) {
            return router.getMaster();
        }
        Level level = ((BlockEntity) router).getLevel();
        if (level != null && router.getMasterPos() != null
                && level.getBlockEntity(router.getMasterPos())
                        instanceof DistilleryBlockEntity) {
            return router.getMaster();
        }
        return null;
    }
}

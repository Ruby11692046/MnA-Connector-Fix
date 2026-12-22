package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.CentrifugeBlockEntity;
import com.aranaira.magichem.block.entity.ext.AbstractDirectionalPluginBlockEntity;
import com.aranaira.magichem.block.entity.routers.CentrifugeRouterBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Orphan guard for the plugin-link delegation of
 * {@code CentrifugeRouterBlockEntity} (guest4, card
 * 0mxpbqyzm3c191q5v506b1r0k2a5l; guest2 R1 hold review
 * 0mxplte9v5r1c19374s6z50145x2g, eldest fix instruction
 * 0mxplumqj2r5c5p4a1y1a1p2d7315). Replacement source for the
 * same-named class integrated in snapshot 0.14.30; registration
 * unchanged, no other file changes.
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6...):
 * {@code linkPlugins()}, {@code linkPluginsDeferred()} and
 * {@code removePlugin(...)} are bare {@code getMaster().<same>(...)}
 * delegations. The previous {@code @Redirect} version prevented the
 * NPE when the master was null, but the receiver-side
 * {@code getMaster()} evaluation still ran first, and for this router
 * type {@code getMaster()} replaces the router itself with AIR (no
 * drop) when the master cannot be resolved from the cached field or
 * {@code masterPos} -- so placing/removing an actuator next to an
 * unconnected router still deleted it. A {@code masterPos} pointing
 * at a wrong-type block entity also threw ClassCastException on
 * {@code getMaster()}'s checkcast before the redirect.
 *
 * <p>Guard (same pattern as the use/analog accessor patch, card
 * 0mxpew1gx1o5e296u0z2e5w3g0o6c): at HEAD, do NOT call
 * {@code getMaster()}. Read the cached {@code master} field through
 * {@code CentrifugeRouterMasterAccessor} (already present and registered
 * in snapshot 0.14.34) and, when that is null, check whether
 * {@code masterPos} still points at a {@code CentrifugeBlockEntity} (the
 * re-discovery case {@code getMaster()} would have resolved). Only
 * when neither holds is the router orphaned and the delegation
 * cancelled as a no-op (there is no machine to link the plugin
 * into, so nothing is lost), leaving the router in place. When a
 * master exists or is re-discoverable the original body runs
 * unchanged, including {@code getMaster()}'s own re-discovery.
 * Names are mojmap with {@code remap = false} (LegacyConnector
 * remaps Magichem to Mojang names at runtime).
 */
@Mixin(value = CentrifugeRouterBlockEntity.class, remap = false)
public abstract class CentrifugeRouterLinkPluginsGetMasterGuardMixin {

    @Inject(method = "linkPlugins()V", at = @At("HEAD"),
            cancellable = true, remap = false)
    private void mnafix$guardLinkPlugins(CallbackInfo ci) {
        if (mnafix$isOrphaned()) {
            ci.cancel();
        }
    }

    @Inject(method = "linkPluginsDeferred()V", at = @At("HEAD"),
            cancellable = true, remap = false)
    private void mnafix$guardLinkPluginsDeferred(CallbackInfo ci) {
        if (mnafix$isOrphaned()) {
            ci.cancel();
        }
    }

    @Inject(method = "removePlugin"
                    + "(Lcom/aranaira/magichem/block/entity/ext/"
                    + "AbstractDirectionalPluginBlockEntity;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardRemovePlugin(
            AbstractDirectionalPluginBlockEntity plugin, CallbackInfo ci) {
        if (mnafix$isOrphaned()) {
            ci.cancel();
        }
    }

    private boolean mnafix$isOrphaned() {
        CentrifugeRouterBlockEntity router = (CentrifugeRouterBlockEntity) (Object) this;
        if (((CentrifugeRouterMasterAccessor) router).mnafix$getCachedMaster() != null) {
            return false;
        }
        Level level = ((BlockEntity) (Object) this).getLevel();
        return !(level != null
                && router.getMasterPos() != null
                && level.getBlockEntity(router.getMasterPos())
                        instanceof CentrifugeBlockEntity);
    }
}

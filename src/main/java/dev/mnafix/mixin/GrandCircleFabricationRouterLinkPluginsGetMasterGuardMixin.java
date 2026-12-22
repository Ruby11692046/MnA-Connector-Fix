package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.GrandCircleFabricationBlockEntity;
import com.aranaira.magichem.block.entity.ext.AbstractDirectionalPluginBlockEntity;
import com.aranaira.magichem.block.entity.routers.GrandCircleFabricationRouterBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * getMaster null guard for the plugin-link delegation of
 * {@code GrandCircleFabricationRouterBlockEntity} (guest4, card
 * 0mxpbqyzm3c191q5v506b1r0k2a5l; survey result
 * 0mxpbnb6x594x1e2f0d703u1f721k, R1 approve
 * 0mxpbrq6v38015b4y4t3s705u5i3c).
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6...): each of
 * {@code linkPlugins()}, {@code linkPluginsDeferred()} and
 * {@code removePlugin(...)} is a bare
 * {@code getMaster().<same>(...)} delegation with no null check.
 * Placing/removing an actuator facing an unconnected router reaches
 * {@code linkPluginsDeferred}/{@code removePlugin} in normal play
 * (AbstractDirectionalPluginBlockEntity.getTargetMachine returns any
 * adjacent ICanTakePlugins), so a null master NPEs.
 *
 * <p>Guard: redirect the master call itself; when the master is
 * null the delegation is a no-op (there is no machine to link the
 * plugin into, so nothing is lost), otherwise the original call
 * runs unchanged. {@code getMaster()} is not called an extra time,
 * so its re-discovery / self-removal behaviour is unchanged.
 *
 * <p>Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}. Names are mojmap with
 * {@code remap = false}: at runtime LegacyConnector remaps Magichem
 * to Mojang names, so SRG-name targets would fail injection
 * (see snapshot 0.14.28 ActuatorFire crash, card
 * 0mxpb4n0b0d4k1m411h0671026q65).
 */
@Mixin(value = GrandCircleFabricationRouterBlockEntity.class, remap = false)
public abstract class GrandCircleFabricationRouterLinkPluginsGetMasterGuardMixin {

    @Redirect(method = "linkPlugins()V",
            at = @At(value = "INVOKE",
                    target = "Lcom/aranaira/magichem/block/entity/GrandCircleFabricationBlockEntity;"
                            + "linkPlugins()V"),
            remap = false)
    private void mnafix$guardLinkPlugins(GrandCircleFabricationBlockEntity master) {
        if (master != null) {
            master.linkPlugins();
        }
    }

    @Redirect(method = "linkPluginsDeferred()V",
            at = @At(value = "INVOKE",
                    target = "Lcom/aranaira/magichem/block/entity/GrandCircleFabricationBlockEntity;"
                            + "linkPluginsDeferred()V"),
            remap = false)
    private void mnafix$guardLinkPluginsDeferred(GrandCircleFabricationBlockEntity master) {
        if (master != null) {
            master.linkPluginsDeferred();
        }
    }

    @Redirect(method = "removePlugin"
                    + "(Lcom/aranaira/magichem/block/entity/ext/"
                    + "AbstractDirectionalPluginBlockEntity;)V",
            at = @At(value = "INVOKE",
                    target = "Lcom/aranaira/magichem/block/entity/GrandCircleFabricationBlockEntity;"
                            + "removePlugin(Lcom/aranaira/magichem/block/entity/ext/"
                            + "AbstractDirectionalPluginBlockEntity;)V"),
            remap = false)
    private void mnafix$guardRemovePlugin(GrandCircleFabricationBlockEntity master,
            AbstractDirectionalPluginBlockEntity plugin) {
        if (master != null) {
            master.removePlugin(plugin);
        }
    }
}

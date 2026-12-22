package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.MirrorLabyrinthBlockEntity;
import com.aranaira.magichem.block.entity.routers.MirrorLabyrinthRouterBlockEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * getMaster null guard for the MirrorLabyrinth router delegation
 * (guest4, card 0mxpbqyzm3c191q5v506b1r0k2a5l; survey result
 * 0mxpbnb6x594x1e2f0d703u1f721k, R1 approve
 * 0mxpbrq6v38015b4y4t3s705u5i3c).
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6...):
 * {@code hasConstruct()}, {@code tryAbsorbConstruct(Player)} and
 * {@code ejectConstruct()} are bare {@code getMaster().<same>(...)}
 * delegations with no null check. Right-clicking an unconnected
 * MirrorLabyrinth router with the Bell of Bidding reaches
 * {@code hasConstruct()} via CommonEventHandler.onBlockActivated
 * (instanceof ICanAbsorbConstructs) in normal play, so a null
 * master NPEs.
 *
 * <p>Guard: redirect the master call itself. With no master there
 * is no labyrinth holding a construct, so {@code hasConstruct}
 * and {@code tryAbsorbConstruct} return {@code false} (nothing
 * absorbed, caller proceeds as "no construct / not absorbed") and
 * {@code ejectConstruct} is a no-op. When a master exists the
 * original call runs unchanged. {@code getMaster()} is not called
 * an extra time, so its re-discovery / self-removal behaviour is
 * unchanged.
 *
 * <p>Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}. Names are mojmap with
 * {@code remap = false}: at runtime LegacyConnector remaps Magichem
 * to Mojang names, so SRG-name targets would fail injection
 * (see snapshot 0.14.28 ActuatorFire crash, card
 * 0mxpb4n0b0d4k1m411h0671026q65).
 */
@Mixin(value = MirrorLabyrinthRouterBlockEntity.class, remap = false)
public abstract class MirrorLabyrinthRouterDelegationGetMasterGuardMixin {

    @Redirect(method = "hasConstruct()Z",
            at = @At(value = "INVOKE",
                    target = "Lcom/aranaira/magichem/block/entity/"
                            + "MirrorLabyrinthBlockEntity;hasConstruct()Z"),
            remap = false)
    private boolean mnafix$guardHasConstruct(MirrorLabyrinthBlockEntity master) {
        return master != null && master.hasConstruct();
    }

    @Redirect(method = "tryAbsorbConstruct"
                    + "(Lnet/minecraft/world/entity/player/Player;)Z",
            at = @At(value = "INVOKE",
                    target = "Lcom/aranaira/magichem/block/entity/"
                            + "MirrorLabyrinthBlockEntity;tryAbsorbConstruct"
                            + "(Lnet/minecraft/world/entity/player/Player;)Z"),
            remap = false)
    private boolean mnafix$guardTryAbsorbConstruct(
            MirrorLabyrinthBlockEntity master, Player player) {
        return master != null && master.tryAbsorbConstruct(player);
    }

    @Redirect(method = "ejectConstruct()V",
            at = @At(value = "INVOKE",
                    target = "Lcom/aranaira/magichem/block/entity/"
                            + "MirrorLabyrinthBlockEntity;ejectConstruct()V"),
            remap = false)
    private void mnafix$guardEjectConstruct(MirrorLabyrinthBlockEntity master) {
        if (master != null) {
            master.ejectConstruct();
        }
    }
}

package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.AlchemicalNexusBlockEntity;
import com.aranaira.magichem.entities.constructs.ai.ConstructSetDeviceRecipe;
import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * getMaster null guard for {@code ConstructSetDeviceRecipe.tick}
 * (guest3, card 0mxp6sgw5585o0x3v4r46610n6i5g; survey result
 * 0mxp6nubf0x3o1q214g563r4j2n2c, eldest R1 approve
 * 0mxp6tcgg30083k02145a1u470q08).
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6..., javap offsets
 * in the SRG-named jar, method {@code m_8037_} = mojmap
 * {@code tick}): when the construct arrives at the device
 * (MOVE_TO_DEVICE -&gt; WAIT_AT_DEVICE), if the target block entity is
 * an {@code AlchemicalNexusRouterBlockEntity} it calls
 * {@code router.getMaster().setInitiatingPlayer(ownerId)} at offset
 * 136 with no null check, so an orphan router whose master
 * re-discovery fails NPEs there. The second
 * {@code setInitiatingPlayer} call at offset 164 is the
 * master-block branch and is not redirected (ordinal 0 only).
 *
 * <p>Guard: redirect that one call; when the master is null, skip
 * {@code setInitiatingPlayer} (no-op), otherwise call it exactly as
 * before. {@code getMaster()} is not called an extra time, so the
 * re-discovery behaviour is unchanged.
 *
 * <p>Known residual, deliberately out of this card's scope: after
 * this guard the tick continues into the
 * {@code IHasDeviceRecipeSlot} handling, where the router's
 * {@code getRecipeItem()}/{@code setRecipe()} delegation is only
 * masterPos-guarded. With {@code masterPos == null},
 * {@code getRecipeItem()} returns null and the tick's
 * {@code recipeItem.equals(...)} can NPE; with a stale
 * {@code masterPos} the delegation itself can NPE. That is the
 * (d) router-internal delegation reachability item on guest2's card
 * 0mxp6spg75g524x114o6k1d6x1k3k; whether this card's construct E2
 * should wait for (d), or this guard should instead abort the tick,
 * is an eldest/R1 decision flagged in the result.
 *
 * <p>Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}. Names are mojmap with
 * {@code remap = false}, following the integrated Magichem-targeting
 * mixins.
 */
@Mixin(value = ConstructSetDeviceRecipe.class, remap = false)
public abstract class ConstructSetDeviceRecipeGetMasterGuardMixin {

    @Redirect(method = "tick()V",
            at = @At(value = "INVOKE",
                    target = "Lcom/aranaira/magichem/block/entity/AlchemicalNexusBlockEntity;"
                            + "setInitiatingPlayer(Ljava/util/UUID;)V",
                    ordinal = 0),
            remap = false)
    private void mnafix$guardSetInitiatingPlayer(AlchemicalNexusBlockEntity master, UUID ownerId) {
        if (master != null) {
            master.setInitiatingPlayer(ownerId);
        }
    }
}

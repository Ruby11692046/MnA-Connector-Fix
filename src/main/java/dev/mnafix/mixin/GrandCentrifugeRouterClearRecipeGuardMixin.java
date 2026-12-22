package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.GrandCentrifugeBlockEntity;
import com.aranaira.magichem.block.entity.routers.GrandCentrifugeRouterBlockEntity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * clearRecipe delegation for GrandCentrifugeRouterBlockEntity (guest2, card
 * 0mxpbqzu13s574z2p0t4a5w4r026t; guest4 survey result
 * 0mxpbnb6x594x1e2f0d703u1f721k (iii)).
 *
 * <p>The router does not override clearRecipe, so the
 * IHasDeviceRecipeSlot default runs: it dereferences getMaster()
 * with no null check (NPE for an unconnected router reached via a
 * modified DeviceRecipeClearC2SPacket) and then falls through to
 * throw NotImplementedException even after a successful delegation.
 * This merged method overrides the default: delegate only when a
 * master resolves, otherwise no-op. This router's getMaster() is
 * the re-discovery type (offset scan, no self-removal, javap
 * verified on magichem-0.5.2.jar SHA-256 391ff5d6...), so calling
 * it here is safe and preserves re-discovery. The master class
 * overrides clearRecipe (directly or via its abstract superclass),
 * so delegation cannot recurse into the default. Normal GUI clear
 * sends the master position and never reaches this method.
 * Register in the common mixins list of
 * legacyconnector.mnafix.mixins.json; remap = false follows the
 * integrated Magichem-targeting mixins.
 */
@Mixin(value = GrandCentrifugeRouterBlockEntity.class, remap = false)
public abstract class GrandCentrifugeRouterClearRecipeGuardMixin {

    public void clearRecipe() {
        GrandCentrifugeBlockEntity master =
                ((GrandCentrifugeRouterBlockEntity) (Object) this).getMaster();
        if (master != null) {
            master.clearRecipe();
        }
    }
}

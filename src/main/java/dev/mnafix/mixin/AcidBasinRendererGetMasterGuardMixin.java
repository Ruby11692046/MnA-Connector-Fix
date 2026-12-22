package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.AcidBasinBlockEntity;
import com.aranaira.magichem.block.entity.renderer.AcidBasinBlockEntityRenderer;
import com.aranaira.magichem.block.entity.routers.AcidBasinRouterBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Orphan guard for AcidBasinBlockEntityRenderer#render (guest4,
 * card 0mxq2d1x11o3n4e4z3z5n1x036z3g; guest1 inventory (b)9). New
 * file: register in the "client" list of
 * legacyconnector.mnafix.mixins.json (renderer is client-only).
 *
 * <p>Original (magichem-0.5.2.jar): when the crosshair target is an
 * AcidBasinRouterBlockEntity, render() calls router.getMaster()
 * and draws the gauge only when the result is the rendered basin.
 * That getMaster() is self-deleting when unresolvable (client-side
 * setBlock; server persistence Unverified) and checkcasts
 * masterPos.
 *
 * <p>Guard: redirect only that call; when orphaned (cached master
 * via the new AcidBasinRouterMasterAccessor is null and masterPos
 * does not point at an AcidBasinBlockEntity) return null without
 * calling getMaster() -- the original identity comparison then
 * skips the gauge. Connected / re-discoverable cases run the
 * original getMaster() unchanged. Mojmap, remap = false.
 */
@Mixin(value = AcidBasinBlockEntityRenderer.class, remap = false)
public abstract class AcidBasinRendererGetMasterGuardMixin {

    @Redirect(method = "render"
                    + "(Lcom/aranaira/magichem/block/entity/"
                    + "AcidBasinBlockEntity;F"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;"
                    + "II)V",
            at = @At(value = "INVOKE",
                    target = "Lcom/aranaira/magichem/block/entity/routers/"
                            + "AcidBasinRouterBlockEntity;getMaster()"
                            + "Lcom/aranaira/magichem/block/entity/"
                            + "AcidBasinBlockEntity;"),
            remap = false)
    private AcidBasinBlockEntity mnafix$guardRouterGetMaster(
            AcidBasinRouterBlockEntity router) {
        if (((AcidBasinRouterMasterAccessor) router)
                .mnafix$getCachedMaster() != null) {
            return router.getMaster();
        }
        Level level = ((BlockEntity) router).getLevel();
        if (level != null && router.getMasterPos() != null
                && level.getBlockEntity(router.getMasterPos())
                        instanceof AcidBasinBlockEntity) {
            return router.getMaster();
        }
        return null;
    }
}

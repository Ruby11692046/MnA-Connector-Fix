package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.routers.MirrorLabyrinthRouterBlockEntity;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Orphan-router guard for MirrorLabyrinthRouterBlockEntity (see README).
 * <p>{@code destroyMaster()} calls {@code getLevel().destroyBlock(getMasterPos(), true)}
 * with no null check, so breaking an orphan router throws NPE
 * (CommonEventHandler.onBlockBroken calls it on every router break).
 * This mixin cancels at HEAD when {@code masterPos} is null, skipping
 * only the master destruction; the router block itself still breaks
 * normally (the break is driven by the BreakEvent caller, not by this
 * method).

 * <p>Method names are the SRG names in the 0.5.2 class file where they
 * override Mojang methods ({@code m_142466_} for {@code load}),
 * remap = false; {@code destroyMaster} is Magichem's own method name.
 * Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(value = MirrorLabyrinthRouterBlockEntity.class, remap = false)
public abstract class MirrorLabyrinthRouterDestroyMasterNullGuardMixin {

    @Shadow
    private BlockPos masterPos;

    @Inject(method = "destroyMaster()V", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardOrphanDestroyMaster(CallbackInfo ci) {
        if (this.masterPos == null) {
            ci.cancel();
        }
    }

}

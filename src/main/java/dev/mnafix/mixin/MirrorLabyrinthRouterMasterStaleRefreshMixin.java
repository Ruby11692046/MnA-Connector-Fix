package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.routers.MirrorLabyrinthRouterBlockEntity;
import com.aranaira.magichem.block.entity.MirrorLabyrinthBlockEntity;
import dev.mnafix.RouterMasterRefresh;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stale-master refresh for MirrorLabyrinthRouterBlockEntity (offset-scan (Family A)).
 *
 * <p>At HEAD of {@code getMaster()}, clears the cached {@code master}
 * when it is stale (removed, or no longer the BlockEntity at
 * {@code masterPos} while that chunk is loaded). {@code masterPos}
 * is kept, so the existing lazy-resolution logic immediately below
 * re-resolves to the live master (same-position replacement) or
 * takes its existing orphan path (Family B self-delete / Family A
 * null). The handler never cancels and never returns a value: the
 * original method body always runs. See {@code README.md} and
 * {@code RouterMasterRefresh} for the decision rule and the
 * {@code isLoaded} guard that prevents false invalidation while
 * the master chunk is unloaded.
 *
 * <p>Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(value = MirrorLabyrinthRouterBlockEntity.class, remap = false)
public abstract class MirrorLabyrinthRouterMasterStaleRefreshMixin {

    @Shadow
    private BlockPos masterPos;

    @Shadow
    private MirrorLabyrinthBlockEntity master;


    @Inject(method = "getMaster", at = @At("HEAD"), remap = false)
    private void mnafix$refreshStaleMaster(CallbackInfoReturnable<MirrorLabyrinthBlockEntity> cir) {
        Level level = ((BlockEntity) (Object) this).getLevel();
        if (RouterMasterRefresh.isStale(level, this.masterPos, this.master)) {
            this.master = null;
        }
    }
}

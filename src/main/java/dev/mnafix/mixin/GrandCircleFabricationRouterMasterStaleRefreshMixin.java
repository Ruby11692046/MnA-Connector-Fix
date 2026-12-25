package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.routers.GrandCircleFabricationRouterBlockEntity;
import com.aranaira.magichem.block.entity.GrandCircleFabricationBlockEntity;
import dev.mnafix.RouterMasterRefresh;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.aranaira.magichem.block.entity.ext.AbstractDirectionalPluginBlockEntity;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stale-master refresh for GrandCircleFabricationRouterBlockEntity (offset-scan (Family A)).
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
 * <p>Same refresh is also injected at HEAD of
 * {@code getPlugins()} and {@code needsSorting()}, which read the {@code master} field
 * directly instead of calling {@code getMaster()} (案1b bypass).
 *
 * <p>Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(value = GrandCircleFabricationRouterBlockEntity.class, remap = false)
public abstract class GrandCircleFabricationRouterMasterStaleRefreshMixin {

    @Shadow
    private BlockPos masterPos;

    @Shadow
    private GrandCircleFabricationBlockEntity master;


    @Inject(method = "getMaster", at = @At("HEAD"), remap = false)
    private void mnafix$refreshStaleMaster(CallbackInfoReturnable<GrandCircleFabricationBlockEntity> cir) {
        Level level = ((BlockEntity) (Object) this).getLevel();
        if (RouterMasterRefresh.isStale(level, this.masterPos, this.master)) {
            this.master = null;
        }
    }

    @Inject(method = "getPlugins", at = @At("HEAD"), remap = false)
    private void mnafix$refreshStaleMasterForPlugins(CallbackInfoReturnable<List<AbstractDirectionalPluginBlockEntity>> cir) {
        Level level = ((BlockEntity) (Object) this).getLevel();
        if (RouterMasterRefresh.isStale(level, this.masterPos, this.master)) {
            this.master = null;
        }
    }

    @Inject(method = "needsSorting", at = @At("HEAD"), remap = false)
    private void mnafix$refreshStaleMasterForSorting(CallbackInfoReturnable<Boolean> cir) {
        Level level = ((BlockEntity) (Object) this).getLevel();
        if (RouterMasterRefresh.isStale(level, this.masterPos, this.master)) {
            this.master = null;
        }
    }
}

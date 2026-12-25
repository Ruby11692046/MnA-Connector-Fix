package dev.mnafix.mixin;

import com.mna.api.entities.construct.ai.ConstructCommandTileEntityInteract;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stale cached block-entity guard for construct TE-interact tasks.
 *
 * <p>{@code ConstructCommandTileEntityInteract.getTileEntity()} returns
 * {@code _cached_te_ref} unconditionally once non-null; the cache is only
 * cleared by start/setTileEntity. If the block at {@code blockPos} is
 * removed and replaced with the same type (new BE instance) while a task
 * (PlaceItem/TakeItem/Craft/Runeforge/Runescribe/FollowLodestar) is
 * running, the task keeps operating on the detached old BE
 * (reproduced E2: REPRO_STALE=true, oldRemoved=true).
 *
 * <p>At HEAD, drop the cache when it no longer is the live BE at
 * blockPos: removed, level-less, or a different instance is present in a
 * loaded chunk. The original method then re-fetches through its own
 * isLoaded + teClass.isInstance checks, so a same-type replacement is
 * picked up and a different-type/absent BE yields null instead of the
 * stale reference. An unloaded chunk keeps the cache (the original
 * cannot fetch then either, and identity is re-checked once loaded).
 */
@Mixin(value = ConstructCommandTileEntityInteract.class, remap = false)
public abstract class ConstructCachedTeStaleGuardMixin {

    @Shadow
    protected BlockPos blockPos;

    @Shadow
    private BlockEntity _cached_te_ref;

    @Inject(method = "getTileEntity", at = @At("HEAD"), remap = false)
    private void mnafix$dropStaleCachedTe(CallbackInfoReturnable<BlockEntity> cir) {
        BlockEntity cached = this._cached_te_ref;
        if (cached == null || this.blockPos == null) {
            return;
        }
        Level level = cached.getLevel();
        boolean stale = cached.isRemoved() || level == null
                || (level.isLoaded(this.blockPos)
                    && level.getBlockEntity(this.blockPos) != cached);
        if (stale) {
            this._cached_te_ref = null;
        }
    }
}

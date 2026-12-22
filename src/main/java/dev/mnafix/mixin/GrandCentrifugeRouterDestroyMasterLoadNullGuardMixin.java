package dev.mnafix.mixin;

// Integration conversion (v5, 2026-12-22): SRG @Inject names converted to
// mojmap names (load/saveAdditional/getUpdateTag/useOn), Grand destroy
// INVOKE point converted to HEAD, and MasterPos mixins converted to
// @Pseudo + targets form, matching the final 0.15.0 jar annotations.

import com.aranaira.magichem.block.entity.routers.GrandCentrifugeRouterBlockEntity;
import dev.mnafix.RouterLoadGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Orphan-router guard for GrandCentrifugeRouterBlockEntity (see README).
 * <p>{@code destroyMaster()} drops the LABORATORY_CHARM first (when the
 * upgrade is present) and then calls
 * {@code getLevel().destroyBlock(getMasterPos(), true)} with no null
 * check, so breaking an orphan router throws NPE. This mixin cancels at
 * the {@code destroyBlock} call itself when {@code masterPos} is null,
 * so the charm drop above it still runs and both the master destruction
 * and the following {@code destroyRouters} call are skipped. The router
 * block itself still breaks normally (the break is driven by the
 * BreakEvent caller, not by this method).
 * <p>{@code load()} ({@code m_142466_}) calls
 * {@code BlockPos.of(nbt.getLong("masterPos"))} unconditionally, so a
 * tag written by the guarded save (key omitted when masterPos was null)
 * reloads as {@code masterPos = (0,0,0)}. This mixin records at HEAD
 * whether the tag contains the key and, at TAIL, restores
 * {@code masterPos} to null iff the key was absent -- the same
 * arm/disarm shape as the first guard patch, judged by
 * {@code nbt.contains("masterPos")} and never by value == 0, so a real
 * master at the origin (0,0,0) is never nulled by mistake. Other fields
 * read by load() are untouched.

 * <p>Method names are the SRG names in the 0.5.2 class file where they
 * override Mojang methods ({@code m_142466_} for {@code load}),
 * remap = false; {@code destroyMaster} is Magichem's own method name.
 * Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(value = GrandCentrifugeRouterBlockEntity.class, remap = false)
public abstract class GrandCentrifugeRouterDestroyMasterLoadNullGuardMixin {

    @Shadow
    private BlockPos masterPos;

    @Inject(method = "destroyMaster()V", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardOrphanDestroyMaster(CallbackInfo ci) {
        if (this.masterPos == null) {
            ci.cancel();
        }
    }

    @Inject(method = "load(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("HEAD"), remap = false)
    private void mnafix$armLoadGuard(CompoundTag nbt, CallbackInfo ci) {
        RouterLoadGuard.noteHasMasterPosKey(this, nbt.contains("masterPos"));
    }

    @Inject(method = "load(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"), remap = false)
    private void mnafix$disarmLoadGuard(CompoundTag nbt, CallbackInfo ci) {
        if (RouterLoadGuard.restoreNullIfKeyAbsent(this)) {
            this.masterPos = null;
        }
    }

}

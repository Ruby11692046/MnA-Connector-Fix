package dev.mnafix.mixin;

// Integration conversion (v5, 2026-12-22): SRG @Inject names converted to
// mojmap names (load/saveAdditional/getUpdateTag/useOn), Grand destroy
// INVOKE point converted to HEAD, and MasterPos mixins converted to
// @Pseudo + targets form, matching the final 0.15.0 jar annotations.

import dev.mnafix.RouterMasterPosGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * AcidBasin-type null guard for GrandCircleFabricationRouterBlockEntity.
 *
 * <p>Original (magichem-0.5.2.jar, javap -p -c, SHA-256 391ff5d6...):
 * {@code m_183515_} (saveAdditional) and {@code m_5995_}
 * (getUpdateTag) call {@code masterPos.asLong()} with no null check, so an
 * orphan router (masterPos == null) throws NPE. AcidBasinRouterBlockEntity
 * instead guards with {@code ifnull} and skips writing the
 * {@code "masterPos"} key. This mixin reproduces exactly that observable
 * behaviour without cancelling the method (the original body also writes
 * other fields and calls super.saveAdditional, which must still run):
 * at HEAD, if masterPos is null it is temporarily set to
 * {@code BlockPos.ZERO}; at TAIL / RETURN the {@code "masterPos"} key is
 * removed from the tag and masterPos is restored to null. The method
 * bodies use masterPos only for the putLong (verified by javap: no
 * getMaster() call in either method), so the temporary value is never
 * observed by other code in the method.
 *
 * <p>Method names are the SRG names present in the 0.5.2 class file
 * ({@code m_183515_} / {@code m_5995_}), remap = false.
 * Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Pseudo
@Mixin(targets = "com.aranaira.magichem.block.entity.routers.GrandCircleFabricationRouterBlockEntity", remap = false)
public abstract class GrandCircleFabricationRouterMasterPosNullGuardMixin {

    @Shadow(remap = false)
    private BlockPos masterPos;

    @Inject(method = "saveAdditional(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("HEAD"), remap = false)
    private void mnafix$armMasterPosGuard(CompoundTag tag, CallbackInfo ci) {
        if (RouterMasterPosGuard.disarm(this) && BlockPos.ZERO.equals(this.masterPos)) {
            this.masterPos = null;
        }
        if (this.masterPos == null) {
            this.masterPos = BlockPos.ZERO;
            RouterMasterPosGuard.arm(this);
        }
    }

    @Inject(method = "saveAdditional(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"), remap = false)
    private void mnafix$disarmMasterPosGuard(CompoundTag tag, CallbackInfo ci) {
        if (RouterMasterPosGuard.disarm(this)) {
            tag.remove("masterPos");
            this.masterPos = null;
        }
    }

    @Inject(method = "getUpdateTag()Lnet/minecraft/nbt/CompoundTag;", at = @At("HEAD"), remap = false)
    private void mnafix$armMasterPosGuardTag(CallbackInfoReturnable<CompoundTag> cir) {
        if (RouterMasterPosGuard.disarm(this) && BlockPos.ZERO.equals(this.masterPos)) {
            this.masterPos = null;
        }
        if (this.masterPos == null) {
            this.masterPos = BlockPos.ZERO;
            RouterMasterPosGuard.arm(this);
        }
    }

    @Inject(method = "getUpdateTag()Lnet/minecraft/nbt/CompoundTag;", at = @At("RETURN"), remap = false)
    private void mnafix$disarmMasterPosGuardTag(CallbackInfoReturnable<CompoundTag> cir) {
        if (RouterMasterPosGuard.disarm(this)) {
            cir.getReturnValue().remove("masterPos");
            this.masterPos = null;
        }
    }
}

package dev.mnafix.mixin;

import com.aranaira.magichem.block.GrandDistilleryRouterBlock;
import com.aranaira.magichem.block.entity.GrandDistilleryBlockEntity;
import com.aranaira.magichem.block.entity.routers.GrandDistilleryRouterBlockEntity;
import com.mna.api.spells.base.IModifiedSpellPart;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.api.spells.collections.Components;
import dev.mnafix.GetMasterGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * getMaster guard for GrandDistilleryRouterBlock.onHitBySpell (SPLASH branch)
 * (accessor rework guest4, card 0mxpf3cs92b5b6n1y070v51725m4y).
 *
 * <p>Guard: at HEAD, when the spell carries SPLASH and the router
 * is orphaned, return true (unchanged from snapshot 0.14.29: the
 * spell is handled with no cleaning applied, there is no master to
 * clean). Other spells, and routers with a master, fall through
 * unchanged.
 *
 * <p>Guard condition (changed 2026-12-16, card 0mxpf3cs92b5b6n1y070v51725m4y): do NOT
 * call {@code getMaster()} here. Magichem's {@code getMaster()}
 * turns the router itself to AIR (no drop) when the master cannot
 * be resolved, so the previous {@code router.getMaster() == null}
 * check made a SPLASH spell hitting an unconnected router delete
 * it. Instead this guard reads the cached {@code master} field
 * through {@code GrandDistilleryRouterMasterAccessor} and, when that is
 * null, checks whether {@code masterPos} still points at a
 * {@code GrandDistilleryBlockEntity} (the re-discovery case
 * {@code getMaster()} would have resolved). Only when neither
 * holds is the router treated as orphaned and the spell blocked,
 * leaving the block in place. Same pattern as the
 * Centrifuge/Distillery/Fusery spell guards in 0.14.29 and the
 * use/analog accessor patch (card 0mxpew1gx1o5e296u0z2e5w3g0o6c).
 * If masterPos points at a wrong-type BE, the guard now blocks
 * instead of letting {@code getMaster()} throw ClassCastException
 * on its checkcast.
 *
 * <p>Method name is the deobfuscated name present in snapshot
 * 0.14.29 ({@code onHitBySpell}), remap = false. Register in the
 * common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json} (already registered in
 * 0.14.29; the accessor must be added, see README).
 */
@Mixin(value = GrandDistilleryRouterBlock.class, remap = false)
public abstract class GrandDistilleryRouterBlockGetMasterGuardMixin {

    @Inject(method = "onHitBySpell(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lcom/mna/api/spells/base/ISpellDefinition;)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardOrphanSplash(Level level, BlockPos blockPos, ISpellDefinition def, CallbackInfoReturnable<Boolean> cir) {
        BlockEntity be = level.getBlockEntity(blockPos);
        if (!(be instanceof GrandDistilleryRouterBlockEntity router)) {
            return;
        }
        boolean hasSplash = false;
        for (IModifiedSpellPart isp : def.getComponents()) {
            if (isp.getPart().equals(Components.SPLASH)) {
                hasSplash = true;
                break;
            }
        }
        if (hasSplash) {
            boolean orphaned = ((GrandDistilleryRouterMasterAccessor) router).mnafix$getCachedMaster() == null
                    && !(router.getMasterPos() != null
                            && level.getBlockEntity(router.getMasterPos()) instanceof GrandDistilleryBlockEntity);
            if (GetMasterGuard.shouldBlockSplashSpell(true, orphaned)) {
                cir.setReturnValue(true);
                cir.cancel();
            }
        }
    }
}

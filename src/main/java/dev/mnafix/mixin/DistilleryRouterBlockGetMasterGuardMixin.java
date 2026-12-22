package dev.mnafix.mixin;

import com.aranaira.magichem.block.DistilleryRouterBlock;
import com.aranaira.magichem.block.entity.DistilleryBlockEntity;
import com.aranaira.magichem.block.entity.routers.DistilleryRouterBlockEntity;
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
 * getMaster guard for DistilleryRouterBlock.onHitBySpell
 * (guest1, card 0mxolf63a2y0n4q1j3w2f2m325a1j; hasMaster rework
 * guest3, card 0mxp85kry4369282r3l280w1x6b3x, design B approved
 * by eldest 2026-12-16).
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6..., javap): the
 * FIRE_DAMAGE branch looks up {@code level.getBlockEntity(drbe.getMasterPos())}
 * and, when it is a {@link DistilleryBlockEntity}, calls setHeat and
 * returns true; otherwise it falls to the end of the component loop
 * and returns false, so the FIRE_DAMAGE component's default effect
 * runs on the router. The SPLASH branch passes {@code drbe.getMaster()}
 * into {@code CommonEventHelper.generateWasteFromCleanedApparatus}
 * (null master NPEs on {@code bewe.clean()}) and returns true.
 *
 * <p>Guard: at HEAD, return true (handled, spell stops here) when
 * the spell would otherwise reach a branch that cannot succeed:
 * <ul>
 *   <li>SPLASH (or FIRE_DAMAGE + SPLASH) and no master at all, where
 *   hasMaster = cached master non-null (via
 *   {@link DistilleryRouterMasterAccessor}) OR the block entity at
 *   masterPos is a {@link DistilleryBlockEntity}. The decision never
 *   calls {@code getMaster()}, which turns an orphan router to air
 *   before returning null; the instanceof check also covers a stale
 *   masterPos, where {@code getMaster()} would self-delete or throw
 *   ClassCastException on its checkcast.</li>
 *   <li>FIRE_DAMAGE without SPLASH and the block entity at masterPos
 *   is not a {@link DistilleryBlockEntity} (masterPos null, stale,
 *   or wrong type). The original FIRE branch never consults the
 *   cached master, so a cached-only router cannot succeed there
 *   either; blocking it keeps the unconnected router inert without
 *   stopping any path that would have set heat. A FIRE_DAMAGE +
 *   SPLASH spell on a cached-only router still falls through, so
 *   the SPLASH branch succeeds via the cached master exactly as in
 *   the original, and its true return keeps the FIRE default from
 *   running.</li>
 * </ul>
 * When the guard does not fire, the original body runs unchanged:
 * rediscovery (masterPos lookup + cache) is not blocked, and the
 * cached-master-stale case keeps the original result. Other spells
 * fall through unchanged.
 *
 * <p>Method name is the deobfuscated name present in the 0.5.2 class
 * file ({@code onHitBySpell}), remap = false. Register in the common
 * {@code mixins} list of {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(value = DistilleryRouterBlock.class, remap = false)
public abstract class DistilleryRouterBlockGetMasterGuardMixin {

    @Inject(method = "onHitBySpell(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lcom/mna/api/spells/base/ISpellDefinition;)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardOrphanSpell(Level level, BlockPos blockPos, ISpellDefinition def, CallbackInfoReturnable<Boolean> cir) {
        BlockEntity be = level.getBlockEntity(blockPos);
        if (!(be instanceof DistilleryRouterBlockEntity drbe)) {
            return;
        }
        boolean hasFire = false;
        boolean hasSplash = false;
        for (IModifiedSpellPart isp : def.getComponents()) {
            if (isp.getPart().equals(Components.FIRE_DAMAGE)) {
                hasFire = true;
            } else if (isp.getPart().equals(Components.SPLASH)) {
                hasSplash = true;
            }
        }
        if (!hasFire && !hasSplash) {
            return;
        }
        boolean masterAtPos = drbe.getMasterPos() != null
                && level.getBlockEntity(drbe.getMasterPos()) instanceof DistilleryBlockEntity;
        boolean hasMaster = masterAtPos
                || ((DistilleryRouterMasterAccessor) drbe).mnafix$getCachedMaster() != null;
        if (GetMasterGuard.shouldBlockSplashSpell(hasSplash, !hasMaster)
                || GetMasterGuard.shouldBlockFireSpell(hasFire && !hasSplash, !masterAtPos)) {
            cir.setReturnValue(true);
            cir.cancel();
        }
    }
}

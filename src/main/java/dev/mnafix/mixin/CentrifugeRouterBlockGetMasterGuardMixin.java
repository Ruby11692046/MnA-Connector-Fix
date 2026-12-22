package dev.mnafix.mixin;

import com.aranaira.magichem.block.CentrifugeRouterBlock;
import com.aranaira.magichem.block.entity.CentrifugeBlockEntity;
import com.aranaira.magichem.block.entity.routers.CentrifugeRouterBlockEntity;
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
 * getMaster guard for CentrifugeRouterBlock.onHitBySpell
 * (guest1, card 0mxolf63a2y0n4q1j3w2f2m325a1j; hasMaster rework
 * guest3, card 0mxp85kry4369282r3l280w1x6b3x, design B approved
 * by eldest 2026-12-16).
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6...): the SPLASH
 * branch passes {@code crbe.getMaster()} into
 * {@code CommonEventHelper.generateWasteFromCleanedApparatus} (null
 * master NPEs on {@code bewe.clean()}), and the ANIMUS /
 * GREATER_ANIMUS branch calls {@code crbe.getMaster().applyAnimusDust()}
 * with no null check.
 *
 * <p>Guard: at HEAD, when the spell carries SPLASH, ANIMUS or
 * GREATER_ANIMUS and the router has no master, return true (handled:
 * the spell stops here, no cleaning / animus, and the component's
 * default application does not run on the unconnected router).
 * "Has master" is decided without calling {@code getMaster()} --
 * that method turns an orphan router to air before returning null,
 * which is exactly the self-delete this guard must not trigger:
 * hasMaster = cached master non-null (via
 * {@link CentrifugeRouterMasterAccessor}) OR masterPos non-null and
 * the block entity there is a {@link CentrifugeBlockEntity}. The
 * instanceof check also covers a stale masterPos (master gone or
 * replaced by another block entity type), where the original
 * {@code getMaster()} would self-delete or throw ClassCastException
 * on its checkcast. When hasMaster holds, the original body runs
 * unchanged: {@code getMaster()} returns the cached master or
 * re-discovers and caches the master at masterPos, so rediscovery
 * is not blocked. The cached-master-stale case (configure() rewrites
 * masterPos but never clears the cache) keeps the original result,
 * because the original body would return that same cached master.
 * Other spells fall through unchanged.
 *
 * <p>Method name is the deobfuscated name present in the 0.5.2 class
 * file ({@code onHitBySpell}), remap = false. Register in the common
 * {@code mixins} list of {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(value = CentrifugeRouterBlock.class, remap = false)
public abstract class CentrifugeRouterBlockGetMasterGuardMixin {

    @Inject(method = "onHitBySpell(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lcom/mna/api/spells/base/ISpellDefinition;)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardOrphanSpell(Level level, BlockPos blockPos, ISpellDefinition def, CallbackInfoReturnable<Boolean> cir) {
        BlockEntity be = level.getBlockEntity(blockPos);
        if (!(be instanceof CentrifugeRouterBlockEntity crbe)) {
            return;
        }
        boolean hasSplash = false;
        boolean hasAnimus = false;
        for (IModifiedSpellPart isp : def.getComponents()) {
            if (isp.getPart().equals(Components.SPLASH)) {
                hasSplash = true;
            } else if (isp.getPart().equals(Components.ANIMUS) || isp.getPart().equals(Components.GREATER_ANIMUS)) {
                hasAnimus = true;
            }
        }
        if (hasSplash || hasAnimus) {
            boolean hasMaster = ((CentrifugeRouterMasterAccessor) crbe).mnafix$getCachedMaster() != null
                    || (crbe.getMasterPos() != null
                            && level.getBlockEntity(crbe.getMasterPos()) instanceof CentrifugeBlockEntity);
            if (GetMasterGuard.shouldBlockSplashSpell(hasSplash, !hasMaster)
                    || GetMasterGuard.shouldBlockAnimusSpell(hasAnimus, !hasMaster)) {
                cir.setReturnValue(true);
                cir.cancel();
            }
        }
    }
}

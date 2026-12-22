package dev.mnafix.mixin;

import com.aranaira.magichem.block.ActuatorFireRouterBlock;
import com.aranaira.magichem.block.entity.routers.ActuatorFireRouterBlockEntity;
import com.aranaira.magichem.block.entity.ActuatorFireBlockEntity;
import com.mna.api.spells.base.IModifiedSpellPart;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.api.spells.collections.Components;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * getMaster guard for ActuatorFireRouterBlock.spawnDestroyParticles
 * (guest1; accessor rework guest4, card 0mxpf3cs92b5b6n1y070v51725m4y).
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6...):
 * spawnDestroyParticles calls router.getMaster().getBlockState() with
 * no null check, so breaking an orphan router (master gone, router
 * remains) throws NPE. The six actuator router blocks share this
 * identical pattern.
 *
 * <p>Guard: at HEAD, when the block entity is this router and it is
 * orphaned, play the destroy particles for the router's own state
 * (pState) instead and cancel. That is vanilla's default
 * Block.spawnDestroyParticles behaviour, so nothing silently
 * disappears. When a master exists the handler does nothing and the
 * original master-state particles run unchanged.
 *
 * <p>Guard condition (changed 2026-12-16, card 0mxpf3cs92b5b6n1y070v51725m4y): do NOT
 * call {@code getMaster()} here. Magichem's {@code getMaster()}
 * turns the router itself to AIR (no drop) when the master cannot
 * be resolved, so the previous {@code router.getMaster() == null}
 * check fired that self-deletion as a side effect. Instead this
 * guard reads the cached {@code master} field through
 * {@code BaseActuatorRouterMasterAccessor} (the field lives on
 * {@code BaseActuatorRouterBlockEntity}, the common superclass of
 * the six actuator routers) and, when that is null, checks whether
 * {@code masterPos} still points at a block entity (the
 * re-discovery case {@code getMaster()} would have resolved; the
 * BaseActuator master type is BlockEntity, so any BE counts). Only
 * when neither holds is the router treated as orphaned. Same
 * pattern as the Centrifuge/Distillery/Fusery spell guards and the
 * use/analog accessor patch (card 0mxpew1gx1o5e296u0z2e5w3g0o6c).
 *
 * <p>Method name is the deobfuscated name present in snapshot
 * 0.14.29 ({@code spawnDestroyParticles}), remap = false. Register
 * in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json} (already registered in
 * 0.14.29; the accessor must be added, see README).
 */
@Mixin(value = ActuatorFireRouterBlock.class, remap = false)
public abstract class ActuatorFireRouterBlockGetMasterGuardMixin {

    @Inject(method = "spawnDestroyParticles(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardOrphanDestroyParticles(Level level, Player player, BlockPos pos, BlockState state, CallbackInfo ci) {
        if (level.getBlockEntity(pos) instanceof ActuatorFireRouterBlockEntity router
                && ((BaseActuatorRouterMasterAccessor) router).mnafix$getCachedMaster() == null
                && !(router.getMasterPos() != null
                        && level.getBlockEntity(router.getMasterPos()) instanceof BlockEntity)) {
            level.levelEvent(player, 2001, pos, Block.getId(state));
            ci.cancel();
        }
    }

    /**
     * getMaster guard for onHitBySpell (FIRE_DAMAGE branch).
     * Unchanged from snapshot 0.14.29: it never called
     * {@code getMaster()}; it checks whether {@code masterPos}
     * points at an {@code ActuatorFireBlockEntity} and, when it
     * does not, returns true (spell handled, no fuel set: there is
     * no master to fuel). Spells without FIRE_DAMAGE, and routers
     * whose masterPos resolves, fall through to the original body.
     */
    @Inject(method = "onHitBySpell(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lcom/mna/api/spells/base/ISpellDefinition;)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardOrphanSpellFire(Level level, BlockPos blockPos, ISpellDefinition def, CallbackInfoReturnable<Boolean> cir) {
        BlockEntity be = level.getBlockEntity(blockPos);
        if (!(be instanceof ActuatorFireRouterBlockEntity afrbe)) {
            return;
        }
        for (IModifiedSpellPart isp : def.getComponents()) {
            if (isp.getPart().equals(Components.FIRE_DAMAGE)) {
                boolean masterResolves = afrbe.getMasterPos() != null
                        && level.getBlockEntity(afrbe.getMasterPos()) instanceof ActuatorFireBlockEntity;
                if (!masterResolves) {
                    cir.setReturnValue(true);
                    cir.cancel();
                }
                return;
            }
        }
    }
}

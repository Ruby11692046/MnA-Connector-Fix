package dev.mnafix.mixin;

import com.aranaira.magichem.block.AlchemicalNexusRouterBlock;
import com.aranaira.magichem.block.BaseActuatorRouterBlock;
import com.aranaira.magichem.block.CentrifugeRouterBlock;
import com.aranaira.magichem.block.CircleFabricationRouterBlock;
import com.aranaira.magichem.block.CirclePowerRouterBlock;
import com.aranaira.magichem.block.ConjurerRouterBlock;
import com.aranaira.magichem.block.DistilleryRouterBlock;
import com.aranaira.magichem.block.EldrinOrreryRouterBlock;
import com.aranaira.magichem.block.FuseryRouterBlock;
import com.aranaira.magichem.block.GrandCentrifugeRouterBlock;
import com.aranaira.magichem.block.GrandCircleFabricationRouterBlock;
import com.aranaira.magichem.block.GrandDistilleryRouterBlock;
import com.aranaira.magichem.block.GrandFuseryRouterBlock;
import com.aranaira.magichem.block.MateriaManifestRouterBlock;
import com.aranaira.magichem.block.PrimeAggregatorRouterBlock;
import com.aranaira.magichem.block.VariegatorRouterBlock;
import com.aranaira.magichem.block.entity.routers.IRouterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * B6 use() null guard for the 16 router blocks (guest1, card
 * 0my5drq6i1g040a060q65445i1b3o). One mixin, 16 targets: every target
 * {@code use()} has the identical Mojang descriptor, and the handler
 * only uses the shared {@code IRouterBlockEntity} interface, so no
 * per-class handler is needed.
 *
 * <p>Targets (16 design entries): AlchemicalNexus, BaseActuator
 * (the 6 actuator kinds share {@code BaseActuatorRouterBlock.use()},
 * so one target covers all 6), Centrifuge, CircleFabrication,
 * CirclePower, Conjurer, Distillery, EldrinOrrery, Fusery,
 * GrandCentrifuge, GrandCircleFabrication, GrandDistillery,
 * GrandFusery, MateriaManifest, PrimeAggregator, Variegator.
 * AcidBasinRouterBlock is NOT a target: its {@code use()} does not
 * delegate via {@code getMaster()} but via
 * {@code router.getCapability(...)} (see
 * {@code AcidBasinRouterMasterCacheMixin} and B6-SUBMISSION-NOTES.md).
 * MirrorLabyrinthRouterBlock is NOT a target: its {@code use()}
 * already checks {@code master != null}.
 *
 * <p>Original (magichem 0.5.2 source, all 16): {@code use()} calls
 * {@code getMaster()} and immediately dereferences the result
 * ({@code master.getBlockState().getBlock().use(...)}), so a null
 * master (orphan router after the master was destroyed and
 * re-resolution failed) throws NPE. The getMaster-side cache
 * validation (the {@code *RouterMasterCacheMixin} family) is the
 * primary fix; this guard is the second layer, so a right-click on
 * an orphan router can never throw even when re-resolution fails.
 *
 * <p>Guard: at HEAD, when the block entity is a router and its
 * (already validated) {@code getMaster()} is null, return
 * {@code InteractionResult.PASS}. This also covers the COG branch
 * of CentrifugeRouterBlock / FuseryRouterBlock, whose
 * {@code getMaster().activateCog(...)} calls are otherwise
 * unchecked: a null master there now returns PASS instead of
 * throwing NPE, exactly as the design requires. When the master
 * exists the handler does nothing and the original body runs
 * unchanged (it re-calls {@code getMaster()} and gets the same
 * cached non-null master). {@code getMaster()} is called once by
 * the guard; its self-delete side effect for orphans (9 types turn
 * to AIR) is the mod's own cleanup and already happens on the
 * original path.
 *
 * <p>Method name is the Mojang name ({@code use}), remap = false,
 * following the 45rrm2 / Tier precedents. SRG names are NOT used
 * (the raw 0.5.2 jar shows {@code m_6227_} for this method, but
 * the LegacyConnector runtime presents the Mojang name, as the
 * B1-B5 mixins already rely on). Register in the common
 * {@code mixins} list of {@code legacyconnector.mnafix.mixins.json}.
 */
@Pseudo
@Mixin(value = {
        AlchemicalNexusRouterBlock.class,
        BaseActuatorRouterBlock.class,
        CentrifugeRouterBlock.class,
        CircleFabricationRouterBlock.class,
        CirclePowerRouterBlock.class,
        ConjurerRouterBlock.class,
        DistilleryRouterBlock.class,
        EldrinOrreryRouterBlock.class,
        FuseryRouterBlock.class,
        GrandCentrifugeRouterBlock.class,
        GrandCircleFabricationRouterBlock.class,
        GrandDistilleryRouterBlock.class,
        GrandFuseryRouterBlock.class,
        MateriaManifestRouterBlock.class,
        PrimeAggregatorRouterBlock.class,
        VariegatorRouterBlock.class
}, remap = false)
public abstract class RouterBlockUseMasterGuardMixin {

    private static final String USE =
            "use(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;";

    @Inject(method = USE, at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardOrphanUse(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer,
            InteractionHand pHand, BlockHitResult pHit, CallbackInfoReturnable<InteractionResult> cir) {
        BlockEntity be = pLevel.getBlockEntity(pPos);
        if (be instanceof IRouterBlockEntity router && router.getMaster() == null) {
            cir.setReturnValue(InteractionResult.PASS);
            cir.cancel();
        }
    }
}

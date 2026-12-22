package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.CentrifugeBlockEntity;
import com.aranaira.magichem.block.entity.FuseryBlockEntity;
import com.aranaira.magichem.block.entity.GrandCentrifugeBlockEntity;
import com.aranaira.magichem.block.entity.GrandDistilleryBlockEntity;
import com.aranaira.magichem.block.entity.GrandFuseryBlockEntity;
import com.aranaira.magichem.block.entity.MateriaManifestBlockEntity;
import com.aranaira.magichem.block.entity.routers.CentrifugeRouterBlockEntity;
import com.aranaira.magichem.block.entity.routers.FuseryRouterBlockEntity;
import com.aranaira.magichem.block.entity.routers.GrandCentrifugeRouterBlockEntity;
import com.aranaira.magichem.block.entity.routers.GrandDistilleryRouterBlockEntity;
import com.aranaira.magichem.block.entity.routers.GrandFuseryRouterBlockEntity;
import com.aranaira.magichem.block.entity.routers.MateriaManifestRouterBlockEntity;
import com.aranaira.magichem.events.CommonEventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Guards Magichem CommonEventHandler.onBlockActivated branches that call a
 * router's getMaster(). Calling getMaster() on an unconnected router
 * (cached master == null and masterPos == null) makes Magichem delete the
 * router block itself, so the guard must decide without calling it.
 *
 * Decision (same as the existing use/analog accessor guards):
 * cached master != null -> allow; cached == null and masterPos == null ->
 * cancel; cached == null and the block entity at masterPos is the expected
 * master type -> allow (the original getMaster() then resolves it);
 * otherwise cancel.
 *
 * Reconstructed from the 0.14.41 class via javap; injection points are
 * unchanged for handlers 1-6, handler 7 (fluid container branch, Magichem
 * 0.5.2 bytecode 936) is new.
 */
@Mixin(value = CommonEventHandler.class, remap = false)
public abstract class MagichemCommonEventHandlerGetMasterGuardMixin {
    private static final String ON_BLOCK_ACTIVATED =
            "onBlockActivated(Lnet/neoforged/neoforge/event/entity/player/PlayerInteractEvent$RightClickBlock;)V";
    private static final String SWING =
            "Lnet/minecraft/world/entity/player/Player;swing(Lnet/minecraft/world/InteractionHand;)V";

    private static boolean mnafix$connected(Level level, Object cachedMaster,
                                           BlockPos masterPos, Class<?> masterType) {
        if (cachedMaster != null) {
            return true;
        }
        if (masterPos == null) {
            return false;
        }
        return masterType.isInstance(level.getBlockEntity(masterPos));
    }

    // 1. Centrifuge router, animus dust branch (swing ordinal=1, before shrink).
    @Inject(method = ON_BLOCK_ACTIVATED,
            at = @At(value = "INVOKE", target = SWING, ordinal = 1),
            cancellable = true, remap = false)
    private static void mnafix$guardCentrifugeRouterDustCog(
            PlayerInteractEvent.RightClickBlock event, CallbackInfo ci) {
        Level level = event.getLevel();
        BlockEntity be = level.getBlockEntity(event.getPos());
        if (be instanceof CentrifugeRouterBlockEntity router
                && !mnafix$connected(level,
                        ((CentrifugeRouterMasterAccessor) router).mnafix$getCachedMaster(),
                        router.getMasterPos(), CentrifugeBlockEntity.class)) {
            ci.cancel();
        }
    }

    // 2. Fusery router, animus dust branch (swing ordinal=3, before shrink).
    @Inject(method = ON_BLOCK_ACTIVATED,
            at = @At(value = "INVOKE", target = SWING, ordinal = 3),
            cancellable = true, remap = false)
    private static void mnafix$guardFuseryRouterDustCog(
            PlayerInteractEvent.RightClickBlock event, CallbackInfo ci) {
        Level level = event.getLevel();
        BlockEntity be = level.getBlockEntity(event.getPos());
        if (be instanceof FuseryRouterBlockEntity router
                && !mnafix$connected(level,
                        ((FuseryRouterMasterAccessor) router).mnafix$getCachedMaster(),
                        router.getMasterPos(), FuseryBlockEntity.class)) {
            ci.cancel();
        }
    }

    // 3. Grand distillery router, laboratory charm branch (before getMaster()).
    @Inject(method = ON_BLOCK_ACTIVATED,
            at = @At(value = "INVOKE",
                    target = "Lcom/aranaira/magichem/block/entity/routers/GrandDistilleryRouterBlockEntity;"
                            + "getMaster()Lcom/aranaira/magichem/block/entity/GrandDistilleryBlockEntity;"),
            cancellable = true, remap = false)
    private static void mnafix$guardGrandDistilleryRouterCharm(
            PlayerInteractEvent.RightClickBlock event, CallbackInfo ci) {
        Level level = event.getLevel();
        BlockEntity be = level.getBlockEntity(event.getPos());
        if (be instanceof GrandDistilleryRouterBlockEntity router
                && !mnafix$connected(level,
                        ((GrandDistilleryRouterMasterAccessor) router).mnafix$getCachedMaster(),
                        router.getMasterPos(), GrandDistilleryBlockEntity.class)) {
            ci.cancel();
        }
    }

    // 4. Grand centrifuge router, laboratory charm branch (before getMaster()).
    @Inject(method = ON_BLOCK_ACTIVATED,
            at = @At(value = "INVOKE",
                    target = "Lcom/aranaira/magichem/block/entity/routers/GrandCentrifugeRouterBlockEntity;"
                            + "getMaster()Lcom/aranaira/magichem/block/entity/GrandCentrifugeBlockEntity;"),
            cancellable = true, remap = false)
    private static void mnafix$guardGrandCentrifugeRouterCharm(
            PlayerInteractEvent.RightClickBlock event, CallbackInfo ci) {
        Level level = event.getLevel();
        BlockEntity be = level.getBlockEntity(event.getPos());
        if (be instanceof GrandCentrifugeRouterBlockEntity router
                && !mnafix$connected(level,
                        ((GrandCentrifugeRouterMasterAccessor) router).mnafix$getCachedMaster(),
                        router.getMasterPos(), GrandCentrifugeBlockEntity.class)) {
            ci.cancel();
        }
    }

    // 5. Grand fusery router, laboratory charm branch (before getMaster()).
    @Inject(method = ON_BLOCK_ACTIVATED,
            at = @At(value = "INVOKE",
                    target = "Lcom/aranaira/magichem/block/entity/routers/GrandFuseryRouterBlockEntity;"
                            + "getMaster()Lcom/aranaira/magichem/block/entity/GrandFuseryBlockEntity;"),
            cancellable = true, remap = false)
    private static void mnafix$guardGrandFuseryRouterCharm(
            PlayerInteractEvent.RightClickBlock event, CallbackInfo ci) {
        Level level = event.getLevel();
        BlockEntity be = level.getBlockEntity(event.getPos());
        if (be instanceof GrandFuseryRouterBlockEntity router
                && !mnafix$connected(level,
                        ((GrandFuseryRouterMasterAccessor) router).mnafix$getCachedMaster(),
                        router.getMasterPos(), GrandFuseryBlockEntity.class)) {
            ci.cancel();
        }
    }

    // 6. Materia manifest router, marking pair branch (before getMaster()).
    @Inject(method = ON_BLOCK_ACTIVATED,
            at = @At(value = "INVOKE",
                    target = "Lcom/aranaira/magichem/block/entity/routers/MateriaManifestRouterBlockEntity;"
                            + "getMaster()Lcom/aranaira/magichem/block/entity/MateriaManifestBlockEntity;"),
            cancellable = true, remap = false)
    private static void mnafix$guardMateriaManifestRouterMarkingPair(
            PlayerInteractEvent.RightClickBlock event, CallbackInfo ci) {
        Level level = event.getLevel();
        BlockEntity be = level.getBlockEntity(event.getPos());
        if (be instanceof MateriaManifestRouterBlockEntity router
                && !mnafix$connected(level,
                        ((MateriaManifestRouterMasterAccessor) router).mnafix$getCachedMaster(),
                        router.getMasterPos(), MateriaManifestBlockEntity.class)) {
            ci.cancel();
        }
    }

    // 7. Fusery router, fluid container branch (Magichem 0.5.2 bytecode 936).
    // This is the second FuseryRouterBlockEntity.getMaster() call in
    // onBlockActivated (the first is the animus dust branch, bytecode 489),
    // hence ordinal=1. Unlike handlers 1-6 this also cancels the event
    // itself: otherwise the vanilla bucket useOn runs after the handler
    // returns and places the fluid, emptying the container (measured in
    // E2 run1: academic_slurry_bucket -> minecraft:bucket, router intact).
    @Inject(method = ON_BLOCK_ACTIVATED,
            at = @At(value = "INVOKE",
                    target = "Lcom/aranaira/magichem/block/entity/routers/FuseryRouterBlockEntity;"
                            + "getMaster()Lcom/aranaira/magichem/block/entity/FuseryBlockEntity;",
                    ordinal = 1),
            cancellable = true, remap = false)
    private static void mnafix$guardFuseryRouterFluidContainer(
            PlayerInteractEvent.RightClickBlock event, CallbackInfo ci) {
        Level level = event.getLevel();
        BlockEntity be = level.getBlockEntity(event.getPos());
        if (be instanceof FuseryRouterBlockEntity router
                && !mnafix$connected(level,
                        ((FuseryRouterMasterAccessor) router).mnafix$getCachedMaster(),
                        router.getMasterPos(), FuseryBlockEntity.class)) {
            event.setCancellationResult(InteractionResult.CONSUME);
            event.setCanceled(true);
            ci.cancel();
        }
    }
}

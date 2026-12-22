package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.CentrifugeBlockEntity;
import com.aranaira.magichem.block.entity.routers.CentrifugeRouterBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Read access to the private cached {@code master} field of
 * CentrifugeRouterBlockEntity (guest3, card 0mxp85kry4369282r3l280w1x6b3x,
 * design B approved by eldest 2026-12-16).
 *
 * <p>The spell guards must decide "does this router have a master"
 * without calling {@code getMaster()}: that method turns an orphan
 * router to air before returning null (magichem-0.5.2 javap), so a
 * guard built on it cannot keep an unconnected router in place.
 * Reading the cached field directly has no side effect. Field name
 * is the deobfuscated name present in the 0.5.2 class file
 * ({@code master}), remap = false. Register in the common
 * {@code mixins} list of {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(value = CentrifugeRouterBlockEntity.class, remap = false)
public interface CentrifugeRouterMasterAccessor {

    @Accessor(value = "master", remap = false)
    CentrifugeBlockEntity mnafix$getCachedMaster();
}

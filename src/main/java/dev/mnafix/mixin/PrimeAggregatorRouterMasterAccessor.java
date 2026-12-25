package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.PrimeAggregatorBlockEntity;
import com.aranaira.magichem.block.entity.routers.PrimeAggregatorRouterBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Cached-master accessor for {@code PrimeAggregatorRouterBlockEntity}
 * (guest4, card 0mxpew1gx1o5e296u0z2e5w3g0o6c).
 *
 * <p>Reads the private {@code master} field without calling
 * {@code getMaster()}, whose unresolved-master path deletes the
 * router block itself (setBlock AIR, no drop). Used by
 * {@code PrimeAggregatorRouterUseNullGuardMixin} so that
 * right-clicking an unconnected router no longer removes it.
 * Same pattern as the existing Centrifuge/Distillery/Fusery
 * accessors in snapshot 0.14.29. Register in the common
 * {@code mixins} list of {@code legacyconnector.mnafix.mixins.json}.
 */
@Pseudo
@Mixin(value = PrimeAggregatorRouterBlockEntity.class, remap = false)
public interface PrimeAggregatorRouterMasterAccessor {

    @Accessor(value = "master", remap = false)
    PrimeAggregatorBlockEntity mnafix$getCachedMaster();
}

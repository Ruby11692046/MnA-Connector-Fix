package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.AcidBasinBlockEntity;
import com.aranaira.magichem.block.entity.routers.AcidBasinRouterBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Cached-master accessor for AcidBasinRouterBlockEntity
 * (guest4, card 0mxq2d1x11o3n4e4z3z5n1x036z3g). New file: snapshot
 * 0.14.41 has accessors for the other self-deleting routers but not
 * this one. Register in the common "mixins" list of
 * legacyconnector.mnafix.mixins.json.
 * Mojmap names, remap = false (LegacyConnector).
 */
@Mixin(value = AcidBasinRouterBlockEntity.class, remap = false)
public interface AcidBasinRouterMasterAccessor {

    @Accessor(value = "master", remap = false)
    AcidBasinBlockEntity mnafix$getCachedMaster();
}

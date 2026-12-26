package dev.mnafix.mixin;

import com.aranaira.magichem.block.entity.PrimeAggregatorBlockEntity;
import com.mna.api.affinity.Affinity;
import dev.mnafix.PartialDeliveriesTag;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;

/**
 * PrimeAggregator partial-deliveries persistence fix
 * (guest1, card 0my3zgcro442i33313j2m2o5d3l2v).
 *
 * <p>Original (magichem-0.5.2.jar, SHA-256 391ff5d6..., source
 * PrimeAggregatorBlockEntity.java, re-verified by guest1 2026-12-26):
 * {@code saveAdditional} (~405-412) creates an empty
 * {@code partialDeliveryTag} but puts the six partial floats into
 * {@code deliveryTag} instead, then stores the empty tag under
 * {@code "partialDeliveries"}. {@code load} (~462-470) reads the
 * partial values from {@code "partialDeliveries"}, so after any
 * save / reload every partial value is 0 (the floats sitting inside
 * {@code "deliveries"} are never read back). {@code getUpdateTag}
 * (~490-515) writes {@code "deliveries"} but no
 * {@code "partialDeliveries"}, so the client side is 0 as well.
 * Only PrimeAggregator is affected: the E1 symmetry check of the
 * other 50 block-entity classes found no such mismatch.
 *
 * <p>Fix (no method is cancelled; the original bodies run in full):
 * at TAIL of {@code m_183515_} (saveAdditional) the correct
 * {@code "partialDeliveries"} compound is written from the live map
 * and the stray partial floats are removed from {@code "deliveries"};
 * at RETURN of {@code m_5995_} (getUpdateTag) the same correct
 * compound is added to the returned tag, so {@code load} on the
 * client (via ClientboundBlockEntityDataPacket) restores the values.
 * The saved form is then identical to what a corrected source build
 * would write, and old saves (empty {@code "partialDeliveries"}) load
 * exactly as before (all 0), so there is no migration hazard.
 *
 * <p>Injection targets use the Mojang-mapped names
 * ({@code saveAdditional} / {@code getUpdateTag}) that Legacy Connector
 * presents at runtime, remap = false, following the existing
 * MasterPosNullGuard mixins. The SRG names from the 0.5.2 class file
 * ({@code m_183515_} / {@code m_5995_}) do not match under LC and caused
 * an InvalidInjectionException in E2. Register in the common
 * {@code mixins} list of {@code legacyconnector.mnafix.mixins.json}.
 */
@Pseudo
@Mixin(value = PrimeAggregatorBlockEntity.class, remap = false)
public abstract class PrimeAggregatorPartialDeliveriesMixin {

    @Shadow
    @Final
    private HashMap<Affinity, Float> partialEldrinDelivered;

    @Inject(method = "saveAdditional(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"), remap = false)
    private void mnafix$fixPartialDeliveriesSave(CompoundTag nbt, CallbackInfo ci) {
        nbt.put("partialDeliveries", PartialDeliveriesTag.build(this.partialEldrinDelivered));
        CompoundTag deliveries = nbt.getCompound("deliveries");
        PartialDeliveriesTag.stripStrays(deliveries);
    }

    @Inject(method = "getUpdateTag()Lnet/minecraft/nbt/CompoundTag;", at = @At("RETURN"), remap = false)
    private void mnafix$fixPartialDeliveriesTag(CallbackInfoReturnable<CompoundTag> cir) {
        cir.getReturnValue().put("partialDeliveries", PartialDeliveriesTag.build(this.partialEldrinDelivered));
    }
}

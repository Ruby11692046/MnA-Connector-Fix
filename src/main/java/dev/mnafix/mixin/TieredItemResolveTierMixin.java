package dev.mnafix.mixin;

import com.mna.api.items.ITieredItem;
import dev.mnafix.TierResolver;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replaces {@code ITieredItem.resolveTier} with {@link TierResolver}.
 *
 * <p>The original sorts every recipe producing the item with a comparator
 * that returns 0 whenever either side is not an {@code IMARecipe}, which is
 * not transitive: with MagiChem's thousands of extra recipes (including
 * distillation formulations for MnA items that report a wisdom-derived
 * tier) the "lowest tier" it picks is arbitrary and TimSort can throw.
 * See {@code TierSelection} for the replacement rule.
 *
 * <p>Interface mixin, so this type is an interface and the handler is a
 * default method. Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json} (not {@code client}): the
 * target interface is common code and no client classes are touched.
 */
@Mixin(value = ITieredItem.class, remap = false)
public interface TieredItemResolveTierMixin {

    @Inject(method = "resolveTier(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;)I",
            at = @At("HEAD"), cancellable = true, remap = false)
    default void mnafix$resolveTier(Level level, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(TierResolver.resolveTier((ITieredItem<?>) this, level, stack));
    }
}

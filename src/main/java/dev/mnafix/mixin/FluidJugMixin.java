package dev.mnafix.mixin;

import com.mna.items.artifice.FluidJug;
import dev.mnafix.RawHandlerCapabilityProvider;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iteration 9 (0.8.0): wrap the raw {@code FluidHandlerItemStack} that
 * {@code FluidJug.initCapabilities} returns in an
 * {@link ICapabilityProvider} ({@link RawHandlerCapabilityProvider}),
 * restoring the 1.20.1 contract (there, {@code FluidHandlerItemStack}
 * itself implemented {@code ICapabilityProvider}).
 *
 * <p>Without this, on Legacy Connector 0.5.6 (release) rendering or
 * tooltip-ing {@code mna:fluid_jug} crashes the client:
 * {@code ClassCastException: FluidHandlerItemStack cannot be cast to
 * ICapabilityProvider} at {@code Caps1201$1.getCapability}, reached
 * via {@code FluidJugItemRenderer.renderByItem} ->
 * {@code FluidJug.getFluidTagData} -> {@code FluidUtil.getFluidContained}
 * -> NeoForge {@code ItemCapability.getCapability} -> LC's item bridge.
 * LC nightly.328 wraps raw {@code initCapabilities} results itself
 * ({@code Caps1201.asProvider}), so the crash does not reproduce there;
 * this mixin is a no-op change of behaviour on nightly (the wrapper
 * already is an {@code ICapabilityProvider} and answers the same caps
 * with the same handler) and the fix on 0.5.6.
 *
 * <p>The callback is deliberately raw-typed: a
 * {@code CallbackInfoReturnable<ICapabilityProvider>} would checkcast
 * the raw handler on {@code getReturnValue()} and throw the very
 * ClassCastException being fixed.
 *
 * <p>{@code InfiniteFluidJug} overrides {@code initCapabilities} with
 * a handler that already implements {@code ICapabilityProvider}, and
 * the other M&amp;A {@code initCapabilities} overrides return null or
 * a proper provider (verified in the translated jar), so FluidJug is
 * the only raw return.
 */
@Mixin(value = FluidJug.class, remap = false)
public abstract class FluidJugMixin {

    @Inject(method = "initCapabilities", at = @At("RETURN"), cancellable = true, remap = false)
    @SuppressWarnings({"rawtypes", "unchecked"})
    private void mnafix$wrapFluidHandler(ItemStack stack, CompoundTag nbt,
                                         CallbackInfoReturnable cir) {
        Object made = cir.getReturnValue();
        if (made != null && !(made instanceof ICapabilityProvider)) {
            cir.setReturnValue(new RawHandlerCapabilityProvider(made));
        }
    }
}

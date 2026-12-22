package dev.mnafix;

import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.Capability;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.ForgeCapabilities;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.ICapabilityProvider;
import legacyconnector.v1_20_1.net.minecraftforge.common.util.LazyOptional;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Iteration 9 (0.8.0): an {@link ICapabilityProvider} around a raw
 * handler object, with the same answering rules Legacy Connector's own
 * {@code Caps1201$HandlerProvider} uses on nightly.328+ (verified in
 * that runtime jar's bytecode): the fluid caps answer when the handler
 * is an {@link IFluidHandler} / {@link IFluidHandlerItem}, the item cap
 * when it is an {@link IItemHandler}, the energy cap when it is an
 * {@link IEnergyStorage}, everything else is empty.
 *
 * <p>Why this exists: {@code FluidJug.initCapabilities} returns a raw
 * NeoForge {@code FluidHandlerItemStack}. In 1.20.1 that class
 * implemented Forge's {@code ICapabilityProvider}, so returning it was
 * correct; the 1.21.1 class does not implement LC's shim interface.
 * LC 0.5.6 (release) puts the {@code initCapabilities} result into its
 * provider list unwrapped and later checkcasts every element to
 * {@code ICapabilityProvider} ({@code Caps1201$1.getCapability}), so
 * any fluid-capability query on a jug stack -- item rendering
 * ({@code FluidJugItemRenderer} -> {@code getFluidTagData} ->
 * {@code FluidUtil.getFluidContained}), the tooltip, JEI -- dies with
 * {@code ClassCastException: FluidHandlerItemStack cannot be cast to
 * ICapabilityProvider}. LC nightly.328 fixed this on its side by
 * wrapping raw results ({@code Caps1201.asProvider}); wrapping at the
 * M&amp;A item (see {@code FluidJugMixin}) restores the 1.20.1
 * contract on both LC versions: on nightly the wrapper is already an
 * {@code ICapabilityProvider} and passes through {@code asProvider}
 * unchanged, on 0.5.6 the cast succeeds and the bridge returns the
 * handler to NeoForge exactly as in 1.20.1.
 */
public final class RawHandlerCapabilityProvider implements ICapabilityProvider {

    private final Object handler;

    public RawHandlerCapabilityProvider(Object handler) {
        this.handler = handler;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        boolean match =
                (cap == ForgeCapabilities.FLUID_HANDLER && handler instanceof IFluidHandler)
                || (cap == ForgeCapabilities.FLUID_HANDLER_ITEM && handler instanceof IFluidHandlerItem)
                || (cap == ForgeCapabilities.ITEM_HANDLER && handler instanceof IItemHandler)
                || (cap == ForgeCapabilities.ENERGY && handler instanceof IEnergyStorage);
        if (!match) {
            return LazyOptional.empty();
        }
        return LazyOptional.of(() -> (T) handler);
    }
}

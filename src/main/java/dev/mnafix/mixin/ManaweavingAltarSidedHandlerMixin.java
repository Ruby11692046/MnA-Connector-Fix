package dev.mnafix.mixin;

import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * ManaweavingAltar hopper-extraction guard (card 0my4jkafo0z1c2q4p37102h4w2v5c).
 *
 * <p>Original (MnA 3.1.11, javap-verified): {@code ManaweavingAltarTile}
 * is a {@link WorldlyContainer} whose {@code canTakeItemThroughFace}
 * requires non-crafting + a crafter present + a non-empty slot holding
 * exactly one item, and whose {@code canPlaceItemThroughFace} requires
 * a crafter + an empty slot + a single item. But {@code createHandler()}
 * returns a plain {@code InvWrapper}, which never consults either
 * face check, so a hopper below the altar extracts the contents even
 * with no crafter (E2-measured on bundle20261226: diamond x1 moved to
 * the hopper while {@code canTakeItemThroughFace} was false). Insertion
 * was already blocked because {@code InvWrapper.insertItem} honours
 * {@code canPlaceItem} (crafter required).
 *
 * <p>Fix: replace the handler with a {@link SidedInvWrapper}, which
 * routes {@code extractItem} through {@code canTakeItemThroughFace}
 * and {@code insertItem} through {@code canPlaceItemThroughFace} —
 * exactly the conditions the tile already declares. The altar's face
 * checks and {@code getSlotsForFace} ignore the direction (all nine
 * slots for every face), so the single cached handler can use
 * {@link Direction#DOWN} (the hopper-extraction face) without changing
 * behaviour for other faces. Hand {@code pushItem}/{@code popItem} do
 * not go through the handler and are untouched.
 *
 * <p>Target descriptor taken from the LC-translated MnA jar:
 * {@code createHandler()Lnet/neoforged/neoforge/items/IItemHandlerModifiable;}.
 * Register in the common {@code mixins} list (server-side block entity).
 */
@Mixin(targets = "com.mna.blocks.tileentities.ManaweavingAltarTile", remap = false)
public abstract class ManaweavingAltarSidedHandlerMixin {

    @Inject(method = "createHandler()Lnet/neoforged/neoforge/items/IItemHandlerModifiable;",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$sidedHandler(CallbackInfoReturnable<IItemHandlerModifiable> cir) {
        cir.setReturnValue(new SidedInvWrapper((WorldlyContainer) this, Direction.DOWN));
    }
}

package dev.mnafix.mixin;

import com.mna.api.entities.construct.IConstructConstruction;
import com.mna.blocks.tileentities.ConstructWorkbenchTile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Guards against a construct workbench stuck in crafting=true forever:
 * spawnConstruct does not reset crafting when the composition is
 * incomplete at the spawn point (tick 200), and part NBT resolution
 * failures are silently dropped, so place/pop/start/summon stay
 * blocked permanently. Reset the crafting state once the spawn
 * point has passed with an incomplete composition.
 *
 * After the reset, notify clients: without sendBlockUpdated the
 * client block entity keeps crafting=true (and its radiants /
 * assemble pose) indefinitely, because the reset only touched
 * server-side fields plus setChanged(). The tile's update tag
 * carries the crafting flag, so a block update syncs it.
 */
@Mixin(value = ConstructWorkbenchTile.class, remap = false)
public abstract class ConstructWorkbenchCraftingGuardMixin {

    @Shadow(remap = false)
    IConstructConstruction construct;

    @Shadow(remap = false)
    private boolean crafting;

    @Shadow(remap = false)
    private int craftTicks;

    @Shadow(remap = false)
    private UUID crafter;

    @Inject(
        method = "Tick(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lcom/mna/blocks/tileentities/ConstructWorkbenchTile;)V",
        at = @At("HEAD"),
        remap = false)
    private static void mnafix$unstickCrafting(Level level, BlockPos pos, BlockState state,
                                               ConstructWorkbenchTile tile, CallbackInfo ci) {
        if (level == null || level.isClientSide()) {
            return;
        }
        ConstructWorkbenchCraftingGuardMixin self = (ConstructWorkbenchCraftingGuardMixin) (Object) tile;
        if (!self.crafting || self.craftTicks < 200) {
            return;
        }
        if (self.construct != null && self.construct.isComplete()) {
            return;
        }
        self.crafting = false;
        self.craftTicks = 0;
        self.crafter = null;
        tile.setChanged();
        level.sendBlockUpdated(pos, state, state, 3);
        System.out.println("[mnafix] construct workbench crafting unstuck at " + pos
            + " (incomplete composition past spawn point)");
    }
}

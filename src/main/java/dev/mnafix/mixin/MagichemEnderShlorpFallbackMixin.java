package dev.mnafix.mixin;
import com.aranaira.magichem.block.entity.ActuatorEnderBlockEntity;
import com.aranaira.magichem.foundation.IShlorpReceiver;
import com.aranaira.magichem.item.MateriaItem;
import dev.mnafix.MagichemOverflowDrop;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/**
 * Q3: createShlorpFrom/ToTarget silently return when the mirror target
 * is not a receiver / level is null / stack is not materia, after the
 * caller already drained the materia. Drop the stack at the actuator
 * instead of losing it.
 */
@Pseudo
@Mixin(targets = "com.aranaira.magichem.block.entity.ActuatorEnderBlockEntity", remap = false)
public abstract class MagichemEnderShlorpFallbackMixin extends BlockEntity {
    @Shadow(remap = false) public abstract BlockEntity getMirrorTarget();
    protected MagichemEnderShlorpFallbackMixin() { super(null, null, null); }
    @Inject(method = {"createShlorpFromTarget", "createShlorpToTarget"},
        at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$dropOnShlorpFailure(ItemStack stack, boolean instant, CallbackInfo ci) {
        BlockEntity target = getMirrorTarget();
        if (!(target instanceof IShlorpReceiver) || getLevel() == null
                || !(stack.getItem() instanceof MateriaItem)) {
            MagichemOverflowDrop.drop(stack, this);
            ci.cancel();
        }
    }
}

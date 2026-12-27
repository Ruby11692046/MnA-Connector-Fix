package dev.mnafix.mixin;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Q13: LIT flip erased paid dye operations/colors. Preserve them. */
@Pseudo @Mixin(targets="com.aranaira.magichem.block.entity.ColoringCauldronBlockEntity",remap=false)
public abstract class MagichemColoringCauldronVoidMixin extends BlockEntity{
 protected MagichemColoringCauldronVoidMixin(){super(null,null,null);}
 @Inject(method="checkForColorVoid",at=@At("HEAD"),cancellable=true,remap=false) private void mnafix$keep(boolean lit,CallbackInfo ci){ci.cancel();}}

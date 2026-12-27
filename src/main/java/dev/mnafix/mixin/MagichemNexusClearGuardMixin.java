package dev.mnafix.mixin;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Q7: clearing recipe mid-stage discarded already-consumed input/XP with no return. Refuse clear while animating. */
@Pseudo @Mixin(targets="com.aranaira.magichem.block.entity.AlchemicalNexusBlockEntity",remap=false)
public abstract class MagichemNexusClearGuardMixin extends BlockEntity{
 @Shadow(remap=false) protected int animStage;@Shadow(remap=false) protected Object currentRecipe;
 protected MagichemNexusClearGuardMixin(){super(null,null,null);}
 @Inject(method="clearRecipe",at=@At("HEAD"),cancellable=true,remap=false)
 private void mnafix$guard(CallbackInfo ci){if(currentRecipe!=null&&animStage!=0)ci.cancel();}}

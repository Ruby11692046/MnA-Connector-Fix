package dev.mnafix.mixin;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Q12: steam gate used > instead of >=, exact one-operation water produced nothing. */
@Pseudo @Mixin(targets="com.aranaira.magichem.block.entity.ActuatorWaterBlockEntity",remap=false)
public abstract class MagichemActuatorWaterSteamMixin extends BlockEntity{
 @Shadow(remap=false) private Object containedWater;@Shadow(remap=false) public abstract int getWaterPerOperation();
 @Shadow(remap=false) public abstract boolean getIsSatisfied();@Shadow(remap=false) public abstract boolean getPaused();
 protected MagichemActuatorWaterSteamMixin(){super(null,null,null);}
 @Inject(method="processCompletedOperation",at=@At("HEAD"),remap=false) private void mnafix$exact(int n,CallbackInfo ci){
  try{if(!getPaused()&&getIsSatisfied()&&containedWater!=null){
   int amt=(Integer)containedWater.getClass().getMethod("getAmount").invoke(containedWater);
   if(amt==getWaterPerOperation())containedWater.getClass().getMethod("setAmount",int.class).invoke(containedWater,amt+1);
  }}catch(Exception ignored){}}}

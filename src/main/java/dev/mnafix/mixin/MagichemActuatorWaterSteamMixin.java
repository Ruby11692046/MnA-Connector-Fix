package dev.mnafix.mixin;
import java.lang.reflect.Field;import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Q12: steam gate > instead of >=. */
@Pseudo @Mixin(targets="com.aranaira.magichem.block.entity.ActuatorWaterBlockEntity",remap=false)
public abstract class MagichemActuatorWaterSteamMixin extends BlockEntity{
 protected MagichemActuatorWaterSteamMixin(){super(null,null,null);}
 @Inject(method="processCompletedOperation",at=@At("HEAD"),remap=false) private void mnafix$exact(int n,CallbackInfo ci){
  try{boolean paused=(Boolean)getClass().getMethod("getPaused").invoke(this);
   boolean sat=(Boolean)getClass().getMethod("getIsSatisfied").invoke(this);
   int wpo=(Integer)getClass().getMethod("getWaterPerOperation").invoke(this);
   Field f=getClass().getDeclaredField("containedWater");f.setAccessible(true);Object w=f.get(this);
   if(!paused&&sat&&w!=null){int amt=(Integer)w.getClass().getMethod("getAmount").invoke(w);
    if(amt==wpo)w.getClass().getMethod("setAmount",int.class).invoke(w,amt+1);}
  }catch(Exception ignored){}}}

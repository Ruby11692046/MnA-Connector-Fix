package dev.mnafix.mixin;
import java.lang.reflect.Field;import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Q7: refuse recipe clear mid-stage (consumed input/XP would be lost). */
@Pseudo @Mixin(targets="com.aranaira.magichem.block.entity.AlchemicalNexusBlockEntity",remap=false)
public abstract class MagichemNexusClearGuardMixin extends BlockEntity{
 protected MagichemNexusClearGuardMixin(){super(null,null,null);}
 @Inject(method="clearRecipe",at=@At("HEAD"),cancellable=true,remap=false) private void mnafix$guard(CallbackInfo ci){
  try{Field a=getClass().getDeclaredField("animStage");a.setAccessible(true);
   Field r=getClass().getDeclaredField("currentRecipe");r.setAccessible(true);
   if(r.get(this)!=null&&a.getInt(this)!=0)ci.cancel();}catch(Exception ignored){}}}

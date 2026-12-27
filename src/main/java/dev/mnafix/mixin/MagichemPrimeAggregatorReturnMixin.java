package dev.mnafix.mixin;
import dev.mnafix.MagichemOverflowDrop;import java.lang.reflect.Field;
import net.minecraft.world.item.Item;import net.minecraft.world.item.ItemStack;import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Q8: clearDeliveries discarded delivered items/materia. Drop them first. */
@Pseudo @Mixin(targets="com.aranaira.magichem.block.entity.PrimeAggregatorBlockEntity",remap=false)
public abstract class MagichemPrimeAggregatorReturnMixin extends BlockEntity{
 private transient Object mnafix$rec;protected MagichemPrimeAggregatorReturnMixin(){super(null,null,null);}
 private Object f(String n)throws Exception{Field x=getClass().getDeclaredField(n);x.setAccessible(true);return x.get(this);}
 @Inject(method="clearRecipe",at=@At("HEAD"),remap=false) private void mnafix$snap(CallbackInfo ci){try{mnafix$rec=f("currentRecipe");}catch(Exception ignored){}}
 @Inject(method="clearDeliveries",at=@At("HEAD"),remap=false) private void mnafix$return(CallbackInfo ci){
  try{Object rec=f("currentRecipe");if(rec==null)rec=mnafix$rec;if(rec==null||getLevel()==null||getLevel().isClientSide())return;
   int items=(Integer)f("itemsDelivered"),mat=(Integer)f("materiaDelivered");
   if(items>0)MagichemOverflowDrop.drop(new ItemStack((Item)rec.getClass().getMethod("getItemType").invoke(rec),items),this);
   if(mat>0)MagichemOverflowDrop.drop(new ItemStack((Item)rec.getClass().getMethod("getMateriaType").invoke(rec),mat),this);
  }catch(Exception ignored){}}}

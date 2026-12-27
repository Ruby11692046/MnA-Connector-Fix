package dev.mnafix.mixin;
import dev.mnafix.MagichemOverflowDrop;
import net.minecraft.world.item.Item;import net.minecraft.world.item.ItemStack;import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Q8: clearDeliveries discarded delivered items/materia. Drop them first. Slurry/eldrin are fluid/energy, left as-is. */
@Pseudo @Mixin(targets="com.aranaira.magichem.block.entity.PrimeAggregatorBlockEntity",remap=false)
public abstract class MagichemPrimeAggregatorReturnMixin extends BlockEntity{
 @Shadow(remap=false) private Object currentRecipe;@Shadow(remap=false) private int itemsDelivered;@Shadow(remap=false) private int materiaDelivered;
 protected MagichemPrimeAggregatorReturnMixin(){super(null,null,null);}
 @Inject(method="clearDeliveries",at=@At("HEAD"),remap=false) private void mnafix$return(CallbackInfo ci){
  if(currentRecipe==null||getLevel()==null||getLevel().isClientSide())return;
  try{Item item=(Item)currentRecipe.getClass().getMethod("getItemType").invoke(currentRecipe);
   Item materia=(Item)currentRecipe.getClass().getMethod("getMateriaType").invoke(currentRecipe);
   if(itemsDelivered>0)MagichemOverflowDrop.drop(new ItemStack(item,itemsDelivered),this);
   if(materiaDelivered>0)MagichemOverflowDrop.drop(new ItemStack(materia,materiaDelivered),this);
  }catch(Exception ignored){}}}

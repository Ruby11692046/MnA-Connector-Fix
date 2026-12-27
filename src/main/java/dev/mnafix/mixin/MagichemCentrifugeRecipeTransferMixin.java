package dev.mnafix.mixin;
import dev.mnafix.MagichemOverflowDrop;
import net.minecraft.world.item.ItemStack;import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;import java.util.*;
/** Q10/Q11: setRecipeByOutput silently erased mismatched inputs and kept progress. Drop erased stacks, reset progress. */
@Pseudo @Mixin(targets="com.aranaira.magichem.block.entity.CentrifugeBlockEntity",remap=false)
public abstract class MagichemCentrifugeRecipeTransferMixin extends BlockEntity{
 @Shadow(remap=false) protected Object itemHandler;@Shadow(remap=false) protected int progress;@Shadow(remap=false) protected Object currentRecipe;
 private transient List<ItemStack> mnafix$before;private transient String mnafix$prevOut;
 protected MagichemCentrifugeRecipeTransferMixin(){super(null,null,null);}
 private List<ItemStack> snap(){List<ItemStack> r=new ArrayList<>();try{int n=(Integer)itemHandler.getClass().getMethod("getSlots").invoke(itemHandler);
  for(int i=0;i<n;i++)r.add(((ItemStack)itemHandler.getClass().getMethod("getStackInSlot",int.class).invoke(itemHandler,i)).copy());}catch(Exception ignored){}return r;}
 @Inject(method="setRecipeByOutput",at=@At("HEAD"),remap=false) private void mnafix$head(ItemStack out,CallbackInfo ci){mnafix$before=snap();try{mnafix$prevOut=currentRecipe==null?null:String.valueOf(currentRecipe.getClass().getMethod("getResultItem").invoke(currentRecipe));}catch(Exception e){mnafix$prevOut=null;}}
 @Inject(method="setRecipeByOutput",at=@At("TAIL"),remap=false) private void mnafix$tail(ItemStack out,CallbackInfo ci){
  try{String now=currentRecipe==null?null:String.valueOf(currentRecipe.getClass().getMethod("getResultItem").invoke(currentRecipe));if(now==null||!now.equals(mnafix$prevOut))progress=0;}catch(Exception e){progress=0;}if(mnafix$before==null)return;List<ItemStack> after=snap();
  for(ItemStack b:mnafix$before){if(b.isEmpty())continue;int remain=b.getCount();
   for(ItemStack a:after)if(ItemStack.isSameItemSameComponents(a,b))remain-=a.getCount();
   if(remain>0){ItemStack d=b.copy();d.setCount(remain);MagichemOverflowDrop.drop(d,this);}}
  mnafix$before=null;}}

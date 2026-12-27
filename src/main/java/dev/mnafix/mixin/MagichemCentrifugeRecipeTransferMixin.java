package dev.mnafix.mixin;
import dev.mnafix.MagichemOverflowDrop;import java.lang.reflect.Field;import java.util.*;
import net.minecraft.world.item.ItemStack;import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Q10/Q11: drop erased inputs, reset progress only on recipe change. */
@Pseudo @Mixin(targets="com.aranaira.magichem.block.entity.CentrifugeBlockEntity",remap=false)
public abstract class MagichemCentrifugeRecipeTransferMixin extends BlockEntity{
 private transient List<ItemStack> mnafix$before;private transient String mnafix$prevOut;
 protected MagichemCentrifugeRecipeTransferMixin(){super(null,null,null);}
 private Field fld(String n)throws Exception{for(Class<?> c=getClass();c!=null;c=c.getSuperclass()){try{Field x=c.getDeclaredField(n);x.setAccessible(true);return x;}catch(NoSuchFieldException e){}}throw new NoSuchFieldException(n);}
 private List<ItemStack> snap(){List<ItemStack> r=new ArrayList<>();try{Object h=fld("itemHandler").get(this);int n=(Integer)h.getClass().getMethod("getSlots").invoke(h);
  for(int i=0;i<n;i++)r.add(((ItemStack)h.getClass().getMethod("getStackInSlot",int.class).invoke(h,i)).copy());}catch(Exception ignored){}return r;}
 private String out(){try{Object rec=fld("currentRecipe").get(this);return rec==null?null:String.valueOf(rec.getClass().getMethod("getResultItem").invoke(rec));}catch(Exception e){return null;}}
 @Inject(method="setRecipeByOutput",at=@At("HEAD"),remap=false) private void mnafix$head(ItemStack o,CallbackInfo ci){mnafix$before=snap();mnafix$prevOut=out();}
 @Inject(method="setRecipeByOutput",at=@At("TAIL"),remap=false) private void mnafix$tail(ItemStack o,CallbackInfo ci){
  try{if(out()==null||!out().equals(mnafix$prevOut))fld("progress").setInt(this,0);}catch(Exception ignored){}
  if(mnafix$before==null)return;List<ItemStack> after=snap();
  for(ItemStack b:mnafix$before){if(b.isEmpty())continue;int remain=b.getCount();
   for(ItemStack a:after)if(ItemStack.isSameItemSameComponents(a,b))remain-=a.getCount();
   if(remain>0){ItemStack d=b.copy();d.setCount(remain);MagichemOverflowDrop.drop(d,this);}}mnafix$before=null;}}

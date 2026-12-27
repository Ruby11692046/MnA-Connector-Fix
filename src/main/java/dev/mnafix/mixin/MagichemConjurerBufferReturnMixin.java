package dev.mnafix.mixin;
import com.aranaira.magichem.block.entity.ConjurerBlockEntity;import dev.mnafix.MagichemOverflowDrop;import java.lang.reflect.Field;
import net.minecraft.core.BlockPos;import net.minecraft.core.component.DataComponents;import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;import net.minecraft.world.item.ItemStack;import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;import net.minecraft.world.level.block.entity.BlockEntity;import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Q9: drop whole drams when catalyst switch discards buffer. */
@Pseudo @Mixin(targets="com.aranaira.magichem.block.entity.ConjurerBlockEntity",remap=false)
public abstract class MagichemConjurerBufferReturnMixin extends BlockEntity{
 private transient int mnafix$amt;private transient Object mnafix$type;
 protected MagichemConjurerBufferReturnMixin(){super(null,null,null);}
 private static Object f(Object o,String n)throws Exception{Field x=o.getClass().getDeclaredField(n);x.setAccessible(true);return x.get(o);}
 @Inject(method="tick",at=@At("HEAD"),remap=false)
 private static void mnafix$head(Level l,BlockPos p,BlockState s,ConjurerBlockEntity be,CallbackInfo ci){
  try{MagichemConjurerBufferReturnMixin m=(MagichemConjurerBufferReturnMixin)(Object)be;m.mnafix$amt=(Integer)f(be,"materiaAmount");m.mnafix$type=f(be,"materiaType");}catch(Exception ignored){}}
 @Inject(method="tick",at=@At("TAIL"),remap=false)
 private static void mnafix$tail(Level l,BlockPos p,BlockState s,ConjurerBlockEntity be,CallbackInfo ci){
  try{MagichemConjurerBufferReturnMixin m=(MagichemConjurerBufferReturnMixin)(Object)be;
   int amt=(Integer)f(be,"materiaAmount");Object type=f(be,"materiaType");
   if(m.mnafix$amt>0&&amt==0&&m.mnafix$type!=null&&type!=m.mnafix$type){
    int per=1;try{per=Class.forName("com.aranaira.magichem.config.ServerConfig").getField("conjurerPointsPerDram").getInt(null);}catch(Exception ignored){}
    int n=m.mnafix$amt/Math.max(1,per);if(n>0){ItemStack st=new ItemStack((Item)m.mnafix$type,n);
     CompoundTag t=new CompoundTag();t.putInt("CustomModelData",1);st.set(DataComponents.CUSTOM_DATA,CustomData.of(t));
     MagichemOverflowDrop.drop(st,m);}}}catch(Exception ignored){}}}

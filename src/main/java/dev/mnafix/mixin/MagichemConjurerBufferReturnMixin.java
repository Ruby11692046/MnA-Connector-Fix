package dev.mnafix.mixin;
import dev.mnafix.MagichemOverflowDrop;
import net.minecraft.core.component.DataComponents;import net.minecraft.nbt.CompoundTag;import net.minecraft.world.item.Item;import net.minecraft.world.item.ItemStack;import net.minecraft.world.item.component.CustomData;import net.minecraft.world.level.Level;import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Q9: switching catalyst to another materia discarded buffered points. Drop whole drams back. */
@Pseudo @Mixin(targets="com.aranaira.magichem.block.entity.ConjurerBlockEntity",remap=false)
public abstract class MagichemConjurerBufferReturnMixin extends BlockEntity{
 @Shadow(remap=false) private int materiaAmount;@Shadow(remap=false) private Object materiaType;
 private transient int mnafix$amt;private transient Object mnafix$type;
 protected MagichemConjurerBufferReturnMixin(){super(null,null,null);}
 @Inject(method="tick",at=@At("HEAD"),remap=false)
 private static void mnafix$head(Level l,net.minecraft.core.BlockPos p,net.minecraft.world.level.block.state.BlockState s,Object be,CallbackInfo ci){
  MagichemConjurerBufferReturnMixin m=(MagichemConjurerBufferReturnMixin)(Object)be;m.mnafix$amt=m.materiaAmount;m.mnafix$type=m.materiaType;}
 @Inject(method="tick",at=@At("TAIL"),remap=false)
 private static void mnafix$tail(Level l,net.minecraft.core.BlockPos p,net.minecraft.world.level.block.state.BlockState s,Object be,CallbackInfo ci){
  MagichemConjurerBufferReturnMixin m=(MagichemConjurerBufferReturnMixin)(Object)be;
  if(m.mnafix$amt>0&&m.materiaAmount==0&&m.mnafix$type!=null&&m.materiaType!=m.mnafix$type){
   int per=1;try{per=Class.forName("com.aranaira.magichem.config.ServerConfig").getField("conjurerPointsPerDram").getInt(null);}catch(Exception ignored){}
   int n=m.mnafix$amt/Math.max(1,per);if(n>0){ItemStack st=new ItemStack((Item)m.mnafix$type,n);
    CompoundTag t=new CompoundTag();t.putInt("CustomModelData",1);st.set(DataComponents.CUSTOM_DATA,CustomData.of(t));
    MagichemOverflowDrop.drop(st,m);}}}}

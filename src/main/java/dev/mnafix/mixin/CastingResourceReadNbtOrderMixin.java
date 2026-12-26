package dev.mnafix.mixin;

import com.mna.api.capabilities.resource.ICastingResource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hub card 0my4bvmge5v500r16332v5s3v5n2q: the default
 * {@code ICastingResource.readNBT} restores {@code amount} first,
 * then {@code maximum} (baseline), and only afterwards re-adds the
 * maximum modifiers. {@code setAmount} clamps to the current
 * maximum (baseline + modifiers), so any amount above the baseline
 * that was legitimately reached through a modifier (e.g. baseline
 * 120 + modifier 50 = max 170, amount 170) is clamped back to the
 * baseline on every reload/relogin, even though the modifiers
 * themselves are restored.
 *
 * <p>Fix: restore in modifiers -&gt; maximum -&gt; amount order,
 * mirroring the fields {@code writeNBT} writes. Regeneration
 * modifiers are restored the same way as the original. Saved NBT
 * format is unchanged, and amounts at or below the baseline behave
 * exactly as before.
 *
 * <p>Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(value = ICastingResource.class, remap = false)
public interface CastingResourceReadNbtOrderMixin {

    @Inject(
        method = "readNBT(Lnet/minecraft/nbt/CompoundTag;)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false)
    private void mnafix$readNbtInModifierOrder(
            CompoundTag tag, CallbackInfo ci) {
        ICastingResource self = (ICastingResource) (Object) this;
        String key = self.getRegistryName().toString();
        if (!tag.contains(key)) {
            ci.cancel();
            return;
        }
        CompoundTag sub = tag.getCompound(key);
        self.getModifiers().clear();
        for (Tag entry : sub.getList("maximum_modifiers", 10)) {
            CompoundTag e = (CompoundTag) entry;
            self.addModifier(e.getString("key"), e.getFloat("value"));
        }
        self.getRegenerationModifiers().clear();
        for (Tag entry : sub.getList("regeneration_modifiers", 10)) {
            CompoundTag e = (CompoundTag) entry;
            self.addRegenerationModifier(
                e.getString("key"), e.getFloat("value"));
        }
        self.setMaxAmount(sub.getFloat("maximum"));
        self.setAmount(sub.getFloat("amount"));
        ci.cancel();
    }
}

package dev.mnafix.mixin;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Persist Ritual age/stageTicks/dispatchTries across chunk reload/restart.
 * Upstream saves state+collected_reagents but not these counters, so a
 * COLLECTING_REAGENTS ritual reloaded after the tick-10 collection re-runs
 * collection (non-consume reagents are copy-added again -> double count;
 * consumed/manualReturn slots add AIR placeholders), and PROCESSING_RITUAL
 * resets dispatchTries. Measured in ritual-reload E2.
 */
@Mixin(targets = "com.mna.entities.rituals.Ritual")
public abstract class RitualStageTicksPersistMixin extends Entity {
    @Shadow private int age;
    @Shadow private int stageTicks;
    @Shadow private int dispatchTries;
    protected RitualStageTicksPersistMixin(net.minecraft.world.entity.EntityType<?> type, Level level) { super(type, level); }
    @Inject(method = "addAdditionalSaveData(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"))
    private void mnafix$saveCounters(CompoundTag tag, CallbackInfo ci) {
        CompoundTag data = tag.getCompound("ritual_data");
        data.putInt("mnafix_age", age);
        data.putInt("mnafix_stage_ticks", stageTicks);
        data.putInt("mnafix_dispatch_tries", dispatchTries);
        tag.put("ritual_data", data);
    }
    @Inject(method = "readAdditionalSaveData(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"))
    private void mnafix$loadCounters(CompoundTag tag, CallbackInfo ci) {
        CompoundTag data = tag.getCompound("ritual_data");
        if (data.contains("mnafix_age")) age = data.getInt("mnafix_age");
        if (data.contains("mnafix_stage_ticks")) stageTicks = data.getInt("mnafix_stage_ticks");
        if (data.contains("mnafix_dispatch_tries")) dispatchTries = data.getInt("mnafix_dispatch_tries");
        // tick() resets stageTicks when prevState != curState; both fields
        // default to GUIDING_REAGENT_PLACEMENT on load while the synched
        // state was restored, so align them or the restored counter is
        // wiped on the first tick.
        try {
            Object state = getClass().getMethod("getState").invoke(this);
            java.lang.reflect.Field cur = getClass().getDeclaredField("curState");
            cur.setAccessible(true); cur.set(this, state);
            java.lang.reflect.Field prev = getClass().getDeclaredField("prevState");
            prev.setAccessible(true); prev.set(this, state);
        } catch (Exception ignored) {}
    }
}

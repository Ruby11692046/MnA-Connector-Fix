package dev.mnafix.mixin;

import com.mna.api.spells.adjusters.SpellAdjustingContext;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.spells.SpellAdjuster;
import com.mna.spells.SpellCaster;
import java.util.ArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * fix172 (0.14.11): intermittent startup crash with Magichem.
 * {@code FMLLoadCompleteEvent} is dispatched in parallel per mod;
 * MnA {@code SpellsInit.onLoadComplete} registers 16 spell
 * adjusters and Magichem {@code SpellAdjusterEvents} registers its
 * own, both via {@code SpellCaster.registerAdjuster} appending to
 * the plain unsynchronized {@code ArrayList _adjusters}.
 * Concurrent {@code ArrayList.add} corrupts size/elementData:
 * observed 2026-12-13 fix172 server boot, exact 0.14.10+diag +
 * Magichem 0.5.2, {@code ArrayIndexOutOfBoundsException: Index 1
 * out of bounds for length 0} at {@code ArrayList.add} from
 * {@code SpellCaster.registerAdjuster} (SpellCaster.java:692) via
 * {@code SpellsInit.onLoadComplete}, mod loading failed before
 * Done. Same lanes booted fine many times before (race).
 *
 * <p>Fix: serialize the append on the list itself, body otherwise
 * identical to upstream (construct SpellAdjuster, add). Adjuster
 * order between mods was already nondeterministic under parallel
 * dispatch; within one mod, registration order is preserved.
 * {@code applyAdjusters} iteration happens at cast time, after
 * load-complete registration, unchanged.
 */
@Mixin(value = SpellCaster.class, remap = false)
public abstract class SpellCasterAdjusterMixin {

    @Shadow(remap = false)
    private static ArrayList<SpellAdjuster> _adjusters;

    @Inject(method = "registerAdjuster(Ljava/util/function/Predicate;"
                    + "Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$registerAdjusterConsumer(
            Predicate<SpellAdjustingContext> predicate,
            Consumer<SpellAdjustingContext> consumer, CallbackInfo ci) {
        synchronized (_adjusters) {
            _adjusters.add(new SpellAdjuster(predicate, consumer));
        }
        ci.cancel();
    }

    @Inject(method = "registerAdjuster(Ljava/util/function/Predicate;"
                    + "Ljava/util/function/BiConsumer;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$registerAdjusterBiConsumer(
            Predicate<SpellAdjustingContext> predicate,
            BiConsumer<ISpellDefinition, LivingEntity> consumer, CallbackInfo ci) {
        synchronized (_adjusters) {
            _adjusters.add(new SpellAdjuster(predicate, consumer));
        }
        ci.cancel();
    }
}

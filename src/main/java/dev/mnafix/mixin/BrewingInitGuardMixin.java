package dev.mnafix.mixin;

import com.mna.brewing.BrewingInit;
import java.util.concurrent.atomic.AtomicBoolean;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Run-once guard for {@code BrewingInit.initBrewingRecipes}
 * (card 0mxzvf34s721z2r0g5s4x4b0r6h0k, eldest review
 * 0my09ukj00o6i5b4v5p4h1c5x640q, directive v13).
 *
 * <p>Static classification (remapped mna 3.1.11 class + Legacy Connector
 * 0.5.8 runtime, javap): the listener builds the same fixed 5 mana-potion
 * BrewingRecipes from static DeferredHolders and passes each to
 * {@code EntityCompat.addBrewingRecipe}, which appends to LegacyBrewing's
 * ADDED_RECIPES list. Unlike the map-put listeners, a second dispatch does
 * not overwrite: it accumulates a duplicate copy of all 5 recipes. The
 * content is identical every time, so skipping the second run leaves the
 * registered set unchanged (and avoids the duplicates). HEAD cancels the
 * second run, TAIL (normal return only) marks completion.
 */
@Mixin(value = BrewingInit.class, remap = false)
public class BrewingInitGuardMixin {

    private static final Logger MNAFIX$LOGGER = LoggerFactory.getLogger("mnafix");

    private static final AtomicBoolean MNAFIX$BREWING_DONE = new AtomicBoolean(false);

    @Inject(method = "initBrewingRecipes(Lnet/neoforged/fml/event/lifecycle/FMLCommonSetupEvent;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$skipDuplicateBrewing(FMLCommonSetupEvent event, CallbackInfo ci) {
        if (MNAFIX$BREWING_DONE.get()) {
            MNAFIX$LOGGER.info("[mnafix] BrewingInit.initBrewingRecipes skipped duplicate FMLCommonSetupEvent dispatch (run-once guard)");
            ci.cancel();
        }
    }

    @Inject(method = "initBrewingRecipes(Lnet/neoforged/fml/event/lifecycle/FMLCommonSetupEvent;)V",
            at = @At("TAIL"), remap = false)
    private static void mnafix$markBrewingDone(FMLCommonSetupEvent event, CallbackInfo ci) {
        MNAFIX$BREWING_DONE.compareAndSet(false, true);
    }
}

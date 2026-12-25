package dev.mnafix.mixin;

import com.mna.loot.GlobalLootModifiers;
import java.util.concurrent.atomic.AtomicBoolean;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Run-once guard for {@code com.mna.loot.GlobalLootModifiers.init}.
 *
 * <p>Root cause (Verified, card 0mxzvf34s721z2r0g5s4x4b0r6h0k): the
 * FMLCommonSetupEvent is dispatched twice, so {@code init} runs twice and
 * the second run fails at the first key with
 * {@code IllegalStateException: Adding duplicate key
 * 'ResourceKey[minecraft:loot_function_type / mna:random_spell_staff]'}.
 * The listener itself is registered only once (constructor runs once in
 * every trial); the double dispatch is the trigger, still under
 * investigation in V-C/V-D/V-E (guard-less variants).
 *
 * <p>Design (approved by eldest review
 * 0my02150e1p4a6e6p4109645n674u, 2026-12-23 20:33 JST, directive v13):
 * HEAD cancels the second run, TAIL (normal return only) marks the run
 * done. A second run can never succeed (the first key always collides),
 * the 10 keys are identical every time, and LOOT_MODIFIERS
 * (DeferredRegister) is a separate path, so skipping is equivalent to
 * success with no registration loss and no order change. If the first
 * run throws part-way, the flag stays unset and the second run retries
 * exactly as before (no regression). The flag is an AtomicBoolean for
 * visibility; dispatch was observed sequential in every trial, and TAIL
 * uses compareAndSet(false, true) so a concurrent second dispatch can
 * never mark a run done that did not complete.
 *
 * <p>Target descriptor is the LC-remapped one, verified against the real
 * class (deps/com/mna/loot/GlobalLootModifiers.class, javap):
 * {@code public static final void
 * init(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent)}.
 * The pre-remap package was {@code net.minecraftforge.fml.event.lifecycle};
 * the remapped {@code net.neoforged} descriptor is used here with
 * {@code remap = false}, following the other mnafix mixins in this jar.
 *
 * <p>Register in the {@code mixins} (common) list of
 * {@code legacyconnector.mnafix.mixins.json}; {@code init} runs on common
 * setup, so this does not belong in the client list.
 */
@Mixin(value = GlobalLootModifiers.class, remap = false)
public class GlobalLootModifiersInitGuardMixin {

    private static final Logger MNAFIX$LOGGER = LoggerFactory.getLogger("mnafix");

    private static final AtomicBoolean MNAFIX$INIT_DONE = new AtomicBoolean(false);

    @Inject(method = "init(Lnet/neoforged/fml/event/lifecycle/FMLCommonSetupEvent;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$skipDuplicateInit(FMLCommonSetupEvent event, CallbackInfo ci) {
        if (MNAFIX$INIT_DONE.get()) {
            MNAFIX$LOGGER.info("[mnafix] GlobalLootModifiers.init skipped duplicate FMLCommonSetupEvent dispatch (run-once guard)");
            ci.cancel();
        }
    }

    @Inject(method = "init(Lnet/neoforged/fml/event/lifecycle/FMLCommonSetupEvent;)V",
            at = @At("TAIL"), remap = false)
    private static void mnafix$markInitDone(FMLCommonSetupEvent event, CallbackInfo ci) {
        MNAFIX$INIT_DONE.compareAndSet(false, true);
    }
}

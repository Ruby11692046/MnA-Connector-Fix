package dev.mnafix;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityEvent;

/**
 * Iteration 3 (0.3.0): undo the eye-height double-scale that Legacy
 * Connector's emulation of Forge's separate Size-event eye-height field
 * causes for M&amp;A's REDUCE / ENLARGE resizing.
 *
 * <p>What happens without this fix (measured, not guessed): M&amp;A's
 * translated {@code CommonEventHandler.onEntitySizeChange} does two
 * things when the {@code mna_entity_scale} persistent tag is active:
 * (1) {@code setNewSize(getNewSize().scale(tag))} -- correct, scales
 * width / height / eye height once; (2)
 * {@code setNewEyeHeight(getNewEyeHeight() * tag)}. In Forge 1.20.1 the
 * Size event carried a <em>separate</em> {@code newEyeHeight} field that
 * {@code Entity.refreshDimensions()} never read (the eye height came
 * from the separate {@code EyeHeight} event, fed with the already-scaled
 * dimensions), so call (2) was a no-op there and the 1.20.1 eye height
 * for REDUCE amplifier 0 is {@code 1.62 * 0.9 = 1.458}. On 1.21.1
 * NeoForge's {@code EntityEvent.Size} has no eye-height field at all, so
 * LC emulates the two calls with helpers
 * ({@code ForgeApiTail1201.sizeGetNewEyeHeight} /
 * {@code sizeSetNewEyeHeight}) that read / write
 * {@code getNewSize().eyeHeight()} via
 * {@code EntityDimensions.withEyeHeight}. Call (2) therefore rewrites
 * the dimensions a second time and the eye height is scaled twice:
 * measured {@code 1.312} instead of {@code 1.458} (width 0.54 and height
 * 1.62 are correct -- only the eye height is wrong).
 *
 * <p>This listener runs at LOWEST priority, after M&amp;A's handler
 * (NORMAL) and LC's EyeHeight-bridge listener (LOW), and only when
 * M&amp;A's own scale tag is active (tag present and != 1.0). It
 * recomputes the eye height from the entity's unscaled base dimensions
 * for the current pose ({@code getDimensions(pose)} is unaffected by the
 * event) times the tag, so the eye height is scaled exactly once, as in
 * 1.20.1. It references no M&amp;A classes, so it is inert without M&amp;A.
 */
public class SizeEyeHeightFix {

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onEntitySize(EntityEvent.Size event) {
        if (!(event.getEntity() instanceof LivingEntity living)) {
            return;
        }
        if (event.getNewSize() == null) {
            return;
        }
        float scale = living.getPersistentData().getFloat("mna_entity_scale");
        if (scale == 0.0f || scale == 1.0f) {
            return;
        }
        float eye = living.getDimensions(event.getPose()).eyeHeight() * scale;
        event.setNewSize(event.getNewSize().withEyeHeight(eye));
    }
}

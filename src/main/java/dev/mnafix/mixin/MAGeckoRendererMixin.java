package dev.mnafix.mixin;

import com.mna.entities.renderers.MAGeckoRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Iteration 5 (0.5.0): supply the 2-arg {@code getPackedOverlay} that
 * GeckoLib dropped between 1.20.1 and 1.21.1.
 *
 * <p>What changed (all verified by javap, see ITERATION-LOG.md
 * Iteration 5):
 * <ul>
 *   <li>1.20.1: GeckoLib 4.4.9's {@code GeoEntityRenderer} declared
 *       {@code public int getPackedOverlay(T, float)} whose body is
 *       {@code OverlayTexture.pack(OverlayTexture.u(partialTick),
 *       OverlayTexture.v(hurtTime &gt; 0 || deathTime &gt; 0))} for a
 *       {@code LivingEntity}, else {@code OverlayTexture.NO_OVERLAY}.
 *       It is NOT a Mojang method -- the name appears nowhere in the
 *       1.20.1 client mappings -- so LC had no Mojang mapping to
 *       translate it to.</li>
 *   <li>1.21.1: GeckoLib 4.9.6 removed the 2-arg overload; only the
 *       3-arg {@code getPackedOverlay(T, float, float)} remains (same
 *       body, inlined). M&amp;A's two call sites --
 *       {@code MAGeckoRenderer.defaultRender} and
 *       {@code ConstructRenderer.defaultRender}, both passing
 *       {@code 0.0F} -- still hold the raw 2-arg {@code invokevirtual},
 *       so the client throws a plain {@code NoSuchMethodError} the
 *       moment any of the 19 {@code MAGeckoRenderer} subclasses enters
 *       the view frustum. LC did NOT soft-link this call (no
 *       {@code SoftLink} frame in the crash, no entry in LC's
 *       {@code .links.txt}), so unlike Iteration 2's packet case the
 *       call site still references the method and supplying it
 *       re-links the call.</li>
 * </ul>
 *
 * <p>This mixin adds the missing method to {@code MAGeckoRenderer}
 * itself (plain mixin method, merged as a new method -- the Iteration
 * 4 precedent for supplying methods the translated class lacks). One
 * method covers both call sites: {@code ConstructRenderer} inherits
 * it, and {@code MAGeckoRenderer}'s own call resolves to itself. The
 * other 18 {@code MAGeckoRenderer} subclasses do not override
 * {@code defaultRender}, so they inherit the fixed path too; the two
 * direct {@code GeoEntityRenderer} subclasses
 * ({@code BrokerRenderer}, {@code SkeletonAssassinBoloRenderer}) never
 * referenced the 2-arg method and are unaffected. The body is exactly
 * the 1.20.1 one: {@code LivingEntityRenderer.getOverlayCoords} in
 * 1.21.1 is byte-identical logic (verified by javap of NeoForge
 * 21.1.265), and {@code NO_OVERLAY} is the non-living branch.
 *
 * <p>Client-only: listed in the {@code "client"} section of the mixin
 * config, as {@code ClientPacketListenerFixMixin} is.
 */
@Mixin(value = MAGeckoRenderer.class, remap = false)
public class MAGeckoRendererMixin {

    public int getPackedOverlay(Entity entity, float partialTick) {
        if (entity instanceof LivingEntity living) {
            return LivingEntityRenderer.getOverlayCoords(living, partialTick);
        }
        return OverlayTexture.NO_OVERLAY;
    }
}

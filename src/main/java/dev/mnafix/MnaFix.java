package dev.mnafix;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * Mana and Artifice fix mod (mnafix).
 *
 * <p>Iteration 5 (0.5.0): the construct renderer overlay fix
 * ({@code MAGeckoRendererMixin}, client-only) -- supplies the 2-arg
 * {@code getPackedOverlay} GeckoLib dropped between 1.20.1 and 1.21.1,
 * so rendering any {@code MAGeckoRenderer} entity (constructs first)
 * no longer throws {@code NoSuchMethodError}. See README.md.
 *
 * <p>Iteration 4 (0.4.0): construct pathfinding
 * ({@code ConstructNodeEvaluatorMixin},
 * {@code ConstructPathNavigatorMixin}) -- re-implements the soft-linked
 * {@code getTargetFromNode} / {@code isInLiquid()} and bridges the
 * null-poisoned {@code level} reads from the live 1.21.1 pathfinding
 * context. See README.md.
 *
 * <p>Iteration 3 (0.3.0): the REDUCE / ENLARGE eye-height correction
 * (SizeEyeHeightFix) -- M&amp;A's own shrink already works on 1.21.1
 * through its translated {@code EntityEvent.Size} handler; this only
 * undoes the eye-height double-scale LC's Size-event emulation causes.
 * See README.md.
 *
 * <p>Iteration 2 (0.2.0): the client mob-effect packet fix
 * (ClientPacketListenerFixMixin) re-implements M&amp;A's
 * ClientPacketListenerMixin handlers against the 1.21.1
 * {@code Holder<MobEffect>} packet API, so entering water (Soaked) no
 * longer kicks the client with "Network Protocol Error".
 * See README.md.
 */
@Mod(MnaFix.MODID)
public class MnaFix {
    public static final String MODID = "mnafix";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MnaFix(IEventBus modBus) {
        NeoForge.EVENT_BUS.register(SizeEyeHeightFix.class);
        LOGGER.info("[mnafix] Mana and Artifice fix mod loaded (guard: ManaweaveCacheTile empty-pattern safety net; pattern supply: decode-time id repair; client: mob-effect packet fix; REDUCE/ENLARGE eye-height correction; construct pathfinding; construct renderer overlay; thrown-weapon spawn sync; area-effect cloud join; present item renderer; fluid jug capability provider; legacy use-duration bridge; manaweave training-data sync repair; edit-box title null guard; delegation station block-entity valid-blocks fix; mage armor dyeable layer fix)");
    }
}

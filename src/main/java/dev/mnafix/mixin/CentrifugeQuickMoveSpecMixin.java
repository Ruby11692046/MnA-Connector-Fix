package dev.mnafix.mixin;

import com.aranaira.magichem.gui.CentrifugeMenu;
import com.mojang.datafixers.util.Pair;
import dev.mnafix.QuickMoveSpec;
import org.joml.Vector2i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Centrifuge quick-move SPEC fix (guest1, card 0my37fgzj535i5a2t5x1e5w2g1a6l).
 *
 * <p>Original (magichem-0.5.2.jar, verified by guest1 from source and
 * from the jar's static init: DIRSPEC 36, FROM (37,40), CONTAINER
 * (36, (40,49))): the SPEC expressions use {@code 36 + handler slot},
 * but the menu's {@code addSlot} order is bottle(handler 13) -&gt; 36,
 * bottle-output(0) -&gt; 37, input(1-3) -&gt; 38-40, output(4-12) -&gt;
 * 41-49. Old FROM (37,40) missed input3 (40) and included
 * bottle-output (37); old CONTAINER range (40,49) included input3
 * and missed output9 (49), so shift-clicking output9 skipped the
 * bottle gate and shift-clicking input3 consumed bottles.
 *
 * <p>Fix: only the two wrong arguments of the
 * {@code InventoryHelper.quickMoveStackHandler} call are replaced
 * (FROM (38,41), CONTAINER (36, (41,50))); the original method body
 * runs unchanged. DIRSPEC (36) already points at the bottle slot and
 * is left alone. Method names are the SRG names present in the 0.5.2
 * class file ({@code m_7648_}), remap = false, following the
 * pseudo19 / PrimeAggregator precedents. Register in the common
 * {@code mixins} list of {@code legacyconnector.mnafix.mixins.json}.
 */
@Pseudo
@Mixin(value = CentrifugeMenu.class, remap = false)
public abstract class CentrifugeQuickMoveSpecMixin {

    private static final String QUICK_MOVE =
            "quickMoveStack(Lnet/minecraft/world/entity/player/Player;I)Lnet/minecraft/world/item/ItemStack;";
    private static final String HANDLER_CALL =
            "Lcom/aranaira/magichem/util/InventoryHelper;quickMoveStackHandler("
                    + "ILnet/minecraft/core/NonNullList;[Lcom/mojang/datafixers/util/Pair;"
                    + "Lorg/joml/Vector2i;[Lorg/joml/Vector2i;[Lorg/joml/Vector2i;"
                    + "Lcom/mojang/datafixers/util/Pair;)Lnet/minecraft/world/item/ItemStack;";

    @ModifyArg(method = QUICK_MOVE,
            at = @At(value = "INVOKE", target = HANDLER_CALL),
            index = 4, remap = false)
    private Vector2i[] mnafix$fixFromInventory(Vector2i[] from) {
        return QuickMoveSpec.centrifugeFromInventory();
    }

    @ModifyArg(method = QUICK_MOVE,
            at = @At(value = "INVOKE", target = HANDLER_CALL),
            index = 6, remap = false)
    private Pair<Integer, Vector2i> mnafix$fixContainer(Pair<Integer, Vector2i> container) {
        return QuickMoveSpec.centrifugeContainer();
    }
}

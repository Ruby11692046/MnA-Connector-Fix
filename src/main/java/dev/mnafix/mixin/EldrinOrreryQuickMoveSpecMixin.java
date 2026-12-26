package dev.mnafix.mixin;

import com.aranaira.magichem.gui.EldrinOrreryMenu;
import dev.mnafix.QuickMoveSpec;
import org.joml.Vector2i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * EldrinOrrery quick-move SPEC fix (guest1, card 0my37fgzj535i5a2t5x1e5w2g1a6l).
 *
 * <p>Original (magichem-0.5.2.jar, verified by guest1 from source and
 * from the jar's constructor init: FROM (36,41)): the SPEC expression
 * assumes inputs are handler slots 0-4, but the menu's
 * {@code addSlot} order is SOLAR/LUNAR/SIDEREAL input -&gt; 36-38,
 * same outputs -&gt; 39-41, FIRMAMENT/REALM input -&gt; 42-43, same
 * outputs -&gt; 44-45. Old FROM (36,41) included the SOLAR/LUNAR
 * outputs (39-40) and missed the FIRMAMENT/REALM inputs (42-43), so
 * those inputs could not be shift-click filled and orbs could merge
 * into the output slots. Inputs are non-contiguous, so the fix is
 * two ranges [(36,39),(42,44)] plus the player-inventory fallback.
 *
 * <p>Fix: only the FROM argument of the
 * {@code InventoryHelper.quickMoveStackHandler} call is replaced; the
 * original method body runs unchanged. DIRSPEC and SPEC_CONTAINER
 * are null here and untouched. Method names are the SRG names present
 * in the 0.5.2 class file ({@code m_7648_}), remap = false,
 * following the pseudo19 / PrimeAggregator precedents. Register in
 * the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Pseudo
@Mixin(value = EldrinOrreryMenu.class, remap = false)
public abstract class EldrinOrreryQuickMoveSpecMixin {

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
        return QuickMoveSpec.orreryFromInventory();
    }
}

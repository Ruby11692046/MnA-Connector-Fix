package dev.mnafix.mixin;

import com.aranaira.magichem.gui.GrandFuseryMenu;
import com.mojang.datafixers.util.Pair;
import dev.mnafix.QuickMoveSpec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.joml.Vector2i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * GrandFusery quick-move SPEC fix (guest1, card 0my37fgzj535i5a2t5x1e5w2g1a6l).
 *
 * <p>GrandFuseryMenu uses the same {@code FuseryBlockEntity} constants,
 * the same {@code addSlot} order (bottle(handler 20) -&gt; 36,
 * bottle-output(0) -&gt; 37, input(1-10) -&gt; 38-47,
 * output(11-19) -&gt; 48-56) and the same SPEC expressions as
 * {@code FuseryMenu}, so it has the identical bug (verified by
 * guest1 from source and from the jar's constructor init: DIRSPEC 56,
 * FROM (37,47), CONTAINER (36, (47,56))). Same fix as
 * {@link FuseryQuickMoveSpecMixin}: DIRSPEC bottle -&gt; 36, FROM
 * (38,48), CONTAINER (36, (48,57)); the original method body runs
 * unchanged. Method names are the SRG names present in the 0.5.2
 * class file ({@code m_7648_}), remap = false, following the
 * pseudo19 / PrimeAggregator precedents. Register in the common
 * {@code mixins} list of {@code legacyconnector.mnafix.mixins.json}.
 */
@Pseudo
@Mixin(value = GrandFuseryMenu.class, remap = false)
public abstract class GrandFuseryQuickMoveSpecMixin {

    private static final String QUICK_MOVE =
            "quickMoveStack(Lnet/minecraft/world/entity/player/Player;I)Lnet/minecraft/world/item/ItemStack;";
    private static final String HANDLER_CALL =
            "Lcom/aranaira/magichem/util/InventoryHelper;quickMoveStackHandler("
                    + "ILnet/minecraft/core/NonNullList;[Lcom/mojang/datafixers/util/Pair;"
                    + "Lorg/joml/Vector2i;[Lorg/joml/Vector2i;[Lorg/joml/Vector2i;"
                    + "Lcom/mojang/datafixers/util/Pair;)Lnet/minecraft/world/item/ItemStack;";

    @ModifyArg(method = QUICK_MOVE,
            at = @At(value = "INVOKE", target = HANDLER_CALL),
            index = 2, remap = false)
    @SuppressWarnings("unchecked")
    private Pair<Item, Integer>[] mnafix$fixDirSpec(Pair<Item, Integer>[] dirSpec) {
        return new Pair[]{new Pair<>(Items.GLASS_BOTTLE, QuickMoveSpec.FUSERY_DIR_SPEC_BOTTLE_SLOT)};
    }

    @ModifyArg(method = QUICK_MOVE,
            at = @At(value = "INVOKE", target = HANDLER_CALL),
            index = 4, remap = false)
    private Vector2i[] mnafix$fixFromInventory(Vector2i[] from) {
        return QuickMoveSpec.fuseryFromInventory();
    }

    @ModifyArg(method = QUICK_MOVE,
            at = @At(value = "INVOKE", target = HANDLER_CALL),
            index = 6, remap = false)
    private Pair<Integer, Vector2i> mnafix$fixContainer(Pair<Integer, Vector2i> container) {
        return QuickMoveSpec.fuseryContainer();
    }
}

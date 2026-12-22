package dev.mnafix;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyDyeableLeatherItem;

/**
 * Iteration 15: rune_marking invisible in hotbar / black in hand
 * (rune_marking_pair icon visible, same tint path).
 *
 * <p>Diag evidence (client-fix17, RuneDiag): both items' item-colour
 * handler returns {@code color0=0x00a06540} -- the 1.20.1 RGB dye
 * colour (leather default {@code 0xa06540}) with a zero alpha byte.
 * 1.20.1 {@code ItemColor} returned RGB and the alpha byte was
 * ignored; 1.21.1 treats the return as ARGB, so tint index 0 is
 * fully transparent. The pair's baked model still shows in the GUI
 * (its quads do not take the tint the same way), but marking renders
 * through {@code MarkingRuneRenderer} (BEWLR) into
 * {@code ItemRenderer.render}, which applies the transparent tint --
 * invisible in the hotbar, black in hand.
 *
 * <p>Fix: re-register the item-colour handler for both items at
 * LOWEST priority (after M&amp;A's own registration, so it wins in
 * the ItemColors map) returning the same dye colour made opaque,
 * exactly as {@link MageArmorFix} does for the mage/broken icons.
 * Dyed stacks keep their colour via the DYED_COLOR component first,
 * then the legacy {@code getColor}.
 */
@EventBusSubscriber(modid = MnaFix.MODID, value = Dist.CLIENT)
public final class RuneMarkingFix {

    private static final String[] ITEMS = {
            "mna:rune_marking", "mna:rune_marking_pair"};

    private RuneMarkingFix() {
    }

    static int dyeColor(ItemStack stack) {
        DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
        if (dyed != null) {
            return FastColor.ARGB32.opaque(dyed.rgb());
        }
        if (stack.getItem() instanceof LegacyDyeableLeatherItem dyeable) {
            return FastColor.ARGB32.opaque(dyeable.getColor(stack));
        }
        return -1;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        for (String id : ITEMS) {
            Item item = BuiltInRegistries.ITEM
                    .getOptional(ResourceLocation.parse(id)).orElse(null);
            if (item == null) {
                MnaFix.LOGGER.warn("[mnafix] rune marking colour fix skipped: {} not registered", id);
                continue;
            }
            event.register((stack, tintIndex) -> tintIndex == 0 ? dyeColor(stack) : -1, item);
        }
        MnaFix.LOGGER.info("[mnafix] re-registered opaque dye colour for rune_marking/rune_marking_pair");
    }
}

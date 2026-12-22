package dev.mnafix;

import dev.mnafix.mixin.ArmorMaterialAccessor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyDyeableLeatherItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Iteration 13 (0.10.0): mage armor series renders pure white when worn.
 *
 * <p>The mage set ({@code mage_hood/robes/leggings/boots}, material
 * {@code mna:infused_silk}) and the broken set
 * ({@code broken_hood/robes/leggings/boots}, material
 * {@code mna:broken}) are dyeable armor in 1.20.1: the worn model is
 * the near-white grayscale {@code *_layer_1/2} texture tinted by the
 * item's dye color (mage default {@code 0x321233} from
 * {@code DyeableMageArmor.getColor}), plus an untinted
 * {@code *_layer_1/2_overlay} texture on top. LC's armor-material
 * conversion builds a single {@code ArmorMaterial.Layer(name)} --
 * suffix {@code ""}, {@code dyeable=false} -- so 1.21.1 renders the
 * grayscale base untinted (white) and never draws the overlay.
 *
 * <p>Fix, in three parts, all keyed by registry id with no M&amp;A
 * class references:
 * <ol>
 *   <li>Common setup: replace those two materials' layers with the
 *       1.20.1 pair -- dyeable base + non-dyeable {@code _overlay}.</li>
 *   <li>Client extensions for the eight items: default dye color is
 *       the stack's {@code DYED_COLOR} component if present, else the
 *       legacy {@code getColor} (mage {@code 0x321233}, broken
 *       leather default), instead of NeoForge's leather-brown
 *       fallback gated on the {@code #minecraft:dyeable} tag.</li>
 *   <li>Item color handler for the eight icons (tint index 0 = same
 *       color; M&amp;A already registers this for the mage four, the
 *       broken four were missing).</li>
 * </ol>
 * Other M&amp;A armor series (bone/demon/fey/council) use GeckoLib
 * custom models and are untouched.
 */
public final class MageArmorFix {

    static final String[] MAGE_ITEMS = {
            "mna:mage_hood", "mna:mage_robes", "mna:mage_leggings", "mna:mage_boots"};
    static final String[] BROKEN_ITEMS = {
            "mna:broken_hood", "mna:broken_robes", "mna:broken_leggings", "mna:broken_boots"};

    private MageArmorFix() {
    }

    static List<Item> items() {
        List<Item> out = new ArrayList<>();
        for (String id : MAGE_ITEMS) {
            BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).ifPresent(out::add);
        }
        for (String id : BROKEN_ITEMS) {
            BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).ifPresent(out::add);
        }
        return out;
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

    @EventBusSubscriber(modid = MnaFix.MODID)
    public static final class Common {
        private Common() {
        }

        @SubscribeEvent
        public static void onCommonSetup(FMLCommonSetupEvent event) {
            event.enqueueWork(() -> {
                fixMaterial(MAGE_ITEMS, "mna:infused_silk");
                fixMaterial(BROKEN_ITEMS, "mna:broken");
            });
        }

        private static void fixMaterial(String[] itemIds, String asset) {
            for (String id : itemIds) {
                Item item = BuiltInRegistries.ITEM
                        .getOptional(ResourceLocation.parse(id)).orElse(null);
                if (!(item instanceof ArmorItem armor)) {
                    continue;
                }
                ArmorMaterial material = armor.getMaterial().value();
                List<ArmorMaterial.Layer> layers = List.of(
                        new ArmorMaterial.Layer(ResourceLocation.parse(asset), "", true),
                        new ArmorMaterial.Layer(ResourceLocation.parse(asset), "_overlay", false));
                if (!material.layers().equals(layers)) {
                    ((ArmorMaterialAccessor) (Object) material).mnafix$setLayers(layers);
                    MnaFix.LOGGER.info("[mnafix] restored dyeable+overlay armor layers for {}",
                            asset);
                }
                return; // one item per material is enough; the material is shared
            }
            MnaFix.LOGGER.warn("[mnafix] mage armor fix skipped for {}: no armor item found",
                    asset);
        }
    }

    @EventBusSubscriber(modid = MnaFix.MODID, value = Dist.CLIENT)
    public static final class Client {
        private Client() {
        }

        @SubscribeEvent
        public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
            IClientItemExtensions extensions = new IClientItemExtensions() {
                @Override
                public int getDefaultDyeColor(ItemStack stack) {
                    return dyeColor(stack);
                }
            };
            for (Item item : items()) {
                event.registerItem(extensions, item);
            }
        }

        @SubscribeEvent
        public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
            for (Item item : items()) {
                event.register((stack, tintIndex) -> tintIndex == 0 ? dyeColor(stack) : -1,
                        item);
            }
        }
    }
}

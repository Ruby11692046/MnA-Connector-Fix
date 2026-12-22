package dev.mnafix.mixin;

import com.mna.api.items.ManaBatteryItem;
import com.mna.items.relic.AstroBlade;
import com.mna.items.relic.RunicMalus;
import com.mna.items.ritual.PractitionersPouch;
import com.mna.items.runes.BookOfMarks;
import com.mna.items.sorcery.Grimoire;
import com.mna.items.sorcery.MagicStaff;
import com.mna.items.sorcery.PhylacteryStaff;
import com.mna.items.sorcery.SpellBook;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tooltip double-bridge fix (client-only).
 *
 * <p>LC generates a 1.21.1 {@code appendHoverText(stack, TooltipContext,
 * list, flag)} bridge on every legacy class that overrode the 1.20.1
 * {@code appendHoverText(stack, Level, list, flag)}. The generated bridge
 * body is {@code super.appendHoverText(new)} then
 * {@code this.appendHoverText(old)} (virtual). When an ancestor class
 * also overrode the old method, the ancestor bridge's virtual old-call
 * already dispatches to the most-derived override (which chains to the
 * ancestor old body via {@code super}), and then the derived bridge calls
 * the old method a second time -- every tooltip line is added twice
 * (observed fix147: bangle "hold Ctrl + right-click" line twice; upstream
 * 1.20.1 adds it once, in {@code IItemWithGui}).
 *
 * <p>Affected hierarchies (bytecode scan of the translated jar: 56 bridge
 * classes, 9 whose ancestor chain also has a bridge): MagicStaff
 * (bangle/staves), SpellBook, Grimoire, ManaBatteryItem, AstroBlade,
 * RunicMalus, PractitionersPouch, BookOfMarks, PhylacteryStaff.
 *
 * <p>Fix: take over the generated new-signature bridge on those 9 classes
 * and call the legacy old-signature method exactly once (virtual, so the
 * most-derived override and its {@code super} chain run as in 1.20.1).
 * The old method is invoked reflectively because the 1.20.1 signature is
 * not declared on any 1.21.1 type. Level comes from the tooltip context,
 * matching LC's own {@code BridgeHelpers.tooltipLevel}.
 */
@Mixin(value = {
        MagicStaff.class,
        SpellBook.class,
        Grimoire.class,
        ManaBatteryItem.class,
        AstroBlade.class,
        RunicMalus.class,
        PractitionersPouch.class,
        BookOfMarks.class,
        PhylacteryStaff.class
}, remap = false)
public abstract class TooltipDoubleBridgeMixin {

    @Inject(method = "appendHoverText(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/Item$TooltipContext;Ljava/util/List;Lnet/minecraft/world/item/TooltipFlag;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$appendHoverTextOnce(ItemStack stack, Item.TooltipContext context,
                                            List<Component> tooltip, TooltipFlag flag,
                                            CallbackInfo ci) {
        ci.cancel();
        Level level = context == null ? null : context.level();
        try {
            Method legacy = getClass().getMethod("appendHoverText",
                    ItemStack.class, Level.class, List.class, TooltipFlag.class);
            legacy.invoke(this, stack, level, tooltip, flag);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("mnafix tooltip bridge failed for " + getClass(), e);
        }
    }
}

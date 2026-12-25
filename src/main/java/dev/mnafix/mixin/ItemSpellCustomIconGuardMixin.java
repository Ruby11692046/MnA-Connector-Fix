package dev.mnafix.mixin;

import java.lang.reflect.Method;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * GuiSpellAdjust null audit follow-up (hub card
 * 0my27h8qa673x5t3u60435t4g0355): the adjust screen itself is
 * already guarded by {@code GuiSpellAdjustMixin} (init getPart
 * redirect + renderLabels), but the entry path dereferences the
 * stack tag first. {@code ItemSpell.use} calls
 * {@code getCustomIcon(stack)} before anything else, and upstream
 * {@code getCustomIcon} is {@code stack.getTag().contains("icon")}
 * with no null check, so a spell stack with no tag at all (plain
 * creative-tab stack, give without NBT) NPEs before the naming /
 * adjust screen can open. {@code setCustomIcon} has the same
 * shape ({@code stack.getTag().putInt(...)}).
 *
 * <p>Fix: when the legacy tag is absent, {@code getCustomIcon}
 * returns -1 (the upstream "no custom icon" value, which routes
 * {@code use} into the naming screen exactly like a tag without
 * an icon entry), and {@code setCustomIcon} first creates the tag
 * through the legacy get-or-create accessor so the upstream write
 * lands instead of NPEing. Stacks that already carry a tag take
 * the original path unchanged.
 *
 * <p>The legacy {@code getTag}/{@code getOrCreateTag} accessors do
 * not exist on 1.21.1 Mojang {@code ItemStack}; they are provided
 * by the Legacy Connector bridge under Mojang or SRG names, so
 * they are resolved reflectively. If neither name resolves, the
 * original method runs untouched (bridge behaviour unchanged).
 */
@Mixin(targets = "com.mna.items.sorcery.ItemSpell", remap = false)
public abstract class ItemSpellCustomIconGuardMixin {

    @Unique
    private static Object mnafix$legacyTag(ItemStack stack) {
        for (String name : new String[] {"getTag", "m_41784_"}) {
            try {
                Method m = stack.getClass().getMethod(name);
                return m.invoke(stack);
            } catch (NoSuchMethodException e) {
                // Try the next mapping name.
            } catch (Throwable e) {
                return null;
            }
        }
        // No legacy accessor at all: signal "unknown" with a
        // non-null sentinel so callers fall through to upstream.
        return ItemSpellCustomIconGuardMixin.class;
    }

    @Inject(method = "getCustomIcon(Lnet/minecraft/world/item/ItemStack;)I",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$getCustomIconGuard(
            ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (stack == null || mnafix$legacyTag(stack) == null) {
            cir.setReturnValue(-1);
        }
    }

    @Inject(method = "setCustomIcon(Lnet/minecraft/world/item/ItemStack;I)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$setCustomIconGuard(
            ItemStack stack, int icon, CallbackInfo ci) {
        if (stack == null) {
            ci.cancel();
            return;
        }
        if (mnafix$legacyTag(stack) == null) {
            boolean created = false;
            for (String name : new String[] {"getOrCreateTag", "m_41783_"}) {
                try {
                    Method m = stack.getClass().getMethod(name);
                    created = m.invoke(stack) != null;
                    break;
                } catch (NoSuchMethodException e) {
                    // Try the next mapping name.
                } catch (Throwable e) {
                    break;
                }
            }
            if (!created) {
                // Cannot create the tag: skip the write rather
                // than NPE inside upstream.
                ci.cancel();
            }
        }
    }
}

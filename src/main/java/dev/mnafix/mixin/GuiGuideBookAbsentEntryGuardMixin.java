package dev.mnafix.mixin;

import com.mna.guide.GuidebookEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Deleted breadcrumb entry: getEntry(id) is null but setCurrentEntry
 *  called setRead() on it before the null-guarded setup paths. */
@Mixin(targets = "com.mna.gui.item.GuiGuideBook", remap = false)
public abstract class GuiGuideBookAbsentEntryGuardMixin {
    @Redirect(method = "setCurrentEntry(Ljava/lang/String;Z)V",
            at = @At(value = "INVOKE",
                    target = "Lcom/mna/guide/GuidebookEntry;setRead()V"),
            remap = false)
    private void mnafix$setReadIfPresent(GuidebookEntry entry) {
        if (entry != null) entry.setRead();
    }
}

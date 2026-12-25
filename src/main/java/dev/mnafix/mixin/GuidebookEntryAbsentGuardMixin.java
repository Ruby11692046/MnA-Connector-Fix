package dev.mnafix.mixin;

import com.mna.guide.interfaces.IEntrySection;
import com.mna.guide.sections.TitleSection;
import net.minecraft.core.NonNullList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Title-less / empty-sections entries: getFirstTitle used
 *  findFirst().get() before the constructor's missing-title check could
 *  mark the entry invalid; parseSections ended with get(size-1) which is
 *  get(-1) when every section was invalid. */
@Mixin(targets = "com.mna.guide.GuidebookEntry", remap = false)
public abstract class GuidebookEntryAbsentGuardMixin {
    @Shadow(remap = false) private NonNullList<IEntrySection> sections;

    /** @author mnafix @reason absent title must yield null so the
     *  constructor logs and marks the entry invalid instead of throwing */
    @Overwrite(remap = false)
    public String getFirstTitle() {
        for (IEntrySection s : sections) {
            if (s instanceof TitleSection t) return t.getText();
        }
        return null;
    }

    @Redirect(method = "parseSections(Lcom/google/gson/JsonObject;)Z",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/core/NonNullList;get(I)Ljava/lang/Object;"),
            remap = false)
    private Object mnafix$sectionOrDummy(NonNullList<?> list, int index) {
        if (index < 0 || index >= list.size()) {
            // Only setPadding(0) / instanceof TitleSection follow; a plain
            // TextSection satisfies both without side effects.
            return new com.mna.guide.sections.TextSection();
        }
        return list.get(index);
    }
}

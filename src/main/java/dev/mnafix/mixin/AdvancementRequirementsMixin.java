package dev.mnafix.mixin;

import com.mojang.serialization.DataResult;
import java.util.Set;
import net.minecraft.advancements.AdvancementRequirements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iteration 16 (0.14.0): 77 of M&A's 88 advancements ship
 * {@code "requirements": []}. In 1.20.1 an empty requirements list
 * means "all criteria required" (Advancement.Builder defaulted it);
 * 1.21.1 validate() rejects it ("requirements did not exactly match
 * specified criteria. Missing: [...]"), so on the LC 0.5.6 release
 * those advancements silently fail to load (client advancement tree
 * drops from 1349 to 18 with Magichem present; Magichem's
 * advancement display queries then spam AdvancementHolder SoftLink
 * failures). LC nightly.328 converts them away; the release does
 * not. Restore the 1.20.1 semantics: empty requirements validate as
 * allOf(criteria). Non-empty requirements are untouched.
 */
@Mixin(value = AdvancementRequirements.class, remap = false)
public abstract class AdvancementRequirementsMixin {

    @Inject(method = "validate", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$emptyRequirementsMeanAll(
            Set<String> criteria,
            CallbackInfoReturnable<DataResult<AdvancementRequirements>> cir) {
        if (((AdvancementRequirements) (Object) this).isEmpty() && !criteria.isEmpty()) {
            cir.setReturnValue(DataResult.success(AdvancementRequirements.allOf(criteria)));
        }
    }
}

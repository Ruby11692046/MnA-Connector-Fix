package dev.mnafix.mixin;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRequirements;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Iteration 19 (0.14.2): the Iteration 16 fix only made empty
 * {@code "requirements": []} advancements LOAD (validate() returned
 * allOf(criteria)), but 1.21.1's {@code Advancement.validate} lambda
 * discards the validated requirements and keeps the original empty
 * list, and {@code AdvancementRequirements.test()} returns false for
 * an empty list. Result: all 77 M&A advancements with empty
 * requirements could never complete, so tier progression was fully
 * blocked on the LC 0.5.6 release config (found by the Tier1
 * playthrough: obtain_* inventory triggers never granted).
 * Restore the 1.20.1 semantics for real: an Advancement constructed
 * with empty requirements and non-empty criteria gets
 * allOf(criteria) as its requirements. Non-empty requirements are
 * untouched. This runs in the constructor, before codec validation,
 * so validate() then passes naturally; the validate() mixin stays
 * as a belt-and-braces parse guard.
 */
@Mixin(value = Advancement.class, remap = false)
public abstract class AdvancementMixin {

    @Shadow(remap = false)
    @Final
    @Mutable
    private AdvancementRequirements requirements;

    @Shadow(remap = false)
    public abstract java.util.Map<String, net.minecraft.advancements.Criterion<?>> criteria();

    @Inject(method = "<init>(Ljava/util/Optional;Ljava/util/Optional;"
            + "Lnet/minecraft/advancements/AdvancementRewards;Ljava/util/Map;"
            + "Lnet/minecraft/advancements/AdvancementRequirements;ZLjava/util/Optional;)V",
            at = @At("RETURN"), remap = false)
    private void mnafix$emptyRequirementsMeanAll(CallbackInfo ci) {
        if (this.requirements.isEmpty() && !this.criteria().isEmpty()) {
            this.requirements = AdvancementRequirements.allOf(this.criteria().keySet());
            dev.mnafix.StartupDiagnostics.noteAdvancementRepaired();
        }
    }
}

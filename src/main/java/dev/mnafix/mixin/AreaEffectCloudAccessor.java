package dev.mnafix.mixin;

import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.item.alchemy.PotionContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Iteration 6 (0.6.0): read access to {@code AreaEffectCloud}'s
 * private {@code potionContents} field.
 *
 * <p>1.20.1's cloud carried its effects in the public {@code effects}
 * list field; 1.21.1 moved them into this {@code PotionContents}
 * component, with no public getter ({@code getAllEffects()} on the
 * contents is the 1.21.1 read). The field is declared on
 * {@code AreaEffectCloud} itself, so {@code @Accessor} resolves here
 * -- unlike Iteration 4's {@code @Accessor} failures, which were for
 * members of the mixin target's superclass.
 */
@Mixin(value = AreaEffectCloud.class, remap = false)
public interface AreaEffectCloudAccessor {
    @Accessor(value = "potionContents", remap = false)
    PotionContents mnafix$getPotionContents();
}

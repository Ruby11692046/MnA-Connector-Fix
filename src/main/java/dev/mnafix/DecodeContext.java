package dev.mnafix;

import net.minecraft.resources.ResourceLocation;

/**
 * Shared decode state for the manaweave id repair.
 *
 * <p>Kept in a plain class (not a mixin): Mixin forbids non-private static
 * fields in mixin classes, so the ThreadLocal cannot live in
 * {@code RecipeManagerApplyMixin} itself. Set by the locals-capture hook in
 * {@code RecipeManager.apply} for each recipe decode and cleared when
 * {@code apply} returns; read by the RecognitionEngine /
 * ManaweavingPatternSerializer mixins while a decode is in progress on the
 * same thread.
 */
public final class DecodeContext {

    private DecodeContext() {
    }

    /** Real recipe id of the recipe currently being decoded on this thread. */
    public static final ThreadLocal<ResourceLocation> CURRENT_RECIPE_ID = new ThreadLocal<>();
}

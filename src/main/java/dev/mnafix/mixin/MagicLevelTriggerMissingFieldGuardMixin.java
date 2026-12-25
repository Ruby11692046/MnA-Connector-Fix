package dev.mnafix.mixin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Hub card 0my2ne0oz294n5w1p183c5e2u0p3g: MagicLevelTrigger
 * .createInstance reads the required {@code minLevel} condition
 * with {@code json.get("minLevel").getAsInt()} and no has()
 * guard, so a datapack advancement omitting it throws NPE during
 * advancement loading. Bundled advancements all carry the field.
 *
 * <p>Fix: redirect the {@code JsonObject.get} read inside
 * {@code createInstance}; a missing {@code minLevel} resolves to
 * {@link Integer#MAX_VALUE}, a level no player reaches, so the
 * criterion instance loads and never fires instead of failing the
 * advancement load. Present values pass through unchanged.
 *
 * <p>Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(targets = "com.mna.advancements.triggers.MagicLevelTrigger",
        remap = false)
public abstract class MagicLevelTriggerMissingFieldGuardMixin {

    @Redirect(method = "createInstance",
            at = @At(value = "INVOKE",
                    target = "Lcom/google/gson/JsonObject;"
                            + "get(Ljava/lang/String;)"
                            + "Lcom/google/gson/JsonElement;"),
            remap = false)
    private JsonElement mnafix$guardMinLevel(
            JsonObject json, String key) {
        JsonElement value = json.get(key);
        if ((value == null || value.isJsonNull()) && "minLevel".equals(key)) {
            return new JsonPrimitive(Integer.MAX_VALUE);
        }
        return value;
    }
}

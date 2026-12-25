package dev.mnafix.mixin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Hub card 0my2ne0oz294n5w1p183c5e2u0p3g: TierTrigger
 * .createInstance reads the required {@code tier} condition with
 * {@code json.get("tier").getAsInt()} and no has() guard, so a
 * datapack advancement omitting it throws NPE during advancement
 * loading. Bundled advancements all carry the field.
 *
 * <p>Fix: redirect the {@code JsonObject.get} read inside
 * {@code createInstance}; a missing {@code tier} resolves to
 * {@link Integer#MAX_VALUE}, a tier no player reaches, so the
 * criterion instance loads and never fires instead of failing the
 * advancement load. Present values pass through unchanged.
 *
 * <p>Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(targets = "com.mna.advancements.triggers.TierTrigger",
        remap = false)
public abstract class TierTriggerMissingFieldGuardMixin {

    @Redirect(method = "createInstance",
            at = @At(value = "INVOKE",
                    target = "Lcom/google/gson/JsonObject;"
                            + "get(Ljava/lang/String;)"
                            + "Lcom/google/gson/JsonElement;"),
            remap = false)
    private JsonElement mnafix$guardTier(
            JsonObject json, String key) {
        JsonElement value = json.get(key);
        if ((value == null || value.isJsonNull()) && "tier".equals(key)) {
            return new JsonPrimitive(Integer.MAX_VALUE);
        }
        return value;
    }
}

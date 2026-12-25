package dev.mnafix.mixin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Hub card 0my2ne0oz294n5w1p183c5e2u0p3g: DefeatBossTrigger
 * .createInstance reads the required {@code entityType} condition
 * with {@code json.get("entityType").getAsString()} and no has()
 * guard, so a datapack advancement omitting it throws NPE during
 * advancement loading. Bundled advancements all carry the field.
 *
 * <p>Fix: redirect the {@code JsonObject.get} reads inside
 * {@code createInstance}; a missing {@code entityType} resolves to
 * a syntactically valid id no entity type is registered under, so
 * the criterion instance loads and simply never matches (same
 * never-fire outcome as an unregistered entity type). Present
 * values, including the optional {@code count}, pass through
 * unchanged.
 *
 * <p>Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(targets = "com.mna.advancements.triggers.DefeatBossTrigger",
        remap = false)
public abstract class DefeatBossTriggerMissingFieldGuardMixin {

    @Redirect(method = "createInstance",
            at = @At(value = "INVOKE",
                    target = "Lcom/google/gson/JsonObject;"
                            + "get(Ljava/lang/String;)"
                            + "Lcom/google/gson/JsonElement;"),
            remap = false)
    private JsonElement mnafix$guardEntityType(
            JsonObject json, String key) {
        JsonElement value = json.get(key);
        if ((value == null || value.isJsonNull()) && "entityType".equals(key)) {
            return new JsonPrimitive("mnafix:missing_entity_type");
        }
        return value;
    }
}

package dev.mnafix.mixin;

import com.mna.advancements.predicates.RequiredConstructPartPredicate;
import com.mna.api.entities.construct.ConstructSlot;
import com.mna.api.entities.construct.IConstructConstruction;
import com.mna.api.entities.construct.ItemConstructPart;
import java.util.ArrayList;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Guards RequiredConstructPartPredicate.matches against empty construct
 * slots. The original lambdas call
 * {@code construction.getPart(slot).get()} unconditionally, and
 * ConstructConstruction.getPart returns Optional.empty() for an
 * unequipped slot, so a datapack/addon advancement using
 * {@code mna:summon_construct} with {@code construction.partRequirements}
 * throws NoSuchElementException when the named slot (or, with no slot
 * named, the first empty slot in scan order) is empty. The same line
 * also dereferences the registry key of the part item, which is null
 * for an unregistered part. Bundled advancements never use
 * partRequirements, so this only fires through datapack data.
 *
 * Semantics are otherwise the original's: empty partIDs never match;
 * a named slot matches iff the equipped part's item id is in partIDs;
 * with no slot named, any slot may match. An empty slot or an
 * unregistered part item is simply a non-match (false) instead of an
 * exception. The item id is read via getResourceKey, not
 * BuiltInRegistries.ITEM.getKey, because the defaulted item registry
 * returns minecraft:air for unregistered items.
 *
 * Register in the common "mixins" list of
 * legacyconnector.mnafix.mixins.json (server-side trigger path; not
 * client-only).
 */
@Mixin(value = RequiredConstructPartPredicate.class, remap = false)
public abstract class RequiredConstructPartPredicateGuardMixin {

    @Shadow(remap = false)
    private ArrayList<ResourceLocation> partIDs;

    @Shadow(remap = false)
    private ConstructSlot slot;

    @Inject(method = "matches(Lcom/mna/api/entities/construct/IConstructConstruction;)Z",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$emptySlotIsNonMatch(IConstructConstruction construction,
                                            CallbackInfoReturnable<Boolean> cir) {
        if (this.partIDs == null || this.partIDs.isEmpty() || construction == null) {
            cir.setReturnValue(false);
            return;
        }
        if (this.slot != null) {
            cir.setReturnValue(this.partIDs.stream()
                    .anyMatch(id -> mnafix$partMatches(construction, this.slot, id)));
            return;
        }
        for (ConstructSlot candidate : ConstructSlot.values()) {
            if (this.partIDs.stream()
                    .anyMatch(id -> mnafix$partMatches(construction, candidate, id))) {
                cir.setReturnValue(true);
                return;
            }
        }
        cir.setReturnValue(false);
    }

    @Unique
    private static boolean mnafix$partMatches(IConstructConstruction construction,
                                              ConstructSlot slot, ResourceLocation partId) {
        Optional<ItemConstructPart> part = construction.getPart(slot);
        if (part == null || part.isEmpty()) {
            return false;
        }
        Item item = part.get();
        if (item == null) {
            return false;
        }
        ResourceLocation key = BuiltInRegistries.ITEM.getResourceKey(item)
                .map(ResourceKey::location)
                .orElse(null);
        return key != null && key.equals(partId);
    }
}

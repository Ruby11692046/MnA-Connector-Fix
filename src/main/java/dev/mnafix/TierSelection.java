package dev.mnafix;

import java.util.List;
import java.util.Set;

/**
 * Pure tier-choice logic for {@code ITieredItem.resolveTier}, kept free of
 * Minecraft types so it can be unit tested with plain javac.
 *
 * <p>Why this exists: MnA 3.1.11 {@code ITieredItem.resolveTier} collects
 * every recipe whose result is the item, then sorts with a comparator that
 * returns 0 whenever either side is not an {@code IMARecipe}. That comparator
 * is not transitive, so the sorted order (and therefore the "lowest" tier it
 * picks with {@code findFirst}) is arbitrary once non-MnA recipes are mixed
 * in, and TimSort can throw "Comparison method violates its general
 * contract" on larger lists. MagiChem makes this much more likely: it adds
 * thousands of recipes, including distillation/fabrication formulations for
 * hundreds of MnA items. Those recipes implement {@code IMARecipe} and report
 * a tier derived from their wisdom value ({@code min(5, wisdom + 1)}), so a
 * wisdom-0 formulation reports tier 1 and a never-fabricatable wisdom-6
 * formulation reports tier 5. Counting them makes the displayed
 * "Requires Tier X" wrong even with a correct minimum.
 *
 * <p>Rule used here (v3, explicit allowlist): only recipes that actually
 * gate obtaining the item by an explicit per-recipe tier count. That is the
 * MnA crafting serializers whose JSON carries a {@code tier} and whose result
 * is the crafted item (manaweaving, eldrin altar, runeforging, runescribing,
 * arcane furnace, crushing, and the spell-part component/shape/modifier
 * recipes), plus MagiChem's Nexus-gated Sublimation and Exaltation.
 * MagiChem Research is excluded: its serializer is not registered in the
 * MagiChem source snapshot checked and no crafting path consumes it, so it
 * does not gate anything today. Likewise
 * {@code magichem:sublimation_ritual} is excluded: it reports a fixed tier 1
 * with no tier comparison on its execution path. This matches MagiChem's
 * own {@code MnATierHelper.setsTier} allowlist. Re-check both exclusions
 * against the target MagiChem jar once its version is pinned; if Research
 * is registered there, reopen the allowlist decision. Deliberately
 * excluded even though they are {@code mna:} serializers: {@code mna:ritual}
 * when its result is the fixed metal ritual rune representation (counting
 * those drags that rune to the lowest ritual tier). Rituals that actually
 * create an item ({@code createsItem}, e.g. the mote rituals at tier 2) do
 * count, because that tier really gates obtaining the created item; this
 * refinement was added in v3 after reading RitualRecipe.getResultItem in
 * the MnA 3.1.11 jar (createdItem if set, otherwise the rune),
 * {@code mna:transmutation} (representation item, no tier field), and the
 * serializers whose result is empty or a vanilla representation item
 * (progression-condition, manaweaving-pattern, manaweave-cache-effect,
 * eldrin-fume, multiblock). MagiChem's other processes report a fixed
 * device/process tier (anointing 1, conjuration 2, illumination 3, ...) or a
 * wisdom-derived tier (distillation/fabrication); counting those would
 * flatten item tiers to the process tier, so they are excluded.
 *
 * <p>Matching is by serializer id string, with a recipe class-name fallback
 * (including superclasses) in case Legacy Connector's translation registers
 * a wrapped serializer under a different id. No MagiChem classes are
 * referenced at compile time.
 */
public final class TierSelection {

    public static final int TIER_NO_RECIPE = -2;

    private static final Set<String> TIER_SERIALIZERS = Set.of(
            "mna:manaweaving-recipe",
            "mna:eldrin-altar",
            "mna:runeforging",
            "mna:runescribing",
            "mna:arcane-furnace",
            "mna:crushing",
            "mna:component",
            "mna:shape",
            "mna:modifier",
            "magichem:sublimation",
            "magichem:exaltation");

    private static final Set<String> TIER_RECIPE_CLASSES = Set.of(
            "com.mna.recipes.manaweaving.ManaweavingRecipe",
            "com.mna.recipes.eldrin.EldrinAltarRecipe",
            "com.mna.recipes.runeforging.RuneforgingRecipe",
            "com.mna.recipes.runeforging.RunescribingRecipe",
            "com.mna.recipes.arcanefurnace.ArcaneFurnaceRecipe",
            "com.mna.recipes.crush.CrushingRecipe",
            "com.mna.recipes.spells.ComponentRecipe",
            "com.mna.recipes.spells.ShapeRecipe",
            "com.mna.recipes.spells.ModifierRecipe",
            "com.aranaira.magichem.recipe.SublimationRecipe",
            "com.aranaira.magichem.recipe.ExaltationRecipe");

    /**
     * One recipe that produces the item, reduced to what tier choice needs.
     *
     * @param serializerId registry id of the recipe serializer, or null
     * @param classNames   recipe class name followed by its superclass names
     * @param maRecipe     whether the recipe implements {@code IMARecipe}
     * @param tier         the recipe's reported tier
     * @param resultItemId registry id of the recipe result item, or null
     */
    public record Candidate(String serializerId, List<String> classNames, boolean maRecipe, int tier,
                            String resultItemId) {

        /** Convenience for tests and callers without class information. */
        public Candidate(String serializerId, boolean maRecipe, int tier) {
            this(serializerId, List.of(), maRecipe, tier, null);
        }

        public Candidate(String serializerId, List<String> classNames, boolean maRecipe, int tier) {
            this(serializerId, classNames, maRecipe, tier, null);
        }
    }

    /** Representation result of rituals that create no item. */
    public static final String RITUAL_REPRESENTATION_ITEM = "mna:rune_ritual_metal";

    private TierSelection() {
    }

    public static boolean setsTier(Candidate candidate) {
        if (!candidate.maRecipe() || candidate.tier() <= 0) {
            return false;
        }
        String id = candidate.serializerId();
        if (id != null && TIER_SERIALIZERS.contains(id)) {
            return true;
        }
        // Rituals that create the item gate it by their tier; rituals whose
        // result is only the representation rune do not. Unknown result id
        // stays excluded (conservative, matches v2 behaviour).
        boolean ritual = "mna:ritual".equals(id)
                || candidate.classNames().contains("com.mna.recipes.rituals.RitualRecipe");
        if (ritual) {
            return candidate.resultItemId() != null
                    && !RITUAL_REPRESENTATION_ITEM.equals(candidate.resultItemId());
        }
        for (String className : candidate.classNames()) {
            if (TIER_RECIPE_CLASSES.contains(className)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @param candidates every recipe whose result is the item (after the
     *                   enchantment filter, matching the original code)
     * @return -2 when there are no recipes at all ("Unknown Tier"), 0 when
     *         recipes exist but none of them sets a tier ("No Tier
     *         Requirement"), otherwise the lowest tier that sets one
     */
    public static int choose(List<Candidate> candidates) {
        if (candidates.isEmpty()) {
            return TIER_NO_RECIPE;
        }
        int lowest = Integer.MAX_VALUE;
        for (Candidate candidate : candidates) {
            if (setsTier(candidate)) {
                lowest = Math.min(lowest, candidate.tier());
            }
        }
        return lowest == Integer.MAX_VALUE ? 0 : lowest;
    }
}

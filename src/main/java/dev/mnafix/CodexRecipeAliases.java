package dev.mnafix;

import net.minecraft.resources.ResourceLocation;

import java.util.Map;

/**
 * Runtime aliases for Codex (guide book) related_recipes references whose
 * ids do not exist as recipe ids in Mana and Artifice 3.1.11.
 *
 * <p>Static audit (2026-12-12, sister-b): en_us guide related_recipes
 * flatten to 1161 refs; 24 mna refs (16 distinct) have no recipe file
 * under the referenced id, and each has exactly one semantic candidate
 * recipe whose result/output matches the guide intent. The guide lookup
 * is exact-id only (RecipeManager byKey), absent ids are silently
 * skipped, so those entries render no tab or an empty page. The same
 * bad refs exist in ja_jp (23), ko_kr (21) and zh_cn (21), so a runtime
 * alias covers every locale without copying upstream guide JSON.
 *
 * <p>Exact-id-first: callers must only consult this table when the
 * exact id lookup came back empty, so a future upstream recipe that
 * legitimately registers one of these ids wins over the alias.
 */
public final class CodexRecipeAliases {

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("mna", path);
    }

    public static final Map<ResourceLocation, ResourceLocation> ALIASES = Map.ofEntries(
            Map.entry(id("runeforging/stone_pedestal"), id("stone_pedestal")),
            Map.entry(id("runeforging/stone_pedestal_with_sign"), id("stone_pedestal_with_sign")),
            Map.entry(id("ritual_focus_lesser"), id("manaweaving/ritual_focus_lesser")),
            Map.entry(id("ritual_focus_greater"), id("manaweaving/ritual_focus_greater")),
            Map.entry(id("rune_pattern_blank"), id("arcanefurnace/rune_pattern_blank")),
            Map.entry(id("animus_dust"), id("manaweaving/animus_dust")),
            Map.entry(id("runescribing/constructs/runescribe_defense"), id("runescribing/runescribe_defense")),
            Map.entry(id("runeforging/constructs/runeforge_defense"), id("runeforging/runeforge_defense")),
            Map.entry(id("manaweaving/constructs/diamond/diamond_torso_mana"),
                    id("eldrin_altar/construct/diamond/diamond_torso_mana")),
            Map.entry(id("manaweaving/constructs/obsidian/obsidian_torso_mana"),
                    id("eldrin_altar/construct/obsidian/obsidian_torso_mana")),
            Map.entry(id("manaweaving/constructs/diamond/diamond_torso_basic"),
                    id("eldrin_altar/construct/diamond/diamond_torso_basic")),
            Map.entry(id("manaweaving/constructs/obsidian/obsidian_torso_basic"),
                    id("eldrin_altar/construct/obsidian/obsidian_torso_basic")),
            Map.entry(id("manaweaving/constructs/stone/bone_torso_armor"),
                    id("manaweaving/constructs/bone/bone_torso_armor")),
            Map.entry(id("manaweaving/constructs/stone/bone_head_smart"),
                    id("manaweaving/constructs/bone/bone_head_smart")),
            Map.entry(id("rune_marking_pair"), id("rune_of_marking_pair")),
            Map.entry(id("components/spectral_workbench"), id("components/spectral_crafting_table")));

    private CodexRecipeAliases() {
    }

    /** Returns the alias target for {@code ref}, or null if none. */
    public static ResourceLocation aliasFor(ResourceLocation ref) {
        return ref == null ? null : ALIASES.get(ref);
    }
}

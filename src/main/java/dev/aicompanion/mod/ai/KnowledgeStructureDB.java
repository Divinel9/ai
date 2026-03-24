package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class KnowledgeStructureDB {
    private static final Map<String, StructureInfo> STRUCTURES = new HashMap<>();

    static {
        add("village", new StructureInfo("village", List.of("wheat", "potato", "carrot", "iron_ingot", "emerald"), List.of("villager", "iron_golem", "cat"), "plains, desert, taiga, savanna, snowy_plains", "Trading hub with various professions"));
        add("desert_temple", new StructureInfo("desert_temple", List.of("diamond", "emerald", "gold_ingot", "iron_ingot", "enchanted_book"), List.of("husk"), "desert", "TNT trap at bottom, 4 chests"));
        add("jungle_temple", new StructureInfo("jungle_temple", List.of("diamond", "emerald", "gold_ingot", "bone"), List.of(), "jungle", "Levers puzzle and tripwire trap"));
        add("ocean_monument", new StructureInfo("ocean_monument", List.of("gold_block", "sponge", "prismarine"), List.of("guardian", "elder_guardian"), "deep_ocean", "Mining fatigue from elder guardian, underwater"));
        add("woodland_mansion", new StructureInfo("woodland_mansion", List.of("diamond", "enchanted_book", "totem_of_undying"), List.of("vindicator", "evoker"), "dark_forest", "Large structure, hidden rooms"));
        add("nether_fortress", new StructureInfo("nether_fortress", List.of("blaze_rod", "nether_wart", "wither_skeleton_skull"), List.of("blaze", "wither_skeleton", "magma_cube"), "nether_wastes", "Required for blaze rods and wither skulls"));
        add("bastion_remnant", new StructureInfo("bastion_remnant", List.of("gold_block", "netherite_scrap", "ancient_debris", "snout_banner_pattern"), List.of("piglin", "piglin_brute", "hoglin"), "nether", "Dangerous piglin brutes, good loot"));
        add("end_city", new StructureInfo("end_city", List.of("diamond", "enchanted_armor", "elytra", "shulker_shell"), List.of("shulker"), "the_end", "Elytra found in end ships"));
        add("stronghold", new StructureInfo("stronghold", List.of("enchanted_book", "iron_ingot", "ender_pearl"), List.of("silverfish"), "underground", "Contains end portal, found with ender eyes"));
        add("ancient_city", new StructureInfo("ancient_city", List.of("sculk", "echo_shard", "disc_fragment", "enchanted_book", "swift_sneak"), List.of("warden"), "deep_dark", "Extremely dangerous, stealth required"));
        add("shipwreck", new StructureInfo("shipwreck", List.of("iron_ingot", "gold_ingot", "emerald", "buried_treasure_map"), List.of("drowned"), "ocean", "Up to 3 chests, supply/treasure/map"));
        add("mineshaft", new StructureInfo("mineshaft", List.of("iron_ore", "gold_ore", "diamond_ore", "rail", "minecart_with_chest"), List.of("cave_spider"), "underground", "Cave spider spawners, ore exposure"));
        add("ruined_portal", new StructureInfo("ruined_portal", List.of("gold_block", "obsidian", "enchanted_golden_items"), List.of(), "any", "Partially built nether portal with chest"));
        add("pillager_outpost", new StructureInfo("pillager_outpost", List.of("crossbow", "iron_ingot", "enchanted_book"), List.of("pillager"), "plains, desert, taiga, savanna", "Raid captain for Bad Omen effect"));
        add("witch_hut", new StructureInfo("witch_hut", List.of("crafting_table", "cauldron", "flower_pot"), List.of("witch", "cat"), "swamp", "Witch farm potential"));
    }

    public Optional<StructureInfo> lookup(String structureName) {
        try {
            return Optional.ofNullable(STRUCTURES.get(structureName.toLowerCase(Locale.ROOT)));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeStructureDB.lookup failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public List<StructureInfo> getByLoot(String lootItem) {
        try {
            String lower = lootItem.toLowerCase(Locale.ROOT);
            List<StructureInfo> results = new ArrayList<>();
            for (StructureInfo structure : STRUCTURES.values()) {
                for (String loot : structure.lootItems()) {
                    if (loot.contains(lower)) {
                        results.add(structure);
                        break;
                    }
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeStructureDB.getByLoot failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<StructureInfo> getByBiome(String biome) {
        try {
            String lower = biome.toLowerCase(Locale.ROOT);
            List<StructureInfo> results = new ArrayList<>();
            for (StructureInfo structure : STRUCTURES.values()) {
                if (structure.biomes().toLowerCase(Locale.ROOT).contains(lower)) {
                    results.add(structure);
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeStructureDB.getByBiome failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<String> search(String query) {
        try {
            String lower = query.toLowerCase(Locale.ROOT);
            List<String> results = new ArrayList<>();
            for (StructureInfo s : STRUCTURES.values()) {
                if (s.name().contains(lower) || s.layoutHints().toLowerCase(Locale.ROOT).contains(lower)
                        || s.biomes().toLowerCase(Locale.ROOT).contains(lower)) {
                    results.add("Structure: " + s.name() + " (" + s.biomes() + ") - Loot: "
                        + String.join(", ", s.lootItems()) + " | " + s.layoutHints());
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeStructureDB.search failed: {}", e.getMessage());
            return List.of();
        }
    }

    public int structureCount() {
        return STRUCTURES.size();
    }

    private static void add(String key, StructureInfo info) {
        STRUCTURES.put(key, info);
    }

    public record StructureInfo(String name, List<String> lootItems, List<String> mobs, String biomes, String layoutHints) {}
}

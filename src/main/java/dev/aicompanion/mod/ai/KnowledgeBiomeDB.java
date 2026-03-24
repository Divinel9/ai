package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class KnowledgeBiomeDB {
    private static final Map<String, BiomeInfo> BIOMES = new HashMap<>();

    static {
        add("plains", new BiomeInfo("plains", List.of("wheat", "grass"), List.of("cow", "horse", "sheep", "pig"), 0.8, "village", false));
        add("forest", new BiomeInfo("forest", List.of("oak_log", "birch_log", "apple"), List.of("wolf", "rabbit"), 0.7, "none", false));
        add("desert", new BiomeInfo("desert", List.of("sand", "cactus", "dead_bush"), List.of("husk", "rabbit"), 2.0, "desert_temple, village", true));
        add("jungle", new BiomeInfo("jungle", List.of("jungle_log", "cocoa_beans", "melon"), List.of("parrot", "ocelot", "panda"), 0.95, "jungle_temple", false));
        add("taiga", new BiomeInfo("taiga", List.of("spruce_log", "sweet_berries", "fern"), List.of("wolf", "fox", "rabbit"), 0.25, "village", false));
        add("snowy_plains", new BiomeInfo("snowy_plains", List.of("snow", "ice"), List.of("polar_bear", "stray", "rabbit"), 0.0, "igloo", true));
        add("swamp", new BiomeInfo("swamp", List.of("lily_pad", "clay", "oak_log"), List.of("slime", "witch", "frog"), 0.8, "witch_hut", false));
        add("savanna", new BiomeInfo("savanna", List.of("acacia_log", "grass"), List.of("horse", "llama"), 1.2, "village", true));
        add("badlands", new BiomeInfo("badlands", List.of("gold_ore", "terracotta", "red_sand"), List.of(), 2.0, "abandoned_mineshaft", true));
        add("mushroom_fields", new BiomeInfo("mushroom_fields", List.of("mycelium", "mushroom"), List.of("mooshroom"), 0.9, "none", false));
        add("ocean", new BiomeInfo("ocean", List.of("kelp", "seagrass", "prismarine"), List.of("dolphin", "drowned", "cod", "squid"), 0.5, "ocean_monument, shipwreck", false));
        add("deep_dark", new BiomeInfo("deep_dark", List.of("sculk", "sculk_catalyst"), List.of("warden"), 0.8, "ancient_city", false));
        add("nether_wastes", new BiomeInfo("nether_wastes", List.of("netherrack", "quartz_ore", "glowstone"), List.of("zombie_piglin", "ghast", "magma_cube"), 2.0, "nether_fortress", true));
        add("crimson_forest", new BiomeInfo("crimson_forest", List.of("crimson_stem", "shroomlight"), List.of("hoglin", "piglin"), 2.0, "none", false));
        add("warped_forest", new BiomeInfo("warped_forest", List.of("warped_stem", "shroomlight"), List.of("enderman"), 2.0, "none", false));
        add("soul_sand_valley", new BiomeInfo("soul_sand_valley", List.of("soul_sand", "soul_soil", "bone_block"), List.of("skeleton", "ghast"), 2.0, "nether_fossil", true));
        add("the_end", new BiomeInfo("the_end", List.of("end_stone", "chorus_fruit"), List.of("enderman", "shulker"), 0.5, "end_city", false));
    }

    public Optional<BiomeInfo> lookup(String biomeName) {
        try {
            return Optional.ofNullable(BIOMES.get(biomeName.toLowerCase(Locale.ROOT)));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeBiomeDB.lookup failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public List<BiomeInfo> getByResource(String resource) {
        try {
            String lower = resource.toLowerCase(Locale.ROOT);
            List<BiomeInfo> results = new ArrayList<>();
            for (BiomeInfo biome : BIOMES.values()) {
                for (String r : biome.resources()) {
                    if (r.contains(lower)) {
                        results.add(biome);
                        break;
                    }
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeBiomeDB.getByResource failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<BiomeInfo> getByMob(String mob) {
        try {
            String lower = mob.toLowerCase(Locale.ROOT);
            List<BiomeInfo> results = new ArrayList<>();
            for (BiomeInfo biome : BIOMES.values()) {
                for (String m : biome.mobs()) {
                    if (m.contains(lower)) {
                        results.add(biome);
                        break;
                    }
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeBiomeDB.getByMob failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<String> search(String query) {
        try {
            String lower = query.toLowerCase(Locale.ROOT);
            List<String> results = new ArrayList<>();
            for (BiomeInfo biome : BIOMES.values()) {
                if (biome.name().contains(lower) || biome.structures().toLowerCase(Locale.ROOT).contains(lower)) {
                    results.add("Biome: " + biome.name() + " (temp:" + biome.temperature()
                        + ") Resources: " + String.join(", ", biome.resources())
                        + " | Mobs: " + String.join(", ", biome.mobs())
                        + " | Structures: " + biome.structures());
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeBiomeDB.search failed: {}", e.getMessage());
            return List.of();
        }
    }

    public int biomeCount() {
        return BIOMES.size();
    }

    private static void add(String key, BiomeInfo info) {
        BIOMES.put(key, info);
    }

    public record BiomeInfo(String name, List<String> resources, List<String> mobs, double temperature, String structures, boolean dry) {}
}

package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class KnowledgeDimensionDB {
    private static final Map<String, DimensionInfo> DIMENSIONS = new HashMap<>();

    static {
        add("overworld", new DimensionInfo("overworld", "none",
            List.of("zombie", "skeleton", "creeper", "spider", "enderman", "witch", "phantom"),
            List.of("diamond", "iron", "gold", "coal", "copper", "emerald", "lapis", "redstone"),
            List.of("Darkness spawns hostile mobs", "Fall damage", "Drowning", "Lava pools below Y=0"),
            "Default dimension, day/night cycle, full biome variety"));
        add("the_nether", new DimensionInfo("the_nether", "Obsidian frame 4x5 + flint_and_steel",
            List.of("zombie_piglin", "ghast", "blaze", "wither_skeleton", "magma_cube", "hoglin", "piglin", "strider"),
            List.of("quartz", "gold_ore", "ancient_debris", "glowstone", "netherrack", "soul_sand", "blaze_rod"),
            List.of("Lava oceans", "No water placement", "Beds explode", "Ghast fireballs", "Fire everywhere"),
            "1 block = 8 overworld blocks, no day cycle, ceiling at Y=128"));
        add("the_end", new DimensionInfo("the_end", "End portal in stronghold + 12 ender eyes",
            List.of("enderman", "shulker", "ender_dragon"),
            List.of("end_stone", "chorus_fruit", "elytra", "shulker_shell", "dragon_egg"),
            List.of("Void below islands", "Enderman aggro from eye contact", "Dragon fight required first"),
            "Floating islands, no day cycle, dragon guards main island"));
    }

    public Optional<DimensionInfo> lookup(String dimensionName) {
        try {
            return Optional.ofNullable(DIMENSIONS.get(dimensionName.toLowerCase(Locale.ROOT)));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeDimensionDB.lookup failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public List<DimensionInfo> getByResource(String resource) {
        try {
            String lower = resource.toLowerCase(Locale.ROOT);
            List<DimensionInfo> results = new ArrayList<>();
            for (DimensionInfo dim : DIMENSIONS.values()) {
                for (String r : dim.resources()) {
                    if (r.contains(lower)) {
                        results.add(dim);
                        break;
                    }
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeDimensionDB.getByResource failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<DimensionInfo> getByMob(String mob) {
        try {
            String lower = mob.toLowerCase(Locale.ROOT);
            List<DimensionInfo> results = new ArrayList<>();
            for (DimensionInfo dim : DIMENSIONS.values()) {
                for (String m : dim.uniqueMobs()) {
                    if (m.contains(lower)) {
                        results.add(dim);
                        break;
                    }
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeDimensionDB.getByMob failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<String> getHazards(String dimensionName) {
        try {
            DimensionInfo dim = DIMENSIONS.get(dimensionName.toLowerCase(Locale.ROOT));
            if (dim == null) {
                return List.of();
            }
            return dim.hazards();
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeDimensionDB.getHazards failed: {}", e.getMessage());
            return List.of();
        }
    }

    public String getPortalRequirement(String dimensionName) {
        try {
            DimensionInfo dim = DIMENSIONS.get(dimensionName.toLowerCase(Locale.ROOT));
            return dim != null ? dim.portalRequirement() : "unknown";
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeDimensionDB.getPortalRequirement failed: {}", e.getMessage());
            return "unknown";
        }
    }

    public List<String> search(String query) {
        try {
            String lower = query.toLowerCase(Locale.ROOT);
            List<String> results = new ArrayList<>();
            for (DimensionInfo dim : DIMENSIONS.values()) {
                if (dim.name().contains(lower) || dim.description().toLowerCase(Locale.ROOT).contains(lower)) {
                    results.add("Dimension: " + dim.name()
                        + " | Portal: " + dim.portalRequirement()
                        + " | Resources: " + String.join(", ", dim.resources())
                        + " | Hazards: " + String.join(", ", dim.hazards())
                        + " | " + dim.description());
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeDimensionDB.search failed: {}", e.getMessage());
            return List.of();
        }
    }

    public int dimensionCount() {
        return DIMENSIONS.size();
    }

    private static void add(String key, DimensionInfo info) {
        DIMENSIONS.put(key, info);
    }

    public record DimensionInfo(String name, String portalRequirement, List<String> uniqueMobs, List<String> resources, List<String> hazards, String description) {}
}

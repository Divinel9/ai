package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;

import java.util.List;

/**
 * Adjust plans based on biome.
 * Desert = find water. Snow = find warmth. Ocean = build boat.
 */
public final class BiomeBasedPlanner {

    private static final int PLAN_INTERVAL = 400;

    private int cooldown;
    private String currentBiome = "unknown";
    private String currentPlan = "normal";
    private BiomeCategory category = BiomeCategory.TEMPERATE;

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) {
                this.cooldown--;
                return;
            }
            this.cooldown = PLAN_INTERVAL;

            String biome = detectBiome(companion);
            if (!biome.equals(this.currentBiome)) {
                this.currentBiome = biome;
                this.category = categorize(biome);
                this.currentPlan = planForCategory(this.category);
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "biome_plan:" + biome + ":" + this.currentPlan);
            }
        } catch (Exception e) {
            this.cooldown = PLAN_INTERVAL;
        }
    }

    public String evaluate(CompanionEntity companion) {
        try {
            String biome = detectBiome(companion);
            this.currentBiome = biome;
            this.category = categorize(biome);
            this.currentPlan = planForCategory(this.category);

            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "biome_plan:" + biome + ":" + this.currentPlan);
            return "biome_plan:" + this.currentPlan;
        } catch (Exception e) {
            return "biome_plan:error";
        }
    }

    private String detectBiome(CompanionEntity companion) {
        try {
            BlockPos pos = companion.getBlockPos();
            var biomeEntry = companion.getWorld().getBiome(pos);
            var biomeKey = biomeEntry.getKey();
            if (biomeKey.isPresent()) {
                return biomeKey.get().getValue().getPath();
            }
            return "unknown";
        } catch (Exception e) {
            return "unknown";
        }
    }

    private BiomeCategory categorize(String biome) {
        String lower = biome.toLowerCase();
        if (lower.contains("desert") || lower.contains("badlands") || lower.contains("mesa")) {
            return BiomeCategory.ARID;
        }
        if (lower.contains("snow") || lower.contains("ice") || lower.contains("frozen")
            || lower.contains("tundra") || lower.contains("taiga")) {
            return BiomeCategory.COLD;
        }
        if (lower.contains("ocean") || lower.contains("river") || lower.contains("beach")) {
            return BiomeCategory.AQUATIC;
        }
        if (lower.contains("jungle") || lower.contains("swamp") || lower.contains("mangrove")) {
            return BiomeCategory.TROPICAL;
        }
        if (lower.contains("mountain") || lower.contains("peak") || lower.contains("cliff")) {
            return BiomeCategory.MOUNTAINOUS;
        }
        if (lower.contains("cave") || lower.contains("deep_dark") || lower.contains("lush_caves")) {
            return BiomeCategory.UNDERGROUND;
        }
        return BiomeCategory.TEMPERATE;
    }

    private String planForCategory(BiomeCategory cat) {
        return switch (cat) {
            case ARID -> "find_water";
            case COLD -> "find_warmth";
            case AQUATIC -> "water_activities";
            case TROPICAL -> "jungle_harvest";
            case MOUNTAINOUS -> "careful_movement";
            case UNDERGROUND -> "cave_exploration";
            case TEMPERATE -> "normal";
        };
    }

    public List<String> getSuggestedActivities() {
        return switch (this.category) {
            case ARID -> List.of("find_water", "shelter_from_heat", "mine_sandstone", "find_cactus");
            case COLD -> List.of("build_shelter", "find_coal", "craft_leather_armor", "find_food");
            case AQUATIC -> List.of("build_boat", "fish", "gather_kelp", "find_shore");
            case TROPICAL -> List.of("harvest_jungle", "find_cocoa", "tame_parrot", "explore_temple");
            case MOUNTAINOUS -> List.of("mine_emeralds", "careful_descent", "find_goats", "build_path");
            case UNDERGROUND -> List.of("place_torches", "mine_ores", "watch_for_mobs", "find_exit");
            case TEMPERATE -> List.of("gather", "build", "farm", "explore");
        };
    }

    public String getCurrentBiome() {
        return this.currentBiome;
    }

    public String getCurrentPlan() {
        return this.currentPlan;
    }

    public BiomeCategory getCategory() {
        return this.category;
    }

    public enum BiomeCategory {
        ARID,
        COLD,
        AQUATIC,
        TROPICAL,
        MOUNTAINOUS,
        UNDERGROUND,
        TEMPERATE
    }
}

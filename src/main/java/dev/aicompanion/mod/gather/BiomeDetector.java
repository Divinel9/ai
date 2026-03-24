package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class BiomeDetector {
    private static final List<String> BIOME_PLAINS_MATERIALS = List.of("oak", "cobblestone", "dirt");
    private static final List<String> BIOME_DESERT_MATERIALS = List.of("sandstone", "cactus");
    private static final List<String> BIOME_TAIGA_MATERIALS = List.of("spruce", "cobblestone", "snow");
    private static final List<String> BIOME_JUNGLE_MATERIALS = List.of("jungle_log", "bamboo", "cocoa");
    private static final List<String> BIOME_NETHER_MATERIALS = List.of("blackstone", "basalt", "crimson_stem");
    private static final Map<String, List<String>> BIOME_MATERIALS = Map.of(
        "plains", BIOME_PLAINS_MATERIALS,
        "desert", BIOME_DESERT_MATERIALS,
        "taiga", BIOME_TAIGA_MATERIALS,
        "jungle", BIOME_JUNGLE_MATERIALS,
        "nether", BIOME_NETHER_MATERIALS
    );

    private BiomeDetector() {
    }

    public static BiomeCategory detectBiome(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) {
            return BiomeCategory.OTHER;
        }
        String biomePath = world.getBiome(pos)
            .getKey()
            .map(key -> key.getValue().getPath())
            .orElse("")
            .toLowerCase(Locale.ROOT);
        if (biomePath.contains("nether") || biomePath.contains("basalt") || biomePath.contains("crimson") || biomePath.contains("warped")) {
            return BiomeCategory.NETHER;
        }
        if (biomePath.contains("desert") || biomePath.contains("badlands")) {
            return BiomeCategory.DESERT;
        }
        if (biomePath.contains("jungle") || biomePath.contains("bamboo")) {
            return BiomeCategory.JUNGLE;
        }
        if (biomePath.contains("ocean") || biomePath.contains("river") || biomePath.contains("beach")) {
            return BiomeCategory.OCEAN;
        }
        if (biomePath.contains("snow") || biomePath.contains("frozen") || biomePath.contains("ice") || biomePath.contains("grove")) {
            return BiomeCategory.SNOW;
        }
        if (biomePath.contains("cave") || pos.getY() < 40) {
            return BiomeCategory.CAVE;
        }
        if (biomePath.contains("plains") || biomePath.contains("meadow")) {
            return BiomeCategory.PLAINS;
        }
        return BiomeCategory.OTHER;
    }

    public static List<String> getAvailableMaterials(String biomeId) {
        String normalized = biomeId == null ? "" : biomeId.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, List<String>> entry : BIOME_MATERIALS.entrySet()) {
            if (normalized.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return BIOME_PLAINS_MATERIALS;
    }

    public enum BiomeCategory {
        DESERT("env:biome_action:find_water"),
        JUNGLE("env:biome_action:careful_navigation"),
        OCEAN("env:biome_action:boat_navigation"),
        SNOW("env:biome_action:warm_route"),
        NETHER("env:biome_action:fire_resistance"),
        CAVE("env:biome_action:torch_and_caution"),
        PLAINS("env:biome_action:normal"),
        OTHER("env:biome_action:normal");

        private final String actionHint;

        BiomeCategory(String actionHint) {
            this.actionHint = actionHint;
        }

        public String getActionHint() {
            return this.actionHint;
        }

        public String detectedStatusCode() {
            return "env:biome_detected:" + name().toLowerCase(Locale.ROOT);
        }
    }
}

package dev.aicompanion.mod.observation;

import java.util.List;

public record BiomeFloraAnalyzer(String biome, int plantFamilies, int treeDensity, int cropDensity) {
    public static BiomeFloraAnalyzer analyze(String biome, List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int treeDensity = ObservationRound2Support.countMatches(safeBlocks, "_log", "_leaves", "sapling");
        int cropDensity = ObservationRound2Support.countMatches(safeBlocks, "wheat", "carrot", "potato", "beetroot", "melon", "pumpkin");
        int families = (int) safeBlocks.stream().map(ObservationRound2Support::normalize).filter(token -> token.contains("flower") || token.contains("grass") || token.contains("log") || token.contains("crop") || token.contains("mushroom")).distinct().count();
        return new BiomeFloraAnalyzer(ObservationRound2Support.normalize(biome), families, treeDensity, cropDensity);
    }

    public String statusCode() {
        return "observation:biome_flora:biome=" + this.biome + ":families=" + this.plantFamilies + ":tree_density=" + this.treeDensity + ":crop_density=" + this.cropDensity;
    }

    public String summary() {
        return "biome=" + this.biome + ",families=" + this.plantFamilies;
    }
}

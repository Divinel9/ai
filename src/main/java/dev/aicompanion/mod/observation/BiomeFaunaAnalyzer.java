package dev.aicompanion.mod.observation;

import java.util.List;

public record BiomeFaunaAnalyzer(String biome, int speciesCount, int passiveCount, int hostileCount) {
    public static BiomeFaunaAnalyzer analyze(String biome, List<String> entityIds) {
        List<String> safeEntities = entityIds == null ? List.of() : List.copyOf(entityIds);
        int passive = ObservationRound2Support.countMatches(safeEntities, "cow", "sheep", "pig", "chicken", "horse", "rabbit");
        int hostile = ObservationRound2Support.countMatches(safeEntities, "zombie", "skeleton", "creeper", "spider", "warden");
        return new BiomeFaunaAnalyzer(ObservationRound2Support.normalize(biome), (int) safeEntities.stream().map(ObservationRound2Support::normalize).distinct().count(), passive, hostile);
    }

    public String statusCode() {
        return "observation:biome_fauna:biome=" + this.biome + ":species=" + this.speciesCount + ":passive=" + this.passiveCount + ":hostile=" + this.hostileCount;
    }

    public String summary() {
        return "biome=" + this.biome + ",species=" + this.speciesCount;
    }
}

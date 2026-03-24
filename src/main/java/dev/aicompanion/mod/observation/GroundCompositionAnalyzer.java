package dev.aicompanion.mod.observation;

import java.util.List;

public record GroundCompositionAnalyzer(String dominantGround, int solidPercent, int orePercent, int organicPercent) {
    public static GroundCompositionAnalyzer analyze(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int solids = ObservationRound2Support.countMatches(safeBlocks, "stone", "dirt", "sand", "deepslate", "gravel");
        int ores = ObservationRound2Support.countMatches(safeBlocks, "_ore", "ancient_debris");
        int organics = ObservationRound2Support.countMatches(safeBlocks, "grass", "root", "podzol", "mycelium");
        int total = Math.max(1, safeBlocks.size());
        return new GroundCompositionAnalyzer(
            ObservationRound2Support.dominant(safeBlocks),
            ObservationRound2Support.density(solids, total),
            ObservationRound2Support.density(ores, total),
            ObservationRound2Support.density(organics, total)
        );
    }

    public String statusCode() {
        return "observation:ground_composition:dominant=" + this.dominantGround + ":solid_pct=" + this.solidPercent + ":ore_pct=" + this.orePercent + ":organic_pct=" + this.organicPercent;
    }

    public String summary() {
        return "dominant=" + this.dominantGround + ",ore_pct=" + this.orePercent;
    }
}

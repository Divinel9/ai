package dev.aicompanion.mod.observation;

import java.util.List;

public record OceanMonumentAnalyzer(boolean detected, int prismarineCount, int guardianSigns, int elderSignals) {
    public static OceanMonumentAnalyzer analyze(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int prismarine = ObservationRound2Support.countMatches(safeBlocks, "prismarine", "sea_lantern");
        int guardians = ObservationRound2Support.countMatches(safeBlocks, "guardian");
        int elders = ObservationRound2Support.countMatches(safeBlocks, "elder");
        return new OceanMonumentAnalyzer(prismarine >= 8, prismarine, guardians, elders);
    }

    public String statusCode() {
        return "observation:ocean_monument:detected=" + this.detected + ":prismarine=" + this.prismarineCount + ":guardian_signs=" + this.guardianSigns + ":elder_signals=" + this.elderSignals;
    }

    public String summary() {
        return "detected=" + this.detected + ",prismarine=" + this.prismarineCount + ",guardians=" + this.guardianSigns;
    }
}

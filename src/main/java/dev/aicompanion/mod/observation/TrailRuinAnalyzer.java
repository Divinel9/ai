package dev.aicompanion.mod.observation;

import java.util.List;

public record TrailRuinAnalyzer(boolean detected, int suspiciousBlocks, int potterySignals, int artifactChance) {
    public static TrailRuinAnalyzer analyze(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int suspicious = ObservationRound2Support.countMatches(safeBlocks, "suspicious_gravel", "suspicious_sand");
        int pottery = ObservationRound2Support.countMatches(safeBlocks, "terracotta", "brick");
        int artifacts = Math.max(0, Math.min(100, suspicious * 25 + pottery * 5));
        return new TrailRuinAnalyzer(suspicious > 0 || pottery >= 6, suspicious, pottery, artifacts);
    }

    public String statusCode() {
        return "observation:trail_ruin:detected=" + this.detected + ":suspicious=" + this.suspiciousBlocks + ":pottery=" + this.potterySignals + ":artifact_chance=" + this.artifactChance;
    }

    public String summary() {
        return "detected=" + this.detected + ",suspicious=" + this.suspiciousBlocks + ",artifact_chance=" + this.artifactChance;
    }
}

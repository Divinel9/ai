package dev.aicompanion.mod.observation;

import java.util.List;

public record DesertTempleAnalyzer(boolean detected, int sandstoneCount, int tntRisk, int lootSignals) {
    public static DesertTempleAnalyzer analyze(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int sandstone = ObservationRound2Support.countMatches(safeBlocks, "sandstone", "terracotta");
        int tnt = ObservationRound2Support.countMatches(safeBlocks, "tnt");
        int loot = ObservationRound2Support.countMatches(safeBlocks, "chest");
        return new DesertTempleAnalyzer(sandstone >= 8, sandstone, tnt, loot);
    }

    public String statusCode() {
        return "observation:desert_temple:detected=" + this.detected + ":sandstone=" + this.sandstoneCount + ":tnt_risk=" + this.tntRisk + ":loot=" + this.lootSignals;
    }

    public String summary() {
        return "detected=" + this.detected + ",sandstone=" + this.sandstoneCount + ",loot=" + this.lootSignals;
    }
}

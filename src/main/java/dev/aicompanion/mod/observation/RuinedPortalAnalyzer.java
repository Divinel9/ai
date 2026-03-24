package dev.aicompanion.mod.observation;

import java.util.List;

public record RuinedPortalAnalyzer(boolean detected, int obsidianCount, int goldBlocks, int chestSignals) {
    public static RuinedPortalAnalyzer analyze(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int obsidian = ObservationRound2Support.countMatches(safeBlocks, "obsidian", "crying_obsidian");
        int gold = ObservationRound2Support.countMatches(safeBlocks, "gold_block");
        int chests = ObservationRound2Support.countMatches(safeBlocks, "chest");
        return new RuinedPortalAnalyzer(obsidian >= 4, obsidian, gold, chests);
    }

    public String statusCode() {
        return "observation:ruined_portal:detected=" + this.detected + ":obsidian=" + this.obsidianCount + ":gold=" + this.goldBlocks + ":chests=" + this.chestSignals;
    }

    public String summary() {
        return "detected=" + this.detected + ",obsidian=" + this.obsidianCount + ",gold=" + this.goldBlocks;
    }
}

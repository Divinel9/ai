package dev.aicompanion.mod.observation;

import java.util.List;

public record ShipwreckAnalyzer(boolean detected, int plankCount, int mastSignals, int chestSignals) {
    public static ShipwreckAnalyzer analyze(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int planks = ObservationRound2Support.countMatches(safeBlocks, "planks", "_stairs", "_slab");
        int mast = ObservationRound2Support.countMatches(safeBlocks, "fence", "trapdoor");
        int chests = ObservationRound2Support.countMatches(safeBlocks, "chest", "barrel");
        return new ShipwreckAnalyzer(planks >= 8, planks, mast, chests);
    }

    public String statusCode() {
        return "observation:shipwreck:detected=" + this.detected + ":planks=" + this.plankCount + ":mast_signals=" + this.mastSignals + ":chests=" + this.chestSignals;
    }

    public String summary() {
        return "detected=" + this.detected + ",planks=" + this.plankCount + ",chests=" + this.chestSignals;
    }
}

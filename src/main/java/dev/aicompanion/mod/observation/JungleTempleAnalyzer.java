package dev.aicompanion.mod.observation;

import java.util.List;

public record JungleTempleAnalyzer(boolean detected, int mossyBlocks, int tripwireSignals, int lootSignals) {
    public static JungleTempleAnalyzer analyze(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int mossy = ObservationRound2Support.countMatches(safeBlocks, "mossy_cobblestone", "vine");
        int traps = ObservationRound2Support.countMatches(safeBlocks, "tripwire", "dispenser", "lever");
        int loot = ObservationRound2Support.countMatches(safeBlocks, "chest");
        return new JungleTempleAnalyzer(mossy >= 6, mossy, traps, loot);
    }

    public String statusCode() {
        return "observation:jungle_temple:detected=" + this.detected + ":mossy=" + this.mossyBlocks + ":traps=" + this.tripwireSignals + ":loot=" + this.lootSignals;
    }

    public String summary() {
        return "detected=" + this.detected + ",mossy=" + this.mossyBlocks + ",traps=" + this.tripwireSignals;
    }
}

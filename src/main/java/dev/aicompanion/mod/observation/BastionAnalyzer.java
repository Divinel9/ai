package dev.aicompanion.mod.observation;

import java.util.List;

public record BastionAnalyzer(boolean detected, int blackstoneCount, int gildedBlocks, int treasureSignals) {
    public static BastionAnalyzer analyze(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int blackstone = ObservationRound2Support.countMatches(safeBlocks, "blackstone", "polished_blackstone");
        int gilded = ObservationRound2Support.countMatches(safeBlocks, "gilded_blackstone");
        int treasure = ObservationRound2Support.countMatches(safeBlocks, "gold_block", "chest", "magma");
        return new BastionAnalyzer(blackstone >= 8, blackstone, gilded, treasure);
    }

    public String statusCode() {
        return "observation:bastion:detected=" + this.detected + ":blackstone=" + this.blackstoneCount + ":gilded=" + this.gildedBlocks + ":treasure=" + this.treasureSignals;
    }

    public String summary() {
        return "detected=" + this.detected + ",blackstone=" + this.blackstoneCount + ",treasure=" + this.treasureSignals;
    }
}

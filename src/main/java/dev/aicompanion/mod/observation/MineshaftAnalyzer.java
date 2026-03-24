package dev.aicompanion.mod.observation;

import java.util.List;

public record MineshaftAnalyzer(boolean detected, int railCount, int chestCount, int webCount) {
    public static MineshaftAnalyzer analyze(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int rails = ObservationRound2Support.countMatches(safeBlocks, "rail");
        int chests = ObservationRound2Support.countMatches(safeBlocks, "chest", "barrel");
        int webs = ObservationRound2Support.countMatches(safeBlocks, "cobweb");
        return new MineshaftAnalyzer(rails > 0 || webs > 0, rails, chests, webs);
    }

    public String statusCode() {
        return "observation:mineshaft:detected=" + this.detected + ":rails=" + this.railCount + ":chests=" + this.chestCount + ":webs=" + this.webCount;
    }

    public String summary() {
        return "detected=" + this.detected + ",rails=" + this.railCount + ",webs=" + this.webCount;
    }
}

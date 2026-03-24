package dev.aicompanion.mod.observation;

import java.util.List;

public record AncientCityAnalyzer(boolean detected, int sculkBlocks, int shriekerSignals, int chestSignals) {
    public static AncientCityAnalyzer analyze(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int sculk = ObservationRound2Support.countMatches(safeBlocks, "sculk");
        int shriekers = ObservationRound2Support.countMatches(safeBlocks, "shrieker", "sensor");
        int chests = ObservationRound2Support.countMatches(safeBlocks, "chest");
        return new AncientCityAnalyzer(sculk >= 10, sculk, shriekers, chests);
    }

    public String statusCode() {
        return "observation:ancient_city:detected=" + this.detected + ":sculk=" + this.sculkBlocks + ":shriekers=" + this.shriekerSignals + ":chests=" + this.chestSignals;
    }

    public String summary() {
        return "detected=" + this.detected + ",sculk=" + this.sculkBlocks + ",shriekers=" + this.shriekerSignals;
    }
}

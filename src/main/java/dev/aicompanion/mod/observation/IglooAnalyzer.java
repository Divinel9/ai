package dev.aicompanion.mod.observation;

import java.util.List;

public record IglooAnalyzer(boolean detected, int snowBlocks, int basementSignals, int villagerSigns) {
    public static IglooAnalyzer analyze(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int snow = ObservationRound2Support.countMatches(safeBlocks, "snow", "ice");
        int basement = ObservationRound2Support.countMatches(safeBlocks, "ladder", "brewing_stand", "cauldron");
        int villager = ObservationRound2Support.countMatches(safeBlocks, "villager");
        return new IglooAnalyzer(snow >= 6, snow, basement, villager);
    }

    public String statusCode() {
        return "observation:igloo:detected=" + this.detected + ":snow=" + this.snowBlocks + ":basement=" + this.basementSignals + ":villager_signs=" + this.villagerSigns;
    }

    public String summary() {
        return "detected=" + this.detected + ",snow=" + this.snowBlocks + ",basement=" + this.basementSignals;
    }
}

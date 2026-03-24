package dev.aicompanion.mod.observation;

import java.util.List;

public record PillagerOutpostAnalyzer(boolean detected, int towerBlocks, int bannerSignals, int pillagerCount) {
    public static PillagerOutpostAnalyzer analyze(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int tower = ObservationRound2Support.countMatches(safeBlocks, "dark_oak", "cage", "fence");
        int banners = ObservationRound2Support.countMatches(safeBlocks, "banner");
        int pillagers = ObservationRound2Support.countMatches(safeBlocks, "pillager");
        return new PillagerOutpostAnalyzer(tower >= 6, tower, banners, pillagers);
    }

    public String statusCode() {
        return "observation:pillager_outpost:detected=" + this.detected + ":tower_blocks=" + this.towerBlocks + ":banners=" + this.bannerSignals + ":pillagers=" + this.pillagerCount;
    }

    public String summary() {
        return "detected=" + this.detected + ",banners=" + this.bannerSignals + ",pillagers=" + this.pillagerCount;
    }
}

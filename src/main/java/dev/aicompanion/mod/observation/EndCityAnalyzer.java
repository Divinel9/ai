package dev.aicompanion.mod.observation;

import java.util.List;

public record EndCityAnalyzer(boolean detected, int purpurCount, int shulkerSpots, int shipChance) {
    public static EndCityAnalyzer analyze(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int purpur = ObservationRound2Support.countMatches(safeBlocks, "purpur");
        int shulker = ObservationRound2Support.countMatches(safeBlocks, "end_rod", "shulker");
        int shipChance = ObservationRound2Support.hasAny(safeBlocks, "dragon_head", "elytra") ? 100 : Math.max(0, Math.min(80, purpur * 4));
        return new EndCityAnalyzer(purpur >= 6, purpur, shulker, shipChance);
    }

    public String statusCode() {
        return "observation:end_city:detected=" + this.detected + ":purpur=" + this.purpurCount + ":shulker_spots=" + this.shulkerSpots + ":ship_chance=" + this.shipChance;
    }

    public String summary() {
        return "detected=" + this.detected + ",purpur=" + this.purpurCount + ",ship_chance=" + this.shipChance;
    }
}

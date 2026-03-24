package dev.aicompanion.mod.observation;

import java.util.List;

public record DungeonAnalyzer(boolean detected, int spawners, int chests, int mossyBlocks) {
    public static DungeonAnalyzer analyze(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int spawners = ObservationRound2Support.countMatches(safeBlocks, "spawner");
        int chests = ObservationRound2Support.countMatches(safeBlocks, "chest");
        int mossy = ObservationRound2Support.countMatches(safeBlocks, "mossy_cobblestone");
        return new DungeonAnalyzer(spawners > 0 || (chests > 0 && mossy > 0), spawners, chests, mossy);
    }

    public String statusCode() {
        return "observation:dungeon:detected=" + this.detected + ":spawners=" + this.spawners + ":chests=" + this.chests + ":mossy=" + this.mossyBlocks;
    }

    public String summary() {
        return "detected=" + this.detected + ",spawners=" + this.spawners + ",chests=" + this.chests;
    }
}

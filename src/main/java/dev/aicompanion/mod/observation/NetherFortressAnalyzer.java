package dev.aicompanion.mod.observation;

import java.util.List;

public record NetherFortressAnalyzer(boolean detected, int brickCount, int blazeSpawners, int bridgeSegments) {
    public static NetherFortressAnalyzer analyze(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int bricks = ObservationRound2Support.countMatches(safeBlocks, "nether_brick");
        int spawners = ObservationRound2Support.countMatches(safeBlocks, "spawner");
        int bridges = ObservationRound2Support.countMatches(safeBlocks, "fence", "stair");
        return new NetherFortressAnalyzer(bricks >= 6, bricks, spawners, bridges);
    }

    public String statusCode() {
        return "observation:nether_fortress:detected=" + this.detected + ":bricks=" + this.brickCount + ":spawners=" + this.blazeSpawners + ":bridges=" + this.bridgeSegments;
    }

    public String summary() {
        return "detected=" + this.detected + ",bricks=" + this.brickCount + ",spawners=" + this.blazeSpawners;
    }
}

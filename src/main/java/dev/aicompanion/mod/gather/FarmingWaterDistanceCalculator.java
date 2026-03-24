package dev.aicompanion.mod.gather;

final class FarmingWaterDistanceCalculator {
    private final FarmingWaterProximityScorer waterProximityScorer = new FarmingWaterProximityScorer();

    String emitCode(int distance) {
        return "farm:water_distance:distance=" + Math.max(0, distance)
            + ":score=" + this.waterProximityScorer.scoreDistance(distance);
    }
}

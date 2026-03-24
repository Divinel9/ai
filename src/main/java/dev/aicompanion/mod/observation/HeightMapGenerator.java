package dev.aicompanion.mod.observation;

import java.util.List;

public record HeightMapGenerator(int minY, int maxY, int relief, int plateauPercent) {
    public static HeightMapGenerator generate(List<Integer> heights) {
        List<Integer> safeHeights = heights == null ? List.of() : List.copyOf(heights);
        int minY = ObservationRound2Support.min(safeHeights);
        int maxY = ObservationRound2Support.max(safeHeights);
        int average = ObservationRound2Support.average(safeHeights);
        int plateaus = (int) safeHeights.stream().filter(height -> height != null && Math.abs(height - average) <= 1).count();
        return new HeightMapGenerator(minY, maxY, ObservationRound2Support.relief(safeHeights), ObservationRound2Support.density(plateaus, Math.max(1, safeHeights.size())));
    }

    public String statusCode() {
        return "observation:height_map:min_y=" + this.minY + ":max_y=" + this.maxY + ":relief=" + this.relief + ":plateau_pct=" + this.plateauPercent;
    }

    public String summary() {
        return "min_y=" + this.minY + ",max_y=" + this.maxY + ",relief=" + this.relief;
    }
}

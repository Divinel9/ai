package dev.aicompanion.mod.observation;

import java.util.Map;

public record ChunkActivityHeatmap(int hotChunks, int maxActivity, int averageActivity, String hotspot) {
    public static ChunkActivityHeatmap generate(Map<String, Integer> activityByChunk) {
        Map<String, Integer> safeValues = activityByChunk == null ? Map.of() : Map.copyOf(activityByChunk);
        int hot = (int) safeValues.values().stream().filter(value -> value != null && value >= 8).count();
        return new ChunkActivityHeatmap(hot, ObservationRound2Support.maxValue(safeValues), ObservationRound2Support.averageValue(safeValues), ObservationRound2Support.dominantKey(safeValues));
    }

    public String statusCode() {
        return "observation:chunk_heatmap:hot_chunks=" + this.hotChunks + ":max_activity=" + this.maxActivity + ":avg_activity=" + this.averageActivity + ":hotspot=" + this.hotspot;
    }

    public String summary() {
        return "hot_chunks=" + this.hotChunks + ",hotspot=" + this.hotspot;
    }
}

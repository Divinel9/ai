package dev.aicompanion.mod.observation;

import java.util.Map;

public record CropFieldMapper(int fields, int maturePlots, int averageFieldSize, String dominantCrop) {
    public static CropFieldMapper map(Map<String, Integer> cropCounts) {
        Map<String, Integer> safeValues = cropCounts == null ? Map.of() : Map.copyOf(cropCounts);
        int fields = safeValues.size();
        int mature = (int) safeValues.values().stream().filter(value -> value != null && value >= 8).count();
        return new CropFieldMapper(fields, mature, ObservationRound2Support.averageValue(safeValues), ObservationRound2Support.dominantKey(safeValues));
    }

    public String statusCode() {
        return "observation:crop_field:fields=" + this.fields + ":mature=" + this.maturePlots + ":avg_size=" + this.averageFieldSize + ":dominant_crop=" + this.dominantCrop;
    }

    public String summary() {
        return "fields=" + this.fields + ",dominant_crop=" + this.dominantCrop;
    }
}

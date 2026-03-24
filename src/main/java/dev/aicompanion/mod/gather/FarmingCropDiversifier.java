package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class FarmingCropDiversifier {
    static final int MIN_CROP_TYPES = 4;
    static final double DIVERSITY_TARGET = 0.6D;
    static final double DIVERSITY_TARGET_INDEX = 1.5D;
    private static final List<String> CROPS = List.of("wheat", "carrot", "potato", "beetroot");

    private final Map<String, Integer> counts = new LinkedHashMap<>();

    void recordCrop(String cropType) {
        String normalized = normalize(cropType);
        if ("crop".equals(normalized)) {
            return;
        }
        this.counts.merge(normalized, 1, Integer::sum);
    }

    double getDiversityScore() {
        long distinct = this.counts.keySet().stream().filter(key -> this.counts.getOrDefault(key, 0) > 0).count();
        return Math.min(1.0D, distinct / (double) MIN_CROP_TYPES);
    }

    String suggestCrop() {
        return CROPS.stream()
            .min((left, right) -> Integer.compare(this.counts.getOrDefault(left, 0), this.counts.getOrDefault(right, 0)))
            .orElse("wheat");
    }

    String emitCode() {
        return "farm:diversify:suggest=" + suggestCrop() + ":score=" + String.format(Locale.ROOT, "%.2f", getDiversityScore());
    }

    double trackDiversity(Map<String, Integer> cropCounts) {
        Map<String, Integer> counts = cropCounts == null ? Map.of() : cropCounts;
        double total = counts.values().stream().mapToInt(value -> Math.max(0, value == null ? 0 : value)).sum();
        if (total <= 0.0D) {
            return 0.0D;
        }
        double shannon = 0.0D;
        for (Integer value : counts.values()) {
            int count = Math.max(0, value == null ? 0 : value);
            if (count <= 0) {
                continue;
            }
            double p = count / total;
            shannon -= p * (Math.log(p) / Math.log(2.0D));
        }
        return shannon;
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT);
    }
}

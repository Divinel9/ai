package dev.aicompanion.mod.observation;

import java.util.List;

public record TerrainAnalysisReport(
    String profile,
    int minHeight,
    int maxHeight,
    int relief,
    int averageSlope
) {
    public TerrainAnalysisReport {
        profile = profile == null || profile.isBlank() ? "flat" : profile;
        minHeight = minHeight;
        maxHeight = maxHeight;
        relief = Math.max(0, relief);
        averageSlope = Math.max(0, averageSlope);
    }

    public static TerrainAnalysisReport analyze(List<Integer> heights) {
        if (heights == null || heights.isEmpty()) {
            return new TerrainAnalysisReport("flat", 0, 0, 0, 0);
        }
        int min = heights.stream().mapToInt(Integer::intValue).min().orElse(0);
        int max = heights.stream().mapToInt(Integer::intValue).max().orElse(0);
        int relief = max - min;
        int slopeSum = 0;
        for (int index = 1; index < heights.size(); index++) {
            slopeSum += Math.abs(heights.get(index) - heights.get(index - 1));
        }
        int averageSlope = heights.size() <= 1 ? 0 : Math.round((float) slopeSum / (float) (heights.size() - 1));
        int first = heights.get(0);
        int last = heights.get(heights.size() - 1);
        String profile;
        if (relief <= 2 && averageSlope <= 1) {
            profile = "flat";
        } else if (last >= first + 3) {
            profile = "uphill";
        } else if (first >= last + 3) {
            profile = "downhill";
        } else if (relief >= 9 || averageSlope >= 3) {
            profile = "rugged";
        } else {
            profile = "rolling";
        }
        return new TerrainAnalysisReport(profile, min, max, relief, averageSlope);
    }

    public String summary() {
        return "profile=" + this.profile
            + ",relief=" + this.relief
            + ",avg_slope=" + this.averageSlope
            + ",height=" + this.minHeight + "-" + this.maxHeight;
    }

    public String statusCode() {
        return "observation:terrain_analysis:profile=" + this.profile
            + ":min_y=" + this.minHeight
            + ":max_y=" + this.maxHeight
            + ":relief=" + this.relief
            + ":avg_slope=" + this.averageSlope;
    }
}

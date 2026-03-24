package dev.aicompanion.mod.observation;

import java.util.List;

public record ElevationProfiler(int ascent, int descent, int peakY, int valleyY) {
    public static ElevationProfiler profile(List<Integer> heights) {
        List<Integer> safeHeights = heights == null ? List.of() : List.copyOf(heights);
        int ascent = 0;
        int descent = 0;
        for (int index = 1; index < safeHeights.size(); index++) {
            int delta = safeHeights.get(index) - safeHeights.get(index - 1);
            if (delta > 0) {
                ascent += delta;
            } else {
                descent += Math.abs(delta);
            }
        }
        return new ElevationProfiler(ascent, descent, ObservationRound2Support.max(safeHeights), ObservationRound2Support.min(safeHeights));
    }

    public String statusCode() {
        return "observation:elevation_profile:ascent=" + this.ascent + ":descent=" + this.descent + ":peak_y=" + this.peakY + ":valley_y=" + this.valleyY;
    }

    public String summary() {
        return "ascent=" + this.ascent + ",descent=" + this.descent;
    }
}

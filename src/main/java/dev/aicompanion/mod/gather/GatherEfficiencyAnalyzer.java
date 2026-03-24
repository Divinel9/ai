package dev.aicompanion.mod.gather;

import java.util.Locale;

final class GatherEfficiencyAnalyzer {
    static final float EFFICIENCY_GOOD_THRESHOLD = 5.0F;
    static final float EFFICIENCY_POOR_THRESHOLD = 1.0F;
    private static final String EFFICIENCY_CODE = "gather:efficiency";
    private static final float TICKS_PER_MINUTE = 1200.0F;

    String analyzeGatherEfficiency(String resourceType, int gathered, long durationTicks) {
        String item = resourceType == null || resourceType.isBlank() ? "unknown" : resourceType.toLowerCase(Locale.ROOT);
        long safeDuration = Math.max(1L, durationTicks);
        float perMinute = Math.max(0, gathered) * TICKS_PER_MINUTE / safeDuration;
        String status = perMinute >= EFFICIENCY_GOOD_THRESHOLD ? "good" : (perMinute <= EFFICIENCY_POOR_THRESHOLD ? "poor" : "ok");
        return EFFICIENCY_CODE
            + ":item=" + item
            + ":per_min=" + String.format(Locale.ROOT, "%.2f", perMinute)
            + ":status=" + status;
    }
}

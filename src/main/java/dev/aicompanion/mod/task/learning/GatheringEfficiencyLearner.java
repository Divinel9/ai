package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.Map;

public final class GatheringEfficiencyLearner {
    public static final float EFFICIENCY_BASELINE = 0.1f;
    public static final int RESOURCE_CATEGORIES = 15;
    public static final int ROUTE_HISTORY_SIZE = 10;
    public static final double SPEED_IMPROVEMENT_TARGET = 0.1D;
    private final Map<String, int[]> gatheringStats = new HashMap<>();
    private final Map<String, Map<String, Integer>> preferredRoutes = new HashMap<>();
    private final Map<String, Map<String, Integer>> preferredTools = new HashMap<>();
    private final Map<String, Map<String, Integer>> preferredTimes = new HashMap<>();

    public void recordGathering(String resourceType, int amount, int ticksSpent) {
        recordGathering(resourceType, amount, ticksSpent, "", "", "");
    }

    public void recordGathering(String resourceType, int amount, int ticksSpent, String routeId, String tool, String timeBucket) {
        String normalizedResourceType = normalize(resourceType);
        if (normalizedResourceType.isBlank()) {
            return;
        }
        int[] stats = this.gatheringStats.computeIfAbsent(normalizedResourceType, ignored -> new int[2]);
        stats[0] += Math.max(0, amount);
        stats[1] += Math.max(1, ticksSpent);
        if (!normalize(routeId).isBlank()) {
            this.preferredRoutes.computeIfAbsent(normalizedResourceType, ignored -> new HashMap<>()).merge(normalize(routeId), Math.max(1, amount), Integer::sum);
        }
        if (!normalize(tool).isBlank()) {
            this.preferredTools.computeIfAbsent(normalizedResourceType, ignored -> new HashMap<>()).merge(normalize(tool), Math.max(1, amount), Integer::sum);
        }
        if (!normalize(timeBucket).isBlank()) {
            this.preferredTimes.computeIfAbsent(normalizedResourceType, ignored -> new HashMap<>()).merge(normalize(timeBucket), Math.max(1, amount), Integer::sum);
        }
    }

    public float getEfficiency(String resourceType) {
        int[] stats = this.gatheringStats.get(normalize(resourceType));
        if (stats == null || stats[1] <= 0) {
            return EFFICIENCY_BASELINE;
        }
        return Math.max(EFFICIENCY_BASELINE, stats[0] / (float) stats[1]);
    }

    public String getBestRoute(String resourceType) {
        return bestOf(this.preferredRoutes.get(normalize(resourceType)));
    }

    public String getBestTool(String resourceType) {
        return bestOf(this.preferredTools.get(normalize(resourceType)));
    }

    public String getBestTime(String resourceType) {
        return bestOf(this.preferredTimes.get(normalize(resourceType)));
    }

    private static String bestOf(Map<String, Integer> values) {
        if (values == null || values.isEmpty()) {
            return "";
        }
        return values.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("");
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}

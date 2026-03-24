package dev.aicompanion.mod.task.learning;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class SafetyLearningTracker {
    public static final int SAFETY_INCIDENT_MAX = 50;
    public static final int SAFETY_STRATEGY_MAP_SIZE = 20;
    private final Map<String, int[]> safetyStats = new LinkedHashMap<>();
    private final Map<String, StrategyStats> strategyStats = new LinkedHashMap<>();
    private final Deque<String> incidents = new ArrayDeque<>();

    public void recordSafetyIncident(String incidentType, String location, boolean avoided) {
        recordSafetyIncident(incidentType, location, "", avoided, avoided ? 0.25D : 1.0D);
    }

    public void recordSafetyIncident(String incidentType, String location, String strategy, boolean avoided, double severity) {
        String normalizedLocation = normalize(location);
        String normalizedIncidentType = normalize(incidentType);
        if (normalizedLocation.isBlank() || normalizedIncidentType.isBlank()) {
            return;
        }
        String key = normalizedLocation + ":" + normalizedIncidentType;
        int[] counts = this.safetyStats.computeIfAbsent(key, ignored -> new int[2]);
        counts[avoided ? 0 : 1]++;
        String normalizedStrategy = normalize(strategy);
        if (!normalizedStrategy.isBlank()) {
            this.strategyStats
                .computeIfAbsent(normalizedIncidentType + ":" + normalizedStrategy, ignored -> new StrategyStats())
                .record(avoided, severity);
            trimStrategies();
        }
        this.incidents.addLast(key);
        while (this.incidents.size() > SAFETY_INCIDENT_MAX) {
            this.incidents.removeFirst();
        }
    }

    public float getSafetyScore(String locationType) {
        return (float) getSafetyScoreValue(locationType);
    }

    public double getSafetyScoreValue(String locationType) {
        String normalizedLocation = normalize(locationType);
        if (normalizedLocation.isBlank()) {
            return 0.0D;
        }
        int avoided = 0;
        int incidents = 0;
        for (Map.Entry<String, int[]> entry : this.safetyStats.entrySet()) {
            if (!entry.getKey().startsWith(normalizedLocation + ":")) {
                continue;
            }
            avoided += entry.getValue()[0];
            incidents += entry.getValue()[0] + entry.getValue()[1];
        }
        if (incidents == 0) {
            return 0.0D;
        }
        return avoided / (double) incidents;
    }

    public String recommendStrategy(String incidentType) {
        String normalizedIncidentType = normalize(incidentType);
        if (normalizedIncidentType.isBlank()) {
            return "";
        }
        String learned = this.strategyStats.entrySet().stream()
            .filter(entry -> entry.getKey().startsWith(normalizedIncidentType + ":"))
            .max(Map.Entry.comparingByValue(java.util.Comparator.comparingDouble(StrategyStats::score)))
            .map(Map.Entry::getKey)
            .map(key -> key.substring(key.indexOf(':') + 1))
            .orElse("");
        if (!learned.isBlank()) {
            return learned;
        }
        return defaultStrategy(normalizedIncidentType);
    }

    public double incidentRisk(String locationType, String incidentType) {
        String normalizedLocation = normalize(locationType);
        String normalizedIncidentType = normalize(incidentType);
        if (normalizedLocation.isBlank() || normalizedIncidentType.isBlank()) {
            return 0.0D;
        }
        int[] counts = this.safetyStats.get(normalizedLocation + ":" + normalizedIncidentType);
        if (counts == null) {
            return 0.0D;
        }
        int total = counts[0] + counts[1];
        if (total <= 0) {
            return 0.0D;
        }
        return counts[1] / (double) total;
    }

    public String statusCode(String incidentType, String locationType) {
        String normalizedIncidentType = normalize(incidentType);
        return "learning:safety:incident="
            + (normalizedIncidentType.isBlank() ? "unknown" : normalizedIncidentType)
            + ":strategy="
            + (recommendStrategy(normalizedIncidentType).isBlank() ? "none" : recommendStrategy(normalizedIncidentType))
            + ":risk="
            + String.format(Locale.ROOT, "%.2f", incidentRisk(locationType, normalizedIncidentType));
    }

    private void trimStrategies() {
        while (this.strategyStats.size() > SAFETY_STRATEGY_MAP_SIZE) {
            String firstKey = this.strategyStats.keySet().iterator().next();
            this.strategyStats.remove(firstKey);
        }
    }

    private static String defaultStrategy(String incidentType) {
        return switch (incidentType) {
            case "skeleton" -> "shield";
            case "witch" -> "potion_avoid";
            case "guardian" -> "surface_avoid";
            case "creeper" -> "backstep";
            default -> "";
        };
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static final class StrategyStats {
        private int successes;
        private int failures;
        private double severityTotal;

        private void record(boolean success, double severity) {
            if (success) {
                this.successes++;
            } else {
                this.failures++;
            }
            this.severityTotal += Math.max(0.0D, severity);
        }

        private double score() {
            int total = this.successes + this.failures;
            if (total <= 0) {
                return 0.0D;
            }
            double successRate = this.successes / (double) total;
            double severityPenalty = this.failures <= 0 ? 0.0D : Math.min(0.5D, this.severityTotal / Math.max(1, total) * 0.1D);
            return successRate - severityPenalty;
        }
    }
}

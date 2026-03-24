package dev.aicompanion.mod.gather;

import java.util.Map;
import java.util.OptionalInt;

final class AnimalReportGenerator {
    static final long REPORT_INTERVAL = 1200L;
    static final int MAX_REPORT_ITEMS = 15;
    static final double REPORT_PRIORITY_THRESHOLD = 0.3D;

    String generate(Map<String, Integer> animalCounts, int totalFood, int penCount) {
        int totalAnimals = animalCounts == null ? 0 : animalCounts.values().stream().mapToInt(Integer::intValue).sum();
        String feedingStatus = getFeedingStatus(totalFood, totalAnimals);
        return "animal:report:animals=" + Math.max(0, totalAnimals)
            + ":food=" + Math.max(0, totalFood)
            + ":pens=" + Math.max(0, penCount)
            + ":feeding=" + feedingStatus;
    }

    String getPopulationTrend(int current, int previous) {
        if (current > previous) {
            return "growing";
        }
        if (current < previous) {
            return "declining";
        }
        return "stable";
    }

    String getFeedingStatus(int food, int animalCount) {
        int required = Math.max(1, animalCount * 2);
        if (food < required / 2) {
            return "critical";
        }
        if (food < required) {
            return "low";
        }
        return "stable";
    }

    String getBreedingReadiness(Map<String, Integer> counts) {
        if (counts == null || counts.isEmpty()) {
            return "not_ready";
        }
        boolean anyReady = counts.values().stream().anyMatch(value -> value != null && value >= 2);
        return anyReady ? "ready" : "not_ready";
    }

    String emitCode(Map<String, Integer> populations, Map<String, Integer> targets) {
        int herdTypes = populations == null ? 0 : populations.size();
        int total = populations == null ? 0 : populations.values().stream().mapToInt(Integer::intValue).sum();
        OptionalInt maxGap = populations == null
            ? OptionalInt.empty()
            : populations.entrySet().stream()
                .mapToInt(entry -> Math.abs(targets.getOrDefault(entry.getKey(), AnimalTaskController.DEFAULT_TARGET) - entry.getValue()))
                .max();
        return "animal:report:types=" + Math.max(0, herdTypes)
            + ":total=" + Math.max(0, total)
            + ":max_gap=" + maxGap.orElse(0);
    }

    String emitHealthReport(String trend, String feedingStatus, String readiness) {
        return "animal:report_health:trend=" + trend + ":feeding=" + feedingStatus + ":breed=" + readiness;
    }
}

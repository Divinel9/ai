package dev.aicompanion.mod.task.stats;

import dev.aicompanion.mod.task.history.PlanHistoryLogger;
import java.util.ArrayList;
import java.util.List;

public final class PlanSuccessRateTracker {
    public static final int MIN_SAMPLES_FOR_RATE = 5;

    private final List<PlanHistoryLogger.PlanRecord> history = new ArrayList<>();

    public void record(PlanHistoryLogger.PlanRecord record) {
        if (record != null) {
            this.history.add(record);
        }
    }

    public float getSuccessRate(String planType) {
        if (planType == null || planType.isBlank()) {
            return 0.0f;
        }
        long total = this.history.stream().filter(record -> planType.equals(record.planType())).count();
        if (total < MIN_SAMPLES_FOR_RATE) {
            return 0.0f;
        }
        long success = this.history.stream()
            .filter(record -> planType.equals(record.planType()) && record.outcome() == PlanHistoryLogger.PlanOutcome.SUCCESS)
            .count();
        return success / (float) total;
    }
}

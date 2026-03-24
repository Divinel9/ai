package dev.aicompanion.mod.task.queue;

public final class TaskAgingPolicy {
    public static final int AGING_INTERVAL_TICKS = 600;
    public static final int MAX_AGE_PROMOTIONS = 2;

    public int promotionsForWait(long waitedTicks) {
        if (waitedTicks <= 0L) {
            return 0;
        }
        return Math.min(MAX_AGE_PROMOTIONS, (int) (waitedTicks / AGING_INTERVAL_TICKS));
    }

    public int getAgedPriority(int basePriority, long waitingTicks) {
        return Math.max(0, basePriority + promotionsForWait(waitingTicks));
    }

    public boolean shouldExpire(long waitingTicks, long maxWaitTicks) {
        return maxWaitTicks > 0L && waitingTicks > maxWaitTicks;
    }

    public int getAgingRate(String taskType) {
        if (taskType == null || taskType.isBlank()) {
            return AGING_INTERVAL_TICKS;
        }
        String normalized = taskType.toLowerCase();
        if (normalized.contains("combat") || normalized.contains("defend")) {
            return AGING_INTERVAL_TICKS / 2;
        }
        if (normalized.contains("build")) {
            return AGING_INTERVAL_TICKS * 2;
        }
        return AGING_INTERVAL_TICKS;
    }
}

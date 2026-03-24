package dev.aicompanion.mod.task.learning;

public final class LearningHealthChecker {
    public static final long HEALTH_CHECK_INTERVAL = 6000L;
    public static final double CORRUPTION_THRESHOLD = 0.01D;
    public static final double OVERFITTING_VARIANCE = 0.05D;

    public String check(TaskSuccessTracker tracker) {
        if (tracker == null || tracker.actionIds().isEmpty()) {
            return "learning:health:empty";
        }
        return "learning:health:ok:samples=" + tracker.actionIds().stream().mapToInt(tracker::sampleCount).sum();
    }

    public String check(int totalLearned, int corrupted, int outdated) {
        String status;
        if (corrupted > 0 || outdated > Math.max(5, totalLearned / 4)) {
            status = "CRITICAL";
        } else if (outdated > 0 || totalLearned <= 0) {
            status = "DEGRADED";
        } else {
            status = "HEALTHY";
        }
        return "learning:health:status=" + status.toLowerCase();
    }

    public double getCorruptionRate(int corrupted, int total) {
        if (total <= 0) {
            return 0.0D;
        }
        return Math.max(0.0D, Math.min(1.0D, Math.max(0, corrupted) / (double) total));
    }

    public String check(LearningEngine engine) {
        if (engine == null) {
            return "learning:health:empty";
        }
        TaskSuccessTracker tracker = engine.successTracker();
        if (tracker.actionIds().isEmpty()) {
            return "learning:health:empty";
        }
        int totalSamples = tracker.actionIds().stream().mapToInt(tracker::sampleCount).sum();
        int emptyPatterns = (int) engine.learnedSuccessPatterns().stream().filter(pattern -> pattern.actionFamily().isBlank()).count();
        double corruptionRate = getCorruptionRate(emptyPatterns, Math.max(1, engine.learnedSuccessPatterns().size()));
        double maxRate = tracker.actionIds().stream().mapToDouble(tracker::getSuccessRate).max().orElse(0.0D);
        double minRate = tracker.actionIds().stream().mapToDouble(tracker::getSuccessRate).min().orElse(0.0D);
        boolean overfitted = engine.learnedSuccessPatterns().size() > 0 && (maxRate - minRate) <= OVERFITTING_VARIANCE;
        if (corruptionRate > CORRUPTION_THRESHOLD) {
            return "learning:health:corrupt";
        }
        if (overfitted) {
            return "learning:health:overfit";
        }
        return "learning:health:ok:samples=" + totalSamples;
    }

    public String recommend(String status) {
        String normalized = status == null ? "healthy" : status.toLowerCase();
        return switch (normalized) {
            case "critical" -> "learning:health:recommend=reset";
            case "degraded" -> "learning:health:recommend=compact";
            case "learning:health:corrupt" -> "learning:health:recommend=repair";
            case "learning:health:overfit" -> "learning:health:recommend=diversify";
            default -> "learning:health:recommend=continue";
        };
    }
}

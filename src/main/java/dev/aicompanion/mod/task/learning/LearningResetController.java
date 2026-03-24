package dev.aicompanion.mod.task.learning;

import net.minecraft.nbt.NbtCompound;
import java.util.Map;

public final class LearningResetController {
    public static final int RESET_CONFIRMATION_TIMEOUT = 600;
    public static final boolean BACKUP_BEFORE_RESET = true;
    public static final int DEFAULT_PATTERNS_COUNT = 10;
    private long resetRequestedAt = Long.MIN_VALUE;

    public String resetAll(TaskSuccessTracker tracker) {
        return tracker == null ? "learning:reset:none" : tracker.resetAll();
    }

    public String resetTaskType(TaskSuccessTracker tracker, String taskType) {
        return tracker == null ? "learning:reset:none" : tracker.resetAction(taskType);
    }

    public boolean shouldReset(double accuracy, int consecutiveFailures) {
        return accuracy < 0.10D && consecutiveFailures >= 10;
    }

    public String reset(Map<String, Object> learningData) {
        if (learningData == null || learningData.isEmpty()) {
            return "learning:reset:none";
        }
        learningData.clear();
        return "learning:reset:all";
    }

    public String getResetReason(double accuracy, int failures) {
        if (accuracy < 0.10D && failures >= 10) {
            return "learning:reset:reason=accuracy_failures";
        }
        if (accuracy < 0.10D) {
            return "learning:reset:reason=accuracy";
        }
        if (failures >= 10) {
            return "learning:reset:reason=failures";
        }
        return "learning:reset:reason=stable";
    }

    public String requestReset(long gameTick) {
        this.resetRequestedAt = Math.max(0L, gameTick);
        return "learning:reset:requested";
    }

    public boolean confirmationExpired(long gameTick) {
        if (this.resetRequestedAt == Long.MIN_VALUE) {
            return true;
        }
        return Math.max(0L, gameTick) - this.resetRequestedAt > RESET_CONFIRMATION_TIMEOUT;
    }

    public String confirmReset(LearningEngine engine, TaskSuccessTracker tracker, LearningDataBackup backup, long gameTick) {
        if (confirmationExpired(gameTick)) {
            return "learning:reset:expired";
        }
        if (BACKUP_BEFORE_RESET && engine != null && backup != null) {
            backup.createBackup(engine);
        }
        this.resetRequestedAt = Long.MIN_VALUE;
        return resetAll(tracker);
    }
}

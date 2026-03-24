package dev.aicompanion.mod.memory;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public record ActionOutcomeStats(
    int successCount,
    int failureCount,
    long lastOutcomeGameTime
) {
    public static final int MAX_ACTION_TYPES = 64;
    public static final double DEFAULT_SUCCESS_RATE = 0.5D;
    private static final String SUCCESS_COUNT_KEY = "SuccessCount";
    private static final String FAILURE_COUNT_KEY = "FailureCount";
    private static final String LAST_OUTCOME_GAME_TIME_KEY = "LastOutcomeGameTime";
    private static final Map<String, ActionOutcomeStats> ACTION_STATS = new LinkedHashMap<>();

    public static ActionOutcomeStats empty() {
        return new ActionOutcomeStats(0, 0, 0L);
    }

    public ActionOutcomeStats withOutcome(boolean success, long gameTime) {
        return success
            ? new ActionOutcomeStats(this.successCount + 1, this.failureCount, gameTime)
            : new ActionOutcomeStats(this.successCount, this.failureCount + 1, gameTime);
    }

    public double successRate() {
        int total = this.successCount + this.failureCount;
        if (total == 0) {
            return 0.5D;
        }
        return (double) this.successCount / total;
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putInt(SUCCESS_COUNT_KEY, this.successCount);
        nbt.putInt(FAILURE_COUNT_KEY, this.failureCount);
        nbt.putLong(LAST_OUTCOME_GAME_TIME_KEY, this.lastOutcomeGameTime);
        return nbt;
    }

    public static ActionOutcomeStats fromNbt(NbtCompound nbt) {
        return new ActionOutcomeStats(
            nbt.getInt(SUCCESS_COUNT_KEY),
            nbt.getInt(FAILURE_COUNT_KEY),
            nbt.getLong(LAST_OUTCOME_GAME_TIME_KEY)
        );
    }

    public static void recordOutcome(String actionType, boolean success) {
        if (actionType == null || actionType.isBlank()) {
            return;
        }
        String normalized = actionType.trim().toLowerCase(java.util.Locale.ROOT);
        ActionOutcomeStats current = ACTION_STATS.getOrDefault(normalized, empty());
        ACTION_STATS.put(normalized, current.withOutcome(success, current.lastOutcomeGameTime() + 1L));
        while (ACTION_STATS.size() > MAX_ACTION_TYPES) {
            String oldest = ACTION_STATS.keySet().iterator().next();
            ACTION_STATS.remove(oldest);
        }
    }

    public static double getSuccessRate(String actionType) {
        if (actionType == null || actionType.isBlank()) {
            return DEFAULT_SUCCESS_RATE;
        }
        return ACTION_STATS.getOrDefault(actionType.trim().toLowerCase(java.util.Locale.ROOT), empty()).successRate();
    }
}

package dev.aicompanion.mod.memory;

import net.minecraft.nbt.NbtCompound;

public record ActionOutcomeStats(
    int successCount,
    int failureCount,
    long lastOutcomeGameTime
) {
    private static final String SUCCESS_COUNT_KEY = "SuccessCount";
    private static final String FAILURE_COUNT_KEY = "FailureCount";
    private static final String LAST_OUTCOME_GAME_TIME_KEY = "LastOutcomeGameTime";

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
}

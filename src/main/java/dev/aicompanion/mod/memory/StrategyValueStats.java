package dev.aicompanion.mod.memory;

import net.minecraft.nbt.NbtCompound;

public record StrategyValueStats(
    double cumulativeScore,
    int sampleCount,
    long lastUpdatedGameTime
) {
    private static final String CUMULATIVE_SCORE_KEY = "CumulativeScore";
    private static final String SAMPLE_COUNT_KEY = "SampleCount";
    private static final String LAST_UPDATED_GAME_TIME_KEY = "LastUpdatedGameTime";

    public static StrategyValueStats empty() {
        return new StrategyValueStats(0.0D, 0, 0L);
    }

    public StrategyValueStats withDelta(double delta, long gameTime) {
        return new StrategyValueStats(this.cumulativeScore + delta, this.sampleCount + 1, gameTime);
    }

    public double averageScore() {
        if (this.sampleCount <= 0) {
            return 0.0D;
        }
        return this.cumulativeScore / this.sampleCount;
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putDouble(CUMULATIVE_SCORE_KEY, this.cumulativeScore);
        nbt.putInt(SAMPLE_COUNT_KEY, this.sampleCount);
        nbt.putLong(LAST_UPDATED_GAME_TIME_KEY, this.lastUpdatedGameTime);
        return nbt;
    }

    public static StrategyValueStats fromNbt(NbtCompound nbt) {
        return new StrategyValueStats(
            nbt.getDouble(CUMULATIVE_SCORE_KEY),
            nbt.getInt(SAMPLE_COUNT_KEY),
            nbt.getLong(LAST_UPDATED_GAME_TIME_KEY)
        );
    }
}

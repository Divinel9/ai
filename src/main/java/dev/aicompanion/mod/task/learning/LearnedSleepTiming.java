package dev.aicompanion.mod.task.learning;

import java.util.ArrayList;
import java.util.List;

public final class LearnedSleepTiming {
    private static final long DEFAULT_SLEEP_TICK = 12500L;
    private static final long SLEEP_WINDOW = 1500L;
    private final List<Long> safeSleepTicks = new ArrayList<>();

    public long getOptimalSleepTick() {
        if (this.safeSleepTicks.isEmpty()) {
            return DEFAULT_SLEEP_TICK;
        }
        long total = 0L;
        for (long tick : this.safeSleepTicks) {
            total += tick;
        }
        return total / this.safeSleepTicks.size();
    }

    public void recordSleep(long sleepTick, boolean wasAttacked) {
        if (!wasAttacked) {
            this.safeSleepTicks.add(Math.max(0L, sleepTick));
        }
    }

    public boolean shouldSleepNow(long currentTick) {
        long optimal = getOptimalSleepTick();
        long normalized = Math.floorMod(currentTick, 24000L);
        return Math.abs(normalized - optimal) <= SLEEP_WINDOW;
    }
}

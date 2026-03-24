package dev.aicompanion.mod.task.quality;

import java.util.ArrayDeque;
import java.util.Deque;

public final class TaskCompletionRateMonitor {
    public static final float COMPLETION_RATE_TARGET = 0.7f;
    private final Deque<CompletionSample> samples = new ArrayDeque<>();

    public void recordCompletion(boolean completed, long tick) {
        this.samples.addLast(new CompletionSample(completed, Math.max(0L, tick)));
        while (this.samples.size() > 200) {
            this.samples.removeFirst();
        }
    }

    public float getCompletionRate(int windowTicks) {
        if (this.samples.isEmpty()) {
            return 0.0f;
        }
        long latestTick = this.samples.peekLast().tick();
        long lowerBound = Math.max(0L, latestTick - Math.max(1, windowTicks));
        int completed = 0;
        int total = 0;
        for (CompletionSample sample : this.samples) {
            if (sample.tick() < lowerBound) {
                continue;
            }
            if (sample.completed()) {
                completed++;
            }
            total++;
        }
        return total == 0 ? 0.0f : completed / (float) total;
    }

    private record CompletionSample(boolean completed, long tick) {}
}

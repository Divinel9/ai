package dev.aicompanion.mod.task.quality;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;

public final class TickPerformanceProfiler {
    public static final int PROFILE_SAMPLE_COUNT = 100;

    private final Map<String, Long> startTimes = new LinkedHashMap<>();
    private final Map<String, Deque<Long>> samples = new LinkedHashMap<>();

    public void startProfile(String systemName) {
        if (systemName == null || systemName.isBlank()) {
            return;
        }
        this.startTimes.put(systemName, System.nanoTime());
    }

    public void endProfile(String systemName) {
        if (systemName == null || systemName.isBlank()) {
            return;
        }
        Long start = this.startTimes.remove(systemName);
        if (start == null) {
            return;
        }
        Deque<Long> values = this.samples.computeIfAbsent(systemName, ignored -> new ArrayDeque<>());
        values.addLast(Math.max(0L, System.nanoTime() - start));
        while (values.size() > PROFILE_SAMPLE_COUNT) {
            values.removeFirst();
        }
    }

    public Map<String, Long> getAverageNanos() {
        Map<String, Long> averages = new LinkedHashMap<>();
        for (Map.Entry<String, Deque<Long>> entry : this.samples.entrySet()) {
            long total = 0L;
            int count = 0;
            for (Long sample : entry.getValue()) {
                total += sample == null ? 0L : Math.max(0L, sample);
                count++;
            }
            averages.put(entry.getKey(), count == 0 ? 0L : total / count);
        }
        return Map.copyOf(averages);
    }
}

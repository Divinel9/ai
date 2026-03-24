package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Monitors companion performance impact on the server.
 * Tracks tick time per system and disables expensive systems when TPS drops.
 */
public final class SafetyPerformanceMonitor {

    private static final long TARGET_TICK_NANOS = 50_000_000L; // 20 TPS = 50ms per tick
    private static final long WARNING_TICK_NANOS = 40_000_000L; // 80% of budget
    private static final double CRITICAL_TPS_THRESHOLD = 15.0;
    private static final int SAMPLE_WINDOW = 100;

    private final Map<String, SystemMetrics> systemMetrics = new ConcurrentHashMap<>();
    private final long[] tickSamples = new long[SAMPLE_WINDOW];
    private int sampleIndex;
    private int sampleCount;
    private boolean performanceDegraded;
    private int degradationEvents;

    /**
     * Record the start of a system's tick processing. Returns the start time in nanos.
     */
    public long startTiming() {
        return System.nanoTime();
    }

    /**
     * Record the end of a system's tick processing.
     *
     * @return the duration in nanoseconds
     */
    public long endTiming(String systemName, long startNanos) {
        if (systemName == null) {
            return 0;
        }
        long duration = System.nanoTime() - startNanos;
        try {
            SystemMetrics metrics = this.systemMetrics.computeIfAbsent(systemName, k -> new SystemMetrics());
            metrics.totalNanos += duration;
            metrics.tickCount++;
            if (duration > metrics.maxNanos) {
                metrics.maxNanos = duration;
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SafetyPerformanceMonitor: timing record failed for '{}'", systemName, e);
        }
        return duration;
    }

    /**
     * Record a tick duration sample.
     *
     * @return 0 if OK, 1 if TPS is degraded
     */
    public int recordTickDuration(long tickNanos) {
        try {
            this.tickSamples[this.sampleIndex] = tickNanos;
            this.sampleIndex = (this.sampleIndex + 1) % SAMPLE_WINDOW;
            if (this.sampleCount < SAMPLE_WINDOW) {
                this.sampleCount++;
            }

            double currentTps = estimateTps();
            if (currentTps < CRITICAL_TPS_THRESHOLD) {
                if (!this.performanceDegraded) {
                    this.performanceDegraded = true;
                    this.degradationEvents++;
                    AiCompanionMod.LOGGER.warn("SafetyPerformanceMonitor: TPS dropped to {}, enabling degraded mode",
                        String.format("%.1f", currentTps));
                }
                return 1;
            }
            this.performanceDegraded = false;
            return 0;
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Estimate current TPS from samples.
     */
    public double estimateTps() {
        if (this.sampleCount == 0) {
            return 20.0;
        }
        long total = 0;
        for (int i = 0; i < this.sampleCount; i++) {
            total += this.tickSamples[i];
        }
        double avgNanos = (double) total / this.sampleCount;
        if (avgNanos <= 0) {
            return 20.0;
        }
        return Math.min(20.0, 1_000_000_000.0 / avgNanos);
    }

    /**
     * Check if expensive systems should be disabled.
     */
    public boolean shouldThrottle() {
        return this.performanceDegraded;
    }

    /**
     * Check if a specific system is taking too much time.
     *
     * @return true if the system's average tick time exceeds the warning threshold percentage
     */
    public boolean isSystemExpensive(String systemName, double maxBudgetPercent) {
        if (systemName == null) {
            return false;
        }
        SystemMetrics metrics = this.systemMetrics.get(systemName);
        if (metrics == null || metrics.tickCount == 0) {
            return false;
        }
        double avgNanos = (double) metrics.totalNanos / metrics.tickCount;
        double budgetNanos = TARGET_TICK_NANOS * maxBudgetPercent;
        return avgNanos > budgetNanos;
    }

    /**
     * Get average tick time for a system in microseconds.
     */
    public long averageTickMicros(String systemName) {
        if (systemName == null) {
            return 0;
        }
        SystemMetrics metrics = this.systemMetrics.get(systemName);
        if (metrics == null || metrics.tickCount == 0) {
            return 0;
        }
        return (metrics.totalNanos / metrics.tickCount) / 1000;
    }

    /**
     * Build a report of all tracked system bottlenecks.
     */
    public Map<String, String> buildReport() {
        Map<String, String> report = new LinkedHashMap<>();
        report.put("estimatedTps", String.format("%.1f", estimateTps()));
        report.put("degraded", String.valueOf(this.performanceDegraded));
        report.put("degradationEvents", String.valueOf(this.degradationEvents));
        report.put("trackedSystems", String.valueOf(this.systemMetrics.size()));

        for (Map.Entry<String, SystemMetrics> entry : this.systemMetrics.entrySet()) {
            SystemMetrics m = entry.getValue();
            if (m.tickCount > 0) {
                long avgMicros = (m.totalNanos / m.tickCount) / 1000;
                report.put("system." + entry.getKey() + ".avgMicros", String.valueOf(avgMicros));
                report.put("system." + entry.getKey() + ".maxMicros", String.valueOf(m.maxNanos / 1000));
            }
        }
        return report;
    }

    /**
     * Reset all metrics.
     */
    public void reset() {
        this.systemMetrics.clear();
        this.sampleCount = 0;
        this.sampleIndex = 0;
        this.performanceDegraded = false;
    }

    public int degradationEvents() {
        return this.degradationEvents;
    }

    public boolean isPerformanceDegraded() {
        return this.performanceDegraded;
    }

    private static final class SystemMetrics {
        long totalNanos;
        long maxNanos;
        int tickCount;
    }
}

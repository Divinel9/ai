package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Tracks LLM API usage costs by counting tokens per request/response.
 * Supports configurable daily and hourly cost caps.
 */
public final class LlmCostTracker {
    private static final double INPUT_COST_PER_1K = 0.003D;
    private static final double OUTPUT_COST_PER_1K = 0.015D;
    private static final long ONE_HOUR_MS = 3_600_000L;
    private static final long ONE_DAY_MS = 86_400_000L;

    private final AtomicLong totalInputTokens = new AtomicLong();
    private final AtomicLong totalOutputTokens = new AtomicLong();
    private final AtomicLong totalRequests = new AtomicLong();

    private final AtomicLong hourlyInputTokens = new AtomicLong();
    private final AtomicLong hourlyOutputTokens = new AtomicLong();
    private final AtomicLong dailyInputTokens = new AtomicLong();
    private final AtomicLong dailyOutputTokens = new AtomicLong();

    private volatile long lastHourlyResetMs = System.currentTimeMillis();
    private volatile long lastDailyResetMs = System.currentTimeMillis();

    private volatile double hourlyCostCap = 1.0D;  // $1/hour default
    private volatile double dailyCostCap = 10.0D;   // $10/day default

    /**
     * Record a completed API call.
     */
    public void recordUsage(int inputTokens, int outputTokens) {
        resetWindowsIfNeeded();
        int safeInput = Math.max(0, inputTokens);
        int safeOutput = Math.max(0, outputTokens);

        totalInputTokens.addAndGet(safeInput);
        totalOutputTokens.addAndGet(safeOutput);
        totalRequests.incrementAndGet();

        hourlyInputTokens.addAndGet(safeInput);
        hourlyOutputTokens.addAndGet(safeOutput);
        dailyInputTokens.addAndGet(safeInput);
        dailyOutputTokens.addAndGet(safeOutput);
    }

    /**
     * Estimate cost for a given number of tokens.
     */
    public static double estimateCost(int inputTokens, int outputTokens) {
        return (Math.max(0, inputTokens) / 1000.0D) * INPUT_COST_PER_1K
            + (Math.max(0, outputTokens) / 1000.0D) * OUTPUT_COST_PER_1K;
    }

    public double getTotalCost() {
        return estimateCost((int) totalInputTokens.get(), (int) totalOutputTokens.get());
    }

    public double getHourlyCost() {
        resetWindowsIfNeeded();
        return estimateCost((int) hourlyInputTokens.get(), (int) hourlyOutputTokens.get());
    }

    public double getDailyCost() {
        resetWindowsIfNeeded();
        return estimateCost((int) dailyInputTokens.get(), (int) dailyOutputTokens.get());
    }

    /**
     * Returns true if hourly or daily cost cap would be exceeded by the estimated cost.
     */
    public boolean wouldExceedCap(int estimatedInputTokens, int estimatedOutputTokens) {
        resetWindowsIfNeeded();
        double additional = estimateCost(estimatedInputTokens, estimatedOutputTokens);
        return (getHourlyCost() + additional > hourlyCostCap)
            || (getDailyCost() + additional > dailyCostCap);
    }

    public void setHourlyCostCap(double cap) {
        this.hourlyCostCap = Math.max(0.0D, cap);
    }

    public void setDailyCostCap(double cap) {
        this.dailyCostCap = Math.max(0.0D, cap);
    }

    public double getHourlyCostCap() {
        return hourlyCostCap;
    }

    public double getDailyCostCap() {
        return dailyCostCap;
    }

    public long getTotalRequests() {
        return totalRequests.get();
    }

    public long getTotalInputTokens() {
        return totalInputTokens.get();
    }

    public long getTotalOutputTokens() {
        return totalOutputTokens.get();
    }

    public String getCostSummary() {
        resetWindowsIfNeeded();
        return String.format(
            "LLM cost[requests=%d, total=$%.4f, hourly=$%.4f/%s, daily=$%.4f/%s, tokens_in=%d, tokens_out=%d]",
            totalRequests.get(),
            getTotalCost(),
            getHourlyCost(), formatCap(hourlyCostCap),
            getDailyCost(), formatCap(dailyCostCap),
            totalInputTokens.get(),
            totalOutputTokens.get()
        );
    }

    private void resetWindowsIfNeeded() {
        long now = System.currentTimeMillis();
        if (now - lastHourlyResetMs >= ONE_HOUR_MS) {
            hourlyInputTokens.set(0L);
            hourlyOutputTokens.set(0L);
            lastHourlyResetMs = now;
        }
        if (now - lastDailyResetMs >= ONE_DAY_MS) {
            dailyInputTokens.set(0L);
            dailyOutputTokens.set(0L);
            lastDailyResetMs = now;
        }
    }

    private static String formatCap(double cap) {
        return String.format("$%.2f", cap);
    }
}

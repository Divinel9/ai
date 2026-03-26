package dev.aicompanion.mod.diagnostic;

import dev.aicompanion.mod.AiCompanionMod;

/**
 * Calculates 5 quality scores from accumulated RuntimeStats.
 * Each score is 0-100. Higher is better.
 */
public final class FeelScoreCalculator {

    /**
     * Immutable snapshot of the 5 feel-score dimensions.
     */
    public record FeelScore(
        int latency,       // 0-100: how fast actions start
        int grounding,     // 0-100: speech matches reality
        int continuity,    // 0-100: no stuck/stutter/unnecessary replan
        int judgment,      // 0-100: right priorities
        int memoryEffect   // 0-100: memory changes behavior
    ) {
        public int overall() {
            return (latency + grounding + continuity + judgment + memoryEffect) / 5;
        }

        @Override
        public String toString() {
            return String.format(
                "Latency=%d Grounding=%d Continuity=%d Judgment=%d Memory=%d Overall=%d",
                latency, grounding, continuity, judgment, memoryEffect, overall()
            );
        }
    }

    // ── Tuning constants ────────────────────────────────────────────────────

    /** Ideal first-action delay in ticks. <=3 ticks = perfect latency. */
    private static final long IDEAL_FIRST_ACTION_TICKS = 3L;
    /** Maximum first-action delay before latency hits 0. */
    private static final long MAX_FIRST_ACTION_TICKS = 60L;

    // ── Calculate ───────────────────────────────────────────────────────────

    /**
     * Calculates a FeelScore from the accumulated RuntimeStats.
     * Returns a baseline score (50 across the board) if insufficient data.
     */
    public FeelScore calculate(RuntimeStats stats) {
        if (stats == null) {
            return new FeelScore(50, 50, 50, 50, 50);
        }

        int latency = calculateLatency(stats);
        int grounding = calculateGrounding(stats);
        int continuity = calculateContinuity(stats);
        int judgment = calculateJudgment(stats);
        int memoryEffect = calculateMemoryEffect(stats);

        return new FeelScore(latency, grounding, continuity, judgment, memoryEffect);
    }

    /**
     * Logs the current FeelScore to the game log.
     */
    public void logScore(FeelScore score) {
        AiCompanionMod.LOGGER.info("[FEEL-SCORE] {}", score);
    }

    // ── Dimension calculators ───────────────────────────────────────────────

    private int calculateLatency(RuntimeStats stats) {
        if (stats.totalCommands == 0) return 50; // no data

        long avgFirstAction = stats.totalFirstActionDelayTicks / Math.max(1, stats.totalCommands);

        if (avgFirstAction <= IDEAL_FIRST_ACTION_TICKS) return 100;
        if (avgFirstAction >= MAX_FIRST_ACTION_TICKS) return 0;

        // Linear interpolation between ideal and max
        long range = MAX_FIRST_ACTION_TICKS - IDEAL_FIRST_ACTION_TICKS;
        long over = avgFirstAction - IDEAL_FIRST_ACTION_TICKS;
        return (int) (100 - (over * 100 / range));
    }

    private int calculateGrounding(RuntimeStats stats) {
        if (stats.speechCount == 0) return 50; // no data

        // Truthful ratio: truthfulSpeechCount / speechCount
        int truthful = (stats.truthfulSpeechCount * 100) / stats.speechCount;

        // Heavy penalty for false promises
        int falsePenalty = Math.min(50, stats.falsePromiseCount * 10);

        return clamp(truthful - falsePenalty);
    }

    private int calculateContinuity(RuntimeStats stats) {
        int totalEvents = stats.smoothCompletionCount + stats.stuckCount
            + stats.unnecessaryReplanCount + stats.directionChangeCount;

        if (totalEvents == 0) return 50; // no data

        // Smooth ratio
        int smoothRatio = (stats.smoothCompletionCount * 100) / totalEvents;

        // Penalties
        int stuckPenalty = Math.min(30, stats.stuckCount * 5);
        int replanPenalty = Math.min(20, stats.unnecessaryReplanCount * 3);
        int dirChangePenalty = Math.min(20, stats.directionChangeCount * 2);

        return clamp(smoothRatio - stuckPenalty - replanPenalty - dirChangePenalty);
    }

    private int calculateJudgment(RuntimeStats stats) {
        int totalPriority = stats.correctPriorityCount + stats.wrongPriorityCount;

        if (totalPriority == 0) return 50; // no data

        return clamp((stats.correctPriorityCount * 100) / totalPriority);
    }

    private int calculateMemoryEffect(RuntimeStats stats) {
        if (stats.totalDecisions == 0) return 50; // no data

        return clamp((stats.memoryInfluencedDecisions * 100) / stats.totalDecisions);
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(100, value));
    }
}

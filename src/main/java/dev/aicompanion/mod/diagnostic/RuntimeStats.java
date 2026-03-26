package dev.aicompanion.mod.diagnostic;

/**
 * Accumulates runtime statistics for FeelScore calculation.
 * All fields are package-private for direct access from FeelScoreCalculator.
 * Thread-safe enough for single-tick-thread usage.
 */
public final class RuntimeStats {

    // ── Latency ─────────────────────────────────────────────────────────────
    int totalCommands;
    long totalFirstActionDelayTicks;  // ticks from input to first skill start
    long totalCompletionTicks;        // ticks from input to skill completion

    // ── Grounding ───────────────────────────────────────────────────────────
    int speechCount;
    int truthfulSpeechCount;   // speech that matches actual outcome
    int falsePromiseCount;     // said "going" but didn't move, said "done" but failed

    // ── Continuity ──────────────────────────────────────────────────────────
    int stuckCount;                // times stuck detected
    int unnecessaryReplanCount;
    int directionChangeCount;      // rapid direction changes
    int smoothCompletionCount;     // completed without issues

    // ── Judgment ─────────────────────────────────────────────────────────────
    int correctPriorityCount;   // safety > task, player command > idle
    int wrongPriorityCount;

    // ── Memory Effect ───────────────────────────────────────────────────────
    int memoryInfluencedDecisions;  // planner used memory context
    int totalDecisions;

    // ── Command timing state (transient, not accumulated) ───────────────────
    private long commandStartTick = -1L;
    private boolean firstActionRecorded = false;

    // ── Recording methods ───────────────────────────────────────────────────

    /**
     * Called when a player command is received (before routing).
     */
    public void recordCommandStart(long tick) {
        this.commandStartTick = tick;
        this.firstActionRecorded = false;
        this.totalCommands++;
    }

    /**
     * Called when the first skill tick fires after a command.
     */
    public void recordFirstAction(long tick) {
        if (commandStartTick >= 0 && !firstActionRecorded) {
            totalFirstActionDelayTicks += (tick - commandStartTick);
            firstActionRecorded = true;
        }
    }

    /**
     * Called when a skill completes (success or failure).
     */
    public void recordCompletion(long tick, boolean success) {
        if (commandStartTick >= 0) {
            totalCompletionTicks += (tick - commandStartTick);
        }
        if (success) {
            smoothCompletionCount++;
        }
    }

    /**
     * Called after each speech delivery with truth-check result.
     */
    public void recordSpeech(boolean truthful) {
        speechCount++;
        if (truthful) {
            truthfulSpeechCount++;
        } else {
            falsePromiseCount++;
        }
    }

    /**
     * Called when a stuck/stall is detected.
     */
    public void recordStuck() {
        stuckCount++;
    }

    /**
     * Called when a smooth (no-issue) completion occurs.
     */
    public void recordSmooth() {
        smoothCompletionCount++;
    }

    /**
     * Called when an unnecessary replan happens (same skill, same args).
     */
    public void recordUnnecessaryReplan() {
        unnecessaryReplanCount++;
    }

    /**
     * Called when a rapid direction change is detected.
     */
    public void recordDirectionChange() {
        directionChangeCount++;
    }

    /**
     * Called when a priority decision is made.
     */
    public void recordPriorityDecision(boolean correct) {
        if (correct) {
            correctPriorityCount++;
        } else {
            wrongPriorityCount++;
        }
    }

    /**
     * Called when the planner makes a decision with/without memory influence.
     */
    public void recordDecision(boolean memoryInfluenced) {
        totalDecisions++;
        if (memoryInfluenced) {
            memoryInfluencedDecisions++;
        }
    }

    /**
     * Resets all accumulated stats. Called on lifecycle reset.
     */
    public void reset() {
        totalCommands = 0;
        totalFirstActionDelayTicks = 0;
        totalCompletionTicks = 0;
        speechCount = 0;
        truthfulSpeechCount = 0;
        falsePromiseCount = 0;
        stuckCount = 0;
        unnecessaryReplanCount = 0;
        directionChangeCount = 0;
        smoothCompletionCount = 0;
        correctPriorityCount = 0;
        wrongPriorityCount = 0;
        memoryInfluencedDecisions = 0;
        totalDecisions = 0;
        commandStartTick = -1L;
        firstActionRecorded = false;
    }
}

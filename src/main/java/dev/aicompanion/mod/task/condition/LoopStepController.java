package dev.aicompanion.mod.task.condition;

public final class LoopStepController {
    public static final int LOOP_MAX_ITERATIONS = 100;

    public boolean shouldContinueLoop(PlanLoopCondition exitCondition, int currentIteration) {
        int safeIteration = Math.max(0, currentIteration);
        if (safeIteration >= LOOP_MAX_ITERATIONS) {
            return false;
        }
        if (exitCondition == null) {
            return true;
        }
        return switch (exitCondition.mode()) {
            case UNTIL_ITERATIONS -> safeIteration < exitCondition.threshold();
            case UNTIL_FALSE -> !exitCondition.satisfied();
        };
    }

    public record PlanLoopCondition(LoopMode mode, int threshold, boolean satisfied) {
        public PlanLoopCondition {
            mode = mode == null ? LoopMode.UNTIL_ITERATIONS : mode;
            threshold = Math.max(0, threshold);
        }
    }

    public enum LoopMode {
        UNTIL_ITERATIONS,
        UNTIL_FALSE
    }
}

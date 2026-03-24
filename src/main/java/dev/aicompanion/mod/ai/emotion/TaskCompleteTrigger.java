package dev.aicompanion.mod.ai.emotion;

public final class TaskCompleteTrigger {
    static final int TASK_COMPLETE_EXCITED_DURATION = 1200;
    private static final String STATUS_PREFIX = "emotion:trigger=task_complete:task=";
    private static final String UNKNOWN_TASK = "unknown";

    public EmotionTransition onTaskComplete() {
        return new EmotionTransition(EmotionState.EXCITED, TASK_COMPLETE_EXCITED_DURATION);
    }

    public EmotionState onTaskComplete(String taskType) {
        return onTaskComplete().state();
    }

    public String emitCode(String taskType) {
        String normalized = taskType == null || taskType.isBlank()
            ? UNKNOWN_TASK
            : taskType.trim().toLowerCase(java.util.Locale.ROOT).replace(' ', '_');
        return STATUS_PREFIX + normalized;
    }

    public int durationTicks() {
        return TASK_COMPLETE_EXCITED_DURATION;
    }

    public record EmotionTransition(EmotionState state, int durationTicks) {}
}

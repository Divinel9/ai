package dev.aicompanion.mod.gather;

final class FarmingInterruptHandler {
    static final int INTERRUPT_RESUME_DELAY_TICKS = 40;

    record InterruptPlan(String interruptType, String currentTask, String action, long resumeDelayTicks) {}

    InterruptPlan handleInterrupt(String interruptType, String currentTask) {
        String normalizedInterrupt = normalize(interruptType);
        String normalizedTask = normalize(currentTask);
        String action = switch (normalizedInterrupt) {
            case "mob", "hostile" -> "pause_and_evade";
            case "owner_call", "player_call" -> "pause_and_follow";
            case "weather", "storm" -> "pause_and_shelter";
            default -> "pause_and_resume";
        };
        return new InterruptPlan(normalizedInterrupt, normalizedTask, action, INTERRUPT_RESUME_DELAY_TICKS);
    }

    String emitCode(InterruptPlan plan) {
        InterruptPlan normalized = plan == null ? new InterruptPlan("interrupt", "task", "pause_and_resume", INTERRUPT_RESUME_DELAY_TICKS) : plan;
        return "farm:interrupt:type=" + normalized.interruptType()
            + ":task=" + normalized.currentTask()
            + ":action=" + normalized.action()
            + ":resume=" + normalized.resumeDelayTicks();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}

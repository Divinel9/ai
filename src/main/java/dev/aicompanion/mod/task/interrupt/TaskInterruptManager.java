package dev.aicompanion.mod.task.interrupt;

import java.util.Optional;

public final class TaskInterruptManager {
    private InterruptState state;
    private String urgentTask = "";

    public record InterruptState(String pausedTask, int progress, long pauseTick) {
    }

    public Optional<InterruptState> interrupt(String currentTask, int currentProgress, String urgentTask) {
        return interrupt(currentTask, currentProgress, urgentTask, System.currentTimeMillis());
    }

    public Optional<InterruptState> interrupt(String currentTask, int currentProgress, String urgentTask, long pauseTick) {
        if (currentTask == null || currentTask.isBlank() || urgentTask == null || urgentTask.isBlank()) {
            return Optional.empty();
        }
        this.state = new InterruptState(currentTask, Math.max(0, currentProgress), Math.max(0L, pauseTick));
        this.urgentTask = urgentTask;
        return Optional.of(this.state);
    }

    public Optional<InterruptState> resume() {
        InterruptState paused = this.state;
        this.state = null;
        this.urgentTask = "";
        return Optional.ofNullable(paused);
    }

    public boolean isInterrupted() {
        return this.state != null && !this.urgentTask.isBlank();
    }

    public String emitCode(String currentTask, String reason) {
        String safeTask = currentTask == null || currentTask.isBlank() ? "task" : currentTask;
        String safeReason = reason == null || reason.isBlank() ? "unknown" : reason;
        return "task:interrupted:name=" + safeTask + ":reason=" + safeReason;
    }
}

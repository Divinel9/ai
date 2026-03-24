package dev.aicompanion.mod.task;

public final class TaskPauseResumeController {
    public PauseState describe(boolean paused, long changedAtTick) {
        return new PauseState(paused, paused ? "paused" : "running", Math.max(0L, changedAtTick));
    }

    public record PauseState(boolean paused, String mode, long changedAtTick) {
        public String statusCode() {
            return "task:pause_resume:paused=" + this.paused + ":mode=" + this.mode + ":tick=" + this.changedAtTick;
        }
    }
}

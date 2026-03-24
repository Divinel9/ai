package dev.aicompanion.mod.task;

public final class TaskAbortHandler {
    public AbortDecision abort(CompanionTask task, String reason) {
        String fallback = TaskSurfaceSupport.domain(task).equals("combat") ? "retreat" : "wait";
        return new AbortDecision(task != null, TaskRound2Support.normalize(reason), fallback);
    }

    public record AbortDecision(boolean aborted, String reason, String fallback) {
        public String statusCode() {
            return "task:abort:aborted=" + this.aborted + ":reason=" + this.reason + ":fallback=" + this.fallback;
        }
    }
}

package dev.aicompanion.mod.task;

import com.google.gson.JsonObject;

public final class TaskInterruptRecovery {
    public RecoveryPlan capture(CompanionTask task, long currentTick, String reason) {
        if (task == null) {
            return new RecoveryPlan(null, null, "task:recovery:none");
        }
        JsonObject resumeParams = task.params();
        resumeParams.addProperty("resume_reason", reason == null ? "interrupted" : reason);
        CompanionTask resumeTask = new CompanionTask(
            task.actionId(),
            task.goal(),
            task.source(),
            resumeParams,
            Math.max(0L, currentTick),
            "resume"
        );
        resumeTask.setPriority(task.priority());
        resumeTask.setMaxRetries(task.maxRetries());
        resumeTask.setTimeCondition(task.timeCondition());
        CompanionTask fallback = TaskSurfaceSupport.createAutoTask(
            "AUTO_EXPLORE",
            "recover_context",
            "interrupt_recovery",
            new JsonObject(),
            currentTick,
            TaskPriority.LOW
        );
        return new RecoveryPlan(resumeTask, fallback, "task:recovery:captured=" + task.actionId());
    }

    public void recover(CompanionTaskQueue queue, RecoveryPlan plan) {
        if (queue == null || plan == null) {
            return;
        }
        if (plan.resumeTask() != null) {
            queue.enqueueCritical(plan.resumeTask());
        } else if (plan.fallbackTask() != null) {
            queue.enqueue(plan.fallbackTask());
        }
    }

    public record RecoveryPlan(CompanionTask resumeTask, CompanionTask fallbackTask, String statusCode) {
        public RecoveryPlan {
            statusCode = statusCode == null ? "" : statusCode;
        }
    }
}

package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.TaskStatus;
public final class TaskCompletionCelebrator {
    private int lastCompletedCount;
    public void tick(CompanionEntity companion) {
        int current = (int) companion.getTaskQueue().snapshot().stream().filter(t -> t.status() == TaskStatus.COMPLETED).count();
        if (current > this.lastCompletedCount && this.lastCompletedCount > 0) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("celebration:task_complete:total=" + current);
        }
        this.lastCompletedCount = current;
    }
}

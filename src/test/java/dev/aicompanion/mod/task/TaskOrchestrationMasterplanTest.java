package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.history.TaskHistory;
import dev.aicompanion.mod.task.preemption.TaskPreemptionManager;
import dev.aicompanion.mod.task.retry.TaskRetryPolicy;
import dev.aicompanion.mod.task.timeout.TaskTimeoutManager;
import org.junit.jupiter.api.Test;

final class TaskOrchestrationMasterplanTest {
    @Test
    void priorityAndPreemptionSupportCriticalFirstRuntime() {
        CompanionTask active = new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 0L, "");
        active.setPriority(TaskPriority.NORMAL);
        CompanionTask urgent = new CompanionTask("OBSERVE_WORLD", "alert", "test", new JsonObject(), 1L, "");
        urgent.setPriority(TaskPriority.CRITICAL);

        TaskPreemptionManager manager = new TaskPreemptionManager();
        assertTrue(TaskPriority.CRITICAL.isHigherThan(TaskPriority.HIGH));
        assertTrue(manager.preempt(active, urgent));
        assertEquals(active.id(), manager.resume().orElseThrow());
    }

    @Test
    void timeoutAndRetryPoliciesEmitStructuredCodes() {
        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 10L, "");
        task.setMaxDurationTicks(50L);
        task.setMaxRetries(2);
        task.incrementRetry();

        TaskTimeoutManager timeoutManager = new TaskTimeoutManager();
        TaskRetryPolicy retryPolicy = new TaskRetryPolicy();

        assertTrue(timeoutManager.isTimedOut(task, 70L));
        assertEquals("task:timeout:name=BUILD_STRUCTURE:elapsed=60", timeoutManager.emitTimeoutCode(task.actionId(), 60L));
        assertTrue(retryPolicy.shouldRetry(task));
        assertEquals("task:retry:name=BUILD_STRUCTURE:attempt=2", retryPolicy.emitRetryCode(task.actionId(), 2));
    }

    @Test
    void historyFailureReasonAndSummaryStayStructured() {
        TaskHistory history = new TaskHistory();
        for (int i = 0; i < 25; i++) {
            history.record(new TaskHistory.TaskRecord("task-" + i, i % 2 == 0 ? "completed" : "failed", i, i, i % 2 == 0 ? "" : "timeout"));
        }

        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 0L, "");
        task.markFailed(30L, "path blocked");
        task.setResultSummary("build:partial:2/5");

        assertEquals(20, history.getHistory().size());
        assertEquals(FailureReason.PATH_BLOCKED, FailureReason.categorize(new IllegalStateException("path blocked by lava")));
        assertTrue(new TaskResultSummary().summarize(task).contains("detail=build:partial:2/5"));
        assertFalse(history.getHistory().get(0).success());
    }
}

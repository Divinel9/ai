package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.List;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class TaskLifecyclePhase39Test {
    @Test
    void taskPriorityEnumExposesExpectedOrder() {
        assertEquals(0, TaskPriority.CRITICAL.level());
        assertTrue(TaskPriority.CRITICAL.compareTo(TaskPriority.LOW) < 0);
        assertEquals(4, TaskPriority.values().length);
    }

    @Test
    void companionTaskDefaultsPersistAcrossNbt() {
        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 10L, "");

        CompanionTask restored = CompanionTask.fromNbt(task.toNbt());

        assertEquals(TaskPriority.NORMAL, restored.priority());
        assertEquals(-1L, restored.maxDurationTicks());
        assertEquals("any", restored.timeCondition());
    }

    @Test
    void companionTaskPersistsPriorityDurationRetryAndTimeCondition() {
        CompanionTask task = new CompanionTask("WAIT", "wait", "test", new JsonObject(), 10L, "");
        task.setPriority(TaskPriority.HIGH);
        task.setMaxDurationTicks(200L);
        task.setMaxRetries(3);
        task.incrementRetry();
        task.setTimeCondition("night");

        CompanionTask restored = CompanionTask.fromNbt(task.toNbt());

        assertEquals(TaskPriority.HIGH, restored.priority());
        assertEquals(200L, restored.maxDurationTicks());
        assertEquals(1, restored.retryCount());
        assertEquals(3, restored.maxRetries());
        assertEquals("night", restored.timeCondition());
    }

    @Test
    void retryPolicyStopsAtMaxRetries() {
        CompanionTask task = new CompanionTask("GATHER", "gather", "test", new JsonObject(), 10L, "");
        task.setMaxRetries(2);

        assertTrue(task.canRetry());
        task.incrementRetry();
        assertTrue(task.canRetry());
        task.incrementRetry();
        assertFalse(task.canRetry());
    }

    @Test
    void timeConditionChecksDayAndNightWindows() {
        CompanionTask dayTask = new CompanionTask("BUILD", "build", "test", new JsonObject(), 10L, "");
        dayTask.setTimeCondition("day");
        CompanionTask nightTask = new CompanionTask("SLEEP", "sleep", "test", new JsonObject(), 10L, "");
        nightTask.setTimeCondition("night");

        assertTrue(dayTask.isExecutableAt(6000L));
        assertFalse(dayTask.isExecutableAt(15000L));
        assertTrue(nightTask.isExecutableAt(15000L));
    }

    @Test
    void failureReasonFactoryFallsBackToUnknown() {
        assertEquals(FailureReason.TIMEOUT, FailureReason.fromString("timeout"));
        assertEquals(FailureReason.BLOCKED, FailureReason.fromString("BLOCKED"));
        assertEquals(FailureReason.UNKNOWN, FailureReason.fromString("xyz"));
    }

    @Test
    void enqueueCriticalMovesActiveHeadBehindCriticalTask() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        CompanionTask active = new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 10L, "");
        CompanionTask critical = new CompanionTask("OBSERVE_WORLD", "alert", "test", new JsonObject(), 11L, "");
        critical.setPriority(TaskPriority.CRITICAL);
        queue.enqueue(active);
        queue.markHeadActive(12L);

        queue.enqueueCritical(critical);

        assertEquals("OBSERVE_WORLD", queue.peek().orElseThrow().actionId());
        assertEquals(TaskStatus.PENDING, queue.snapshot().get(1).status());
    }

    @Test
    void tickTimeoutsFailsExpiredActiveTask() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 10L, "");
        task.setMaxDurationTicks(100L);
        queue.enqueue(task);
        queue.markHeadActive(20L);

        queue.tickTimeouts(150L);

        assertEquals(TaskStatus.FAILED, queue.lastTerminalTask().orElseThrow().status());
    }

    @Test
    void autoRetryRequeuesFailedHeadWhenRetryBudgetExists() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 10L, "");
        task.setMaxRetries(1);
        queue.enqueue(task);
        queue.markHeadActive(11L);

        queue.failHead(12L, "blocked");

        assertEquals(TaskStatus.PENDING, queue.peek().orElseThrow().status());
        assertEquals(1, queue.peek().orElseThrow().retryCount());
    }

    @Test
    void historyTracksOnlyMostRecentTenTasks() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        for (int i = 0; i < 12; i++) {
            queue.enqueue(new CompanionTask("TASK_" + i, "goal", "test", new JsonObject(), i, ""));
            queue.markHeadActive(i + 1L);
            queue.completeHead(i + 2L, "done");
        }

        assertEquals(10, queue.getTaskHistory().size());
        assertEquals("TASK_11", queue.getTaskHistory().get(queue.getTaskHistory().size() - 1).actionId());
    }

    @Test
    void computesAverageCompletionAndEtaFromHistory() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        completeTask(queue, "gather", 0L, 100L);
        completeTask(queue, "gather", 200L, 400L);
        completeTask(queue, "gather", 500L, 800L);
        CompanionTask active = new CompanionTask("gather", "goal", "test", new JsonObject(), 900L, "");
        queue.enqueue(active);
        queue.markHeadActive(950L);

        assertEquals(200L, queue.computeAverageCompletionTicks("gather").orElseThrow());
        assertEquals(150L, queue.estimateCompletionTicks(950L).orElseThrow());
    }

    @Test
    void queueSupportsChainNbtCancelSummaryAndBatchOrdering() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        CompanionTask followUp = new CompanionTask("REPAIR_SCAN", "repair", "auto", new JsonObject(), 0L, "");
        queue.registerConditionalChain("BUILD_STRUCTURE", followUp, null);
        CompanionTask low = new CompanionTask("LOW_TASK", "goal", "test", new JsonObject(), 10L, "");
        low.setPriority(TaskPriority.LOW);
        CompanionTask high = new CompanionTask("HIGH_TASK", "goal", "test", new JsonObject(), 11L, "");
        high.setPriority(TaskPriority.HIGH);
        queue.enqueueBatch(List.of(low, high));
        queue.cancelByActionId("HIGH_TASK", 20L, "cancelled");

        NbtCompound nbt = new NbtCompound();
        queue.writeNbt(nbt);
        CompanionTaskQueue restored = new CompanionTaskQueue();
        restored.readNbt(nbt);
        restored.cancelByActionId("LOW_TASK", 21L, "trim");
        restored.enqueue(new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 30L, ""));
        restored.markHeadActive(31L);
        restored.completeHead(40L, "done");

        assertTrue(restored.snapshotSummary().contains("queue_size="));
        assertEquals("REPAIR_SCAN", restored.peek().orElseThrow().actionId());
    }

    private static void completeTask(CompanionTaskQueue queue, String actionId, long createdAt, long completedAt) {
        queue.enqueue(new CompanionTask(actionId, "goal", "test", new JsonObject(), createdAt, ""));
        queue.markHeadActive(createdAt + 1L);
        queue.completeHead(completedAt, "done");
    }
}

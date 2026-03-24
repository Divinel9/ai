package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

final class CompanionTaskChainTest {
    @Test
    void emptyQueueHasNoTerminalTask() {
        CompanionTaskQueue queue = new CompanionTaskQueue();

        assertTrue(queue.lastTerminalTask().isEmpty());
    }

    @Test
    void completedTaskIsReturnedAsLastTerminal() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "test", "user", new JsonObject(), 10L, "");

        queue.offer(task);
        task.markCompleted(20L, "done");

        assertTrue(queue.lastTerminalTask().isPresent());
        assertEquals("BUILD_STRUCTURE", queue.lastTerminalTask().orElseThrow().actionId());
    }

    @Test
    void failedTaskIsReturnedAsLastTerminal() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        CompanionTask task = new CompanionTask("DIG_TERRAIN", "test", "user", new JsonObject(), 10L, "");

        queue.offer(task);
        task.markFailed(20L, "obstacle");

        assertTrue(queue.lastTerminalTask().isPresent());
        assertEquals("DIG_TERRAIN", queue.lastTerminalTask().orElseThrow().actionId());
    }

    @Test
    void latestTerminalTaskWins() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        CompanionTask first = new CompanionTask("BUILD_STRUCTURE", "first", "user", new JsonObject(), 10L, "");
        CompanionTask second = new CompanionTask("DIG_TERRAIN", "second", "user", new JsonObject(), 11L, "");

        queue.offer(first);
        first.markCompleted(20L, "done");
        queue.offer(second);
        second.markFailed(21L, "reason");

        assertEquals("DIG_TERRAIN", queue.lastTerminalTask().orElseThrow().actionId());
    }

    @Test
    void pendingTaskNotTerminal() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        queue.offer(new CompanionTask("BUILD_STRUCTURE", "test", "user", new JsonObject(), 10L, ""));

        assertTrue(queue.lastTerminalTask().isEmpty());
    }

    @Test
    void terminalTaskPreservesResultSummary() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "test", "user", new JsonObject(), 10L, "");
        task.setResultSummary("build:complete:15");

        queue.offer(task);
        task.markCompleted(20L, "done");

        assertEquals("build:complete:15", queue.lastTerminalTask().orElseThrow().resultSummary());
    }

    @Test
    void completedTaskEnqueuesRegisteredFollowUp() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        queue.registerChain(
            "BUILD_STRUCTURE",
            new CompanionTask("REPAIR_SCAN", "repair_scan", "auto_chain", new JsonObject(), 0L, "")
        );
        queue.offer(new CompanionTask("BUILD_STRUCTURE", "test", "user", new JsonObject(), 10L, ""));

        queue.markHeadActive(11L);
        queue.completeHead(12L, "done");

        assertEquals("BUILD_STRUCTURE", queue.lastTerminalTask().orElseThrow().actionId());
        assertEquals("REPAIR_SCAN", queue.peek().orElseThrow().actionId());
    }
}

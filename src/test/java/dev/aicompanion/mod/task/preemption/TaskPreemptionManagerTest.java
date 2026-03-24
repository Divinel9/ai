package dev.aicompanion.mod.task.preemption;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TaskPreemptionManagerTest {
    private final TaskPreemptionManager manager = new TaskPreemptionManager();

    @Test
    void preemptThenResumeReturnsOriginalTask() {
        assertTrue(manager.preempt("build", "combat"));
        assertEquals("build", manager.resume().orElseThrow());
    }

    @Test
    void fourthPreemptIsRejected() {
        assertTrue(manager.preempt("a", "u1"));
        assertTrue(manager.preempt("b", "u2"));
        assertTrue(manager.preempt("c", "u3"));
        assertFalse(manager.preempt("d", "u4"));
    }

    @Test
    void resumeOnEmptyStackIsEmpty() {
        assertTrue(manager.resume().isEmpty());
    }
}

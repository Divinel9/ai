package dev.aicompanion.mod.task.parallel;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import org.junit.jupiter.api.Test;

final class ParallelSlotManagerTest {
    @Test
    void testSlotAssignAndRelease() {
        ParallelSlotManager manager = new ParallelSlotManager();
        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 0L, "");
        assertTrue(manager.assignSlot(task, 0));
        manager.releaseSlot(0);
        assertFalse(manager.taskAt(0).isPresent());
    }
}

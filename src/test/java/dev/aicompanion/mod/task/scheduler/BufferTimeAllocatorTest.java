package dev.aicompanion.mod.task.scheduler;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;
import org.junit.jupiter.api.Test;

final class BufferTimeAllocatorTest {
    @Test
    void testHighRiskMoreBuffer() {
        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 0L, "");
        task.setPriority(TaskPriority.HIGH);

        assertTrue(new BufferTimeAllocator().allocateBuffer(task, 0.8F) > new BufferTimeAllocator().allocateBuffer(task, 0.1F));
    }
}

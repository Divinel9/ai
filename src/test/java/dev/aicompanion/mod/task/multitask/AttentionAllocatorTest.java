package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class AttentionAllocatorTest {
    @Test
    void testEqualAllocation() {
        Map<String, Float> allocation = new AttentionAllocator().allocateAttention(
            List.of(
                new CompanionTask("A", "a", "test", new JsonObject(), 0L, ""),
                new CompanionTask("B", "b", "test", new JsonObject(), 0L, "")
            ),
            AttentionAllocator.TOTAL_ATTENTION_CAPACITY
        );

        assertEquals(0.5f, allocation.values().iterator().next(), 0.0001f);
    }
}

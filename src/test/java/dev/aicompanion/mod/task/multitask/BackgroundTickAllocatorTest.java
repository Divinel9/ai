package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class BackgroundTickAllocatorTest {
    @Test
    void testTicksDistributed() {
        Map<String, Integer> ticks = new BackgroundTickAllocator().allocateTicks(
            List.of(
                new CompanionTask("A", "a", "test", new JsonObject(), 0L, ""),
                new CompanionTask("B", "b", "test", new JsonObject(), 0L, "")
            ),
            8
        );

        assertEquals(2, ticks.size());
    }
}

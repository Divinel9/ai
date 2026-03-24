package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.task.TaskPriority;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class PriorityInversionPreventerTest {
    @Test
    void testPriorityInherited() {
        Map<String, TaskPriority> priorities = new HashMap<>();
        priorities.put("low", TaskPriority.LOW);
        priorities.put("high", TaskPriority.CRITICAL);

        new PriorityInversionPreventer().checkAndPrevent(priorities, Map.of("lock", List.of("low", "high")));

        assertEquals(TaskPriority.CRITICAL, priorities.get("low"));
    }
}

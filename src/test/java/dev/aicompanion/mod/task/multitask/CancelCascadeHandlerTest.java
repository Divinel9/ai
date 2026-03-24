package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class CancelCascadeHandlerTest {
    @Test
    void testDependentTasksCancelled() {
        List<String> cancelled = new CancelCascadeHandler().cascadeCancel("root", Map.of("a", List.of("root"), "b", List.of("a")));
        assertTrue(cancelled.contains("a"));
    }
}

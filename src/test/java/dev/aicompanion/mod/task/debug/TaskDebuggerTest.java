package dev.aicompanion.mod.task.debug;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class TaskDebuggerTest {
    private final TaskDebugger debugger = new TaskDebugger();

    @Test
    void timeoutMapsToWorkloadCause() {
        assertEquals("workload_exceeded", debugger.diagnose("build", "timeout", Map.of()).cause());
    }

    @Test
    void resourceMapsToResourceCause() {
        assertEquals("resource_shortage", debugger.diagnose("build", "resource", Map.of()).cause());
    }

    @Test
    void unknownErrorFallsBackToUnknown() {
        assertTrue(debugger.diagnose("build", "mystery", Map.of()).toStatusCode().contains("cause=unknown"));
    }
}

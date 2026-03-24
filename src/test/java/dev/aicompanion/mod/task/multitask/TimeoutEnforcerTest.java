package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class TimeoutEnforcerTest {
    @Test
    void testTimedOutTaskReturned() {
        List<String> timedOut = new TimeoutEnforcer().enforceTimeouts(Map.of("mine", 0L), Map.of("mine", 5L), 6L);
        assertTrue(timedOut.contains("mine"));
    }
}

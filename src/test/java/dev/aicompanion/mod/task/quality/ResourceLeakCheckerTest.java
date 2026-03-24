package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class ResourceLeakCheckerTest {
    @Test
    void testStaleReservationDetected() {
        List<String> leaks = new ResourceLeakChecker().checkLeaks(
            Map.of("iron", 12),
            Map.of("iron", 0L),
            ResourceLeakChecker.LEAK_TIMEOUT_TICKS + 1L
        );

        assertEquals(1, leaks.size());
        assertTrue(leaks.get(0).startsWith("quality:resource_leak:key=iron"));
    }
}

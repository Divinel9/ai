package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class DomainQuotaManagerTest {
    @Test
    void testQuotaExceeded() {
        boolean allowed = new DomainQuotaManager().canExecute("build", Map.of("build", 5), Map.of("build", 5));
        assertFalse(allowed);
    }
}

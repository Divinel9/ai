package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class AnimalSystemHealthCheckTest {
    @Test
    void testGenerateSystemStatus() {
        AnimalSystemHealthCheck healthCheck = new AnimalSystemHealthCheck();

        assertEquals("animal:system_status:pens=2:state=animal.system.ok:grade=ok", healthCheck.generateSystemStatus(List.of("primary", "overflow")));
    }
}

package dev.aicompanion.mod.observation.scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class BaseSecurityScannerTest {
    @Test
    void testDetectsUnlitArea() {
        BaseSecurityScanner.SecurityReport report = BaseSecurityScanner.assessMetrics(3, 1, 2);
        assertEquals(3, report.darkSpots().size());
        assertEquals("observation:base_security:dark=3:entrances=1:spawnable=2", report.statusCode());
    }
}

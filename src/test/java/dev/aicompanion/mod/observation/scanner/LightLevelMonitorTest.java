package dev.aicompanion.mod.observation.scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class LightLevelMonitorTest {
    @Test
    void testDarkSpotsReported() {
        LightLevelMonitor.LightReport report = LightLevelMonitor.monitorLevels(List.of(10, 6, 4, 8));
        assertEquals(2, report.darkSpots().size());
        assertEquals(7, report.averageLightLevel());
    }
}

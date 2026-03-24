package dev.aicompanion.mod.observation.scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class VillagerActivityMonitorTest {
    @Test
    void testFarmerVillagerDetected() {
        VillagerActivityMonitor.VillagerActivity activity = VillagerActivityMonitor.monitorVillager("farmer", true, false);
        assertEquals("farmer", activity.profession());
        assertTrue(activity.active());
    }
}

package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingEmergencyHarvestTest {
    @Test
    void testTriggerEmergencyHarvest() {
        FarmingEmergencyHarvest harvest = new FarmingEmergencyHarvest();

        assertEquals("farm:emergency_harvest:targets=3", harvest.emitCode(3));
    }
}

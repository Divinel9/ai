package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UtilityBeaconAdvisorTest {
    @Test
    void testAdviseBeaconSetup() {
        UtilityBeaconAdvisor advisor = new UtilityBeaconAdvisor();

        assertEquals("utility:beacon:layers=4:effect=haste", advisor.emitCode(advisor.adviseBeaconSetup(164, "haste")));
    }
}

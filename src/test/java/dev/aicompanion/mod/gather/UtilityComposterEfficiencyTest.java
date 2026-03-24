package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UtilityComposterEfficiencyTest {
    @Test
    void testCalculateEfficiency() {
        UtilityComposterEfficiency efficiency = new UtilityComposterEfficiency();

        assertEquals("utility:composter:item=wheat:efficiency=0.85", efficiency.emitCode("wheat", efficiency.calculateEfficiency("wheat", 8)));
    }
}

package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class FarmingIrrigationEfficiencyTest {
    @Test
    void testCalculateEfficiency() {
        FarmingIrrigationEfficiency efficiency = new FarmingIrrigationEfficiency();

        double optimal = efficiency.calculateEfficiency(2, 16);
        double poor = efficiency.calculateEfficiency(1, 64);

        assertTrue(optimal > poor);
        assertTrue(optimal > 0.9D);
    }
}

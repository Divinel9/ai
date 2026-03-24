package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingWeatherImpactTest {
    @Test
    void testAssessWeatherImpact() {
        FarmingWeatherImpact impact = new FarmingWeatherImpact();

        assertEquals(1.15D, impact.assessWeatherImpact("rain", "wheat"));
        assertEquals(0.85D, impact.assessWeatherImpact("thunder", "carrot"));
        assertEquals("farm:weather:weather=rain:crop=wheat:impact=1.15", impact.emitCode("rain", "wheat", 1.15D));
    }
}

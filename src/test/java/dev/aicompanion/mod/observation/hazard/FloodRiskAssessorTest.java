package dev.aicompanion.mod.observation.hazard;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class FloodRiskAssessorTest {
    @Test
    void testLowGroundNearWaterHighRisk() {
        double risk = FloodRiskAssessor.assessFloodRisk(30, 16, 4);
        assertTrue(risk >= FloodRiskAssessor.FLOOD_RISK_HIGH);
    }
}

package dev.aicompanion.mod.observation.hazard;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class LightningStrikeRiskTest {
    @Test
    void testExposedHighGroundRisk() {
        double risk = LightningStrikeRisk.assessLightningRisk(true, 1.0D, 16);
        assertTrue(risk >= LightningStrikeRisk.LIGHTNING_HIGH_RISK);
    }
}

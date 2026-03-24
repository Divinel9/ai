package dev.aicompanion.mod.observation.hazard;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ExplosionDamageAssessorTest {
    @Test
    void testCreeperBlastRadius() {
        ExplosionDamageAssessor.ExplosionReport report = ExplosionDamageAssessor.assessDamage(ExplosionDamageAssessor.CREEPER_EXPLOSION_POWER, 10, 2);
        assertTrue(report.blastRadius() >= 6);
    }
}

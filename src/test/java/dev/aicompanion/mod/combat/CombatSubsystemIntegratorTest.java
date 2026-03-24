package dev.aicompanion.mod.combat;

import org.junit.jupiter.api.Test;

final class CombatSubsystemIntegratorTest {
    @Test
    void tickHandlesNullCompanion() {
        new CombatSubsystemIntegrator().tick(null);
    }
}

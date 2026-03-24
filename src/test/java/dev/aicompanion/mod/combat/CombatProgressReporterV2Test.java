package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatProgressReporterV2Test {
    @Test
    void testKillCountReport() {
        assertTrue(new CombatProgressReporter().reportKillCount(3, 2).contains("combat.kill_report"));
    }
}

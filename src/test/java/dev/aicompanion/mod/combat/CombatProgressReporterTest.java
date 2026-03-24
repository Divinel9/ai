package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatProgressReporterTest {
    @Test void halfDefeated() { assertEquals("combat:progress:half_defeated", new CombatProgressReporter().checkProgress(0.45f, 100L).orElseThrow()); }
    @Test void almostDefeated() { assertEquals("combat:progress:almost_defeated", new CombatProgressReporter().checkProgress(0.20f, 100L).orElseThrow()); }
    @Test void cooldownBlocksRepeat() { CombatProgressReporter r = new CombatProgressReporter(); r.checkProgress(0.20f, 100L); assertTrue(r.checkProgress(0.20f, 120L).isEmpty()); }
}

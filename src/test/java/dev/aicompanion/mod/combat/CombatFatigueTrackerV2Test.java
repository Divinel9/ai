package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class CombatFatigueTrackerV2Test {
    @Test
    void testFatigueWarning() {
        assertEquals("combat.fatigue_severe", new CombatFatigueTracker().emitFatigueWarning(3000L));
    }
}

package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class CombatExperienceBraggerV2Test {
    @Test
    void testKillStreakEscalation() {
        CombatExperienceBragger bragger = new CombatExperienceBragger();
        bragger.incrementKillStreak();
        bragger.incrementKillStreak();
        bragger.incrementKillStreak();
        assertEquals("combat.streak.good", bragger.getKillStreakExcitement());
    }

    @Test
    void testStreakExpiry() {
        CombatExperienceBragger bragger = new CombatExperienceBragger();
        bragger.incrementKillStreak();
        assertEquals(0, bragger.checkStreakExpiry(0L, 500L));
    }
}

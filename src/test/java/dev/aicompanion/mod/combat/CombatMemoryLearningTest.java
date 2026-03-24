package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class CombatMemoryLearningTest {
    @Test
    void returnsEmptyForEmptyLog() {
        assertEquals("", CombatController.computeMostFrequentEnemy(List.of()));
        assertEquals("", CombatController.computeMostFrequentEnemy(null));
    }

    @Test
    void returnsMostFrequentEnemy() {
        List<String> log = List.of("zombie", "creeper", "zombie", "zombie", "skeleton");
        assertEquals("zombie", CombatController.computeMostFrequentEnemy(log));
    }

    @Test
    void tieBreaksFavorsFirstAppearance() {
        List<String> log = List.of("creeper", "zombie", "creeper", "zombie");
        assertEquals("creeper", CombatController.computeMostFrequentEnemy(log));
    }

    @Test
    void singleEntryReturnsItself() {
        assertEquals("skeleton", CombatController.computeMostFrequentEnemy(List.of("skeleton")));
    }
}

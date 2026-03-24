package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class CombatMemoryIntegrationTest {
    @Test
    void extractsMostFrequentEnemyFromCombatSummaries() {
        List<String> summaries = List.of(
            "combat:complete:most=zombie",
            "combat:complete:most=creeper",
            "combat:complete"
        );
        assertEquals("zombie", CombatController.extractMostFrequentEnemyFromMemory(summaries));
    }

    @Test
    void returnsEmptyWhenNoMostTag() {
        List<String> summaries = List.of("combat:complete", "combat:failed");
        assertEquals("", CombatController.extractMostFrequentEnemyFromMemory(summaries));
    }

    @Test
    void returnsEmptyForEmptyList() {
        assertEquals("", CombatController.extractMostFrequentEnemyFromMemory(List.of()));
    }

    @Test
    void combatSummaryContainsMostFrequentEnemy() {
        List<String> log = List.of("zombie", "zombie", "creeper");
        String mostFrequent = CombatController.computeMostFrequentEnemy(log);
        String summary = mostFrequent.isEmpty()
            ? "combat:complete"
            : "combat:complete:most=" + mostFrequent;
        assertTrue(summary.contains("most=zombie"));
    }

    @Test
    void tieBreakInSummaryFavorsFirstAppearance() {
        List<String> log = List.of("skeleton", "zombie", "skeleton", "zombie");
        String mostFrequent = CombatController.computeMostFrequentEnemy(log);
        assertEquals("skeleton", mostFrequent);
        assertTrue(("combat:complete:most=" + mostFrequent).contains("skeleton"));
    }

    @Test
    void emptyLogProducesCleanSummary() {
        String mostFrequent = CombatController.computeMostFrequentEnemy(List.of());
        String summary = mostFrequent.isEmpty() ? "combat:complete" : "combat:complete:most=" + mostFrequent;
        assertEquals("combat:complete", summary);
        assertFalse(summary.contains("most="));
    }

    @Test
    void matchingMemorySummaryAppliesPreferenceBonus() {
        assertEquals(25.0D, CombatController.preferredEnemyMemoryBonusForTest(
            "zombie",
            List.of("combat:complete:most=zombie", "combat:complete:most=creeper")
        ));
        assertEquals(0.0D, CombatController.preferredEnemyMemoryBonusForTest(
            "skeleton",
            List.of("combat:complete:most=zombie")
        ));
    }
}

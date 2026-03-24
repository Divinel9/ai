package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatSummaryGeneratorTest {
    @Test
    void testSummaryGeneration() {
        assertTrue(new CombatSummaryGenerator().generateSummary(5, 30.0D, 5.0D, 200L).contains("combat.summary_excellent"));
    }

    @Test
    void testPerformanceRating() {
        assertEquals("S", new CombatSummaryGenerator().rateCombatPerformance(8, 2.0D, 100L));
    }
}

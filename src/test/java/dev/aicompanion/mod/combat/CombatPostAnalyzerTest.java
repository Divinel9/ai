package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatPostAnalyzerTest {
    @Test
    void analyzesCombatOutcomeIntoSummaryCode() {
        CombatPostAnalyzer analyzer = new CombatPostAnalyzer();

        String summary = analyzer.analyze(20.0F, 16.0F, 40, 5, 2, 120L, "zombie");

        assertTrue(summary.contains("combat:post_analysis:grade="));
        assertTrue(summary.contains(":enemy=zombie"));
    }
}

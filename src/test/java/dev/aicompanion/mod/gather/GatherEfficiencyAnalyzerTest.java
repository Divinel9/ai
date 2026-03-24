package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class GatherEfficiencyAnalyzerTest {

    @Test
    void testEfficiencyAnalysis() {
        GatherEfficiencyAnalyzer analyzer = new GatherEfficiencyAnalyzer();

        assertTrue(analyzer.analyzeGatherEfficiency("coal", 10, 1200L).contains("status=good"));
        assertTrue(analyzer.analyzeGatherEfficiency("coal", 1, 2400L).contains("status=poor"));
    }
}

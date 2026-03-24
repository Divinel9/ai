package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class GatherEfficiencyAnalyzerTest {

    @Test
    void testEfficiencyAnalysis() {
        GatherEfficiencyAnalyzer analyzer = new GatherEfficiencyAnalyzer();

        String good = analyzer.plan("coal", 1200L, "overworld", 20, 10, 5, false, false, false, false, 3, 2);
        assertTrue(good.startsWith("gather:"));
        String poor = analyzer.plan("coal", 2400L, "overworld", 2, 1, 0, true, true, false, true, 0, 1);
        assertTrue(poor.startsWith("gather:"));
    }
}

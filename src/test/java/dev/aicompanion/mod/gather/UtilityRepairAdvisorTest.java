package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UtilityRepairAdvisorTest {
    @Test
    void testAnalyzeRepairVsReplace() {
        UtilityRepairAdvisor advisor = new UtilityRepairAdvisor();

        assertEquals("utility:repair_economy:item=diamond_pickaxe:score=1.50:action=repair", advisor.analyzeRepairVsReplace("diamond_pickaxe", 75, 5, 10));
    }
}

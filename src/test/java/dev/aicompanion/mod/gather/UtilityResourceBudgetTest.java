package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class UtilityResourceBudgetTest {
    @Test
    void testCalculateBudget() {
        UtilityResourceBudget budget = new UtilityResourceBudget();
        assertEquals("utility:budget:resources=40:tasks=3:safe=true", budget.calculateBudget(Map.of("wood", 20, "iron", 20), List.of("repair", "smelt", "store")));
    }
}

package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingResourceBudgetTest {
    @Test
    void testCalculateBudget() {
        FarmingResourceBudget budget = new FarmingResourceBudget();

        assertEquals(18, budget.calculateBudget(40, 9, 2));
        assertEquals("farm:budget:blocks=18", budget.emitCode(18));
    }
}

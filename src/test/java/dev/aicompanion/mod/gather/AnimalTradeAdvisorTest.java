package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AnimalTradeAdvisorTest {
    @Test
    void testEstimateTradeValue() {
        AnimalTradeAdvisor advisor = new AnimalTradeAdvisor();

        assertEquals(6, advisor.estimateTradeValue("cow", "leather", 3));
        assertEquals(6, advisor.estimateTradeValue("bee", "honey_bottle", 2));
    }
}

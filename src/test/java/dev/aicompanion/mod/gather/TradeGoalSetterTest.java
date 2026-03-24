package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeGoalSetterTest {
    @Test
    void testSetEconomicGoal() {
        TradeGoalSetter setter = new TradeGoalSetter();

        assertEquals(
            "trade:economic_goal:type=emerald:target=64:deadline=24000:priority=1",
            setter.emitEconomicCode(setter.setEconomicGoal("emerald", 64, 24000L))
        );
    }
}

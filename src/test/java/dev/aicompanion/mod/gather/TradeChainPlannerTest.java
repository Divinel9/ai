package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class TradeChainPlannerTest {
    @Test
    void testPlanTradeChain() {
        TradeChainPlanner planner = new TradeChainPlanner();

        assertEquals(
            "trade:chain:steps=3:first=wheat_buy",
            planner.emitCode(planner.planTradeChain(List.of("wheat_buy"), List.of("bread_sell")))
        );
    }
}

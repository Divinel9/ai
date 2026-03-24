package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class TradeDiversificationPlannerTest {
    @Test
    void testPlanDiversification() {
        TradeDiversificationPlanner planner = new TradeDiversificationPlanner();

        assertEquals("trade:diversification:item=bread:ratio=0.70:action=rebalance", planner.planDiversification(Map.of("bread", 0.7D, "book", 0.3D)));
    }
}

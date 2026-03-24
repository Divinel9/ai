package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class TradeEmeraldPlannerTest {
    @Test
    void testPlanEmeraldFarming() {
        TradeEmeraldPlanner planner = new TradeEmeraldPlanner();

        assertEquals("trade:emerald_farm:crop=wheat:batches=2:trade=farmer_trade", planner.emitFarmCode(planner.planEmeraldFarming(Map.of("wheat", 48, "carrot", 12), List.of("farmer_trade"))));
    }
}

package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class TradeCrossDimensionPlannerTest {
    @Test
    void testPlanCrossDimensionTrade() {
        TradeCrossDimensionPlanner planner = new TradeCrossDimensionPlanner();

        assertEquals(
            "trade:cross_dimension:dimension=the_nether:focus=quartz:count=2",
            planner.emitCode(planner.planCrossDimensionTrade("the_nether", List.of("quartz", "glowstone")))
        );
    }
}

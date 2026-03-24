package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class TradeRoutePlannerTest {
    @Test
    void testPlanTradeRoute() {
        TradeRoutePlanner planner = new TradeRoutePlanner();

        List<BlockPos> route = planner.planTradeRoute(List.of(new BlockPos(10, 64, 10), new BlockPos(2, 64, 2)), BlockPos.ORIGIN);

        assertEquals(List.of(new BlockPos(2, 64, 2), new BlockPos(10, 64, 10)), route);
        assertEquals("trade:route_plan:stops=2:first=2,64,2", planner.emitRouteCode(route));
    }
}

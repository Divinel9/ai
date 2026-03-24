package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class TradeLogisticsPlannerTest {
    @Test
    void testPlanLogistics() {
        TradeLogisticsPlanner planner = new TradeLogisticsPlanner();

        assertEquals(
            "trade:logistics:trips=3:distance=20",
            planner.emitCode(planner.planLogistics(BlockPos.ORIGIN, new BlockPos(20, 0, 0), 130))
        );
    }
}

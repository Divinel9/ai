package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class TradeExpeditionPlannerTest {
    @Test
    void testPlanExpedition() {
        TradeExpeditionPlanner planner = new TradeExpeditionPlanner();

        assertEquals(
            "trade:expedition:dest=20,64,0:budget=32:distance=20",
            planner.emitCode(planner.planExpedition(BlockPos.ORIGIN, List.of(new BlockPos(20, 64, 0), new BlockPos(80, 64, 0)), 32))
        );
    }
}

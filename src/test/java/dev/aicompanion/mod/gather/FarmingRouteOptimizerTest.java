package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingRouteOptimizerTest {
    @Test
    void testOptimizeRoute() {
        FarmingRouteOptimizer optimizer = new FarmingRouteOptimizer();
        List<BlockPos> route = optimizer.optimizeRoute(
            List.of(new BlockPos(8, 64, 8), new BlockPos(1, 64, 1), new BlockPos(4, 64, 4)),
            BlockPos.ORIGIN
        );

        assertEquals(new BlockPos(1, 64, 1), route.get(0));
        assertEquals(new BlockPos(4, 64, 4), route.get(1));
        assertEquals(new BlockPos(8, 64, 8), route.get(2));
    }
}

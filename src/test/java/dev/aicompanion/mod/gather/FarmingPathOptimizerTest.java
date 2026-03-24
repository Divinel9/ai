package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingPathOptimizerTest {
    @Test
    void testOptimizeFarmPath() {
        FarmingPathOptimizer optimizer = new FarmingPathOptimizer();
        List<BlockPos> ordered = optimizer.optimizeFarmPath(
            List.of(new BlockPos(5, 64, 5), new BlockPos(1, 64, 1), new BlockPos(3, 64, 3)),
            BlockPos.ORIGIN
        );

        assertEquals(new BlockPos(1, 64, 1), ordered.get(0));
        assertEquals(new BlockPos(3, 64, 3), ordered.get(1));
        assertEquals(new BlockPos(5, 64, 5), ordered.get(2));
    }
}

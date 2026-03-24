package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class PathfindingEngineTest {
    @Test
    void heuristicPenalizesVerticalDistance() {
        double flat = PathfindingEngine.heuristicForTest(BlockPos.ORIGIN, new BlockPos(8, 0, 0));
        double raised = PathfindingEngine.heuristicForTest(BlockPos.ORIGIN, new BlockPos(8, 4, 0));

        assertTrue(raised > flat);
    }

    @Test
    void goalReachedAllowsOneBlockTolerance() {
        assertTrue(PathfindingEngine.isGoalReachedForTest(BlockPos.ORIGIN, new BlockPos(1, 0, 0)));
        assertFalse(PathfindingEngine.isGoalReachedForTest(BlockPos.ORIGIN, new BlockPos(2, 0, 0)));
    }
}

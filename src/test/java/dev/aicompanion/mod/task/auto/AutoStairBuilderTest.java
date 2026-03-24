package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AutoStairBuilderTest {
    @Test
    void testCliffStairPlanned() {
        AutoStairBuilder.StairPlan plan = new AutoStairBuilder().planStairs(null, BlockPos.ORIGIN, 4).orElseThrow();
        assertEquals(5, plan.steps().size());
    }
}

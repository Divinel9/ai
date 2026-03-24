package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AutoGardenPlannerTest {
    @Test
    void testFlowerGardenPlan() {
        assertTrue(new AutoGardenPlanner().planGarden(null, BlockPos.ORIGIN, 5).placements().stream().anyMatch(p -> "flower".equals(p.kind())));
    }
}

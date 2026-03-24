package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.observation.resource.CropGrowthObserver;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class HarvestTriggerEvaluatorTest {
    @Test
    void testMatureCropsTrigger() {
        HarvestTriggerEvaluator evaluator = new HarvestTriggerEvaluator();
        assertTrue(evaluator.shouldHarvestStatuses(List.of(
            new CropGrowthObserver.CropStatus(BlockPos.ORIGIN, "wheat", 7, 7, true),
            new CropGrowthObserver.CropStatus(BlockPos.ORIGIN, "wheat", 7, 7, true),
            new CropGrowthObserver.CropStatus(BlockPos.ORIGIN, "wheat", 7, 7, true),
            new CropGrowthObserver.CropStatus(BlockPos.ORIGIN, "wheat", 1, 7, false)
        )));
    }
}

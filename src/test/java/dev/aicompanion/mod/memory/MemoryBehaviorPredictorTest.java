package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryBehaviorPredictorTest {

    @Test
    void testActionPrediction() {
        MemoryBehaviorPredictor predictor = new MemoryBehaviorPredictor();
        List<MemoryEvent> memories = List.of(
            new MemoryEvent(MemoryEventType.OBSERVATION, "mine ore vein", 2, 10L, BlockPos.ORIGIN),
            new MemoryEvent(MemoryEventType.OBSERVATION, "dig staircase", 2, 20L, BlockPos.ORIGIN),
            new MemoryEvent(MemoryEventType.OBSERVATION, "mine diamond ore", 3, 30L, BlockPos.ORIGIN)
        );

        assertEquals(MemoryBehaviorPredictor.ACTION_MINE, predictor.predictNextAction(memories));
    }

    @Test
    void testPreparationAction() {
        MemoryBehaviorPredictor predictor = new MemoryBehaviorPredictor();

        assertEquals(MemoryBehaviorPredictor.PREP_EQUIP_PICKAXE, predictor.getPreparationAction(MemoryBehaviorPredictor.ACTION_MINE));
        assertEquals(MemoryBehaviorPredictor.PREP_EQUIP_SWORD, predictor.getPreparationAction(MemoryBehaviorPredictor.ACTION_COMBAT));
    }
}

package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.memory.index.SpatialMemoryIndex;
import dev.aicompanion.mod.memory.index.TemporalMemoryIndex;
import dev.aicompanion.mod.memory.learning.BehaviorSequenceLearner;
import dev.aicompanion.mod.memory.prediction.NextActionPredictor;
import dev.aicompanion.mod.memory.prediction.PlayerRequestPredictor;
import dev.aicompanion.mod.memory.prediction.ResourceNeedPredictor;
import java.util.List;
import dev.aicompanion.mod.build.evolution.BlockPlacement;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

class MemoryPredictionIndexSuiteTest {
    @Test
    void predictsNextActionAndPlayerRequest() {
        String next = NextActionPredictor.predictNextAction(
            BehaviorSequenceLearner.learnSequence(List.of("mine", "smelt", "build", "mine", "smelt", "build", "mine", "smelt", "build")),
            List.of("mine", "smelt")
        );
        assertEquals("build", next);
        assertEquals("build_fence", PlayerRequestPredictor.predictRequest(
            List.of("build_house", "build_fence", "build_house", "build_fence"),
            "build_house",
            1000L
        ));
    }

    @Test
    void predictsResourceNeedFromBuildContext() {
        MemorySystem memory = new MemorySystem();
        memory.rememberBuiltStructure("house", BlockPos.ORIGIN, List.of(new BlockPlacement("oak_planks", BlockPos.ORIGIN)), 10L);
        assertTrue(ResourceNeedPredictor.predictResourceNeeds(memory, 2400).contains("oak_planks"));
    }

    @Test
    void indexesSpatialAndTemporalQueries() {
        SpatialMemoryIndex spatial = new SpatialMemoryIndex();
        TemporalMemoryIndex temporal = new TemporalMemoryIndex();
        MemoryEvent event = new MemoryEvent(MemoryEventType.OBSERVATION, "poi", 1, 50L, new BlockPos(8, 0, 8));
        spatial.indexByPosition(event);
        temporal.indexByTime(event);
        assertFalse(spatial.queryByArea(BlockPos.ORIGIN, 16).isEmpty());
        assertEquals(1, temporal.queryByTimeRange(40L, 60L).size());
    }
}

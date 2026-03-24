package dev.aicompanion.mod.memory.prediction;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ResourceRecommenderTest {
    @Test
    void recommendsChunkWithMostIronFinds() {
        MemorySystem memory = new MemorySystem();
        for (int i = 0; i < 5; i++) {
            memory.record(MemoryEventType.OBSERVATION, "gather:pickup:item=iron:count=1", 2, i, new BlockPos(8 + i, 64, 8));
        }

        assertTrue(ResourceRecommender.recommendResourceLocation(memory, "iron").contains("chunk="));
    }
}

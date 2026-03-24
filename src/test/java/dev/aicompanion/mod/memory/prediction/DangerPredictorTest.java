package dev.aicompanion.mod.memory.prediction;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class DangerPredictorTest {
    @Test
    void predictsHigherDangerFromNearbyDangerHistory() {
        MemorySystem memory = new MemorySystem();
        for (int i = 0; i < 5; i++) {
            memory.record(MemoryEventType.HAZARD, "combat:hostile", 3, i, new BlockPos(i, 64, i));
        }

        assertTrue(DangerPredictor.predictDanger(memory, BlockPos.ORIGIN) >= 0.8D);
    }
}

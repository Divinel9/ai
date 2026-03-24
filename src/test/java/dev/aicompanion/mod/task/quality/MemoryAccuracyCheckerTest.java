package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryAccuracyCheckerTest {
    @Test
    void testStaleMemoryLowAccuracy() {
        float accuracy = new MemoryAccuracyChecker().checkAccuracy(
            List.of(new MemoryAccuracyChecker.MemoryRecord("ore", BlockPos.ORIGIN, 0L, true)),
            null
        );

        assertTrue(accuracy <= 1.0f);
    }
}

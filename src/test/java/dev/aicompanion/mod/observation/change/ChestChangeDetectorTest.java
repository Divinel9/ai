package dev.aicompanion.mod.observation.change;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ChestChangeDetectorTest {
    @Test
    void testItemAddedDetected() {
        List<ChestChangeDetector.ChestChange> changes = ChestChangeDetector.detectChanges(
            Map.of("cobblestone", 16),
            Map.of("cobblestone", 24),
            new BlockPos(1, 64, 1));

        assertEquals(1, changes.size());
        assertEquals("added", changes.getFirst().changeType());
        assertEquals(8, changes.getFirst().countDelta());
    }
}

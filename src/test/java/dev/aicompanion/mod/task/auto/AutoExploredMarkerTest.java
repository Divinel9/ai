package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AutoExploredMarkerTest {
    @Test
    void testAreaMarkedExplored() {
        AutoExploredMarker marker = new AutoExploredMarker();
        marker.markExplored(new BlockPos(18, 64, 18), 100L);
        assertTrue(marker.isExplored(new BlockPos(19, 70, 20)));
    }
}

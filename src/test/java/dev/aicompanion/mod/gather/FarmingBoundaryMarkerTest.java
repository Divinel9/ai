package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingBoundaryMarkerTest {
    @Test
    void testMarkBoundary() {
        FarmingBoundaryMarker marker = new FarmingBoundaryMarker();

        List<BlockPos> boundary = marker.markBoundary(new BlockPos(0, 64, 0), new BlockPos(2, 64, 2));

        assertEquals(8, boundary.size());
        assertTrue(boundary.contains(new BlockPos(0, 64, 0)));
        assertTrue(boundary.contains(new BlockPos(2, 64, 2)));
    }
}

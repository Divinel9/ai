package dev.aicompanion.mod.observation.scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class BiomeBoundaryDetectorTest {
    @Test
    void testPlainToForestBoundary() {
        var boundary = BiomeBoundaryDetector.detectBoundary("plains", "forest", BlockPos.ORIGIN, new BlockPos(8, 64, 0));
        assertTrue(boundary.isPresent());
        assertEquals("forest", boundary.get().toBiome());
    }
}

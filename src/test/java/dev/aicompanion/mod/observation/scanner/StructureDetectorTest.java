package dev.aicompanion.mod.observation.scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class StructureDetectorTest {
    @Test
    void testVillageDetected() {
        StructureDetector.DetectedStructure structure = StructureDetector.detect("village", new BlockPos(4, 64, 4));
        assertEquals("village", structure.type());
    }
}

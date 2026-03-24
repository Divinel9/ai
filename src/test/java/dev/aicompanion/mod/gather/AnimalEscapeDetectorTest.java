package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalEscapeDetectorTest {
    @Test
    void testDetectEscape() {
        AnimalEscapeDetector detector = new AnimalEscapeDetector();

        assertFalse(detector.detectEscape("cow-1", new BlockPos(0, 64, 0), new BlockPos(6, 66, 6), new BlockPos(7, 64, 6)));
        assertTrue(detector.detectEscape("cow-1", new BlockPos(0, 64, 0), new BlockPos(6, 66, 6), new BlockPos(9, 64, 6)));
    }
}

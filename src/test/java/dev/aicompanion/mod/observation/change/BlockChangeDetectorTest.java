package dev.aicompanion.mod.observation.change;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class BlockChangeDetectorTest {
    private final BlockChangeDetector detector = new BlockChangeDetector();

    @Test
    void detectsChangedBlock() {
        BlockPos pos = new BlockPos(1, 64, 1);
        assertEquals(1, detector.detectChanges(Map.of(pos, "stone"), Map.of(pos, "air")).size());
    }

    @Test
    void noChangeReturnsEmptyList() {
        BlockPos pos = new BlockPos(1, 64, 1);
        assertTrue(detector.detectChanges(Map.of(pos, "stone"), Map.of(pos, "stone")).isEmpty());
    }

    @Test
    void emitsStructuredCode() {
        String code = detector.emitChangeCode(new BlockChangeDetector.BlockChange(new BlockPos(1, 64, 1), "stone", "air"));
        assertEquals("observation:block_change:type=broken:pos=1,64,1:from=stone:to=air", code);
    }

    @Test
    void detectsRapidChangeWindow() {
        assertEquals("placed", detector.classify(new BlockChangeDetector.BlockChange(new BlockPos(1, 64, 1), "air", "stone")));
        assertTrue(detector.detectRapidChange(10, 80L).isPresent());
        assertFalse(detector.detectRapidChange(4, 80L).isPresent());
    }
}

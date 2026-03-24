package dev.aicompanion.mod.observation.scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class RedstoneActivityMonitorTest {
    @Test
    void testSignalChangeDetected() {
        var signal = RedstoneActivityMonitor.detectSignalChange(0, 15, new BlockPos(1, 64, 1));
        assertTrue(signal.isPresent());
        assertEquals(15, signal.get().currentPower());
    }
}

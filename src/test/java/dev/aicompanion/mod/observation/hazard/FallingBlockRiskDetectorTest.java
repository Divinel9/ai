package dev.aicompanion.mod.observation.hazard;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.block.Blocks;
import org.junit.jupiter.api.Test;

final class FallingBlockRiskDetectorTest {
    @Test
    void testGravelAboveDetected() {
        assertTrue(FallingBlockRiskDetector.isFallingRisk(Blocks.GRAVEL.getDefaultState(), Blocks.AIR.getDefaultState()));
    }
}

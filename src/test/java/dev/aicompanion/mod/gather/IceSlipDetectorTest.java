package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.block.Blocks;
import org.junit.jupiter.api.Test;

final class IceSlipDetectorTest {

    @Test
    void iceIsSlippery() {
        assertTrue(IceSlipDetector.isOnIce(Blocks.ICE.getDefaultState()));
    }

    @Test
    void stoneIsNotSlippery() {
        assertFalse(IceSlipDetector.isOnIce(Blocks.STONE.getDefaultState()));
    }

    @Test
    void blueIceIsSlippery() {
        assertTrue(IceSlipDetector.isOnIce(Blocks.BLUE_ICE.getDefaultState()));
    }
}

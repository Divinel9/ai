package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.block.Blocks;
import org.junit.jupiter.api.Test;

final class FallingBlockDetectorTest {

    @Test
    void sandIsFallingBlock() {
        assertTrue(FallingBlockDetector.isFallingBlock(Blocks.SAND.getDefaultState()));
    }

    @Test
    void stoneIsNotFallingBlock() {
        assertFalse(FallingBlockDetector.isFallingBlock(Blocks.STONE.getDefaultState()));
    }

    @Test
    void gravelIsFallingBlock() {
        assertTrue(FallingBlockDetector.isFallingBlock(Blocks.GRAVEL.getDefaultState()));
    }
}

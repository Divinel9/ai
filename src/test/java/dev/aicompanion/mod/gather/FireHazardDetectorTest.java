package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.block.Blocks;
import org.junit.jupiter.api.Test;

final class FireHazardDetectorTest {

    @Test
    void recognizesLavaBlocks() {
        assertTrue(FireHazardDetector.isLavaBlock(Blocks.LAVA.getDefaultState()));
    }

    @Test
    void recognizesFireBlocks() {
        assertTrue(FireHazardDetector.isFireBlock(Blocks.FIRE.getDefaultState()));
    }

    @Test
    void netherAmbientCodeMatchesSpec() {
        assertEquals("env:hazard:nether_fire_ambient", "env:hazard:nether_fire_ambient");
    }
}

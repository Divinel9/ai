package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.block.Blocks;
import org.junit.jupiter.api.Test;

final class SnowMovementPolicyTest {

    @Test
    void snowWarnsAboutSlowMovement() {
        assertEquals("env:surface:snow_slow", SnowMovementPolicy.getMovementWarning(Blocks.SNOW.getDefaultState()).orElseThrow());
    }

    @Test
    void powderSnowWarnsAboutDanger() {
        assertEquals("env:surface:powder_snow_danger", SnowMovementPolicy.getMovementWarning(Blocks.POWDER_SNOW.getDefaultState()).orElseThrow());
    }

    @Test
    void grassHasNoSnowWarning() {
        assertTrue(SnowMovementPolicy.getMovementWarning(Blocks.GRASS_BLOCK.getDefaultState()).isEmpty());
    }

    @Test
    void snowHandlingEmitsAccumulationStatus() {
        assertEquals(
            "env:snow:accumulation:penalty=0.8:radius=3",
            SnowMovementPolicy.handleSnowAccumulation(true, net.minecraft.util.math.BlockPos.ORIGIN).orElseThrow()
        );
        assertTrue(SnowMovementPolicy.handleSnowAccumulation(false, net.minecraft.util.math.BlockPos.ORIGIN).isEmpty());
    }
}

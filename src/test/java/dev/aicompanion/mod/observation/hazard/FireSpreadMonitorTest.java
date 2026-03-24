package dev.aicompanion.mod.observation.hazard;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.block.Blocks;
import org.junit.jupiter.api.Test;

final class FireSpreadMonitorTest {
    @Test
    void testWoodStructureSpread() {
        assertTrue(FireSpreadMonitor.canSpreadTo(Blocks.FIRE.getDefaultState(), Blocks.OAK_PLANKS.getDefaultState()));
    }
}

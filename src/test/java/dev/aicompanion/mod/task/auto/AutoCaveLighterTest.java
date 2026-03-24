package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AutoCaveLighterTest {
    @Test
    void testLightingPositionsPlanned() {
        assertEquals(3, new AutoCaveLighter().planLighting(null, BlockPos.ORIGIN, 16).size());
    }
}

package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityPaintingPlacerTest {
    @Test
    void testSelectPainting() {
        UtilityPaintingPlacer placer = new UtilityPaintingPlacer();
        assertEquals("painting_2x2", placer.selectPainting(2, 3));
        assertEquals("utility:painting:type=painting_2x2:pos=2,64,2", placer.planPlacement(new BlockPos(2, 64, 2), "painting_2x2"));
    }
}

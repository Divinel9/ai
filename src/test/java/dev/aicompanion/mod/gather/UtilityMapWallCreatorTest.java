package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityMapWallCreatorTest {
    @Test
    void testPlanMapWall() {
        UtilityMapWallCreator creator = new UtilityMapWallCreator();
        assertEquals("utility:map_wall:rows=2:cols=3:start=5,64,5", creator.planMapWall(2, 3, new BlockPos(5, 64, 5)));
    }
}

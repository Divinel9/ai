package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AnimalPenLightingManagerTest {
    @Test
    void testCheckLighting() {
        AnimalPenLightingManager lighting = new AnimalPenLightingManager();
        ServerWorld world = Mockito.mock(ServerWorld.class);
        BlockPos penMin = new BlockPos(0, 64, 0);
        BlockPos penMax = new BlockPos(1, 64, 0);
        Mockito.when(world.getLightLevel(new BlockPos(0, 64, 0))).thenReturn(7);
        Mockito.when(world.getLightLevel(new BlockPos(1, 64, 0))).thenReturn(11);

        int level = lighting.checkLighting(penMin, penMax, world);

        assertEquals(7, level);
        assertTrue(lighting.needsLighting(level));
    }
}

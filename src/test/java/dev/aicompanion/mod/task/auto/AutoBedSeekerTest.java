package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoBedSeekerTest {
    @Test
    void testBedFound() {
        ServerWorld world = Mockito.mock(ServerWorld.class);
        Mockito.when(world.getBlockState(Mockito.any(BlockPos.class))).thenReturn(Blocks.AIR.getDefaultState());
        Mockito.when(world.getBlockState(Mockito.eq(new BlockPos(2, 64, 0)))).thenReturn(Blocks.RED_BED.getDefaultState());

        AutoBedSeeker seeker = new AutoBedSeeker();
        assertEquals(new BlockPos(2, 64, 0), seeker.findNearestBed(world, new BlockPos(0, 64, 0), 4).orElseThrow());
        assertEquals(1, seeker.spawnPoints().size());
        assertEquals(new BlockPos(2, 64, 0), seeker.preferredReturnPoint(new BlockPos(1, 64, 0)).orElseThrow());
        assertTrue(seeker.shouldRefreshSpawnPoints(1200L));
    }
}

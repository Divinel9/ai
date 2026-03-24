package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoShelterSeekerTest {
    @Test
    void testShelterFoundInRain() {
        ServerWorld world = Mockito.mock(ServerWorld.class);
        Mockito.when(world.isSkyVisible(Mockito.any(BlockPos.class))).thenReturn(true);
        Mockito.when(world.isSkyVisible(Mockito.eq(new BlockPos(1, 64, 0)))).thenReturn(false);
        Mockito.when(world.getBlockState(Mockito.any(BlockPos.class))).thenReturn(Blocks.AIR.getDefaultState());
        Mockito.when(world.getBlockState(Mockito.eq(new BlockPos(1, 63, 0)))).thenReturn(Blocks.STONE.getDefaultState());
        Mockito.when(world.getBlockState(Mockito.eq(new BlockPos(1, 64, -1)))).thenReturn(Blocks.STONE.getDefaultState());
        Mockito.when(world.getBlockState(Mockito.eq(new BlockPos(1, 64, 1)))).thenReturn(Blocks.STONE.getDefaultState());
        Mockito.when(world.getBlockState(Mockito.eq(new BlockPos(2, 64, 0)))).thenReturn(Blocks.STONE.getDefaultState());
        Mockito.when(world.getBlockState(Mockito.eq(new BlockPos(0, 64, 0)))).thenReturn(Blocks.STONE.getDefaultState());

        assertEquals(new BlockPos(1, 64, 0), new AutoShelterSeeker().findShelter(world, new BlockPos(0, 64, 0), 4).orElseThrow());
    }
}

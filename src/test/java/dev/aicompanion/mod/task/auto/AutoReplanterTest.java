package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoReplanterTest {
    @Test
    void testEmptyFarmlandDetected() {
        ServerWorld world = Mockito.mock(ServerWorld.class);
        Mockito.when(world.getBlockState(Mockito.any(BlockPos.class))).thenReturn(Blocks.DIRT.getDefaultState());
        Mockito.when(world.getBlockState(Mockito.eq(BlockPos.ORIGIN))).thenReturn(Blocks.FARMLAND.getDefaultState());
        Mockito.when(world.getBlockState(Mockito.eq(BlockPos.ORIGIN.up()))).thenReturn(Blocks.AIR.getDefaultState());

        assertEquals(BlockPos.ORIGIN.up(), new AutoReplanter().findReplantTargets(world, BlockPos.ORIGIN, 1).getFirst());
    }
}

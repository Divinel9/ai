package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoSurfaceOreMinerTest {
    @Test
    void testExposedIronFound() {
        ServerWorld world = Mockito.mock(ServerWorld.class);
        BlockPos orePos = new BlockPos(1, 0, 0);
        Mockito.when(world.getBlockState(Mockito.any(BlockPos.class))).thenReturn(Blocks.STONE.getDefaultState());
        Mockito.when(world.getBlockState(Mockito.eq(orePos))).thenReturn(Blocks.IRON_ORE.getDefaultState());
        Mockito.when(world.getBlockState(Mockito.eq(orePos.up()))).thenReturn(Blocks.AIR.getDefaultState());

        assertEquals(orePos, new AutoSurfaceOreMiner().findSurfaceOres(world, BlockPos.ORIGIN, 2).getFirst());
    }
}

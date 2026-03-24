package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoFlowerCollectorTest {
    @Test
    void testPoppyCollected() {
        ServerWorld world = Mockito.mock(ServerWorld.class);
        BlockPos flowerPos = new BlockPos(1, 0, 0);
        Mockito.when(world.getBlockState(Mockito.any(BlockPos.class))).thenReturn(Blocks.AIR.getDefaultState());
        Mockito.when(world.getBlockState(Mockito.eq(flowerPos))).thenReturn(Blocks.POPPY.getDefaultState());

        assertEquals(flowerPos, new AutoFlowerCollector().findFlowers(world, BlockPos.ORIGIN, 2).getFirst());
    }
}

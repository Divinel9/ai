package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AnimalWaterSupplyCheckerTest {
    @Test
    void testCheckWaterSupply() {
        AnimalWaterSupplyChecker checker = new AnimalWaterSupplyChecker();
        ServerWorld world = Mockito.mock(ServerWorld.class);
        BlockPos penMin = new BlockPos(0, 64, 0);
        BlockPos penMax = new BlockPos(1, 64, 1);
        Mockito.when(world.getBlockState(new BlockPos(0, 64, 0))).thenReturn(Blocks.WATER.getDefaultState());
        Mockito.when(world.getBlockState(new BlockPos(0, 64, 1))).thenReturn(Blocks.AIR.getDefaultState());
        Mockito.when(world.getBlockState(new BlockPos(1, 64, 0))).thenReturn(Blocks.AIR.getDefaultState());
        Mockito.when(world.getBlockState(new BlockPos(1, 64, 1))).thenReturn(Blocks.AIR.getDefaultState());

        assertTrue(checker.checkWaterSupply(penMin, penMax, world));
    }
}

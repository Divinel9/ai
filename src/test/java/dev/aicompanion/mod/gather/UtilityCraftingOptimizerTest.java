package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class UtilityCraftingOptimizerTest {
    @Test
    void testScoreCraftingAccessibility() {
        UtilityCraftingOptimizer optimizer = new UtilityCraftingOptimizer();
        ServerWorld world = Mockito.mock(ServerWorld.class);
        Mockito.when(world.getSpawnPos()).thenReturn(BlockPos.ORIGIN);
        Mockito.when(world.getBlockState(Mockito.any(BlockPos.class))).thenReturn(Blocks.CRAFTING_TABLE.getDefaultState());
        assertEquals(5445, optimizer.scoreCraftingAccessibility(BlockPos.ORIGIN, world));
    }
}

package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AnimalPenCleanerTest {
    @Test
    void testAssessCleanliness() {
        AnimalPenCleaner cleaner = new AnimalPenCleaner();
        ServerWorld world = Mockito.mock(ServerWorld.class);
        BlockPos penMin = new BlockPos(0, 64, 0);
        BlockPos penMax = new BlockPos(1, 64, 0);
        Mockito.when(world.getBlockState(new BlockPos(0, 64, 0))).thenReturn(Blocks.SHORT_GRASS.getDefaultState());
        Mockito.when(world.getBlockState(new BlockPos(1, 64, 0))).thenReturn(Blocks.AIR.getDefaultState());

        AnimalPenCleaner.CleanupPlan plan = cleaner.planCleanup(cleaner.assessCleanliness(penMin, penMax, world));

        assertEquals(1, plan.debrisCount());
        assertEquals(1, plan.actionCount());
    }
}

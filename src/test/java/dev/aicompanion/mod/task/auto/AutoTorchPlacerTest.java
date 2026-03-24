package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoTorchPlacerTest {
    @Test
    void testDarkAreaTorchPlaced() {
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getBlockPos()).thenReturn(BlockPos.ORIGIN);
        ServerWorld world = Mockito.mock(ServerWorld.class);
        // LightLevelMonitor uses getLightLevel(LightType.BLOCK, pos)
        Mockito.when(world.getLightLevel(Mockito.eq(LightType.BLOCK), Mockito.any(BlockPos.class))).thenReturn(10);
        Mockito.when(world.getLightLevel(Mockito.eq(LightType.BLOCK), Mockito.eq(BlockPos.ORIGIN))).thenReturn(0);
        // evaluatePlacement and sorting use getLightLevel(BlockPos)
        Mockito.when(world.getLightLevel(Mockito.any(BlockPos.class))).thenReturn(10);
        Mockito.when(world.getLightLevel(Mockito.eq(BlockPos.ORIGIN))).thenReturn(0);
        // getBlockState returns null by default from mock; production code now handles null safely
        // For floor placement, candidate state must be air and below must be solid
        BlockState airState = Mockito.mock(BlockState.class);
        Mockito.when(airState.isAir()).thenReturn(true);
        BlockState solidState = Mockito.mock(BlockState.class);
        Mockito.when(solidState.isSolidBlock(Mockito.any(), Mockito.any())).thenReturn(true);
        Mockito.when(world.getBlockState(Mockito.eq(BlockPos.ORIGIN))).thenReturn(airState);
        Mockito.when(world.getBlockState(Mockito.eq(BlockPos.ORIGIN.down()))).thenReturn(solidState);

        assertEquals(BlockPos.ORIGIN, new AutoTorchPlacer().findTorchPlacement(companion, world).orElseThrow());
    }
}

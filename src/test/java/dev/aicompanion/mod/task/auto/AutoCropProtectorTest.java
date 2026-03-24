package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoCropProtectorTest {
    @Test
    void testMobNearCropsDetected() {
        ServerWorld world = Mockito.mock(ServerWorld.class);
        HostileEntity hostile = Mockito.mock(HostileEntity.class);
        BlockPos farmCenter = new BlockPos(0, 64, 0);
        BlockPos cropPos = farmCenter.up();
        Mockito.when(world.getBlockState(Mockito.any(BlockPos.class))).thenReturn(Blocks.AIR.getDefaultState());
        Mockito.when(world.getBlockState(Mockito.eq(cropPos))).thenReturn(Blocks.WHEAT.getDefaultState());
        Mockito.when(world.getBlockState(Mockito.eq(farmCenter))).thenReturn(Blocks.FARMLAND.getDefaultState());
        Mockito.when(hostile.getBlockPos()).thenReturn(new BlockPos(1, 65, 0));
        Mockito.when(world.getEntitiesByClass(Mockito.eq(HostileEntity.class), Mockito.any(Box.class), Mockito.any())).thenReturn(List.of(hostile));

        assertEquals(cropPos, new AutoCropProtector().findThreatenedCrops(world, farmCenter, 2).getFirst());
    }
}

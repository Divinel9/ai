package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoLivestockDefenderTest {
    @Test
    void testWolfNearSheepDetected() {
        ServerWorld world = Mockito.mock(ServerWorld.class);
        HostileEntity hostile = Mockito.mock(HostileEntity.class);
        Mockito.when(hostile.getBlockPos()).thenReturn(new BlockPos(2, 64, 0));
        Mockito.when(world.getEntitiesByClass(Mockito.eq(HostileEntity.class), Mockito.any(Box.class), Mockito.any())).thenReturn(List.of(hostile));

        assertSame(hostile, new AutoLivestockDefender().findThreateningMob(world, new BlockPos(0, 64, 0), 8).orElseThrow());
    }
}

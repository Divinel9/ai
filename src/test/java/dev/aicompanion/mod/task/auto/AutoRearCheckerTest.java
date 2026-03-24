package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoRearCheckerTest {
    @Test
    void testCreeperBehindDetected() {
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        ServerWorld world = Mockito.mock(ServerWorld.class);
        HostileEntity hostile = Mockito.mock(HostileEntity.class);
        Mockito.when(companion.getBlockPos()).thenReturn(BlockPos.ORIGIN);
        Mockito.when(companion.getYaw()).thenReturn(0.0f);
        Mockito.when(hostile.getBlockPos()).thenReturn(new BlockPos(0, 0, -2));
        Mockito.when(world.getEntitiesByClass(Mockito.eq(HostileEntity.class), Mockito.any(Box.class), Mockito.any())).thenReturn(List.of(hostile));

        String warning = new AutoRearChecker().checkBehind(companion, world, 100L).orElseThrow();

        assertEquals("warning:rear:hostiles=1:nearest=2", warning);
    }
}

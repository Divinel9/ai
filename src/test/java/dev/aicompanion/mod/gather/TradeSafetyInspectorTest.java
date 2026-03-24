package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

final class TradeSafetyInspectorTest {
    @Test
    void testInspectTradeSafety() {
        TradeSafetyInspector inspector = new TradeSafetyInspector();
        ServerWorld world = Mockito.mock(ServerWorld.class);
        HostileEntity hostile = Mockito.mock(HostileEntity.class);

        Mockito.when(world.getEntitiesByClass(
            ArgumentMatchers.eq(HostileEntity.class),
            ArgumentMatchers.any(Box.class),
            ArgumentMatchers.any()
        )).thenReturn(List.of(hostile));
        Mockito.when(hostile.isAlive()).thenReturn(true);

        assertEquals("trade:safety_check:risk=hostile:hostiles=1", inspector.inspectTradeSafety(BlockPos.ORIGIN, world));
    }
}

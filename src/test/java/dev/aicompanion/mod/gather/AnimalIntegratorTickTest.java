package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

final class AnimalIntegratorTickTest {
    @Test
    void testTick() {
        AnimalIntegratorTick integratorTick = new AnimalIntegratorTick();
        ServerWorld world = Mockito.mock(ServerWorld.class);
        HostileEntity hostile = Mockito.mock(HostileEntity.class);
        Mockito.when(hostile.isAlive()).thenReturn(true);
        Mockito.when(world.getEntitiesByClass(
            ArgumentMatchers.eq(HostileEntity.class),
            ArgumentMatchers.any(Box.class),
            ArgumentMatchers.any()
        )).thenReturn(List.of(hostile));

        String result = integratorTick.tick(40L, world);
        org.junit.jupiter.api.Assertions.assertTrue(result.startsWith("animal:integrator:tick=run:hostiles=1"), "Expected tick=run with hostiles=1, got: " + result);
        assertEquals("animal:integrator:tick=skip", integratorTick.tick(41L, world));
    }
}

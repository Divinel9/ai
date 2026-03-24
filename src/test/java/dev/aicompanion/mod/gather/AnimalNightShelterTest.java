package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AnimalNightShelterTest {
    @Test
    void testEnsureNightShelter() {
        AnimalNightShelter shelter = new AnimalNightShelter();
        ServerWorld world = Mockito.mock(ServerWorld.class);
        Mockito.when(world.isRaining()).thenReturn(false);
        Mockito.when(world.isThundering()).thenReturn(false);

        assertFalse(shelter.ensureNightShelter(new BlockPos(1, 64, 1), world, 6000L));
        assertTrue(shelter.ensureNightShelter(new BlockPos(1, 64, 1), world, 14000L));
    }
}

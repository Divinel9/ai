package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class UtilitySculkSensorAwarenessTest {
    @Test
    void testDetectSculkSensors() {
        UtilitySculkSensorAwareness awareness = new UtilitySculkSensorAwareness();
        ServerWorld world = Mockito.mock(ServerWorld.class);
        Mockito.when(world.getSpawnPos()).thenReturn(BlockPos.ORIGIN);
        Mockito.when(world.getBlockState(Mockito.any(BlockPos.class))).thenAnswer(invocation -> {
            BlockPos pos = invocation.getArgument(0);
            return pos.equals(BlockPos.ORIGIN) ? Blocks.SCULK_SENSOR.getDefaultState() : Blocks.AIR.getDefaultState();
        });
        assertTrue(awareness.detectSculkSensors(BlockPos.ORIGIN, 4, world));
        assertEquals("utility:sculk:risk=low:pos=0,0,0", awareness.assessVibrationRisk(BlockPos.ORIGIN));
    }
}

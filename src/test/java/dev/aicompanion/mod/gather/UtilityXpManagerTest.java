package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class UtilityXpManagerTest {
    @Test
    void testDetectXpFarm() {
        UtilityXpManager manager = new UtilityXpManager();
        ServerWorld world = Mockito.mock(ServerWorld.class);

        Mockito.when(world.getSpawnPos()).thenReturn(BlockPos.ORIGIN);
        Mockito.when(world.getBlockState(Mockito.any(BlockPos.class))).thenAnswer(invocation -> {
            BlockPos pos = invocation.getArgument(0);
            return pos.equals(BlockPos.ORIGIN) ? Blocks.SPAWNER.getDefaultState() : Blocks.AIR.getDefaultState();
        });

        assertTrue(manager.detectXpFarm(BlockPos.ORIGIN, 8, world));
        assertEquals("utility:xp_farm:detected=true:radius=32", manager.emitFarmCode(true));
    }
}

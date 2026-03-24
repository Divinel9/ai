package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class UtilityRedstoneRegistryTest {
    @Test
    void testDetectRedstoneComponents() {
        UtilityRedstoneRegistry registry = new UtilityRedstoneRegistry();
        ServerWorld world = Mockito.mock(ServerWorld.class);
        Mockito.when(world.getSpawnPos()).thenReturn(BlockPos.ORIGIN);
        Mockito.when(world.getBlockState(Mockito.any(BlockPos.class))).thenAnswer(invocation -> {
            BlockPos pos = invocation.getArgument(0);
            return pos.equals(BlockPos.ORIGIN) ? Blocks.LEVER.getDefaultState() : Blocks.AIR.getDefaultState();
        });
        assertEquals("utility:redstone_scan:count=1:first=lever", registry.detectRedstoneComponents(BlockPos.ORIGIN, 4, world));
    }
}

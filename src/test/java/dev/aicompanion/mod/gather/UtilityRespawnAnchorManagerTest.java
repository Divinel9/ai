package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class UtilityRespawnAnchorManagerTest {
    @Test
    void testCheckChargeLevel() {
        UtilityRespawnAnchorManager manager = new UtilityRespawnAnchorManager();
        ServerWorld world = Mockito.mock(ServerWorld.class);
        BlockPos pos = new BlockPos(1, 64, 1);

        Mockito.when(world.getBlockState(pos)).thenReturn(Blocks.RESPAWN_ANCHOR.getDefaultState().with(net.minecraft.block.RespawnAnchorBlock.CHARGES, 3));

        assertEquals(3, manager.checkChargeLevel(pos, world));
        assertEquals("utility:respawn_anchor:charge=3:need=1", manager.planRecharge(3));
    }
}

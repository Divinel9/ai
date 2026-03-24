package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoStructureNoterTest {
    @Test
    void testTempleNoted() {
        ServerWorld world = Mockito.mock(ServerWorld.class);
        BlockPos templePos = new BlockPos(2, 64, 0);
        Mockito.when(world.getBlockState(Mockito.any(BlockPos.class))).thenReturn(Blocks.AIR.getDefaultState());
        Mockito.when(world.getBlockState(Mockito.eq(templePos))).thenReturn(Blocks.CHISELED_SANDSTONE.getDefaultState());

        String note = new AutoStructureNoter().noteStructure(world, new BlockPos(0, 64, 0), 4).orElseThrow();

        assertEquals("structure:desert_temple:x=2:y=64:z=0", note);
    }
}

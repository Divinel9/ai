package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoRoadFollowerTest {
    @Test
    void testPathBlocksDetected() {
        ServerWorld world = Mockito.mock(ServerWorld.class);
        BlockPos roadPos = new BlockPos(1, 64, 0);
        Mockito.when(world.getBlockState(Mockito.any(BlockPos.class))).thenReturn(Blocks.DIRT.getDefaultState());
        Mockito.when(world.getBlockState(Mockito.eq(roadPos))).thenReturn(Blocks.DIRT_PATH.getDefaultState());

        assertEquals(roadPos, new AutoRoadFollower().findRoad(world, new BlockPos(0, 64, 0), 2).orElseThrow().get(0));
    }

    @Test
    void loopingPathTriggersRerouteToFartherRoad() {
        AutoRoadFollower follower = new AutoRoadFollower();
        BlockPos a = new BlockPos(0, 64, 0);
        BlockPos b = new BlockPos(1, 64, 0);
        BlockPos c = new BlockPos(6, 64, 0);
        follower.recordStep(a);
        follower.recordStep(b);
        follower.recordStep(a);
        follower.recordStep(b);

        assertTrue(follower.shouldReroute());
        assertEquals(c, follower.rerouteTarget(java.util.List.of(a, b, c), a).orElseThrow());
    }
}

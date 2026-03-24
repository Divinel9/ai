package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalTransportPathfinderTest {
    @Test
    void testFindTransportPath() {
        AnimalTransportPathfinder finder = new AnimalTransportPathfinder();

        List<BlockPos> path = finder.findTransportPath(new BlockPos(0, 64, 0), new BlockPos(6, 64, 6));

        assertEquals(3, path.size());
        assertEquals(new BlockPos(3, 64, 3), path.get(1));
    }
}

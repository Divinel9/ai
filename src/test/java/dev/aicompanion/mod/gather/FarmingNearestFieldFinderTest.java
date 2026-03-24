package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingNearestFieldFinderTest {
    @Test
    void testFindNearestField() {
        FarmingNearestFieldFinder finder = new FarmingNearestFieldFinder();

        BlockPos nearest = finder.findNearestField(
            new BlockPos(0, 64, 0),
            List.of(new BlockPos(10, 64, 10), new BlockPos(2, 64, 1), new BlockPos(5, 64, 5))
        );

        assertEquals(new BlockPos(2, 64, 1), nearest);
    }
}

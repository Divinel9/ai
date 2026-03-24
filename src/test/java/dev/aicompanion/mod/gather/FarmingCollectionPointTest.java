package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingCollectionPointTest {
    @Test
    void testDesignateCollectionPoint() {
        FarmingCollectionPoint point = new FarmingCollectionPoint();

        assertEquals(
            Set.of(new BlockPos(0, 64, -2), new BlockPos(2, 64, 0), new BlockPos(0, 64, 2), new BlockPos(-2, 64, 0), new BlockPos(0, 65, 0)),
            point.candidatePoints(new BlockPos(0, 64, 0))
        );
        assertEquals("farm:collection_point:pos=1,64,2", point.emitCode(new BlockPos(1, 64, 2)));
    }
}

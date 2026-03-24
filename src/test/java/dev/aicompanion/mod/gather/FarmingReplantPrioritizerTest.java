package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingReplantPrioritizerTest {
    @Test
    void testPrioritizeReplanting() {
        FarmingReplantPrioritizer prioritizer = new FarmingReplantPrioritizer();
        List<BlockPos> ordered = prioritizer.prioritizeReplanting(
            List.of(new BlockPos(3, 64, 3), new BlockPos(0, 64, 0), new BlockPos(1, 64, 1)),
            Map.of("wheat_seeds", 16)
        );

        assertEquals(new BlockPos(0, 64, 0), ordered.get(0));
        assertEquals(new BlockPos(1, 64, 1), ordered.get(1));
    }
}

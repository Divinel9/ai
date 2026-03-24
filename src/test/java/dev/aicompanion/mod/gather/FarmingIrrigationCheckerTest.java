package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingIrrigationCheckerTest {
    @Test
    void testDetectIrrigationChannels() {
        FarmingIrrigationChecker checker = new FarmingIrrigationChecker();
        BlockPos center = new BlockPos(0, 64, 0);
        Set<BlockPos> channels = checker.detectIrrigationChannels(
            center,
            8,
            Set.of(new BlockPos(2, 64, 0), new BlockPos(9, 64, 0), new BlockPos(-3, 64, 4))
        );

        assertEquals(2, channels.size());
        assertTrue(channels.contains(new BlockPos(2, 64, 0)));
        assertTrue(channels.contains(new BlockPos(-3, 64, 4)));
    }
}

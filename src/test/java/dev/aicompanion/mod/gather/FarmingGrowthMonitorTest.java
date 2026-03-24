package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingGrowthMonitorTest {
    @Test
    void testMonitorGrowthStages() {
        FarmingGrowthMonitor monitor = new FarmingGrowthMonitor();
        Map<BlockPos, Integer> snapshot = monitor.monitorGrowthStages(
            Map.of(new BlockPos(1, 64, 1), 3, new BlockPos(2, 64, 1), 7)
        );

        assertEquals(2, snapshot.size());
        assertEquals(7, snapshot.get(new BlockPos(2, 64, 1)));
    }
}

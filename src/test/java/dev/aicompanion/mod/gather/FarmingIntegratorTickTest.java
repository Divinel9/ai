package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingIntegratorTickTest {
    @Test
    void testTick() {
        FarmingIntegratorTick integrator = new FarmingIntegratorTick();

        FarmingIntegratorTick.FarmingTickSummary summary = integrator.tick(
            40L,
            Map.of(new BlockPos(1, 64, 1), 3, new BlockPos(2, 64, 2), 7),
            2
        );

        assertTrue(summary.executed());
        assertEquals(2, summary.monitoredCrops());
        assertEquals(2, summary.emergencyTargets());
        assertEquals(2, summary.queuedTasks());
    }
}

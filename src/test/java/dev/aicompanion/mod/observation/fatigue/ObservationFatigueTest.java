package dev.aicompanion.mod.observation.fatigue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ObservationFatigueTest {
    private final ObservationFatigue fatigue = new ObservationFatigue();

    @Test
    void zeroVisitsHaveNoFatigue() {
        assertEquals(0.0D, fatigue.getFatigueLevel(0));
    }

    @Test
    void fiveVisitsReachHalfFatigue() {
        assertEquals(0.5D, fatigue.getFatigueLevel(5));
    }

    @Test
    void fatigueCapsAtMaximum() {
        assertEquals(0.8D, fatigue.getFatigueLevel(20));
    }

    @Test
    void areaFatigueAccumulatesAndResetsOnNewArea() {
        BlockPos first = new BlockPos(0, 64, 0);
        BlockPos second = new BlockPos(10, 64, 0);
        assertEquals(0.05f, fatigue.visit(first));
        assertEquals(0.10f, fatigue.visit(first));
        fatigue.resetIfMoved(second);
        assertEquals(0.0f, fatigue.getFatigueScore(second));
        assertEquals(40, fatigue.adjustedScanInterval(20, 12.0D));
        assertTrue(fatigue.shouldThrottle(12.0D, 4.0D, 4));
    }
}

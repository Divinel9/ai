package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;

import org.junit.jupiter.api.Test;

final class UnderwaterBehaviorPolicyTest {

    @Test
    void lowAirRequestsSurfacing() {
        assertEquals("env:underwater:surface_now", UnderwaterBehaviorPolicy.checkAir(80).orElseThrow());
    }

    @Test
    void safeAirDoesNotWarn() {
        assertTrue(UnderwaterBehaviorPolicy.checkAir(200).isEmpty());
    }

    @Test
    void thresholdIsExclusive() {
        assertTrue(UnderwaterBehaviorPolicy.checkAir(100).isEmpty());
    }

    @Test
    void undergroundSafetyChecksCombineDepthDarknessAndLava() {
        assertIterableEquals(
            java.util.List.of("safety.underground:deep_zone", "safety.underground:torch", "safety.underground:lava"),
            UnderwaterBehaviorPolicy.getUndergroundSafetyChecks(20, 3, true)
        );
    }
}

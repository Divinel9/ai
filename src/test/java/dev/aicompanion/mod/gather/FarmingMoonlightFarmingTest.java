package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class FarmingMoonlightFarmingTest {
    @Test
    void testEvaluateMoonlightCondition() {
        FarmingMoonlightFarming moonlight = new FarmingMoonlightFarming();
        FarmingMoonlightFarming.MoonlightCondition fullMoon = moonlight.evaluateMoonlightCondition(0L);

        assertEquals(0, fullMoon.phase());
        assertTrue(fullMoon.favorable());
        assertEquals("farm:moonlight:phase=0:modifier=1.15:favorable=true", moonlight.emitCode(fullMoon));
    }
}

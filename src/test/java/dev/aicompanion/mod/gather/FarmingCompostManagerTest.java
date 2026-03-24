package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingCompostManagerTest {
    @Test
    void testEvaluateCompostMaterial() {
        FarmingCompostManager manager = new FarmingCompostManager();

        assertEquals(0.3D, manager.evaluateCompostMaterial("seeds"));
        assertEquals(0.65D, manager.evaluateCompostMaterial("wheat"));
        assertEquals("farm:fertilizer:field=field_a:mode=targeted", manager.planFertilizerUsage("field_a"));
    }
}

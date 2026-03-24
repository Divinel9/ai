package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UtilityTorchVsLanternDeciderTest {
    @Test
    void testDecideLightSource() {
        UtilityTorchVsLanternDecider decider = new UtilityTorchVsLanternDecider();
        assertEquals("utility:light_choice:location=base:choice=lantern:torch_level=14", decider.decideLightSource("base", false, 4, 2));
    }
}

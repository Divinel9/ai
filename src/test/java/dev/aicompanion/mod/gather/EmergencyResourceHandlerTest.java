package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class EmergencyResourceHandlerTest {

    @Test
    void testCrisisHandling() {
        EmergencyResourceHandler handler = new EmergencyResourceHandler();

        assertEquals("resource.emergency:type=crisis.no_food:action=gather_food", handler.handleResourceCrisis(EmergencyResourceHandler.CRISIS_NO_FOOD));
        assertEquals("resource.emergency:type=crisis.no_tool:action=craft_wooden_pickaxe", handler.handleResourceCrisis(EmergencyResourceHandler.CRISIS_NO_TOOL));
    }
}

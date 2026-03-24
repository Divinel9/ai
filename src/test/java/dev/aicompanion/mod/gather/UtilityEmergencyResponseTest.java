package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class UtilityEmergencyResponseTest {
    @Test
    void testHandleEmergency() {
        UtilityEmergencyResponse response = new UtilityEmergencyResponse();
        assertEquals("utility:emergency:type=utility.emergency.tool_break:action=swap", response.handleEmergency("utility.emergency.tool_break", Map.of("backup_tool", 1)));
    }
}

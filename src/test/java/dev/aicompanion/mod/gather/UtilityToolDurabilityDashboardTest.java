package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class UtilityToolDurabilityDashboardTest {
    @Test
    void testGenerateDashboard() {
        UtilityToolDurabilityDashboard dashboard = new UtilityToolDurabilityDashboard();
        assertEquals("utility:durability_dashboard:tools=2:lowest=pickaxe:percent=18", dashboard.generateDashboard(Map.of("pickaxe", 18, "shovel", 62)));
    }
}

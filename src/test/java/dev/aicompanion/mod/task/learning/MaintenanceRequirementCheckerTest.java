package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class MaintenanceRequirementCheckerTest {
    @Test
    void testUnusedSkillNeedsMaintenance() {
        List<String> needed = new MaintenanceRequirementChecker().checkMaintenanceNeeded(
            Map.of("mining", 40, "building", 10),
            Map.of("mining", 1_000L),
            60_000L
        );

        assertEquals(List.of("mining"), needed);
    }
}

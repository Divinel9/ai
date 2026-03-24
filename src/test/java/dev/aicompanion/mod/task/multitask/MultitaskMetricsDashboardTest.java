package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class MultitaskMetricsDashboardTest {
    @Test
    void testDashboardGenerated() {
        String dashboard = new MultitaskMetricsDashboard().generateDashboard(
            Map.of("load", 0.8f),
            List.of(new CompanionTask("BUILD", "build", "test", new JsonObject(), 0L, ""))
        );
        assertTrue(dashboard.startsWith("task:multitask:dashboard:"));
    }
}

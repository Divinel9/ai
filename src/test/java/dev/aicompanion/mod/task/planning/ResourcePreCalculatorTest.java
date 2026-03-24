package dev.aicompanion.mod.task.planning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class ResourcePreCalculatorTest {
    @Test
    void testBuildPlanResources() {
        var requirement = new ResourcePreCalculator().calculateRequired(new PlanDag(
            List.of(new PlanDag.PlanNode("1", "BUILD_STRUCTURE", "build")),
            List.of(),
            "build"));
        assertTrue(requirement.totals().containsKey("building_material"));
    }
}

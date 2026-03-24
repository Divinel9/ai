package dev.aicompanion.mod.task.planning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class PlanPreValidatorTest {
    @Test
    void testMissingResourceDetected() {
        List<PlanPreValidator.ValidationIssue> issues = new PlanPreValidator().validate(
            new PlanDag(List.of(new PlanDag.PlanNode("1", "BUILD_STRUCTURE", "build")), List.of(), "build"),
            null);
        assertEquals("missing_companion_context", issues.getFirst().code());
    }
}

package dev.aicompanion.mod.task.planning;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class PlanPauseResumeControllerTest {
    @Test
    void testPauseAndResume() {
        PlanDag dag = new PlanDag(List.of(new PlanDag.PlanNode("1", "BUILD_STRUCTURE", "build")), List.of(), "build");
        PlanPauseResumeController controller = new PlanPauseResumeController();
        controller.pause(dag);
        assertTrue(controller.isPaused(dag));
        controller.resume(dag);
        assertFalse(controller.isPaused(dag));
    }
}

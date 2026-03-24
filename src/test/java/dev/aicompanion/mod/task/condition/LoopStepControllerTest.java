package dev.aicompanion.mod.task.condition;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class LoopStepControllerTest {
    @Test
    void testExitAfterMaxIterations() {
        LoopStepController controller = new LoopStepController();
        assertTrue(controller.shouldContinueLoop(new LoopStepController.PlanLoopCondition(LoopStepController.LoopMode.UNTIL_ITERATIONS, 10, false), 9));
        assertFalse(controller.shouldContinueLoop(new LoopStepController.PlanLoopCondition(LoopStepController.LoopMode.UNTIL_ITERATIONS, 10, false), 10));
    }
}

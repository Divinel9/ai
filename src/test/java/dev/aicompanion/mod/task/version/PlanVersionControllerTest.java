package dev.aicompanion.mod.task.version;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.List;
import org.junit.jupiter.api.Test;

final class PlanVersionControllerTest {
    @Test
    void testVersionSaveAndLoad() {
        PlanVersionController controller = new PlanVersionController();
        int version = controller.saveVersion(new PlanDag(List.of(new PlanDag.PlanNode("1", "BUILD_STRUCTURE", "build")), List.of(), "build"));
        assertEquals("build", controller.loadVersion(version).goalType());
        assertTrue(controller.shouldAutoSave(600L));

        PlanDag dag = new PlanDag(List.of(new PlanDag.PlanNode("1", "BUILD_STRUCTURE", "build")), List.of(), "build");
        controller.saveRecoveryPoint("main", dag, 600L);
        assertEquals("build", controller.recover("main").goalType());
        assertFalse(controller.isCorrupted(dag));
    }
}

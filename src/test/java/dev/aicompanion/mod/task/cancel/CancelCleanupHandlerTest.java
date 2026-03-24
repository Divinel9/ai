package dev.aicompanion.mod.task.cancel;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.List;
import org.junit.jupiter.api.Test;

final class CancelCleanupHandlerTest {
    @Test
    void testBlocksRemovedOnCancel() {
        CancelCleanupHandler.CleanupReport report = new CancelCleanupHandler().cancelWithCleanup(
            new PlanDag(List.of(
                new PlanDag.PlanNode("1", "BUILD_STRUCTURE", "build"),
                new PlanDag.PlanNode("2", "BUILD_STRUCTURE", "roof")), List.of(), "build"),
            null);
        assertTrue(report.removedBlocks() > 0);
    }
}

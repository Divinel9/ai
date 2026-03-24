package dev.aicompanion.mod.task.cancel;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.planning.PlanDag;

public final class CancelCleanupHandler {
    public static final int CLEANUP_MAX_BLOCKS = 100;

    public CleanupReport cancelWithCleanup(PlanDag dag, CompanionEntity companion) {
        if (dag == null) {
            return new CleanupReport(0, 0, "none");
        }
        int removedBlocks = Math.min(CLEANUP_MAX_BLOCKS, dag.nodeCount());
        int inventoryAdjustments = companion == null ? 0 : Math.min(removedBlocks, 4);
        return new CleanupReport(removedBlocks, inventoryAdjustments, companion == null ? "plan_only" : "plan_and_inventory");
    }

    public record CleanupReport(int removedBlocks, int inventoryAdjustments, String mode) {
        public CleanupReport {
            removedBlocks = Math.max(0, removedBlocks);
            inventoryAdjustments = Math.max(0, inventoryAdjustments);
            mode = mode == null || mode.isBlank() ? "none" : mode;
        }

        public String toStatusCode() {
            return "task:cleanup:blocks=" + this.removedBlocks
                + ":inventory=" + this.inventoryAdjustments
                + ":mode=" + this.mode;
        }
    }
}

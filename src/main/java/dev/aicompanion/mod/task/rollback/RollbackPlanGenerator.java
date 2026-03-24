package dev.aicompanion.mod.task.rollback;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;

public final class RollbackPlanGenerator {
    public static final int ROLLBACK_MAX_BLOCKS = 200;

    public RollbackPlan generateRollback(CompanionTask task, List<BlockPos> placedBlocks) {
        if (task == null || placedBlocks == null || placedBlocks.isEmpty()) {
            return new RollbackPlan("none", List.of(), 0);
        }
        List<BlockPos> removals = new ArrayList<>();
        for (BlockPos placedBlock : placedBlocks) {
            if (placedBlock != null && removals.size() < ROLLBACK_MAX_BLOCKS) {
                removals.add(placedBlock.toImmutable());
            }
        }
        return new RollbackPlan(task.id(), removals, removals.size());
    }

    public record RollbackPlan(String taskId, List<BlockPos> removalOrder, int blockCount) {
        public RollbackPlan {
            taskId = taskId == null || taskId.isBlank() ? "none" : taskId;
            removalOrder = removalOrder == null ? List.of() : List.copyOf(removalOrder);
            blockCount = Math.max(0, blockCount);
        }
    }
}

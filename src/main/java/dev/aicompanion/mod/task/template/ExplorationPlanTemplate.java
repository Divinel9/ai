package dev.aicompanion.mod.task.template;

import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class ExplorationPlanTemplate {
    public static final int EXPLORE_CHUNK_SIZE = 16;

    public PlanDag createExplorationPlan(BlockPos center, int radius, ServerWorld world) {
        int safeRadius = Math.max(EXPLORE_CHUNK_SIZE, radius);
        int points = Math.max(1, safeRadius / EXPLORE_CHUNK_SIZE);
        List<PlanDag.PlanNode> nodes = new ArrayList<>();
        List<PlanDag.PlanEdge> edges = new ArrayList<>();
        String previousId = null;
        for (int i = 0; i < points; i++) {
            String moveId = "explore_move_" + i;
            String scanId = "explore_scan_" + i;
            nodes.add(new PlanDag.PlanNode(moveId, "MOVE_TO", "move"));
            nodes.add(new PlanDag.PlanNode(scanId, "OBSERVE_WORLD", "scan"));
            if (previousId != null) {
                edges.add(new PlanDag.PlanEdge(previousId, moveId));
            }
            edges.add(new PlanDag.PlanEdge(moveId, scanId));
            previousId = scanId;
        }
        return new PlanDag(nodes, edges, "exploration");
    }
}

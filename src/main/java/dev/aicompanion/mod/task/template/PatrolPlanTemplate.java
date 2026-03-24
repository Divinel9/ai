package dev.aicompanion.mod.task.template;

import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;

public final class PatrolPlanTemplate {
    public static final int PATROL_DEFAULT_LOOPS = 3;

    public PlanDag createPatrolPlan(List<BlockPos> waypoints, int loopCount) {
        List<BlockPos> safeWaypoints = waypoints == null ? List.of() : waypoints;
        int safeLoops = Math.max(1, loopCount);
        List<PlanDag.PlanNode> nodes = new ArrayList<>();
        List<PlanDag.PlanEdge> edges = new ArrayList<>();
        String previousId = null;
        int index = 0;
        for (int loop = 0; loop < safeLoops; loop++) {
            for (BlockPos ignored : safeWaypoints) {
                String nodeId = "patrol_" + index++;
                nodes.add(new PlanDag.PlanNode(nodeId, "MOVE_TO", "patrol"));
                if (previousId != null) {
                    edges.add(new PlanDag.PlanEdge(previousId, nodeId));
                }
                previousId = nodeId;
            }
        }
        return new PlanDag(nodes, edges, "patrol");
    }
}

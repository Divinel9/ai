package dev.aicompanion.mod.task.template;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.List;

public final class MiningPlanTemplate {
    public static final int MINING_STRIP_LENGTH = 50;

    public PlanDag createMiningPlan(String oreType, int targetCount, CompanionEntity companion) {
        return new PlanDag(
            List.of(
                new PlanDag.PlanNode("mine_check_tool", "CHECK_TOOLS", "tool"),
                new PlanDag.PlanNode("mine_move", "MOVE_TO", "move"),
                new PlanDag.PlanNode("mine_dig", "MINE_ORE", "mine"),
                new PlanDag.PlanNode("mine_return", "MOVE_TO", "return")
            ),
            List.of(
                new PlanDag.PlanEdge("mine_check_tool", "mine_move"),
                new PlanDag.PlanEdge("mine_move", "mine_dig"),
                new PlanDag.PlanEdge("mine_dig", "mine_return")
            ),
            oreType == null || oreType.isBlank() ? "mining" : oreType + "_mining"
        );
    }
}

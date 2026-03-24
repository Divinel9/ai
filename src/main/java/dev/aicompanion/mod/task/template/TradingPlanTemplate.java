package dev.aicompanion.mod.task.template;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.List;
import net.minecraft.util.math.BlockPos;

public final class TradingPlanTemplate {
    public static final int TRADE_MAX_ATTEMPTS = 5;

    public PlanDag createTradingPlan(BlockPos villagePos, List<String> desiredItems, CompanionEntity companion) {
        return new PlanDag(
            List.of(
                new PlanDag.PlanNode("trade_move", "MOVE_TO", "move"),
                new PlanDag.PlanNode("trade_find_villager", "OBSERVE_WORLD", "find"),
                new PlanDag.PlanNode("trade_execute", "TRADE", "trade"),
                new PlanDag.PlanNode("trade_return", "MOVE_TO", "return")
            ),
            List.of(
                new PlanDag.PlanEdge("trade_move", "trade_find_villager"),
                new PlanDag.PlanEdge("trade_find_villager", "trade_execute"),
                new PlanDag.PlanEdge("trade_execute", "trade_return")
            ),
            "trading"
        );
    }
}

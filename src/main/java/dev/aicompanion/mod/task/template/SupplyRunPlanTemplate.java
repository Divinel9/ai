package dev.aicompanion.mod.task.template;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.List;
import net.minecraft.util.math.BlockPos;

public final class SupplyRunPlanTemplate {
    public static final int SUPPLY_RUN_MAX_ITEMS = 27;

    public PlanDag createSupplyRun(BlockPos storagePos, List<String> neededItems, CompanionEntity companion) {
        return new PlanDag(
            List.of(
                new PlanDag.PlanNode("supply_gather", "GATHER_RESOURCE", "gather"),
                new PlanDag.PlanNode("supply_return", "MOVE_TO", "return"),
                new PlanDag.PlanNode("supply_store", "SORT_INVENTORY", "store")
            ),
            List.of(
                new PlanDag.PlanEdge("supply_gather", "supply_return"),
                new PlanDag.PlanEdge("supply_return", "supply_store")
            ),
            "supply_run"
        );
    }
}

package dev.aicompanion.mod.task.template;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.List;

public final class CombatPrepPlanTemplate {
    public static final int COMBAT_PREP_MIN_FOOD = 10;

    public PlanDag createCombatPrepPlan(String targetType, CompanionEntity companion) {
        return new PlanDag(
            List.of(
                new PlanDag.PlanNode("combat_check_gear", "CHECK_TOOLS", "gear"),
                new PlanDag.PlanNode("combat_prepare_potion", "SORT_INVENTORY", "potion"),
                new PlanDag.PlanNode("combat_prepare_food", "GATHER_RESOURCE", "food"),
                new PlanDag.PlanNode("combat_move", "MOVE_TO", "move")
            ),
            List.of(
                new PlanDag.PlanEdge("combat_check_gear", "combat_prepare_potion"),
                new PlanDag.PlanEdge("combat_prepare_potion", "combat_prepare_food"),
                new PlanDag.PlanEdge("combat_prepare_food", "combat_move")
            ),
            targetType == null || targetType.isBlank() ? "combat_prep" : targetType + "_combat_prep"
        );
    }
}

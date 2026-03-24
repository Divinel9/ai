package dev.aicompanion.mod.task.template;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.List;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class BaseImprovementPlanTemplate {
    public static final int IMPROVEMENT_SCAN_RADIUS = 16;

    public PlanDag createImprovementPlan(BlockPos baseCenter, CompanionEntity companion, ServerWorld world) {
        return new PlanDag(
            List.of(
                new PlanDag.PlanNode("base_light", "LIGHT_AREA", "light"),
                new PlanDag.PlanNode("base_defense", "BUILD_STRUCTURE", "defense"),
                new PlanDag.PlanNode("base_storage", "SORT_INVENTORY", "storage"),
                new PlanDag.PlanNode("base_decorate", "BUILD_STRUCTURE", "decorate")
            ),
            List.of(
                new PlanDag.PlanEdge("base_light", "base_defense"),
                new PlanDag.PlanEdge("base_defense", "base_storage"),
                new PlanDag.PlanEdge("base_storage", "base_decorate")
            ),
            "base_improvement"
        );
    }
}

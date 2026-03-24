package dev.aicompanion.mod.task.template;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.List;
import net.minecraft.util.math.BlockPos;

public final class BuildingPlanTemplate {
    public static final int BUILD_PHASE_COUNT = 4;

    public PlanDag createBuildPlan(String structureType, BlockPos location, CompanionEntity companion) {
        return new PlanDag(
            List.of(
                new PlanDag.PlanNode("build_gather", "GATHER_RESOURCE", "gather"),
                new PlanDag.PlanNode("build_foundation", "BUILD_STRUCTURE", "foundation"),
                new PlanDag.PlanNode("build_walls", "BUILD_STRUCTURE", "walls"),
                new PlanDag.PlanNode("build_roof", "BUILD_STRUCTURE", "roof")
            ),
            List.of(
                new PlanDag.PlanEdge("build_gather", "build_foundation"),
                new PlanDag.PlanEdge("build_foundation", "build_walls"),
                new PlanDag.PlanEdge("build_walls", "build_roof")
            ),
            structureType == null || structureType.isBlank() ? "build" : structureType
        );
    }
}

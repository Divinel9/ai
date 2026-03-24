package dev.aicompanion.mod.task.template;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.List;
import net.minecraft.util.math.BlockPos;

public final class FarmingPlanTemplate {
    public static final int FARM_DEFAULT_SIZE = 9;

    public PlanDag createFarmingPlan(String cropType, BlockPos farmPos, CompanionEntity companion) {
        return new PlanDag(
            List.of(
                new PlanDag.PlanNode("farm_till", "TILL_SOIL", "till"),
                new PlanDag.PlanNode("farm_seed", "PLANT_CROP", "seed"),
                new PlanDag.PlanNode("farm_water", "WATER_CROP", "water"),
                new PlanDag.PlanNode("farm_harvest", "HARVEST_CROP", "harvest")
            ),
            List.of(
                new PlanDag.PlanEdge("farm_till", "farm_seed"),
                new PlanDag.PlanEdge("farm_seed", "farm_water"),
                new PlanDag.PlanEdge("farm_water", "farm_harvest")
            ),
            cropType == null || cropType.isBlank() ? "farming" : cropType + "_farming"
        );
    }
}

package dev.aicompanion.mod.task.template;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.List;
import net.minecraft.server.world.ServerWorld;

public final class IdlePlanTemplate {
    public static final long IDLE_PLAN_DURATION_TICKS = 600L;

    public PlanDag createIdlePlan(CompanionEntity companion, ServerWorld world) {
        return new PlanDag(
            List.of(
                new PlanDag.PlanNode("idle_scan", "OBSERVE_WORLD", "observe"),
                new PlanDag.PlanNode("idle_sort", "SORT_INVENTORY", "sort"),
                new PlanDag.PlanNode("idle_report", "REPORT_STATUS", "report")
            ),
            List.of(
                new PlanDag.PlanEdge("idle_scan", "idle_sort"),
                new PlanDag.PlanEdge("idle_sort", "idle_report")
            ),
            "idle"
        );
    }
}

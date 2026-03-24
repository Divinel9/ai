package dev.aicompanion.mod.task.planning;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.List;

public final class PlanPreValidator {
    public static final int VALIDATION_MAX_ISSUES = 20;

    public List<ValidationIssue> validate(PlanDag dag, CompanionEntity companion) {
        List<ValidationIssue> issues = new ArrayList<>();
        if (dag == null || dag.nodes().isEmpty()) {
            issues.add(new ValidationIssue("empty_plan", "high"));
            return List.copyOf(issues);
        }
        ResourcePreCalculator.ResourceRequirement requirement = new ResourcePreCalculator().calculateRequired(dag);
        if (!requirement.totals().isEmpty() && companion == null) {
            issues.add(new ValidationIssue("missing_companion_context", "medium"));
        }
        if (dag.nodeCount() > PlanDagGenerator.MAX_DAG_NODES) {
            issues.add(new ValidationIssue("plan_too_large", "high"));
        }
        return List.copyOf(issues.subList(0, Math.min(issues.size(), VALIDATION_MAX_ISSUES)));
    }

    public record ValidationIssue(String code, String severity) {
        public ValidationIssue {
            code = code == null || code.isBlank() ? "unknown" : code;
            severity = severity == null || severity.isBlank() ? "low" : severity;
        }
    }
}

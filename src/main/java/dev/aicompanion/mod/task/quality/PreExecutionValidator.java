package dev.aicompanion.mod.task.quality;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.world.ServerWorld;

public final class PreExecutionValidator {
    public static final int PRE_VALIDATION_MAX_ISSUES = 10;

    public List<ValidationIssue> validateBeforeExecution(CompanionTask task, CompanionEntity companion, ServerWorld world) {
        List<ValidationIssue> issues = new ArrayList<>();
        if (task == null) {
            issues.add(new ValidationIssue("missing_task", "critical"));
            return issues;
        }
        if (companion == null) {
            issues.add(new ValidationIssue("missing_companion", "high"));
        }
        if (world == null) {
            issues.add(new ValidationIssue("missing_world", "high"));
        }
        if (task.actionId() == null || task.actionId().isBlank()) {
            issues.add(new ValidationIssue("missing_action_id", "high"));
        }
        JsonObject params = task.params();
        if (params.has("required_tool")) {
            String requiredTool = params.get("required_tool").getAsString();
            String availableTool = params.has("available_tool") ? params.get("available_tool").getAsString() : "";
            if (!requiredTool.equalsIgnoreCase(availableTool)) {
                issues.add(new ValidationIssue("missing_tool", "medium"));
            }
        }
        if (params.has("required_resource") && params.has("available_resource")) {
            int required = Math.max(0, params.get("required_resource").getAsInt());
            int available = Math.max(0, params.get("available_resource").getAsInt());
            if (available < required) {
                issues.add(new ValidationIssue("insufficient_resource", "medium"));
            }
        }
        if (params.has("danger_score") && params.get("danger_score").getAsFloat() > 0.8f) {
            issues.add(new ValidationIssue("danger_too_high", "high"));
        }
        if (issues.size() > PRE_VALIDATION_MAX_ISSUES) {
            return List.copyOf(issues.subList(0, PRE_VALIDATION_MAX_ISSUES));
        }
        return List.copyOf(issues);
    }

    public record ValidationIssue(String code, String severity) {
        public ValidationIssue {
            code = code == null ? "" : code;
            severity = severity == null ? "low" : severity;
        }
    }
}

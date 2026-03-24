package dev.aicompanion.mod.task.debug;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.Map;

public final class TaskDebugger {
    public DiagnosisReport diagnose(String taskId, String errorType, Map<String, Object> context) {
        String cause = mapErrorToCause(errorType);
        String suggestion = switch (cause) {
            case "workload_exceeded" -> "task:debug:suggest=split";
            case "resource_shortage" -> "task:debug:suggest=resupply";
            default -> "task:debug:suggest=inspect";
        };
        return new DiagnosisReport(taskId == null ? "" : taskId, cause, suggestion);
    }

    public String mapErrorToCause(String errorType) {
        return switch (errorType == null ? "" : errorType) {
            case "timeout" -> "workload_exceeded";
            case "resource" -> "resource_shortage";
            default -> "unknown";
        };
    }

    public record DiagnosisReport(String taskId, String cause, String suggestion) {
        public String toStatusCode() {
            return "task:debug:id=" + taskId + ":cause=" + cause;
        }
    }

    public String dumpState(CompanionTask task) {
        if (task == null) {
            return "task:debug:id=none:state=missing";
        }
        return "task:debug:id=" + task.id()
            + ":state=" + task.status().name().toLowerCase(java.util.Locale.ROOT)
            + ":action=" + task.actionId()
            + ":ticks=" + task.executionTicks();
    }
}

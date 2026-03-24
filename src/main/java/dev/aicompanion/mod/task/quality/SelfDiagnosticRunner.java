package dev.aicompanion.mod.task.quality;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.world.ServerWorld;

public final class SelfDiagnosticRunner {
    public static final int DIAGNOSTIC_INTERVAL_TICKS = 12000;

    public DiagnosticReport runDiagnostics(CompanionEntity companion, ServerWorld world) {
        List<String> issues = new ArrayList<>();
        if (companion == null) {
            issues.add("missing_companion");
            return new DiagnosticReport("critical", issues.size(), List.copyOf(issues), "quality:diagnostic:critical:issues=" + issues.size());
        }
        if (world == null) {
            issues.add("missing_world");
        }
        if (companion.getMemorySystem().snapshot().isEmpty()) {
            issues.add("memory_empty");
        }
        if (companion.getTaskQueue().snapshot().isEmpty()) {
            issues.add("task_queue_empty");
        }
        if (companion.getBehaviorSettings().getLastWorkCycleSummary().isBlank()) {
            issues.add("missing_work_summary");
        }
        String status = issues.size() >= 3 ? "critical" : issues.isEmpty() ? "ok" : "warn";
        return new DiagnosticReport(status, issues.size(), List.copyOf(issues), "quality:diagnostic:" + status + ":issues=" + issues.size());
    }

    public record DiagnosticReport(String overallStatus, int issueCount, List<String> issues, String statusCode) {
        public DiagnosticReport {
            overallStatus = overallStatus == null ? "ok" : overallStatus;
            issueCount = Math.max(0, issueCount);
            issues = issues == null ? List.of() : List.copyOf(issues);
            statusCode = statusCode == null ? "" : statusCode;
        }
    }
}

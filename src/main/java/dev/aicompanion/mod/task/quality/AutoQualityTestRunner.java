package dev.aicompanion.mod.task.quality;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.world.ServerWorld;

public final class AutoQualityTestRunner {
    public static final int AUTO_TEST_INTERVAL_TICKS = 24000;

    public TestReport runAutoTests(CompanionEntity companion, ServerWorld world) {
        SelfDiagnosticRunner.DiagnosticReport diagnostics = new SelfDiagnosticRunner().runDiagnostics(companion, world);
        java.util.List<String> issues = new StateConsistencyValidator().validateConsistency(companion);
        boolean consistent = issues.isEmpty();
        int executedChecks = 2;
        int passedChecks = 0;
        if ("ok".equals(diagnostics.overallStatus()) || "warn".equals(diagnostics.overallStatus())) {
            passedChecks++;
        }
        if (consistent) {
            passedChecks++;
        }
        String status = passedChecks == executedChecks ? "pass" : passedChecks == 0 ? "fail" : "warn";
        return new TestReport(
            status,
            executedChecks,
            passedChecks,
            "quality:auto_test:status=" + status + ":passed=" + passedChecks + ":checks=" + executedChecks
        );
    }

    public record TestReport(String overallStatus, int executedChecks, int passedChecks, String statusCode) {
        public TestReport {
            overallStatus = overallStatus == null ? "fail" : overallStatus;
            executedChecks = Math.max(0, executedChecks);
            passedChecks = Math.max(0, Math.min(executedChecks, passedChecks));
            statusCode = statusCode == null ? "" : statusCode;
        }
    }
}

package dev.aicompanion.mod.task.quality;

import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskResultSummary;

public final class PostExecutionVerifier {
    public static final float VERIFICATION_TOLERANCE = 0.05f;

    public VerificationResult verifyAfterExecution(CompanionTask task, TaskResultSummary.TaskResult result) {
        if (task == null || result == null) {
            return new VerificationResult(false, 0.0f, "quality:verify:missing_context");
        }
        boolean completed = "completed".equalsIgnoreCase(result.status());
        float goalMatch = goalMatch(task, result);
        boolean verified = completed && goalMatch >= 1.0f - VERIFICATION_TOLERANCE;
        String statusCode = "quality:verify:task="
            + task.actionId().toLowerCase(java.util.Locale.ROOT)
            + ":verified="
            + verified
            + ":match="
            + Math.round(goalMatch * 100.0f);
        return new VerificationResult(verified, goalMatch, statusCode);
    }

    private static float goalMatch(CompanionTask task, TaskResultSummary.TaskResult result) {
        String goal = task.goal() == null ? "" : task.goal().trim().toLowerCase(java.util.Locale.ROOT);
        String detail = result.detail() == null ? "" : result.detail().trim().toLowerCase(java.util.Locale.ROOT);
        if (goal.isBlank()) {
            return 1.0f;
        }
        return detail.contains(goal) ? 1.0f : 0.0f;
    }

    public record VerificationResult(boolean verified, float goalMatch, String statusCode) {
        public VerificationResult {
            goalMatch = Math.max(0.0f, Math.min(1.0f, goalMatch));
            statusCode = statusCode == null ? "" : statusCode;
        }
    }
}

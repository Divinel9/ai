package dev.aicompanion.mod.task;

import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;

public final class TaskSafetyValidator {
    public SafetyAssessment validate(CompanionTask task, CompanionPerceptionSnapshot perception) {
        String domain = TaskSurfaceSupport.domain(task);
        boolean safe = true;
        String band = "low";
        if (perception != null && perception.isCriticallyDangerous() && !"combat".equals(domain)) {
            safe = false;
            band = "critical";
        } else if (perception != null && perception.isDangerous() && "explore".equals(domain)) {
            safe = false;
            band = "high";
        } else if (perception != null && perception.isCompanionLowHealth()) {
            band = "medium";
            safe = !"combat".equals(domain);
        }
        return new SafetyAssessment(safe, band, "task:safety:domain=" + domain + ":safe=" + safe + ":risk=" + band);
    }

    public record SafetyAssessment(boolean safe, String riskBand, String statusCode) {
        public SafetyAssessment {
            riskBand = riskBand == null || riskBand.isBlank() ? "low" : riskBand;
            statusCode = statusCode == null ? "" : statusCode;
        }
    }
}

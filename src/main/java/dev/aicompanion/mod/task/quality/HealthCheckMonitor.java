package dev.aicompanion.mod.task.quality;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class HealthCheckMonitor {
    public static final int HEALTH_CHECK_INTERVAL = 200;
    private static final float LOW_HEALTH_THRESHOLD = 0.35f;

    public HealthStatus checkHealth(CompanionEntity companion) {
        if (companion == null) {
            return new HealthStatus("critical", 0.0f, "quality:health:missing_companion");
        }
        float maxHealth = Math.max(1.0f, companion.getMaxHealth());
        float normalizedHealth = Math.max(0.0f, Math.min(1.0f, companion.getHealth() / maxHealth));
        String status = normalizedHealth <= LOW_HEALTH_THRESHOLD ? "low" : "ok";
        return new HealthStatus(status, normalizedHealth, "quality:health:" + status + ":hp=" + Math.round(normalizedHealth * 100.0f));
    }

    public record HealthStatus(String label, float normalizedHealth, String statusCode) {
        public HealthStatus {
            label = label == null ? "ok" : label;
            normalizedHealth = Math.max(0.0f, Math.min(1.0f, normalizedHealth));
            statusCode = statusCode == null ? "" : statusCode;
        }
    }
}

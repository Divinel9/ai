package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilityAlertSystem {
    static final int DEFAULT_ALERT_COOLDOWN = 200;
    static final int DEFAULT_ALERT_THRESHOLD = 50;

    String alert(String type, int priority, String detail) {
        return "utility:alert:type=" + normalize(type)
            + ":priority=" + Math.max(0, priority)
            + ":detail=" + normalize(detail);
    }

    boolean shouldAlert(int priority, int threshold) {
        return Math.max(0, priority) >= Math.max(0, threshold);
    }

    int getAlertCooldown(String type) {
        String normalized = normalize(type);
        if (normalized.contains("danger") || normalized.contains("fire")) {
            return 40;
        }
        if (normalized.contains("inventory") || normalized.contains("fuel")) {
            return 100;
        }
        return DEFAULT_ALERT_COOLDOWN;
    }

    String emitCode(String type, int count) {
        return "utility:alert:type=" + normalize(type) + ":count=" + Math.max(0, count);
    }

    String emitCode(String type, int count, String detail) {
        String normalizedType = normalize(type);
        String normalizedDetail = normalize(detail);
        int priority = Math.min(100, Math.max(0, count) * 20 + detailPriority(normalizedDetail));
        return "utility:alert:type=" + normalizedType
            + ":count=" + Math.max(0, count)
            + ":priority="
            + priority
            + ":cooldown="
            + getAlertCooldown(normalizedType)
            + ":active="
            + shouldAlert(priority, DEFAULT_ALERT_THRESHOLD)
            + ":detail="
            + detailTag(normalizedDetail);
    }

    private int detailPriority(String detail) {
        if (detail == null || detail.isBlank()) {
            return 0;
        }
        if (detail.contains("unsafe") || detail.contains("critical") || detail.contains("error")) {
            return 60;
        }
        if (detail.contains("failure") || detail.contains("failed") || detail.contains("no_target")) {
            return 40;
        }
        if (detail.contains("low") || detail.contains("missing")) {
            return 20;
        }
        return 0;
    }

    private String detailTag(String detail) {
        if (detail == null || detail.isBlank()) {
            return "none";
        }
        if (detail.contains(":status=")) {
            return detail.substring(detail.indexOf(":status=") + ":status=".length());
        }
        int separator = detail.indexOf(':');
        if (separator >= 0 && separator + 1 < detail.length()) {
            return detail.substring(separator + 1).replace(':', '/');
        }
        return detail;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "utility" : value.toLowerCase(Locale.ROOT);
    }
}

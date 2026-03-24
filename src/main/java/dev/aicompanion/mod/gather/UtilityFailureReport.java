package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilityFailureReport {
    String report(String system, String reason, int severity) {
        return "utility:failure:system=" + normalize(system)
            + ":type=" + getFailureType(reason)
            + ":severity=" + Math.max(0, severity);
    }

    String getFailureType(String reason) {
        String normalized = normalize(reason);
        if (normalized.contains("missing") || normalized.contains("none") || normalized.contains("no_target") || normalized.contains("no_disc")) {
            return "missing_resource";
        }
        if (normalized.contains("blocked") || normalized.contains("jam") || normalized.contains("invalid") || normalized.contains("rejected")) {
            return "blocked";
        }
        if (normalized.contains("unsafe") || normalized.contains("danger")) {
            return "unsafe";
        }
        if (normalized.contains("low") || normalized.contains("empty")) {
            return "low_supply";
        }
        return "generic";
    }

    String suggestFix(String failureType) {
        String normalized = normalize(failureType);
        return switch (normalized) {
            case "missing_resource" -> "utility:fix:restock";
            case "blocked" -> "utility:fix:clear_path";
            case "unsafe" -> "utility:fix:secure_area";
            case "low_supply" -> "utility:fix:refill";
            default -> "utility:fix:retry";
        };
    }

    String emitCode(String action, int failures) {
        return "utility:failure:action=" + normalize(action) + ":count=" + Math.max(0, failures);
    }

    String emitCode(String action, int failures, String detail) {
        String failureType = getFailureType(detail);
        return "utility:failure:action=" + normalize(action)
            + ":type=" + failureType
            + ":count=" + Math.max(0, failures)
            + ":fix=" + suggestFix(failureType).replace("utility:fix:", "");
    }

    String emitCode(String system, String type, int severity) {
        return "utility:failure:system=" + normalize(system)
            + ":type=" + normalize(type)
            + ":severity=" + Math.max(0, severity);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "utility" : value.toLowerCase(Locale.ROOT);
    }
}

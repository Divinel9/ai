package dev.aicompanion.mod.gather;

import java.util.Locale;

final class TradeFailureReport {
    String report(String reason, String villagerType, String item, int attemptedPrice) {
        return "trade:failure:merchant=" + normalize(villagerType)
            + ":item=" + normalize(item)
            + ":type=" + getFailureType(reason)
            + ":price=" + Math.max(0, attemptedPrice);
    }

    String getFailureType(String reason) {
        String normalized = normalize(reason);
        return switch (normalized) {
            case "no_stock", "out_of_stock" -> "out_of_stock";
            case "not_enough_emeralds", "insufficient_emeralds" -> "insufficient_emeralds";
            case "hostile_village", "unsafe" -> "hostile_village";
            default -> "no_trade";
        };
    }

    String suggestFix(String failureType) {
        String normalized = normalize(failureType);
        return switch (normalized) {
            case "out_of_stock" -> "trade:fix:seek_backup_stock";
            case "insufficient_emeralds" -> "trade:fix:farm_emeralds";
            case "hostile_village" -> "trade:fix:secure_village";
            default -> "trade:fix:find_other_merchant";
        };
    }

    String emitCode(String reason, String recovery, double cost) {
        return "trade:failure_report:reason=" + normalize(reason)
            + ":recovery=" + normalize(recovery)
            + ":cost=" + String.format(java.util.Locale.ROOT, "%.2f", Math.max(0.0D, cost));
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}

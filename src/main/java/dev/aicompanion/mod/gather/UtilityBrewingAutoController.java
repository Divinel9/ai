package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

// TODO [R2-M3]: This controller is status-code-only and does not interact with
// real BrewingStandBlockEntity. Needs real block entity interaction for
// actual brewing functionality.
final class UtilityBrewingAutoController {
    boolean shouldAutoBrew(String potionType, int currentStock, int targetStock) {
        return Math.max(0, currentStock) < Math.max(0, targetStock);
    }

    String getNextBrew(Map<String, Integer> stock, Map<String, Integer> targets) {
        Map<String, Integer> safeTargets = targets == null ? Map.of() : targets;
        for (Map.Entry<String, Integer> entry : safeTargets.entrySet()) {
            int current = stock == null ? 0 : stock.getOrDefault(entry.getKey(), 0);
            if (current < entry.getValue()) {
                return normalize(entry.getKey());
            }
        }
        return "none";
    }

    boolean isBrewingComplete(long startTick, long currentTick, int brewTime) {
        return Math.max(0L, currentTick - startTick) >= Math.max(0, brewTime);
    }

    String emitCode(String potion, int stock, int target) {
        return "survival:auto_brew:potion=" + normalize(potion)
            + ":stock=" + Math.max(0, stock)
            + ":target=" + Math.max(0, target);
    }

    boolean shouldQueue(boolean hasStand, int bottleCount, int wartCount) {
        return hasStand && bottleCount > 0 && wartCount > 0;
    }

    String emitCode(String potionId, int queueSize) {
        String normalized = potionId == null || potionId.isBlank() ? "healing" : potionId.toLowerCase(java.util.Locale.ROOT);
        return "survival:auto_brew:potion=" + normalized + ":queue=" + Math.max(0, queueSize);
    }

    String emitCode(String potionId, int queueSize, String context, int failureCount) {
        String normalized = potionId == null || potionId.isBlank() ? "healing" : potionId.toLowerCase(Locale.ROOT);
        String normalizedContext = normalize(context);
        return "survival:auto_brew:potion=" + normalized
            + ":queue=" + Math.max(0, queueSize)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + brewMode(normalizedContext)
            + ":focus=" + brewFocus(normalizedContext);
    }

    private String brewMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "queue";
    }

    private String brewFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "recovery";
        }
        if (containsAny(context, "food", "hunger", "health")) {
            return "healing";
        }
        return "brew";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "healing" : value.toLowerCase(Locale.ROOT);
    }
}

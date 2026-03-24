package dev.aicompanion.mod.observation.resource;

import java.util.List;
import java.util.Optional;

public final class ResourceDepletionPredictor {
    public static final int DEPLETION_HISTORY_SIZE = 20;

    public Optional<String> predict(String itemId, int currentCount, List<Integer> recentUsage) {
        if (itemId == null || itemId.isBlank() || currentCount <= 0 || recentUsage == null || recentUsage.isEmpty()) {
            return Optional.empty();
        }
        double avgUsage = recentUsage.stream().limit(DEPLETION_HISTORY_SIZE).mapToInt(Integer::intValue).average().orElse(0.0D);
        if (avgUsage <= 0.0D) {
            return Optional.empty();
        }
        long remainingTicks = Math.max(1L, Math.round(currentCount / avgUsage));
        return Optional.of("observation:resource_depletion:item=" + itemId + ":remaining_ticks=" + remainingTicks);
    }

    public String predict(String resource, int currentAmount, int usagePerDay) {
        int safeUsage = Math.max(1, usagePerDay);
        int daysRemaining = Math.max(0, currentAmount) / safeUsage;
        return "observation:resource_depletion:resource=" + (resource == null ? "unknown" : resource)
            + ":days=" + daysRemaining
            + ":level=" + getWarningLevel(daysRemaining);
    }

    public String getWarningLevel(int daysRemaining) {
        if (daysRemaining < 3) {
            return "critical";
        }
        if (daysRemaining < 7) {
            return "warning";
        }
        return "stable";
    }

    public String suggestAction(String resource, int daysRemaining) {
        String action = daysRemaining < 3 ? "gather_now" : daysRemaining < 7 ? "conserve" : "maintain";
        return "observation:resource_action:resource=" + (resource == null ? "unknown" : resource) + ":action=" + action;
    }

    public double averageUsage(List<Integer> recentUsage) {
        if (recentUsage == null || recentUsage.isEmpty()) {
            return 0.0D;
        }
        return recentUsage.stream().limit(DEPLETION_HISTORY_SIZE).mapToInt(Integer::intValue).average().orElse(0.0D);
    }

    public boolean isDepletingFast(int currentCount, List<Integer> recentUsage) {
        double usage = averageUsage(recentUsage);
        return usage > 0.0D && currentCount / usage <= 40.0D;
    }

    public String summarize(String itemId, int currentCount, List<Integer> recentUsage) {
        return "observation:resource_usage:item=" + (itemId == null || itemId.isBlank() ? "unknown" : itemId)
            + ":avg=" + String.format(java.util.Locale.ROOT, "%.2f", averageUsage(recentUsage))
            + ":fast=" + isDepletingFast(currentCount, recentUsage);
    }
}

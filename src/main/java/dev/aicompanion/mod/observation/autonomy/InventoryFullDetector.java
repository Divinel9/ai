package dev.aicompanion.mod.observation.autonomy;

import java.util.Optional;

public final class InventoryFullDetector {
    public static final int WARNING_THRESHOLD = 3;
    private static final double FULL_THRESHOLD = 0.95D;
    private static final double WARNING_USAGE_THRESHOLD = 0.80D;

    public Optional<String> check(int emptySlots) {
        return emptySlots <= WARNING_THRESHOLD
            ? Optional.of("observation:inventory_nearly_full:empty_slots=" + Math.max(0, emptySlots))
            : Optional.empty();
    }

    public boolean isFull(int usedSlots, int totalSlots) {
        return getUsagePercent(usedSlots, totalSlots) >= FULL_THRESHOLD;
    }

    public double getUsagePercent(int used, int total) {
        int safeTotal = Math.max(1, total);
        return Math.max(0.0D, Math.min(1.0D, Math.max(0, used) / (double) safeTotal));
    }

    public boolean shouldDropLowValue(int usedSlots, int totalSlots, boolean hasChestNearby) {
        return getUsagePercent(usedSlots, totalSlots) >= FULL_THRESHOLD && !hasChestNearby;
    }

    public String getAlertLevel(double usagePercent) {
        double safePercent = Math.max(0.0D, Math.min(1.0D, usagePercent));
        if (safePercent >= FULL_THRESHOLD) {
            return "observation:inventory_alert:level=full";
        }
        if (safePercent >= WARNING_USAGE_THRESHOLD) {
            return "observation:inventory_alert:level=warning";
        }
        return "observation:inventory_alert:level=normal";
    }
}

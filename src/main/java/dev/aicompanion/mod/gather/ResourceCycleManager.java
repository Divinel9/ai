package dev.aicompanion.mod.gather;

import java.util.Locale;

final class ResourceCycleManager {
    record CycleBalance(String resourceId, int produced, int consumed, String status) {}

    CycleBalance trackCycle(String resourceId, int produced, int consumed) {
        int normalizedProduced = Math.max(0, produced);
        int normalizedConsumed = Math.max(0, consumed);
        String status = normalizedProduced > normalizedConsumed
            ? "surplus"
            : (normalizedProduced < normalizedConsumed ? "deficit" : "balanced");
        return new CycleBalance(normalize(resourceId), normalizedProduced, normalizedConsumed, status);
    }

    boolean isSustainable(CycleBalance balance) {
        return balance != null && !"deficit".equals(balance.status());
    }

    String emitCycleCode(CycleBalance balance) {
        if (balance == null) {
            return "economy:cycle:resource=resource:balance=balanced";
        }
        return "economy:cycle:resource=" + balance.resourceId() + ":balance=" + balance.status();
    }

    private String normalize(String resourceId) {
        return resourceId == null || resourceId.isBlank() ? "resource" : resourceId.toLowerCase(Locale.ROOT);
    }
}

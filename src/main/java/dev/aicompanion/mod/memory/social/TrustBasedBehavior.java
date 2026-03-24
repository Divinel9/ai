package dev.aicompanion.mod.memory.social;

public final class TrustBasedBehavior {
    public static final float TRUST_THRESHOLD_LOW = 0.3F;
    private static final float TRUST_THRESHOLD_MEDIUM = 0.4F;
    public static final float TRUST_THRESHOLD_HIGH = 0.7F;

    public TrustBasedBehavior() {}

    public static String decideTrustAction(float relationship, String requestType) {
        String normalized = requestType == null ? "" : requestType.toLowerCase(java.util.Locale.ROOT);
        boolean dangerous = normalized.contains("lava") || normalized.contains("void") || normalized.contains("explosion");
        if (relationship >= TRUST_THRESHOLD_HIGH) {
            return "memory:trust:accept_all";
        }
        if (relationship >= TRUST_THRESHOLD_MEDIUM && !dangerous) {
            return "memory:trust:accept_all";
        }
        if (relationship <= TRUST_THRESHOLD_LOW && dangerous) {
            return "memory:trust:reject_risky";
        }
        return "memory:trust:accept_safe";
    }

    public String modifyAction(float trustLevel, String action) {
        String safeAction = action == null || action.isBlank() ? "idle" : action.toLowerCase(java.util.Locale.ROOT);
        if (trustLevel < TRUST_THRESHOLD_LOW) {
            return "guarded:" + safeAction;
        }
        if (trustLevel >= TRUST_THRESHOLD_HIGH) {
            return "eager:" + safeAction;
        }
        return "steady:" + safeAction;
    }

    public boolean shouldShareResources(float trustLevel) {
        return trustLevel >= TRUST_THRESHOLD_MEDIUM;
    }

    public long getResponseDelay(float trustLevel) {
        if (trustLevel < TRUST_THRESHOLD_LOW) {
            return 40L;
        }
        if (trustLevel < TRUST_THRESHOLD_MEDIUM) {
            return 20L;
        }
        return 5L;
    }
}

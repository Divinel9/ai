package dev.aicompanion.mod.gather;

final class UtilityFoodStockTarget {
    static final int DEFAULT_TARGET = 24;
    static final int FOOD_RESERVE_MIN = 32;

    int getTarget(int companionCount, int daysAhead) {
        return Math.max(DEFAULT_TARGET, Math.max(1, companionCount) * Math.max(1, daysAhead) * 8);
    }

    boolean isStockSufficient(int current, int target) {
        return Math.max(0, current) >= Math.max(0, target);
    }

    int getDeficit(int current, int target) {
        return deficit(current, target);
    }

    java.util.List<String> getPriorityCrops(int deficit) {
        if (deficit >= 32) {
            return java.util.List.of("potato", "carrot", "wheat");
        }
        if (deficit > 0) {
            return java.util.List.of("wheat", "carrot");
        }
        return java.util.List.of();
    }

    String emitCode(int current, int target, int deficit) {
        return "survival:food_target:current=" + Math.max(0, current)
            + ":target=" + Math.max(0, target)
            + ":deficit=" + Math.max(0, deficit);
    }

    int deficit(int current, int target) {
        return Math.max(0, Math.max(0, target) - Math.max(0, current));
    }

    int monitorReserve(java.util.Map<String, Integer> foodInventory) {
        if (foodInventory == null || foodInventory.isEmpty()) {
            return 0;
        }
        return foodInventory.values().stream().mapToInt(count -> Math.max(0, count)).sum();
    }

    String monitorFoodReserve(java.util.Map<String, Integer> foodInventory) {
        int current = monitorReserve(foodInventory);
        int need = Math.max(0, FOOD_RESERVE_MIN - current);
        String status = current <= 0 ? "empty" : (need > 0 ? "low" : "stable");
        return "survival:food_reserve:current=" + current + ":need=" + need + ":status=" + status;
    }

    String monitorFoodReserve(java.util.Map<String, Integer> foodInventory, String context, int failureCount) {
        int current = monitorReserve(foodInventory);
        int need = Math.max(0, FOOD_RESERVE_MIN - current);
        String status = current <= 0 ? "empty" : (need > 0 ? "low" : "stable");
        String normalizedContext = normalize(context);
        return "survival:food_reserve:current=" + current
            + ":need=" + need
            + ":status=" + status
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + stockMode(normalizedContext, status)
            + ":focus=" + stockFocus(normalizedContext);
    }

    String emitCode(int current, int target) {
        return "survival:food_target:current=" + Math.max(0, current) + ":target=" + Math.max(0, target);
    }

    String emitCode(int current, int target, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:food_target:current=" + Math.max(0, current)
            + ":target=" + Math.max(0, target)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + stockMode(normalizedContext, deficit(current, target) > 0 ? "low" : "stable")
            + ":focus=" + stockFocus(normalizedContext);
    }

    private String stockMode(String context, String status) {
        if ("empty".equals(status) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "low".equals(status) ? "restock" : "steady";
    }

    private String stockFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "reserve";
        }
        if (containsAny(context, "farm", "harvest", "crop")) {
            return "farm";
        }
        return "food";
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
        return value == null || value.isBlank() ? "survival" : value.toLowerCase(java.util.Locale.ROOT);
    }
}

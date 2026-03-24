package dev.aicompanion.mod.gather;

final class TradeEmeraldPlanner {
    static final double EMERALD_BUFFER_RATIO = 1.2D;
    static final int MAX_EARNING_SOURCES = 5;
    static final long PLAN_RECALC_INTERVAL = 6000L;
    static final int EMERALD_FARM_BATCH = 32;
    record EmeraldPlan(int current, int projected, String action) {}
    record EmeraldFarmPlan(String cropType, int batches, String tradeTarget) {}

    EmeraldPlan plan(int current, int projected, boolean canFarm) {
        if (projected < current) {
            return new EmeraldPlan(current, projected, canFarm ? "farm" : "save");
        }
        if (projected < 16) {
            return new EmeraldPlan(current, projected, canFarm ? "farm" : "trade");
        }
        return new EmeraldPlan(current, projected, "stable");
    }

    int targetWithBuffer(int target) {
        return (int) Math.ceil(Math.max(0, target) * EMERALD_BUFFER_RATIO);
    }

    String emitCode(EmeraldPlan plan) {
        EmeraldPlan normalized = plan == null ? new EmeraldPlan(0, 0, "stable") : plan;
        return "trade:emerald_plan:current=" + Math.max(0, normalized.current())
            + ":projected=" + Math.max(0, normalized.projected())
            + ":action=" + normalize(normalized.action());
    }

    EmeraldFarmPlan planEmeraldFarming(java.util.Map<String, Integer> cropInventory, java.util.List<String> availableTrades) {
        java.util.Map<String, Integer> safeInventory = cropInventory == null ? java.util.Map.of() : cropInventory;
        String crop = safeInventory.entrySet().stream()
            .max(java.util.Map.Entry.comparingByValue())
            .map(java.util.Map.Entry::getKey)
            .orElse("wheat");
        int amount = Math.max(0, safeInventory.getOrDefault(crop, 0));
        int batches = amount == 0 ? 0 : (int) Math.ceil(amount / (double) EMERALD_FARM_BATCH);
        String targetTrade = availableTrades == null || availableTrades.isEmpty() ? "emerald" : normalize(availableTrades.getFirst());
        return new EmeraldFarmPlan(normalize(crop), batches, targetTrade);
    }

    String emitFarmCode(EmeraldFarmPlan plan) {
        EmeraldFarmPlan safePlan = plan == null ? new EmeraldFarmPlan("wheat", 0, "emerald") : plan;
        return "trade:emerald_farm:crop=" + safePlan.cropType()
            + ":batches=" + safePlan.batches()
            + ":trade=" + safePlan.tradeTarget();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "stable" : value.toLowerCase(java.util.Locale.ROOT);
    }
}

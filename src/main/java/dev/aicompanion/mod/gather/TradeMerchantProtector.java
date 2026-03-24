package dev.aicompanion.mod.gather;

final class TradeMerchantProtector {
    static final double PROTECT_RADIUS = 16.0D;
    static final double COMBAT_PRIORITY_ZOMBIE = 0.9D;
    static final long INDOOR_GUIDE_NIGHTFALL = 12500L;
    record MerchantRisk(String merchantId, int hostiles, String risk) {}

    MerchantRisk assess(String merchantId, int hostiles, boolean importantMerchant) {
        int normalizedHostiles = Math.max(0, hostiles);
        String risk = normalizedHostiles >= 3
            ? "high"
            : normalizedHostiles > 0 && importantMerchant
                ? "guard"
                : normalizedHostiles > 0
                    ? "watch"
                    : "clear";
        return new MerchantRisk(normalize(merchantId), normalizedHostiles, risk);
    }

    String emitCode(MerchantRisk risk) {
        MerchantRisk normalized = risk == null ? new MerchantRisk("unknown", 0, "clear") : risk;
        return "trade:merchant_protect:merchant=" + normalize(normalized.merchantId())
            + ":risk=" + normalize(normalized.risk())
            + ":hostiles=" + Math.max(0, normalized.hostiles());
    }

    boolean shouldGuideIndoors(long worldTick, int hostiles) {
        return Math.floorMod(worldTick, 24000L) >= INDOOR_GUIDE_NIGHTFALL || hostiles > 0;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}

package dev.aicompanion.mod.gather;

final class TradeTimingOptimizer {
    record TimingPlan(String action, long eta) {}

    TimingPlan choose(int cooldownRemaining, long restockEta, boolean hasAlternateWork) {
        int normalizedCooldown = Math.max(0, cooldownRemaining);
        long normalizedRestock = Math.max(0L, restockEta);
        if (normalizedCooldown == 0 && normalizedRestock == 0L) {
            return new TimingPlan("act_now", 0L);
        }
        long eta = normalizedCooldown > 0 ? normalizedCooldown : normalizedRestock;
        String action = hasAlternateWork ? "switch_task" : "wait_trade";
        return new TimingPlan(action, eta);
    }

    String emitCode(TimingPlan plan) {
        TimingPlan normalized = plan == null ? new TimingPlan("act_now", 0L) : plan;
        return "trade:timing:action=" + normalize(normalized.action()) + ":eta=" + Math.max(0L, normalized.eta());
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "act_now" : value.toLowerCase(java.util.Locale.ROOT);
    }
}

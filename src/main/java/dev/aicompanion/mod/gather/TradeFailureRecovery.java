package dev.aicompanion.mod.gather;

final class TradeFailureRecovery {
    record RecoveryStep(String action, String target) {}

    RecoveryStep recover(TradeFailureAnalyzer.TradeFailureReason reason, String merchantId, String item) {
        TradeFailureAnalyzer.TradeFailureReason normalized = reason == null
            ? TradeFailureAnalyzer.TradeFailureReason.UNKNOWN
            : reason;
        return switch (normalized) {
            case MERCHANT_GONE -> new RecoveryStep("seek_other_merchant", normalize(merchantId));
            case COOLDOWN -> new RecoveryStep("reserve_and_wait", normalize(item));
            case NO_STOCK -> new RecoveryStep("seek_backup_stock", normalize(item));
            case NO_EMERALDS -> new RecoveryStep("farm_emerald_input", normalize(item));
            case INVENTORY_FULL -> new RecoveryStep("clear_inventory", normalize(item));
            case UNKNOWN -> new RecoveryStep("retry_trade", normalize(item));
        };
    }

    String emitCode(RecoveryStep step) {
        RecoveryStep normalized = step == null ? new RecoveryStep("retry_trade", "unknown") : step;
        return "trade:recovery:action=" + normalize(normalized.action()) + ":target=" + normalize(normalized.target());
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}

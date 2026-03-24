package dev.aicompanion.mod.gather;

final class TradeBulkOrderManager {
    String emitCode(String itemType, int count, int sessions) {
        return "trade:bulk_order:item=" + (itemType == null || itemType.isBlank() ? "item" : itemType.toLowerCase(java.util.Locale.ROOT))
            + ":count=" + Math.max(0, count)
            + ":sessions=" + Math.max(1, sessions);
    }
}

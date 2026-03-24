package dev.aicompanion.mod.gather;

final class TradeMapTrader {
    String emitCode(String mapType, int emeraldCost, boolean unexplored) {
        return "trade:map_trade:type=" + (mapType == null || mapType.isBlank() ? "map" : mapType.toLowerCase(java.util.Locale.ROOT))
            + ":cost=" + Math.max(0, emeraldCost)
            + ":unexplored=" + unexplored;
    }
}

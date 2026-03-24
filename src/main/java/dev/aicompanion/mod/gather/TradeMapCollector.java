package dev.aicompanion.mod.gather;

final class TradeMapCollector {
    String emitCode(int collected, String targetType) {
        return "trade:map_collect:count=" + Math.max(0, collected)
            + ":target=" + GatherStringSupport.normalize(targetType, "structure");
    }
}

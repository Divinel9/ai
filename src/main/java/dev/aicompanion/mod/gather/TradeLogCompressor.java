package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.List;
import java.util.Map;

final class TradeLogCompressor {
    record CompressedLog(int entries, int uniqueItems) {}

    CompressedLog compress(List<TradeProfitReport.TradeRecord> records) {
        if (records == null || records.isEmpty()) {
            return new CompressedLog(0, 0);
        }
        long uniqueItems = records.stream().map(TradeProfitReport.TradeRecord::itemId).distinct().count();
        return new CompressedLog(records.size(), (int) uniqueItems);
    }

    List<Map<String, Object>> compress(List<Map<String, Object>> logs, int maxEntries) {
        List<Map<String, Object>> safeLogs = logs == null ? List.of() : logs;
        if (safeLogs.size() <= Math.max(0, maxEntries)) {
            return safeLogs.stream().map(Map::copyOf).toList();
        }
        return safeLogs.subList(safeLogs.size() - Math.max(0, maxEntries), safeLogs.size()).stream()
            .map(Map::copyOf)
            .toList();
    }

    double getCompressionRatio(int before, int after) {
        if (before <= 0) {
            return 0.0D;
        }
        return Math.max(0.0D, 1.0D - ((double) Math.max(0, after) / (double) before));
    }

    boolean shouldCompress(int logSize, int threshold) {
        return logSize > Math.max(0, threshold);
    }

    String summarizeOld(List<Map<String, Object>> oldLogs) {
        int count = oldLogs == null ? 0 : oldLogs.size();
        return "trade:log_summary:archived=" + Math.max(0, count);
    }

    String emitCode(int compressed, double ratio) {
        return "trade:log:compressed=" + Math.max(0, compressed) + ":ratio=" + String.format(Locale.ROOT, "%.2f", Math.max(0.0D, ratio));
    }

    String emitCode(CompressedLog log) {
        CompressedLog normalized = log == null ? new CompressedLog(0, 0) : log;
        return "trade:log:entries=" + normalized.entries() + ":unique_items=" + normalized.uniqueItems();
    }
}

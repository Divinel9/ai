package dev.aicompanion.mod.observation.scanner;

import java.util.Map;

public record ChunkScanner(int scannedChunks, int activeChunks, int heatScore) {
    public static ChunkScanner scan(Map<String, Integer> chunkActivity) {
        Map<String, Integer> safe = chunkActivity == null ? Map.of() : Map.copyOf(chunkActivity);
        int scanned = safe.size();
        int active = (int) safe.values().stream().filter(value -> value != null && value > 0).count();
        int heat = Math.max(0, Math.min(100, safe.values().stream().filter(value -> value != null).mapToInt(Integer::intValue).sum()));
        return new ChunkScanner(scanned, active, heat);
    }

    public String statusCode() {
        return "observation:scanner:chunk:scanned=" + this.scannedChunks + ":active=" + this.activeChunks + ":heat=" + this.heatScore;
    }

    public String summary() {
        return "chunks=" + this.scannedChunks + ",active=" + this.activeChunks + ",heat=" + this.heatScore;
    }
}

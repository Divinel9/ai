package dev.aicompanion.mod.memory;

import java.util.List;
import net.minecraft.util.math.BlockPos;

public final class MemorySearchEngine {
    public SearchReport search(MemorySystem memorySystem, String keyword, long fromTick, long toTick, BlockPos anchor, int limit) {
        if (memorySystem == null) {
            return new SearchReport(0, 0, 0, "memory:search:keyword=none:matches=0:time=0:place=0");
        }
        int safeLimit = Math.max(1, limit);
        String normalizedKeyword = keyword == null || keyword.isBlank() ? "none" : keyword.toLowerCase(java.util.Locale.ROOT);
        List<MemoryEvent> keywordHits = "none".equals(normalizedKeyword) ? List.of() : memorySystem.search(normalizedKeyword, safeLimit);
        List<MemoryEvent> timeHits = fromTick <= toTick ? memorySystem.queryByTimeRange(fromTick, toTick).stream().limit(safeLimit).toList() : List.of();
        int placeHits = anchor == null ? 0 : memorySystem.findNearby(anchor, 24, "").size();
        String statusCode = "memory:search:keyword=" + normalizedKeyword
            + ":matches=" + keywordHits.size()
            + ":time=" + timeHits.size()
            + ":place=" + placeHits;
        return new SearchReport(keywordHits.size(), timeHits.size(), placeHits, statusCode);
    }

    public record SearchReport(int keywordMatches, int timeMatches, int placeMatches, String statusCode) {
        public SearchReport {
            keywordMatches = Math.max(0, keywordMatches);
            timeMatches = Math.max(0, timeMatches);
            placeMatches = Math.max(0, placeMatches);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:search:keyword=none:matches=0:time=0:place=0"
                : statusCode;
        }
    }
}

package dev.aicompanion.mod.memory;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

public final class MemoryStatsGenerator {
    public static final String STAT_TOTAL = "stat.total";
    public static final String STAT_BY_TYPE = "stat.by_type";
    public static final String STAT_AVG_IMPORTANCE = "stat.avg_importance";
    private static final String STAT_OLDEST = "stat.oldest";

    public Map<String, Object> generateStats(MemorySystem system) {
        if (system == null) {
            return Map.of();
        }
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put(STAT_TOTAL, system.snapshot().size());
        stats.put(
            STAT_BY_TYPE,
            system.snapshot().stream().collect(Collectors.toMap(
                event -> event.type().name().toLowerCase(java.util.Locale.ROOT),
                event -> 1,
                Integer::sum,
                LinkedHashMap::new
            ))
        );
        stats.put(
            STAT_AVG_IMPORTANCE,
            system.snapshot().stream().mapToInt(MemoryEvent::importance).average().orElse(0.0D)
        );
        stats.put(
            STAT_OLDEST,
            system.snapshot().stream().min(Comparator.comparingLong(MemoryEvent::gameTime)).map(MemoryEvent::summary).orElse("")
        );
        return stats;
    }
}

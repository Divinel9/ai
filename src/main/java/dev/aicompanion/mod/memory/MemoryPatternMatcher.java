package dev.aicompanion.mod.memory;

import java.util.LinkedHashMap;
import java.util.Map;

public final class MemoryPatternMatcher {
    public String build(MemorySystem memorySystem) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        if (memorySystem != null) {
            for (MemoryEvent event : memorySystem.snapshot()) {
                String key = MemoryAdvancedReportSupport.normalizeToken(event.summary());
                counts.merge(key, 1, Integer::sum);
            }
        }
        String top = counts.entrySet().stream().max(Map.Entry.<String, Integer>comparingByValue()).map(Map.Entry::getKey).orElse("none");
        int repeats = counts.values().stream().filter(value -> value > 1).mapToInt(Integer::intValue).sum();
        return "memory:pattern_matcher:patterns=" + counts.size() + ":repeats=" + repeats + ":top=" + top;
    }
}

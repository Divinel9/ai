package dev.aicompanion.mod.memory;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MemoryTemporalPattern {
    private static final long DAY_TICKS = 24000L;
    private static final long MORNING_START = 0L;
    private static final long NOON_START = 6000L;
    private static final long EVENING_START = 12000L;
    private static final long NIGHT_START = 18000L;
    private static final int MIN_OCCURRENCES = 3;

    private final Map<String, List<Long>> patternOccurrences = new HashMap<>();

    public void recordEvent(String eventLabel, long gameTime) {
        try {
            patternOccurrences.computeIfAbsent(eventLabel, k -> new ArrayList<>()).add(gameTime);
            List<Long> times = patternOccurrences.get(eventLabel);
            if (times.size() > 200) {
                times.subList(0, times.size() - 200).clear();
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryTemporalPattern.recordEvent failed: {}", e.getMessage());
        }
    }

    public String detectTimeOfDay(String eventLabel) {
        try {
            List<Long> times = patternOccurrences.get(eventLabel);
            if (times == null || times.size() < MIN_OCCURRENCES) {
                return "unknown";
            }
            Map<String, Integer> periodCounts = new HashMap<>();
            periodCounts.put("morning", 0);
            periodCounts.put("noon", 0);
            periodCounts.put("evening", 0);
            periodCounts.put("night", 0);
            for (long time : times) {
                long dayTime = time % DAY_TICKS;
                String period = classifyDayTime(dayTime);
                periodCounts.merge(period, 1, Integer::sum);
            }
            String dominant = "unknown";
            int maxCount = 0;
            for (Map.Entry<String, Integer> entry : periodCounts.entrySet()) {
                if (entry.getValue() > maxCount) {
                    maxCount = entry.getValue();
                    dominant = entry.getKey();
                }
            }
            double ratio = (double) maxCount / times.size();
            return ratio >= 0.5D ? dominant : "varied";
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryTemporalPattern.detectTimeOfDay failed: {}", e.getMessage());
            return "unknown";
        }
    }

    public boolean isRecurring(String eventLabel) {
        try {
            List<Long> times = patternOccurrences.get(eventLabel);
            if (times == null || times.size() < MIN_OCCURRENCES) {
                return false;
            }
            List<Long> intervals = new ArrayList<>();
            for (int i = 1; i < times.size(); i++) {
                intervals.add(times.get(i) - times.get(i - 1));
            }
            if (intervals.isEmpty()) {
                return false;
            }
            long mean = 0;
            for (long iv : intervals) {
                mean += iv;
            }
            mean /= intervals.size();
            double variance = 0;
            for (long iv : intervals) {
                variance += (iv - mean) * (iv - mean);
            }
            variance /= intervals.size();
            double cv = Math.sqrt(variance) / Math.max(1, mean);
            return cv < 0.5D;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryTemporalPattern.isRecurring failed: {}", e.getMessage());
            return false;
        }
    }

    public List<DetectedPattern> detectAllPatterns() {
        try {
            List<DetectedPattern> patterns = new ArrayList<>();
            for (Map.Entry<String, List<Long>> entry : patternOccurrences.entrySet()) {
                String label = entry.getKey();
                String timeOfDay = detectTimeOfDay(label);
                boolean recurring = isRecurring(label);
                int count = entry.getValue().size();
                if (count >= MIN_OCCURRENCES) {
                    patterns.add(new DetectedPattern(label, timeOfDay, recurring, count));
                }
            }
            return patterns;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryTemporalPattern.detectAllPatterns failed: {}", e.getMessage());
            return List.of();
        }
    }

    public int patternCount() {
        return patternOccurrences.size();
    }

    private String classifyDayTime(long dayTime) {
        if (dayTime >= NIGHT_START) {
            return "night";
        } else if (dayTime >= EVENING_START) {
            return "evening";
        } else if (dayTime >= NOON_START) {
            return "noon";
        } else {
            return "morning";
        }
    }

    public record DetectedPattern(String label, String dominantTimeOfDay, boolean recurring, int occurrences) {}
}

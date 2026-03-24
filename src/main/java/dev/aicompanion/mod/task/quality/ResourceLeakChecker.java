package dev.aicompanion.mod.task.quality;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ResourceLeakChecker {
    public static final int LEAK_TIMEOUT_TICKS = 12000;

    public List<String> checkLeaks(Map<String, Integer> reservations, Map<String, Long> reservationTimes, long currentTick) {
        if (reservations == null || reservations.isEmpty() || reservationTimes == null || reservationTimes.isEmpty()) {
            return List.of();
        }
        long safeCurrentTick = Math.max(0L, currentTick);
        List<String> leaks = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : reservations.entrySet()) {
            String key = normalize(entry.getKey());
            int reserved = Math.max(0, entry.getValue() == null ? 0 : entry.getValue());
            long reservedAt = Math.max(0L, reservationTimes.getOrDefault(key, 0L));
            if (reserved > 0 && safeCurrentTick - reservedAt > LEAK_TIMEOUT_TICKS) {
                leaks.add("quality:resource_leak:key=" + key + ":reserved=" + reserved);
            }
        }
        return List.copyOf(leaks);
    }

    private static String normalize(String key) {
        return key == null ? "unknown" : key.trim().toLowerCase(Locale.ROOT);
    }
}

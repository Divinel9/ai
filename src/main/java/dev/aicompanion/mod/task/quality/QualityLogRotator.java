package dev.aicompanion.mod.task.quality;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class QualityLogRotator {
    public static final int LOG_MAX_ENTRIES = 500;

    public void rotate(List<QualityLogEntry> logs, int maxEntries) {
        if (logs == null || logs.isEmpty()) {
            return;
        }
        int limit = maxEntries > 0 ? maxEntries : LOG_MAX_ENTRIES;
        if (logs.size() <= limit) {
            return;
        }
        List<QualityLogEntry> sorted = new ArrayList<>(logs);
        sorted.sort(Comparator.comparingLong(QualityLogEntry::tick));
        List<QualityLogEntry> retained = sorted.subList(sorted.size() - limit, sorted.size());
        logs.clear();
        logs.addAll(retained);
    }
}

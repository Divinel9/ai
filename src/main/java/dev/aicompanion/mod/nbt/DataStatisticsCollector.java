package dev.aicompanion.mod.nbt;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.nbt.NbtCompound;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks data usage statistics: memory consumption per system,
 * read/write frequency, and performance metrics.
 */
public final class DataStatisticsCollector {

    private final Map<String, Long> sectionSizes = new ConcurrentHashMap<>();
    private final Map<String, Integer> readCounts = new ConcurrentHashMap<>();
    private final Map<String, Integer> writeCounts = new ConcurrentHashMap<>();
    private final Map<String, Long> readTimeNanos = new ConcurrentHashMap<>();
    private final Map<String, Long> writeTimeNanos = new ConcurrentHashMap<>();
    private long totalReads;
    private long totalWrites;

    /**
     * Record a read operation for a section.
     */
    public void recordRead(String section, long durationNanos) {
        if (section == null) {
            return;
        }
        this.readCounts.merge(section, 1, Integer::sum);
        this.readTimeNanos.merge(section, durationNanos, Long::sum);
        this.totalReads++;
    }

    /**
     * Record a write operation for a section.
     */
    public void recordWrite(String section, long durationNanos) {
        if (section == null) {
            return;
        }
        this.writeCounts.merge(section, 1, Integer::sum);
        this.writeTimeNanos.merge(section, durationNanos, Long::sum);
        this.totalWrites++;
    }

    /**
     * Measure and record the byte size of each section in the compound.
     *
     * @return 0 on success, 1 if nbt is null
     */
    public int measureSections(NbtCompound nbt) {
        if (nbt == null) {
            return 1;
        }
        try {
            for (String key : nbt.getKeys()) {
                try {
                    long size = nbt.get(key).toString().length();
                    this.sectionSizes.put(key, size);
                } catch (Exception e) {
                    AiCompanionMod.LOGGER.debug("[DataStatisticsCollector] Swallowed exception", e); // skip unmeasurable keys
                }
            }
            return 0;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DataStatisticsCollector: measurement failed", e);
            return 1;
        }
    }

    /**
     * Get the estimated byte size of a section.
     */
    public long sectionSize(String section) {
        return this.sectionSizes.getOrDefault(section, 0L);
    }

    /**
     * Get the total estimated size of all measured sections.
     */
    public long totalSize() {
        long total = 0;
        for (long size : this.sectionSizes.values()) {
            total += size;
        }
        return total;
    }

    /**
     * Get read count for a section.
     */
    public int readCount(String section) {
        return this.readCounts.getOrDefault(section, 0);
    }

    /**
     * Get write count for a section.
     */
    public int writeCount(String section) {
        return this.writeCounts.getOrDefault(section, 0);
    }

    /**
     * Get average read time in nanoseconds for a section.
     */
    public long averageReadTimeNanos(String section) {
        int count = this.readCounts.getOrDefault(section, 0);
        if (count == 0) {
            return 0;
        }
        return this.readTimeNanos.getOrDefault(section, 0L) / count;
    }

    /**
     * Get average write time in nanoseconds for a section.
     */
    public long averageWriteTimeNanos(String section) {
        int count = this.writeCounts.getOrDefault(section, 0);
        if (count == 0) {
            return 0;
        }
        return this.writeTimeNanos.getOrDefault(section, 0L) / count;
    }

    /**
     * Build a summary report of all statistics.
     */
    public Map<String, String> buildReport() {
        Map<String, String> report = new LinkedHashMap<>();
        report.put("totalReads", String.valueOf(this.totalReads));
        report.put("totalWrites", String.valueOf(this.totalWrites));
        report.put("totalSizeEstimate", String.valueOf(totalSize()));
        report.put("sectionsTracked", String.valueOf(this.sectionSizes.size()));
        return report;
    }

    /**
     * Reset all statistics.
     */
    public void reset() {
        this.sectionSizes.clear();
        this.readCounts.clear();
        this.writeCounts.clear();
        this.readTimeNanos.clear();
        this.writeTimeNanos.clear();
        this.totalReads = 0;
        this.totalWrites = 0;
    }

    public long totalReads() {
        return this.totalReads;
    }

    public long totalWrites() {
        return this.totalWrites;
    }
}

package dev.aicompanion.mod.memory;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

public final class SpatialMemoryHeatmap {
    public static final int HEATMAP_CELL_SIZE = 16;
    public static final int MAX_HEATMAP_CELLS = 200;
    public static final int HOTSPOT_MIN_COUNT = 3;
    public static final int CELL_SIZE = 16;
    public static final int DEFAULT_TOP_N = 5;

    private final Map<String, Map<Long, Integer>> countsByEventType = new LinkedHashMap<>();
    private final Map<Long, Double> valuesByCell = new LinkedHashMap<>();

    public void recordSpatialEvent(BlockPos pos, String eventType) {
        if (pos == null || eventType == null || eventType.isBlank()) {
            return;
        }
        String normalizedType = normalizeEventType(eventType);
        Map<Long, Integer> cellCounts = this.countsByEventType.computeIfAbsent(normalizedType, ignored -> new LinkedHashMap<>());
        long cellKey = cellKey(pos);
        cellCounts.merge(cellKey, 1, Integer::sum);
        trimToCapacity();
    }

    public List<String> identifyHotspots(String eventType, int topN) {
        String normalizedType = normalizeEventType(eventType);
        if (normalizedType.isBlank() || topN <= 0) {
            return List.of();
        }
        return this.countsByEventType.getOrDefault(normalizedType, Map.of()).entrySet().stream()
            .filter(entry -> entry.getValue() >= HOTSPOT_MIN_COUNT)
            .sorted(Map.Entry.<Long, Integer>comparingByValue().reversed().thenComparingLong(Map.Entry::getKey))
            .limit(topN)
            .map(entry -> hotspotLabel(normalizedType, entry.getKey(), entry.getValue()))
            .toList();
    }

    public void clear() {
        this.countsByEventType.clear();
        this.valuesByCell.clear();
    }

    private void trimToCapacity() {
        while (totalCellCount() > MAX_HEATMAP_CELLS) {
            String lowestType = null;
            Long lowestCell = null;
            int lowestCount = Integer.MAX_VALUE;
            for (Map.Entry<String, Map<Long, Integer>> typeEntry : this.countsByEventType.entrySet()) {
                for (Map.Entry<Long, Integer> cellEntry : typeEntry.getValue().entrySet()) {
                    if (cellEntry.getValue() < lowestCount) {
                        lowestType = typeEntry.getKey();
                        lowestCell = cellEntry.getKey();
                        lowestCount = cellEntry.getValue();
                    }
                }
            }
            if (lowestType == null || lowestCell == null) {
                return;
            }
            Map<Long, Integer> counts = this.countsByEventType.getOrDefault(lowestType, new HashMap<>());
            counts.remove(lowestCell);
            if (counts.isEmpty()) {
                this.countsByEventType.remove(lowestType);
            }
        }
    }

    private int totalCellCount() {
        return this.countsByEventType.values().stream().mapToInt(Map::size).sum();
    }

    private static String hotspotLabel(String eventType, long cellKey, int count) {
        int cellX = (int) (cellKey >> 32);
        int cellZ = (int) cellKey;
        return eventType + "@cell=" + cellX + "," + cellZ + ":count=" + count;
    }

    private static long cellKey(BlockPos pos) {
        long cellX = Math.floorDiv(pos.getX(), HEATMAP_CELL_SIZE);
        long cellZ = Math.floorDiv(pos.getZ(), HEATMAP_CELL_SIZE);
        return (cellX << 32) ^ (cellZ & 0xffffffffL);
    }

    private static String normalizeEventType(String eventType) {
        return eventType == null ? "" : eventType.toLowerCase(Locale.ROOT).trim();
    }

    public void recordPosition(BlockPos pos, double value) {
        if (pos == null) {
            return;
        }
        long key = cellKey(pos);
        this.valuesByCell.merge(key, Math.max(0.0D, value), Double::sum);
        while (this.valuesByCell.size() > MAX_HEATMAP_CELLS) {
            Long weakest = this.valuesByCell.entrySet().stream()
                .min(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
            if (weakest == null) {
                return;
            }
            this.valuesByCell.remove(weakest);
        }
    }

    public List<BlockPos> getHotspot(int topN) {
        int limit = topN <= 0 ? DEFAULT_TOP_N : topN;
        return this.valuesByCell.entrySet().stream()
            .sorted(Map.Entry.<Long, Double>comparingByValue().reversed().thenComparingLong(Map.Entry::getKey))
            .limit(limit)
            .map(entry -> {
                int cellX = (int) (entry.getKey() >> 32);
                int cellZ = (int) (entry.getKey().longValue());
                return new BlockPos(cellX * CELL_SIZE, 0, cellZ * CELL_SIZE);
            })
            .toList();
    }
}

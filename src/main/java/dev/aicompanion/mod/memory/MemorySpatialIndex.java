package dev.aicompanion.mod.memory;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;

public final class MemorySpatialIndex {
    private static final int MAX_ENTRIES = 1024;
    private static final double DEFAULT_QUERY_RADIUS = 32.0D;

    private final Map<ChunkPos, List<MemoryEvent>> chunkIndex = new HashMap<>();
    private int totalEntries;

    public void index(MemoryEvent event) {
        try {
            if (event.position() == null) {
                return;
            }
            ChunkPos chunk = new ChunkPos(event.position());
            chunkIndex.computeIfAbsent(chunk, k -> new ArrayList<>()).add(event);
            totalEntries++;
            if (totalEntries > MAX_ENTRIES) {
                trimOldest();
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemorySpatialIndex.index failed: {}", e.getMessage());
        }
    }

    public List<MemoryEvent> queryNearby(BlockPos center, double radius) {
        try {
            double r = radius > 0 ? radius : DEFAULT_QUERY_RADIUS;
            int chunkRadius = (int) Math.ceil(r / 16.0D);
            ChunkPos centerChunk = new ChunkPos(center);
            List<MemoryEvent> result = new ArrayList<>();
            for (int cx = centerChunk.x - chunkRadius; cx <= centerChunk.x + chunkRadius; cx++) {
                for (int cz = centerChunk.z - chunkRadius; cz <= centerChunk.z + chunkRadius; cz++) {
                    List<MemoryEvent> events = chunkIndex.get(new ChunkPos(cx, cz));
                    if (events == null) {
                        continue;
                    }
                    for (MemoryEvent event : events) {
                        if (event.position() != null) {
                            double dist = Math.sqrt(center.getSquaredDistance(event.position()));
                            if (dist <= r) {
                                result.add(event);
                            }
                        }
                    }
                }
            }
            result.sort(Comparator.comparingDouble(e -> Math.sqrt(center.getSquaredDistance(e.position()))));
            return result;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemorySpatialIndex.queryNearby failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<MemoryEvent> queryInChunk(ChunkPos chunk) {
        try {
            return new ArrayList<>(chunkIndex.getOrDefault(chunk, List.of()));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemorySpatialIndex.queryInChunk failed: {}", e.getMessage());
            return List.of();
        }
    }

    public Map<ChunkPos, Integer> getClusters() {
        try {
            Map<ChunkPos, Integer> clusters = new HashMap<>();
            for (Map.Entry<ChunkPos, List<MemoryEvent>> entry : chunkIndex.entrySet()) {
                clusters.put(entry.getKey(), entry.getValue().size());
            }
            return clusters;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemorySpatialIndex.getClusters failed: {}", e.getMessage());
            return Map.of();
        }
    }

    public List<ChunkPos> getHotspots(int minEvents) {
        try {
            List<ChunkPos> hotspots = new ArrayList<>();
            for (Map.Entry<ChunkPos, List<MemoryEvent>> entry : chunkIndex.entrySet()) {
                if (entry.getValue().size() >= minEvents) {
                    hotspots.add(entry.getKey());
                }
            }
            return hotspots;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemorySpatialIndex.getHotspots failed: {}", e.getMessage());
            return List.of();
        }
    }

    public int totalEntries() {
        return totalEntries;
    }

    public int chunkCount() {
        return chunkIndex.size();
    }

    private void trimOldest() {
        try {
            int toRemove = totalEntries - MAX_ENTRIES;
            for (Map.Entry<ChunkPos, List<MemoryEvent>> entry : chunkIndex.entrySet()) {
                List<MemoryEvent> events = entry.getValue();
                while (!events.isEmpty() && toRemove > 0) {
                    events.remove(0);
                    toRemove--;
                    totalEntries--;
                }
                if (toRemove <= 0) {
                    break;
                }
            }
            chunkIndex.entrySet().removeIf(e -> e.getValue().isEmpty());
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemorySpatialIndex.trimOldest failed: {}", e.getMessage());
        }
    }
}

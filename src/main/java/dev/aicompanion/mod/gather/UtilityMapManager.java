package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.math.BlockPos;

final class UtilityMapManager {
    static final int MAP_EXPLORATION_CHUNK_SIZE = 128;
    static final int MAP_COMPLETION_TARGET = 25;

    private final Map<Integer, Set<Long>> exploredChunksByMap = new HashMap<>();
    private final Map<String, BlockPos> namedLocations = new HashMap<>();

    void trackExploration(BlockPos pos, int mapId) {
        BlockPos origin = pos == null ? BlockPos.ORIGIN : pos;
        int chunkX = Math.floorDiv(origin.getX(), MAP_EXPLORATION_CHUNK_SIZE);
        int chunkZ = Math.floorDiv(origin.getZ(), MAP_EXPLORATION_CHUNK_SIZE);
        long packed = (((long) chunkX) << 32) ^ (chunkZ & 0xffffffffL);
        this.exploredChunksByMap.computeIfAbsent(mapId, ignored -> new HashSet<>()).add(packed);
    }

    int getExplorationPercent(int mapId) {
        int explored = this.exploredChunksByMap.getOrDefault(mapId, Set.of()).size();
        return Math.min(100, (int) Math.round((double) explored / (double) MAP_COMPLETION_TARGET * 100.0D));
    }

    void recordLocation(String name, BlockPos pos) {
        namedLocations.put(normalize(name), pos == null ? BlockPos.ORIGIN : pos);
    }

    BlockPos getLocation(String name) {
        return namedLocations.getOrDefault(normalize(name), BlockPos.ORIGIN);
    }

    int getDistance(BlockPos from, BlockPos to) {
        BlockPos start = from == null ? BlockPos.ORIGIN : from;
        BlockPos end = to == null ? BlockPos.ORIGIN : to;
        return (int) Math.round(Math.sqrt(start.getSquaredDistance(end)));
    }

    int getRegisteredCount() {
        return namedLocations.size();
    }

    String nearestNamedLocation(BlockPos from) {
        BlockPos origin = from == null ? BlockPos.ORIGIN : from;
        return this.namedLocations.entrySet().stream()
            .min(java.util.Comparator.comparingInt(entry -> getDistance(origin, entry.getValue())))
            .map(Map.Entry::getKey)
            .orElse("location");
    }

    String emitCode(int maps, int exploredChunks) {
        return "utility:map:maps=" + Math.max(0, maps) + ":explored=" + Math.max(0, exploredChunks);
    }

    String emitCode(int maps, int exploredChunks, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:map:maps=" + Math.max(0, maps)
            + ":explored=" + Math.max(0, exploredChunks)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + mapMode(normalizedContext)
            + ":focus=" + mapFocus(normalizedContext);
    }

    String emitExplorationCode(int mapId) {
        return "utility:map_track:id=" + mapId + ":percent=" + getExplorationPercent(mapId);
    }

    String emitNearestCode(BlockPos from) {
        return "utility:map_nearest:name=" + nearestNamedLocation(from) + ":known=" + getRegisteredCount();
    }

    private String mapMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "route_safe";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "reroute";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "supply_route";
        }
        if (containsAny(context, "night", "sleep", "bed")) {
            return "return_route";
        }
        return "survey";
    }

    private String mapFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "resources";
        }
        if (containsAny(context, "redstone", "bell", "jukebox", "toggle")) {
            return "interaction";
        }
        return "mapping";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "location" : value.toLowerCase(Locale.ROOT);
    }
}

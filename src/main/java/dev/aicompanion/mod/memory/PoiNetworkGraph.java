package dev.aicompanion.mod.memory;

import java.util.Comparator;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;

public final class PoiNetworkGraph {
    public static final int MAX_POI_NODES = 100;
    public static final double MAX_EDGE_DISTANCE = 128.0D;
    public static final int MAX_PATH_NODES = 32;
    public static final String POI_TYPE_HOME = "poi.home";
    public static final String POI_TYPE_MINE = "poi.mine";
    public static final String POI_TYPE_FARM = "poi.farm";

    private final Map<String, PoiNode> nodes = new LinkedHashMap<>();
    private final Map<String, Map<String, Double>> adjacency = new LinkedHashMap<>();

    public void addPoi(String poiId, BlockPos pos, String poiType) {
        if (poiId == null || poiId.isBlank() || pos == null || poiType == null || poiType.isBlank()) {
            return;
        }
        this.nodes.put(poiId, new PoiNode(poiId, pos.toImmutable(), poiType));
        while (this.nodes.size() > MAX_POI_NODES) {
            String oldest = this.nodes.keySet().iterator().next();
            this.nodes.remove(oldest);
        }
    }

    public double calculateDistance(String poiA, String poiB) {
        PoiNode left = this.nodes.get(poiA);
        PoiNode right = this.nodes.get(poiB);
        if (left == null || right == null) {
            return Double.POSITIVE_INFINITY;
        }
        double dx = left.position.getX() - right.position.getX();
        double dz = left.position.getZ() - right.position.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    public Optional<String> findNearestPoi(BlockPos currentPos, String poiType) {
        if (currentPos == null || poiType == null || poiType.isBlank()) {
            return Optional.empty();
        }
        return this.nodes.values().stream()
            .filter(node -> node.type.equals(poiType))
            .min(Comparator.comparingDouble(node -> node.position.getSquaredDistance(currentPos)))
            .map(node -> node.id);
    }

    public void clear() {
        this.nodes.clear();
        this.adjacency.clear();
    }

    private record PoiNode(String id, BlockPos position, String type) {
    }

    public void buildNetwork(List<PointOfInterestMemory> pois) {
        this.nodes.clear();
        this.adjacency.clear();
        if (pois == null || pois.isEmpty()) {
            return;
        }
        for (PointOfInterestMemory poi : pois) {
            if (poi == null || poi.kind() == null || poi.kind().isBlank()) {
                continue;
            }
            String poiId = poi.kind() + "@" + poi.position().asLong();
            addPoi(poiId, poi.position(), poi.kind());
        }
        List<PoiNode> nodeList = new ArrayList<>(this.nodes.values());
        for (int i = 0; i < nodeList.size(); i++) {
            for (int j = i + 1; j < nodeList.size(); j++) {
                PoiNode left = nodeList.get(i);
                PoiNode right = nodeList.get(j);
                double distance = Math.sqrt(left.position().getSquaredDistance(right.position()));
                if (distance > MAX_EDGE_DISTANCE) {
                    continue;
                }
                this.adjacency.computeIfAbsent(left.id(), ignored -> new LinkedHashMap<>()).put(right.id(), distance);
                this.adjacency.computeIfAbsent(right.id(), ignored -> new LinkedHashMap<>()).put(left.id(), distance);
            }
        }
    }

    public List<String> findShortestPath(String fromPoiId, String toPoiId) {
        if (fromPoiId == null || toPoiId == null || fromPoiId.isBlank() || toPoiId.isBlank()) {
            return List.of();
        }
        ArrayDeque<String> queue = new ArrayDeque<>();
        Map<String, String> previous = new LinkedHashMap<>();
        LinkedHashSet<String> visited = new LinkedHashSet<>();
        queue.add(fromPoiId);
        visited.add(fromPoiId);
        while (!queue.isEmpty()) {
            String current = queue.removeFirst();
            if (current.equals(toPoiId)) {
                break;
            }
            for (String next : this.adjacency.getOrDefault(current, Map.of()).keySet()) {
                if (visited.add(next)) {
                    previous.put(next, current);
                    queue.addLast(next);
                }
            }
        }
        if (!visited.contains(toPoiId)) {
            return List.of();
        }
        ArrayDeque<String> reversed = new ArrayDeque<>();
        String cursor = toPoiId;
        while (cursor != null && reversed.size() < MAX_PATH_NODES) {
            reversed.addFirst(cursor);
            cursor = previous.get(cursor);
        }
        return List.copyOf(reversed);
    }
}

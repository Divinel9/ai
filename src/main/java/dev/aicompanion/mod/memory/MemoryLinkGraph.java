package dev.aicompanion.mod.memory;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class MemoryLinkGraph {
    public static final String LINK_SPATIAL = "link.spatial";
    public static final String LINK_TEMPORAL = "link.temporal";
    public static final String LINK_CAUSAL = "link.causal";
    public static final int MAX_LINKS = 500;
    public static final int MAX_LINK_DEPTH = 3;
    public static final int MAX_LINKS_PER_MEMORY = 5;
    public static final int MAX_LINKS_PER_NODE = MAX_LINKS_PER_MEMORY;
    public static final double MIN_LINK_STRENGTH = 0.1D;
    public static final double MIN_LINK_WEIGHT = 0.3D;
    public static final int DEFAULT_MAX_DEPTH = 3;
    public static final double TRAVERSE_THRESHOLD = 0.3D;
    public static final long AUTO_LINK_TIME_WINDOW = 1200L;
    public static final double AUTO_LINK_SPACE_RADIUS = 32.0D;
    public static final int MIN_CLUSTER_SIZE = 2;

    private final Map<String, Map<String, String>> linksByEventId = new LinkedHashMap<>();
    private final Map<String, Map<String, Double>> strengthsByEventId = new LinkedHashMap<>();

    public void linkMemories(MemoryEvent a, MemoryEvent b, String linkType) {
        linkMemories(a, b, linkType, inferredWeight(a, b, linkType));
    }

    public void linkMemories(MemoryEvent a, MemoryEvent b, String linkType, double weight) {
        if (a == null || b == null || a.equals(b)) {
            return;
        }
        String leftId = memoryId(a);
        String rightId = memoryId(b);
        if (leftId.isBlank() || rightId.isBlank()) {
            return;
        }
        String normalizedType = normalizeLinkType(linkType);
        this.linksByEventId.computeIfAbsent(leftId, ignored -> new LinkedHashMap<>()).put(rightId, normalizedType);
        this.linksByEventId.computeIfAbsent(rightId, ignored -> new LinkedHashMap<>()).put(leftId, normalizedType);
        addLink(leftId, rightId, Math.max(MIN_LINK_WEIGHT, weight));
        trimToCapacity();
    }

    public List<String> getLinkedMemories(MemoryEvent event, int depth) {
        if (event == null) {
            return List.of();
        }
        int effectiveDepth = Math.max(1, Math.min(MAX_LINK_DEPTH, depth));
        String rootId = memoryId(event);
        if (rootId.isBlank()) {
            return List.of();
        }
        List<String> linked = new ArrayList<>();
        Set<String> visited = new LinkedHashSet<>();
        ArrayDeque<NodeDepth> queue = new ArrayDeque<>();
        queue.add(new NodeDepth(rootId, 0));
        visited.add(rootId);
        while (!queue.isEmpty()) {
            NodeDepth current = queue.removeFirst();
            if (current.depth >= effectiveDepth) {
                continue;
            }
            for (String nextId : this.linksByEventId.getOrDefault(current.nodeId, Map.of()).keySet()) {
                if (!visited.add(nextId)) {
                    continue;
                }
                linked.add(nextId);
                queue.addLast(new NodeDepth(nextId, current.depth + 1));
            }
        }
        return linked;
    }

    public void clear() {
        this.linksByEventId.clear();
        this.strengthsByEventId.clear();
    }

    private void trimToCapacity() {
        while (linkCount() > MAX_LINKS) {
            String oldestKey = this.linksByEventId.keySet().stream().findFirst().orElse(null);
            if (oldestKey == null) {
                return;
            }
            Map<String, String> removed = this.linksByEventId.remove(oldestKey);
            if (removed == null) {
                return;
            }
            for (String otherId : removed.keySet()) {
                Map<String, String> reverse = this.linksByEventId.get(otherId);
                if (reverse != null) {
                    reverse.remove(oldestKey);
                    if (reverse.isEmpty()) {
                        this.linksByEventId.remove(otherId);
                    }
                }
            }
        }
    }

    private int linkCount() {
        return this.linksByEventId.values().stream().mapToInt(Map::size).sum() / 2;
    }

    private static String normalizeLinkType(String linkType) {
        if (LINK_TEMPORAL.equals(linkType) || LINK_CAUSAL.equals(linkType)) {
            return linkType;
        }
        return LINK_SPATIAL;
    }

    private static String memoryId(MemoryEvent event) {
        return event.type().name() + ":" + event.gameTime() + ":" + event.summary();
    }

    private record NodeDepth(String nodeId, int depth) {
    }

    public void addLink(String eventIdA, String eventIdB, double strength) {
        if (eventIdA == null || eventIdB == null || eventIdA.isBlank() || eventIdB.isBlank() || eventIdA.equals(eventIdB)) {
            return;
        }
        double safeStrength = Math.max(MIN_LINK_STRENGTH, Math.min(1.0D, strength));
        this.strengthsByEventId.computeIfAbsent(eventIdA, ignored -> new LinkedHashMap<>()).merge(eventIdB, safeStrength, Math::max);
        this.strengthsByEventId.computeIfAbsent(eventIdB, ignored -> new LinkedHashMap<>()).merge(eventIdA, safeStrength, Math::max);
        trimStrengthCapacity(eventIdA);
        trimStrengthCapacity(eventIdB);
    }

    public List<String> findRelated(String eventId, int maxDepth) {
        if (eventId == null || eventId.isBlank()) {
            return List.of();
        }
        int effectiveDepth = Math.max(1, Math.min(DEFAULT_MAX_DEPTH, maxDepth <= 0 ? DEFAULT_MAX_DEPTH : maxDepth));
        List<String> related = new ArrayList<>();
        Set<String> visited = new LinkedHashSet<>();
        ArrayDeque<NodeDepth> queue = new ArrayDeque<>();
        visited.add(eventId);
        queue.addLast(new NodeDepth(eventId, 0));
        while (!queue.isEmpty()) {
            NodeDepth current = queue.removeFirst();
            if (current.depth() >= effectiveDepth) {
                continue;
            }
            for (Map.Entry<String, Double> entry : this.strengthsByEventId.getOrDefault(current.nodeId(), Map.of()).entrySet()) {
                if (entry.getValue() < TRAVERSE_THRESHOLD || !visited.add(entry.getKey())) {
                    continue;
                }
                related.add(entry.getKey());
                queue.addLast(new NodeDepth(entry.getKey(), current.depth() + 1));
            }
        }
        return List.copyOf(related);
    }

    public void autoLink(MemoryEvent newEvent, List<MemoryEvent> existingEvents) {
        if (newEvent == null || existingEvents == null || existingEvents.isEmpty()) {
            return;
        }
        for (MemoryEvent candidate : existingEvents) {
            if (candidate == null || candidate.equals(newEvent)) {
                continue;
            }
            double weight = inferredWeight(newEvent, candidate, inferredLinkType(newEvent, candidate));
            if (weight < MIN_LINK_WEIGHT) {
                continue;
            }
            linkMemories(newEvent, candidate, inferredLinkType(newEvent, candidate), weight);
        }
    }

    public List<Set<String>> getClusters() {
        List<Set<String>> clusters = new ArrayList<>();
        Set<String> visited = new LinkedHashSet<>();
        for (String root : this.strengthsByEventId.keySet()) {
            if (!visited.add(root)) {
                continue;
            }
            LinkedHashSet<String> cluster = new LinkedHashSet<>();
            ArrayDeque<String> queue = new ArrayDeque<>();
            queue.add(root);
            while (!queue.isEmpty()) {
                String current = queue.removeFirst();
                cluster.add(current);
                for (Map.Entry<String, Double> entry : this.strengthsByEventId.getOrDefault(current, Map.of()).entrySet()) {
                    if (entry.getValue() < MIN_LINK_WEIGHT || !visited.add(entry.getKey())) {
                        continue;
                    }
                    queue.addLast(entry.getKey());
                }
            }
            if (cluster.size() >= MIN_CLUSTER_SIZE) {
                clusters.add(Set.copyOf(cluster));
            }
        }
        return List.copyOf(clusters);
    }

    private void trimStrengthCapacity(String eventId) {
        Map<String, Double> nodeLinks = this.strengthsByEventId.get(eventId);
        if (nodeLinks == null) {
            return;
        }
        while (nodeLinks.size() > MAX_LINKS_PER_NODE) {
            String weakest = nodeLinks.entrySet().stream()
                .min(Map.Entry.<String, Double>comparingByValue().thenComparing(Map.Entry::getKey))
                .map(Map.Entry::getKey)
                .orElse(null);
            if (weakest == null) {
                return;
            }
            nodeLinks.remove(weakest);
            Map<String, Double> reverse = this.strengthsByEventId.get(weakest);
            if (reverse != null) {
                reverse.remove(eventId);
            }
        }
    }

    private static String inferredLinkType(MemoryEvent left, MemoryEvent right) {
        if (left == null || right == null) {
            return LINK_SPATIAL;
        }
        if (Math.abs(left.gameTime() - right.gameTime()) <= AUTO_LINK_TIME_WINDOW) {
            return LINK_TEMPORAL;
        }
        if (left.position() != null && right.position() != null && left.position().isWithinDistance(right.position(), AUTO_LINK_SPACE_RADIUS)) {
            return LINK_SPATIAL;
        }
        return left.type() == right.type() ? LINK_CAUSAL : LINK_SPATIAL;
    }

    private static double inferredWeight(MemoryEvent left, MemoryEvent right, String linkType) {
        if (left == null || right == null) {
            return 0.0D;
        }
        double weight = left.type() == right.type() ? 0.4D : 0.2D;
        if (left.position() != null && right.position() != null && left.position().isWithinDistance(right.position(), AUTO_LINK_SPACE_RADIUS)) {
            weight += 0.25D;
        }
        if (Math.abs(left.gameTime() - right.gameTime()) <= AUTO_LINK_TIME_WINDOW) {
            weight += 0.25D;
        }
        if (normalizeLinkType(linkType).equals(LINK_CAUSAL)) {
            weight += 0.1D;
        }
        return Math.min(1.0D, weight);
    }
}

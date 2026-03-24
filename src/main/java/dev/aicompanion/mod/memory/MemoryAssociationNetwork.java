package dev.aicompanion.mod.memory;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class MemoryAssociationNetwork {
    private static final int MAX_NODES = 512;
    private static final int MAX_EDGES_PER_NODE = 16;
    private static final double SPATIAL_LINK_RADIUS = 32.0D;
    private static final double TEMPORAL_LINK_WINDOW_TICKS = 600L;

    private final Map<String, AssociationNode> nodes = new LinkedHashMap<>();
    private final Map<String, Map<String, Double>> edges = new LinkedHashMap<>();

    public void addMemory(MemoryEvent event) {
        try {
            String key = buildKey(event);
            nodes.put(key, new AssociationNode(key, event));
            trimNodes();
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryAssociationNetwork.addMemory failed: {}", e.getMessage());
        }
    }

    public void linkByProximity(MemoryEvent a, MemoryEvent b) {
        try {
            if (a.position() == null || b.position() == null) {
                return;
            }
            double dist = Math.sqrt(a.position().getSquaredDistance(b.position()));
            if (dist <= SPATIAL_LINK_RADIUS) {
                double strength = 1.0D - (dist / SPATIAL_LINK_RADIUS);
                addEdge(buildKey(a), buildKey(b), strength);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryAssociationNetwork.linkByProximity failed: {}", e.getMessage());
        }
    }

    public void linkByTemporalProximity(MemoryEvent a, MemoryEvent b) {
        try {
            long timeDiff = Math.abs(a.gameTime() - b.gameTime());
            if (timeDiff <= TEMPORAL_LINK_WINDOW_TICKS) {
                double strength = 1.0D - (timeDiff / TEMPORAL_LINK_WINDOW_TICKS);
                addEdge(buildKey(a), buildKey(b), strength);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryAssociationNetwork.linkByTemporalProximity failed: {}", e.getMessage());
        }
    }

    public void linkByKeyword(MemoryEvent a, MemoryEvent b) {
        try {
            Set<String> tokensA = tokenize(a.summary());
            Set<String> tokensB = tokenize(b.summary());
            Set<String> intersection = new HashSet<>(tokensA);
            intersection.retainAll(tokensB);
            if (!intersection.isEmpty()) {
                double strength = (double) intersection.size() / Math.max(tokensA.size(), tokensB.size());
                addEdge(buildKey(a), buildKey(b), strength);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryAssociationNetwork.linkByKeyword failed: {}", e.getMessage());
        }
    }

    public List<AssociationNode> getAssociations(MemoryEvent event, int maxResults) {
        try {
            String key = buildKey(event);
            Map<String, Double> adj = edges.getOrDefault(key, Collections.emptyMap());
            List<Map.Entry<String, Double>> sorted = new ArrayList<>(adj.entrySet());
            sorted.sort(Map.Entry.<String, Double>comparingByValue().reversed());
            List<AssociationNode> result = new ArrayList<>();
            int limit = Math.min(maxResults > 0 ? maxResults : MAX_EDGES_PER_NODE, sorted.size());
            for (int i = 0; i < limit; i++) {
                AssociationNode node = nodes.get(sorted.get(i).getKey());
                if (node != null) {
                    result.add(node);
                }
            }
            return result;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryAssociationNetwork.getAssociations failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<AssociationNode> queryByKeyword(String keyword) {
        try {
            String lower = keyword.toLowerCase(Locale.ROOT);
            List<AssociationNode> result = new ArrayList<>();
            for (AssociationNode node : nodes.values()) {
                if (node.event().summary().toLowerCase(Locale.ROOT).contains(lower)) {
                    result.add(node);
                }
            }
            return result;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryAssociationNetwork.queryByKeyword failed: {}", e.getMessage());
            return List.of();
        }
    }

    public int nodeCount() {
        return nodes.size();
    }

    public int edgeCount() {
        int count = 0;
        for (Map<String, Double> adj : edges.values()) {
            count += adj.size();
        }
        return count / 2;
    }

    private void addEdge(String keyA, String keyB, double strength) {
        edges.computeIfAbsent(keyA, k -> new LinkedHashMap<>()).put(keyB, strength);
        edges.computeIfAbsent(keyB, k -> new LinkedHashMap<>()).put(keyA, strength);
        trimEdges(keyA);
        trimEdges(keyB);
    }

    private void trimEdges(String key) {
        Map<String, Double> adj = edges.get(key);
        if (adj != null && adj.size() > MAX_EDGES_PER_NODE) {
            List<Map.Entry<String, Double>> sorted = new ArrayList<>(adj.entrySet());
            sorted.sort(Map.Entry.<String, Double>comparingByValue().reversed());
            adj.clear();
            for (int i = 0; i < MAX_EDGES_PER_NODE && i < sorted.size(); i++) {
                adj.put(sorted.get(i).getKey(), sorted.get(i).getValue());
            }
        }
    }

    private void trimNodes() {
        while (nodes.size() > MAX_NODES) {
            String oldest = nodes.keySet().iterator().next();
            nodes.remove(oldest);
            edges.remove(oldest);
        }
    }

    private String buildKey(MemoryEvent event) {
        return event.type().name() + ":" + event.gameTime() + ":" + event.summary().hashCode();
    }

    private Set<String> tokenize(String text) {
        Set<String> tokens = new HashSet<>();
        if (text == null || text.isBlank()) {
            return tokens;
        }
        for (String token : text.toLowerCase(Locale.ROOT).split("\\s+")) {
            if (token.length() > 2) {
                tokens.add(token);
            }
        }
        return tokens;
    }

    public record AssociationNode(String key, MemoryEvent event) {}
}

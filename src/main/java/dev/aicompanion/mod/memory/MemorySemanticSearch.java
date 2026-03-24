package dev.aicompanion.mod.memory;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.LinkedHashMap;

public final class MemorySemanticSearch {
    private static final int MAX_RESULTS = 20;
    private static final double MIN_RELEVANCE = 0.1D;

    private final MemorySystem memorySystem;

    public MemorySemanticSearch(MemorySystem memorySystem) {
        this.memorySystem = memorySystem;
    }

    public List<ScoredMemory> search(String query, int maxResults) {
        try {
            List<MemoryEvent> memories = memorySystem.getRecentMemories(512);
            String[] keywords = tokenize(query);
            List<ScoredMemory> scored = new ArrayList<>();
            for (MemoryEvent event : memories) {
                double score = computeRelevance(event, keywords);
                if (score >= MIN_RELEVANCE) {
                    scored.add(new ScoredMemory(event, score));
                }
            }
            scored.sort(Comparator.comparingDouble(ScoredMemory::score).reversed());
            int limit = Math.min(maxResults > 0 ? maxResults : MAX_RESULTS, scored.size());
            return scored.subList(0, limit);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemorySemanticSearch failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<ScoredMemory> searchByType(String query, MemoryEventType type, int maxResults) {
        try {
            List<ScoredMemory> all = search(query, 512);
            List<ScoredMemory> filtered = new ArrayList<>();
            for (ScoredMemory sm : all) {
                if (sm.event().type() == type) {
                    filtered.add(sm);
                }
            }
            int limit = Math.min(maxResults > 0 ? maxResults : MAX_RESULTS, filtered.size());
            return filtered.subList(0, limit);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemorySemanticSearch.searchByType failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<ScoredMemory> searchContextAware(String query, MemoryEventType contextType, long currentGameTime) {
        try {
            List<ScoredMemory> base = search(query, MAX_RESULTS * 2);
            List<ScoredMemory> reranked = new ArrayList<>();
            for (ScoredMemory sm : base) {
                double boost = 1.0D;
                if (sm.event().type() == contextType) {
                    boost += 0.3D;
                }
                long age = currentGameTime - sm.event().gameTime();
                double recencyBoost = Math.max(0.0D, 1.0D - (age / 240000.0D));
                boost += recencyBoost * 0.2D;
                if (sm.event().importance() >= 7) {
                    boost += 0.15D;
                }
                reranked.add(new ScoredMemory(sm.event(), sm.score() * boost));
            }
            reranked.sort(Comparator.comparingDouble(ScoredMemory::score).reversed());
            int limit = Math.min(MAX_RESULTS, reranked.size());
            return reranked.subList(0, limit);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemorySemanticSearch.searchContextAware failed: {}", e.getMessage());
            return List.of();
        }
    }

    private double computeRelevance(MemoryEvent event, String[] keywords) {
        String summary = event.summary().toLowerCase(Locale.ROOT);
        String typeName = event.type().name().toLowerCase(Locale.ROOT);
        int matchCount = 0;
        double totalWeight = 0.0D;
        for (String kw : keywords) {
            if (summary.contains(kw)) {
                matchCount++;
                totalWeight += 1.0D;
            }
            if (typeName.contains(kw)) {
                totalWeight += 0.5D;
            }
        }
        if (keywords.length == 0) {
            return 0.0D;
        }
        double coverage = (double) matchCount / keywords.length;
        double importance = event.importance() / 10.0D;
        return (totalWeight / keywords.length) * 0.6D + coverage * 0.25D + importance * 0.15D;
    }

    private String[] tokenize(String query) {
        if (query == null || query.isBlank()) {
            return new String[0];
        }
        return query.toLowerCase(Locale.ROOT).split("\\s+");
    }

    public record ScoredMemory(MemoryEvent event, double score) {}
}

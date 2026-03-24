package dev.aicompanion.mod.memory;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.util.math.BlockPos;

public final class MemoryRelevanceScorer {
    public static final float RELEVANCE_SPATIAL_WEIGHT = 0.3F;
    public static final float RELEVANCE_TEMPORAL_WEIGHT = 0.2F;
    public static final float RELEVANCE_TYPE_WEIGHT = 0.3F;
    public static final float RELEVANCE_IMPORTANCE_WEIGHT = 0.2F;
    public static final int DEFAULT_LLM_MEMORY_COUNT = 6;
    private static final double MAX_CONTEXT_DISTANCE = 64.0D;
    private static final long TEMPORAL_WINDOW_TICKS = 24000L;

    public double scoreRelevance(MemoryEvent event, String currentContext) {
        if (event == null) {
            return 0.0D;
        }
        String context = currentContext == null ? "" : currentContext.toLowerCase(Locale.ROOT);
        double contextScore = typeScore(event, context);
        double importanceScore = Math.max(0.0D, Math.min(1.0D, event.importance() / 5.0D));
        return Math.max(0.0D, Math.min(1.0D, contextScore * 0.5D + importanceScore * 0.5D));
    }

    public float scoreRelevance(MemoryEvent event, String currentContext, BlockPos currentPos, long currentTick) {
        if (event == null) {
            return 0.0F;
        }
        String context = currentContext == null ? "" : currentContext.toLowerCase(Locale.ROOT);
        float spatial = spatialScore(event, currentPos);
        float temporal = temporalScore(event, currentTick);
        float type = typeScore(event, context);
        float importance = Math.max(0.0F, Math.min(1.0F, event.importance() / 5.0F));
        return spatial * RELEVANCE_SPATIAL_WEIGHT
            + temporal * RELEVANCE_TEMPORAL_WEIGHT
            + type * RELEVANCE_TYPE_WEIGHT
            + importance * RELEVANCE_IMPORTANCE_WEIGHT;
    }

    public List<MemoryEvent> selectForLlmContext(List<MemoryEvent> allMemories, String context, BlockPos currentPos, long currentTick, int maxCount) {
        if (allMemories == null || allMemories.isEmpty()) {
            return List.of();
        }
        int limit = maxCount > 0 ? maxCount : DEFAULT_LLM_MEMORY_COUNT;
        return allMemories.stream()
            .sorted(Comparator
                .comparingDouble((MemoryEvent event) -> scoreRelevance(event, context, currentPos, currentTick))
                .reversed()
                .thenComparingLong(MemoryEvent::gameTime))
            .limit(limit)
            .toList();
    }

    private float spatialScore(MemoryEvent event, BlockPos currentPos) {
        if (event.position() == null || currentPos == null) {
            return 0.2F;
        }
        double distance = Math.sqrt(event.position().getSquaredDistance(currentPos));
        return (float) Math.max(0.0D, 1.0D - Math.min(distance, MAX_CONTEXT_DISTANCE) / MAX_CONTEXT_DISTANCE);
    }

    private float temporalScore(MemoryEvent event, long currentTick) {
        long age = Math.max(0L, currentTick - event.gameTime());
        return (float) Math.max(0.0D, 1.0D - Math.min(age, TEMPORAL_WINDOW_TICKS) / (double) TEMPORAL_WINDOW_TICKS);
    }

    private float typeScore(MemoryEvent event, String context) {
        if (context.isBlank()) {
            return 0.4F;
        }
        String summary = event.summary() == null ? "" : event.summary().toLowerCase(Locale.ROOT);
        int matches = 0;
        if (summary.contains(context)) {
            matches++;
        }
        if (context.contains("mine") && (summary.contains("mine") || summary.contains("ore") || summary.contains("dig"))) {
            matches++;
        }
        if (context.contains("gather") && (summary.contains("gather") || summary.contains("pickup") || summary.contains("harvest"))) {
            matches++;
        }
        if (context.contains("build") && (summary.contains("build") || summary.contains("structure") || summary.contains("shelter"))) {
            matches++;
        }
        if (context.contains("combat") && (summary.contains("combat") || summary.contains("danger") || event.type() == MemoryEventType.HAZARD || event.type() == MemoryEventType.COMBAT)) {
            matches++;
        }
        return Math.min(1.0F, matches * 0.5F);
    }
}

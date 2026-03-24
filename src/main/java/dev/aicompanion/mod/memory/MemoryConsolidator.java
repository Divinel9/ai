package dev.aicompanion.mod.memory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.util.math.BlockPos;

public final class MemoryConsolidator {
    public static final long SIMILARITY_TIME_WINDOW_TICKS = 2400L;
    public static final double SIMILARITY_DISTANCE = 10.0D;
    public static final float SIMILARITY_THRESHOLD = 0.95F;
    public static final boolean MERGE_KEEP_LATEST = true;
    public static final double CONSOLIDATE_SIMILARITY_THRESHOLD = 0.8D;
    public static final int MIN_MERGE_GROUP = 3;
    private static final String MERGED_COUNT_MARKER = ":merged=";

    public List<DuplicatePair> findDuplicates(List<MemoryEvent> memories) {
        if (memories == null || memories.size() < 2) {
            return List.of();
        }
        List<DuplicatePair> duplicates = new ArrayList<>();
        for (int i = 0; i < memories.size(); i++) {
            for (int j = i + 1; j < memories.size(); j++) {
                MemoryEvent left = memories.get(i);
                MemoryEvent right = memories.get(j);
                if (calculateSimilarity(left, right) >= SIMILARITY_THRESHOLD) {
                    duplicates.add(orderPair(left, right));
                }
            }
        }
        return duplicates;
    }

    public MemoryEvent findBestDuplicate(List<MemoryEvent> memories, MemoryEvent candidate) {
        if (candidate == null || memories == null || memories.isEmpty()) {
            return null;
        }
        if (candidate.type() == MemoryEventType.OBSERVATION || candidate.type() == MemoryEventType.ACTION_OUTCOME || candidate.type() == MemoryEventType.HAZARD || candidate.type() == MemoryEventType.COMBAT) {
            return null;
        }
        return memories.stream()
            .filter(existing -> calculateSimilarity(existing, candidate) >= SIMILARITY_THRESHOLD)
            .max(Comparator.comparingLong(MemoryEvent::gameTime))
            .orElse(null);
    }

    public MemoryEvent mergeMemories(MemoryEvent primary, MemoryEvent duplicate) {
        if (primary == null) {
            return duplicate;
        }
        if (duplicate == null) {
            return primary;
        }
        MemoryEvent latest = MERGE_KEEP_LATEST && duplicate.gameTime() >= primary.gameTime() ? duplicate : primary;
        int mergedCount = extractMergedCount(primary.summary()) + extractMergedCount(duplicate.summary());
        String baseSummary = sanitizeMergedSummary(latest.summary());
        String mergedSummary = baseSummary + MERGED_COUNT_MARKER + Math.max(2, mergedCount);
        int mergedImportance = Math.max(primary.importance(), duplicate.importance());
        long mergedTime = Math.max(primary.gameTime(), duplicate.gameTime());
        BlockPos mergedPos = latest.position() != null ? latest.position() : primary.position();
        return new MemoryEvent(primary.type(), mergedSummary, mergedImportance, mergedTime, mergedPos);
    }

    private DuplicatePair orderPair(MemoryEvent left, MemoryEvent right) {
        return left.gameTime() <= right.gameTime()
            ? new DuplicatePair(left, right)
            : new DuplicatePair(right, left);
    }

    private float calculateSimilarity(MemoryEvent left, MemoryEvent right) {
        if (left == null || right == null || left.type() != right.type()) {
            return 0.0F;
        }
        float score = 0.4F;
        if (haveSimilarSummary(left.summary(), right.summary())) {
            score += 0.2F;
        }
        if (Math.abs(left.gameTime() - right.gameTime()) <= SIMILARITY_TIME_WINDOW_TICKS) {
            score += 0.2F;
        }
        if (areNearby(left.position(), right.position())) {
            score += 0.2F;
        }
        return score;
    }

    private static boolean haveSimilarSummary(String left, String right) {
        String normalizedLeft = sanitizeMergedSummary(left).toLowerCase(Locale.ROOT);
        String normalizedRight = sanitizeMergedSummary(right).toLowerCase(Locale.ROOT);
        return normalizedLeft.equals(normalizedRight);
    }

    private static boolean areNearby(BlockPos left, BlockPos right) {
        if (left == null || right == null) {
            return false;
        }
        return left.isWithinDistance(right, SIMILARITY_DISTANCE);
    }

    private static int extractMergedCount(String summary) {
        if (summary == null || summary.isBlank()) {
            return 1;
        }
        int markerIndex = summary.lastIndexOf(MERGED_COUNT_MARKER);
        if (markerIndex < 0) {
            return 1;
        }
        try {
            return Integer.parseInt(summary.substring(markerIndex + MERGED_COUNT_MARKER.length()));
        } catch (NumberFormatException ignored) {
            return 1;
        }
    }

    private static String sanitizeMergedSummary(String summary) {
        if (summary == null || summary.isBlank()) {
            return "memory:merged";
        }
        int markerIndex = summary.lastIndexOf(MERGED_COUNT_MARKER);
        return markerIndex < 0 ? summary : summary.substring(0, markerIndex);
    }

    public record DuplicatePair(MemoryEvent primary, MemoryEvent duplicate) {
    }

    public List<MemoryEvent> consolidate(List<MemoryEvent> recent) {
        if (recent == null || recent.isEmpty()) {
            return List.of();
        }
        List<MemoryEvent> ordered = recent.stream()
            .filter(event -> event != null)
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime))
            .toList();
        List<MemoryEvent> consolidated = new ArrayList<>();
        boolean[] consumed = new boolean[ordered.size()];
        for (int index = 0; index < ordered.size(); index++) {
            if (consumed[index]) {
                continue;
            }
            MemoryEvent seed = ordered.get(index);
            List<MemoryEvent> group = new ArrayList<>();
            group.add(seed);
            for (int next = index + 1; next < ordered.size(); next++) {
                if (consumed[next]) {
                    continue;
                }
                if (calculateSimilarity(seed, ordered.get(next)) >= CONSOLIDATE_SIMILARITY_THRESHOLD) {
                    group.add(ordered.get(next));
                    consumed[next] = true;
                }
            }
            if (group.size() >= MIN_MERGE_GROUP) {
                MemoryEvent merged = group.stream().skip(1).reduce(group.getFirst(), this::mergeMemories);
                consolidated.add(merged);
            } else {
                consolidated.addAll(group);
            }
        }
        return List.copyOf(consolidated);
    }
}

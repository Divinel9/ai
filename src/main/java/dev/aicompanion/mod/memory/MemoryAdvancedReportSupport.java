package dev.aicompanion.mod.memory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.math.BlockPos;

final class MemoryAdvancedReportSupport {
    private static final int BUCKET_SIZE = 16;

    private MemoryAdvancedReportSupport() {
    }

    static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }

    static int countByTokens(MemorySystem memorySystem, String... tokens) {
        return matching(memorySystem, tokens).size();
    }

    static int uniquePositions(MemorySystem memorySystem, String... tokens) {
        Set<Long> positions = new LinkedHashSet<>();
        for (MemoryEvent event : matching(memorySystem, tokens)) {
            if (event.position() != null) {
                positions.add(event.position().asLong());
            }
        }
        return positions.size();
    }

    static String latestSummary(MemorySystem memorySystem, String... tokens) {
        return matching(memorySystem, tokens).stream()
            .max(Comparator.comparingLong(MemoryEvent::gameTime))
            .map(MemoryEvent::summary)
            .map(MemoryAdvancedReportSupport::normalizeToken)
            .orElse("none");
    }

    static String topToken(MemorySystem memorySystem, Set<String> candidates) {
        if (memorySystem == null || candidates == null || candidates.isEmpty()) {
            return "none";
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (MemoryEvent event : memorySystem.snapshot()) {
            String summary = normalize(event.summary());
            for (String token : summary.split("[^a-z0-9_]+")) {
                if (candidates.contains(token)) {
                    counts.merge(token, 1, Integer::sum);
                }
            }
        }
        return counts.entrySet().stream()
            .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey)
            .orElse("none");
    }

    static String busiestBucket(MemorySystem memorySystem, String... tokens) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (MemoryEvent event : matching(memorySystem, tokens)) {
            if (event.position() == null) {
                continue;
            }
            BlockPos pos = event.position();
            String bucket = bucketOf(pos);
            counts.merge(bucket, 1, Integer::sum);
        }
        return counts.entrySet().stream()
            .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey)
            .orElse("none");
    }

    static long earliestTick(MemorySystem memorySystem) {
        if (memorySystem == null) {
            return 0L;
        }
        return memorySystem.snapshot().stream().mapToLong(MemoryEvent::gameTime).min().orElse(0L);
    }

    static long latestTick(MemorySystem memorySystem) {
        if (memorySystem == null) {
            return 0L;
        }
        return memorySystem.snapshot().stream().mapToLong(MemoryEvent::gameTime).max().orElse(0L);
    }

    static int typeCount(MemorySystem memorySystem, MemoryEventType type) {
        if (memorySystem == null || type == null) {
            return 0;
        }
        int count = 0;
        for (MemoryEvent event : memorySystem.snapshot()) {
            if (event.type() == type) {
                count++;
            }
        }
        return count;
    }

    static String normalizeToken(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        String normalized = normalize(value);
        StringBuilder builder = new StringBuilder(normalized.length());
        for (int index = 0; index < normalized.length(); index++) {
            char character = normalized.charAt(index);
            if ((character >= 'a' && character <= 'z')
                || (character >= '0' && character <= '9')
                || character == '_'
                || character == '-'
                || character == ':'
                || character == '='
                || character == '.') {
                builder.append(character);
            } else {
                builder.append('_');
            }
        }
        return builder.toString();
    }

    static List<MemoryEvent> matching(MemorySystem memorySystem, String... tokens) {
        if (memorySystem == null) {
            return List.of();
        }
        if (tokens == null || tokens.length == 0) {
            return memorySystem.snapshot();
        }
        List<MemoryEvent> matches = new ArrayList<>();
        for (MemoryEvent event : memorySystem.snapshot()) {
            String summary = normalize(event.summary());
            for (String token : tokens) {
                if (!normalize(token).isBlank() && summary.contains(normalize(token))) {
                    matches.add(event);
                    break;
                }
            }
        }
        return matches;
    }

    private static String bucketOf(BlockPos pos) {
        int bucketX = Math.floorDiv(pos.getX(), BUCKET_SIZE);
        int bucketZ = Math.floorDiv(pos.getZ(), BUCKET_SIZE);
        return bucketX + "," + bucketZ;
    }
}

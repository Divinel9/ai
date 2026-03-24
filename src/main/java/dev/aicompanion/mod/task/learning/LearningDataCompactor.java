package dev.aicompanion.mod.task.learning;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public final class LearningDataCompactor {
    static final int MAX_PATTERNS = 500;
    static final int COMPACTION_INTERVAL = 24000;
    static final double MIN_IMPORTANCE_THRESHOLD = 0.1D;
    static final int SIGNATURE_DECIMAL_PRECISION = 1000;
    static final double FREQUENCY_WEIGHT = 0.5D;
    static final double RECENCY_WEIGHT = 0.4D;
    static final double RICHNESS_WEIGHT = 0.1D;

    public int compactSampleCount(int samples) {
        if (samples <= 0) {
            return 0;
        }
        if (samples <= MAX_PATTERNS) {
            return samples;
        }
        int overflow = samples - MAX_PATTERNS;
        return MAX_PATTERNS + Math.max(1, overflow / 4);
    }

    public Map<String, List<Object>> compact(Map<String, List<Object>> rawData, int maxEntries) {
        if (rawData == null || rawData.isEmpty()) {
            return Map.of();
        }
        int limit = normalizedLimit(maxEntries);
        int keyCount = Math.max(1, rawData.size());
        int perKeyLimit = Math.max(1, Math.min(limit, MAX_PATTERNS / keyCount));
        Map<String, List<Object>> compacted = new LinkedHashMap<>();
        for (Map.Entry<String, List<Object>> entry : rawData.entrySet()) {
            String key = entry.getKey() == null ? "" : entry.getKey();
            List<Object> values = compactValues(entry.getValue(), perKeyLimit);
            if (values.isEmpty()) {
                compacted.put(key, List.of());
                continue;
            }
            compacted.put(key, values);
        }
        return Map.copyOf(compacted);
    }

    public double getCompactionRatio(int before, int after) {
        if (before <= 0) {
            return 0.0D;
        }
        return Math.max(0.0D, Math.min(1.0D, 1.0D - (Math.max(0, after) / (double) before)));
    }

    public boolean shouldCompact(int dataSize, int threshold) {
        return dataSize > normalizedThreshold(threshold);
    }

    public boolean shouldCompactAt(long gameTime, int dataSize, int threshold) {
        long normalizedTick = Math.max(0L, gameTime);
        return normalizedTick > 0L
            && normalizedTick % COMPACTION_INTERVAL == 0L
            && shouldCompact(dataSize, threshold);
    }

    private List<Object> compactValues(List<Object> values, int limit) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }

        Map<String, PatternBucket> buckets = new LinkedHashMap<>();
        int totalValues = values.size();
        for (int i = 0; i < values.size(); i++) {
            Object value = values.get(i);
            if (value == null) {
                continue;
            }
            String signature = signatureOf(value);
            PatternBucket bucket = buckets.computeIfAbsent(signature, ignored -> new PatternBucket(value, signature));
            bucket.record(value, i, totalValues);
        }

        if (buckets.isEmpty()) {
            return List.of();
        }

        List<PatternBucket> ranked = buckets.values().stream()
            .sorted((left, right) -> Double.compare(right.importanceScore(), left.importanceScore()))
            .limit(limit)
            .toList();

        List<Object> compacted = ranked.stream()
            .filter(bucket -> bucket.importanceScore() >= MIN_IMPORTANCE_THRESHOLD
                || bucket.occurrences > 1
                || bucket.isRecent(totalValues, limit))
            .sorted((left, right) -> Integer.compare(right.lastSeenIndex, left.lastSeenIndex))
            .map(bucket -> bucket.representative)
            .filter(Objects::nonNull)
            .collect(Collectors.toCollection(ArrayList::new));

        if (compacted.isEmpty()) {
            PatternBucket fallback = buckets.values().stream()
                .max((left, right) -> Integer.compare(left.lastSeenIndex, right.lastSeenIndex))
                .orElse(null);
            return fallback == null ? List.of() : List.of(fallback.representative);
        }
        return List.copyOf(compacted);
    }

    private int normalizedLimit(int maxEntries) {
        return Math.max(1, Math.min(MAX_PATTERNS, maxEntries <= 0 ? MAX_PATTERNS : maxEntries));
    }

    private int normalizedThreshold(int threshold) {
        return Math.max(0, Math.min(MAX_PATTERNS, threshold));
    }

    private String signatureOf(Object value) {
        if (value instanceof String stringValue) {
            return "string:" + normalizeString(stringValue);
        }
        if (value instanceof Number numberValue) {
            double rounded = Math.rint(numberValue.doubleValue() * SIGNATURE_DECIMAL_PRECISION) / SIGNATURE_DECIMAL_PRECISION;
            return "number:" + rounded;
        }
        if (value instanceof Boolean booleanValue) {
            return "boolean:" + booleanValue;
        }
        if (value instanceof Map<?, ?> mapValue) {
            return "map:" + mapValue.entrySet().stream()
                .sorted((left, right) -> String.valueOf(left.getKey()).compareTo(String.valueOf(right.getKey())))
                .map(entry -> normalizeString(String.valueOf(entry.getKey())) + "=" + signatureOf(entry.getValue()))
                .collect(Collectors.joining(","));
        }
        if (value instanceof Collection<?> collectionValue) {
            return "collection:" + collectionValue.stream()
                .map(this::signatureOf)
                .collect(Collectors.joining(","));
        }
        return value.getClass().getSimpleName().toLowerCase(Locale.ROOT) + ":" + normalizeString(String.valueOf(value));
    }

    private String normalizeString(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private double richnessOf(Object value) {
        if (value instanceof String stringValue) {
            return Math.min(1.0D, stringValue.trim().length() / 32.0D);
        }
        if (value instanceof Map<?, ?> mapValue) {
            return Math.min(1.0D, mapValue.size() / 5.0D);
        }
        if (value instanceof Collection<?> collectionValue) {
            return Math.min(1.0D, collectionValue.size() / 5.0D);
        }
        if (value instanceof Number) {
            return 0.4D;
        }
        if (value instanceof Boolean) {
            return 0.2D;
        }
        return 0.6D;
    }

    private final class PatternBucket {
        private final String signature;
        private Object representative;
        private int occurrences;
        private int lastSeenIndex = -1;
        private double recencyScore;
        private double richnessScore;

        private PatternBucket(Object representative, String signature) {
            this.representative = representative;
            this.signature = signature;
        }

        private void record(Object candidate, int index, int totalValues) {
            this.occurrences++;
            this.lastSeenIndex = Math.max(this.lastSeenIndex, index);
            double normalizedRecency = totalValues <= 1 ? 1.0D : (index + 1.0D) / totalValues;
            this.recencyScore = Math.max(this.recencyScore, normalizedRecency);

            double candidateRichness = richnessOf(candidate);
            if (candidateRichness >= this.richnessScore || this.representative == null) {
                this.representative = candidate;
                this.richnessScore = candidateRichness;
            }
        }

        private double importanceScore() {
            return (Math.min(1.0D, this.occurrences / 3.0D) * FREQUENCY_WEIGHT)
                + (this.recencyScore * RECENCY_WEIGHT)
                + (this.richnessScore * RICHNESS_WEIGHT);
        }

        private boolean isRecent(int totalValues, int limit) {
            return this.lastSeenIndex >= Math.max(0, totalValues - Math.max(1, limit));
        }

        @Override
        public int hashCode() {
            return this.signature.hashCode();
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof PatternBucket bucket)) {
                return false;
            }
            return this.signature.equals(bucket.signature);
        }
    }
}

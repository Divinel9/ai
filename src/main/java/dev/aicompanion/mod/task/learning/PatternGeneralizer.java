package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public final class PatternGeneralizer {
    public static final int GENERALIZATION_THRESHOLD = 3;
    public static final double SIMILARITY_MIN = 0.6D;
    public static final int MAX_GENERALIZED_PATTERNS = 50;

    public Optional<GeneralizedPattern> generalize(List<ActionOutcome> outcomes, int minSamples) {
        if (outcomes == null || outcomes.isEmpty()) {
            return Optional.empty();
        }
        int requiredSamples = Math.max(1, minSamples);
        if (outcomes.size() < requiredSamples) {
            return Optional.empty();
        }

        List<SuccessPattern> extracted = new SuccessPatternExtractor().extractPatterns(outcomes, Math.max(GENERALIZATION_THRESHOLD, requiredSamples / 2));
        List<GeneralizedPattern> generalizedPatterns = generalizePatterns(extracted);
        if (generalizedPatterns.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(generalizedPatterns.get(0));
    }

    public List<GeneralizedPattern> generalizePatterns(List<SuccessPattern> patterns) {
        if (patterns == null || patterns.isEmpty()) {
            return List.of();
        }
        Map<String, List<SuccessPattern>> byFamily = patterns.stream()
            .filter(pattern -> pattern != null && pattern.occurrences() >= GENERALIZATION_THRESHOLD)
            .collect(Collectors.groupingBy(
                SuccessPattern::actionFamily,
                LinkedHashMap::new,
                Collectors.toList()
            ));

        List<GeneralizedPattern> generalized = byFamily.values().stream()
            .map(this::generalizeFamily)
            .filter(Optional::isPresent)
            .map(Optional::get)
            .sorted((left, right) -> Float.compare(right.confidence(), left.confidence()))
            .limit(MAX_GENERALIZED_PATTERNS)
            .toList();
        return List.copyOf(generalized);
    }

    private Optional<GeneralizedPattern> generalizeFamily(List<SuccessPattern> patterns) {
        if (patterns == null || patterns.isEmpty()) {
            return Optional.empty();
        }
        Map<String, Integer> contextCounts = new HashMap<>();
        int sampleCount = 0;
        for (SuccessPattern pattern : patterns) {
            if (pattern == null) {
                continue;
            }
            contextCounts.merge(pattern.contextKey(), pattern.occurrences(), Integer::sum);
            sampleCount += pattern.occurrences();
        }
        if (sampleCount < GENERALIZATION_THRESHOLD || contextCounts.isEmpty()) {
            return Optional.empty();
        }
        String actionFamily = patterns.get(0).actionFamily();
        String dominantContext = dominantKey(contextCounts);
        int dominantSamples = contextCounts.getOrDefault(dominantContext, 0);
        float confidence = sampleCount <= 0 ? 0.0F : dominantSamples / (float) sampleCount;
        if (confidence < SIMILARITY_MIN) {
            return Optional.empty();
        }
        return Optional.of(new GeneralizedPattern(actionFamily, dominantContext, confidence, sampleCount));
    }

    private static String dominantKey(Map<String, Integer> counts) {
        return counts.entrySet().stream()
            .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey()))
            .map(Map.Entry::getKey)
            .orElse("");
    }

    private static String actionFamily(String actionId) {
        if (actionId == null || actionId.isBlank()) {
            return "";
        }
        int underscore = actionId.indexOf('_');
        return underscore < 0 ? actionId : actionId.substring(0, underscore);
    }
}

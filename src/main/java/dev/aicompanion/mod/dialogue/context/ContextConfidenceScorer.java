package dev.aicompanion.mod.dialogue.context;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public final class ContextConfidenceScorer {
    public static final double EVIDENCE_WEIGHT = 0.2D;
    public static final double BASE_CONFIDENCE = 0.3D;
    private static final double CONFIDENT_THRESHOLD = 0.7D;
    static final double HIGH_CONFIDENCE = 0.8D;
    static final double MEDIUM_CONFIDENCE = 0.5D;
    static final double LOW_CONFIDENCE = 0.3D;
    static final String FALLBACK_CONFIRM = "fallback.confirm";
    static final String FALLBACK_LLM = "fallback.llm";
    static final String FALLBACK_IGNORE = "fallback.ignore";

    public double score(String interpretation, List<String> evidence) {
        int evidenceCount = evidence == null ? 0 : (int) evidence.stream().filter(item -> item != null && !item.isBlank()).count();
        return Math.min(1.0D, BASE_CONFIDENCE + (evidenceCount * EVIDENCE_WEIGHT));
    }

    public boolean isConfident(double score) {
        return score >= CONFIDENT_THRESHOLD;
    }

    public double scoreConfidence(String message, String inferredIntent, List<String> context) {
        double score = score(inferredIntent, context);
        if (message != null && inferredIntent != null && message.toLowerCase(Locale.ROOT).contains(inferredIntent.toLowerCase(Locale.ROOT))) {
            score += 0.2D;
        }
        Set<String> messageTokens = tokenize(message);
        Set<String> contextTokens = context == null ? Set.of() : context.stream().flatMap(value -> tokenize(value).stream()).collect(Collectors.toSet());
        if (!messageTokens.isEmpty() && !contextTokens.isEmpty()) {
            long overlap = messageTokens.stream().filter(contextTokens::contains).count();
            score += overlap / (double) Math.max(messageTokens.size(), contextTokens.size());
        }
        return Math.max(0.0D, Math.min(1.0D, score));
    }

    public String getFallbackStrategy(double confidence) {
        if (confidence >= HIGH_CONFIDENCE) {
            return FALLBACK_IGNORE;
        }
        if (confidence >= MEDIUM_CONFIDENCE) {
            return FALLBACK_LLM;
        }
        return FALLBACK_CONFIRM;
    }

    public String explain(double confidence) {
        return "context:confidence:" + String.format(Locale.ROOT, "%.2f", confidence) + ":" + getFallbackStrategy(confidence);
    }

    private Set<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return Set.of();
        }
        return java.util.Arrays.stream(text.toLowerCase(Locale.ROOT).split("\\s+"))
            .map(String::trim)
            .filter(token -> !token.isBlank())
            .collect(Collectors.toSet());
    }
}

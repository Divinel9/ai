package dev.aicompanion.mod.dialogue.skill;

import java.util.Locale;

public final class SkillEmbedding {
    public static final int EMBEDDING_DIMENSION = 64;

    public double[] embed(String text) {
        double[] values = new double[EMBEDDING_DIMENSION];
        String normalized = text == null ? "" : text.toLowerCase(Locale.ROOT);
        String[] tokens = normalized.split("[^\\p{IsAlphabetic}\\p{IsDigit}_]+");
        for (String token : tokens) {
            if (token.isBlank()) {
                continue;
            }
            int bucket = Math.floorMod(token.hashCode(), EMBEDDING_DIMENSION);
            values[bucket] += 1.0D;
        }
        return values;
    }

    public double cosineSimilarity(double[] left, double[] right) {
        if (left == null || right == null) {
            return 0.0D;
        }
        double dot = 0.0D;
        double normLeft = 0.0D;
        double normRight = 0.0D;
        int limit = Math.min(left.length, right.length);
        for (int i = 0; i < limit; i++) {
            dot += left[i] * right[i];
            normLeft += left[i] * left[i];
            normRight += right[i] * right[i];
        }
        if (normLeft <= 0.0D || normRight <= 0.0D) {
            return 0.0D;
        }
        return dot / (Math.sqrt(normLeft) * Math.sqrt(normRight));
    }
}

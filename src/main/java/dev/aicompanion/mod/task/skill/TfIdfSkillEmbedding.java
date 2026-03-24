package dev.aicompanion.mod.task.skill;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public final class TfIdfSkillEmbedding implements SkillEmbedding {
    public static final int MAX_VOCAB_SIZE = 2000;
    public static final int DEFAULT_TOP_K = 5;
    public static final int CACHE_MAX_SIZE = 1000;
    private static final Pattern NON_TOKEN_PATTERN = Pattern.compile("[^a-z_]+");
    private static final Set<String> STOP_WORDS = Set.of(
        "a", "an", "and", "the", "is", "are", "of", "to", "for", "with", "on", "in", "at", "by",
        "skill", "task", "action", "step"
    );
    private static final Map<String, String> SYNONYM_MAP = Map.ofEntries(
        Map.entry("diamonds", "diamond"),
        Map.entry("diamond_ore", "diamond"),
        Map.entry("deepslate_diamond_ore", "diamond"),
        Map.entry("emerald_ore", "emerald"),
        Map.entry("pickaxes", "pickaxe"),
        Map.entry("swords", "sword"),
        Map.entry("torches", "torch"),
        Map.entry("planks", "plank"),
        Map.entry("logs", "log"),
        Map.entry("zombies", "zombie"),
        Map.entry("skeletons", "skeleton"),
        Map.entry("villagers", "villager"),
        Map.entry("hostiles", "hostile"),
        Map.entry("mining", "mine"),
        Map.entry("mined", "mine"),
        Map.entry("fighting", "fight"),
        Map.entry("building", "build"),
        Map.entry("crafting", "craft"),
        Map.entry("farming", "farm")
    );

    public record SimilarSkill(SkillRecord skill, double similarity) {}

    private final Map<String, double[]> embeddingCache = new LinkedHashMap<String, double[]>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, double[]> eldest) {
            return this.size() > CACHE_MAX_SIZE;
        }
    };
    private final Map<String, Integer> vocabulary = new LinkedHashMap<>();
    private final Map<String, Double> inverseDocumentFrequency = new LinkedHashMap<>();

    @Override
    public synchronized double[] embed(String description) {
        String normalized = normalize(description);
        if (normalized.isBlank()) {
            return new double[0];
        }
        double[] cached = this.embeddingCache.get(normalized);
        if (cached != null) {
            return Arrays.copyOf(cached, cached.length);
        }
        List<String> tokens = tokenize(normalized);
        ensureVocabulary(tokens);
        Map<String, Integer> frequency = new LinkedHashMap<>();
        for (String token : tokens) {
            frequency.merge(token, 1, Integer::sum);
        }
        double[] vector = new double[this.vocabulary.size()];
        int tokenCount = Math.max(1, tokens.size());
        frequency.forEach((token, count) -> {
            Integer index = this.vocabulary.get(token);
            if (index == null || index >= vector.length) {
                return;
            }
            double tf = count / (double) tokenCount;
            double idf = this.inverseDocumentFrequency.getOrDefault(token, 1.0D);
            vector[index] = tf * idf;
        });
        normalizeVector(vector);
        this.embeddingCache.put(normalized, Arrays.copyOf(vector, vector.length));
        return vector;
    }

    @Override
    public double similarity(double[] left, double[] right) {
        if (left == null || right == null || left.length == 0 || right.length == 0) {
            return 0.0D;
        }
        int size = Math.min(left.length, right.length);
        double dot = 0.0D;
        double leftMagnitude = 0.0D;
        double rightMagnitude = 0.0D;
        for (int index = 0; index < size; index++) {
            dot += left[index] * right[index];
            leftMagnitude += left[index] * left[index];
            rightMagnitude += right[index] * right[index];
        }
        if (leftMagnitude <= 0.0D || rightMagnitude <= 0.0D) {
            return 0.0D;
        }
        double cosine = dot / (Math.sqrt(leftMagnitude) * Math.sqrt(rightMagnitude));
        return Math.max(0.0D, Math.min(1.0D, cosine));
    }

    public synchronized List<SimilarSkill> findSimilar(String query, List<SkillRecord> skills, int topK) {
        List<SkillRecord> safeSkills = skills == null ? List.of() : skills;
        if (safeSkills.isEmpty()) {
            return List.of();
        }
        rebuildDocumentStatistics(safeSkills);
        double[] queryVector = embed(query);
        int limit = Math.max(1, topK <= 0 ? DEFAULT_TOP_K : topK);
        List<SimilarSkill> matches = new ArrayList<>();
        for (SkillRecord skill : safeSkills) {
            String description = skill.description().isBlank() ? skill.name() + " " + skill.code() : skill.description();
            double similarity = similarity(queryVector, embed(description));
            matches.add(new SimilarSkill(skill, similarity));
        }
        return matches.stream()
            .sorted(Comparator.comparingDouble(SimilarSkill::similarity).reversed().thenComparing(match -> match.skill().name()))
            .limit(limit)
            .toList();
    }

    public synchronized void invalidate(String description) {
        String normalized = normalize(description);
        if (!normalized.isBlank()) {
            this.embeddingCache.remove(normalized);
        }
    }

    public String normalize(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String prepared = text.toLowerCase(Locale.ROOT)
            .replace('_', ' ')
            .replace('-', ' ')
            .replaceAll("\\d+", " ");
        List<String> normalizedTokens = tokenize(prepared);
        return String.join(" ", normalizedTokens);
    }

    private void rebuildDocumentStatistics(Collection<SkillRecord> skills) {
        Map<String, Integer> documentCounts = new LinkedHashMap<>();
        for (SkillRecord skill : skills) {
            String combined = normalize(skill.name() + " " + skill.description() + " " + skill.code());
            Set<String> tokens = new LinkedHashSet<>(tokenize(combined));
            for (String token : tokens) {
                documentCounts.merge(token, 1, Integer::sum);
            }
        }
        List<Map.Entry<String, Integer>> ranked = documentCounts.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
            .limit(MAX_VOCAB_SIZE)
            .toList();
        this.vocabulary.clear();
        this.inverseDocumentFrequency.clear();
        this.embeddingCache.clear();
        int documentSize = Math.max(1, skills.size());
        for (int index = 0; index < ranked.size(); index++) {
            Map.Entry<String, Integer> entry = ranked.get(index);
            this.vocabulary.put(entry.getKey(), index);
            double idf = Math.log((documentSize + 1.0D) / (entry.getValue() + 1.0D)) + 1.0D;
            this.inverseDocumentFrequency.put(entry.getKey(), idf);
        }
    }

    private void ensureVocabulary(List<String> tokens) {
        if (!this.vocabulary.isEmpty()) {
            return;
        }
        LinkedHashSet<String> unique = new LinkedHashSet<>(tokens);
        int index = 0;
        for (String token : unique) {
            if (index >= MAX_VOCAB_SIZE) {
                break;
            }
            this.vocabulary.put(token, index++);
            this.inverseDocumentFrequency.put(token, 1.0D);
        }
    }

    private List<String> tokenize(String normalized) {
        if (normalized == null || normalized.isBlank()) {
            return List.of();
        }
        return Arrays.stream(NON_TOKEN_PATTERN.matcher(normalized).replaceAll(" ").trim().split("\\s+"))
            .map(token -> SYNONYM_MAP.getOrDefault(token, token))
            .filter(token -> !token.isBlank())
            .filter(token -> !STOP_WORDS.contains(token))
            .toList();
    }

    private static void normalizeVector(double[] vector) {
        double magnitude = 0.0D;
        for (double value : vector) {
            magnitude += value * value;
        }
        if (magnitude <= 0.0D) {
            return;
        }
        double scale = Math.sqrt(magnitude);
        for (int index = 0; index < vector.length; index++) {
            vector[index] = vector[index] / scale;
        }
    }
}

package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class UtilityLearningTracker {
    static final int UTILITY_XP_PER_LEVEL = 90;
    static final int LEARNING_HISTORY_SIZE = 50;

    private int attempts;
    private int successes;
    private int experience;
    private final Map<String, Integer> attemptsByType = new LinkedHashMap<>();
    private final Map<String, Integer> successesByType = new LinkedHashMap<>();

    void record(boolean success) {
        this.attempts++;
        if (success) {
            this.successes++;
            this.experience += 2;
        }
    }

    void addExperience(String action, int amount) {
        this.experience += Math.max(0, amount);
    }

    void recordAction(String utilityType, boolean wasEfficient) {
        String key = normalize(utilityType);
        if (this.attemptsByType.size() >= LEARNING_HISTORY_SIZE && !this.attemptsByType.containsKey(key)) {
            String oldest = this.attemptsByType.keySet().iterator().next();
            this.attemptsByType.remove(oldest);
            this.successesByType.remove(oldest);
        }
        attemptsByType.merge(key, 1, Integer::sum);
        if (wasEfficient) {
            successesByType.merge(key, 1, Integer::sum);
        }
        record(wasEfficient);
    }

    double getEfficiency(String utilityType) {
        String key = normalize(utilityType);
        int attemptsForType = attemptsByType.getOrDefault(key, 0);
        if (attemptsForType <= 0) {
            return 0.0D;
        }
        return (double) successesByType.getOrDefault(key, 0) / (double) attemptsForType;
    }

    List<String> getTopSkills(int count) {
        return attemptsByType.keySet().stream()
            .sorted(Comparator.<String>comparingDouble(this::getEfficiency).reversed()
                .thenComparing(Comparator.naturalOrder()))
            .limit(Math.max(0, count))
            .toList();
    }

    boolean shouldPractice(String type, double efficiency) {
        return efficiency < 0.5D || getEfficiency(type) < 0.5D;
    }

    String emitCode(String type, double efficiency) {
        return "utility:learning:type=" + normalize(type)
            + ":efficiency=" + String.format(Locale.ROOT, "%.2f", Math.max(0.0D, efficiency));
    }

    String emitCode(String type) {
        String key = normalize(type);
        int attemptsForType = this.attemptsByType.getOrDefault(key, 0);
        int successesForType = this.successesByType.getOrDefault(key, 0);
        int pct = attemptsForType <= 0 ? 0 : (int) Math.round((successesForType * 100.0D) / attemptsForType);
        String topSkill = getTopSkills(1).stream().findFirst().orElse("utility");
        return "utility:learning:type="
            + key
            + ":attempts="
            + attemptsForType
            + ":success="
            + successesForType
            + ":rate="
            + pct
            + ":top="
            + topSkill
            + ":level="
            + getLevel();
    }

    int getLevel() {
        return this.experience / UTILITY_XP_PER_LEVEL;
    }

    String emitCode() {
        int pct = this.attempts == 0 ? 0 : (int) Math.round((this.successes * 100.0D) / this.attempts);
        return "utility:learning:attempts=" + this.attempts + ":success=" + this.successes + ":rate=" + pct;
    }

    String emitLevelCode() {
        return "utility:learning_level:xp=" + this.experience + ":level=" + getLevel();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "utility" : value.toLowerCase(Locale.ROOT);
    }
}

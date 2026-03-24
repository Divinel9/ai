package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class AnimalLearningTracker {
    record LearningStat(int attempts, int successes) {
        double successRate() {
            return attempts <= 0 ? 0.0D : (double) successes / (double) attempts;
        }
    }

    private final Map<String, LearningStat> stats = new HashMap<>();

    void record(String animalType, boolean success) {
        String key = normalize(animalType);
        LearningStat stat = this.stats.getOrDefault(key, new LearningStat(0, 0));
        this.stats.put(key, new LearningStat(stat.attempts() + 1, stat.successes() + (success ? 1 : 0)));
    }

    LearningStat stat(String animalType) {
        return this.stats.getOrDefault(normalize(animalType), new LearningStat(0, 0));
    }

    String emitCode(String animalType) {
        LearningStat stat = stat(animalType);
        int pct = (int) Math.round(stat.successRate() * 100.0D);
        return "animal:learning:type=" + normalize(animalType)
            + ":attempts=" + stat.attempts()
            + ":success=" + stat.successes()
            + ":rate=" + pct;
    }

    private String normalize(String animalType) {
        return animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(Locale.ROOT);
    }
}

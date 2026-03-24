package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class AnimalSkillTrainer {
    static final int TRAINING_SESSIONS_TO_MASTER = 10;
    private static final int PROGRESS_MAX = 100;

    private final Map<String, Integer> progressByAnimalSkill = new HashMap<>();

    int trainAnimal(String animalId, String skillType, int sessions) {
        String key = normalize(animalId) + ":" + normalize(skillType);
        int current = progressByAnimalSkill.getOrDefault(key, 0);
        int updated = Math.min(PROGRESS_MAX, current + Math.max(0, sessions) * (PROGRESS_MAX / TRAINING_SESSIONS_TO_MASTER));
        progressByAnimalSkill.put(key, updated);
        return updated;
    }

    boolean isMastered(String animalId, String skillType) {
        return progressByAnimalSkill.getOrDefault(normalize(animalId) + ":" + normalize(skillType), 0) >= PROGRESS_MAX;
    }

    String emitCode(String animalId, String skillType) {
        String key = normalize(animalId) + ":" + normalize(skillType);
        return "animal:training:id=" + normalize(animalId)
            + ":skill=" + normalize(skillType)
            + ":progress=" + progressByAnimalSkill.getOrDefault(key, 0)
            + ":mastered=" + isMastered(animalId, skillType);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "animal" : value.toLowerCase(Locale.ROOT);
    }
}

package dev.aicompanion.mod.task.learning;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class CooperativeLearningTracker {
    public static final float COOP_BONUS_RATE = 0.05f;
    private final Map<String, Float> accumulatedBonuses = new ConcurrentHashMap<>();

    public float trackCoopBonus(String skillName, boolean wasCooperative) {
        String normalizedSkill = normalize(skillName);
        if (normalizedSkill.isBlank()) {
            return 0.0f;
        }
        float updated = this.accumulatedBonuses.getOrDefault(normalizedSkill, 0.0f) + (wasCooperative ? COOP_BONUS_RATE : 0.0f);
        this.accumulatedBonuses.put(normalizedSkill, updated);
        return updated;
    }

    private static String normalize(String skillName) {
        return skillName == null ? "" : skillName.trim().toLowerCase(Locale.ROOT);
    }
}

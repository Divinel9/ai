package dev.aicompanion.mod.ai.confidence;

import java.util.LinkedHashMap;
import java.util.Map;

public final class MasteryTracker {
    static final int NOVICE_MAX = 5;
    static final int INTERMEDIATE_MAX = 15;
    private final Map<String, Integer> actionCounts = new LinkedHashMap<>();

    public void recordAction(String actionType) {
        String key = normalize(actionType);
        this.actionCounts.put(key, getCount(key) + 1);
    }

    public int getCount(String actionType) {
        return this.actionCounts.getOrDefault(normalize(actionType), 0);
    }

    public int getExperience(String actionType) {
        return getCount(actionType);
    }

    public MasteryLevel getLevel(String actionType) {
        return fromString(getMasteryLevel(getCount(actionType)));
    }

    public String getMasteryLevel(int experience) {
        if (experience >= INTERMEDIATE_MAX) {
            return "SKILLED";
        }
        if (experience >= NOVICE_MAX) {
            return "INTERMEDIATE";
        }
        return "NOVICE";
    }

    public Map<String, Integer> getExperienceMap() {
        return Map.copyOf(this.actionCounts);
    }

    public void restoreExperience(String actionType, int experience) {
        this.actionCounts.put(normalize(actionType), Math.max(0, experience));
    }

    private String normalize(String actionType) {
        return actionType == null || actionType.isBlank() ? "unknown" : actionType;
    }

    public enum MasteryLevel {
        NOVICE,
        APPRENTICE,
        SKILLED,
        EXPERT
    }

    private MasteryLevel fromString(String level) {
        return switch (level) {
            case "INTERMEDIATE" -> MasteryLevel.APPRENTICE;
            case "SKILLED" -> MasteryLevel.SKILLED;
            default -> MasteryLevel.NOVICE;
        };
    }
}

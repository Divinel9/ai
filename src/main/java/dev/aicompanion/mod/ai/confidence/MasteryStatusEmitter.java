package dev.aicompanion.mod.ai.confidence;

import java.util.Locale;

public final class MasteryStatusEmitter {
    static final String MASTERY_PREFIX = "mastery:";

    public String emitStatus(double confidence, String topMastery, int masteryCount) {
        String mastery = topMastery == null || topMastery.isBlank() ? "unknown" : topMastery;
        return "confidence:level="
            + String.format(Locale.ROOT, "%.2f", Math.max(0.0D, Math.min(1.0D, confidence)))
            + ":mastery="
            + mastery
            + ":"
            + Math.max(0, masteryCount);
    }

    public String emitMasteryLevelUp(String actionType, MasteryTracker.MasteryLevel newLevel) {
        String action = actionType == null || actionType.isBlank() ? "unknown" : actionType;
        MasteryTracker.MasteryLevel level = newLevel == null ? MasteryTracker.MasteryLevel.NOVICE : newLevel;
        return "confidence:mastery_level_up=" + action + ":" + level.name().toLowerCase(Locale.ROOT);
    }

    public String emitMasteryStatus(String actionType, int experience) {
        String action = actionType == null || actionType.isBlank() ? "unknown" : actionType;
        return MASTERY_PREFIX + action + "=" + Math.max(0, experience);
    }

    public String emitProgressReport(String actionType, int exp, String level) {
        String action = actionType == null || actionType.isBlank() ? "unknown" : actionType;
        String masteryLevel = level == null || level.isBlank() ? "novice" : level.toLowerCase(Locale.ROOT);
        return action + ":mastery=" + Math.max(0, exp) + ":level=" + masteryLevel;
    }
}

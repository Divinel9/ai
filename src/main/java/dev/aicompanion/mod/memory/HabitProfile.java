package dev.aicompanion.mod.memory;

public record HabitProfile(
    String explorationStyle,
    String autonomyPreference,
    String combatConfidence,
    String homeStyle,
    float sprintRatio,
    float sneakRatio,
    float combatRatio,
    float baseAffinity,
    int commandCount
) {
}

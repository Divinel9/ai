package dev.aicompanion.mod.dialogue.skill;

public record SkillExecutionRecord(
    String skillName,
    long timestamp,
    boolean success,
    long executionTimeMs,
    String contextSummary
) {
    public static final int MAX_RECORDS = 100;

    public SkillExecutionRecord {
        skillName = skillName == null ? "" : skillName;
        timestamp = Math.max(0L, timestamp);
        executionTimeMs = Math.max(0L, executionTimeMs);
        contextSummary = contextSummary == null ? "" : contextSummary;
    }
}

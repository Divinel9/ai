package dev.aicompanion.mod.dialogue.skill;

import java.util.LinkedHashMap;
import java.util.Map;

public record SkillResult(
    boolean success,
    String statusCode,
    long executionTimeMs,
    Map<String, Object> output,
    String failureReason
) {
    public SkillResult {
        statusCode = statusCode == null || statusCode.isBlank() ? "skill:status:unknown" : statusCode;
        executionTimeMs = Math.max(0L, executionTimeMs);
        output = output == null ? Map.of() : Map.copyOf(new LinkedHashMap<>(output));
        failureReason = failureReason == null ? "" : failureReason;
    }

    public static SkillResult success(String statusCode, long executionTimeMs, Map<String, Object> output) {
        return new SkillResult(true, statusCode, executionTimeMs, output, "");
    }

    public static SkillResult success(String statusCode, long executionTimeMs) {
        return new SkillResult(true, statusCode, executionTimeMs, Map.of(), "");
    }

    public static SkillResult failure(String statusCode, long executionTimeMs, String failureReason, Map<String, Object> output) {
        return new SkillResult(false, statusCode, executionTimeMs, output, failureReason);
    }

    public static SkillResult failure(String statusCode, long executionTimeMs, String failureReason) {
        return new SkillResult(false, statusCode, executionTimeMs, Map.of(), failureReason);
    }
}

package dev.aicompanion.mod.task.skill;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.LinkedHashMap;
import java.util.Map;

public record SkillExecutionResult(
    boolean success,
    String output,
    String error,
    long durationMs,
    Map<String, Object> stateChanges
) {
    public SkillExecutionResult {
        output = output == null ? "" : output;
        error = error == null ? "" : error;
        durationMs = Math.max(0L, durationMs);
        if (stateChanges == null) {
            stateChanges = Map.of();
        } else {
            LinkedHashMap<String, Object> sanitized = new LinkedHashMap<>();
            stateChanges.forEach((k, v) -> { if (k != null && v != null) sanitized.put(k, v); });
            stateChanges = Map.copyOf(sanitized);
        }
    }

    public static SkillExecutionResult success(String output, long durationMs, Map<String, Object> stateChanges) {
        return new SkillExecutionResult(true, output, "", durationMs, stateChanges);
    }

    public static SkillExecutionResult failure(Throwable throwable, long durationMs) {
        String message = throwable == null ? "skill.execute:error" : throwable.getClass().getSimpleName() + ":" + safeMessage(throwable.getMessage());
        return new SkillExecutionResult(false, "", message, durationMs, Map.of("stack_trace", stackTrace(throwable)));
    }

    public static SkillExecutionResult failure(String error, long durationMs, Map<String, Object> stateChanges) {
        return new SkillExecutionResult(false, "", error, durationMs, stateChanges);
    }

    private static String safeMessage(String value) {
        return value == null ? "unknown" : value.replace('\n', ' ').trim();
    }

    private static String stackTrace(Throwable throwable) {
        if (throwable == null) {
            return "";
        }
        StringWriter writer = new StringWriter();
        throwable.printStackTrace(new PrintWriter(writer));
        return writer.toString();
    }
}

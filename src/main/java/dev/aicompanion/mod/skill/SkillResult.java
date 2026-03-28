package dev.aicompanion.mod.skill;

/**
 * Structured result returned by every skill tick.
 * Carries status, optional failure code, progress, and replan hint.
 */
public record SkillResult(
    Status status,
    FailureCode failureCode,
    String summary,
    float progress,
    boolean replannable
) {
    public enum Status {
        RUNNING,
        SUCCESS,
        FAILED,
        INTERRUPTED
    }

    // --- Backward-compatible factory methods (used by existing 44 skills) ---

    public static SkillResult running(String summary) {
        return new SkillResult(Status.RUNNING, null, summary, -1f, false);
    }

    public static SkillResult success(String summary) {
        return new SkillResult(Status.SUCCESS, null, summary, 1f, false);
    }

    public static SkillResult failed(String reason) {
        return new SkillResult(Status.FAILED, null, reason, 0f, true);
    }

    public static SkillResult interrupted(String reason) {
        return new SkillResult(Status.INTERRUPTED, null, reason, 0f, false);
    }

    // --- New canonical factory methods ---

    public static SkillResult running(float progress) {
        return new SkillResult(Status.RUNNING, null, null, progress, false);
    }

    public static SkillResult running(String summary, float progress) {
        return new SkillResult(Status.RUNNING, null, summary, progress, false);
    }

    public static SkillResult failed(FailureCode code, String summary, boolean replannable) {
        return new SkillResult(Status.FAILED, code, summary, 0f, replannable);
    }

    public static SkillResult interrupted(FailureCode code, String summary) {
        return new SkillResult(Status.INTERRUPTED, code, summary, 0f, false);
    }
}

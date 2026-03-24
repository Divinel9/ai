package dev.aicompanion.mod.skill;

public record SkillResult(Status status, String summary) {
    public enum Status {
        RUNNING,
        SUCCESS,
        FAILED,
        INTERRUPTED
    }

    public static SkillResult running(String summary) {
        return new SkillResult(Status.RUNNING, summary);
    }

    public static SkillResult success(String summary) {
        return new SkillResult(Status.SUCCESS, summary);
    }

    public static SkillResult failed(String reason) {
        return new SkillResult(Status.FAILED, reason);
    }

    public static SkillResult interrupted(String reason) {
        return new SkillResult(Status.INTERRUPTED, reason);
    }
}

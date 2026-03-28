package dev.aicompanion.mod.skill.intent;

/**
 * Critic의 평가 결과.
 */
public record CriticVerdict(
        Action action,
        String reason,
        String evidence,
        Intent suggestedIntent
) {
    public enum Action {
        /** 현재 목표 계속 진행 */
        CONTINUE,
        /** 현재 목표 유지하되 재계획 필요 */
        REPLAN,
        /** 현재 목표 일시 중단 */
        SUSPEND,
        /** 현재 목표 포기 */
        ABANDON,
        /** 새 목표로 즉시 교체 */
        OVERRIDE
    }

    public static CriticVerdict continueAs(String evidence) {
        return new CriticVerdict(Action.CONTINUE, "on track", evidence, null);
    }

    public static CriticVerdict replan(String reason, String evidence) {
        return new CriticVerdict(Action.REPLAN, reason, evidence, null);
    }

    public static CriticVerdict suspend(String reason, String evidence) {
        return new CriticVerdict(Action.SUSPEND, reason, evidence, null);
    }

    public static CriticVerdict abandon(String reason, String evidence) {
        return new CriticVerdict(Action.ABANDON, reason, evidence, null);
    }

    public static CriticVerdict override(String reason, Intent newIntent) {
        return new CriticVerdict(Action.OVERRIDE, reason, "", newIntent);
    }
}

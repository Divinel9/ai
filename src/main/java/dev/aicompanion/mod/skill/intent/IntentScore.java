package dev.aicompanion.mod.skill.intent;

/**
 * 의도의 다차원 점수. IntentArena에서 경쟁 시 사용.
 * 각 축은 0.0~1.0 범위.
 */
public record IntentScore(
        float urgency,
        float utility,
        float feasibility,
        float risk,
        float commitmentPressure,
        float noveltyPenalty,
        float repetitionPenalty,
        float memorySupport,
        float playerPriorityModifier
) {
    /** 기본 가중치 기반 총점 계산. */
    public float aggregate() {
        // 긍정 축
        float positive = urgency * 0.25f
                + utility * 0.20f
                + feasibility * 0.15f
                + commitmentPressure * 0.10f
                + memorySupport * 0.05f
                + playerPriorityModifier * 0.15f;
        // 부정 축 (감점)
        float negative = risk * 0.05f
                + noveltyPenalty * 0.025f
                + repetitionPenalty * 0.025f;
        return Math.max(0f, Math.min(1f, positive - negative));
    }

    /** 모든 축 0인 빈 점수 */
    public static IntentScore zero() {
        return new IntentScore(0, 0, 0, 0, 0, 0, 0, 0, 0);
    }

    /** PlayerCommand는 playerPriorityModifier가 최대 */
    public static IntentScore playerCommand(float feasibility) {
        return new IntentScore(1.0f, 1.0f, feasibility, 0, 0, 0, 0, 0, 1.0f);
    }

    /** Safety reflex는 urgency가 최대 */
    public static IntentScore safetyReflex(float urgency, float risk) {
        return new IntentScore(urgency, 0.8f, 1.0f, risk, 0, 0, 0, 0, 0);
    }

    /**
     * MemoryFacade의 skill stats를 기반으로 feasibility를 보정한다.
     * 성공률이 높은 스킬은 feasibility가 올라가고, 낮은 스킬은 내려간다.
     */
    public IntentScore withMemoryAdjustedFeasibility(float skillSuccessRate) {
        float adjusted = feasibility * (0.5f + skillSuccessRate * 0.5f);
        float memSupport = skillSuccessRate > 0.6f ? 0.3f : (skillSuccessRate > 0.3f ? 0.15f : 0f);
        return new IntentScore(urgency, utility, adjusted, risk,
                commitmentPressure, noveltyPenalty, repetitionPenalty,
                Math.max(memorySupport, memSupport), playerPriorityModifier);
    }

    /**
     * 실패 지역에서의 risk를 높인다.
     */
    public IntentScore withHighFailureAreaRisk() {
        return new IntentScore(urgency, utility, feasibility,
                Math.min(1f, risk + 0.3f),
                commitmentPressure, noveltyPenalty,
                Math.min(1f, repetitionPenalty + 0.2f),
                memorySupport, playerPriorityModifier);
    }

    /**
     * Commitment pressure를 시간에 따라 증가시킨다.
     */
    public IntentScore withIncreasedCommitmentPressure(float delta) {
        return new IntentScore(urgency, utility, feasibility, risk,
                Math.min(1f, commitmentPressure + delta),
                noveltyPenalty, repetitionPenalty, memorySupport, playerPriorityModifier);
    }
}

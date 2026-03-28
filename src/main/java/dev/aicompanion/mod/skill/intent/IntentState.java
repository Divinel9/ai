package dev.aicompanion.mod.skill.intent;

/**
 * 의도의 생명주기 상태.
 */
public enum IntentState {
    /** 생성됨 (아직 선택되지 않음) */
    CREATED,
    /** 선택되어 실행 중 */
    SELECTED,
    /** 실행 중이었으나 더 높은 우선순위에 의해 일시 중단 */
    SUSPENDED,
    /** 일시 중단 후 재개 */
    RESUMED,
    /** 선택되지 않거나 포기됨 */
    DROPPED,
    /** 유효기간 만료 */
    EXPIRED,
    /** 실행 완료 */
    COMPLETED
}

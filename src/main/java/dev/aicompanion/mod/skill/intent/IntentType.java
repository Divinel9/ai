package dev.aicompanion.mod.skill.intent;

/**
 * 의도의 출처/종류를 구분하는 enum.
 */
public enum IntentType {
    /** 플레이어 직접 명령 */
    PLAYER_COMMAND,
    /** 위험/생존 반사 */
    SURVIVAL_REFLEX,
    /** 약속 이행, 미완료 작업 재개 */
    COMMITMENT,
    /** 자율 판단 (월드 상태/기억/시간 기반) */
    AUTONOMOUS,
    /** 환경 반응 (날씨, 시간, 바이옴 변화 등) */
    REACTIVE
}

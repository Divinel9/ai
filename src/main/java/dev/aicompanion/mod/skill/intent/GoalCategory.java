package dev.aicompanion.mod.skill.intent;

/**
 * 자율 의도의 목표 범주.
 * AutonomousIntentSource가 후보를 생성할 때 사용.
 */
public enum GoalCategory {
    /** 생존: 먹기, 위험 회피, 체력 회복 */
    SURVIVAL,
    /** 약속 이행 */
    PROMISE,
    /** 준비/보급: 도구, 식량, 재료 확보 */
    SUPPLY,
    /** 정리/수납: 인벤토리 정리, 상자 저장 */
    ORGANIZE,
    /** 조명/안전: 횃불 설치, 울타리 보수 */
    LIGHT_SAFETY,
    /** 복귀/재정비: 집으로, 장비 수리 */
    REGROUP,
    /** 건축 재개 */
    BUILD_RESUME,
    /** 탐색: 새 지역, 자원 탐색 */
    EXPLORE,
    /** 플레이어 보조 */
    ASSIST_PLAYER,
    /** 회수/복구: 사망 아이템 회수 등 */
    RECOVER
}

package dev.aicompanion.mod.skill;

import dev.aicompanion.mod.AiCompanionMod;

import java.util.HashMap;
import java.util.Map;

/**
 * 스킬 실패 시 복구 전략을 결정하는 정책 엔진.
 * <p>
 * 각 FailureCode에 대해 기본 복구 액션(retry, skip, replan, abort)을 매핑하고,
 * 반복 실패 시 escalation한다.
 * <p>
 * SkillExecutorV2에서 스킬 실패 콜백 시 호출.
 */
public final class FailureRecoveryPolicy {

    public enum RecoveryAction {
        /** 같은 스킬을 재시도 */
        RETRY,
        /** 이 step을 건너뛰고 다음으로 */
        SKIP,
        /** TaskPlanner에 재계획 요청 */
        REPLAN,
        /** 전체 plan 중단 */
        ABORT
    }

    private static final int MAX_RETRIES = 2;
    private static final Map<FailureCode, RecoveryAction> DEFAULT_ACTIONS = new HashMap<>();

    static {
        // 일시적 실패 → retry
        DEFAULT_ACTIONS.put(FailureCode.STUCK, RecoveryAction.RETRY);
        DEFAULT_ACTIONS.put(FailureCode.TARGET_TOO_FAR, RecoveryAction.RETRY);
        DEFAULT_ACTIONS.put(FailureCode.NO_LINE_OF_SIGHT, RecoveryAction.RETRY);
        DEFAULT_ACTIONS.put(FailureCode.BUSY, RecoveryAction.RETRY);
        DEFAULT_ACTIONS.put(FailureCode.TIMEOUT, RecoveryAction.RETRY);

        // 자원 부족 → replan (다른 방법 모색)
        DEFAULT_ACTIONS.put(FailureCode.NO_ITEM, RecoveryAction.REPLAN);
        DEFAULT_ACTIONS.put(FailureCode.INVENTORY_FULL, RecoveryAction.REPLAN);
        DEFAULT_ACTIONS.put(FailureCode.TOOL_BROKEN, RecoveryAction.REPLAN);
        DEFAULT_ACTIONS.put(FailureCode.NO_PATH, RecoveryAction.REPLAN);
        DEFAULT_ACTIONS.put(FailureCode.OUT_OF_RANGE, RecoveryAction.REPLAN);

        // 대상 소실 → skip (plan의 다음 step으로)
        DEFAULT_ACTIONS.put(FailureCode.TARGET_GONE, RecoveryAction.SKIP);
        DEFAULT_ACTIONS.put(FailureCode.STALE_PLAN, RecoveryAction.SKIP);

        // 구조적 실패 → abort
        DEFAULT_ACTIONS.put(FailureCode.PROTECTED_BLOCK, RecoveryAction.ABORT);
        DEFAULT_ACTIONS.put(FailureCode.NO_RECIPE, RecoveryAction.ABORT);
        DEFAULT_ACTIONS.put(FailureCode.DIMENSION_MISMATCH, RecoveryAction.ABORT);
        DEFAULT_ACTIONS.put(FailureCode.LIFECYCLE_LOCKED, RecoveryAction.ABORT);
        DEFAULT_ACTIONS.put(FailureCode.EXCEPTION, RecoveryAction.ABORT);

        // 플레이어/외부 → skip
        DEFAULT_ACTIONS.put(FailureCode.CANCELLED, RecoveryAction.SKIP);
        DEFAULT_ACTIONS.put(FailureCode.THROTTLED, RecoveryAction.SKIP);

        // 검증 실패 → replan
        DEFAULT_ACTIONS.put(FailureCode.PRECONDITION_FAILED, RecoveryAction.REPLAN);
        DEFAULT_ACTIONS.put(FailureCode.POSTCONDITION_FAILED, RecoveryAction.REPLAN);
        DEFAULT_ACTIONS.put(FailureCode.VERIFICATION_FAILED, RecoveryAction.REPLAN);
        DEFAULT_ACTIONS.put(FailureCode.RECEIVER_NOT_CONFIRMED, RecoveryAction.REPLAN);
    }

    // 스킬별 retry 카운트 추적
    private final Map<String, Integer> retryCounters = new HashMap<>();

    /**
     * 실패에 대한 복구 액션을 결정한다.
     *
     * @param skillName 실패한 스킬 이름
     * @param failureCode 실패 코드
     * @return 복구 액션
     */
    public RecoveryAction decide(String skillName, FailureCode failureCode) {
        RecoveryAction base = DEFAULT_ACTIONS.getOrDefault(failureCode, RecoveryAction.ABORT);

        // RETRY인 경우 retry 횟수 확인
        if (base == RecoveryAction.RETRY) {
            int retries = retryCounters.getOrDefault(skillName, 0);
            if (retries >= MAX_RETRIES) {
                AiCompanionMod.LOGGER.info("[FailureRecovery] {} exceeded max retries ({}) for {}, escalating to REPLAN",
                        skillName, MAX_RETRIES, failureCode);
                clearRetries(skillName);
                return RecoveryAction.REPLAN;
            }
            retryCounters.put(skillName, retries + 1);
            AiCompanionMod.LOGGER.debug("[FailureRecovery] {} retry {}/{} for {}",
                    skillName, retries + 1, MAX_RETRIES, failureCode);
            return RecoveryAction.RETRY;
        }

        return base;
    }

    /** 스킬이 성공했을 때 retry 카운터를 초기화한다. */
    public void clearRetries(String skillName) {
        retryCounters.remove(skillName);
    }

    /** 모든 retry 카운터를 초기화한다. */
    public void clearAll() {
        retryCounters.clear();
    }

    /** 디버그용 상태 요약 */
    public String statusSummary() {
        return String.format("FailureRecoveryPolicy[tracking=%d skills]", retryCounters.size());
    }
}

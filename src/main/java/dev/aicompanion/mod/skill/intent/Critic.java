package dev.aicompanion.mod.skill.intent;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.ReplanReason;
import dev.aicompanion.mod.skill.SharedTruth;

import java.util.*;

/**
 * 이벤트 기반 meta-evaluator.
 * <p>
 * 진행 중인 목표가 아직 유효한지, 더 나은 대안이 있는지,
 * stuck/oscillation/반복 실패를 감지하고 판정한다.
 * <p>
 * <b>핵심 규칙:</b>
 * <ul>
 *   <li>Player direct input 앞단에서 동기식 full critic 금지</li>
 *   <li>Event-driven / completion-driven / periodic but decoupled</li>
 *   <li>Replan cooldown으로 너무 잦은 재계획 방지</li>
 * </ul>
 */
public final class Critic {

    private static final int STUCK_THRESHOLD_TICKS = 200;      // ~10초
    private static final int REPLAN_COOLDOWN_TICKS = 100;      // ~5초
    private static final int MAX_SAME_FAILURE_COUNT = 3;
    private static final int OSCILLATION_WINDOW = 6;

    private long lastReplanTick = -1000;
    private final Deque<String> recentGoalNames = new ArrayDeque<>();
    private final Map<String, Integer> failureCounts = new HashMap<>();
    private boolean enabled = true;

    // ── 이벤트 수신 메서드 (CompanionBrainV2 / SkillExecutorV2에서 호출) ──

    /**
     * 스킬 완료 이벤트.
     */
    public CriticVerdict onSkillCompleted(Intent currentGoal, String skillName, long tick) {
        if (!enabled || currentGoal == null) return CriticVerdict.continueAs("no goal");
        clearFailureCount(skillName);
        return CriticVerdict.continueAs("skill " + skillName + " completed");
    }

    /**
     * 스킬 실패 이벤트.
     */
    public CriticVerdict onSkillFailed(Intent currentGoal, String skillName,
                                       FailureCode failureCode, long tick) {
        if (!enabled || currentGoal == null) return CriticVerdict.continueAs("no goal");

        // 실패 카운트 증가
        int count = incrementFailureCount(skillName);

        // 같은 실패 반복 → abandon
        if (count >= MAX_SAME_FAILURE_COUNT) {
            AiCompanionMod.LOGGER.warn("[Critic] Repeated failure: {} failed {} times",
                    skillName, count);
            clearFailureCount(skillName);
            return CriticVerdict.abandon(
                    String.format("%s failed %d times (code: %s)", skillName, count, failureCode),
                    "repeated_failure");
        }

        // 구조적 실패 vs 일시 실패
        if (isStructuralFailure(failureCode)) {
            return CriticVerdict.abandon(
                    "structural failure: " + failureCode,
                    "structural_failure");
        }

        // 일시 실패 → replan (cooldown 확인)
        if (canReplan(tick)) {
            lastReplanTick = tick;
            return CriticVerdict.replan(
                    "transient failure: " + failureCode,
                    "transient_failure");
        }

        return CriticVerdict.continueAs("failure but replan on cooldown");
    }

    /**
     * Stuck 감지 이벤트 (SkillExecutorV2에서 stalled 감지 시).
     */
    public CriticVerdict onStuckDetected(Intent currentGoal, String skillName, long stalledTicks, long tick) {
        if (!enabled || currentGoal == null) return CriticVerdict.continueAs("no goal");

        if (stalledTicks > STUCK_THRESHOLD_TICKS * 2) {
            return CriticVerdict.abandon(
                    String.format("%s stuck for %d ticks", skillName, stalledTicks),
                    "severe_stuck");
        }

        if (canReplan(tick)) {
            lastReplanTick = tick;
            return CriticVerdict.replan(
                    String.format("%s stuck for %d ticks", skillName, stalledTicks),
                    "stuck");
        }

        return CriticVerdict.continueAs("stuck but replan on cooldown");
    }

    /**
     * 주기적 평가 (autonomy loop에서 호출, decoupled).
     */
    public CriticVerdict periodicEvaluate(Intent currentGoal, SharedTruth truth, long tick) {
        if (!enabled || currentGoal == null) return CriticVerdict.continueAs("no goal");

        // 1. Plan oscillation 감지
        if (detectOscillation()) {
            return CriticVerdict.abandon(
                    "goal oscillation detected",
                    "oscillation");
        }

        // 2. 목표가 아직 유효한지 (너무 오래됨)
        if (tick - currentGoal.createdTick() > 12000 && currentGoal.type() == IntentType.AUTONOMOUS) {
            // 10분 이상 된 자율 목표 → 재평가 권유
            if (canReplan(tick)) {
                lastReplanTick = tick;
                return CriticVerdict.replan(
                        "autonomous goal running too long (" + (tick - currentGoal.createdTick()) + " ticks)",
                        "long_running");
            }
        }

        // 3. Promise violation 조기 탐지 (TODO: MemoryFacade 연동 후 구현)

        // 4. Truth mismatch 감지 (TODO: TruthChecker 연동 후 구현)

        recordGoalName(currentGoal);
        return CriticVerdict.continueAs("periodic check passed");
    }

    /**
     * 위협 상승 이벤트.
     */
    public CriticVerdict onThreatEscalated(Intent currentGoal, String threatType,
                                           float threatLevel, long tick) {
        if (!enabled || currentGoal == null) return CriticVerdict.continueAs("no goal");

        // 현재 목표가 생존이 아니고 위협이 높으면 suspend
        if (currentGoal.type() != IntentType.SURVIVAL_REFLEX && threatLevel > 0.7f) {
            return CriticVerdict.suspend(
                    "high threat: " + threatType + " (level " + threatLevel + ")",
                    "threat_escalation");
        }

        return CriticVerdict.continueAs("threat within tolerance");
    }

    // ── 내부 로직 ────────────────────────────────────────────────────────

    private boolean isStructuralFailure(FailureCode code) {
        return code == FailureCode.DIMENSION_MISMATCH
                || code == FailureCode.LIFECYCLE_LOCKED
                || code == FailureCode.NO_RECIPE
                || code == FailureCode.PROTECTED_BLOCK;
    }

    private boolean canReplan(long tick) {
        return tick - lastReplanTick >= REPLAN_COOLDOWN_TICKS;
    }

    private int incrementFailureCount(String skillName) {
        return failureCounts.merge(skillName, 1, Integer::sum);
    }

    private void clearFailureCount(String skillName) {
        failureCounts.remove(skillName);
    }

    private void recordGoalName(Intent goal) {
        String name = goal.skillName() + ":" + goal.goalCategory();
        recentGoalNames.addLast(name);
        while (recentGoalNames.size() > OSCILLATION_WINDOW * 2) {
            recentGoalNames.removeFirst();
        }
    }

    private boolean detectOscillation() {
        if (recentGoalNames.size() < OSCILLATION_WINDOW) return false;
        // A-B-A-B 패턴 감지
        List<String> recent = new ArrayList<>(recentGoalNames);
        int last = recent.size() - 1;
        if (last >= 3) {
            String a = recent.get(last);
            String b = recent.get(last - 1);
            String c = recent.get(last - 2);
            String d = recent.get(last - 3);
            if (a == null || b == null || c == null || d == null) return false;
            return a.equals(c) && b.equals(d) && !a.equals(b);
        }
        return false;
    }

    // ── 상태 조회 ────────────────────────────────────────────────────────

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public String statusSummary() {
        return String.format("Critic[enabled=%s failureTracking=%d recentGoals=%d]",
                enabled, failureCounts.size(), recentGoalNames.size());
    }
}

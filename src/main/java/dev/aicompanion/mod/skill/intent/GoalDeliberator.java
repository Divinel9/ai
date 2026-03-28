package dev.aicompanion.mod.skill.intent;

import dev.aicompanion.mod.AiCompanionMod;

import java.util.*;

/**
 * 후보 intent 중 지금 실행할 목표를 선택하고 이유를 기록한다.
 * <p>
 * 핵심 규칙:
 * <ul>
 *   <li>Player hot path에서 강제 호출 금지</li>
 *   <li>Goal deliberation 없이도 기본 행동 가능 (fallback)</li>
 *   <li>장기 목표 유지 조건 / 중단 / 재개 / 대체 기준 관리</li>
 *   <li>Hysteresis: 목표를 너무 쉽게 갈아타지 않음</li>
 * </ul>
 */
public final class GoalDeliberator {

    private static final int MAX_GOAL_HISTORY = 30;
    private static final int REPEAT_SUPPRESSION_WINDOW = 5;
    private static final float MIN_IMPROVEMENT_THRESHOLD = 0.05f;

    private Intent currentGoal;
    private final Deque<GoalDecision> goalHistory = new ArrayDeque<>();
    private final Map<String, Integer> recentGoalCounts = new LinkedHashMap<>();
    private boolean enabled = true;

    /**
     * IntentArena의 선택 결과를 받아 최종 목표를 결정한다.
     */
    public GoalDecision deliberate(IntentSelectionResult arenaResult, long tick) {
        if (!enabled || !arenaResult.hasSelection()) {
            return new GoalDecision(currentGoal, "no change (arena empty or disabled)",
                    List.of(), Map.of(), tick);
        }

        Intent candidate = arenaResult.selected();
        Map<Intent, String> rejected = new LinkedHashMap<>(arenaResult.droppedWithReasons());
        String reason;

        // 1. 현재 목표가 없으면 그대로 수용
        if (currentGoal == null || currentGoal.isTerminal()) {
            reason = selectNew(candidate, tick);
            return buildDecision(candidate, reason, rejected, tick);
        }

        // 2. 같은 목표면 유지 (hysteresis)
        if (currentGoal.id().equals(candidate.id())) {
            reason = "maintaining current goal (same intent)";
            return buildDecision(currentGoal, reason, rejected, tick);
        }

        // 3. Player command는 항상 수용
        if (candidate.type() == IntentType.PLAYER_COMMAND) {
            reason = "player command overrides current goal";
            switchGoal(candidate, tick);
            return buildDecision(candidate, reason, rejected, tick);
        }

        // 4. Safety reflex는 항상 수용
        if (candidate.type() == IntentType.SURVIVAL_REFLEX) {
            reason = "safety reflex overrides current goal";
            switchGoal(candidate, tick);
            return buildDecision(candidate, reason, rejected, tick);
        }

        // 5. 점수 차이가 충분히 큰 경우만 교체 (hysteresis)
        float currentScore = currentGoal.score().aggregate();
        float candidateScore = candidate.score().aggregate();
        if (candidateScore - currentScore > MIN_IMPROVEMENT_THRESHOLD) {
            // 반복적 비생산 목표 억제
            if (isRepeatedUnproductive(candidate)) {
                reason = String.format("suppressed: %s repeated %d times recently",
                        candidate.skillName(), getRecentCount(candidate));
                rejected.put(candidate, reason);
                return buildDecision(currentGoal, "maintaining (candidate suppressed)", rejected, tick);
            }

            reason = String.format("better goal found: %.3f > %.3f + %.3f threshold",
                    candidateScore, currentScore, MIN_IMPROVEMENT_THRESHOLD);
            switchGoal(candidate, tick);
            return buildDecision(candidate, reason, rejected, tick);
        }

        // 6. 유지
        reason = String.format("maintaining current goal (improvement %.3f < %.3f threshold)",
                candidateScore - currentScore, MIN_IMPROVEMENT_THRESHOLD);
        return buildDecision(currentGoal, reason, rejected, tick);
    }

    /**
     * Critic의 판정을 받아 현재 목표를 조정한다.
     */
    public void applyCriticVerdict(CriticVerdict verdict, long tick) {
        if (currentGoal == null) return;

        switch (verdict.action()) {
            case CONTINUE -> {} // 변경 없음
            case REPLAN -> {
                AiCompanionMod.LOGGER.info("[GoalDeliberator] Critic says REPLAN: {}", verdict.reason());
                // 현재 목표 유지하되 재계획 요청은 상위에서 처리
            }
            case SUSPEND -> {
                currentGoal.suspend(tick, "critic: " + verdict.reason());
                currentGoal = null;
            }
            case ABANDON -> {
                currentGoal.drop(tick, "critic: " + verdict.reason());
                recordGoalSwitch(currentGoal);
                currentGoal = null;
            }
            case OVERRIDE -> {
                if (verdict.suggestedIntent() != null) {
                    switchGoal(verdict.suggestedIntent(), tick);
                }
            }
        }
    }

    // ── 내부 로직 ────────────────────────────────────────────────────────

    private String selectNew(Intent candidate, long tick) {
        currentGoal = candidate;
        candidate.select(tick);
        recordGoalSwitch(candidate);
        return "new goal selected (no current)";
    }

    private void switchGoal(Intent newGoal, long tick) {
        if (currentGoal != null && currentGoal.isActive()) {
            currentGoal.suspend(tick, "replaced by " + newGoal.description());
        }
        currentGoal = newGoal;
        newGoal.select(tick);
        recordGoalSwitch(newGoal);
    }

    private void recordGoalSwitch(Intent goal) {
        if (goal == null) return;
        String key = goal.skillName() + ":" + goal.goalCategory();
        recentGoalCounts.merge(key, 1, Integer::sum);
        // 오래된 기록 정리
        if (recentGoalCounts.size() > 50) {
            Iterator<String> it = recentGoalCounts.keySet().iterator();
            it.next();
            it.remove();
        }
    }

    private boolean isRepeatedUnproductive(Intent candidate) {
        return getRecentCount(candidate) >= REPEAT_SUPPRESSION_WINDOW;
    }

    private int getRecentCount(Intent candidate) {
        String key = candidate.skillName() + ":" + candidate.goalCategory();
        return recentGoalCounts.getOrDefault(key, 0);
    }

    private GoalDecision buildDecision(Intent selected, String reason,
                                       Map<Intent, String> rejected, long tick) {
        GoalDecision decision = new GoalDecision(selected, reason, List.of(), rejected, tick);
        goalHistory.addLast(decision);
        while (goalHistory.size() > MAX_GOAL_HISTORY) {
            goalHistory.removeFirst();
        }
        AiCompanionMod.LOGGER.debug("[GoalDeliberator] {} — {}", reason,
                selected != null ? selected : "NONE");
        return decision;
    }

    // ── 상태 조회 ────────────────────────────────────────────────────────

    public Intent currentGoal() { return currentGoal; }

    public List<GoalDecision> recentDecisions() { return List.copyOf(goalHistory); }

    public boolean isEnabled() { return enabled; }

    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    /** Player command 완료 후 호출 — suspended goal resume 시도 */
    public void onPlayerCommandCompleted(long tick) {
        // GoalDeliberator는 직접 resume하지 않음.
        // IntentArena.tryResumeSuspended()가 처리.
    }

    public String statusSummary() {
        return String.format("GoalDeliberator[goal=%s decisions=%d]",
                currentGoal != null ? currentGoal : "NONE", goalHistory.size());
    }
}

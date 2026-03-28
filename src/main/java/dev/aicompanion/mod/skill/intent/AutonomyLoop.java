package dev.aicompanion.mod.skill.intent;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.skill.SharedTruth;
import dev.aicompanion.mod.skill.intent.source.IntentSource;
import dev.aicompanion.mod.skill.intent.source.IntentSourceContext;

/**
 * 자율판단 루프.
 * CompanionBrainV2 tick에서 cadence 기반으로 호출된다.
 * <p>
 * 흐름:
 * <pre>
 * tickIfDue() →
 *   1. IntentSourceContext 생성
 *   2. IntentArena.evaluate() (4개 source 후보 수집 + 경쟁)
 *   3. GoalDeliberator.deliberate() (목표 선택 + 이유 기록)
 *   4. Critic.periodicEvaluate() (후행 평가)
 *   5. GoalDeliberator.applyCriticVerdict()
 *   6. 선택된 목표 → SkillExecutorV2 제출 (TODO: PlanCompiler 경유)
 * </pre>
 * <p>
 * <b>핵심 규칙:</b>
 * <ul>
 *   <li>Player hot path를 절대 block하지 않음</li>
 *   <li>에러 격리: autonomy 실패가 brain을 죽이지 않음</li>
 *   <li>cadence 기반 (매 tick 아닌 설정된 간격)</li>
 * </ul>
 */
public final class AutonomyLoop {

    private static final long WARN_DURATION_MS = 5;

    private final IntentArena arena;
    private final GoalDeliberator deliberator;
    private final Critic critic;

    private int cadenceTicks = 20; // 기본 1초 (20틱)
    private long lastTickTime = 0;
    private boolean enabled = true;

    // 이전 반환된 intent 추적 (같은 intent 반복 반환 방지)
    private String lastReturnedIntentId = null;
    private long lastReturnedIntentTick = -1;
    private static final long INTENT_STALL_TIMEOUT_TICKS = 200;

    // 성능 모니터링
    private long lastDurationNanos = 0;
    private long maxDurationNanos = 0;

    // 스폰 후 cold-start 스파이크 방지 (100틱 = 5초 워밍업)
    private static final int WARMUP_TICKS = 100;
    private long warmupUntilTick = -1; // 첫 tickIfDue 호출 시 설정됨

    public AutonomyLoop() {
        this.arena = new IntentArena();
        this.deliberator = new GoalDeliberator();
        this.critic = new Critic();
    }

    // ── Source 등록 ──────────────────────────────────────────────────────

    public void registerSource(IntentSource source) {
        arena.registerSource(source);
    }

    // ── 메인 tick (CompanionBrainV2에서 호출) ────────────────────────────

    /**
     * Cadence에 맞으면 자율판단 루프를 한 번 실행한다.
     * CompanionBrainV2.tick()에서 호출.
     *
     * @param context 현재 상태 컨텍스트
     * @param sharedTruth 현재 진실 스냅샷
     * @param tick 현재 월드 틱
     * @return 선택된 intent (없으면 null)
     */
    public Intent tickIfDue(IntentSourceContext context, SharedTruth sharedTruth, long tick) {
        if (!enabled) return null;
        // 스폰 직후 100틱(5초) 워밍업 — cold-start 43ms 스파이크 방지
        if (warmupUntilTick < 0) {
            // 첫 호출: 워밍업 종료 틱 설정
            warmupUntilTick = tick + WARMUP_TICKS;
            lastTickTime = tick;
            return null;
        }
        if (tick < warmupUntilTick) return null;
        if (tick - lastTickTime < cadenceTicks) return null;

        lastTickTime = tick;
        long startNanos = System.nanoTime();

        try {
            // 1. IntentArena 평가
            IntentSelectionResult arenaResult = arena.evaluate(context);

            // 2. GoalDeliberator 심의
            GoalDecision goalDecision = deliberator.deliberate(arenaResult, tick);

            // 3. Critic 주기적 평가
            CriticVerdict verdict = critic.periodicEvaluate(
                    deliberator.currentGoal(), sharedTruth, tick);

            // 4. Critic 판정 적용
            if (verdict.action() != CriticVerdict.Action.CONTINUE) {
                deliberator.applyCriticVerdict(verdict, tick);
            }

            // 5. Suspended intent resume 시도
            arena.tryResumeSuspended(tick);

            // 6. 현재 선택된 목표 반환 — 이미 반환된 동일 intent는 null 처리 (반복 dispatch 방지)
            Intent currentGoal = deliberator.currentGoal();

            long durationNanos = System.nanoTime() - startNanos;
            lastDurationNanos = durationNanos;
            maxDurationNanos = Math.max(maxDurationNanos, durationNanos);

            if (durationNanos > WARN_DURATION_MS * 1_000_000) {
                AiCompanionMod.LOGGER.warn("[AutonomyLoop] tick took {}ms (threshold {}ms)",
                        durationNanos / 1_000_000.0, WARN_DURATION_MS);
            }

            // 같은 intent가 이미 dispatch되었으면 null 반환 (caller가 중복 dispatch 하지 않도록)
            // 단, 200틱 이상 완료/실패 콜백이 오지 않으면 stall로 간주하고 해제
            if (lastReturnedIntentId != null
                    && lastReturnedIntentTick >= 0
                    && tick - lastReturnedIntentTick > INTENT_STALL_TIMEOUT_TICKS) {
                AiCompanionMod.LOGGER.warn("[AutonomyLoop] Intent stall detected after {}t, clearing: {}",
                        tick - lastReturnedIntentTick, lastReturnedIntentId);
                lastReturnedIntentId = null;
                lastReturnedIntentTick = -1;
            }
            if (currentGoal != null) {
                String goalId = currentGoal.id().toString();
                if (goalId.equals(lastReturnedIntentId)) {
                    return null;
                }
                lastReturnedIntentId = goalId;
                lastReturnedIntentTick = tick;
            }

            return currentGoal;

        } catch (Exception e) {
            // 에러 격리: autonomy 실패가 brain을 죽이지 않음
            AiCompanionMod.LOGGER.error("[AutonomyLoop] Error during tick: {}", e.getMessage(), e);
            return null;
        }
    }

    // ── 이벤트 전파 (CompanionBrainV2 / SkillExecutorV2에서 호출) ────────

    /** Player command가 도착함 — IntentArena에 즉시 삽입 */
    public void onPlayerCommand(Intent playerIntent) {
        arena.insertImmediate(playerIntent);
    }

    /** Safety reflex 발생 — IntentArena에 즉시 삽입 */
    public void onSafetyReflex(Intent safetyIntent) {
        arena.insertImmediate(safetyIntent);
    }

    /**
     * 피격 즉시 반응: cadence를 기다리지 않고 flee/defend intent를 즉시 삽입.
     * CompanionEntity.damage()에서 호출된다.
     */
    public void onDamageTaken(net.minecraft.entity.damage.DamageSource source, float amount) {
        if (!enabled) return;
        try {
            String attackerName = source.getAttacker() != null
                    ? source.getAttacker().getType().getName().getString()
                    : (source.getType() != null ? source.getType().msgId() : "unknown");

            // 피해량이 큰 경우 flee, 작은 경우 defend
            boolean shouldFlee = amount >= 6.0f; // 3 hearts 이상
            String skillName = shouldFlee ? "flee" : "defend";
            float urgency = Math.min(1.0f, amount / 20.0f + 0.3f);

            Intent damageIntent = Intent.builder(IntentType.SURVIVAL_REFLEX)
                    .skillName(skillName)
                    .description("피격 즉시 반응: " + attackerName + " (" + String.format("%.1f", amount) + " damage)")
                    .goalCategory(GoalCategory.SURVIVAL)
                    .priority(dev.aicompanion.mod.skill.ControlArbiter.Priority.SAFETY)
                    .score(IntentScore.safetyReflex(urgency, amount >= 6.0f ? 0.8f : 0.4f))
                    .threatType("damage_taken")
                    .threatLevel(urgency)
                    .createdTick(lastTickTime)
                    .expirationTick(lastTickTime + 100) // 5초
                    .build();

            arena.insertImmediate(damageIntent);
            AiCompanionMod.LOGGER.debug("[AutonomyLoop] Damage reflex pushed: {} from {} ({}dmg)",
                    skillName, attackerName, String.format("%.1f", amount));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[AutonomyLoop] onDamageTaken failed", e);
        }
    }

    /** 스킬 완료 */
    public void onSkillCompleted(String skillName, long tick) {
        Intent current = deliberator.currentGoal();
        CriticVerdict verdict = critic.onSkillCompleted(current, skillName, tick);
        if (current != null && verdict.action() != CriticVerdict.Action.CONTINUE) {
            deliberator.applyCriticVerdict(verdict, tick);
        }
        if (current != null) {
            arena.onIntentCompleted(current.id(), tick);
        }
        // 완료된 intent 추적 해제 — 다음 intent가 같은 이름이어도 dispatch 가능
        lastReturnedIntentId = null;
        lastReturnedIntentTick = -1;
    }

    /** 스킬 실패 */
    public void onSkillFailed(String skillName, dev.aicompanion.mod.skill.FailureCode failureCode, long tick) {
        Intent current = deliberator.currentGoal();
        CriticVerdict verdict = critic.onSkillFailed(current, skillName, failureCode, tick);
        if (current != null && verdict.action() != CriticVerdict.Action.CONTINUE) {
            deliberator.applyCriticVerdict(verdict, tick);
        }
        if (current != null && verdict.action() == CriticVerdict.Action.ABANDON) {
            arena.onIntentFailed(current.id(), tick, verdict.reason());
        }
        // 실패한 intent 추적 해제
        lastReturnedIntentId = null;
        lastReturnedIntentTick = -1;
    }

    /** Stuck 감지 */
    public void onStuckDetected(String skillName, long stalledTicks, long tick) {
        Intent current = deliberator.currentGoal();
        CriticVerdict verdict = critic.onStuckDetected(current, skillName, stalledTicks, tick);
        if (current != null && verdict.action() != CriticVerdict.Action.CONTINUE) {
            deliberator.applyCriticVerdict(verdict, tick);
        }
    }

    /** 위협 상승 */
    public void onThreatEscalated(String threatType, float threatLevel, long tick) {
        Intent current = deliberator.currentGoal();
        CriticVerdict verdict = critic.onThreatEscalated(current, threatType, threatLevel, tick);
        if (current != null && verdict.action() != CriticVerdict.Action.CONTINUE) {
            deliberator.applyCriticVerdict(verdict, tick);
        }
    }

    // ── 설정 ─────────────────────────────────────────────────────────────

    public void setCadenceTicks(int ticks) {
        this.cadenceTicks = Math.max(1, ticks);
    }

    public int cadenceTicks() { return cadenceTicks; }

    public boolean isEnabled() { return enabled; }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        arena.setEnabled(enabled);
        deliberator.setEnabled(enabled);
        critic.setEnabled(enabled);
    }

    // ── 상태 조회 ────────────────────────────────────────────────────────

    public IntentArena arena() { return arena; }
    public GoalDeliberator deliberator() { return deliberator; }
    public Critic critic() { return critic; }

    public String statusSummary() {
        return String.format("AutonomyLoop[enabled=%s cadence=%dticks lastDuration=%.1fms maxDuration=%.1fms] %s %s %s",
                enabled, cadenceTicks,
                lastDurationNanos / 1_000_000.0,
                maxDurationNanos / 1_000_000.0,
                arena.statusSummary(),
                deliberator.statusSummary(),
                critic.statusSummary());
    }
}

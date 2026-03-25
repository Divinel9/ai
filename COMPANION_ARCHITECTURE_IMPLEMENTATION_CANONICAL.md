# Companion Architecture Canonical -- Implementation Contract (v2.2)

이 문서는 반박 검토까지 반영한 **최종 구현 기준 문서**입니다.  
**이 문서만 구현 기준 단일 소스(source of truth)로 사용합니다.** 다른 초안/원문과 충돌하면 이 문서가 우선합니다.

## 0. 설계 판정

방향은 유지합니다.

- `CommandIntentRouter / TaskPlanner / DialogueGenerator` 분리
- `HotState / ColdContext` 분리
- `ControlArbiter` 기반 lane arbitration
- `LocalBehaviorTree`로 idle/reactive 로컬화
- `ObserverHub`로 관찰 통합
- `Developer HUD`와 `Lifecycle` 추가

하지만 아래 항목은 반드시 수정합니다.

1. `SkillExecutorV2`가 **유일한 실행 owner**여야 한다.
2. `ControlArbiter`는 **grant/release만** 담당한다.
3. `TaskPlanner`는 **PlanToken 기반으로 stale result를 폐기**해야 한다.
4. `SkillManifest` 검증은 **2단계 precondition 계층**을 쓴다. 기본은 `BasicPrecondition`, 컨텍스트가 필요할 때만 `ContextualPrecondition`을 쓴다.
5. `SkillResult`는 문자열이 아니라 **구조화된 failure code**를 가져야 한다.
6. `ObserverHub`는 observer별 **top-k + stagger schedule + budget**를 가져야 한다.
7. `scan_area`는 제거하지 않고 **명시적 정보 요청 전용(request-only) 스킬**로 유지한다. 수동 감지는 `ObserverHub`가 담당한다.
8. `Give/Drop/Return/Accept`는 **상대 수령 확인**이 성공 조건이다.
9. `Lifecycle`는 **runtime blackboard / active claims / queued plans / pending speech**까지 함께 정리해야 한다.
10. `SkillRegistry`가 **prompt, router, factory, HUD, manifest metadata**의 단일 소스여야 한다.
11. idle은 기본적으로 **LLM 미사용**이다. local LLM은 실험 플래그로만 허용한다.
12. 주기성 서브시스템은 `CompanionBrainV2`의 raw modulo gate가 아니라 **각 서브시스템 내부 cadence/offset scheduler**를 사용한다.

---

## 1. System Overview

```text
CompanionEntity.mobTick()
    -> CompanionBrainV2.tickServer()

CompanionBrainV2
    -> SafetySystem.validatePreTick()
    -> LifecycleManager.guardTick()
    -> RuntimeBlackboard.refreshHot()
    -> ObserverHub.tickBudgeted()
    -> SkillExecutorV2.tickAll()
    -> TaskPlanner.pollCompleted()
    -> LocalBehaviorTree.tickIfDue()
    -> DialogueGenerator.tickPendingSpeech()
    -> LifecycleManager.tickMaintenanceIfDue()
    -> SafetySystem.recordTickDuration()

Input path
    player chat/voice
        -> CommandIntentRouter.tryRoute()
            -> immediate execution (fast path) OR
        -> TaskPlanner.submit()

Execution path
    TaskPlanner / Router / BehaviorTree / Safety
        -> SkillExecutorV2.enqueueOrStart()
        -> ControlArbiter.tryAcquire()
        -> Skill.tick()
        -> SafetyPostCheck.validatePostAction()
        -> SkillExecutorV2.finalize()
        -> ReplanPolicy.evaluate()
```

### Non-negotiable runtime invariants

- 실행 책임자는 `SkillExecutorV2` 하나뿐입니다.
- `CompanionBrainV2`는 orchestration만 하고, 개별 skill을 직접 tick하지 않습니다.
- `ControlArbiter`는 lane 소유권 판단만 합니다. skill lifecycle을 소유하지 않습니다.
- `TaskPlanner`는 stale plan 결과를 적용하지 않습니다.
- 모든 skill 시작/완료/실패는 `SkillContext`와 `SkillResult`로 추적됩니다.
- 기본 precondition은 `BasicPrecondition`으로 ctx 없이 작성하고, ctx가 필요할 때만 `ContextualPrecondition`을 씁니다.
- 모든 prompt의 skill 목록은 `SkillRegistry.promptCatalog()`에서 자동 생성합니다.
- `scan_area`는 제거하지 않고 request-only skill로 유지합니다. 수동 감지는 `ObserverHub`가 담당합니다.
- `CommandIntentRouter`는 명백한 fast path만 처리합니다. 애매한 해석은 금지합니다.
- `DialogueGenerator`는 행동 결정을 하지 않습니다. speech queue만 담당합니다.
- `CompanionBrainV2`는 `worldTick % N == 0` 형태의 raw gating으로 주기 서브시스템을 호출하지 않습니다.

---

## 2. Core Runtime Contracts

### 2.1 Skill / SkillContext / SkillResult / SkillManifest

```java
package dev.aicompanion.mod.skill;

import com.google.gson.JsonObject;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface Skill {
    /** Called only by SkillExecutorV2. */
    SkillResult tick(CompanionEntity companion, SkillContext ctx);

    /** Immutable execution contract. */
    SkillManifest manifest();

    /** Cleanup on cancel/interrupt. Must be idempotent. */
    default void cancel(CompanionEntity companion, SkillContext ctx, FailureCode reason) {}
}

public record SkillContext(
    long planId,
    long commandSeq,
    SkillSource source,
    ControlArbiter.Priority priority,
    JsonObject args,

    UUID initiatorPlayerId,
    UUID targetEntityId,
    BlockPos targetPos,
    String targetDimension,

    String itemId,
    int itemCount,

    String structureId,
    Map<String, String> metadata
) {
    public boolean hasTargetPos() { return targetPos != null; }
    public boolean hasInitiator() { return initiatorPlayerId != null; }
}

public enum SkillSource {
    PLAYER_FAST_PATH,
    PLAYER_PLAN,
    REPLAN,
    REACTIVE,
    IDLE,
    SAFETY,
    LIFECYCLE
}

public record SkillResult(
    Status status,
    FailureCode failureCode,
    String summary,
    float progress,
    boolean replannable
) {
    public enum Status { RUNNING, SUCCESS, FAILED, INTERRUPTED }

    public static SkillResult running(float progress) {
        return new SkillResult(Status.RUNNING, null, null, progress, false);
    }

    public static SkillResult success(String summary) {
        return new SkillResult(Status.SUCCESS, null, summary, 1.0f, false);
    }

    public static SkillResult failed(FailureCode code, String summary, boolean replannable) {
        return new SkillResult(Status.FAILED, code, summary, 0.0f, replannable);
    }

    public static SkillResult interrupted(FailureCode code, String summary) {
        return new SkillResult(Status.INTERRUPTED, code, summary, 0.0f, false);
    }
}

public record SkillManifest(
    String name,
    EnumSet<ControlLane> controls,
    int timeoutTicks,
    InterruptPolicy interruptPolicy,
    List<Precondition> preconditions,
    List<Postcondition> postconditions,
    ProgressProbe progressProbe,
    List<FailureCode> knownFailures,
    boolean visibleInPrompt
) {
    public static Builder builder(String name) { return new Builder(name); }

    public static final class Builder {
        private final String name;
        private EnumSet<ControlLane> controls = EnumSet.noneOf(ControlLane.class);
        private int timeoutTicks = 1200;
        private InterruptPolicy interruptPolicy = InterruptPolicy.SAFE_CANCEL;
        private List<Precondition> preconditions = List.of();
        private List<Postcondition> postconditions = List.of();
        private ProgressProbe progressProbe = ProgressProbe.NONE;
        private List<FailureCode> knownFailures = List.of();
        private boolean visibleInPrompt = true;

        Builder(String name) { this.name = name; }

        public Builder controls(ControlLane... lanes) {
            this.controls = lanes.length == 0
                ? EnumSet.noneOf(ControlLane.class)
                : EnumSet.of(lanes[0], lanes);
            return this;
        }

        public Builder timeoutTicks(int t) { this.timeoutTicks = t; return this; }
        public Builder interruptPolicy(InterruptPolicy p) { this.interruptPolicy = p; return this; }
        public Builder preconditions(Precondition... p) { this.preconditions = List.of(p); return this; }
        public Builder postconditions(Postcondition... p) { this.postconditions = List.of(p); return this; }
        public Builder progressProbe(ProgressProbe p) { this.progressProbe = p; return this; }
        public Builder knownFailures(FailureCode... f) { this.knownFailures = List.of(f); return this; }
        public Builder visibleInPrompt(boolean v) { this.visibleInPrompt = v; return this; }

        public SkillManifest build() {
            return new SkillManifest(
                name, controls, timeoutTicks, interruptPolicy,
                preconditions, postconditions, progressProbe,
                knownFailures, visibleInPrompt
            );
        }
    }
}
```

### 2.2 Supporting types

```java
public enum ControlLane {
    MOVE, LOOK, HAND, CHAT, VOICE, EMOTE
}

public enum InterruptPolicy {
    SAFE_CANCEL,   // cancel at sub-step boundaries
    FORCE_CANCEL,  // immediate abort
    NO_INTERRUPT   // cannot be preempted until completion
}

public enum FailureCode {
    STUCK,
    NO_ITEM,
    TARGET_GONE,
    TARGET_TOO_FAR,
    NO_LINE_OF_SIGHT,
    PROTECTED_BLOCK,
    NO_PATH,
    OUT_OF_RANGE,
    INVENTORY_FULL,
    TOOL_BROKEN,
    NO_RECIPE,
    DIMENSION_MISMATCH,
    TIMEOUT,
    CANCELLED,
    EXCEPTION,
    PRECONDITION_FAILED,
    POSTCONDITION_FAILED,
    THROTTLED,
    BUSY,
    STALE_PLAN,
    RECEIVER_NOT_CONFIRMED,
    LIFECYCLE_LOCKED
}

public sealed interface Precondition permits BasicPrecondition, ContextualPrecondition {
    FailureCode check(CompanionEntity companion, SkillContext ctx);

    static BasicPrecondition hasItem(String itemId, int count) { ... }
    static BasicPrecondition hasFreeSlots(int count) { ... }
    static BasicPrecondition healthAbove(float fraction) { ... }
    static BasicPrecondition lifecycleReady() { ... }

    static ContextualPrecondition withinDistance(double blocks) { ... }
    static ContextualPrecondition sameDimension() { ... }
}

@FunctionalInterface
public non-sealed interface BasicPrecondition extends Precondition {
    FailureCode check(CompanionEntity companion);

    @Override
    default FailureCode check(CompanionEntity companion, SkillContext ctx) {
        return check(companion);
    }
}

@FunctionalInterface
public non-sealed interface ContextualPrecondition extends Precondition {
    @Override
    FailureCode check(CompanionEntity companion, SkillContext ctx);
}

@FunctionalInterface
public interface Postcondition {
    FailureCode verify(CompanionEntity companion, SkillContext ctx);

    Postcondition NONE = (c, ctx) -> null;
}

@FunctionalInterface
public interface ProgressProbe {
    float measure(CompanionEntity companion, SkillContext ctx);

    ProgressProbe NONE = (c, ctx) -> -1f;
}
```

### 2.3 Example manifests

```java
@Override
public SkillManifest manifest() {
    return SkillManifest.builder("follow")
        .controls(ControlLane.MOVE, ControlLane.LOOK)
        .timeoutTicks(Integer.MAX_VALUE)
        .interruptPolicy(InterruptPolicy.SAFE_CANCEL)
        .preconditions(
            Precondition.lifecycleReady()
        )
        .progressProbe((c, ctx) -> {
            var owner = c.getOwnerPlayer();
            if (owner == null) return 0f;
            double dist = c.distanceTo(owner);
            return dist <= 3.0 ? 1.0f : (float)Math.max(0.0, 1.0 - dist / 24.0);
        })
        .knownFailures(FailureCode.NO_PATH, FailureCode.STUCK, FailureCode.TARGET_GONE)
        .build();
}
```

```java
@Override
public SkillManifest manifest() {
    return SkillManifest.builder("mine_block")
        .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
        .timeoutTicks(2400)
        .interruptPolicy(InterruptPolicy.SAFE_CANCEL)
        .preconditions(
            Precondition.lifecycleReady(),
            Precondition.hasFreeSlots(1),
            Precondition.sameDimension()
        )
        .postconditions(
            (c, ctx) -> mined >= targetCount ? null : FailureCode.POSTCONDITION_FAILED
        )
        .progressProbe((c, ctx) -> targetCount <= 0 ? 0f : (float) mined / targetCount)
        .knownFailures(
            FailureCode.STUCK,
            FailureCode.NO_PATH,
            FailureCode.PROTECTED_BLOCK,
            FailureCode.TOOL_BROKEN,
            FailureCode.INVENTORY_FULL,
            FailureCode.TIMEOUT
        )
        .build();
}
```

**핵심 차이:** manifest 검증은 모두 같은 인터페이스로 돌리되, 기본은 `BasicPrecondition`으로 ctx 없이 작성하고 `sameDimension()`처럼 대상/인자 의존이 있을 때만 `ContextualPrecondition`을 씁니다.

---

## 3. SkillRegistry (Single Source of Truth)

문서 drift를 막기 위해 skill 이름은 한 곳에서만 관리합니다.

```java
package dev.aicompanion.mod.skill;

public interface SkillRegistry {
    /** Factory for runtime skill creation. */
    Skill create(String skillName, JsonObject args);

    /** Manifest metadata, aliases, prompt visibility, route hints. */
    SkillDescriptor descriptor(String skillName);

    /** Used by TaskPlanner prompt builder. */
    List<PromptSkillDescriptor> promptCatalog();

    /** Convenience helper for simple UIs/logging. */
    List<String> promptVisibleSkillNames();

    /** Used by CommandIntentRouter. */
    List<RouteDescriptor> fastPathRoutes();
}

public record SkillDescriptor(
    String name,
    boolean promptVisible,
    boolean routerEligible,
    boolean explicitRequestOnly,
    List<String> aliases,
    List<String> exampleArgs
) {}

public record PromptSkillDescriptor(
    String name,
    List<String> exampleArgs,
    boolean explicitRequestOnly
) {}
```

### Registry rules

- prompt skill 목록은 하드코딩 금지, `SkillRegistry.promptCatalog()`에서 생성합니다.
- `scan_area`는 prompt에 **남깁니다.** 단, `explicitRequestOnly=true`로 표시하고 **명시적 정보 요청에서만** 사용합니다.
- `give_item`, `return_item`, `drop_item`, `accept_item`, `emote`는 registry에 포함합니다.
- `say`는 speech skill로 유지하되, 행동 제어와 speech 제어를 혼동하지 않습니다.

### Request-only observation skill

- `scan_area`는 `ObserverHub`를 없애는 대체재가 아닙니다.
- `ObserverHub`는 수동 감지/요약 담당이고, `scan_area`는 **플레이어의 명시적 질문에 대한 보고용 스킬**입니다.
- `scan_area`는 가능하면 **최근 observer snapshot**을 재사용하고, 필요할 때만 **bounded burst scan**을 수행합니다.
- `scan_area`는 autonomous planning / generic replan의 기본 도구가 아닙니다.

---

## 4. ControlArbiter (Corrected)

`ControlArbiter`는 skill lifecycle을 소유하지 않습니다.  
오직 lane grant / release / snapshot만 담당합니다.

```java
package dev.aicompanion.mod.skill;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;

public final class ControlArbiter {

    public enum Priority {
        SAFETY(0),
        REACTIVE(1),
        PLAYER_CMD(2),
        TASK(3),
        IDLE(4),
        EMOTE(5);

        final int rank;
        Priority(int rank) { this.rank = rank; }
    }

    public record LaneClaim(UUID executionId, Skill skill, Priority priority, long startTick) {}

    private final EnumMap<ControlLane, LaneClaim> claims = new EnumMap<>(ControlLane.class);

    public boolean canAcquire(Skill skill, Priority priority) {
        for (ControlLane lane : skill.manifest().controls()) {
            LaneClaim existing = claims.get(lane);
            if (existing == null) continue;
            if (existing.skill() == skill) continue;

            if (existing.skill().manifest().interruptPolicy() == InterruptPolicy.NO_INTERRUPT) {
                return false;
            }
            if (existing.priority().rank <= priority.rank) {
                return false;
            }
        }
        return true;
    }

    /**
     * Returns the set of preempted executionIds when successful.
     * Empty result with success=false means caller must not start the skill.
     */
    public AcquireResult tryAcquire(UUID executionId, Skill skill, Priority priority, long currentTick) {
        if (!canAcquire(skill, priority)) {
            return AcquireResult.blocked();
        }

        EnumSet<ControlLane> needed = skill.manifest().controls();
        Set<UUID> preempted = new HashSet<>();

        for (ControlLane lane : needed) {
            LaneClaim existing = claims.get(lane);
            if (existing != null && existing.skill() != skill) {
                preempted.add(existing.executionId());
            }
        }

        for (ControlLane lane : needed) {
            claims.put(lane, new LaneClaim(executionId, skill, priority, currentTick));
        }
        return AcquireResult.acquired(preempted);
    }

    public void release(UUID executionId) {
        claims.entrySet().removeIf(e -> e.getValue().executionId().equals(executionId));
    }

    public Map<ControlLane, LaneClaim> snapshotClaims() {
        return Map.copyOf(claims);
    }

    public record AcquireResult(boolean success, Set<UUID> preemptedExecutionIds) {
        public static AcquireResult acquired(Set<UUID> preempted) {
            return new AcquireResult(true, Set.copyOf(preempted));
        }
        public static AcquireResult blocked() {
            return new AcquireResult(false, Set.of());
        }
    }
}
```

### Arbiter rules

- `NO_INTERRUPT`가 하나라도 걸려 있으면 acquire 실패입니다.
- 일부 lane만 빼앗기는 상황은 **항상 executor가 해석**합니다. arbiter는 취소를 직접 호출하지 않습니다.
- preemption은 `executionId` 단위로 반환하고, 실제 cancel은 `SkillExecutorV2`가 합니다.
- lane snapshot은 HUD / debug / diagnostics용입니다.

---

## 5. RuntimeBlackboard + State Model

장기 기억과 런타임 임시 상태를 분리합니다.

```java
package dev.aicompanion.mod.ai;

public final class RuntimeBlackboard {
    private long activePlanId = -1L;
    private long latestCommandSeq = 0L;

    private final Map<ResourceKey, Reservation> reservations = new HashMap<>();
    private final Map<String, Long> cooldownUntilTick = new HashMap<>();
    private final Map<String, ObservationBundle> observations = new HashMap<>();

    private String lastFailureCode = "NONE";
    private String lastFailureSummary = "";
    private String lastReplanReason = "NONE";
    private String lastSafetyRejection = "NONE";

    private boolean plannerInFlight;
    private long plannerStartedAtTick;
    private int plannerLatencyMs;

    private UUID activeOwnerPlayerId;
    private long lastSkillSuccessTick = -1L;
    private long lastIdleTransitionTick = -1L;

    public void onPlannerStart(long tick) { ... }
    public void onPlannerFinish(long tick, int latencyMs) { ... }
    public void recordFailure(FailureCode code, String summary) { ... }
    public void recordReplan(ReplanReason reason) { ... }

    public long nextCommandSeq() { return ++latestCommandSeq; }
}
```

### 5.1 HotState

```java
public record HotState(
    int x, int y, int z,
    String dimension,
    String dayPhase,
    String weather,
    String biome,

    int health, int maxHealth,
    int hunger,

    String currentSkill,
    float skillProgress,
    String lastFailureCode,
    String lastFailureSummary,

    int nearbyHostileCount,
    String nearestThreat,

    String inventorySummary,
    int freeSlots,
    int reservedSlots,
    int foodCount,

    String destination,
    String stuckPhase,
    int stuckTicks
) {
    public static HotState capture(
            CompanionEntity companion,
            RuntimeBlackboard bb,
            ObserverHub observerHub,
            SkillExecutorV2 executor) {
        ...
    }
}
```

### 5.2 ColdContext

```java
public record ColdContext(
    String personalityType,
    String emotionState,
    float emotionIntensity,

    float trustLevel,
    int interactionCount,
    String relationshipStage,

    List<String> recentMessages,
    String conversationTopic,

    List<String> relevantMemories,
    String playerPreferences,

    String lastPlanSummary,
    String habitPatterns
) {
    public static ColdContext capture(CompanionEntity companion) { ... }
}
```

### State rules

- `CommandIntentRouter`는 `ColdContext`를 절대 읽지 않습니다.
- `TaskPlanner`는 simple request에는 `HotState`만 사용합니다.
- `DialogueGenerator`만 항상 `ColdContext`를 쓸 수 있습니다.
- `RuntimeBlackboard`는 death / respawn / dimension reset 시 함께 초기화됩니다.

---

## 6. Input Path Separation

## 6.1 CommandIntentRouter (Fast path only)

명백한 명령만 처리합니다.

```java
package dev.aicompanion.mod.skill;

public final class CommandIntentRouter {

    public sealed interface RouteDecision permits ImmediateRoute, RejectRoute, FallbackRoute {}

    public record ImmediateRoute(
        String skillName,
        JsonObject args,
        String speechKey,
        ControlArbiter.Priority priority
    ) implements RouteDecision {}

    /** Explicit rejection: do NOT fall through to LLM. */
    public record RejectRoute(String reasonKey) implements RouteDecision {}

    /** Ambiguous or unsupported: planner may handle it. */
    public record FallbackRoute() implements RouteDecision {}

    public RouteDecision tryRoute(String message, CompanionEntity companion) {
        String normalized = normalize(message);

        // trivial direct commands
        if (isFollow(normalized)) return new ImmediateRoute("follow", json(), "follow.ack", ControlArbiter.Priority.PLAYER_CMD);
        if (isStay(normalized))   return new ImmediateRoute("stay",   json(), "stay.ack",   ControlArbiter.Priority.PLAYER_CMD);
        if (isStop(normalized))   return new RejectRoute("stop.requires_cancel");
        if (isGiveBack(normalized)) return new ImmediateRoute("return_item", parseArgs(normalized), "return.ack", ControlArbiter.Priority.PLAYER_CMD);
        if (isDrop(normalized))     return new ImmediateRoute("drop_item",   parseArgs(normalized), "drop.ack",   ControlArbiter.Priority.PLAYER_CMD);
        if (isScanQuery(normalized)) return new ImmediateRoute("scan_area",  parseScanArgs(normalized), "scan.ack", ControlArbiter.Priority.PLAYER_CMD);

        // parameterized but still deterministic
        if (isMinePrefix(normalized)) return new ImmediateRoute("mine_block", parseMineArgs(normalized), "mine.ack", ControlArbiter.Priority.PLAYER_CMD);

        return new FallbackRoute();
    }
}
```

### Router rules

- `stop/stay/cancel` 계열은 **arbiter acquire 실패 시 planner fallback 금지**입니다.
- `scan_area`는 명시적 정보 요청일 때만 fast path 또는 planner candidate가 됩니다.
- router는 단순 phrase mapping만 합니다. 추론/NLU를 하지 않습니다.
- `RegistryLexicon`과 `SkillRegistry`를 사용해 deterministic parsing만 수행합니다.

---

## 6.2 TaskPlanner (PlanToken + stale protection)

```java
package dev.aicompanion.mod.skill;

public final class TaskPlanner {

    public record PlanToken(long seq, UUID playerId, SkillSource source) {}

    public record SkillSpec(String skillName, JsonObject args) {}

    public record Plan(
        long planId,
        PlanToken token,
        List<SkillSpec> steps,
        String speech,
        ReplanPolicy policy
    ) {}

    private final LlmClient llmClient;
    private final SkillRegistry skillRegistry;
    private final DialogueGenerator dialogueGenerator;
    private final RuntimeBlackboard runtimeBlackboard;

    private CompletableFuture<Plan> pendingPlan;
    private PlanToken pendingToken;

    public void submit(CompanionEntity companion, UUID playerId, String playerMessage, SkillSource source) {
        PlanToken token = new PlanToken(runtimeBlackboard.nextCommandSeq(), playerId, source);

        if (pendingPlan != null && !pendingPlan.isDone()) {
            if (source == SkillSource.PLAYER_PLAN) {
                pendingPlan.cancel(true);
            } else {
                return;
            }
        }

        pendingToken = token;
        runtimeBlackboard.onPlannerStart(companion.getWorld().getTime());

        HotState hot = HotState.capture(companion, runtimeBlackboard, companion.getBrain().observerHub(), companion.getBrain().skillExecutor());
        ColdContext cold = needsCold(playerMessage) ? ColdContext.capture(companion) : null;

        String systemPrompt = buildSystemPrompt(skillRegistry.promptCatalog(), classifyIntent(playerMessage));
        String userContent = buildUserContent(hot, cold, playerMessage);

        pendingPlan = llmClient.requestAsync(systemPrompt, userContent)
            .thenApply(raw -> parseAndValidate(raw, token, companion));
    }

    public void pollCompleted(CompanionEntity companion, SkillExecutorV2 executor) {
        if (pendingPlan == null || !pendingPlan.isDone()) return;

        try {
            Plan plan = pendingPlan.join();
            pendingPlan = null;

            if (!plan.token().equals(pendingToken)) {
                return; // stale plan result
            }

            executor.acceptPlan(companion, plan);
            if (plan.speech() != null && !plan.speech().isBlank()) {
                dialogueGenerator.enqueueSpeech(plan.speech(), companion);
            }
        } catch (CancellationException ignored) {
            pendingPlan = null;
        } catch (Exception e) {
            pendingPlan = null;
            runtimeBlackboard.recordFailure(FailureCode.EXCEPTION, "planner:" + e.getClass().getSimpleName());
        } finally {
            runtimeBlackboard.onPlannerFinish(companion.getWorld().getTime(), measureLatencyMs());
        }
    }

    public void submitReplan(CompanionEntity companion, SkillExecution finishedExecution, ReplanReason reason) {
        if (!finishedExecution.result().replannable()) return;
        if (!finishedExecution.originPlanId().isPresent()) return;

        String reasonPayload = buildReplanPayload(finishedExecution, reason);
        submit(companion, finishedExecution.initiatorPlayerId().orElse(null), reasonPayload, SkillSource.REPLAN);
    }
}
```

### Planner rules

- `pendingPlan` 1개만 유지하되, 최신 `PlanToken`만 유효합니다.
- `player command`가 새로 오면 이전 `player plan`은 취소합니다.
- `interrupt / stop / cancel` fast-path 실패를 planner에 넘기지 않습니다.
- planner는 `SkillManifest`를 직접 보지 않고, `SkillRegistry.promptCatalog()`가 준 prompt metadata만 봅니다.
- `scan_area`는 **현재 요청이 정보성(informational)**일 때만 유효합니다. 일반 task decomposition / autonomous replan에서는 기본 선택지로 쓰지 않습니다.
- response parsing 후 **skill existence / args schema / promptVisible / explicitRequestOnly 제약**을 검증합니다.

### LLM JSON schema

```json
{
  "plan_id": 0,
  "steps": [
    {"skill": "craft", "args": {"item": "iron_pickaxe", "count": 1}}
  ],
  "speech": "알겠어."
}
```

단일 step도 동일한 `steps[]` 형식을 사용합니다.  
과거의 `{skill, args}` 단일형은 더 이상 허용하지 않습니다.

---

## 6.3 DialogueGenerator (speech queue)

`speech`는 생성만 하고 버리면 안 됩니다. 항상 queue를 거칩니다.

```java
package dev.aicompanion.mod.dialogue;

public final class DialogueGenerator {

    private final Queue<SpeechEnvelope> pending = new ArrayDeque<>();
    private final VoiceBus voiceBus;

    public void enqueueAck(String speechKey, CompanionEntity companion) {
        pending.add(SpeechEnvelope.template(speechKey, companion.getUuid()));
    }

    public void enqueueSpeech(String text, CompanionEntity companion) {
        pending.add(SpeechEnvelope.direct(text, companion.getUuid()));
    }

    public CompletableFuture<Void> enqueueGeneratedAsync(String context, CompanionEntity companion) {
        ColdContext cold = ColdContext.capture(companion);
        return llmClient.requestAsync(buildSystemPrompt(), buildUserContent(context, cold))
            .thenAccept(text -> enqueueSpeech(text, companion));
    }

    public void tickPendingSpeech(CompanionEntity companion) {
        SpeechEnvelope next = pending.poll();
        if (next == null) return;

        if (next.hasChat()) {
            companion.sendChat(next.chatText());
        }
        if (next.hasVoice()) {
            voiceBus.enqueue(next);
        }
    }
}

public record SpeechEnvelope(
    String chatText,
    String ttsText,
    String emotionHint,
    boolean chat,
    boolean voice
) {
    static SpeechEnvelope template(String key, UUID speakerId) { ... }
    static SpeechEnvelope direct(String text, UUID speakerId) { ... }
}
```

### Voice integration

기존 `RoutedVoiceSystem`, STT/TTS는 트리에 포함합니다.

- STT는 input front-end입니다.
- TTS는 `DialogueGenerator -> VoiceBus -> RoutedVoiceSystem` 경로만 사용합니다.
- `VOICE` lane은 arbiter에 남기되, speech queue가 executor와 분리되어도 괜찮습니다.
- 음성은 행동을 block하지 않습니다.

---

## 7. SkillExecutorV2 (Sole execution owner)

가장 중요한 수정입니다.

```java
package dev.aicompanion.mod.skill;

public final class SkillExecutorV2 {

    public record SkillExecution(
        UUID executionId,
        long startedAtTick,
        Skill skill,
        SkillContext context,
        ControlArbiter.Priority priority,
        long elapsedTicks,
        float lastProgress,
        int stalledTicks,
        SkillResult result
    ) {
        public OptionalLong originPlanId() { return context.planId() >= 0 ? OptionalLong.of(context.planId()) : OptionalLong.empty(); }
        public Optional<UUID> initiatorPlayerId() { return Optional.ofNullable(context.initiatorPlayerId()); }
    }

    private final Map<UUID, SkillExecution> active = new LinkedHashMap<>();
    private final Deque<QueuedExecution> pendingQueue = new ArrayDeque<>();

    private final ControlArbiter arbiter;
    private final SafetyPostCheck safetyPostCheck;
    private final ReplanPolicy replanPolicy;
    private final RuntimeBlackboard runtimeBlackboard;

    public StartDecision enqueueOrStart(
            CompanionEntity companion,
            Skill skill,
            SkillContext ctx,
            ControlArbiter.Priority priority) {

        FailureCode preconditionFailure = checkPreconditions(companion, skill, ctx);
        if (preconditionFailure != null) {
            return StartDecision.rejected(preconditionFailure);
        }

        UUID executionId = UUID.randomUUID();
        var acquire = arbiter.tryAcquire(executionId, skill, priority, companion.getWorld().getTime());
        if (!acquire.success()) {
            return StartDecision.blocked();
        }

        // preempted executions are cancelled here, not in arbiter
        for (UUID victimId : acquire.preemptedExecutionIds()) {
            interruptExecution(companion, victimId, FailureCode.CANCELLED, "preempted");
        }

        SkillExecution execution = new SkillExecution(
            executionId, companion.getWorld().getTime(), skill, ctx, priority,
            0L, 0f, 0, null
        );
        active.put(executionId, execution);
        return StartDecision.started(executionId);
    }

    public void acceptPlan(CompanionEntity companion, TaskPlanner.Plan plan) {
        long stepIndex = 0;
        for (TaskPlanner.SkillSpec spec : plan.steps()) {
            Skill skill = skillRegistry.create(spec.skillName(), spec.args());

            SkillContext ctx = skillContextFromPlan(plan, spec, stepIndex++);
            pendingQueue.addLast(new QueuedExecution(skill, ctx, ControlArbiter.Priority.TASK));
        }
    }

    public void tickAll(CompanionEntity companion) {
        long worldTick = companion.getWorld().getTime();

        // 1. Tick active executions
        for (UUID executionId : List.copyOf(active.keySet())) {
            SkillExecution current = active.get(executionId);
            if (current == null) continue;

            SkillResult raw;
            try {
                raw = current.skill().tick(companion, current.context());
            } catch (Throwable t) {
                raw = SkillResult.failed(FailureCode.EXCEPTION, t.getClass().getSimpleName(), true);
            }

            SkillResult checked = safetyPostCheck.validatePostAction(companion, current.skill(), current.context(), raw);
            SkillExecution updated = updateProgressAndTimeout(companion, current, checked, worldTick);
            active.put(executionId, updated);

            if (checked.status() == SkillResult.Status.RUNNING) {
                continue;
            }

            finalizeExecution(companion, updated);
        }

        // 2. Try pending queue
        drainQueue(companion);
    }

    private void finalizeExecution(CompanionEntity companion, SkillExecution execution) {
        active.remove(execution.executionId());
        arbiter.release(execution.executionId());
        safetyPostCheck.finalizeResult(companion, execution.skill(), execution.context(), execution.result());

        runtimeBlackboard.recordFailure(execution.result().failureCode(), execution.result().summary());

        ReplanReason reason = replanPolicy.classify(execution);
        if (reason != null && replanPolicy.shouldReplan(execution, reason, companion.getWorld().getTime())) {
            companion.getBrain().taskPlanner().submitReplan(companion, execution, reason);
        }
    }

    public void interruptExecution(
            CompanionEntity companion,
            UUID executionId,
            FailureCode reason,
            String summary) {
        SkillExecution execution = active.remove(executionId);
        if (execution == null) return;

        execution.skill().cancel(companion, execution.context(), reason);
        arbiter.release(executionId);
        SkillResult interrupted = SkillResult.interrupted(reason, summary);
        finalizeExecution(companion, new SkillExecution(
            execution.executionId(),
            execution.startedAtTick(),
            execution.skill(),
            execution.context(),
            execution.priority(),
            execution.elapsedTicks(),
            execution.lastProgress(),
            execution.stalledTicks(),
            interrupted
        ));
    }

    public Map<UUID, SkillExecution> activeExecutions() {
        return Map.copyOf(active);
    }
}
```

### Executor rules

- active skill map, timeout, progress, stall detection, queue, finalize, replan trigger는 전부 executor가 담당합니다.
- `CompanionBrainV2`는 `skill.tick()`을 직접 호출하지 않습니다.
- `ControlArbiter.activeSkills()` 같은 API는 두지 않습니다.
- pending queue는 `(skill, ctx, priority)` 단위로 저장하고, drain 시 precondition을 재검증합니다.

---

## 8. Give / Return / Drop / Accept (Correct transfer semantics)

`give_item` 하나로는 부족합니다. 아래 다섯 개를 분리합니다.

- `give_item`
- `return_item`
- `drop_item`
- `give_all_of_type`
- `accept_item`

### Transfer contract

```java
public record TransferReceipt(
    UUID giverId,
    UUID receiverId,
    String itemId,
    int countRequested,
    int countTransferred,
    boolean receiverConfirmed,
    long tick
) {
    public boolean success() {
        return countTransferred > 0 && receiverConfirmed;
    }
}
```

### GiveItemSkill

```java
public final class GiveItemSkill implements Skill {

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("give_item")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(200)
            .interruptPolicy(InterruptPolicy.SAFE_CANCEL)
            .preconditions(
                Precondition.lifecycleReady(),
                Precondition.hasItem(itemId, count)
            )
            .postconditions(
                (c, ctx) -> lastReceipt != null && lastReceipt.success()
                    ? null : FailureCode.RECEIVER_NOT_CONFIRMED
            )
            .knownFailures(
                FailureCode.NO_ITEM,
                FailureCode.TARGET_GONE,
                FailureCode.TARGET_TOO_FAR,
                FailureCode.NO_LINE_OF_SIGHT,
                FailureCode.RECEIVER_NOT_CONFIRMED
            )
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        // phase 0: approach target
        // phase 1: face target
        // phase 2: handoff / item entity / pickup trace
        // phase 3: wait receiver confirmation
        ...
    }
}
```

### Transfer success rules

성공으로 인정되는 경우는 아래 중 하나입니다.

1. 상대 인벤토리 delta 확인
2. `AcceptItemSkill`에서 explicit handoff ack
3. spawned item entity의 pickup trace가 수신자와 매칭

**내 인벤토리 감소만으로는 성공 처리 금지**

### 8.4 `scan_area` (request-only informational skill)

```java
public final class ScanAreaSkill implements Skill {
    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("scan_area")
            .controls(ControlLane.LOOK, ControlLane.CHAT)
            .timeoutTicks(80)
            .interruptPolicy(InterruptPolicy.SAFE_CANCEL)
            .preconditions(
                Precondition.lifecycleReady()
            )
            .knownFailures(FailureCode.THROTTLED, FailureCode.TIMEOUT)
            .build();
    }

    // Prefer fresh observer snapshot; fall back to bounded burst scan only when needed.
}
```

### `scan_area` rules

- 목적은 **플레이어 질문에 대한 주변 보고**입니다.
- 기본 동작은 `ObserverHub` snapshot 요약입니다.
- snapshot이 오래됐거나 질의 범주가 부족할 때만 **bounded burst scan**을 수행합니다.
- `scan_area`는 일반 채집/전투/건축 계획의 센서 대체재가 아닙니다.
- “즉시 전체 월드 스캔”은 금지합니다. 틱 예산을 보호해야 합니다.

---

## 9. CompanionLifecycleManager (Corrected)

### 9.1 Lifecycle states

```java
public enum LifecycleState {
    NORMAL,
    DOWNED,
    RESPAWNING,
    RECOVERING
}
```

- `ALIVE`와 `READY`를 동시에 두지 않습니다.
- 사망 판정은 예측 계산이 아니라 authoritative death hook로 받습니다.

### 9.2 Lifecycle manager

```java
package dev.aicompanion.mod.entity;

public final class CompanionLifecycleManager {

    private LifecycleState state = LifecycleState.NORMAL;
    private long stateEntryTick;
    private long nextMaintenanceTick;

    public boolean canRunSkills() {
        return state == LifecycleState.NORMAL || state == LifecycleState.RECOVERING;
    }

    public void onDeathConfirmed(CompanionEntity companion, DamageSource source) {
        transitionTo(LifecycleState.DOWNED, companion);
        createDataChipSnapshot(companion, source);
        clearRuntime(companion);
    }

    public void onDataChipUsed(CompanionEntity newEntity, DataChipItem chip) {
        transitionTo(LifecycleState.RESPAWNING, newEntity);
        restorePersistentState(newEntity, chip);
        clearRuntime(newEntity);
        transitionTo(LifecycleState.RECOVERING, newEntity);
    }

    public void tickMaintenanceIfDue(CompanionEntity companion) {
        long worldTick = companion.getWorld().getTime();
        if (worldTick < nextMaintenanceTick) return;
        nextMaintenanceTick = worldTick + 20 + deterministicJitter(companion.getUuid());

        long elapsed = worldTick - stateEntryTick;
        if (state == LifecycleState.RECOVERING && elapsed > 200) {
            transitionTo(LifecycleState.NORMAL, companion);
        }
    }

    private void clearRuntime(CompanionEntity companion) {
        var brain = companion.getBrain();
        brain.skillExecutor().cancelAll(companion, FailureCode.LIFECYCLE_LOCKED, "lifecycle_reset");
        brain.controlArbiter().clearAll();
        brain.taskPlanner().cancelPending();
        brain.dialogueGenerator().clearPending();
        brain.runtimeBlackboard().resetTransient();
        brain.observerHub().clearTransient();
    }
}
```

### Lifecycle rules

- death/respawn 시 persistent state와 runtime state를 따로 다룹니다.
- `MemorySystem / Relationship / Personality`는 복원 대상입니다.
- active plan / lane claim / pending speech / pending queue / observer cache는 초기화 대상입니다.
- lifecycle maintenance도 `CompanionBrainV2` raw modulo가 아니라 manager 내부 cadence로 돌립니다.

---

## 10. ObserverHub (top-k + stagger + budget)

기존 `Map<String, ObservationResult>`는 너무 거칩니다.  
observer마다 결과 1개만 저장하면 world understanding이 깨집니다.

```java
package dev.aicompanion.mod.observation;

public interface EnvironmentObserver {
    String id();
    int intervalTicks();
    int topK();
    int budgetMicros();
    List<ObservationResult> observe(CompanionEntity companion);
}

public record ObservationResult(
    String type,
    String description,
    int priority,
    BlockPos location
) {}

public record ObservationBundle(
    String observerId,
    long producedAtTick,
    List<ObservationResult> results
) {}

public final class ObserverHub {

    private static final class ObserverSlot {
        final EnvironmentObserver observer;
        long nextRunTick;
        ObservationBundle latest;

        ObserverSlot(EnvironmentObserver observer, long offset) {
            this.observer = observer;
            this.nextRunTick = offset;
        }
    }

    private final List<ObserverSlot> slots = new ArrayList<>();

    public void tickBudgeted(CompanionEntity companion, long worldTick, int frameBudgetMicros) {
        int consumed = 0;
        for (ObserverSlot slot : slots) {
            if (worldTick < slot.nextRunTick) continue;
            if (consumed >= frameBudgetMicros) break;

            long start = System.nanoTime();
            List<ObservationResult> results = slot.observer.observe(companion);
            long elapsedMicros = (System.nanoTime() - start) / 1000L;

            consumed += (int) elapsedMicros;
            slot.latest = new ObservationBundle(
                slot.observer.id(),
                worldTick,
                results.stream()
                    .sorted(Comparator.comparingInt(ObservationResult::priority).reversed())
                    .limit(slot.observer.topK())
                    .toList()
            );
            slot.nextRunTick = worldTick + slot.observer.intervalTicks();
        }
    }

    public List<ObservationResult> getTopThreats(int k) { ... }
    public List<ObservationResult> getTopResources(int k) { ... }
    public void clearTransient() { ... }
}
```

### Observer rules

- `worldTick % interval == 0` 방식 금지
- observer마다 서로 다른 initial offset 부여
- `ThreatObserver / ResourceObserver / StructureObserver / AnimalObserver / LightObserver / PortalObserver`
- HotState에는 observer raw dump를 직접 넣지 않고 요약만 넣습니다.

---

## 11. LocalBehaviorTree (cooldown + groups + cadence scheduler)

`first match wins` 단일 리스트는 starvation을 만들기 쉽습니다.  
reactive / comfort / curiosity / cosmetic으로 그룹을 나누고, 주기 평가는 tree 내부 cadence scheduler로 제어합니다.

```java
package dev.aicompanion.mod.ai;

public final class LocalBehaviorTree {

    public interface BehaviorNode {
        String id();
        BehaviorGroup group();
        ControlArbiter.Priority priority();

        boolean shouldActivate(
            CompanionEntity companion,
            HotState state,
            RuntimeBlackboard bb,
            ObserverHub observers
        );

        Skill createSkill(CompanionEntity companion, RuntimeBlackboard bb);

        long cooldownTicks();
        boolean suppressIfPlayerTaskActive();
    }

    public enum BehaviorGroup {
        REACTIVE,
        COMFORT,
        CURIOSITY,
        COSMETIC
    }

    private final Map<String, Long> lastRunTick = new HashMap<>();
    private long nextEvaluationTick = 0L;
    private final int cadenceTicks = 10;

    public void tickIfDue(
            CompanionEntity companion,
            HotState state,
            RuntimeBlackboard bb,
            ObserverHub observers,
            SkillExecutorV2 executor) {

        long worldTick = companion.getWorld().getTime();
        if (worldTick < nextEvaluationTick) return;
        nextEvaluationTick = worldTick + cadenceTicks + deterministicJitter(companion.getUuid());

        for (BehaviorGroup group : List.of(
                BehaviorGroup.REACTIVE,
                BehaviorGroup.COMFORT,
                BehaviorGroup.CURIOSITY,
                BehaviorGroup.COSMETIC)) {

            for (BehaviorNode node : nodesFor(group)) {
                if (isOnCooldown(node, companion.getWorld().getTime())) continue;
                if (node.suppressIfPlayerTaskActive() && executor.hasPlayerOwnedTask()) continue;
                if (!node.shouldActivate(companion, state, bb, observers)) continue;

                Skill skill = node.createSkill(companion, bb);
                SkillContext ctx = BehaviorContexts.idle(companion, node.id());

                StartDecision decision = executor.enqueueOrStart(
                    companion, skill, ctx, node.priority());

                if (decision.started()) {
                    lastRunTick.put(node.id(), companion.getWorld().getTime());
                    return;
                }
            }
        }
    }
}
```

### Local behavior scheduling rules

- `CompanionBrainV2`는 `worldTick % 10 == 0`으로 behavior tree를 호출하지 않습니다.
- tree 내부가 `nextEvaluationTick`과 companion별 jitter로 cadence를 제어합니다.
- periodic subsystem cadence는 observer와 같은 철학으로 **분산(offset/jitter)** 됩니다.

### Baseline behavior set

- `EatWhenHungry`
- `FleeFromDanger`
- `StepAside`
- `LookAtOwner`
- `WanderHomeRadius`
- `SitNearCampfire`
- `ShelterFromRain`
- `InspectInterestingBlock`
- `AdmireAnimal`
- `LightNearbyDarkSpot`
- `MorningGreet` -> `CHAT` or `VOICE+CHAT`, not pure `EMOTE`
- `CelebrateSuccess`
- `Nod`
- `ShakeHead`
- `Wave`
- `EmoteSkill(type)`

### Local idle rules

- 기본 idle/reactive는 LLM 미사용
- local LLM idle은 feature flag `enableExperimentalIdleLlm`일 때만 사용
- experimental idle은 `COSMETIC` 그룹 이후, no-op fallback일 때만 허용

---

## 12. ReplanPolicy (structured)

문자열 `summary.contains("timeout")`로 분류하지 않습니다.

```java
package dev.aicompanion.mod.skill;

public enum ReplanReason {
    COMPLETED_STEP,
    STUCK,
    RESOURCE_MISSING,
    PLAYER_INTERRUPTED,
    THREAT_ESCALATED,
    TARGET_INVALIDATED,
    TIMEOUT,
    POSTCONDITION_FAILED
}

public record ReplanKey(
    long originPlanId,
    String skillName,
    String normalizedArgs,
    FailureCode failureCode
) {}

public final class ReplanPolicy {
    private final Map<ReplanReason, Long> lastTickByReason = new EnumMap<>(ReplanReason.class);
    private final Map<ReplanKey, Integer> repeatCount = new HashMap<>();

    public ReplanReason classify(SkillExecutorV2.SkillExecution execution) {
        SkillResult result = execution.result();
        if (result == null) return null;

        return switch (result.status()) {
            case SUCCESS -> ReplanReason.COMPLETED_STEP;
            case INTERRUPTED -> ReplanReason.PLAYER_INTERRUPTED;
            case FAILED -> switch (result.failureCode()) {
                case TIMEOUT -> ReplanReason.TIMEOUT;
                case NO_ITEM, NO_RECIPE, INVENTORY_FULL -> ReplanReason.RESOURCE_MISSING;
                case TARGET_GONE, TARGET_TOO_FAR -> ReplanReason.TARGET_INVALIDATED;
                case POSTCONDITION_FAILED, RECEIVER_NOT_CONFIRMED -> ReplanReason.POSTCONDITION_FAILED;
                case STUCK, NO_PATH -> ReplanReason.STUCK;
                default -> null;
            };
            case RUNNING -> null;
        };
    }

    public boolean shouldReplan(
            SkillExecutorV2.SkillExecution execution,
            ReplanReason reason,
            long currentTick) {
        ...
    }
}
```

### Replan rules

- repeat suppression은 `skillName` 단독 기준 금지
- `(planId, step, normalizedArgs, failureCode)` 기준으로 suppress
- player interrupt는 항상 허용
- idle/reactive skill 실패는 기본적으로 replan하지 않음

---

## 13. Safety Post-Check

```java
package dev.aicompanion.mod.ai;

public final class SafetyPostCheck {

    public SkillResult validatePostAction(
            CompanionEntity companion,
            Skill skill,
            SkillContext ctx,
            SkillResult result) {

        if (result.status() == SkillResult.Status.RUNNING) {
            if (isOutOfBounds(companion)) {
                skill.cancel(companion, ctx, FailureCode.OUT_OF_RANGE);
                return SkillResult.failed(FailureCode.OUT_OF_RANGE, "out_of_bounds", true);
            }

            if (antiGriefViolation(companion)) {
                skill.cancel(companion, ctx, FailureCode.PROTECTED_BLOCK);
                return SkillResult.failed(FailureCode.PROTECTED_BLOCK, "protected_block", true);
            }
        }

        if (tickBudgetExceeded()) {
            companion.getBrain().runtimeBlackboard().recordFailure(FailureCode.THROTTLED, "tick_budget");
        }

        return result;
    }

    public void finalizeResult(
            CompanionEntity companion,
            Skill skill,
            SkillContext ctx,
            SkillResult result) {

        String summary = skill.manifest().name() + ":" + result.status()
            + ":" + String.valueOf(result.failureCode())
            + ":" + String.valueOf(result.summary());

        companion.getMemorySystem().record(
            MemoryEventType.ACTION_OUTCOME,
            summary,
            result.status() == SkillResult.Status.SUCCESS ? 3 : 5,
            companion.getWorld().getTime(),
            companion.getBlockPos()
        );

        if (result.failureCode() == FailureCode.PROTECTED_BLOCK) {
            companion.getBrain().getSafetySystem().getRollbackSystem()
                .markForRollback(companion.getBlockPos());
        }
    }
}
```

---

## 14. Developer HUD + Client Hooks

Developer HUD는 반드시 runtime 구조를 반영해야 합니다.

```java
public record HudData(
    String currentSkill,
    String skillSubstate,
    float skillProgress,
    int skillElapsedTicks,
    int skillTimeoutTicks,

    Map<String, String> laneOccupancy,

    String destination,
    double pathDistance,
    int stuckTicks,
    String stuckPhase,

    int plannerLatencyMs,
    boolean plannerInFlight,
    String lastFailureCode,
    String lastReplanReason,

    String lastSafetyRejection,
    boolean throttled,

    int freeSlots,
    int reservedSlots,

    float tickDurationMs,
    float avgTickDurationMs
) {}
```

### HUD rules

- server -> client packet 5 ticks 주기
- HUD는 `SkillExecutorV2.activeExecutions()`와 `ControlArbiter.snapshotClaims()` 기준으로 그림
- profile screen / keybind / voice indicator는 client tree에 문서화합니다.

---

## 15. Tick Loop Redesign (Corrected)

```java
public final class CompanionBrainV2 {

    private final CompanionSafetySystem safetySystem;
    private final CompanionLifecycleManager lifecycleManager;
    private final RuntimeBlackboard runtimeBlackboard;
    private final ObserverHub observerHub;
    private final ControlArbiter controlArbiter;
    private final SkillExecutorV2 skillExecutor;
    private final CommandIntentRouter commandRouter;
    private final TaskPlanner taskPlanner;
    private final LocalBehaviorTree localBehaviorTree;
    private final DialogueGenerator dialogueGenerator;

    public void tickServer(CompanionEntity companion) {
        long tickStart = System.nanoTime();
        long worldTick = companion.getWorld().getTime();

        if (!safetySystem.validatePreTick(companion)) {
            safetySystem.recordTickDuration(System.nanoTime() - tickStart);
            return;
        }

        if (!lifecycleManager.canRunSkills()) {
            lifecycleManager.tick(companion);
            dialogueGenerator.tickPendingSpeech(companion);
            safetySystem.recordTickDuration(System.nanoTime() - tickStart);
            return;
        }

        // Phase 1: refresh hot cache / blackboard
        HotState hot = HotState.capture(companion, runtimeBlackboard, observerHub, skillExecutor);

        // Phase 2: observers
        observerHub.tickBudgeted(companion, worldTick, 1200); // ~1.2ms soft budget

        // Phase 3: active executions
        skillExecutor.tickAll(companion);

        // Phase 4: planner completion
        taskPlanner.pollCompleted(companion, skillExecutor);

        // Phase 5: local behaviors
        localBehaviorTree.tickIfDue(companion, hot, runtimeBlackboard, observerHub, skillExecutor);

        // Phase 6: dialogue / voice
        dialogueGenerator.tickPendingSpeech(companion);

        // Phase 7: lifecycle maintenance
        lifecycleManager.tickMaintenanceIfDue(companion);

        safetySystem.recordTickDuration(System.nanoTime() - tickStart);
    }

    public void handlePlayerInput(
            CompanionEntity companion,
            ServerPlayerEntity player,
            String message) {

        var route = commandRouter.tryRoute(message, companion);

        switch (route) {
            case CommandIntentRouter.ImmediateRoute fast -> {
                Skill skill = skillRegistry.create(fast.skillName(), fast.args());

                SkillContext ctx = SkillContexts.fastPath(companion, player, fast.skillName(), fast.args(), runtimeBlackboard);
                StartDecision decision = skillExecutor.enqueueOrStart(companion, skill, ctx, fast.priority());

                if (decision.started()) {
                    dialogueGenerator.enqueueAck(fast.speechKey(), companion);
                } else {
                    runtimeBlackboard.recordFailure(FailureCode.BUSY, "fast_path_blocked:" + fast.skillName());
                }
            }

            case CommandIntentRouter.RejectRoute reject -> {
                dialogueGenerator.enqueueAck(reject.reasonKey(), companion);
            }

            case CommandIntentRouter.FallbackRoute ignored -> {
                taskPlanner.submit(companion, player.getUuid(), message, SkillSource.PLAYER_PLAN);
            }
        }
    }
}
```

### Tick rules

- `CompanionBrainV2`는 active skills를 직접 순회하지 않습니다.
- `SkillExecutorV2`만 active executions를 tick합니다.
- router failure와 planner fallback을 동일시하지 않습니다.
- lifecycle lock이 걸리면 task/planner/input은 reject합니다.

---

## 16. LLM Interaction Redesign (Corrected)

### When LLM is called

| Scenario | LLM Called? | Input | Output |
|----------|-------------|-------|--------|
| "따라와" / "follow me" | NO | - | immediate fast path |
| "멈춰" / "취소" | NO | - | explicit reject / cancel route |
| "나무 캐" prefix route 성공 | NO | - | immediate fast path |
| simple but not router-covered request | YES | HotState | `steps[] + speech` |
| multi-step task | YES | HotState + ColdContext | `steps[] + speech` |
| conversation only | YES | ColdContext | `speech only` |
| replan | YES | HotState + structured last result | `steps[] + speech` |
| proactive speech | YES | ColdContext | `speech only` |
| idle behavior | NO by default | - | local behavior tree |
| experimental idle creativity | OPTIONAL flag only | HotState | `emote/say only` |

### LlmClient

```java
public interface LlmClient {
    CompletableFuture<String> requestAsync(String systemPrompt, String userContent);

    CompletableFuture<String> requestStreamingAsync(
        String systemPrompt,
        String userContent,
        java.util.function.Consumer<String> speechCallback
    );
}
```

### Prompt rules

- system prompt는 `SkillRegistry.promptCatalog()`에서 생성
- response schema는 항상 `steps[]` 형식
- `scan_area`는 prompt에 남기되 `explicit request only`로 표시
- `give_item`, `return_item`, `drop_item`, `accept_item`, `emote` 포함
- speech는 1 sentence, Korean, no extra narration

---

## 17. Migration Plan (Revised)

### Keep

- 대부분의 기존 skill 구현
- `CompanionSafetySystem`
- `RegistryLexicon`
- `SseStreamParser`
- `MemorySystem`, emotion/personality/relationship
- `RoutedVoiceSystem`, STT/TTS provider selection
- `LlmProviderConfig`

### Replace / add

**Step 1. `SkillContext`, `SkillResult`, `SkillManifest` 보강**
1. supporting types 추가
2. `Skill.tick(companion, ctx)` 시그니처 확장
3. manifest pre/post/progress를 ctx-aware로 변경

**Step 2. `SkillRegistry` 도입**
1. factory + descriptors + prompt catalog
2. prompt/router/factory/HUD 공통 사용
3. `scan_area explicitRequestOnly` metadata 반영

**Step 3. `ControlArbiter` 교체**
1. `canAcquire()` / `tryAcquire()` / `release()` / `snapshotClaims()`
2. `NO_INTERRUPT` pre-check 보장
3. arbiter에서 직접 cancel 호출 금지

**Step 4. `RuntimeBlackboard` 도입**
1. planner status
2. observation cache references
3. cooldown / failure / replan history
4. transient reset hooks

**Step 5. `SkillExecutorV2`를 단일 owner로 구현**
1. active executions map
2. pending queue
3. precondition / timeout / stall / finalize
4. structured replan trigger

**Step 6. `CommandIntentRouter` 수정**
1. Immediate / Reject / Fallback 3분기
2. explicit cancel route
3. deterministic parser only

**Step 7. `TaskPlanner` 수정**
1. `PlanToken`
2. stale result discard
3. strict `steps[]` schema
4. `requestAsync(systemPrompt, userContent)` 시그니처 고정
5. informational request에서만 `scan_area` 허용

**Step 8. `DialogueGenerator` + voice bus**
1. enqueueAck / enqueueSpeech
2. speech queue + voice integration
3. client HUD voice status 연결

**Step 9. transfer skill family**
1. `give_item`
2. `return_item`
3. `drop_item`
4. `give_all_of_type`
5. `accept_item`

**Step 10. `CompanionLifecycleManager` 수정**
1. `NORMAL / DOWNED / RESPAWNING / RECOVERING`
2. authoritative death hook
3. runtime reset

**Step 11. `ObserverHub` 수정**
1. top-k
2. stagger schedule
3. budgeted tick
4. clearTransient

**Step 12. `LocalBehaviorTree` 수정**
1. grouped evaluation
2. cooldowns + internal cadence scheduler
3. no idle LLM by default
4. `EmoteSkill` 추가

**Step 13. `CompanionBrainV2` 연결**
1. tick loop orchestration only
2. no direct skill.tick
3. router/planner/executor/dialogue/lifecycle wiring

**Step 14. Developer HUD + client**
1. lane occupancy
2. active execution detail
3. planner status
4. voice indicator / profile / keybind docs

### Implementation order

```text
1. Skill contracts + SkillRegistry
2. ControlArbiter
3. RuntimeBlackboard
4. SkillExecutorV2
5. CommandIntentRouter
6. TaskPlanner
7. DialogueGenerator + voice
8. Transfer skills + Lifecycle
9. ObserverHub + request-only scan reuse
10. LocalBehaviorTree + emote
11. CompanionBrainV2 wiring
12. Developer HUD
13. Migration cleanup / dead code removal
```

---

## 18. Acceptance Criteria

아래가 만족돼야 구현 완료로 봅니다.

### Runtime correctness
- `CompanionBrainV2`가 `skill.tick()`을 직접 호출하지 않는다.
- `ControlArbiter`가 `skill.cancel()`을 직접 호출하지 않는다.
- `NO_INTERRUPT` skill은 lower-priority acquire에 절대 덮어써지지 않는다.
- stale planner result가 적용되지 않는다.
- `stop/cancel/stay` fast-path acquire 실패 시 planner fallback이 발생하지 않는다.
- `GiveItemSkill`은 receiver confirmation 없이는 SUCCESS가 되지 않는다.
- respawn 후 active lane / pending plan / pending speech / queue / observer transient cache가 초기화된다.

### Behavior quality
- `follow` 중에도 `EMOTE`와 `CHAT`은 필요 시 병행 가능하다.
- idle behavior는 LLM 없이도 자연스러운 baseline을 보여준다.
- observer spike 없이 일정한 tick cost를 유지한다.
- HUD에서 current execution / lane occupancy / planner in-flight / last failure가 보인다.

### Prompt / registry consistency
- prompt skill list와 runtime registry가 다르지 않다.
- `scan_area`는 registry/prompt에 남아 있지만 `explicitRequestOnly=true`로 표시된다.
- `give_item`, `return_item`, `drop_item`, `accept_item`, `emote`가 registry/prompt/factory/HUD에 반영된다.

---

## 19. Explicit removals from original V2

아래 항목은 원문에서 제거하거나 수정합니다.

- `ControlArbiter.activeSkills()` 사용 제거
- `CompanionBrainV2`의 직접 skill ticking 제거
- `TaskPlanner.pendingPlan` 단일 future만 두고 stale result 허용하던 구조 제거
- `postcondition(c -> item no longer in inventory)` 방식 제거
- `LifecycleState.ALIVE/DEAD/READY` 중복 의미 제거
- `ObserverHub.latestResults: Map<String, ObservationResult>` 단일값 저장 제거
- `CompanionBrainV2`의 raw `worldTick % N == 0` gating 제거
- `LocalBehaviorTree first match wins` 단일 리스트 평가 제거
- `Autonomous idle decision | YES (local ollama)` 기본값 제거
- `scan_area`를 observer replacement로 오해해 prompt에서 제거하던 규칙 제거
- `llmClient.requestAsync(prompt)` 단일 인자 호출 제거

---

## 20. Implementation note

이 문서는 “아이디어 문서”가 아니라 **실제 구현 계약 문서**입니다.  
모든 TODO/ellipsis(`...`)는 구현 시 concrete code로 바뀌어야 하며, placeholder를 남긴 채 완료 처리하지 않습니다.

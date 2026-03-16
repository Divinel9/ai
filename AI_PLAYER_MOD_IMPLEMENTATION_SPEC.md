# AI Player Mod Implementation Spec

이 문서는 **현재 이미 존재하는 AI 플레이어/동료 모드 코드베이스를 실제로 작동하는 구조로 재정비하기 위한 구현 명세**다. 
이 문서의 목표는 "따라오기 / 멈추기 / 땅 파기" 같은 개별 기능 나열이 아니라, **지각 → 판단 → 계획 → 실행 → 복구**가 끊기지 않는 서버 권한형 AI 루프를 만드는 것이다.

이 문서는 특정 마인크래프트 버전의 정확한 메서드명에 종속되지 않도록 작성되었다. 
**Codex는 현재 프로젝트의 로더(Fabric/Forge/NeoForge), 매핑(Yarn/Mojmap), 엔티티 베이스 클래스, 네비게이션 API, 블록 브레이킹 API에 맞춰 이름을 적응시켜 구현해야 한다.**

---

## 1. 최종 목표

AI 플레이어(또는 동료 엔티티)는 다음을 만족해야 한다.

1. 플레이어 명령 없이도 최소한의 자율 행동을 한다.
2. 명령을 받으면 **의사결정 결과가 실제 행동으로 이어진다**.
3. 말만 하고 행동하지 않는 상태가 없어야 한다.
4. 같은 말을 반복하거나 같은 결정을 매틱마다 뒤집지 않아야 한다.
5. 길찾기 실패, 작업 불가, 적에게 끼임, 타겟 유실 등에서 **복구 로직**이 있어야 한다.
6. 전투/위험 회피/소유자 추종/채굴 같은 행동이 **우선순위 기반**으로 충돌 없이 선택되어야 한다.
7. 디버그 로그만 보면 현재 왜 그 행동을 하는지 추적 가능해야 한다.
8. 장기적으로 LLM을 붙일 수 있어야 하지만, **LLM 없이도 기본 루프가 완성되어야 한다.**

---

## 2. 핵심 원칙

### 2.1 절대 원칙

- **행동 실행기(ActionExecutor)만으로는 AI가 아니다.**
- 현재 follow/stop/dig 기능은 유지하되, 반드시 공통 실행 레이어 아래로 이동시켜야 한다.
- 모든 행동은 `ActionRequest` 또는 `Task`로 표준화한다.
- 모든 자율 행동은 `BrainTick` 루프를 거쳐야 한다.
- 대사는 행동을 대신하면 안 된다. **대사는 상태 변화의 부산물**이어야 한다.
- LLM은 나중에 붙여도 된다. 지금 우선순위는 **안정적인 deterministic core**다.

### 2.2 금지 사항

- 매 tick마다 문자열 기반 프롬프트 생성 후 LLM 호출 금지.
- `if command == ...` 블록을 엔티티 클래스 곳곳에 흩뿌리는 방식 금지.
- 길찾기, 채굴, 전투를 하나의 giant method 안에 뒤섞는 방식 금지.
- 상태 없는 즉흥식 대사 생성 금지.
- 실패 조건 없이 행동을 영원히 유지하는 구조 금지.
- UI/채팅 명령 처리와 실제 행동 실행을 직접 결합하는 방식 금지.

---

## 3. 아키텍처 개요

AI의 기본 구조는 아래와 같다.

```text
Entity Tick
  └─ BrainController.tick()
       ├─ PerceptionService.scanWorld() -> WorldState
       ├─ Memory.update(WorldState)
       ├─ DecisionEngine.selectIntent(WorldState, Memory, CommandState)
       ├─ ActionPlanner.plan(Intent, WorldState, Memory) -> TaskPlan
       ├─ ActionExecutor.update(TaskPlan)
       ├─ RecoveryManager.handleStuckOrFailure(...)
       └─ DialogueController.maybeSpeak(...)
```

이 구조의 핵심은 다음이다.

- **Perception**: 지금 무슨 상황인지 읽는다.
- **Decision**: 지금 가장 중요한 목표가 무엇인지 정한다.
- **Planning**: 그 목표를 실제 행동 단계로 쪼갠다.
- **Execution**: 길찾기/공격/채굴/상호작용을 수행한다.
- **Recovery**: 실패하거나 끼이면 복구한다.
- **Dialogue**: 상태 변화가 있을 때만 말한다.

---

## 4. 권장 패키지/파일 구조

현재 코드베이스에 맞춰 패키지명은 적응하되, 아래 역할 분리는 반드시 지킨다.

```text
src/main/java/<your_package>/
  ai/
    brain/
      BrainController.java
      BrainConfig.java
      BrainContext.java
      BrainSnapshot.java
      BrainTickResult.java

    perception/
      PerceptionService.java
      WorldState.java
      SelfState.java
      OwnerState.java
      ThreatState.java
      ResourceState.java
      EnvironmentState.java

    memory/
      WorkingMemory.java
      MemoryEntry.java
      CooldownRegistry.java
      SpeechMemory.java
      StuckTracker.java

    decision/
      DecisionEngine.java
      IntentType.java
      IntentDecision.java
      PriorityClass.java
      CommandState.java
      CommandIntent.java
      CommandParser.java

    planning/
      ActionPlanner.java
      TaskPlan.java
      TaskStep.java
      TaskStatus.java
      Preconditions.java
      PlanFailureReason.java

    action/
      ActionExecutor.java
      ActionRequest.java
      ActionType.java
      ActionStatus.java
      ActionResult.java
      BaseActionHandler.java
      handler/
        FollowOwnerActionHandler.java
        StopActionHandler.java
        MoveToActionHandler.java
        AttackTargetActionHandler.java
        BreakBlockActionHandler.java
        PickupItemActionHandler.java
        RetreatActionHandler.java
        LookAtActionHandler.java
        IdleActionHandler.java

    recovery/
      RecoveryManager.java
      RecoveryReason.java
      RecoveryAction.java

    dialogue/
      DialogueController.java
      DialogueEvent.java
      DialoguePolicy.java

    debug/
      BrainDebugLogger.java
      DebugSnapshot.java

    integration/
      OptionalLlmBridge.java
      LlmDecisionAdapter.java

  entity/
    <ExistingAiPlayerEntityOrCompanionEntity>.java
```

### 중요한 구현 규칙

- 현재 follow/stop/dig 코드가 엔티티 클래스 안에 박혀 있다면, **핵심 로직은 handler 클래스로 이동**한다.
- 엔티티 클래스는 최대한 thin 하게 유지한다.
- 엔티티 클래스는 적어도 아래 두 가지만 담당한다.
  - `brainController.tick()` 호출
  - 엔티티 고유 상태 노출

---

## 5. 엔티티 클래스에서 반드시 해야 하는 일

기존 엔티티 클래스(예: `CompanionEntity`, `AiPlayerEntity`)에 아래 책임을 둔다.

### 5.1 필수 필드

- `BrainController brainController`
- `WorkingMemory workingMemory`
- `CommandState commandState`
- `ActionExecutor actionExecutor`
- `BrainConfig config`

### 5.2 tick 흐름

엔티티의 서버 측 tick에서 반드시 아래 순서를 따른다.

```java
public void tick() {
    super.tick();

    if (world.isClient()) {
        return;
    }

    brainController.tick(this);
}
```

### 5.3 엔티티가 노출해야 하는 추상 능력

버전/매핑에 맞춰 아래 능력을 구현 또는 래핑한다.

- 현재 위치 조회
- 소유자/주인 플레이어 조회
- 현재 타겟 조회/설정
- 네비게이션 시작/중지
- 특정 블록/엔티티를 바라보기
- 채굴 가능 여부 검사
- 손 휘두르기/애니메이션
- 공격 시도
- 인벤토리 또는 손 상태 조회
- 체력/허기/피해 상태 조회

---

## 6. Brain Tick 설계

`BrainController.tick()`는 매 tick 실행되지만, 모든 서브시스템이 매 tick 무겁게 돌면 안 된다. 아래 cadence를 권장한다.

### 6.1 권장 주기

- **매 tick**: 현재 액션 업데이트, 실패 감시, 회전/시선 보정
- **5 tick마다**: 주변 엔티티/블록/아이템 간단 스캔
- **10 tick마다**: 의사결정 재평가
- **20 tick마다**: 대화/디버그 스냅샷 정리

### 6.2 BrainController 의사코드

```java
public BrainTickResult tick(AiAgentEntity entity) {
    BrainContext ctx = buildContext(entity);

    WorldState state = perceptionService.scan(ctx);
    workingMemory.updateFrom(state, ctx);

    recoveryManager.preCheck(ctx, state, workingMemory, actionExecutor);

    boolean shouldReplan = actionExecutor.needsPlan()
        || workingMemory.hasHigherPriorityInterrupt()
        || recoveryManager.requiresImmediateReplan()
        || commandState.hasNewCommand()
        || tickCounter % config.decisionInterval == 0;

    if (shouldReplan) {
        IntentDecision decision = decisionEngine.selectIntent(ctx, state, workingMemory, commandState);
        TaskPlan plan = actionPlanner.plan(ctx, state, workingMemory, decision);
        actionExecutor.setPlan(plan);
    }

    ActionResult result = actionExecutor.update(ctx, state, workingMemory);
    recoveryManager.postCheck(ctx, state, workingMemory, actionExecutor, result);
    dialogueController.onTick(ctx, state, workingMemory, actionExecutor, result);
    debugLogger.logTick(ctx, state, workingMemory, actionExecutor, result);

    return BrainTickResult.from(state, result);
}
```

---

## 7. WorldState 설계

`WorldState`는 "AI가 지금 아는 세계"를 담는 데이터 구조다. 
문자열 덩어리가 아니라 **구조화된 필드**여야 한다.

### 7.1 필수 구성요소

#### SelfState

- selfEntityId
- position
- velocity
- health
- maxHealth
- hurtTime/recentDamage
- onGround
- underwater
- fallDistance
- currentTargetId
- heldItem/mainHand
- currentActionType

#### OwnerState

- ownerPresent
- ownerEntityId
- ownerPosition
- distanceToOwner
- ownerLookTarget
- ownerUnderAttack
- ownerCommandedTargetId

#### ThreatState

- nearbyHostiles
- closestHostile
- hostileCountInRadius
- hostileTargetingSelf
- hostileTargetingOwner
- incomingProjectileRisk (optional bool)

#### EnvironmentState

- isDay
- isNight
- isRaining
- lightLevel
- currentBiomeName (optional)
- blockAtFeet
- isInShelter
- dangerousDropNearby
- lavaNearby
- waterNearby
- obstructedAhead

#### ResourceState

- nearbyBreakableBlocks
- preferredMiningTarget
- nearbyDroppedItems
- nearbyInteractables
- reachableShelterPosition

#### CommandState snapshot

- activeCommandType
- commandTargetPos
- commandTargetBlock
- commandTargetEntityId
- commandIssuedAt
- commandPriority

### 7.2 scan 규칙

- 스캔은 반경 기반으로 한다.
- 너무 넓은 반경으로 매 tick 전체 탐색 금지.
- hostiles / items / blocks는 각각 반경을 다르게 둔다.
- 비싼 스캔 결과는 5~10 tick 캐시를 둔다.

---

## 8. Memory 설계

AI가 매 tick 기억상실이면 절대 제대로 행동하지 못한다. 
반드시 아래 메모리 계층을 둔다.

### 8.1 WorkingMemory

필수 필드:

- currentIntent
- currentPlanId
- currentPlanStartedAt
- lastSuccessfulAction
- lastFailedAction
- lastFailureReason
- lastKnownOwnerPosition
- lastKnownThreatPosition
- lastMiningTarget
- lastSpokenEvent
- lastSpokenAt
- lastReplanAt
- interruptFlags
- blacklistedTargetsWithExpiry

### 8.2 CooldownRegistry

반드시 있어야 하는 쿨다운:

- replan cooldown
- speech cooldown
- target switch cooldown
- mining retry cooldown
- stuck recovery cooldown
- emergency override cooldown

### 8.3 SpeechMemory

반복 발화 방지용:

- recentDialogueKeys (fixed-size queue)
- recentIntentAnnouncements
- recentFailureAnnouncements

같은 이유/같은 문구를 10~20초 안에 반복하지 않게 한다.

### 8.4 StuckTracker

반드시 구현한다.

추적 항목:

- 최근 N tick 위치 변화량
- 목표와의 거리 변화량
- path started time
- same block collision count
- break progress stalled time

아래 중 하나면 stuck 판정:

- 2~3초 이상 거의 이동 없음
- 목표까지 거리 감소 없음
- 채굴 진척 없음
- 네비게이션 종료/실패 반복

---

## 9. Command 시스템

채팅/명령은 의사결정 엔진과 분리되어야 한다.

### 9.1 CommandParser

초기 구현은 deterministic parser로 충분하다. 
LLM 파서는 선택사항이다.

최소 지원 명령:

- 따라와 / follow
- 멈춰 / stop
- 저거 캐 / mine this block
- 저거 공격 / attack that target
- 여기 와 / come here
- 보호해 / guard me
- 아이템 주워 / pick up items
- 기본 상태로 돌아가 / resume autonomous mode

### 9.2 CommandIntent

필드:

- type
- targetPosition (nullable)
- targetEntityId (nullable)
- targetBlockPos (nullable)
- issuedBy
- issuedAt
- expiresAt
- priority
- rawText

### 9.3 Command 우선순위

- `STOP`은 대부분의 현재 계획을 즉시 중단한다.
- `ATTACK_TARGET`, `MINE_BLOCK`, `COME_HERE`는 일반 자율 행동보다 우선한다.
- `RESUME_AUTONOMY`는 강제 명령 상태를 해제한다.

---

## 10. 의사결정 엔진

`DecisionEngine`의 역할은 "지금 가장 중요한 의도(Intent)를 하나 고르는 것"이다.

### 10.1 IntentType 최소 목록

- EMERGENCY_RETREAT
- DEFEND_SELF
- DEFEND_OWNER
- EXECUTE_COMMAND_STOP
- EXECUTE_COMMAND_FOLLOW
- EXECUTE_COMMAND_COME_HERE
- EXECUTE_COMMAND_MINE_BLOCK
- EXECUTE_COMMAND_ATTACK_TARGET
- PICKUP_NEARBY_ITEM
- RETURN_TO_OWNER
- FOLLOW_OWNER
- IDLE_LOOK
- IDLE_WANDER

### 10.2 우선순위 체계

반드시 고정 우선순위 클래스가 있어야 한다.

1. **Emergency**
   - 낙사 위험
   - 매우 낮은 체력
   - 용암/익사/추락 위험
2. **Combat / Protection**
   - 자신 또는 주인을 공격하는 적
3. **Explicit Command**
   - 유저가 방금 내린 명령
4. **Task Continuation**
   - 이미 수행 중인 안정적 계획 이어가기
5. **Utility / Opportunistic**
   - 근처 아이템 줍기 등
6. **Idle / Cosmetic**
   - 주변 보기, 배회

### 10.3 선택 규칙

- 새로운 intent가 현재 plan보다 충분히 높은 우선순위일 때만 interrupt 한다.
- 같은 priority끼리 매틱마다 뒤집지 않도록 hysteresis를 둔다.
- 동일 target 재선정은 cooldown을 둔다.
- command가 없으면 owner-related autonomous behavior가 기본이다.

### 10.4 예시 결정 규칙

```java
if (state.self.health <= criticalHealth || state.environment.lavaNearby) {
    return IntentDecision.emergencyRetreat(...);
}

if (state.threat.closestHostile != null && state.threat.hostileTargetingOwner) {
    return IntentDecision.defendOwner(...);
}

if (commandState.hasActiveCommand()) {
    return mapCommandToIntent(commandState);
}

if (state.owner.ownerPresent && state.owner.distanceToOwner > config.returnDistance) {
    return IntentDecision.returnToOwner(...);
}

if (state.owner.ownerPresent && state.owner.distanceToOwner > config.followDistance) {
    return IntentDecision.followOwner(...);
}

return IntentDecision.idleLook();
```

---

## 11. Action Planner

`ActionPlanner`는 intent를 실행 가능한 단계로 바꾼다. 
**여기가 없으면 AI는 말만 하고 행동하지 않는다.**

### 11.1 TaskPlan 구조

필수 필드:

- planId
- sourceIntent
- priority
- createdAt
- interruptible
- steps (ordered list)
- successConditions
- failureConditions
- timeoutTicks
- debugSummary

### 11.2 TaskStep 구조

필수 필드:

- stepId
- actionType
- parameters
- startCondition
- completionCondition
- failCondition
- maxDurationTicks

### 11.3 대표 intent별 plan 예시

#### FOLLOW_OWNER

1. owner 위치 또는 owner 근처 anchor 계산
2. moveTo(anchor)
3. owner를 바라보고 idleLook 유지

#### COMMAND_MINE_BLOCK

1. target block 존재/도달 가능 여부 검사
2. moveTo(target adjacent position)
3. lookAt(target block)
4. breakBlock(target)
5. pickup nearby drops (optional)
6. report completion event

#### DEFEND_OWNER

1. 타겟 유효성 확인
2. moveIntoAttackRange
3. lookAt(target)
4. attackTarget 반복
5. 타겟 사망/유실 시 종료

#### RETURN_TO_OWNER

1. owner last known position으로 이동
2. owner visible check
3. follow owner 상태로 전환

### 11.4 Planner 필수 규칙

- 하나의 step는 하나의 책임만 가진다.
- channeling 성격의 행동(채굴/공격 지속)은 update 가능한 action이어야 한다.
- timeout 없는 plan 금지.
- 도달 불가 타겟이면 즉시 fail 또는 replanning trigger.

---

## 12. Action Executor

`ActionExecutor`는 현재 TaskPlan을 실제 게임 행동으로 수행한다.

### 12.1 실행 모델

- 한 번에 하나의 `currentPlan`
- plan 내부에서 하나의 `currentStep`
- step마다 적절한 `ActionHandler` 선택
- handler는 `start/update/cancel` 계약을 따른다

### 12.2 필수 인터페이스

```java
public interface ActionHandler {
    boolean canHandle(ActionType type);
    void start(BrainContext ctx, WorldState state, WorkingMemory memory, ActionRequest request);
    ActionResult update(BrainContext ctx, WorldState state, WorkingMemory memory, ActionRequest request);
    void cancel(BrainContext ctx, WorkingMemory memory, ActionRequest request, String reason);
}
```

### 12.3 ActionResult 필수 상태

- RUNNING
- SUCCESS
- FAILED_RETRYABLE
- FAILED_FATAL
- INTERRUPTED

### 12.4 필수 핸들러 책임

#### FollowOwnerActionHandler
- owner까지 적정 거리 유지
- 너무 가까우면 멈춤
- 너무 멀면 path 시작
- owner 이동에 따라 goal 갱신

#### MoveToActionHandler
- 목표 좌표로 pathfinding
- 도달 판정, path 실패 판정, stuck 전달

#### BreakBlockActionHandler
- 타겟 블록 유효성 재확인
- 사거리/시야/도달 가능 여부 확인
- 블록 브레이킹 진행
- 블록이 이미 사라졌으면 success 취급 가능
- 일정 시간 진척 없으면 fail

#### AttackTargetActionHandler
- target 유효성 재검사
- 공격 사거리 안이면 공격 시도
- 사거리 밖이면 moveTo/추적
- target 유실 시 실패 또는 종료

#### StopActionHandler
- 현재 path 중지
- 공격/채굴 종료
- 최소 duration 동안 정지 유지

#### IdleActionHandler
- 기본 대기/시선 처리

---

## 13. Recovery / 복구 로직

이 부분이 없으면 16시간 막힌 상태가 계속 반복된다. 
반드시 독립 컴포넌트로 구현한다.

### 13.1 Recovery 트리거

- stuck detected
- target invalid
- plan timeout
- pathfinding failed
- block unreachable
- owner lost too long
- repeated failure on same target

### 13.2 Recovery 동작

우선순위대로 시도:

1. current action cancel
2. short reposition (옆으로 한 칸 이동 / 점프 / 후퇴)
3. same target retry 금지 쿨다운 부여
4. fallback target 선택
5. owner로 복귀
6. idle/reset

### 13.3 블랙리스트

실패한 block/entity/position은 일정 시간 blacklist에 넣어 반복 시도 막기.

예:

- 도달 불가 block: 10초 blacklist
- path fail entity: 5초 blacklist
- 계속 막히는 위치: 8초 blacklist

---

## 14. 대화/발화 정책

현재 문제가 "중복된 말"이라면 발화를 로직에서 분리해야 한다.

### 14.1 DialogueController 역할

- state change를 감지한다.
- 같은 의미의 말을 반복하지 않게 한다.
- 대사는 액션 시작/완료/실패의 결과로만 나온다.

### 14.2 말해도 되는 경우

- 새 명령 수락
- plan 시작
- plan 완료
- 중요한 실패(도달 불가, 위험 회피 등)
- owner를 보호하기 시작함

### 14.3 말하면 안 되는 경우

- 매 tick 같은 intent 유지 중
- path 업데이트만 일어난 경우
- 동일 실패가 짧은 시간 내 반복된 경우

### 14.4 구현 규칙

- `DialogueEvent`를 key 기반으로 dedupe
- 같은 key는 최소 10초 이상 재발화 금지
- 대사 생성 실패해도 행동은 계속되어야 함

---

## 15. LLM 통합 방식 (선택사항)

LLM을 붙일 수는 있지만, **반드시 구조화된 입력/출력으로만 붙인다.**

### 15.1 LLM을 붙여도 되는 위치

- 자유 대화 생성
- command parser 보조
- high-level suggestion (`mine wood`, `protect player`, `retreat to shelter`) 생성

### 15.2 LLM을 붙이면 안 되는 위치

- low-level movement 제어
- 매 tick action selection
- pathfinding control
- break progress control

### 15.3 LLM 출력 규격

LLM 출력은 반드시 구조화한다.

예시 JSON:

```json
{
  "intent": "EXECUTE_COMMAND_MINE_BLOCK",
  "targetType": "BLOCK",
  "reason": "owner pointed at oak log",
  "confidence": 0.86
}
```

이후 실제 행동은 기존 `DecisionEngine -> ActionPlanner -> ActionExecutor`가 수행한다.

---

## 16. 디버그/로깅 요구사항

Codex는 이 부분을 대충 만들면 안 된다. 
디버그 없이는 왜 멈췄는지 절대 못 찾는다.

### 16.1 매 decision 시 로그 필수

- tick/time
- chosen intent
- chosen priority
- command snapshot
- closest threat
- owner distance
- current plan id
- reason string

예:

```text
[AI] intent=DEFEND_OWNER priority=COMBAT reason=hostile_targeting_owner target=zombie#123 ownerDist=4.2 currentPlan=plan-77
```

### 16.2 매 action 전환 시 로그 필수

- old plan -> new plan
- old step -> new step
- success/failure reason

### 16.3 stuck 로그 필수

- movement delta
- target distance delta
- path status
- recovery selected

### 16.4 선택적 디버그 HUD/채팅

가능하다면 debug toggle로 아래를 표시:

- current intent
- current plan step
- current target
- last failure
- owner distance

---

## 17. 영속화 / 저장

최소한 아래는 NBT 또는 동등한 저장 구조로 저장 가능해야 한다.

- owner linkage
- current behavior mode (autonomy vs forced command)
- persistent config values
- relevant memory fragments that survive reload (optional: recent command, follow mode)

단, **실행 중인 path나 transient action state를 무리하게 직렬화하려고 하지 말 것**. 
월드 재진입 후에는 안전한 기본 상태로 재초기화한다.

---

## 18. 구성값(BrainConfig)

하드코딩하지 말고 설정 객체로 빼라.

필수 설정값 예시:

- perceptionRadiusHostile
- perceptionRadiusItems
- perceptionRadiusBlocks
- followDistance
- stopDistance
- returnDistance
- attackRange
- miningReach
- decisionIntervalTicks
- speechCooldownTicks
- stuckWindowTicks
- planTimeoutTicksDefault
- commandExpiryTicks
- lowHealthThreshold
- criticalHealthThreshold

---

## 19. 수용 기준 (Acceptance Criteria)

이 문서대로 구현되었다면, 아래 시나리오가 **재현 가능하게 통과**해야 한다.

### 19.1 Follow / Stop

- 플레이어가 follow 명령을 내리면 AI가 따라온다.
- 너무 가까워지면 무한 떨림 없이 멈춘다.
- stop 명령 시 현재 path가 즉시 멈춘다.
- stop 상태에서 매 tick 같은 대사를 반복하지 않는다.

### 19.2 Mine Block

- 플레이어가 특정 블록 채굴 명령을 내리면 AI가 해당 블록까지 이동한다.
- 블록에 도달 가능하면 실제로 채굴 완료한다.
- 블록이 중간에 사라지면 에러 없이 종료한다.
- 도달 불가 블록이면 일정 시간 내 실패 판정 후 같은 대상 반복 시도를 멈춘다.

### 19.3 Combat / Defend

- 근처 hostile이 owner를 공격하면 AI가 해당 적을 우선 타겟으로 잡는다.
- combat 종료 후 owner follow 또는 idle 상태로 복귀한다.
- target을 잃었을 때 영원히 공격 자세로 멈추지 않는다.

### 19.4 Recovery

- path 실패가 연속으로 발생하면 recovery가 동작한다.
- recovery 실패 시 idle 또는 owner return으로 안전하게 떨어진다.
- 같은 실패를 매 tick 반복하지 않는다.

### 19.5 Dialogue / Repetition

- 동일 명령 수락 문구를 짧은 시간 내 반복하지 않는다.
- 행동 시작/완료/실패 시에만 대사가 나온다.
- 대사가 없어도 행동은 지속된다.

### 19.6 Debuggability

- 로그만 보고 현재 intent, target, plan step, failure reason을 파악할 수 있다.

---

## 20. Codex 구현 지시사항

Codex는 아래 원칙을 지켜서 실제 코드 수정 작업을 수행할 것.

### 20.1 기존 코드 처리 방식

- 현재 follow/stop/dig 기능을 삭제하지 말고, **핸들러로 이동/재사용**할 것.
- giant entity class가 있으면 로직을 새 클래스들로 분리할 것.
- TODO나 stub만 남기지 말고 실제 동작 가능한 구현으로 마감할 것.
- 버전별 API 차이는 현재 프로젝트 imports와 mappings에 맞게 스스로 적응할 것.

### 20.2 필수 구현 범위

반드시 이번 작업 안에 아래를 끝낼 것.

1. `BrainController`
2. `PerceptionService`와 `WorldState`
3. `WorkingMemory`, `CooldownRegistry`, `StuckTracker`
4. `DecisionEngine`
5. `ActionPlanner`와 `TaskPlan`
6. `ActionExecutor`
7. 최소 6개 ActionHandler
   - FollowOwner
   - Stop
   - MoveTo
   - BreakBlock
   - AttackTarget
   - Idle
8. `RecoveryManager`
9. `DialogueController`의 dedupe 기반 최소 구현
10. 엔티티 tick에 brain 루프 연결
11. 디버그 로그

### 20.3 이번 작업에서 선택 구현 가능

- PickupItemActionHandler
- GuardArea behavior
- LLM bridge
- persistent long-term memory
- HUD overlay

### 20.4 구현 후 반드시 검증할 것

- follow 명령
- stop 명령
- block mining 명령
- hostile defense
- stuck recovery
- repeated speech suppression

---

## 21. 최소 인터페이스 예시

아래는 버전 독립적인 예시이며, 이름은 프로젝트에 맞춰 조정한다.

```java
public final class BrainController {
    private final PerceptionService perceptionService;
    private final DecisionEngine decisionEngine;
    private final ActionPlanner actionPlanner;
    private final ActionExecutor actionExecutor;
    private final RecoveryManager recoveryManager;
    private final DialogueController dialogueController;
    private final WorkingMemory workingMemory;
    private final BrainConfig config;

    public void tick(AiAgentEntity entity) {
        // Implement full loop here
    }
}
```

```java
public final class WorldState {
    public final SelfState self;
    public final OwnerState owner;
    public final ThreatState threats;
    public final EnvironmentState environment;
    public final ResourceState resources;
    public final CommandState command;
}
```

```java
public enum IntentType {
    EMERGENCY_RETREAT,
    DEFEND_SELF,
    DEFEND_OWNER,
    EXECUTE_COMMAND_STOP,
    EXECUTE_COMMAND_FOLLOW,
    EXECUTE_COMMAND_COME_HERE,
    EXECUTE_COMMAND_MINE_BLOCK,
    EXECUTE_COMMAND_ATTACK_TARGET,
    PICKUP_NEARBY_ITEM,
    RETURN_TO_OWNER,
    FOLLOW_OWNER,
    IDLE_LOOK,
    IDLE_WANDER
}
```

```java
public enum ActionType {
    STOP,
    MOVE_TO,
    FOLLOW_OWNER,
    LOOK_AT,
    ATTACK_TARGET,
    BREAK_BLOCK,
    PICKUP_ITEM,
    RETREAT,
    IDLE
}
```

```java
public final class TaskPlan {
    private final String planId;
    private final IntentDecision sourceIntent;
    private final List<TaskStep> steps;
    private final int priority;
    private final boolean interruptible;
    private final long createdAt;
    private final int timeoutTicks;
    private final String debugSummary;
}
```

---

## 22. 구현 품질 기준

이번 작업의 품질 기준은 "컴파일된다"가 아니다. 
아래를 만족해야 한다.

- 행동이 실제로 이어진다.
- 상태 전환이 예측 가능하다.
- 실패했을 때 멈추지 않고 회복한다.
- 로그가 충분하다.
- 구조가 확장 가능하다.

즉, 이 작업은 "기능 몇 줄 추가"가 아니라 **AI 런타임 코어 구축**이다.

---

## 23. Codex에게 바로 전달할 작업 요청문

아래 문단을 그대로 Codex 작업 지시문으로 사용할 수 있다.

---

현재 마인크래프트 AI 플레이어/동료 모드 코드베이스를 리팩터링 및 확장해서, follow/stop/dig 같은 개별 기능 나열이 아니라 지각→판단→계획→실행→복구가 있는 안정적인 AI 코어를 구현하라. 기존 기능은 삭제하지 말고 ActionHandler 구조 아래로 이동/재사용하라. 엔티티 서버 tick에 BrainController를 연결하고, PerceptionService/WorldState/WorkingMemory/CooldownRegistry/StuckTracker/DecisionEngine/ActionPlanner/TaskPlan/ActionExecutor/RecoveryManager/DialogueController를 추가하라. follow, stop, moveTo, breakBlock, attackTarget, idle 핸들러는 실제로 동작해야 하며, 명령 수락 후 말만 하지 말고 반드시 행동으로 이어져야 한다. path fail, target invalid, stuck, repeated speech를 처리하라. 매 decision/action transition/recovery마다 디버그 로그를 남겨라. 현재 프로젝트의 로더/매핑/API에 맞춰 메서드명을 적응시키고, TODO나 stub만 남기지 말고 컴파일 가능한 실제 구현으로 완성하라. 완료 후 follow/stop/mine/defend/recovery/repeated speech suppression 시나리오를 자체 검증하고 필요한 수정까지 반영하라.

---

## 24. 가장 중요한 한 줄 요약

**이 모드가 제기능을 하려면 "행동 몇 개"가 아니라 `BrainController + WorldState + DecisionEngine + ActionPlanner + ActionExecutor + RecoveryManager`가 한 루프로 묶여 있어야 한다.**

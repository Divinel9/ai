# CODEX1 지시서 — 전투 도메인 (Phase 2 → Phase 3 완주)

## 세션 시작 루틴
1. `coordination/STATE.md` 읽기 → 현재 단계 확인
2. 이 파일의 체크리스트 확인 → 미완료 항목부터 시작
3. 이어지는 세션이면 DESIGN.md 읽지 말 것

---

## 소유 파일
- `src/main/java/dev/aicompanion/mod/combat/CombatController.java`
- `src/main/java/dev/aicompanion/mod/combat/CombatTargeting.java`
- `src/test/java/dev/aicompanion/mod/combat/` (전체)

---

## 작업 전 반드시 읽을 파일
1. `coordination/STATE.md`
2. `src/main/java/dev/aicompanion/mod/combat/CombatController.java`
3. `src/main/java/dev/aicompanion/mod/combat/CombatTargeting.java`
4. `src/main/java/dev/aicompanion/mod/dialogue/RegistryLexicon.java`
5. `src/main/java/dev/aicompanion/mod/gather/GatherController.java` (pickup 로직 참고)

---

## Phase 2 작업 목록

### [A] 동물/패시브 몹 전투 타겟 지원
- [x] HostileEntity만 스캔하던 부분에 PassiveEntity 스캔 추가
- [x] RegistryLexicon.entityFamily()로 "passive"/"tameable" 판별
- [x] 기존 hostile 전용 로직 회귀 없음 확인

### [B] protect_player 모드
- [x] heuristic-protect rationale일 때 플레이어 주변 12블록 내 hostile 우선 공격
- [x] 플레이어 공격자 우선 타겟

### [C] loot_after_combat — 실제 pickup 연동
- [x] 전투 완료 후 드랍 아이템 이동 플래그 반영
- [x] GatherController.pickupNearbyItems() 또는 동등한 로직 호출하여 실제 인벤토리 수집
  - GatherController에 `pickupNearbyItems(CompanionEntity, BlockPos, double radius)` 메서드가 없으면 직접 아이템 entity 탐색 후 이동 구현
  - CombatController.attemptLootAfterCombat() 안에서 companion이 드랍 위치로 이동 후 줍기
- [x] 수집 완료 또는 아이템 없음 시 task 정상 종료

### [D] stop_combat
- [x] stop_combat subaction 수신 시 directive OBSERVE_WORLD로 변경
- [x] 추적/공격 취소

### [E] retreat 강화
- [x] "뒤로 와", "살아서 돌아와" 발화가 RecoveryTargeting.isRecoveryRequest()에서 누락됨
  - `RecoveryTargeting.java`에 "뒤로 와", "살아서", "전장 이탈" 키워드 추가
  - 참고: RecoveryTargeting은 `src/main/java/dev/aicompanion/mod/ai/RecoveryTargeting.java`
  - 이 파일은 소유권 표에 없으나 ai/ 패키지로 CODEX1이 수정 가능 (combat 연관)

### [F] 테스트 보완
- [x] 동물 타겟 매칭 테스트
- [x] protect_player 범위 테스트
- [x] stop_combat directive 변경 테스트
- [x] loot_after_combat: 드랍 아이템 있을 때 수집 시도 테스트
- [x] retreat 강화: "뒤로 와" → isRecoveryRequest() true 테스트

---

## Phase 3 작업 목록

### [G] CombatTargeting — 타겟 없을 때 fallback 개선
- [x] requestedTarget이 있는데 RegistryLexicon에서 못 찾은 경우
  - 현재: 언더스코어 정규화 문자열 반환 → 매칭 실패
  - 개선: "hostile"로 fallback하고 로그 남기기
  - `normalizeRequestedTarget()` 마지막 return 부분 수정

### [H] 전투 중 말투 축소 (간단 버전)
- [x] CompanionEntity가 전투 중(`getCurrentDirective() == COMBAT_SUPPORT`)일 때
  - `DialogueManager` 또는 `CompanionBehaviorSettings`에 isBusy() 플래그 확인
  - 전투 중이면 응답 텍스트 길이 제한 힌트를 slots에 추가: `"response_length": "short"`
  - 실제 응답 생성은 LLM이 하므로 힌트만 전달하면 됨

### [I] 최종 테스트 & 검증
- [x] `./gradlew test --tests "dev.aicompanion.mod.combat.*" --no-parallel` 전체 통과
- [x] `./gradlew build --no-parallel` 통과
- [x] STATE.md CODEX1 항목 전부 [x] 업데이트

---

## Phase 5 작업 목록 — ContextResolver 실행 연결

### [J] ActionRegistry에서 location 슬롯 → ContextResolver 변환
- [x] 작업 전 반드시 읽을 파일:
  1. `src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java` (전체)
  2. `src/main/java/dev/aicompanion/mod/action/ActionRegistry.java` — applyDig(), applyBuild(), applyGuardArea() 위주
  3. `src/main/java/dev/aicompanion/mod/behavior/CompanionBehaviorSettings.java` — setRequestedTerrainAnchor, setRequestedGuardAnchor 시그니처 확인

- [x] 구현 목표:
  - ActionRegistry.applyDig(), applyBuild(), applyGuardArea(), applyPatrolArea() 에서
    `params`에 `"location"` 슬롯이 있고 값이 "여기", "저기", "플레이어 앞" 등 지시어인 경우
    `new ContextResolver().resolveLocation(locationText, companion)` 호출 → BlockPos 획득
  - 획득한 BlockPos를 `setRequestedTerrainAnchor()` / `setRequestedGuardAnchor()` 등에 적용
  - null 반환 시 기존 fallback(companion.getBlockPos()) 사용

- [ ] 구체적 흐름 (예시):
  ```
  "여기 파줘" → slots { location: "여기" } → applyDig() → resolveLocation("여기", companion)
              → companion.getBlockPos() → setRequestedTerrainAnchor(pos)
  "저기 지켜줘" → applyGuardArea() → resolveLocation("저기", companion)
              → raycast 결과 BlockPos → setRequestedGuardAnchor(pos)
  ```

- [x] 소유권 예외: ActionRegistry는 팀장 소유지만 이 Phase 한정으로 수정 허가
  - 수정 범위: applyDig, applyBuild, applyGuardArea, applyPatrolArea 내부만
  - ContextResolver import 추가 필요

- [x] 테스트:
  - `src/test/java/dev/aicompanion/mod/dialogue/ContextResolverTest.java` 기존 테스트 확인
  - ActionRegistry에서 location 파라미터가 있을 때 ContextResolver 결과가 anchor에 반영되는지 단위 테스트 추가 (mock CompanionEntity 사용 가능하면 사용)

### [K] 검증
- [x] `./gradlew test --tests "dev.aicompanion.mod.dialogue.ContextResolver*" --no-parallel` 통과
- [x] `./gradlew build --no-parallel` 통과
- [x] 이 파일 [J][K] 체크리스트 [x] 처리

---

## Phase 6 작업 목록 — 전투 완성도

> 우선순위 순서대로 수행. 모두 완료 후 [P] 검증 실행.

### [L] InventoryController reflection 제거 ★최우선
현재 `CombatController.resolveInventoryController()`가 reflection으로
`CompanionBrain.inventoryController` 필드에 접근 중. 빌드 경고 + 깨지기 쉬움.

- [x] 작업 전 읽을 파일:
  1. `src/main/java/dev/aicompanion/mod/entity/CompanionEntity.java` — 공개 getter가 있는지 확인
  2. `src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java` — inventoryController 필드 위치
  3. `src/main/java/dev/aicompanion/mod/gather/InventoryController.java` — 클래스 시그니처
  4. `src/main/java/dev/aicompanion/mod/combat/CombatController.java` — resolveInventoryController() 메서드

- [x] 구현:
  - `CompanionEntity`에 `public InventoryController getInventoryController()` 추가
    → `return this.brain.getInventoryController()` (CompanionBrain에도 getter 추가)
  - `CombatController.resolveInventoryController()` → `companion.getInventoryController()` 직접 호출로 교체
  - reflection 코드 및 관련 try-catch 블록 제거

- [x] 테스트: 기존 loot_after_combat 테스트가 그대로 통과하는지 확인

---

### [M] target_priority subaction 구현
"크리퍼 먼저", "원거리부터" 등 발화 → 현재 `unsupported`. KoreanIntentHeuristics 수정 + 실제 구현.

- [x] 작업 전 읽을 파일:
  1. `CombatController.java` — `scoreTarget()` 메서드
  2. `CombatTargeting.java` — 스캔 로직
  3. `CompanionBehaviorSettings.java` — combat 관련 setter 확인

- [x] 구현:
  - `KoreanIntentHeuristics.java` line 74: `unsupported` → `simpleFree(..., "COMBAT_SUPPORT", "heuristic-combat-priority")`
    slots에 `"priority_target": "creeper"` 또는 `"priority_mode": "ranged"` 추가
  - `CombatController.scoreTarget()`: params에 `priority_target` 또는 `priority_mode` 있으면
    해당 타입 가중치 x3 부여
  - `CompanionBehaviorSettings`에 `requestedCombatPriorityMode` 필드 추가 (선택)

- [x] 테스트: "크리퍼 먼저" utterance → COMBAT_SUPPORT 인텐트 + priority_target=creeper 확인

---

### [N] combat_style subaction 구현
"더 공격적으로", "무리하지 마" → 현재 `unsupported`. AggressionLevel 연동.

- [x] 작업 전 읽을 파일:
  1. `src/main/java/dev/aicompanion/mod/behavior/AggressionLevel.java`
  2. `KoreanIntentHeuristics.java` line 75
  3. `CombatController.java` — 회피/재배치 로직 (CLOSE_REPOSITION 관련)

- [x] 구현:
  - `KoreanIntentHeuristics.java` line 75: `unsupported` → `simpleFree` with `COMBAT_SUPPORT`
    - "더 공격적으로" → slots `"aggression": "high"`
    - "무리하지 마", "보수적으로" → slots `"aggression": "low"`, `"retreat_threshold": "0.4"`
  - `ActionRegistry.applyCombat()`: `aggression` 슬롯 있으면 `setAggression()` 호출
  - `CombatController`: aggression HIGH이면 재배치 쿨다운 감소, LOW이면 체력 40% 미만 시 자동 후퇴

- [x] 테스트: "더 공격적으로" → COMBAT_SUPPORT + aggression=high 슬롯 확인

---

### [O] loot_after_combat 수집 범위 개선
현재 가장 가까운 아이템 1개만 수집. 전투 후 범위 내 모든 아이템 수집하도록.

- [x] 작업 전 읽을 파일:
  1. `CombatController.java` — `attemptLootAfterCombat()`, `handlePendingLootAfterCombat()`
  2. `CombatController.java` — `LOOT_AFTER_COMBAT_RANGE`, `LOOT_PICKUP_REACH_SQUARED` 상수

- [x] 구현:
  - `attemptLootAfterCombat()`: 단일 아이템 수집 후 pendingLootAnchor 유지
    → 더 이상 수집할 아이템 없으면 null로 초기화
  - tick 사이클마다 1개씩 수집 (순환) 또는 한 번에 범위 내 전체 수집 (선택)
  - 수집 완료 시 플레이어에게 "x종 아이템 수집했어요" 채팅 전송

- [x] 테스트: 드랍 sweep 완료 요약/진행 상태 회귀 확인

---

### [P] Phase 6 검증
- [x] `./gradlew test --tests "dev.aicompanion.mod.combat.*" --no-parallel` 통과
- [x] `./gradlew build --no-parallel` 통과
- [x] 이 파일 [L][M][N][O][P] 체크리스트 [x] 처리
- [x] `coordination/STATE.md` CODEX1 Phase 6 완료 표시

메모:
- `AsyncDialogueOrchestrator`는 actionable/read-only heuristic preview를 LLM 없이 바로 실행하고, 전투 중 `response_length: short` 힌트는 그대로 유지됨.

---

## Phase 8 작업 목록

### [A] combat.single_hostile.approach_hit_abort.v1 검증
- [x] VISIBLE_BACKLOG.md `combat.single_hostile.approach_hit_abort.v1` 항목 확인
- [x] CombatController에서 hostile 탐색 → 접근 → 공격 end-to-end 흐름 코드 리뷰
- [x] `setTarget(target)` + `startMovingTo(target, speed)` 호출 경로 추적 (line 118-119)
- [x] 흐름 상 버그/누락 없음 확인 (unreachableTicks abort, noTargetTicks abort 모두 정상)
- [x] 테스트 추가: `CombatPhase8Test.combatSingleHostile_*` (approach/target/abort 흐름 검증)

### [B] combat.low_health_or_unreachable.disengage_truthful.v1 구현
- [x] shouldRetreat() — aggression LOW(DEFENSIVE) 체력 40% 미만 자동 후퇴 이미 구현됨 확인
- [x] retreat() 후퇴 시 플레이어에게 "체력이 너무 낮아서 후퇴할게요" 채팅 전송 추가
- [x] abortExplicitCombat() unreachable 시 "상대에게 접근할 수 없어요" 채팅 전송 추가
- [x] sendDisengageChat() 헬퍼 메서드 추가
- [x] 테스트 추가: `CombatPhase8Test.disengageTruthful_*`

### [C] loot_after_combat sweep 완료 메시지 검증
- [x] sendLootCompletionChat() 이미 구현됨 확인 (line 1264-1272)
- [x] handlePendingLootAfterCombat()에서 sweep 완료 시 sendLootCompletionChat() 호출 확인 (line 590)
- [x] 테스트 추가: `CombatPhase8Test.lootSweepComplete_*`

### [D] KoreanIntentHeuristics — 전투 발화 변형 추가
- [x] combatIntent(line 104): "저놈 잡아", "물리쳐", "때려줘", "혼내줘" 추가
- [x] stop_combat(line 102): "그만 싸워", "싸움 그만해", "그만 때려" 추가
- [x] protect_player(line 103): "막아줘", "지켜줘" 추가
- [x] guard_area(line 40): "뒤를 봐" 추가
- [x] 기존 키워드 삭제 없음 (append only)
- [x] 테스트 추가: `KoreanIntentHeuristicsPhase8CombatTest` (5개 이상 발화 커버)

### [E] 전체 전투 테스트 & 빌드 검증
- [x] `./gradlew test --tests "dev.aicompanion.mod.combat.*" --no-parallel` 통과
- [x] `./gradlew build --no-parallel` 통과
- [x] 이 파일 [A][B][C][D][E] 체크리스트 [x] 처리
- [x] `coordination/STATE.md` CODEX1 Phase 8 완료 표시

---

## 검증 명령
```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test \
  --tests "dev.aicompanion.mod.combat.*" \
  --no-parallel

GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel
```

---

## 완료 후 할 일
1. 이 파일 체크리스트 [x] 처리
2. `coordination/STATE.md` CODEX1 항목 업데이트
3. ActionRegistry에 PROTECT_PLAYER, STOP_COMBAT 등록이 필요하면
   해당 파일에 `// TODO(CODEX1→LEAD): PROTECT_PLAYER 액션 등록 필요` 주석 추가

메모:
- `loot_after_combat`는 combat 패키지에서 `CompanionBrain.inventoryController`에 reflection으로 접근해 적재함. 전용 public 경로가 생기면 그 방식으로 교체하는 편이 낫다.
- 전투 중 응답 길이 힌트는 `AsyncDialogueOrchestrator`에서 intent slots에 `response_length: short`를 주입하는 방식으로 반영됨.
- Phase 5 build 통과를 위해 `GatherControllerProgressTest`를 bootstrap-free 검증 형태로 조정함.

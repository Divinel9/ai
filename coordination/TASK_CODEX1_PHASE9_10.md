# CODEX1 지시서 — Phase 9 + Phase 10 (전투/대화 완성도 → 고급 연동)

## 세션 시작 루틴
1. `coordination/STATE.md` 읽기
2. 이 파일의 체크리스트 순서대로 실행
3. Phase 9 완료 후 Phase 10으로 진행

## 소유 파일
- `src/main/java/dev/aicompanion/mod/combat/CombatController.java`
- `src/main/java/dev/aicompanion/mod/combat/CombatTargeting.java`
- `src/test/java/dev/aicompanion/mod/combat/` (전체)

---

## Phase 9 — 전투 안정화 + 발화 충돌 해소

### [x] [A] KoreanIntentHeuristics 발화 충돌 수정 ★최우선
Phase 8에서 발견된 충돌 항목 수정:
- `"싸움 그만해"` → `cancel_task`("그만해")보다 `stop_combat`이 우선되어야 함
  - 해결: "싸움 그만해" 패턴을 stop_combat 분기에서 더 앞쪽에 배치
- `"지켜줘"` → `guard_area`("지켜")와 `protect_player`("지켜줘") 충돌
  - 해결: "지켜줘"(줘 포함)는 protect_player, "지켜"(단독)는 guard_area
- 충돌 수정 후 기존 골든셋 테스트 전체 통과 확인

### [x] [B] 전투 통합 시나리오 테스트 추가
단계별 전투 시나리오를 단위 테스트로 커버:
- hostile 발견 → setTarget → navigation 시작 → unreachableTicks 초과 → disengage + 메시지
- hostile 발견 → setTarget → 처치 → loot sweep → 완료 메시지
- protect_player 모드 → 플레이어 공격자 우선 타겟 → stop_combat → OBSERVE_WORLD
- 각 시나리오 CombatPhase9Test.java에 3개 이상 케이스

### [x] [C] target_priority 다중 타겟 정확성 검증
- CombatController.scoreTarget() 에서 priority_target 가중치(x3) 실제로 작동하는지 테스트
- "크리퍼 먼저" → slots priority_target=creeper → creeper가 더 낮은 체력 좀비보다 높은 점수 확인
- "원거리부터" → priority_mode=ranged → 스켈레톤이 좀비보다 우선 선택 확인
- 테스트: CombatTargetingPhase9Test.java 에 5개 케이스

### [x] [D] combat_style aggression 실제 동작 검증
- aggression=HIGH → CLOSE_REPOSITION 쿨다운 감소 로직 실제 값 검증
- aggression=LOW → 체력 40% 미만 자동 후퇴 트리거 검증 (Phase 8 구현 결과 확인)
- 두 aggression 레벨 간 쿨다운 차이가 코드에 수치로 반영되어 있는지 확인 및 테스트

### [x] [E] Phase 9 검증
- `./gradlew test --tests "dev.aicompanion.mod.combat.*" --no-parallel` 통과
- `./gradlew test --tests "dev.aicompanion.mod.dialogue.*" --no-parallel` (골든셋 충돌 수정 확인)
- `./gradlew build --no-parallel` 통과
- STATE.md CODEX1 Phase 9 완료 표시

---

## Phase 10 — 전투↔대화↔관찰 연동

### [x] [F] AsyncDialogueOrchestrator 전투 중 short 힌트 실제 전달 검증
- `AsyncDialogueOrchestrator`에서 directive == COMBAT_SUPPORT 일 때
  `response_length: short` 슬롯이 LLM 요청 payload에 실제로 들어가는지 추적
- 없거나 누락이면 보완
- 단위 테스트: COMBAT_SUPPORT directive 상태에서 생성된 slots에 "response_length" 키 존재 확인

### [x] [G] 전투 완료 → 관찰 모드 전환 연동
- 전투 완료(loot sweep 끝) 후 directive가 OBSERVE_WORLD로 복귀하는지 확인
- 복귀 시 ObservationReportHandler의 ticksSinceLastReport 리셋 여부 확인
  - 리셋 안 하면 즉시 적 보고가 발생할 수 있음
  - 필요하면 전투 → 관찰 전환 시 카운터 리셋 로직 추가
- 테스트: 전투 완료 → OBSERVE_WORLD 전환 → 카운터 리셋 확인

### [x] [H] CombatController 메모리 누수 방지 검증
- pendingLootAnchor, pendingLootItems 등 전투 완료 후 반드시 null/clear 되는지 확인
- stop_combat 수신 시 모든 전투 상태 변수 초기화 확인
- 전투 → 대기 → 전투 재진입 시나리오에서 이전 상태 잔류 없음 확인
- 테스트: combat → stop → combat 재진입 후 stale state 없음 확인

### [x] [I] NLU 골든셋 Phase 9/10 케이스 추가
- Phase 9/10에서 추가/수정한 발화 변형을 NluGoldenSetTest 또는 KoreanIntentHeuristicsPhase9Test로 커버
- 최소 10개 신규 케이스 (충돌 수정 포함)
- combat → loot → stop 전체 흐름 발화 체인 커버

### [x] [J] Phase 10 검증
- `./gradlew test --tests "dev.aicompanion.mod.combat.*" --no-parallel` 통과
- `./gradlew build --no-parallel` 통과
- TASK_CODEX1_PHASE9_10.md 전체 체크리스트 [x] 처리
- STATE.md CODEX1 Phase 10 완료 표시

---

## 검증 명령
```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test \
  --tests "dev.aicompanion.mod.combat.*" --no-parallel

GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel
```

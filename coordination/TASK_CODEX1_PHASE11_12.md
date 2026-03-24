# CODEX1 Phase 11+12 지시서 — 전투 고도화 + NLU 확장

> 예상 작업 시간: **50~70분**
> 소유 파일: `combat/CombatController.java`, `combat/CombatTargeting.java`, `dialogue/AsyncDialogueOrchestrator.java`
> ActionRegistry 직접 수정 금지 (TODO 주석 요청만)

---

## Phase 11 체크리스트

### [A] 다중 타겟 우선순위 락 구현 `combat.multi_target_priority.v1`

**배경**: 현재 `scoreTarget()`은 있으나 타겟이 매 틱 바뀔 수 있음.  
2틱 이상 같은 타겟을 유지하는 "타겟 락" 메커니즘이 없음.

- [x] `CombatController`에 `private MobEntity lockedTarget` 필드 추가
- [x] `private int targetLockTicks` 필드 추가 (2틱 유지)
- [x] `scoreTarget()` 수정: 크리퍼 가중치 x3 → **x5**, 체력 < 30% 추가 +3.0
- [x] `pickBestTarget()` 수정: 현재 locked target이 살아있고 lockTicks > 0이면 재선택 건너뜀
- [x] 타겟 사망/사라짐 → `lockedTarget = null`, `targetLockTicks = 0` 초기화
- [x] 발화: 크리퍼 감지 시 `"크리퍼 있어요! 우선 처리할게요"` (기존 없으면 추가)
- [x] **테스트** `CombatControllerMultiTargetTest`: 다음 3 케이스 추가
  1. 크리퍼+좀비 동시 → 크리퍼가 먼저 선택되는지
  2. 타겟 락 중 다른 적 추가 → 2틱 동안 원래 타겟 유지
  3. 타겟 사망 → 다음 틱에 재선택

### [B] 원거리 적 회피(Kiting) 전략

**배경**: 스켈레톤/드라운드/필린 같은 원거리 적에게 직진으로 접근하면 피해가 큼.  
측면으로 돌아가는 kiting 패턴이 필요.

- [x] `CombatController`에 `private boolean kitingMode` 필드 추가
- [x] `CombatController`에 `private int kitingDirectionTick` 필드 추가
- [x] `RegistryLexicon.isRangedHostile(entityId)` 정적 메서드 추가  
  (skeleton, stray, drowned, bogged, pillager, phantom → true)
- [x] `tickApproach()` 수정: 타겟이 ranged hostile이면 측면 오프셋(±90°) 이동 시도
- [x] kiting 중에 `kitingDirectionTick` 감소, 0이 되면 방향 전환
- [x] 발화: `"활 쏘는 놈이라 옆으로 돌아갈게요"`
- [x] **테스트** `CombatControllerKitingTest` 신규 파일:
  1. `isRangedHostile("skeleton")` → true
  2. `isRangedHostile("zombie")` → false
  3. `isRangedHostile("pillager")` → true
  4. kiting mode 진입 조건 단위 테스트

### [C] KoreanIntentHeuristics 전투 발화 변형 추가

**규칙**: 기존 키워드 삭제 금지. 추가만.

- [x] `attack_target` 분기에 발화 변형 추가:
  - `"저 스켈레톤 잡아줘"`, `"저 크리퍼 처리해줘"`, `"저 드라운드 없애줘"`
  - `"좀비 군단 해치워"`, `"저놈들 다 잡아"`, `"뒤에 있는 거 먼저 잡아"`
  - `"빠르게 처리해"`, `"독 조심하면서 잡아"`, `"같이 싸워"`
- [x] `protect_player` 분기에 발화 변형 추가:
  - `"옆에 붙어서 지켜줘"`, `"날 보호해줘"`, `"방패막이 해줘"`
- [x] `stop_combat` 분기에 발화 변형 추가:
  - `"싸움 끝내"`, `"전투 중단해"`, `"도망가"`, `"후퇴해"`
- [x] `combat_style` 분기에 발화 변형 추가:
  - `"신중하게 싸워"`, `"체력 아끼면서 싸워"`, `"막 달려들지 마"`
- [x] **테스트** `KoreanIntentHeuristicsPhase11CombatTest` 신규 파일 — 15개 케이스:
  - attack_target 발화 변형 6건
  - protect_player 발화 변형 3건
  - stop_combat 발화 변형 3건
  - combat_style 발화 변형 3건

### [D] 전투 결과 MemorySystem 연동

- [x] `CombatController.finishCombat()` (또는 동등한 완료 지점)에서:  
  `companion.getMemorySystem().rememberEvent(MemoryEventType.COMBAT, summary)` 호출
- [x] summary 형식: `"좀비 3마리 처치, 철 3개 획득"` (적 종류 + 수 + 드랍 요약)
- [x] 동료 사망 시 `MemoryEventType.COMBAT_FAIL` 기록 (타입 없으면 `COMBAT` + "전투 실패" prefix)
- [x] **테스트**: 전투 완료 후 memory에 COMBAT 이벤트가 기록되는지 단위 테스트

### [E] Phase 11 테스트/빌드 통과
- [x] `combat.*` 테스트 전체 통과
- [x] `dialogue.*` 테스트 전체 통과
- [x] `./gradlew build --no-parallel` 통과

---

## Phase 12 체크리스트

### [F] AsyncDialogueOrchestrator 대화 품질 개선

- [x] **짧은 발화 인식**: `"응"`, `"ㅇㅇ"`, `"오케이"`, `"알겠어"` → `"네, 알겠어요!"` 즉시 응답
- [x] **미인식 발화 폴백**: 어떤 인텐트에도 안 걸리면 → `"잘 모르겠어요. 좀 더 구체적으로 말해줄래요?"`
- [x] **반복 발화 감지**: 5틱 이내 동일 발화 재입력 → `"방금도 같은 말 했잖아요?"`
- [x] **테스트** `AsyncDialogueOrchestratorDialogueQualityTest`:
  1. "응" → "알겠어요" 포함 응답
  2. "qqq" (미인식) → 폴백 메시지
  3. 동일 발화 반복 → 반복 감지 메시지

### [G] 전투 → 관찰 전환 안정화

- [x] `CompanionBrain`에서 `COMBAT_SUPPORT → OBSERVE_WORLD` 전환 감지 후  
  `ObservationReportHandler.resetAutonomousReportTimer()` 호출 (이미 있는 메서드)
- [x] 전환 후 **5초(100틱) 쿨다운**: 그 동안 자율 위협 보고 억제
- [x] 발화: `"전투 끝났어요. 주변 살피고 있을게요"`
- [x] **테스트**: 전투 종료 → 타이머 리셋 → 100틱 이내 보고 억제 단위 테스트

### [H] CombatController 상태 완전 초기화

- [x] `resetTransientCombatState()` 메서드 (없으면 신규, 있으면 강화):
  - `lockedTarget = null`
  - `targetLockTicks = 0`
  - `kitingMode = false`
  - `kitingDirectionTick = 0`
  - 기존 pending loot / aggression level 초기화
- [x] `handleInput()` 새 전투 시작 시 호출
- [x] **테스트**: 전투 시작 → 상태 설정 → 취소 → 상태 초기화 검증

### [I] NLU 골든셋 통합 테스트 확장

- [x] `KoreanIntentHeuristicsGoldenSetTest` (기존 파일)에 전투 케이스 10건 추가:
  - 크리퍼 우선 공격
  - 스켈레톤 kiting (발화 "활 쏘는 놈")
  - 보호 요청 ("막아줘", "방패막이")
  - 전투 스타일 ("신중하게", "공격적으로")
  - 혼합 명령 ("싸우면서 아이템도 주워")
- [x] 모든 케이스 subaction 정확도 확인

### [J] Phase 12 테스트/빌드 통과
- [x] 전체 테스트 통과 (`./gradlew test --no-parallel`)
- [x] `./gradlew build --no-parallel` 통과

---

## 완료 후 처리
- [x] 이 파일 체크리스트 [x] 처리
- [x] `coordination/STATE.md` Phase 11, 12 완료 표시

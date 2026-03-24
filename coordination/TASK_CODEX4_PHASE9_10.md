# CODEX4 지시서 — Phase 9 + Phase 10 (탐색/자율 완성도 → 고급 연동)

## 세션 시작 루틴
1. `coordination/STATE.md` 읽기
2. `coordination/TASK_CODEX4.md` 에서 Phase 8 완료 항목 확인
3. 이 파일의 체크리스트 순서대로 실행

## 소유 파일
- `src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java`
- `src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java`
- `src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java`
- `src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java`
- `src/test/java/dev/aicompanion/mod/gather/` (신규 테스트)

## 이번 세션 진행 메모 (2026-03-17)
- 구현 완료:
  - `[A]` `ObservationReportHandler.tickAutonomousObservation()`에 안전 우선 idle help 추가
  - `[B]` `ExplorationController`가 requested anchor를 실제 목적지로 사용하고 도착/위험/불가를 truthful report
  - `[C]` `FarmingTaskController`에 till → plant 체인, 단계별 한국어 완료/abort 알림, 연속 실패 회피 추가
  - `[D]` `TradeTaskController`에 offer 선택, 비용 차감, 인벤토리 검증 기반 거래 완료 흐름 추가
  - `[F]` `UtilityTaskController`에 portal enter 검증과 jukebox/redstone 알림 보강
  - `[G]` `FarmingTaskController`, `AnimalTaskController`, `TradeTaskController`에 연속 실패 전략 전환 기초 추가
  - `[H]` `AnimalTaskController`에 breed 재료/마릿수 검증과 한국어 보고 추가
  - `[I]` gather 시나리오 helper 테스트 추가
- 검증 blocker:
  - `./gradlew test` / `./gradlew build` 는 sandbox 소켓 제한 때문에 daemon/bootstrap 단계에서 차단됨
  - 별도 `javac` 확인에서는 CODEX4 변경 외부의 기존 main 소스 컴파일 오류 25개가 함께 드러남
- 따라서 `[E]`, `[J]`의 Gradle 통과/완료 마킹은 이번 세션에서 처리하지 않음

---

## Phase 9 — 탐색/자율 완성도

### [A] autonomy.idle_help_near_owner — CompanionBrain tick 연결 ★최우선
Phase 8에서 TASK_CODEX4.md [B] 항목이 미완료([  ])로 남아 있음.

작업 전 읽을 파일:
1. `src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java` — tick() 메서드 전체
2. `src/main/java/dev/aicompanion/mod/observation/ObservationReportHandler.java` — tickAutonomousObservation()
3. `src/main/java/dev/aicompanion/mod/gather/GatherController.java` — ItemEntity 픽업 로직

구현 목표:
- CompanionBrain.tick()에서 directive == OBSERVE_WORLD 일 때 자율 보조 tick 호출 추가
- 자율 보조 로직 (AutonomyHelper 또는 CompanionBrain 내부에 구현):
  - 1200 tick 주기 카운터
  - 주인 반경 8블록 내 ItemEntity 존재 시 → navigation 이동 후 pickup
  - 주인 반경 8블록 내 mature CropBlock 존재 시 → breakBlock(crop, true, companion)
  - hostile entity 감지 시 → 자율 행동 건너뜀 (안전 우선)
  - 행동 실행 시 플레이어에게 짧은 알림 ("바닥 아이템 주웠어요" / "작물 수확했어요")
- 주의: CompanionBrain은 CODEX4 직접 소유 파일이 아님
  - 수정 필요하면 `// TODO(CODEX4→LEAD): autonomy tick 연결 필요` 주석 추가 후 팀장에게 알릴 것
  - 또는 ObservationReportHandler에 autonomy 로직을 포함시켜 기존 tickAutonomousObservation 확장

테스트:
- tick 1200 + ItemEntity 존재 + hostile 없음 → pickup 시도 확인
- tick 1200 + hostile 존재 → 자율 행동 건너뜀 확인
- tick 1199 → 행동 없음 확인

### [B] explore.directed_move — 도착 감지 + 완료 보고 강화
작업 전 읽을 파일:
1. `src/main/java/dev/aicompanion/mod/action/ActionRegistry.java` — applyMoveTo(), applyExplore()
2. `src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java` — MOVE_TO, EXPLORE_WORLD directive

확인 및 구현:
- 이동 명령 후 실제 도착 감지 로직 있는지 확인
  - `companion.getNavigation().isIdle() && isCloseEnough(destination)` 조건
- 도착 시 truthful 완료 보고: "목적지에 도착했어요 (X, Y, Z)"
- 도달 불가 시 abort: "그 위치로 갈 수 없어요"
- 이동 중 위험 감지 시 중단 + 보고: "가는 길에 위험해서 멈췄어요"
- 테스트:
  - navigation.isIdle() + 목적지 2블록 이내 → 도착 메시지 확인
  - navigation path 없음 → abort 메시지 확인

### [C] FarmingTaskController 전체 농업 사이클 체인
- 현재 HarvestRipe → pickup 구현 확인 (Phase 8에서 완료됨)
- 추가: till_soil → plant_seed → (시간 경과) → harvest_ripe 전체 체인
  - "밀 밭 만들어줘" → till_soil → plant_seed(wheat_seeds) 연속 실행
  - 각 단계 완료 시 보고: "땅 갈기 완료", "씨앗 심기 완료"
- till_soil: 주변 흙/잔디 블록 → FARMLAND 변환 (반경 3블록)
- plant_seed: FARMLAND 위 빈 공간에 씨앗 심기
- 인벤토리에 씨앗 없으면 truthful abort: "씨앗이 없어요"
- 테스트:
  - DIRT 블록 3개 → till_soil → FARMLAND 3개로 변환 확인
  - FARMLAND + 씨앗 인벤토리 → plant_seed → WHEAT 블록 생성 확인

### [D] TradeTaskController 주민 거래 흐름 검증
- TradeTaskController 전체 코드 읽기
- "에메랄드로 빵 사줘", "주민이랑 거래해줘" 발화 → TradeTaskController 진입 경로 확인
- 거래 흐름:
  1. 주민(VillagerEntity) 탐색
  2. 거래 가능한 offer 목록 확인
  3. 인벤토리에 거래 재료 있는지 확인
  4. 거래 실행 후 결과 보고: "빵 2개를 에메랄드 1개에 거래했어요"
- 주민 없으면: "주변에 주민이 없어요"
- 재료 부족: "에메랄드가 부족해요"
- 테스트: VillagerEntity mock → offer 1개 → 거래 실행 흐름 단위 테스트

### [E] Phase 9 검증
- `./gradlew test --no-parallel` 통과
- `./gradlew build --no-parallel` 통과
- STATE.md CODEX4 Phase 9 완료 표시

---

## Phase 10 — 유틸리티 + 학습 기초

### [F] UtilityTaskController 기능 검증 ★최우선
작업 전 읽을 파일: `src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java` 전체

확인 항목:
- 음악(jukebox) 기능: 레코드 디스크 인벤토리 확인 → 주크박스 찾기 → 디스크 투입
- 포탈(portal) 기능: 네더 포탈 블록 탐색 → 이동 → 포탈 통과 확인
- 레드스톤(redstone) 기능: 레버/버튼 상호작용
- 각 기능별 truthful abort 메시지 확인 (재료 없음, 포탈 없음 등)
- 누락된 기능 있으면 기본 구현 추가
- 테스트: 각 기능 1개 이상 단위 테스트

### [G] learning.failure_avoidance_after_visible_stability.v1 기초 구현
`coordination/VISIBLE_BACKLOG.md`의 마지막 항목 (G family)

구현 방향:
- 실패 패턴 기록: CompanionTask가 실패로 끝날 때 실패 이유를 간단히 기록
  - 예: `FailureMemory { taskType, failReason, location, timestamp }`
  - FarmingTaskController, AnimalTaskController 내부에 실패 카운터 추가
- 동일 작업 3회 이상 연속 실패 시 → 다른 전략 시도 또는 포기
  - 예: 같은 위치 채굴 3회 실패 → 해당 위치 블랙리스트에 추가
  - 동물 사냥 3회 실패 → "저 동물은 잡기 어려워요. 다른 동물을 찾아볼게요"
- 구현 위치: 각 TaskController 내부에 `private int consecutiveFailures = 0;`
- 테스트:
  - 3회 연속 실패 → 포기 메시지 또는 전략 전환 확인
  - 성공 1번 후 실패 카운터 리셋 확인

### [H] AnimalTaskController 번식/교배 완성도 검증
- "소 번식시켜줘", "닭 교배해줘" 발화 → breed subaction 진입 확인
- 번식 재료(밀, 씨앗 등) 인벤토리 확인 → 동물 2마리 이상 근처에 있는지 확인
- `entity.isBreedingItem(stack)` 또는 동등 API로 재료 검증
- 번식 실행 후: "소 번식을 시작했어요"
- 동물 1마리만 있는 경우: "번식하려면 같은 종류가 2마리 이상 필요해요"
- 테스트: 동물 2마리 + 재료 있음 → breed 시도 확인

### [I] 전체 gather 도메인 통합 시나리오 테스트
다음 시나리오를 각각 단위 테스트로 커버:
- "밭 만들고 밀 심어줘" → till_soil → plant_seed 체인
- "주변 작물 수확하고 상자에 넣어줘" → harvest → store_chest 체인 (InventoryController 연계)
- "소 잡고 고기 주워줘" → animal kill → loot pickup 체인
- 각 체인에서 중간 단계 실패 시 truthful 보고 확인

### [J] Phase 10 검증
- `./gradlew test --no-parallel` 통과
- `./gradlew build --no-parallel` 통과
- TASK_CODEX4_PHASE9_10.md 전체 [x] 처리
- STATE.md CODEX4 Phase 10 완료 표시
- VISIBLE_BACKLOG.md 항목 G(learning) 완료 표시

---

## 검증 명령
```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel
```

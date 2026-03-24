# CODEX3 지시서 — 건축/관찰 도메인 (Phase 2 → Phase 4 완주)

## 세션 시작 루틴
1. `coordination/STATE.md` 읽기 → 현재 단계 확인
2. 이 파일의 체크리스트 확인 → 미완료 항목부터 시작
3. 이어지는 세션이면 DESIGN.md 읽지 말 것

---

## 소유 파일
- `src/main/java/dev/aicompanion/mod/build/BuildController.java`
- `src/main/java/dev/aicompanion/mod/observation/ObservationReportHandler.java`
- `src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java` (Phase 4 신규)
- `src/test/java/dev/aicompanion/mod/build/` (새 테스트 파일)
- `src/test/java/dev/aicompanion/mod/observation/` (새 테스트 파일)

---

## 작업 전 반드시 읽을 파일
1. `coordination/STATE.md`
2. `src/main/java/dev/aicompanion/mod/build/BuildController.java`
3. `src/main/java/dev/aicompanion/mod/observation/ObservationReportHandler.java`
4. `src/main/java/dev/aicompanion/mod/action/ActionRegistry.java` (applyObserve 부분)
5. `src/main/java/dev/aicompanion/mod/dialogue/RegistryLexicon.java`

---

## Phase 2 작업 목록

### [A] BuildController 서브액션 확장
- [x] place_utility: 단일 블록 설치
- [x] light_area: 횃불/조명 배치
- [x] bridge_gap: 다리/발판
- [x] wall_or_fence: 벽/울타리
- [x] repair_damage: 수리/구멍 메우기
- [x] cancel_build: 건축 중단

### [B] BuildController 테스트
- [x] place_utility: 인벤토리 없을 때 실패 처리
- [x] light_area: 어두운 위치 탐색 범위
- [x] bridge_gap: 발판 블록 선택 우선순위

### [C] ObservationReportHandler 생성
- [x] reportInventory(CompanionEntity) → 인벤토리 내용 텍스트
- [x] reportTimeWeather(ServerWorld) → 시간/날씨 텍스트
- [x] countEntities(CompanionEntity, String filter) → 주변 엔티티 수
- [x] inspectTarget(CompanionEntity) → 시선 대상 블록/엔티티 정보
- [x] ActionRegistry 연결 지점에 TODO 주석 추가

---

## Phase 3 작업 목록

### [D] ObservationReportHandler — 실제 구현 보강
- [x] `reportInventory()` 현재 상태 확인
  - 실제 CompanionEntity 인벤토리 순회하여 아이템 종류별 수량 집계
  - 결과: "곡괭이 1, 석탄 12, 횃불 8, 빈 슬롯 23" 형태 문자열 반환
- [x] `reportTimeWeather()` 현재 상태 확인
  - world.getTimeOfDay() 기반 낮/밤/새벽/황혼 판별
  - world.isRaining(), world.isThundering() 기반 날씨 텍스트
  - 결과: "지금은 밤이고 비가 와요" 형태
- [x] `countEntities()` 현재 상태 확인
  - RegistryLexicon.resolveEntity(filter)로 타겟 ID 변환
  - 주변 32블록 내 해당 엔티티 탐색 및 카운트
- [x] `inspectTarget()` 현재 상태 확인
  - companion의 시선 방향 레이캐스트 → 블록/엔티티 확인
  - 블록이면 블록 이름, 엔티티면 엔티티 타입 + 체력 반환

### [E] ObservationReportHandler 테스트
- [x] `reportTimeWeather`: 낮(0~12000 tick) → "낮" 포함 확인
- [x] `reportTimeWeather`: 밤(13000~24000 tick) → "밤" 포함 확인
- [x] `countEntities`: 빈 엔티티 목록 → 0 반환 확인

### [F] BuildController — 재료 부족 시 보고 개선
- [x] 각 서브액션에서 인벤토리 재료 부족 시
  - 현재: 단순 실패
  - 개선: 필요 재료 이름과 수량을 CompanionTask result에 기록
  - `"blocked_reason": "missing_material:torch:5"` 형태

---

## Phase 4 작업 목록

### [G] ContextResolver 신규 구현
위치: `src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java`

- [x] 목적: "이거/저기/그 상자/아까 그 나무" 같은 지시어를 실제 위치/엔티티로 변환
- [x] 구현할 메서드:
  - `resolveLocation(String text, CompanionEntity companion)` → BlockPos 또는 null
    - "여기" → companion.getBlockPos()
    - "저기", "저쪽" → companion 시선 방향 레이캐스트 결과
    - "플레이어 앞" → owner.getBlockPos().offset(owner.getHorizontalFacing())
  - `resolveEntity(String text, CompanionEntity companion)` → Entity 또는 null
    - "저 몹", "저기 있는 거" → companion 시선 방향 레이캐스트 엔티티
    - "가장 가까운 [엔티티명]" → 주변 스캔 후 최근접
  - `resolveContainer(String text, CompanionEntity companion)` → BlockPos 또는 null
    - "이 상자", "저 배럴" → 시선 대상 컨테이너 블록
    - "집 상자" → MemorySystem에서 "home" POI 근처 상자 탐색
- [ ] KoreanIntentHeuristics에서 slots에 raw location text 들어오면 ContextResolver가 실제 좌표로 변환하는 흐름
  - 소유권 범위 밖 파일이라 후속 연결 필요

### [H] ContextResolver 테스트
- [x] "여기" → companion 위치 반환 테스트
- [x] 레이캐스트 방향 계산 단위 테스트
- [x] null 안전성 테스트 (레이캐스트 미스 시 null 반환)

### [I] 최종 테스트 & 검증
- [x] `./gradlew test --tests "dev.aicompanion.mod.build.Build*" --no-parallel` 통과
- [x] `./gradlew test --tests "dev.aicompanion.mod.observation.*" --no-parallel` 통과
- [x] `./gradlew build --no-parallel` 통과
- [x] STATE.md CODEX3 항목 전부 [x] 업데이트

---

## Phase 5 작업 목록 — blocked_reason 기록 + 종합 검증

### [J] DigController — CompanionTask params에 blocked_reason 기록
- [x] 작업 전 반드시 읽을 파일:
  1. `src/main/java/dev/aicompanion/mod/build/DigController.java` — 용암 감지 구간 (약 3960번대 라인)
  2. `src/main/java/dev/aicompanion/mod/task/CompanionTask.java` — params() 접근 방식 확인

- [x] 구현 목표:
  - DigController에서 용암 감지 후 작업 중단 시점에
    현재는 `recordRuntimeActionResultForActiveTask(false, summary, "blocked_reason", ...)` 만 호출
  - 추가로: `companion.getTaskQueue().peek().ifPresent(task -> task.params().addProperty("blocked_reason", "lava_detected"))` 호출
  - CompanionTask.params()가 deepCopy라서 수정 불가한 경우:
    - CompanionTask에 `setBlockedReason(String)` 메서드 추가 (params에 직접 기록)
    - 또는 CompanionTask에 별도 `blockedReason` 필드 추가 후 getter/setter

- [x] 주의: CompanionTask는 소유권 표에 없으나 task/ 패키지 수정은 CODEX3 허가

- [x] 테스트:
  - 용암 감지 후 task.params()에 "blocked_reason" 키가 존재하는지 단위 테스트 추가

### [K] 종합 검증 (CODEX1, CODEX2 완료 후 실행)
CODEX1, CODEX2가 작업 완료 표시한 것을 확인한 후 아래를 순서대로 실행:

- [x] `./gradlew test --no-parallel` 전체 통과 확인
- [x] 실패하는 테스트 있으면 원인 파악 후 메모만 남기기 (수정은 해당 코덱스에 전달)
- [x] `./gradlew build --no-parallel` 통과 확인
- [x] `coordination/STATE.md` 업데이트:
  - CODEX1 Phase 5 [J][K] 완료 여부
  - CODEX2 Phase 5 [J][K] 완료 여부
  - CODEX3 Phase 5 [J][K] 완료 여부
  - 현재 단계: Phase 5 완료 / 다음 단계: Phase 6 계획 대기 (팀장 판단)

---

## 검증 명령
```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test \
  --tests "dev.aicompanion.mod.build.Build*" \
  --tests "dev.aicompanion.mod.observation.*" \
  --no-parallel

GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel
```

---

## 완료 후 할 일
1. 이 파일 체크리스트 [x] 처리
2. `coordination/STATE.md` CODEX3 항목 업데이트
3. ActionRegistry 연결 필요 지점: `// TODO(CODEX3→LEAD): OBSERVE_WORLD → ObservationReportHandler 연결` 주석

---

## Phase 6 작업 목록 — 건축/관찰/대화 완성도

> 우선순위 순서대로 수행. 모두 완료 후 [P] 검증 실행.

### [L] LLM 프롬프트 — 새 액션 인지 업데이트 ★최우선
LLM이 PROTECT_PLAYER, STOP_COMBAT, PICKUP_DROPS, OBSERVE_WORLD subaction들을
모르면 자연어 응답만 하고 액션을 트리거하지 않음. 시스템 프롬프트에 추가.

- [x] 작업 전 읽을 파일:
  1. `src/main/java/dev/aicompanion/mod/dialogue/` 내 LLM 클라이언트 또는 프롬프트 파일
     — `OpenAiDialogueModelClient.java` 또는 `AsyncDialogueOrchestrator.java` 중 시스템 프롬프트 위치 확인
  2. `src/main/java/dev/aicompanion/mod/action/ActionRegistry.java` — 등록된 액션 ID 목록 확인

- [x] 구현 목표:
  - 시스템 프롬프트(또는 action schema JSON) 내 액션 목록에 추가:
    - `PROTECT_PLAYER` — "플레이어 보호 모드. 주변 적 우선 공격"
    - `STOP_COMBAT` — "전투 중단. 현재 타겟 해제"
    - `PICKUP_DROPS` — "바닥 아이템 수집. item_target 슬롯 선택"
    - `OBSERVE_WORLD` subactions: `scan_area`, `inventory_report`, `report_time_weather`, `inspect_target`, `count_entities`
  - 기존 프롬프트 형식 유지. 추가만 할 것.

- [x] 테스트: 프롬프트 문자열에 "PROTECT_PLAYER", "STOP_COMBAT", "OBSERVE_WORLD" 포함 여부 단위 확인
  (문자열 contains 검사로도 충분)

---

### [M] ObservationReportHandler — 자율 관찰 틱
companion이 OBSERVE_WORLD 상태일 때 60초(1200 tick)마다 자동으로 주변을 스캔하여
플레이어에게 보고하는 기능.

- [x] 작업 전 읽을 파일:
  1. `src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java` — tick() 진입점, directive 체크 위치
  2. `src/main/java/dev/aicompanion/mod/observation/ObservationReportHandler.java` — 기존 메서드
  3. `src/main/java/dev/aicompanion/mod/behavior/CompanionBehaviorSettings.java` — getCurrentDirective()

- [x] 구현:
  - `ObservationReportHandler`에 `private int ticksSinceLastReport = 0;` 카운터 추가
  - `tickAutonomousObservation(CompanionEntity companion)` 메서드:
    - `ticksSinceLastReport++`
    - 1200 tick 도달 시 리셋 후 `countEntities(companion, "hostile")` 결과 플레이어에게 전송
    - 적 0마리면 침묵, 1마리 이상이면 "주변에 [N]마리 있어요" 전송
  - `CompanionBrain.tick()` 또는 동등한 위치에서 directive == OBSERVE_WORLD 일 때 호출

- [x] 테스트:
  - tick 1200 미만: 메시지 없음
  - tick 1200 이상 + hostile entity 존재 → 메시지 생성
  - tick 리셋 후 다시 1200 전까지 침묵

---

### [N] KoreanIntentHeuristics — remember_poi 구현
"여기 집으로 저장해줘", "이 위치 기억해" 등 POI 기억 요청이 현재 `unsupported`.

- [x] 작업 전 읽을 파일:
  1. `src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java` — POI/기억 관련 분기
  2. `src/main/java/dev/aicompanion/mod/ai/MemorySystem.java` (있으면) — POI 저장 API 확인
  3. `src/main/java/dev/aicompanion/mod/action/ActionRegistry.java` — OBSERVE_WORLD 또는 별도 MEMORY 액션 여부

- [x] 구현:
  - KoreanIntentHeuristics에서 "기억해", "저장해", "여기 집", "집으로 등록", "POI 저장" 키워드 감지 시
    → `simpleFree(..., "OBSERVE_WORLD", "heuristic-remember-poi")`
    → slots에 `"subaction": "remember_poi"`, `"poi_label": "home"` (또는 발화에서 추출)
  - ActionRegistry.applyObserve() switch 문에 `"remember_poi"` 케이스 추가:
    - MemorySystem API가 있으면 `memorySystem.storePoi("home", companion.getBlockPos())` 호출
    - 없으면 CompanionBehaviorSettings에 homePos 세터가 있는지 확인 후 적용
    - 플레이어에게 "현재 위치를 집으로 기억할게요" 전송
  - 소유권 주의: ActionRegistry 수정은 Phase 5 선례에 따라 CODEX3 허가 범위

- [x] 테스트:
  - "여기 집으로 저장해줘" → OBSERVE_WORLD 인텐트 + subaction=remember_poi 확인
  - remember_poi 케이스 실행 후 플레이어 메시지 전송 여부 확인

---

### [O] RegistryLexicon 확장 + NLU 골든셋 커버리지
현재 테스트되지 않은 엔티티/블록/아이템이 많고 골든셋 커버리지가 부족.

- [x] 작업 전 읽을 파일:
  1. `src/main/java/dev/aicompanion/mod/dialogue/RegistryLexicon.java` — 현재 등록 목록
  2. `src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java` — 현재 커버되는 케이스

- [x] 구현:
  - RegistryLexicon 추가 항목 (누락 확인 후 없는 것만):
    - 엔티티: `"phantom"(팬텀)`, `"drowned"(익사자)`, `"husk"(허스크)`, `"stray"(유랑자)`, `"witch"(마녀)`, `"ravager"(약탈자)`, `"pillager"(필라저)`
    - 블록: `"gravel"(자갈)`, `"clay"(점토)`, `"netherrack"(네더랙)`, `"basalt"(현무암)`, `"deepslate"(심층암)`, `"tuff"(응회암)`
    - 아이템: `"emerald"(에메랄드)`, `"lapis"(청금석)`, `"redstone"(레드스톤)`, `"quartz"(석영)`
  - NluGoldenSetTest에 10개 이상 신규 케이스 추가:
    - 새로 추가한 엔티티 타겟 전투 테스트
    - 새로 추가한 블록 채굴 테스트
    - remember_poi 테스트 (항목 [N] 연계)

- [ ] 테스트: `./gradlew test --tests "dev.aicompanion.mod.dialogue.*" --no-parallel` 전체 통과
  - 단독 실행은 Gradle 환경 초기화(`Could not determine a usable wildcard IP for this machine`)로 불안정
  - 전체 `./gradlew build --no-parallel`는 통과

---

### [P] Phase 6 검증
- [x] `./gradlew test --tests "dev.aicompanion.mod.build.Build*" --no-parallel` 통과
- [x] `./gradlew test --tests "dev.aicompanion.mod.observation.*" --no-parallel` 통과
- [ ] `./gradlew test --tests "dev.aicompanion.mod.dialogue.*" --no-parallel` 통과
- [x] `./gradlew build --no-parallel` 통과
- [x] 이 파일 [L][M][N][O][P] 체크리스트 [x] 처리
- [x] `coordination/STATE.md` CODEX3 Phase 6 완료 표시
  - 현재 검증 상태 (Phase 8 세션 기준):
    - `Build*` 테스트 통과 (신규 hollow_box/wall 테스트 포함)
    - `observation.*` 테스트 통과 (tickAutonomousObservation 단위 테스트 추가)
    - `build --no-parallel` 통과
    - `dialogue.*` 단독 실행은 Gradle 환경 초기화(`Could not determine a usable wildcard IP for this machine`)로 불안정 (전체 빌드에서는 통과)

---

## Phase 8 작업 목록 — build.simple_line_or_wall + small_shell + ContextResolver 보강

### [A] build.simple_line_or_wall.place_verify.v1 ★최우선
- [x] BuildController wall_or_fence 서브액션 흐름 검증:
  - planWallPlacements → worklist 생성 → inventoryController.consumeBuildingMaterial → world.setBlockState → completeBuild report
  - 재료 부족 시 blocked_reason + failBuild 호출 확인 (기존 코드에 이미 구현됨)
- [x] 신규 static 메서드 planLinearWallOffsets(int length, Direction facing) 추가
- [x] 테스트: wallOrFenceLinearWorklist_fiveBlocks — 5블록 워크리스트 크기 확인
- [x] 테스트: wallOrFenceMissingMaterialRecordsBlockedReason — blocked_reason 포맷 확인
- [x] 테스트: wallOrFenceMaterialSelectionPrefersAvailableMaterial — 재료 선택 확인

### [B] build.small_shell.from_instruction.v1 — small_structure/hollow_box 서브액션
- [x] BuildController에 small_structure / hollow_box 서브액션 추가
- [x] static hollowBoxOffsets(width, height, depth) 구현
- [x] static resolveHollowBoxDimensions(payload) 구현
- [x] planHollowBoxPlacements(companion, command) 구현
- [x] chooseHollowBoxMaterialTarget 구현
- [x] KoreanIntentHeuristics에 트리거 추가: "작은 집 지어줘", "간단한 구조물 만들어", "3×3 상자 만들어"
- [x] 테스트: hollowBoxOffsets_3x3x3_yields26Blocks (3^3 - 1^3 = 26)
- [x] 테스트: hollowBoxOffsets_fullySolidWhenOneDimensionIsOne
- [x] 테스트: hollowBoxDimensionsParsedFromPayload
- [x] 테스트: hollowBoxDimensionsDefaultTo3x3x3
- [x] 테스트: parseBuildCommandRecognizesSmallStructureSubaction

### [C] ContextResolver → ActionRegistry 연결 확인
- [x] ActionRegistry.applyBuild()에 이미 ContextResolver 연결됨 (location 슬롯 처리)
- [x] ActionRegistry.applyObserve() → rememberPointOfInterest에서 ContextResolver 사용 중
- [x] ContextResolver에 "위에"/"아래에" 방향 처리 추가
- [x] ContextResolver resolveLocation() null 안전성 확인 (companion == null, text == null 처리 OK)

### [D] ObservationReportHandler tickAutonomousObservation 단위 테스트
- [x] tick 1199: shouldSendAutonomousHostileReport(1199, 3) = false 확인
- [x] tick 1200 + hostile > 0: shouldSendAutonomousHostileReport(1200, 2) = true 확인
- [x] tick 1200 + hostile = 0: 메시지 없음 확인
- [x] formatAutonomousHostileReport(2).contains("2마리") 확인

### [E] 건축/관찰 전체 테스트 & 빌드 검증
- [x] Build* 테스트 통과
- [x] observation.* 테스트 통과
- [x] ./gradlew build --no-parallel 통과

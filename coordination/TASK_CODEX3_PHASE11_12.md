# CODEX3 Phase 11+12 지시서 — 건축/관찰 고도화

> 예상 작업 시간: **50~70분**
> 소유 파일: `build/BuildController.java`, `observation/ObservationReportHandler.java`, `dialogue/ContextResolver.java`, `task/CompanionTask.java`
> ActionRegistry 직접 수정 금지 (TODO 주석만)

---

## Phase 11 체크리스트

### [A] 건축 청사진 저장/재사용 `build.blueprint_save_reuse.v1`

**배경**: 자주 짓는 구조물(집, 망루 등)을 저장하고 다른 위치에 재사용.

- [x] `BuildController`에 내부 레코드 정의:
  ```java
  record Blueprint(String label, List<BlockPos> offsets, String materialTarget)
  ```
- [x] `private final Map<String, Blueprint> blueprintRegistry = new LinkedHashMap<>()` 필드 추가
- [x] `saveBlueprint(String label, List<BlockPos> completedOffsets, String material)` 메서드 추가  
  → `blueprintRegistry.put(label, new Blueprint(label, offsets, material))`  
  → 발화: `"'집' 청사진 저장했어요"`
- [x] `loadBlueprint(String label)` → Optional<Blueprint> 반환
- [x] `applyBlueprintAt(Blueprint bp, BlockPos anchor, CompanionEntity companion)` → 배치 큐 생성
- [x] KoreanIntentHeuristics: `"청사진 저장해줘"`, `"이 구조 저장해"` → `save_blueprint` subaction  
  `"저장된 X 지어줘"`, `"X 청사진으로 지어"` → `build_from_blueprint` subaction
- [x] ActionRegistry에 `// TODO(CODEX3→LEAD): SAVE_BLUEPRINT, BUILD_FROM_BLUEPRINT 등록 필요`
- [x] **테스트** `BuildControllerBlueprintTest` 신규:
  1. saveBlueprint → loadBlueprint → 오프셋 일치 확인
  2. 없는 label 로드 → Optional.empty()
  3. applyBlueprintAt → worklist 크기 오프셋 수와 일치

### [B] 손상 구조물 자동 수리 `build.repair_damage_auto.v1`

- [x] `scanForMissingBlocks(List<BlockPos> expectedOffsets, BlockPos anchor, String materialId, World world)` 추가  
  → 예상 위치에 해당 블록 없으면 → 누락 위치 목록 반환
- [x] KoreanIntentHeuristics: `"수리해줘"`, `"벽 고쳐줘"`, `"부서진 거 고쳐"` → `repair_damage` subaction
- [x] `startRepair(companion, expectedOffsets, anchor, materialId)` 구현  
  → `scanForMissingBlocks()` 후 누락 블록을 worklist에 추가
- [x] 발화: `"벽에 구멍 3군데 발견했어요. 수리 시작할게요"` (감지된 수 포함)
- [x] 완료 발화: `"수리 완료! N블록 복구했어요"`
- [x] **테스트** `BuildControllerRepairTest` 신규:
  1. 기대 5블록 중 2개 없음 → 누락 2개 반환
  2. 모두 있음 → 누락 0개
  3. 다른 재료 있음 (예: 흙 대신 돌) → 누락으로 처리

### [C] ObservationReportHandler 보고 품질 개선

**배경**: 현재 `hostile 3마리` 수준. 종류별 분류 필요.

- [x] `formatEntityBreakdown(List<String> entityIds)` 메서드 추가  
  → `"zombie 3, skeleton 1, creeper 1"` 형식
- [x] `generateThreatReport(CompanionPerceptionSnapshot snap)` 개선:
  - 크리퍼 있으면 → `[위험] 크리퍼 접근 중!` 앞에 붙임
  - 근접 위협 (거리 < 5) → `[긴박]` 태그
- [x] `tickAutonomousObservation()` 에 위 개선된 보고 형식 사용
- [x] 발화 예시: `"주변에 좀비 2마리, 스켈레톤 1마리 있어요. [위험] 크리퍼도 보여요!"`
- [x] **테스트** `ObservationReportHandlerPhase11Test` 신규:
  1. `formatEntityBreakdown(["zombie","zombie","skeleton"])` → `"zombie 2, skeleton 1"`
  2. 크리퍼 포함 목록 → `[위험]` 접두사
  3. 빈 목록 → 적절한 폴백

### [D] ContextResolver 최근 방문 POI 실제 연결

**배경**: ContextResolver에 "아까 그 위치" 패턴 이미 있음 (163~167줄). 
그런데 실제로 MemorySystem POI를 조회하지 않고 고정 문자열만 체크함.

- [x] `ContextResolver.resolve(text, companion)` 메서드에 "아까 그 위치" 매칭 시:
  → `companion.getMemorySystem().snapshotPointsOfInterest()`에서  
  → `lastSeenGameTime` 기준 최근 POI 1개 반환
  → 그 POI의 `position()` 을 해석 결과에 포함
- [x] 최근 방문 없으면 → `"아직 기억하는 위치가 없어요"` 발화 helper 추가
- [x] **테스트** `ContextResolverRecentLocationTest` 신규:
  1. POI 2개 있을 때 최근 것 반환
  2. POI 없을 때 폴백 메시지
  3. 패턴 매칭: "아까 거기", "방금 전 그곳" → recent POI 경로 진입

### [E] Phase 11 테스트/빌드 통과
- [ ] `build.Build*` 테스트 전체 통과
- [ ] `observation.*` 테스트 전체 통과
- [ ] `./gradlew build --no-parallel` 통과
  메모: 타깃 테스트 명령은 Gradle daemon socket 제한으로 시작 단계에서 재실행 실패. `build`/`test` 재시도 중에는 현재 저장소의 cross-domain test compile/runtime failure도 함께 확인됨.

---

## Phase 12 체크리스트

### [F] MemorySystem POI 저장/조회 round-trip 테스트

- [x] `MemorySystemPoiRoundTripTest` 신규 파일:
  1. `rememberPointOfInterest("home", "집", pos, gameTime)` → `snapshotPointsOfInterest()` 에 포함
  2. 같은 kind+pos 중복 등록 → `sightings` 증가, 중복 POI 없음
  3. `refresh()` 호출 → `lastSeenGameTime` 업데이트 확인
  4. NBT 직렬화 (`toNbt()`) → 역직렬화 (`fromNbt()`) → 모든 필드 동일

### [G] 건축 장애물 처리 개선

- [x] `BuildController`에 `private int skippedObstacles` 필드 추가
- [x] 블록 배치 실패 (위치 막힘) → `skippedObstacles++` + `blockedReason` 기록
- [x] 완료 메시지에 skipped 수 포함: `"15블록 배치, 2블록 장애물로 건너뜀"`
- [x] 연속 5회 이상 장애물 → abort + `"계속 막혀서 포기할게요"` 발화
- [x] **테스트** `BuildControllerObstacleTest` (기존 또는 신규):
  1. 1번 실패 → skippedObstacles = 1
  2. 5번 연속 실패 → abort
  3. 완료 메시지에 skip count 포함

### [H] CompanionTask result → AgentLoop 피드백

**배경**: 구 경로(ActionRegistry)의 작업 완료 결과가 AgentLoop lastTaskResults에 안 들어감.

- [x] `CompanionTask`에 `String resultSummary` 필드 추가 (getter/setter)
- [x] `ActionRegistry`에서 작업 완료 시 `companion.getBrainBridge().setLastTaskResult(summary)` 호출  
  (BrainBridge 없으면 `// TODO(CODEX3→LEAD): lastTaskResult 전달 연결 필요` 주석)
- [x] **테스트** `CompanionTaskResultTest` 신규:
  1. task 완료 후 resultSummary 설정
  2. resultSummary null → 빈 문자열 반환 (NPE 방지)

### [I] 통합 건축/관찰 시나리오 테스트 3종

`BuildObserveIntegrationTest` 신규:
1. **시나리오 1**: 5블록 벽 → 2블록 손상 → scanForMissingBlocks → 2개 누락 → 수리 큐 생성
2. **시나리오 2**: saveBlueprint → loadBlueprint → applyBlueprintAt → worklist 크기 일치
3. **시나리오 3**: POI 저장 → "아까 그 위치" 발화 → 해당 POI 위치 반환

### [J] Phase 12 테스트/빌드 통과
- [ ] 전체 테스트 통과 (`./gradlew test --no-parallel`)
- [ ] `./gradlew build --no-parallel` 통과
  메모: `compileJava`, `compileClientJava`, `compileTestJava` 일부 경로까지는 진행 확인. 다만 현재 저장소에는 `DigGatherIntegrationTest`, `GatherControllerProgressTest`, `CombatControllerMultiTargetTest`, `KoreanIntentHeuristicsPhase11CombatTest`, `NluGoldenSetTest` 등 cross-domain 실패가 남아 있음.

---

## 완료 후 처리
- [ ] 이 파일 체크리스트 [x] 처리
- [ ] `coordination/STATE.md` Phase 11, 12 완료 표시

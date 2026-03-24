# TASK_CODEX2_PHASE38 — 대형 지시서 (50개 작업)

> **소유권**: `build/DigController`, `build/BuildController`, `gather/GatherController`, `memory/MemorySystem`, `build/ProceduralHouseGenerator`, `build/StructureTemplate`
> **금지**: 자연어 문자열 직접 삽입 금지(status code만), NLU 황금 테스트셋 추가 없음, RegistryLexicon은 synonym→canonical ID 매핑만
> **빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
> **절대 하드코딩 금지** — 임계값/상수는 `static final` 상수로 선언
> **각 기능은 테스트 코드로 검증** (최소 3개 테스트 케이스)

---

## 최종 목표

이 모드의 AI 동반자가 마치 사람이 플레이하는 것처럼 보이도록:
- **변칙성**: 매번 똑같이 행동하지 않음 (채굴 패턴 교번, 건축 재료 선택 편차)
- **자율성**: 플레이어 지시 없이도 스스로 판단하고 행동 (자원 부족 감지, 자동 수집)
- **자연스러운 대화**: 상황에 맞는 보고 (진행률, 발견 알림)
- **실수와 학습**: 수집 실패 패턴 기억, 채굴 경로 개선

---

## A. BuildController + ProceduralHouseGenerator 완전체 (20가지)

### A-01. StructureTemplate.fromRequest() 파싱 확장 — FORT 추가

**파일**: `build/StructureTemplate.java` (수정)

**목표**:
- `StructureTemplate` enum에 `FORT` 값 추가
- `fromRequest()`에서 "요새", "fortress", "성", "castle" 키워드 → `FORT` 반환
- 기존 SMALL_HUT/CABIN/HOUSE/TOWER/WALL 매핑 유지

**추가/수정 메서드**:
```
StructureTemplate.FORT  // 새 enum 값
StructureTemplate.fromRequest(String request) // 기존 메서드에 FORT 분기 추가
```

**테스트** (`build/StructureTemplateFortTest.java`):
1. "요새 만들어줘" → fromRequest() == FORT
2. "castle 지어줘" → fromRequest() == FORT
3. "집 지어줘" → fromRequest() == HOUSE (기존 동작 유지)

---

### A-02. FORT 템플릿 15x8x15 생성 알고리즘

**파일**: `build/ProceduralHouseGenerator.java` (수정)

**목표**:
- `generate()` switch에 `FORT` 케이스 추가
- `generateFort(MaterialPalette palette)` 메서드 구현: 15x8x15 크기
  - 바닥 레이어 (15x15)
  - 벽 높이 7블록, 벽 두께 2블록 (이중벽)
  - 4 모서리에 3x3 탑 (높이 +2)
  - 전면 3블록 폭 정문 (높이 3)
  - 상단 성벽 (merlon 패턴)

**추가 메서드**:
```
ProceduralHouseGenerator.generateFort(MaterialPalette palette) → List<StructurePlacement>
```

**테스트** (`build/ProceduralFortGeneratorTest.java`):
1. generateFort() 결과가 비어 있지 않음
2. 바닥 레이어 블록 수 == 15 * 15 = 225
3. 전체 높이 중 최대 y 오프셋 >= 9 (탑 높이 포함)

---

### A-03. 건축 전 재료 보유량 체크 메서드

**파일**: `build/BuildController.java` (수정)

**목표**:
- `computeRequiredMaterials(List<StructurePlacement> placements)` → `Map<String, Integer>` 반환
- BlockState → canonical block ID로 변환, 수량 집계
- 동반자 인벤토리와 비교할 수 있도록 Registries.BLOCK.getId() 사용

**추가 메서드**:
```
BuildController.computeRequiredMaterials(List<StructurePlacement> placements) → Map<String, Integer>
```

**테스트** (`build/BuildMaterialsCheckTest.java`):
1. 빈 placements → 빈 맵 반환
2. 동일 블록 10개 → 맵에 해당 ID:10 엔트리
3. 서로 다른 블록 2종 → 맵에 2개 엔트리

---

### A-04. 부족한 재료 status code

**파일**: `build/BuildController.java` (수정)

**목표**:
- `checkMaterialShortage(CompanionEntity companion, Map<String, Integer> required)` → `Optional<String>`
- 인벤토리 내 보유량과 required 맵 비교
- 부족 시 `"build:materials_needed:<blockId>:<shortageCount>"` 형식 status code 반환
- 여러 재료 부족 시 가장 많이 부족한 것 우선

**추가 메서드**:
```
BuildController.checkMaterialShortage(CompanionEntity companion, Map<String, Integer> required) → Optional<String>
```

**테스트** (`build/BuildMaterialShortageTest.java`):
1. 모든 재료 충분 → Optional.empty()
2. oak_planks 24개 부족 → "build:materials_needed:oak_planks:24"
3. 여러 재료 부족 → 가장 많이 부족한 것의 status code

---

### A-05. MaterialPalette 자동 선택 (인벤토리 기반)

**파일**: `build/MaterialPalette.java` (수정), `build/BuildController.java` (수정)

**목표**:
- `MaterialPalette.autoSelect(CompanionEntity companion)` → 인벤토리에서 가장 많은 건축 블록 기반으로 팔레트 생성
- 나무 계열 블록 다수 → 나무 팔레트 (oak_planks/oak_log/oak_stairs/glass)
- 돌 계열 블록 다수 → 돌 팔레트 (cobblestone/stone_bricks/stone_slab/glass)
- 벽돌 계열 → 벽돌 팔레트
- 판단 기준: 카테고리별 합산 수량 비교

**추가 메서드**:
```
MaterialPalette.autoSelect(CompanionEntity companion) → MaterialPalette  // static factory
MaterialPalette.categorizeBlock(String blockId) → String  // "wood", "stone", "brick", "other"
```

**테스트** (`build/MaterialPaletteAutoSelectTest.java`):
1. oak_planks 64개 보유 → 나무 팔레트 선택 (wall == oak_planks)
2. cobblestone 64개 보유 → 돌 팔레트 선택
3. 빈 인벤토리 → 기본 팔레트 반환 (oak_planks 기본)

---

### A-06. 건축 진행률 추적

**파일**: `build/BuildController.java` (수정)

**목표**:
- 건축 중 매 블록 설치마다 진행률 갱신
- `placedCount` / `totalCount` 필드 추가
- 진행률 보고 status code: `"build:progress:placed=<n>:total=<m>"`
- 진행률 보고 주기: `PROGRESS_REPORT_INTERVAL` (기본 5블록마다)

**추가 필드/메서드**:
```
private int buildPlacedCount
private int buildTotalCount
static final int PROGRESS_REPORT_INTERVAL = 5
BuildController.getBuildProgressStatusCode() → String
BuildController.resetBuildProgress(int totalCount)
```

**테스트** (`build/BuildProgressTrackingTest.java`):
1. resetBuildProgress(30) → placed=0, total=30
2. 7블록 설치 후 → getBuildProgressStatusCode() == "build:progress:placed=7:total=30"
3. placed == total → 완료 상태 (추가 보고 없음)

---

### A-07. 건축 중단 후 재개

**파일**: `build/BuildController.java` (수정)

**목표**:
- `pausedBuildState` 필드 추가 (남은 placements 저장)
- `pauseBuild()` → 현재 진행 상태 저장, 건축 중단
- `resumeBuild()` → 저장된 상태에서 재개
- 중단 시 `"build:paused"`, 재개 시 `"build:resumed"` status code

**추가 필드/메서드**:
```
private List<StructurePlacement> pausedBuildState
private BlockPos pausedBuildOrigin
private int pausedBuildPlacedCount
BuildController.pauseBuild() → String  // status code
BuildController.resumeBuild(CompanionEntity companion) → String  // status code
BuildController.hasPausedBuild() → boolean
```

**테스트** (`build/BuildPauseResumeTest.java`):
1. pauseBuild() 호출 → hasPausedBuild() == true
2. resumeBuild() 호출 → hasPausedBuild() == false, 나머지 블록 설치 계속
3. 건축 중이 아닐 때 pauseBuild() → 무시 (예외 없음)

---

### A-08. 이미 존재하는 블록 감지 (덮어쓰기 방지)

**파일**: `build/BuildController.java` (수정)

**목표**:
- 블록 설치 전 해당 위치에 이미 동일한 블록이 있으면 스킵
- 다른 비공기 블록이 있으면 `"build:skip:block_exists"` 로그
- 빈 칸(air/cave_air)에만 설치
- 스킵된 블록은 진행률에 '설치 완료'로 카운트

**추가 메서드**:
```
BuildController.shouldPlaceBlock(ServerWorld world, BlockPos pos, BlockState target) → boolean
```

**테스트** (`build/BuildBlockExistsCheckTest.java`):
1. 대상 위치가 air → shouldPlaceBlock() == true
2. 대상 위치에 동일 블록 → shouldPlaceBlock() == false (이미 있음)
3. 대상 위치에 다른 비공기 블록 → shouldPlaceBlock() == false

---

### A-09. 경사면/물/용암 위 건축 회피

**파일**: `build/BuildController.java` (수정)

**목표**:
- 건축 시작 전 기반 영역 검사
- 물/용암 블록이 바닥 영역의 30% 이상이면 `"build:failed:underwater"` 또는 `"build:failed:lava_area"`
- 경사면(고도 차이 3 이상)이면 `"build:failed:slope_too_steep"`
- 안전한 경우만 건축 진행

**추가 메서드**:
```
BuildController.validateBuildSite(ServerWorld world, BlockPos origin, int width, int depth) → Optional<String>  // 실패 사유 status code
static final int MAX_SLOPE_DIFFERENCE = 3
static final double WATER_LAVA_THRESHOLD_RATIO = 0.30
```

**테스트** (`build/BuildSiteValidationTest.java`):
1. 평지 → validateBuildSite() == Optional.empty()
2. 물 50% 영역 → "build:failed:underwater"
3. 고도 차이 5 → "build:failed:slope_too_steep"

---

### A-10. 건축 후 내부 Torch 자동 설치

**파일**: `build/BuildController.java` (수정)

**목표**:
- 건축 완료 후 내부 밝기 레벨 검사
- 밝기 < `MIN_INTERIOR_LIGHT_LEVEL` (기본 7) 인 내부 바닥 위치에 Torch 설치
- Torch 설치 간격: 매 4블록 (불필요 중복 방지)
- 인벤토리에 Torch 있을 때만 설치

**추가 메서드**:
```
BuildController.placeTorchesInside(CompanionEntity companion, ServerWorld world, BlockPos origin, int width, int height, int depth)
static final int MIN_INTERIOR_LIGHT_LEVEL = 7
static final int TORCH_SPACING = 4
```

**테스트** (`build/BuildAutoTorchTest.java`):
1. 어두운 내부 → Torch 설치 위치 목록 비어 있지 않음
2. 이미 밝은 내부 → Torch 설치 필요 없음
3. Torch 간격이 TORCH_SPACING 이상 유지됨

---

### A-11. 건축 완료 후 POI kind="shelter" 자동 등록

**파일**: `build/BuildController.java` (수정)

**목표**:
- 건축 완료 시 `MemorySystem.rememberPointOfInterest("shelter", label, position, gameTime)` 호출
- label: 건축 템플릿 이름 (예: "HOUSE", "FORT")
- position: 건축 원점
- 이미 같은 위치에 shelter POI가 있으면 갱신 (refresh)

**추가 메서드**:
```
BuildController.registerShelterPoi(CompanionEntity companion, StructureTemplate template, BlockPos origin)
```

**테스트** (`build/BuildShelterPoiTest.java`):
1. HOUSE 건축 완료 → MemorySystem에 shelter POI 존재
2. 같은 위치 재건축 → POI sightings 증가 (중복 등록 아님)
3. FORT 건축 → label == "FORT"

---

### A-12. 건물 스타일 파라미터 (MaterialPalette 변형)

**파일**: `build/MaterialPalette.java` (수정)

**목표**:
- `MaterialPalette.ofStyle(String style)` static factory 메서드 추가
- "나무"/"wood" → oak_planks/oak_log/oak_stairs/glass_pane
- "돌"/"stone" → cobblestone/stone_bricks/stone_brick_slab/glass_pane
- "벽돌"/"brick" → bricks/brick_slab/brick_stairs/glass_pane
- 인식할 수 없는 스타일 → 기본 나무 팔레트

**추가 메서드**:
```
MaterialPalette.ofStyle(String style) → MaterialPalette  // static factory
```

**테스트** (`build/MaterialPaletteStyleTest.java`):
1. "나무" → wall == oak_planks 블록
2. "stone" → wall == cobblestone 블록
3. "알 수 없는 값" → 기본 나무 팔레트 반환

---

### A-13. 건물 크기 파라미터

**파일**: `build/ProceduralHouseGenerator.java` (수정), `build/BuildIntent.java` (수정)

**목표**:
- BuildIntent에 `sizeHint` 필드 추가 (nullable String)
- "큰 집"/"large" → 11x7x11
- "작은 집"/"small" → 5x4x5
- 기본(null) → 기존 크기 유지 (9x6x9 등)
- `ProceduralHouseGenerator.parseSizeHint(String sizeHint)` → int[3] {width, height, depth}

**추가 메서드**:
```
BuildIntent(String request, long variationSeed, String sizeHint)  // record 확장
ProceduralHouseGenerator.parseSizeHint(String sizeHint) → int[]  // {w, h, d}
```

**테스트** (`build/BuildSizeHintTest.java`):
1. "큰 집" → parseSizeHint() == {11, 7, 11}
2. "small" → parseSizeHint() == {5, 4, 5}
3. null → parseSizeHint() == {9, 6, 9} (기본값)

---

### A-14. 2층 건물 지원

**파일**: `build/ProceduralHouseGenerator.java` (수정)

**목표**:
- `generateTwoStoryHouse(MaterialPalette palette, int w, int d)` 메서드 추가
- 1층 벽 높이 4, 중간 바닥 레이어 1, 2층 벽 높이 4
- 2층 바닥: 벽 안쪽 전체에 floor 블록 설치
- 계단(stairs 블록) 1개소 설치 (건물 모서리)
- BuildIntent에 "2층"/"two_story" 감지 시 이 메서드 호출

**추가 메서드**:
```
ProceduralHouseGenerator.generateTwoStoryHouse(MaterialPalette palette, int w, int d) → List<StructurePlacement>
```

**테스트** (`build/TwoStoryHouseTest.java`):
1. generateTwoStoryHouse() 결과에 y=5 레벨 바닥 블록 포함
2. 전체 높이가 단층보다 높음 (최대 y >= 9)
3. 중간 바닥 레이어 블록 수 == (w-2) * (d-2)

---

### A-15. 울타리/펜스 외곽 추가 옵션

**파일**: `build/ProceduralHouseGenerator.java` (수정)

**목표**:
- `addFencePerimeter(List<StructurePlacement> base, int w, int d, int fenceOffset)` → 외곽에 울타리 블록 추가
- fenceOffset: 건물 벽으로부터 2블록 간격
- 울타리 높이 1블록 (oak_fence)
- 정문 위치에 fence_gate 1블록

**추가 메서드**:
```
ProceduralHouseGenerator.addFencePerimeter(List<StructurePlacement> base, int w, int d, int fenceOffset) → List<StructurePlacement>
static final int DEFAULT_FENCE_OFFSET = 2
```

**테스트** (`build/FencePerimeterTest.java`):
1. 5x5 건물에 fence 추가 → fence 블록 수 > 0
2. fence 위치가 건물 벽 외곽에 있음 (offset 확인)
3. fence_gate 위치가 정문 방향에 존재

---

### A-16. 건축 재료 절약 (이미 있는 블록 스킵)

**파일**: `build/BuildController.java` (수정)

**목표**:
- A-08의 shouldPlaceBlock()을 재료 계산에도 반영
- `computeActualRequiredMaterials(List<StructurePlacement> placements, ServerWorld world, BlockPos origin)` → 실제 설치 필요한 블록만 계산
- 이미 올바른 블록이 있는 위치 제외
- 절약된 블록 수 로그: `"build:materials_saved:<count>"`

**추가 메서드**:
```
BuildController.computeActualRequiredMaterials(List<StructurePlacement> placements, ServerWorld world, BlockPos origin) → Map<String, Integer>
```

**테스트** (`build/BuildMaterialSavingTest.java`):
1. 모두 빈 위치 → actualRequired == computeRequiredMaterials 결과와 동일
2. 절반이 이미 설치됨 → actualRequired 수량이 절반
3. 모두 설치됨 → actualRequired 빈 맵

---

### A-17. 건축 방향 자동 판단

**파일**: `build/BuildController.java` (수정)

**목표**:
- 플레이어가 바라보는 방향에 따라 건물 정면 방향 결정
- `determineBuildFacing(ServerPlayerEntity player)` → Direction
- 건물 정문이 플레이어 방향을 향하도록 좌표 변환
- `rotatePlacements(List<StructurePlacement> placements, Direction facing)` → 회전된 배치 목록

**추가 메서드**:
```
BuildController.determineBuildFacing(ServerPlayerEntity player) → Direction
BuildController.rotatePlacements(List<StructurePlacement> placements, Direction facing) → List<StructurePlacement>
```

**테스트** (`build/BuildFacingTest.java`):
1. 플레이어 남쪽 바라보기 → determineBuildFacing() == SOUTH
2. SOUTH facing → 원본과 동일 (기본 방향)
3. EAST facing → 좌표가 90도 회전됨

---

### A-18. 건축 실패 원인 세분화

**파일**: `build/BuildController.java` (수정)

**목표**:
- 건축 실패 시 구체적 원인 코드 반환
- `"build:failed:space_blocked"` — 공간에 비파괴 블록(bedrock 등) 존재
- `"build:failed:underwater"` — 물속 영역
- `"build:failed:no_materials"` — 재료 없음
- `"build:failed:too_far"` — 건축 위치가 동반자로부터 너무 멀음 (> 32블록)
- `BuildFailureReason` enum 정의

**추가 클래스/메서드**:
```
BuildFailureReason { SPACE_BLOCKED, UNDERWATER, LAVA_AREA, NO_MATERIALS, TOO_FAR, SLOPE_TOO_STEEP }
BuildFailureReason.toStatusCode() → String  // "build:failed:<name>"
static final double MAX_BUILD_DISTANCE = 32.0
```

**테스트** (`build/BuildFailureReasonTest.java`):
1. SPACE_BLOCKED.toStatusCode() == "build:failed:space_blocked"
2. UNDERWATER.toStatusCode() == "build:failed:underwater"
3. 모든 enum 값에 대해 toStatusCode()가 "build:failed:" 접두사를 가짐

---

### A-19. 건축 완성도 검증 메서드

**파일**: `build/BuildController.java` (수정)

**목표**:
- `validateStructure(ServerWorld world, BlockPos origin, List<StructurePlacement> placements)` → int (0~100 점수)
- 설치 예정 블록 vs 실제 세계 블록 비교
- 일치율 = (일치 블록 수 / 전체 블록 수) * 100
- 80% 이상이면 "완성", 50~80%이면 "부분 완성", 50% 미만이면 "미완성"

**추가 메서드**:
```
BuildController.validateStructure(ServerWorld world, BlockPos origin, List<StructurePlacement> placements) → int
static final int COMPLETION_THRESHOLD_FULL = 80
static final int COMPLETION_THRESHOLD_PARTIAL = 50
```

**테스트** (`build/BuildValidationTest.java`):
1. 모든 블록 일치 → 점수 100
2. 절반 일치 → 점수 50
3. 빈 placements → 점수 100 (검증할 것 없음)

---

### A-20. 건축 후 REPAIR_SCAN 자동 체인 트리거

**파일**: `build/BuildController.java` (수정)

**목표**:
- 건축 완료 후 validateStructure() 점수가 `COMPLETION_THRESHOLD_FULL` 미만이면 자동 수리 태스크 체인 등록
- CompanionTaskQueue에 REPAIR_SCAN 태스크 등록
- `"build:repair_scan_triggered:<score>"` status code
- 수리 태스크: 누락 블록 재설치

**추가 메서드**:
```
BuildController.triggerRepairScanIfNeeded(CompanionEntity companion, int completionScore, List<StructurePlacement> placements, BlockPos origin)
```

**테스트** (`build/BuildRepairScanTest.java`):
1. 점수 90 → 수리 태스크 미등록
2. 점수 60 → 수리 태스크 등록됨
3. 점수 30 → 수리 태스크 등록됨 + status code 포함 "build:repair_scan_triggered:30"

---

## B. DigController 채굴 지능 (15가지)

### B-01. 광석 밀도 맵 (주변 8블록 스캔)

**파일**: `build/DigController.java` (수정)

**목표**:
- `scanOreDensity(ServerWorld world, BlockPos center, int radius)` → `Map<Direction, Integer>`
- 주변 8방향(NSEW + 대각선)에서 광석 블록 수 스캔
- 가장 밀집한 방향을 채굴 우선 방향으로 결정
- `getBestMiningDirection(Map<Direction, Integer> densityMap)` → Direction

**추가 메서드**:
```
DigController.scanOreDensity(ServerWorld world, BlockPos center, int radius) → Map<String, Integer>  // "north", "south", "ne", "sw" 등
DigController.getBestMiningDirection(Map<String, Integer> densityMap) → String  // 방향 키
static final int ORE_SCAN_RADIUS = 8
```

**테스트** (`build/OreDensityScanTest.java`):
1. 빈 맵(광석 없음) → getBestMiningDirection() == null 또는 기본값
2. 북쪽에만 광석 5개 → getBestMiningDirection() == "north"
3. 동일 밀도 → 어느 방향이든 하나 반환 (NPE 없음)

---

### B-02. 최적 채굴 패턴: branch mining (2블록 간격)

**파일**: `build/DigController.java` (수정)

**목표**:
- `generateBranchMiningPath(BlockPos start, Direction mainAxis, int branchCount, int branchLength)` → `List<BlockPos>`
- 메인 통로에서 좌우로 2블록 간격 분기
- 분기 길이: `BRANCH_LENGTH` (기본 10블록)
- 분기 간격: `BRANCH_SPACING` (기본 2블록)

**추가 메서드**:
```
DigController.generateBranchMiningPath(BlockPos start, Direction mainAxis, int branchCount, int branchLength) → List<BlockPos>
static final int BRANCH_LENGTH = 10
static final int BRANCH_SPACING = 2
```

**테스트** (`build/BranchMiningPathTest.java`):
1. branchCount=3 → 결과 경로에 3*2=6개 분기 포함 (좌우)
2. 분기 간격이 BRANCH_SPACING 유지
3. 결과 리스트가 비어 있지 않음

---

### B-03. 도구 내구도 추적 → 교체 시점

**파일**: `build/DigController.java` (수정)

**목표**:
- `checkToolDurability(CompanionEntity companion)` → `Optional<String>`
- 장비된 곡괭이 내구도가 `TOOL_LOW_DURABILITY_THRESHOLD` (기본 10) 이하이면 경고
- status code: `"dig:tool_low:pickaxe:<remaining>"`
- 인벤토리에 교체 곡괭이가 있으면 자동 교체 권장

**추가 메서드**:
```
DigController.checkToolDurability(CompanionEntity companion) → Optional<String>
DigController.getToolRemainingDurability(ItemStack tool) → int
static final int TOOL_LOW_DURABILITY_THRESHOLD = 10
```

**테스트** (`build/ToolDurabilityCheckTest.java`):
1. 내구도 50 → Optional.empty()
2. 내구도 5 → "dig:tool_low:pickaxe:5"
3. 곡괭이 없음 → Optional.empty() (경고 대상 없음)

---

### B-04. 채굴 중 동굴 발견 → POI 등록

**파일**: `build/DigController.java` (수정)

**목표**:
- 채굴 중 전방 3블록이 air/cave_air이면 동굴 감지
- `detectCave(ServerWorld world, BlockPos miningFront)` → `Optional<BlockPos>`
- 동굴 감지 시 MemorySystem에 POI kind="cave" 등록
- status code: `"dig:cave_found"`

**추가 메서드**:
```
DigController.detectCave(ServerWorld world, BlockPos miningFront) → Optional<BlockPos>
static final int CAVE_DETECTION_DEPTH = 3
```

**테스트** (`build/CaveDetectionTest.java`):
1. 전방 3블록 모두 stone → Optional.empty()
2. 전방 2블록째 air → Optional present (cave 위치)
3. 동굴 감지 시 POI kind == "cave"

---

### B-05. 다이아/에메랄드 발견 시 status code

**파일**: `build/DigController.java` (수정)

**목표**:
- 채굴로 파괴한 블록이 희귀 광석이면 특별 알림
- 희귀 광석 목록: `RARE_ORE_IDS` Set (diamond_ore, deepslate_diamond_ore, emerald_ore, deepslate_emerald_ore, ancient_debris)
- status code: `"dig:rare_find:<oreType>:<count>"`
- count는 해당 세션에서 누적 발견 수

**추가 필드/메서드**:
```
private final Map<String, Integer> rareOreFindCounts = new HashMap<>()
DigController.recordRareFind(String oreId) → String  // status code
DigController.isRareOre(String blockId) → boolean
static final Set<String> RARE_ORE_IDS = Set.of("diamond_ore", "deepslate_diamond_ore", "emerald_ore", "deepslate_emerald_ore", "ancient_debris")
```

**테스트** (`build/RareOreFindTest.java`):
1. "diamond_ore" → isRareOre() == true
2. "iron_ore" → isRareOre() == false
3. diamond_ore 첫 발견 → "dig:rare_find:diamond_ore:1", 두 번째 → "dig:rare_find:diamond_ore:2"

---

### B-06. 채굴 y레벨 최적화

**파일**: `build/DigController.java` (수정)

**목표**:
- 광석별 최적 y레벨 테이블
- `getOptimalYLevel(String oreId)` → int
  - diamond → -59, iron → 16, gold → -16, coal → 96, emerald → 232, lapis → -1, redstone → -59, copper → 48
- 목표 광석 지정 시 해당 y레벨로 이동 안내
- 테이블은 `static final Map<String, Integer> OPTIMAL_Y_LEVELS`

**추가 메서드**:
```
DigController.getOptimalYLevel(String oreId) → int
static final Map<String, Integer> OPTIMAL_Y_LEVELS
static final int DEFAULT_MINING_Y_LEVEL = -59
```

**테스트** (`build/OptimalYLevelTest.java`):
1. "diamond_ore" → -59
2. "iron_ore" → 16
3. 알 수 없는 광석 → DEFAULT_MINING_Y_LEVEL

---

### B-07. 몹 스폰 가능 영역 → Torch 설치

**파일**: `build/DigController.java` (수정)

**목표**:
- 채굴 경로에서 밝기 레벨이 `MOB_SPAWN_LIGHT_THRESHOLD` (기본 0) 이하인 위치 감지
- 해당 위치에 Torch 자동 설치
- Torch 설치 간격: `MINING_TORCH_SPACING` (기본 8블록)
- 인벤토리에 Torch가 있을 때만

**추가 메서드**:
```
DigController.shouldPlaceTorch(ServerWorld world, BlockPos pos) → boolean
DigController.placeMiningTorch(CompanionEntity companion, ServerWorld world, BlockPos pos) → boolean
static final int MOB_SPAWN_LIGHT_THRESHOLD = 0
static final int MINING_TORCH_SPACING = 8
```

**테스트** (`build/MiningTorchPlacementTest.java`):
1. 밝기 0인 위치 → shouldPlaceTorch() == true
2. 밝기 7인 위치 → shouldPlaceTorch() == false
3. Torch 간격 8블록 이내에 이미 Torch → 설치 안 함

---

### B-08. 채굴 후 자동 정리 (cobblestone 버리기 옵션)

**파일**: `build/DigController.java` (수정)

**목표**:
- `autoCleanup` 옵션 (기본 false)
- 활성화 시 인벤토리 70% 이상 차면 저가 아이템(cobblestone, dirt, gravel) 자동 드랍
- `getDiscardableDigItems()` → 채굴 시 버릴 수 있는 아이템 목록
- status code: `"dig:cleanup:discarded:<itemId>:<count>"`

**추가 메서드**:
```
private boolean autoCleanupEnabled
DigController.setAutoCleanup(boolean enabled)
DigController.performAutoCleanup(CompanionEntity companion) → Optional<String>
DigController.getDiscardableDigItems() → Set<String>
static final double CLEANUP_INVENTORY_THRESHOLD = 0.70
```

**테스트** (`build/DigAutoCleanupTest.java`):
1. autoCleanup=false → performAutoCleanup() == Optional.empty()
2. autoCleanup=true + 인벤 80% + cobblestone 있음 → status code 반환
3. autoCleanup=true + 인벤 50% → Optional.empty() (아직 여유 있음)

---

### B-09. 인벤토리 꽉 차면 상자에 넣고 복귀

**파일**: `build/DigController.java` (수정)

**목표**:
- 채굴 중 인벤토리 100% 차면 가장 가까운 상자(MemorySystem의 POI kind="container") 탐색
- 상자로 이동 → 저가 아이템 저장 → 채굴 위치로 복귀
- 상자 없으면 `"dig:inventory_full:no_container"` status code
- `DigInventoryState` enum: `MINING`, `STORING`, `RETURNING`

**추가 클래스/메서드**:
```
DigInventoryState { MINING, STORING, RETURNING }
private DigInventoryState digInventoryState = DigInventoryState.MINING
private BlockPos lastMiningPos
DigController.handleFullInventory(CompanionEntity companion) → String  // status code
```

**테스트** (`build/DigInventoryFullTest.java`):
1. 인벤 100% + container POI 있음 → state == STORING
2. 인벤 100% + container POI 없음 → "dig:inventory_full:no_container"
3. 저장 완료 → state == RETURNING

---

### B-10. 채굴 경로 기억 (왕복 네비게이션)

**파일**: `build/DigController.java` (수정)

**목표**:
- 채굴 시작 위치를 `miningEntryPoint`로 기억
- 인벤토리 저장 후 `miningEntryPoint`로 복귀
- 경로 기록: `miningPathHistory` (최대 50개 BlockPos)
- 역순 탐색으로 복귀 경로 생성

**추가 필드/메서드**:
```
private BlockPos miningEntryPoint
private final Deque<BlockPos> miningPathHistory = new ArrayDeque<>()
static final int MAX_MINING_PATH_HISTORY = 50
DigController.recordMiningPosition(BlockPos pos)
DigController.getReturnPath() → List<BlockPos>
```

**테스트** (`build/MiningPathMemoryTest.java`):
1. 10개 위치 기록 → getReturnPath() 크기 10, 역순
2. 50개 초과 기록 → 최대 50개 유지
3. 기록 없음 → getReturnPath() 빈 리스트

---

### B-11. 수직 갱도 생성 (계단식)

**파일**: `build/DigController.java` (수정)

**목표**:
- `generateStaircasePath(BlockPos start, int depth)` → `List<BlockPos>`
- 나선형 계단 패턴: 1블록 앞 + 1블록 아래씩
- 방향 회전: 4블록마다 90도 회전 (사각 나선)
- 천장 2블록 확보 (머리 공간)

**추가 메서드**:
```
DigController.generateStaircasePath(BlockPos start, int depth) → List<BlockPos>
static final int STAIRCASE_TURN_INTERVAL = 4
```

**테스트** (`build/StaircasePathTest.java`):
1. depth=10 → 결과 리스트 크기 >= 10
2. 각 단계의 y값이 감소
3. 4블록마다 방향 전환 (x/z 변화 패턴)

---

### B-12. 채굴 효율 통계 기록

**파일**: `build/DigController.java` (수정)

**목표**:
- 채굴 세션별 통계: 파괴 블록 수, 획득 아이템 수, 소요 틱, 광석 발견 수
- `DigSessionStats` record 정의
- 세션 종료 시 MemorySystem에 ActionOutcome으로 기록
- status code: `"dig:session_stats:blocks=<n>:ores=<m>:ticks=<t>"`

**추가 클래스/메서드**:
```
DigSessionStats(int blocksDestroyed, int itemsGathered, int oresFound, long ticksElapsed)
DigController.startSession(long currentTick)
DigController.endSession(CompanionEntity companion, long currentTick) → DigSessionStats
DigController.getSessionStatsStatusCode(DigSessionStats stats) → String
```

**테스트** (`build/DigSessionStatsTest.java`):
1. 블록 20개 파괴, 광석 5개 → getSessionStatsStatusCode() 포맷 확인
2. 빈 세션 → blocks=0:ores=0:ticks=0
3. 결과가 MemorySystem ActionOutcome으로 기록됨

---

### B-13. 광석별 채굴 우선순위

**파일**: `build/DigController.java` (수정)

**목표**:
- `getOrePriority(String oreId)` → int (높을수록 우선)
- diamond_ore → 100, emerald_ore → 90, gold_ore → 70, iron_ore → 50, lapis_lazuli_ore → 40, redstone_ore → 30, copper_ore → 20, coal_ore → 10
- 다중 광석 발견 시 우선순위 높은 것부터 채굴
- `ORE_PRIORITIES` static final Map

**추가 메서드**:
```
DigController.getOrePriority(String oreId) → int
DigController.sortByPriority(List<BlockPos> orePositions, ServerWorld world) → List<BlockPos>
static final Map<String, Integer> ORE_PRIORITIES
```

**테스트** (`build/OrePriorityTest.java`):
1. "diamond_ore" → priority 100
2. "coal_ore" → priority 10
3. diamond + iron 혼합 리스트 → diamond가 먼저

---

### B-14. 위험 블록 위 채굴 시 조심 (gravel 붕괴)

**파일**: `build/DigController.java` (수정)

**목표**:
- 채굴 대상 위에 gravel/sand가 있으면 위험 감지
- `detectFallingBlockAbove(ServerWorld world, BlockPos pos)` → boolean
- 위험 시 `"dig:caution:falling_block_above"` status code
- 위험 블록 아래 채굴 시 한 블록 뒤에서 파괴 (안전 거리)

**추가 메서드**:
```
DigController.detectFallingBlockAbove(ServerWorld world, BlockPos pos) → boolean
static final Set<String> FALLING_BLOCK_IDS = Set.of("gravel", "sand", "red_sand")
```

**테스트** (`build/FallingBlockDetectionTest.java`):
1. 위에 gravel → detectFallingBlockAbove() == true
2. 위에 stone → detectFallingBlockAbove() == false
3. 위에 sand → detectFallingBlockAbove() == true

---

### B-15. 채굴 완료 조건 자동 판단

**파일**: `build/DigController.java` (수정)

**목표**:
- 목표 수량이 설정된 경우 인벤토리 내 해당 아이템 수 추적
- `isDigGoalMet(CompanionEntity companion, String targetOreId, int targetCount)` → boolean
- 목표 달성 시 `"dig:goal_met:<oreId>:<count>"` status code 후 자동 중단
- 목표 미설정(count <= 0)이면 항상 false (무한 채굴)

**추가 메서드**:
```
DigController.isDigGoalMet(CompanionEntity companion, String targetOreId, int targetCount) → boolean
DigController.countItemInInventory(CompanionEntity companion, String itemId) → int
```

**테스트** (`build/DigGoalCheckTest.java`):
1. 목표 10개 + 보유 10개 → isDigGoalMet() == true
2. 목표 10개 + 보유 5개 → isDigGoalMet() == false
3. 목표 0개 (무한) → isDigGoalMet() == false

---

## C. GatherController + MemorySystem (15가지)

### C-01. 아이템 가치 점수 시스템

**파일**: `gather/GatherController.java` (수정)

**목표**:
- `computeItemValue(String itemId)` → int
- 가치 등급: diamond/netherite 계열=100, gold/emerald=70, iron=50, 식료품=30, 나무/돌=10, 흙/자갈=1
- `ITEM_VALUE_TIERS` static final Map 기반
- 미등록 아이템은 기본값 5

**추가 메서드**:
```
GatherController.computeItemValue(String itemId) → int
static final Map<String, Integer> ITEM_VALUE_TIERS
static final int DEFAULT_ITEM_VALUE = 5
```

**테스트** (`gather/ItemValueScoreTest.java`):
1. "diamond" → 100
2. "dirt" → 1
3. "unknown_item" → 5 (기본값)

---

### C-02. 수집 반경 동적 조정

**파일**: `gather/GatherController.java` (수정)

**목표**:
- 가까운 곳에 아이템 없으면 반경을 단계적으로 확대
- 초기 반경: `BASE_GATHER_RADIUS` (기본 16블록)
- 확대 단계: 16 → 32 → 48 → 64 (최대)
- 반경 확대 시 `"gather:radius_expanded:<radius>"` status code

**추가 필드/메서드**:
```
private int currentGatherRadius
static final int BASE_GATHER_RADIUS = 16
static final int MAX_GATHER_RADIUS = 64
static final int GATHER_RADIUS_STEP = 16
GatherController.expandSearchRadius() → int  // 새 반경 반환
GatherController.resetSearchRadius()
```

**테스트** (`gather/GatherRadiusExpansionTest.java`):
1. 초기 → currentGatherRadius == 16
2. expandSearchRadius() 호출 → 32
3. 3번 확대 → MAX_GATHER_RADIUS (64) 초과 안 함

---

### C-03. 수집 경로 최적화 (최근접 우선 TSP 근사)

**파일**: `gather/GatherController.java` (수정)

**목표**:
- 수집 대상 위치 목록을 최근접 이웃(Nearest Neighbor) 순서로 정렬
- `optimizeGatherPath(BlockPos start, List<BlockPos> targets)` → `List<BlockPos>`
- 현재 위치에서 가장 가까운 대상부터 방문
- O(n^2) 그리디 알고리즘 사용

**추가 메서드**:
```
GatherController.optimizeGatherPath(BlockPos start, List<BlockPos> targets) → List<BlockPos>
```

**테스트** (`gather/GatherPathOptimizationTest.java`):
1. 단일 대상 → 결과 리스트 크기 1
2. 3개 대상 → 첫 번째가 start에 가장 가까운 위치
3. 빈 대상 목록 → 빈 리스트 반환

---

### C-04. 이미 충분한 아이템 스킵

**파일**: `gather/GatherController.java` (수정)

**목표**:
- 인벤토리에 해당 아이템이 `SUFFICIENT_ITEM_COUNT` (기본 64) 이상이면 수집 스킵
- `isItemSufficient(CompanionEntity companion, String itemId)` → boolean
- 스킵 시 `"gather:skip:sufficient:<itemId>"` status code

**추가 메서드**:
```
GatherController.isItemSufficient(CompanionEntity companion, String itemId) → boolean
static final int SUFFICIENT_ITEM_COUNT = 64
```

**테스트** (`gather/GatherSufficientItemTest.java`):
1. 64개 보유 → isItemSufficient() == true
2. 30개 보유 → isItemSufficient() == false
3. 0개 보유 → isItemSufficient() == false

---

### C-05. 수집 후 자동 분류 (태그 시스템)

**파일**: `gather/GatherController.java` (수정)

**목표**:
- 수집한 아이템에 카테고리 태그 부여
- `categorizeItem(String itemId)` → String ("combat", "farming", "building", "food", "misc")
- 카테고리별 기본 목록: `ITEM_CATEGORY_MAP` static final Map
- 미등록 아이템 → "misc"

**추가 메서드**:
```
GatherController.categorizeItem(String itemId) → String
static final Map<String, String> ITEM_CATEGORY_MAP
```

**테스트** (`gather/ItemCategorizeTest.java`):
1. "iron_sword" → "combat"
2. "wheat_seeds" → "farming"
3. "unknown_item" → "misc"

---

### C-06. MemorySystem 이벤트 검색 최적화 (타입별 인덱스)

**파일**: `memory/MemorySystem.java` (수정)

**목표**:
- 이벤트 타입별 인덱스 맵 추가: `Map<MemoryEventType, List<MemoryEvent>>`
- `record()` 시 인덱스도 갱신
- `findEventsByType(MemoryEventType type, int limit)` → 인덱스 기반 O(1) 조회
- 기존 `countEventsByType()` 도 인덱스 활용으로 최적화

**추가 필드/메서드**:
```
private final Map<MemoryEventType, List<MemoryEvent>> eventTypeIndex = new HashMap<>()
MemorySystem.findEventsByType(MemoryEventType type, int limit) → List<MemoryEvent>
```

**테스트** (`memory/MemoryEventTypeIndexTest.java`):
1. COMBAT 이벤트 3개 기록 → findEventsByType(COMBAT, 10) 크기 3
2. 다른 타입 이벤트 → findEventsByType(COMBAT, 10)에 포함 안 됨
3. limit=1 → 결과 크기 1 (최신 것)

---

### C-07. 오래된 POI 자동 만료

**파일**: `memory/MemorySystem.java` (수정)

**목표**:
- `expireOldPois(long currentGameTime)` 메서드 추가
- visitCount(sightings) == 1 이고 lastSeenGameTime으로부터 `POI_EXPIRE_TICKS` (기본 36000 = 30분) 경과한 POI 자동 제거
- shelter/container POI는 만료 제외 (중요)
- 매 1200틱(1분)마다 호출

**추가 메서드**:
```
MemorySystem.expireOldPois(long currentGameTime) → int  // 제거된 POI 수
static final long POI_EXPIRE_TICKS = 36000L
static final Set<String> POI_NO_EXPIRE_KINDS = Set.of("shelter", "container", "workstation")
```

**테스트** (`memory/PoiExpirationTest.java`):
1. sightings=1 + 31분 경과 → POI 제거됨
2. sightings=3 + 31분 경과 → POI 유지 (방문 횟수 2 이상)
3. shelter POI + sightings=1 + 31분 경과 → POI 유지 (만료 제외 종류)

---

### C-08. POI 신뢰도 시스템 (sightings 기반 가중치)

**파일**: `memory/MemorySystem.java` (수정)

**목표**:
- `getPoiConfidence(PointOfInterestMemory poi)` → float (0.0 ~ 1.0)
- sightings 1 → 0.3, sightings 2 → 0.5, sightings 3 → 0.7, sightings 5+ → 1.0
- 시간 경과에 따른 감쇠: 마지막 방문으로부터 10분 경과마다 -0.1
- 최소 0.0, 최대 1.0

**추가 메서드**:
```
MemorySystem.getPoiConfidence(PointOfInterestMemory poi, long currentGameTime) → float
static final float BASE_CONFIDENCE_PER_SIGHTING = 0.2f
static final float MIN_CONFIDENCE = 0.1f
static final long CONFIDENCE_DECAY_INTERVAL_TICKS = 12000L  // 10분
static final float CONFIDENCE_DECAY_PER_INTERVAL = 0.1f
```

**테스트** (`memory/PoiConfidenceTest.java`):
1. sightings=5, 방금 방문 → confidence == 1.0
2. sightings=1, 방금 방문 → confidence == 0.3
3. sightings=3, 20분 경과 → confidence 감소 (0.7 - 0.2 = 0.5)

---

### C-09. 수집 실패 패턴 기억

**파일**: `gather/GatherController.java` (수정)

**목표**:
- 같은 위치에서 3회 수집 실패 시 해당 위치 블랙리스트 등록
- `gatherFailureMap`: `Map<BlockPos, Integer>` (위치 → 실패 횟수)
- 블랙리스트된 위치는 수집 대상에서 제외
- 블랙리스트 만료: `GATHER_BLACKLIST_EXPIRE_TICKS` (기본 6000틱 = 5분)

**추가 필드/메서드**:
```
private final Map<BlockPos, Integer> gatherFailureCount = new HashMap<>()
private final Map<BlockPos, Long> gatherBlacklist = new HashMap<>()
GatherController.recordGatherFailure(BlockPos pos)
GatherController.isBlacklisted(BlockPos pos, long currentTick) → boolean
static final int GATHER_BLACKLIST_THRESHOLD = 3
static final long GATHER_BLACKLIST_EXPIRE_TICKS = 6000L
```

**테스트** (`gather/GatherFailureBlacklistTest.java`):
1. 1회 실패 → isBlacklisted() == false
2. 3회 실패 → isBlacklisted() == true
3. 블랙리스트 후 6분 경과 → isBlacklisted() == false (만료)

---

### C-10. 드랍 아이템 긴급도 판단

**파일**: `gather/GatherController.java` (수정)

**목표**:
- 드랍 아이템이 희귀한 경우 즉시 수집 우선순위 부여
- `computePickupUrgency(String itemId)` → `PickupUrgency` enum
- `PickupUrgency { IMMEDIATE, NORMAL, LOW }`
- diamond/netherite/emerald → IMMEDIATE, 일반 → NORMAL, 흙/자갈 → LOW

**추가 클래스/메서드**:
```
PickupUrgency { IMMEDIATE, NORMAL, LOW }
GatherController.computePickupUrgency(String itemId) → PickupUrgency
```

**테스트** (`gather/PickupUrgencyTest.java`):
1. "diamond" → IMMEDIATE
2. "iron_ingot" → NORMAL
3. "dirt" → LOW

---

### C-11. 물속 아이템 수집 회피

**파일**: `gather/GatherController.java` (수정)

**목표**:
- 수집 대상 아이템이 물속에 있으면 수집 스킵
- `isItemSubmerged(ServerWorld world, BlockPos itemPos)` → boolean
- 물 블록 또는 그 위의 물 블록에 아이템이 있으면 true
- 스킵 시 `"gather:skip:submerged:<itemId>"` status code

**추가 메서드**:
```
GatherController.isItemSubmerged(ServerWorld world, BlockPos itemPos) → boolean
```

**테스트** (`gather/SubmergedItemCheckTest.java`):
1. 물속 아이템 → isItemSubmerged() == true
2. 육지 아이템 → isItemSubmerged() == false
3. 물 위 아이템 (물 아닌 블록) → isItemSubmerged() == false

---

### C-12. 수집량 목표 달성 시 자동 종료

**파일**: `gather/GatherController.java` (수정)

**목표**:
- `gatherGoalCount` 필드 추가
- 수집 중 인벤토리 내 해당 아이템 수 체크
- 목표 달성 시 `"gather:goal_met:<itemId>:<count>"` status code 후 수집 중단
- 목표 미설정(-1)이면 자동 종료 없음

**추가 필드/메서드**:
```
private int gatherGoalCount = -1
private String gatherGoalItemId
GatherController.setGatherGoal(String itemId, int count)
GatherController.isGatherGoalMet(CompanionEntity companion) → boolean
```

**테스트** (`gather/GatherGoalTest.java`):
1. 목표 10개 + 보유 10개 → isGatherGoalMet() == true
2. 목표 10개 + 보유 5개 → isGatherGoalMet() == false
3. 목표 미설정(-1) → isGatherGoalMet() == false

---

### C-13. MemorySystem.findRecentEvents(type, limit) 추가

**파일**: `memory/MemorySystem.java` (수정)

**목표**:
- `findRecentEvents(MemoryEventType type, int limit)` → `List<MemoryEvent>`
- 최신 순으로 정렬, limit개만 반환
- type이 null이면 모든 타입 포함
- C-06의 인덱스 활용

**추가 메서드**:
```
MemorySystem.findRecentEvents(MemoryEventType type, int limit) → List<MemoryEvent>
```

**테스트** (`memory/FindRecentEventsTest.java`):
1. COMBAT 이벤트 5개, limit=3 → 최신 3개 반환
2. type=null, limit=5 → 모든 타입에서 최신 5개
3. 이벤트 없음 → 빈 리스트

---

### C-14. 중요 아이템 분실 감지

**파일**: `memory/MemorySystem.java` (수정), `memory/InventoryDeltaAnalyzer.java` (수정)

**목표**:
- 틱마다 인벤토리 스냅샷 비교
- 이전 틱에 있던 중요 아이템(diamond, emerald, netherite 계열)이 사라지면 감지
- `detectItemLoss(Map<String, Integer> prev, Map<String, Integer> current)` → `List<String>` (분실 아이템 ID)
- 분실 시 MemoryEvent 기록: `MemoryEventType.OBSERVATION`, "Important item lost: <itemId>"

**추가 메서드**:
```
InventoryDeltaAnalyzer.detectItemLoss(Map<String, Integer> prev, Map<String, Integer> current, Set<String> importantItems) → List<String>
static final Set<String> IMPORTANT_ITEMS = Set.of("diamond", "emerald", "netherite_ingot", "netherite_scrap", "diamond_sword", "diamond_pickaxe")
```

**테스트** (`memory/ItemLossDetectionTest.java`):
1. diamond 3→0 → 분실 감지 ("diamond")
2. dirt 64→0 → 분실 미감지 (중요 아이템 아님)
3. diamond 3→3 → 분실 없음

---

### C-15. 수집 통계 요약 메서드

**파일**: `gather/GatherController.java` (수정)

**목표**:
- `summarizeGatherStats()` → `GatherStats` record
- 총 수집 시도 수, 성공 수, 종류별 수집량
- `GatherStats(int totalAttempts, int successCount, Map<String, Integer> itemCounts)`
- status code: `"gather:stats:attempts=<n>:success=<m>:types=<t>"`

**추가 클래스/메서드**:
```
GatherStats(int totalAttempts, int successCount, Map<String, Integer> itemCounts)
GatherController.summarizeGatherStats() → GatherStats
GatherController.getGatherStatsStatusCode(GatherStats stats) → String
private int totalGatherAttempts
private int totalGatherSuccess
private final Map<String, Integer> gatherItemCounts = new HashMap<>()
```

**테스트** (`gather/GatherStatsSummaryTest.java`):
1. 10회 시도, 8회 성공 → attempts=10, success=8
2. iron_ore 5개, diamond 2개 → itemCounts에 2개 엔트리
3. 초기 상태 → attempts=0, success=0, 빈 맵

---

## 공통 규칙 재확인

1. **status code만**: 컨트롤러에서 자연어 문자열 직접 삽입 금지. 모든 상태 전달은 `controller:category:detail` 형식 status code
2. **RegistryLexicon**: synonym→canonical ID 매핑만 담당. 비즈니스 로직 없음
3. **하드코딩 금지**: 모든 임계값은 `static final` 상수로 선언
4. **테스트**: 각 작업당 최소 3개. 순수 단위 테스트 우선 (Minecraft 서버 mock 없이 작동하는 테스트)
5. **빌드**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 작업 완료 기준

- [ ] 모든 50개 작업이 위 명세대로 구현됨
- [ ] 각 작업당 최소 3개 테스트 케이스 통과
- [ ] `./gradlew test` 전체 통과
- [ ] `coordination/STATE.md` Phase 38 열 업데이트

---

## 2026-03-17 CODEX2 진행 메모

- 이번 세션 완료:
  - A-01~A-05
  - B-05, B-12 일부
  - C-01, C-02, C-03, C-06, C-07, C-13, C-15 일부
- 추가된 테스트:
  - `StructureTemplateFortTest`
  - `ProceduralFortGeneratorTest`
  - `BuildMaterialsCheckTest`
  - `BuildMaterialShortageTest`
  - `MaterialPaletteAutoSelectTest`
  - `RareOreFindTest`
  - `DigSessionStatsTest`
  - `ItemValueScoreTest`
  - `GatherRadiusExpansionTest`
  - `GatherPathOptimizationTest`
  - `GatherStatsSummaryTest`
  - `MemoryEventTypeIndexTest`
  - `PoiExpirationTest`
- 검증 blocker:
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon` 가 sandbox의 daemon bootstrap socket 제한으로 `java.net.SocketException: Operation not permitted`에서 중단됨

## 2026-03-17 CODEX2 continuation 메모

- 이번 세션 완료:
  - A-06~A-10 일부
  - B-02~B-06, B-13~B-14 일부
  - C-04~C-05, C-08 일부, C-09~C-10, C-12
- 추가된 테스트:
  - `BuildProgressTrackingTest`
  - `BuildPauseResumeTest`
  - `BuildBlockExistsCheckTest`
  - `BuildSiteValidationTest`
  - `BuildAutoTorchTest`
  - `BranchMiningPathTest`
  - `ToolDurabilityCheckTest`
  - `CaveDetectionTest`
  - `OptimalYLevelTest`
  - `OrePriorityTest`
  - `FallingBlockDetectionTest`
  - `GatherFailureBlacklistTest`
  - `PickupUrgencyTest`
  - `ItemCategorizeTest`
  - `GatherGoalTest`
  - `PoiConfidenceTest`
- 계속 남은 blocker:
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon`
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
  - 두 명령 모두 Gradle bootstrap socket 생성이 sandbox에서 막혀 `java.net.SocketException: Operation not permitted`

## 2026-03-17 CODEX2 continuation 2 메모

- 이번 세션 완료:
  - A-11, A-16, A-17, A-19, A-20 runtime 연결
  - B-01, B-07, B-15 runtime/helper 연결
  - C-12 runtime 연결 강화 (`MemorySystem.getPoiConfidence(...)`를 gather anchor 순위에 실제 반영)
- 추가된 테스트:
  - `BuildFacingTest`
  - `BuildMaterialSavingTest`
  - `BuildShelterPoiTest`
  - `BuildValidationTest`
  - `BuildRepairScanTest`
  - `OreDensityScanTest`
  - `MiningTorchPlacementTest`
  - `DigGoalCheckTest`
  - `GatherAnchorRankingTest`
- 이번 세션 플레이어 체감:
  - `요새 만들어줘`
  - `castle 지어줘`
  - `다이아 캐줘`
  - `철 캐줘`
  - `떨어진 드롭 주워`
  - `나무 모아`
- 공통 병목:
  - build/dig/gather가 helper는 있었지만 실제 다음 선택 순서에는 연결되지 않은 상태였다. 이번 세션은 build의 방향/재료절감/repair 후처리, dig의 branch 방향/torch/goal 종료, gather의 POI confidence anchor 순위를 실제 런타임 선택 경로에 붙였다.
- 검증:
  - `git diff --check` 통과
  - 시도: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon`
  - 시도: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
  - 결과: 두 명령 모두 Gradle single-use daemon bootstrap 단계에서 `java.net.SocketException: Operation not permitted`로 실패

## 2026-03-17 CODEX2 continuation 3 메모

- 이번 세션 완료:
  - A-12, A-13, A-14, A-15, A-18 테스트 표면 보강
  - B-08, B-09, B-10, B-11 runtime/helper 연결
- 추가된 테스트:
  - `MaterialPaletteStyleTest`
  - `BuildSizeHintTest`
  - `TwoStoryHouseTest`
  - `FencePerimeterTest`
  - `BuildFailureReasonTest`
  - `DigAutoCleanupTest`
  - `DigInventoryFullTest`
  - `MiningPathMemoryTest`
  - `StaircasePathTest`
- 이번 세션 플레이어 체감:
  - `계속 캐`
  - `깊게 계단식으로 파`
  - `인벤 차도 이어서 캐`
  - `조약돌은 버리고 계속 캐`
- 공통 병목:
  - 채굴이 인벤 압박, 임시 저장, 복귀 경로, stairs 패턴을 서로 다른 임시 분기로 다뤄서 작업 연속성이 끊기고 있었다. 이번 세션은 이를 `cleanup -> storing -> returning -> mining` 상태와 mining path/staircase helper로 묶었다.
- 검증:
  - `git diff --check` 통과
  - 시도: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon`
  - 시도: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
  - 결과: 두 명령 모두 Gradle single-use daemon bootstrap 단계에서 `java.net.SocketException: Operation not permitted`로 실패

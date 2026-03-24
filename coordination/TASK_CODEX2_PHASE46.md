# TASK_CODEX2_PHASE46 — 대형 지시서 (50개 작업)

> **소유권**: `build/*`, `gather/GatherController`, `memory/MemorySystem`
> **금지**: 자연어 문자열 직접 삽입 금지(status code만), NLU 황금 테스트셋 추가 없음, 절대 하드코딩 금지
> **빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
> **절대 하드코딩 금지** — 임계값/상수는 `static final` 상수로 선언
> **각 기능은 테스트 코드로 검증** (최소 2-3개 테스트 케이스)

---

## 최종 목표

이 모드의 AI 동반자가 마치 사람이 플레이하는 것처럼 보이도록:
- **스마트 건축**: 단순 구조물을 넘어 내부 가구, 정원, 다층 건물까지
- **지능형 채굴**: 광맥 추적, 안전 확보, 자동 반복 채굴
- **메모리 고급화**: 공간/시간/연관 기억, 망각 곡선, 기억 요약
- **수집 자동화**: 최적 경로, 가치 판단, 자동 분류

---

## A. 스마트 건축 (15가지)

### A-01. 건물 내부 가구 배치

**파일**: `build/interior/FurniturePlacer.java` (신규)

**목표**:
- 건물 내부에 가구(침대/테이블/의자) 자동 배치
- `planFurniture(BuildingType type, int roomWidth, int roomDepth)` → List<FurniturePlacement>
- 침대: 벽면 배치, 테이블: 중앙, 의자: 테이블 옆
- `MAX_FURNITURE_PER_ROOM = 6`

**추가 클래스/메서드**:
```
static final int MAX_FURNITURE_PER_ROOM = 6
record FurniturePlacement(String furnitureType, BlockPos relativePos, String facing)
List<FurniturePlacement> planFurniture(String buildingType, int roomWidth, int roomDepth) → List
boolean isValidPlacement(FurniturePlacement fp, int roomWidth, int roomDepth) → boolean
```

**테스트** (`build/interior/FurniturePlacerTest.java`):
1. "house" 5x5 → 침대+테이블+의자 포함
2. 배치가 방 범위 내
3. MAX_FURNITURE_PER_ROOM 초과 안 함

---

### A-02. 정원/울타리 자동 배치

**파일**: `build/exterior/GardenPlanner.java` (신규)

**목표**:
- 건물 주변에 울타리 + 정원(꽃/잔디) 자동 배치
- `planGarden(BlockPos buildingCorner, int buildingWidth, int buildingDepth)` → List<BlockPlacement>
- 울타리: 건물 외곽 +2 블록, 정원: 울타리 내부 빈 공간
- `FENCE_OFFSET = 2`, `GARDEN_FILL_RATE = 0.3`

**추가 클래스/메서드**:
```
static final int FENCE_OFFSET = 2
static final double GARDEN_FILL_RATE = 0.3
record BlockPlacement(String blockType, BlockPos pos)
List<BlockPlacement> planGarden(BlockPos corner, int width, int depth) → List
List<BlockPlacement> planFence(BlockPos corner, int width, int depth) → List
```

**테스트** (`build/exterior/GardenPlannerTest.java`):
1. 5x5 건물 → 울타리 블록 개수 = (5+4)*4 - 4 둘레 계산
2. 정원 채움 비율 ≈ 30%
3. 울타리가 건물과 겹치지 않음

---

### A-03. 건물 확장 시스템

**파일**: `build/expansion/BuildingExpander.java` (신규)

**목표**:
- 기존 건물에 방 추가/확장
- `planExpansion(BuildingFootprint existing, String expansionType)` → ExpansionPlan
- 확장 유형: "room_east", "room_north", "floor_up"
- 기존 벽 공유 + 문 연결

**추가 클래스/메서드**:
```
record BuildingFootprint(BlockPos origin, int width, int height, int depth)
record ExpansionPlan(BuildingFootprint newSection, BlockPos doorPos, List<BlockPlacement> blocks)
ExpansionPlan planExpansion(BuildingFootprint existing, String expansionType) → ExpansionPlan
boolean canExpand(BuildingFootprint existing, String direction) → boolean
```

**테스트** (`build/expansion/BuildingExpanderTest.java`):
1. "room_east" → 새 방이 기존 동쪽에 인접
2. "floor_up" → 새 층 y좌표 = 기존 height 위
3. doorPos가 기존 건물과 새 방 사이에 위치

---

### A-04. 재료 자동 조달

**파일**: `build/supply/MaterialAutoSupplier.java` (신규)

**목표**:
- 건축 계획에 필요한 재료 목록 계산 → 인벤토리 확인 → 부족분 수집 태스크
- `calculateMaterials(List<BlockPlacement> plan)` → Map<String, Integer>
- `findDeficit(Map<String, Integer> needed, Map<String, Integer> inventory)` → Map<String, Integer>
- status code: `"build:supply:need=<item>:count=<n>"`

**추가 클래스/메서드**:
```
Map<String, Integer> calculateMaterials(List<BlockPlacement> plan) → Map
Map<String, Integer> findDeficit(Map<String, Integer> needed, Map<String, Integer> inventory) → Map
String emitSupplyCode(String item, int count) → String
```

**테스트** (`build/supply/MaterialAutoSupplierTest.java`):
1. 10개 oak_planks 필요, 인벤 3개 → deficit 7개
2. 충분한 인벤 → 빈 deficit 맵
3. emitSupplyCode 형식 확인

---

### A-05. 건축 계획 시각화

**파일**: `build/planning/BuildPlanVisualizer.java` (신규)

**목표**:
- 건축 계획을 텍스트 기반으로 시각화 (디버그/로그용)
- `visualize(List<BlockPlacement> plan, int width, int depth)` → String (2D 그리드)
- 각 블록 → 문자 매핑 ('W'=wall, 'D'=door, 'F'=floor, '.'=empty)
- status code: `"build:plan:size=<w>x<d>:blocks=<n>"`

**추가 클래스/메서드**:
```
String visualize(List<BlockPlacement> plan, int width, int depth) → String
char blockToChar(String blockType) → char
String emitPlanCode(int width, int depth, int blockCount) → String
```

**테스트** (`build/planning/BuildPlanVisualizerTest.java`):
1. 3x3 계획 → 3줄 x 3칸 문자열
2. wall → 'W', door → 'D'
3. 빈 계획 → 모두 '.'

---

### A-06. 다층 건물 지원

**파일**: `build/multilevel/MultiFloorPlanner.java` (신규)

**목표**:
- 2층 이상 건물 계획 + 계단 자동 배치
- `planFloors(int width, int depth, int floors)` → List<FloorPlan>
- 각 층 높이: `FLOOR_HEIGHT = 4`, 계단 위치 자동 결정
- `MAX_FLOORS = 5`

**추가 클래스/메서드**:
```
static final int FLOOR_HEIGHT = 4
static final int MAX_FLOORS = 5
record FloorPlan(int floorNumber, List<BlockPlacement> blocks, BlockPos stairPos)
List<FloorPlan> planFloors(int width, int depth, int floors) → List
BlockPos calculateStairPosition(int width, int depth) → BlockPos
```

**테스트** (`build/multilevel/MultiFloorPlannerTest.java`):
1. 3층 → FloorPlan 3개, 각 층 y 오프셋 올바름
2. 6층 요청 → MAX_FLOORS=5로 제한
3. 계단 위치가 방 내부에 있음

---

### A-07. 건물 유형 학습

**파일**: `build/learning/BuildingTypeLearner.java` (신규)

**목표**:
- 플레이어가 자주 요청하는 건물 유형 학습
- `recordBuildRequest(String buildingType)` → 카운트 증가
- `getPreferredType()` → 가장 많이 요청된 건물 유형
- `MAX_TRACKED_TYPES = 20`

**추가 클래스/메서드**:
```
static final int MAX_TRACKED_TYPES = 20
Map<String, Integer> buildCounts
void recordBuildRequest(String buildingType)
Optional<String> getPreferredType() → Optional<String>
Map<String, Integer> getAllCounts() → Map
```

**테스트** (`build/learning/BuildingTypeLearnerTest.java`):
1. "house" 5회, "tower" 2회 → getPreferredType="house"
2. 기록 없음 → Optional.empty()
3. 21개 유형 → 가장 적은 것 제거

---

### A-08. 건물 위치 추천

**파일**: `build/planning/BuildLocationRecommender.java` (신규)

**목표**:
- 지형 분석하여 건축 적합 위치 추천
- `recommend(BlockPos center, int searchRadius, int buildWidth, int buildDepth)` → List<BlockPos>
- 평탄한 지형 우선, 물/용암 회피
- `MIN_FLAT_AREA = 0.8` (80% 평탄)

**추가 클래스/메서드**:
```
static final double MIN_FLAT_AREA = 0.8
static final int DEFAULT_SEARCH_RADIUS = 20
List<BlockPos> recommend(BlockPos center, int searchRadius, int buildWidth, int buildDepth) → List
double evaluateFlatness(BlockPos corner, int width, int depth, int[] heightMap) → double
```

**테스트** (`build/planning/BuildLocationRecommenderTest.java`):
1. 완전 평탄 → flatness=1.0
2. 절반 요철 → flatness≈0.5 → 추천 안 됨
3. 빈 heightMap → 빈 추천 리스트

---

### A-09. 건축 중 적 대응

**파일**: `build/defense/BuildDefenseHandler.java` (신규)

**목표**:
- 건축 중 적 접근 시 건축 중단 → 전투 → 복귀
- `shouldPauseBuild(int enemyCount, double nearestEnemyDistance)` → boolean
- `PAUSE_DISTANCE = 15` (15블록 이내 적)
- status code: `"build:paused:reason=enemy_nearby:distance=<d>"`

**추가 클래스/메서드**:
```
static final int PAUSE_DISTANCE = 15
boolean shouldPauseBuild(int enemyCount, double nearestEnemyDistance) → boolean
String emitPauseCode(double distance) → String
boolean canResume(int enemyCount, double nearestEnemyDistance) → boolean  // distance > PAUSE_DISTANCE * 1.5
```

**테스트** (`build/defense/BuildDefenseHandlerTest.java`):
1. 적 distance=10 → shouldPause=true
2. 적 distance=20 → shouldPause=false
3. canResume distance=23 (15*1.5=22.5) → true

---

### A-10. 건물 방어 설비

**파일**: `build/defense/DefenseFeaturePlanner.java` (신규)

**목표**:
- 건물에 방어 설비 자동 추가 (조명/철문/울타리)
- `planDefenses(BuildingFootprint building)` → List<BlockPlacement>
- 조명: 내부 `LIGHT_SPACING = 4`블록 간격, 입구: 철문, 외곽: 울타리
- status code: `"build:defense:type=<type>:count=<n>"`

**추가 클래스/메서드**:
```
static final int LIGHT_SPACING = 4
List<BlockPlacement> planDefenses(BuildingFootprint building) → List
List<BlockPlacement> planLighting(int width, int depth) → List
List<BlockPlacement> planDoors(BuildingFootprint building) → List
```

**테스트** (`build/defense/DefenseFeaturePlannerTest.java`):
1. 8x8 건물 → 조명 4개 이상
2. 입구에 철문 배치 포함
3. 빈 건물 → 빈 리스트

---

### A-11. 건물 복원

**파일**: `build/repair/BuildingRestorer.java` (신규)

**목표**:
- 손상된 건물 감지 및 복원 계획
- `detectDamage(List<BlockPlacement> original, Map<BlockPos, String> currentBlocks)` → List<BlockPlacement>
- 원래 블록과 현재 상태 비교 → 누락/변경된 블록 리스트
- status code: `"build:damage:count=<n>:severity=<low|medium|high>"`

**추가 클래스/메서드**:
```
static final double HIGH_DAMAGE_THRESHOLD = 0.3
static final double MEDIUM_DAMAGE_THRESHOLD = 0.1
List<BlockPlacement> detectDamage(List<BlockPlacement> original, Map<BlockPos, String> current) → List
String getSeverity(int damageCount, int totalBlocks) → String
```

**테스트** (`build/repair/BuildingRestorerTest.java`):
1. 10개 블록 중 3개 누락 → damageList size=3, severity="high"
2. 모든 블록 정상 → 빈 리스트
3. 1/10 누락 → severity="medium"

---

### A-12. 건물 해체

**파일**: `build/demolition/BuildingDemolisher.java` (신규)

**목표**:
- 건물 해체 계획 생성 (위→아래 순서)
- `planDemolition(BuildingFootprint building)` → List<BlockPos> (해체 순서)
- 위층부터 해체 (구조 안전), 재료 회수 추정
- `estimateRecovery(List<BlockPlacement> blocks)` → Map<String, Integer>

**추가 클래스/메서드**:
```
static final double RECOVERY_RATE = 0.8  // 80% 재료 회수
List<BlockPos> planDemolition(BuildingFootprint building) → List<BlockPos>
Map<String, Integer> estimateRecovery(List<BlockPlacement> blocks) → Map
```

**테스트** (`build/demolition/BuildingDemolisherTest.java`):
1. 2층 건물 → 2층 블록이 1층보다 먼저 해체
2. 10개 oak_planks → 회수 8개 (80%)
3. 빈 건물 → 빈 리스트

---

### A-13. 건물 복제

**파일**: `build/clone/BuildingCloner.java` (신규)

**목표**:
- 기존 건물을 다른 위치에 복제
- `clone(List<BlockPlacement> original, BlockPos newOrigin, BlockPos originalOrigin)` → List<BlockPlacement>
- 오프셋 계산으로 블록 위치 이동
- status code: `"build:clone:blocks=<n>:offset=<dx>,<dy>,<dz>"`

**추가 클래스/메서드**:
```
List<BlockPlacement> clone(List<BlockPlacement> original, BlockPos newOrigin, BlockPos originalOrigin) → List
BlockPos applyOffset(BlockPos pos, int dx, int dy, int dz) → BlockPos
String emitCloneCode(int blockCount, int dx, int dy, int dz) → String
```

**테스트** (`build/clone/BuildingClonerTest.java`):
1. origin=(0,0,0)→(10,0,0) → 모든 블록 x+10
2. 블록 수 동일
3. emitCloneCode 형식 확인

---

### A-14. 건물 스케일 조정

**파일**: `build/scale/BuildingScaler.java` (신규)

**목표**:
- 건물 크기 배율 조정 (2x, 0.5x 등)
- `scale(List<BlockPlacement> original, double factor)` → List<BlockPlacement>
- 정수 좌표로 반올림, `MIN_SCALE = 0.5`, `MAX_SCALE = 3.0`
- 축소 시 겹치는 블록 제거 (중복 방지)

**추가 클래스/메서드**:
```
static final double MIN_SCALE = 0.5
static final double MAX_SCALE = 3.0
List<BlockPlacement> scale(List<BlockPlacement> original, double factor) → List
double clampScale(double factor) → double
```

**테스트** (`build/scale/BuildingScalerTest.java`):
1. 2x 스케일 → 좌표 2배
2. factor=5.0 → clamped to 3.0
3. 0.5x → 블록 수 감소, 중복 없음

---

### A-15. 건물 주변 조경

**파일**: `build/exterior/LandscapePlanner.java` (신규)

**목표**:
- 건물 주변 지형 정리 + 장식
- `planLandscape(BuildingFootprint building, int radius)` → List<BlockPlacement>
- 나무, 길(자갈), 조명(횃불) 배치
- `TREE_SPACING = 6`, `PATH_WIDTH = 2`, `TORCH_SPACING = 5`

**추가 클래스/메서드**:
```
static final int TREE_SPACING = 6
static final int PATH_WIDTH = 2
static final int TORCH_SPACING = 5
List<BlockPlacement> planLandscape(BuildingFootprint building, int radius) → List
List<BlockPlacement> planPath(BlockPos from, BlockPos to) → List
```

**테스트** (`build/exterior/LandscapePlannerTest.java`):
1. radius=10 → 나무/길/횃불 배치 포함
2. 나무 간격 ≥ TREE_SPACING
3. 빈 radius → 빈 리스트

---

## B. 지능형 채굴 (15가지)

### B-01. 광맥 추적 알고리즘

**파일**: `gather/mining/VeinTracker.java` (신규)

**목표**:
- 광석 블록 발견 시 인접 블록 탐색하여 전체 광맥 파악
- `traceVein(BlockPos start, String oreType)` → Set<BlockPos>
- BFS 탐색, 인접 6방향
- `MAX_VEIN_SIZE = 32`

**추가 클래스/메서드**:
```
static final int MAX_VEIN_SIZE = 32
Set<BlockPos> traceVein(BlockPos start, String oreType, BlockTypeChecker checker) → Set<BlockPos>
interface BlockTypeChecker { boolean isOreType(BlockPos pos, String oreType); }
```

**테스트** (`gather/mining/VeinTrackerTest.java`):
1. 3x3 연속 광맥 → 27개 블록
2. 단일 블록 → Set size=1
3. MAX_VEIN_SIZE 초과 → 32개에서 중단

---

### B-02. 안전한 채굴 경로

**파일**: `gather/mining/SafeMiningPath.java` (신규)

**목표**:
- 채굴 시 용암/공기(낭떠러지) 인접 블록 회피
- `isSafe(BlockPos pos, BlockTypeChecker checker)` → boolean
- 주변 6방향 중 용암/공기 있으면 unsafe
- status code: `"mining:safety:pos=<x>,<y>,<z>:hazard=<type>"`

**추가 클래스/메서드**:
```
boolean isSafe(BlockPos pos, BlockTypeChecker checker) → boolean
String identifyHazard(BlockPos pos, BlockTypeChecker checker) → String  // "lava"/"void"/"none"
String emitSafetyCode(BlockPos pos, String hazard) → String
```

**테스트** (`gather/mining/SafeMiningPathTest.java`):
1. 모든 인접 돌 → safe=true
2. 옆에 용암 → safe=false, hazard="lava"
3. emitSafetyCode 형식 확인

---

### B-03. 채굴 로봇 패턴 (자동 반복)

**파일**: `gather/mining/MiningAutomation.java` (신규)

**목표**:
- 스트립 마이닝 등 반복 채굴 패턴 자동 실행
- `createPattern(String patternType)` → MiningPattern
- 패턴: "strip" (1x2 직선), "branch" (가지형), "quarry" (사각형)
- `MAX_AUTO_BLOCKS = 200` (최대 자동 채굴 블록 수)

**추가 클래스/메서드**:
```
static final int MAX_AUTO_BLOCKS = 200
record MiningPattern(String type, List<BlockPos> sequence)
MiningPattern createPattern(String patternType, BlockPos start, String direction, int length) → MiningPattern
boolean isComplete(MiningPattern pattern, int minedCount) → boolean
```

**테스트** (`gather/mining/MiningAutomationTest.java`):
1. "strip" length=10 → 20블록 (1x2)
2. "quarry" 5x5 → 25블록
3. 201블록 요청 → MAX_AUTO_BLOCKS=200으로 제한

---

### B-04. 도구 자동 교체

**파일**: `gather/mining/ToolAutoSwitch.java` (신규)

**목표**:
- 채굴 대상 블록에 최적 도구 자동 선택
- `selectTool(String blockType, List<String> inventory)` → Optional<String>
- 돌→곡괭이, 나무→도끼, 흙→삽
- 내구도 `DURABILITY_WARN = 10` 이하 → 교체

**추가 클래스/메서드**:
```
static final int DURABILITY_WARN = 10
Optional<String> selectTool(String blockType, List<String> inventory) → Optional<String>
String getToolType(String blockType) → String  // "pickaxe"/"axe"/"shovel"
boolean needsReplacement(int durability) → boolean
```

**테스트** (`gather/mining/ToolAutoSwitchTest.java`):
1. "stone" → "pickaxe" 선택
2. 곡괭이 없음 → Optional.empty()
3. durability=5 → needsReplacement=true

---

### B-05. 광석 감정 (가치 판단)

**파일**: `gather/mining/OreAppraisal.java` (신규)

**목표**:
- 광석 유형별 가치 점수
- diamond=10, emerald=9, gold=6, iron=4, copper=2, coal=1
- `getValue(String oreType)` → int
- `shouldMine(String oreType, int minValue)` → 가치가 minValue 이상이면 true

**추가 클래스/메서드**:
```
static final Map<String, Integer> ORE_VALUES  // 사전 정의
int getValue(String oreType) → int
boolean shouldMine(String oreType, int minValue) → boolean
List<String> rankByValue(List<String> ores) → List<String>
```

**테스트** (`gather/mining/OreAppraisalTest.java`):
1. "diamond_ore" → value=10
2. shouldMine("coal_ore", 5) → false
3. rankByValue(["coal","diamond","iron"]) → ["diamond","iron","coal"]

---

### B-06. 채굴 효율 리포트

**파일**: `gather/mining/MiningEfficiencyReport.java` (신규)

**목표**:
- 채굴 세션별 효율 통계
- `recordBlock(String oreType, long tick)` → 블록 기록
- `generateReport()` → 채굴 속도, 가치 합산, 시간당 블록 수
- status code: `"mining:report:blocks=<n>:value=<v>:rate=<bpt>"`

**추가 클래스/메서드**:
```
void recordBlock(String oreType, long tick)
MiningReport generateReport() → MiningReport
record MiningReport(int totalBlocks, int totalValue, double blocksPerMinute)
String toStatusCode(MiningReport report) → String
```

**테스트** (`gather/mining/MiningEfficiencyReportTest.java`):
1. 10블록/1200틱 → blocksPerMinute≈10
2. diamond 2 + coal 3 → totalValue=23
3. 빈 세션 → totalBlocks=0

---

### B-07. 스트립 마이닝 자동화

**파일**: `gather/mining/StripMineController.java` (신규)

**목표**:
- Y=11 기준 2블록 높이 터널 자동 채굴
- `planStrip(BlockPos start, String direction, int length)` → List<BlockPos>
- 가지형: 메인 터널에서 `BRANCH_SPACING = 4`블록 간격으로 분기
- `OPTIMAL_Y = 11`

**추가 클래스/메서드**:
```
static final int OPTIMAL_Y = 11
static final int BRANCH_SPACING = 4
static final int BRANCH_LENGTH = 20
List<BlockPos> planStrip(BlockPos start, String direction, int length) → List
List<BlockPos> planBranch(BlockPos branchStart, String direction) → List
```

**테스트** (`gather/mining/StripMineControllerTest.java`):
1. 직선 length=10 → 20블록 (1x2)
2. 가지 20블록 = BRANCH_LENGTH
3. y좌표 = OPTIMAL_Y

---

### B-08. 네더 채굴 적응

**파일**: `gather/mining/NetherMiningAdapter.java` (신규)

**목표**:
- 네더 환경 채굴 특수 규칙
- `isNetherOre(String blockType)` → ancient_debris/nether_gold/nether_quartz
- 위쪽 채굴 금지 (용암 위험): `NETHER_SAFE_Y_MAX = 118`
- 고대 잔해: Y=15 최적, `ANCIENT_DEBRIS_OPTIMAL_Y = 15`

**추가 클래스/메서드**:
```
static final int NETHER_SAFE_Y_MAX = 118
static final int ANCIENT_DEBRIS_OPTIMAL_Y = 15
boolean isNetherOre(String blockType) → boolean
boolean isSafeY(int y) → boolean
int getOptimalY(String oreType) → int
```

**테스트** (`gather/mining/NetherMiningAdapterTest.java`):
1. "ancient_debris" → isNetherOre=true
2. y=120 → isSafeY=false
3. "ancient_debris" → optimalY=15

---

### B-09. 엔드 채굴 적응

**파일**: `gather/mining/EndMiningAdapter.java` (신규)

**목표**:
- 엔드 환경 채굴 (엔드 스톤, 코러스)
- 낙하 위험: 가장자리 채굴 금지 (`EDGE_BUFFER = 3`)
- `isEndBlock(String blockType)` → end_stone/chorus_plant/purpur
- 엔더맨 밀집 → 채굴 속도 감소 경고

**추가 클래스/메서드**:
```
static final int EDGE_BUFFER = 3
boolean isEndBlock(String blockType) → boolean
boolean isNearEdge(BlockPos pos, int islandRadius) → boolean
String emitEndWarning(String warningType) → String  // "mining:end_warning:type=<type>"
```

**테스트** (`gather/mining/EndMiningAdapterTest.java`):
1. "end_stone" → isEndBlock=true
2. pos at edge (radius-2) → isNearEdge=true
3. "cobblestone" → isEndBlock=false

---

### B-10. 채굴 중 몹 대응

**파일**: `gather/mining/MiningMobHandler.java` (신규)

**목표**:
- 채굴 중 몹 출현 대응 전략
- `THREAT_DISTANCE = 8`: 8블록 이내 몹 → 채굴 중단
- `evaluateThreat(int mobCount, double nearestDistance)` → ThreatLevel (LOW/MEDIUM/HIGH)
- HIGH → 즉시 중단+전투, MEDIUM → 경계+계속, LOW → 무시

**추가 클래스/메서드**:
```
static final int THREAT_DISTANCE = 8
enum ThreatLevel { LOW, MEDIUM, HIGH }
ThreatLevel evaluateThreat(int mobCount, double nearestDistance) → ThreatLevel
boolean shouldStopMining(ThreatLevel level) → boolean
```

**테스트** (`gather/mining/MiningMobHandlerTest.java`):
1. distance=5, count=3 → HIGH
2. distance=7, count=1 → MEDIUM
3. distance=15, count=1 → LOW

---

### B-11. 채굴 후 정리

**파일**: `gather/mining/MiningCleanup.java` (신규)

**목표**:
- 채굴 후 터널 정리 (횃불 배치, 자갈/모래 제거)
- `planCleanup(List<BlockPos> minedBlocks)` → List<CleanupAction>
- 횃불: `TORCH_INTERVAL = 8`블록 간격, 자갈: 즉시 제거
- status code: `"mining:cleanup:torches=<n>:gravel=<n>"`

**추가 클래스/메서드**:
```
static final int TORCH_INTERVAL = 8
record CleanupAction(String type, BlockPos pos)  // "place_torch"/"remove_gravel"
List<CleanupAction> planCleanup(List<BlockPos> minedBlocks) → List
String emitCleanupCode(int torches, int gravel) → String
```

**테스트** (`gather/mining/MiningCleanupTest.java`):
1. 16블록 터널 → 횃불 2개
2. 자갈 3개 포함 → remove_gravel 3개
3. 빈 터널 → 빈 리스트

---

### B-12. 폐광 탐색

**파일**: `gather/mining/AbandonedMineExplorer.java` (신규)

**목표**:
- 폐광(mineshaft) 구조물 인식 및 탐색
- `identifyMineshaft(List<String> nearbyBlocks)` → boolean (울타리+레일+거미줄 조합)
- `planExploration(BlockPos entrance)` → List<BlockPos> (탐색 경로)
- `MAX_EXPLORE_DEPTH = 50`

**추가 클래스/메서드**:
```
static final int MAX_EXPLORE_DEPTH = 50
boolean identifyMineshaft(List<String> nearbyBlocks) → boolean
List<BlockPos> planExploration(BlockPos entrance, int maxDepth) → List
Set<String> MINESHAFT_INDICATORS = Set.of("oak_fence", "rail", "cobweb")
```

**테스트** (`gather/mining/AbandonedMineExplorerTest.java`):
1. ["oak_fence","rail","cobweb"] → identifyMineshaft=true
2. ["stone","dirt"] → false
3. maxDepth=50 → 경로 길이 ≤ 50

---

### B-13. 보물 상자 탐지

**파일**: `gather/mining/TreasureChestDetector.java` (신규)

**목표**:
- 채굴/탐색 중 상자 블록 감지
- `isChest(String blockType)` → "chest"/"trapped_chest"/"barrel" 등
- 발견 시 status code: `"mining:treasure:type=<type>:pos=<x>,<y>,<z>"`
- 상자 위치 기록 (`MAX_RECORDED_CHESTS = 20`)

**추가 클래스/메서드**:
```
static final int MAX_RECORDED_CHESTS = 20
static final Set<String> CHEST_TYPES = Set.of("chest", "trapped_chest", "barrel")
boolean isChest(String blockType) → boolean
void recordChest(BlockPos pos, String type)
List<BlockPos> getRecordedChests() → List
String emitTreasureCode(String type, BlockPos pos) → String
```

**테스트** (`gather/mining/TreasureChestDetectorTest.java`):
1. "chest" → isChest=true
2. "stone" → false
3. 21개 기록 → size=20 (FIFO)

---

### B-14. 채굴 깊이 자동 결정

**파일**: `gather/mining/MiningDepthOptimizer.java` (신규)

**목표**:
- 목표 광석에 따라 최적 채굴 깊이 결정
- diamond → Y=-59~16 (최적 -59), iron → Y=16~232 (최적 16)
- `getOptimalY(String oreType)` → int
- `getYRange(String oreType)` → IntRange

**추가 클래스/메서드**:
```
record IntRange(int min, int max)
int getOptimalY(String oreType) → int
IntRange getYRange(String oreType) → IntRange
boolean isInRange(String oreType, int y) → boolean
```

**테스트** (`gather/mining/MiningDepthOptimizerTest.java`):
1. "diamond_ore" → optimalY=-59
2. "iron_ore" → range includes 16
3. "diamond_ore", y=100 → isInRange=false

---

### B-15. 채굴 계획 수립

**파일**: `gather/mining/MiningPlanBuilder.java` (신규)

**목표**:
- 목표 광석+수량 → 채굴 계획 생성
- `buildPlan(String targetOre, int targetCount)` → MiningPlan
- 최적 깊이, 패턴, 예상 시간 포함
- status code: `"mining:plan:ore=<type>:target=<n>:depth=<y>:pattern=<p>"`

**추가 클래스/메서드**:
```
record MiningPlan(String targetOre, int targetCount, int optimalY, String pattern, int estimatedBlocks)
MiningPlan buildPlan(String targetOre, int targetCount) → MiningPlan
static final double ORE_DENSITY = 0.01  // 평균 1% 광석 밀도
int estimateBlocksNeeded(int targetCount, double density) → int
```

**테스트** (`gather/mining/MiningPlanBuilderTest.java`):
1. diamond 5개 → estimatedBlocks=500 (5/0.01)
2. buildPlan → optimalY 포함
3. targetCount=0 → estimatedBlocks=0

---

## C. 메모리 시스템 고급 (10가지)

### C-01. 공간 기억 (3D 맵)

**파일**: `memory/spatial/SpatialMemory.java` (신규)

**목표**:
- 방문한 위치/구조물을 3D 좌표로 기억
- `remember(BlockPos pos, String label)` → 위치+라벨 저장
- `findNearest(BlockPos current, String label)` → 가장 가까운 같은 라벨 위치
- `MAX_SPATIAL_MEMORIES = 500`

**추가 클래스/메서드**:
```
static final int MAX_SPATIAL_MEMORIES = 500
record SpatialEntry(BlockPos pos, String label, long tick)
void remember(BlockPos pos, String label, long tick)
Optional<SpatialEntry> findNearest(BlockPos current, String label) → Optional
List<SpatialEntry> findInRadius(BlockPos center, int radius) → List
```

**테스트** (`memory/spatial/SpatialMemoryTest.java`):
1. "village" at (100,64,200) → findNearest(0,64,0, "village") → (100,64,200)
2. 501개 기록 → size=500 (가장 오래된 것 제거)
3. findInRadius(0,0,0, 10) → 반경 내 항목만

---

### C-02. 시간 기억 (이벤트 타임라인)

**파일**: `memory/temporal/TemporalMemory.java` (신규)

**목표**:
- 이벤트를 시간순으로 기록
- `record(String event, long tick)` → 타임라인에 추가
- `getTimeline(long fromTick, long toTick)` → 범위 내 이벤트
- `MAX_TIMELINE_SIZE = 1000`

**추가 클래스/메서드**:
```
static final int MAX_TIMELINE_SIZE = 1000
record TimelineEvent(String event, long tick)
void record(String event, long tick)
List<TimelineEvent> getTimeline(long fromTick, long toTick) → List
List<TimelineEvent> getRecent(int count) → List
```

**테스트** (`memory/temporal/TemporalMemoryTest.java`):
1. 이벤트 3개 기록 → getTimeline 범위 내 2개
2. 1001개 → size=1000
3. getRecent(5) → 최근 5개

---

### C-03. 연관 기억 (A→B 관계)

**파일**: `memory/associative/AssociativeMemory.java` (신규)

**목표**:
- 개념 간 연관 관계 저장 (A→B)
- `associate(String conceptA, String conceptB, double strength)` → 연관 생성
- `getAssociations(String concept)` → 연관된 개념 리스트 (강도 순)
- 강도 0.0~1.0, `DECAY_PER_TICK = 0.0001`

**추가 클래스/메서드**:
```
static final double DECAY_PER_TICK = 0.0001
record Association(String target, double strength)
void associate(String conceptA, String conceptB, double strength)
List<Association> getAssociations(String concept) → List
void decay(long ticksElapsed)  // 모든 연관 강도 감소
```

**테스트** (`memory/associative/AssociativeMemoryTest.java`):
1. "cave"→"diamond" strength=0.8 → getAssociations("cave") 포함
2. decay(1000) → strength 0.8-0.1=0.7
3. 여러 연관 → 강도 내림차순 정렬

---

### C-04. 망각 곡선 (오래된 기억 희미해짐)

**파일**: `memory/forgetting/ForgettingCurve.java` (신규)

**목표**:
- 에빙하우스 망각 곡선 모델
- `getRetention(long ticksSinceEvent)` → 기억 유지율 (0.0~1.0)
- 공식: `retention = e^(-ticksSinceEvent / HALF_LIFE)`, `HALF_LIFE = 24000` (하루)
- 유지율 < `FORGET_THRESHOLD = 0.1` → 망각

**추가 클래스/메서드**:
```
static final long HALF_LIFE = 24000L
static final double FORGET_THRESHOLD = 0.1
double getRetention(long ticksSinceEvent) → double
boolean shouldForget(long ticksSinceEvent) → boolean
```

**테스트** (`memory/forgetting/ForgettingCurveTest.java`):
1. tick=0 → retention≈1.0
2. tick=24000 → retention≈0.37 (e^-1)
3. tick=100000 → shouldForget=true

---

### C-05. 중요 기억 고정 (pin)

**파일**: `memory/pinning/MemoryPinner.java` (신규)

**목표**:
- 중요 기억을 pin하여 망각 방지
- `pin(String memoryId)` → 해당 기억 고정
- `unpin(String memoryId)` → 고정 해제
- `isPinned(String memoryId)` → boolean
- `MAX_PINNED = 20`

**추가 클래스/메서드**:
```
static final int MAX_PINNED = 20
Set<String> pinnedMemories
boolean pin(String memoryId) → boolean  // MAX 초과 시 false
void unpin(String memoryId)
boolean isPinned(String memoryId) → boolean
Set<String> getAllPinned() → Set
```

**테스트** (`memory/pinning/MemoryPinnerTest.java`):
1. pin("m1") → isPinned=true
2. 21번째 pin → false
3. unpin("m1") → isPinned=false

---

### C-06. 기억 검색 최적화

**파일**: `memory/search/MemorySearchEngine.java` (신규)

**목표**:
- 키워드 기반 기억 검색
- `search(String keyword, List<MemoryEntry> memories)` → 관련 기억 리스트
- 라벨/이벤트명에 keyword 포함 시 매칭
- 결과를 관련도(매칭 수)+최신순 정렬

**추가 클래스/메서드**:
```
record MemoryEntry(String id, String content, long tick, Set<String> tags)
List<MemoryEntry> search(String keyword, List<MemoryEntry> memories) → List
double calculateRelevance(String keyword, MemoryEntry entry) → double
```

**테스트** (`memory/search/MemorySearchEngineTest.java`):
1. keyword="diamond" → diamond 포함 기억만 반환
2. 관련도 높은 것이 먼저
3. 매칭 없음 → 빈 리스트

---

### C-07. 기억 요약 (N개→1개 압축)

**파일**: `memory/summarization/MemorySummarizer.java` (신규)

**목표**:
- 유사한 기억 N개를 1개로 압축
- `summarize(List<MemoryEntry> entries)` → MemoryEntry (태그 합집합, 최신 tick)
- 같은 label끼리 그룹화 → 그룹별 요약
- `SUMMARIZE_THRESHOLD = 5` (같은 label 5개 이상 시 요약)

**추가 클래스/메서드**:
```
static final int SUMMARIZE_THRESHOLD = 5
MemoryEntry summarize(List<MemoryEntry> entries) → MemoryEntry
Map<String, List<MemoryEntry>> groupByLabel(List<MemoryEntry> entries) → Map
List<MemoryEntry> autoSummarize(List<MemoryEntry> all) → List  // threshold 넘는 그룹만 요약
```

**테스트** (`memory/summarization/MemorySummarizerTest.java`):
1. 같은 label 5개 → 1개로 요약
2. 요약 결과에 모든 태그 포함
3. 4개 → 요약 안 됨

---

### C-08. 기억 공유 (다른 동료에게 전달)

**파일**: `memory/sharing/MemorySharer.java` (신규)

**목표**:
- 기억을 직렬화하여 다른 동반자에게 전달 가능
- `serialize(List<MemoryEntry> memories)` → String (JSON-like)
- `deserialize(String data)` → List<MemoryEntry>
- 공유 시 status code: `"memory:shared:count=<n>:to=<companionId>"`

**추가 클래스/메서드**:
```
String serialize(List<MemoryEntry> memories) → String
List<MemoryEntry> deserialize(String data) → List
String emitShareCode(int count, String companionId) → String
```

**테스트** (`memory/sharing/MemorySharerTest.java`):
1. serialize → deserialize 라운드트립 → 데이터 보존
2. 빈 리스트 → 빈 문자열
3. emitShareCode 형식 확인

---

### C-09. 기억 기반 예측

**파일**: `memory/prediction/MemoryPredictor.java` (신규)

**목표**:
- 과거 기억 패턴으로 미래 예측
- `predict(String eventType, List<TimelineEvent> history)` → Optional<Long> (예측 다음 발생 tick)
- 최근 N회 평균 간격으로 예측
- `MIN_SAMPLES = 3` (3회 이상이어야 예측)

**추가 클래스/메서드**:
```
static final int MIN_SAMPLES = 3
Optional<Long> predict(String eventType, List<TimelineEvent> history, long currentTick) → Optional<Long>
double calculateAverageInterval(List<Long> ticks) → double
```

**테스트** (`memory/prediction/MemoryPredictorTest.java`):
1. ticks=[100,200,300] → 다음 예측=400
2. 2개 샘플 → Optional.empty()
3. 빈 히스토리 → Optional.empty()

---

### C-10. 기억 시각화 API

**파일**: `memory/visualization/MemoryVisualizer.java` (신규)

**목표**:
- 기억 데이터를 텍스트 기반으로 시각화
- `visualizeTimeline(List<TimelineEvent> events, int width)` → String (타임라인)
- `visualizeSpatial(List<SpatialEntry> entries, int mapSize)` → String (2D 맵)
- status code: `"memory:visualize:type=<type>:entries=<n>"`

**추가 클래스/메서드**:
```
String visualizeTimeline(List<TimelineEvent> events, int width) → String
String visualizeSpatial(List<SpatialEntry> entries, int mapSize) → String
String emitVisualizeCode(String type, int entries) → String
```

**테스트** (`memory/visualization/MemoryVisualizerTest.java`):
1. 5개 이벤트 → 5줄 타임라인
2. 3개 공간 기억 → mapSize x mapSize 그리드
3. 빈 입력 → 빈 문자열

---

## D. 수집 자동화 완전체 (10가지)

### D-01. 수집 루트 최적화

**파일**: `gather/automation/CollectionRouteOptimizer.java` (신규)

**목표**:
- 여러 수집 목표를 최단 경로로 순회
- `optimize(BlockPos start, List<BlockPos> targets)` → List<BlockPos> (정렬된 순서)
- 그리디 nearest-neighbor 알고리즘
- `MAX_ROUTE_TARGETS = 15`

**추가 클래스/메서드**:
```
static final int MAX_ROUTE_TARGETS = 15
List<BlockPos> optimize(BlockPos start, List<BlockPos> targets) → List
double calculateTotalDistance(BlockPos start, List<BlockPos> route) → double
```

**테스트** (`gather/automation/CollectionRouteOptimizerTest.java`):
1. 3개 타겟 → 가까운 순 정렬
2. 16개 → 15개로 제한
3. 빈 타겟 → 빈 리스트

---

### D-02. 아이템 가치 동적 업데이트

**파일**: `gather/automation/DynamicItemValuation.java` (신규)

**목표**:
- 수집 아이템 가치를 상황에 따라 동적 조정
- 기본 가치 + 수요 보정 (인벤에 적으면 가치 ↑)
- `getValue(String itemId, int currentCount, int targetCount)` → double
- `SCARCITY_MULTIPLIER = 2.0` (0개일 때)

**추가 클래스/메서드**:
```
static final double SCARCITY_MULTIPLIER = 2.0
double getValue(String itemId, int currentCount, int targetCount) → double
double getScarcityBonus(int currentCount, int targetCount) → double
```

**테스트** (`gather/automation/DynamicItemValuationTest.java`):
1. current=0, target=10 → 최대 scarcity
2. current=target → scarcity=0
3. current > target → 가치 감소

---

### D-03. 수집 목표 자동 설정

**파일**: `gather/automation/CollectionGoalSetter.java` (신규)

**목표**:
- 현재 상황 기반 수집 목표 자동 결정
- 식량 부족 → 식량 수집, 장비 약함 → 광석 수집
- `evaluateNeeds(Map<String, Integer> inventory)` → List<CollectionGoal>
- `FOOD_THRESHOLD = 10`, `TOOL_DURABILITY_THRESHOLD = 20`

**추가 클래스/메서드**:
```
static final int FOOD_THRESHOLD = 10
static final int TOOL_DURABILITY_THRESHOLD = 20
record CollectionGoal(String itemType, int targetCount, int priority)
List<CollectionGoal> evaluateNeeds(Map<String, Integer> inventory) → List
```

**테스트** (`gather/automation/CollectionGoalSetterTest.java`):
1. food=3 → 식량 목표 생성 (priority 높음)
2. food=20, tools OK → 빈 목표 또는 낮은 priority
3. 여러 부족 → priority 순 정렬

---

### D-04. 수집 중 위험 회피

**파일**: `gather/automation/CollectionSafetyGuard.java` (신규)

**목표**:
- 수집 중 위험 감지 → 회피/중단
- `evaluateRisk(int nearbyMobCount, double nearestMobDistance, boolean isNight)` → RiskLevel
- `SAFE_DISTANCE = 12`, 야간+몹 → HIGH
- RiskLevel: LOW/MEDIUM/HIGH

**추가 클래스/메서드**:
```
static final int SAFE_DISTANCE = 12
enum RiskLevel { LOW, MEDIUM, HIGH }
RiskLevel evaluateRisk(int mobCount, double nearestDistance, boolean isNight) → RiskLevel
boolean shouldAbort(RiskLevel level) → boolean  // HIGH면 true
```

**테스트** (`gather/automation/CollectionSafetyGuardTest.java`):
1. night=true, mobCount=2, distance=8 → HIGH
2. night=false, mobCount=0 → LOW
3. HIGH → shouldAbort=true

---

### D-05. 수집 후 자동 분류/저장

**파일**: `gather/automation/ItemSorter.java` (신규)

**목표**:
- 수집한 아이템을 카테고리별 분류
- `categorize(String itemId)` → "tool"/"food"/"ore"/"block"/"misc"
- `sortInventory(List<String> items)` → Map<String, List<String>>
- 카테고리별 상자에 저장하는 계획 생성

**추가 클래스/메서드**:
```
String categorize(String itemId) → String
Map<String, List<String>> sortInventory(List<String> items) → Map
static final Map<String, Set<String>> CATEGORY_MAP  // 사전 정의
```

**테스트** (`gather/automation/ItemSorterTest.java`):
1. "diamond_pickaxe" → "tool"
2. "bread" → "food"
3. 여러 아이템 → 올바른 카테고리 분류

---

### D-06. 수집 통계 대시보드

**파일**: `gather/automation/CollectionStatsDashboard.java` (신규)

**목표**:
- 수집 이력 통계
- `recordCollection(String itemId, int count, long tick)` → 기록
- `getStats()` → 총 수집량, 카테고리별, 시간대별
- status code: `"gather:stats:total=<n>:session=<n>"`

**추가 클래스/메서드**:
```
void recordCollection(String itemId, int count, long tick)
CollectionStats getStats() → CollectionStats
record CollectionStats(int totalItems, Map<String, Integer> byCategory, double itemsPerMinute)
String toStatusCode(CollectionStats stats) → String
```

**테스트** (`gather/automation/CollectionStatsDashboardTest.java`):
1. 10개 기록 → totalItems=10
2. "tool" 3개 + "food" 7개 → byCategory 올바름
3. 빈 기록 → totalItems=0

---

### D-07. 희귀 아이템 알림

**파일**: `gather/automation/RareItemAlert.java` (신규)

**목표**:
- 희귀 아이템 발견 시 알림
- `RARE_ITEMS = Set.of("diamond", "emerald", "ancient_debris", "netherite_scrap")`
- `checkRare(String itemId)` → boolean
- status code: `"gather:rare_found:item=<id>"`

**추가 클래스/메서드**:
```
static final Set<String> RARE_ITEMS = Set.of("diamond", "emerald", "ancient_debris", "netherite_scrap")
boolean checkRare(String itemId) → boolean
String emitAlertCode(String itemId) → String
```

**테스트** (`gather/automation/RareItemAlertTest.java`):
1. "diamond" → checkRare=true
2. "cobblestone" → false
3. emitAlertCode("emerald") → 형식 확인

---

### D-08. 수집 경쟁

**파일**: `gather/automation/CollectionCompetition.java` (신규)

**목표**:
- 다른 플레이어가 같은 아이템 수집 시 경쟁 인식
- `detectCompetition(String targetItem, boolean otherPlayerNearby)` → boolean
- 경쟁 시 수집 우선순위 상승
- `COMPETITION_PRIORITY_BOOST = 2`

**추가 클래스/메서드**:
```
static final int COMPETITION_PRIORITY_BOOST = 2
boolean detectCompetition(String targetItem, boolean otherPlayerNearby) → boolean
int adjustPriority(int basePriority, boolean competition) → int
```

**테스트** (`gather/automation/CollectionCompetitionTest.java`):
1. otherPlayerNearby=true → competition=true
2. basePriority=3, competition=true → 5
3. competition=false → basePriority 그대로

---

### D-09. 수집 제한

**파일**: `gather/automation/CollectionFilter.java` (신규)

**목표**:
- 특정 아이템만 수집하도록 필터
- `setFilter(Set<String> allowedItems)` → 허용 리스트 설정
- `shouldCollect(String itemId)` → 필터에 포함되면 true
- 필터 비어있으면 모든 아이템 수집

**추가 클래스/메서드**:
```
Set<String> allowedItems
void setFilter(Set<String> items)
boolean shouldCollect(String itemId) → boolean
void clearFilter()
boolean hasFilter() → boolean
```

**테스트** (`gather/automation/CollectionFilterTest.java`):
1. filter=["diamond","iron"] → "diamond"=true, "dirt"=false
2. 빈 필터 → 모두 true
3. clearFilter → 모두 true

---

### D-10. 수집 완료 보고

**파일**: `gather/automation/CollectionCompletionReporter.java` (신규)

**목표**:
- 수집 목표 달성 시 보고
- `checkCompletion(Map<String, Integer> goals, Map<String, Integer> current)` → List<String> (완료된 목표)
- 완료 시 status code: `"gather:complete:item=<id>:collected=<n>"`
- 전체 완료 시: `"gather:all_complete"`

**추가 클래스/메서드**:
```
List<String> checkCompletion(Map<String, Integer> goals, Map<String, Integer> current) → List
boolean isAllComplete(Map<String, Integer> goals, Map<String, Integer> current) → boolean
String emitCompletionCode(String itemId, int collected) → String
```

**테스트** (`gather/automation/CollectionCompletionReporterTest.java`):
1. goal=diamond:5, current=diamond:5 → ["diamond"] 포함
2. goal=diamond:5, current=diamond:3 → 빈 리스트
3. 모든 목표 달성 → isAllComplete=true

---

## 공통 규칙 재확인

1. **status code만**: 컨트롤러에서 자연어 문자열 직접 삽입 금지. 모든 상태 전달은 `controller:category:detail` 형식 status code
2. **RegistryLexicon**: synonym→canonical ID 매핑만 담당. 비즈니스 로직 없음
3. **하드코딩 금지**: 모든 임계값은 `static final` 상수 선언
4. **테스트**: 각 작업당 최소 2-3개. 순수 단위 테스트 우선 (Minecraft 서버 mock 없이 작동하는 테스트)
5. **빌드**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 작업 완료 체크리스트

- [x] A-01. 건물 내부 가구 배치
- [x] A-02. 정원/울타리 자동 배치
- [x] A-03. 건물 확장 시스템
- [x] A-04. 재료 자동 조달
- [x] A-05. 건축 계획 시각화
- [x] A-06. 다층 건물 지원
- [x] A-07. 건물 유형 학습
- [x] A-08. 건물 위치 추천
- [x] A-09. 건축 중 적 대응
- [x] A-10. 건물 방어 설비
- [x] A-11. 건물 복원
- [x] A-12. 건물 해체
- [x] A-13. 건물 복제
- [x] A-14. 건물 스케일 조정
- [x] A-15. 건물 주변 조경
- [ ] B-01. 광맥 추적 알고리즘
- [ ] B-02. 안전한 채굴 경로
- [ ] B-03. 채굴 로봇 패턴 (자동 반복)
- [ ] B-04. 도구 자동 교체
- [ ] B-05. 광석 감정 (가치 판단)
- [ ] B-06. 채굴 효율 리포트
- [ ] B-07. 스트립 마이닝 자동화
- [ ] B-08. 네더 채굴 적응
- [ ] B-09. 엔드 채굴 적응
- [ ] B-10. 채굴 중 몹 대응
- [ ] B-11. 채굴 후 정리
- [ ] B-12. 폐광 탐색
- [ ] B-13. 보물 상자 탐지
- [ ] B-14. 채굴 깊이 자동 결정
- [ ] B-15. 채굴 계획 수립
- [ ] C-01. 공간 기억 (3D 맵)
- [ ] C-02. 시간 기억 (이벤트 타임라인)
- [ ] C-03. 연관 기억 (A→B 관계)
- [ ] C-04. 망각 곡선 (오래된 기억 희미해짐)
- [ ] C-05. 중요 기억 고정 (pin)
- [ ] C-06. 기억 검색 최적화
- [ ] C-07. 기억 요약 (N개→1개 압축)
- [ ] C-08. 기억 공유 (다른 동료에게 전달)
- [ ] C-09. 기억 기반 예측
- [ ] C-10. 기억 시각화 API
- [ ] D-01. 수집 루트 최적화
- [ ] D-02. 아이템 가치 동적 업데이트
- [ ] D-03. 수집 목표 자동 설정
- [ ] D-04. 수집 중 위험 회피
- [ ] D-05. 수집 후 자동 분류/저장
- [ ] D-06. 수집 통계 대시보드
- [ ] D-07. 희귀 아이템 알림
- [ ] D-08. 수집 경쟁
- [ ] D-09. 수집 제한
- [ ] D-10. 수집 완료 보고
- [ ] 모든 50개 작업이 위 명세대로 구현됨
- [ ] 각 작업당 최소 2-3개 테스트 케이스 통과
- [ ] `./gradlew test` 전체 통과
- [x] `coordination/STATE.md` Phase 46 열 업데이트

# TASK_CODEX2_PHASE42 — 대형 지시서 (50개 작업)

> **소유권**: `build/BuildController`, `build/DigController`, `gather/GatherController`, `memory/MemorySystem`, `build/ProceduralHouseGenerator`, `build/StructureTemplate`, `gather/InventoryController`
> **금지**: 자연어 문자열 직접 삽입 금지(status code만), NLU 황금 테스트셋 추가 없음, RegistryLexicon은 synonym→canonical ID 매핑만
> **빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
> **절대 하드코딩 금지** — 임계값/상수는 `static final` 상수로 선언
> **각 기능은 테스트 코드로 검증** (최소 3개 테스트 케이스)

---

## 최종 목표

이 모드의 AI 동반자가 마치 사람이 플레이하는 것처럼 보이도록:
- **변칙성**: 매번 똑같이 행동하지 않음 (채굴 패턴 교번, 건축 재료 선택 편차)
- **자율성**: 플레이어 지시 없이도 스스로 판단하고 행동 (자원 부족 감지, 환경 적응)
- **자연스러운 보고**: 상황에 맞는 진행률, 발견 알림, 환경 변화 보고
- **실수와 학습**: 수집 실패 패턴 기억, 채굴 경로 개선, 환경 위험 학습

---

## A. 환경 적응 시스템 (15가지)

### A-01. 바이옴 감지 및 행동 변화

**파일**: `gather/BiomeDetector.java` (신규), `gather/GatherController.java` (수정)

**목표**:
- 현재 바이옴 타입 감지 → 행동 우선순위 조정
- `detectBiome(ServerWorld world, BlockPos pos)` → `BiomeCategory` enum
- `BiomeCategory`: `DESERT`, `JUNGLE`, `OCEAN`, `SNOW`, `NETHER`, `CAVE`, `PLAINS`, `OTHER`
- 바이옴별 행동 힌트: DESERT → `"env:biome_action:find_water"`, JUNGLE → `"env:biome_action:careful_navigation"`
- `env:biome_detected:<category>` status code

**추가 클래스/메서드**:
```
BiomeDetector.detectBiome(ServerWorld world, BlockPos pos) → BiomeCategory
BiomeCategory { DESERT, JUNGLE, OCEAN, SNOW, NETHER, CAVE, PLAINS, OTHER }
BiomeCategory.getActionHint() → String  // status code 형식 행동 힌트
```

**테스트** (`gather/BiomeDetectorTest.java`):
1. DESERT.getActionHint() → "env:biome_action:find_water"
2. NETHER.getActionHint() → "env:biome_action:fire_resistance"
3. 모든 BiomeCategory 값의 getActionHint()가 null이 아닌 비어있지 않은 문자열

---

### A-02. 날씨별 행동 조정

**파일**: `gather/WeatherBehaviorPolicy.java` (신규)

**목표**:
- 현재 날씨 감지 → 행동 정책 결정
- `WeatherType`: `CLEAR`, `RAIN`, `THUNDER`
- `getPolicy(WeatherType weather)` → `WeatherPolicy`
- RAIN → 실내 작업 우선 (`"env:weather_policy:prefer_indoor"`), THUNDER → 대피 (`"env:weather_policy:seek_shelter"`)
- CLEAR → 제한 없음 (`"env:weather_policy:normal"`)

**추가 클래스/메서드**:
```
WeatherBehaviorPolicy.getPolicy(WeatherType weather) → String  // status code
WeatherType { CLEAR, RAIN, THUNDER }
WeatherBehaviorPolicy.shouldSeekShelter(WeatherType weather) → boolean
WeatherBehaviorPolicy.shouldPreferIndoor(WeatherType weather) → boolean
```

**테스트** (`gather/WeatherBehaviorPolicyTest.java`):
1. THUNDER → shouldSeekShelter() == true
2. RAIN → shouldPreferIndoor() == true
3. CLEAR → shouldSeekShelter() == false, shouldPreferIndoor() == false

---

### A-03. 시간대별 행동

**파일**: `gather/TimeOfDayPolicy.java` (신규)

**목표**:
- 게임 시간대에 따른 행동 정책
- 낮(0~12000틱): 야외 활동 우선 → `"env:time_policy:outdoor"`
- 밤(12000~24000틱): 실내/경계 → `"env:time_policy:indoor_alert"`
- `isDaytime(long worldTimeTicks)` → boolean
- `getPolicy(long worldTimeTicks)` → status code

**추가 클래스/메서드**:
```
TimeOfDayPolicy.isDaytime(long worldTimeTicks) → boolean
TimeOfDayPolicy.getPolicy(long worldTimeTicks) → String
static final long DAY_START = 0
static final long DAY_END = 12000
```

**테스트** (`gather/TimeOfDayPolicyTest.java`):
1. worldTime=6000 → isDaytime() == true, policy="env:time_policy:outdoor"
2. worldTime=15000 → isDaytime() == false, policy="env:time_policy:indoor_alert"
3. worldTime=0 → isDaytime() == true

---

### A-04. 고도별 행동

**파일**: `gather/AltitudeBehaviorPolicy.java` (신규)

**목표**:
- Y 좌표 기반 행동 조정
- y < `DEEP_THRESHOLD = 0` → 채굴 집중 (`"env:altitude:deep_mining"`)
- y > `HIGH_THRESHOLD = 100` → 낙하 주의 (`"env:altitude:fall_danger"`)
- 그 사이 → 일반 (`"env:altitude:normal"`)

**추가 클래스/메서드**:
```
AltitudeBehaviorPolicy.classify(int y) → String  // status code
AltitudeBehaviorPolicy.isDeep(int y) → boolean
AltitudeBehaviorPolicy.isHigh(int y) → boolean
static final int DEEP_THRESHOLD = 0
static final int HIGH_THRESHOLD = 100
```

**테스트** (`gather/AltitudeBehaviorPolicyTest.java`):
1. y=-20 → "env:altitude:deep_mining"
2. y=120 → "env:altitude:fall_danger"
3. y=64 → "env:altitude:normal"

---

### A-05. 물속 행동 (숨 참기 시간 추적, 자동 부상)

**파일**: `gather/UnderwaterBehaviorPolicy.java` (신규)

**목표**:
- 물속 상태 감지 → 산소 잔여 시간 추적
- `MAX_AIR_TICKS = 300` (15초 기본)
- `SURFACE_THRESHOLD = 100` — 산소 잔여 100틱 미만 시 `"env:underwater:surface_now"` status code
- `isSubmerged(CompanionEntity companion)` → boolean
- `getAirRemaining(CompanionEntity companion)` → int

**추가 클래스/메서드**:
```
UnderwaterBehaviorPolicy.isSubmerged(CompanionEntity companion) → boolean
UnderwaterBehaviorPolicy.checkAir(int airRemaining) → Optional<String>
static final int MAX_AIR_TICKS = 300
static final int SURFACE_THRESHOLD = 100
```

**테스트** (`gather/UnderwaterBehaviorPolicyTest.java`):
1. airRemaining=80 → "env:underwater:surface_now"
2. airRemaining=200 → Optional.empty()
3. airRemaining=100 → Optional.empty() (경계값: > 100이면 통과)

---

### A-06. 화재 지역 회피 (용암/네더 환경)

**파일**: `gather/FireHazardDetector.java` (신규)

**목표**:
- 주변 블록에서 용암/불 감지 → 회피 status code
- `FIRE_SCAN_RADIUS = 4` 블록 이내
- `detectFireHazard(ServerWorld world, BlockPos center)` → `Optional<String>`
- 용암 발견 시 `"env:hazard:lava_nearby"`, 불 발견 시 `"env:hazard:fire_nearby"`
- 네더 바이옴에서는 상시 `"env:hazard:nether_fire_ambient"` (과도한 경고 방지)

**추가 클래스/메서드**:
```
FireHazardDetector.detectFireHazard(ServerWorld world, BlockPos center) → Optional<String>
FireHazardDetector.isLavaBlock(BlockState state) → boolean
FireHazardDetector.isFireBlock(BlockState state) → boolean
static final int FIRE_SCAN_RADIUS = 4
```

**테스트** (`gather/FireHazardDetectorTest.java`):
1. 용암 블록 근처 → "env:hazard:lava_nearby"
2. 불 블록 근처 → "env:hazard:fire_nearby"
3. 안전 구역 → Optional.empty()

---

### A-07. 빙판 지역 미끄럼 감지

**파일**: `gather/IceSlipDetector.java` (신규)

**목표**:
- 발밑 블록이 얼음/빙판 타입인지 감지
- `ICE_BLOCK_TYPES` = ["ice", "packed_ice", "blue_ice", "frosted_ice"]
- `isOnIce(BlockState belowBlock)` → boolean
- 빙판 위 시 `"env:surface:ice_slippery"` status code → 이동 속도 조심 힌트

**추가 클래스/메서드**:
```
IceSlipDetector.isOnIce(BlockState belowBlock) → boolean
IceSlipDetector.emitIceWarning() → String
static final String[] ICE_BLOCK_TYPES
```

**테스트** (`gather/IceSlipDetectorTest.java`):
1. "ice" 블록 → isOnIce() == true
2. "stone" 블록 → isOnIce() == false
3. "blue_ice" 블록 → isOnIce() == true

---

### A-08. 눈 지역 이동 속도 감소 인식

**파일**: `gather/SnowMovementPolicy.java` (신규)

**목표**:
- 눈/눈 블록 위 이동 시 속도 감소 인식
- `SNOW_BLOCK_TYPES` = ["snow", "snow_block", "powder_snow"]
- `isInSnow(BlockState belowBlock)` → boolean
- 눈 위 시 `"env:surface:snow_slow"` status code
- powder_snow 감지 시 `"env:surface:powder_snow_danger"` (빠지는 위험)

**추가 클래스/메서드**:
```
SnowMovementPolicy.isInSnow(BlockState belowBlock) → boolean
SnowMovementPolicy.isPowderSnow(BlockState belowBlock) → boolean
SnowMovementPolicy.getMovementWarning(BlockState belowBlock) → Optional<String>
```

**테스트** (`gather/SnowMovementPolicyTest.java`):
1. "snow" → "env:surface:snow_slow"
2. "powder_snow" → "env:surface:powder_snow_danger"
3. "grass_block" → Optional.empty()

---

### A-09. 정글 밀집 지역 경로 탐색 조정

**파일**: `gather/DenseVegetationNavigator.java` (신규)

**목표**:
- 정글 바이옴에서 잎/덩굴 블록 밀도 측정
- `DENSE_THRESHOLD = 8` — 스캔 범위(3x3x3) 내 잎/덩굴 블록 8개 이상 → 밀집
- `isDenseVegetation(ServerWorld world, BlockPos center)` → boolean
- 밀집 시 `"env:navigation:dense_vegetation"` → 경로 탐색 우회 힌트
- `VEGETATION_BLOCKS` = ["oak_leaves", "jungle_leaves", "vine", "azalea_leaves"]

**추가 클래스/메서드**:
```
DenseVegetationNavigator.isDenseVegetation(ServerWorld world, BlockPos center) → boolean
DenseVegetationNavigator.countVegetation(ServerWorld world, BlockPos center) → int
static final int DENSE_THRESHOLD = 8
static final String[] VEGETATION_BLOCKS
```

**테스트** (`gather/DenseVegetationNavigatorTest.java`):
1. 잎 10개 → isDenseVegetation() == true
2. 잎 5개 → isDenseVegetation() == false
3. VEGETATION_BLOCKS 최소 4개 항목 포함

---

### A-10. 동굴 내부 어둠 감지 → 횃불 설치

**파일**: `gather/DarknessDetector.java` (신규)

**목표**:
- 현재 위치 광량(light level) 감지
- `DARK_THRESHOLD = 3` — 광량 3 이하 시 `"env:light:too_dark"` status code
- `MOB_SPAWN_THRESHOLD = 7` — 7 이하 시 `"env:light:mob_spawn_risk"` (몹 스폰 위험)
- `shouldPlaceTorch(int lightLevel)` → boolean

**추가 클래스/메서드**:
```
DarknessDetector.checkLightLevel(int lightLevel) → Optional<String>
DarknessDetector.shouldPlaceTorch(int lightLevel) → boolean
static final int DARK_THRESHOLD = 3
static final int MOB_SPAWN_THRESHOLD = 7
```

**테스트** (`gather/DarknessDetectorTest.java`):
1. lightLevel=2 → "env:light:too_dark"
2. lightLevel=5 → "env:light:mob_spawn_risk"
3. lightLevel=12 → Optional.empty()

---

### A-11. 모래/자갈 낙하 위험 감지

**파일**: `gather/FallingBlockDetector.java` (신규)

**목표**:
- 천장/위 블록이 모래/자갈인지 감지 → 채굴 시 낙하 위험
- `FALLING_BLOCK_TYPES` = ["sand", "gravel", "red_sand", "suspicious_sand", "suspicious_gravel"]
- `hasFallingBlockAbove(ServerWorld world, BlockPos pos)` → boolean
- 감지 시 `"env:hazard:falling_block_above"` status code

**추가 클래스/메서드**:
```
FallingBlockDetector.hasFallingBlockAbove(ServerWorld world, BlockPos pos) → boolean
FallingBlockDetector.isFallingBlock(BlockState state) → boolean
static final String[] FALLING_BLOCK_TYPES
```

**테스트** (`gather/FallingBlockDetectorTest.java`):
1. 위에 "sand" → hasFallingBlockAbove() == true
2. 위에 "stone" → false
3. 위에 "gravel" → true

---

### A-12. 강물 흐름 방향 인식

**파일**: `gather/WaterFlowDetector.java` (신규)

**목표**:
- 근처 물 블록의 흐름 방향 감지
- `detectFlowDirection(ServerWorld world, BlockPos waterPos)` → `FlowDirection` enum
- `FlowDirection`: `NORTH`, `SOUTH`, `EAST`, `WEST`, `STILL`, `UNKNOWN`
- 흐르는 물에서 이동 시 `"env:water:flowing:<direction>"` status code

**추가 클래스/메서드**:
```
WaterFlowDetector.detectFlowDirection(ServerWorld world, BlockPos waterPos) → FlowDirection
FlowDirection { NORTH, SOUTH, EAST, WEST, STILL, UNKNOWN }
WaterFlowDetector.isFlowing(ServerWorld world, BlockPos waterPos) → boolean
```

**테스트** (`gather/WaterFlowDetectorTest.java`):
1. 고요한 물 → STILL
2. FlowDirection 값 6개 존재 확인
3. isFlowing() 반환값이 STILL이 아닌 방향일 때 true

---

### A-13. 현재 환경 상태 코드 통합

**파일**: `gather/EnvironmentStatusBuilder.java` (신규)

**목표**:
- 현재 환경 상태를 하나의 종합 status code로 빌드
- 형식: `"env:biome=<biome>:weather=<weather>:time=<day|night>:altitude=<category>"`
- `build(BiomeCategory biome, WeatherType weather, long worldTimeTicks, int y)` → String
- 각 구성 요소를 개별 정책 클래스에서 가져와 조합

**추가 클래스/메서드**:
```
EnvironmentStatusBuilder.build(BiomeCategory biome, WeatherType weather, long worldTimeTicks, int y) → String
EnvironmentStatusBuilder.buildMinimal(BiomeCategory biome, WeatherType weather) → String
```

**테스트** (`gather/EnvironmentStatusBuilderTest.java`):
1. DESERT, RAIN, 6000, 64 → "env:biome=DESERT:weather=RAIN:time=day:altitude=normal"
2. NETHER, CLEAR, 15000, -10 → "env:biome=NETHER:weather=CLEAR:time=night:altitude=deep_mining"
3. buildMinimal(PLAINS, CLEAR) → "env:biome=PLAINS:weather=CLEAR"

---

### A-14. 환경 변화 기록 (MemorySystem)

**파일**: `memory/EnvironmentChangeLogger.java` (신규), `memory/MemorySystem.java` (수정)

**목표**:
- 환경 상태 변화(바이옴 전환, 날씨 변화, 시간 전환) 시 MemoryEvent 기록
- `MemoryEventType`에 `ENVIRONMENT_CHANGE` 추가 (또는 기존 타입 활용)
- `logChange(String previousEnvCode, String currentEnvCode, long gameTick)` → MemoryEvent 생성
- 최근 `MAX_ENV_EVENTS = 10`개 환경 이벤트 유지

**추가 클래스/메서드**:
```
EnvironmentChangeLogger.logChange(String previousEnvCode, String currentEnvCode, long gameTick) → MemoryEvent
EnvironmentChangeLogger.hasChanged(String previousEnvCode, String currentEnvCode) → boolean
EnvironmentChangeLogger.getRecentChanges(int limit) → List<MemoryEvent>
static final int MAX_ENV_EVENTS = 10
```

**테스트** (`memory/EnvironmentChangeLoggerTest.java`):
1. 바이옴 변화 → hasChanged() == true, 이벤트 기록
2. 동일 환경 → hasChanged() == false
3. 11개 기록 → getRecentChanges() 사이즈 10 (FIFO)

---

### A-15. 환경 기반 장비 추천

**파일**: `gather/EnvironmentGearRecommender.java` (신규)

**목표**:
- 현재 환경에 맞는 장비/아이템 추천 status code
- NETHER → `"env:gear_recommend:fire_resistance_potion"`
- OCEAN/물속 → `"env:gear_recommend:water_breathing_potion"`
- CAVE → `"env:gear_recommend:torch"`
- SNOW → `"env:gear_recommend:leather_boots"` (powder snow 보호)
- `recommend(BiomeCategory biome, boolean isSubmerged, boolean isDark)` → `List<String>`

**추가 클래스/메서드**:
```
EnvironmentGearRecommender.recommend(BiomeCategory biome, boolean isSubmerged, boolean isDark) → List<String>
EnvironmentGearRecommender.getTopRecommendation(BiomeCategory biome) → Optional<String>
```

**테스트** (`gather/EnvironmentGearRecommenderTest.java`):
1. NETHER → 리스트에 "env:gear_recommend:fire_resistance_potion" 포함
2. CAVE + isDark=true → "env:gear_recommend:torch" 포함
3. PLAINS, isSubmerged=false, isDark=false → 빈 리스트

---

## B. 자원 관리 자동화 (15가지)

### B-01. 인벤토리 자동 분류 (전투/건축/식량/기타)

**파일**: `gather/InventoryCategoryClassifier.java` (신규)

**목표**:
- 아이템을 `ItemCategory` 기준으로 분류
- `ItemCategory`: `COMBAT`, `BUILDING`, `FOOD`, `TOOL`, `VALUABLE`, `MISC`
- `classify(String canonicalItemId)` → ItemCategory
- 분류 규칙: 무기/갑옷 → COMBAT, 블록류 → BUILDING, 음식 → FOOD, 곡괭이/삽 → TOOL, 다이아/에메랄드 → VALUABLE
- `CATEGORY_RULES` static final Map<String, ItemCategory>

**추가 클래스/메서드**:
```
InventoryCategoryClassifier.classify(String canonicalItemId) → ItemCategory
ItemCategory { COMBAT, BUILDING, FOOD, TOOL, VALUABLE, MISC }
InventoryCategoryClassifier.classifyAll(List<String> items) → Map<ItemCategory, List<String>>
```

**테스트** (`gather/InventoryCategoryClassifierTest.java`):
1. "iron_sword" → COMBAT
2. "cobblestone" → BUILDING
3. "cooked_beef" → FOOD

---

### B-02. 쓸모없는 아이템 자동 버리기 (cobblestone 64개 이상)

**파일**: `gather/JunkItemPolicy.java` (신규)

**목표**:
- 인벤토리에서 쓸모없는 아이템 과다 보유 시 버리기 제안
- `JUNK_THRESHOLD` Map: `"cobblestone"→64`, `"dirt"→64`, `"gravel"→32`, `"andesite"→64`
- `shouldDiscard(String canonicalItemId, int count)` → boolean
- `getDiscardAmount(String canonicalItemId, int count)` → 버릴 수량 (임계값 초과분)
- `"inventory:junk_discard:<itemId>:<amount>"` status code

**추가 클래스/메서드**:
```
JunkItemPolicy.shouldDiscard(String canonicalItemId, int count) → boolean
JunkItemPolicy.getDiscardAmount(String canonicalItemId, int count) → int
static final Map<String, Integer> JUNK_THRESHOLD
```

**테스트** (`gather/JunkItemPolicyTest.java`):
1. "cobblestone", count=80 → shouldDiscard() == true, getDiscardAmount() == 16
2. "cobblestone", count=30 → false
3. "diamond", count=100 → false (정크 목록에 없음)

---

### B-03. 상자에 정리 시 카테고리별 분류

**파일**: `gather/StorageSortPolicy.java` (신규)

**목표**:
- 상자에 아이템 저장 시 카테고리별 분류 → 상자 지정
- `assignChest(ItemCategory category, List<BlockPos> availableChests)` → BlockPos (가장 적합한 상자)
- 카테고리별 상자 매핑 저장 (`Map<ItemCategory, BlockPos>`)
- `"inventory:storage_sort:<category>:<chestPos>"` status code

**추가 클래스/메서드**:
```
StorageSortPolicy.assignChest(ItemCategory category, List<BlockPos> availableChests) → Optional<BlockPos>
StorageSortPolicy.registerChest(ItemCategory category, BlockPos chestPos)
StorageSortPolicy.getAssignment(ItemCategory category) → Optional<BlockPos>
```

**테스트** (`gather/StorageSortPolicyTest.java`):
1. COMBAT 카테고리 등록 후 getAssignment(COMBAT) → 등록된 위치
2. 미등록 카테고리 → Optional.empty()
3. 2개 카테고리 등록 → 각각 다른 상자 위치

---

### B-04. 도구 내구도 추적 → 교체 시점 알림

**파일**: `gather/ToolDurabilityTracker.java` (신규)

**목표**:
- 현재 장착 도구의 내구도 비율 추적
- `LOW_DURABILITY_THRESHOLD = 0.15` (15% 이하) → `"inventory:tool_durability_low:<toolId>"`
- `CRITICAL_DURABILITY_THRESHOLD = 0.05` (5% 이하) → `"inventory:tool_durability_critical:<toolId>"`
- `checkDurability(String toolId, int currentDurability, int maxDurability)` → Optional<String>

**추가 클래스/메서드**:
```
ToolDurabilityTracker.checkDurability(String toolId, int currentDurability, int maxDurability) → Optional<String>
ToolDurabilityTracker.getDurabilityPct(int currentDurability, int maxDurability) → double
static final double LOW_DURABILITY_THRESHOLD = 0.15
static final double CRITICAL_DURABILITY_THRESHOLD = 0.05
```

**테스트** (`gather/ToolDurabilityTrackerTest.java`):
1. 내구도 10%, maxDurability=100 → "inventory:tool_durability_low:iron_pickaxe"
2. 내구도 3% → "inventory:tool_durability_critical:iron_pickaxe"
3. 내구도 50% → Optional.empty()

---

### B-05. 제작 가능 아이템 자동 감지

**파일**: `gather/CraftableItemDetector.java` (신규)

**목표**:
- 현재 인벤토리 재료로 제작 가능한 아이템 목록 감지
- `detectCraftable(Map<String, Integer> inventory, Map<String, Map<String, Integer>> recipes)` → List<String>
- `COMMON_RECIPES` 상수 맵 (최소 10개 기본 레시피)
- `"inventory:craftable_detected:<itemId>"` status code

**추가 클래스/메서드**:
```
CraftableItemDetector.detectCraftable(Map<String, Integer> inventory, Map<String, Map<String, Integer>> recipes) → List<String>
CraftableItemDetector.canCraft(String itemId, Map<String, Integer> inventory, Map<String, Integer> recipe) → boolean
```

**테스트** (`gather/CraftableItemDetectorTest.java`):
1. oak_planks 4개 → "crafting_table" 제작 가능 감지
2. iron_ingot 3개 + stick 2개 → "iron_pickaxe" 감지
3. 빈 인벤토리 → 빈 목록

---

### B-06. 부족한 재료 자동 수집 제안

**파일**: `gather/MissingMaterialAdvisor.java` (신규)

**목표**:
- 제작 목표 아이템 대비 부족한 재료 식별
- `findMissing(String targetItemId, Map<String, Integer> inventory, Map<String, Integer> recipe)` → `Map<String, Integer>` (부족 재료:수량)
- `"inventory:missing_material:<materialId>:<needed>"` status code
- 부족 재료 기반 자동 수집 태스크 제안

**추가 클래스/메서드**:
```
MissingMaterialAdvisor.findMissing(String targetItemId, Map<String, Integer> inventory, Map<String, Integer> recipe) → Map<String, Integer>
MissingMaterialAdvisor.formatMissingReport(Map<String, Integer> missing) → String  // status code
```

**테스트** (`gather/MissingMaterialAdvisorTest.java`):
1. iron_pickaxe 레시피, iron_ingot 1개 보유 → {iron_ingot: 2, stick: 2}
2. 모든 재료 충분 → 빈 맵
3. formatMissingReport({iron_ingot: 2}) → "inventory:missing_material:iron_ingot:2"

---

### B-07. 장비 업그레이드 감지 (철→다이아 발견 시)

**파일**: `gather/GearUpgradeDetector.java` (신규)

**목표**:
- 현재 장비보다 상위 등급 재료 발견 시 알림
- `TIER_ORDER` = ["wood", "stone", "iron", "diamond", "netherite"]
- `detectUpgrade(String currentTier, String foundMaterial)` → Optional<String>
- 업그레이드 가능 시 `"inventory:gear_upgrade_available:<currentTier>_to_<newTier>"` status code

**추가 클래스/메서드**:
```
GearUpgradeDetector.detectUpgrade(String currentTier, String foundMaterial) → Optional<String>
GearUpgradeDetector.getTierIndex(String tier) → int
static final String[] TIER_ORDER
```

**테스트** (`gather/GearUpgradeDetectorTest.java`):
1. currentTier="iron", foundMaterial="diamond" → present, upgrade 감지
2. currentTier="diamond", foundMaterial="iron" → Optional.empty() (다운그레이드)
3. currentTier="iron", foundMaterial="iron" → Optional.empty() (동일)

---

### B-08. 식량 부족 경고 (3개 미만)

**파일**: `gather/FoodShortageDetector.java` (신규)

**목표**:
- 인벤토리 내 식량 아이템 수량 추적
- `LOW_FOOD_THRESHOLD = 3` — 식량 3개 미만 시 `"inventory:food_shortage:<count>"` status code
- `CRITICAL_FOOD_THRESHOLD = 0` — 0개 시 `"inventory:food_critical"`
- `checkFoodLevel(Map<String, Integer> inventory)` → Optional<String>
- 식량 판별: `FOOD_ITEMS` 상수 Set (cooked_beef, bread, apple, golden_apple 등)

**추가 클래스/메서드**:
```
FoodShortageDetector.checkFoodLevel(Map<String, Integer> inventory) → Optional<String>
FoodShortageDetector.countFood(Map<String, Integer> inventory) → int
FoodShortageDetector.isFood(String canonicalItemId) → boolean
static final int LOW_FOOD_THRESHOLD = 3
static final Set<String> FOOD_ITEMS
```

**테스트** (`gather/FoodShortageDetectorTest.java`):
1. 식량 2개 → "inventory:food_shortage:2"
2. 식량 0개 → "inventory:food_critical"
3. 식량 10개 → Optional.empty()

---

### B-09. 인벤토리 최적화 (같은 아이템 합치기)

**파일**: `gather/InventoryStackOptimizer.java` (신규)

**목표**:
- 동일 아이템이 여러 슬롯에 분산된 경우 합치기 제안
- `findMergeOpportunities(List<InventorySlot> slots)` → `List<MergeCandidate>`
- `MergeCandidate(String itemId, int fromSlot, int toSlot, int amount)`
- `"inventory:merge_available:<itemId>:<slotCount>"` status code
- 합치기 결과 빈 슬롯 수 보고

**추가 클래스/메서드**:
```
InventoryStackOptimizer.findMergeOpportunities(List<InventorySlot> slots) → List<MergeCandidate>
InventoryStackOptimizer.estimateFreedSlots(List<MergeCandidate> merges) → int
InventorySlot(int slot, String itemId, int count, int maxStackSize)
MergeCandidate(String itemId, int fromSlot, int toSlot, int amount)
```

**테스트** (`gather/InventoryStackOptimizerTest.java`):
1. cobblestone 슬롯 3개(20,20,20) → 1개 MergeCandidate (합쳐서 60)
2. 모든 슬롯 꽉참(64) → 빈 목록
3. 서로 다른 아이템 → 빈 목록

---

### B-10. 중요 아이템 보호 (다이아, 에메랄드 버리기 방지)

**파일**: `gather/ValuableItemProtector.java` (신규)

**목표**:
- 중요 아이템 목록 정의, 버리기/자동 폐기 방지
- `PROTECTED_ITEMS` = ["diamond", "emerald", "netherite_ingot", "enchanted_golden_apple", "nether_star", "elytra"]
- `isProtected(String canonicalItemId)` → boolean
- 버리기 시도 시 `"inventory:protected_item_blocked:<itemId>"` status code

**추가 클래스/메서드**:
```
ValuableItemProtector.isProtected(String canonicalItemId) → boolean
ValuableItemProtector.getProtectedItems() → Set<String>
static final Set<String> PROTECTED_ITEMS
```

**테스트** (`gather/ValuableItemProtectorTest.java`):
1. "diamond" → isProtected() == true
2. "cobblestone" → false
3. PROTECTED_ITEMS 최소 6개 항목

---

### B-11. 자원 예측 (현재 속도면 N분 후 철 부족)

**파일**: `gather/ResourceForecast.java` (신규)

**목표**:
- 자원 소비 속도 추적 → 고갈 예측 시간 계산
- `recordUsage(String resourceId, int amount, long gameTick)` → 사용량 기록
- `predictDepletion(String resourceId, int currentStock)` → `Optional<Long>` (예상 고갈 틱)
- `FORECAST_WINDOW_TICKS = 12000` (최근 10분 데이터 기반)
- 예상 고갈 시 `"inventory:resource_forecast:depleting:<resourceId>:<ticksRemaining>"` status code

**추가 클래스/메서드**:
```
ResourceForecast.recordUsage(String resourceId, int amount, long gameTick)
ResourceForecast.predictDepletion(String resourceId, int currentStock) → Optional<Long>
ResourceForecast.getUsageRate(String resourceId) → double  // 틱당 사용량
static final long FORECAST_WINDOW_TICKS = 12000
```

**테스트** (`gather/ResourceForecastTest.java`):
1. iron_ingot 사용 속도 2/분, 재고 10개 → 약 5분 후 고갈
2. 사용 기록 없음 → Optional.empty()
3. 사용량 0 → Optional.empty() (고갈 없음)

---

### B-12. 자동 제련 루틴 (광석→인곳)

**파일**: `gather/AutoSmeltPolicy.java` (신규)

**목표**:
- 인벤토리에 광석이 있고 근처에 화로가 있을 때 자동 제련 제안
- `SMELTABLE_ORES` Map: `"raw_iron"→"iron_ingot"`, `"raw_gold"→"gold_ingot"`, `"raw_copper"→"copper_ingot"`
- `shouldSmelt(Map<String, Integer> inventory, boolean furnaceNearby)` → `List<SmeltSuggestion>`
- `SmeltSuggestion(String oreId, String resultId, int count)`
- `"inventory:auto_smelt_suggested:<oreId>:<count>"` status code

**추가 클래스/메서드**:
```
AutoSmeltPolicy.shouldSmelt(Map<String, Integer> inventory, boolean furnaceNearby) → List<SmeltSuggestion>
AutoSmeltPolicy.isSmeltable(String canonicalItemId) → boolean
SmeltSuggestion(String oreId, String resultId, int count)
static final Map<String, String> SMELTABLE_ORES
```

**테스트** (`gather/AutoSmeltPolicyTest.java`):
1. raw_iron 5개 + 화로 있음 → SmeltSuggestion("raw_iron", "iron_ingot", 5)
2. raw_iron 5개 + 화로 없음 → 빈 목록
3. "cobblestone" → isSmeltable() == false

---

### B-13. 제련 완료 알림 및 회수

**파일**: `gather/SmeltCompletionTracker.java` (신규)

**목표**:
- 제련 시작 시간 기록 → 예상 완료 시간 추적
- `SMELT_TIME_TICKS = 200` (10초) per item
- `startTracking(String oreId, int count, long startTick)` → 예상 완료 틱
- `checkCompletion(long currentTick)` → `Optional<String>` (`"inventory:smelt_complete:<resultId>:<count>"`)

**추가 클래스/메서드**:
```
SmeltCompletionTracker.startTracking(String oreId, int count, long startTick) → long  // 완료 예상 틱
SmeltCompletionTracker.checkCompletion(long currentTick) → Optional<String>
SmeltCompletionTracker.getEstimatedCompletionTick() → long
static final int SMELT_TIME_TICKS = 200
```

**테스트** (`gather/SmeltCompletionTrackerTest.java`):
1. 5개 제련 시작 tick=1000 → 완료 tick=2000 (200*5)
2. currentTick=2000 → checkCompletion() present
3. currentTick=1500 → Optional.empty()

---

### B-14. 자원 수급 통계 요약

**파일**: `gather/ResourceStatsSummary.java` (신규)

**목표**:
- 자원 수집/소비 통계를 주기적으로 요약
- `recordGathered(String resourceId, int amount)` → 수집량 누적
- `recordConsumed(String resourceId, int amount)` → 소비량 누적
- `generateSummary()` → `"inventory:stats_summary:<resourceId>:gathered=<N>:consumed=<M>"` 리스트
- `SUMMARY_INTERVAL_TICKS = 24000` (게임 1일 간격)

**추가 클래스/메서드**:
```
ResourceStatsSummary.recordGathered(String resourceId, int amount)
ResourceStatsSummary.recordConsumed(String resourceId, int amount)
ResourceStatsSummary.generateSummary() → List<String>
ResourceStatsSummary.getNetGain(String resourceId) → int
ResourceStatsSummary.reset()
```

**테스트** (`gather/ResourceStatsSummaryTest.java`):
1. iron_ingot 수집 10, 소비 3 → getNetGain("iron_ingot") == 7
2. generateSummary() 결과에 기록된 자원 포함
3. reset() 후 → getNetGain() == 0

---

### B-15. 자원 부족 시 대안 재료 제안

**파일**: `gather/AlternativeMaterialAdvisor.java` (신규)

**목표**:
- 요청 재료가 부족할 때 대안 재료 제안
- `ALTERNATIVE_MAP`: `"oak_planks"→["birch_planks", "spruce_planks"]`, `"stone"→["cobblestone", "deepslate"]`
- `findAlternatives(String canonicalItemId)` → `List<String>`
- `"inventory:alternative_material:<originalId>:<alternativeId>"` status code

**추가 클래스/메서드**:
```
AlternativeMaterialAdvisor.findAlternatives(String canonicalItemId) → List<String>
AlternativeMaterialAdvisor.hasAlternative(String canonicalItemId) → boolean
static final Map<String, List<String>> ALTERNATIVE_MAP
```

**테스트** (`gather/AlternativeMaterialAdvisorTest.java`):
1. "oak_planks" → ["birch_planks", "spruce_planks"] 포함
2. "diamond" → 빈 목록 (대안 없음)
3. ALTERNATIVE_MAP 최소 5개 항목

---

## C. 건축 지능 확장 (10가지)

### C-01. 건물 방향 자동 판단 (남향 문 우선)

**파일**: `build/BuildOrientationPolicy.java` (신규)

**목표**:
- 건물 정면 방향 자동 결정
- `PREFERRED_FACING` = SOUTH (남향 문 우선)
- `determineFacing(BlockPos buildPos, BlockPos playerPos)` → `Direction`
- 플레이어 위치 기준으로 플레이어를 향하는 방향 우선, 동률 시 남향
- `"build:orientation:<direction>"` status code

**추가 클래스/메서드**:
```
BuildOrientationPolicy.determineFacing(BlockPos buildPos, BlockPos playerPos) → Direction
BuildOrientationPolicy.getPreferredFacing() → Direction
static final Direction PREFERRED_FACING = Direction.SOUTH
```

**테스트** (`build/BuildOrientationPolicyTest.java`):
1. 플레이어가 남쪽에 있으면 → SOUTH
2. 플레이어가 동쪽에 있으면 → EAST
3. 플레이어와 동일 위치 → PREFERRED_FACING (SOUTH 폴백)

---

### C-02. 건축 전 지형 스캔 (평탄한 곳 선택)

**파일**: `build/TerrainScanner.java` (신규)

**목표**:
- 건축 예정 영역의 지형 평탄도 측정
- `scanFlatness(ServerWorld world, BlockPos center, int width, int depth)` → `FlatnessScore`
- `FlatnessScore`: `averageHeight`, `maxDeviation`, `isFlat` (maxDeviation <= `FLAT_THRESHOLD = 2`)
- 평탄하지 않으면 `"build:terrain:not_flat:<deviation>"` status code → 인근 평탄 지점 탐색 제안

**추가 클래스/메서드**:
```
TerrainScanner.scanFlatness(ServerWorld world, BlockPos center, int width, int depth) → FlatnessScore
FlatnessScore(double averageHeight, int maxDeviation, boolean isFlat)
static final int FLAT_THRESHOLD = 2
```

**테스트** (`build/TerrainScannerTest.java`):
1. maxDeviation=1 → isFlat == true
2. maxDeviation=4 → isFlat == false
3. averageHeight 정확하게 계산 확인

---

### C-03. 건축 재료 자동 조달 (부족하면 주변 채굴)

**파일**: `build/BuildMaterialProvisioner.java` (신규)

**목표**:
- 건축 시작 전 필요 재료 확인 → 부족분 자동 조달 제안
- `checkMaterials(Map<String, Integer> required, Map<String, Integer> inventory)` → `Map<String, Integer>` (부족분)
- 부족 시 `"build:material_shortage:<materialId>:<needed>"` status code
- `suggestGatherTask(Map<String, Integer> missing)` → 수집 태스크 코드 목록

**추가 클래스/메서드**:
```
BuildMaterialProvisioner.checkMaterials(Map<String, Integer> required, Map<String, Integer> inventory) → Map<String, Integer>
BuildMaterialProvisioner.suggestGatherTask(Map<String, Integer> missing) → List<String>
BuildMaterialProvisioner.hasSufficientMaterials(Map<String, Integer> required, Map<String, Integer> inventory) → boolean
```

**테스트** (`build/BuildMaterialProvisionerTest.java`):
1. 필요 oak_planks 50, 보유 30 → {oak_planks: 20}
2. 모든 재료 충분 → 빈 맵, hasSufficientMaterials() == true
3. suggestGatherTask({oak_planks: 20}) → 수집 태스크 코드 반환

---

### C-04. 건축 중 조명 계획 (Torch 위치 최적화)

**파일**: `build/TorchPlacementPlanner.java` (신규)

**목표**:
- 건물 내부 조명 최적 위치 계산
- `TORCH_INTERVAL = 5` — 5블록 간격으로 횃불 배치
- `planTorchPositions(BlockPos origin, int width, int depth, int height)` → `List<BlockPos>`
- 벽면 높이 `WALL_TORCH_HEIGHT = 2`에 횃불 설치
- `"build:torch_plan:<count>_torches"` status code

**추가 클래스/메서드**:
```
TorchPlacementPlanner.planTorchPositions(BlockPos origin, int width, int depth, int height) → List<BlockPos>
TorchPlacementPlanner.calculateNeededTorches(int width, int depth) → int
static final int TORCH_INTERVAL = 5
static final int WALL_TORCH_HEIGHT = 2
```

**테스트** (`build/TorchPlacementPlannerTest.java`):
1. 10x10 방 → 횃불 위치 4개 이상
2. 5x5 방 → 최소 1개 횃불
3. calculateNeededTorches(10, 10) >= 4

---

### C-05. 2층 건물 지원 (중간 바닥 + 계단)

**파일**: `build/MultiStoryBuilder.java` (신규)

**목표**:
- 2층 건물 생성: 1층 벽 + 중간 바닥 + 계단 + 2층 벽 + 지붕
- `FLOOR_HEIGHT = 4` — 각 층 높이 4블록
- `generateFloorPlan(int width, int depth, int stories)` → `List<BuildInstruction>`
- `BuildInstruction(BlockPos pos, String blockType, BuildPhase phase)`
- `BuildPhase`: `FOUNDATION`, `WALL`, `FLOOR`, `STAIRS`, `ROOF`

**추가 클래스/메서드**:
```
MultiStoryBuilder.generateFloorPlan(int width, int depth, int stories) → List<BuildInstruction>
MultiStoryBuilder.calculateStairPositions(int width, int depth) → List<BlockPos>
BuildInstruction(BlockPos pos, String blockType, BuildPhase phase)
BuildPhase { FOUNDATION, WALL, FLOOR, STAIRS, ROOF }
static final int FLOOR_HEIGHT = 4
```

**테스트** (`build/MultiStoryBuilderTest.java`):
1. 2층 건물 → BuildInstruction에 FLOOR, STAIRS 단계 포함
2. 1층 건물 → STAIRS 없음
3. FLOOR_HEIGHT * stories = 총 높이 확인

---

### C-06. 건물 주변 울타리/정원 자동 추가

**파일**: `build/ExteriorDecorator.java` (신규)

**목표**:
- 건물 완성 후 주변 울타리 + 정원 자동 생성
- `FENCE_MARGIN = 2` — 건물 외벽에서 2블록 간격으로 울타리
- `generateFencePlan(BlockPos buildOrigin, int buildWidth, int buildDepth)` → `List<BlockPos>`
- `generateGardenPlan(BlockPos buildOrigin, int buildWidth, int buildDepth)` → `List<BuildInstruction>`
- `"build:exterior:fence_planned:<count>"` / `"build:exterior:garden_planned"` status code

**추가 클래스/메서드**:
```
ExteriorDecorator.generateFencePlan(BlockPos buildOrigin, int buildWidth, int buildDepth) → List<BlockPos>
ExteriorDecorator.generateGardenPlan(BlockPos buildOrigin, int buildWidth, int buildDepth) → List<BuildInstruction>
static final int FENCE_MARGIN = 2
```

**테스트** (`build/ExteriorDecoratorTest.java`):
1. 5x5 건물 → 울타리 위치가 건물 외곽+2블록에 생성
2. 울타리 위치에 건물 블록 겹침 없음
3. 정원 계획에 꽃/잔디 블록 타입 포함

---

### C-07. 건물 완성 후 내부 가구 배치 (침대, 상자, 화로)

**파일**: `build/InteriorFurnisher.java` (신규)

**목표**:
- 건물 내부에 기본 가구 자동 배치 계획
- `FURNITURE_SET` = ["bed", "chest", "furnace", "crafting_table"]
- `planFurniture(BlockPos origin, int width, int depth)` → `List<BuildInstruction>`
- 침대: 문 반대쪽 벽, 상자: 문 옆, 화로: 벽면
- `"build:interior:furniture_planned:<count>"` status code

**추가 클래스/메서드**:
```
InteriorFurnisher.planFurniture(BlockPos origin, int width, int depth, Direction facing) → List<BuildInstruction>
InteriorFurnisher.getFurnitureSet() → List<String>
static final String[] FURNITURE_SET
```

**테스트** (`build/InteriorFurnisherTest.java`):
1. 7x7 건물 → 최소 4개 가구 배치 계획
2. 가구 위치가 건물 내부 범위 안
3. FURNITURE_SET 최소 4개 항목

---

### C-08. 건물 스타일 학습 (플레이어가 선호하는 재료 기억)

**파일**: `build/BuildStyleLearner.java` (신규), `memory/MemorySystem.java` (수정)

**목표**:
- 플레이어가 건축에 사용한 재료 빈도 기록
- `recordMaterialUsage(UUID playerUuid, String materialId, int count)` → 빈도 누적
- `getPreferredMaterial(UUID playerUuid, String category)` → 가장 선호하는 재료
- 카테고리: "wall", "floor", "roof"
- `"build:style_learned:<category>:<materialId>"` status code

**추가 클래스/메서드**:
```
BuildStyleLearner.recordMaterialUsage(UUID playerUuid, String materialId, int count)
BuildStyleLearner.getPreferredMaterial(UUID playerUuid, String category) → Optional<String>
BuildStyleLearner.writeNbt(NbtCompound nbt)
BuildStyleLearner.readNbt(NbtCompound nbt)
```

**테스트** (`build/BuildStyleLearnerTest.java`):
1. oak_planks 10회. spruce_planks 3회 → getPreferredMaterial() == "oak_planks"
2. 기록 없음 → Optional.empty()
3. writeNbt → readNbt 라운드트립 → 데이터 보존

---

### C-09. 건물 수리 자동 감지 및 수행

**파일**: `build/BuildRepairDetector.java` (신규)

**목표**:
- 기존 건물의 손상(블록 파괴/누락) 감지
- `scanForDamage(ServerWorld world, List<BuildInstruction> originalPlan)` → `List<BuildInstruction>` (복구 필요 블록)
- 손상 비율: `getDamagePercent(int totalBlocks, int missingBlocks)` → double
- `DAMAGE_REPORT_THRESHOLD = 0.05` (5% 이상 손상 시 보고)
- `"build:repair_needed:<damagePercent>"` status code

**추가 클래스/메서드**:
```
BuildRepairDetector.scanForDamage(ServerWorld world, List<BuildInstruction> originalPlan) → List<BuildInstruction>
BuildRepairDetector.getDamagePercent(int totalBlocks, int missingBlocks) → double
static final double DAMAGE_REPORT_THRESHOLD = 0.05
```

**테스트** (`build/BuildRepairDetectorTest.java`):
1. 100블록 중 10개 누락 → getDamagePercent() == 0.10
2. 0개 누락 → 0.0, 빈 복구 목록
3. 4개 누락 (4%) → DAMAGE_REPORT_THRESHOLD 미만 → 보고 안 함

---

### C-10. 건물 확장 (기존 건물에 방 추가)

**파일**: `build/BuildExtensionPlanner.java` (신규)

**목표**:
- 기존 건물 벽에 새 방 추가 계획
- `planExtension(BlockPos attachWall, Direction extensionDir, int newWidth, int newDepth)` → `List<BuildInstruction>`
- 기존 벽에 문 추가 → 연결
- 확장 방향: 기존 건물 외벽 중 빈 공간이 있는 방향 자동 선택
- `"build:extension_planned:<direction>:<newWidth>x<newDepth>"` status code

**추가 클래스/메서드**:
```
BuildExtensionPlanner.planExtension(BlockPos attachWall, Direction extensionDir, int newWidth, int newDepth) → List<BuildInstruction>
BuildExtensionPlanner.findAttachableWall(List<BuildInstruction> existingPlan) → Optional<BlockPos>
```

**테스트** (`build/BuildExtensionPlannerTest.java`):
1. 동쪽 벽에 5x5 확장 → BuildInstruction 목록 비어있지 않음
2. 확장 블록이 기존 건물과 겹치지 않음
3. 연결 문 위치 포함 확인

---

## D. 채굴/수집 지능 확장 (10가지)

### D-01. 광맥 추적 (광석 발견 시 주변 집중 채굴)

**파일**: `build/VeinTracker.java` (신규), `build/DigController.java` (수정)

**목표**:
- 광석 블록 발견 시 주변 `VEIN_SCAN_RADIUS = 2` 블록 내 같은 광석 탐색
- `scanVein(ServerWorld world, BlockPos orePos, String oreType)` → `List<BlockPos>` (연결된 광맥)
- 광맥 크기에 따라 `"mining:vein_found:<oreType>:<count>"` status code
- BFS/DFS 탐색으로 연결된 같은 블록 집합 반환

**추가 클래스/메서드**:
```
VeinTracker.scanVein(ServerWorld world, BlockPos orePos, String oreType) → List<BlockPos>
VeinTracker.getVeinSize(List<BlockPos> vein) → int
static final int VEIN_SCAN_RADIUS = 2
static final int MAX_VEIN_SIZE = 32
```

**테스트** (`build/VeinTrackerTest.java`):
1. 단일 블록 → 리스트 사이즈 1
2. MAX_VEIN_SIZE 상수 확인 (32)
3. VEIN_SCAN_RADIUS == 2

---

### D-02. 효율적 채굴 패턴 자동 선택

**파일**: `build/MiningPatternSelector.java` (신규)

**목표**:
- 채굴 목적에 따른 최적 패턴 선택
- `MiningPattern`: `BRANCH`, `STRIP`, `TUNNEL`, `QUARRY`
- BRANCH: 다이아 채굴 (y=-59), STRIP: 철 채굴 (y=16), QUARRY: 대량 석재
- `selectPattern(String targetOre, int currentY)` → MiningPattern
- `"mining:pattern_selected:<pattern>"` status code

**추가 클래스/메서드**:
```
MiningPatternSelector.selectPattern(String targetOre, int currentY) → MiningPattern
MiningPattern { BRANCH, STRIP, TUNNEL, QUARRY }
MiningPattern.getOptimalY() → int
```

**테스트** (`build/MiningPatternSelectorTest.java`):
1. "diamond_ore" → BRANCH, optimalY=-59
2. "iron_ore" → STRIP, optimalY=16
3. "stone" → QUARRY

---

### D-03. 채굴 깊이 최적화 (다이아=y-59, 철=y16)

**파일**: `build/OreDepthOptimizer.java` (신규)

**목표**:
- 광석별 최적 채굴 깊이 데이터베이스
- `OPTIMAL_DEPTHS` Map: `"diamond_ore"→-59`, `"iron_ore"→16`, `"gold_ore"→-16`, `"lapis_ore"→-1`, `"redstone_ore"→-59`, `"copper_ore"→48`, `"emerald_ore"→232`
- `getOptimalDepth(String oreType)` → `Optional<Integer>`
- `shouldDescend(String oreType, int currentY)` → boolean (현재보다 더 깊이 가야 하면 true)
- `"mining:depth_recommendation:<oreType>:<optimalY>"` status code

**추가 클래스/메서드**:
```
OreDepthOptimizer.getOptimalDepth(String oreType) → Optional<Integer>
OreDepthOptimizer.shouldDescend(String oreType, int currentY) → boolean
OreDepthOptimizer.shouldAscend(String oreType, int currentY) → boolean
static final Map<String, Integer> OPTIMAL_DEPTHS
```

**테스트** (`build/OreDepthOptimizerTest.java`):
1. "diamond_ore" → getOptimalDepth() == -59
2. currentY=10, targetOre="diamond_ore" → shouldDescend() == true
3. currentY=-59, targetOre="diamond_ore" → shouldDescend() == false

---

### D-04. 채굴 중 발견한 POI 자동 등록

**파일**: `build/MiningPoiRegistrar.java` (신규), `memory/MemorySystem.java` (수정)

**목표**:
- 채굴 중 특이 구조물(스포너, 상자, 용암호수 등) 발견 시 POI 자동 등록
- `POI_TRIGGER_BLOCKS` = ["spawner", "chest", "barrel", "lava"] (상수)
- `checkForPoi(BlockState discoveredBlock, BlockPos pos)` → `Optional<PointOfInterestMemory>`
- `MemorySystem`에 POI 등록 연동
- `"mining:poi_discovered:<kind>:<pos>"` status code

**추가 클래스/메서드**:
```
MiningPoiRegistrar.checkForPoi(BlockState discoveredBlock, BlockPos pos) → Optional<PointOfInterestMemory>
MiningPoiRegistrar.isPOITrigger(BlockState state) → boolean
static final String[] POI_TRIGGER_BLOCKS
```

**테스트** (`build/MiningPoiRegistrarTest.java`):
1. "spawner" 블록 → POI 생성됨
2. "stone" 블록 → Optional.empty()
3. POI_TRIGGER_BLOCKS 최소 4개 항목

---

### D-05. 수집 경로 TSP 근사 최적화

**파일**: `gather/CollectionRouteOptimizer.java` (신규)

**목표**:
- 수집 대상 위치 목록의 최적 방문 순서 계산 (Nearest Neighbor TSP 근사)
- `optimizeRoute(BlockPos start, List<BlockPos> targets)` → `List<BlockPos>` (최적 순서)
- `calculateTotalDistance(List<BlockPos> route)` → double
- `MAX_ROUTE_TARGETS = 20` (20개 초과 시 가장 먼 것 제외)

**추가 클래스/메서드**:
```
CollectionRouteOptimizer.optimizeRoute(BlockPos start, List<BlockPos> targets) → List<BlockPos>
CollectionRouteOptimizer.calculateTotalDistance(List<BlockPos> route) → double
static final int MAX_ROUTE_TARGETS = 20
```

**테스트** (`gather/CollectionRouteOptimizerTest.java`):
1. 3개 지점 → 최적 순서 반환 (가장 가까운 것부터)
2. 빈 목록 → 빈 결과
3. 21개 지점 → 20개로 축소

---

### D-06. 아이템 가치 기반 수집 우선순위

**파일**: `gather/ItemValuePrioritizer.java` (신규)

**목표**:
- 아이템 가치 등급에 따른 수집 우선순위 결정
- `VALUE_TIERS` Map: diamond=5, iron_ingot=3, gold_ingot=4, emerald=5, coal=1, cobblestone=0
- `prioritize(List<String> items)` → `List<String>` (가치 내림차순)
- `getValue(String canonicalItemId)` → int (0~5)
- `"gather:priority:<itemId>:<value>"` status code

**추가 클래스/메서드**:
```
ItemValuePrioritizer.prioritize(List<String> items) → List<String>
ItemValuePrioritizer.getValue(String canonicalItemId) → int
static final Map<String, Integer> VALUE_TIERS
```

**테스트** (`gather/ItemValuePrioritizerTest.java`):
1. ["cobblestone", "diamond", "iron_ingot"] → ["diamond", "iron_ingot", "cobblestone"]
2. "diamond" → getValue() == 5
3. 미등록 아이템 → getValue() == 0 (기본값)

---

### D-07. 수집 반경 동적 확장/축소

**파일**: `gather/DynamicGatherRadius.java` (신규)

**목표**:
- 인벤토리 여유와 위험도에 따른 수집 반경 동적 조정
- `BASE_RADIUS = 16.0` 블록
- 인벤토리 여유 많음(>20슬롯) → 확장 1.5x, 여유 적음(<5슬롯) → 축소 0.5x
- 위험 상태 → 축소 0.3x
- `calculateRadius(int emptySlots, boolean isDangerous)` → double

**추가 클래스/메서드**:
```
DynamicGatherRadius.calculateRadius(int emptySlots, boolean isDangerous) → double
static final double BASE_RADIUS = 16.0
static final double EXPAND_MULTIPLIER = 1.5
static final double SHRINK_MULTIPLIER = 0.5
static final double DANGER_MULTIPLIER = 0.3
```

**테스트** (`gather/DynamicGatherRadiusTest.java`):
1. emptySlots=25, isDangerous=false → 16.0 * 1.5 = 24.0
2. emptySlots=3, isDangerous=false → 16.0 * 0.5 = 8.0
3. isDangerous=true → 16.0 * 0.3 = 4.8

---

### D-08. 드랍 아이템 긴급도 판단

**파일**: `gather/DroppedItemUrgencyEvaluator.java` (신규)

**목표**:
- 드랍 아이템의 수집 긴급도 평가
- `DESPAWN_TICKS = 6000` (5분) — 잔여 시간 기반 긴급도
- `URGENT_THRESHOLD_TICKS = 1200` — 1분 이내 소멸 → 긴급
- `evaluateUrgency(int ticksAlive, String canonicalItemId)` → `UrgencyLevel`
- `UrgencyLevel`: `IMMEDIATE`, `SOON`, `NORMAL`, `IGNORE`
- 가치 높은 아이템은 긴급도 한 단계 상향

**추가 클래스/메서드**:
```
DroppedItemUrgencyEvaluator.evaluateUrgency(int ticksAlive, String canonicalItemId) → UrgencyLevel
UrgencyLevel { IMMEDIATE, SOON, NORMAL, IGNORE }
static final int DESPAWN_TICKS = 6000
static final int URGENT_THRESHOLD_TICKS = 1200
```

**테스트** (`gather/DroppedItemUrgencyEvaluatorTest.java`):
1. ticksAlive=5500, "diamond" → IMMEDIATE (가치 높음 + 곧 소멸)
2. ticksAlive=1000, "cobblestone" → NORMAL
3. ticksAlive=100, "dirt" → IGNORE (가치 없음)

---

### D-09. 채굴 안전 시스템 (용암/물 감지 → 막기)

**파일**: `build/MiningSafetyGuard.java` (신규), `build/DigController.java` (수정)

**목표**:
- 채굴할 블록 뒤에 용암/물 감지 → 채굴 중단 + 경고
- `scanBehindBlock(ServerWorld world, BlockPos targetBlock, Direction miningDirection)` → `Optional<HazardType>`
- `HazardType`: `LAVA`, `WATER`, `NONE`
- LAVA 감지 → `"mining:safety:lava_behind"` + 즉시 중단
- WATER 감지 → `"mining:safety:water_behind"` + 경고 (계속 가능)

**추가 클래스/메서드**:
```
MiningSafetyGuard.scanBehindBlock(ServerWorld world, BlockPos targetBlock, Direction miningDirection) → Optional<HazardType>
HazardType { LAVA, WATER, NONE }
HazardType.shouldStop() → boolean  // LAVA=true, WATER=false
```

**테스트** (`build/MiningSafetyGuardTest.java`):
1. 뒤에 용암 → LAVA, shouldStop() == true
2. 뒤에 물 → WATER, shouldStop() == false
3. 뒤에 돌 → Optional.empty()

---

### D-10. 채굴 통계 보고 (광석별 수량, 소요 시간)

**파일**: `build/MiningStatisticsTracker.java` (신규)

**목표**:
- 채굴 세션별 광석 종류/수량/소요 시간 추적
- `startSession(long startTick)` → 세션 시작
- `recordMined(String oreType, int count)` → 광석 기록
- `endSession(long endTick)` → 세션 종료 + 통계 생성
- `generateReport()` → `"mining:stats:<oreType>:<count>:duration=<ticks>"` status code 리스트

**추가 클래스/메서드**:
```
MiningStatisticsTracker.startSession(long startTick)
MiningStatisticsTracker.recordMined(String oreType, int count)
MiningStatisticsTracker.endSession(long endTick)
MiningStatisticsTracker.generateReport() → List<String>
MiningStatisticsTracker.getTotalMined() → int
MiningStatisticsTracker.getSessionDurationTicks() → long
```

**테스트** (`build/MiningStatisticsTrackerTest.java`):
1. iron_ore 5개, diamond_ore 2개 채굴 → getTotalMined() == 7
2. startTick=1000, endTick=3000 → getSessionDurationTicks() == 2000
3. generateReport() → 광석별 통계 status code 목록

---

## 공통 규칙 재확인

1. **status code만**: 컨트롤러에서 자연어 문자열 직접 삽입 금지. 모든 상태 전달은 `controller:category:detail` 형식 status code
2. **RegistryLexicon**: synonym→canonical ID 매핑만 담당. 비즈니스 로직 없음
3. **하드코딩 금지**: 모든 임계값은 `static final` 상수 또는 환경변수 경유
4. **테스트**: 각 작업당 최소 3개. 순수 단위 테스트 우선 (Minecraft 서버 mock 없이 작동하는 테스트)
5. **빌드**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 작업 완료 체크리스트

- [ ] A-01. 바이옴 감지 및 행동 변화
- [ ] A-02. 날씨별 행동 조정
- [ ] A-03. 시간대별 행동
- [ ] A-04. 고도별 행동
- [ ] A-05. 물속 행동
- [ ] A-06. 화재 지역 회피
- [ ] A-07. 빙판 미끄럼 감지
- [ ] A-08. 눈 지역 속도 감소
- [ ] A-09. 정글 밀집 경로 조정
- [ ] A-10. 동굴 어둠 감지
- [ ] A-11. 모래/자갈 낙하 위험
- [ ] A-12. 강물 흐름 방향
- [ ] A-13. 환경 상태 코드 통합
- [ ] A-14. 환경 변화 기록
- [ ] A-15. 환경 기반 장비 추천
- [ ] B-01. 인벤토리 자동 분류
- [ ] B-02. 쓸모없는 아이템 버리기
- [ ] B-03. 상자 카테고리별 분류
- [ ] B-04. 도구 내구도 추적
- [ ] B-05. 제작 가능 아이템 감지
- [ ] B-06. 부족 재료 수집 제안
- [ ] B-07. 장비 업그레이드 감지
- [ ] B-08. 식량 부족 경고
- [ ] B-09. 인벤토리 최적화
- [ ] B-10. 중요 아이템 보호
- [ ] B-11. 자원 예측
- [ ] B-12. 자동 제련 루틴
- [ ] B-13. 제련 완료 알림
- [ ] B-14. 자원 수급 통계
- [ ] B-15. 대안 재료 제안
- [ ] C-01. 건물 방향 자동 판단
- [ ] C-02. 건축 전 지형 스캔
- [ ] C-03. 건축 재료 자동 조달
- [ ] C-04. 건축 중 조명 계획
- [ ] C-05. 2층 건물 지원
- [ ] C-06. 울타리/정원 자동 추가
- [ ] C-07. 내부 가구 배치
- [ ] C-08. 건물 스타일 학습
- [ ] C-09. 건물 수리 자동 감지
- [ ] C-10. 건물 확장
- [ ] D-01. 광맥 추적
- [ ] D-02. 채굴 패턴 자동 선택
- [ ] D-03. 채굴 깊이 최적화
- [ ] D-04. 채굴 POI 자동 등록
- [ ] D-05. 수집 경로 TSP 최적화
- [ ] D-06. 아이템 가치 수집 우선순위
- [ ] D-07. 수집 반경 동적 조정
- [ ] D-08. 드랍 아이템 긴급도
- [ ] D-09. 채굴 안전 시스템
- [ ] D-10. 채굴 통계 보고
- [ ] 모든 50개 작업이 위 명세대로 구현됨
- [ ] 각 작업당 최소 3개 테스트 케이스 통과
- [ ] `./gradlew test` 전체 통과
- [ ] `coordination/STATE.md` Phase 42 열 업데이트

---

## 2026-03-17 CODEX2 진행 메모

- 이번 세션 완료:
  - A-01~A-04
  - A-06~A-08
  - A-13~A-15 일부
- 추가 파일:
  - `gather/BiomeDetector.java`
  - `gather/WeatherBehaviorPolicy.java`
  - `gather/TimeOfDayPolicy.java`
  - `gather/AltitudeBehaviorPolicy.java`
  - `gather/FireHazardDetector.java`
  - `gather/IceSlipDetector.java`
  - `gather/SnowMovementPolicy.java`
  - `gather/EnvironmentStatusResolver.java`
- runtime 연결:
  - `GatherController`, `DigController`, `BuildController` → `EnvironmentStatusResolver.recordStatuses(companion)`
  - `MemorySystem.recordEnvironmentStatus(...)`
  - `InventoryController.recommendEnvironmentEquipment(...)`
- 검증 blocker:
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon` 가 sandbox daemon bootstrap socket 제한으로 `java.net.SocketException: Operation not permitted`에서 중단

## 2026-03-17 CODEX2 continuation 메모

- 이번 세션 추가 연결:
  - `MemorySystem`이 최근 `env:*` 관찰 코드와 `env:change:*` snapshot 전환을 더 직접 조회/유지하도록 보강
  - `BuildController`가 `env:weather_policy:seek_shelter`를 실제 `build:pause:seek_shelter` retreat로 사용
  - `GatherController`가 `env:weather_policy:seek_shelter`, `env:underwater:surface_now`, `env:surface:powder_snow_danger`를 실제 pause/retreat로 사용
- 추가 테스트:
  - `dev.aicompanion.mod.build.BuildEnvironmentPauseTest`
  - `dev.aicompanion.mod.gather.GatherEnvironmentPauseTest`
  - `dev.aicompanion.mod.memory.MemorySystemEnvironmentStatusTest`
- 검증:
  - `git diff --check` 통과
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon` 시도
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.build.BuildEnvironmentPauseTest" --tests "dev.aicompanion.mod.gather.GatherEnvironmentPauseTest" --tests "dev.aicompanion.mod.memory.MemorySystemEnvironmentStatusTest" --no-parallel --no-daemon` 시도
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon` 시도
  - 세 명령 모두 single-use daemon bootstrap socket 생성 단계에서 `java.net.SocketException: Operation not permitted`로 실패

## 2026-03-17 CODEX2 continuation 2 메모

- 이번 세션 추가 연결:
  - `MemorySystem`에 `findRecentEnvironmentStatuses(...)`, `snapshotRecentEnvironmentStatusSet(...)`를 추가해 controllers가 최근 `env:*`를 raw OBSERVATION rescan 없이 바로 소비하게 함
  - `DigController`가 `env:hazard:*`, `env:water:flowing:*`, `env:light:*`를 실제 dig pause/torch placement runtime으로 연결
  - `BuildController`가 최근 `env:*`를 optional fence/garden/defense/interior-light placement 결정에 연결
  - `GatherController`가 최근 `env:*`를 pickup radius 축소와 POI anchor traversal 순서에 연결
- 추가 테스트:
  - `dev.aicompanion.mod.build.BuildEnvironmentFeaturePolicyTest`
  - `dev.aicompanion.mod.build.DigEnvironmentAdaptationTest`
  - `dev.aicompanion.mod.gather.GatherEnvironmentAdaptationTest`
  - `dev.aicompanion.mod.memory.MemorySystemEnvironmentWindowTest`
- 검증:
  - `git diff --check` 통과
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.build.BuildEnvironmentFeaturePolicyTest" --tests "dev.aicompanion.mod.build.DigEnvironmentAdaptationTest" --tests "dev.aicompanion.mod.gather.GatherEnvironmentAdaptationTest" --tests "dev.aicompanion.mod.memory.MemorySystemEnvironmentWindowTest" --no-parallel --no-daemon` 시도
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon` 시도
  - 두 명령 모두 single-use daemon bootstrap socket 생성 단계에서 `java.net.SocketException: Operation not permitted`로 실패

## 2026-03-17 CODEX2 continuation 3 메모

- 이번 세션 추가 연결:
  - `DigController`가 `MiningPatternSelector`를 실제 ore target fallback 경로에 연결해 branch/strip/quarry/tunnel 패턴을 구분 사용
  - `DigController`가 `OreDepthOptimizer`의 추천 깊이를 실제 search origin/vertical radius에 반영
  - `DigController`가 블록 파괴 직전 `VeinTracker`로 광맥을 스캔하고, 파괴 직후 `MiningPoiRegistrar`로 주변 chest/barrel/spawner/lava POI를 등록
  - `DigController`가 전진 직전 `lava/water` probe에 대해 안전 블록을 채워 넣는 `dig:safety_block:*` 경로를 추가
  - `DigController` 세션 통계가 ore별 breakdown을 `dig:session_stats:...:breakdown=...`로 남기도록 확장
  - `BuildController`가 `BuildStyleLearner`를 통해 완료된 건축의 재료 선호를 학습하고 다음 palette 선택에 반영
  - `BuildController`가 최근 완성 house/cabin이 owner 근처에 있을 때 새 build 요청을 인접 room expansion으로 이어 붙이도록 연결
- 추가 테스트:
  - `dev.aicompanion.mod.build.DigMiningStrategyRuntimeTest`
  - `dev.aicompanion.mod.build.DigSessionStatsTest` 보강
  - `dev.aicompanion.mod.build.BuildStyleLearnerTest`
  - `dev.aicompanion.mod.build.BuildExpansionRuntimeTest`
- 검증:
  - `git diff --check` 통과
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon` 시도
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.build.DigSessionStatsTest" --tests "dev.aicompanion.mod.build.DigMiningStrategyRuntimeTest" --tests "dev.aicompanion.mod.build.BuildStyleLearnerTest" --tests "dev.aicompanion.mod.build.BuildExpansionRuntimeTest" --no-parallel --no-daemon` 시도
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon` 시도
  - 세 명령 모두 single-use daemon bootstrap socket 생성 단계에서 `java.net.SocketException: Operation not permitted`로 실패

## 2026-03-17 CODEX2 continuation 4 메모

- 이번 세션 추가 연결:
  - `build/MiningSafetyGuard.java`를 추가하고 `DigController` break 직전 분기에 연결
  - 채굴 대상 블록 뒤의 용암/물을 `scanBehindBlock(...)`으로 검사하고, 용암이면 안전 블록을 먼저 채우거나 실패 시 `mining:safety:lava_behind`로 중단
  - `build/MiningStatisticsTracker.java`를 추가하고 `DigController` 세션 lifecycle과 연결
  - 세션 종료 시 `mining:stats:<ore>:<count>:duration=<ticks>` 평가 이벤트를 memory에 기록
- 추가 테스트:
  - `dev.aicompanion.mod.build.MiningSafetyGuardTest`
  - `dev.aicompanion.mod.build.MiningStatisticsTrackerTest`
- 검증:
  - `git diff --check` 통과
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.build.MiningSafetyGuardTest" --tests "dev.aicompanion.mod.build.MiningStatisticsTrackerTest" --tests "dev.aicompanion.mod.build.DigMiningStrategyRuntimeTest" --tests "dev.aicompanion.mod.build.DigSessionStatsTest" --tests "dev.aicompanion.mod.build.BuildStyleLearnerTest" --tests "dev.aicompanion.mod.build.BuildExpansionRuntimeTest" --no-parallel --no-daemon` 시도
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon` 시도
  - 두 명령 모두 single-use daemon bootstrap socket 생성 단계에서 `java.net.SocketException: Operation not permitted`로 실패

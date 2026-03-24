# TASK_CODEX4_PHASE40 — 대형 지시서 (50개 작업)

> **소유권**: `gather/FarmingTaskController`, `gather/AnimalTaskController`, `gather/TradeTaskController`, `gather/UtilityTaskController`
> **금지**: 자연어 문자열 직접 삽입 금지(status code만), NLU 황금 테스트셋 추가 없음, RegistryLexicon은 synonym→canonical ID 매핑만
> **빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
> **절대 하드코딩 금지** — 임계값/상수는 `static final` 상수로 선언
> **각 기능은 테스트 코드로 검증** (최소 2~3개 테스트 케이스)

---

## 최종 목표

이 모드의 AI 동반자가 마치 사람이 플레이하는 것처럼 보이도록:
- **변칙성**: 매번 똑같이 행동하지 않음 (확률적 편차, 개성별 편향)
- **자율성**: 플레이어 지시 없이도 스스로 판단하고 행동
- **자연스러운 행동**: 상황에 맞는 반응 (농사/거래/동물 사이클 자동화)
- **실수와 학습**: 가끔 실수하고 개선하는 패턴 (수확량/거래 경험 누적)

---

## A. FarmingTaskController 지능화 (15가지)

### A-01. 작물별 실제 성장 시간 측정 및 기록

**파일**: `gather/FarmingTaskController.java` (수정)

**목표**:
- 작물을 심은 시점(gameTick)을 기록하고, 수확 시점과의 차이로 실제 성장 시간 측정
- `MemorySystem.recordActionOutcome()` 호출: `"farm_growth_wheat"`, `"farm_growth_carrot"` 등
- 작물별 Map에 측정값 누적 (최근 5회 이동평균)

**추가 필드/메서드**:
```
private final Map<String, Long> plantedTickByCropType       // 작물별 심은 시점
private final Map<String, Deque<Long>> growthDurationHistory // 작물별 성장 시간 기록

void recordPlantedTick(String cropType, long gameTick)
void recordHarvestTick(String cropType, long gameTick, MemorySystem memory)
static long computeAverageGrowthDuration(Deque<Long> history)
static String growthRecordOutcomeKey(String cropType)         // → "farm_growth_wheat"
```

**테스트** (`gather/FarmingGrowthTrackingTest.java`):
1. recordPlantedTick("wheat", 1000) → recordHarvestTick("wheat", 7000, ...) → 차이 6000 기록
2. computeAverageGrowthDuration: 5개 값 [3000,3500,4000,3000,3500] → 평균 3400
3. growthRecordOutcomeKey("carrot") → "farm_growth_carrot"

---

### A-02. 밭 크기 자동 인식 (연결된 farmland 블록 수 카운트)

**파일**: `gather/FarmingTaskController.java` (수정)

**목표**:
- 현재 위치 주변에서 연결된 farmland 블록을 BFS로 카운트
- 밭 크기에 따라 수확/식재 전략 결정 (소/중/대)

**추가 상수/메서드**:
```
static final int FARM_SIZE_SMALL_THRESHOLD = 16
static final int FARM_SIZE_LARGE_THRESHOLD = 64
static final int FARM_SCAN_RADIUS = 32

static int countConnectedFarmland(BlockPos start, WorldView world, int maxRadius)
static String classifyFarmSize(int farmlandCount)    // → "small", "medium", "large"
```

**테스트** (`gather/FarmingSizeDetectionTest.java`):
1. farmlandCount=10 → classifyFarmSize → "small"
2. farmlandCount=30 → classifyFarmSize → "medium"
3. farmlandCount=80 → classifyFarmSize → "large"

---

### A-03. 다중 밭 관리 (여러 farm POI 기억 및 순환)

**파일**: `gather/FarmingTaskController.java` (수정)

**목표**:
- `MemorySystem`의 POI에서 kind="farm"인 항목들을 조회
- 순환 방문: 현재 밭 수확 완료 → 다음 밭으로 이동
- 마지막 방문 POI를 기억하여 라운드 로빈

**추가 필드/메서드**:
```
private int currentFarmPoiIndex = 0

BlockPos selectNextFarmPoi(List<PointOfInterestMemory> farmPois)
static int nextFarmPoiIndex(int currentIndex, int totalCount)
static boolean shouldRotateFarm(String currentAction, boolean harvestComplete)
```

**테스트** (`gather/FarmingMultiFarmTest.java`):
1. nextFarmPoiIndex(0, 3) → 1
2. nextFarmPoiIndex(2, 3) → 0 (순환)
3. shouldRotateFarm("harvest_ripe", true) → true; shouldRotateFarm("plant_crops", false) → false

---

### A-04. BoneMeal 자동 사용 (성장 촉진, 보유 시)

**파일**: `gather/FarmingTaskController.java` (수정)

**목표**:
- 인벤토리에 bone_meal 보유 시, 미성숙 작물에 BoneMeal 사용
- `tickPlantCrops` 이후 또는 대기 시간에 자동 적용
- BoneMeal 사용 후 ActionOutcome 기록

**추가 상수/메서드**:
```
static final int BONEMEAL_USE_INTERVAL_TICKS = 20

static boolean hasBoneMeal(InventoryController inv)
static boolean shouldUseBoneMeal(boolean hasBoneMeal, boolean cropIsGrowing, boolean cropIsMature)
void tickBoneMealApplication(CompanionEntity companion)
```

**테스트** (`gather/FarmingBoneMealTest.java`):
1. hasBoneMeal=true, cropIsGrowing=true, cropIsMature=false → shouldUseBoneMeal → true
2. hasBoneMeal=true, cropIsMature=true → shouldUseBoneMeal → false
3. hasBoneMeal=false → shouldUseBoneMeal → false

---

### A-05. 수확 후 자동 재식 루틴 (harvest_ripe → plant_crops 자동 체인)

**파일**: `gather/FarmingTaskController.java` (수정)

**목표**:
- 기존 `nextActionAfterSuccess()` 메서드를 확장
- `harvest_ripe` 완료 후 씨앗이 있으면 자동으로 `plant_crops` 체인
- 체인 전환 시 status code `"farm:chain:harvest_to_plant"` 기록

**추가 메서드**:
```
static String autoChainAction(String completedAction, boolean hasSeeds, boolean hasRipeCrops)
static String farmChainStatusCode(String fromAction, String toAction)  // → "farm:chain:harvest_to_plant"
```

**테스트** (`gather/FarmingAutoChainTest.java`):
1. completedAction="harvest_ripe", hasSeeds=true → autoChainAction → "plant_crops"
2. completedAction="harvest_ripe", hasSeeds=false → autoChainAction → "" (중단)
3. farmChainStatusCode("harvest_ripe", "plant_crops") → "farm:chain:harvest_to_plant"

---

### A-06. 작물 성장 예측 기반 스케줄

**파일**: `gather/FarmingTaskController.java` (수정)

**목표**:
- 기존 `estimateTicksToMature()` + 실제 측정값(`growthDurationHistory`)을 조합
- 측정값이 있으면 실측 평균 사용, 없으면 기존 `TICKS_PER_CROP_STAGE` 추정
- 수확 가능 시점 예측 → idle autonomy에서 "아직 N분 남았다" 판단

**추가 메서드**:
```
static long predictTicksToMature(String cropType, int currentAge, int maxAge,
                                  Map<String, Deque<Long>> growthHistory, long fallbackTicksPerStage)
static boolean isWorthWaiting(long predictedTicks, long maxWaitTicks)
```

**테스트** (`gather/FarmingGrowthPredictionTest.java`):
1. growthHistory에 "wheat" 데이터 있음 → 실측 평균 기반 예측
2. growthHistory에 "carrot" 데이터 없음 → fallbackTicksPerStage 기반 예측
3. isWorthWaiting(500, 1000) → true; isWorthWaiting(1500, 1000) → false

---

### A-07. 씨앗 부족 시 status code

**파일**: `gather/FarmingTaskController.java` (수정)

**목표**:
- `tickPlantCrops()`에서 씨앗 부족 감지 시 status code 발행
- 형식: `"farm:seed_shortage:<cropType>:<missingCount>"`
- 부족한 씨앗 수량은 빈 farmland 수 - 보유 씨앗 수

**추가 메서드**:
```
static String seedShortageStatusCode(String cropType, int missingCount)  // → "farm:seed_shortage:wheat:5"
static int computeSeedShortage(int emptyFarmlandCount, int seedCount)
static boolean hasSeedShortage(int emptyFarmlandCount, int seedCount)
```

**테스트** (`gather/FarmingSeedShortageTest.java`):
1. seedShortageStatusCode("wheat", 5) → "farm:seed_shortage:wheat:5"
2. computeSeedShortage(10, 3) → 7
3. hasSeedShortage(10, 15) → false; hasSeedShortage(10, 3) → true

---

### A-08. 수확량 통계 기록

**파일**: `gather/FarmingTaskController.java` (수정)

**목표**:
- 수확 시 아이템 수량을 MemorySystem에 ActionOutcome으로 기록
- 키: `"farm_yield_wheat"`, `"farm_yield_carrot"` 등
- 누적 수확량 카운트 유지

**추가 필드/메서드**:
```
private final Map<String, Integer> cumulativeYield   // 작물별 누적 수확량

void recordYield(String cropType, int count, MemorySystem memory)
static String yieldOutcomeKey(String cropType)        // → "farm_yield_wheat"
static int addYield(int currentTotal, int harvested)
```

**테스트** (`gather/FarmingYieldStatsTest.java`):
1. yieldOutcomeKey("wheat") → "farm_yield_wheat"
2. addYield(50, 12) → 62
3. recordYield 호출 후 cumulativeYield 맵에 값 반영 확인

---

### A-09. 작물 다양화 전략

**파일**: `gather/FarmingTaskController.java` (수정)

**목표**:
- 기존 `shouldSuggestCropRotation()` + `suggestRotationCrop()` 확장
- `harvestHistory`에서 같은 작물 `ROTATION_HISTORY_SIZE`(3)회 연속이면 자동 전환 추천
- 다양화 추천 status code: `"farm:diversify:<suggestedCrop>"`

**추가 메서드**:
```
static String diversifyStatusCode(String suggestedCrop)    // → "farm:diversify:carrot"
static boolean needsDiversification(Deque<String> harvestHistory, int consecutiveThreshold)
static String pickDiverseCrop(Deque<String> harvestHistory, List<String> allCrops)
```

**테스트** (`gather/FarmingDiversificationTest.java`):
1. harvestHistory=["wheat","wheat","wheat"] → needsDiversification → true
2. harvestHistory=["wheat","carrot","wheat"] → needsDiversification → false
3. pickDiverseCrop(["wheat","wheat","wheat"], CROP_ROTATION_ORDER) → "wheat" 아닌 다른 작물

---

### A-10. 밭 경계 자동 탐지 (farmland 블록 연결 탐색)

**파일**: `gather/FarmingTaskController.java` (수정)

**목표**:
- A-02의 BFS 탐색 결과에서 경계 블록 좌표(farmland 인접에 non-farmland)를 추출
- 경계 정보로 밭 범위를 AABB(BoundingBox)로 요약

**추가 메서드**:
```
static BlockPos[] computeFarmBounds(Set<BlockPos> farmlandPositions)   // → [minPos, maxPos]
static boolean isBorderFarmland(BlockPos pos, Set<BlockPos> allFarmland)
static String farmBoundsStatusCode(BlockPos min, BlockPos max)         // → "farm:bounds:x1,z1:x2,z2"
```

**테스트** (`gather/FarmingBoundsTest.java`):
1. 3x3 farmland → computeFarmBounds → min=(0,64,0), max=(2,64,2)
2. isBorderFarmland: 가장자리 pos → true; 중앙 pos → false
3. farmBoundsStatusCode(min, max) → "farm:bounds:0,0:2,2" 형식

---

### A-11. 수확 경로 최적화 (가장 가까운 성숙 작물부터)

**파일**: `gather/FarmingTaskController.java` (수정)

**목표**:
- `tickHarvestRipe()`에서 성숙한 작물 여러 개를 감지했을 때, 동반자 현재 위치에서 가장 가까운 것부터 수확
- 기존 `findNearbyGrowingCrop` 패턴처럼 거리 정렬

**추가 메서드**:
```
static BlockPos selectNearestMatureCrop(List<BlockPos> maturePositions, BlockPos companionPos)
static List<BlockPos> sortByDistance(List<BlockPos> positions, BlockPos origin)
```

**테스트** (`gather/FarmingHarvestPathTest.java`):
1. companionPos=(0,64,0), maturePositions=[(10,64,0),(2,64,0),(5,64,0)] → selectNearest → (2,64,0)
2. sortByDistance: 3개 위치 → 거리 오름차순 정렬 검증
3. maturePositions 비어있음 → selectNearestMatureCrop → null

---

### A-12. 작물 병충해 감지 (비정상 블록 상태)

**파일**: `gather/FarmingTaskController.java` (수정)

**목표**:
- farmland 위에 작물이 아닌 비정상 블록(잡초=tall_grass, 꽃 등)이 있으면 감지
- status code: `"farm:anomaly:<blockType>:<count>"`

**추가 메서드**:
```
static boolean isAnomalousBlockOnFarmland(String blockId)
static String farmAnomalyStatusCode(String blockType, int count)  // → "farm:anomaly:tall_grass:3"
static int countAnomalousBlocks(Map<BlockPos, String> blockStates)
```

**테스트** (`gather/FarmingAnomalyTest.java`):
1. isAnomalousBlockOnFarmland("tall_grass") → true
2. isAnomalousBlockOnFarmland("wheat") → false
3. farmAnomalyStatusCode("tall_grass", 3) → "farm:anomaly:tall_grass:3"

---

### A-13. 수확 완료 → 에메랄드 거래 사이클 완전 자동화

**파일**: `gather/FarmingTaskController.java` (수정)

**목표**:
- 기존 `isReadyForEmeraldCycle()` 확장: 수확 완료 + 밀 충분량 도달 시 자동으로 TradeTaskController로 핸드오프
- status code: `"farm:emerald_cycle:ready:<wheatCount>"`
- 사이클 상태 관리: `FARMING → TRADING → FARMING` 반복

**추가 메서드**:
```
static String emeraldCycleStatusCode(int wheatCount)         // → "farm:emerald_cycle:ready:32"
static boolean shouldStartEmeraldCycle(int wheatCount, int threshold, boolean tradeAvailable)
static String emeraldCyclePhase(boolean farming, boolean trading)  // → "farming" or "trading"
```

**테스트** (`gather/FarmingEmeraldCycleTest.java`):
1. shouldStartEmeraldCycle(32, 10, true) → true
2. shouldStartEmeraldCycle(5, 10, true) → false (밀 부족)
3. emeraldCycleStatusCode(32) → "farm:emerald_cycle:ready:32"

---

### A-14. 밤 시간 농사 중단 → 다음 낮 자동 재개

**파일**: `gather/FarmingTaskController.java` (수정)

**목표**:
- `tick()` 진입부에서 밤 시간 감지 → 농사 일시 중단
- 중단 전 현재 상태 저장 (action + target)
- 낮이 되면 저장된 상태로 자동 복귀

**추가 필드/메서드**:
```
private String suspendedAction = ""
private String suspendedTarget = ""

static boolean shouldSuspendForNight(boolean isNight, String currentAction)
void suspendFarming(CompanionEntity companion)
void resumeFarming(CompanionEntity companion)
static String nightSuspendStatusCode()    // → "farm:suspended:night"
```

**테스트** (`gather/FarmingNightSuspendTest.java`):
1. shouldSuspendForNight(true, "harvest_ripe") → true
2. shouldSuspendForNight(false, "harvest_ripe") → false
3. suspendFarming → suspendedAction 저장됨 → resumeFarming → 복원됨

---

### A-15. 농사 효율 보고

**파일**: `gather/FarmingTaskController.java` (수정)

**목표**:
- 작물별 효율 계산: (수확량 / 심은 횟수) * 100
- status code: `"farm:efficiency:wheat=85:carrot=60"`
- idle autonomy에서 주기적 보고

**추가 필드/메서드**:
```
private final Map<String, Integer> plantCount    // 작물별 심은 횟수

static int computeEfficiency(int yieldCount, int plantedCount)
static String efficiencyStatusCode(Map<String, Integer> yields, Map<String, Integer> planted)
void recordPlantEvent(String cropType)
```

**테스트** (`gather/FarmingEfficiencyTest.java`):
1. computeEfficiency(85, 100) → 85
2. computeEfficiency(0, 0) → 0 (0으로 나누기 방지)
3. efficiencyStatusCode({wheat=85, carrot=60}, {wheat=100, carrot=100}) → "farm:efficiency:wheat=85:carrot=60"

---

## B. TradeTaskController 고도화 (15가지)

### B-01. 거래 가격 학습 (상인별 가격 비교 → 최저가 기억)

**파일**: `gather/TradeTaskController.java` (수정)

**목표**:
- 거래 완료 시 상인 위치 + 아이템 + 가격을 기록
- 같은 아이템에 대해 최저가 상인 기억
- MemorySystem에 ActionOutcome `"trade_price_<itemId>"` 기록

**추가 필드/메서드**:
```
private final Map<String, TradePriceRecord> bestPriceByItem  // itemId → {merchantPos, cost}

record TradePriceRecord(BlockPos merchantPos, String itemId, int cost)
void recordTradePrice(String itemId, BlockPos merchantPos, int cost)
static boolean isBetterPrice(int newCost, int existingCost)
static String tradePriceOutcomeKey(String itemId)   // → "trade_price_diamond_sword"
```

**테스트** (`gather/TradePriceLearningTest.java`):
1. isBetterPrice(5, 10) → true
2. isBetterPrice(15, 10) → false
3. tradePriceOutcomeKey("diamond_sword") → "trade_price_diamond_sword"

---

### B-02. 상인 재고 추적 (거래 가능 여부 확인)

**파일**: `gather/TradeTaskController.java` (수정)

**목표**:
- 거래 시도 시 `TradeOffer.isDisabled()` 확인
- 비활성화된 오퍼는 재고 소진으로 판단 → status code 기록
- 상인별 재고 상태 캐시 (gameTick 기반 만료)

**추가 필드/메서드**:
```
private final Map<String, Long> merchantStockExpiry   // merchantKey → expiryTick

static final long STOCK_CACHE_DURATION_TICKS = 1200L

static boolean isStockAvailable(boolean offerDisabled)
static String stockDepletedStatusCode(String merchantLabel, String itemId)  // → "trade:stock_depleted:farmer:wheat"
static String merchantCacheKey(BlockPos merchantPos)
```

**테스트** (`gather/TradeStockTrackingTest.java`):
1. isStockAvailable(false) → true; isStockAvailable(true) → false
2. stockDepletedStatusCode("farmer", "wheat") → "trade:stock_depleted:farmer:wheat"
3. merchantCacheKey(BlockPos(100,64,200)) → "100_64_200"

---

### B-03. 거래 이익률 계산

**파일**: `gather/TradeTaskController.java` (수정)

**목표**:
- `computeTradeProfit(itemIn, countIn, itemOut, countOut)` 구현
- 에메랄드 기반 단순 이익률: (sellValue - buyCost) / buyCost * 100
- 비에메랄드 거래는 아이템 가치 비교 (heuristic)

**추가 메서드**:
```
static int computeTradeProfit(String itemIn, int countIn, String itemOut, int countOut)
static double tradeProfitRate(int costEmeralds, int gainEmeralds)
static String tradeProfitStatusCode(String itemOut, int profitRate)  // → "trade:profit:emerald:150"
```

**테스트** (`gather/TradeProfitTest.java`):
1. tradeProfitRate(10, 25) → 150.0 (150% 이익)
2. tradeProfitRate(10, 5) → -50.0 (50% 손실)
3. tradeProfitRate(0, 10) → 0 또는 특수값 (0으로 나누기 방지)

---

### B-04. 일괄 거래 최적화 (한 번에 최대 수량 거래)

**파일**: `gather/TradeTaskController.java` (수정)

**목표**:
- 인벤토리의 거래 재료 수량에 따라 최대 거래 횟수 계산
- 한 번의 tick에서 여러 회 거래 실행 (maxUses 제한 내)

**추가 메서드**:
```
static final int MAX_BATCH_TRADES_PER_TICK = 8

static int computeBatchTradeCount(int availableMaterial, int costPerTrade, int maxUses)
static boolean shouldBatchTrade(int availableMaterial, int costPerTrade)
```

**테스트** (`gather/TradeBatchTest.java`):
1. computeBatchTradeCount(64, 8, 12) → 8 (64/8=8, maxUses=12이므로 8)
2. computeBatchTradeCount(64, 8, 5) → 5 (maxUses 제한)
3. shouldBatchTrade(16, 8) → true; shouldBatchTrade(4, 8) → false

---

### B-05. 거래 실패 원인 세분화

**파일**: `gather/TradeTaskController.java` (수정)

**목표**:
- 기존 단순 실패 메시지를 세분화된 status code로 대체
- 실패 원인: `"trade:failed:no_stock"`, `"trade:failed:wrong_item"`, `"trade:failed:no_emerald"`, `"trade:failed:disabled_offer"`

**추가 메서드**:
```
static String tradeFailureDetailCode(boolean noStock, boolean wrongItem, boolean noEmerald, boolean disabledOffer)
static String detailedTradeFailureStatusCode(String reason)  // → "trade:failed:no_stock"
```

**테스트** (`gather/TradeFailureDetailTest.java`):
1. tradeFailureDetailCode(true, false, false, false) → "no_stock"
2. tradeFailureDetailCode(false, true, false, false) → "wrong_item"
3. tradeFailureDetailCode(false, false, true, false) → "no_emerald"

---

### B-06. 상인 위치 POI 자동 갱신 (이동한 상인 추적)

**파일**: `gather/TradeTaskController.java` (수정)

**목표**:
- 거래 성공 시 상인의 현재 위치를 POI로 갱신
- 기존 POI와 위치가 다르면 업데이트
- MemorySystem.rememberPoi() 호출

**추가 메서드**:
```
static final int MERCHANT_MOVE_THRESHOLD_BLOCKS = 5

static boolean hasMerchantMoved(BlockPos oldPos, BlockPos newPos, int threshold)
static String merchantPoiKind()     // → "merchant"
static String merchantPoiLabel(String merchantType)  // → "farmer_merchant"
```

**테스트** (`gather/TradeMerchantPoiTest.java`):
1. hasMerchantMoved((0,64,0), (10,64,0), 5) → true
2. hasMerchantMoved((0,64,0), (2,64,0), 5) → false
3. merchantPoiLabel("farmer") → "farmer_merchant"

---

### B-07. 거래 쿨다운 추적 (상인별 restockTicks 기록)

**파일**: `gather/TradeTaskController.java` (수정)

**목표**:
- 상인의 거래 재고 리필 시간 추적
- 재고 소진 시 gameTick 기록, 다시 가능해진 시점과 비교하여 쿨다운 추정
- status code: `"trade:restock_eta:<merchantKey>:<ticks>"`

**추가 필드/메서드**:
```
private final Map<String, Long> merchantDepletedTick   // merchantKey → depletedTick

void recordStockDepleted(String merchantKey, long gameTick)
static long estimateRestockEta(long depletedTick, long currentTick, long defaultRestockTicks)
static String restockEtaStatusCode(String merchantKey, long etaTicks)  // → "trade:restock_eta:100_64_200:600"
```

**테스트** (`gather/TradeRestockTrackingTest.java`):
1. estimateRestockEta(1000, 1500, 2400) → 1900 (1000+2400-1500)
2. estimateRestockEta(1000, 4000, 2400) → 0 (이미 경과)
3. restockEtaStatusCode("100_64_200", 600) → "trade:restock_eta:100_64_200:600"

---

### B-08. 에메랄드 수급 계획 (목표 아이템에 필요한 에메랄드 역산)

**파일**: `gather/TradeTaskController.java` (수정)

**목표**:
- 목표 아이템 구매에 필요한 에메랄드 수 계산
- 현재 보유 에메랄드와 비교하여 부족분 산출
- status code: `"trade:emerald_plan:<targetItem>:need=<N>:have=<M>"`

**추가 메서드**:
```
static int computeEmeraldDeficit(int needed, int held)
static String emeraldPlanStatusCode(String targetItem, int needed, int held)
static boolean canAffordTrade(int needed, int held)
```

**테스트** (`gather/TradeEmeraldPlanTest.java`):
1. computeEmeraldDeficit(20, 8) → 12
2. computeEmeraldDeficit(5, 10) → 0 (부족분 없음)
3. emeraldPlanStatusCode("diamond_sword", 20, 8) → "trade:emerald_plan:diamond_sword:need=20:have=8"

---

### B-09. 거래 아이템 우선순위 (플레이어가 자주 요청한 아이템 우선)

**파일**: `gather/TradeTaskController.java` (수정)

**목표**:
- 플레이어 요청 이력 기반 아이템 우선순위 산출
- MemorySystem 이벤트에서 TRADE 관련 이벤트 분석
- 요청 빈도 높은 아이템을 거래 선택에서 우선

**추가 메서드**:
```
static String mostRequestedItem(Map<String, Integer> requestCounts)
static Map<String, Integer> incrementRequestCount(Map<String, Integer> counts, String itemId)
static String tradeItemPriorityStatusCode(String itemId, int requestCount)  // → "trade:priority:emerald:5"
```

**테스트** (`gather/TradeItemPriorityTest.java`):
1. mostRequestedItem({wheat=3, emerald=7, diamond=2}) → "emerald"
2. incrementRequestCount({wheat=3}, "wheat") → {wheat=4}
3. mostRequestedItem(빈 맵) → "" (비어있을 때)

---

### B-10. 새 상인 발견 시 자동 오퍼 스캔 → MemoryEvent 기록

**파일**: `gather/TradeTaskController.java` (수정)

**목표**:
- 새로운 상인 감지 시 오퍼 목록을 스캔하고 MemoryEvent로 기록
- 기존 excludedMerchantPos와 비교하여 미방문 상인 판단

**추가 메서드**:
```
static boolean isNewMerchant(BlockPos merchantPos, Set<BlockPos> knownMerchants)
static String offerScanSummary(List<String> offerItemIds)   // → "wheat,emerald,book"
static String newMerchantStatusCode(String merchantLabel, int offerCount)  // → "trade:new_merchant:farmer:4"
```

**테스트** (`gather/TradeNewMerchantScanTest.java`):
1. isNewMerchant(pos, emptySet) → true
2. isNewMerchant(pos, {pos}) → false
3. newMerchantStatusCode("farmer", 4) → "trade:new_merchant:farmer:4"

---

### B-11. 거래 완료 후 인벤토리 최적화 (쓸모없는 아이템 정리)

**파일**: `gather/TradeTaskController.java` (수정)

**목표**:
- 거래 후 인벤토리에 거래 부산물(예: 빈 유리병) 등 불필요 아이템 감지
- status code로 정리 추천: `"trade:cleanup:<itemId>:<count>"`

**추가 메서드**:
```
static final List<String> TRADE_JUNK_ITEMS = List.of("glass_bottle", "bowl")

static boolean isTradeJunkItem(String itemId, List<String> junkList)
static String tradeCleanupStatusCode(String itemId, int count)  // → "trade:cleanup:glass_bottle:3"
static int countJunkItems(Map<String, Integer> inventory, List<String> junkList)
```

**테스트** (`gather/TradeCleanupTest.java`):
1. isTradeJunkItem("glass_bottle", TRADE_JUNK_ITEMS) → true
2. isTradeJunkItem("diamond", TRADE_JUNK_ITEMS) → false
3. countJunkItems({glass_bottle=3, diamond=1, bowl=2}, TRADE_JUNK_ITEMS) → 5

---

### B-12. 특수 거래 감지 (마법 도서, 다이아 장비)

**파일**: `gather/TradeTaskController.java` (수정)

**목표**:
- 거래 오퍼 스캔 시 특수 아이템(enchanted_book, diamond_*) 감지
- status code: `"trade:rare_offer:<itemId>"` (예: `"trade:rare_offer:mending_book"`)

**추가 메서드**:
```
static final List<String> RARE_TRADE_PREFIXES = List.of("enchanted_book", "diamond_")

static boolean isRareTradeOffer(String itemId, List<String> rarePrefixes)
static String rareOfferStatusCode(String itemId)  // → "trade:rare_offer:enchanted_book"
```

**테스트** (`gather/TradeRareOfferTest.java`):
1. isRareTradeOffer("enchanted_book", RARE_TRADE_PREFIXES) → true
2. isRareTradeOffer("wheat", RARE_TRADE_PREFIXES) → false
3. rareOfferStatusCode("enchanted_book") → "trade:rare_offer:enchanted_book"

---

### B-13. 거래 통계 요약 (총 거래 횟수, 순이익)

**파일**: `gather/TradeTaskController.java` (수정)

**목표**:
- 총 거래 횟수 + 에메랄드 순이익(지출-획득) 추적
- status code: `"trade:stats:total=<N>:net_emeralds=<M>"`

**추가 필드/메서드**:
```
private int totalTradeCount = 0
private int netEmeralds = 0

void recordTradeCompletion(int emeraldDelta)
static String tradeStatsStatusCode(int totalTrades, int netEmeralds)  // → "trade:stats:total=15:net_emeralds=42"
static int updateNetEmeralds(int current, int delta)
```

**테스트** (`gather/TradeStatsTest.java`):
1. tradeStatsStatusCode(15, 42) → "trade:stats:total=15:net_emeralds=42"
2. updateNetEmeralds(30, -5) → 25
3. updateNetEmeralds(0, 10) → 10

---

### B-14. 거래 목표 설정 (에메랄드 N개 모으기 → 자동 판매 루프)

**파일**: `gather/TradeTaskController.java` (수정)

**목표**:
- 에메랄드 목표 설정 → 달성까지 자동 판매 루프
- 목표 달성 여부 체크, 미달성이면 판매 가능한 작물 탐색
- status code: `"trade:goal:emerald:<target>:<current>"`

**추가 필드/메서드**:
```
private int emeraldGoalTarget = 0

void setEmeraldGoal(int target)
static boolean isEmeraldGoalReached(int current, int target)
static String emeraldGoalStatusCode(int target, int current)  // → "trade:goal:emerald:64:42"
static int emeraldsRemaining(int target, int current)
```

**테스트** (`gather/TradeEmeraldGoalTest.java`):
1. isEmeraldGoalReached(64, 64) → true
2. isEmeraldGoalReached(42, 64) → false
3. emeraldGoalStatusCode(64, 42) → "trade:goal:emerald:64:42"

---

### B-15. 상인 신뢰도 시스템 (실패율 기반 excludedMerchantPos 관리)

**파일**: `gather/TradeTaskController.java` (수정)

**목표**:
- 상인별 거래 성공/실패 기록 → 실패율 산출
- 실패율이 임계값 초과 시 자동 제외 (기존 `excludedMerchantPos` 활용)
- status code: `"trade:trust:<merchantKey>:<trustPct>"`

**추가 필드/메서드**:
```
private final Map<String, int[]> merchantTradeRecord   // merchantKey → [success, failure]

static final int MERCHANT_EXCLUDE_FAILURE_RATE = 70    // 70% 이상 실패 시 제외

static int computeTrustPercent(int success, int failure)
static boolean shouldExcludeMerchant(int trustPercent, int threshold)
static String merchantTrustStatusCode(String merchantKey, int trustPct)  // → "trade:trust:100_64_200:30"
```

**테스트** (`gather/TradeMerchantTrustTest.java`):
1. computeTrustPercent(7, 3) → 70
2. shouldExcludeMerchant(25, 70) → true (trust 25% < threshold 반전: 실패율 75%)
3. computeTrustPercent(0, 0) → 100 (기본 신뢰)

---

## C. AnimalTaskController 생태계 관리 (10가지)

### C-01. 동물 개체수 목표 관리 (종별 targetCount 설정)

**파일**: `gather/AnimalTaskController.java` (수정)

**목표**:
- 종별 목표 개체수 설정 (기본값: cow=10, sheep=10, chicken=20, pig=10)
- 현재 개체수와 비교하여 번식/도축 판단

**추가 필드/메서드**:
```
private final Map<String, Integer> targetCountByAnimal   // animalKey → targetCount

static final Map<String, Integer> DEFAULT_TARGET_COUNTS = Map.of(
    "cow", 10, "sheep", 10, "chicken", 20, "pig", 10
)

void setTargetCount(String animalKey, int target)
static int getTargetCount(Map<String, Integer> targets, String animalKey, Map<String, Integer> defaults)
static String populationStatusCode(String animalKey, int current, int target)  // → "animal:population:cow:8/10"
static boolean needsBreeding(int current, int target)
static boolean isOverpopulated(int current, int target)
```

**테스트** (`gather/AnimalPopulationTest.java`):
1. needsBreeding(5, 10) → true; needsBreeding(12, 10) → false
2. populationStatusCode("cow", 8, 10) → "animal:population:cow:8/10"
3. isOverpopulated(25, 10) → true

---

### C-02. 번식 스케줄링 (쿨다운 자동 추적)

**파일**: `gather/AnimalTaskController.java` (수정)

**목표**:
- 번식 실행 시 gameTick 기록 → `BREEDING_COOLDOWN_TICKS`(6000) 경과 전까지 재시도 방지
- 종별 쿨다운 개별 추적

**추가 필드/메서드**:
```
private final Map<String, Long> breedingCooldownByAnimal   // animalKey → readyTick

void recordBreedingEvent(String animalKey, long gameTick)
static boolean isBreedingOnCooldown(long readyTick, long currentTick)
static long computeBreedingReadyTick(long eventTick, long cooldownTicks)
static String breedingCooldownStatusCode(String animalKey, long remainingTicks)  // → "animal:breeding_cooldown:cow:3000"
```

**테스트** (`gather/AnimalBreedingScheduleTest.java`):
1. computeBreedingReadyTick(1000, 6000) → 7000
2. isBreedingOnCooldown(7000, 5000) → true; isBreedingOnCooldown(7000, 8000) → false
3. breedingCooldownStatusCode("cow", 3000) → "animal:breeding_cooldown:cow:3000"

---

### C-03. 먹이 부족 예측 → 농사 연동

**파일**: `gather/AnimalTaskController.java` (수정)

**목표**:
- 현재 먹이 보유량 vs 번식에 필요한 량(BREEDING_FOOD_REQUIRED * 동물 수) 비교
- 부족 시 status code: `"animal:feed_shortage:<feedItem>:<missingCount>"`
- FarmingTaskController와 연동 가능하도록 정보 제공

**추가 메서드**:
```
static int computeFeedNeeded(int animalCount, int foodPerBreeding)
static int computeFeedShortage(int feedNeeded, int feedHeld)
static String feedShortageStatusCode(String feedItem, int missingCount)  // → "animal:feed_shortage:wheat:10"
static boolean hasFeedShortage(int feedNeeded, int feedHeld)
```

**테스트** (`gather/AnimalFeedShortageTest.java`):
1. computeFeedNeeded(5, 2) → 10
2. computeFeedShortage(10, 3) → 7; computeFeedShortage(10, 15) → 0
3. feedShortageStatusCode("wheat", 10) → "animal:feed_shortage:wheat:10"

---

### C-04. 동물 분류 (번식용/식용/자원용 태그)

**파일**: `gather/AnimalTaskController.java` (수정)

**목표**:
- 동물 종류별 용도 태그 부여 (breeding, food, resource)
- cow: [food, resource(leather)], sheep: [resource(wool)], chicken: [food, resource(egg)]

**추가 메서드**:
```
enum AnimalPurpose { BREEDING, FOOD, RESOURCE }

static List<AnimalPurpose> classifyAnimal(String animalKey)
static boolean isForPurpose(String animalKey, AnimalPurpose purpose)
static String animalPurposeStatusCode(String animalKey, List<AnimalPurpose> purposes)  // → "animal:purpose:cow:FOOD,RESOURCE"
```

**테스트** (`gather/AnimalClassificationTest.java`):
1. classifyAnimal("cow") → contains FOOD and RESOURCE
2. classifyAnimal("sheep") → contains RESOURCE
3. isForPurpose("chicken", AnimalPurpose.FOOD) → true

---

### C-05. 새끼 성장 추적 (baby → adult 시간 측정)

**파일**: `gather/AnimalTaskController.java` (수정)

**목표**:
- 번식 후 새끼 발생 시 gameTick 기록
- 성장 완료(baby=false) 감지 시 성장 시간 산출
- MemorySystem ActionOutcome `"animal_growth_cow"` 기록

**추가 필드/메서드**:
```
private final Map<String, Long> babySpawnTick   // animalKey → spawnTick

static final long BABY_GROWTH_TICKS = 24000L    // 기본 Minecraft 1일

void recordBabySpawn(String animalKey, long gameTick)
static long computeGrowthDuration(long spawnTick, long currentTick)
static String babyGrowthOutcomeKey(String animalKey)    // → "animal_growth_cow"
static String babyGrowthStatusCode(String animalKey, long remainingTicks)  // → "animal:baby_growth:cow:12000"
```

**테스트** (`gather/AnimalBabyGrowthTest.java`):
1. computeGrowthDuration(1000, 25000) → 24000
2. babyGrowthOutcomeKey("cow") → "animal_growth_cow"
3. babyGrowthStatusCode("cow", 12000) → "animal:baby_growth:cow:12000"

---

### C-06. 동물 탈출 감지 (이전 카운트 대비 감소)

**파일**: `gather/AnimalTaskController.java` (수정)

**목표**:
- 주기적 개체수 스냅샷 저장 → 이전 대비 감소 시 탈출 감지
- status code: `"animal:escaped:<animalKey>:<lostCount>"`

**추가 필드/메서드**:
```
private final Map<String, Integer> lastKnownCount   // animalKey → lastCount

void updateAnimalCount(String animalKey, int currentCount)
static int detectEscaped(int lastCount, int currentCount)
static String escapedStatusCode(String animalKey, int lostCount)  // → "animal:escaped:cow:2"
static boolean hasSignificantLoss(int lostCount, int threshold)
```

**테스트** (`gather/AnimalEscapeDetectionTest.java`):
1. detectEscaped(10, 8) → 2
2. detectEscaped(10, 12) → 0 (증가는 탈출 아님)
3. escapedStatusCode("cow", 2) → "animal:escaped:cow:2"

---

### C-07. 최적 번식 시기 판단

**파일**: `gather/AnimalTaskController.java` (수정)

**목표**:
- 기존 `computeOptimalBreedCount()` 확장
- 먹이 보유량, 현재 개체수, 목표 개체수, 쿨다운 상태를 종합 판단
- 번식 권장 여부 + 권장 횟수 반환

**추가 메서드**:
```
static boolean isOptimalBreedingTime(int currentCount, int targetCount, boolean cooldownActive, int feedHeld, int feedPerBreed)
static int recommendedBreedingRounds(int currentCount, int targetCount, int feedHeld, int feedPerBreed)
static String breedingRecommendationStatusCode(String animalKey, int rounds)  // → "animal:breed_recommend:cow:3"
```

**테스트** (`gather/AnimalBreedingOptimalTest.java`):
1. isOptimalBreedingTime(5, 10, false, 20, 2) → true
2. isOptimalBreedingTime(10, 10, false, 20, 2) → false (이미 목표 달성)
3. recommendedBreedingRounds(5, 10, 20, 2) → 5 (10개 먹이로 5쌍 번식 가능)

---

### C-08. 동물 건강 모니터링 (주변 적 → 동물 보호 모드)

**파일**: `gather/AnimalTaskController.java` (수정)

**목표**:
- 동물 관리 중 주변에 hostile 엔티티 감지 시 보호 모드 전환
- status code: `"animal:threat_detected:<hostileType>:<distance>"`

**추가 메서드**:
```
static final int ANIMAL_THREAT_RADIUS = 32

static boolean isThreatNearAnimals(int nearbyHostileCount)
static String threatDetectedStatusCode(String hostileType, int distance)  // → "animal:threat_detected:zombie:15"
static String protectionModeStatusCode()   // → "animal:protection_mode:active"
```

**테스트** (`gather/AnimalThreatDetectionTest.java`):
1. isThreatNearAnimals(0) → false
2. isThreatNearAnimals(2) → true
3. threatDetectedStatusCode("zombie", 15) → "animal:threat_detected:zombie:15"

---

### C-09. 울타리 손상 감지 (Fence 블록 missing)

**파일**: `gather/AnimalTaskController.java` (수정)

**목표**:
- 동물 관리 영역 주변 울타리 블록 검사
- 울타리에 빈 공간(gap) 발견 시 status code 발행
- 탈출 감지(C-06)와 연동하여 원인 분석

**추가 메서드**:
```
static final int FENCE_CHECK_RADIUS = 16

static boolean isFenceBlock(String blockId)
static String fenceGapStatusCode(int gapCount)          // → "animal:fence_gap:3"
static boolean hasFenceGap(int fenceCount, int expectedPerimeter)
```

**테스트** (`gather/AnimalFenceCheckTest.java`):
1. isFenceBlock("oak_fence") → true; isFenceBlock("stone") → false
2. fenceGapStatusCode(3) → "animal:fence_gap:3"
3. hasFenceGap(20, 24) → true; hasFenceGap(24, 24) → false

---

### C-10. 동물 관리 통계

**파일**: `gather/AnimalTaskController.java` (수정)

**목표**:
- 동물 종별 현재 개체수를 요약한 status code 생성
- idle autonomy에서 주기적 보고

**추가 메서드**:
```
static String animalStatsStatusCode(Map<String, Integer> counts)  // → "animal:stats:cow=8:sheep=12:chicken=20"
static Map<String, Integer> snapshotAnimalCounts(Map<String, Integer> currentCounts)
static String formatAnimalStatsEntry(String animalKey, int count)  // → "cow=8"
```

**테스트** (`gather/AnimalStatsTest.java`):
1. animalStatsStatusCode({cow=8, sheep=12}) → "animal:stats:cow=8:sheep=12"
2. formatAnimalStatsEntry("cow", 8) → "cow=8"
3. animalStatsStatusCode(빈 맵) → "animal:stats:none"

---

## D. UtilityTaskController 완성 (10가지)

### D-01. 침대 수면 전 적 감지 (32블록 내 hostile)

**파일**: `gather/UtilityTaskController.java` (수정)

**목표**:
- `tickSleep()` 진입부에서 주변 hostile 엔티티 검사
- hostile 존재 시 수면 불가 → status code: `"utility:sleep_unsafe:<hostileCount>"`
- 기존 `canSleepAtTime()` 조건에 추가

**추가 메서드**:
```
static final int SLEEP_SAFETY_RADIUS = 32

static boolean isSleepSafe(int nearbyHostileCount)
static String sleepUnsafeStatusCode(int hostileCount)     // → "utility:sleep_unsafe:3"
static boolean canSleepSafely(boolean isNight, boolean hasBed, int nearbyHostiles)
```

**테스트** (`gather/UtilitySleepSafetyTest.java`):
1. isSleepSafe(0) → true; isSleepSafe(3) → false
2. sleepUnsafeStatusCode(3) → "utility:sleep_unsafe:3"
3. canSleepSafely(true, true, 0) → true; canSleepSafely(true, true, 2) → false

---

### D-02. 수면 후 낮 전환 확인 (성공적 수면)

**파일**: `gather/UtilityTaskController.java` (수정)

**목표**:
- 수면 시작 시 gameTick 기록
- 수면 완료 후 timeOfDay가 낮으로 전환되었는지 확인
- status code: `"utility:sleep_success"` 또는 `"utility:sleep_interrupted"`

**추가 필드/메서드**:
```
private long sleepStartTick = -1

void recordSleepStart(long gameTick)
static boolean verifySleepSuccess(long timeOfDay)
static String sleepResultStatusCode(boolean success)  // → "utility:sleep_success" or "utility:sleep_interrupted"
```

**테스트** (`gather/UtilitySleepResultTest.java`):
1. verifySleepSuccess(1000) → true (낮 시간)
2. verifySleepSuccess(13000) → false (밤 시간)
3. sleepResultStatusCode(true) → "utility:sleep_success"

---

### D-03. 화로 자동 연료 보충 루틴

**파일**: `gather/UtilityTaskController.java` (수정)

**목표**:
- 화로의 연료 슬롯이 비었을 때 자동으로 coal/charcoal 투입
- 인벤토리에서 연료 아이템 탐색 → 우선순위: coal > charcoal > planks
- status code: `"utility:furnace_fuel:<fuelType>:<count>"`

**추가 메서드**:
```
static final List<String> FUEL_PRIORITY = List.of("coal", "charcoal", "oak_planks")

static String selectBestFuel(Map<String, Integer> inventory, List<String> fuelPriority)
static boolean needsFuelRefill(boolean fuelSlotEmpty, boolean hasSmeltableItems)
static String furnaceFuelStatusCode(String fuelType, int count)  // → "utility:furnace_fuel:coal:8"
```

**테스트** (`gather/UtilityFurnaceFuelTest.java`):
1. selectBestFuel({charcoal=5, oak_planks=10}, FUEL_PRIORITY) → "charcoal"
2. selectBestFuel({oak_planks=10}, FUEL_PRIORITY) → "oak_planks"
3. needsFuelRefill(true, true) → true; needsFuelRefill(false, true) → false

---

### D-04. 화로 제련 완료 감지 → 아이템 회수

**파일**: `gather/UtilityTaskController.java` (수정)

**목표**:
- 화로 output 슬롯에 아이템이 있으면 회수
- 제련 완료 시 status code: `"utility:smelt_complete:<itemId>:<count>"`
- MemoryEvent에 GATHER 타입으로 기록

**추가 메서드**:
```
static boolean hasSmeltOutput(boolean outputSlotHasItem)
static String smeltCompleteStatusCode(String itemId, int count)  // → "utility:smelt_complete:iron_ingot:4"
static String smeltOutputRetrievalSummary(String itemId, int count)
```

**테스트** (`gather/UtilitySmeltCompleteTest.java`):
1. hasSmeltOutput(true) → true; hasSmeltOutput(false) → false
2. smeltCompleteStatusCode("iron_ingot", 4) → "utility:smelt_complete:iron_ingot:4"
3. smeltOutputRetrievalSummary("iron_ingot", 4) → 비어있지 않은 문자열

---

### D-05. 레버/버튼 상태 기억

**파일**: `gather/UtilityTaskController.java` (수정)

**목표**:
- 레버/버튼 조작 시 위치와 상태를 기억
- `ContextResolver.recentPositionsByTag()` 활용하여 위치 조회
- 동일 레버 재조작 시 현재 상태 기반 판단

**추가 필드/메서드**:
```
private final Map<BlockPos, Boolean> leverStateCache   // pos → isActivated

void recordLeverState(BlockPos pos, boolean activated)
static boolean getLeverState(Map<BlockPos, Boolean> cache, BlockPos pos)
static String leverStateStatusCode(BlockPos pos, boolean activated)  // → "utility:lever:100,64,200:on"
```

**테스트** (`gather/UtilityLeverStateTest.java`):
1. recordLeverState + getLeverState → 저장한 상태 반환
2. getLeverState(빈 cache, pos) → false (기본값)
3. leverStateStatusCode(pos, true) → "utility:lever:100,64,200:on"

---

### D-06. 주크박스 음반 목록 관리 (보유 음반 추적)

**파일**: `gather/UtilityTaskController.java` (수정)

**목표**:
- 인벤토리 스캔으로 음반(disc) 아이템 목록 추출
- 주크박스 조작 시 어떤 음반을 넣을지 선택
- status code: `"utility:jukebox_discs:<discCount>"`

**추가 메서드**:
```
static boolean isMusicDisc(String itemId)
static List<String> findMusicDiscs(Map<String, Integer> inventory)
static String jukeboxDiscStatusCode(int discCount)  // → "utility:jukebox_discs:3"
static String selectDisc(List<String> availableDiscs, String lastPlayedDisc)
```

**테스트** (`gather/UtilityJukeboxDiscTest.java`):
1. isMusicDisc("music_disc_cat") → true; isMusicDisc("diamond") → false
2. findMusicDiscs({music_disc_cat=1, diamond=5, music_disc_13=1}) → ["music_disc_cat", "music_disc_13"]
3. selectDisc(["cat","13","blocks"], "cat") → "cat"이 아닌 다른 disc

---

### D-07. 유틸리티 블록 POI 자동 등록

**파일**: `gather/UtilityTaskController.java` (수정)

**목표**:
- 유틸리티 블록 사용 시 자동으로 POI 등록
- bed → kind="shelter", furnace → kind="workstation", jukebox → kind="entertainment"
- MemorySystem.rememberPoi() 호출

**추가 메서드**:
```
static String utilityBlockPoiKind(String blockType)    // bed→"shelter", furnace→"workstation"
static String utilityBlockPoiLabel(String blockType)   // → "bed_shelter", "furnace_workstation"
static boolean shouldRegisterPoi(String blockType)
```

**테스트** (`gather/UtilityPoiRegistrationTest.java`):
1. utilityBlockPoiKind("bed") → "shelter"
2. utilityBlockPoiKind("furnace") → "workstation"
3. shouldRegisterPoi("bed") → true; shouldRegisterPoi("dirt") → false

---

### D-08. 유틸리티 작업 실패 → 대안 탐색

**파일**: `gather/UtilityTaskController.java` (수정)

**목표**:
- 침대 없으면 shelter POI로 이동
- 화로 없으면 workstation POI 탐색
- 대안 탐색 실패 시 status code: `"utility:no_fallback:<blockType>"`

**추가 메서드**:
```
static String fallbackPoiKind(String utilityAction)    // "sleep"→"shelter", "fuel_furnace"→"workstation"
static String noFallbackStatusCode(String blockType)   // → "utility:no_fallback:bed"
static boolean hasFallbackOption(String utilityAction, boolean poiExists)
```

**테스트** (`gather/UtilityFallbackTest.java`):
1. fallbackPoiKind("sleep") → "shelter"
2. fallbackPoiKind("fuel_furnace") → "workstation"
3. noFallbackStatusCode("bed") → "utility:no_fallback:bed"

---

### D-09. 유틸리티 완료 후 원래 위치 복귀

**파일**: `gather/UtilityTaskController.java` (수정)

**목표**:
- 유틸리티 작업 시작 전 현재 위치 저장
- 작업 완료 후 저장 위치로 자동 복귀
- status code: `"utility:returning_to_origin"`

**추가 필드/메서드**:
```
private BlockPos originPosition = null

void saveOriginPosition(BlockPos pos)
BlockPos getOriginPosition()
static boolean shouldReturnToOrigin(BlockPos origin, BlockPos current, int minDistance)
static String returnToOriginStatusCode()   // → "utility:returning_to_origin"
```

**테스트** (`gather/UtilityReturnOriginTest.java`):
1. shouldReturnToOrigin((0,64,0), (50,64,50), 5) → true
2. shouldReturnToOrigin((0,64,0), (2,64,1), 5) → false (가까움)
3. shouldReturnToOrigin(null, (50,64,50), 5) → false (origin 없음)

---

### D-10. 유틸리티 연쇄 작업 ("화로에 넣고 잠자기")

**파일**: `gather/UtilityTaskController.java` (수정)

**목표**:
- 여러 유틸리티 작업을 큐에 넣어 순차 실행
- 첫 작업 완료 → 다음 작업 자동 시작
- status code: `"utility:chain:<completedAction>:<nextAction>"`

**추가 필드/메서드**:
```
private final Deque<String> utilityActionQueue = new ArrayDeque<>()

void enqueueUtilityAction(String action)
String dequeueNextAction()
static boolean hasQueuedActions(int queueSize)
static String utilityChainStatusCode(String completed, String next)  // → "utility:chain:fuel_furnace:sleep"
```

**테스트** (`gather/UtilityChainTest.java`):
1. enqueue "fuel_furnace", "sleep" → dequeue → "fuel_furnace", dequeue → "sleep"
2. hasQueuedActions(0) → false; hasQueuedActions(2) → true
3. utilityChainStatusCode("fuel_furnace", "sleep") → "utility:chain:fuel_furnace:sleep"

---

## 체크리스트

- [x] A-01. 작물별 실제 성장 시간 측정 및 기록
- [x] A-02. 밭 크기 자동 인식
- [x] A-03. 다중 밭 관리
- [x] A-04. BoneMeal 자동 사용
- [x] A-05. 수확 후 자동 재식 루틴
- [x] A-06. 작물 성장 예측 기반 스케줄
- [x] A-07. 씨앗 부족 시 status code
- [x] A-08. 수확량 통계 기록
- [x] A-09. 작물 다양화 전략
- [x] A-10. 밭 경계 자동 탐지
- [x] A-11. 수확 경로 최적화
- [x] A-12. 작물 병충해 감지
- [x] A-13. 에메랄드 거래 사이클 완전 자동화
- [x] A-14. 밤 시간 농사 중단 → 자동 재개
- [x] A-15. 농사 효율 보고
- [x] B-01. 거래 가격 학습
- [x] B-02. 상인 재고 추적
- [x] B-03. 거래 이익률 계산
- [x] B-04. 일괄 거래 최적화
- [x] B-05. 거래 실패 원인 세분화
- [x] B-06. 상인 위치 POI 자동 갱신
- [x] B-07. 거래 쿨다운 추적
- [x] B-08. 에메랄드 수급 계획
- [x] B-09. 거래 아이템 우선순위
- [x] B-10. 새 상인 발견 시 자동 오퍼 스캔
- [x] B-11. 거래 완료 후 인벤토리 최적화
- [x] B-12. 특수 거래 감지
- [x] B-13. 거래 통계 요약
- [x] B-14. 거래 목표 설정
- [x] B-15. 상인 신뢰도 시스템
- [x] C-01. 동물 개체수 목표 관리
- [x] C-02. 번식 스케줄링
- [x] C-03. 먹이 부족 예측
- [x] C-04. 동물 분류
- [x] C-05. 새끼 성장 추적
- [x] C-06. 동물 탈출 감지
- [x] C-07. 최적 번식 시기 판단
- [x] C-08. 동물 건강 모니터링
- [x] C-09. 울타리 손상 감지
- [x] C-10. 동물 관리 통계
- [x] D-01. 침대 수면 전 적 감지
- [x] D-02. 수면 후 낮 전환 확인
- [x] D-03. 화로 자동 연료 보충 루틴
- [x] D-04. 화로 제련 완료 감지
- [x] D-05. 레버/버튼 상태 기억
- [x] D-06. 주크박스 음반 목록 관리
- [x] D-07. 유틸리티 블록 POI 자동 등록
- [x] D-08. 유틸리티 작업 실패 → 대안 탐색
- [x] D-09. 유틸리티 완료 후 원래 위치 복귀
- [x] D-10. 유틸리티 연쇄 작업

# TASK_CODEX4_PHASE48 — 대형 지시서 (50개 작업)

> **소유권**: `gather/Farming*`, `gather/Animal*`, `gather/Trade*`, `gather/Utility*`
> **금지**: 자연어 문자열 직접 삽입 금지(status code만), NLU 황금 테스트셋 추가 없음, 절대 하드코딩 금지
> **빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
> **절대 하드코딩 금지** — 임계값/상수는 `static final` 상수로 선언
> **각 기능은 테스트 코드로 검증** (최소 2-3개 테스트 케이스)

---

## 최종 목표

이 모드의 AI 동반자가 마치 사람이 플레이하는 것처럼 보이도록:
- **완전 자동 농장**: 자동 확장, 작물 순환, 관개, 보호
- **거래 AI**: 시장 분석, 투기, 네트워크, 리스크 관리
- **동물 농장**: 자동 사육, 번식, 건강, 세대 관리
- **생존 자동화**: 식량 자급, 장비 관리, 위험 대응

---

## A. 완전 자동 농장 (15가지)

### A-01. 자동 밭 확장

**파일**: `gather/Farming/AutoFieldExpander.java` (신규)

**목표**:
- 기존 밭 주변으로 자동 확장
- `planExpansion(BlockPos fieldCenter, int currentSize, int targetSize)` → List<BlockPos>
- 동심원 확장, 물 접근성 유지 (`WATER_RANGE = 4`)
- `MAX_FIELD_SIZE = 15` (15x15)

**추가 클래스/메서드**:
```
static final int WATER_RANGE = 4
static final int MAX_FIELD_SIZE = 15
List<BlockPos> planExpansion(BlockPos center, int currentSize, int targetSize) → List
boolean needsWater(BlockPos pos, List<BlockPos> waterSources) → boolean
```

**테스트** (`gather/Farming/AutoFieldExpanderTest.java`):
1. 5x5 → 7x7 → 확장 블록 24개 (49-25)
2. 16x16 요청 → MAX=15로 제한
3. 모든 밭 블록이 WATER_RANGE 이내에 물

---

### A-02. 작물 순환 스케줄러

**파일**: `gather/Farming/CropRotationScheduler.java` (신규)

**목표**:
- 같은 밭에 작물 순환 (밀→감자→당근→휴경→밀...)
- `getNextCrop(String currentCrop, int cycleCount)` → String
- 순환 주기: `ROTATION_CYCLE = ["wheat", "potato", "carrot", "fallow"]`
- 휴경(fallow): 1사이클 쉬기

**추가 클래스/메서드**:
```
static final List<String> ROTATION_CYCLE = List.of("wheat", "potato", "carrot", "fallow")
String getNextCrop(String currentCrop) → String
boolean isFallow(String crop) → boolean
int getCycleIndex(String crop) → int
```

**테스트** (`gather/Farming/CropRotationSchedulerTest.java`):
1. "wheat" → "potato"
2. "carrot" → "fallow"
3. "fallow" → "wheat" (순환)

---

### A-03. 계절 시뮬레이션

**파일**: `gather/Farming/SeasonSimulator.java` (신규)

**목표**:
- 게임 시간 기반 계절 시뮬레이션
- `SEASON_LENGTH = 168000` 틱 (7일)
- 봄/여름: 성장 보너스 1.2x, 가을: 수확 보너스 1.5x, 겨울: 성장 0.5x
- `getSeason(long worldTick)` → "spring"/"summer"/"autumn"/"winter"

**추가 클래스/메서드**:
```
static final long SEASON_LENGTH = 168000L
String getSeason(long worldTick) → String
double getGrowthMultiplier(String season) → double
double getHarvestMultiplier(String season) → double
```

**테스트** (`gather/Farming/SeasonSimulatorTest.java`):
1. tick=0 → "spring"
2. tick=168000 → "summer"
3. "winter" → growthMultiplier=0.5

---

### A-04. 관개 시스템

**파일**: `gather/Farming/IrrigationPlanner.java` (신규)

**목표**:
- 밭에 물 블록 자동 배치 계획
- `planIrrigation(int fieldWidth, int fieldDepth)` → List<BlockPos> (물 위치)
- 물 범위 4블록 → `WATER_SPACING = 8` 간격으로 수로
- 효율: 모든 밭 블록이 물 4블록 이내

**추가 클래스/메서드**:
```
static final int WATER_SPACING = 8
List<BlockPos> planIrrigation(int width, int depth, BlockPos origin) → List
boolean isIrrigated(BlockPos farmBlock, List<BlockPos> waterSources) → boolean
int calculateWaterNeeded(int width, int depth) → int
```

**테스트** (`gather/Farming/IrrigationPlannerTest.java`):
1. 9x9 밭 → 물 배치 후 모든 블록 irrigated
2. calculateWaterNeeded(9,9) → 적절한 수
3. WATER_SPACING 간격 준수

---

### A-05. 밭 보호 (울타리)

**파일**: `gather/Farming/FieldProtector.java` (신규)

**목표**:
- 밭 주변 울타리 + 게이트 자동 배치
- `planProtection(BlockPos fieldCorner, int width, int depth)` → List<BlockPlacement>
- 울타리: 외곽 1블록, 게이트: 각 면 중앙
- status code: `"farming:protection:fence=<n>:gates=<n>"`

**추가 클래스/메서드**:
```
record BlockPlacement(String blockType, BlockPos pos)
List<BlockPlacement> planProtection(BlockPos corner, int width, int depth) → List
int countFenceBlocks(int width, int depth) → int
String emitProtectionCode(int fences, int gates) → String
```

**테스트** (`gather/Farming/FieldProtectorTest.java`):
1. 5x5 → 울타리 = 둘레 - 게이트 수
2. 게이트 4개 (각 면 1개)
3. emitProtectionCode 형식 확인

---

### A-06. 수확 예측 달력

**파일**: `gather/Farming/HarvestCalendar.java` (신규)

**목표**:
- 심은 시각 + 성장 시간 → 수확 예측
- `predictHarvest(String cropType, long plantedTick, double growthMultiplier)` → long (예측 수확 tick)
- 밀: `WHEAT_GROW_TICKS = 4800`, 감자: `POTATO_GROW_TICKS = 4800`, 당근: `CARROT_GROW_TICKS = 4800`

**추가 클래스/메서드**:
```
static final long WHEAT_GROW_TICKS = 4800L
static final long POTATO_GROW_TICKS = 4800L
static final long CARROT_GROW_TICKS = 4800L
long predictHarvest(String cropType, long plantedTick, double growthMultiplier) → long
long getBaseGrowTime(String cropType) → long
boolean isReadyToHarvest(String cropType, long plantedTick, long currentTick, double multiplier) → boolean
```

**테스트** (`gather/Farming/HarvestCalendarTest.java`):
1. wheat at tick=0, multiplier=1.0 → harvest=4800
2. multiplier=0.5 → harvest=9600
3. isReadyToHarvest at tick=5000, planted=0 → true

---

### A-07. 씨앗 은행

**파일**: `gather/Farming/SeedBank.java` (신규)

**목표**:
- 씨앗 재고 관리 (수확의 일부를 씨앗으로 보관)
- `deposit(String seedType, int count)` → 입금
- `withdraw(String seedType, int count)` → 출금 (부족 시 false)
- `SEED_RESERVE_RATIO = 0.3` (수확의 30% 씨앗 보관)

**추가 클래스/메서드**:
```
static final double SEED_RESERVE_RATIO = 0.3
Map<String, Integer> seedStock
boolean deposit(String seedType, int count) → boolean
boolean withdraw(String seedType, int count) → boolean
int getStock(String seedType) → int
int calculateReserve(int harvestCount) → int
```

**테스트** (`gather/Farming/SeedBankTest.java`):
1. deposit 10 → getStock=10
2. withdraw 5 → getStock=5
3. withdraw 20 (stock=10) → false

---

### A-08. 비료 자동화

**파일**: `gather/Farming/FertilizerAutomation.java` (신규)

**목표**:
- 뼛가루를 자동으로 작물에 사용
- `shouldFertilize(String cropType, int growthStage, int maxStage)` → boolean
- 성장 50% 이하일 때만 사용 (효율), `FERTILIZE_STAGE_RATIO = 0.5`
- 뼛가루 인벤 확인: `MIN_BONEMEAL_RESERVE = 5`

**추가 클래스/메서드**:
```
static final double FERTILIZE_STAGE_RATIO = 0.5
static final int MIN_BONEMEAL_RESERVE = 5
boolean shouldFertilize(int growthStage, int maxStage, int bonemealCount) → boolean
int estimateBonemealNeeded(int cropCount, double avgGrowthRatio) → int
```

**테스트** (`gather/Farming/FertilizerAutomationTest.java`):
1. stage=1/7 + bonemeal=10 → true
2. stage=5/7 → false (이미 성장 진행)
3. bonemeal=3 → false (reserve 부족)

---

### A-09. 다층 농장

**파일**: `gather/Farming/MultiLevelFarm.java` (신규)

**목표**:
- 수직으로 다층 농장 설계
- `planMultiLevel(int width, int depth, int levels)` → List<FarmLevel>
- 각 층: 밭 + 물 + 조명, 층간 높이: `LEVEL_HEIGHT = 4`
- `MAX_LEVELS = 5`

**추가 클래스/메서드**:
```
static final int LEVEL_HEIGHT = 4
static final int MAX_LEVELS = 5
record FarmLevel(int level, List<BlockPos> farmBlocks, List<BlockPos> waterBlocks, List<BlockPos> lightBlocks)
List<FarmLevel> planMultiLevel(int width, int depth, int levels) → List
```

**테스트** (`gather/Farming/MultiLevelFarmTest.java`):
1. 3층 → FarmLevel 3개
2. 6층 요청 → 5층으로 제한
3. 각 층 y 오프셋 = LEVEL_HEIGHT * level

---

### A-10. 농장 효율 대시보드

**파일**: `gather/Farming/FarmEfficiencyDashboard.java` (신규)

**목표**:
- 농장 생산성 통계
- `recordHarvest(String cropType, int count, long tick)` → 수확 기록
- `getEfficiency()` → 시간당 수확량, 작물별 비율
- status code: `"farming:efficiency:rate=<r>:top_crop=<c>"`

**추가 클래스/메서드**:
```
void recordHarvest(String cropType, int count, long tick)
FarmStats getEfficiency() → FarmStats
record FarmStats(double harvestPerHour, Map<String, Integer> cropDistribution, String topCrop)
String toStatusCode(FarmStats stats) → String
```

**테스트** (`gather/Farming/FarmEfficiencyDashboardTest.java`):
1. wheat 10 + potato 5 → topCrop="wheat"
2. 빈 기록 → harvestPerHour=0
3. toStatusCode 형식 확인

---

### A-11. 농장 AI (최적 작물 선택)

**파일**: `gather/Farming/CropSelectionAI.java` (신규)

**목표**:
- 현재 상황에 맞는 최적 작물 추천
- 식량 부족 → 밀/감자 (식량용), 거래용 → 당근/비트루트
- `recommend(Map<String, Integer> foodInventory, boolean forTrade)` → String

**추가 클래스/메서드**:
```
static final int FOOD_SHORTAGE_THRESHOLD = 20
String recommend(Map<String, Integer> foodInventory, boolean forTrade) → String
boolean isFoodShortage(Map<String, Integer> inventory) → boolean
List<String> getTradeCrops() → List  // 거래 가치 높은 작물
```

**테스트** (`gather/Farming/CropSelectionAITest.java`):
1. food<20 → 식량 작물 추천
2. food 충분+forTrade → 거래 작물 추천
3. getTradeCrops 비어있지 않음

---

### A-12. 농장 긴급 대응

**파일**: `gather/Farming/FarmEmergencyHandler.java` (신규)

**목표**:
- 밭 파괴/침수/몹 감지 시 긴급 대응
- `detectEmergency(String eventType)` → EmergencyLevel (NONE/LOW/HIGH)
- "mob_trampling" → HIGH, "water_overflow" → MEDIUM
- status code: `"farming:emergency:type=<type>:level=<level>"`

**추가 클래스/메서드**:
```
enum EmergencyLevel { NONE, LOW, MEDIUM, HIGH }
EmergencyLevel detectEmergency(String eventType) → EmergencyLevel
String emitEmergencyCode(String eventType, EmergencyLevel level) → String
boolean shouldStopFarming(EmergencyLevel level) → boolean  // HIGH면 true
```

**테스트** (`gather/Farming/FarmEmergencyHandlerTest.java`):
1. "mob_trampling" → HIGH
2. "normal" → NONE
3. HIGH → shouldStop=true

---

### A-13. 농장 확장 계획

**파일**: `gather/Farming/FarmExpansionPlanner.java` (신규)

**목표**:
- 수요 기반 농장 확장 계획
- `planExpansion(int currentProduction, int targetProduction)` → ExpansionPlan
- 부족분 → 필요 밭 면적 계산
- `YIELD_PER_BLOCK = 2` (블록당 평균 수확량)

**추가 클래스/메서드**:
```
static final int YIELD_PER_BLOCK = 2
record ExpansionPlan(int additionalBlocks, int additionalWater, int estimatedCost)
ExpansionPlan planExpansion(int currentProduction, int targetProduction) → ExpansionPlan
int calculateBlocksNeeded(int deficit) → int
```

**테스트** (`gather/Farming/FarmExpansionPlannerTest.java`):
1. current=10, target=20 → additionalBlocks=5 (10/2)
2. current >= target → additionalBlocks=0
3. estimatedCost > 0

---

### A-14. 농장 휴경

**파일**: `gather/Farming/FallowManager.java` (신규)

**목표**:
- 밭 휴경 관리 (토양 회복 시뮬레이션)
- `setFallow(String fieldId, long startTick)` → 휴경 시작
- `isFallowComplete(String fieldId, long currentTick)` → 완료 여부
- `FALLOW_DURATION = 48000` 틱 (2일)

**추가 클래스/메서드**:
```
static final long FALLOW_DURATION = 48000L
Map<String, Long> fallowStart
void setFallow(String fieldId, long startTick)
boolean isFallowComplete(String fieldId, long currentTick) → boolean
double getSoilHealth(String fieldId, long currentTick) → double  // 0.0~1.0 (시간 경과에 따라 회복)
```

**테스트** (`gather/Farming/FallowManagerTest.java`):
1. start=0, current=48000 → complete=true
2. start=0, current=24000 → complete=false
3. getSoilHealth at 24000 → 0.5

---

### A-15. 농장 수확제

**파일**: `gather/Farming/HarvestCelebration.java` (신규)

**목표**:
- 대규모 수확 달성 시 축하 이벤트
- `checkCelebration(int totalHarvest)` → boolean
- `CELEBRATION_THRESHOLD = 100` (총 수확 100개 이상)
- status code: `"farming:celebration:harvest=<n>:milestone=<m>"`

**추가 클래스/메서드**:
```
static final int CELEBRATION_THRESHOLD = 100
boolean checkCelebration(int totalHarvest) → boolean
String emitCelebrationCode(int harvest) → String
int getMilestone(int harvest) → int  // 100, 500, 1000 등
```

**테스트** (`gather/Farming/HarvestCelebrationTest.java`):
1. harvest=100 → true
2. harvest=50 → false
3. getMilestone(550) → 500

---

## B. 거래 AI 완전체 (15가지)

### B-01. 시장 분석 (가격 트렌드)

**파일**: `gather/Trade/MarketAnalyzer.java` (신규)

**목표**:
- 거래 가격 트렌드 분석
- `analyzeTrend(String itemId, List<PricePoint> history)` → Trend (RISING/STABLE/FALLING)
- 최근 5개 데이터 포인트의 평균 변화량 기반
- `TREND_THRESHOLD = 0.1` (10% 이상 변동 시 상승/하락)

**추가 클래스/메서드**:
```
static final double TREND_THRESHOLD = 0.1
enum Trend { RISING, STABLE, FALLING }
record PricePoint(int price, long tick)
Trend analyzeTrend(String itemId, List<PricePoint> history) → Trend
double calculateChangeRate(List<PricePoint> points) → double
```

**테스트** (`gather/Trade/MarketAnalyzerTest.java`):
1. 가격 상승 추세 → RISING
2. 변동 5% → STABLE
3. 가격 하락 → FALLING

---

### B-02. 투기 거래 (가격 상승 예측)

**파일**: `gather/Trade/SpeculativeTrader.java` (신규)

**목표**:
- 가격 상승 예측 아이템 사전 매입
- `shouldBuy(String itemId, Trend trend, int currentPrice, int budget)` → boolean
- RISING + 예산 충분 → 매입
- `MAX_SPECULATION_BUDGET = 50` 에메랄드

**추가 클래스/메서드**:
```
static final int MAX_SPECULATION_BUDGET = 50
boolean shouldBuy(String itemId, Trend trend, int currentPrice, int budget) → boolean
int calculateMaxQuantity(int budget, int price) → int
double estimateProfit(int buyPrice, Trend trend) → double
```

**테스트** (`gather/Trade/SpeculativeTraderTest.java`):
1. RISING + budget=30, price=5 → shouldBuy=true
2. FALLING → false
3. budget=2, price=5 → false (예산 부족)

---

### B-03. 거래 네트워크

**파일**: `gather/Trade/TradeNetwork.java` (신규)

**목표**:
- 여러 상인 간 연결 관리
- `addMerchant(String id, BlockPos pos, List<String> items)` → 상인 등록
- `findBestSource(String itemId)` → 해당 아이템 최저가 상인
- `MAX_MERCHANTS = 20`

**추가 클래스/메서드**:
```
static final int MAX_MERCHANTS = 20
record MerchantInfo(String id, BlockPos pos, Map<String, Integer> prices)
void addMerchant(String id, BlockPos pos, Map<String, Integer> prices)
Optional<MerchantInfo> findBestSource(String itemId) → Optional
List<MerchantInfo> getAllMerchants() → List
```

**테스트** (`gather/Trade/TradeNetworkTest.java`):
1. 3 상인, iron price 5/3/7 → findBestSource → price=3
2. 아이템 없는 경우 → Optional.empty()
3. 21번째 등록 → 가장 오래된 것 제거

---

### B-04. 거래 자동화 루프

**파일**: `gather/Trade/TradeAutomationLoop.java` (신규)

**목표**:
- 반복 거래 자동 실행
- `createLoop(String buyItem, String sellItem, String merchantId)` → TradeLoop
- `executeStep(TradeLoop loop)` → 한 사이클 실행 (매입→매도)
- `MAX_LOOP_CYCLES = 10`

**추가 클래스/메서드**:
```
static final int MAX_LOOP_CYCLES = 10
record TradeLoop(String buyItem, String sellItem, String merchantId, int cycleCount)
TradeLoop createLoop(String buyItem, String sellItem, String merchantId) → TradeLoop
boolean canContinue(TradeLoop loop) → boolean
TradeLoop incrementCycle(TradeLoop loop) → TradeLoop
```

**테스트** (`gather/Trade/TradeAutomationLoopTest.java`):
1. createLoop → cycleCount=0
2. 10회 후 canContinue=false
3. incrementCycle → cycleCount+1

---

### B-05. 거래 리스크 관리

**파일**: `gather/Trade/TradeRiskManager.java` (신규)

**목표**:
- 거래 손실 방지
- `assessRisk(int investmentAmount, int currentBudget)` → RiskLevel
- `MAX_RISK_RATIO = 0.3` (예산의 30% 이상 투자 → HIGH)
- `MEDIUM_RISK_RATIO = 0.15`

**추가 클래스/메서드**:
```
static final double MAX_RISK_RATIO = 0.3
static final double MEDIUM_RISK_RATIO = 0.15
enum RiskLevel { LOW, MEDIUM, HIGH }
RiskLevel assessRisk(int investment, int budget) → RiskLevel
boolean shouldProceed(RiskLevel level) → boolean  // HIGH면 false
```

**테스트** (`gather/Trade/TradeRiskManagerTest.java`):
1. investment=10, budget=100 → LOW
2. investment=35, budget=100 → HIGH
3. HIGH → shouldProceed=false

---

### B-06. 거래 포트폴리오

**파일**: `gather/Trade/TradePortfolio.java` (신규)

**목표**:
- 보유 거래 아이템 포트폴리오 관리
- `addPosition(String itemId, int count, int avgPrice)` → 포지션 추가
- `getTotalValue(Map<String, Integer> currentPrices)` → 총 가치
- `getUnrealizedPnL()` → 미실현 손익

**추가 클래스/메서드**:
```
record Position(String itemId, int count, int avgBuyPrice)
Map<String, Position> positions
void addPosition(String itemId, int count, int avgPrice)
int getTotalValue(Map<String, Integer> currentPrices) → int
int getUnrealizedPnL(Map<String, Integer> currentPrices) → int
```

**테스트** (`gather/Trade/TradePortfolioTest.java`):
1. iron 10개, avgPrice=3, currentPrice=5 → PnL=20
2. 빈 포트폴리오 → totalValue=0
3. currentPrice < avgPrice → 음수 PnL

---

### B-07. 거래 목표 자동 조정

**파일**: `gather/Trade/TradeGoalAdjuster.java` (신규)

**목표**:
- 거래 성과에 따라 목표 자동 조정
- 이익 목표 달성 → 목표 상향, 손실 → 목표 하향
- `adjustGoal(int currentGoal, int actualProfit)` → int
- `GOAL_INCREASE_RATE = 1.2`, `GOAL_DECREASE_RATE = 0.8`

**추가 클래스/메서드**:
```
static final double GOAL_INCREASE_RATE = 1.2
static final double GOAL_DECREASE_RATE = 0.8
static final int MIN_GOAL = 5
int adjustGoal(int currentGoal, int actualProfit) → int
boolean isGoalMet(int goal, int profit) → boolean
```

**테스트** (`gather/Trade/TradeGoalAdjusterTest.java`):
1. goal=10, profit=15 → newGoal=12 (10*1.2)
2. goal=10, profit=5 → newGoal=8 (10*0.8)
3. 목표가 MIN_GOAL 아래로 안 내려감

---

### B-08. 거래 경쟁 분석

**파일**: `gather/Trade/TradeCompetitionAnalyzer.java` (신규)

**목표**:
- 다른 플레이어의 거래 패턴 분석
- `recordCompetitorTrade(String playerId, String itemId, long tick)` → 기록
- `analyzeCompetition(String itemId)` → 경쟁 강도 (0.0~1.0)
- 경쟁 강도 높으면 다른 아이템으로 전환

**추가 클래스/메서드**:
```
static final double HIGH_COMPETITION = 0.7
void recordCompetitorTrade(String playerId, String itemId, long tick)
double analyzeCompetition(String itemId) → double
boolean shouldSwitch(double competition) → boolean
```

**테스트** (`gather/Trade/TradeCompetitionAnalyzerTest.java`):
1. 같은 아이템 5회 거래 기록 → 높은 경쟁도
2. 기록 없음 → 0.0
3. competition > 0.7 → shouldSwitch=true

---

### B-09. 독점 아이템 확보

**파일**: `gather/Trade/MonopolyStrategy.java` (신규)

**목표**:
- 희귀 아이템 독점 시도
- `identifyMonopolyTarget(Map<String, Integer> marketSupply)` → 공급 적은 아이템
- `MONOPOLY_THRESHOLD = 5` (시장 공급 5개 이하 → 독점 가능)
- status code: `"trade:monopoly:target=<item>:supply=<n>"`

**추가 클래스/메서드**:
```
static final int MONOPOLY_THRESHOLD = 5
Optional<String> identifyMonopolyTarget(Map<String, Integer> marketSupply) → Optional
boolean canMonopolize(String itemId, int supply) → boolean
String emitMonopolyCode(String itemId, int supply) → String
```

**테스트** (`gather/Trade/MonopolyStrategyTest.java`):
1. supply=3 → canMonopolize=true
2. supply=10 → false
3. emitMonopolyCode 형식 확인

---

### B-10. 거래 외교 (상인 관계)

**파일**: `gather/Trade/MerchantRelationship.java` (신규)

**목표**:
- 상인과의 관계도 관리 (자주 거래 → 관계 상승 → 할인)
- `recordTrade(String merchantId)` → 거래 횟수 증가
- `getDiscount(String merchantId)` → 할인율 (거래 10회당 1%, 최대 10%)
- `MAX_DISCOUNT = 0.1`

**추가 클래스/메서드**:
```
static final double MAX_DISCOUNT = 0.1
static final int TRADES_PER_DISCOUNT = 10
Map<String, Integer> tradeCounts
void recordTrade(String merchantId)
double getDiscount(String merchantId) → double
int getTradeCount(String merchantId) → int
```

**테스트** (`gather/Trade/MerchantRelationshipTest.java`):
1. 20회 거래 → discount=0.02
2. 0회 → discount=0.0
3. 200회 → discount=0.1 (MAX)

---

### B-11. 거래 보험

**파일**: `gather/Trade/TradeInsurance.java` (신규)

**목표**:
- 거래 실패 시 손실 보전
- `insure(int tradeValue)` → premium (보험료 = tradeValue * `PREMIUM_RATE = 0.05`)
- 손실 발생 시 `claim(int lossAmount, boolean insured)` → 보상액
- 보상 = lossAmount * `COVERAGE_RATE = 0.8`

**추가 클래스/메서드**:
```
static final double PREMIUM_RATE = 0.05
static final double COVERAGE_RATE = 0.8
int calculatePremium(int tradeValue) → int
int claim(int lossAmount, boolean insured) → int
boolean isWorthInsuring(int tradeValue) → boolean  // tradeValue > 10
```

**테스트** (`gather/Trade/TradeInsuranceTest.java`):
1. tradeValue=100 → premium=5
2. loss=50, insured=true → claim=40
3. insured=false → claim=0

---

### B-12. 거래 알림 시스템

**파일**: `gather/Trade/TradeAlertSystem.java` (신규)

**목표**:
- 거래 기회/위험 알림
- `checkAlerts(Map<String, Integer> prices, Map<String, Integer> previousPrices)` → List<TradeAlert>
- 가격 20% 이상 변동 → 알림
- `ALERT_THRESHOLD = 0.2`

**추가 클래스/메서드**:
```
static final double ALERT_THRESHOLD = 0.2
record TradeAlert(String itemId, String alertType, double changePercent)  // "price_drop"/"price_surge"
List<TradeAlert> checkAlerts(Map<String, Integer> current, Map<String, Integer> previous) → List
String emitAlertCode(TradeAlert alert) → String
```

**테스트** (`gather/Trade/TradeAlertSystemTest.java`):
1. 가격 30% 상승 → "price_surge" 알림
2. 가격 5% 변동 → 알림 없음
3. emitAlertCode 형식 확인

---

### B-13. 거래 로그 분석

**파일**: `gather/Trade/TradeLogAnalyzer.java` (신규)

**목표**:
- 거래 이력 분석 (수익률, 최고/최저 거래)
- `analyze(List<TradeRecord> log)` → TradeAnalysis
- `record TradeRecord(String itemId, int buyPrice, int sellPrice, long tick)`

**추가 클래스/메서드**:
```
record TradeRecord(String itemId, int buyPrice, int sellPrice, long tick)
record TradeAnalysis(int totalProfit, int totalLoss, double winRate, String bestItem, String worstItem)
TradeAnalysis analyze(List<TradeRecord> log) → TradeAnalysis
```

**테스트** (`gather/Trade/TradeLogAnalyzerTest.java`):
1. 이익 3회+손실 1회 → winRate=0.75
2. 빈 로그 → totalProfit=0
3. bestItem/worstItem 정확

---

### B-14. 거래 전략 자동 변경

**파일**: `gather/Trade/TradeStrategySelector.java` (신규)

**목표**:
- 시장 상황에 따라 거래 전략 자동 전환
- `selectStrategy(Trend marketTrend, double competition, int budget)` → String
- RISING+낮은경쟁 → "aggressive", FALLING → "conservative", 예산적음 → "minimal"

**추가 클래스/메서드**:
```
String selectStrategy(Trend trend, double competition, int budget) → String
static final int LOW_BUDGET_THRESHOLD = 10
boolean isLowBudget(int budget) → boolean
```

**테스트** (`gather/Trade/TradeStrategySelectorTest.java`):
1. RISING + competition=0.2 + budget=50 → "aggressive"
2. FALLING → "conservative"
3. budget=5 → "minimal"

---

### B-15. 거래 수익 보고서

**파일**: `gather/Trade/TradeProfitReport.java` (신규)

**목표**:
- 거래 수익 종합 보고서
- `generateReport(List<TradeRecord> log, long periodTicks)` → ProfitReport
- 기간별 수익, ROI, 거래 빈도
- status code: `"trade:report:profit=<p>:roi=<r>:trades=<n>"`

**추가 클래스/메서드**:
```
record ProfitReport(int totalProfit, double roi, int tradeCount, double profitPerTrade)
ProfitReport generateReport(List<TradeRecord> log, long periodTicks) → ProfitReport
String toStatusCode(ProfitReport report) → String
```

**테스트** (`gather/Trade/TradeProfitReportTest.java`):
1. profit=100, investment=50 → ROI=2.0
2. 빈 로그 → tradeCount=0
3. toStatusCode 형식 확인

---

## C. 동물 농장 완전체 (10가지)

### C-01. 자동 사육장 설계

**파일**: `gather/Animal/PenDesigner.java` (신규)

**목표**:
- 동물 종류별 사육장 자동 설계
- `designPen(String animalType, int capacity)` → PenBlueprint
- 소: `COW_SPACE = 4` 블록/마리, 닭: `CHICKEN_SPACE = 2`, 양: `SHEEP_SPACE = 3`
- 울타리+게이트+물/먹이통

**추가 클래스/메서드**:
```
static final int COW_SPACE = 4
static final int CHICKEN_SPACE = 2
static final int SHEEP_SPACE = 3
record PenBlueprint(int width, int depth, List<BlockPlacement> blocks)
PenBlueprint designPen(String animalType, int capacity) → PenBlueprint
int getSpacePerAnimal(String animalType) → int
```

**테스트** (`gather/Animal/PenDesignerTest.java`):
1. cow, capacity=5 → area ≥ 20 (5*4)
2. chicken, capacity=10 → area ≥ 20
3. 울타리 블록 포함 확인

---

### C-02. 번식 최적화 엔진

**파일**: `gather/Animal/BreedingOptimizer.java` (신규)

**목표**:
- 최적 번식 시점/쌍 결정
- `shouldBreed(String animalType, int currentCount, int targetCount)` → boolean
- `BREED_COOLDOWN = 6000` 틱 (5분), 목표 미달 시만 번식
- `selectPair(List<String> animals)` → 번식 쌍

**추가 클래스/메서드**:
```
static final long BREED_COOLDOWN = 6000L
boolean shouldBreed(String animalType, int currentCount, int targetCount) → boolean
Optional<List<String>> selectPair(List<String> animals) → Optional  // 2마리 선택
boolean isCooldownOver(long lastBreedTick, long currentTick) → boolean
```

**테스트** (`gather/Animal/BreedingOptimizerTest.java`):
1. current=3, target=5 → shouldBreed=true
2. current=5, target=5 → false
3. cooldown 미경과 → isCooldownOver=false

---

### C-03. 동물 건강 시스템

**파일**: `gather/Animal/AnimalHealthSystem.java` (신규)

**목표**:
- 동물 건강 상태 추적
- `recordHealth(String animalId, double health)` → 건강 기록
- `getHealthStatus(String animalId)` → "healthy"/"sick"/"critical"
- `SICK_THRESHOLD = 0.5`, `CRITICAL_THRESHOLD = 0.2`

**추가 클래스/메서드**:
```
static final double SICK_THRESHOLD = 0.5
static final double CRITICAL_THRESHOLD = 0.2
Map<String, Double> healthRecords
void recordHealth(String animalId, double health)
String getHealthStatus(String animalId) → String
List<String> getSickAnimals() → List
```

**테스트** (`gather/Animal/AnimalHealthSystemTest.java`):
1. health=0.8 → "healthy"
2. health=0.3 → "sick"
3. health=0.1 → "critical"

---

### C-04. 동물 생산물 자동 수확

**파일**: `gather/Animal/AnimalProductHarvester.java` (신규)

**목표**:
- 양모/우유/달걀 자동 수확 스케줄
- `shouldHarvest(String productType, long lastHarvestTick, long currentTick)` → boolean
- 양모: `WOOL_INTERVAL = 12000`, 우유: `MILK_INTERVAL = 6000`, 달걀: 자동
- status code: `"animal:harvest:product=<type>:count=<n>"`

**추가 클래스/메서드**:
```
static final long WOOL_INTERVAL = 12000L
static final long MILK_INTERVAL = 6000L
boolean shouldHarvest(String productType, long lastHarvestTick, long currentTick) → boolean
long getInterval(String productType) → long
String emitHarvestCode(String productType, int count) → String
```

**테스트** (`gather/Animal/AnimalProductHarvesterTest.java`):
1. wool, elapsed=13000 → true
2. milk, elapsed=3000 → false
3. emitHarvestCode 형식 확인

---

### C-05. 동물 세대 관리

**파일**: `gather/Animal/GenerationTracker.java` (신규)

**목표**:
- 동물 세대(generation) 추적
- `recordBirth(String animalId, String parent1Id, String parent2Id)` → 세대 등록
- `getGeneration(String animalId)` → int (세대 번호)
- 초기 동물 = 세대 0, 자식 = max(부모 세대) + 1

**추가 클래스/메서드**:
```
Map<String, Integer> generations
void recordBirth(String animalId, String parent1Id, String parent2Id)
int getGeneration(String animalId) → int
void registerOriginal(String animalId)  // 세대 0
```

**테스트** (`gather/Animal/GenerationTrackerTest.java`):
1. original → generation=0
2. parent(gen0)+parent(gen0) → child=gen1
3. parent(gen1)+parent(gen2) → child=gen3

---

### C-06. 동물 교역

**파일**: `gather/Animal/AnimalTrader.java` (신규)

**목표**:
- 동물 거래 가치 평가
- `appraise(String animalType, int generation, String healthStatus)` → int (에메랄드 가치)
- 건강+낮은 세대 → 고가, 아픈+높은 세대 → 저가
- `BASE_VALUES = {"cow":5, "sheep":3, "chicken":1, "pig":4}`

**추가 클래스/메서드**:
```
static final Map<String, Integer> BASE_VALUES
int appraise(String animalType, int generation, String healthStatus) → int
double getHealthModifier(String status) → double  // healthy=1.0, sick=0.5, critical=0.2
double getGenerationModifier(int generation) → double  // gen0=1.2, gen1+=1.0-gen*0.05
```

**테스트** (`gather/Animal/AnimalTraderTest.java`):
1. cow, gen0, healthy → 5*1.2*1.0=6
2. sheep, gen2, sick → 3*0.9*0.5≈1 (반올림)
3. chicken, gen0, healthy → 1*1.2=1 (최소 1)

---

### C-07. 동물 다양성 관리

**파일**: `gather/Animal/DiversityManager.java` (신규)

**목표**:
- 동물 종류 다양성 유지
- `evaluateDiversity(Map<String, Integer> animalCounts)` → double (0.0~1.0, 균등할수록 높음)
- `suggestAction(Map<String, Integer> counts)` → "breed_<type>" 또는 "trade_<type>"
- `DIVERSITY_TARGET = 0.7`

**추가 클래스/메서드**:
```
static final double DIVERSITY_TARGET = 0.7
double evaluateDiversity(Map<String, Integer> counts) → double
String suggestAction(Map<String, Integer> counts) → String
String findMostNeeded(Map<String, Integer> counts) → String
```

**테스트** (`gather/Animal/DiversityManagerTest.java`):
1. cow=5,sheep=5,chicken=5 → 높은 다양성
2. cow=20,sheep=0 → 낮은 다양성
3. suggestAction → "breed_sheep" (부족한 종)

---

### C-08. 동물 보호 시스템

**파일**: `gather/Animal/AnimalProtectionSystem.java` (신규)

**목표**:
- 동물이 외부 위협(몹/낙하)으로부터 보호
- `detectThreat(String penId, int nearbyMobCount)` → boolean
- 위협 시 → 게이트 닫기 + 경보
- `MOB_THREAT_DISTANCE = 10`

**추가 클래스/메서드**:
```
static final int MOB_THREAT_DISTANCE = 10
boolean detectThreat(int nearbyMobCount, double nearestMobDistance) → boolean
String emitProtectionCode(String penId, String threatType) → String
boolean shouldLockGate(boolean threatDetected) → boolean
```

**테스트** (`gather/Animal/AnimalProtectionSystemTest.java`):
1. mobCount=2, distance=8 → threat=true
2. mobCount=0 → threat=false
3. threat=true → shouldLockGate=true

---

### C-09. 동물 통계 대시보드

**파일**: `gather/Animal/AnimalStatsDashboard.java` (신규)

**목표**:
- 동물 농장 종합 통계
- `getStats(Map<String, Integer> animals, Map<String, Integer> products)` → AnimalStats
- 총 동물 수, 종별 비율, 생산물 수량
- status code: `"animal:stats:total=<n>:products=<p>"`

**추가 클래스/메서드**:
```
record AnimalStats(int totalAnimals, Map<String, Double> distribution, int totalProducts)
AnimalStats getStats(Map<String, Integer> animals, Map<String, Integer> products) → AnimalStats
String toStatusCode(AnimalStats stats) → String
```

**테스트** (`gather/Animal/AnimalStatsDashboardTest.java`):
1. cow=5, sheep=5 → total=10, cow비율=0.5
2. 빈 맵 → total=0
3. toStatusCode 형식 확인

---

### C-10. 동물 축제

**파일**: `gather/Animal/AnimalFestival.java` (신규)

**목표**:
- 동물 관련 마일스톤 축하
- `checkFestival(int totalAnimals, int totalProducts)` → Optional<String>
- 동물 50마리 → "herd_milestone", 생산물 100개 → "production_milestone"
- status code: `"animal:festival:type=<type>:count=<n>"`

**추가 클래스/메서드**:
```
static final int HERD_MILESTONE = 50
static final int PRODUCTION_MILESTONE = 100
Optional<String> checkFestival(int totalAnimals, int totalProducts) → Optional
String emitFestivalCode(String type, int count) → String
```

**테스트** (`gather/Animal/AnimalFestivalTest.java`):
1. 50마리 → "herd_milestone"
2. 100 생산물 → "production_milestone"
3. 둘 다 미달 → Optional.empty()

---

## D. 생존 자동화 (10가지)

### D-01. 식량 자급 시스템

**파일**: `gather/Utility/FoodSelfSufficiency.java` (신규)

**목표**:
- 식량 수급 균형 관리
- `evaluateSupply(int foodCount, int dailyConsumption)` → int (남은 일수)
- `CRITICAL_DAYS = 1`, `WARNING_DAYS = 3`
- 부족 시 자동 식량 수집 태스크 생성

**추가 클래스/메서드**:
```
static final int CRITICAL_DAYS = 1
static final int WARNING_DAYS = 3
int evaluateSupply(int foodCount, int dailyConsumption) → int  // 남은 일수
String getSupplyStatus(int daysLeft) → String  // "critical"/"warning"/"stable"
boolean needsEmergencyGathering(int daysLeft) → boolean
```

**테스트** (`gather/Utility/FoodSelfSufficiencyTest.java`):
1. food=10, daily=5 → 2일
2. daysLeft=1 → "critical"
3. daysLeft=0 → needsEmergencyGathering=true

---

### D-02. 장비 자동 수리/교체

**파일**: `gather/Utility/EquipmentManager.java` (신규)

**목표**:
- 장비 내구도 추적 + 교체 판단
- `checkEquipment(String itemId, int durability, int maxDurability)` → EquipmentStatus
- `REPLACE_THRESHOLD = 0.1` (10% 이하 → 교체)
- `REPAIR_THRESHOLD = 0.3` (30% 이하 → 수리)

**추가 클래스/메서드**:
```
static final double REPLACE_THRESHOLD = 0.1
static final double REPAIR_THRESHOLD = 0.3
enum EquipmentStatus { OK, REPAIR, REPLACE }
EquipmentStatus checkEquipment(int durability, int maxDurability) → EquipmentStatus
String emitEquipmentCode(String itemId, EquipmentStatus status) → String
```

**테스트** (`gather/Utility/EquipmentManagerTest.java`):
1. durability=5/100 → REPLACE
2. durability=25/100 → REPAIR
3. durability=80/100 → OK

---

### D-03. 체력 자동 회복 루틴

**파일**: `gather/Utility/HealthRecoveryRoutine.java` (신규)

**목표**:
- 체력 기준 자동 회복 행동
- `getRecoveryAction(double hpRatio, List<String> inventory)` → Optional<String>
- HP < 0.3 → 황금사과/포션, HP < 0.7 → 일반 음식
- 아이템 없으면 → "rest" (대기)

**추가 클래스/메서드**:
```
static final double CRITICAL_HP = 0.3
static final double LOW_HP = 0.7
Optional<String> getRecoveryAction(double hpRatio, List<String> inventory) → Optional
String selectBestFood(List<String> inventory, double hpRatio) → String
```

**테스트** (`gather/Utility/HealthRecoveryRoutineTest.java`):
1. hp=0.2, ["golden_apple"] → "golden_apple"
2. hp=0.5, ["bread"] → "bread"
3. hp=0.9 → Optional.empty()

---

### D-04. 위험 시 자동 대피

**파일**: `gather/Utility/AutoEvacuation.java` (신규)

**목표**:
- 위험 상황 자동 대피
- `shouldEvacuate(double hpRatio, int nearbyMobCount, boolean isNight)` → boolean
- HP < `EVAC_HP = 0.15` 또는 몹 5마리 이상 → 대피
- 대피 목표: 마지막 안전 지점 (집/거점)

**추가 클래스/메서드**:
```
static final double EVAC_HP = 0.15
static final int EVAC_MOB_COUNT = 5
boolean shouldEvacuate(double hpRatio, int mobCount, boolean isNight) → boolean
void setHomeBas(BlockPos home)
Optional<BlockPos> getEvacuationTarget() → Optional
```

**테스트** (`gather/Utility/AutoEvacuationTest.java`):
1. hp=0.1 → shouldEvacuate=true
2. mobCount=6 → true
3. hp=0.8, mobCount=1 → false

---

### D-05. 야간 자동 루틴

**파일**: `gather/Utility/NightRoutine.java` (신규)

**목표**:
- 야간 자동 행동 (귀가→수면→아침 출발)
- `shouldReturnHome(long timeOfDay)` → boolean (해질녘 시작)
- `RETURN_TIME = 12000` (해질녘), `SLEEP_TIME = 13000`
- status code: `"routine:night:action=<return_home|sleep|wake_up>"`

**추가 클래스/메서드**:
```
static final long RETURN_TIME = 12000L
static final long SLEEP_TIME = 13000L
static final long WAKE_TIME = 0L
boolean shouldReturnHome(long timeOfDay) → boolean
String getCurrentAction(long timeOfDay) → String
```

**테스트** (`gather/Utility/NightRoutineTest.java`):
1. time=12500 → shouldReturn=true
2. time=6000 → false
3. time=13500 → getCurrentAction="sleep"

---

### D-06. 물약 자동 제조

**파일**: `gather/Utility/PotionAutoBrewer.java` (신규)

**목표**:
- 상황에 따라 필요한 물약 자동 제조
- `suggestPotion(String situation)` → String (포션 유형)
- "combat" → "strength", "mining" → "night_vision", "travel" → "swiftness"
- 재료 확인: `hasIngredients(String potionType, Map<String, Integer> inventory)` → boolean

**추가 클래스/메서드**:
```
Map<String, List<String>> POTION_RECIPES  // potion→재료 리스트
String suggestPotion(String situation) → String
boolean hasIngredients(String potionType, Map<String, Integer> inventory) → boolean
List<String> getRequiredIngredients(String potionType) → List
```

**테스트** (`gather/Utility/PotionAutoBrewerTest.java`):
1. "combat" → "strength"
2. hasIngredients with all items → true
3. 재료 부족 → false

---

### D-07. 경험치 효율 관리

**파일**: `gather/Utility/XpEfficiencyManager.java` (신규)

**목표**:
- 경험치 획득 효율 추적 및 최적화
- `recordXp(int amount, String source, long tick)` → 기록
- `getBestSource()` → 시간당 경험치 최고 소스
- `getXpPerMinute(String source)` → double

**추가 클래스/메서드**:
```
record XpRecord(int amount, String source, long tick)
List<XpRecord> records
void recordXp(int amount, String source, long tick)
Optional<String> getBestSource() → Optional
double getXpPerMinute(String source) → double
```

**테스트** (`gather/Utility/XpEfficiencyManagerTest.java`):
1. "mining" 100xp/1200틱, "combat" 50xp/1200틱 → bestSource="mining"
2. 빈 기록 → Optional.empty()
3. getXpPerMinute 계산 정확

---

### D-08. 자원 순환 경제

**파일**: `gather/Utility/ResourceCycleManager.java` (신규)

**목표**:
- 생산→소비→재생산 순환 관리
- `trackCycle(String resourceId, int produced, int consumed)` → CycleBalance
- 소비 > 생산 → "deficit", 생산 > 소비 → "surplus"
- status code: `"economy:cycle:resource=<id>:balance=<surplus|deficit|balanced>"`

**추가 클래스/메서드**:
```
record CycleBalance(String resourceId, int produced, int consumed, String status)
CycleBalance trackCycle(String resourceId, int produced, int consumed) → CycleBalance
boolean isSustainable(CycleBalance balance) → boolean  // surplus or balanced
String emitCycleCode(CycleBalance balance) → String
```

**테스트** (`gather/Utility/ResourceCycleManagerTest.java`):
1. produced=10, consumed=5 → "surplus"
2. produced=5, consumed=10 → "deficit"
3. isSustainable("surplus") → true

---

### D-09. 긴급 생존 키트 유지

**파일**: `gather/Utility/EmergencyKit.java` (신규)

**목표**:
- 긴급 생존 키트 최소 보유량 유지
- `checkKit(Map<String, Integer> inventory)` → List<String> (부족 아이템)
- 키트: food≥5, torch≥10, pickaxe≥1, sword≥1, golden_apple≥1
- status code: `"survival:kit:missing=<items>"`

**추가 클래스/메서드**:
```
static final Map<String, Integer> KIT_REQUIREMENTS = Map.of(
    "food", 5, "torch", 10, "pickaxe", 1, "sword", 1, "golden_apple", 1)
List<String> checkKit(Map<String, Integer> inventory) → List<String>
boolean isKitComplete(Map<String, Integer> inventory) → boolean
String emitKitCode(List<String> missing) → String
```

**테스트** (`gather/Utility/EmergencyKitTest.java`):
1. 모두 보유 → 빈 리스트
2. torch=3 → ["torch"] 포함
3. 여러 부족 → 모두 리스트에 포함

---

### D-10. 자급자족 상태 보고

**파일**: `gather/Utility/SelfSufficiencyReport.java` (신규)

**목표**:
- 전체 자급자족 상태 종합 보고
- `generateReport(FoodStatus food, EquipmentStatus equip, ResourceBalance resource)` → SurvivalReport
- 종합 점수: 0~100, 각 항목 가중치 (food=40%, equip=30%, resource=30%)
- status code: `"survival:report:score=<n>:food=<f>:equip=<e>:resource=<r>"`

**추가 클래스/메서드**:
```
static final double FOOD_WEIGHT = 0.4
static final double EQUIP_WEIGHT = 0.3
static final double RESOURCE_WEIGHT = 0.3
record SurvivalReport(int overallScore, int foodScore, int equipScore, int resourceScore)
SurvivalReport generateReport(int foodScore, int equipScore, int resourceScore) → SurvivalReport
String toStatusCode(SurvivalReport report) → String
```

**테스트** (`gather/Utility/SelfSufficiencyReportTest.java`):
1. food=80, equip=60, resource=70 → overall=71
2. 모두 0 → overall=0
3. toStatusCode 형식 확인

---

## 공통 규칙 재확인

1. **status code만**: 컨트롤러에서 자연어 문자열 직접 삽입 금지. 모든 상태 전달은 `controller:category:detail` 형식 status code
2. **RegistryLexicon**: synonym→canonical ID 매핑만 담당. 비즈니스 로직 없음
3. **하드코딩 금지**: 모든 임계값은 `static final` 상수 선언
4. **테스트**: 각 작업당 최소 2-3개. 순수 단위 테스트 우선 (Minecraft 서버 mock 없이 작동하는 테스트)
5. **빌드**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 작업 완료 체크리스트

- [ ] A-01. 자동 밭 확장
- [ ] A-02. 작물 순환 스케줄러
- [ ] A-03. 계절 시뮬레이션
- [ ] A-04. 관개 시스템
- [ ] A-05. 밭 보호 (울타리)
- [ ] A-06. 수확 예측 달력
- [ ] A-07. 씨앗 은행
- [ ] A-08. 비료 자동화
- [ ] A-09. 다층 농장
- [ ] A-10. 농장 효율 대시보드
- [ ] A-11. 농장 AI (최적 작물 선택)
- [ ] A-12. 농장 긴급 대응
- [ ] A-13. 농장 확장 계획
- [ ] A-14. 농장 휴경
- [ ] A-15. 농장 수확제
- [ ] B-01. 시장 분석 (가격 트렌드)
- [ ] B-02. 투기 거래 (가격 상승 예측)
- [ ] B-03. 거래 네트워크
- [ ] B-04. 거래 자동화 루프
- [ ] B-05. 거래 리스크 관리
- [ ] B-06. 거래 포트폴리오
- [ ] B-07. 거래 목표 자동 조정
- [ ] B-08. 거래 경쟁 분석
- [ ] B-09. 독점 아이템 확보
- [ ] B-10. 거래 외교 (상인 관계)
- [ ] B-11. 거래 보험
- [ ] B-12. 거래 알림 시스템
- [ ] B-13. 거래 로그 분석
- [ ] B-14. 거래 전략 자동 변경
- [ ] B-15. 거래 수익 보고서
- [ ] C-01. 자동 사육장 설계
- [ ] C-02. 번식 최적화 엔진
- [ ] C-03. 동물 건강 시스템
- [ ] C-04. 동물 생산물 자동 수확
- [ ] C-05. 동물 세대 관리
- [ ] C-06. 동물 교역
- [ ] C-07. 동물 다양성 관리
- [ ] C-08. 동물 보호 시스템
- [ ] C-09. 동물 통계 대시보드
- [ ] C-10. 동물 축제
- [ ] D-01. 식량 자급 시스템
- [ ] D-02. 장비 자동 수리/교체
- [ ] D-03. 체력 자동 회복 루틴
- [ ] D-04. 위험 시 자동 대피
- [ ] D-05. 야간 자동 루틴
- [ ] D-06. 물약 자동 제조
- [ ] D-07. 경험치 효율 관리
- [ ] D-08. 자원 순환 경제
- [ ] D-09. 긴급 생존 키트 유지
- [ ] D-10. 자급자족 상태 보고
- [ ] 모든 50개 작업이 위 명세대로 구현됨
- [ ] 각 작업당 최소 2-3개 테스트 케이스 통과
- [ ] `./gradlew test` 전체 통과
- [ ] `coordination/STATE.md` Phase 48 열 업데이트

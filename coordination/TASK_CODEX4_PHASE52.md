# TASK_CODEX4_PHASE52 — 대형 지시서 (50개 작업)

> **소유권**: `gather/Farming*`, `gather/Animal*`, `gather/Trade*`, `gather/Utility*`
> **금지**: 자연어 문자열 직접 삽입 금지(status code만), NLU 황금 테스트셋 추가 없음, 절대 하드코딩 금지
> **빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
> **절대 하드코딩 금지** — 임계값/상수는 `static final` 상수로 선언
> **각 기능은 테스트 코드로 검증** (최소 2-3개 테스트 케이스)

---

## 최종 목표

Phase 48에서 기초를 잡은 농업/거래/동물/유틸 시스템을 **경제 순환 + 식량 안보로 고도화**:
- **경제 순환 시스템**: 생산→가공→거래→장비 순환 자동화
- **식량 안보**: 비상 식량, 다양화, 영양 관리
- **동물 농장 고급**: 품종 관리, 자동 도축, 생산물 가공
- **유틸 고도화**: 야간 자동화, 긴급 대응, 자급자족 보고

---

## A. 경제 순환 시스템 (13개)

### A-01. 생산→거래 파이프라인

**파일**: `gather/Trade/ProductionTradePipeline.java` (신규)

**목표**:
- 생산물(농작물/광물)을 거래 아이템으로 자동 변환
- `planPipeline(List<String> products)` → List<TradeConversion>
- wheat → bread → emerald 체인

**추가 클래스/메서드**:
```
record TradeConversion(String input, String output, String method)  // method: "craft"/"smelt"/"trade"
List<TradeConversion> planPipeline(List<String> products, List<String> availableTrades) → List
String emitCode(TradeConversion conversion) → String
```

**테스트** (`gather/Trade/ProductionTradePipelineTest.java`):
1. ["wheat"] + bread_trade → wheat→bread→emerald
2. 거래 불가 아이템 → 빈 리스트
3. 여러 생산물 → 최적 파이프라인

---

### A-02. 거래 이익 계산기

**파일**: `gather/Trade/TradeProfitCalculator.java` (신규)

**목표**:
- 거래 이익률 계산 (투입 비용 vs 산출 가치)
- `calculateProfit(String input, int inputCount, String output, int outputCount)` → double

**추가 클래스/메서드**:
```
static final Map<String, Double> ITEM_VALUES = Map.of("emerald", 10.0, "diamond", 8.0, "iron_ingot", 1.0, "wheat", 0.5)
double calculateProfit(String input, int inputCount, String output, int outputCount) → double
double getItemValue(String item) → double
String emitCode(String trade, double profit) → String
```

**테스트** (`gather/Trade/TradeProfitCalculatorTest.java`):
1. 32 wheat → 1 emerald → 이익률 계산
2. 1 diamond → 1 emerald → 손해
3. 알 수 없는 아이템 → 기본 가치 1.0

---

### A-03. 거래 네트워크 매핑

**파일**: `gather/Trade/TradeNetworkMapper.java` (신규)

**목표**:
- 발견한 주민들의 거래 목록 기록
- `registerVillager(String villagerId, List<TradeOffer> trades)`
- `findBestTrade(String targetItem)` → Optional<TradeRoute>

**추가 클래스/메서드**:
```
record TradeOffer(String input, int inputCount, String output, int outputCount)
record TradeRoute(String villagerId, TradeOffer offer, double profitRatio)
void registerVillager(String id, List<TradeOffer> trades)
Optional<TradeRoute> findBestTrade(String targetItem) → Optional
List<TradeRoute> getAllRoutes() → List
```

**테스트** (`gather/Trade/TradeNetworkMapperTest.java`):
1. 2명 주민 등록 → findBestTrade → 이익 높은 것
2. 미등록 아이템 → Optional.empty()
3. getAllRoutes → 전체 목록

---

### A-04. 투자 포트폴리오

**파일**: `gather/Trade/InvestmentPortfolio.java` (신규)

**목표**:
- 에메랄드 투자 전략 (장비/재료/비축 비율)
- `allocate(int totalEmeralds)` → InvestmentPlan

**추가 클래스/메서드**:
```
static final double EQUIPMENT_RATIO = 0.3
static final double MATERIAL_RATIO = 0.4
static final double RESERVE_RATIO = 0.3
record InvestmentPlan(int equipment, int materials, int reserve)
InvestmentPlan allocate(int totalEmeralds) → InvestmentPlan
String emitCode(InvestmentPlan plan) → String
```

**테스트** (`gather/Trade/InvestmentPortfolioTest.java`):
1. 100 에메랄드 → 30/40/30
2. 0 에메랄드 → 0/0/0
3. 1 에메랄드 → 합계 1

---

### A-05. 거래 리스크 관리

**파일**: `gather/Trade/TradeRiskManager.java` (신규)

**목표**:
- 거래 전 리스크 평가 (재고 부족/가격 변동/거리)
- `assessRisk(TradeRoute route, int currentStock)` → RiskLevel

**추가 클래스/메서드**:
```
enum RiskLevel { LOW, MEDIUM, HIGH }
static final int LOW_STOCK_THRESHOLD = 5
RiskLevel assessRisk(int inputRequired, int currentStock, double distance) → RiskLevel
boolean shouldTrade(RiskLevel risk) → boolean  // HIGH면 false
```

**테스트** (`gather/Trade/TradeRiskManagerTest.java`):
1. stock=100, distance=10 → LOW
2. stock=3, distance=100 → HIGH
3. shouldTrade(HIGH) → false

---

### A-06. 거래 히스토리 기록

**파일**: `gather/Trade/TradeHistoryRecorder.java` (신규)

**목표**:
- 거래 기록 저장 (NBT 직렬화)
- 최근 100건 유지

**추가 클래스/메서드**:
```
static final int MAX_HISTORY = 100
record TradeRecord(String villagerId, String input, int inputCount, String output, int outputCount, long tick)
void record(TradeRecord entry)
List<TradeRecord> getHistory() → List
double getTotalProfit() → double
```

**테스트** (`gather/Trade/TradeHistoryRecorderTest.java`):
1. 기록 추가 → history 포함
2. 101건 → 100건 유지
3. getTotalProfit 계산

---

### A-07. 자동 거래 실행기

**파일**: `gather/Trade/AutoTradeExecutor.java` (신규)

**목표**:
- 수익성 높은 거래 자동 실행
- `PROFIT_THRESHOLD = 1.5` (50% 이상 이익)
- `evaluate(List<TradeRoute> routes, Map<String, Integer> inventory)` → List<TradeRoute>

**추가 클래스/메서드**:
```
static final double PROFIT_THRESHOLD = 1.5
List<TradeRoute> evaluate(List<TradeRoute> routes, Map<String, Integer> inventory) → List
boolean isProfitable(TradeRoute route) → boolean
```

**테스트** (`gather/Trade/AutoTradeExecutorTest.java`):
1. profit=2.0 → 실행 대상
2. profit=1.2 → 제외
3. 재고 부족 → 제외

---

### A-08. 순환 경제 보고서

**파일**: `gather/Trade/EconomyReportGenerator.java` (신규)

**목표**:
- 생산→소비→거래 순환 경제 보고서 생성
- `generate(TradeHistory history, FarmingStats farming)` → EconomyReport

**추가 클래스/메서드**:
```
record EconomyReport(double totalProduction, double totalConsumption, double totalTrade, double netWorth)
EconomyReport generate(double production, double consumption, double trade) → EconomyReport
String toStatusCode(EconomyReport report) → String
```

**테스트** (`gather/Trade/EconomyReportGeneratorTest.java`):
1. production=100, consumption=30, trade=50 → netWorth 계산
2. 빈 데이터 → 기본 보고서
3. toStatusCode 형식 확인

---

### A-09. 에메랄드 수입원 다각화

**파일**: `gather/Trade/IncomeDiv ersifier.java` (신규)

**목표**:
- 여러 수입원(농업/채굴/전투 전리품) 균형 관리
- `analyzeDiversity(Map<String, Double> incomeSources)` → DiversityReport

**추가 클래스/메서드**:
```
record DiversityReport(double diversityIndex, String dominantSource, List<String> underutilized)
DiversityReport analyzeDiversity(Map<String, Double> incomeSources) → DiversityReport
boolean isWellDiversified(double diversityIndex) → boolean  // > 0.5
```

**테스트** (`gather/Trade/IncomeDiversifierTest.java`):
1. 3개 균등 → 높은 다양성
2. 1개 독점 → 낮은 다양성
3. isWellDiversified 판단

---

### A-10. 거래 가격 트렌드 추적

**파일**: `gather/Trade/PriceTrendTracker.java` (신규)

**목표**:
- 거래 가격 변동 추적 (주민 레벨업/수요 변화)
- `recordPrice(String item, double price, long tick)`
- `getTrend(String item)` → "rising"/"falling"/"stable"

**추가 클래스/메서드**:
```
record PricePoint(double price, long tick)
void recordPrice(String item, double price, long tick)
String getTrend(String item) → String
double getLatestPrice(String item) → double
```

**테스트** (`gather/Trade/PriceTrendTrackerTest.java`):
1. 가격 상승 3회 → "rising"
2. 가격 일정 → "stable"
3. 기록 없음 → "unknown"

---

### A-11. 잉여 재고 자동 판매

**파일**: `gather/Trade/SurplusAutoSeller.java` (신규)

**목표**:
- 특정 아이템 재고가 임계값 초과 시 자동 판매 제안
- `SURPLUS_THRESHOLD`: 아이템별 최대 보유량
- `checkSurplus(Map<String, Integer> inventory)` → List<SurplusItem>

**추가 클래스/메서드**:
```
static final Map<String, Integer> SURPLUS_THRESHOLDS = Map.of("wheat", 128, "cobblestone", 256, "iron_ingot", 64)
record SurplusItem(String item, int surplus, int threshold)
List<SurplusItem> checkSurplus(Map<String, Integer> inventory) → List
```

**테스트** (`gather/Trade/SurplusAutoSellerTest.java`):
1. wheat=200 → surplus=72
2. wheat=100 → 빈 리스트
3. cobblestone=300 → surplus=44

---

### A-12. 거래 효율 평가

**파일**: `gather/Trade/TradeEfficiencyEvaluator.java` (신규)

**목표**:
- 거래 효율 (시간 대비 이익) 평가
- `evaluate(double profit, long travelTicks, long tradeTicks)` → double

**추가 클래스/메서드**:
```
double evaluate(double profit, long totalTicks) → double  // profit / totalTicks
String emitCode(String villagerId, double efficiency) → String
```

**테스트** (`gather/Trade/TradeEfficiencyEvaluatorTest.java`):
1. profit=10, ticks=100 → 0.1
2. profit=0 → 0.0
3. emitCode 형식 확인

---

### A-13. 거래 목표 설정

**파일**: `gather/Trade/TradeGoalSetter.java` (신규)

**목표**:
- 거래 목표 (에메랄드 N개/특정 장비 구매) 설정 및 추적
- `setGoal(String goalType, String target, int amount)`

**추가 클래스/메서드**:
```
record TradeGoal(String goalType, String target, int targetAmount, int current)
void setGoal(TradeGoal goal)
boolean updateProgress(String target, int amount) → boolean  // 완료 시 true
String emitCode(TradeGoal goal) → String
```

**테스트** (`gather/Trade/TradeGoalSetterTest.java`):
1. goal=emerald 100, update 50 → 50%
2. update 50 → 완료
3. emitCode 형식 확인

---

## B. 식량 안보 시스템 (12개)

### B-01. 비상 식량 비축

**파일**: `gather/Farming/EmergencyFoodReserve.java` (신규)

**목표**:
- 최소 식량 비축량 유지 (`MIN_FOOD_RESERVE = 32`)
- 비축량 미달 → 자동 수확/제작 트리거

**추가 클래스/메서드**:
```
static final int MIN_FOOD_RESERVE = 32
boolean isLow(int currentFood) → boolean
int getDeficit(int currentFood) → int
String emitCode(int deficit) → String  // "food:reserve_low:deficit=<n>"
```

**테스트** (`gather/Farming/EmergencyFoodReserveTest.java`):
1. currentFood=20 → isLow=true, deficit=12
2. currentFood=50 → isLow=false
3. emitCode 형식 확인

---

### B-02. 식량 다양성 관리

**파일**: `gather/Farming/FoodDiversityManager.java` (신규)

**목표**:
- 다양한 종류의 음식 보유 관리 (빵/고기/과일)
- `DIVERSITY_TARGET = 3` 종류 이상

**추가 클래스/메서드**:
```
static final int DIVERSITY_TARGET = 3
int countFoodTypes(List<String> foodItems) → int
boolean isDiverse(List<String> foodItems) → boolean
List<String> suggestMissing(List<String> current, List<String> allFoodTypes) → List
```

**테스트** (`gather/Farming/FoodDiversityManagerTest.java`):
1. [bread, steak, apple] → diverse=true
2. [bread] → diverse=false
3. suggestMissing → 부족한 종류

---

### B-03. 영양가 기반 음식 우선순위

**파일**: `gather/Farming/FoodNutritionRanker.java` (신규)

**목표**:
- 음식별 포만도/회복량 기반 우선순위
- `rank(List<String> foodItems)` → 정렬된 리스트

**추가 클래스/메서드**:
```
static final Map<String, Integer> FOOD_VALUES = Map.of("golden_apple", 10, "steak", 8, "bread", 5, "apple", 4, "cookie", 2)
List<String> rank(List<String> foodItems) → List<String>
int getFoodValue(String food) → int
```

**테스트** (`gather/Farming/FoodNutritionRankerTest.java`):
1. [bread, steak, apple] → [steak, bread, apple]
2. 알 수 없는 음식 → 기본값 1
3. 빈 리스트 → 빈 리스트

---

### B-04. 자동 요리 시스템

**파일**: `gather/Farming/AutoCookingController.java` (신규)

**목표**:
- 재료 보유 시 자동 요리 (밀→빵, 고기→구운고기)
- `planCooking(Map<String, Integer> inventory)` → List<CookingRecipe>

**추가 클래스/메서드**:
```
record CookingRecipe(String input, int inputCount, String output, String method)  // "craft"/"smelt"
List<CookingRecipe> planCooking(Map<String, Integer> inventory) → List
boolean canCook(String recipe, Map<String, Integer> inventory) → boolean
```

**테스트** (`gather/Farming/AutoCookingControllerTest.java`):
1. wheat=3 → bread 1개 제작 가능
2. raw_beef=5 → cooked_beef 5개 제련
3. 재료 없음 → 빈 리스트

---

### B-05. 식량 소비 예측

**파일**: `gather/Farming/FoodConsumptionPredictor.java` (신규)

**목표**:
- 현재 소비 패턴 기반 식량 고갈 시점 예측
- `predict(int currentFood, double consumptionRate)` → long (남은 틱)

**추가 클래스/메서드**:
```
long predict(int currentFood, double consumptionPerTick) → long
String emitCode(long remainingTicks) → String  // "food:forecast:remaining_minutes=<n>"
boolean isUrgent(long remainingTicks) → boolean  // < 6000틱(5분)
```

**테스트** (`gather/Farming/FoodConsumptionPredictorTest.java`):
1. food=32, rate=0.01 → 3200틱
2. rate=0 → Long.MAX_VALUE
3. isUrgent(3000) → true

---

### B-06. 식량 공급 체인 관리

**파일**: `gather/Farming/FoodSupplyChain.java` (신규)

**목표**:
- 씨앗→작물→수확→요리 전체 체인 상태 추적
- `getChainStatus()` → SupplyChainReport

**추가 클래스/메서드**:
```
record SupplyChainReport(int seeds, int crops, int rawFood, int cookedFood, String bottleneck)
SupplyChainReport getChainStatus(int seeds, int growingCrops, int rawFood, int cookedFood) → SupplyChainReport
String identifyBottleneck(SupplyChainReport report) → String
```

**테스트** (`gather/Farming/FoodSupplyChainTest.java`):
1. seeds=0 → bottleneck="seeds"
2. 모든 단계 충분 → bottleneck="none"
3. rawFood 많고 cookedFood 적음 → bottleneck="cooking"

---

### B-07. 식량 안보 보고

**파일**: `gather/Farming/FoodSecurityReporter.java` (신규)

**목표**:
- 종합 식량 안보 보고서 생성
- `"food:security:level=<safe/warning/critical>:reserve=<n>:diversity=<n>"`

**추가 클래스/메서드**:
```
enum SecurityLevel { SAFE, WARNING, CRITICAL }
SecurityLevel assess(int reserve, int diversity, long forecast) → SecurityLevel
String emitCode(SecurityLevel level, int reserve, int diversity) → String
```

**테스트** (`gather/Farming/FoodSecurityReporterTest.java`):
1. reserve=50, diversity=3 → SAFE
2. reserve=10, diversity=1 → CRITICAL
3. emitCode 형식 확인

---

### B-08. 밭 보호 시스템

**파일**: `gather/Farming/CropProtectionManager.java` (신규)

**목표**:
- 밭 주변 횃불(몹 스폰 방지), 울타리(동물 침입 방지)
- `planProtection(BlockPos fieldCenter, int fieldSize)` → List<BlockPlacement>

**추가 클래스/메서드**:
```
static final int TORCH_SPACING = 6
static final int FENCE_OFFSET = 1
List<String> planProtection(int fieldWidth, int fieldDepth) → List<String>
boolean needsTorches(int fieldSize) → boolean
```

**테스트** (`gather/Farming/CropProtectionManagerTest.java`):
1. 9x9 밭 → 횃불 + 울타리 계획
2. 3x3 밭 → 울타리만
3. needsTorches(9) → true

---

### B-09. 자동 재파종

**파일**: `gather/Farming/AutoReplantController.java` (신규)

**목표**:
- 수확 후 자동 재파종
- 씨앗 보유 확인 → 재파종 계획

**추가 클래스/메서드**:
```
boolean canReplant(String cropType, Map<String, Integer> inventory) → boolean
String getSeedForCrop(String cropType) → String  // "wheat" → "wheat_seeds"
String emitCode(String cropType, int count) → String
```

**테스트** (`gather/Farming/AutoReplantControllerTest.java`):
1. "wheat" + seeds=10 → canReplant=true
2. "wheat" + seeds=0 → canReplant=false
3. getSeedForCrop("potato") → "potato"

---

### B-10. 수확 타이밍 최적화

**파일**: `gather/Farming/HarvestTimingOptimizer.java` (신규)

**목표**:
- 작물 성장 단계 확인 → 최적 수확 시점 판단
- `isReady(String cropType, int age)` → boolean

**추가 클래스/메서드**:
```
static final Map<String, Integer> MAX_AGES = Map.of("wheat", 7, "carrot", 7, "potato", 7, "beetroot", 3)
boolean isReady(String cropType, int age) → boolean
int getMaxAge(String cropType) → int
```

**테스트** (`gather/Farming/HarvestTimingOptimizerTest.java`):
1. "wheat", age=7 → ready
2. "wheat", age=3 → not ready
3. "beetroot", age=3 → ready

---

### B-11. 물 접근성 최적화

**파일**: `gather/Farming/WaterAccessOptimizer.java` (신규)

**목표**:
- 밭 내 물 배치 최적화 (4블록 이내 규칙)
- `planWaterSources(int fieldWidth, int fieldDepth)` → List<BlockPos>

**추가 클래스/메서드**:
```
static final int WATER_RANGE = 4
List<int[]> planWaterSources(int width, int depth) → List<int[]>  // 상대 좌표
boolean isAllIrrigated(int width, int depth, List<int[]> waterPositions) → boolean
```

**테스트** (`gather/Farming/WaterAccessOptimizerTest.java`):
1. 9x9 → 중앙에 물 1개로 충분
2. 15x15 → 여러 물 필요
3. isAllIrrigated 확인

---

### B-12. 퇴비 시스템 (뼛가루 자동 사용)

**파일**: `gather/Farming/CompostController.java` (신규)

**목표**:
- 뼛가루 보유 시 성장 촉진 자동 사용
- `shouldUseBoneMeal(String cropType, int age, int boneMealCount)` → boolean

**추가 클래스/메서드**:
```
static final int BONE_MEAL_RESERVE = 5  // 최소 비축
boolean shouldUseBoneMeal(String cropType, int age, int boneMealCount) → boolean
String emitCode(String cropType) → String
```

**테스트** (`gather/Farming/CompostControllerTest.java`):
1. age=0, boneMeal=10 → true
2. age=7 → false (이미 성숙)
3. boneMeal=3 → false (비축 부족)

---

## C. 동물 농장 고급 (13개)

### C-01. 품종 관리 (동물 종류별 두수 추적)

**파일**: `gather/Animal/HerdManager.java` (신규)

**목표**:
- 동물 종류별 두수 추적 + 최적 두수 관리
- `OPTIMAL_HERD_SIZE = 8`

**추가 클래스/메서드**:
```
static final int OPTIMAL_HERD_SIZE = 8
static final int MAX_HERD_SIZE = 16
void updateCount(String animalType, int count)
boolean needsBreeding(String animalType) → boolean  // count < OPTIMAL
boolean needsCulling(String animalType) → boolean  // count > MAX
```

**테스트** (`gather/Animal/HerdManagerTest.java`):
1. cow=5 → needsBreeding=true
2. cow=20 → needsCulling=true
3. cow=10 → neither

---

### C-02. 자동 번식 스케줄러

**파일**: `gather/Animal/BreedingScheduler.java` (신규)

**목표**:
- 두수 부족 시 자동 번식 스케줄링
- `BREEDING_COOLDOWN = 12000` 틱 (10분)
- `canBreed(String type, long lastBreedTick, long currentTick)` → boolean

**추가 클래스/메서드**:
```
static final long BREEDING_COOLDOWN = 12000
boolean canBreed(String animalType, long lastBreed, long current) → boolean
String getBreedingFood(String animalType) → String  // "cow" → "wheat"
```

**테스트** (`gather/Animal/BreedingSchedulerTest.java`):
1. 쿨다운 경과 → canBreed=true
2. 쿨다운 미경과 → false
3. getBreedingFood("chicken") → "wheat_seeds"

---

### C-03. 자동 도축 판단

**파일**: `gather/Animal/AutoSlaughterDecider.java` (신규)

**목표**:
- 두수 초과 시 도축 대상 선정
- `selectForSlaughter(String type, int currentCount, int targetCount)` → int (도축 수)

**추가 클래스/메서드**:
```
int selectForSlaughter(String type, int current, int target) → int
boolean shouldSlaughter(String type, int current) → boolean
String emitCode(String type, int count) → String
```

**테스트** (`gather/Animal/AutoSlaughterDeciderTest.java`):
1. current=20, target=8 → 12마리 도축
2. current=5 → 0마리
3. emitCode 형식 확인

---

### C-04. 동물 건강 상태 추적

**파일**: `gather/Animal/AnimalHealthTracker.java` (신규)

**목표**:
- 동물 체력 추적 + 위험 동물 보고
- `checkHealth(String animalId, double healthPct)` → HealthStatus

**추가 클래스/메서드**:
```
enum HealthStatus { HEALTHY, INJURED, CRITICAL }
static final double INJURED_THRESHOLD = 0.5
HealthStatus checkHealth(double healthPct) → HealthStatus
String emitCode(String animalType, HealthStatus status) → String
```

**테스트** (`gather/Animal/AnimalHealthTrackerTest.java`):
1. health=0.8 → HEALTHY
2. health=0.3 → INJURED
3. health=0.1 → CRITICAL

---

### C-05. 생산물 자동 수거

**파일**: `gather/Animal/ProductCollector.java` (신규)

**목표**:
- 우유/양털/달걀 자동 수거 스케줄
- `COLLECTION_INTERVAL = 6000` 틱 (5분)

**추가 클래스/메서드**:
```
static final long COLLECTION_INTERVAL = 6000
boolean shouldCollect(String productType, long lastCollectTick, long currentTick) → boolean
String getProductForAnimal(String animalType) → String  // "cow" → "milk_bucket"
```

**테스트** (`gather/Animal/ProductCollectorTest.java`):
1. 쿨다운 경과 → collect
2. 쿨다운 미경과 → false
3. "sheep" → "wool"

---

### C-06. 축사 자동 건설 제안

**파일**: `gather/Animal/PenBuildSuggester.java` (신규)

**목표**:
- 동물 보유 + 축사 미보유 → 건설 제안
- `suggest(String animalType, boolean hasPen)` → Optional<String>

**추가 클래스/메서드**:
```
Optional<String> suggest(String animalType, boolean hasPen, int animalCount) → Optional<String>
int suggestedPenSize(int animalCount) → int
```

**테스트** (`gather/Animal/PenBuildSuggesterTest.java`):
1. cow=5, hasPen=false → 건설 제안
2. cow=5, hasPen=true → Optional.empty()
3. cow=0 → Optional.empty()

---

### C-07. 사료 재고 관리

**파일**: `gather/Animal/FeedStockManager.java` (신규)

**목표**:
- 동물별 사료 재고 추적 + 부족 경고
- `checkFeedStock(String animalType, Map<String, Integer> inventory)` → FeedStatus

**추가 클래스/메서드**:
```
static final int MIN_FEED_PER_ANIMAL = 4
record FeedStatus(String feedItem, int required, int available, boolean sufficient)
FeedStatus checkFeedStock(String animalType, int animalCount, Map<String, Integer> inventory) → FeedStatus
```

**테스트** (`gather/Animal/FeedStockManagerTest.java`):
1. cow=5, wheat=30 → sufficient
2. cow=10, wheat=10 → insufficient
3. emitCode 형식 확인

---

### C-08. 동물 세대 추적

**파일**: `gather/Animal/GenerationTracker.java` (신규)

**목표**:
- 번식 세대 추적 (1세대, 2세대...)
- `recordBreeding(String parentA, String parentB)` → 새 세대 기록

**추가 클래스/메서드**:
```
Map<String, Integer> generationMap
void recordBreeding(String offspringId, int parentGeneration)
int getGeneration(String animalId) → int
String emitCode(String animalId, int generation) → String
```

**테스트** (`gather/Animal/GenerationTrackerTest.java`):
1. 부모 1세대 → 자식 2세대
2. 알 수 없는 동물 → 1세대 (기본)
3. emitCode 형식 확인

---

### C-09. 동물 농장 종합 보고

**파일**: `gather/Animal/FarmReportGenerator.java` (신규)

**목표**:
- 전체 동물 농장 상태 보고서
- `generate(Map<String, Integer> herds, Map<String, HealthStatus> health)` → FarmReport

**추가 클래스/메서드**:
```
record FarmReport(Map<String, Integer> herds, int totalAnimals, int healthyCount, String status)
FarmReport generate(Map<String, Integer> herds, int healthyCount) → FarmReport
String toStatusCode(FarmReport report) → String
```

**테스트** (`gather/Animal/FarmReportGeneratorTest.java`):
1. cow=10, pig=5, healthy=13 → 보고서
2. 빈 herds → 기본 보고서
3. toStatusCode 형식 확인

---

### C-10. 동물 도주 방지

**파일**: `gather/Animal/EscapePreventionChecker.java` (신규)

**목표**:
- 축사 울타리 손상/문 열림 감지 → 경고
- `checkEnclosure(boolean gateOpen, boolean fenceDamaged)` → Optional<String>

**추가 클래스/메서드**:
```
Optional<String> checkEnclosure(boolean gateOpen, boolean fenceDamaged) → Optional<String>
```

**테스트** (`gather/Animal/EscapePreventionCheckerTest.java`):
1. gateOpen=true → 경고
2. fenceDamaged=true → 경고
3. 둘 다 false → Optional.empty()

---

### C-11. 양털 색상 관리

**파일**: `gather/Animal/WoolColorManager.java` (신규)

**목표**:
- 양 색상별 관리 (염색/수거)
- `getDesiredColors()` → List<String>
- `shouldDye(String currentColor, List<String> desiredColors)` → Optional<String>

**추가 클래스/메서드**:
```
static final List<String> DEFAULT_DESIRED = List.of("white", "black", "brown", "light_gray")
Optional<String> shouldDye(String currentColor, List<String> desiredColors) → Optional<String>
```

**테스트** (`gather/Animal/WoolColorManagerTest.java`):
1. current="pink", desired=["white"] → "white"
2. current="white", desired=["white"] → Optional.empty()
3. 빈 desired → Optional.empty()

---

### C-12. 달걀 자동 부화

**파일**: `gather/Animal/EggHatchController.java` (신규)

**목표**:
- 달걀 보유 + 닭 부족 → 자동 투척 부화
- `shouldHatch(int chickenCount, int eggCount)` → boolean

**추가 클래스/메서드**:
```
static final int CHICKEN_TARGET = 8
boolean shouldHatch(int chickenCount, int eggCount) → boolean
int eggsToThrow(int chickenCount, int eggCount) → int
```

**테스트** (`gather/Animal/EggHatchControllerTest.java`):
1. chicken=3, eggs=10 → shouldHatch=true
2. chicken=10, eggs=10 → shouldHatch=false
3. eggsToThrow 계산

---

### C-13. 동물 농장 NBT 직렬화

**파일**: `gather/Animal/AnimalFarmNbtSerializer.java` (신규)

**목표**:
- 동물 두수, 세대, 번식 쿨다운 NBT 저장/로드

**추가 클래스/메서드**:
```
void writeNbt(NbtCompound nbt, Map<String, Integer> herds, Map<String, Long> breedCooldowns)
record AnimalFarmSnapshot(Map<String, Integer> herds, Map<String, Long> breedCooldowns)
AnimalFarmSnapshot readNbt(NbtCompound nbt) → AnimalFarmSnapshot
```

**테스트** (`gather/Animal/AnimalFarmNbtSerializerTest.java`):
1. writeNbt → readNbt 라운드트립
2. 빈 NBT → 기본값
3. 여러 동물 종류 보존

---

## D. 유틸 고도화 (12개)

### D-01. 야간 자동 루틴

**파일**: `gather/Utility/NightRoutineController.java` (신규)

**목표**:
- 밤 시간 자동 행동 (수면/실내 작업/경비)
- `planNightActivity(boolean hasBed, boolean isNight, int hostileCount)` → String

**추가 클래스/메서드**:
```
String planNightActivity(boolean hasBed, boolean isNight, int hostileCount) → String  // "sleep"/"indoor_work"/"guard"
boolean shouldSleep(boolean hasBed, double fatigueLevel) → boolean
```

**테스트** (`gather/Utility/NightRoutineControllerTest.java`):
1. night + bed + no enemies → "sleep"
2. night + no bed → "indoor_work"
3. night + enemies → "guard"

---

### D-02. 긴급 키트 자동 준비

**파일**: `gather/Utility/EmergencyKitPreparer.java` (신규)

**목표**:
- 탐험 전 긴급 키트 준비 (식량/도구/횃불)
- `prepareKit(Map<String, Integer> inventory)` → KitReport

**추가 클래스/메서드**:
```
record KitReport(boolean hasFood, boolean hasTools, boolean hasTorches, List<String> missing)
KitReport prepareKit(Map<String, Integer> inventory) → KitReport
static final int MIN_FOOD = 8
static final int MIN_TORCHES = 16
```

**테스트** (`gather/Utility/EmergencyKitPreparerTest.java`):
1. 모든 항목 충분 → missing 비어있음
2. 식량 부족 → missing에 "food" 포함
3. 횃불 부족 → missing에 "torches" 포함

---

### D-03. 장비 수리 스케줄러

**파일**: `gather/Utility/EquipmentRepairScheduler.java` (신규)

**목표**:
- 장비 내구도 추적 → 수리/교체 스케줄
- `scheduleRepair(Map<String, Integer> durabilities)` → List<RepairTask>

**추가 클래스/메서드**:
```
static final double REPAIR_THRESHOLD = 0.25
record RepairTask(String item, String method)  // method: "anvil"/"replace"
List<RepairTask> scheduleRepair(Map<String, Double> durabilityRatios) → List
```

**테스트** (`gather/Utility/EquipmentRepairSchedulerTest.java`):
1. pickaxe=0.1 → repair 필요
2. pickaxe=0.8 → 불필요
3. 여러 장비 동시 관리

---

### D-04. 자동 횃불 배치

**파일**: `gather/Utility/AutoTorchPlacer.java` (신규)

**목표**:
- 이동 경로 중 어두운 곳 자동 횃불 배치
- `shouldPlaceTorch(int lightLevel)` → boolean
- `DARK_THRESHOLD = 7`

**추가 클래스/메서드**:
```
static final int DARK_THRESHOLD = 7
static final int TORCH_SPACING = 8
boolean shouldPlaceTorch(int lightLevel, int distFromLastTorch) → boolean
```

**테스트** (`gather/Utility/AutoTorchPlacerTest.java`):
1. lightLevel=3, dist=10 → true
2. lightLevel=12 → false
3. dist=5 → false (너무 가까움)

---

### D-05. 날씨 대응 자동화

**파일**: `gather/Utility/WeatherResponseController.java` (신규)

**목표**:
- 비: 실내 작업 전환, 뇌우: 대피, 눈: 보온
- `respond(String weather, boolean hasIndoorTask)` → String

**추가 클래스/메서드**:
```
String respond(String weather, boolean hasIndoorTask) → String  // "continue"/"switch_indoor"/"shelter"
boolean isDangerous(String weather) → boolean
```

**테스트** (`gather/Utility/WeatherResponseControllerTest.java`):
1. "thunder" → "shelter"
2. "rain" + indoor=true → "continue"
3. "clear" → "continue"

---

### D-06. 죽음 시 아이템 회수 계획

**파일**: `gather/Utility/DeathRecoveryPlanner.java` (신규)

**목표**:
- 동반자 사망 시 아이템 드롭 위치 기록 + 회수 계획
- `recordDeathLocation(String pos, List<String> droppedItems)`

**추가 클래스/메서드**:
```
record DeathRecord(String position, List<String> items, long deathTick)
void recordDeathLocation(String pos, List<String> items, long tick)
Optional<DeathRecord> getLastDeath() → Optional
String emitCode(DeathRecord record) → String
```

**테스트** (`gather/Utility/DeathRecoveryPlannerTest.java`):
1. record → getLastDeath 확인
2. 미기록 → Optional.empty()
3. emitCode 형식 확인

---

### D-07. 자급자족 보고서

**파일**: `gather/Utility/SelfSufficiencyReporter.java` (신규)

**목표**:
- 식량/장비/자원 자급자족 수준 종합 보고
- `generate(int foodReserve, int toolCount, int materialCount)` → SelfSufficiencyReport

**추가 클래스/메서드**:
```
record SelfSufficiencyReport(double foodScore, double toolScore, double materialScore, double overall)
SelfSufficiencyReport generate(int food, int tools, int materials) → SelfSufficiencyReport
String toStatusCode(SelfSufficiencyReport report) → String
```

**테스트** (`gather/Utility/SelfSufficiencyReporterTest.java`):
1. 충분한 자원 → 높은 overall
2. 식량 부족 → 낮은 foodScore
3. toStatusCode 형식 확인

---

### D-08. 위험 지역 마킹

**파일**: `gather/Utility/DangerZoneMarker.java` (신규)

**목표**:
- 위험 지역(용암/절벽/스포너) 기억 + 회피
- `markDanger(String position, String dangerType)`

**추가 클래스/메서드**:
```
record DangerZone(String position, String type, long discoveredTick)
void markDanger(String position, String type, long tick)
List<DangerZone> getDangerZones() → List
boolean isNearDanger(String position, List<DangerZone> zones) → boolean
```

**테스트** (`gather/Utility/DangerZoneMarkerTest.java`):
1. markDanger → getDangerZones 포함
2. isNearDanger 판단
3. 빈 zones → false

---

### D-09. 수면 자동화

**파일**: `gather/Utility/AutoSleepController.java` (신규)

**목표**:
- 밤 + 침대 보유 → 자동 수면 시도
- `shouldSleep(boolean isNight, boolean hasBed, double fatigue)` → boolean

**추가 클래스/메서드**:
```
static final double FATIGUE_SLEEP_THRESHOLD = 0.5
boolean shouldSleep(boolean isNight, boolean hasBed, double fatigue) → boolean
String emitCode() → String
```

**테스트** (`gather/Utility/AutoSleepControllerTest.java`):
1. night + bed + fatigue=0.7 → true
2. day → false
3. no bed → false

---

### D-10. 인벤토리 자동 정리

**파일**: `gather/Utility/InventoryOrganizer.java` (신규)

**목표**:
- 인벤토리 아이템 자동 분류/정리
- 도구/무기/식량/자원/쓰레기 분류

**추가 클래스/메서드**:
```
enum ItemCategory { TOOL, WEAPON, FOOD, RESOURCE, JUNK }
ItemCategory categorize(String itemId) → ItemCategory
List<String> getJunkItems(List<String> inventory) → List<String>  // 버릴 후보
```

**테스트** (`gather/Utility/InventoryOrganizerTest.java`):
1. "iron_pickaxe" → TOOL
2. "rotten_flesh" → JUNK
3. "bread" → FOOD

---

### D-11. 원거리 탐사 귀환 시스템

**파일**: `gather/Utility/ReturnNavigator.java` (신규)

**목표**:
- 탐사 후 거점 귀환 경로 계획
- `planReturn(String currentPos, String homePos)` → ReturnPlan

**추가 클래스/메서드**:
```
record ReturnPlan(String targetPos, double estimatedDistance, boolean hasBreadcrumbs)
ReturnPlan planReturn(String currentPos, String homePos, List<String> breadcrumbs) → ReturnPlan
boolean shouldReturn(double distanceFromHome, int foodRemaining) → boolean
```

**테스트** (`gather/Utility/ReturnNavigatorTest.java`):
1. 먼 거리 + 식량 부족 → shouldReturn=true
2. 가까운 거리 → false
3. breadcrumbs 활용 경로

---

### D-12. 유틸 상태 AgentContextBuilder 포함

**파일**: `agent/AgentContextBuilder.java` (수정)

**목표**:
- `"utility"` 필드 추가: 야간 루틴, 장비 상태, 식량 안보
- `"utility": {"night_plan": "sleep", "food_security": "safe", "equipment_status": "ok"}`

**추가 클래스/메서드**:
```
Map<String, String> buildUtilityContext(String nightPlan, String foodSecurity, String equipStatus) → Map
```

**테스트** (`agent/AgentContextBuilderUtilityTest.java`):
1. nightPlan="sleep" → context 포함
2. null 값 → 기본값
3. 모든 필드 포함 확인

---

## 공통 규칙 재확인

1. **status code만**: 컨트롤러에서 자연어 문자열 직접 삽입 금지. 모든 상태 전달은 `controller:category:detail` 형식 status code
2. **RegistryLexicon**: synonym→canonical ID 매핑만 담당. 비즈니스 로직 없음
3. **하드코딩 금지**: 모든 임계값은 `static final` 상수 선언
4. **테스트**: 각 작업당 최소 2-3개. 순수 단위 테스트 우선 (Minecraft 서버 mock 없이 작동하는 테스트)
5. **빌드**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 작업 완료 체크리스트

- [ ] A-01. 생산→거래 파이프라인
- [ ] A-02. 거래 이익 계산기
- [ ] A-03. 거래 네트워크 매핑
- [ ] A-04. 투자 포트폴리오
- [ ] A-05. 거래 리스크 관리
- [ ] A-06. 거래 히스토리 기록
- [ ] A-07. 자동 거래 실행기
- [ ] A-08. 순환 경제 보고서
- [ ] A-09. 에메랄드 수입원 다각화
- [ ] A-10. 거래 가격 트렌드 추적
- [ ] A-11. 잉여 재고 자동 판매
- [ ] A-12. 거래 효율 평가
- [ ] A-13. 거래 목표 설정
- [ ] B-01. 비상 식량 비축
- [ ] B-02. 식량 다양성 관리
- [ ] B-03. 영양가 기반 음식 우선순위
- [ ] B-04. 자동 요리 시스템
- [ ] B-05. 식량 소비 예측
- [ ] B-06. 식량 공급 체인 관리
- [ ] B-07. 식량 안보 보고
- [ ] B-08. 밭 보호 시스템
- [ ] B-09. 자동 재파종
- [ ] B-10. 수확 타이밍 최적화
- [ ] B-11. 물 접근성 최적화
- [ ] B-12. 퇴비 시스템 (뼛가루)
- [ ] C-01. 품종 관리
- [ ] C-02. 자동 번식 스케줄러
- [ ] C-03. 자동 도축 판단
- [ ] C-04. 동물 건강 상태 추적
- [ ] C-05. 생산물 자동 수거
- [ ] C-06. 축사 자동 건설 제안
- [ ] C-07. 사료 재고 관리
- [ ] C-08. 동물 세대 추적
- [ ] C-09. 동물 농장 종합 보고
- [ ] C-10. 동물 도주 방지
- [ ] C-11. 양털 색상 관리
- [ ] C-12. 달걀 자동 부화
- [ ] C-13. 동물 농장 NBT 직렬화
- [ ] D-01. 야간 자동 루틴
- [ ] D-02. 긴급 키트 자동 준비
- [ ] D-03. 장비 수리 스케줄러
- [ ] D-04. 자동 횃불 배치
- [ ] D-05. 날씨 대응 자동화
- [ ] D-06. 죽음 시 아이템 회수 계획
- [ ] D-07. 자급자족 보고서
- [ ] D-08. 위험 지역 마킹
- [ ] D-09. 수면 자동화
- [ ] D-10. 인벤토리 자동 정리
- [ ] D-11. 원거리 탐사 귀환 시스템
- [ ] D-12. 유틸 상태 AgentContextBuilder 포함
- [ ] 모든 50개 작업이 위 명세대로 구현됨
- [ ] 각 작업당 최소 2-3개 테스트 케이스 통과
- [ ] `./gradlew test` 전체 통과
- [ ] `coordination/STATE.md` Phase 52 열 업데이트

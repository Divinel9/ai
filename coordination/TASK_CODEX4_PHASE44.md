# TASK_CODEX4_PHASE44 — 대형 지시서 (50개 작업)

> **소유권**: `gather/Farming*`, `gather/Animal*`, `gather/Trade*`, `gather/Utility*`
> **금지**: 자연어 문자열 직접 삽입 금지(status code만), NLU 황금 테스트셋 추가 없음, 절대 하드코딩 금지
> **빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
> **절대 하드코딩 금지** — 임계값/상수는 `static final` 상수로 선언
> **각 기능은 테스트 코드로 검증** (최소 2-3개 테스트 케이스)

---

## 최종 목표

이 모드의 AI 동반자가 마치 사람이 플레이하는 것처럼 보이도록:
- **경제적 판단**: 거래 이익을 계산하고 최적의 거래 루트를 찾는 행동
- **식량 관리**: 식량이 떨어지기 전에 미리 농사/사냥을 시작하는 선제적 행동
- **동물 관리**: 동물 인구를 적정 수준으로 유지하며 자원을 효율적으로 수집
- **유틸리티 활용**: 화로/침대/인챈트 등을 상황에 맞게 자동 활용

---

## A. 경제 시뮬레이션 (15가지)

### A-01. 거래 이익 최적화 엔진

**파일**: `gather/Trade/TradeProfitOptimizer.java` (신규)

**목표**:
- 상인별 거래 오퍼 분석 → 최저 매입/최고 매도 조합 계산
- `findBestTrade(List<TradeOffer> offers)` → 이익 최대 거래 쌍
- 이익 = 매도 가격 - 매입 가격 - `TRADE_OVERHEAD` (기본 1 에메랄드)
- 이익 0 이하 → 거래 안 함

**추가 필드/메서드**:
```
static final int TRADE_OVERHEAD = 1
record TradeOffer(String item, int buyPrice, int sellPrice, String merchantId)
record TradePlan(TradeOffer buy, TradeOffer sell, int profit)
Optional<TradePlan> findBestTrade(List<TradeOffer> offers)
```

**테스트** (`gather/Trade/TradeProfitOptimizerTest.java`):
1. 매입3 매도8 → 이익4 (8-3-1)
2. 매입5 매도5 → 이익 -1 → Optional.empty()
3. 여러 오퍼 중 최대 이익 선택

---

### A-02. 상인 가격 데이터베이스

**파일**: `gather/Trade/MerchantPriceDatabase.java` (신규)

**목표**:
- 발견한 상인의 거래 오퍼를 MemorySystem에 캐싱
- `recordOffer(String merchantId, TradeOffer offer)` → 오퍼 저장
- `getOffers(String merchantId)` → 해당 상인 오퍼 리스트
- `getAllOffers()` → 모든 상인 오퍼 (최적화 엔진 입력용)
- 오래된 데이터(`OFFER_EXPIRY` = 24000틱) 자동 제거

**추가 필드/메서드**:
```
static final long OFFER_EXPIRY = 24000L
Map<String, List<TimedOffer>> database
record TimedOffer(TradeOffer offer, long recordedTick)
void recordOffer(String merchantId, TradeOffer offer, long currentTick)
List<TradeOffer> getOffers(String merchantId)
List<TradeOffer> getAllOffers(long currentTick)
```

**테스트** (`gather/Trade/MerchantPriceDatabaseTest.java`):
1. 오퍼 저장 후 조회 → 일치
2. 24000틱 경과 → 만료 제거
3. 여러 상인 오퍼 → getAllOffers에 전부 포함

---

### A-03. 거래 루트 최적화

**파일**: `gather/Trade/TradeRouteOptimizer.java` (신규)

**목표**:
- 여러 상인 순회 최적 경로 계산 (가장 가까운 상인부터)
- `planRoute(BlockPos start, List<MerchantLocation> merchants)` → 순회 순서
- 거리 기반 그리디 알고리즘 (TSP 근사)
- 총 이동 거리가 `MAX_ROUTE_DISTANCE` (기본 500블록) 초과 시 근처만 방문

**추가 필드/메서드**:
```
static final int MAX_ROUTE_DISTANCE = 500
record MerchantLocation(String merchantId, BlockPos pos)
List<MerchantLocation> planRoute(BlockPos start, List<MerchantLocation> merchants)
double calculateTotalDistance(List<MerchantLocation> route, BlockPos start)
```

**테스트** (`gather/Trade/TradeRouteOptimizerTest.java`):
1. 3개 상인 → 거리 순 정렬
2. 500블록 초과 상인 → 제외
3. 빈 리스트 → 빈 루트

---

### A-04. 에메랄드 수입/지출 추적

**파일**: `gather/Trade/EmeraldLedger.java` (신규)

**목표**:
- 에메랄드 수입/지출 기록
- `recordIncome(int amount, String source)` → 수입 기록
- `recordExpense(int amount, String purpose)` → 지출 기록
- `getBalance()` → 현재 잔액 (총수입 - 총지출)
- `getDailyIncome()` → 최근 24000틱 수입

**추가 필드/메서드**:
```
static final long DAY_TICKS = 24000L
record LedgerEntry(int amount, String description, long tick, boolean isIncome)
List<LedgerEntry> entries
void recordIncome(int amount, String source, long tick)
void recordExpense(int amount, String purpose, long tick)
int getBalance()
int getDailyIncome(long currentTick)
```

**테스트** (`gather/Trade/EmeraldLedgerTest.java`):
1. 수입 10 + 지출 3 → balance = 7
2. 최근 24000틱 내 수입만 반환
3. 빈 원장 → balance = 0

---

### A-05. 거래 목표 설정

**파일**: `gather/Trade/TradeGoalManager.java` (신규)

**목표**:
- 거래 목표 설정 (예: "마법 도서 구매까지 에메랄드 30개")
- `setGoal(String targetItem, int requiredEmeralds)` → 거래 목표 등록
- `checkGoalProgress(int currentEmeralds)` → status code: `"trade:goal:<item>:progress=<current>/<target>"`
- 달성 시 `"trade:goal:complete:<item>"`

**추가 필드/메서드**:
```
record TradeGoal(String targetItem, int requiredEmeralds)
private TradeGoal activeGoal
void setGoal(String targetItem, int requiredEmeralds)
String checkGoalProgress(int currentEmeralds)
boolean isGoalComplete(int currentEmeralds)
```

**테스트** (`gather/Trade/TradeGoalManagerTest.java`):
1. 목표 30, 현재 15 → "trade:goal:enchanted_book:progress=15/30"
2. 목표 30, 현재 30 → "trade:goal:complete:enchanted_book"
3. 목표 없음 → null

---

### A-06. 이익률 높은 아이템 자동 감지

**파일**: `gather/Trade/ProfitableItemDetector.java` (신규)

**목표**:
- MerchantPriceDatabase에서 이익률 높은 아이템 자동 감지
- `findProfitableItems(MerchantPriceDatabase db, long currentTick)` → 이익률 순 정렬 리스트
- 이익률 = (sellPrice - buyPrice) / buyPrice
- 이익률 `MIN_PROFIT_MARGIN` (기본 0.5) 이상만 반환

**추가 필드/메서드**:
```
static final double MIN_PROFIT_MARGIN = 0.5D
record ProfitableItem(String item, double profitMargin, int buyPrice, int sellPrice)
List<ProfitableItem> findProfitableItems(MerchantPriceDatabase db, long currentTick)
```

**테스트** (`gather/Trade/ProfitableItemDetectorTest.java`):
1. 매입2 매도5 → 이익률 1.5 → 포함
2. 매입5 매도6 → 이익률 0.2 → 제외
3. 이익률 순 정렬 확인

---

### A-07. 거래 타이밍 최적화

**파일**: `gather/Trade/TradeTimingOptimizer.java` (신규)

**목표**:
- 상인 재고 리셋 주기 활용 (`RESTOCK_INTERVAL` = 24000틱)
- `getNextRestockTick(String merchantId, long lastTradeTick)` → 다음 리셋 시점
- `shouldWaitForRestock(String merchantId, long currentTick)` → 리셋 기다릴지 판단
- 리셋까지 `WAIT_THRESHOLD` (기본 3000틱) 이내면 대기 추천

**추가 필드/메서드**:
```
static final long RESTOCK_INTERVAL = 24000L
static final long WAIT_THRESHOLD = 3000L
Map<String, Long> lastTradeTicks
long getNextRestockTick(String merchantId)
boolean shouldWaitForRestock(String merchantId, long currentTick)
```

**테스트** (`gather/Trade/TradeTimingOptimizerTest.java`):
1. 리셋까지 2000틱 → shouldWait = true
2. 리셋까지 5000틱 → shouldWait = false
3. 거래 기록 없음 → shouldWait = false

---

### A-08. 거래 실패 비용 계산

**파일**: `gather/Trade/TradeFailureCostCalculator.java` (신규)

**목표**:
- 거래 실패 시 손실 비용 계산 (이동 시간 + 기회비용)
- `calculateFailureCost(int travelTicks, int missedEarnings)` → 총 손실
- 이동 비용: travelTicks × `TICK_VALUE` (기본 0.01 에메랄드/틱)
- status code: `"trade:failure_cost:total=<cost>"`

**추가 필드/메서드**:
```
static final double TICK_VALUE = 0.01D
double calculateFailureCost(int travelTicks, int missedEarnings)
String generateReport(double cost)
```

**테스트** (`gather/Trade/TradeFailureCostCalculatorTest.java`):
1. 이동 200틱 + 기회비용 3 → 총 5.0
2. 이동 0 + 기회비용 0 → 0.0
3. status code 형식 확인

---

### A-09. 순환 경제 시스템

**파일**: `gather/Trade/CircularEconomyEngine.java` (신규)

**목표**:
- 농사→밀→거래→에메랄드→장비 순환 체인 관리
- `planCycle(List<String> availableResources)` → 다음 단계 행동
- 체인: farm → craft → trade → equip
- 각 단계의 완료 여부 추적

**추가 필드/메서드**:
```
static final List<String> ECONOMY_CHAIN = List.of("farm", "craft", "trade", "equip")
private int currentStage
String planCycle(List<String> availableResources)
int getCurrentStage()
void advanceStage()
void resetCycle()
```

**테스트** (`gather/Trade/CircularEconomyEngineTest.java`):
1. 초기 상태 → "farm" 반환
2. advanceStage 3회 → "equip" 반환
3. resetCycle → 다시 "farm"

---

### A-10. 거래 보고서 자동 생성

**파일**: `gather/Trade/TradeReportGenerator.java` (신규)

**목표**:
- 거래 활동 요약 보고서 생성
- `generateReport(EmeraldLedger ledger, long currentTick)` → status code
- 형식: `"trade:report:balance=<n>:income=<n>/day:trades=<n>"`
- `REPORT_INTERVAL` (기본 24000틱) 마다 생성

**추가 필드/메서드**:
```
static final long REPORT_INTERVAL = 24000L
private long lastReportTick
Optional<String> generateReport(EmeraldLedger ledger, long currentTick)
```

**테스트** (`gather/Trade/TradeReportGeneratorTest.java`):
1. 24000틱 경과 → 보고서 생성
2. 24000틱 미만 → Optional.empty()
3. 보고서 형식 확인

---

### A-11. 희귀 거래 알림

**파일**: `gather/Trade/RareTradeAlertSystem.java` (신규)

**목표**:
- 희귀 아이템 거래 감지 시 알림
- 희귀 아이템 리스트: `RARE_ITEMS` (enchanted_book, diamond_chestplate 등)
- `checkForRareOffers(List<TradeOffer> offers)` → 알림 status code 리스트
- 형식: `"trade:rare_alert:<item>:price=<price>"`

**추가 필드/메서드**:
```
static final Set<String> RARE_ITEMS = Set.of("enchanted_book", "diamond_chestplate", "diamond_sword", "diamond_pickaxe")
List<String> checkForRareOffers(List<TradeOffer> offers)
```

**테스트** (`gather/Trade/RareTradeAlertSystemTest.java`):
1. enchanted_book 오퍼 → 알림 생성
2. wheat 오퍼 → 알림 없음
3. 여러 희귀 아이템 → 여러 알림

---

### A-12. 거래 예약 시스템

**파일**: `gather/Trade/TradeReservationSystem.java` (신규)

**목표**:
- 상인 재고 리셋 후 자동 방문 예약
- `reserve(String merchantId, String item, long restockTick)` → 예약 등록
- `getReadyReservations(long currentTick)` → 실행 가능한 예약 리스트
- 최대 `MAX_RESERVATIONS` (기본 5) 개

**추가 필드/메서드**:
```
static final int MAX_RESERVATIONS = 5
record Reservation(String merchantId, String item, long restockTick)
boolean reserve(String merchantId, String item, long restockTick)
List<Reservation> getReadyReservations(long currentTick)
void cancelReservation(String merchantId)
```

**테스트** (`gather/Trade/TradeReservationSystemTest.java`):
1. 예약 후 시간 도래 → getReady에 포함
2. 시간 미도래 → 빈 리스트
3. 5개 초과 예약 → false

---

### A-13. 상인 탐색 자동화

**파일**: `gather/Trade/MerchantScanner.java` (신규)

**목표**:
- 새로운 상인 발견 시 오퍼 자동 스캔
- `scanMerchant(Entity merchant)` → 오퍼 리스트 추출 및 DB 저장
- `getUnscannedMerchants(List<Entity> nearby)` → 아직 스캔 안 된 상인 리스트
- 스캔 쿨다운: `SCAN_COOLDOWN` (기본 6000틱) 동일 상인

**추가 필드/메서드**:
```
static final long SCAN_COOLDOWN = 6000L
Map<String, Long> lastScanTicks
List<TradeOffer> scanMerchant(Entity merchant, long currentTick)
List<Entity> getUnscannedMerchants(List<Entity> nearby, long currentTick)
```

**테스트** (`gather/Trade/MerchantScannerTest.java`):
1. 새 상인 → 스캔 대상
2. 6000틱 내 동일 상인 → 스캔 제외
3. 쿨다운 후 → 다시 스캔 대상

---

### A-14. 거래 히스토리 분석

**파일**: `gather/Trade/TradeHistoryAnalyzer.java` (신규)

**목표**:
- 거래 히스토리에서 트렌드 분석
- `analyzeTrend(EmeraldLedger ledger, long currentTick)` → 수입 트렌드 (상승/유지/하락)
- 최근 3일 vs 이전 3일 수입 비교
- status code: `"trade:trend:<direction>"`

**추가 필드/메서드**:
```
static final long ANALYSIS_PERIOD = 72000L  // 3일
String analyzeTrend(EmeraldLedger ledger, long currentTick)
int getPeriodIncome(EmeraldLedger ledger, long fromTick, long toTick)
```

**테스트** (`gather/Trade/TradeHistoryAnalyzerTest.java`):
1. 최근 수입 > 이전 수입 → "rising"
2. 최근 수입 = 이전 수입 → "stable"
3. 최근 수입 < 이전 수입 → "falling"

---

### A-15. 경제 상태 요약

**파일**: `gather/Trade/EconomyStatusSummarizer.java` (신규)

**목표**:
- 전체 경제 상태 한 줄 요약
- `summarize(EmeraldLedger ledger, long currentTick)` → status code
- 형식: `"economy:balance=<n>emerald:income=<n>/day"`
- 경제 건전성 등급: WEALTHY(30+), STABLE(10+), POOR(10 미만)

**추가 필드/메서드**:
```
static final int WEALTHY_THRESHOLD = 30
static final int STABLE_THRESHOLD = 10
String summarize(EmeraldLedger ledger, long currentTick)
String getEconomyGrade(int balance)
```

**테스트** (`gather/Trade/EconomyStatusSummarizerTest.java`):
1. balance=45, income=3 → "economy:balance=45emerald:income=3/day"
2. balance=5 → grade POOR
3. balance=30 → grade WEALTHY

---

## B. 식량 관리 시스템 (15가지)

### B-01. 식량 수급 예측

**파일**: `gather/Farming/FoodSupplyPredictor.java` (신규)

**목표**:
- 현재 식량 / 일일 소비량 → N일 버팀 계산
- `predictDaysRemaining(int currentFood, double dailyConsumption)` → 남은 일수
- dailyConsumption 기본 추정: `DEFAULT_DAILY_CONSUMPTION` (기본 6)
- 예측 결과가 `LOW_FOOD_THRESHOLD` (기본 2일) 이하 → status code: `"food:supply_low:days=<n>"`

**추가 필드/메서드**:
```
static final double DEFAULT_DAILY_CONSUMPTION = 6.0D
static final int LOW_FOOD_THRESHOLD = 2
double predictDaysRemaining(int currentFood, double dailyConsumption)
Optional<String> checkFoodStatus(int currentFood, double dailyConsumption)
```

**테스트** (`gather/Farming/FoodSupplyPredictorTest.java`):
1. 식량 12, 소비 6/일 → 2.0일
2. 식량 3, 소비 6/일 → 0.5일 → "food:supply_low:days=0"
3. 소비 0 → 무한 (경계값 처리)

---

### B-02. 식량 부족 시 자동 농사 시작

**파일**: `gather/Farming/AutoFarmTrigger.java` (신규)

**목표**:
- 식량 예측 `FARM_TRIGGER_DAYS` (기본 3일) 이하 → 자동 농사 태스크 생성
- `shouldStartFarming(int currentFood, double dailyConsumption)` → boolean
- 이미 농사 중이면 중복 트리거 방지
- status code: `"farming:auto_start:reason=low_food"`

**추가 필드/메서드**:
```
static final int FARM_TRIGGER_DAYS = 3
private boolean farmingInProgress
boolean shouldStartFarming(int currentFood, double dailyConsumption)
String triggerFarming()
void setFarmingInProgress(boolean inProgress)
```

**테스트** (`gather/Farming/AutoFarmTriggerTest.java`):
1. 식량 12, 소비 6 → 2일 < 3일 → shouldStart = true
2. 식량 24, 소비 6 → 4일 > 3일 → shouldStart = false
3. 이미 농사 중 → shouldStart = false

---

### B-03. 식량 종류 다양화

**파일**: `gather/Farming/FoodDiversityManager.java` (신규)

**목표**:
- 식량 종류 균형 유지 (빵/스테이크/당근 등)
- `analyzeDiversity(Map<String, Integer> foodInventory)` → 다양성 점수 (0.0~1.0)
- 부족한 종류 식별 → 해당 식량 생산 우선
- 최소 `MIN_FOOD_TYPES` (기본 3) 종류 유지 목표

**추가 필드/메서드**:
```
static final int MIN_FOOD_TYPES = 3
double analyzeDiversity(Map<String, Integer> foodInventory)
Optional<String> getMostNeededFood(Map<String, Integer> foodInventory)
```

**테스트** (`gather/Farming/FoodDiversityManagerTest.java`):
1. 빵10, 스테이크10, 당근10 → 다양성 1.0
2. 빵30만 → 다양성 낮음
3. 빈 인벤토리 → 다양성 0.0

---

### B-04. 요리 레시피 활용

**파일**: `gather/Farming/CookingRecipeManager.java` (신규)

**목표**:
- 요리 레시피 관리 (밀→빵, 소고기→스테이크 등)
- `getRecipe(String outputItem)` → 재료 리스트
- `canCook(String outputItem, Map<String, Integer> inventory)` → 재료 충분한지 확인
- `getBestRecipe(Map<String, Integer> inventory)` → 재료 가장 풍부한 레시피

**추가 필드/메서드**:
```
record Recipe(String output, Map<String, Integer> ingredients, String method)
Map<String, Recipe> recipes
Optional<Recipe> getRecipe(String outputItem)
boolean canCook(String outputItem, Map<String, Integer> inventory)
Optional<Recipe> getBestRecipe(Map<String, Integer> inventory)
```

**테스트** (`gather/Farming/CookingRecipeManagerTest.java`):
1. 밀 3개 보유 → 빵 제작 가능
2. 밀 0개 → 빵 제작 불가
3. 여러 레시피 중 재료 풍부한 것 선택

---

### B-05. 식량 저장소 관리

**파일**: `gather/Farming/FoodStorageManager.java` (신규)

**목표**:
- 식량 저장 상자 위치 기억 및 관리
- `registerStorage(BlockPos pos)` → 저장소 등록
- `getNearestStorage(BlockPos current)` → 가장 가까운 저장소
- `getStorageCapacity(BlockPos storage)` → 남은 용량 추정
- 최대 `MAX_STORAGES` (기본 5) 개 등록

**추가 필드/메서드**:
```
static final int MAX_STORAGES = 5
List<BlockPos> storages
void registerStorage(BlockPos pos)
Optional<BlockPos> getNearestStorage(BlockPos current)
void removeStorage(BlockPos pos)
```

**테스트** (`gather/Farming/FoodStorageManagerTest.java`):
1. 등록 후 nearest → 가장 가까운 것 반환
2. 5개 초과 등록 → 가장 먼 것 제거
3. 빈 리스트 → Optional.empty()

---

### B-06. 식량 공유

**파일**: `gather/Farming/FoodSharingController.java` (신규)

**목표**:
- 플레이어 체력 낮을 때 식량 자동 제공 판단
- `shouldShareFood(double playerHealth, int companionFoodCount)` → boolean
- 체력 `SHARE_HEALTH_THRESHOLD` (기본 10.0) 이하 + 동반자 식량 `MIN_SHARE_RESERVE` (기본 3) 이상일 때
- status code: `"food:share:reason=player_low_health"`

**추가 필드/메서드**:
```
static final double SHARE_HEALTH_THRESHOLD = 10.0D
static final int MIN_SHARE_RESERVE = 3
boolean shouldShareFood(double playerHealth, int companionFoodCount)
String getBestFoodToShare(Map<String, Integer> inventory)
```

**테스트** (`gather/Farming/FoodSharingControllerTest.java`):
1. 체력 8, 식량 5개 → shouldShare = true
2. 체력 18, 식량 5개 → shouldShare = false
3. 체력 8, 식량 2개 → shouldShare = false (예비 부족)

---

### B-07. 식량 품질 순위

**파일**: `gather/Farming/FoodQualityRanker.java` (신규)

**목표**:
- 식량 아이템 품질 순위 관리 (포만도 + 포화도 기반)
- `getRank(String foodItem)` → 품질 점수 (높을수록 좋음)
- `getBestFood(Map<String, Integer> inventory)` → 가장 좋은 식량
- `getWorstFood(Map<String, Integer> inventory)` → 가장 나쁜 식량 (거래용)

**추가 필드/메서드**:
```
Map<String, Integer> qualityScores  // 사전 정의
int getRank(String foodItem)
Optional<String> getBestFood(Map<String, Integer> inventory)
Optional<String> getWorstFood(Map<String, Integer> inventory)
```

**테스트** (`gather/Farming/FoodQualityRankerTest.java`):
1. cooked_beef > bread > apple 순위 확인
2. 인벤토리에서 최고/최저 식량 선택
3. 미등록 아이템 → 기본 점수 반환

---

### B-08. 동물 도축 판단

**파일**: `gather/Animal/AnimalCullingDecider.java` (신규)

**목표**:
- 동물 과밀 시 도축 판단 (식량 생산)
- `shouldCull(String animalType, int currentCount, int targetCount)` → boolean
- 현재 수가 목표 × `CULL_THRESHOLD_RATIO` (기본 1.5) 이상일 때 도축
- 도축 수: 현재 - 목표 (최소 `MIN_KEEP` = 2마리 유지)

**추가 필드/메서드**:
```
static final double CULL_THRESHOLD_RATIO = 1.5D
static final int MIN_KEEP = 2
boolean shouldCull(String animalType, int currentCount, int targetCount)
int getCullCount(int currentCount, int targetCount)
```

**테스트** (`gather/Animal/AnimalCullingDeciderTest.java`):
1. 목표 4, 현재 8 → shouldCull = true, cullCount = 4
2. 목표 4, 현재 5 → shouldCull = false (5 < 4*1.5=6)
3. 현재 3, 목표 10 → shouldCull = false, MIN_KEEP 보장

---

### B-09. 낚시 시스템 연동

**파일**: `gather/Farming/FishingController.java` (신규)

**목표**:
- 낚시 가능 여부 판단 및 낚시 태스크 생성
- `canFish(CompanionEntity companion)` → 낚싯대 보유 + 물 근처 확인
- `findFishingSpot(BlockPos current)` → 반경 `FISHING_SEARCH_RANGE` (기본 32) 내 물 블록
- status code: `"fishing:start"` / `"fishing:no_rod"` / `"fishing:no_water"`

**추가 필드/메서드**:
```
static final int FISHING_SEARCH_RANGE = 32
boolean canFish(CompanionEntity companion)
Optional<BlockPos> findFishingSpot(BlockPos current)
```

**테스트** (`gather/Farming/FishingControllerTest.java`):
1. 낚싯대 + 물 → canFish = true
2. 낚싯대 없음 → "fishing:no_rod"
3. 물 없음 → "fishing:no_water"

---

### B-10. 식량 만료 개념

**파일**: `gather/Farming/FoodExpiryTracker.java` (신규)

**목표**:
- 특정 식량의 위험성 추적 (독감자, 부패 고기 등)
- `isDangerous(String foodItem)` → boolean
- `DANGEROUS_FOODS` 세트: poisonous_potato, rotten_flesh, spider_eye, pufferfish
- 위험 식량 감지 시: `"food:warning:dangerous=<item>"`

**추가 필드/메서드**:
```
static final Set<String> DANGEROUS_FOODS = Set.of("poisonous_potato", "rotten_flesh", "spider_eye", "pufferfish")
boolean isDangerous(String foodItem)
List<String> findDangerousFoods(Map<String, Integer> inventory)
```

**테스트** (`gather/Farming/FoodExpiryTrackerTest.java`):
1. rotten_flesh → isDangerous = true
2. cooked_beef → isDangerous = false
3. 인벤토리에 위험 식량 → 리스트 반환

---

### B-11. 식량 긴급 조달

**파일**: `gather/Farming/EmergencyFoodController.java` (신규)

**목표**:
- 식량 0개 → 즉시 사냥/수확 태스크 생성
- `isEmergency(int foodCount)` → 식량 `EMERGENCY_THRESHOLD` (기본 1) 이하
- 우선순위: 주변 수확 가능 작물 > 주변 동물 > 먼 곳 탐색
- status code: `"food:emergency:action=<type>"`

**추가 필드/메서드**:
```
static final int EMERGENCY_THRESHOLD = 1
boolean isEmergency(int foodCount)
String determineEmergencyAction(boolean cropsNearby, boolean animalsNearby)
```

**테스트** (`gather/Farming/EmergencyFoodControllerTest.java`):
1. 식량 0, 작물 nearby → "food:emergency:action=harvest"
2. 식량 0, 동물 nearby → "food:emergency:action=hunt"
3. 식량 5 → isEmergency = false

---

### B-12. 식량 비축 목표

**파일**: `gather/Farming/FoodStockpileGoal.java` (신규)

**목표**:
- 항상 최소 식량 유지 (`MIN_STOCKPILE` = 10)
- `needsRestocking(int currentFood)` → boolean
- `getRestockAmount(int currentFood)` → 보충 필요량
- status code: `"food:restock_needed:amount=<n>"`

**추가 필드/메서드**:
```
static final int MIN_STOCKPILE = 10
static final int TARGET_STOCKPILE = 20
boolean needsRestocking(int currentFood)
int getRestockAmount(int currentFood)
```

**테스트** (`gather/Farming/FoodStockpileGoalTest.java`):
1. 현재 5 → needsRestocking=true, amount=15 (목표 20)
2. 현재 25 → needsRestocking=false
3. 현재 10 → needsRestocking=false (최소 충족)

---

### B-13. 식량 소비 통계

**파일**: `gather/Farming/FoodConsumptionTracker.java` (신규)

**목표**:
- 식량 소비량 추적 (종류별/시간대별)
- `recordConsumption(String foodItem, long tick)` → 소비 기록
- `getDailyConsumption(long currentTick)` → 최근 24000틱 소비량
- `getMostConsumed()` → 가장 많이 소비한 식량

**추가 필드/메서드**:
```
static final long DAY_TICKS = 24000L
record ConsumptionEntry(String foodItem, long tick)
List<ConsumptionEntry> entries
void recordConsumption(String foodItem, long tick)
int getDailyConsumption(long currentTick)
Optional<String> getMostConsumed()
```

**테스트** (`gather/Farming/FoodConsumptionTrackerTest.java`):
1. 하루 동안 빵 3, 스테이크 2 소비 → 일일 소비 5
2. 가장 많이 소비한 것 → "bread"
3. 기록 없음 → 0, Optional.empty()

---

### B-14. 식량 제작 자동화

**파일**: `gather/Farming/AutoCookingController.java` (신규)

**목표**:
- 화로에 고기 자동 굽기 판단
- `shouldCook(Map<String, Integer> rawFood, Map<String, Integer> cookedFood)` → boolean
- 생고기 `COOK_THRESHOLD` (기본 3) 개 이상 + 화로 가용 → 자동 굽기
- status code: `"cooking:auto_start:item=<rawItem>:count=<n>"`

**추가 필드/메서드**:
```
static final int COOK_THRESHOLD = 3
static final Map<String, String> COOK_MAP = Map.of("raw_beef", "cooked_beef", "raw_porkchop", "cooked_porkchop", "raw_chicken", "cooked_chicken")
boolean shouldCook(Map<String, Integer> rawFood)
Optional<String> getBestItemToCook(Map<String, Integer> rawFood)
```

**테스트** (`gather/Farming/AutoCookingControllerTest.java`):
1. raw_beef 5개 → shouldCook = true
2. raw_beef 2개 → shouldCook = false
3. 여러 생고기 → 가장 많은 것 선택

---

### B-15. 식량 관련 POI 관리

**파일**: `gather/Farming/FoodPOIManager.java` (신규)

**목표**:
- 밭/축사/낚시터 POI 등록 및 관리
- `registerPOI(String type, BlockPos pos)` → POI 등록 (type: "farm"/"pen"/"fishing_spot")
- `getNearestPOI(String type, BlockPos current)` → 가장 가까운 해당 타입 POI
- 최대 `MAX_POIS_PER_TYPE` (기본 5) 개

**추가 필드/메서드**:
```
static final int MAX_POIS_PER_TYPE = 5
Map<String, List<BlockPos>> pois
void registerPOI(String type, BlockPos pos)
Optional<BlockPos> getNearestPOI(String type, BlockPos current)
List<BlockPos> getPOIs(String type)
```

**테스트** (`gather/Farming/FoodPOIManagerTest.java`):
1. farm POI 등록 후 nearest → 정확한 위치
2. 타입별 독립 관리 확인
3. 5개 초과 → 가장 먼 것 제거

---

## C. 동물 생태계 완전 자동화 (10가지)

### C-01. 동물 인구 관리 계획

**파일**: `gather/Animal/AnimalPopulationPlanner.java` (신규)

**목표**:
- 종별 목표 마리수 관리
- `setTargetPopulation(String animalType, int target)` → 목표 설정
- `getPopulationStatus(String animalType, int current)` → "under"/"optimal"/"over"
- 기본 목표: `DEFAULT_TARGET` (기본 4마리)

**추가 필드/메서드**:
```
static final int DEFAULT_TARGET = 4
Map<String, Integer> targets
void setTargetPopulation(String animalType, int target)
String getPopulationStatus(String animalType, int current)
int getTargetPopulation(String animalType)
```

**테스트** (`gather/Animal/AnimalPopulationPlannerTest.java`):
1. 목표 4, 현재 2 → "under"
2. 목표 4, 현재 4 → "optimal"
3. 목표 4, 현재 8 → "over"

---

### C-02. 자동 번식 스케줄

**파일**: `gather/Animal/AutoBreedScheduler.java` (신규)

**목표**:
- 번식 쿨다운 끝난 동물 자동 번식 시작
- `BREED_COOLDOWN` (기본 6000틱) 추적
- `canBreed(String animalType, long currentTick)` → 쿨다운 확인
- `scheduleBreed(String animalType, long currentTick)` → 번식 예약

**추가 필드/메서드**:
```
static final long BREED_COOLDOWN = 6000L
Map<String, Long> lastBreedTicks
boolean canBreed(String animalType, long currentTick)
String scheduleBreed(String animalType, long currentTick)
```

**테스트** (`gather/Animal/AutoBreedSchedulerTest.java`):
1. 쿨다운 경과 → canBreed = true
2. 쿨다운 내 → canBreed = false
3. 첫 번식 (기록 없음) → canBreed = true

---

### C-03. 먹이 재고 → 번식 가능 횟수 계산

**파일**: `gather/Animal/BreedingFeedCalculator.java` (신규)

**목표**:
- 보유 먹이로 번식 가능 횟수 계산
- `calculateBreedCount(String animalType, Map<String, Integer> inventory)` → 가능 횟수
- 번식 1회당 먹이 `FEED_PER_BREED` (기본 2) 개 필요
- 먹이 매핑: cow→wheat, pig→carrot, chicken→seeds, sheep→wheat

**추가 필드/메서드**:
```
static final int FEED_PER_BREED = 2
static final Map<String, String> ANIMAL_FEED = Map.of("cow", "wheat", "pig", "carrot", "chicken", "seeds", "sheep", "wheat")
int calculateBreedCount(String animalType, Map<String, Integer> inventory)
String getFeedItem(String animalType)
```

**테스트** (`gather/Animal/BreedingFeedCalculatorTest.java`):
1. wheat 6개 → cow 번식 3회
2. wheat 1개 → cow 번식 0회
3. 매핑 없는 동물 → 0회

---

### C-04. 새끼 성장 추적

**파일**: `gather/Animal/BabyGrowthTracker.java` (신규)

**목표**:
- 새끼 탄생 시 성장 추적 시작
- `registerBaby(String animalType, long bornTick)` → 새끼 등록
- `getGrownBabies(long currentTick)` → 성체가 된 새끼 리스트 (`GROWTH_TIME` = 24000틱)
- status code: `"animal:grown:<animalType>"`

**추가 필드/메서드**:
```
static final long GROWTH_TIME = 24000L
record BabyRecord(String animalType, long bornTick)
List<BabyRecord> babies
void registerBaby(String animalType, long bornTick)
List<String> getGrownBabies(long currentTick)
```

**테스트** (`gather/Animal/BabyGrowthTrackerTest.java`):
1. 24000틱 경과 → grown 리스트에 포함
2. 12000틱 경과 → 아직 아님
3. 여러 새끼 중 성체만 반환

---

### C-05. 동물 건강 모니터링

**파일**: `gather/Animal/AnimalHealthMonitor.java` (신규)

**목표**:
- 축사 근처 적 감지 → 동물 보호 태스크 생성
- `checkThreats(BlockPos penPos, List<Entity> nearbyEntities)` → 위협 리스트
- 위협 엔티티: zombie, wolf (길들이지 않은), skeleton
- 위협 감지 반경: `THREAT_RANGE` (기본 16블록)

**추가 필드/메서드**:
```
static final int THREAT_RANGE = 16
static final Set<String> THREAT_ENTITIES = Set.of("zombie", "wolf", "skeleton")
List<Entity> checkThreats(BlockPos penPos, List<Entity> nearbyEntities)
String generateAlertCode(String threatType, int count)
```

**테스트** (`gather/Animal/AnimalHealthMonitorTest.java`):
1. 좀비 2마리 범위 내 → 위협 감지
2. 길든 늑대 → 위협 아님
3. 범위 밖 적 → 무시

---

### C-06. 양모/우유/달걀 수집 자동화

**파일**: `gather/Animal/AnimalProductCollector.java` (신규)

**목표**:
- 동물 자원 수집 자동화 판단
- `shouldCollect(String productType, int currentStock)` → 재고 `COLLECT_THRESHOLD` (기본 5) 이하
- 수집 대상: wool(가위 필요), milk(양동이 필요), egg(자동 드롭)
- 도구 보유 여부 확인

**추가 필드/메서드**:
```
static final int COLLECT_THRESHOLD = 5
static final Map<String, String> REQUIRED_TOOLS = Map.of("wool", "shears", "milk", "bucket")
boolean shouldCollect(String productType, int currentStock)
boolean hasRequiredTool(String productType, Map<String, Integer> inventory)
```

**테스트** (`gather/Animal/AnimalProductCollectorTest.java`):
1. wool 재고 3, 가위 보유 → shouldCollect = true
2. wool 재고 10 → shouldCollect = false
3. milk 수집, 양동이 없음 → hasRequiredTool = false

---

### C-07. 과밀 방지 자동 조절

**파일**: `gather/Animal/OvercrowdingController.java` (신규)

**목표**:
- 구역 내 동물 수가 `MAX_ANIMALS_PER_PEN` (기본 10) 초과 → 경고
- `checkOvercrowding(int animalCount)` → status code 또는 null
- 과밀 시 번식 중지 + 도축 추천
- status code: `"animal:overcrowded:count=<n>:max=<max>"`

**추가 필드/메서드**:
```
static final int MAX_ANIMALS_PER_PEN = 10
Optional<String> checkOvercrowding(int animalCount)
boolean shouldStopBreeding(int animalCount)
```

**테스트** (`gather/Animal/OvercrowdingControllerTest.java`):
1. 동물 15마리 → 과밀 경고
2. 동물 8마리 → null
3. 과밀 시 shouldStopBreeding = true

---

### C-08. 동물 탈출 감지 → 울타리 수리

**파일**: `gather/Animal/EscapeDetector.java` (신규)

**목표**:
- 축사 밖 동물 감지 → 울타리 수리 태스크 생성
- `detectEscapees(BlockPos penCenter, int penRadius, List<AnimalPos> animals)` → 탈출 동물 리스트
- 축사 중심에서 `penRadius` 밖 동물 = 탈출
- status code: `"animal:escaped:<type>:count=<n>"`

**추가 필드/메서드**:
```
record AnimalPos(String type, BlockPos pos)
List<AnimalPos> detectEscapees(BlockPos penCenter, int penRadius, List<AnimalPos> animals)
String generateRepairTask(BlockPos penCenter)
```

**테스트** (`gather/Animal/EscapeDetectorTest.java`):
1. 범위 밖 동물 2마리 → 탈출 감지
2. 모두 범위 내 → 빈 리스트
3. 빈 동물 리스트 → 빈 리스트

---

### C-09. 동물 분류 (번식용/자원용/식용)

**파일**: `gather/Animal/AnimalClassifier.java` (신규)

**목표**:
- 동물을 용도별 분류
- `classify(String animalType, int currentCount, int targetCount)` → "breeding"/"resource"/"food"
- 목표 미만 → "breeding" (번식 우선), 목표 초과 → "food" (도축 가능), 나머지 → "resource" (자원 수집)

**추가 필드/메서드**:
```
String classify(String animalType, int currentCount, int targetCount)
Map<String, List<String>> classifyAll(Map<String, Integer> populations, Map<String, Integer> targets)
```

**테스트** (`gather/Animal/AnimalClassifierTest.java`):
1. 현재 2, 목표 4 → "breeding"
2. 현재 4, 목표 4 → "resource"
3. 현재 8, 목표 4 → "food"

---

### C-10. 동물 관리 보고서

**파일**: `gather/Animal/AnimalManagementReporter.java` (신규)

**목표**:
- 동물 관리 상태 종합 보고서
- `generateReport(Map<String, Integer> populations, Map<String, Integer> targets)` → status code
- 형식: `"animal:report:<type>=<count>/<target>"`
- 전체 건강 등급: HEALTHY(모두 optimal), WARNING(1종 이상 under), CRITICAL(과밀 or 멸종 위기)

**추가 필드/메서드**:
```
List<String> generateReport(Map<String, Integer> populations, Map<String, Integer> targets)
String getOverallGrade(Map<String, Integer> populations, Map<String, Integer> targets)
```

**테스트** (`gather/Animal/AnimalManagementReporterTest.java`):
1. 모든 종 목표 달성 → grade HEALTHY
2. cow 0마리 → grade CRITICAL
3. 보고서 형식 확인

---

## D. 유틸리티 완전 자동화 (10가지)

### D-01. 화로 연료 자동 관리

**파일**: `gather/Utility/FurnaceFuelManager.java` (신규)

**목표**:
- 화로 연료 자동 보충 판단
- `needsFuel(int currentFuelItems)` → 연료 `FUEL_LOW_THRESHOLD` (기본 3) 이하
- 연료 우선순위: coal > charcoal > planks
- status code: `"furnace:fuel_low:current=<n>"`

**추가 필드/메서드**:
```
static final int FUEL_LOW_THRESHOLD = 3
static final List<String> FUEL_PRIORITY = List.of("coal", "charcoal", "planks")
boolean needsFuel(int currentFuelItems)
String getBestFuel(Map<String, Integer> inventory)
```

**테스트** (`gather/Utility/FurnaceFuelManagerTest.java`):
1. 연료 2개 → needsFuel = true
2. 연료 5개 → needsFuel = false
3. coal, planks 보유 → coal 우선 선택

---

### D-02. 화로 제련 큐

**파일**: `gather/Utility/SmeltingQueue.java` (신규)

**목표**:
- 여러 아이템 순차 제련 큐 관리
- `enqueue(String item, int count)` → 큐에 추가
- `dequeue()` → 다음 제련할 아이템
- 최대 큐 크기: `MAX_QUEUE_SIZE` (기본 10)

**추가 필드/메서드**:
```
static final int MAX_QUEUE_SIZE = 10
record SmeltJob(String item, int count)
Queue<SmeltJob> queue
boolean enqueue(String item, int count)
Optional<SmeltJob> dequeue()
int getQueueSize()
```

**테스트** (`gather/Utility/SmeltingQueueTest.java`):
1. enqueue 3개 → dequeue 순서 보장 (FIFO)
2. 10개 초과 enqueue → false
3. 빈 큐 dequeue → Optional.empty()

---

### D-03. 침대 위치 기억 → 자동 수면

**파일**: `gather/Utility/BedLocationManager.java` (신규)

**목표**:
- 침대 위치 기억 및 밤에 자동 수면 판단
- `registerBed(BlockPos pos)` → 침대 위치 등록
- `shouldSleep(long timeOfDay)` → 밤(`SLEEP_TIME` = 12542틱 이후)이면 true
- `getBedLocation()` → 등록된 침대 위치

**추가 필드/메서드**:
```
static final long SLEEP_TIME = 12542L
private BlockPos bedPos
void registerBed(BlockPos pos)
boolean shouldSleep(long timeOfDay)
Optional<BlockPos> getBedLocation()
```

**테스트** (`gather/Utility/BedLocationManagerTest.java`):
1. 밤 시간 + 침대 등록 → shouldSleep = true
2. 낮 시간 → shouldSleep = false
3. 침대 미등록 → getBedLocation = Optional.empty()

---

### D-04. 인챈트 테이블 활용

**파일**: `gather/Utility/EnchantmentController.java` (신규)

**목표**:
- 경험치 충분 시 인챈트 판단
- `shouldEnchant(int experienceLevel, boolean hasEnchantTable)` → 경험치 `MIN_ENCHANT_LEVEL` (기본 15) 이상
- 인챈트 대상 우선순위: pickaxe > sword > armor
- status code: `"enchant:ready:level=<n>:target=<item>"`

**추가 필드/메서드**:
```
static final int MIN_ENCHANT_LEVEL = 15
static final List<String> ENCHANT_PRIORITY = List.of("pickaxe", "sword", "chestplate", "helmet")
boolean shouldEnchant(int experienceLevel, boolean hasEnchantTable)
Optional<String> getBestTarget(Map<String, Integer> equipment)
```

**테스트** (`gather/Utility/EnchantmentControllerTest.java`):
1. 레벨 20 + 테이블 있음 → shouldEnchant = true
2. 레벨 10 → shouldEnchant = false
3. 장비 중 pickaxe 우선 선택

---

### D-05. 모루 수리 활용

**파일**: `gather/Utility/AnvilRepairController.java` (신규)

**목표**:
- 장비 내구도 낮을 때 모루 수리 판단
- `shouldRepair(int durabilityPercent)` → 내구도 `REPAIR_THRESHOLD` (기본 20%) 이하
- 수리 재료 확인 (다이아 장비 → 다이아몬드 필요)
- status code: `"repair:needed:<item>:durability=<percent>%"`

**추가 필드/메서드**:
```
static final int REPAIR_THRESHOLD = 20
boolean shouldRepair(int durabilityPercent)
String getRepairMaterial(String itemType)
boolean hasRepairMaterial(String itemType, Map<String, Integer> inventory)
```

**테스트** (`gather/Utility/AnvilRepairControllerTest.java`):
1. 내구도 15% → shouldRepair = true
2. 내구도 50% → shouldRepair = false
3. diamond_pickaxe → 수리 재료 = "diamond"

---

### D-06. 양조대 활용

**파일**: `gather/Utility/BrewingController.java` (신규)

**목표**:
- 물약 제조 판단 및 레시피 관리
- `canBrew(String potionType, Map<String, Integer> inventory)` → 재료 확인
- 우선 물약: healing > strength > swiftness
- status code: `"brewing:start:<potionType>"`

**추가 필드/메서드**:
```
record BrewingRecipe(String potionType, Map<String, Integer> ingredients)
static final List<String> POTION_PRIORITY = List.of("healing", "strength", "swiftness")
boolean canBrew(String potionType, Map<String, Integer> inventory)
Optional<String> getBestPotion(Map<String, Integer> inventory)
```

**테스트** (`gather/Utility/BrewingControllerTest.java`):
1. healing 재료 보유 → canBrew = true
2. 재료 부족 → canBrew = false
3. 여러 물약 가능 → healing 우선

---

### D-07. 유틸리티 블록 자동 탐색/등록

**파일**: `gather/Utility/UtilityBlockScanner.java` (신규)

**목표**:
- 주변 유틸리티 블록 자동 감지 및 POI 등록
- 대상: crafting_table, furnace, enchanting_table, anvil, brewing_stand
- `scanNearby(BlockPos center, int radius)` → 발견된 블록 리스트
- 스캔 반경: `SCAN_RADIUS` (기본 16블록)

**추가 필드/메서드**:
```
static final int SCAN_RADIUS = 16
static final Set<String> UTILITY_BLOCKS = Set.of("crafting_table", "furnace", "enchanting_table", "anvil", "brewing_stand")
Map<String, BlockPos> knownUtilities
List<UtilityBlock> scanNearby(BlockPos center)
void registerUtility(String type, BlockPos pos)
Optional<BlockPos> getNearest(String type, BlockPos current)
```

**테스트** (`gather/Utility/UtilityBlockScannerTest.java`):
1. 범위 내 furnace → 등록 및 반환
2. 이미 등록된 블록 → 중복 등록 방지
3. 범위 밖 → 무시

---

### D-08. 유틸리티 작업 체인

**파일**: `gather/Utility/UtilityChainExecutor.java` (신규)

**목표**:
- 유틸리티 작업 연쇄 실행 (예: "제련하고 잠자기")
- `buildChain(List<String> actions)` → 작업 체인 구성
- 체인 실행 순서 보장 (이전 작업 완료 후 다음)
- 최대 `MAX_CHAIN_LENGTH` (기본 5) 단계

**추가 필드/메서드**:
```
static final int MAX_CHAIN_LENGTH = 5
private final Queue<String> chain
boolean buildChain(List<String> actions)
Optional<String> getNextAction()
boolean isChainComplete()
void clearChain()
```

**테스트** (`gather/Utility/UtilityChainExecutorTest.java`):
1. ["smelt", "sleep"] → 순서대로 반환
2. 5개 초과 → false
3. 체인 완료 → isChainComplete = true

---

### D-09. 유틸리티 블록 수리/교체 감지

**파일**: `gather/Utility/UtilityBlockHealthChecker.java` (신규)

**목표**:
- 유틸리티 블록 사라짐/파괴 감지
- `checkHealth(Map<String, BlockPos> knownUtilities)` → 사라진 블록 리스트
- 사라진 블록 → 교체 태스크 생성
- status code: `"utility:missing:<type>:pos=<x>,<y>,<z>"`

**추가 필드/메서드**:
```
List<String> checkHealth(Map<String, BlockPos> knownUtilities)
String generateReplaceTask(String type, BlockPos pos)
```

**테스트** (`gather/Utility/UtilityBlockHealthCheckerTest.java`):
1. 등록된 블록 사라짐 → missing 리스트에 포함
2. 모든 블록 정상 → 빈 리스트
3. status code 형식 확인

---

### D-10. 유틸리티 사용 통계

**파일**: `gather/Utility/UtilityUsageTracker.java` (신규)

**목표**:
- 유틸리티 블록 사용 빈도 추적
- `recordUsage(String utilityType, long tick)` → 사용 기록
- `getMostUsed()` → 가장 많이 사용한 유틸리티
- `getUsageCount(String utilityType)` → 총 사용 횟수

**추가 필드/메서드**:
```
Map<String, Integer> usageCounts
void recordUsage(String utilityType, long tick)
Optional<String> getMostUsed()
int getUsageCount(String utilityType)
List<String> generateReport()
```

**테스트** (`gather/Utility/UtilityUsageTrackerTest.java`):
1. furnace 5회, crafting_table 3회 → mostUsed = "furnace"
2. 기록 없음 → Optional.empty()
3. 보고서 형식 확인

## 체크리스트

- [ ] A-01. 거래 이익 최적화 엔진
- [ ] A-02. 상인 가격 데이터베이스
- [ ] A-03. 거래 루트 최적화
- [ ] A-04. 에메랄드 수입/지출 추적
- [ ] A-05. 거래 목표 설정
- [ ] A-06. 이익률 높은 아이템 자동 감지
- [ ] A-07. 거래 타이밍 최적화
- [ ] A-08. 거래 실패 비용 계산
- [ ] A-09. 순환 경제 시스템
- [ ] A-10. 거래 보고서 자동 생성
- [ ] A-11. 희귀 거래 알림
- [ ] A-12. 거래 예약 시스템
- [ ] A-13. 상인 탐색 자동화
- [ ] A-14. 거래 히스토리 분석
- [ ] A-15. 경제 상태 요약
- [ ] B-01. 식량 수급 예측
- [ ] B-02. 식량 부족 시 자동 농사 시작
- [ ] B-03. 식량 종류 다양화
- [ ] B-04. 요리 레시피 활용
- [ ] B-05. 식량 저장소 관리
- [ ] B-06. 식량 공유
- [ ] B-07. 식량 품질 순위
- [ ] B-08. 동물 도축 판단
- [ ] B-09. 낚시 시스템 연동
- [ ] B-10. 식량 만료 개념
- [ ] B-11. 식량 긴급 조달
- [ ] B-12. 식량 비축 목표
- [ ] B-13. 식량 소비 통계
- [ ] B-14. 식량 제작 자동화
- [ ] B-15. 식량 관련 POI 관리
- [ ] C-01. 동물 인구 관리 계획
- [ ] C-02. 자동 번식 스케줄
- [ ] C-03. 먹이 재고 → 번식 가능 횟수 계산
- [ ] C-04. 새끼 성장 추적
- [ ] C-05. 동물 건강 모니터링
- [ ] C-06. 양모/우유/달걀 수집 자동화
- [ ] C-07. 과밀 방지 자동 조절
- [ ] C-08. 동물 탈출 감지 → 울타리 수리
- [ ] C-09. 동물 분류 (번식용/자원용/식용)
- [ ] C-10. 동물 관리 보고서
- [ ] D-01. 화로 연료 자동 관리
- [ ] D-02. 화로 제련 큐
- [ ] D-03. 침대 위치 기억 → 자동 수면
- [ ] D-04. 인챈트 테이블 활용
- [ ] D-05. 모루 수리 활용
- [ ] D-06. 양조대 활용
- [ ] D-07. 유틸리티 블록 자동 탐색/등록
- [ ] D-08. 유틸리티 작업 체인
- [ ] D-09. 유틸리티 블록 수리/교체 감지
- [ ] D-10. 유틸리티 사용 통계

- [ ] 전체 빌드 통과
- [ ] STATE.md 업데이트

# CODEX4 품질 패치 지시서 (V1/V2 이후 실행)

> V1, V2에서 만든 파일들 중 빈 껍데기(스텁)를 실제 동작하는 코드로 교체한다.
> 기존 테스트가 통과하도록 소스 코드를 수정한다.

## 절대 규칙
1. 질문하지 마라. 가장 안전한 방향으로 구현.
2. RegistryLexicon에 키워드 추가 금지.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox 제한). 컴파일 에러 방지에 집중: import 확인, 타입 일치, 존재하는 메서드만 호출. float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: gather/Farming*, gather/Animal*, gather/Trade*, gather/Utility*
6. 하드코딩 금지 — static final 상수.
7. 멈추지 마라. 하나 끝나면 다음으로.
8. 에러 시 스스로 해결. 못 하면 TODO 주석 남기고 다음으로.
9. **새 파일을 만들지 마라. 기존 파일만 수정하라.**
10. **테스트 파일을 수정하지 마라. 소스 코드를 테스트에 맞춰라.**

---

## 작업 방식

각 스텁 파일에 대해:
1. 파일을 읽는다
2. 같은 패키지의 다른 구현 완료된 파일을 참고한다
3. emitCode() 한 줄 대신 실제 비즈니스 로직을 구현한다
4. 필요한 Minecraft import를 추가한다 (net.minecraft.*)
5. CompanionEntity나 다른 컨트롤러와 상호작용하는 실제 로직을 넣는다

---

## 메가 체크리스트
- [x] A-001 ~ A-014: gather/Farming* 스텁 실체화 (14개)
- [x] B-015 ~ B-024: gather/Animal* 스텁 실체화 (10개)
- [x] C-025 ~ C-059: gather/Trade* 스텁 실체화 (35개)
- [x] D-060 ~ D-096: gather/Utility* 스텁 실체화 (37개)
- [x] F-097 ~ F-115: 테스트 실패 수정 (소스 코드 수정으로)

> 진행 메모 (2026-03-18): `A-001~A-014`, `B-015~B-024`, `C-025~C-059`, `D-060~D-096` 스텁 실체화와 `F-097~F-115` hidden/지시서 테스트 계약 보정까지 소스 반영 완료. build/test는 지시서 규칙에 따라 시도하지 않음.

---

## A. gather/Farming* 스텁 실체화 (001-014)

### 001. FarmingAreaOptimizer.java — 농지 면적 최적화
- **파일**: `src/main/java/dev/aicompanion/mod/gather/FarmingAreaOptimizer.java` (12줄)
- **작업**: 기존 calculateOptimalArea/emitCode 보강 — `getEfficiencyRating(int area, int yield)` — 면적 대비 수확 효율 등급. `shouldExpand(int currentArea, int demand, float currentYield)` — 확장 필요 여부. `getWaterCoverage(int area, int waterSources)` — 수원 커버리지 비율 (수원 1개당 9x9).

### 002. FarmingCompanionSkill.java — 농사 동반자 스킬
- **파일**: `src/main/java/dev/aicompanion/mod/gather/FarmingCompanionSkill.java` (13줄)
- **작업**: `getSkillLevel(int totalHarvests)` — 수확 횟수 기반 스킬 레벨 NOVICE(<50)/BASIC(<200)/SKILLED(<500)/EXPERT(500+). `getSpeedBonus(int skillLevel)` — 레벨별 속도 보너스. `getYieldBonus(int skillLevel)` — 수확량 보너스. `emitCode(String level, int harvests)` — status code.

### 003. FarmingAnimalProofing.java — 동물 침입 방지
- **파일**: `src/main/java/dev/aicompanion/mod/gather/FarmingAnimalProofing.java` (14줄)
- **작업**: `isProtected(boolean hasFence, boolean hasGate, int gapCount)` — 울타리/문/틈새 기반 보호 여부. `getVulnerabilities(boolean hasFence, boolean hasGate, int gaps)` — 취약점 목록. `getRepairPriority(int gapCount)` — 수리 우선도. `emitCode(boolean protected_, int gaps)` — status code.

### 004. FarmingSystemHealthCheck.java — 농사 시스템 건강 체크
- **파일**: `src/main/java/dev/aicompanion/mod/gather/FarmingSystemHealthCheck.java` (15줄)
- **작업**: `check(int waterSources, int lightLevel, boolean hasFence, int cropCount, int deadCrops)` — 수원/조명/울타리/작물 상태 종합 점검. `getHealthScore(int water, int light, int dead, int total)` — 건강 점수 0~100. `getRecommendations(int score)` — 개선 추천 status code.

### 005. FarmingFieldCreator.java — 농지 생성
- **파일**: `src/main/java/dev/aicompanion/mod/gather/FarmingFieldCreator.java` (16줄)
- **작업**: `planField(int width, int depth, String cropType)` — 농지 레이아웃 계획. `getWaterPositions(int width, int depth)` — 수원 최적 배치 좌표. `getSoilBlocks(int width, int depth, int waterSources)` — 필요 경작 블록 수. `emitCode(int width, int depth, String crop)` — status code.

### 006. FarmingModeSelector.java — 농사 모드 선택
- **파일**: `src/main/java/dev/aicompanion/mod/gather/FarmingModeSelector.java` (16줄)
- **작업**: `selectMode(int foodStock, int emeraldNeed, boolean hasBreedingAnimals)` — 식량 부족=SURVIVAL, 에메랄드 필요=PROFIT, 동물 있음=MIXED 모드 선택. `getModeDescription(String mode)` — 모드별 설명 status code. `shouldSwitchMode(String current, int foodStock)` — 모드 전환 필요 여부.

### 007. FarmingPatrol.java — 농지 순찰
- **파일**: `src/main/java/dev/aicompanion/mod/gather/FarmingPatrol.java` (16줄)
- **작업**: `getPatrolRoute(int fieldWidth, int fieldDepth)` — 순찰 경로 (지그재그 패턴). `shouldHarvest(String cropStage)` — 수확 시기 판단 (MATURE만). `getPatrolInterval()` — 순찰 간격 (기본 600틱). `emitCode(int fieldsChecked, int readyCrops)` — status code.

### 008. FarmingSecuritySystem.java — 농지 보안 시스템
- **파일**: `src/main/java/dev/aicompanion/mod/gather/FarmingSecuritySystem.java` (17줄)
- **작업**: `checkSecurity(boolean hasFence, boolean hasLighting, boolean hasScarecrow, int nearbyHostiles)` — 보안 점수 0~100. `getAlertLevel(int hostiles, boolean isNight)` — SAFE/CAUTION/DANGER. `getSecurityUpgrade(int currentScore)` — 다음 업그레이드 추천. `emitCode(int score, String alert)` — status code.

### 009. FarmingBoneMealController.java — 뼛가루 사용 제어
- **파일**: `src/main/java/dev/aicompanion/mod/gather/FarmingBoneMealController.java` (18줄)
- **작업**: `shouldUseBoneMeal(String cropStage, int boneMealCount, int urgency)` — 성장 단계/보유량/긴급도 기반 사용 판단. `getUsagePriority(List<String> crops, List<String> stages)` — 성장 느린 작물 우선. `estimateGrowthBoost(String crop)` — 성장 촉진 효과. `emitCode(int used, int remaining)` — status code.

### 010. FarmingFertilizer.java — 비료 관리
- **파일**: `src/main/java/dev/aicompanion/mod/gather/FarmingFertilizer.java` (18줄)
- **작업**: `canFertilize(String cropType, int boneMealCount)` — 비료 사용 가능 여부. `getGrowthMultiplier(String fertilizerType)` — 비료별 성장 배율. `calculateNeeded(int cropCount, String fertilizerType)` — 필요 비료 수. `emitCode(String fertilizer, int used, int cropCount)` — status code.

### 011. FarmingFieldRepair.java — 농지 수리
- **파일**: `src/main/java/dev/aicompanion/mod/gather/FarmingFieldRepair.java` (18줄)
- **작업**: `detectDamage(int trampledBlocks, int driedBlocks, int brokenFences)` — 손상 감지. `getRepairPriority(int trampled, int dried, int broken)` — 수원>울타리>경작지 우선순위. `estimateRepairCost(int damaged)` — 수리 비용. `emitCode(int damaged, int repaired)` — status code.

### 012. FarmingWaterFlowAnalyzer.java — 수류 분석
- **파일**: `src/main/java/dev/aicompanion/mod/gather/FarmingWaterFlowAnalyzer.java` (18줄)
- **작업**: `analyzeFlow(int waterSources, int fieldWidth, int fieldDepth)` — 수류 도달 범위 분석 (수원 1개 = 4블록 반경). `getDeadZones(int width, int depth, int waterSources)` — 수류 미도달 영역. `getOptimalWaterCount(int width, int depth)` — 최적 수원 수. `emitCode(int sources, int coverage)` — status code.

### 013. FarmingMultiLevelPlanner.java — 다층 농지 계획
- **파일**: `src/main/java/dev/aicompanion/mod/gather/FarmingMultiLevelPlanner.java` (19줄)
- **작업**: `planLevels(int availableHeight, int fieldsNeeded)` — 다층 농지 레벨 수 계산 (층당 3블록 높이). `getLevelLayout(int level, int width, int depth)` — 층별 레이아웃. `estimateTotalYield(int levels, int areaPerLevel, float yieldPerBlock)` — 총 수확량 추정. `emitCode(int levels, int totalArea)` — status code.

### 014. FarmingSurplusStorage.java — 잉여 농산물 저장
- **파일**: `src/main/java/dev/aicompanion/mod/gather/FarmingSurplusStorage.java` (20줄)
- **작업**: `calculateSurplus(int harvested, int consumed, int reserved)` — 잉여량 계산. `getStorageNeeded(int surplus)` — 필요 상자 수 (상자 1개 = 27스택). `shouldSell(int surplus, int emeraldPrice)` — 판매 추천 여부. `getExpirationRisk(int storedDays)` — 부패 위험 (게임 메커닉 없으나 시뮬레이션). `emitCode(int surplus, int stored)` — status code.

---

## B. gather/Animal* 스텁 실체화 (015-024)

### 015. AnimalProductStorage.java — 동물 생산물 저장
- **파일**: `src/main/java/dev/aicompanion/mod/gather/AnimalProductStorage.java` (16줄)
- **작업**: `recordProduct(String productType, int amount)` — 생산물 기록 (우유, 양털, 달걀, 가죽). `getStock(String productType)` — 재고량. `getTotalProducts()` — 총 생산물 수. `shouldCollect(String product, int currentStock, int maxStock)` — 수집 필요 여부. `emitCode(String product, int collected)` — status code.

### 016. AnimalPenSecurityChecker.java — 축사 보안 검사
- **파일**: `src/main/java/dev/aicompanion/mod/gather/AnimalPenSecurityChecker.java` (17줄)
- **작업**: `checkSecurity(boolean hasFence, boolean hasGate, int fenceGaps, int lightLevel)` — 울타리/문/틈새/조명 기반 보안 점수. `getEscapeRisk(int gaps, int animalCount)` — 탈출 위험도. `getMobAttackRisk(int lightLevel, boolean isNight)` — 몹 공격 위험. `emitCode(int securityScore, String risk)` — status code.

### 017. AnimalReportGenerator.java — 동물 보고서 생성
- **파일**: `src/main/java/dev/aicompanion/mod/gather/AnimalReportGenerator.java` (19줄)
- **작업**: `generate(Map<String, Integer> animalCounts, int totalFood, int penCount)` — 동물 현황 보고 status code. `getPopulationTrend(int current, int previous)` — GROWING/STABLE/DECLINING. `getFeedingStatus(int food, int animalCount)` — 먹이 상태. `getBreedingReadiness(Map<String, Integer> counts)` — 번식 가능 여부.

### 018. AnimalPenDetector.java — 축사 감지
- **파일**: `src/main/java/dev/aicompanion/mod/gather/AnimalPenDetector.java` (20줄)
- **작업**: `detectPen(boolean hasFencePerimeter, int enclosedArea, int animalCount)` — 축사 여부 판정 (울타리+동물). `getPenSize(int width, int depth)` — 축사 크기 SMALL/MEDIUM/LARGE. `isOvercrowded(int animalCount, int area)` — 과밀 여부 (동물 1마리당 4블록 필요). `emitCode(int pens, int animals)` — status code.

### 019. AnimalRelocator.java — 동물 이동
- **파일**: `src/main/java/dev/aicompanion/mod/gather/AnimalRelocator.java` (20줄)
- **작업**: `planRelocation(String animalType, BlockPos from, BlockPos to)` — 이동 경로 계획. `estimateTime(int distance, String animalType)` — 동물 종류별 이동 시간 (소=느림, 닭=빠름). `getLureItem(String animalType)` — 유인 아이템 (소=밀, 닭=씨앗, 돼지=당근). `emitCode(String animal, int distance)` — status code.

### 020. AnimalAlertSystem.java — 동물 경보 시스템
- **파일**: `src/main/java/dev/aicompanion/mod/gather/AnimalAlertSystem.java` (21줄)
- **작업**: `checkAlerts(int animalCount, int previousCount, boolean hostileNearby, int foodLevel)` — 동물 수 감소/적 접근/먹이 부족 경보. `getAlertLevel(int countDiff, boolean hostile)` — NONE/WARNING/CRITICAL. `getAlertMessage(String alertType, int value)` — 경보 status code. `shouldEmergencyAction(String alertLevel)` — 긴급 조치 필요 여부.

### 021. AnimalSlaughterDecider.java — 도축 판단
- **파일**: `src/main/java/dev/aicompanion/mod/gather/AnimalSlaughterDecider.java` (21줄)
- **작업**: `shouldSlaughter(String animalType, int count, int minBreedingPair, int foodNeed)` — 최소 번식쌍 유지하며 도축 판단. `getSlaughterCount(int total, int minKeep, int foodNeed)` — 도축 수량. `getPriority(Map<String, Integer> counts, int foodNeed)` — 종류별 도축 우선순위 (과잉 종 우선). `emitCode(String animal, int count)` — status code.

### 022. AnimalAutoFeeder.java — 자동 먹이 주기
- **파일**: `src/main/java/dev/aicompanion/mod/gather/AnimalAutoFeeder.java` (22줄)
- **작업**: `shouldFeed(String animalType, long lastFeedTick, long currentTick)` — 먹이 간격 기반 급여 판단. `getFeedItem(String animalType)` — 종류별 먹이 (소=밀, 닭=씨앗, 돼지=당근, 양=밀). `getFeedInterval(String animalType)` — 급여 간격. `calculateFoodNeeded(Map<String, Integer> animals, int days)` — 일수별 필요 먹이량. `emitCode(String animal, String food, int amount)` — status code.

### 023. AnimalFestival.java — 동물 축제 이벤트
- **파일**: `src/main/java/dev/aicompanion/mod/gather/AnimalFestival.java` (22줄)
- **작업**: `shouldHoldFestival(int totalAnimals, long daysSinceLastFestival)` — 동물 20마리 이상 + 30일 경과 시 축제. `getFestivalType(Map<String, Integer> animalCounts)` — 가장 많은 동물 종류 기반 축제 유형. `getCelebrationScore(int animals, int varieties)` — 축하 점수. `emitCode(String festivalType, int animals)` — status code.

### 024. AnimalGrowthTracker.java — 동물 성장 추적
- **파일**: `src/main/java/dev/aicompanion/mod/gather/AnimalGrowthTracker.java` (22줄)
- **작업**: `recordBirth(String animalType, long tick)` — 출생 기록. `getGrowthStage(long birthTick, long currentTick)` — BABY(0~24000틱)/JUVENILE/ADULT 성장 단계. `getTimeToAdult(long birthTick, long currentTick)` — 성인까지 남은 시간. `getPopulationGrowthRate(int births, int deaths, long period)` — 인구 증가율. `emitCode(String animal, String stage, int count)` — status code.

---

## C. gather/Trade* 스텁 실체화 (025-059)

### 025. TradeCalendar.java — 거래 시간표
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeCalendar.java` (9줄)
- **작업**: 기존 emitCode 보강 — `isTradeWindow(long worldTick)` — 거래 가능 시간대 (2000~9000틱). `getNextTradeWindow(long worldTick)` — 다음 거래 시간까지 틱. `getRestockCountdown(long lastRestockTick, long currentTick)` — 재입고 카운트다운 (2일주기 = 48000틱).

### 026. TradeGoalManager.java — 거래 목표 관리
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeGoalManager.java` (11줄)
- **작업**: `setGoal(String itemType, int targetAmount)` — 거래 목표 설정. `getProgress(String itemType, int currentAmount)` — 진행률 0.0~1.0. `isGoalMet(String itemType, int current, int target)` — 목표 달성 여부. `emitCode(String item, int progress, int target)` — status code.

### 027. TradeLearningShare.java — 거래 학습 공유
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeLearningShare.java` (11줄)
- **작업**: `recordTrade(String villagerType, String item, int price, boolean wasProfitable)` — 거래 결과 기록. `getAveragePrice(String item)` — 평균 거래가. `shareKnowledge()` — 학습 데이터 요약 status code. `emitCode(int tradesRecorded, int profitableRate)` — status code.

### 028. TradeQuestGenerator.java — 거래 퀘스트 생성
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeQuestGenerator.java` (11줄)
- **작업**: `generateQuest(String villagerType, int currentEmeralds)` — 상인 유형/보유 에메랄드 기반 퀘스트 생성. `getQuestDifficulty(int emeraldCost)` — EASY/MEDIUM/HARD. `getReward(String questType)` — 보상 추정. `emitCode(String quest, String difficulty)` — status code.

### 029. TradeRoutePlanner.java — 거래 경로 계획
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeRoutePlanner.java` (11줄)
- **작업**: `planRoute(List<BlockPos> villagerPositions, BlockPos start)` — 최단 순회 경로 (가장 가까운 우선). `estimateTravelTime(List<BlockPos> route)` — 총 이동 시간. `getNextStop(BlockPos current, List<BlockPos> remaining)` — 다음 방문지. `emitCode(int stops, int distance)` — status code.

### 030. TradeStatsVisualization.java — 거래 통계 시각화
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeStatsVisualization.java` (12줄)
- **작업**: `getTradeVolume(int totalTrades, int days)` — 일평균 거래량. `getProfitTrend(List<Integer> recentProfits)` — 수익 추세 RISING/STABLE/FALLING. `getTopTraded(Map<String, Integer> tradeCounts, int top)` — 최다 거래 아이템. `emitCode(int volume, String trend)` — status code.

### 031. TradeStrategyArmorer.java — 갑옷 장인 거래 전략
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeStrategyArmorer.java` (12줄)
- **작업**: `getBestTrade(int villagerLevel, int emeralds)` — 레벨별 최적 거래 (초반=철갑옷, 후반=다이아갑옷). `getTradeValue(String armorType)` — 갑옷 가치 점수. `shouldLevelUp(int currentLevel, int emeralds)` — 레벨업 투자 가치. `emitCode(String trade, int cost)` — status code.

### 032. TradeStrategyButcher.java — 도살자 거래 전략
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeStrategyButcher.java` (12줄)
- **작업**: `getBestTrade(int villagerLevel, int emeralds)` — 고기 판매로 에메랄드 수집 전략. `getSellableItems(Map<String, Integer> inventory)` — 판매 가능 고기류 목록. `getProfitPerItem(String meatType)` — 아이템당 수익. `emitCode(String trade, int profit)` — status code.

### 033. TradeStrategyCleric.java — 성직자 거래 전략
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeStrategyCleric.java` (12줄)
- **작업**: `getBestTrade(int villagerLevel, int emeralds)` — 썩은 살/엔더펄/레드스톤 거래 전략. `getEnchantmentValue(int level)` — 레벨별 거래 가치. `shouldBuyXpBottle(int currentXp, int price)` — 경험치 병 구매 가치. `emitCode(String trade, int cost)` — status code.

### 034. TradeStrategyFarmer.java — 농부 거래 전략
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeStrategyFarmer.java` (12줄)
- **작업**: `getBestTrade(int villagerLevel, int emeralds)` — 작물 판매 최적화 (밀/감자/당근/비트루트). `getMostProfitableCrop(Map<String, Integer> cropStock)` — 가장 수익 높은 작물. `getTradeRatio(String crop)` — 작물별 거래 비율. `emitCode(String crop, int sold)` — status code.

### 035. TradeStrategyFletcher.java — 화살 제작자 거래 전략
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeStrategyFletcher.java` (12줄)
- **작업**: `getBestTrade(int villagerLevel, int emeralds)` — 막대기→에메랄드, 에메랄드→화살 전략. `getArrowValue(String arrowType)` — 화살 종류별 가치. `shouldBuyBow(int currentBowDurability, int price)` — 활 구매 가치. `emitCode(String trade, int cost)` — status code.

### 036. TradeStrategyLeatherworker.java — 가죽 세공인 거래 전략
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeStrategyLeatherworker.java` (12줄)
- **작업**: `getBestTrade(int villagerLevel, int emeralds)` — 가죽→에메랄드 판매 전략. `getLeatherValue(int amount)` — 가죽 수량별 가치. `shouldBuyArmor(String armorType, boolean hasArmor)` — 가죽 갑옷 구매 가치. `emitCode(String trade, int cost)` — status code.

### 037. TradeStrategyLibrarian.java — 사서 거래 전략
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeStrategyLibrarian.java` (12줄)
- **작업**: `getBestTrade(int villagerLevel, int emeralds)` — 인챈트 책 구매 전략. `getBookValue(String enchantment, int level)` — 인챈트 가치 (보호/날카로움/효율 최고). `shouldBuyBook(String enchant, int price)` — 가성비 판단. `emitCode(String enchant, int level, int cost)` — status code.

### 038. TradeStrategyShepherd.java — 양치기 거래 전략
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeStrategyShepherd.java` (12줄)
- **작업**: `getBestTrade(int villagerLevel, int emeralds)` — 양털→에메랄드 전략. `getWoolValue(String color, int amount)` — 색상별 양털 가치. `shouldBuyBed(boolean hasBed, int price)` — 침대 구매 필요성. `emitCode(String trade, int cost)` — status code.

### 039. TradeStrategyToolsmith.java — 도구 대장장이 거래 전략
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeStrategyToolsmith.java` (12줄)
- **작업**: `getBestTrade(int villagerLevel, int emeralds)` — 도구 구매 최적화 (철→다이아). `getToolValue(String toolType, String material)` — 도구 가치. `shouldUpgradeTool(String currentMaterial, int price)` — 업그레이드 가치. `emitCode(String tool, int cost)` — status code.

### 040. TradeStrategyWeaponsmith.java — 무기 대장장이 거래 전략
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeStrategyWeaponsmith.java` (12줄)
- **작업**: `getBestTrade(int villagerLevel, int emeralds)` — 무기 구매 전략 (철검→다이아검). `getWeaponValue(String weaponType, String material)` — 무기 가치. `shouldBuyWeapon(String currentWeapon, String offered, int price)` — 구매 가치. `emitCode(String weapon, int cost)` — status code.

### 041. TradeVillageEconomySimulator.java — 마을 경제 시뮬레이터
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeVillageEconomySimulator.java` (12줄)
- **작업**: `simulate(int villagerCount, int tradeVolume, int daysPassed)` — 마을 경제 상태 시뮬레이션. `getPriceInflation(int tradeVolume, int supply)` — 거래량 대비 가격 인플레이션. `getEconomyHealth(int villagers, int trades)` — THRIVING/STABLE/DECLINING. `emitCode(String health, int inflation)` — status code.

### 042. TradeFailureReport.java — 거래 실패 보고
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeFailureReport.java` (13줄)
- **작업**: `report(String reason, String villagerType, String item, int attemptedPrice)` — 실패 사유별 보고 status code. `getFailureType(String reason)` — INSUFFICIENT_EMERALDS/OUT_OF_STOCK/HOSTILE_VILLAGE/NO_TRADE. `suggestFix(String failureType)` — 해결 방안 status code.

### 043. TradeSystemManager.java — 거래 시스템 관리
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeSystemManager.java` (13줄)
- **작업**: `getSystemStatus(int activeTrades, int pendingTrades, int failedTrades)` — 거래 시스템 상태. `getEfficiency(int completed, int attempted)` — 거래 효율. `shouldPauseTrades(int failureRate)` — 실패율 50% 초과시 일시중지. `emitCode(String status, int efficiency)` — status code.

### 044. TradeCompetitionAnalyzer.java — 거래 경쟁 분석
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeCompetitionAnalyzer.java` (14줄)
- **작업**: `analyze(int nearbyPlayers, int villagerCount, int demandItems)` — 경쟁 강도 분석. `getCompetitionLevel(int players, int villagers)` — LOW/MEDIUM/HIGH (플레이어 대비 주민 비율). `getBestTimeToTrade(int competitionLevel)` — 경쟁 낮은 시간대 추천. `emitCode(String level, int players)` — status code.

### 045. TradeCompletionDetector.java — 거래 완료 감지
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeCompletionDetector.java` (15줄)
- **작업**: `isComplete(int targetAmount, int acquiredAmount)` — 목표 달성 여부. `getCompletionPercent(int acquired, int target)` — 완료율. `estimateRemaining(int remaining, float tradeRate)` — 남은 거래 수. `shouldContinue(int completionPercent, int emeraldBalance)` — 계속 거래 여부. `emitCode(int percent, int remaining)` — status code.

### 046. TradeSpecialOfferDetector.java — 특가 감지
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeSpecialOfferDetector.java` (15줄)
- **작업**: `isSpecialOffer(int normalPrice, int currentPrice)` — 할인 여부 (20% 이상 할인). `getDiscount(int normal, int current)` — 할인율. `shouldBuyNow(int discount, int emeralds, boolean needsItem)` — 즉시 구매 판단. `emitCode(String item, int discount)` — status code.

### 047. TradeValueAssessor.java — 거래 가치 평가
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeValueAssessor.java` (15줄)
- **작업**: `assessValue(String itemType, int price, int quantity)` — 아이템 가치 대비 가격 평가 OVERPRICED/FAIR/BARGAIN. `getMarketValue(String item)` — 시장 가치 (내장 가치표). `getPriceEfficiency(int price, int marketValue)` — 가격 효율. `emitCode(String item, String assessment, int price)` — status code.

### 048. TradeEmeraldSavings.java — 에메랄드 저축
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeEmeraldSavings.java` (16줄)
- **작업**: `deposit(int amount, int currentBalance)` — 저축. `withdraw(int amount, int currentBalance)` — 인출 (잔액 초과 불가). `getBalance(int deposits, int withdrawals)` — 잔액. `getSavingsGoal(String goalItem, int itemPrice)` — 목표 저축액. `getProgressToGoal(int balance, int goal)` — 목표 진행률. `emitCode(int balance, int goal)` — status code.

### 049. TradeSystemHealthCheck.java — 거래 시스템 건강 체크
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeSystemHealthCheck.java` (16줄)
- **작업**: `check(int totalTrades, int failedTrades, int villagerCount, long lastTradeAge)` — 거래 시스템 종합 건강 점검. `getHealthScore(int failed, int total)` — 건강 점수 0~100. `getRecommendation(int score)` — 권장 조치. `emitCode(int score, String recommendation)` — status code.

### 050. TradeEfficiencyEvaluator.java — 거래 효율 평가
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeEfficiencyEvaluator.java` (17줄)
- **작업**: `evaluate(int emeraldsSpent, int emeraldsEarned, int itemsTraded, long timeTicks)` — 시간/에메랄드 대비 효율 평가. `getROI(int spent, int earned)` — 투자 수익률. `getTradesPerHour(int trades, long ticks)` — 시간당 거래 수. `getRating(float roi)` — EXCELLENT/GOOD/FAIR/POOR. `emitCode(String rating, float roi)` — status code.

### 051. TradeSettings.java — 거래 설정
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeSettings.java` (17줄)
- **작업**: `getMaxTradesPerDay()` — 일일 최대 거래 수 (기본 20). `getMinEmeraldReserve()` — 최소 에메랄드 보유량 (기본 5). `getAutoTradeEnabled()` — 자동 거래 활성화 여부. `setPriceThreshold(int threshold)` — 가격 임계값. static final 기본값. `emitCode(int maxTrades, int reserve)` — status code.

### 052. TradeEfficiencyComparator.java — 거래 효율 비교
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeEfficiencyComparator.java` (18줄)
- **작업**: `compare(String traderA, float roiA, String traderB, float roiB)` — 두 상인 효율 비교. `rankTraders(Map<String, Float> traderROIs)` — 상인 ROI 순위. `getBestTrader(Map<String, Float> rois)` — 최고 효율 상인. `emitCode(String best, float roi)` — status code.

### 053. TradeMerchantIdRegistry.java — 상인 ID 레지스트리
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeMerchantIdRegistry.java` (18줄)
- **작업**: `register(String merchantId, String type, BlockPos location)` — 상인 등록. `getMerchant(String id)` — ID로 상인 조회. `getMerchantsByType(String type)` — 유형별 상인 목록. `getCount()` — 등록 상인 수. `remove(String id)` — 상인 제거. Map 기반 관리. `emitCode(int registered, String type)` — status code.

### 054. TradeOfferScanner.java — 거래 제안 스캔
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeOfferScanner.java` (18줄)
- **작업**: `scan(List<Map<String, Object>> offers)` — 거래 제안 목록 스캔 분석. `findBestOffer(List<Map<String, Object>> offers, String desiredItem)` — 원하는 아이템 최저가 제안. `getOfferCount(List<Map<String, Object>> offers)` — 제안 수. `hasDesiredItem(List<Map<String, Object>> offers, String item)` — 원하는 아이템 존재. `emitCode(int offers, String bestItem)` — status code.

### 055. TradeCurrencyManager.java — 거래 화폐 관리
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeCurrencyManager.java` (19줄)
- **작업**: `getBalance(int emeralds, int emeraldBlocks)` — 총 에메랄드 환산 (블록=9개). `canAfford(int balance, int price)` — 구매 가능 여부. `getBudget(int balance, int reservePercent)` — 예비비 제외 사용 가능 금액. `convertToBlocks(int emeralds)` — 에메랄드→블록 변환. `emitCode(int balance, int budget)` — status code.

### 056. TradeEmeraldReserveVault.java — 에메랄드 금고
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeEmeraldReserveVault.java` (20줄)
- **작업**: `deposit(int amount)` — 입금. `withdraw(int amount, int currentVault)` — 출금 (잔액 제한). `getVaultBalance(int deposited, int withdrawn)` — 금고 잔액. `isSecure(boolean hasChest, boolean hasLock)` — 보안 상태. `getInterest(int balance, int daysPassed)` — 이자 시뮬레이션 (10일당 1%). `emitCode(int balance, boolean secure)` — status code.

### 057. TradeLogCompressor.java — 거래 로그 압축
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeLogCompressor.java` (20줄)
- **작업**: `compress(List<Map<String, Object>> logs, int maxEntries)` — 오래된 로그 요약 후 제거. `getCompressionRatio(int before, int after)` — 압축률. `shouldCompress(int logSize, int threshold)` — 압축 필요 여부. `summarizeOld(List<Map<String, Object>> oldLogs)` — 요약 생성. `emitCode(int compressed, float ratio)` — status code.

### 058. TradeInventoryOptimizer.java — 거래 인벤토리 최적화
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeInventoryOptimizer.java` (21줄)
- **작업**: `optimize(Map<String, Integer> inventory, List<String> tradePlan)` — 거래 계획에 맞는 인벤토리 최적화. `getItemsToSell(Map<String, Integer> inventory, int emeraldTarget)` — 판매 아이템 선정. `getItemsToKeep(Map<String, Integer> inventory, List<String> needs)` — 보관 아이템. `getSpaceNeeded(List<String> expectedPurchases)` — 필요 빈 슬롯. `emitCode(int sold, int kept)` — status code.

### 059. TradeNetworkManager.java — 거래 네트워크 관리
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TradeNetworkManager.java` (21줄)
- **작업**: `addNode(String villageName, BlockPos pos, int villagerCount)` — 거래 네트워크 노드 추가. `getRoute(String from, String to)` — 마을 간 경로. `getBestNetwork(List<String> villages)` — 최적 거래 네트워크. `getNetworkSize()` — 네트워크 크기. `getConnectedVillages(String village)` — 연결 마을. Map 기반. `emitCode(int nodes, int connections)` — status code.

---

## D. gather/Utility* 스텁 실체화 (060-096)

### 060. UtilityChestOrganizer.java — 상자 정리
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityChestOrganizer.java` (7줄)
- **작업**: 기존 emitCode 보강 — `categorize(String itemType)` — 아이템 분류 (WEAPON/TOOL/FOOD/BLOCK/MATERIAL). `getTargetChest(String category)` — 분류별 대상 상자. `organizeInventory(Map<String, Integer> items)` — 정리 계획. `getOrganizationScore(int categorized, int total)` — 정리 점수.

### 061. UtilityHopperManager.java — 호퍼 관리
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityHopperManager.java` (7줄)
- **작업**: `checkFlow(int inputRate, int outputRate)` — 호퍼 흐름 상태. `isJammed(int inputRate, int outputRate)` — 막힘 여부 (입력>출력*2). `getOptimalChain(int itemsPerTick)` — 최적 호퍼 체인 길이. `emitCode(int flow, boolean jammed)` — status code.

### 062. UtilityMapManager.java — 지도 관리
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityMapManager.java` (7줄)
- **작업**: `recordLocation(String name, BlockPos pos)` — 위치 기록. `getLocation(String name)` — 이름으로 위치 조회. `getDistance(BlockPos from, BlockPos to)` — 두 지점 거리. `getRegisteredCount()` — 등록 위치 수. Map 기반. `emitCode(int locations, String nearest)` — status code.

### 063. UtilityAlertSystem.java — 유틸리티 알림 시스템
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityAlertSystem.java` (8줄)
- **작업**: `alert(String type, int priority, String detail)` — 알림 발행 status code. `shouldAlert(int priority, int threshold)` — 우선순위 임계값 필터. `getAlertCooldown(String type)` — 타입별 쿨다운. `emitCode(String type, int priority)` — status code.

### 064. UtilityFailureReport.java — 유틸리티 실패 보고
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityFailureReport.java` (8줄)
- **작업**: `report(String system, String reason, int severity)` — 시스템/사유/심각도 보고 status code. `getFailureType(String reason)` — 실패 유형 분류. `suggestFix(String failureType)` — 수정 제안. `emitCode(String system, String type, int severity)` — status code.

### 065. UtilityPistonController.java — 피스톤 제어
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityPistonController.java` (8줄)
- **작업**: `shouldActivate(boolean hasRedstoneSignal, boolean isExtended)` — 활성화 여부. `getPushableBlocks(int maxPush)` — 밀 수 있는 블록 수 (최대 12). `getTimingDelay(int tickDelay)` — 타이밍 지연. `emitCode(boolean activated, int pushed)` — status code.

### 066. UtilityPriorityManager.java — 유틸리티 우선순위 관리
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityPriorityManager.java` (8줄)
- **작업**: `setPriority(String task, int priority)` — 작업 우선순위 설정. `getNextTask(Map<String, Integer> tasks)` — 최고 우선순위 작업. `adjustPriority(String task, int delta)` — 우선순위 조정. `emitCode(String task, int priority)` — status code.

### 067. UtilityRedstoneBuilder.java — 레드스톤 건설
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityRedstoneBuilder.java` (9줄)
- **작업**: `planCircuit(String circuitType, int length)` — 회로 계획 (CLOCK/PULSE/TOGGLE). `getMaterialsNeeded(String type, int length)` — 필요 재료 (레드스톤/리피터/비교기). `getMaxSignalDistance()` — 최대 신호 거리 (15블록). `emitCode(String type, int length)` — status code.

### 068. UtilityXpManager.java — 경험치 관리
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityXpManager.java` (9줄)
- **작업**: `shouldEnchant(int currentLevel, int targetLevel)` — 인챈트 시기 판단. `getXpForLevel(int level)` — 레벨별 필요 경험치. `getBestXpSource(boolean hasMobFarm, boolean hasFurnace)` — 최적 경험치 소스. `emitCode(int level, String plan)` — status code.

### 069. UtilityCraftingOptimizer.java — 제작 최적화
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityCraftingOptimizer.java` (10줄)
- **작업**: `optimize(String targetItem, Map<String, Integer> materials)` — 재료 효율 최적화. `canCraft(String item, Map<String, Integer> available)` — 제작 가능 여부. `getMaterialsNeeded(String item, int quantity)` — 필요 재료. `getCraftingOrder(List<String> items)` — 의존성 기반 제작 순서. `emitCode(String item, int craftable)` — status code.

### 070. UtilityEnderChestManager.java — 엔더 상자 관리
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityEnderChestManager.java` (10줄)
- **작업**: `shouldStore(String itemType, int value)` — 고가치 아이템 엔더 상자 보관 판단. `getStoredItems(Map<String, Integer> enderInventory)` — 보관 목록. `getCapacity(int usedSlots)` — 잔여 용량. `emitCode(int stored, int capacity)` — status code.

### 071. UtilitySettings.java — 유틸리티 설정
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilitySettings.java` (10줄)
- **작업**: `getAutoOrganizeInterval()` — 자동 정리 간격 (기본 6000틱). `getMinFoodReserve()` — 최소 식량 보유 (기본 10). `setAutoOrganize(boolean enabled)` — 자동 정리 활성화. static final 기본값. `emitCode(boolean autoOrganize, int foodReserve)` — status code.

### 072. UtilityChainExecutor.java — 연쇄 작업 실행
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityChainExecutor.java` (11줄)
- **작업**: `execute(List<String> tasks)` — 순차 작업 실행. `canContinue(int currentIndex, int totalTasks, boolean lastSuccess)` — 계속 여부 (실패 시 중단). `getProgress(int completed, int total)` — 진행률. `emitCode(int completed, int total, boolean success)` — status code.

### 073. UtilityDispenserController.java — 디스펜서 제어
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityDispenserController.java` (11줄)
- **작업**: `shouldDispense(int itemCount, String itemType)` — 발사 여부. `getDispenseInterval(String itemType)` — 아이템별 발사 간격. `isEmpty(int itemCount)` — 빈 상태. `emitCode(String item, int remaining)` — status code.

### 074. UtilityJukeboxManager.java — 주크박스 관리
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityJukeboxManager.java` (11줄)
- **작업**: `playDisc(String discType)` — 디스크 재생 status code. `getDiscDuration(String discType)` — 디스크별 재생 시간. `shouldPlay(boolean isNight, float companionMood)` — 재생 시기 판단 (밤/기분 좋을 때). `emitCode(String disc, int duration)` — status code.

### 075. UtilityPoiAutoRegister.java — POI 자동 등록
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityPoiAutoRegister.java` (11줄)
- **작업**: `shouldRegister(String poiType, BlockPos pos, int existingCount)` — 등록 여부 (중복 방지). `register(String type, BlockPos pos, String description)` — POI 등록. `getRegisteredPois()` — 등록 목록 수. `emitCode(String type, int total)` — status code.
- **참고**: PointOfInterestMemory.java 참고

### 076. UtilitySafeReturn.java — 안전 귀환
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilitySafeReturn.java` (11줄)
- **작업**: `setHomePoint(BlockPos pos)` — 귀환 지점 설정. `getDistanceToHome(BlockPos current, BlockPos home)` — 귀환 거리. `shouldReturn(float health, int foodLevel, boolean isNight)` — 귀환 필요 여부 (체력/식량/밤). `emitCode(int distance, boolean shouldReturn)` — status code.

### 077. UtilityReturnNavigator.java — 귀환 내비게이션
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityReturnNavigator.java` (12줄)
- **작업**: `navigate(BlockPos current, BlockPos target)` — 목표 방향 계산. `getDirection(BlockPos from, BlockPos to)` — NSEW 방향. `estimateTime(int distance, float speed)` — 예상 도착 시간. `isOnTrack(BlockPos current, BlockPos target, int tolerance)` — 경로 이탈 여부. `emitCode(String direction, int distance)` — status code.

### 078. UtilityAnvilController.java — 모루 제어
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityAnvilController.java` (13줄)
- **작업**: `canRepair(String itemType, int durability, int maxDurability)` — 수리 가능 여부. `getRepairCost(String itemType, int damage)` — 수리 비용 (경험치 레벨). `shouldRepair(int durability, int maxDurability, int repairCost)` — 수리 가치 판단 (내구도 25% 미만). `emitCode(String item, int cost, boolean worth)` — status code.

### 079. UtilityBrewingController.java — 양조 제어
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityBrewingController.java` (13줄)
- **작업**: `canBrew(String potionType, Map<String, Integer> ingredients)` — 양조 가능 여부. `getRecipe(String potionType)` — 포션별 레시피. `getBrewingTime(String potionType)` — 양조 시간 (기본 400틱). `getPotionValue(String potionType)` — 포션 가치. `emitCode(String potion, int time)` — status code.

### 080. UtilityFoodStockTarget.java — 식량 재고 목표
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityFoodStockTarget.java` (13줄)
- **작업**: `getTarget(int companionCount, int daysAhead)` — 인원/일수 기반 목표 재고. `isStockSufficient(int current, int target)` — 충분 여부. `getDeficit(int current, int target)` — 부족량. `getPriorityCrops(int deficit)` — 긴급 재배 작물 추천. `emitCode(int current, int target, int deficit)` — status code.

### 081. UtilityFoodStorageManager.java — 식량 저장 관리
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityFoodStorageManager.java` (13줄)
- **작업**: `store(String foodType, int amount, int currentStock)` — 식량 저장. `retrieve(String foodType, int amount, int currentStock)` — 식량 꺼내기. `getBestFood(Map<String, Integer> stock)` — 가장 영양가 높은 음식. `getStorageCapacity(int chestCount)` — 저장 용량. `emitCode(String food, int stored)` — status code.

### 082. UtilitySystemHealthCheck.java — 유틸리티 시스템 건강 체크
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilitySystemHealthCheck.java` (13줄)
- **작업**: `check(int activeUtilities, int failedUtilities, int queuedTasks)` — 시스템 상태 HEALTHY/WARNING/CRITICAL. `getUptime(int active, int total)` — 가동률. `getRecommendation(String status)` — 권장 조치 status code. `emitCode(String status, int uptime)` — status code.

### 083. UtilityBrewingAutoController.java — 자동 양조 제어
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityBrewingAutoController.java` (14줄)
- **작업**: `shouldAutoBrew(String potionType, int currentStock, int targetStock)` — 자동 양조 필요 여부. `getNextBrew(Map<String, Integer> stock, Map<String, Integer> targets)` — 다음 양조 포션. `isBrewingComplete(long startTick, long currentTick, int brewTime)` — 양조 완료 여부. `emitCode(String potion, int stock, int target)` — status code.

### 084. UtilityEnchantController.java — 인챈트 제어
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityEnchantController.java` (15줄)
- **작업**: `canEnchant(int playerLevel, int requiredLevel, int bookshelfCount)` — 인챈트 가능 여부 (레벨+책장 15개 필요). `getBestEnchant(String itemType, int level)` — 아이템별 최적 인챈트. `getBookshelfCount(int maxEnchantLevel)` — 필요 책장 수. `shouldEnchant(String item, int level, int cost)` — 가성비 판단. `emitCode(String enchant, int level, int cost)` — status code.

### 085. UtilityLightPlacer.java — 조명 배치
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityLightPlacer.java` (15줄)
- **작업**: `shouldPlaceLight(int lightLevel, int areaSize)` — 조명 배치 필요 여부 (밝기 7 이하). `getOptimalPositions(int areaWidth, int areaDepth)` — 최적 조명 위치 (12블록 간격). `getTorchCount(int area)` — 필요 횃불 수. `getLightType(boolean isOutdoor, boolean isWaterproof)` — 조명 종류. `emitCode(int placed, int lightLevel)` — status code.

### 086. UtilityBlockInteractor.java — 블록 상호작용
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityBlockInteractor.java` (16줄)
- **작업**: `canInteract(String blockType, boolean hasRequiredTool)` — 상호작용 가능 여부. `getInteractionType(String blockType)` — OPEN/BREAK/ACTIVATE/HARVEST. `getRequiredTool(String blockType)` — 필요 도구. `interact(String blockType, String action)` — 상호작용 실행 status code. `emitCode(String block, String action)` — status code.

### 087. UtilitySurvivalScorer.java — 생존 점수
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalScorer.java` (16줄)
- **작업**: `score(float health, int foodLevel, int armorPoints, boolean hasShelter, int toolCount)` — 생존 상태 종합 점수 0~100. `getCategory(int score)` — CRITICAL/POOR/FAIR/GOOD/EXCELLENT. `getWeakestArea(float health, int food, int armor)` — 가장 약한 영역. `emitCode(int score, String category)` — status code.

### 088. UtilityWeeklyPlanner.java — 주간 계획
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityWeeklyPlanner.java` (17줄)
- **작업**: `plan(int dayOfWeek, Map<String, Integer> resourceStock, Map<String, Integer> needs)` — 요일별 작업 계획 (1~2일=채집, 3~4일=건축, 5~6일=탐험, 7일=정리). `getTodayTask(int day)` — 오늘 주요 작업. `adjustPlan(String urgentTask)` — 긴급 작업 삽입. `emitCode(int day, String task)` — status code.

### 089. UtilityFoodSharingController.java — 식량 공유 제어
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityFoodSharingController.java` (18줄)
- **작업**: `shouldShare(int companionFood, int playerFood, int playerMaxFood)` — 플레이어 허기 낮을 때 공유 판단. `getShareAmount(int companionFood, int playerDeficit)` — 공유량 (보유량 50% 이내). `getBestFoodToShare(Map<String, Integer> inventory)` — 최적 공유 음식. `emitCode(String food, int shared)` — status code.

### 090. UtilityFoodSlaughterDecider.java — 식량용 도축 판단
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityFoodSlaughterDecider.java` (18줄)
- **작업**: `shouldSlaughter(int foodStock, int animalCount, int minBreedingPair)` — 식량 부족 시 도축 판단. `getSlaughterTarget(Map<String, Integer> animals, int minKeep)` — 도축 대상 (과잉 종 우선). `getMeatYield(String animalType)` — 동물별 고기 수량. `emitCode(String animal, int count, int meatYield)` — status code.

### 091. UtilityLearningTracker.java — 유틸리티 학습 추적
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityLearningTracker.java` (18줄)
- **작업**: `recordAction(String utilityType, boolean wasEfficient)` — 유틸리티 사용 효율 기록. `getEfficiency(String utilityType)` — 효율성 0.0~1.0. `getTopSkills(int count)` — 상위 N개 숙련 유틸리티. `shouldPractice(String type, float efficiency)` — 연습 필요 여부 (0.5 미만). `emitCode(String type, float efficiency)` — status code.

### 092. UtilitySignManager.java — 표지판 관리
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilitySignManager.java` (18줄)
- **작업**: `readSign(String text)` — 표지판 텍스트 분석. `categorize(String text)` — WAYPOINT/WARNING/INFO/LABEL 분류. `recordSign(BlockPos pos, String text, String category)` — 표지판 기록. `getSignsNearby(BlockPos center, int radius, List<BlockPos> signPositions)` — 근처 표지판. `emitCode(String category, int total)` — status code.

### 093. UtilityMultiBaseManager.java — 다중 기지 관리
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityMultiBaseManager.java` (19줄)
- **작업**: `registerBase(String name, BlockPos pos, String baseType)` — 기지 등록. `getClosestBase(BlockPos current, Map<String, BlockPos> bases)` — 가장 가까운 기지. `getBaseCount()` — 기지 수. `getBaseType(String name)` — 기지 유형 (MAIN/OUTPOST/MINE/FARM). `shouldEstablishNewBase(int distance, String reason)` — 새 기지 필요 여부. `emitCode(int bases, String nearest)` — status code.

### 094. UtilitySurvivalEventBus.java — 생존 이벤트 버스
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalEventBus.java` (19줄)
- **작업**: `publish(String eventType, int priority, Map<String, Object> data)` — 이벤트 발행. `getRecentEvents(int count)` — 최근 이벤트. `getEventCount(String type)` — 유형별 이벤트 수. `clearOld(long maxAgeTicks, long currentTick)` — 오래된 이벤트 제거. List 기반 이벤트 저장. `emitCode(String event, int total)` — status code.

### 095. UtilityNightSurvival.java — 야간 생존
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityNightSurvival.java` (20줄)
- **작업**: `assessNightReadiness(boolean hasShelter, boolean hasBed, int torchCount, int foodLevel, float health)` — 야간 대비 상태 평가. `getNightPlan(boolean hasShelter, boolean hasBed)` — 야간 행동 계획 (대피/수면/경계). `getTimeUntilDawn(long currentTick)` — 새벽까지 남은 시간. `getRiskLevel(boolean hasShelter, int nearbyHostiles)` — 야간 위험도. `emitCode(String plan, int risk)` — status code.

### 096. UtilityXpController.java — 경험치 제어
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UtilityXpController.java` (20줄)
- **작업**: 기존 reserveLevel/shouldBank/emitCode 보강 — `getXpPlan(int currentLevel, String goalEnchant)` — 목표 인챈트 기반 경험치 계획. `getOptimalUse(int level, boolean canEnchant, boolean canRepair)` — 최적 사용처. `shouldGrind(int currentLevel, int targetLevel)` — 추가 경험치 필요 여부.

---

## F. 테스트 실패 수정 (097-115)

### 097-115: 기존 테스트 실패 수정
**소스 코드를 수정해서 테스트를 통과시켜라. 테스트 파일은 건드리지 마라.**

10개마다 테스트 실행:
```
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.gather.*" --no-parallel --no-daemon
```

실패하는 테스트 목록 (이 테스트들이 통과하도록 소스 수정):
097. FarmingAreaOptimizerTest — 최적 면적 계산/수원 커버리지
098. FarmingBoneMealControllerTest — 뼛가루 사용 판단
099. FarmingPatrolTest — 순찰 경로/수확 시기
100. AnimalAutoFeederTest — 먹이 종류/간격
101. AnimalSlaughterDeciderTest — 도축 판단/번식쌍 유지
102. AnimalGrowthTrackerTest — 성장 단계/시간 계산
103. TradeCalendarTest — 거래 시간대/재입고 카운트다운
104. TradeValueAssessorTest — 가치 평가 정확도
105. TradeEmeraldSavingsTest — 입금/출금/잔액
106. TradeStrategyFarmerTest — 농부 거래 최적화
107. TradeStrategyLibrarianTest — 사서 인챈트 책 가치
108. TradeCompletionDetectorTest — 완료 감지 정확도
109. UtilityChestOrganizerTest — 아이템 분류 정확도
110. UtilitySurvivalScorerTest — 생존 점수 계산
111. UtilityFoodStockTargetTest — 식량 목표 재고
112. UtilityAnvilControllerTest — 수리 비용/가치 판단
113. UtilityEnchantControllerTest — 인챈트 가능 조건
114. UtilityNightSurvivalTest — 야간 대비 상태 평가
115. UtilitySafeReturnTest — 귀환 판단 로직

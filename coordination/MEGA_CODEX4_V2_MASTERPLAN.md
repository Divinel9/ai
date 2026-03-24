# CODEX4 메가 지시서 V2 (001-300)

## 절대 규칙
1. 질문하지 마라. 판단이 안 되면 가장 안전한 방향으로 구현하라.
2. RegistryLexicon에 키워드 추가 금지.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox 제한). 컴파일 에러 방지에 집중: import 확인, 타입 일치, 존재하는 메서드만 호출. float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: gather/Farming*, gather/Animal*, gather/Trade*, gather/Utility*
6. 하드코딩 금지 — static final 상수.
7. 멈추지 마라. 하나 끝나면 다음으로.
8. 에러 시 스스로 해결. 못 하면 TODO 주석 남기고 다음으로.

---

## 메가 체크리스트
- [x] A-001 ~ A-060: 농업 마스터
- [x] B-061 ~ B-120: 축산 마스터
- [x] C-121 ~ C-180: 경제 시스템
- [x] D-181 ~ D-240: 유틸리티 마스터
- [x] E-241 ~ E-300: 생존 자동화 v2

---

## A. 농업 마스터 (001–060)

### [x] A-001. 작물 회전 플래너
- **파일**: `gather/FarmingCropRotationPlanner.java` (신규)
- **추가**: `planRotation(String fieldId, List<String> cropHistory)` — 과거 경작 이력 기반 다음 작물 추천
- **상수**: `static final int ROTATION_CYCLE_LENGTH = 4`
- **테스트**: `FarmingCropRotationPlannerTest.testPlanRotation()`
- **의존**: 없음

---

### [x] A-002. 토양 품질 추적기
- **파일**: `gather/FarmingSoilQualityTracker.java` (신규)
- **추가**: `assessSoilQuality(BlockPos pos, ServerWorld world)` — 농경지 주변 물/빛/비옥도 종합 점수 반환
- **상수**: `static final int SOIL_QUALITY_MAX_SCORE = 100`
- **테스트**: `FarmingSoilQualityTrackerTest.testAssessSoilQuality()`
- **의존**: 없음

---

### [x] A-003. 관개 수로 감지
- **파일**: `gather/FarmingIrrigationChecker.java` (기존 확장)
- **추가**: `detectIrrigationChannels(BlockPos center, int radius, ServerWorld world)` — 수로(flowing water) 블록 패턴 인식 및 관개 범위 반환
- **상수**: `static final int IRRIGATION_CHANNEL_SCAN_RADIUS = 16`
- **테스트**: `FarmingIrrigationCheckerTest.testDetectIrrigationChannels()`
- **의존**: 없음

---

### [x] A-004. 온실 개념 (유리 지붕)
- **파일**: `gather/FarmingGreenhouseDetector.java` (신규)
- **추가**: `detectGreenhouse(BlockPos fieldCenter, ServerWorld world)` — 유리/유리판 지붕 존재 여부 검사, 온실 보너스 판정
- **상수**: `static final int GREENHOUSE_SCAN_HEIGHT = 8`
- **테스트**: `FarmingGreenhouseDetectorTest.testDetectGreenhouse()`
- **의존**: 없음

---

### [x] A-005. 계절별 작물 선택
- **파일**: `gather/FarmingSeasonAdvisor.java` (기존 확장)
- **추가**: `selectSeasonalCrop(long worldTime, String biome)` — 월드 시간 기반 가상 계절 판단 후 최적 작물 반환
- **상수**: `static final long SEASON_TICKS = 168000L`
- **테스트**: `FarmingSeasonAdvisorTest.testSelectSeasonalCrop()`
- **의존**: 없음

---

### [x] A-006. 수확 타이밍 최적화
- **파일**: `gather/FarmingHarvestTimingOptimizer.java` (신규)
- **추가**: `calculateOptimalHarvestTime(String cropType, long plantedTick, long currentTick)` — 성장 단계별 최적 수확 시점 계산
- **상수**: `static final double HARVEST_EFFICIENCY_THRESHOLD = 0.85`
- **테스트**: `FarmingHarvestTimingOptimizerTest.testCalculateOptimalHarvestTime()`
- **의존**: 없음

---

### [x] A-007. 씨앗 은행 관리자
- **파일**: `gather/FarmingSeedBank.java` (기존 확장)
- **추가**: `depositSeeds(String cropType, int count)` — 씨앗 저장소에 입금, `withdrawSeeds(String cropType, int count)` — 출금
- **상수**: `static final int SEED_BANK_MAX_PER_TYPE = 256`
- **테스트**: `FarmingSeedBankTest.testDepositWithdrawSeeds()`
- **의존**: 없음

---

### [x] A-008. 퇴비/비료 전략
- **파일**: `gather/FarmingCompostManager.java` (기존 확장)
- **추가**: `evaluateCompostMaterial(String itemType)` — 아이템별 퇴비 효율 점수 반환, `planFertilizerUsage(String fieldId)` — 밭별 비료 사용 계획
- **상수**: `static final double COMPOST_EFFICIENCY_MIN = 0.3`
- **테스트**: `FarmingCompostManagerTest.testEvaluateCompostMaterial()`
- **의존**: 없음

---

### [x] A-009. 작물 질병 시뮬레이션
- **파일**: `gather/FarmingCropDiseaseSimulator.java` (신규)
- **추가**: `simulateDisease(String cropType, int fieldSize, double moistureLevel)` — 질병 발생 확률 계산 및 피해 예측
- **상수**: `static final double DISEASE_BASE_PROBABILITY = 0.02`
- **테스트**: `FarmingCropDiseaseSimulatorTest.testSimulateDisease()`
- **의존**: A-002

---

### [x] A-010. 농장 확장 플래너
- **파일**: `gather/FarmingFieldExpansionPlanner.java` (신규)
- **추가**: `planExpansion(BlockPos currentField, int currentSize, ServerWorld world)` — 확장 가능 방향 및 비용 분석
- **상수**: `static final int EXPANSION_MAX_SIZE = 256`
- **테스트**: `FarmingFieldExpansionPlannerTest.testPlanExpansion()`
- **의존**: 없음

---

### [x] A-011. 수확량 예측
- **파일**: `gather/FarmingYieldPredictor.java` (기존 확장)
- **추가**: `predictYield(String cropType, int fieldArea, double soilQuality)` — 예상 수확량 계산
- **상수**: `static final double YIELD_BASE_MULTIPLIER = 1.0`
- **테스트**: `FarmingYieldPredictorTest.testPredictYield()`
- **의존**: A-002

---

### [x] A-012. 다중 작물 밭 분할
- **파일**: `gather/FarmingFieldPartitioner.java` (신규)
- **추가**: `partitionField(BlockPos min, BlockPos max, List<String> cropTypes)` — 밭을 작물별 영역으로 분할 계획
- **상수**: `static final int MIN_PARTITION_SIZE = 9`
- **테스트**: `FarmingFieldPartitionerTest.testPartitionField()`
- **의존**: 없음

---

### [x] A-013. 작물 가치 순위
- **파일**: `gather/FarmingCropValueRanker.java` (신규)
- **추가**: `rankCropsByValue(List<String> availableCrops)` — 에메랄드 거래가 기준 작물 가치 순위 반환
- **상수**: `static final int DEFAULT_CROP_VALUE = 1`
- **테스트**: `FarmingCropValueRankerTest.testRankCropsByValue()`
- **의존**: 없음

---

### [x] A-014. 수원지 근접도 점수
- **파일**: `gather/FarmingWaterProximityScorer.java` (신규)
- **추가**: `scoreWaterProximity(BlockPos pos, ServerWorld world, int radius)` — 블록 위치 기준 수원지 접근성 점수
- **상수**: `static final int WATER_PROXIMITY_OPTIMAL_DISTANCE = 4`
- **테스트**: `FarmingWaterProximityScorerTest.testScoreWaterProximity()`
- **의존**: 없음

---

### [x] A-015. 농장 경로 탐색
- **파일**: `gather/FarmingPathOptimizer.java` (기존 확장)
- **추가**: `optimizeFarmPath(List<BlockPos> harvestPoints, BlockPos start)` — 수확 지점들을 최단 경로로 정렬
- **상수**: `static final int PATH_MAX_WAYPOINTS = 64`
- **테스트**: `FarmingPathOptimizerTest.testOptimizeFarmPath()`
- **의존**: 없음

---

### [x] A-016. 작물 저장 추천
- **파일**: `gather/FarmingStorageRecommender.java` (신규)
- **추가**: `recommendStorage(String cropType, int quantity)` — 작물별 저장 전략 (상자/퇴비기/거래) 추천
- **상수**: `static final int STORAGE_THRESHOLD_SELL = 128`
- **테스트**: `FarmingStorageRecommenderTest.testRecommendStorage()`
- **의존**: 없음

---

### [x] A-017. 씨앗 교배 개념
- **파일**: `gather/FarmingSeedBreeder.java` (신규)
- **추가**: `evaluateBreedingPotential(String cropA, String cropB)` — 두 작물 씨앗의 교배 호환성 및 예상 결과
- **상수**: `static final double BREEDING_SUCCESS_RATE = 0.5`
- **테스트**: `FarmingSeedBreederTest.testEvaluateBreedingPotential()`
- **의존**: 없음

---

### [x] A-018. 농장 노동 스케줄링
- **파일**: `gather/FarmingLaborScheduler.java` (신규)
- **추가**: `scheduleFarmTasks(List<String> pendingTasks, long currentTick)` — 틱 기반 농작업 우선순위 큐 생성
- **상수**: `static final int LABOR_TICKS_PER_TASK = 200`
- **테스트**: `FarmingLaborSchedulerTest.testScheduleFarmTasks()`
- **의존**: 없음

---

### [x] A-019. 날씨 농업 영향
- **파일**: `gather/FarmingWeatherImpact.java` (신규)
- **추가**: `assessWeatherImpact(String weatherType, String cropType)` — 날씨별 작물 성장 영향도 계산
- **상수**: `static final double RAIN_GROWTH_BONUS = 0.15`
- **테스트**: `FarmingWeatherImpactTest.testAssessWeatherImpact()`
- **의존**: 없음

---

### [x] A-020. 농장 보안 (울타리 검사)
- **파일**: `gather/FarmingFenceChecker.java` (기존 확장)
- **추가**: `validateFenceIntegrity(BlockPos fieldMin, BlockPos fieldMax, ServerWorld world)` — 밭 경계 울타리 완전성 검사, 빈틈 위치 보고
- **상수**: `static final int FENCE_CHECK_MARGIN = 1`
- **테스트**: `FarmingFenceCheckerTest.testValidateFenceIntegrity()`
- **의존**: 없음

---

### [x] A-021. 농장 통계 데이터
- **파일**: `gather/FarmingStatsCollector.java` (기존 확장)
- **추가**: `collectFieldStats(String fieldId)` — 밭별 수확 횟수, 총 산출량, 평균 성장 시간 집계
- **상수**: `static final int STATS_HISTORY_MAX = 100`
- **테스트**: `FarmingStatsCollectorTest.testCollectFieldStats()`
- **의존**: 없음

---

### [x] A-022. 농장 자동화 레벨
- **파일**: `gather/FarmingAutomationLevel.java` (신규)
- **추가**: `calculateAutomationLevel(boolean hasIrrigation, boolean hasFence, boolean hasStorage)` — 농장 자동화 등급 (0~5) 산출
- **상수**: `static final int AUTOMATION_LEVEL_MAX = 5`
- **테스트**: `FarmingAutomationLevelTest.testCalculateAutomationLevel()`
- **의존**: 없음

---

### [x] A-023. 긴급 수확 (몹 밟기)
- **파일**: `gather/FarmingEmergencyHarvest.java` (신규)
- **추가**: `triggerEmergencyHarvest(BlockPos threatened, ServerWorld world)` — 몹 접근 감지 시 밟히기 전 긴급 수확 실행
- **상수**: `static final int EMERGENCY_DETECTION_RADIUS = 8`
- **테스트**: `FarmingEmergencyHarvestTest.testTriggerEmergencyHarvest()`
- **의존**: 없음

---

### [x] A-024. 작물 재심기 우선순위
- **파일**: `gather/FarmingReplantPrioritizer.java` (신규)
- **추가**: `prioritizeReplanting(List<BlockPos> emptySlots, Map<String, Integer> seedInventory)` — 빈 밭 자리별 재심기 우선순위 결정
- **상수**: `static final int REPLANT_PRIORITY_HIGH = 1`
- **테스트**: `FarmingReplantPrioritizerTest.testPrioritizeReplanting()`
- **의존**: 없음

---

### [x] A-025. 농장 자원 예산
- **파일**: `gather/FarmingResourceBudget.java` (신규)
- **추가**: `calculateBudget(int seedCount, int boneMealCount, int waterBuckets)` — 가용 자원 기반 경작 가능 면적 계산
- **상수**: `static final int SEEDS_PER_BLOCK = 1`
- **테스트**: `FarmingResourceBudgetTest.testCalculateBudget()`
- **의존**: 없음

---

### [x] A-026. 최적 농장 레이아웃
- **파일**: `gather/FarmingLayoutOptimizer.java` (기존 확장)
- **추가**: `generateOptimalLayout(int width, int height)` — 물 배치 최적화된 9x9 패턴 기반 농장 레이아웃 생성
- **상수**: `static final int LAYOUT_UNIT_SIZE = 9`
- **테스트**: `FarmingLayoutOptimizerTest.testGenerateOptimalLayout()`
- **의존**: 없음

---

### [x] A-027. 농장 경로 최적화
- **파일**: `gather/FarmingRouteOptimizer.java` (신규)
- **추가**: `optimizeRoute(List<BlockPos> fields, BlockPos home)` — 다중 밭 순회 최적 경로 (TSP 근사)
- **상수**: `static final int ROUTE_MAX_FIELDS = 20`
- **테스트**: `FarmingRouteOptimizerTest.testOptimizeRoute()`
- **의존**: 없음

---

### [x] A-028. 수확 집결지
- **파일**: `gather/FarmingCollectionPoint.java` (신규)
- **추가**: `designateCollectionPoint(BlockPos fieldCenter, ServerWorld world)` — 밭 근처 최적 수확물 집결 위치 결정
- **상수**: `static final int COLLECTION_SEARCH_RADIUS = 10`
- **테스트**: `FarmingCollectionPointTest.testDesignateCollectionPoint()`
- **의존**: 없음

---

### [x] A-029. 밭→상자 파이프라인
- **파일**: `gather/FarmingChestPipeline.java` (신규)
- **추가**: `buildPipeline(BlockPos field, BlockPos chest)` — 수확→이동→저장 자동 파이프라인 계획
- **상수**: `static final int PIPELINE_MAX_DISTANCE = 32`
- **테스트**: `FarmingChestPipelineTest.testBuildPipeline()`
- **의존**: A-028

---

### [x] A-030. 작물 다양성 추적
- **파일**: `gather/FarmingCropDiversifier.java` (기존 확장)
- **추가**: `trackDiversity(Map<String, Integer> cropCounts)` — 작물 다양성 지수 (Shannon index) 계산
- **상수**: `static final double DIVERSITY_TARGET_INDEX = 1.5`
- **테스트**: `FarmingCropDiversifierTest.testTrackDiversity()`
- **의존**: 없음

---

### [x] A-031. 농장 저널
- **파일**: `gather/FarmingJournal.java` (기존 확장)
- **추가**: `logEvent(String eventType, String detail, long tick)` — 농장 이벤트 기록, `getRecentEntries(int count)` — 최근 항목 조회
- **상수**: `static final int JOURNAL_MAX_ENTRIES = 200`
- **테스트**: `FarmingJournalTest.testLogAndRetrieve()`
- **의존**: 없음

---

### [x] A-032. 농장 경험치 추적
- **파일**: `gather/FarmingExperienceTracker.java` (신규)
- **추가**: `addExperience(String action, int amount)` — 농업 행동별 경험치 추가, `getLevel()` — 현재 농업 레벨 반환
- **상수**: `static final int XP_PER_LEVEL = 100`
- **테스트**: `FarmingExperienceTrackerTest.testAddExperienceAndLevel()`
- **의존**: 없음

---

### [x] A-033. 토양 회복 타이머
- **파일**: `gather/FarmingSoilRecovery.java` (기존 확장)
- **추가**: `startRecoveryTimer(BlockPos pos, long currentTick)` — 토양 휴경 타이머 시작, `isRecovered(BlockPos pos, long currentTick)` — 회복 완료 여부
- **상수**: `static final long SOIL_RECOVERY_TICKS = 24000L`
- **테스트**: `FarmingSoilRecoveryTest.testRecoveryTimer()`
- **의존**: 없음

---

### [x] A-034. 동반 농업 스킬
- **파일**: `gather/FarmingCompanionSkill.java` (신규)
- **추가**: `getSkillModifier(int level)` — 레벨에 따른 수확 속도/품질 보정 계수 반환
- **상수**: `static final double SKILL_BASE_MODIFIER = 1.0`
- **테스트**: `FarmingCompanionSkillTest.testGetSkillModifier()`
- **의존**: A-032

---

### [x] A-035. 비 보너스 감지
- **파일**: `gather/FarmingRainBonusDetector.java` (신규)
- **추가**: `detectRainBonus(ServerWorld world, BlockPos fieldPos)` — 비 내리는 중 해당 밭의 성장 보너스 계산
- **상수**: `static final double RAIN_BONUS_MULTIPLIER = 1.25`
- **테스트**: `FarmingRainBonusDetectorTest.testDetectRainBonus()`
- **의존**: 없음

---

### [x] A-036. 달빛 농업
- **파일**: `gather/FarmingMoonlightFarming.java` (신규)
- **추가**: `evaluateMoonlightCondition(long worldTime)` — 달 위상 기반 야간 농업 효율 판정
- **상수**: `static final int MOON_PHASES = 8`
- **테스트**: `FarmingMoonlightFarmingTest.testEvaluateMoonlightCondition()`
- **의존**: 없음

---

### [x] A-037. 수동 vs 자동 모드
- **파일**: `gather/FarmingModeSelector.java` (신규)
- **추가**: `selectMode(int automationLevel, boolean playerPresent)` — 상황에 따른 수동/자동 농업 모드 결정
- **상수**: `static final int AUTO_MODE_MIN_LEVEL = 3`
- **테스트**: `FarmingModeSelectorTest.testSelectMode()`
- **의존**: A-022

---

### [x] A-038. 농업 태스크 큐
- **파일**: `gather/FarmingTaskQueue.java` (신규)
- **추가**: `enqueue(String taskType, BlockPos target, int priority)` — 우선순위 기반 농업 태스크 큐, `dequeue()` — 최상위 태스크 꺼내기
- **상수**: `static final int TASK_QUEUE_MAX_SIZE = 50`
- **테스트**: `FarmingTaskQueueTest.testEnqueueDequeue()`
- **의존**: 없음

---

### [x] A-039. 농업 인터럽트 처리
- **파일**: `gather/FarmingInterruptHandler.java` (신규)
- **추가**: `handleInterrupt(String interruptType, String currentTask)` — 몹/플레이어 호출 등 인터럽트 시 현재 작업 일시중단 및 복원 계획
- **상수**: `static final int INTERRUPT_RESUME_DELAY_TICKS = 40`
- **테스트**: `FarmingInterruptHandlerTest.testHandleInterrupt()`
- **의존**: A-038

---

### [x] A-040. 농업 보고서 생성
- **파일**: `gather/FarmingReportGenerator.java` (신규)
- **추가**: `generateReport(String fieldId)` — 밭 상태, 수확량, 효율성 종합 보고서 status code 반환
- **상수**: `static final String REPORT_STATUS_OK = "farm.report.ok"`
- **테스트**: `FarmingReportGeneratorTest.testGenerateReport()`
- **의존**: A-021

---

### [x] A-041. 고급 퇴비화
- **파일**: `gather/FarmingAdvancedCompost.java` (신규)
- **추가**: `processCompost(List<String> materials)` — 여러 재료 복합 퇴비 효율 계산, `getCompostOutput(int inputCount)` — 예상 산출량
- **상수**: `static final double ADVANCED_COMPOST_BONUS = 1.5`
- **테스트**: `FarmingAdvancedCompostTest.testProcessCompost()`
- **의존**: A-008

---

### [x] A-042. 저장소 자동 씨앗 추출
- **파일**: `gather/FarmingAutoSeedRetriever.java` (신규)
- **추가**: `retrieveSeedsFromStorage(String cropType, int needed, BlockPos chestPos)` — 상자에서 필요한 씨앗 자동 인출 계획
- **상수**: `static final int SEED_RETRIEVAL_BATCH_SIZE = 32`
- **테스트**: `FarmingAutoSeedRetrieverTest.testRetrieveSeedsFromStorage()`
- **의존**: A-007

---

### [x] A-043. 작물 성장 모니터링
- **파일**: `gather/FarmingGrowthMonitor.java` (기존 확장)
- **추가**: `monitorGrowthStages(BlockPos fieldMin, BlockPos fieldMax, ServerWorld world)` — 밭 내 모든 작물 성장 단계 스냅샷
- **상수**: `static final int MONITOR_INTERVAL_TICKS = 100`
- **테스트**: `FarmingGrowthMonitorTest.testMonitorGrowthStages()`
- **의존**: 없음

---

### [x] A-044. 밭 경계 표시
- **파일**: `gather/FarmingBoundaryMarker.java` (신규)
- **추가**: `markBoundary(BlockPos min, BlockPos max)` — 밭 경계 좌표 목록 생성 (울타리/횃불 배치 계획)
- **상수**: `static final String BOUNDARY_BLOCK_TYPE = "oak_fence"`
- **테스트**: `FarmingBoundaryMarkerTest.testMarkBoundary()`
- **의존**: 없음

---

### [x] A-045. 농장 명명
- **파일**: `gather/FarmingFieldNamer.java` (신규)
- **추가**: `assignName(String fieldId, String name)` — 밭에 이름 부여, `getNamedField(String name)` — 이름으로 밭 조회
- **상수**: `static final int FIELD_NAME_MAX_LENGTH = 32`
- **테스트**: `FarmingFieldNamerTest.testAssignAndGetName()`
- **의존**: 없음

---

### [x] A-046. 농장 우선순위 순위
- **파일**: `gather/FarmingFieldPrioritizer.java` (기존 확장)
- **추가**: `rankFields(List<String> fieldIds)` — 수확 긴급도/가치 기준 밭 순위 매기기
- **상수**: `static final int PRIORITY_URGENT = 0`
- **테스트**: `FarmingFieldPrioritizerTest.testRankFields()`
- **의존**: 없음

---

### [x] A-047. 가장 가까운 농장 탐색
- **파일**: `gather/FarmingNearestFieldFinder.java` (신규)
- **추가**: `findNearestField(BlockPos currentPos, List<BlockPos> fieldCenters)` — 현재 위치에서 가장 가까운 밭 반환
- **상수**: `static final int NEAREST_FIELD_MAX_SEARCH = 10`
- **테스트**: `FarmingNearestFieldFinderTest.testFindNearestField()`
- **의존**: 없음

---

### [x] A-048. 농장 날씨 대피
- **파일**: `gather/FarmingWeatherShelter.java` (신규)
- **추가**: `findShelter(BlockPos farmPos, ServerWorld world)` — 뇌우 시 가장 가까운 대피 위치 탐색
- **상수**: `static final int SHELTER_SEARCH_RADIUS = 24`
- **테스트**: `FarmingWeatherShelterTest.testFindShelter()`
- **의존**: 없음

---

### [x] A-049. 농업 도구 관리
- **파일**: `gather/FarmingToolManager.java` (신규)
- **추가**: `selectBestTool(String taskType, List<String> availableTools)` — 작업 유형에 최적 도구 선택, `checkToolDurability(String toolId)` — 내구도 확인
- **상수**: `static final int TOOL_DURABILITY_WARNING = 20`
- **테스트**: `FarmingToolManagerTest.testSelectBestTool()`
- **의존**: 없음

---

### [x] A-050. 작물 캘린더
- **파일**: `gather/FarmingCropCalendar.java` (신규)
- **추가**: `getPlantingWindow(String cropType, long currentTick)` — 작물별 심기 적정 시기 반환, `getHarvestWindow(String cropType, long plantedTick)` — 수확 적정 시기
- **상수**: `static final long CALENDAR_DAY_TICKS = 24000L`
- **테스트**: `FarmingCropCalendarTest.testGetPlantingWindow()`
- **의존**: 없음

---

### [x] A-051. 관개 효율
- **파일**: `gather/FarmingIrrigationEfficiency.java` (신규)
- **추가**: `calculateEfficiency(int waterSourceCount, int farmlandCount)` — 물 대비 농경지 비율 기반 관개 효율 계산
- **상수**: `static final double OPTIMAL_WATER_RATIO = 0.125`
- **테스트**: `FarmingIrrigationEfficiencyTest.testCalculateEfficiency()`
- **의존**: A-003

---

### [x] A-052. 홍수 감지
- **파일**: `gather/FarmingFloodDetector.java` (신규)
- **추가**: `detectFlood(BlockPos fieldMin, BlockPos fieldMax, ServerWorld world)` — 농경지 위 물 블록 존재 여부 검사 (밭 침수)
- **상수**: `static final int FLOOD_DAMAGE_THRESHOLD = 3`
- **테스트**: `FarmingFloodDetectorTest.testDetectFlood()`
- **의존**: 없음

---

### [x] A-053. 가뭄 대응
- **파일**: `gather/FarmingDroughtResponse.java` (신규)
- **추가**: `respondToDrought(BlockPos fieldCenter, ServerWorld world)` — 수원지 부족 시 물 양동이 운반/배치 계획
- **상수**: `static final int DROUGHT_WATER_THRESHOLD = 2`
- **테스트**: `FarmingDroughtResponseTest.testRespondToDrought()`
- **의존**: A-014

---

### [x] A-054. 농업 업적
- **파일**: `gather/FarmingAchievements.java` (신규)
- **추가**: `checkAchievement(String achievementId, Map<String, Integer> stats)` — 농업 업적 달성 여부 확인, `getUnlockedAchievements()` — 달성 목록
- **상수**: `static final int ACHIEVEMENT_FIRST_HARVEST = 1`
- **테스트**: `FarmingAchievementsTest.testCheckAchievement()`
- **의존**: A-021

---

### [x] A-055. 심기 패턴 최적화
- **파일**: `gather/FarmingPlantingPattern.java` (기존 확장)
- **추가**: `optimizePlantingPattern(int width, int height, List<String> cropTypes)` — 다중 작물 교차 배치 패턴 생성
- **상수**: `static final int PATTERN_MIN_DIMENSION = 3`
- **테스트**: `FarmingPlantingPatternTest.testOptimizePlantingPattern()`
- **의존**: 없음

---

### [x] A-056. 수확 바구니 용량
- **파일**: `gather/FarmingHarvestBasket.java` (신규)
- **추가**: `calculateCapacity(int inventorySlots, int stackSize)` — 한 번 수확 순회에 담을 수 있는 최대 수확량 계산
- **상수**: `static final int DEFAULT_STACK_SIZE = 64`
- **테스트**: `FarmingHarvestBasketTest.testCalculateCapacity()`
- **의존**: 없음

---

### [x] A-057. 농장 조명
- **파일**: `gather/FarmingLightManager.java` (기존 확장)
- **추가**: `planLighting(BlockPos fieldMin, BlockPos fieldMax, int interval)` — 밭 내 광원 배치 계획 (성장 촉진/몹 방지)
- **상수**: `static final int LIGHT_PLACEMENT_INTERVAL = 6`
- **테스트**: `FarmingLightManagerTest.testPlanLighting()`
- **의존**: 없음

---

### [x] A-058. 울타리 자동 수리 개념
- **파일**: `gather/FarmingFenceAutoRepair.java` (신규)
- **추가**: `detectDamagedFence(BlockPos fieldMin, BlockPos fieldMax, ServerWorld world)` — 손상된 울타리 위치 탐지, `planRepair(List<BlockPos> damaged)` — 수리 계획
- **상수**: `static final int FENCE_REPAIR_PRIORITY = 2`
- **테스트**: `FarmingFenceAutoRepairTest.testDetectDamagedFence()`
- **의존**: A-020

---

### [x] A-059. 농장 개요 상태
- **파일**: `gather/FarmingOverviewStatus.java` (신규)
- **추가**: `generateOverview(List<String> fieldIds)` — 전체 농장 시스템 상태 요약 (밭 수/총 면적/수확 대기/보안 상태)
- **상수**: `static final String STATUS_HEALTHY = "farm.status.healthy"`
- **테스트**: `FarmingOverviewStatusTest.testGenerateOverview()`
- **의존**: A-021

---

### [x] A-060. 농업 통합 틱
- **파일**: `gather/FarmingIntegratorTick.java` (신규)
- **추가**: `tick(long currentTick, ServerWorld world)` — 매 틱 농업 하위 시스템 통합 호출 (모니터링/긴급수확/큐처리)
- **상수**: `static final int INTEGRATOR_TICK_INTERVAL = 20`
- **테스트**: `FarmingIntegratorTickTest.testTick()`
- **의존**: A-038, A-043

---

## B. 축산 마스터 (061–120)

### [x] B-061. 번식 쌍 최적화
- **파일**: `gather/AnimalBreedingPairOptimizer.java` (신규)
- **추가**: `findOptimalPairs(List<String> animals, String animalType)` — 같은 종류 동물 중 최적 번식 쌍 선택
- **상수**: `static final int MIN_BREEDING_PAIR_DISTANCE = 3`
- **테스트**: `AnimalBreedingPairOptimizerTest.testFindOptimalPairs()`
- **의존**: 없음

---

### [x] B-062. 동물 건강 점수
- **파일**: `gather/AnimalHealthTracker.java` (기존 확장)
- **추가**: `calculateHealthScore(String animalId, float health, float maxHealth, boolean isFed)` — 종합 건강 점수 0~100
- **상수**: `static final int HEALTH_SCORE_MAX = 100`
- **테스트**: `AnimalHealthTrackerTest.testCalculateHealthScore()`
- **의존**: 없음

---

### [x] B-063. 우리 수용 인원 계산
- **파일**: `gather/AnimalPenCapacityCalculator.java` (신규)
- **추가**: `calculateCapacity(BlockPos penMin, BlockPos penMax)` — 우리 면적 기반 최적/최대 수용 마리수 계산
- **상수**: `static final int BLOCKS_PER_ANIMAL = 4`
- **테스트**: `AnimalPenCapacityCalculatorTest.testCalculateCapacity()`
- **의존**: 없음

---

### [x] B-064. 양털 수집 스케줄
- **파일**: `gather/AnimalWoolScheduler.java` (신규)
- **추가**: `scheduleWoolCollection(int sheepCount, long lastShearTick, long currentTick)` — 양털 재생 주기 기반 수집 스케줄
- **상수**: `static final long WOOL_REGROWTH_TICKS = 6000L`
- **테스트**: `AnimalWoolSchedulerTest.testScheduleWoolCollection()`
- **의존**: 없음

---

### [x] B-065. 달걀 수집 경로
- **파일**: `gather/AnimalEggCollectionRoute.java` (신규)
- **추가**: `planEggRoute(List<BlockPos> chickenPens, BlockPos start)` — 닭장 순회 최적 경로 생성
- **상수**: `static final long EGG_LAY_INTERVAL_TICKS = 6000L`
- **테스트**: `AnimalEggCollectionRouteTest.testPlanEggRoute()`
- **의존**: 없음

---

### [x] B-066. 가죽/고기 추적
- **파일**: `gather/AnimalProductTracker.java` (신규)
- **추가**: `trackProduct(String animalType, String productType, int count)` — 동물 부산물 입출 추적, `getProductTotal(String productType)` — 총량 조회
- **상수**: `static final int PRODUCT_TRACKING_MAX_TYPES = 20`
- **테스트**: `AnimalProductTrackerTest.testTrackProduct()`
- **의존**: 없음

---

### [x] B-067. 동물 운송 경로 탐색
- **파일**: `gather/AnimalTransportPathfinder.java` (신규)
- **추가**: `findTransportPath(BlockPos from, BlockPos to, ServerWorld world)` — 동물 유도 경로 (리드/미끼) 최적 경로 계산
- **상수**: `static final int TRANSPORT_MAX_DISTANCE = 64`
- **테스트**: `AnimalTransportPathfinderTest.testFindTransportPath()`
- **의존**: 없음

---

### [x] B-068. 혈통 추적기
- **파일**: `gather/AnimalLineageTracker.java` (신규)
- **추가**: `recordBreeding(String parentA, String parentB, String offspring)` — 교배 기록 저장, `getLineage(String animalId)` — 혈통 조회
- **상수**: `static final int LINEAGE_MAX_DEPTH = 5`
- **테스트**: `AnimalLineageTrackerTest.testRecordBreeding()`
- **의존**: 없음

---

### [x] B-069. 아기 동물 보호 우선순위
- **파일**: `gather/AnimalBabyProtector.java` (신규)
- **추가**: `prioritizeBabyProtection(List<String> nearbyEntities, BlockPos penCenter)` — 아기 동물 근처 위험 요소 감지 및 보호 행동 우선순위
- **상수**: `static final int BABY_PROTECTION_RADIUS = 12`
- **테스트**: `AnimalBabyProtectorTest.testPrioritizeBabyProtection()`
- **의존**: 없음

---

### [x] B-070. 포식자 방어 활성화
- **파일**: `gather/AnimalPredatorDefense.java` (신규)
- **추가**: `activateDefense(String predatorType, BlockPos predatorPos, BlockPos penPos)` — 늑대/좀비 등 포식자 접근 시 방어 모드 활성화
- **상수**: `static final int PREDATOR_ALERT_RADIUS = 16`
- **테스트**: `AnimalPredatorDefenseTest.testActivateDefense()`
- **의존**: 없음

---

### [x] B-071. 동물 행복도 추정
- **파일**: `gather/AnimalHappinessEstimator.java` (신규)
- **추가**: `estimateHappiness(int penSize, int animalCount, boolean hasFoodNearby, boolean hasLight)` — 동물 복지 점수 0~100
- **상수**: `static final int HAPPINESS_OPTIMAL_DENSITY = 8`
- **테스트**: `AnimalHappinessEstimatorTest.testEstimateHappiness()`
- **의존**: 없음

---

### [x] B-072. 목초지 순환
- **파일**: `gather/AnimalPastureRotation.java` (신규)
- **추가**: `planPastureRotation(List<String> pastureIds, int herdSize)` — 목초지 순환 계획 (풀 재생 대기)
- **상수**: `static final long GRASS_REGROWTH_TICKS = 12000L`
- **테스트**: `AnimalPastureRotationTest.testPlanPastureRotation()`
- **의존**: 없음

---

### [x] B-073. 우유 수집 스케줄
- **파일**: `gather/AnimalMilkScheduler.java` (신규)
- **추가**: `scheduleMilkCollection(int cowCount, long lastMilkTick, long currentTick)` — 소 우유 채취 스케줄링
- **상수**: `static final long MILK_COOLDOWN_TICKS = 6000L`
- **테스트**: `AnimalMilkSchedulerTest.testScheduleMilkCollection()`
- **의존**: 없음

---

### [x] B-074. 꿀 추적기
- **파일**: `gather/AnimalHoneyTracker.java` (신규)
- **추가**: `trackHoneyLevel(BlockPos beehivePos, ServerWorld world)` — 벌집 꿀 레벨 추적, `isReadyForHarvest(BlockPos beehivePos)` — 수확 가능 여부
- **상수**: `static final int HONEY_MAX_LEVEL = 5`
- **테스트**: `AnimalHoneyTrackerTest.testTrackHoneyLevel()`
- **의존**: 없음

---

### [x] B-075. 특수 동물 처리기
- **파일**: `gather/AnimalExoticHandler.java` (신규)
- **추가**: `handleExoticAnimal(String animalType)` — 앵무새/판다/거북 등 특수 동물별 관리 전략 반환
- **상수**: `static final int EXOTIC_ANIMAL_TYPES = 8`
- **테스트**: `AnimalExoticHandlerTest.testHandleExoticAnimal()`
- **의존**: 없음

---

### [x] B-076. 동물 먹이 선호도 기억
- **파일**: `gather/AnimalFoodPreference.java` (신규)
- **추가**: `recordPreference(String animalType, String foodItem)` — 동물별 먹이 매핑 저장, `getPreferredFood(String animalType)` — 선호 먹이 조회
- **상수**: `static final int FOOD_PREFERENCE_CACHE_SIZE = 30`
- **테스트**: `AnimalFoodPreferenceTest.testRecordAndGetPreference()`
- **의존**: 없음

---

### [x] B-077. 우리 설계 추천
- **파일**: `gather/AnimalPenDesignRecommender.java` (신규)
- **추가**: `recommendDesign(String animalType, int count)` — 동물 종류/수에 맞는 최적 우리 크기/모양 추천
- **상수**: `static final int PEN_MIN_SIZE = 16`
- **테스트**: `AnimalPenDesignRecommenderTest.testRecommendDesign()`
- **의존**: B-063

---

### [x] B-078. 번식 쿨다운 추적
- **파일**: `gather/AnimalBreedCooldownTracker.java` (신규)
- **추가**: `recordBreeding(String animalId, long tick)` — 번식 기록, `canBreed(String animalId, long currentTick)` — 쿨다운 확인
- **상수**: `static final long BREED_COOLDOWN_TICKS = 6000L`
- **테스트**: `AnimalBreedCooldownTrackerTest.testCanBreed()`
- **의존**: 없음

---

### [x] B-079. 개체수 예측
- **파일**: `gather/AnimalPopulationModel.java` (기존 확장)
- **추가**: `predictPopulation(int currentCount, int breedingPairs, int deathRate, int ticks)` — 시간 경과에 따른 개체수 예측
- **상수**: `static final double NATURAL_DEATH_RATE = 0.001`
- **테스트**: `AnimalPopulationModelTest.testPredictPopulation()`
- **의존**: 없음

---

### [x] B-080. 동물 인구 조사
- **파일**: `gather/AnimalCensus.java` (신규)
- **추가**: `conductCensus(ServerWorld world, BlockPos center, int radius)` — 범위 내 동물 종류별 개체수 집계
- **상수**: `static final int CENSUS_DEFAULT_RADIUS = 48`
- **테스트**: `AnimalCensusTest.testConductCensus()`
- **의존**: 없음

---

### [x] B-081. 도축 임계값
- **파일**: `gather/AnimalSlaughterDecider.java` (기존 확장)
- **추가**: `shouldSlaughter(String animalType, int currentCount, int targetCount)` — 개체수 초과 시 도축 결정
- **상수**: `static final int SLAUGHTER_KEEP_MIN = 2`
- **테스트**: `AnimalSlaughterDeciderTest.testShouldSlaughter()`
- **의존**: 없음

---

### [x] B-082. 동물 명명
- **파일**: `gather/AnimalNamingSystem.java` (신규)
- **추가**: `assignName(String animalId, String name)` — 동물에 이름 부여, `getAnimalByName(String name)` — 이름으로 동물 조회
- **상수**: `static final int ANIMAL_NAME_MAX_LENGTH = 24`
- **테스트**: `AnimalNamingSystemTest.testAssignAndGetName()`
- **의존**: 없음

---

### [x] B-083. 동물 위치 추적
- **파일**: `gather/AnimalLocationTracker.java` (기존 확장)
- **추가**: `updateLocation(String animalId, BlockPos pos, long tick)` — 위치 업데이트, `getLastKnownLocation(String animalId)` — 마지막 위치
- **상수**: `static final long LOCATION_UPDATE_INTERVAL = 200L`
- **테스트**: `AnimalLocationTrackerTest.testUpdateAndGetLocation()`
- **의존**: 없음

---

### [x] B-084. 탈출 감지
- **파일**: `gather/AnimalEscapeDetector.java` (기존 확장)
- **추가**: `detectEscape(String animalId, BlockPos penMin, BlockPos penMax, BlockPos currentPos)` — 우리 밖 이탈 감지
- **상수**: `static final int ESCAPE_MARGIN_BLOCKS = 2`
- **테스트**: `AnimalEscapeDetectorTest.testDetectEscape()`
- **의존**: B-083

---

### [x] B-085. 사망 알림
- **파일**: `gather/AnimalDeathNotifier.java` (신규)
- **추가**: `notifyDeath(String animalId, String cause, long tick)` — 동물 사망 이벤트 기록 및 알림 status code
- **상수**: `static final String DEATH_NOTIFY_STATUS = "animal.death.notify"`
- **테스트**: `AnimalDeathNotifierTest.testNotifyDeath()`
- **의존**: 없음

---

### [x] B-086. 수의 검진 시뮬레이션
- **파일**: `gather/AnimalVetCheck.java` (신규)
- **추가**: `performVetCheck(String animalId, float health, int age, boolean isFed)` — 종합 건강 진단 결과 반환
- **상수**: `static final float VET_CHECK_HEALTHY_THRESHOLD = 0.8f`
- **테스트**: `AnimalVetCheckTest.testPerformVetCheck()`
- **의존**: B-062

---

### [x] B-087. 사료 저장 관리
- **파일**: `gather/AnimalFeedStorageManager.java` (신규)
- **추가**: `checkFeedStock(String feedType)` — 사료 재고 확인, `estimateDaysOfFeed(String feedType, int animalCount)` — 남은 일수 계산
- **상수**: `static final int FEED_PER_ANIMAL_PER_DAY = 2`
- **테스트**: `AnimalFeedStorageManagerTest.testEstimateDaysOfFeed()`
- **의존**: 없음

---

### [x] B-088. 방목 확장
- **파일**: `gather/AnimalPenExpander.java` (기존 확장)
- **추가**: `planGrazingExpansion(BlockPos currentPen, int additionalAnimals, ServerWorld world)` — 추가 동물을 위한 방목지 확장 계획
- **상수**: `static final int EXPANSION_BLOCKS_PER_ANIMAL = 6`
- **테스트**: `AnimalPenExpanderTest.testPlanGrazingExpansion()`
- **의존**: B-063

---

### [x] B-089. 번식 쿼터
- **파일**: `gather/AnimalBreedingQuota.java` (신규)
- **추가**: `setQuota(String animalType, int targetCount)` — 종류별 목표 개체수 설정, `isQuotaMet(String animalType, int current)` — 달성 여부
- **상수**: `static final int DEFAULT_QUOTA = 10`
- **테스트**: `AnimalBreedingQuotaTest.testSetAndCheckQuota()`
- **의존**: 없음

---

### [x] B-090. 거래 가치 추정
- **파일**: `gather/AnimalTradeAdvisor.java` (기존 확장)
- **추가**: `estimateTradeValue(String animalType, String productType, int quantity)` — 동물 부산물 에메랄드 환산 가치
- **상수**: `static final int BASE_LEATHER_VALUE = 1`
- **테스트**: `AnimalTradeAdvisorTest.testEstimateTradeValue()`
- **의존**: 없음

---

### B-091. 동물 스킬 훈련 개념 [x]
- **파일**: `gather/AnimalSkillTrainer.java` (신규)
- **추가**: `trainAnimal(String animalId, String skillType, int sessions)` — 동물 훈련 진행도 관리 (늑대 명령/말 길들이기)
- **상수**: `static final int TRAINING_SESSIONS_TO_MASTER = 10`
- **테스트**: `AnimalSkillTrainerTest.testTrainAnimal()`
- **의존**: 없음

---

### B-092. 탑승 준비 (말 길들이기) [x]
- **파일**: `gather/AnimalMountPreparation.java` (신규)
- **추가**: `prepareMounting(String horseId, int tameProgress)` — 말 길들이기 진행도 관리 및 안장/갑옷 준비 계획
- **상수**: `static final int TAME_ATTEMPTS_MAX = 20`
- **테스트**: `AnimalMountPreparationTest.testPrepareMounting()`
- **의존**: 없음

---

### B-093. 늑대/고양이 충성도 [x]
- **파일**: `gather/AnimalPetLoyalty.java` (신규)
- **추가**: `trackLoyalty(String petId, String petType, int interactionCount)` — 반려동물 충성도 추적, `getLoyaltyLevel(String petId)` — 충성도 등급
- **상수**: `static final int LOYALTY_MAX = 100`
- **테스트**: `AnimalPetLoyaltyTest.testTrackLoyalty()`
- **의존**: 없음

---

### B-094. 동물 경보 (적 근처 우리) [x]
- **파일**: `gather/AnimalAlertSystem.java` (기존 확장)
- **추가**: `checkHostileNearPen(BlockPos penCenter, int radius, ServerWorld world)` — 우리 근처 적대 몹 감지 시 경보
- **상수**: `static final int ALERT_HOSTILE_RADIUS = 20`
- **테스트**: `AnimalAlertSystemTest.testCheckHostileNearPen()`
- **의존**: 없음

---

### B-095. 야간 보호소 [x]
- **파일**: `gather/AnimalNightShelter.java` (신규)
- **추가**: `ensureNightShelter(BlockPos penPos, ServerWorld world, long worldTime)` — 야간 시 동물 보호소 이동 필요성 판단
- **상수**: `static final long NIGHT_START_TICK = 13000L`
- **테스트**: `AnimalNightShelterTest.testEnsureNightShelter()`
- **의존**: 없음

---

### B-096. 급수 확인 [x]
- **파일**: `gather/AnimalWaterSupplyChecker.java` (신규)
- **추가**: `checkWaterSupply(BlockPos penMin, BlockPos penMax, ServerWorld world)` — 우리 내 물 블록 존재 여부 확인
- **상수**: `static final int WATER_BLOCKS_PER_PEN = 1`
- **테스트**: `AnimalWaterSupplyCheckerTest.testCheckWaterSupply()`
- **의존**: 없음

---

### B-097. 우리 조명 [x]
- **파일**: `gather/AnimalPenLightingManager.java` (기존 확장)
- **추가**: `checkLighting(BlockPos penMin, BlockPos penMax, ServerWorld world)` — 우리 내 밝기 레벨 검사, 어두운 구역 보고
- **상수**: `static final int MIN_LIGHT_LEVEL = 8`
- **테스트**: `AnimalPenLightingManagerTest.testCheckLighting()`
- **의존**: 없음

---

### B-098. 우리 청소 개념 [x]
- **파일**: `gather/AnimalPenCleaner.java` (신규)
- **추가**: `assessCleanliness(BlockPos penMin, BlockPos penMax, ServerWorld world)` — 우리 내 불필요 블록(잡풀 등) 탐지, `planCleanup(List<BlockPos> debris)` — 청소 계획
- **상수**: `static final int CLEANUP_INTERVAL_TICKS = 24000`
- **테스트**: `AnimalPenCleanerTest.testAssessCleanliness()`
- **의존**: 없음

---

### B-099. 부산물 품질 점수 [x]
- **파일**: `gather/AnimalProductQualityScorer.java` (신규)
- **추가**: `scoreProductQuality(String productType, int healthScore, int happinessScore)` — 건강/행복 기반 부산물 품질 점수
- **상수**: `static final int QUALITY_SCORE_MAX = 100`
- **테스트**: `AnimalProductQualityScorerTest.testScoreProductQuality()`
- **의존**: B-062, B-071

---

### B-100. 쾌적도 점수 [x]
- **파일**: `gather/AnimalComfortScorer.java` (신규)
- **추가**: `calculateComfort(int penSize, int lightLevel, boolean hasWater, boolean hasShelter)` — 종합 쾌적도 점수
- **상수**: `static final int COMFORT_PERFECT_SCORE = 100`
- **테스트**: `AnimalComfortScorerTest.testCalculateComfort()`
- **의존**: 없음

---

### B-101. 무리 행동 시뮬레이션 [x]
- **파일**: `gather/AnimalHerdBehavior.java` (신규)
- **추가**: `simulateHerdMovement(List<BlockPos> animalPositions, BlockPos leader)` — 무리 이동 패턴 시뮬레이션
- **상수**: `static final int HERD_COHESION_RADIUS = 8`
- **테스트**: `AnimalHerdBehaviorTest.testSimulateHerdMovement()`
- **의존**: 없음

---

### B-102. 야생 이주 패턴 [x]
- **파일**: `gather/AnimalWildMigration.java` (신규)
- **추가**: `predictMigration(String biome, long worldTime)` — 바이옴/시간 기반 야생 동물 출현 예측
- **상수**: `static final long MIGRATION_CHECK_INTERVAL = 48000L`
- **테스트**: `AnimalWildMigrationTest.testPredictMigration()`
- **의존**: 없음

---

### B-103. 동물 유인 (미끼 먹이) [x]
- **파일**: `gather/AnimalLureSystem.java` (신규)
- **추가**: `lureAnimal(String animalType, BlockPos targetPos)` — 적절한 먹이로 동물 유인 계획
- **상수**: `static final int LURE_EFFECTIVE_RADIUS = 10`
- **테스트**: `AnimalLureSystemTest.testLureAnimal()`
- **의존**: B-076

---

### B-104. 가축 자동화 [x]
- **파일**: `gather/AnimalPenningAutomation.java` (신규)
- **추가**: `automatePenning(String animalType, BlockPos penPos, int targetCount)` — 우리 안으로 동물 자동 수용 프로세스
- **상수**: `static final int PENNING_BATCH_SIZE = 4`
- **테스트**: `AnimalPenningAutomationTest.testAutomatePenning()`
- **의존**: B-103

---

### B-105. 부산물 저장 파이프라인 [x]
- **파일**: `gather/AnimalProductStorage.java` (기존 확장)
- **추가**: `buildStoragePipeline(String productType, BlockPos penPos, BlockPos chestPos)` — 부산물 수집→운반→저장 자동 파이프라인
- **상수**: `static final int STORAGE_PIPELINE_MAX_DISTANCE = 32`
- **테스트**: `AnimalProductStorageTest.testBuildStoragePipeline()`
- **의존**: 없음

---

### B-106. 희귀 조우 기록 [x]
- **파일**: `gather/AnimalRareEncounterLog.java` (신규)
- **추가**: `logRareEncounter(String entityType, BlockPos pos, long tick)` — 희귀 동물 (판다/앵무새/무시룸소) 발견 기록
- **상수**: `static final int RARE_ENCOUNTER_LOG_MAX = 50`
- **테스트**: `AnimalRareEncounterLogTest.testLogRareEncounter()`
- **의존**: 없음

---

### B-107. 번식 업적 [x]
- **파일**: `gather/AnimalBreedingAchievements.java` (신규)
- **추가**: `checkAchievement(String achievementId, Map<String, Integer> breedingStats)` — 번식 관련 업적 달성 확인
- **상수**: `static final int ACHIEVEMENT_FIRST_BREED = 1`
- **테스트**: `AnimalBreedingAchievementsTest.testCheckAchievement()`
- **의존**: 없음

---

### B-108. 관리 일과 루틴 [x]
- **파일**: `gather/AnimalDailyRoutine.java` (신규)
- **추가**: `generateDailyRoutine(List<String> penIds, long currentTick)` — 먹이주기/수집/점검 일과 계획
- **상수**: `static final int ROUTINE_TASKS_PER_DAY = 6`
- **테스트**: `AnimalDailyRoutineTest.testGenerateDailyRoutine()`
- **의존**: 없음

---

### B-109. 긴급 대피 [x]
- **파일**: `gather/AnimalEmergencyEvacuation.java` (신규)
- **추가**: `planEvacuation(BlockPos penPos, String threatType, BlockPos safezone)` — 위협 시 동물 대피 경로 계획
- **상수**: `static final int EVACUATION_PRIORITY_BABY = 0`
- **테스트**: `AnimalEmergencyEvacuationTest.testPlanEvacuation()`
- **의존**: 없음

---

### B-110. 축산 스킬 레벨 [x]
- **파일**: `gather/AnimalHusbandrySkill.java` (신규)
- **추가**: `addExperience(String action, int amount)` — 축산 행동별 경험치 추가, `getLevel()` — 현재 축산 레벨
- **상수**: `static final int HUSBANDRY_XP_PER_LEVEL = 120`
- **테스트**: `AnimalHusbandrySkillTest.testAddExperienceAndLevel()`
- **의존**: 없음

---

### B-111. 날씨 보호 [x]
- **파일**: `gather/AnimalWeatherProtection.java` (신규)
- **추가**: `assessWeatherRisk(String weatherType, BlockPos penPos, boolean hasShelter)` — 날씨 위험도 평가 및 보호 조치 필요성
- **상수**: `static final String WEATHER_THUNDERSTORM = "thunderstorm"`
- **테스트**: `AnimalWeatherProtectionTest.testAssessWeatherRisk()`
- **의존**: 없음

---

### B-112. 계절별 번식 [x]
- **파일**: `gather/AnimalSeasonalBreeding.java` (신규)
- **추가**: `isBreedingSeason(String animalType, long worldTime)` — 가상 계절 기반 번식 적합 시기 판정
- **상수**: `static final long ANIMAL_SEASON_TICKS = 168000L`
- **테스트**: `AnimalSeasonalBreedingTest.testIsBreedingSeason()`
- **의존**: 없음

---

### B-113. 나이 추적 [x]
- **파일**: `gather/AnimalAgeTracker.java` (신규)
- **추가**: `trackAge(String animalId, long bornTick, long currentTick)` — 동물 나이 계산 (아기/성체 판정)
- **상수**: `static final long BABY_GROWTH_TICKS = 24000L`
- **테스트**: `AnimalAgeTrackerTest.testTrackAge()`
- **의존**: 없음

---

### B-114. 생산 이력 [x]
- **파일**: `gather/AnimalProductionHistory.java` (신규)
- **추가**: `recordProduction(String animalId, String productType, int amount, long tick)` — 개체별 생산 기록, `getProductionHistory(String animalId)` — 이력 조회
- **상수**: `static final int PRODUCTION_HISTORY_MAX = 100`
- **테스트**: `AnimalProductionHistoryTest.testRecordProduction()`
- **의존**: 없음

---

### B-115. 사료 최적화 [x]
- **파일**: `gather/AnimalFeedOptimizer.java` (신규)
- **추가**: `optimizeFeedDistribution(Map<String, Integer> feedStock, Map<String, Integer> animalCounts)` — 사료 종류별 최적 배분 계획
- **상수**: `static final double FEED_WASTE_TOLERANCE = 0.1`
- **테스트**: `AnimalFeedOptimizerTest.testOptimizeFeedDistribution()`
- **의존**: B-087

---

### B-116. 무리/떼 크기 관리 [x]
- **파일**: `gather/AnimalFlockManager.java` (신규)
- **추가**: `manageFlockSize(String animalType, int current, int target)` — 목표 대비 현재 무리 크기 조정 계획
- **상수**: `static final int FLOCK_SIZE_TOLERANCE = 2`
- **테스트**: `AnimalFlockManagerTest.testManageFlockSize()`
- **의존**: B-089

---

### B-117. 방어 진형 [x]
- **파일**: `gather/AnimalDefenseFormation.java` (신규)
- **추가**: `formDefensivePosition(List<BlockPos> animalPositions, BlockPos threatPos)` — 위협 시 동물 방어 진형 배치 계획
- **상수**: `static final int DEFENSE_FORMATION_RADIUS = 5`
- **테스트**: `AnimalDefenseFormationTest.testFormDefensivePosition()`
- **의존**: 없음

---

### B-118. 부산물 가공 체인 [x]
- **파일**: `gather/AnimalProductProcessingChain.java` (신규)
- **추가**: `planProcessingChain(String rawProduct)` — 원재료→가공품 변환 체인 (가죽→갑옷, 양털→카펫 등)
- **상수**: `static final int PROCESSING_STEPS_MAX = 3`
- **테스트**: `AnimalProductProcessingChainTest.testPlanProcessingChain()`
- **의존**: 없음

---

### B-119. 시스템 상태 생성 [x]
- **파일**: `gather/AnimalSystemHealthCheck.java` (기존 확장)
- **추가**: `generateSystemStatus(List<String> penIds)` — 전체 축산 시스템 건강도 보고서 status code
- **상수**: `static final String SYSTEM_STATUS_OK = "animal.system.ok"`
- **테스트**: `AnimalSystemHealthCheckTest.testGenerateSystemStatus()`
- **의존**: 없음

---

### B-120. 축산 통합 틱 [x]
- **파일**: `gather/AnimalIntegratorTick.java` (신규)
- **추가**: `tick(long currentTick, ServerWorld world)` — 매 틱 축산 하위 시스템 통합 호출 (건강체크/경보/사료/수집)
- **상수**: `static final int ANIMAL_INTEGRATOR_INTERVAL = 20`
- **테스트**: `AnimalIntegratorTickTest.testTick()`
- **의존**: B-094, B-108

---

## C. 경제 시스템 (121–180)

### C-121. 주민 거래 카탈로그 스캐너 [x]
- **파일**: `gather/TradeOfferScanner.java` (기존 확장)
- **추가**: `scanVillagerOffers(String villagerId, ServerWorld world)` — 주민의 모든 거래 목록 스캔 및 캐시
- **상수**: `static final int OFFER_CACHE_DURATION_TICKS = 12000`
- **테스트**: `TradeOfferScannerTest.testScanVillagerOffers()`
- **의존**: 없음

---

### C-122. 에메랄드 잔고 추적 [x]
- **파일**: `gather/TradeEmeraldBalanceTracker.java` (신규)
- **추가**: `trackBalance(int current)` — 에메랄드 잔고 기록, `getBalanceHistory(int entries)` — 잔고 변동 이력
- **상수**: `static final int BALANCE_HISTORY_MAX = 100`
- **테스트**: `TradeEmeraldBalanceTrackerTest.testTrackBalance()`
- **의존**: 없음

---

### C-123. 수요/공급 추적 [x]
- **파일**: `gather/TradeSupplyDemandTracker.java` (신규)
- **추가**: `trackSupply(String itemType, int available)` — 아이템별 공급량 기록, `trackDemand(String itemType, int needed)` — 수요량 기록
- **상수**: `static final int SUPPLY_DEMAND_HISTORY = 50`
- **테스트**: `TradeSupplyDemandTrackerTest.testTrackSupplyDemand()`
- **의존**: 없음

---

### C-124. 수익성 높은 거래 식별 [x]
- **파일**: `gather/TradeProfitCalculator.java` (기존 확장)
- **추가**: `identifyProfitableTrades(List<String> availableOffers)` — 이익률 기준 거래 정렬 및 상위 거래 식별
- **상수**: `static final double MIN_PROFIT_MARGIN = 0.2`
- **테스트**: `TradeProfitCalculatorTest.testIdentifyProfitableTrades()`
- **의존**: C-121

---

### C-125. 마법 부여 책 우선순위 [x]
- **파일**: `gather/TradeEnchantedBookPriority.java` (신규)
- **추가**: `prioritizeEnchantedBooks(List<String> availableBooks)` — 마법 부여 책 가치 순위 (멘딩>날카로움 등)
- **상수**: `static final int MENDING_PRIORITY = 1`
- **테스트**: `TradeEnchantedBookPriorityTest.testPrioritizeEnchantedBooks()`
- **의존**: 없음

---

### C-126. 희귀 아이템 감시 목록 [x]
- **파일**: `gather/TradeRareItemWatchlist.java` (신규)
- **추가**: `addToWatchlist(String itemType)` — 감시 대상 등록, `checkWatchlist(List<String> availableOffers)` — 감시 대상 매칭
- **상수**: `static final int WATCHLIST_MAX_ITEMS = 20`
- **테스트**: `TradeRareItemWatchlistTest.testAddAndCheckWatchlist()`
- **의존**: 없음

---

### C-127. 대량 거래 계산기 [x]
- **파일**: `gather/TradeBatchOptimizer.java` (기존 확장)
- **추가**: `calculateBulkTrade(String itemType, int quantity, int pricePerUnit)` — 대량 거래 시 필요 에메랄드/아이템 계산
- **상수**: `static final int BULK_DISCOUNT_THRESHOLD = 16`
- **테스트**: `TradeBatchOptimizerTest.testCalculateBulkTrade()`
- **의존**: 없음

---

### C-128. 주민별 거래 평판 [x]
- **파일**: `gather/TradeMerchantRelationship.java` (기존 확장)
- **추가**: `recordReputation(String villagerId, int change)` — 거래 횟수 기반 평판 변동, `getReputation(String villagerId)` — 현재 평판
- **상수**: `static final int REPUTATION_MAX = 100`
- **테스트**: `TradeMerchantRelationshipTest.testRecordReputation()`
- **의존**: 없음

---

### C-129. 시장 가격 기억 [x]
- **파일**: `gather/TradeMarketPriceMemory.java` (신규)
- **추가**: `recordPrice(String itemType, int price, long tick)` — 아이템 가격 기록, `getAveragePrice(String itemType)` — 평균 가격
- **상수**: `static final int PRICE_MEMORY_MAX = 200`
- **테스트**: `TradeMarketPriceMemoryTest.testRecordAndGetPrice()`
- **의존**: 없음

---

### C-130. 상인 관계도 [x]
- **파일**: `gather/TradeMerchantRelationship.java` (기존 확장)
- **추가**: `buildRelationshipMap(List<String> villagerIds)` — 모든 주민과의 관계 등급 맵 생성
- **상수**: `static final int RELATIONSHIP_TRUSTED = 80`
- **테스트**: `TradeMerchantRelationshipTest.testBuildRelationshipMap()`
- **의존**: C-128

---

### C-131. 화폐 보유 임계값 [x]
- **파일**: `gather/TradeCurrencyManager.java` (기존 확장)
- **추가**: `checkReserve(int currentEmeralds)` — 최소 보유 에메랄드 이하인지 확인, 경고 status code
- **상수**: `static final int EMERALD_RESERVE_MIN = 10`
- **테스트**: `TradeCurrencyManagerTest.testCheckReserve()`
- **의존**: 없음

---

### C-132. 경제 목표 설정기 [x]
- **파일**: `gather/TradeGoalSetter.java` (기존 확장)
- **추가**: `setEconomicGoal(String goalType, int targetAmount, long deadline)` — 에메랄드 저축/특정 아이템 확보 목표 설정
- **상수**: `static final int GOAL_PRIORITY_HIGH = 1`
- **테스트**: `TradeGoalSetterTest.testSetEconomicGoal()`
- **의존**: 없음

---

### C-133. 교역 경로 플래너 [x]
- **파일**: `gather/TradeRoutePlanner.java` (기존 확장)
- **추가**: `planTradeRoute(List<BlockPos> villagerLocations, BlockPos start)` — 주민 위치 기반 최적 거래 순회 경로
- **상수**: `static final int TRADE_ROUTE_MAX_STOPS = 10`
- **테스트**: `TradeRoutePlannerTest.testPlanTradeRoute()`
- **의존**: 없음

---

### C-134. 거래 협상 시뮬레이션 [x]
- **파일**: `gather/TradeNegotiationSimulator.java` (신규)
- **추가**: `simulateNegotiation(String villagerId, String itemType, int desiredPrice)` — 거래 가격 협상 결과 예측 (할인 적용)
- **상수**: `static final double HERO_DISCOUNT_RATE = 0.3`
- **테스트**: `TradeNegotiationSimulatorTest.testSimulateNegotiation()`
- **의존**: C-128

---

### C-135. 직업 가치 순위 [x]
- **파일**: `gather/TradeProfessionCatalog.java` (기존 확장)
- **추가**: `rankProfessions(List<String> professions)` — 직업별 평균 수익성 순위 반환
- **상수**: `static final int PROFESSION_COUNT = 13`
- **테스트**: `TradeProfessionCatalogTest.testRankProfessions()`
- **의존**: 없음

---

### [x] C-136. 거래 타이밍 최적화 (재입고)
- **파일**: `gather/TradeRestockPredictor.java` (기존 확장)
- **추가**: `predictRestock(String villagerId, long lastTradeTick, long currentTick)` — 주민 재입고 시점 예측
- **상수**: `static final long RESTOCK_INTERVAL_TICKS = 24000L`
- **테스트**: `TradeRestockPredictorTest.testPredictRestock()`
- **의존**: 없음

---

### [x] C-137. 거래 인벤토리 준비
- **파일**: `gather/TradeInventoryTracker.java` (기존 확장)
- **추가**: `prepareInventory(String targetTrade, int quantity)` — 거래에 필요한 아이템 인벤토리 사전 준비 계획
- **상수**: `static final int INVENTORY_PREP_SLOTS = 9`
- **테스트**: `TradeInventoryTrackerTest.testPrepareInventory()`
- **의존**: 없음

---

### [x] C-138. 에메랄드 파밍 전략
- **파일**: `gather/TradeEmeraldPlanner.java` (기존 확장)
- **추가**: `planEmeraldFarming(Map<String, Integer> cropInventory, List<String> availableTrades)` — 작물→에메랄드 변환 최적 전략
- **상수**: `static final int EMERALD_FARM_BATCH = 32`
- **테스트**: `TradeEmeraldPlannerTest.testPlanEmeraldFarming()`
- **의존**: 없음

---

### [x] C-139. 주민 번식 거래용
- **파일**: `gather/TradeVillagerBreedingPlanner.java` (신규)
- **추가**: `planVillagerBreeding(int currentVillagers, int targetProfessions)` — 원하는 직업 주민 확보를 위한 번식 계획
- **상수**: `static final int VILLAGER_BREEDING_BEDS_NEEDED = 1`
- **테스트**: `TradeVillagerBreedingPlannerTest.testPlanVillagerBreeding()`
- **의존**: 없음

---

### [x] C-140. 사서 헌팅 전략
- **파일**: `gather/TradeStrategyLibrarian.java` (기존 확장)
- **추가**: `huntLibrarian(List<String> desiredEnchantments)` — 원하는 마법 부여 책 보유 사서 탐색 전략
- **상수**: `static final int LIBRARIAN_RESET_MAX_ATTEMPTS = 20`
- **테스트**: `TradeStrategyLibrarianTest.testHuntLibrarian()`
- **의존**: C-125

---

### [x] C-141. 거래 비교 (최적 가격)
- **파일**: `gather/TradeEfficiencyComparator.java` (기존 확장)
- **추가**: `comparePrices(String itemType, List<String> villagerIds)` — 동일 아이템 판매 주민 중 최저가 식별
- **상수**: `static final int COMPARISON_MAX_VILLAGERS = 10`
- **테스트**: `TradeEfficiencyComparatorTest.testComparePrices()`
- **의존**: C-121

---

### [x] C-142. 거래 이력 로그
- **파일**: `gather/TradeHistoryRecorder.java` (기존 확장)
- **추가**: `logTrade(String villagerId, String itemType, int quantity, int price, long tick)` — 거래 이력 기록
- **상수**: `static final int TRADE_HISTORY_MAX = 500`
- **테스트**: `TradeHistoryRecorderTest.testLogTrade()`
- **의존**: 없음

---

### [x] C-143. 손익 추적
- **파일**: `gather/TradeProfitLossTracker.java` (신규)
- **추가**: `recordTransaction(String type, int amount)` — 수입/지출 기록, `getNetProfit()` — 순이익 계산
- **상수**: `static final String TRANSACTION_BUY = "buy"`
- **테스트**: `TradeProfitLossTrackerTest.testGetNetProfit()`
- **의존**: 없음

---

### [x] C-144. 리스크 평가
- **파일**: `gather/TradeRiskManager.java` (기존 확장)
- **추가**: `assessRisk(String tradeType, int investmentAmount, int currentBalance)` — 거래 위험도 평가 (잔고 비율)
- **상수**: `static final double RISK_HIGH_THRESHOLD = 0.5`
- **테스트**: `TradeRiskManagerTest.testAssessRisk()`
- **의존**: 없음

---

### [x] C-145. 대량 구매 계획
- **파일**: `gather/TradeBulkStrategy.java` (기존 확장)
- **추가**: `planBulkPurchase(String itemType, int targetQuantity, int budget)` — 예산 내 대량 구매 최적 배분
- **상수**: `static final int BULK_PURCHASE_MIN = 8`
- **테스트**: `TradeBulkStrategyTest.testPlanBulkPurchase()`
- **의존**: 없음

---

### [x] C-146. 희귀 거래 알림
- **파일**: `gather/TradeAlertSystem.java` (기존 확장)
- **추가**: `alertRareTrade(String itemType, String villagerId)` — 희귀 거래 발견 시 알림 status code 생성
- **상수**: `static final String RARE_TRADE_ALERT = "trade.alert.rare"`
- **테스트**: `TradeAlertSystemTest.testAlertRareTrade()`
- **의존**: C-126

---

### [x] C-147. 작업대 배치 조언
- **파일**: `gather/TradeWorkstationAdvisor.java` (신규)
- **추가**: `adviseWorkstationPlacement(String profession, BlockPos villagerPos)` — 주민 직업 배정용 작업대 최적 위치
- **상수**: `static final int WORKSTATION_LINK_RADIUS = 48`
- **테스트**: `TradeWorkstationAdvisorTest.testAdviseWorkstationPlacement()`
- **의존**: 없음

---

### [x] C-148. 좀비 치료 거래 보너스
- **파일**: `gather/TradeZombieCureBonus.java` (신규)
- **추가**: `calculateCureBonus(String villagerId, boolean wasCured)` — 좀비 치료 주민의 할인율 계산
- **상수**: `static final double ZOMBIE_CURE_DISCOUNT = 0.5`
- **테스트**: `TradeZombieCureBonusTest.testCalculateCureBonus()`
- **의존**: 없음

---

### [x] C-149. 영웅 할인 추적
- **파일**: `gather/TradeHeroDiscountTracker.java` (신규)
- **추가**: `trackHeroDiscount(boolean hasHeroEffect, long effectDuration)` — 마을의 영웅 효과 지속시간 추적
- **상수**: `static final long HERO_EFFECT_DURATION_TICKS = 48000L`
- **테스트**: `TradeHeroDiscountTrackerTest.testTrackHeroDiscount()`
- **의존**: 없음

---

### [x] C-150. 거래 체인 (A매입→B판매)
- **파일**: `gather/TradeChainPlanner.java` (신규)
- **추가**: `planTradeChain(List<String> buyOffers, List<String> sellOffers)` — 매입→가공→판매 체인 구성
- **상수**: `static final int CHAIN_MAX_STEPS = 5`
- **테스트**: `TradeChainPlannerTest.testPlanTradeChain()`
- **의존**: C-124

---

### [x] C-151. 떠돌이 상인 감지
- **파일**: `gather/TradeWanderingTraderDetector.java` (신규)
- **추가**: `detectWanderingTrader(ServerWorld world, BlockPos center, int radius)` — 범위 내 떠돌이 상인 존재 감지
- **상수**: `static final int WANDERING_TRADER_SCAN_RADIUS = 48`
- **테스트**: `TradeWanderingTraderDetectorTest.testDetectWanderingTrader()`
- **의존**: 없음

---

### [x] C-152. 떠돌이 상인 가치 평가
- **파일**: `gather/TradeWanderingTraderValuer.java` (신규)
- **추가**: `evaluateOffers(List<String> offers)` — 떠돌이 상인 거래 목록 가치 평가
- **상수**: `static final int WANDERING_OFFER_COUNT = 6`
- **테스트**: `TradeWanderingTraderValuerTest.testEvaluateOffers()`
- **의존**: 없음

---

### [x] C-153. 거래 원정 계획
- **파일**: `gather/TradeExpeditionPlanner.java` (신규)
- **추가**: `planExpedition(BlockPos home, List<BlockPos> villageLocations, int budget)` — 멀리 떨어진 마을 원정 거래 계획
- **상수**: `static final int EXPEDITION_MAX_DISTANCE = 256`
- **테스트**: `TradeExpeditionPlannerTest.testPlanExpedition()`
- **의존**: C-133

---

### [x] C-154. 자원 예약
- **파일**: `gather/TradeReservationSystem.java` (기존 확장)
- **추가**: `reserveResource(String itemType, int quantity, String purpose)` — 거래용 자원 예약 (다른 용도 사용 방지)
- **상수**: `static final int RESERVATION_EXPIRE_TICKS = 48000`
- **테스트**: `TradeReservationSystemTest.testReserveResource()`
- **의존**: 없음

---

### [x] C-155. 거래 스킬 추적
- **파일**: `gather/TradeSkillTracker.java` (신규)
- **추가**: `addExperience(String action, int amount)` — 거래 행동별 경험치, `getLevel()` — 거래 스킬 레벨
- **상수**: `static final int TRADE_XP_PER_LEVEL = 80`
- **테스트**: `TradeSkillTrackerTest.testAddExperienceAndLevel()`
- **의존**: 없음

---

### [x] C-156. 경제 보고서
- **파일**: `gather/TradeEconomicReport.java` (신규)
- **추가**: `generateReport(int balance, int totalTrades, double profitRate)` — 종합 경제 보고서 status code
- **상수**: `static final String REPORT_STATUS_PROFIT = "trade.report.profit"`
- **테스트**: `TradeEconomicReportTest.testGenerateReport()`
- **의존**: C-143

---

### [x] C-157. 인플레이션 시뮬레이션
- **파일**: `gather/TradeInflationSimulator.java` (신규)
- **추가**: `simulateInflation(int totalEmeraldsInCirculation, int tradingVolume)` — 거래량 기반 가격 변동 예측
- **상수**: `static final double INFLATION_RATE_BASE = 0.01`
- **테스트**: `TradeInflationSimulatorTest.testSimulateInflation()`
- **의존**: 없음

---

### [x] C-158. 거래 우선순위 큐
- **파일**: `gather/TradePriorityQueue.java` (신규)
- **추가**: `enqueue(String tradeId, int priority)` — 우선순위 기반 거래 큐, `dequeue()` — 최상위 거래 꺼내기
- **상수**: `static final int TRADE_QUEUE_MAX = 30`
- **테스트**: `TradePriorityQueueTest.testEnqueueDequeue()`
- **의존**: 없음

---

### [x] C-159. 자동 판매 감지
- **파일**: `gather/TradeAutoSellDetector.java` (신규)
- **추가**: `detectAutoSellCandidates(Map<String, Integer> inventory, int threshold)` — 인벤토리 초과 아이템 자동 판매 후보 식별
- **상수**: `static final int AUTO_SELL_THRESHOLD = 128`
- **테스트**: `TradeAutoSellDetectorTest.testDetectAutoSellCandidates()`
- **의존**: 없음

---

### [x] C-160. 가치 보유 리스트
- **파일**: `gather/TradeValueHoldList.java` (신규)
- **추가**: `addToHoldList(String itemType, int minQuantity)` — 판매 금지/보유 아이템 등록, `isOnHoldList(String itemType)` — 확인
- **상수**: `static final int HOLD_LIST_MAX = 30`
- **테스트**: `TradeValueHoldListTest.testAddAndCheckHoldList()`
- **의존**: 없음

---

### [x] C-161. 거래 캐시
- **파일**: `gather/TradeOfferCache.java` (신규)
- **추가**: `cacheOffer(String villagerId, String itemType, int price, long tick)` — 거래 정보 캐시, `getCachedOffer(String villagerId, String itemType)` — 캐시 조회
- **상수**: `static final long CACHE_EXPIRY_TICKS = 24000L`
- **테스트**: `TradeOfferCacheTest.testCacheAndGet()`
- **의존**: 없음

---

### [x] C-162. 주민 스케줄 인식
- **파일**: `gather/TradeVillagerScheduleAwareness.java` (신규)
- **추가**: `isVillagerAvailable(long worldTime)` — 주민 활동/수면 시간 기반 거래 가능 여부
- **상수**: `static final long VILLAGER_SLEEP_START = 12000L`
- **테스트**: `TradeVillagerScheduleAwarenessTest.testIsVillagerAvailable()`
- **의존**: 없음

---

### [x] C-163. 거래 중단 처리
- **파일**: `gather/TradeInterruptHandler.java` (신규)
- **추가**: `handleInterrupt(String interruptType, String currentTrade)` — 거래 중 인터럽트 (적 출현/플레이어 호출) 처리
- **상수**: `static final int TRADE_RESUME_DELAY_TICKS = 60`
- **테스트**: `TradeInterruptHandlerTest.testHandleInterrupt()`
- **의존**: 없음

---

### [x] C-164. 거래 보안
- **파일**: `gather/TradeSafetyInspector.java` (기존 확장)
- **추가**: `inspectTradeSafety(BlockPos tradeLocation, ServerWorld world)` — 거래 장소 안전성 검사 (적대 몹/환경 위험)
- **상수**: `static final int SAFETY_CHECK_RADIUS = 16`
- **테스트**: `TradeSafetyInspectorTest.testInspectTradeSafety()`
- **의존**: 없음

---

### [x] C-165. 파트너 순위
- **파일**: `gather/TradePartnerRanker.java` (신규)
- **추가**: `rankPartners(List<String> villagerIds, Map<String, Integer> reputations)` — 거래 파트너 종합 순위
- **상수**: `static final int PARTNER_RANK_TOP = 1`
- **테스트**: `TradePartnerRankerTest.testRankPartners()`
- **의존**: C-128

---

### [x] C-166. 경제 마일스톤
- **파일**: `gather/TradeEconomicMilestones.java` (신규)
- **추가**: `checkMilestone(String milestoneId, Map<String, Integer> stats)` — 경제 마일스톤 달성 확인
- **상수**: `static final int MILESTONE_FIRST_TRADE = 1`
- **테스트**: `TradeEconomicMilestonesTest.testCheckMilestone()`
- **의존**: 없음

---

### [x] C-167. 피글린 물물교환
- **파일**: `gather/TradePiglinBartering.java` (신규)
- **추가**: `evaluateBarteringValue(String goldItemType, int quantity)` — 피글린 물물교환 기대 수익 평가
- **상수**: `static final int GOLD_INGOT_BARTER_COUNT = 1`
- **테스트**: `TradePiglinBarteringTest.testEvaluateBarteringValue()`
- **의존**: 없음

---

### [x] C-168. 금 경제
- **파일**: `gather/TradeGoldEconomy.java` (신규)
- **추가**: `trackGoldReserve(int goldIngots, int goldNuggets)` — 금 보유량 추적, `convertToEmeraldValue(int goldTotal)` — 에메랄드 환산
- **상수**: `static final int GOLD_NUGGETS_PER_INGOT = 9`
- **테스트**: `TradeGoldEconomyTest.testTrackGoldReserve()`
- **의존**: 없음

---

### [x] C-169. 차원간 거래
- **파일**: `gather/TradeCrossDimensionPlanner.java` (신규)
- **추가**: `planCrossDimensionTrade(String dimension, List<String> tradableItems)` — 네더/엔드 특산물 거래 계획
- **상수**: `static final String DIMENSION_NETHER = "the_nether"`
- **테스트**: `TradeCrossDimensionPlannerTest.testPlanCrossDimensionTrade()`
- **의존**: 없음

---

### [x] C-170. 거래 업적
- **파일**: `gather/TradeAchievements.java` (신규)
- **추가**: `checkAchievement(String achievementId, Map<String, Integer> tradeStats)` — 거래 업적 달성 확인
- **상수**: `static final int ACHIEVEMENT_100_TRADES = 100`
- **테스트**: `TradeAchievementsTest.testCheckAchievement()`
- **의존**: 없음

---

### [x] C-171. 경제 대시보드
- **파일**: `gather/TradeEconomyDashboard.java` (신규)
- **추가**: `generateDashboard(int balance, int totalTrades, List<String> topItems)` — 경제 현황 종합 대시보드 status code
- **상수**: `static final String DASHBOARD_STATUS = "trade.dashboard.ok"`
- **테스트**: `TradeEconomyDashboardTest.testGenerateDashboard()`
- **의존**: C-122, C-142

---

### [x] C-172. 잉여 물자 식별
- **파일**: `gather/TradeSurplusIdentifier.java` (신규)
- **추가**: `identifySurplus(Map<String, Integer> inventory, Map<String, Integer> needs)` — 필요량 초과 잉여 물자 식별
- **상수**: `static final double SURPLUS_RATIO = 1.5`
- **테스트**: `TradeSurplusIdentifierTest.testIdentifySurplus()`
- **의존**: 없음

---

### [x] C-173. 거래 물류
- **파일**: `gather/TradeLogisticsPlanner.java` (신규)
- **추가**: `planLogistics(BlockPos storage, BlockPos tradePoint, int itemCount)` — 저장소→거래 장소 물류 계획
- **상수**: `static final int LOGISTICS_CARRY_CAPACITY = 64`
- **테스트**: `TradeLogisticsPlannerTest.testPlanLogistics()`
- **의존**: 없음

---

### [x] C-174. 가격 트렌드
- **파일**: `gather/TradePriceTrendAnalyzer.java` (신규)
- **추가**: `analyzeTrend(String itemType, List<Integer> priceHistory)` — 가격 상승/하락/안정 트렌드 분석
- **상수**: `static final int TREND_SAMPLE_SIZE = 10`
- **테스트**: `TradePriceTrendAnalyzerTest.testAnalyzeTrend()`
- **의존**: C-129

---

### [x] C-175. 시장 폭락 대응
- **파일**: `gather/TradeMarketCrashResponse.java` (신규)
- **추가**: `respondToMarketCrash(double priceDropPercent, int currentBalance)` — 급격한 가격 하락 시 대응 전략
- **상수**: `static final double CRASH_THRESHOLD = 0.3`
- **테스트**: `TradeMarketCrashResponseTest.testRespondToMarketCrash()`
- **의존**: 없음

---

### [x] C-176. 다각화
- **파일**: `gather/TradeDiversificationPlanner.java` (신규)
- **추가**: `planDiversification(Map<String, Double> currentAllocation)` — 거래 포트폴리오 다각화 계획
- **상수**: `static final double MAX_SINGLE_ITEM_RATIO = 0.4`
- **테스트**: `TradeDiversificationPlannerTest.testPlanDiversification()`
- **의존**: 없음

---

### [x] C-177. 거래 저널
- **파일**: `gather/TradeJournal.java` (기존 확장)
- **추가**: `logEntry(String eventType, String detail, long tick)` — 거래 이벤트 기록, `getRecentEntries(int count)` — 최근 항목
- **상수**: `static final int TRADE_JOURNAL_MAX = 200`
- **테스트**: `TradeJournalTest.testLogAndRetrieve()`
- **의존**: 없음

---

### [x] C-178. 경제 예측
- **파일**: `gather/TradeEconomyForecaster.java` (신규)
- **추가**: `forecast(int currentBalance, double avgDailyProfit, int daysAhead)` — 미래 에메랄드 잔고 예측
- **상수**: `static final int FORECAST_MAX_DAYS = 30`
- **테스트**: `TradeEconomyForecasterTest.testForecast()`
- **의존**: C-143

---

### [x] C-179. 경제 알림
- **파일**: `gather/TradeEconomicNotifier.java` (신규)
- **추가**: `generateNotification(String eventType, Map<String, Object> data)` — 경제 이벤트 알림 status code 생성
- **상수**: `static final String NOTIFY_LOW_BALANCE = "trade.notify.low_balance"`
- **테스트**: `TradeEconomicNotifierTest.testGenerateNotification()`
- **의존**: 없음

---

### [x] C-180. 경제 통합 틱
- **파일**: `gather/TradeIntegratorTick.java` (신규)
- **추가**: `tick(long currentTick, ServerWorld world)` — 매 틱 경제 하위 시스템 통합 호출 (가격갱신/알림/큐처리)
- **상수**: `static final int TRADE_INTEGRATOR_INTERVAL = 20`
- **테스트**: `TradeIntegratorTickTest.testTick()`
- **의존**: C-158, C-121

---

## D. 유틸리티 마스터 (181–240)

### [x] D-181. 마법 부여 테이블 책장 최적화
- **파일**: `gather/UtilityEnchantController.java` (기존 확장)
- **추가**: `optimizeBookshelfPlacement(BlockPos enchantTablePos, ServerWorld world)` — 마법 부여 테이블 주변 최적 책장 배치 분석
- **상수**: `static final int BOOKSHELF_MAX_EFFECTIVE = 15`
- **테스트**: `UtilityEnchantControllerTest.testOptimizeBookshelfPlacement()`
- **의존**: 없음

---

### [x] D-182. 모루 수리 비용 계산기
- **파일**: `gather/UtilityAnvilController.java` (기존 확장)
- **추가**: `calculateRepairCost(String itemType, int durabilityLost, int repairCount)` — 모루 수리 XP 비용 계산
- **상수**: `static final int ANVIL_MAX_COST = 39`
- **테스트**: `UtilityAnvilControllerTest.testCalculateRepairCost()`
- **의존**: 없음

---

### [x] D-183. 양조 레시피 지식
- **파일**: `gather/UtilityBrewingController.java` (기존 확장)
- **추가**: `lookupRecipe(String potionType)` — 포션 레시피 조회 (재료/연료 필요량), `getAvailableRecipes(List<String> ingredients)` — 가능한 포션 목록
- **상수**: `static final int BREWING_FUEL_PER_BLAZE_POWDER = 20`
- **테스트**: `UtilityBrewingControllerTest.testLookupRecipe()`
- **의존**: 없음

---

### [x] D-184. 상자 라벨/카테고리 시스템
- **파일**: `gather/UtilityChestOrganizer.java` (기존 확장)
- **추가**: `assignCategory(BlockPos chestPos, String category)` — 상자에 카테고리 부여, `findChestByCategory(String category)` — 카테고리로 상자 검색
- **상수**: `static final int CATEGORY_MAX = 20`
- **테스트**: `UtilityChestOrganizerTest.testAssignAndFindCategory()`
- **의존**: 없음

---

### [x] D-185. 비콘 파워 조언
- **파일**: `gather/UtilityBeaconAdvisor.java` (신규)
- **추가**: `adviseBeaconSetup(int availableBlocks, String preferredEffect)` — 비콘 피라미드 최적 크기/효과 추천
- **상수**: `static final int BEACON_PYRAMID_MAX_LAYERS = 4`
- **테스트**: `UtilityBeaconAdvisorTest.testAdviseBeaconSetup()`
- **의존**: 없음

---

### [x] D-186. 지도 탐험 추적기
- **파일**: `gather/UtilityMapManager.java` (기존 확장)
- **추가**: `trackExploration(BlockPos pos, int mapId)` — 탐험 범위 기록, `getExplorationPercent(int mapId)` — 지도 탐험율
- **상수**: `static final int MAP_EXPLORATION_CHUNK_SIZE = 128`
- **테스트**: `UtilityMapManagerTest.testTrackExploration()`
- **의존**: 없음

---

### [x] D-187. 엔더 상자 우선순위 목록
- **파일**: `gather/UtilityEnderChestManager.java` (기존 확장)
- **추가**: `setPriorityItems(List<String> items)` — 엔더 상자 보관 우선 아이템 설정, `shouldStoreInEnderChest(String itemType)` — 보관 여부 판정
- **상수**: `static final int ENDER_CHEST_SLOTS = 27`
- **테스트**: `UtilityEnderChestManagerTest.testSetPriorityItems()`
- **의존**: 없음

---

### [x] D-188. XP 농장 감지
- **파일**: `gather/UtilityXpManager.java` (기존 확장)
- **추가**: `detectXpFarm(BlockPos center, int radius, ServerWorld world)` — 주변 XP 농장 구조물 (스포너/킬챔버) 감지
- **상수**: `static final int XP_FARM_DETECTION_RADIUS = 32`
- **테스트**: `UtilityXpManagerTest.testDetectXpFarm()`
- **의존**: 없음

---

### [x] D-189. 도구 수리 vs 교체 분석
- **파일**: `gather/UtilityRepairAdvisor.java` (기존 확장)
- **추가**: `analyzeRepairVsReplace(String toolType, int durability, int repairCost, int replaceCost)` — 수리/교체 경제성 비교
- **상수**: `static final double REPAIR_WORTHINESS_THRESHOLD = 0.6`
- **테스트**: `UtilityRepairAdvisorTest.testAnalyzeRepairVsReplace()`
- **의존**: 없음

---

### [x] D-190. 화로 배열 로드 밸런서
- **파일**: `gather/UtilityFurnaceManager.java` (기존 확장)
- **추가**: `balanceLoad(List<BlockPos> furnaces, List<String> itemsToSmelt)` — 다중 화로에 제련 아이템 균등 배분
- **상수**: `static final int FURNACE_MAX_STACK = 64`
- **테스트**: `UtilityFurnaceManagerTest.testBalanceLoad()`
- **의존**: 없음

---

### [x] D-191. 퇴비기 효율
- **파일**: `gather/UtilityComposterEfficiency.java` (신규)
- **추가**: `calculateEfficiency(String materialType, int quantity)` — 재료별 퇴비기 효율 (뼛가루 변환율) 계산
- **상수**: `static final double COMPOSTER_FILL_THRESHOLD = 0.65`
- **테스트**: `UtilityComposterEfficiencyTest.testCalculateEfficiency()`
- **의존**: 없음

---

### [x] D-192. 석재 절단기 레시피 최적화
- **파일**: `gather/UtilityStonecutterOptimizer.java` (신규)
- **추가**: `optimizeRecipe(String inputBlock, String desiredOutput)` — 석재 절단기 최적 변환 경로 (재료 절약)
- **상수**: `static final int STONECUTTER_RECIPE_COUNT = 50`
- **테스트**: `UtilityStonecutterOptimizerTest.testOptimizeRecipe()`
- **의존**: 없음

---

### [x] D-193. 베틀 패턴 라이브러리
- **파일**: `gather/UtilityLoomPatternLibrary.java` (신규)
- **추가**: `registerPattern(String patternId, String description)` — 베틀 패턴 등록, `getAvailablePatterns()` — 사용 가능 패턴 목록
- **상수**: `static final int LOOM_PATTERN_MAX = 40`
- **테스트**: `UtilityLoomPatternLibraryTest.testRegisterAndGetPatterns()`
- **의존**: 없음

---

### [x] D-194. 지도 제작 활용
- **파일**: `gather/UtilityCartographyManager.java` (신규)
- **추가**: `planMapCreation(BlockPos center, int zoomLevel)` — 지도 제작대 활용 계획 (확대/복제/잠금)
- **상수**: `static final int MAP_ZOOM_MAX = 4`
- **테스트**: `UtilityCartographyManagerTest.testPlanMapCreation()`
- **의존**: 없음

---

### [x] D-195. 대장장이 업그레이드 플래너
- **파일**: `gather/UtilitySmithingPlanner.java` (신규)
- **추가**: `planUpgrade(String toolType, String currentMaterial, String targetMaterial)` — 대장장이 테이블 업그레이드 계획 (네더라이트)
- **상수**: `static final String NETHERITE_UPGRADE = "netherite_upgrade"`
- **테스트**: `UtilitySmithingPlannerTest.testPlanUpgrade()`
- **의존**: 없음

---

### [x] D-196. 숫돌 마법 해제 평가
- **파일**: `gather/UtilityGrindstoneEvaluator.java` (신규)
- **추가**: `evaluateDisenchant(String itemType, List<String> enchantments)` — 마법 해제 시 XP 이익 vs 마법 부여 가치 비교
- **상수**: `static final int GRINDSTONE_XP_BASE = 5`
- **테스트**: `UtilityGrindstoneEvaluatorTest.testEvaluateDisenchant()`
- **의존**: 없음

---

### [x] D-197. 용광로 vs 일반 화로
- **파일**: `gather/UtilityFurnaceSelector.java` (신규)
- **추가**: `selectFurnaceType(String itemType, int quantity)` — 아이템별 최적 화로 유형 (용광로/훈연기/일반) 선택
- **상수**: `static final double BLAST_FURNACE_SPEED = 2.0`
- **테스트**: `UtilityFurnaceSelectorTest.testSelectFurnaceType()`
- **의존**: 없음

---

### [x] D-198. 훈연기 vs 화로
- **파일**: `gather/UtilityFurnaceSelector.java` (기존 - D-197와 같은 파일)
- **추가**: `isFoodItem(String itemType)` — 음식 아이템 여부 판정 (훈연기 대상)
- **상수**: `static final double SMOKER_SPEED = 2.0`
- **테스트**: `UtilityFurnaceSelectorTest.testIsFoodItem()`
- **의존**: D-197

---

### [x] D-199. 독서대 책 관리
- **파일**: `gather/UtilityLecternManager.java` (신규)
- **추가**: `placeBook(BlockPos lecternPos, String bookContent)` — 독서대에 책 배치 계획, `retrieveBook(BlockPos lecternPos)` — 책 회수
- **상수**: `static final int LECTERN_SIGNAL_MAX = 15`
- **테스트**: `UtilityLecternManagerTest.testPlaceAndRetrieveBook()`
- **의존**: 없음

---

### [x] D-200. 노트 블록 음악 개념
- **파일**: `gather/UtilityNoteBlockComposer.java` (신규)
- **추가**: `composeSequence(List<Integer> notes, String instrument)` — 노트 블록 멜로디 시퀀스 생성
- **상수**: `static final int NOTE_RANGE = 25`
- **테스트**: `UtilityNoteBlockComposerTest.testComposeSequence()`
- **의존**: 없음

---

### [x] D-201. 주크박스 재생목록
- **파일**: `gather/UtilityJukeboxManager.java` (기존 확장)
- **추가**: `createPlaylist(List<String> discNames)` — 음반 재생 순서 계획, `getNextDisc(int currentIndex)` — 다음 음반
- **상수**: `static final int DISC_TOTAL_TYPES = 16`
- **테스트**: `UtilityJukeboxManagerTest.testCreatePlaylist()`
- **의존**: 없음

---

### [x] D-202. 캠프파이어 요리
- **파일**: `gather/UtilityCampfireCooking.java` (신규)
- **추가**: `planCampfireCooking(List<String> rawFoods, int campfireSlots)` — 캠프파이어 요리 배치 계획 (4슬롯)
- **상수**: `static final int CAMPFIRE_SLOTS = 4`
- **테스트**: `UtilityCampfireCookingTest.testPlanCampfireCooking()`
- **의존**: 없음

---

### [x] D-203. 리스폰 앵커 관리
- **파일**: `gather/UtilityRespawnAnchorManager.java` (신규)
- **추가**: `checkChargeLevel(BlockPos anchorPos, ServerWorld world)` — 리스폰 앵커 충전 레벨 확인, `planRecharge(int currentCharge)` — 충전 계획
- **상수**: `static final int RESPAWN_ANCHOR_MAX_CHARGE = 4`
- **테스트**: `UtilityRespawnAnchorManagerTest.testCheckChargeLevel()`
- **의존**: 없음

---

### [x] D-204. 로드스톤 웨이포인트
- **파일**: `gather/UtilityLodestoneWaypoint.java` (신규)
- **추가**: `registerWaypoint(String name, BlockPos pos)` — 로드스톤 위치 등록, `navigateTo(String waypointName)` — 웨이포인트 경로
- **상수**: `static final int WAYPOINT_MAX = 16`
- **테스트**: `UtilityLodestoneWaypointTest.testRegisterWaypoint()`
- **의존**: 없음

---

### [x] D-205. 종 알림 시스템
- **파일**: `gather/UtilityBellAlert.java` (신규)
- **추가**: `ringBell(BlockPos bellPos, String reason)` — 종 울림 이벤트 계획, `detectBellRange(BlockPos bellPos, int radius)` — 종소리 범위 분석
- **상수**: `static final int BELL_ALERT_RADIUS = 32`
- **테스트**: `UtilityBellAlertTest.testRingBell()`
- **의존**: 없음

---

### [x] D-206. 과녁 블록 연습
- **파일**: `gather/UtilityTargetBlockTrainer.java` (신규)
- **추가**: `evaluateAccuracy(int hits, int attempts)` — 과녁 블록 명중률 계산, `planPracticeSession(int targetScore)` — 연습 계획
- **상수**: `static final int TARGET_BLOCK_MAX_SIGNAL = 15`
- **테스트**: `UtilityTargetBlockTrainerTest.testEvaluateAccuracy()`
- **의존**: 없음

---

### [x] D-207. 피뢰침 배치
- **파일**: `gather/UtilityLightningRodPlanner.java` (신규)
- **추가**: `planPlacement(BlockPos buildingCenter, int buildingRadius)` — 건물 보호용 피뢰침 최적 위치 계산
- **상수**: `static final int LIGHTNING_ROD_RANGE = 32`
- **테스트**: `UtilityLightningRodPlannerTest.testPlanPlacement()`
- **의존**: 없음

---

### [x] D-208. 스컬크 센서 인식
- **파일**: `gather/UtilitySculkSensorAwareness.java` (신규)
- **추가**: `detectSculkSensors(BlockPos center, int radius, ServerWorld world)` — 스컬크 센서 위치 탐지, `assessVibrationRisk(BlockPos pos)` — 진동 위험도
- **상수**: `static final int SCULK_DETECTION_RANGE = 8`
- **테스트**: `UtilitySculkSensorAwarenessTest.testDetectSculkSensors()`
- **의존**: 없음

---

### [x] D-209. 구리 산화 추적
- **파일**: `gather/UtilityCopperAgingTracker.java` (신규)
- **추가**: `trackAgingStage(BlockPos copperPos, long placedTick, long currentTick)` — 구리 블록 산화 단계 추적
- **상수**: `static final int COPPER_AGING_STAGES = 4`
- **테스트**: `UtilityCopperAgingTrackerTest.testTrackAgingStage()`
- **의존**: 없음

---

### [x] D-210. 초/랜턴 배치 계획
- **파일**: `gather/UtilityLightingPlanner.java` (신규)
- **추가**: `planLighting(BlockPos areaMin, BlockPos areaMax, String lightType)` — 초/랜턴/횃불 최적 배치 계획
- **상수**: `static final int LANTERN_LIGHT_LEVEL = 15`
- **테스트**: `UtilityLightingPlannerTest.testPlanLighting()`
- **의존**: 없음

---

### [x] D-211. 화분 장식
- **파일**: `gather/UtilityFlowerPotPlanner.java` (신규)
- **추가**: `planDecoration(List<String> availableFlowers, int potCount)` — 화분 장식 배치 계획
- **상수**: `static final int FLOWER_POT_VARIANTS = 12`
- **테스트**: `UtilityFlowerPotPlannerTest.testPlanDecoration()`
- **의존**: 없음

---

### [x] D-212. 갑옷 거치대 진열
- **파일**: `gather/UtilityArmorStandDisplay.java` (신규)
- **추가**: `planDisplay(List<String> armorSets, int standCount)` — 갑옷 거치대 진열 계획
- **상수**: `static final int ARMOR_STAND_SLOTS = 6`
- **테스트**: `UtilityArmorStandDisplayTest.testPlanDisplay()`
- **의존**: 없음

---

### [x] D-213. 아이템 액자 정리
- **파일**: `gather/UtilityItemFrameOrganizer.java` (신규)
- **추가**: `organizeFrames(List<String> items, List<BlockPos> framePositions)` — 아이템 액자 배치 계획
- **상수**: `static final int FRAME_GLOW_VARIANT = 1`
- **테스트**: `UtilityItemFrameOrganizerTest.testOrganizeFrames()`
- **의존**: 없음

---

### [x] D-214. 현수막 디자이너
- **파일**: `gather/UtilityBannerDesigner.java` (신규)
- **추가**: `designBanner(List<String> patterns, List<String> colors)` — 현수막 디자인 계획 (패턴 레이어)
- **상수**: `static final int BANNER_MAX_LAYERS = 6`
- **테스트**: `UtilityBannerDesignerTest.testDesignBanner()`
- **의존**: 없음

---

### [x] D-215. 침대 색상 관리
- **파일**: `gather/UtilityBedColorManager.java` (신규)
- **추가**: `assignBedColor(String playerName, String color)` — 플레이어별 침대 색상 배정, `getAssignedColor(String playerName)` — 조회
- **상수**: `static final int BED_COLOR_VARIANTS = 16`
- **테스트**: `UtilityBedColorManagerTest.testAssignBedColor()`
- **의존**: 없음

---

### [x] D-216. 그림 배치
- **파일**: `gather/UtilityPaintingPlacer.java` (신규)
- **추가**: `selectPainting(int wallWidth, int wallHeight)` — 벽 크기에 맞는 그림 선택, `planPlacement(BlockPos wallPos, String paintingType)` — 배치 계획
- **상수**: `static final int PAINTING_MAX_SIZE = 4`
- **테스트**: `UtilityPaintingPlacerTest.testSelectPainting()`
- **의존**: 없음

---

### [x] D-217. 표지판 정보 관리
- **파일**: `gather/UtilitySignManager.java` (기존 확장)
- **추가**: `planSignContent(BlockPos signPos, List<String> lines)` — 표지판 내용 계획 (최대 4줄)
- **상수**: `static final int SIGN_MAX_LINES = 4`
- **테스트**: `UtilitySignManagerTest.testPlanSignContent()`
- **의존**: 없음

---

### [x] D-218. 횃불 vs 랜턴 결정
- **파일**: `gather/UtilityTorchVsLanternDecider.java` (신규)
- **추가**: `decideLightSource(String location, boolean isUnderground, int availableTorches, int availableLanterns)` — 상황별 최적 광원 선택
- **상수**: `static final int TORCH_LIGHT_LEVEL = 14`
- **테스트**: `UtilityTorchVsLanternDeciderTest.testDecideLightSource()`
- **의존**: 없음

---

### [x] D-219. 레드스톤 인식
- **파일**: `gather/UtilityRedstoneRegistry.java` (기존 확장)
- **추가**: `detectRedstoneComponents(BlockPos center, int radius, ServerWorld world)` — 주변 레드스톤 구성요소 탐지 및 등록
- **상수**: `static final int REDSTONE_SCAN_RADIUS = 16`
- **테스트**: `UtilityRedstoneRegistryTest.testDetectRedstoneComponents()`
- **의존**: 없음

---

### [x] D-220. 발사기/드로퍼 활용
- **파일**: `gather/UtilityDispenserController.java` (기존 확장)
- **추가**: `planDispenserUsage(BlockPos dispenserPos, String loadItemType)` — 발사기/드로퍼 적재 및 활용 계획
- **상수**: `static final int DISPENSER_SLOTS = 9`
- **테스트**: `UtilityDispenserControllerTest.testPlanDispenserUsage()`
- **의존**: 없음

---

### [x] D-221. 호퍼 파이프라인
- **파일**: `gather/UtilityHopperManager.java` (기존 확장)
- **추가**: `designPipeline(BlockPos source, BlockPos destination, int length)` — 호퍼 체인 파이프라인 설계
- **상수**: `static final int HOPPER_TRANSFER_SPEED = 8`
- **테스트**: `UtilityHopperManagerTest.testDesignPipeline()`
- **의존**: 없음

---

### [x] D-222. 광산 수레 운송 개념
- **파일**: `gather/UtilityMinecartTransport.java` (신규)
- **추가**: `planMinecartRoute(BlockPos start, BlockPos end, List<BlockPos> waypoints)` — 광산 수레 레일 경로 계획
- **상수**: `static final int RAIL_POWERED_INTERVAL = 8`
- **테스트**: `UtilityMinecartTransportTest.testPlanMinecartRoute()`
- **의존**: 없음

---

### [x] D-223. 보트 항해
- **파일**: `gather/UtilityBoatNavigation.java` (신규)
- **추가**: `planBoatRoute(BlockPos start, BlockPos end, ServerWorld world)` — 수상 보트 경로 계획 (육지 회피)
- **상수**: `static final int BOAT_SPEED_BLOCKS_PER_SECOND = 8`
- **테스트**: `UtilityBoatNavigationTest.testPlanBoatRoute()`
- **의존**: 없음

---

### [x] D-224. 겉날개 유지보수
- **파일**: `gather/UtilityElytraMaintenancePlanner.java` (신규)
- **추가**: `checkDurability(int currentDurability)` — 겉날개 내구도 확인, `planRepair(int durabilityLost)` — 수리 계획 (환상 막)
- **상수**: `static final int ELYTRA_MAX_DURABILITY = 432`
- **테스트**: `UtilityElytraMaintenancePlannerTest.testCheckDurability()`
- **의존**: 없음

---

### [x] D-225. 폭죽 제작
- **파일**: `gather/UtilityFireworkCrafter.java` (신규)
- **추가**: `planFirework(int flightDuration, List<String> colors, String shape)` — 폭죽 로켓 제작 계획 (비행/장식)
- **상수**: `static final int FIREWORK_MAX_FLIGHT = 3`
- **테스트**: `UtilityFireworkCrafterTest.testPlanFirework()`
- **의존**: 없음

---

### [x] D-226. 삼지창 관리
- **파일**: `gather/UtilityTridentManager.java` (신규)
- **추가**: `evaluateTrident(int durability, List<String> enchantments)` — 삼지창 상태 평가, `planEnchantment(String desiredEnchant)` — 마법 부여 계획
- **상수**: `static final int TRIDENT_MAX_DURABILITY = 250`
- **테스트**: `UtilityTridentManagerTest.testEvaluateTrident()`
- **의존**: 없음

---

### [x] D-227. 방패 커스터마이징
- **파일**: `gather/UtilityShieldCustomizer.java` (신규)
- **추가**: `planShieldDesign(String bannerPattern, String baseColor)` — 방패 디자인 계획 (현수막 패턴 적용)
- **상수**: `static final int SHIELD_DURABILITY = 336`
- **테스트**: `UtilityShieldCustomizerTest.testPlanShieldDesign()`
- **의존**: 없음

---

### [x] D-228. 지도 벽 생성
- **파일**: `gather/UtilityMapWallCreator.java` (신규)
- **추가**: `planMapWall(int rows, int cols, BlockPos wallStart)` — 대형 지도 벽 제작 계획 (액자+지도)
- **상수**: `static final int MAP_WALL_MAX_SIZE = 16`
- **테스트**: `UtilityMapWallCreatorTest.testPlanMapWall()`
- **의존**: 없음

---

### [x] D-229. 유틸리티 스킬 추적
- **파일**: `gather/UtilityLearningTracker.java` (기존 확장)
- **추가**: `addExperience(String action, int amount)` — 유틸리티 행동별 경험치, `getLevel()` — 유틸리티 스킬 레벨
- **상수**: `static final int UTILITY_XP_PER_LEVEL = 90`
- **테스트**: `UtilityLearningTrackerTest.testAddExperienceAndLevel()`
- **의존**: 없음

---

### [x] D-230. 유틸리티 일과 루틴
- **파일**: `gather/UtilityDailyRoutine.java` (기존 확장)
- **추가**: `generateDailyRoutine(long currentTick)` — 화로 확인/상자 정리/도구 점검 일과 계획
- **상수**: `static final int DAILY_ROUTINE_TASKS = 5`
- **테스트**: `UtilityDailyRoutineTest.testGenerateDailyRoutine()`
- **의존**: 없음

---

### [x] D-231. 유틸리티 보고서
- **파일**: `gather/UtilityReportGenerator.java` (신규)
- **추가**: `generateReport(Map<String, Object> systemStatus)` — 유틸리티 시스템 종합 보고서 status code
- **상수**: `static final String UTILITY_REPORT_OK = "utility.report.ok"`
- **테스트**: `UtilityReportGeneratorTest.testGenerateReport()`
- **의존**: 없음

---

### [x] D-232. 도구 내구도 대시보드
- **파일**: `gather/UtilityToolDurabilityDashboard.java` (신규)
- **추가**: `generateDashboard(Map<String, Integer> toolDurabilities)` — 모든 도구 내구도 종합 현황
- **상수**: `static final int DURABILITY_WARNING_PERCENT = 20`
- **테스트**: `UtilityToolDurabilityDashboardTest.testGenerateDashboard()`
- **의존**: 없음

---

### [x] D-233. 제작 접근성 점수
- **파일**: `gather/UtilityCraftingOptimizer.java` (기존 확장)
- **추가**: `scoreCraftingAccessibility(BlockPos pos, ServerWorld world)` — 제작대/화로/대장장이대 접근성 종합 점수
- **상수**: `static final int CRAFTING_STATION_SCAN_RADIUS = 16`
- **테스트**: `UtilityCraftingOptimizerTest.testScoreCraftingAccessibility()`
- **의존**: 없음

---

### [x] D-234. 작업대 업그레이드 경로
- **파일**: `gather/UtilityWorkstationUpgradePath.java` (신규)
- **추가**: `planUpgradePath(String currentStation, List<String> availableMaterials)` — 작업대 순차 업그레이드 계획
- **상수**: `static final int UPGRADE_STAGES = 4`
- **테스트**: `UtilityWorkstationUpgradePathTest.testPlanUpgradePath()`
- **의존**: 없음

---

### [x] D-235. 유틸리티 업적
- **파일**: `gather/UtilityAchievements.java` (신규)
- **추가**: `checkAchievement(String achievementId, Map<String, Integer> stats)` — 유틸리티 업적 달성 확인
- **상수**: `static final int ACHIEVEMENT_FIRST_ENCHANT = 1`
- **테스트**: `UtilityAchievementsTest.testCheckAchievement()`
- **의존**: 없음

---

### [x] D-236. 유틸리티 자원 예산
- **파일**: `gather/UtilityResourceBudget.java` (신규)
- **추가**: `calculateBudget(Map<String, Integer> resources, List<String> plannedTasks)` — 자원 대비 계획 실행 가능 여부
- **상수**: `static final int BUDGET_SAFETY_MARGIN = 10`
- **테스트**: `UtilityResourceBudgetTest.testCalculateBudget()`
- **의존**: 없음

---

### [x] D-237. 유틸리티 비상 대응
- **파일**: `gather/UtilityEmergencyResponse.java` (신규)
- **추가**: `handleEmergency(String emergencyType, Map<String, Integer> inventory)` — 비상 상황별 최우선 유틸리티 행동 결정
- **상수**: `static final String EMERGENCY_TOOL_BREAK = "utility.emergency.tool_break"`
- **테스트**: `UtilityEmergencyResponseTest.testHandleEmergency()`
- **의존**: 없음

---

### [x] D-238. 유틸리티 유지보수 스케줄
- **파일**: `gather/UtilityMaintenanceSchedule.java` (신규)
- **추가**: `scheduleMaintenace(List<String> systemIds, long currentTick)` — 정기 유지보수 스케줄 생성
- **상수**: `static final long MAINTENANCE_INTERVAL_TICKS = 72000L`
- **테스트**: `UtilityMaintenanceScheduleTest.testScheduleMaintenance()`
- **의존**: 없음

---

### [x] D-239. 유틸리티 배치 작업
- **파일**: `gather/UtilityBatchProcessor.java` (신규)
- **추가**: `processBatch(List<String> tasks, int maxConcurrent)` — 다중 유틸리티 작업 일괄 처리 계획
- **상수**: `static final int BATCH_MAX_CONCURRENT = 3`
- **테스트**: `UtilityBatchProcessorTest.testProcessBatch()`
- **의존**: 없음

---

### [x] D-240. 유틸리티 통합 틱
- **파일**: `gather/UtilityIntegratorTick.java` (신규)
- **추가**: `tick(long currentTick, ServerWorld world)` — 매 틱 유틸리티 하위 시스템 통합 호출 (화로/도구/정리)
- **상수**: `static final int UTILITY_INTEGRATOR_INTERVAL = 20`
- **테스트**: `UtilityIntegratorTickTest.testTick()`
- **의존**: D-230, D-190

---

## E. 생존 자동화 v2 (241–300)

### [x] E-241. 식량 비축 모니터링
- **파일**: `gather/UtilityFoodStockTarget.java` (기존 확장)
- **추가**: `monitorFoodReserve(Map<String, Integer> foodInventory)` — 식량 비축량 모니터링, 임계값 이하 경고
- **상수**: `static final int FOOD_RESERVE_MIN = 32`
- **테스트**: `UtilityFoodStockTargetTest.testMonitorFoodReserve()`
- **의존**: 없음

---

### [x] E-242. 치유 포션 재고
- **파일**: `gather/UtilitySurvivalPotionStock.java` (신규)
- **추가**: `checkPotionStock(Map<String, Integer> potions)` — 치유/재생 포션 재고 확인, 부족 시 제조 계획
- **상수**: `static final int HEALING_POTION_MIN = 3`
- **테스트**: `UtilitySurvivalPotionStockTest.testCheckPotionStock()`
- **의존**: 없음

---

### [x] E-243. 대피소 긴급도 점수
- **파일**: `gather/UtilityShelterUrgencyScorer.java` (신규)
- **추가**: `scoreShelterUrgency(long worldTime, boolean hasHostilesNearby, float health)` — 대피소 필요 긴급도 점수
- **상수**: `static final int URGENCY_CRITICAL = 100`
- **테스트**: `UtilityShelterUrgencyScorerTest.testScoreShelterUrgency()`
- **의존**: 없음

---

### [x] E-244. 적대 몹 프로토콜
- **파일**: `gather/UtilitySurvivalHostileProtocol.java` (신규)
- **추가**: `activateProtocol(String mobType, int count, float companionHealth)` — 적대 몹 유형별 대응 프로토콜 결정
- **상수**: `static final float HEALTH_FLEE_THRESHOLD = 6.0f`
- **테스트**: `UtilitySurvivalHostileProtocolTest.testActivateProtocol()`
- **의존**: 없음

---

### [x] E-245. 네더 생존 키트
- **파일**: `gather/UtilitySurvivalNetherKit.java` (신규)
- **추가**: `prepareNetherKit(Map<String, Integer> inventory)` — 네더 원정 필수 아이템 체크리스트 생성 및 부족 알림
- **상수**: `static final int NETHER_FIRE_RESIST_POTIONS = 3`
- **테스트**: `UtilitySurvivalNetherKitTest.testPrepareNetherKit()`
- **의존**: 없음

---

### [x] E-246. 엔드 차원 준비
- **파일**: `gather/UtilitySurvivalEndPrep.java` (신규)
- **추가**: `prepareEndExpedition(Map<String, Integer> inventory)` — 엔드 원정 준비 체크리스트 (눈/진주/호박)
- **상수**: `static final int ENDER_PEARL_MIN = 12`
- **테스트**: `UtilitySurvivalEndPrepTest.testPrepareEndExpedition()`
- **의존**: 없음

---

### [x] E-247. 습격 방어 플래너
- **파일**: `gather/UtilitySurvivalRaidDefense.java` (신규)
- **추가**: `planRaidDefense(BlockPos villageCenter, int raidWave)` — 습격 웨이브별 방어 전략 (위치/장비/포션)
- **상수**: `static final int RAID_MAX_WAVES = 7`
- **테스트**: `UtilitySurvivalRaidDefenseTest.testPlanRaidDefense()`
- **의존**: 없음

---

### [x] E-248. 대피 경로
- **파일**: `gather/UtilitySurvivalEvacuationRoute.java` (신규)
- **추가**: `planEvacuationRoute(BlockPos currentPos, BlockPos safePos, ServerWorld world)` — 안전 지대까지 최적 대피 경로
- **상수**: `static final int EVACUATION_MAX_DISTANCE = 128`
- **테스트**: `UtilitySurvivalEvacuationRouteTest.testPlanEvacuationRoute()`
- **의존**: 없음

---

### [x] E-249. 보급 체인 자동화
- **파일**: `gather/UtilitySurvivalSupplyChain.java` (신규)
- **추가**: `automateSupplyChain(BlockPos farmPos, BlockPos storagePos, BlockPos basePos)` — 농장→저장→거점 보급 자동화 계획
- **상수**: `static final int SUPPLY_CHAIN_CHECK_INTERVAL = 6000`
- **테스트**: `UtilitySurvivalSupplyChainTest.testAutomateSupplyChain()`
- **의존**: 없음

---

### [x] E-250. 외곽 횃불 배치
- **파일**: `gather/UtilitySurvivalPerimeterTorch.java` (신규)
- **추가**: `planPerimeterTorches(BlockPos center, int radius, int interval)` — 거점 외곽 횃불 배치 계획 (몹 스폰 방지)
- **상수**: `static final int TORCH_SPACING = 6`
- **테스트**: `UtilitySurvivalPerimeterTorchTest.testPlanPerimeterTorches()`
- **의존**: 없음

---

### [x] E-251. 야간 루틴 (문/수면)
- **파일**: `gather/UtilityNightSurvival.java` (기존 확장)
- **추가**: `executeNightRoutine(long worldTime, BlockPos homePos)` — 야간 진입 시 문 닫기/침대 이동/수면 루틴
- **상수**: `static final long NIGHT_ROUTINE_TRIGGER_TICK = 12500L`
- **테스트**: `UtilityNightSurvivalTest.testExecuteNightRoutine()`
- **의존**: 없음

---

### [x] E-252. 폭풍 대피소
- **파일**: `gather/UtilitySurvivalStormShelter.java` (신규)
- **추가**: `findStormShelter(BlockPos currentPos, ServerWorld world)` — 뇌우 시 가장 가까운 대피 장소 탐색
- **상수**: `static final int STORM_SHELTER_SEARCH = 32`
- **테스트**: `UtilitySurvivalStormShelterTest.testFindStormShelter()`
- **의존**: 없음

---

### [x] E-253. 사망 복구 계획
- **파일**: `gather/UtilityDeathPrevention.java` (기존 확장)
- **추가**: `planDeathRecovery(BlockPos deathPos, long deathTick)` — 사망 지점 아이템 회수 경로 및 시간 제한 계획
- **상수**: `static final long ITEM_DESPAWN_TICKS = 6000L`
- **테스트**: `UtilityDeathPreventionTest.testPlanDeathRecovery()`
- **의존**: 없음

---

### [x] E-254. 스폰 관리 (침대)
- **파일**: `gather/UtilityRespawnPrep.java` (기존 확장)
- **추가**: `manageBedSpawn(BlockPos bedPos, ServerWorld world)` — 침대 스폰 포인트 유효성 확인 및 관리
- **상수**: `static final int BED_CHECK_RADIUS = 3`
- **테스트**: `UtilityRespawnPrepTest.testManageBedSpawn()`
- **의존**: 없음

---

### [x] E-255. 탐험 보급 리스트
- **파일**: `gather/UtilityExplorationChecklist.java` (기존 확장)
- **추가**: `generateExpeditionSupplyList(String destination, int duration)` — 탐험 목적지/기간별 필수 보급 리스트
- **상수**: `static final int SUPPLY_PER_DAY_FOOD = 8`
- **테스트**: `UtilityExplorationChecklistTest.testGenerateExpeditionSupplyList()`
- **의존**: 없음

---

### [x] E-256. 물 양동이 휴대
- **파일**: `gather/UtilitySurvivalWaterBucket.java` (신규)
- **추가**: `ensureWaterBucket(Map<String, Integer> inventory)` — 물 양동이 보유 여부 확인 및 확보 계획
- **상수**: `static final int WATER_BUCKET_MIN = 1`
- **테스트**: `UtilitySurvivalWaterBucketTest.testEnsureWaterBucket()`
- **의존**: 없음

---

### [x] E-257. 화염 저항 우선순위
- **파일**: `gather/UtilitySurvivalFireResistance.java` (신규)
- **추가**: `prioritizeFireResistance(String dimension, Map<String, Integer> potions)` — 네더/용암 근처 화염 저항 포션 우선 사용
- **상수**: `static final int FIRE_RESIST_DURATION_TICKS = 4800`
- **테스트**: `UtilitySurvivalFireResistanceTest.testPrioritizeFireResistance()`
- **의존**: 없음

---

### [x] E-258. 엔더 진주 긴급 사용
- **파일**: `gather/UtilitySurvivalEnderPearl.java` (신규)
- **추가**: `shouldUseEnderPearl(float health, boolean isTrapped, boolean isFalling)` — 긴급 상황 엔더 진주 사용 판정
- **상수**: `static final float ENDER_PEARL_EMERGENCY_HEALTH = 4.0f`
- **테스트**: `UtilitySurvivalEnderPearlTest.testShouldUseEnderPearl()`
- **의존**: 없음

---

### [x] E-259. 황금 사과 비축
- **파일**: `gather/UtilitySurvivalGoldenApple.java` (신규)
- **추가**: `checkGoldenAppleReserve(Map<String, Integer> inventory)` — 황금 사과 보유량 확인, 비축 목표 대비 상태
- **상수**: `static final int GOLDEN_APPLE_RESERVE_MIN = 2`
- **테스트**: `UtilitySurvivalGoldenAppleTest.testCheckGoldenAppleReserve()`
- **의존**: 없음

---

### [x] E-260. 불사의 토템 우선순위
- **파일**: `gather/UtilitySurvivalTotemPriority.java` (신규)
- **추가**: `shouldEquipTotem(float health, boolean inCombat, boolean nearVoid)` — 불사의 토템 장착 우선순위 판정
- **상수**: `static final float TOTEM_EQUIP_HEALTH_THRESHOLD = 10.0f`
- **테스트**: `UtilitySurvivalTotemPriorityTest.testShouldEquipTotem()`
- **의존**: 없음

---

### [x] E-261. 갑옷 긴급 알림
- **파일**: `gather/UtilitySurvivalArmorAlert.java` (신규)
- **추가**: `checkArmorStatus(Map<String, Integer> armorDurabilities)` — 갑옷 내구도 위험 알림
- **상수**: `static final int ARMOR_CRITICAL_PERCENT = 10`
- **테스트**: `UtilitySurvivalArmorAlertTest.testCheckArmorStatus()`
- **의존**: 없음

---

### [x] E-262. 허기 위급 대응
- **파일**: `gather/UtilitySurvivalHungerResponse.java` (신규)
- **추가**: `respondToHunger(int foodLevel, Map<String, Integer> foodInventory)` — 허기 위급 시 최적 음식 선택 및 식사 계획
- **상수**: `static final int HUNGER_CRITICAL_LEVEL = 6`
- **테스트**: `UtilitySurvivalHungerResponseTest.testRespondToHunger()`
- **의존**: 없음

---

### [x] E-263. 익사 방지
- **파일**: `gather/UtilitySurvivalDrowningPrevention.java` (신규)
- **추가**: `preventDrowning(int airSupply, BlockPos currentPos, ServerWorld world)` — 산소 부족 시 수면 상승 경로 계획
- **상수**: `static final int AIR_WARNING_THRESHOLD = 60`
- **테스트**: `UtilitySurvivalDrowningPreventionTest.testPreventDrowning()`
- **의존**: 없음

---

### [x] E-264. 낙하 피해 방지
- **파일**: `gather/UtilitySurvivalFallDamagePrevention.java` (신규)
- **추가**: `preventFallDamage(double fallDistance, boolean hasWaterBucket, boolean hasFeatherFalling)` — 낙하 피해 방지 행동 결정
- **상수**: `static final double FALL_SAFE_HEIGHT = 3.0`
- **테스트**: `UtilitySurvivalFallDamagePreventionTest.testPreventFallDamage()`
- **의존**: 없음

---

### [x] E-265. 독/위더 대응
- **파일**: `gather/UtilitySurvivalPoisonResponse.java` (신규)
- **추가**: `respondToPoison(String effectType, int duration, Map<String, Integer> inventory)` — 독/위더 효과 해제 전략 (우유/해독)
- **상수**: `static final String EFFECT_POISON = "poison"`
- **테스트**: `UtilitySurvivalPoisonResponseTest.testRespondToPoison()`
- **의존**: 없음

---

### [x] E-266. 동결 대응
- **파일**: `gather/UtilitySurvivalFreezingResponse.java` (신규)
- **추가**: `respondToFreezing(int freezeTicks, boolean hasLeatherArmor)` — 동결 대응 (가죽 갑옷/이동)
- **상수**: `static final int FREEZE_DAMAGE_TICK = 140`
- **테스트**: `UtilitySurvivalFreezingResponseTest.testRespondToFreezing()`
- **의존**: 없음

---

### [x] E-267. 질식 탈출
- **파일**: `gather/UtilitySurvivalSuffocationEscape.java` (신규)
- **추가**: `planSuffocationEscape(BlockPos currentPos, ServerWorld world)` — 블록 안 갇힘 시 탈출 방향 결정
- **상수**: `static final int ESCAPE_SCAN_RADIUS = 3`
- **테스트**: `UtilitySurvivalSuffocationEscapeTest.testPlanSuffocationEscape()`
- **의존**: 없음

---

### [x] E-268. 공허 방지
- **파일**: `gather/UtilitySurvivalVoidPrevention.java` (신규)
- **추가**: `preventVoidDeath(double yPos, boolean hasEnderPearl)` — Y좌표 기반 공허 낙하 방지 행동
- **상수**: `static final double VOID_WARNING_Y = 5.0`
- **테스트**: `UtilitySurvivalVoidPreventionTest.testPreventVoidDeath()`
- **의존**: 없음

---

### [x] E-269. 용암 대응
- **파일**: `gather/UtilitySurvivalLavaResponse.java` (신규)
- **추가**: `respondToLava(BlockPos currentPos, boolean hasFireResistance, boolean hasWaterBucket)` — 용암 접촉 시 대응 행동
- **상수**: `static final int LAVA_DAMAGE_PER_TICK = 4`
- **테스트**: `UtilitySurvivalLavaResponseTest.testRespondToLava()`
- **의존**: 없음

---

### [x] E-270. 몹 떼 대응
- **파일**: `gather/UtilitySurvivalSwarmResponse.java` (신규)
- **추가**: `respondToSwarm(int hostileCount, float health, boolean hasEscape)` — 다수 적 조우 시 전투/도주 결정
- **상수**: `static final int SWARM_FLEE_THRESHOLD = 5`
- **테스트**: `UtilitySurvivalSwarmResponseTest.testRespondToSwarm()`
- **의존**: 없음

---

### [x] E-271. 크리퍼 거리 유지
- **파일**: `gather/UtilitySurvivalCreeperDistance.java` (신규)
- **추가**: `maintainDistance(BlockPos creeperPos, BlockPos companionPos)` — 크리퍼 폭발 범위 밖 유지 거리 계산
- **상수**: `static final double CREEPER_SAFE_DISTANCE = 5.0`
- **테스트**: `UtilitySurvivalCreeperDistanceTest.testMaintainDistance()`
- **의존**: 없음

---

### [x] E-272. 스켈레톤 회피
- **파일**: `gather/UtilitySurvivalSkeletonDodge.java` (신규)
- **추가**: `planDodge(BlockPos skeletonPos, BlockPos companionPos, boolean hasShield)` — 스켈레톤 화살 회피 전략 (방패/엄폐)
- **상수**: `static final double SKELETON_ARROW_RANGE = 15.0`
- **테스트**: `UtilitySurvivalSkeletonDodgeTest.testPlanDodge()`
- **의존**: 없음

---

### [x] E-273. 좀비 공성
- **파일**: `gather/UtilitySurvivalZombieSiege.java` (신규)
- **추가**: `handleZombieSiege(int zombieCount, BlockPos villageCenter, boolean isNight)` — 좀비 공성전 대응 전략
- **상수**: `static final int SIEGE_MIN_ZOMBIES = 10`
- **테스트**: `UtilitySurvivalZombieSiegeTest.testHandleZombieSiege()`
- **의존**: 없음

---

### [x] E-274. 거미 매복
- **파일**: `gather/UtilitySurvivalSpiderAmbush.java` (신규)
- **추가**: `detectSpiderAmbush(BlockPos currentPos, ServerWorld world)` — 거미 벽타기 매복 감지 및 대응
- **상수**: `static final int SPIDER_CLIMB_DETECT_HEIGHT = 3`
- **테스트**: `UtilitySurvivalSpiderAmbushTest.testDetectSpiderAmbush()`
- **의존**: 없음

---

### [x] E-275. 엔더맨 방지
- **파일**: `gather/UtilitySurvivalEndermanPrevention.java` (신규)
- **추가**: `preventEndermanAggro(boolean isLookingAtFace, boolean wearsPumpkin)` — 엔더맨 적대화 방지 행동
- **상수**: `static final String PUMPKIN_HEAD = "carved_pumpkin"`
- **테스트**: `UtilitySurvivalEndermanPreventionTest.testPreventEndermanAggro()`
- **의존**: 없음

---

### [x] E-276. 블레이즈 회피
- **파일**: `gather/UtilitySurvivalBlazeDodge.java` (신규)
- **추가**: `planBlazeDodge(BlockPos blazePos, BlockPos companionPos, boolean hasFireResist)` — 블레이즈 화염구 회피 전략
- **상수**: `static final double BLAZE_FIREBALL_RANGE = 16.0`
- **테스트**: `UtilitySurvivalBlazeDodgeTest.testPlanBlazeDodge()`
- **의존**: 없음

---

### [x] E-277. 가스트 반사
- **파일**: `gather/UtilitySurvivalGhastDeflect.java` (신규)
- **추가**: `planGhastDeflect(BlockPos ghastPos, BlockPos fireballPos, BlockPos companionPos)` — 가스트 화염구 반사 타이밍 계산
- **상수**: `static final double GHAST_FIREBALL_SPEED = 1.0`
- **테스트**: `UtilitySurvivalGhastDeflectTest.testPlanGhastDeflect()`
- **의존**: 없음

---

### [x] E-278. 위더 준비
- **파일**: `gather/UtilitySurvivalWitherPrep.java` (신규)
- **추가**: `prepareWitherFight(Map<String, Integer> inventory, List<String> enchantments)` — 위더 전투 준비 체크리스트
- **상수**: `static final int WITHER_PREP_GOLDEN_APPLES = 5`
- **테스트**: `UtilitySurvivalWitherPrepTest.testPrepareWitherFight()`
- **의존**: 없음

---

### [x] E-279. 엘더 가디언 대응
- **파일**: `gather/UtilitySurvivalElderGuardianResponse.java` (신규)
- **추가**: `respondToElderGuardian(boolean hasMiningFatigue, Map<String, Integer> inventory)` — 엘더 가디언 채굴 피로 대응
- **상수**: `static final int MINING_FATIGUE_DURATION = 6000`
- **테스트**: `UtilitySurvivalElderGuardianResponseTest.testRespondToElderGuardian()`
- **의존**: 없음

---

### [x] E-280. 가디언 회피
- **파일**: `gather/UtilitySurvivalGuardianDodge.java` (신규)
- **추가**: `planGuardianDodge(BlockPos guardianPos, BlockPos companionPos, boolean isUnderwater)` — 가디언 레이저 회피 전략
- **상수**: `static final double GUARDIAN_LASER_RANGE = 15.0`
- **테스트**: `UtilitySurvivalGuardianDodgeTest.testPlanGuardianDodge()`
- **의존**: 없음

---

### [x] E-281. 셜커 회피
- **파일**: `gather/UtilitySurvivalShulkerDodge.java` (신규)
- **추가**: `planShulkerDodge(BlockPos shulkerPos, BlockPos companionPos)` — 셜커 탄환 회피 및 부유 대응
- **상수**: `static final int SHULKER_LEVITATION_DURATION = 200`
- **테스트**: `UtilitySurvivalShulkerDodgeTest.testPlanShulkerDodge()`
- **의존**: 없음

---

### [x] E-282. 소환사 대응
- **파일**: `gather/UtilitySurvivalEvokerResponse.java` (신규)
- **추가**: `respondToEvoker(BlockPos evokerPos, BlockPos companionPos, boolean hasTotem)` — 소환사 이빨 공격 회피 및 토템 드랍 우선 처치
- **상수**: `static final double EVOKER_FANG_RANGE = 16.0`
- **테스트**: `UtilitySurvivalEvokerResponseTest.testRespondToEvoker()`
- **의존**: 없음

---

### [x] E-283. 변호사 대응
- **파일**: `gather/UtilitySurvivalVindicatorResponse.java` (신규)
- **추가**: `respondToVindicator(BlockPos vindicatorPos, float companionHealth, boolean hasShield)` — 변호사 근접 공격 대응
- **상수**: `static final double VINDICATOR_DAMAGE = 13.0`
- **테스트**: `UtilitySurvivalVindicatorResponseTest.testRespondToVindicator()`
- **의존**: 없음

---

### [x] E-284. 약탈자 대응
- **파일**: `gather/UtilitySurvivalPillagerResponse.java` (신규)
- **추가**: `respondToPillager(BlockPos pillagerPos, BlockPos companionPos, boolean hasShield)` — 약탈자 쇠뇌 대응 (방패 활용)
- **상수**: `static final double PILLAGER_CROSSBOW_RANGE = 15.0`
- **테스트**: `UtilitySurvivalPillagerResponseTest.testRespondToPillager()`
- **의존**: 없음

---

### [x] E-285. 라벤저 대응
- **파일**: `gather/UtilitySurvivalRavagerResponse.java` (신규)
- **추가**: `respondToRavager(BlockPos ravagerPos, float companionHealth)` — 라벤저 돌진 공격 회피
- **상수**: `static final double RAVAGER_CHARGE_RANGE = 12.0`
- **테스트**: `UtilitySurvivalRavagerResponseTest.testRespondToRavager()`
- **의존**: 없음

---

### [x] E-286. 팬텀 대응
- **파일**: `gather/UtilitySurvivalPhantomResponse.java` (신규)
- **추가**: `respondToPhantom(int phantomCount, long lastSleepTick, long currentTick)` — 팬텀 출현 시 대응 (수면/전투)
- **상수**: `static final long PHANTOM_SPAWN_THRESHOLD_TICKS = 72000L`
- **테스트**: `UtilitySurvivalPhantomResponseTest.testRespondToPhantom()`
- **의존**: 없음

---

### [x] E-287. 호글린 대응
- **파일**: `gather/UtilitySurvivalHoglinResponse.java` (신규)
- **추가**: `respondToHoglin(BlockPos hoglinPos, boolean hasWarpedFungus)` — 호글린 돌진 대응 (뒤틀린 균 활용)
- **상수**: `static final String WARPED_FUNGUS = "warped_fungus"`
- **테스트**: `UtilitySurvivalHoglinResponseTest.testRespondToHoglin()`
- **의존**: 없음

---

### [x] E-288. 피글린 관리
- **파일**: `gather/UtilitySurvivalPiglinManagement.java` (신규)
- **추가**: `managePiglin(boolean wearsGold, boolean openedChest)` — 피글린 적대화 방지 (금 갑옷/상자 관리)
- **상수**: `static final String GOLD_ARMOR_SLOT = "chestplate"`
- **테스트**: `UtilitySurvivalPiglinManagementTest.testManagePiglin()`
- **의존**: 없음

---

### [x] E-289. 마그마 큐브 대응
- **파일**: `gather/UtilitySurvivalMagmaCubeResponse.java` (신규)
- **추가**: `respondToMagmaCube(int size, BlockPos cubePos)` — 마그마 큐브 크기별 대응 (분열 주의)
- **상수**: `static final int MAGMA_CUBE_LARGE_SIZE = 4`
- **테스트**: `UtilitySurvivalMagmaCubeResponseTest.testRespondToMagmaCube()`
- **의존**: 없음

---

### [x] E-290. 슬라임 대응
- **파일**: `gather/UtilitySurvivalSlimeResponse.java` (신규)
- **추가**: `respondToSlime(int size, BlockPos slimePos)` — 슬라임 크기별 대응 전략
- **상수**: `static final int SLIME_LARGE_SIZE = 4`
- **테스트**: `UtilitySurvivalSlimeResponseTest.testRespondToSlime()`
- **의존**: 없음

---

### [x] E-291. 좀벌레 떼 대응
- **파일**: `gather/UtilitySurvivalSilverfishSwarm.java` (신규)
- **추가**: `respondToSilverfishSwarm(int count, BlockPos swarmCenter)` — 좀벌레 떼 감지 시 범위 공격 또는 후퇴
- **상수**: `static final int SILVERFISH_SWARM_THRESHOLD = 5`
- **테스트**: `UtilitySurvivalSilverfishSwarmTest.testRespondToSilverfishSwarm()`
- **의존**: 없음

---

### [x] E-292. 동굴 거미 독 대응
- **파일**: `gather/UtilitySurvivalCaveSpiderPoison.java` (신규)
- **추가**: `respondToCaveSpiderPoison(boolean isPoisoned, Map<String, Integer> inventory)` — 동굴 거미 독 해독 전략 (우유/꿀)
- **상수**: `static final int CAVE_SPIDER_POISON_DURATION = 300`
- **테스트**: `UtilitySurvivalCaveSpiderPoisonTest.testRespondToCaveSpiderPoison()`
- **의존**: 없음

---

### [x] E-293. 마녀 회피
- **파일**: `gather/UtilitySurvivalWitchDodge.java` (신규)
- **추가**: `planWitchDodge(BlockPos witchPos, BlockPos companionPos)` — 마녀 포션 투척 회피 (거리 조절)
- **상수**: `static final double WITCH_POTION_RANGE = 10.0`
- **테스트**: `UtilitySurvivalWitchDodgeTest.testPlanWitchDodge()`
- **의존**: 없음

---

### [x] E-294. 드라운드 삼지창 대응
- **파일**: `gather/UtilitySurvivalDrownedTrident.java` (신규)
- **추가**: `respondToDrownedTrident(BlockPos drownedPos, boolean isUnderwater)` — 드라운드 삼지창 투척 회피
- **상수**: `static final double DROWNED_TRIDENT_RANGE = 15.0`
- **테스트**: `UtilitySurvivalDrownedTridentTest.testRespondToDrownedTrident()`
- **의존**: 없음

---

### [x] E-295. 스트레이 구속 대응
- **파일**: `gather/UtilitySurvivalStraySlowness.java` (신규)
- **추가**: `respondToStraySlowness(boolean isSlowed, float health)` — 스트레이 구속 화살 효과 시 대응 (우유/후퇴)
- **상수**: `static final int STRAY_SLOWNESS_DURATION = 600`
- **테스트**: `UtilitySurvivalStraySlownessTest.testRespondToStraySlowness()`
- **의존**: 없음

---

### [x] E-296. 허스크 허기 대응
- **파일**: `gather/UtilitySurvivalHuskHunger.java` (신규)
- **추가**: `respondToHuskHunger(boolean hasHungerEffect, int foodLevel)` — 허스크 허기 효과 대응
- **상수**: `static final int HUSK_HUNGER_DURATION = 140`
- **테스트**: `UtilitySurvivalHuskHungerTest.testRespondToHuskHunger()`
- **의존**: 없음

---

### [x] E-297. 워든 은신
- **파일**: `gather/UtilitySurvivalWardenStealth.java` (신규)
- **추가**: `activateStealthMode(BlockPos wardenPos, BlockPos companionPos)` — 워든 감지 시 웅크리기/이동 중단 은신 모드
- **상수**: `static final double WARDEN_DETECTION_RANGE = 16.0`
- **테스트**: `UtilitySurvivalWardenStealthTest.testActivateStealthMode()`
- **의존**: 없음

---

### [x] E-298. 생존 스킬 추적
- **파일**: `gather/UtilitySurvivalSkillTracker.java` (신규)
- **추가**: `addExperience(String action, int amount)` — 생존 행동별 경험치, `getLevel()` — 생존 스킬 레벨
- **상수**: `static final int SURVIVAL_XP_PER_LEVEL = 150`
- **테스트**: `UtilitySurvivalSkillTrackerTest.testAddExperienceAndLevel()`
- **의존**: 없음

---

### [x] E-299. 생존 브리핑 데이터
- **파일**: `gather/UtilitySurvivalBriefing.java` (신규)
- **추가**: `generateBriefing(float health, int foodLevel, Map<String, Integer> inventory, String dimension)` — 종합 생존 상황 브리핑 status code
- **상수**: `static final String BRIEFING_STATUS_SAFE = "survival.briefing.safe"`
- **테스트**: `UtilitySurvivalBriefingTest.testGenerateBriefing()`
- **의존**: 없음

---

### [x] E-300. 생존 통합 틱
- **파일**: `gather/UtilitySurvivalIntegratorTick.java` (신규)
- **추가**: `tick(long currentTick, ServerWorld world, float health, int foodLevel)` — 매 틱 생존 하위 시스템 통합 호출 (위협감지/식량/포션/갑옷)
- **상수**: `static final int SURVIVAL_INTEGRATOR_INTERVAL = 10`
- **테스트**: `UtilitySurvivalIntegratorTickTest.testTick()`
- **의존**: E-241, E-244, E-261

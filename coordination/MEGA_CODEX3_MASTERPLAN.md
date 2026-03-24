# MEGA_CODEX3_MASTERPLAN — 310개 태스크

> **소유권**: `build/BuildController`(건물 검증만), `observation/*`, `task/*`, `dialogue/ContextResolver`
> **금지**: RegistryLexicon 키워드 추가 금지, 자연어 문자열 직접 삽입 금지(status code만), 소유권 밖 파일 수정 금지
> **빌드**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon`

## 절대 규칙
1. 질문하지 마라. 판단이 안 되면 가장 안전한 방향으로 구현하라.
2. RegistryLexicon에 키워드 추가 금지.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 5개 태스크마다 빌드 확인: GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon
5. 소유권 밖 파일 수정 금지.
6. 하드코딩 금지 — static final 상수.
7. 멈추지 마라. 하나 끝나면 다음으로 넘어가라.
8. 에러 발생 시 스스로 해결하라. 해결 못 하면 주석으로 TODO 남기고 다음으로.

---

## 메가 체크리스트

- [x] A-001 ~ A-070: 관찰 AI 완전체
- [x] B-071 ~ B-150: 태스크 오케스트레이션
- [x] C-151 ~ C-200: ContextResolver 고도화
- [x] D-201 ~ D-250: 건물 완성도 검증
- [x] E-251 ~ E-310: 학습 엔진

## 진행 메모 (2026-03-17)

- A-001 ~ A-070 구현 반영
- 실제 연결:
  - `ObservationReportHandler`에 village/dungeon/deepslate/day-night/weather/fire/lava/status/player-hunger/player-health/player-behavior/biome/rare-mob/xp-orb structured signal 파이프라인 추가
  - `ObservationReportHandler`에 trader/compound-danger/creeper-alert/fall-danger/underwater escape/tool durability/harvest-ready 경로 추가
  - `ObservationReportHandler`에 hostile-cluster/boss/ore/dark-area/nearby-player/weather-risk/periodic companion-status structured signal 추가
  - `VillagerDetector`, `StructureDiscoveryReporter`, `LavaAvoidancePlanner`, `AnimalOvercrowdingDetector`, `InventoryFullDetector`를 spec status code 쪽으로 확장
  - 신규 detector 추가: `DeepslateDetector`, `DayNightDetector`, `WeatherChangeDetector`, `ExplosionDetector`, `FireDetector`, `StatusEffectDetector`, `PlayerHungerDetector`, `PlayerHealthDetector`, `RareMobDetector`, `ExperienceOrbDetector`, `BiomeEntryDetector`
  - 신규 detector/helper 추가: `HostileClusterDetector`, `BossMobDetector`, `OreDetector`, `StructureClassifier`, `TraversabilityAnalyzer`, `LightLevelAnalyzer`, `NearbyPlayerDetector`, `WeatherRiskAssessor`, `CompanionStatusReport`, `ObservationEventQueue`
  - 신규 위험 helper 추가: `EnvironmentRiskMap`, `SafePathFinder`, `SafeZoneDetector`
  - A-051~A-060 helper 추가: `EndermanGazeDetector`, `TrapDetector`, `ResourceDepletionPredictor`, `StructureEntranceDetector`, `SpawnerTracker`, `WeatherForecast`, `ChestContentScanner`, `TerrainProfiler`, `RedstoneSignalDetector`, `PortalDetector`
  - A-061~A-070 통합 추가: `AmbientNoiseLevel`, `NetherHazardDetector`, `ObservationLogger`, `ObservationFilter`, `ObservationStats`, `LineOfSightChecker`, `GameDayTracker`, `KillCounter`, `ObservationConfig`, `ObservationManager`
  - `ObservationManager`가 autonomous signal + day-tracker + ambient-noise + nether-hazard를 queue/filter/logger/stats/config와 함께 묶어 status code surface로 통합
  - `ThreatPredictor`, `ObservationPrioritizer`, `ObservationPathRecommender`, `ObservationSharer`, `ObservationHistoryAnalyzer`, `NightVisionLimiter`, `DynamicScanRadius`, `ObservationFatigue`, `CuriosityDriver`, `ReportFrequencyController`, `FullScanController`, `SoundDetector`, `BlockChangeDetector`, `PlayerBehaviorAnalyzer` 확장
- 테스트:
  - `ObservationWorldSignalsMasterplanTest`
  - `ObservationHazardMasterplanTest`
  - `ObservationAdvancedSignalsMasterplanTest`
  - `ObservationWorldUtilityMasterplanTest`
  - `ObservationInfrastructureMasterplanTest`
- 검증:
  - 시도: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon`
  - 결과: sandbox single-use daemon/bootstrap socket 제한으로 `java.net.SocketException: Operation not permitted`
  - 보조 확인: `git diff --check` 통과
- B-071 ~ B-082 kickoff 반영
- 실제 연결:
  - `TaskPriority`에 `isHigherThan(...)`를 추가해 CRITICAL/HIGH/NORMAL/LOW 비교를 runtime helper가 직접 사용 가능하게 정리
  - `TaskPreemptionManager`에 `MAX_PREEMPTION_DEPTH` alias와 `CompanionTask` 기반 preempt overload를 추가해 urgent task가 실제 priority 비교를 타게 함
  - `TaskTimeoutManager`에 `DEFAULT_TIMEOUT_TICKS`, `CompanionTask` 기반 timeout 검사, `task:timeout:name=<t>:elapsed=<ticks>` status code를 추가
  - `TaskRetryPolicy`에 `CompanionTask` 기반 retry 판단과 `task:retry:name=<t>:attempt=<N>` status code를 추가
  - `TaskHistory`를 richer record(status/failureReason 포함) 기준으로 확장하고 최근 20개 유지 surface를 추가
  - `FailureReason`에 `PATH_BLOCKED`, `ENEMY_INTERRUPT`, `INVENTORY_FULL`, `TOOL_BROKEN`와 exception categorizer를 추가
  - `TaskResultSummary`에 단일 `CompanionTask`를 status code로 요약하는 경로를 추가
- B-083 ~ B-090 continuation 반영
- 실제 연결:
  - `TaskCancelHandler`가 `CompanionTask` 취소 시 partial result summary를 남기고 `task:cancelled:name=<t>:progress=<pct>:reason=<r>` status code를 사용
  - `TaskTimeEstimator`가 `estimateRemaining(CompanionTask)`와 `task:eta:name=<t>:ticks=<n>` 경로를 제공
  - `ConditionalTaskRunner`, `TaskGroup`, `TaskStatistics`를 추가해 조건부 실행, 그룹 완료, 평균 완료 시간/성공률 surface를 제공
  - `TaskPipeline`이 total/completed step을 추적하고 `task:pipeline_step:step=<N>:total=<M>` status code를 제공
  - `TaskDecomposer`가 `decomposeToTasks(...)`를 제공해 큰 목표를 실제 `CompanionTask` 목록으로 분해
  - `TaskInterruptManager`가 tick 기반 interrupt 상태와 `task:interrupted:name=<t>:reason=<r>` status code를 제공
  - `TaskResultEvaluator`가 `CompanionTask` 직접 평가 경로를 제공
- B-091 ~ B-100 continuation 반영
- 실제 연결:
  - `TaskRollbackManager`가 `task:rollback:name=<t>:blocks_removed=<N>` status code를 제공
  - `TaskSimulator`가 `CompanionTask` 기반 시뮬레이션과 `task:simulate:name=<t>:success=<p>:eta=<ticks>` 상태 코드를 제공
  - `TaskReportGenerator`가 `task:daily_report:completed=<N>:failed=<M>:efficiency=<pct>` 경로를 제공
  - `TaskTemplateRegistry`가 `createFromTemplate(...)`로 실제 `CompanionTask`를 생성
  - `GoalTracker`, `GoalReporter`, `GoalCelebration`이 `task:goal_progress`, `task:goal_complete` 상태 코드를 제공
  - `GoalFallbackStrategy`, `PlayerGoalCommand`를 추가해 목표 대안 제시와 플레이어 목표 설정 경로를 제공
  - `AutoGoalGenerator`가 `generateGoals(ObservationManager)` 경로를 제공
- B-101 ~ B-130 continuation 반영
- 실제 연결:
  - `TaskDependencyGraph`가 cycle reject + topological order를 제공하고 `TaskDependencyResolver`를 추가해 실행 가능 태스크 추출 경로를 제공
  - `ParallelTaskExecutor`, `TaskDelegator`, `TaskDifficultyAdjuster`, `TaskExecutionMonitor`, `TaskPriorityQueue`, `TaskBatchScheduler`, `TaskSlaTracker`, `TaskDebugger`, `TaskCostEstimator`, `TaskNegotiator`, `TaskRefactorer`, `TaskDistributor`, `TaskProgressReporter`를 status/monitoring surface에 맞춰 확장
  - `TaskExecutionLog`, `TaskStatus`, `CompanionTaskQueue`를 확장해 실행 로그, 상태 전이 검증, queue overflow/expiry status surface를 제공
  - 신규 인프라 추가: `TaskResultCache`, `TaskEventBus`, `TaskCheckpoint`, `TaskAgingPolicy`, `TaskResourceReserver`, `TaskCancelPropagator`, `TaskCompletionCallback`, `TaskMetrics`, `TaskHealthChecker`, `TaskNotifier`, `TaskLockManager`, `TaskTimeline`
- B-131 ~ B-150 continuation 반영
- 실제 연결:
  - 전문 핸들러 추가: `MiningTaskHandler`, `BuildTaskHandler`, `CombatTaskHandler`, `GatherTaskHandler`, `FarmTaskHandler`, `TradeTaskHandler`, `ExploreTaskHandler`, `CraftTaskHandler`, `DefendTaskHandler`, `TransportTaskHandler`
  - `TaskHandlerRegistry`, `TaskExecutionContext`, `TaskResultAggregator`, `TaskVersionTracker`, `TaskTagManager`, `TaskRepeatScheduler`, `PriorityRuleEngine`, `TaskExecutionAnalyzer`, `TaskQueueSnapshot`, `TaskSystemManager`를 추가
  - `TaskSystemManager`가 repeat/policy/handler/monitor/notifier/analyzer/snapshot을 한 tick surface로 묶어 status code 목록을 반환
- C-151 ~ C-200 continuation 반영
- 실제 연결:
  - `ContextResolver`에 `Direction8`, `resolveDirection8`, `combineDirectionAndDistance`, yaw 기반 `resolveRelativePosition`, `resolveMultiplePositions`, `emitAmbiguousLocation`, `getRecentLocationWeight`를 추가해 방향/거리/상대 위치/복수 위치/불명확 처리 surface를 상태형으로 정리
  - `ContextResolver`에 `splitByConjunction`, `parseConditional`, `resolvePreviousReference`, `resolvePreviousReferencePosition`, `resolveTimeExpression`, `resolveRelativeTime`, `resolveQuantityRange`, `approximateQuantity`, `resolvePriority`, `resolveConfirmation`, `isNegation`, `stripExclamations`, `detectFormalityLevel`를 추가해 복합 문장/조건/시간/수량/어투 해석을 한 surface에 연결
  - `ContextResolver`에 `resolveLocationType`, `resolveVerbHint`, `extractObject`, `resolveDeicticReference`, `resolveItemAlias`, `extractMultipleSlots`, `resolveWeatherContext`, `resolveTimeContext`, `resolveCombatContext`, `resolveResourceContext`, `resolveBuildContext`, `resolveExploreContext`, `resolveTradeContext`, `resolveFoodContext`, `resolveEquipmentContext`, `resolveAnimalContext`를 추가해 발화별 문맥 의도를 공통 슬롯/의도 surface로 정리
  - `ContextResolver`에 `rememberDialogueTurn`, `recentDialogueHistory`, `resolveHabitualCommand`, `resolveMultiTurnTaskComposition`, `resolveImplicitTarget`, `ResolvedContext`, `resolveAll`을 추가해 멀티턴/반복/복합 슬롯/통합 해석 파이프라인을 실제 외부 API로 노출
- 테스트:
  - `TaskOrchestrationMasterplanTest`
  - `TaskOrchestrationContinuationTest`
  - `TaskGoalContinuationTest`
  - `TaskExecutionSurfaceContinuationTest`
  - `TaskInfrastructureContinuationTest`
  - `TaskHandlerAndManagerContinuationTest`
  - `ContextResolverMasterplanContinuationTest`
- D-201 ~ D-250 구현 반영
- 실제 연결:
  - `BuildController.completeBuild()`가 `BuildValidationManager`, `BuildRepairTaskGenerator`, `BuildCatalog`, `BuildHistory`, `BuildNamer`, `BuildTemplateSaver`, `BuildTemplateLoader`를 실제 completion 경로에 연결
  - `BuildController.completeBuild()`가 `BuildMaintenanceScheduler`를 실제 completion 경로에 연결해 `build:maintenance:next_check=<tick>:repair_due=<bool>` 상태를 memory와 summary에 기록
  - 신규 helper 추가: `BuildValidationResult`, `BuildValidationMetric`, `BuildCompletenessScorer`, `LightingValidator`, `EntranceValidator`, `RoofValidator`, `InteriorSpaceValidator`, `WindowValidator`, `MaterialConsistencyValidator`, `BuildGradeSystem`, `BuildValidationReport`, `BuildAestheticScorer`, `BuildStructuralSafety`, `WaterproofValidator`, `InteriorPathValidator`, `FloorCounter`, `AreaCalculator`, `BlockCounter`, `BuildCostCalculator`, `BuildComparator`, `LightHeatmap`, `BuildImprovementSuggester`, `MobSpawnRiskChecker`, `FireRiskChecker`, `BlastResistanceChecker`, `FloodRiskChecker`, `AccessibilityChecker`, `TerrainAnalyzer`, `BuildValidationManager`
  - 보조 surface 추가: `BuildMaintenanceScheduler`, `DefenseStructurePlanner`, `ExteriorDecorator`, `GardenDesigner`, `FurnaceOptimizer`, `StorageOptimizer`, `BedPlacer`, `WorkstationPlacer`, `AutoLightingPlacer`
  - build completion이 validation score/grade, cost, safety, waterproof, pathfinding, security, aesthetic, mob/fire/blast/flood risk, accessibility, terrain, defense, decoration, garden, storage, bed, workstation, furnace, template 상태 코드를 memory/history/catalog에 남기도록 확장
- E-251 ~ E-310 continuation 반영
- 실제 연결:
  - 기존 learning helper 확장: `TaskSuccessTracker.getSuccessRateFloat(...)`, `FailurePatternAnalyzer.analyzePatterns(...)`, `ActionSequenceLearner.getBestSequence(...)`, `TimeEfficiencyTracker.getOptimalTime(...)`, `EnvironmentRiskTracker.recordRisk(...)`, `EnvironmentRiskTracker.getRisk(...)`, `LearningBasedDecider.decide(...)`, `LearningReporter.generateStatus(...)`
  - 신규 helper 추가: `LearningResetController`, `LearningContextProvider`, `BiomeStrategyLearner`, `CombatStyleLearner`, `MiningEfficiencyLearner`, `BuildEfficiencyLearner`, `TradeEfficiencyLearner`, `FarmEfficiencyLearner`, `MovementEfficiencyLearner`, `ResourceConsumptionLearner`, `WeatherBehaviorLearner`, `LearningDataCompactor`, `TransferLearner`, `LearningConfidence`, `LearningPriorityAdjuster`, `LearningTimeAllocator`, `LearningVisualizationData`, `LearnedRiskAvoider`, `LearnedToolSelector`, `LearnedFoodSelector`, `DailyLearningSummary`, `LearningMilestone`, `LearnedResourceManager`, `LearnedExplorationBias`, `LearnedMaterialPreference`, `LearnedTraderPreference`, `LearnedCombatDecider`, `GrowthReporter`, `LearnedSleepTiming`, `LearnedRecoveryStrategy`, `LearnedInventoryPolicy`, `LearningDataExporter`, `LearningDataImporter`, `LearnedLocationPreference`, `LearnedCooperationPattern`, `LearningConfig`, `LearningEngine`, `AutonomousLearningBridge`, `LearningLeaderboard`, `LearnedGoalPrioritizer`, `LearningHealthChecker`, `LearningSystemManager`
  - `LearningEngine`가 success/failure/player-pattern/memory/reward/alternative/moving-average/anomaly/risk/biome/combat/mining/build/trade/farm/movement/resource/weather learners를 bootstrapped surface로 보유하고 `learning:engine:ready:modules=<N>` 상태 코드를 제공
  - `AutonomousLearningBridge`가 `ObservationManager`와 `LearningEngine`를 함께 받아 `learning:autonomy:chosen=<action>:observation_events=<N>` 상태 코드를 생성
- 테스트:
  - `BuildValidationMasterplanContinuationTest`
  - `LearningEngineMasterplanContinuationTest`
  - `LearningEngineScenarioMasterplanTest`
- 남은 범위:
  - 전체 build/test 검증

---

## A. 관찰 AI 완전체 (001–070)

### A-001. 마을 감지 — Villager 5+ → POI 등록

**파일**: `observation/autonomy/VillagerDetector.java` (기존 확장)

**목표**:
- 반경 48블록 내 Villager 5명 이상 → `"observation:village_detected:count=<N>:pos=<x>,<y>,<z>"`
- MemorySystem에 POI("village") 자동 등록
- 중복 등록 방지 (같은 청크 내 이미 등록된 village POI 확인)

**상수**:
```
static final int VILLAGE_SCAN_RADIUS = 48
static final int VILLAGE_MIN_VILLAGERS = 5
static final int VILLAGE_DUPLICATE_RANGE = 64
```

**메서드**:
```
boolean detectVillage(ServerWorld world, BlockPos center) → boolean
String emitVillageCode(int count, BlockPos pos) → String
```

---

### A-002. 던전/구조물 감지 — 모스스톤+체스트 기반

**파일**: `observation/autonomy/StructureDiscoveryReporter.java` (기존 확장)

**목표**:
- 반경 32블록 내 mossy_cobblestone 3+ AND chest 1+ → 던전 판정
- `"observation:dungeon_detected:pos=<x>,<y>,<z>"`
- POI("dungeon") 등록

**상수**:
```
static final int DUNGEON_SCAN_RADIUS = 32
static final int DUNGEON_MIN_MOSSY = 3
static final int DUNGEON_MIN_CHEST = 1
```

---

### A-003. 심층암 층 감지 (y < -40)

**파일**: `observation/scanner/DeepslateDetector.java` (신규)

**목표**:
- 동반자 y좌표 < DEEPSLATE_THRESHOLD → `"observation:deepslate_layer:y=<y>"`
- 최초 진입 시에만 1회 발생, 이후 y > DEEPSLATE_THRESHOLD 올라갔다 다시 내려오면 재발생

**상수**:
```
static final int DEEPSLATE_THRESHOLD = -40
```

**메서드**:
```
boolean isDeepslateLayer(int y) → boolean
Optional<String> checkTransition(int prevY, int currentY) → Optional<String>
```

---

### A-004. 밤/낮 전환 감지

**파일**: `observation/scanner/DayNightDetector.java` (신규)

**목표**:
- 월드 시간 기반 낮→밤(13000틱), 밤→낮(0틱) 전환 감지
- `"observation:time_change:to=night"` / `"observation:time_change:to=day"`
- 전환 시점에만 1회 발생

**상수**:
```
static final long NIGHT_START_TICK = 13000
static final long DAY_START_TICK = 0
static final long FULL_DAY_TICKS = 24000
```

---

### A-005. 날씨 변화 감지

**파일**: `observation/scanner/WeatherChangeDetector.java` (신규)

**목표**:
- clear→rain, rain→thunder, thunder→clear 등 전환 감지
- `"observation:weather_change:from=<prev>:to=<current>"`

**메서드**:
```
String getWeatherState(ServerWorld world) → String ("clear"/"rain"/"thunder")
Optional<String> detectChange(String prevWeather, String currentWeather) → Optional<String>
```

---

### A-006. 동물 과밀 감지

**파일**: `observation/autonomy/AnimalOvercrowdingDetector.java` (기존 확장)

**목표**:
- 반경 16블록 내 같은 종 동물 OVERCROWD_THRESHOLD 이상
- `"observation:animal_overcrowding:type=<entity>:count=<N>"`

**상수**:
```
static final int OVERCROWD_SCAN_RADIUS = 16
static final int OVERCROWD_THRESHOLD = 10
```

---

### A-007. 폭발 감지

**파일**: `observation/hazard/ExplosionDetector.java` (신규)

**목표**:
- 반경 32블록 내 크리퍼/TNT 폭발 감지
- `"observation:explosion_detected:pos=<x>,<y>,<z>:source=<type>"`

**상수**:
```
static final int EXPLOSION_DETECT_RADIUS = 32
```

---

### A-008. 화재 감지

**파일**: `observation/hazard/FireDetector.java` (신규)

**목표**:
- 반경 16블록 내 fire/soul_fire 블록 감지
- `"observation:fire_detected:count=<N>:nearest=<x>,<y>,<z>"`

**상수**:
```
static final int FIRE_SCAN_RADIUS = 16
static final int FIRE_ALERT_THRESHOLD = 3
```

---

### A-009. 용암 근접 경보

**파일**: `observation/autonomy/LavaAvoidancePlanner.java` (기존 확장)

**목표**:
- 동반자 5블록 이내 용암 → `"observation:lava_nearby:distance=<d>:pos=<x>,<y>,<z>"`
- 위험도: distance < 3 → CRITICAL, < 5 → WARNING

**상수**:
```
static final int LAVA_CRITICAL_DISTANCE = 3
static final int LAVA_WARNING_DISTANCE = 5
```

---

### A-010. 상태이상 감지 — 독/화염/위더

**파일**: `observation/status/StatusEffectDetector.java` (신규)

**목표**:
- 동반자 StatusEffect 변화 감지
- `"observation:status_effect:type=<effect>:amplifier=<amp>:duration=<d>"`
- 위험 이펙트: POISON, WITHER, ON_FIRE → 즉시 경보

**상수**:
```
static final Set<String> DANGEROUS_EFFECTS = Set.of("poison", "wither", "fire")
```

---

### A-011. 플레이어 배고픔 감지

**파일**: `observation/player/PlayerHungerDetector.java` (신규)

**목표**:
- 소유자 플레이어 배고픔 ≤ HUNGER_WARNING → `"observation:player_hunger:level=<N>"`
- HUNGER_CRITICAL 이하 → `"observation:player_hunger_critical:level=<N>"`

**상수**:
```
static final int HUNGER_WARNING = 6
static final int HUNGER_CRITICAL = 2
```

---

### A-012. 플레이어 체력 감지

**파일**: `observation/player/PlayerHealthDetector.java` (신규)

**목표**:
- 소유자 체력 ≤ HEALTH_WARNING → `"observation:player_health_low:hp=<N>"`

**상수**:
```
static final float HEALTH_WARNING = 8.0f
static final float HEALTH_CRITICAL = 4.0f
```

---

### A-013. 인벤토리 포화 경보

**파일**: `observation/autonomy/InventoryFullDetector.java` (기존 확장)

**목표**:
- 동반자 인벤토리 빈 슬롯 ≤ INVENTORY_WARN_SLOTS → 경보
- `"observation:inventory_nearly_full:empty_slots=<N>"`

**상수**:
```
static final int INVENTORY_WARN_SLOTS = 3
```

---

### A-014. 희귀 몹 감지 — 엔더맨, 위치 등

**파일**: `observation/scanner/RareMobDetector.java` (신규)

**목표**:
- 반경 32블록 내 희귀 몹 감지 (enderman, witch, evoker, ravager, warden)
- `"observation:rare_mob:type=<mob>:distance=<d>:pos=<x>,<y>,<z>"`

**상수**:
```
static final int RARE_MOB_SCAN_RADIUS = 32
static final Set<String> RARE_MOBS = Set.of("enderman", "witch", "evoker", "ravager", "warden")
```

---

### A-015. 경험치 오브 감지

**파일**: `observation/scanner/ExperienceOrbDetector.java` (신규)

**목표**:
- 반경 16블록 내 경험치 오브 감지
- `"observation:xp_orbs:count=<N>:nearest=<x>,<y>,<z>"`

**상수**:
```
static final int XP_SCAN_RADIUS = 16
static final int XP_MIN_COUNT = 3
```

---

### A-016. 바이옴 진입 감지

**파일**: `observation/scanner/BiomeEntryDetector.java` (신규)

**목표**:
- 바이옴 전환 감지
- `"observation:biome_entered:biome=<biome_id>"`
- 이전 바이옴과 다를 때만 발생

**메서드**:
```
String getCurrentBiome(ServerWorld world, BlockPos pos) → String
Optional<String> detectBiomeChange(String prevBiome, String currentBiome) → Optional<String>
```

---

### A-017. 360도 스캔 시스템 확장

**파일**: `observation/scanner/FullScanController.java` (기존 확장)

**목표**:
- 기존 스캔에 방향별 섹터 분류 추가 (N/NE/E/SE/S/SW/W/NW)
- `SectorResult` 추가: 각 섹터별 엔티티/블록 카운트
- `"observation:scan_complete:sectors=8:threats=<N>"`

**상수**:
```
static final int SECTOR_COUNT = 8
```

---

### A-018. 소리 감지 확장

**파일**: `observation/sound/SoundDetector.java` (기존 확장)

**목표**:
- 추가 소리 타입: door_open, chest_open, anvil, bell
- 소리 방향 추정 (엔티티 위치 기반)
- `"observation:sound:type=<t>:direction=<dir>:distance=<d>"`

---

### A-019. 블록 변화 감지 확장

**파일**: `observation/change/BlockChangeDetector.java` (기존 확장)

**목표**:
- 변화 유형 분류: PLACED, BROKEN, NATURAL(성장/부식)
- 변화 빈도가 높으면 `"observation:rapid_block_change:rate=<N>"`

**상수**:
```
static final int RAPID_CHANGE_THRESHOLD = 10
static final int RAPID_CHANGE_WINDOW_TICKS = 100
```

---

### A-020. 플레이어 행동 분석 확장

**파일**: `observation/player/PlayerBehaviorAnalyzer.java` (기존 확장)

**목표**:
- 행동 상태: COMBAT, MINING, BUILDING, IDLE, FARMING, EXPLORING
- 지속 시간 추적
- `"observation:player_behavior:state=<s>:duration=<d>"`

**상수**:
```
static final int BEHAVIOR_MIN_DURATION_TICKS = 40
```

---

### A-021. 위협 예측 확장

**파일**: `observation/threat/ThreatPredictor.java` (기존 확장)

**목표**:
- 시간대별 몹 스폰 확률 예측
- 야간 + 조명 부족 → HIGH_THREAT
- `"observation:threat_prediction:level=<level>:reason=<r>"`

**상수**:
```
static final int LOW_LIGHT_THRESHOLD = 7
static final float NIGHT_THREAT_MULTIPLIER = 2.0f
```

---

### A-022. 관찰 우선순위 시스템 확장

**파일**: `observation/priority/ObservationPrioritizer.java` (기존 확장)

**목표**:
- 우선순위 가중치 동적 조정 (위협 상황 → 위협 관찰 우선)
- 상황별 프리셋: PEACEFUL, COMBAT, EXPLORATION
- `applyPreset(ObservationPreset preset)` 메서드

**enum**:
```
enum ObservationPreset { PEACEFUL, COMBAT, EXPLORATION, BUILDING }
```

---

### A-023. 관찰 기반 경로 추천 확장

**파일**: `observation/pathfinding/ObservationPathRecommender.java` (기존 확장)

**목표**:
- 위험 블록 회피 경로 계산
- 용암/화재/적 위치 기반 안전 점수 맵
- `"observation:path_recommended:safe_score=<s>:waypoints=<N>"`

**상수**:
```
static final int PATH_GRID_SIZE = 32
static final float LAVA_PENALTY = 100.0f
static final float HOSTILE_PENALTY = 50.0f
```

---

### A-024. 관찰 정보 공유 — AgentContextBuilder 연동

**파일**: `observation/sharing/ObservationSharer.java` (기존 확장)

**목표**:
- 관찰 요약을 JSON 형식으로 생성
- AgentContextBuilder에서 호출 가능한 `getSummaryJson()` 메서드
- 최근 10개 관찰 이벤트 포함

**상수**:
```
static final int MAX_SHARED_OBSERVATIONS = 10
```

---

### A-025. 관찰 이력 분석 확장

**파일**: `observation/history/ObservationHistoryAnalyzer.java` (기존 확장)

**목표**:
- 이력 기반 패턴 감지 (매일 같은 시간 적 출현 등)
- `"observation:pattern_detected:type=<t>:confidence=<c>"`

**상수**:
```
static final int HISTORY_WINDOW_SIZE = 100
static final float PATTERN_CONFIDENCE_THRESHOLD = 0.7f
```

---

### A-026. 야간 시야 제한 시뮬레이션 확장

**파일**: `observation/visibility/NightVisionLimiter.java` (기존 확장)

**목표**:
- 야간 스캔 반경 자동 축소 (주간의 60%)
- 횃불 근처 → 반경 부분 복구
- `getEffectiveRadius(int baseRadius, boolean isNight, int nearbyTorches)` → int

**상수**:
```
static final float NIGHT_RADIUS_MULTIPLIER = 0.6f
static final int TORCH_RADIUS_BONUS = 2
static final int MAX_TORCH_BONUS = 8
```

---

### A-027. 관찰 반경 동적 조정 확장

**파일**: `observation/dynamic/DynamicScanRadius.java` (기존 확장)

**목표**:
- 상황별 반경 조정: 전투 중 → 축소(집중), 탐험 중 → 확대
- `calculateRadius(String behaviorState, int baseRadius)` → int

**상수**:
```
static final float COMBAT_RADIUS_FACTOR = 0.5f
static final float EXPLORE_RADIUS_FACTOR = 1.5f
static final int MIN_RADIUS = 8
static final int MAX_RADIUS = 48
```

---

### A-028. 관찰 피로 확장

**파일**: `observation/fatigue/ObservationFatigue.java` (기존 확장)

**목표**:
- 같은 영역 반복 관찰 → 빈도 감소
- 피로 점수 0.0~1.0 (1.0 = 완전 피로)
- `getFatigueScore(BlockPos area)` → float
- 새 영역 이동 시 피로 리셋

**상수**:
```
static final float FATIGUE_INCREMENT = 0.05f
static final float FATIGUE_DECAY_RATE = 0.01f
static final float MAX_FATIGUE = 1.0f
```

---

### A-029. 관찰 호기심 확장

**파일**: `observation/curiosity/CuriosityDriver.java` (기존 확장)

**목표**:
- 새로운 블록/엔티티 발견 → 호기심 점수 증가
- 호기심 높은 대상 우선 관찰
- `getCuriosityScore(String target)` → float

**상수**:
```
static final float CURIOSITY_NEW_BONUS = 0.5f
static final float CURIOSITY_DECAY = 0.02f
```

---

### A-030. 관찰 보고 빈도 조정

**파일**: `observation/reporting/ReportFrequencyController.java` (기존 확장)

**목표**:
- 상황별 보고 빈도: CRITICAL → 매 틱, NORMAL → 20틱, LOW → 100틱
- `getReportInterval(String priorityLevel)` → int

**상수**:
```
static final int CRITICAL_INTERVAL = 1
static final int NORMAL_INTERVAL = 20
static final int LOW_INTERVAL = 100
```

---

### A-031. 환경 위험도 맵

**파일**: `observation/hazard/EnvironmentRiskMap.java` (신규)

**목표**:
- 블록별 위험 점수 계산 (용암=100, 화재=80, 적=60, 절벽=40)
- 주변 32x32 그리드 위험도 맵 생성
- `getRiskScore(BlockPos pos)` → int
- `getHighRiskZones(BlockPos center, int radius)` → List<BlockPos>

**상수**:
```
static final int RISK_MAP_RADIUS = 32
static final int LAVA_RISK = 100
static final int FIRE_RISK = 80
static final int HOSTILE_RISK = 60
static final int CLIFF_RISK = 40
static final int HIGH_RISK_THRESHOLD = 50
```

---

### A-032. 안전 경로 추천

**파일**: `observation/hazard/SafePathFinder.java` (신규)

**목표**:
- EnvironmentRiskMap 기반 안전 경로 계산
- A* 변형: 거리 + 위험 점수 가중치
- `findSafePath(BlockPos from, BlockPos to, EnvironmentRiskMap riskMap)` → List<BlockPos>

**상수**:
```
static final float RISK_WEIGHT = 0.3f
static final float DISTANCE_WEIGHT = 0.7f
static final int MAX_PATH_LENGTH = 64
```

---

### A-033. 임시 안전 지역 탐지

**파일**: `observation/hazard/SafeZoneDetector.java` (신규)

**목표**:
- 주변에서 위험도 0인 영역 탐색
- 최소 3x3x3 안전 공간 확인
- `"observation:safe_zone:pos=<x>,<y>,<z>:size=<s>"`

**상수**:
```
static final int SAFE_ZONE_MIN_SIZE = 3
static final int SAFE_ZONE_SCAN_RADIUS = 24
```

---

### A-034. 크리퍼 접근 경보

**파일**: `observation/autonomy/CreeperDistanceKeeper.java` (기존 확장)

**목표**:
- 크리퍼 거리별 경보 단계: FAR(>10), NEAR(5~10), DANGER(<5)
- `"observation:creeper_alert:level=<level>:distance=<d>"`

**상수**:
```
static final int CREEPER_FAR_DISTANCE = 10
static final int CREEPER_NEAR_DISTANCE = 5
```

---

### A-035. 낙하 위험 감지

**파일**: `observation/autonomy/FallPreventionChecker.java` (기존 확장)

**목표**:
- 이동 방향 3블록 앞 절벽(3+ 블록 낙하) 감지
- `"observation:fall_danger:direction=<dir>:depth=<d>"`

**상수**:
```
static final int FALL_CHECK_DISTANCE = 3
static final int FALL_DANGER_DEPTH = 3
```


---

### A-036. 물 탈출 감지

**파일**: `observation/autonomy/WaterEscapePlanner.java` (기존 확장)

**목표**:
- 동반자가 물속에 있을 때 가장 가까운 육지 방향 계산
- `"observation:underwater:escape_direction=<dir>:distance=<d>"`

**상수**:
```
static final int WATER_ESCAPE_SCAN_RADIUS = 12
```

---

### A-037. 도구 내구도 경보

**파일**: `observation/autonomy/ToolDurabilityWarner.java` (기존 확장)

**목표**:
- 장착 도구 내구도 < 10% → 경보
- `"observation:tool_low_durability:item=<id>:remaining=<pct>"`

**상수**:
```
static final float DURABILITY_WARNING_PCT = 0.1f
static final float DURABILITY_CRITICAL_PCT = 0.05f
```

---

### A-038. 위험 제안자 확장

**파일**: `observation/autonomy/DangerWarningProposer.java` (기존 확장)

**목표**:
- 복합 위험 감지 (야간+조명부족+적 다수) → 종합 위험도
- `"observation:compound_danger:level=<level>:factors=<N>"`

**상수**:
```
static final int COMPOUND_DANGER_MIN_FACTORS = 2
```

---

### A-039. 수확 가능 감지 확장

**파일**: `observation/autonomy/HarvestDetector.java` (기존 확장)

**목표**:
- 성숙한 작물 감지 + 예상 수확량 계산
- `"observation:harvest_ready:crop=<type>:count=<N>:estimated_yield=<Y>"`

**상수**:
```
static final int HARVEST_SCAN_RADIUS = 24
```

---

### A-040. 상인 발견 보고 확장

**파일**: `observation/autonomy/VillagerDetector.java` (기존 확장)

**목표**:
- Wandering Trader 감지
- `"observation:trader_spotted:pos=<x>,<y>,<z>:profession=<p>"`

---

### A-041. 적대적 몹 밀집 경보

**파일**: `observation/threat/HostileClusterDetector.java` (신규)

**목표**:
- 반경 24블록 내 적대 몹 3+ → 군집 경보
- `"observation:hostile_cluster:count=<N>:center=<x>,<y>,<z>"`

**상수**:
```
static final int CLUSTER_SCAN_RADIUS = 24
static final int CLUSTER_MIN_COUNT = 3
```

---

### A-042. 보스 몹 감지

**파일**: `observation/scanner/BossMobDetector.java` (신규)

**목표**:
- Ender Dragon, Wither, Elder Guardian 감지
- `"observation:boss_detected:type=<mob>:distance=<d>"`

**상수**:
```
static final int BOSS_DETECT_RADIUS = 64
static final Set<String> BOSS_MOBS = Set.of("ender_dragon", "wither", "elder_guardian")
```

---

### A-043. 광물 발견 보고

**파일**: `observation/scanner/OreDetector.java` (신규)

**목표**:
- 시야 내 노출된 광석 감지 (다이아, 에메랄드, 금 등)
- `"observation:ore_spotted:type=<ore>:count=<N>:pos=<x>,<y>,<z>"`

**상수**:
```
static final int ORE_SCAN_RADIUS = 8
static final Set<String> VALUABLE_ORES = Set.of("diamond_ore", "emerald_ore", "gold_ore", "ancient_debris")
```

---

### A-044. 구조물 유형 분류

**파일**: `observation/scanner/StructureClassifier.java` (신규)

**목표**:
- 감지된 구조물 유형 분류: VILLAGE, DUNGEON, TEMPLE, STRONGHOLD, MINESHAFT
- 블록 조합 기반 휴리스틱 분류

**enum**:
```
enum StructureType { VILLAGE, DUNGEON, TEMPLE, STRONGHOLD, MINESHAFT, UNKNOWN }
```

---

### A-045. 이동 가능 영역 분석

**파일**: `observation/scanner/TraversabilityAnalyzer.java` (신규)

**목표**:
- 주변 블록의 이동 가능 여부 분석
- 물/용암/절벽/울타리 등 장애물 맵핑
- `getTraversability(BlockPos pos)` → TraversabilityScore (0.0~1.0)

---

### A-046. 조명 레벨 분석

**파일**: `observation/scanner/LightLevelAnalyzer.java` (신규)

**목표**:
- 주변 블록 조명 레벨 맵핑
- 어두운 영역 (light < 7) 비율 계산
- `"observation:dark_area:pct=<N>:mob_spawn_risk=<risk>"`

**상수**:
```
static final int LIGHT_SCAN_RADIUS = 16
static final int DARK_THRESHOLD = 7
```

---

### A-047. 근접 플레이어 감지 (멀티플레이어)

**파일**: `observation/player/NearbyPlayerDetector.java` (신규)

**목표**:
- 소유자 외 다른 플레이어 감지
- `"observation:other_player:name=<name>:distance=<d>"`

**상수**:
```
static final int PLAYER_DETECT_RADIUS = 32
```

---

### A-048. 날씨 기반 위험 평가

**파일**: `observation/hazard/WeatherRiskAssessor.java` (신규)

**목표**:
- 비 → 시야 감소, 번개 → 화재 위험
- `"observation:weather_risk:level=<level>:type=<weather>"`

**상수**:
```
static final float RAIN_VISIBILITY_PENALTY = 0.2f
static final float THUNDER_FIRE_RISK = 0.3f
```

---

### A-049. 동반자 상태 종합 보고

**파일**: `observation/report/CompanionStatusReport.java` (신규)

**목표**:
- 체력/배고픔/인벤토리/장비/위치 종합 보고
- `generateReport(CompanionEntity companion)` → StatusReport
- 주기적 보고 (매 200틱)

**상수**:
```
static final int STATUS_REPORT_INTERVAL = 200
```

---

### A-050. 관찰 이벤트 큐

**파일**: `observation/queue/ObservationEventQueue.java` (신규)

**목표**:
- 관찰 이벤트 우선순위 큐
- CRITICAL 이벤트 즉시 처리, NORMAL은 배치 처리
- `enqueue(ObservationEvent event)` / `dequeueNext()` → ObservationEvent

**상수**:
```
static final int MAX_QUEUE_SIZE = 50
static final int BATCH_PROCESS_SIZE = 5
```

---

### A-051. 엔더맨 시선 회피 감지

**파일**: `observation/scanner/EndermanGazeDetector.java` (신규)

**목표**:
- 엔더맨이 근처에 있을 때 시선 방향 추적
- `"observation:enderman_gaze_warning:distance=<d>"`

**상수**:
```
static final int ENDERMAN_WARN_RADIUS = 16
```

---

### A-052. 함정 감지

**파일**: `observation/hazard/TrapDetector.java` (신규)

**목표**:
- 트리거 와이어, 압력판+TNT 조합 감지
- `"observation:trap_detected:type=<t>:pos=<x>,<y>,<z>"`

---

### A-053. 자원 부족 예측

**파일**: `observation/resource/ResourceDepletionPredictor.java` (신규)

**목표**:
- 현재 소모 속도 기반 자원 고갈 시점 예측
- `"observation:resource_depletion:item=<id>:remaining_ticks=<N>"`

**상수**:
```
static final int DEPLETION_HISTORY_SIZE = 20
```

---

### A-054. 구조물 입구 감지

**파일**: `observation/scanner/StructureEntranceDetector.java` (신규)

**목표**:
- 동굴/구조물 입구(공기→어두운 공간 전환) 감지
- `"observation:entrance_found:pos=<x>,<y>,<z>:direction=<dir>"`

---

### A-055. 적 부활 지점 추적

**파일**: `observation/threat/SpawnerTracker.java` (신규)

**목표**:
- 스포너 블록 위치 기록
- `"observation:spawner_found:type=<mob>:pos=<x>,<y>,<z>"`
- MemorySystem POI 등록

---

### A-056. 날씨 변화 예측

**파일**: `observation/scanner/WeatherForecast.java` (신규)

**목표**:
- 현재 날씨 지속 시간 기반 변화 예측
- `"observation:weather_forecast:current=<w>:change_in=<ticks>"`

---

### A-057. 주변 상자 내용물 기억

**파일**: `observation/scanner/ChestContentScanner.java` (신규)

**목표**:
- 열어본 상자 내용물 MemorySystem 기록
- `"observation:chest_contents:pos=<x>,<y>,<z>:items=<N>"`

---

### A-058. 지형 고도 프로파일

**파일**: `observation/scanner/TerrainProfiler.java` (신규)

**목표**:
- 이동 방향 32블록 지형 고도 프로파일 생성
- 오르막/내리막/평지 분류

**상수**:
```
static final int PROFILE_LENGTH = 32
static final int STEEP_THRESHOLD = 3
```

---

### A-059. 레드스톤 신호 감지

**파일**: `observation/scanner/RedstoneSignalDetector.java` (신규)

**목표**:
- 주변 레드스톤 활성 감지
- `"observation:redstone_active:pos=<x>,<y>,<z>:power=<N>"`

---

### A-060. 포탈 감지

**파일**: `observation/scanner/PortalDetector.java` (신규)

**목표**:
- 네더/엔드 포탈 감지
- `"observation:portal_found:type=<nether|end>:pos=<x>,<y>,<z>"`
- MemorySystem POI 등록

---

### A-061. 환경 소음 레벨

**파일**: `observation/sound/AmbientNoiseLevel.java` (신규)

**목표**:
- 주변 소리 이벤트 밀도 → 소음 레벨 (QUIET/MODERATE/LOUD)
- 소음 높으면 소리 감지 정확도 하락

**상수**:
```
static final int QUIET_THRESHOLD = 2
static final int LOUD_THRESHOLD = 8
```

---

### A-062. 공기 품질 감지 (네더)

**파일**: `observation/hazard/NetherHazardDetector.java` (신규)

**목표**:
- 네더 차원 감지 → 특수 위험 (가스트, 용암 호수, 소울샌드)
- `"observation:nether_hazard:type=<t>:severity=<s>"`

---

### A-063. 관찰 로그 시스템

**파일**: `observation/log/ObservationLogger.java` (신규)

**목표**:
- 모든 관찰 이벤트 타임스탬프 기록
- 최근 200개 유지
- `getLog(int count)` → List<ObservationLogEntry>

**상수**:
```
static final int MAX_LOG_SIZE = 200
```

---

### A-064. 관찰 필터 시스템

**파일**: `observation/filter/ObservationFilter.java` (신규)

**목표**:
- 중복/사소한 관찰 필터링
- 동일 이벤트 60틱 이내 중복 제거
- `shouldReport(String eventCode, long currentTick)` → boolean

**상수**:
```
static final int DUPLICATE_COOLDOWN_TICKS = 60
```

---

### A-065. 관찰 통계 대시보드

**파일**: `observation/stats/ObservationStats.java` (신규)

**목표**:
- 관찰 유형별 카운트/빈도 통계
- `getStats()` → Map<String, Integer>
- `getMostFrequent(int topN)` → List<String>

---

### A-066. 시야 차단 감지

**파일**: `observation/visibility/LineOfSightChecker.java` (신규)

**목표**:
- 대상까지 시야 차단 여부 확인 (블록 레이캐스트)
- `hasLineOfSight(BlockPos from, BlockPos to, ServerWorld world)` → boolean

---

### A-067. 날짜 추적 (게임 내 일수)

**파일**: `observation/scanner/GameDayTracker.java` (신규)

**목표**:
- 게임 내 경과 일수 추적
- `"observation:new_day:day=<N>"`

**상수**:
```
static final long TICKS_PER_DAY = 24000
```

---

### A-068. 적 처치 카운터

**파일**: `observation/stats/KillCounter.java` (신규)

**목표**:
- 몹 유형별 처치 수 기록
- `"observation:kill_milestone:type=<mob>:total=<N>"`

**상수**:
```
static final int MILESTONE_INTERVAL = 10
```

---

### A-069. 관찰 설정 관리자

**파일**: `observation/config/ObservationConfig.java` (신규)

**목표**:
- 관찰 시스템 전역 설정 (반경, 빈도, 활성화 여부)
- 런타임 조정 가능
- `setEnabled(String observationType, boolean enabled)`

---

### A-070. 관찰 시스템 총괄 매니저

**파일**: `observation/ObservationManager.java` (신규)

**목표**:
- 모든 관찰 하위 시스템 통합 관리
- 틱마다 활성 관찰자 순회 실행
- `tick(ServerWorld world, CompanionEntity companion)` → List<String> (status codes)
- 관찰 결과를 ObservationEventQueue에 전달

**상수**:
```
static final int TICK_BUDGET_MS = 5
```

---

## B. 태스크 오케스트레이션 (071–150)

### B-071. TaskPriority 4단계 체계

**파일**: `task/TaskPriority.java` (기존 확장)

**목표**:
- CRITICAL/HIGH/NORMAL/LOW 4단계 (이미 존재하면 검증/보완)
- 비교 로직: `compareTo()` 구현
- `isHigherThan(TaskPriority other)` → boolean

---

### B-072. CRITICAL 태스크 선점

**파일**: `task/preemption/TaskPreemptionManager.java` (기존 확장)

**목표**:
- CRITICAL 태스크 등록 시 현재 태스크 일시정지
- 선점 스택 (최대 3단계)
- `preempt(CompanionTask newTask)` → boolean

**상수**:
```
static final int MAX_PREEMPTION_DEPTH = 3
```

---

### B-073. 태스크 타임아웃 자동 FAILED

**파일**: `task/timeout/TaskTimeoutManager.java` (기존 확장)

**목표**:
- 태스크별 타임아웃 설정
- 타임아웃 초과 → 자동 FAILED + 사유 기록
- `"task:timeout:name=<t>:elapsed=<ticks>"`

**상수**:
```
static final int DEFAULT_TIMEOUT_TICKS = 6000
```

---

### B-074. 재시도 정책 (최대 3회)

**파일**: `task/retry/TaskRetryPolicy.java` (기존 확장)

**목표**:
- 실패 태스크 자동 재시도
- 재시도 간 대기 시간 증가 (백오프)
- `shouldRetry(CompanionTask task)` → boolean

**상수**:
```
static final int MAX_RETRIES = 3
static final int BASE_BACKOFF_TICKS = 40
static final float BACKOFF_MULTIPLIER = 2.0f
```

---

### B-075. 자동 재시도 로직 통합

**파일**: `task/retry/TaskRetryExecutor.java` (신규)

**목표**:
- TaskRetryPolicy와 TaskTimeoutManager 연동
- 실패 → 재시도 가능 여부 확인 → 재큐잉
- `"task:retry:name=<t>:attempt=<N>"`

---

### B-076. 태스크 히스토리 (최근 20개)

**파일**: `task/history/TaskHistory.java` (기존 확장)

**목표**:
- 완료/실패 태스크 최근 20개 기록
- 시작/종료 시간, 결과, 실패 사유 포함

**상수**:
```
static final int MAX_HISTORY_SIZE = 20
```

---

### B-077. 태스크 통계 (평균 완료 시간, 성공률)

**파일**: `task/stats/TaskStatistics.java` (신규)

**목표**:
- 태스크 유형별 평균 완료 시간, 성공률 계산
- `getAverageCompletionTime(String taskType)` → long
- `getSuccessRate(String taskType)` → float

---

### B-078. 조건부 태스크 (야간/주간)

**파일**: `task/condition/ConditionalTaskRunner.java` (신규)

**목표**:
- 시간 조건부 태스크: 야간에만/주간에만 실행
- `addCondition(CompanionTask task, TaskCondition condition)`
- 조건 미충족 → 대기 큐

**enum**:
```
enum TaskCondition { DAYTIME_ONLY, NIGHTTIME_ONLY, CLEAR_WEATHER, HAS_ITEM, HEALTH_ABOVE }
```

---

### B-079. 태스크 그룹화

**파일**: `task/group/TaskGroup.java` (신규)

**목표**:
- 관련 태스크 묶기 (건축 그룹: 자재수집→건설→검증)
- 그룹 내 순서 보장
- `"task:group_complete:name=<g>:tasks=<N>"`

---

### B-080. 실패 원인 분류

**파일**: `task/FailureReason.java` (기존 확장)

**목표**:
- enum 확장: TIMEOUT, RESOURCE_MISSING, PATH_BLOCKED, ENEMY_INTERRUPT, INVENTORY_FULL, TOOL_BROKEN, UNKNOWN
- `categorize(Exception e)` → FailureReason

---

### B-081. NBT 직렬화 완전

**파일**: `task/CompanionTask.java` (기존 확장)

**목표**:
- CompanionTask 전체 필드 NBT 저장/복원
- writeNbt / readNbt 완전 구현
- 서버 재시작 후 태스크 복원

---

### B-082. 태스크 요약 API

**파일**: `task/TaskResultSummary.java` (기존 확장)

**목표**:
- 태스크 결과 요약 생성
- `summarize(CompanionTask task)` → String (status code 형식)

---

### B-083. 태스크 취소 확장

**파일**: `task/cancel/TaskCancelHandler.java` (기존 확장)

**목표**:
- 태스크 취소 시 정리 로직 실행
- 부분 완료 상태 저장
- `"task:cancelled:name=<t>:progress=<pct>"`

---

### B-084. ETA 계산

**파일**: `task/estimation/TaskTimeEstimator.java` (기존 확장)

**목표**:
- 진행률 기반 남은 시간 예측
- `estimateRemaining(CompanionTask task)` → long (ticks)
- 이동 평균 활용

---

### B-085. 멀티 태스크 스케줄러

**파일**: `task/scheduler/MultiTaskScheduler.java` (기존 확장)

**목표**:
- 복수 태스크 우선순위 기반 스케줄링
- 라운드 로빈 + 우선순위 가중치
- `schedule(List<CompanionTask> tasks)` → CompanionTask (다음 실행할 태스크)

---

### B-086. 태스크 선점/복귀

**파일**: `task/preemption/TaskPreemptionManager.java` (기존 확장)

**목표**:
- 선점된 태스크 복귀 로직
- 복귀 시 이전 상태에서 재개
- `"task:resumed:name=<t>:from_preemption=true"`

---

### B-087. 태스크 파이프라인 (A→B→C)

**파일**: `task/pipeline/TaskPipeline.java` (기존 확장)

**목표**:
- 순차 태스크 체인 정의
- 이전 태스크 결과 → 다음 태스크 입력
- `"task:pipeline_step:step=<N>:total=<M>"`

---

### B-088. 태스크 자동 분해

**파일**: `task/decompose/TaskDecomposer.java` (기존 확장)

**목표**:
- 큰 목표 → 작은 하위 태스크 자동 분해
- 예: "집 짓기" → [자재수집, 터파기, 벽, 지붕, 문]
- `decompose(String goalDescription)` → List<CompanionTask>

---

### B-089. 태스크 인터럽트 (적 출현→일시정지)

**파일**: `task/interrupt/TaskInterruptManager.java` (기존 확장)

**목표**:
- 관찰 이벤트 기반 자동 인터럽트
- 적 감지 → 현재 태스크 PAUSED → 전투 태스크 시작
- `"task:interrupted:name=<t>:reason=<r>"`

---

### B-090. 태스크 결과 평가

**파일**: `task/evaluation/TaskResultEvaluator.java` (기존 확장)

**목표**:
- 태스크 결과 품질 평가 (0~100점)
- 시간 효율, 자원 효율, 완성도 종합
- `evaluate(CompanionTask task)` → TaskScore

---

### B-091. 태스크 롤백

**파일**: `task/rollback/TaskRollbackManager.java` (기존 확장)

**목표**:
- 반쯤 완료된 태스크 정리
- 건축 롤백: 설치한 블록 제거
- `"task:rollback:name=<t>:blocks_removed=<N>"`

---

### B-092. 태스크 시뮬레이션

**파일**: `task/simulation/TaskSimulator.java` (기존 확장)

**목표**:
- 실행 전 태스크 성공 가능성 예측
- 자원/시간/위험 체크
- `simulate(CompanionTask task)` → SimulationResult

---

### B-093. 태스크 보고서

**파일**: `task/report/TaskReportGenerator.java` (기존 확장)

**목표**:
- 일일/세션 태스크 보고서 생성
- 완료/실패/취소 카운트, 효율 분석
- `"task:daily_report:completed=<N>:failed=<M>:efficiency=<pct>"`

---

### B-094. 태스크 템플릿

**파일**: `task/template/TaskTemplateRegistry.java` (기존 확장)

**목표**:
- 자주 사용하는 태스크 패턴 템플릿 등록
- `createFromTemplate(String templateId, Map<String, Object> params)` → CompanionTask

---

### B-095. 장기 목표 시스템 (GoalTracker)

**파일**: `task/goal/GoalTracker.java` (기존 확장)

**목표**:
- 장기 목표 등록/추적 (에메랄드 100개 모으기 등)
- 목표별 진행률 계산
- `"task:goal_progress:name=<g>:progress=<pct>"`

---

### B-096. 목표 진행률 추적

**파일**: `task/goal/GoalReporter.java` (기존 확장)

**목표**:
- 주기적 목표 진행 상황 보고
- 진행률 변화 감지 시에만 보고

**상수**:
```
static final float PROGRESS_CHANGE_THRESHOLD = 0.05f
static final int GOAL_REPORT_INTERVAL = 1200
```

---

### B-097. 목표 완료 보상

**파일**: `task/goal/GoalCelebration.java` (기존 확장)

**목표**:
- 목표 완료 시 축하 이벤트
- 감정 EXCITED 전이, 파티클
- `"task:goal_complete:name=<g>:celebration=true"`

---

### B-098. 목표 실패 대안

**파일**: `task/goal/GoalFallbackStrategy.java` (신규)

**목표**:
- 목표 달성 불가 판단 시 대안 제시
- `suggestAlternative(LongTermGoal failedGoal)` → Optional<LongTermGoal>

---

### B-099. 플레이어 명령 목표 설정

**파일**: `task/goal/PlayerGoalCommand.java` (신규)

**목표**:
- 플레이어 대화에서 목표 추출 → GoalTracker 등록
- `"task:goal_set:name=<g>:target=<t>"`

---

### B-100. 자동 목표 생성

**파일**: `task/goal/AutoGoalGenerator.java` (기존 확장)

**목표**:
- 환경/상황 기반 자동 목표 생성
- 식량 부족 → "식량 확보" 목표
- `generateGoals(ObservationManager observations)` → List<LongTermGoal>

---

### B-101. 태스크 의존성 그래프 확장

**파일**: `task/dependency/TaskDependencyGraph.java` (기존 확장)

**목표**:
- DAG 기반 의존성 관리
- 순환 의존성 감지 및 거부
- `addDependency(String taskId, String dependsOn)` → boolean

---

### B-102. 병렬 태스크 실행 확장

**파일**: `task/parallel/ParallelTaskExecutor.java` (기존 확장)

**목표**:
- 독립 태스크 병렬 실행
- 최대 동시 실행 수 제한
- `"task:parallel_complete:batch=<N>:success=<S>:failed=<F>"`

**상수**:
```
static final int MAX_PARALLEL_TASKS = 3
```

---

### B-103. 태스크 위임 시스템

**파일**: `task/delegate/TaskDelegator.java` (기존 확장)

**목표**:
- 멀티 동반자 환경에서 태스크 위임
- 능력 기반 최적 동반자 선택

---

### B-104. 태스크 난이도 조정

**파일**: `task/difficulty/TaskDifficultyAdjuster.java` (기존 확장)

**목표**:
- 연속 실패 → 난이도 하향 (목표 수량 감소 등)
- 연속 성공 → 난이도 상향

**상수**:
```
static final int CONSECUTIVE_FAIL_THRESHOLD = 3
static final float DIFFICULTY_STEP = 0.2f
```

---

### B-105. 태스크 실행 모니터

**파일**: `task/monitoring/TaskExecutionMonitor.java` (기존 확장)

**목표**:
- 태스크 실행 중 이상 감지 (진행률 정체, 무한루프)
- `"task:stuck_detected:name=<t>:no_progress_ticks=<N>"`

**상수**:
```
static final int STUCK_THRESHOLD_TICKS = 200
```

---

### B-106. 태스크 우선순위 큐

**파일**: `task/queue/TaskPriorityQueue.java` (기존 확장)

**목표**:
- 우선순위 기반 태스크 큐
- 동적 우선순위 변경 지원
- `reprioritize(String taskId, TaskPriority newPriority)`

---

### B-107. 태스크 배치 스케줄러

**파일**: `task/scheduler/TaskBatchScheduler.java` (기존 확장)

**목표**:
- 유사 태스크 배치 처리 (여러 블록 채굴 → 일괄)
- `batch(List<CompanionTask> similar)` → CompanionTask

---

### B-108. 태스크 SLA 추적

**파일**: `task/sla/TaskSlaTracker.java` (기존 확장)

**목표**:
- 태스크 완료 목표 시간(SLA) 설정 및 추적
- SLA 위반 → 경보
- `"task:sla_violation:name=<t>:expected=<E>:actual=<A>"`

---

### B-109. 태스크 디버거

**파일**: `task/debug/TaskDebugger.java` (기존 확장)

**목표**:
- 태스크 실행 디버그 로그
- 각 단계별 상태 스냅샷
- `dumpState(CompanionTask task)` → String

---

### B-110. 태스크 비용 추정

**파일**: `task/TaskCostEstimator.java` (기존 확장)

**목표**:
- 태스크 실행에 필요한 자원/시간 추정
- `estimateCost(CompanionTask task)` → TaskCost

---

### B-111. 태스크 협상 시스템

**파일**: `task/negotiation/TaskNegotiator.java` (기존 확장)

**목표**:
- 플레이어 요청 vs 현재 상황 협상
- 자원 부족 시 대안 제안
- `"task:negotiate:original=<t>:suggested=<alt>"`

---

### B-112. 태스크 최적화 리팩터러

**파일**: `task/optimization/TaskRefactorer.java` (기존 확장)

**목표**:
- 태스크 실행 순서 최적화 (이동 최소화)
- `optimize(List<CompanionTask> tasks)` → List<CompanionTask>

---

### B-113. 태스크 분배 시스템

**파일**: `task/distributed/TaskDistributor.java` (기존 확장)

**목표**:
- 태스크 부하 분산
- 동시 실행 가능 태스크 식별
- `distribute(List<CompanionTask> tasks)` → Map<String, List<CompanionTask>>

---

### B-114. 태스크 진행 보고자

**파일**: `task/progress/TaskProgressReporter.java` (기존 확장)

**목표**:
- 주기적 진행률 보고
- `"task:progress:name=<t>:pct=<N>:eta=<ticks>"`

**상수**:
```
static final int PROGRESS_REPORT_INTERVAL = 100
static final float PROGRESS_CHANGE_MIN = 0.05f
```

---

### B-115. 태스크 실행 로그

**파일**: `task/TaskExecutionLog.java` (기존 확장)

**목표**:
- 태스크 실행 이벤트 상세 로그
- 시작/일시정지/재개/완료/실패 이벤트
- `log(String taskId, String event, String detail)`

---

### B-116. 태스크 상태 머신

**파일**: `task/TaskStatus.java` (기존 확장)

**목표**:
- 상태 전이 검증 (PENDING→RUNNING→COMPLETED, RUNNING→PAUSED→RUNNING 등)
- 잘못된 전이 거부
- `canTransition(TaskStatus from, TaskStatus to)` → boolean

---

### B-117. 태스크 큐 관리자

**파일**: `task/CompanionTaskQueue.java` (기존 확장)

**목표**:
- 대기 큐 관리 (최대 크기, 오래된 태스크 제거)
- `"task:queue_overflow:dropped=<t>"`

**상수**:
```
static final int MAX_QUEUE_SIZE = 20
static final int TASK_EXPIRY_TICKS = 12000
```

---

### B-118. 태스크 의존성 해결

**파일**: `task/dependency/TaskDependencyResolver.java` (신규)

**목표**:
- 의존성 그래프에서 실행 가능 태스크 추출
- 토폴로지 정렬
- `getExecutable(TaskDependencyGraph graph)` → List<CompanionTask>

---

### B-119. 태스크 결과 캐시

**파일**: `task/cache/TaskResultCache.java` (신규)

**목표**:
- 동일 태스크 결과 캐시 (같은 위치 블록 탐색 등)
- TTL 기반 만료

**상수**:
```
static final int CACHE_MAX_SIZE = 50
static final int CACHE_TTL_TICKS = 2400
```

---

### B-120. 태스크 이벤트 버스

**파일**: `task/event/TaskEventBus.java` (신규)

**목표**:
- 태스크 이벤트 발행/구독 시스템
- 관찰/학습 시스템이 태스크 이벤트 수신
- `subscribe(String eventType, TaskEventListener listener)`
- `publish(String eventType, TaskEvent event)`

---

### B-121. 태스크 체크포인트

**파일**: `task/checkpoint/TaskCheckpoint.java` (신규)

**목표**:
- 장기 태스크 중간 체크포인트 저장
- 실패 시 마지막 체크포인트에서 재개
- `"task:checkpoint:name=<t>:step=<N>"`

**상수**:
```
static final int CHECKPOINT_INTERVAL = 50
```

---

### B-122. 태스크 우선순위 에이징

**파일**: `task/queue/TaskAgingPolicy.java` (신규)

**목표**:
- 오래 대기한 태스크 우선순위 자동 상승
- 기아 방지

**상수**:
```
static final int AGING_INTERVAL_TICKS = 600
static final int MAX_AGE_PROMOTIONS = 2
```

---

### B-123. 태스크 자원 예약

**파일**: `task/resource/TaskResourceReserver.java` (신규)

**목표**:
- 태스크 실행 전 필요 자원 예약
- 자원 충돌 방지

---

### B-124. 태스크 취소 전파

**파일**: `task/cancel/TaskCancelPropagator.java` (신규)

**목표**:
- 부모 태스크 취소 → 자식 태스크 연쇄 취소
- `propagateCancel(String parentTaskId)`

---

### B-125. 태스크 완료 콜백

**파일**: `task/callback/TaskCompletionCallback.java` (신규)

**목표**:
- 태스크 완료 시 콜백 등록/실행
- `onComplete(String taskId, Runnable callback)`

---

### B-126. 태스크 메트릭 수집

**파일**: `task/metrics/TaskMetrics.java` (신규)

**목표**:
- 태스크 실행 메트릭: 실행 시간, 자원 소비, 이동 거리
- `recordMetric(String taskId, String metric, double value)`

---

### B-127. 태스크 건강도 체크

**파일**: `task/health/TaskHealthChecker.java` (신규)

**목표**:
- 태스크 시스템 전체 건강도 진단
- 큐 크기, 실패율, 평균 대기 시간 등

---

### B-128. 태스크 알림 시스템

**파일**: `task/notification/TaskNotifier.java` (신규)

**목표**:
- 중요 태스크 이벤트 플레이어에게 알림
- CRITICAL 완료/실패, 목표 달성 등
- status code 기반 setLastWorkCycleSummary 활용

---

### B-129. 태스크 락 매니저

**파일**: `task/lock/TaskLockManager.java` (신규)

**목표**:
- 동일 자원 접근 태스크 직렬화
- `acquireLock(String resource, String taskId)` → boolean
- `releaseLock(String resource, String taskId)`

---

### B-130. 태스크 타임라인 뷰

**파일**: `task/timeline/TaskTimeline.java` (신규)

**목표**:
- 태스크 실행 타임라인 기록 (간트 차트 형태)
- `getTimeline(int lastTicks)` → List<TimelineEntry>

---

### B-131 ~ B-140. 태스크 유형별 전문 핸들러

**파일**: 각각 신규

- B-131. `task/handler/MiningTaskHandler.java` — 채굴 태스크 전문 처리
- B-132. `task/handler/BuildTaskHandler.java` — 건축 태스크 전문 처리
- B-133. `task/handler/CombatTaskHandler.java` — 전투 태스크 전문 처리
- B-134. `task/handler/GatherTaskHandler.java` — 수집 태스크 전문 처리
- B-135. `task/handler/FarmTaskHandler.java` — 농사 태스크 전문 처리
- B-136. `task/handler/TradeTaskHandler.java` — 거래 태스크 전문 처리
- B-137. `task/handler/ExploreTaskHandler.java` — 탐험 태스크 전문 처리
- B-138. `task/handler/CraftTaskHandler.java` — 제작 태스크 전문 처리
- B-139. `task/handler/DefendTaskHandler.java` — 방어 태스크 전문 처리
- B-140. `task/handler/TransportTaskHandler.java` — 운송 태스크 전문 처리

**각 핸들러 공통 인터페이스**:
```
interface TaskHandler {
    boolean canHandle(CompanionTask task);
    void execute(CompanionTask task, CompanionEntity companion);
    float estimateTime(CompanionTask task);
    List<String> getRequiredResources(CompanionTask task);
}
```

---

### B-141. 태스크 핸들러 레지스트리

**파일**: `task/handler/TaskHandlerRegistry.java` (신규)

**목표**:
- TaskHandler 등록/조회
- 태스크 유형에 맞는 핸들러 자동 매칭
- `getHandler(CompanionTask task)` → Optional<TaskHandler>

---

### B-142. 태스크 실행 컨텍스트

**파일**: `task/context/TaskExecutionContext.java` (신규)

**목표**:
- 태스크 실행에 필요한 컨텍스트 정보 묶음
- world, companion, inventory, observations 등

---

### B-143. 태스크 결과 집계

**파일**: `task/aggregate/TaskResultAggregator.java` (신규)

**목표**:
- 다수 태스크 결과 집계
- `aggregate(List<TaskScore> scores)` → AggregateResult

---

### B-144. 태스크 버전 관리

**파일**: `task/version/TaskVersionTracker.java` (신규)

**목표**:
- 태스크 정의 버전 추적
- 호환성 검사

---

### B-145. 태스크 태그 시스템

**파일**: `task/tag/TaskTagManager.java` (신규)

**목표**:
- 태스크에 태그 부여 (mining, urgent, player-requested 등)
- 태그 기반 필터링/검색
- `getByTag(String tag)` → List<CompanionTask>

---

### B-146. 태스크 반복 스케줄러

**파일**: `task/scheduler/TaskRepeatScheduler.java` (신규)

**목표**:
- 반복 태스크 스케줄링 (매일 수확, 매 시간 순찰 등)
- `scheduleRepeat(CompanionTask task, int intervalTicks)`

---

### B-147. 태스크 우선순위 규칙 엔진

**파일**: `task/priority/PriorityRuleEngine.java` (신규)

**목표**:
- 상황 기반 우선순위 자동 결정 규칙
- 야간+전투 → CRITICAL, 주간+농사 → NORMAL

---

### B-148. 태스크 실행 이력 분석

**파일**: `task/analysis/TaskExecutionAnalyzer.java` (신규)

**목표**:
- 이력 기반 실행 패턴 분석
- 병목 지점 식별
- `analyzeBottleneck(List<TaskExecutionLog> logs)` → String

---

### B-149. 태스크 대기열 시각화 데이터

**파일**: `task/visualization/TaskQueueSnapshot.java` (신규)

**목표**:
- 현재 큐 상태 스냅샷 생성
- `snapshot()` → TaskQueueSnapshot (큐 크기, 우선순위 분포 등)

---

### B-150. 태스크 시스템 총괄 매니저

**파일**: `task/TaskSystemManager.java` (신규)

**목표**:
- 모든 태스크 하위 시스템 통합 관리
- 틱마다 스케줄러/모니터/이벤트 순회
- `tick(CompanionEntity companion)` → List<String> (status codes)

---

## C. ContextResolver 고도화 (151–200)

### C-151. 방향 표현 8방위

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- 8방위 방향 해석: 북/남/동/서/북동/북서/남동/남서
- `resolveDirection(String directionText)` → Optional<Direction8>
- `"north"/"south"/"east"/"west"/"northeast"/"northwest"/"southeast"/"southwest"`

**enum**:
```
enum Direction8 { NORTH, SOUTH, EAST, WEST, NORTHEAST, NORTHWEST, SOUTHEAST, SOUTHWEST }
```

---

### C-152. 거리 표현 해석

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "10블록 앞", "5칸 왼쪽" 등 거리 표현 파싱
- `resolveDistance(String text)` → Optional<Integer>

---

### C-153. 상대 위치 해석

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "뒤에", "옆에", "앞에" → 플레이어 시선 기준 상대 좌표
- `resolveRelativePosition(String text, BlockPos playerPos, float playerYaw)` → Optional<BlockPos>

---

### C-154. 복수 위치 해석

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "여기랑 저기", "이쪽이랑 저쪽" → 복수 위치 리스트
- `resolveMultiplePositions(String text)` → List<BlockPos>

---

### C-155. 고도 표현 해석

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "위에서 5번째", "3층" → y좌표 변환
- `resolveAltitude(String text, BlockPos reference)` → Optional<BlockPos>

---

### C-156. 건물 참조 해석

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "저 집 앞에", "탑 옆에" → MemorySystem POI 참조
- `resolveBuildingReference(String text, MemorySystem memory)` → Optional<BlockPos>

---

### C-157. 엔티티 위치 참조

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "소 있는 곳", "좀비 나온 데" → 엔티티 위치 조회
- `resolveEntityLocation(String text, ServerWorld world, BlockPos center)` → Optional<BlockPos>

---

### C-158. 최근 방문 가중치

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- 위치 불명확 시 최근 방문 위치에 가중치
- `getRecentLocationWeight(BlockPos pos)` → float

---

### C-159. 위치 불명확 시 status code 반환

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- 위치 해석 실패 시 `"context:location_ambiguous:candidates=<N>"`
- 다수 후보가 있으면 가장 가까운 것 선택

---

### C-160. 이전 대화 위치 참조

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "아까 그곳", "전에 말한 데" → 대화 이력에서 위치 추출
- `resolvePreviousReference(String text, List<String> conversationHistory)` → Optional<BlockPos>

---

### C-161. 복합 문장 파싱

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "나무 베고 집 지어" → 2개 태스크 추출
- `parseCompoundSentence(String text)` → List<String>

---

### C-162. 접속사 분리

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "그리고", "그다음", "하고" 등 접속사 기반 분리
- `splitByConjunction(String text)` → List<String>

**상수**:
```
static final Set<String> CONJUNCTIONS = Set.of("그리고", "그다음", "하고", "그리고나서", "다음에")
```

---

### C-163. 조건문 파싱

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "밤이면 집에 가고 낮이면 농사해" → 조건부 태스크
- `parseConditional(String text)` → Optional<ConditionalIntent>

---

### C-164. 비유 표현 근사 이해

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "한 짐", "좀", "많이" → 수량 근사치 매핑
- `approximateQuantity(String expression)` → int

**상수**:
```
static final Map<String, Integer> QUANTITY_APPROXIMATIONS (한짐=32, 좀=5, 많이=16, 조금=3 등)
```

---

### C-165. 감정 표현 인식

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "무서워", "심심해", "배고파" → 감정/상태 인식
- `detectEmotion(String text)` → Optional<String>

---

### C-166. 암묵적 의도 추론

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "배고파" → 식량 수집 의도, "어두워" → 횃불 설치 의도
- `inferImplicitIntent(String text)` → Optional<String>

---

### C-167. 환경 컨텍스트 자동 주입

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- 대화 시 현재 환경 정보 자동 주입 (시간/날씨/위치)
- `injectEnvironmentContext(String text, ServerWorld world, BlockPos pos)` → String

---

### C-168. 플레이어 습관 기반 추론

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- 이전 명령 패턴 학습 → 불명확 명령 해석
- "또 해줘" → 이전 명령 반복
- `resolveHabitualCommand(String text, List<String> commandHistory)` → Optional<String>

---

### C-169. 시간 표현 해석

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "아침에", "밤에", "해질녘" → 게임 시간 범위
- `resolveTimeExpression(String text)` → Optional<long[]>

---

### C-170. 아이템 별칭 해석

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "다이아", "다이아몬드", "금강석" → "diamond"
- RegistryLexicon의 기존 매핑 활용 (추가 금지)

---

### C-171. 수량 범위 해석

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "3~5개", "5개 이상", "최대한" → 수량 범위
- `resolveQuantityRange(String text)` → int[] {min, max}

---

### C-172. 우선순위 표현 해석

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "급해", "나중에", "빨리" → TaskPriority 매핑
- `resolvePriority(String text)` → Optional<TaskPriority>

---

### C-173. 부정 표현 해석

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "하지 마", "그만", "멈춰" → 취소 의도
- `isNegation(String text)` → boolean

---

### C-174. 재확인 표현 해석

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "맞아", "응", "그래" → 확인
- "아니", "아닌데" → 부정
- `resolveConfirmation(String text)` → Optional<Boolean>

---

### C-175. 장소 타입 해석

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "광산", "밭", "집" → POI 타입 매핑
- `resolveLocationType(String text)` → Optional<String>

---

### C-176. 동사 기반 인텐트 보조

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "캐", "짓", "심", "잡" → 동작 유형 힌트
- `resolveVerbHint(String text)` → Optional<String>

---

### C-177. 목적어 추출

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "철광석을 캐줘" → 목적어 "철광석"
- `extractObject(String text)` → Optional<String>

---

### C-178. 대상 지시 해석

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "저거", "이거", "그거" → 가장 가까운/시선 방향 대상
- `resolveDeicticReference(String text, BlockPos playerPos, float playerYaw)` → Optional<BlockPos>

---

### C-179. 반복 명령 해석

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "계속 해", "반복해" → 현재/이전 태스크 반복
- `resolveRepeatCommand(String text)` → boolean

---

### C-180. 수정 명령 해석

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "아니 10개 말고 5개" → 이전 명령 수정
- `resolveCorrection(String text, String previousCommand)` → Optional<String>

---

### C-181 ~ C-190. 문맥 추론 패턴 (각각 신규 메서드)

**파일**: `dialogue/ContextResolver.java` (기존 확장)

- C-181. 날씨 문맥 ("비 오니까 들어가자" → 귀환)
- C-182. 시간 문맥 ("어두워지니까" → 야간 대비)
- C-183. 전투 문맥 ("위험해" → 전투 모드)
- C-184. 자원 문맥 ("부족해" → 수집)
- C-185. 건축 문맥 ("여기에" → 현재 위치 건축)
- C-186. 탐험 문맥 ("저쪽에 뭐가 있지" → 탐색)
- C-187. 거래 문맥 ("팔아" / "사" → 거래)
- C-188. 식량 문맥 ("배고파" → 식량 조달)
- C-189. 장비 문맥 ("약해" → 장비 업그레이드)
- C-190. 동물 문맥 ("기르자" → 동물 사육)

각 메서드: `resolveXxxContext(String text)` → Optional<String>

---

### C-191. 복합 슬롯 추출

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "돌로 5x5 집 지어줘" → material=stone, size=5x5, type=house
- `extractMultipleSlots(String text)` → Map<String, String>

---

### C-192. 대화 맥락 유지

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- 이전 대화 3개까지 맥락 유지
- "더 해줘" → 이전 대화의 대상 재활용

**상수**:
```
static final int CONTEXT_HISTORY_SIZE = 3
```

---

### C-193. 비명시적 대상 해석

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- 주변 가장 가까운 관련 엔티티/블록 자동 선택
- 명시적 대상 없을 때 fallback

---

### C-194. 방향+거리 합성

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "북쪽으로 10블록" → BlockPos 변환
- `combineDirectionAndDistance(Direction8 dir, int distance, BlockPos origin)` → BlockPos

---

### C-195. 상대적 시간 해석

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "좀 있다가", "나중에", "바로" → 딜레이 틱 변환
- `resolveRelativeTime(String text)` → int (delay ticks)

---

### C-196. 감탄사 무시

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "와", "오", "헐" 등 감탄사 필터링
- `stripExclamations(String text)` → String

---

### C-197. 존칭/반말 감지

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- 플레이어 어투 감지 → 관계 시스템에 힌트 제공
- `detectFormalityLevel(String text)` → int (0=반말, 1=존칭)

---

### C-198. 멀티턴 태스크 조합

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- 여러 대화에 걸친 태스크 조합
- "나무 베줘" → "그걸로 집 지어" → 파이프라인 생성

---

### C-199. 긴급도 감지

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- "빨리!", "위험해!", "도와줘!" → 긴급 플래그
- `detectUrgency(String text)` → boolean

---

### C-200. ContextResolver 통합 파이프라인

**파일**: `dialogue/ContextResolver.java` (기존 확장)

**목표**:
- 위 모든 해석기를 순차 적용하는 통합 파이프라인
- `resolveAll(String text, ServerWorld world, BlockPos playerPos, float playerYaw, MemorySystem memory)` → ResolvedContext

---

## D. 건물 완성도 검증 (201–250)

### D-201. 완성도 점수 0-100

**파일**: `build/BuildController.java` (기존 확장) 또는 `build/validation/BuildCompletenessScorer.java` (신규)

**목표**:
- 건물 완성도 종합 점수 계산
- 조명/출입구/지붕/내부공간/창문/재료 각 항목 가중 평균
- `calculateScore(BuildValidationResult result)` → int

**상수**:
```
static final float WEIGHT_LIGHTING = 0.15f
static final float WEIGHT_ENTRANCE = 0.2f
static final float WEIGHT_ROOF = 0.2f
static final float WEIGHT_INTERIOR = 0.15f
static final float WEIGHT_WINDOW = 0.1f
static final float WEIGHT_MATERIAL = 0.2f
```

---

### D-202. 조명 검사 (밝기 > 7)

**파일**: `build/validation/LightingValidator.java` (신규)

**목표**:
- 건물 내부 블록별 조명 레벨 검사
- 밝기 ≤ 7인 블록 비율 계산
- `"build:validation:lighting:dark_pct=<N>:pass=<bool>"`

**상수**:
```
static final int MIN_LIGHT_LEVEL = 7
static final float MAX_DARK_RATIO = 0.2f
```

---

### D-203. 출입구 검사

**파일**: `build/validation/EntranceValidator.java` (신규)

**목표**:
- Door 블록 존재 확인
- 출입구 접근 가능 여부 (앞에 장애물 없음)
- `"build:validation:entrance:doors=<N>:accessible=<bool>"`

---

### D-204. 지붕 검사

**파일**: `build/validation/RoofValidator.java` (신규)

**목표**:
- 건물 최상층 위에 빈칸(하늘) 노출 여부 검사
- `"build:validation:roof:coverage=<pct>:pass=<bool>"`

**상수**:
```
static final float MIN_ROOF_COVERAGE = 0.9f
```

---

### D-205. 내부 공간 검사

**파일**: `build/validation/InteriorSpaceValidator.java` (신규)

**목표**:
- 내부 빈 공간 최소 2x2x2 확인
- `"build:validation:interior:volume=<N>:pass=<bool>"`

**상수**:
```
static final int MIN_INTERIOR_WIDTH = 2
static final int MIN_INTERIOR_HEIGHT = 2
static final int MIN_INTERIOR_DEPTH = 2
```

---

### D-206. 창문 검사

**파일**: `build/validation/WindowValidator.java` (신규)

**목표**:
- glass_pane 또는 glass 블록 존재 확인
- `"build:validation:windows:count=<N>:pass=<bool>"`

**상수**:
```
static final int MIN_WINDOWS = 1
```

---

### D-207. 재료 일관성 검사

**파일**: `build/validation/MaterialConsistencyValidator.java` (신규)

**목표**:
- 벽/바닥/지붕 각각의 주재료 비율 검사
- 주재료 비율 < 60% → 비일관
- `"build:validation:material:consistency=<pct>:pass=<bool>"`

**상수**:
```
static final float MIN_MATERIAL_CONSISTENCY = 0.6f
```

---

### D-208. 종합 보고서

**파일**: `build/validation/BuildValidationReport.java` (신규)

**목표**:
- 모든 검증 결과 종합 보고서 생성
- `"build:validation:report:score=<N>:issues=<M>"`

---

### D-209. 미완성 감지 → 수리 태스크 생성

**파일**: `build/validation/BuildRepairTaskGenerator.java` (신규)

**목표**:
- 완성도 < 70 → 자동 수리 태스크 생성
- 누락 블록 리스트 → 수리 블루프린트

**상수**:
```
static final int REPAIR_THRESHOLD_SCORE = 70
```

---

### D-210. 건물 업그레이드 (나무→돌)

**파일**: `build/BuildUpgradeController.java` (기존 확장)

**목표**:
- 재료 업그레이드 계획 생성
- 우선순위: 바닥→벽→지붕
- `"build:upgrade:from=<old>:to=<new>:blocks=<N>"`

---

### D-211. 건물 확장 (방 추가)

**파일**: `build/expansion/BuildExpansionPlanner.java` (신규)

**목표**:
- 기존 건물에 방 추가 계획
- 확장 가능 방향 분석
- `"build:expansion:direction=<dir>:size=<WxD>"`

---

### D-212. 건물 주변 정리

**파일**: `build/BuildCleanupController.java` (기존 확장)

**목표**:
- 건물 주변 잡풀/나무/블록 정리
- 정리 반경 설정

**상수**:
```
static final int CLEANUP_RADIUS = 5
```

---

### D-213. 건물 내부 가구 배치

**파일**: `build/interior/FurniturePlacer.java` (신규)

**목표**:
- 침대, 작업대, 화로, 상자 자동 배치
- 공간 크기에 따른 가구 선택
- `"build:furniture:placed=<N>:items=<list>"`

---

### D-214. 건물 외부 장식

**파일**: `build/exterior/ExteriorDecorator.java` (신규)

**목표**:
- 꽃, 울타리, 경로 블록 등 외부 장식
- `"build:decoration:type=<t>:count=<N>"`

---

### D-215. 건물 카탈로그

**파일**: `build/catalog/BuildCatalog.java` (신규)

**목표**:
- 건축한 건물 목록 관리
- 위치, 유형, 완성도, 건축 시간 기록
- `register(BlockPos pos, String type, int score)`

**상수**:
```
static final int MAX_CATALOG_SIZE = 50
```

---

### D-216. 건물 평가 피드백

**파일**: `build/validation/BuildFeedbackGenerator.java` (신규)

**목표**:
- 완성도 점수별 status code 피드백
- 90+ → "build:feedback:excellent", 70+ → "build:feedback:good", <70 → "build:feedback:needs_work"

---

### D-217. 건물 스타일 일관성

**파일**: `build/validation/BuildStyleChecker.java` (신규)

**목표**:
- 같은 마을 내 건물 스타일 일관성 검사
- MaterialPalette 비교
- `"build:style:match=<pct>"`

---

### D-218. 건물 보안 (조명+울타리)

**파일**: `build/security/BuildSecurityChecker.java` (신규)

**목표**:
- 조명 충분 + 울타리 존재 → 보안 점수
- `"build:security:score=<N>:lighting=<bool>:fenced=<bool>"`

---

### D-219. 건물 미관 평가

**파일**: `build/validation/BuildAestheticScorer.java` (신규)

**목표**:
- 대칭성, 색상 조화, 장식 요소 기반 미관 점수
- `"build:aesthetic:score=<N>"`

---

### D-220. 건물 구조 안전성

**파일**: `build/validation/BuildStructuralSafety.java` (신규)

**목표**:
- 허공 블록(지지대 없음) 감지
- `"build:safety:floating_blocks=<N>:pass=<bool>"`

---

### D-221. 건물 방수 검사

**파일**: `build/validation/WaterproofValidator.java` (신규)

**목표**:
- 벽/지붕 틈 → 비 들어올 수 있는 위치 감지
- `"build:waterproof:gaps=<N>:pass=<bool>"`

---

### D-222. 건물 내부 동선 검사

**파일**: `build/validation/InteriorPathValidator.java` (신규)

**목표**:
- 입구→내부 모든 가구 접근 가능 여부
- `"build:pathfinding:accessible=<pct>"`

---

### D-223. 건물 층 수 계산

**파일**: `build/validation/FloorCounter.java` (신규)

**목표**:
- 건물 층 수 자동 계산
- `countFloors(BlockPos min, BlockPos max, ServerWorld world)` → int

---

### D-224. 건물 면적 계산

**파일**: `build/validation/AreaCalculator.java` (신규)

**목표**:
- 건물 바닥 면적 계산
- `calculateArea(BlockPos min, BlockPos max)` → int

---

### D-225. 건물 블록 카운트

**파일**: `build/validation/BlockCounter.java` (신규)

**목표**:
- 건물에 사용된 블록 유형별 개수
- `countBlocks(BlockPos min, BlockPos max, ServerWorld world)` → Map<String, Integer>

---

### D-226. 건물 자원 비용 계산

**파일**: `build/validation/BuildCostCalculator.java` (신규)

**목표**:
- 건물 건축에 소모된/필요한 총 자원 계산
- `"build:cost:total_blocks=<N>:unique_types=<M>"`

---

### D-227. 건물 비교 시스템

**파일**: `build/validation/BuildComparator.java` (신규)

**목표**:
- 두 건물 비교 (크기, 재료, 완성도)
- `compare(BuildValidationReport a, BuildValidationReport b)` → ComparisonResult

---

### D-228. 건물 히트맵 (조명)

**파일**: `build/validation/LightHeatmap.java` (신규)

**목표**:
- 건물 내부 조명 레벨 2D 맵 생성
- 어두운 지점 좌표 리스트 반환

---

### D-229. 건물 추천 개선사항

**파일**: `build/validation/BuildImprovementSuggester.java` (신규)

**목표**:
- 검증 결과 기반 개선 제안 리스트
- `suggest(BuildValidationReport report)` → List<String> (status codes)

---

### D-230. 건물 등급 시스템

**파일**: `build/validation/BuildGradeSystem.java` (신규)

**목표**:
- 완성도 점수 → 등급 (S/A/B/C/D/F)
- `getGrade(int score)` → char

**상수**:
```
static final int GRADE_S = 95
static final int GRADE_A = 85
static final int GRADE_B = 75
static final int GRADE_C = 60
static final int GRADE_D = 40
```

---

### D-231. 건물 몹 스폰 위험

**파일**: `build/validation/MobSpawnRiskChecker.java` (신규)

**목표**:
- 건물 내부/상부 몹 스폰 가능 블록 감지
- `"build:mob_risk:spawnable_blocks=<N>:pass=<bool>"`

---

### D-232. 건물 화재 위험

**파일**: `build/validation/FireRiskChecker.java` (신규)

**목표**:
- 가연성 블록 + 용암/화염 근접 여부 검사
- `"build:fire_risk:level=<level>"`

---

### D-233. 건물 폭발 내성

**파일**: `build/validation/BlastResistanceChecker.java` (신규)

**목표**:
- 벽 재료 폭발 내성 평균 계산
- `"build:blast_resistance:avg=<N>"`

---

### D-234. 건물 침수 위험

**파일**: `build/validation/FloodRiskChecker.java` (신규)

**목표**:
- 건물 주변 물 블록 높이 vs 건물 바닥 높이
- `"build:flood_risk:level=<level>"`

---

### D-235. 건물 접근성 검사

**파일**: `build/validation/AccessibilityChecker.java` (신규)

**목표**:
- 외부에서 건물까지 도보 접근 가능 여부
- `"build:accessibility:reachable=<bool>"`

---

### D-236. 건물 주변 지형 분석

**파일**: `build/validation/TerrainAnalyzer.java` (신규)

**목표**:
- 건물 주변 평탄도/경사도 분석
- `"build:terrain:flatness=<pct>"`

---

### D-237. 건물 역사 추적

**파일**: `build/catalog/BuildHistory.java` (신규)

**목표**:
- 건물 수정 이력 (건축/수리/업그레이드/확장)
- `addEntry(BlockPos buildingPos, String event)`

---

### D-238. 건물 자동 명명

**파일**: `build/catalog/BuildNamer.java` (신규)

**목표**:
- 건물 유형+크기+위치 기반 자동 이름 생성
- `generateName(String type, int floors, BlockPos pos)` → String

---

### D-239. 건물 유지보수 스케줄

**파일**: `build/maintenance/BuildMaintenanceScheduler.java` (신규)

**목표**:
- 주기적 건물 검증 스케줄
- 완성도 하락 감지 → 수리 태스크

**상수**:
```
static final int MAINTENANCE_CHECK_INTERVAL = 24000
```

---

### D-240. 건물 템플릿 저장

**파일**: `build/catalog/BuildTemplateSaver.java` (신규)

**목표**:
- 건축 완료된 건물 → 템플릿 저장 (블록 배치 패턴)
- `saveTemplate(BlockPos min, BlockPos max, ServerWorld world)` → BuildTemplate

---

### D-241. 건물 템플릿 복원

**파일**: `build/catalog/BuildTemplateLoader.java` (신규)

**목표**:
- 저장된 템플릿 → 새 위치에 건축 계획 생성
- `loadTemplate(String templateId, BlockPos newPos)` → List<BlockPlacement>

---

### D-242. 건물 연결 통로

**파일**: `build/expansion/CorridorPlanner.java` (신규)

**목표**:
- 두 건물 사이 통로 계획
- `planCorridor(BlockPos building1, BlockPos building2)` → List<BlockPlacement>

---

### D-243. 건물 방어 시설

**파일**: `build/security/DefenseStructurePlanner.java` (신규)

**목표**:
- 벽/울타리/참호 등 방어 구조물 계획
- `"build:defense:type=<t>:perimeter=<N>"`

---

### D-244. 건물 에너지 효율 (화로 배치)

**파일**: `build/interior/FurnaceOptimizer.java` (신규)

**목표**:
- 화로 최적 배치 위치 계산
- 접근성 + 연료 저장 근접

---

### D-245. 건물 저장소 최적화

**파일**: `build/interior/StorageOptimizer.java` (신규)

**목표**:
- 상자 배치 최적화 (접근성, 분류)
- `"build:storage:chests=<N>:optimal=<bool>"`

---

### D-246. 건물 침대 배치

**파일**: `build/interior/BedPlacer.java` (신규)

**목표**:
- 침대 배치 가능 위치 탐색
- `"build:bed:placed=<bool>:pos=<x>,<y>,<z>"`

---

### D-247. 건물 작업대 배치

**파일**: `build/interior/WorkstationPlacer.java` (신규)

**목표**:
- 작업대/모루/인챈트 테이블 배치
- 작업 동선 최적화

---

### D-248. 건물 정원 설계

**파일**: `build/exterior/GardenDesigner.java` (신규)

**목표**:
- 건물 앞 정원 설계 (꽃, 경로, 울타리)
- `"build:garden:flowers=<N>:path=<bool>"`

---

### D-249. 건물 조명 자동 설치

**파일**: `build/interior/AutoLightingPlacer.java` (신규)

**목표**:
- 어두운 지점에 횃불 자동 설치 계획
- `"build:auto_light:torches_needed=<N>"`

---

### D-250. 건물 검증 총괄 매니저

**파일**: `build/validation/BuildValidationManager.java` (신규)

**목표**:
- 모든 검증기 순차 실행
- 종합 점수 + 개선 제안 리스트 생성
- `validateBuilding(BlockPos min, BlockPos max, ServerWorld world)` → BuildValidationReport

---

## E. 학습 엔진 (251–310)

### E-251. 태스크 성공률 학습

**파일**: `task/learning/TaskSuccessTracker.java` (기존 확장)

**목표**:
- 태스크 유형별 성공률 추적
- 이동 평균 기반 트렌드 분석
- `getSuccessRate(String taskType)` → float

**상수**:
```
static final int LEARNING_WINDOW_SIZE = 50
```

---

### E-252. 실패 패턴 분석

**파일**: `task/learning/FailurePatternAnalyzer.java` (기존 확장)

**목표**:
- 실패 원인별 빈도 분석
- 반복 실패 패턴 감지
- `analyzePatterns(List<FailureReason> history)` → Map<FailureReason, Float>

---

### E-253. 최적 행동 시퀀스 학습

**파일**: `task/learning/ActionSequenceLearner.java` (기존 확장)

**목표**:
- 성공 태스크의 행동 시퀀스 기록
- 가장 효율적인 시퀀스 추출
- `getBestSequence(String taskType)` → List<String>

---

### E-254. 시간대별 효율 학습

**파일**: `task/learning/TimeEfficiencyTracker.java` (기존 확장)

**목표**:
- 시간대별 태스크 효율 추적
- 야간 채굴 효율 vs 주간 등
- `getOptimalTime(String taskType)` → String ("day"/"night")

---

### E-255. 환경별 위험도 학습

**파일**: `task/learning/EnvironmentRiskTracker.java` (기존 확장)

**목표**:
- 위치/바이옴별 위험도 학습
- 반복 실패 지점 위험 지역 등록
- `getRisk(BlockPos pos)` → float

---

### E-256. 플레이어 행동 패턴 학습

**파일**: `task/learning/PlayerPatternTracker.java` (기존 확장)

**목표**:
- 플레이어 명령 시간/패턴 학습
- 다음 명령 예측 기반 사전 준비

---

### E-257. 학습 데이터 MemorySystem 저장

**파일**: `task/learning/LearningMemoryBridge.java` (기존 확장)

**목표**:
- 학습 결과 MemorySystem에 영구 저장
- NBT 직렬화
- `saveToMemory(MemorySystem memory)` / `loadFromMemory(MemorySystem memory)`

---

### E-258. 학습 기반 자율 결정

**파일**: `task/learning/LearningBasedDecider.java` (기존 확장)

**목표**:
- 학습 데이터 기반 태스크 자동 선택
- 성공률 높은 + 현재 상황에 적합한 태스크 우선
- `decide(List<CompanionTask> candidates)` → CompanionTask

---

### E-259. 학습 리셋 기능

**파일**: `task/learning/LearningResetController.java` (신규)

**목표**:
- 학습 데이터 전체/부분 리셋
- `resetAll()` / `resetTaskType(String taskType)`

---

### E-260. 학습 통계 보고

**파일**: `task/learning/LearningReporter.java` (기존 확장)

**목표**:
- 학습 현황 보고서 생성
- `"learning:report:tracked_types=<N>:total_samples=<M>:avg_success=<pct>"`

---

### E-261. 실패 후 대안 탐색

**파일**: `task/learning/AlternativeExplorer.java` (기존 확장)

**목표**:
- 실패 태스크 대안 전략 탐색
- 다른 경로/도구/시간대 시도
- `findAlternative(CompanionTask failedTask)` → Optional<CompanionTask>

---

### E-262. 보상 기반 행동 강화

**파일**: `task/learning/RewardReinforcer.java` (기존 확장)

**목표**:
- 성공 → 보상 점수 +, 실패 → -
- 행동별 보상 점수 누적
- `getReward(String actionType)` → float

**상수**:
```
static final float SUCCESS_REWARD = 1.0f
static final float FAILURE_PENALTY = -0.5f
static final float REWARD_DECAY = 0.95f
```

---

### E-263. 이동 평균 성공률

**파일**: `task/learning/MovingAverageTracker.java` (기존 확장)

**목표**:
- 최근 N개 시도의 이동 평균 성공률
- `getMovingAverage(String taskType, int window)` → float

---

### E-264. 이상 감지

**파일**: `task/learning/AnomalyDetector.java` (기존 확장)

**목표**:
- 성공률 급락/급등 감지
- `"learning:anomaly:type=<t>:change=<delta>"`

**상수**:
```
static final float ANOMALY_THRESHOLD = 0.3f
```

---

### E-265. 학습 결과 AgentContextBuilder 반영

**파일**: `task/learning/LearningContextProvider.java` (신규)

**목표**:
- 학습 결과를 AgentContextBuilder JSON에 포함
- 최근 학습 요약 3개

---

### E-266. 바이옴별 최적 전략 학습

**파일**: `task/learning/BiomeStrategyLearner.java` (신규)

**목표**:
- 바이옴별 최적 행동/장비/시간 학습
- `getStrategy(String biome)` → BiomeStrategy

---

### E-267. 적 유형별 전투 학습

**파일**: `task/learning/CombatStyleLearner.java` (신규)

**목표**:
- 몹별 최적 전투 스타일 학습
- 거리/무기/타이밍 패턴

---

### E-268. 채굴 효율 학습

**파일**: `task/learning/MiningEfficiencyLearner.java` (신규)

**목표**:
- 광석별 최적 채굴 고도/도구 학습
- `getOptimalDepth(String oreType)` → int

---

### E-269. 건축 효율 학습

**파일**: `task/learning/BuildEfficiencyLearner.java` (신규)

**목표**:
- 건물 유형별 최적 건축 순서 학습
- 소요 시간/재료 사용량 추적

---

### E-270. 거래 효율 학습

**파일**: `task/learning/TradeEfficiencyLearner.java` (신규)

**목표**:
- 상인별 최적 거래 조합 학습
- 이익률 추적

---

### E-271. 농사 효율 학습

**파일**: `task/learning/FarmEfficiencyLearner.java` (신규)

**목표**:
- 작물별 성장 시간/수확량 학습
- 최적 밭 크기 추천

---

### E-272. 이동 효율 학습

**파일**: `task/learning/MovementEfficiencyLearner.java` (신규)

**목표**:
- 경로별 이동 시간 학습
- 최적 이동 경로 캐싱

---

### E-273. 자원 소비 패턴 학습

**파일**: `task/learning/ResourceConsumptionLearner.java` (신규)

**목표**:
- 자원 소비 속도 패턴 학습
- 부족 예측

---

### E-274. 날씨별 행동 학습

**파일**: `task/learning/WeatherBehaviorLearner.java` (신규)

**목표**:
- 날씨별 효율적 행동 학습
- 비 올 때 실내 작업 등

---

### E-275. 학습 데이터 압축

**파일**: `task/learning/LearningDataCompactor.java` (신규)

**목표**:
- 오래된 학습 데이터 압축/집계
- 메모리 효율화

**상수**:
```
static final int COMPACTION_AGE_TICKS = 72000
static final int COMPACTION_BATCH_SIZE = 100
```

---

### E-276. 학습 전이 (비슷한 태스크)

**파일**: `task/learning/TransferLearner.java` (신규)

**목표**:
- 유사 태스크 간 학습 전이
- 철광석 채굴 경험 → 금광석 채굴에 활용

---

### E-277. 학습 신뢰도

**파일**: `task/learning/LearningConfidence.java` (신규)

**목표**:
- 학습 데이터 양 기반 신뢰도 계산
- 데이터 적으면 기본값 사용

**상수**:
```
static final int MIN_SAMPLES_FOR_CONFIDENCE = 10
```

---

### E-278. 학습 기반 우선순위 조정

**파일**: `task/learning/LearningPriorityAdjuster.java` (신규)

**목표**:
- 학습 결과 기반 태스크 우선순위 자동 조정
- 성공률 높은 태스크 우선

---

### E-279. 학습 기반 시간 할당

**파일**: `task/learning/LearningTimeAllocator.java` (신규)

**목표**:
- 학습된 예상 시간 기반 시간 할당
- 효율적 스케줄링

---

### E-280. 학습 시각화 데이터

**파일**: `task/learning/LearningVisualizationData.java` (신규)

**목표**:
- 학습 트렌드 데이터 생성 (성공률 추이 등)
- `getTrend(String taskType, int dataPoints)` → List<Float>

---

### E-281. 학습 기반 위험 회피

**파일**: `task/learning/LearnedRiskAvoider.java` (신규)

**목표**:
- 과거 실패 기반 위험 지역/상황 회피
- `shouldAvoid(BlockPos pos, String taskType)` → boolean

---

### E-282. 학습 기반 도구 선택

**파일**: `task/learning/LearnedToolSelector.java` (신규)

**목표**:
- 태스크/대상 블록별 최적 도구 학습
- `selectTool(String blockType)` → Optional<String>

---

### E-283. 학습 기반 식량 선택

**파일**: `task/learning/LearnedFoodSelector.java` (신규)

**목표**:
- 상황별 최적 식량 선택 학습
- 포만감/획득 난이도 고려

---

### E-284. 학습 일일 요약

**파일**: `task/learning/DailyLearningSummary.java` (신규)

**목표**:
- 하루(24000틱) 학습 결과 요약
- `"learning:daily:new_insights=<N>:improved_tasks=<M>"`

---

### E-285. 학습 마일스톤

**파일**: `task/learning/LearningMilestone.java` (신규)

**목표**:
- 학습 성과 마일스톤 (첫 100% 성공률, 100회 학습 등)
- `"learning:milestone:type=<t>:value=<v>"`

---

### E-286. 학습 기반 자원 관리

**파일**: `task/learning/LearnedResourceManager.java` (신규)

**목표**:
- 학습된 소비 패턴 기반 자원 비축량 결정
- `getRecommendedStock(String item)` → int

---

### E-287. 학습 기반 탐험 방향

**파일**: `task/learning/LearnedExplorationBias.java` (신규)

**목표**:
- 이전 탐험 결과 기반 유망 방향 추천
- `getExplorationBias()` → Direction8

---

### E-288. 학습 기반 건축 재료 선호

**파일**: `task/learning/LearnedMaterialPreference.java` (신규)

**목표**:
- 건축 시 가용 재료 중 선호 재료 학습
- 내구성/미관/가용성 가중

---

### E-289. 학습 기반 상인 선호

**파일**: `task/learning/LearnedTraderPreference.java` (신규)

**목표**:
- 상인별 거래 만족도 학습
- 이익률 높은 상인 우선

---

### E-290. 학습 기반 전투 회피/공격 판단

**파일**: `task/learning/LearnedCombatDecider.java` (신규)

**목표**:
- 적 유형/수/상태 기반 전투/도주 판단 학습
- `shouldFight(String enemyType, int count, float companionHealth)` → boolean

---

### E-291. 학습 성장 보고서

**파일**: `task/learning/GrowthReporter.java` (신규)

**목표**:
- 시간에 따른 학습 성장 보고
- 초기 vs 현재 성공률 비교
- `"learning:growth:initial=<pct>:current=<pct>:improvement=<delta>"`

---

### E-292. 학습 기반 수면 타이밍

**파일**: `task/learning/LearnedSleepTiming.java` (신규)

**목표**:
- 야간 공격 패턴 기반 최적 수면 시간 학습
- `getOptimalSleepTick()` → long

---

### E-293. 학습 기반 회복 전략

**파일**: `task/learning/LearnedRecoveryStrategy.java` (신규)

**목표**:
- 체력 회복 상황별 최적 전략 학습
- 식량/물약/대기 중 선택

---

### E-294. 학습 기반 인벤토리 관리

**파일**: `task/learning/LearnedInventoryPolicy.java` (신규)

**목표**:
- 자주 사용하는 아이템 우선 보유 학습
- 불필요 아이템 자동 정리 기준

---

### E-295. 학습 데이터 내보내기

**파일**: `task/learning/LearningDataExporter.java` (신규)

**목표**:
- 학습 데이터 JSON 형태로 내보내기
- 디버그/분석용

---

### E-296. 학습 데이터 가져오기

**파일**: `task/learning/LearningDataImporter.java` (신규)

**목표**:
- 외부 학습 데이터 가져오기
- 다른 동반자의 학습 공유

---

### E-297. 학습 기반 위치 선호

**파일**: `task/learning/LearnedLocationPreference.java` (신규)

**목표**:
- 성공 빈도 높은 위치 선호도 학습
- `getPreferredLocation(String taskType)` → Optional<BlockPos>

---

### E-298. 학습 기반 협업 패턴

**파일**: `task/learning/LearnedCooperationPattern.java` (신규)

**목표**:
- 플레이어와의 협업 효율 패턴 학습
- 함께할 때 vs 혼자할 때 효율 비교

---

### E-299. 학습 엔진 설정

**파일**: `task/learning/LearningConfig.java` (신규)

**목표**:
- 학습 시스템 전역 설정
- 학습률, 감쇠율, 최대 데이터 크기 등

**상수**:
```
static final float DEFAULT_LEARNING_RATE = 0.1f
static final float DEFAULT_DECAY_RATE = 0.95f
static final int DEFAULT_MAX_SAMPLES = 1000
```

---

### E-300. 학습 엔진 초기화

**파일**: `task/learning/LearningEngine.java` (신규)

**목표**:
- 학습 시스템 부트스트랩
- 모든 학습 모듈 초기화/연결

---

### E-301 ~ E-305. 학습 통합 테스트 시나리오

**파일**: 각각 테스트 시나리오

- E-301. 채굴 학습 종합 시나리오 — 10회 채굴 → 성공률/최적 고도 학습 확인
- E-302. 전투 학습 종합 시나리오 — 다양한 적 → 전투/도주 판단 학습 확인
- E-303. 거래 학습 종합 시나리오 — 10회 거래 → 이익률 학습 확인
- E-304. 농사 학습 종합 시나리오 — 3회전 농사 → 작물/시간 학습 확인
- E-305. 탐험 학습 종합 시나리오 — 탐험 → 위험 지역 학습 확인

각 시나리오: 학습 전/후 비교 검증

---

### E-306. 학습 기반 종합 자율 행동

**파일**: `task/learning/AutonomousLearningBridge.java` (신규)

**목표**:
- 학습 결과 → 자율 행동 결정에 반영
- 관찰 + 학습 → 최적 행동 선택

---

### E-307. 학습 성과 리더보드

**파일**: `task/learning/LearningLeaderboard.java` (신규)

**목표**:
- 가장 잘 학습된 태스크 유형 순위
- `getTopLearned(int count)` → List<String>

---

### E-308. 학습 기반 목표 우선순위

**파일**: `task/learning/LearnedGoalPrioritizer.java` (신규)

**목표**:
- 학습 결과 기반 장기 목표 우선순위 결정
- 성취 가능성 높은 목표 우선

---

### E-309. 학습 시스템 건강 체크

**파일**: `task/learning/LearningHealthChecker.java` (신규)

**목표**:
- 학습 데이터 품질 검사
- 오래된/모순된 데이터 감지

---

### E-310. 학습 엔진 총괄 매니저

**파일**: `task/learning/LearningSystemManager.java` (신규)

**목표**:
- 모든 학습 모듈 통합 관리
- 틱마다 학습 업데이트
- `tick(CompanionEntity companion)` → void
- `getLearningReport()` → String (status code 형식)

---

## 완료 기준

- [x] 310개 태스크 전부 구현
- [ ] 빌드 통과: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon`
- [ ] RegistryLexicon 미수정
- [ ] 자연어 문자열 미사용 (status code만)
- [ ] 소유권 밖 파일 미수정
- [ ] 하드코딩 없음 (static final 상수만)

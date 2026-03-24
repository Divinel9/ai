# CODEX3 메가 지시서 V2 (001-300)

## 절대 규칙
1. 질문하지 마라. 판단이 안 되면 가장 안전한 방향으로 구현하라.
2. RegistryLexicon에 키워드 추가 금지. coordination/RULE_REGISTRY_LEXICON.md 참고.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox 제한). 컴파일 에러 방지에 집중: import 확인, 타입 일치, 존재하는 메서드만 호출. float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: observation/*, task/*, dialogue/ContextResolver, build/validation
6. 하드코딩 금지 — static final 상수.
7. 멈추지 마라. 하나 끝나면 다음으로.
8. 에러 시 스스로 해결. 못 하면 TODO 주석 남기고 다음으로.

---

## 메가 체크리스트
- [x] A-001 ~ A-050: 관찰 지능 v2
- [x] B-051 ~ B-110: 태스크 플래닝 v2
- [x] C-111 ~ C-170: 자율 행동 엔진
- [x] D-171 ~ D-230: 학습 엔진 v2
- [x] E-231 ~ E-270: 품질 보증 시스템
- [x] F-271 ~ F-300: 멀티태스크 지능

## 진행 메모 (2026-03-18)
- `A-001 ~ A-050` 구현 반영 완료
- `B-051 ~ B-070` 구현 반영 완료
- `B-071 ~ B-085` 구현 반영 완료
- `B-086 ~ B-110` 구현 반영 완료
- `C-111 ~ C-120` 구현 반영 완료
- `C-121 ~ C-130` 구현 반영 완료
- `C-131 ~ C-135` 구현 반영 완료
- `C-136 ~ C-140` 구현 반영 완료
- `C-141 ~ C-145` 구현 반영 완료
- `C-146 ~ C-150` 구현 반영 완료
- `C-151 ~ C-155` 구현 반영 완료
- `C-156 ~ C-160` 구현 반영 완료
- `C-161 ~ C-165` 구현 반영 완료
- `C-166 ~ C-170` 구현 반영 완료
- `D-171 ~ D-175` 구현 반영 완료
- `D-176 ~ D-180` 구현 반영 완료
- `D-181 ~ D-185` 구현 반영 완료
- `D-186 ~ D-190` 구현 반영 완료
- `D-191 ~ D-195` 구현 반영 완료
- `D-196 ~ D-200` 구현 반영 완료
- `D-201 ~ D-205` 구현 반영 완료
- `D-206 ~ D-210` 구현 반영 완료
- `D-211 ~ D-215` 구현 반영 완료
- `D-216 ~ D-220` 구현 반영 완료
- `D-221 ~ D-225` 구현 반영 완료
- `D-226 ~ D-230` 구현 반영 완료
- `E-231 ~ E-235` 구현 반영 완료
- `E-236 ~ E-240` 구현 반영 완료
- `E-241 ~ E-245` 구현 반영 완료
- `E-246 ~ E-250` 구현 반영 완료
- `E-251 ~ E-255` 구현 반영 완료
- `E-256 ~ E-260` 구현 반영 완료
- `E-261 ~ E-265` 구현 반영 완료
- `E-266 ~ E-270` 구현 반영 완료
- `F-271 ~ F-280` 구현 반영 완료
- `F-281 ~ F-290` 구현 반영 완료
- `F-291 ~ F-300` 구현 반영 완료
- 메가 구현 체크리스트 `A-001 ~ F-300` 반영 완료
- 다음 진행 구간: `추가 구현 없음`
- 빌드 시도:
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon`
  - 결과: sandbox single-use daemon bootstrap socket 제한으로 `java.net.SocketException: Operation not permitted`

---

## A. 관찰 지능 v2 (001-050)

### A-001. Player Next-Action Predictor
- **파일**: `src/main/java/dev/aicompanion/mod/observation/player/PlayerActionPredictor.java`
- **추가**: `ActionPrediction predictNext(PlayerEntity player, List<String> recentActions)` — 최근 행동 시퀀스에서 다음 행동 예측 (mining→mining, combat→combat)
- **상수**: `PREDICTION_HISTORY_SIZE = 10`
- **테스트**: `PlayerActionPredictorTest.testMiningPredictsMining()`
- **의존**: 없음

### A-002. Combat Situation Threat Score
- **파일**: `src/main/java/dev/aicompanion/mod/observation/threat/CombatThreatScorer.java`
- **추가**: `int calculateThreatScore(CompanionEntity companion, List<LivingEntity> hostiles)` — 적 수, 유형, 거리, 체력 기반 0-100 위협 점수
- **상수**: `THREAT_CRITICAL_THRESHOLD = 80`
- **테스트**: `CombatThreatScorerTest.testMultipleHostilesHighScore()`
- **의존**: 없음

### A-003. Resource Scarcity Detector
- **파일**: `src/main/java/dev/aicompanion/mod/observation/resource/ResourceScarcityDetector.java`
- **추가**: `Map<String, ScarcityLevel> detectScarcity(CompanionEntity companion, int scanRadius)` — 주변 자원 희소성 레벨 맵 (ABUNDANT/NORMAL/SCARCE/DEPLETED)
- **상수**: `SCARCITY_SCAN_RADIUS = 32`
- **테스트**: `ResourceScarcityDetectorTest.testDepletedIronOre()`
- **의존**: 없음

### A-004. Base Security Scanner
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/BaseSecurityScanner.java`
- **추가**: `SecurityReport scanBase(BlockPos center, int radius, ServerWorld world)` — 조명 부족, 미폐쇄 입구, 몹 스폰 가능 위치 탐지
- **상수**: `SECURITY_SCAN_RADIUS = 24`
- **테스트**: `BaseSecurityScannerTest.testDetectsUnlitArea()`
- **의존**: 없음

### A-005. Nightfall Countdown Timer
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/NightfallCountdown.java`
- **추가**: `int getTicksUntilNight(ServerWorld world)` — 밤(13000틱)까지 남은 틱 수 반환
- **상수**: `NIGHT_START_TICK = 13000`
- **테스트**: `NightfallCountdownTest.testMiddayReturnsCorrectTicks()`
- **의존**: 없음

### A-006. Weather Impact Analyzer
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/WeatherImpactAnalyzer.java`
- **추가**: `WeatherImpact analyzeImpact(ServerWorld world, CompanionEntity companion)` — 비/눈/천둥이 현재 태스크에 미치는 영향 평가
- **상수**: `THUNDER_DANGER_MULTIPLIER = 3`
- **테스트**: `WeatherImpactAnalyzerTest.testThunderIncreasesRisk()`
- **의존**: 없음

### A-007. Mob Spawn Density Tracker
- **파일**: `src/main/java/dev/aicompanion/mod/observation/threat/MobSpawnDensityTracker.java`
- **추가**: `Map<ChunkPos, Integer> trackDensity(ServerWorld world, BlockPos center, int chunkRadius)` — 청크별 몹 밀도 추적
- **상수**: `DENSITY_CHUNK_RADIUS = 4`
- **테스트**: `MobSpawnDensityTrackerTest.testHighDensityChunkDetected()`
- **의존**: 없음

### A-008. Player Fatigue Inference
- **파일**: `src/main/java/dev/aicompanion/mod/observation/player/PlayerFatigueInferrer.java`
- **추가**: `float inferFatigue(PlayerEntity player, long sessionTicks)` — 플레이어의 반복 행동, 응답 지연, 행동 패턴으로 피로도 0.0-1.0 추론
- **상수**: `FATIGUE_HIGH_THRESHOLD = 0.7f`
- **테스트**: `PlayerFatigueInferrerTest.testLongSessionHighFatigue()`
- **의존**: A-001

### A-009. Danger Corridor Mapper
- **파일**: `src/main/java/dev/aicompanion/mod/observation/hazard/DangerCorridorMapper.java`
- **추가**: `List<BlockPos> mapDangerCorridors(ServerWorld world, BlockPos center, int radius)` — 좁은 통로 + 위험 요소(용암/적) 겹치는 복도 식별
- **상수**: `CORRIDOR_MAX_WIDTH = 3`
- **테스트**: `DangerCorridorMapperTest.testLavaCorridorDetected()`
- **의존**: 없음

### A-010. Safe Zone Identifier
- **파일**: `src/main/java/dev/aicompanion/mod/observation/hazard/SafeZoneIdentifier.java`
- **추가**: `List<SafeZone> identifySafeZones(ServerWorld world, BlockPos center, int radius)` — 조명 충분, 폐쇄, 몹 없는 안전 구역 목록
- **상수**: `SAFE_ZONE_MIN_LIGHT = 8`
- **테스트**: `SafeZoneIdentifierTest.testLitEnclosedAreaIsSafe()`
- **의존**: 없음

### A-011. Chunk Danger Rating
- **파일**: `src/main/java/dev/aicompanion/mod/observation/threat/ChunkDangerRater.java`
- **추가**: `int rateChunkDanger(ServerWorld world, ChunkPos chunk)` — 청크의 위험도 0-100 (몹 수, 용암, 깊이, 어둠 종합)
- **상수**: `CHUNK_DANGER_HIGH = 60`
- **테스트**: `ChunkDangerRaterTest.testDeepDarkChunkHighRating()`
- **의존**: A-007

### A-012. Block Change Event Aggregator
- **파일**: `src/main/java/dev/aicompanion/mod/observation/change/BlockChangeAggregator.java`
- **추가**: `BlockChangeSummary aggregate(List<BlockChangeEvent> events, int windowTicks)` — 시간 윈도우 내 블록 변경 패턴 요약 (파괴/설치/자연변화 분류)
- **상수**: `AGGREGATION_WINDOW_TICKS = 200`
- **테스트**: `BlockChangeAggregatorTest.testExplosionPatternDetected()`
- **의존**: 없음

### A-013. Entity Movement Analyzer
- **파일**: `src/main/java/dev/aicompanion/mod/observation/player/EntityMovementAnalyzer.java`
- **추가**: `MovementPattern analyzeMovement(LivingEntity entity, int sampleTicks)` — 엔티티 이동 패턴 분석 (순찰/접근/도주/정지/배회)
- **상수**: `MOVEMENT_SAMPLE_TICKS = 60`
- **테스트**: `EntityMovementAnalyzerTest.testApproachingPatternDetected()`
- **의존**: 없음

### A-014. Sound Source Tracker
- **파일**: `src/main/java/dev/aicompanion/mod/observation/sound/SoundSourceTracker.java`
- **추가**: `List<SoundSource> trackSources(ServerWorld world, BlockPos listenerPos, int range)` — 폭발/몹/채굴 등 소리 방향과 거리 추적
- **상수**: `SOUND_TRACK_RANGE = 48`
- **테스트**: `SoundSourceTrackerTest.testExplosionSoundTracked()`
- **의존**: 없음

### A-015. Light Level Monitor
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/LightLevelMonitor.java`
- **추가**: `LightReport monitorArea(ServerWorld world, BlockPos center, int radius)` — 영역의 조명 분포 및 어두운 지점 보고
- **상수**: `DARK_SPOT_THRESHOLD = 7`
- **테스트**: `LightLevelMonitorTest.testDarkSpotsReported()`
- **의존**: 없음

### A-016. Biome Boundary Detector
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/BiomeBoundaryDetector.java`
- **추가**: `Optional<BiomeBoundary> detectBoundary(ServerWorld world, BlockPos pos, int scanDist)` — 가장 가까운 바이옴 경계 위치와 바이옴 쌍 반환
- **상수**: `BIOME_SCAN_DISTANCE = 64`
- **테스트**: `BiomeBoundaryDetectorTest.testPlainToForestBoundary()`
- **의존**: 없음

### A-017. Structure Detector (Village/Temple/Fortress)
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/StructureDetector.java`
- **추가**: `List<DetectedStructure> detectStructures(ServerWorld world, BlockPos center, int radius)` — 마을/사원/요새 등 구조물 탐지 및 유형 분류
- **상수**: `STRUCTURE_DETECT_RADIUS = 96`
- **테스트**: `StructureDetectorTest.testVillageDetected()`
- **의존**: 없음

### A-018. Portal Proximity Monitor
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/PortalProximityMonitor.java`
- **추가**: `Optional<PortalInfo> checkProximity(ServerWorld world, BlockPos pos, int radius)` — 네더/엔드 포탈 근접 여부와 거리 정보
- **상수**: `PORTAL_ALERT_DISTANCE = 16`
- **테스트**: `PortalProximityMonitorTest.testNetherPortalNearby()`
- **의존**: 없음

### A-019. Lava/Water Flow Tracker
- **파일**: `src/main/java/dev/aicompanion/mod/observation/hazard/FluidFlowTracker.java`
- **추가**: `List<FluidFlow> trackFlows(ServerWorld world, BlockPos center, int radius)` — 용암/물 흐름 방향 및 위험 경로 추적
- **상수**: `FLUID_TRACK_RADIUS = 16`
- **테스트**: `FluidFlowTrackerTest.testLavaFlowDirectionTracked()`
- **의존**: 없음

### A-020. Sky Exposure Calculator
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/SkyExposureCalculator.java`
- **추가**: `float calculateExposure(ServerWorld world, BlockPos pos)` — 해당 위치의 하늘 노출도 0.0-1.0 (지붕/동굴/야외)
- **상수**: `EXPOSURE_CHECK_COLUMNS = 9`
- **테스트**: `SkyExposureCalculatorTest.testCaveHasZeroExposure()`
- **의존**: 없음

### A-021. Depth Estimator
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/DepthEstimator.java`
- **추가**: `DepthInfo estimateDepth(ServerWorld world, BlockPos pos)` — 현재 Y좌표 기반 깊이 단계 (표면/얕음/중간/깊음/딥슬레이트)
- **상수**: `DEEPSLATE_LAYER_Y = 0`
- **테스트**: `DepthEstimatorTest.testDeepslateDepth()`
- **의존**: 없음

### A-022. Surface Distance Calculator
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/SurfaceDistanceCalculator.java`
- **추가**: `int calculateSurfaceDistance(ServerWorld world, BlockPos pos)` — 지표면까지의 수직 블록 거리
- **상수**: `MAX_SURFACE_SEARCH = 128`
- **테스트**: `SurfaceDistanceCalculatorTest.testUnderground30Blocks()`
- **의존**: 없음

### A-023. Cave Mapper
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/CaveMapper.java`
- **추가**: `CaveMap mapCave(ServerWorld world, BlockPos entrance, int maxDepth)` — 동굴 구조 매핑 (분기점, 막다른 길, 위험 지점)
- **상수**: `CAVE_MAP_MAX_DEPTH = 64`
- **테스트**: `CaveMapperTest.testBranchingCaveMapped()`
- **의존**: 없음

### A-024. Ore Density Estimator
- **파일**: `src/main/java/dev/aicompanion/mod/observation/resource/OreDensityEstimator.java`
- **추가**: `Map<String, Float> estimateDensity(ServerWorld world, BlockPos center, int radius)` — 광석 종류별 밀도 추정 (blocks per chunk)
- **상수**: `ORE_SCAN_RADIUS = 16`
- **테스트**: `OreDensityEstimatorTest.testIronOreDensity()`
- **의존**: 없음

### A-025. Hostile Patrol Pattern Analyzer
- **파일**: `src/main/java/dev/aicompanion/mod/observation/threat/HostilePatrolAnalyzer.java`
- **추가**: `List<PatrolRoute> analyzePatrols(List<HostileEntity> hostiles, int observationTicks)` — 적대적 몹의 순찰 경로 패턴 분석
- **상수**: `PATROL_OBSERVATION_TICKS = 200`
- **테스트**: `HostilePatrolAnalyzerTest.testSkeletonPatrolDetected()`
- **의존**: A-013

### A-026. Passive Mob Migration Tracker
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/PassiveMobMigrationTracker.java`
- **추가**: `List<MigrationEvent> trackMigrations(ServerWorld world, BlockPos center, int radius, int windowTicks)` — 동물 무리 이동 패턴 추적
- **상수**: `MIGRATION_WINDOW_TICKS = 6000`
- **테스트**: `PassiveMobMigrationTrackerTest.testCowHerdMigration()`
- **의존**: 없음

### A-027. Redstone Activity Monitor
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/RedstoneActivityMonitor.java`
- **추가**: `List<RedstoneSignal> monitorActivity(ServerWorld world, BlockPos center, int radius)` — 레드스톤 신호 활성/비활성 변경 감지
- **상수**: `REDSTONE_MONITOR_RADIUS = 16`
- **테스트**: `RedstoneActivityMonitorTest.testSignalChangeDetected()`
- **의존**: 없음

### A-028. Crop Growth Observer
- **파일**: `src/main/java/dev/aicompanion/mod/observation/resource/CropGrowthObserver.java`
- **추가**: `List<CropStatus> observeCrops(ServerWorld world, BlockPos farmCenter, int radius)` — 작물별 성장 단계, 수확 가능 여부 보고
- **상수**: `CROP_OBSERVE_RADIUS = 16`
- **테스트**: `CropGrowthObserverTest.testMatureWheatDetected()`
- **의존**: 없음

### A-029. Animal Pen Counter
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/AnimalPenCounter.java`
- **추가**: `List<PenInfo> countAnimalPens(ServerWorld world, BlockPos center, int radius)` — 울타리로 둘러싸인 동물 우리와 동물 수 계산
- **상수**: `PEN_SEARCH_RADIUS = 32`
- **테스트**: `AnimalPenCounterTest.testSheepPenCounted()`
- **의존**: 없음

### A-030. Chest Change Detector
- **파일**: `src/main/java/dev/aicompanion/mod/observation/change/ChestChangeDetector.java`
- **추가**: `List<ChestChange> detectChanges(CompanionEntity companion, BlockPos chestPos)` — 상자 내용물 변경 감지 (이전 스냅샷과 비교)
- **상수**: `CHEST_SCAN_INTERVAL_TICKS = 100`
- **테스트**: `ChestChangeDetectorTest.testItemAddedDetected()`
- **의존**: 없음

### A-031. Player Inventory Tracker
- **파일**: `src/main/java/dev/aicompanion/mod/observation/player/PlayerInventoryTracker.java`
- **추가**: `InventoryDelta trackChanges(PlayerEntity player)` — 플레이어 인벤토리 변화 추적 (획득/소비/장착 변경)
- **상수**: `INVENTORY_TRACK_INTERVAL = 40`
- **테스트**: `PlayerInventoryTrackerTest.testItemConsumedDetected()`
- **의존**: 없음

### A-032. Tool Durability Observer
- **파일**: `src/main/java/dev/aicompanion/mod/observation/status/ToolDurabilityObserver.java`
- **추가**: `List<ToolStatus> observeTools(CompanionEntity companion)` — 보유 도구별 내구도 현황 및 파손 임박 경고
- **상수**: `DURABILITY_WARNING_PERCENT = 15`
- **테스트**: `ToolDurabilityObserverTest.testLowDurabilityWarning()`
- **의존**: 없음

### A-033. Armor Damage Monitor
- **파일**: `src/main/java/dev/aicompanion/mod/observation/status/ArmorDamageMonitor.java`
- **추가**: `ArmorReport monitorArmor(CompanionEntity companion)` — 착용 방어구 내구도 및 총 방어력 점수
- **상수**: `ARMOR_CRITICAL_PERCENT = 10`
- **테스트**: `ArmorDamageMonitorTest.testCriticalArmorWarning()`
- **의존**: 없음

### A-034. Food Level Observer
- **파일**: `src/main/java/dev/aicompanion/mod/observation/player/FoodLevelObserver.java`
- **추가**: `FoodReport observeFoodLevel(PlayerEntity player)` — 허기 레벨, 포만감, 기아 상태 종합 보고
- **상수**: `HUNGER_WARNING_LEVEL = 6`
- **테스트**: `FoodLevelObserverTest.testStarvingDetected()`
- **의존**: 없음

### A-035. XP Level Tracker
- **파일**: `src/main/java/dev/aicompanion/mod/observation/player/XpLevelTracker.java`
- **추가**: `XpDelta trackXp(PlayerEntity player)` — 경험치 변화량 및 레벨업 감지
- **상수**: `XP_GAIN_NOTIFICATION_THRESHOLD = 5`
- **테스트**: `XpLevelTrackerTest.testLevelUpDetected()`
- **의존**: 없음

### A-036. Enchantment Detector
- **파일**: `src/main/java/dev/aicompanion/mod/observation/status/EnchantmentDetector.java`
- **추가**: `List<EnchantmentInfo> detectEnchantments(ItemStack stack)` — 아이템의 인챈트 목록 및 레벨 감지
- **상수**: `MAX_ENCHANTMENT_SCAN_SLOTS = 41`
- **테스트**: `EnchantmentDetectorTest.testSharpnessDetected()`
- **의존**: 없음

### A-037. Potion Effect Monitor
- **파일**: `src/main/java/dev/aicompanion/mod/observation/status/PotionEffectMonitor.java`
- **추가**: `List<ActiveEffect> monitorEffects(LivingEntity entity)` — 활성 포션 효과 목록, 남은 시간, 유/불리 분류
- **상수**: `EFFECT_EXPIRY_WARNING_TICKS = 200`
- **테스트**: `PotionEffectMonitorTest.testNightVisionExpiring()`
- **의존**: 없음

### A-038. Weather History Recorder
- **파일**: `src/main/java/dev/aicompanion/mod/observation/history/WeatherHistoryRecorder.java`
- **추가**: `void recordWeather(ServerWorld world)` / `List<WeatherRecord> getHistory(int lastNEntries)` — 날씨 변화 이력 기록
- **상수**: `WEATHER_HISTORY_MAX_ENTRIES = 50`
- **테스트**: `WeatherHistoryRecorderTest.testRainRecorded()`
- **의존**: 없음

### A-039. Moon Phase Tracker
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/MoonPhaseTracker.java`
- **추가**: `int getMoonPhase(ServerWorld world)` / `boolean isFullMoon(ServerWorld world)` — 달 위상 추적 (슬라임 스폰 등에 활용)
- **상수**: `FULL_MOON_PHASE = 0`
- **테스트**: `MoonPhaseTrackerTest.testFullMoonDetected()`
- **의존**: 없음

### A-040. Flood Risk Assessor
- **파일**: `src/main/java/dev/aicompanion/mod/observation/hazard/FloodRiskAssessor.java`
- **추가**: `float assessFloodRisk(ServerWorld world, BlockPos pos, int radius)` — 물 근접, 지형 높낮이 기반 침수 위험도 0.0-1.0
- **상수**: `FLOOD_RISK_HIGH = 0.7f`
- **테스트**: `FloodRiskAssessorTest.testLowGroundNearWaterHighRisk()`
- **의존**: 없음

### A-041. Falling Block Risk Detector
- **파일**: `src/main/java/dev/aicompanion/mod/observation/hazard/FallingBlockRiskDetector.java`
- **추가**: `List<BlockPos> detectFallingRisks(ServerWorld world, BlockPos pos, int radius)` — 자갈/모래 등 낙하 위험 블록 위치 목록
- **상수**: `FALLING_CHECK_RADIUS = 8`
- **테스트**: `FallingBlockRiskDetectorTest.testGravelAboveDetected()`
- **의존**: 없음

### A-042. Explosion Damage Assessor
- **파일**: `src/main/java/dev/aicompanion/mod/observation/hazard/ExplosionDamageAssessor.java`
- **추가**: `ExplosionReport assessDamage(ServerWorld world, BlockPos epicenter, float power)` — 폭발 반경 내 피해 예측 (블록 파괴, 엔티티 데미지)
- **상수**: `CREEPER_EXPLOSION_POWER = 3.0f`
- **테스트**: `ExplosionDamageAssessorTest.testCreeperBlastRadius()`
- **의존**: 없음

### A-043. Fire Spread Monitor
- **파일**: `src/main/java/dev/aicompanion/mod/observation/hazard/FireSpreadMonitor.java`
- **추가**: `List<BlockPos> predictSpread(ServerWorld world, BlockPos firePos, int ticks)` — 화재 확산 경로 예측
- **상수**: `FIRE_SPREAD_CHECK_INTERVAL = 20`
- **테스트**: `FireSpreadMonitorTest.testWoodStructureSpread()`
- **의존**: 없음

### A-044. Mob Farm Observer
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/MobFarmObserver.java`
- **추가**: `Optional<MobFarmInfo> detectMobFarm(ServerWorld world, BlockPos center, int radius)` — 몹 트랩/농장 구조 감지 (스포너+물+호퍼 패턴)
- **상수**: `MOB_FARM_DETECT_RADIUS = 16`
- **테스트**: `MobFarmObserverTest.testSpawnerFarmDetected()`
- **의존**: 없음

### A-045. Villager Activity Monitor
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/VillagerActivityMonitor.java`
- **추가**: `List<VillagerActivity> monitorVillagers(ServerWorld world, BlockPos center, int radius)` — 주민 직업, 거래 가능 여부, 활동 상태 모니터링
- **상수**: `VILLAGER_MONITOR_RADIUS = 48`
- **테스트**: `VillagerActivityMonitorTest.testFarmerVillagerDetected()`
- **의존**: 없음

### A-046. Raid Warning System
- **파일**: `src/main/java/dev/aicompanion/mod/observation/threat/RaidWarningSystem.java`
- **추가**: `Optional<RaidAlert> checkRaidStatus(ServerWorld world, BlockPos pos)` — 습격 진행 여부, 웨이브 수, 남은 적 수 감지
- **상수**: `RAID_CHECK_RADIUS = 96`
- **테스트**: `RaidWarningSystemTest.testActiveRaidDetected()`
- **의존**: 없음

### A-047. Warden Proximity Alert
- **파일**: `src/main/java/dev/aicompanion/mod/observation/threat/WardenProximityAlert.java`
- **추가**: `Optional<WardenAlert> checkWardenProximity(ServerWorld world, BlockPos pos, int radius)` — 워든 존재/소환 징후 감지, 진동 발생 경고
- **상수**: `WARDEN_DANGER_RADIUS = 24`
- **테스트**: `WardenProximityAlertTest.testSculkSensorNearby()`
- **의존**: 없음

### A-048. Phantom Spawn Risk Calculator
- **파일**: `src/main/java/dev/aicompanion/mod/observation/threat/PhantomSpawnRiskCalculator.java`
- **추가**: `float calculatePhantomRisk(PlayerEntity player, ServerWorld world)` — 플레이어 불면 시간 기반 팬텀 스폰 위험도 0.0-1.0
- **상수**: `PHANTOM_INSOMNIA_THRESHOLD = 72000`
- **테스트**: `PhantomSpawnRiskCalculatorTest.testThreeNightsHighRisk()`
- **의존**: 없음

### A-049. Lightning Strike Risk
- **파일**: `src/main/java/dev/aicompanion/mod/observation/hazard/LightningStrikeRisk.java`
- **추가**: `float assessLightningRisk(ServerWorld world, BlockPos pos)` — 천둥 날씨 + 하늘 노출 + 높은 지형 기반 낙뢰 위험도
- **상수**: `LIGHTNING_HIGH_RISK = 0.6f`
- **테스트**: `LightningStrikeRiskTest.testExposedHighGroundRisk()`
- **의존**: A-020

### A-050. Environmental Stability Score
- **파일**: `src/main/java/dev/aicompanion/mod/observation/ObservationStabilityScorer.java`
- **추가**: `int calculateStabilityScore(CompanionEntity companion, ServerWorld world)` — 모든 관찰 데이터 종합 환경 안정성 0-100 점수
- **상수**: `STABILITY_UNSTABLE_THRESHOLD = 30`
- **테스트**: `ObservationStabilityScorerTest.testCalmDayHighStability()`
- **의존**: A-002, A-006, A-011

---

## B. 태스크 플래닝 v2 (051-110)

### B-051. Multi-Step Plan DAG Generator
- **파일**: `src/main/java/dev/aicompanion/mod/task/planning/PlanDagGenerator.java`
- **추가**: `PlanDag generateDag(String goalDescription, List<CompanionTask> availableTasks)` — 목표를 태스크 DAG(방향 비순환 그래프)로 분해
- **상수**: `MAX_DAG_NODES = 50`
- **테스트**: `PlanDagGeneratorTest.testHouseBuildDag()`
- **의존**: 없음

### B-052. Plan Visualization Data
- **파일**: `src/main/java/dev/aicompanion/mod/task/planning/PlanVisualizationData.java`
- **추가**: `String toStatusCode(PlanDag dag)` — DAG를 status code 형태로 변환하여 보고
- **상수**: `MAX_VISUALIZATION_NODES = 20`
- **테스트**: `PlanVisualizationDataTest.testDagToStatusCode()`
- **의존**: B-051

### B-053. Plan Adaptation on Failure
- **파일**: `src/main/java/dev/aicompanion/mod/task/planning/PlanFailureAdapter.java`
- **추가**: `PlanDag adaptOnFailure(PlanDag original, CompanionTask failedTask, FailureReason reason)` — 실패한 태스크를 대체/우회하여 계획 수정
- **상수**: `MAX_ADAPTATION_ATTEMPTS = 3`
- **테스트**: `PlanFailureAdapterTest.testAlternativePathOnBlockedRoute()`
- **의존**: B-051

### B-054. Resource Pre-Calculator
- **파일**: `src/main/java/dev/aicompanion/mod/task/planning/ResourcePreCalculator.java`
- **추가**: `ResourceRequirement calculateRequired(PlanDag dag)` — 계획 실행에 필요한 총 자원 사전 계산
- **상수**: `RESOURCE_BUFFER_PERCENT = 10`
- **테스트**: `ResourcePreCalculatorTest.testBuildPlanResources()`
- **의존**: B-051

### B-055. Parallel Task Slot Manager
- **파일**: `src/main/java/dev/aicompanion/mod/task/parallel/ParallelSlotManager.java`
- **추가**: `boolean assignSlot(CompanionTask task, int slotId)` / `void releaseSlot(int slotId)` — 동시 실행 가능 태스크 슬롯 관리
- **상수**: `MAX_PARALLEL_SLOTS = 3`
- **테스트**: `ParallelSlotManagerTest.testSlotAssignAndRelease()`
- **의존**: 없음

### B-056. Task Delegation Data Builder
- **파일**: `src/main/java/dev/aicompanion/mod/task/delegate/TaskDelegationBuilder.java`
- **추가**: `DelegationPlan buildDelegation(CompanionTask parent, List<CompanionTask> subtasks)` — 하위 태스크 위임 구조 생성
- **상수**: `MAX_DELEGATION_DEPTH = 3`
- **테스트**: `TaskDelegationBuilderTest.testSubtaskDelegation()`
- **의존**: 없음

### B-057. Long-Term Goal Decomposer
- **파일**: `src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalDecomposer.java`
- **추가**: `List<CompanionTask> decompose(LongTermGoal goal, int maxSteps)` — 장기 목표를 단기 태스크 목록으로 분해
- **상수**: `DECOMPOSE_MAX_STEPS = 20`
- **테스트**: `LongTermGoalDecomposerTest.testDiamondGearGoal()`
- **의존**: 없음

### B-058. Milestone Tracker
- **파일**: `src/main/java/dev/aicompanion/mod/task/goal/MilestoneTracker.java`
- **추가**: `void recordMilestone(String goalId, String milestoneName, long gameTick)` / `List<Milestone> getMilestones(String goalId)` — 목표별 마일스톤 기록 및 조회
- **상수**: `MAX_MILESTONES_PER_GOAL = 20`
- **테스트**: `MilestoneTrackerTest.testMilestoneRecorded()`
- **의존**: 없음

### B-059. Task Cost Estimator v2
- **파일**: `src/main/java/dev/aicompanion/mod/task/estimation/TaskCostEstimatorV2.java`
- **추가**: `CostEstimate estimateCost(CompanionTask task, CompanionEntity companion)` — 태스크 수행 비용 (시간, 도구 내구도, 자원 소모) 종합 추정
- **상수**: `COST_OVERHEAD_FACTOR = 1.2f`
- **테스트**: `TaskCostEstimatorV2Test.testMiningCostEstimate()`
- **의존**: 없음

### B-060. Rollback Plan Generator
- **파일**: `src/main/java/dev/aicompanion/mod/task/rollback/RollbackPlanGenerator.java`
- **추가**: `RollbackPlan generateRollback(CompanionTask task, List<BlockPos> placedBlocks)` — 태스크 실패 시 원복 계획 생성
- **상수**: `ROLLBACK_MAX_BLOCKS = 200`
- **테스트**: `RollbackPlanGeneratorTest.testBuildRollback()`
- **의존**: 없음

### B-061. Priority Rebalancer
- **파일**: `src/main/java/dev/aicompanion/mod/task/priority/PriorityRebalancer.java`
- **추가**: `void rebalance(CompanionTaskQueue queue, CompanionEntity companion)` — 환경 변화에 따라 대기열 내 태스크 우선순위 재조정
- **상수**: `REBALANCE_INTERVAL_TICKS = 200`
- **테스트**: `PriorityRebalancerTest.testCombatPriorityRaise()`
- **의존**: 없음

### B-062. Task Time Estimator v2
- **파일**: `src/main/java/dev/aicompanion/mod/task/estimation/TaskTimeEstimatorV2.java`
- **추가**: `int estimateTicks(CompanionTask task, CompanionEntity companion)` — 과거 실행 데이터 기반 정확한 소요 시간 추정
- **상수**: `TIME_ESTIMATE_CONFIDENCE_MIN = 0.5f`
- **테스트**: `TaskTimeEstimatorV2Test.testMiningTimeEstimate()`
- **의존**: 없음

### B-063. Dependency Resolver v2
- **파일**: `src/main/java/dev/aicompanion/mod/task/dependency/DependencyResolverV2.java`
- **추가**: `List<CompanionTask> resolveOrder(List<CompanionTask> tasks, TaskDependencyGraph graph)` — 의존성 그래프 기반 실행 순서 토폴로지 정렬
- **상수**: `MAX_DEPENDENCY_DEPTH = 10`
- **테스트**: `DependencyResolverV2Test.testTopologicalSort()`
- **의존**: 없음

### B-064. Task Conflict Detector
- **파일**: `src/main/java/dev/aicompanion/mod/task/dependency/TaskConflictDetector.java`
- **추가**: `List<TaskConflict> detectConflicts(List<CompanionTask> tasks)` — 동일 자원/위치를 경쟁하는 태스크 충돌 감지
- **상수**: `CONFLICT_DISTANCE_THRESHOLD = 5`
- **테스트**: `TaskConflictDetectorTest.testSameBlockConflict()`
- **의존**: 없음

### B-065. Plan Merge Engine
- **파일**: `src/main/java/dev/aicompanion/mod/task/planning/PlanMergeEngine.java`
- **추가**: `PlanDag merge(PlanDag planA, PlanDag planB)` — 두 계획을 하나로 병합 (공통 태스크 중복 제거)
- **상수**: `MERGE_SIMILARITY_THRESHOLD = 0.8f`
- **테스트**: `PlanMergeEngineTest.testTwoMiningPlansMerged()`
- **의존**: B-051

### B-066. Plan Template Library
- **파일**: `src/main/java/dev/aicompanion/mod/task/template/PlanTemplateLibrary.java`
- **추가**: `Optional<PlanDag> findTemplate(String goalType)` / `void registerTemplate(String goalType, PlanDag template)` — 자주 사용하는 계획 템플릿 저장/조회
- **상수**: `MAX_TEMPLATES = 50`
- **테스트**: `PlanTemplateLibraryTest.testMiningTemplateFound()`
- **의존**: B-051

### B-067. Plan Version Controller
- **파일**: `src/main/java/dev/aicompanion/mod/task/version/PlanVersionController.java`
- **추가**: `int saveVersion(PlanDag dag)` / `PlanDag loadVersion(int versionId)` — 계획 버전 관리 (수정 이력 보존)
- **상수**: `MAX_PLAN_VERSIONS = 10`
- **테스트**: `PlanVersionControllerTest.testVersionSaveAndLoad()`
- **의존**: B-051

### B-068. Plan Comparator
- **파일**: `src/main/java/dev/aicompanion/mod/task/planning/PlanComparator.java`
- **추가**: `PlanDiff compare(PlanDag planA, PlanDag planB)` — 두 계획 간 차이 분석 (추가/제거/변경된 태스크)
- **상수**: `DIFF_MAX_ENTRIES = 100`
- **테스트**: `PlanComparatorTest.testDiffDetectsAddedTask()`
- **의존**: B-051

### B-069. Plan Optimizer
- **파일**: `src/main/java/dev/aicompanion/mod/task/optimization/PlanOptimizer.java`
- **추가**: `PlanDag optimize(PlanDag dag, OptimizationGoal goal)` — 시간/자원/위험 최소화 기준 계획 최적화
- **상수**: `OPTIMIZATION_MAX_ITERATIONS = 100`
- **테스트**: `PlanOptimizerTest.testTimeOptimization()`
- **의존**: B-051

### B-070. Plan Pre-Validator
- **파일**: `src/main/java/dev/aicompanion/mod/task/planning/PlanPreValidator.java`
- **추가**: `List<ValidationIssue> validate(PlanDag dag, CompanionEntity companion)` — 실행 전 계획 타당성 검증 (자원 부족, 접근 불가 등)
- **상수**: `VALIDATION_MAX_ISSUES = 20`
- **테스트**: `PlanPreValidatorTest.testMissingResourceDetected()`
- **의존**: B-054

### B-071. Execution Monitor
- **파일**: `src/main/java/dev/aicompanion/mod/task/monitoring/ExecutionMonitor.java`
- **추가**: `ExecutionState monitor(PlanDag dag, long currentTick)` — 실행 중인 계획의 실시간 상태 모니터링
- **상수**: `MONITOR_TICK_INTERVAL = 20`
- **테스트**: `ExecutionMonitorTest.testRunningTaskTracked()`
- **의존**: B-051

### B-072. Progress Percentage Calculator
- **파일**: `src/main/java/dev/aicompanion/mod/task/progress/ProgressPercentageCalculator.java`
- **추가**: `float calculateProgress(PlanDag dag)` — DAG 기반 전체 진행률 0.0-1.0 (가중치 적용)
- **상수**: `PROGRESS_WEIGHT_FACTOR = 1.0f`
- **테스트**: `ProgressPercentageCalculatorTest.testHalfCompletedPlan()`
- **의존**: B-051

### B-073. ETA Updater
- **파일**: `src/main/java/dev/aicompanion/mod/task/estimation/EtaUpdater.java`
- **추가**: `int updateEta(PlanDag dag, float currentProgress, long elapsedTicks)` — 실행 속도 기반 남은 시간 동적 업데이트
- **상수**: `ETA_SMOOTHING_FACTOR = 0.3f`
- **테스트**: `EtaUpdaterTest.testEtaDecreasesWithProgress()`
- **의존**: B-072

### B-074. Plan Pause/Resume Controller
- **파일**: `src/main/java/dev/aicompanion/mod/task/planning/PlanPauseResumeController.java`
- **추가**: `void pause(PlanDag dag)` / `void resume(PlanDag dag)` — 계획 일시정지/재개 (상태 보존)
- **상수**: `MAX_PAUSE_DURATION_TICKS = 12000`
- **테스트**: `PlanPauseResumeControllerTest.testPauseAndResume()`
- **의존**: B-051

### B-075. Cancel with Cleanup Handler
- **파일**: `src/main/java/dev/aicompanion/mod/task/cancel/CancelCleanupHandler.java`
- **추가**: `CleanupReport cancelWithCleanup(PlanDag dag, CompanionEntity companion)` — 계획 취소 시 설치된 블록 원복, 인벤토리 정리
- **상수**: `CLEANUP_MAX_BLOCKS = 100`
- **테스트**: `CancelCleanupHandlerTest.testBlocksRemovedOnCancel()`
- **의존**: B-060

### B-076. Plan History Logger
- **파일**: `src/main/java/dev/aicompanion/mod/task/history/PlanHistoryLogger.java`
- **추가**: `void logPlan(PlanDag dag, PlanOutcome outcome)` / `List<PlanRecord> getHistory(int limit)` — 실행된 계획 이력 기록
- **상수**: `PLAN_HISTORY_MAX = 100`
- **테스트**: `PlanHistoryLoggerTest.testSuccessPlanLogged()`
- **의존**: 없음

### B-077. Plan Success Rate Tracker
- **파일**: `src/main/java/dev/aicompanion/mod/task/stats/PlanSuccessRateTracker.java`
- **추가**: `float getSuccessRate(String planType)` — 계획 유형별 성공률 추적
- **상수**: `MIN_SAMPLES_FOR_RATE = 5`
- **테스트**: `PlanSuccessRateTrackerTest.testMiningPlanSuccessRate()`
- **의존**: B-076

### B-078. Plan Complexity Scorer
- **파일**: `src/main/java/dev/aicompanion/mod/task/analysis/PlanComplexityScorer.java`
- **추가**: `int scoreComplexity(PlanDag dag)` — 태스크 수, 의존성 깊이, 자원 종류 기반 복잡도 0-100
- **상수**: `COMPLEXITY_HIGH_THRESHOLD = 70`
- **테스트**: `PlanComplexityScorerTest.testSimpleMiningLowScore()`
- **의존**: B-051

### B-079. Plan Simplifier
- **파일**: `src/main/java/dev/aicompanion/mod/task/optimization/PlanSimplifier.java`
- **추가**: `PlanDag simplify(PlanDag dag, int targetComplexity)` — 복잡한 계획을 목표 복잡도로 단순화
- **상수**: `SIMPLIFY_MIN_TASKS = 2`
- **테스트**: `PlanSimplifierTest.testReduceComplexity()`
- **의존**: B-078

### B-080. Plan Branching (If-Then-Else)
- **파일**: `src/main/java/dev/aicompanion/mod/task/condition/PlanBranchNode.java`
- **추가**: `CompanionTask evaluate(PlanCondition condition, CompanionTask thenTask, CompanionTask elseTask)` — 조건 분기 노드 평가
- **상수**: `MAX_BRANCH_DEPTH = 5`
- **테스트**: `PlanBranchNodeTest.testTrueBranchSelected()`
- **의존**: 없음

### B-081. Conditional Step Executor
- **파일**: `src/main/java/dev/aicompanion/mod/task/condition/ConditionalStepExecutor.java`
- **추가**: `boolean shouldExecute(PlanCondition condition, CompanionEntity companion, ServerWorld world)` — 조건 스텝 실행 여부 판단
- **상수**: `CONDITION_EVAL_TIMEOUT_TICKS = 10`
- **테스트**: `ConditionalStepExecutorTest.testWeatherCondition()`
- **의존**: 없음

### B-082. Loop Step Controller
- **파일**: `src/main/java/dev/aicompanion/mod/task/condition/LoopStepController.java`
- **추가**: `boolean shouldContinueLoop(PlanCondition exitCondition, int currentIteration)` — 반복 스텝 종료 조건 평가
- **상수**: `LOOP_MAX_ITERATIONS = 100`
- **테스트**: `LoopStepControllerTest.testExitAfterMaxIterations()`
- **의존**: 없음

### B-083. Resource Reservation System
- **파일**: `src/main/java/dev/aicompanion/mod/task/resource/ResourceReservationSystem.java`
- **추가**: `boolean reserve(String taskId, String resourceType, int amount)` / `void release(String taskId)` — 태스크별 자원 예약/해제
- **상수**: `RESERVATION_TIMEOUT_TICKS = 6000`
- **테스트**: `ResourceReservationSystemTest.testReserveAndRelease()`
- **의존**: 없음

### B-084. Tool Requirement Checker
- **파일**: `src/main/java/dev/aicompanion/mod/task/resource/ToolRequirementChecker.java`
- **추가**: `ToolCheckResult checkTools(CompanionTask task, CompanionEntity companion)` — 태스크에 필요한 도구 보유 여부 확인
- **상수**: `TOOL_DURABILITY_MIN_PERCENT = 10`
- **테스트**: `ToolRequirementCheckerTest.testPickaxeRequired()`
- **의존**: 없음

### B-085. Location Requirement Validator
- **파일**: `src/main/java/dev/aicompanion/mod/task/resource/LocationRequirementValidator.java`
- **추가**: `boolean validateLocation(CompanionTask task, BlockPos currentPos, ServerWorld world)` — 태스크 실행 위치 도달 가능성 검증
- **상수**: `LOCATION_REACHABLE_TIMEOUT = 200`
- **테스트**: `LocationRequirementValidatorTest.testUnreachableLocationFails()`
- **의존**: 없음

### B-086. Weather Dependency Handler
- **파일**: `src/main/java/dev/aicompanion/mod/task/dependency/WeatherDependencyHandler.java`
- **추가**: `boolean isWeatherSuitable(CompanionTask task, ServerWorld world)` — 태스크의 날씨 조건 만족 여부 판단
- **상수**: `WEATHER_CHECK_INTERVAL_TICKS = 100`
- **테스트**: `WeatherDependencyHandlerTest.testRainBlocksBuilding()`
- **의존**: 없음

### B-087. Time-of-Day Dependency Handler
- **파일**: `src/main/java/dev/aicompanion/mod/task/dependency/TimeDependencyHandler.java`
- **추가**: `boolean isTimeSuitable(CompanionTask task, ServerWorld world)` — 주간/야간 조건 만족 여부 판단
- **상수**: `DAYTIME_START_TICK = 0`
- **테스트**: `TimeDependencyHandlerTest.testNightBlocksMining()`
- **의존**: 없음

### B-088. Prerequisite Validator
- **파일**: `src/main/java/dev/aicompanion/mod/task/dependency/PrerequisiteValidator.java`
- **추가**: `List<String> validatePrerequisites(CompanionTask task, CompanionEntity companion)` — 태스크 전제 조건 목록 검증, 미충족 항목 반환
- **상수**: `MAX_PREREQUISITES = 10`
- **테스트**: `PrerequisiteValidatorTest.testMissingToolDetected()`
- **의존**: 없음

### B-089. Task Output Specification
- **파일**: `src/main/java/dev/aicompanion/mod/task/planning/TaskOutputSpec.java`
- **추가**: `boolean validateOutput(CompanionTask task, TaskResult result)` — 태스크 결과가 출력 사양을 만족하는지 검증
- **상수**: `OUTPUT_TOLERANCE_PERCENT = 5`
- **테스트**: `TaskOutputSpecTest.testMiningOutputValidated()`
- **의존**: 없음

### B-090. Task Input Specification
- **파일**: `src/main/java/dev/aicompanion/mod/task/planning/TaskInputSpec.java`
- **추가**: `boolean validateInput(CompanionTask task, CompanionEntity companion)` — 태스크 시작 시 입력 자원/조건 만족 여부 검증
- **상수**: `INPUT_CHECK_STRICT = true`
- **테스트**: `TaskInputSpecTest.testMissingInputDetected()`
- **의존**: 없음

### B-091. Sub-Plan Extractor
- **파일**: `src/main/java/dev/aicompanion/mod/task/planning/SubPlanExtractor.java`
- **추가**: `PlanDag extractSubPlan(PlanDag fullPlan, String taskId)` — 전체 계획에서 특정 태스크와 의존성만 추출
- **상수**: `SUBPLAN_MAX_DEPTH = 5`
- **테스트**: `SubPlanExtractorTest.testExtractMiningSubPlan()`
- **의존**: B-051

### B-092. Plan Composer
- **파일**: `src/main/java/dev/aicompanion/mod/task/planning/PlanComposer.java`
- **추가**: `PlanDag compose(List<PlanDag> subPlans, List<TaskDependency> interDependencies)` — 하위 계획들을 상호 의존성과 함께 결합
- **상수**: `COMPOSE_MAX_SUBPLANS = 10`
- **테스트**: `PlanComposerTest.testTwoSubPlansComposed()`
- **의존**: B-051

### B-093. Task Scheduler v2
- **파일**: `src/main/java/dev/aicompanion/mod/task/scheduler/TaskSchedulerV2.java`
- **추가**: `Schedule createSchedule(List<CompanionTask> tasks, CompanionEntity companion, long startTick)` — 시간 슬롯 기반 태스크 스케줄 생성
- **상수**: `SCHEDULE_SLOT_TICKS = 200`
- **테스트**: `TaskSchedulerV2Test.testNonOverlappingSchedule()`
- **의존**: B-062

### B-094. Deadline Manager
- **파일**: `src/main/java/dev/aicompanion/mod/task/scheduler/DeadlineManager.java`
- **추가**: `void setDeadline(String taskId, long deadlineTick)` / `List<String> getOverdueTasks(long currentTick)` — 태스크 마감 시한 관리
- **상수**: `DEADLINE_WARNING_TICKS = 600`
- **테스트**: `DeadlineManagerTest.testOverdueTaskDetected()`
- **의존**: 없음

### B-095. Buffer Time Allocator
- **파일**: `src/main/java/dev/aicompanion/mod/task/scheduler/BufferTimeAllocator.java`
- **추가**: `int allocateBuffer(CompanionTask task, float riskFactor)` — 위험도 기반 태스크 간 버퍼 시간 할당
- **상수**: `MIN_BUFFER_TICKS = 20`
- **테스트**: `BufferTimeAllocatorTest.testHighRiskMoreBuffer()`
- **의존**: 없음

### B-096. Plan Risk Assessor
- **파일**: `src/main/java/dev/aicompanion/mod/task/analysis/PlanRiskAssessor.java`
- **추가**: `RiskAssessment assessRisk(PlanDag dag, CompanionEntity companion, ServerWorld world)` — 계획 전체의 위험 요소 평가
- **상수**: `RISK_ACCEPTABLE_THRESHOLD = 0.4f`
- **테스트**: `PlanRiskAssessorTest.testNetherPlanHighRisk()`
- **의존**: B-051

### B-097. Alternative Plan Generator
- **파일**: `src/main/java/dev/aicompanion/mod/task/planning/AlternativePlanGenerator.java`
- **추가**: `List<PlanDag> generateAlternatives(PlanDag original, int maxAlternatives)` — 원본 계획의 대안 목록 생성
- **상수**: `MAX_ALTERNATIVES = 3`
- **테스트**: `AlternativePlanGeneratorTest.testTwoAlternativesGenerated()`
- **의존**: B-051

### B-098. Alternative Plan Selector
- **파일**: `src/main/java/dev/aicompanion/mod/task/planning/AlternativePlanSelector.java`
- **추가**: `PlanDag selectBest(List<PlanDag> alternatives, SelectionCriteria criteria)` — 비용/시간/위험 기준 최적 대안 선택
- **상수**: `SELECTION_WEIGHT_TIME = 0.4f`
- **테스트**: `AlternativePlanSelectorTest.testCheapestSelected()`
- **의존**: B-097

### B-099. Emergency Plan Activator
- **파일**: `src/main/java/dev/aicompanion/mod/task/planning/EmergencyPlanActivator.java`
- **추가**: `void activateEmergency(CompanionEntity companion, EmergencyType type)` — 긴급 상황별 사전 정의 계획 즉시 활성화
- **상수**: `EMERGENCY_PRIORITY_BOOST = 100`
- **테스트**: `EmergencyPlanActivatorTest.testCombatEmergencyActivated()`
- **의존**: 없음

### B-100. Plan Transition Handler
- **파일**: `src/main/java/dev/aicompanion/mod/task/planning/PlanTransitionHandler.java`
- **추가**: `TransitionResult transition(PlanDag from, PlanDag to, CompanionEntity companion)` — 한 계획에서 다른 계획으로 매끄러운 전환
- **상수**: `TRANSITION_GRACE_TICKS = 40`
- **테스트**: `PlanTransitionHandlerTest.testSmoothTransition()`
- **의존**: 없음

### B-101. Idle Plan Template
- **파일**: `src/main/java/dev/aicompanion/mod/task/template/IdlePlanTemplate.java`
- **추가**: `PlanDag createIdlePlan(CompanionEntity companion, ServerWorld world)` — 유휴 시 자동 행동 계획 (둘러보기, 정리, 보고)
- **상수**: `IDLE_PLAN_DURATION_TICKS = 600`
- **테스트**: `IdlePlanTemplateTest.testIdlePlanCreated()`
- **의존**: 없음

### B-102. Patrol Plan Template
- **파일**: `src/main/java/dev/aicompanion/mod/task/template/PatrolPlanTemplate.java`
- **추가**: `PlanDag createPatrolPlan(List<BlockPos> waypoints, int loopCount)` — 순찰 경로 계획 생성
- **상수**: `PATROL_DEFAULT_LOOPS = 3`
- **테스트**: `PatrolPlanTemplateTest.testPatrolWithWaypoints()`
- **의존**: 없음

### B-103. Exploration Plan Template
- **파일**: `src/main/java/dev/aicompanion/mod/task/template/ExplorationPlanTemplate.java`
- **추가**: `PlanDag createExplorationPlan(BlockPos center, int radius, ServerWorld world)` — 미탐사 영역 체계적 탐색 계획
- **상수**: `EXPLORE_CHUNK_SIZE = 16`
- **테스트**: `ExplorationPlanTemplateTest.testExplorationPlanCoversArea()`
- **의존**: 없음

### B-104. Supply Run Plan Template
- **파일**: `src/main/java/dev/aicompanion/mod/task/template/SupplyRunPlanTemplate.java`
- **추가**: `PlanDag createSupplyRun(BlockPos storagePos, List<String> neededItems, CompanionEntity companion)` — 보급 왕복 계획 (자원 수집->거점 복귀)
- **상수**: `SUPPLY_RUN_MAX_ITEMS = 27`
- **테스트**: `SupplyRunPlanTemplateTest.testSupplyRunCreated()`
- **의존**: 없음

### B-105. Building Plan Template
- **파일**: `src/main/java/dev/aicompanion/mod/task/template/BuildingPlanTemplate.java`
- **추가**: `PlanDag createBuildPlan(String structureType, BlockPos location, CompanionEntity companion)` — 건축 계획 (자원 수집->토대->벽->지붕)
- **상수**: `BUILD_PHASE_COUNT = 4`
- **테스트**: `BuildingPlanTemplateTest.testHousePlanCreated()`
- **의존**: 없음

### B-106. Mining Plan Template
- **파일**: `src/main/java/dev/aicompanion/mod/task/template/MiningPlanTemplate.java`
- **추가**: `PlanDag createMiningPlan(String oreType, int targetCount, CompanionEntity companion)` — 채굴 계획 (도구 확인->이동->채굴->귀환)
- **상수**: `MINING_STRIP_LENGTH = 50`
- **테스트**: `MiningPlanTemplateTest.testIronMiningPlan()`
- **의존**: 없음

### B-107. Farming Plan Template
- **파일**: `src/main/java/dev/aicompanion/mod/task/template/FarmingPlanTemplate.java`
- **추가**: `PlanDag createFarmingPlan(String cropType, BlockPos farmPos, CompanionEntity companion)` — 농업 계획 (경작->파종->관수->수확)
- **상수**: `FARM_DEFAULT_SIZE = 9`
- **테스트**: `FarmingPlanTemplateTest.testWheatFarmPlan()`
- **의존**: 없음

### B-108. Trading Plan Template
- **파일**: `src/main/java/dev/aicompanion/mod/task/template/TradingPlanTemplate.java`
- **추가**: `PlanDag createTradingPlan(BlockPos villagePos, List<String> desiredItems, CompanionEntity companion)` — 거래 계획 (이동->주민 탐색->거래->귀환)
- **상수**: `TRADE_MAX_ATTEMPTS = 5`
- **테스트**: `TradingPlanTemplateTest.testEmeraldTradePlan()`
- **의존**: 없음

### B-109. Combat Preparation Plan Template
- **파일**: `src/main/java/dev/aicompanion/mod/task/template/CombatPrepPlanTemplate.java`
- **추가**: `PlanDag createCombatPrepPlan(String targetType, CompanionEntity companion)` — 전투 준비 계획 (장비 확인->포션->식량->이동)
- **상수**: `COMBAT_PREP_MIN_FOOD = 10`
- **테스트**: `CombatPrepPlanTemplateTest.testWitherPrepPlan()`
- **의존**: 없음

### B-110. Base Improvement Plan Template
- **파일**: `src/main/java/dev/aicompanion/mod/task/template/BaseImprovementPlanTemplate.java`
- **추가**: `PlanDag createImprovementPlan(BlockPos baseCenter, CompanionEntity companion, ServerWorld world)` — 거점 개선 계획 (조명->방어->저장->장식)
- **상수**: `IMPROVEMENT_SCAN_RADIUS = 16`
- **테스트**: `BaseImprovementPlanTemplateTest.testLightingImprovementIncluded()`
- **의존**: A-004

---

## C. 자율 행동 엔진 (111-170)

### C-111. Proactive Suggestion Scorer
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/ProactiveSuggestionScorer.java`
- **추가**: `float scoreSuggestion(SuggestionType type, CompanionEntity companion, ServerWorld world)` — 자발적 제안의 적절성 점수 0.0-1.0
- **상수**: `SUGGESTION_THRESHOLD = 0.6f`
- **테스트**: `ProactiveSuggestionScorerTest.testHarvestSuggestionHighScore()`
- **의존**: 없음

### C-112. Autonomous Repair Detector
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutonomousRepairDetector.java`
- **추가**: `List<RepairTarget> detectRepairTargets(ServerWorld world, BlockPos center, int radius)` — 파손된 구조물/울타리/조명 감지
- **상수**: `REPAIR_SCAN_RADIUS = 24`
- **테스트**: `AutonomousRepairDetectorTest.testBrokenFenceDetected()`
- **의존**: 없음

### C-113. Perimeter Patrol Scheduler
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/PerimeterPatrolScheduler.java`
- **추가**: `PatrolSchedule schedulePatrol(BlockPos baseCenter, int perimeterRadius, long currentTick)` — 주기적 경계 순찰 스케줄 생성
- **상수**: `PATROL_INTERVAL_TICKS = 6000`
- **테스트**: `PerimeterPatrolSchedulerTest.testPatrolScheduleCreated()`
- **의존**: 없음

### C-114. Harvest Trigger Evaluator
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/HarvestTriggerEvaluator.java`
- **추가**: `boolean shouldHarvest(ServerWorld world, BlockPos farmArea, int radius)` — 수확 가능한 작물 비율 기반 자동 수확 트리거
- **상수**: `HARVEST_TRIGGER_PERCENT = 60`
- **테스트**: `HarvestTriggerEvaluatorTest.testMatureCropsTrigger()`
- **의존**: A-028

### C-115. Item Cleanup Radius Scanner
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/ItemCleanupScanner.java`
- **추가**: `List<ItemEntity> scanDroppedItems(ServerWorld world, BlockPos center, int radius)` — 바닥 아이템 수집 대상 탐지
- **상수**: `CLEANUP_RADIUS = 16`
- **테스트**: `ItemCleanupScannerTest.testDroppedItemsFound()`
- **의존**: 없음

### C-116. Dark Area Scout Trigger
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/DarkAreaScoutTrigger.java`
- **추가**: `Optional<BlockPos> findDarkArea(ServerWorld world, BlockPos center, int radius)` — 조명 부족 영역 발견 시 정찰 트리거
- **상수**: `DARK_AREA_THRESHOLD = 4`
- **테스트**: `DarkAreaScoutTriggerTest.testDarkCaveFound()`
- **의존**: A-015

### C-117. Profitable Trade Detector
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/ProfitableTradeDetector.java`
- **추가**: `List<TradeOffer> findProfitableTrades(ServerWorld world, BlockPos center, int radius)` — 이익이 되는 주민 거래 감지
- **상수**: `TRADE_PROFIT_THRESHOLD = 2`
- **테스트**: `ProfitableTradeDetectorTest.testGoodTradeDetected()`
- **의존**: 없음

### C-118. Needed Item Crafting Trigger
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/NeededItemCraftingTrigger.java`
- **추가**: `Optional<String> checkNeededCrafting(CompanionEntity companion, List<String> priorityItems)` — 부족한 필수 아이템 제작 트리거
- **상수**: `CRAFTING_CHECK_INTERVAL = 600`
- **테스트**: `NeededItemCraftingTriggerTest.testTorchCraftingTriggered()`
- **의존**: 없음

### C-119. Idle Creative Building Trigger
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/IdleCreativeBuildTrigger.java`
- **추가**: `Optional<BuildIdea> suggestIdleBuild(CompanionEntity companion, ServerWorld world)` — 유휴 시 창의적 소규모 건축 제안
- **상수**: `IDLE_BUILD_MIN_TICKS = 1200`
- **테스트**: `IdleCreativeBuildTriggerTest.testFlowerGardenSuggested()`
- **의존**: 없음

### C-120. Initiative Confidence Threshold
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/InitiativeConfidenceGate.java`
- **추가**: `boolean shouldTakeInitiative(float confidenceLevel, float actionRisk)` — 자신감 대비 위험도로 자율 행동 여부 결정
- **상수**: `INITIATIVE_MIN_CONFIDENCE = 0.4f`
- **테스트**: `InitiativeConfidenceGateTest.testLowConfidenceNoInitiative()`
- **의존**: 없음

### C-121. Danger Flee/Fight Decision
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/DangerFleeOrFightDecider.java`
- **추가**: `DecisionType decide(CompanionEntity companion, int threatScore, float healthPercent)` — 위협 점수와 체력 기반 도주/전투 결정 (FLEE/FIGHT/HIDE)
- **상수**: `FLEE_HEALTH_THRESHOLD = 0.3f`
- **테스트**: `DangerFleeOrFightDeciderTest.testLowHealthFlees()`
- **의존**: A-002

### C-122. Auto Food Consumption
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoFoodConsumer.java`
- **추가**: `Optional<ItemStack> selectFood(CompanionEntity companion, int hungerLevel)` — 허기 레벨에 따라 최적 음식 자동 선택
- **상수**: `AUTO_EAT_HUNGER_THRESHOLD = 14`
- **테스트**: `AutoFoodConsumerTest.testBestFoodSelected()`
- **의존**: 없음

### C-123. Auto Tool Switcher
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoToolSwitcher.java`
- **추가**: `Optional<Integer> selectBestTool(CompanionEntity companion, Block targetBlock)` — 대상 블록에 최적 도구 자동 전환
- **상수**: `TOOL_SWITCH_COOLDOWN_TICKS = 5`
- **테스트**: `AutoToolSwitcherTest.testPickaxeForStone()`
- **의존**: 없음

### C-124. Auto Torch in Dark
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoTorchPlacer.java`
- **추가**: `Optional<BlockPos> findTorchPlacement(CompanionEntity companion, ServerWorld world)` — 어두운 영역에 자동 횃불 설치 위치 결정
- **상수**: `TORCH_LIGHT_THRESHOLD = 5`
- **테스트**: `AutoTorchPlacerTest.testDarkAreaTorchPlaced()`
- **의존**: 없음

### C-125. Auto Door Closing at Night
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoDoorCloser.java`
- **추가**: `List<BlockPos> findOpenDoors(ServerWorld world, BlockPos center, int radius)` — 야간 열린 문 감지 및 닫기 대상 반환
- **상수**: `DOOR_CHECK_RADIUS = 16`
- **테스트**: `AutoDoorCloserTest.testOpenDoorAtNightDetected()`
- **의존**: A-005

### C-126. Auto Bed Seeker
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoBedSeeker.java`
- **추가**: `Optional<BlockPos> findNearestBed(ServerWorld world, BlockPos pos, int radius)` — 야간 가장 가까운 침대 탐색
- **상수**: `BED_SEARCH_RADIUS = 32`
- **테스트**: `AutoBedSeekerTest.testBedFound()`
- **의존**: 없음

### C-127. Auto Shelter in Rain
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoShelterSeeker.java`
- **추가**: `Optional<BlockPos> findShelter(ServerWorld world, BlockPos pos, int radius)` — 비/눈 시 가장 가까운 지붕 아래 위치 탐색
- **상수**: `SHELTER_SEARCH_RADIUS = 24`
- **테스트**: `AutoShelterSeekerTest.testShelterFoundInRain()`
- **의존**: A-020

### C-128. Auto Mob Avoidance Path
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoMobAvoidancePath.java`
- **추가**: `List<BlockPos> calculateAvoidancePath(CompanionEntity companion, List<LivingEntity> hostiles, BlockPos destination)` — 적대 몹 회피 경로 계산
- **상수**: `AVOIDANCE_MIN_DISTANCE = 8`
- **테스트**: `AutoMobAvoidancePathTest.testPathAvoidsCreeper()`
- **의존**: 없음

### C-129. Auto Resource Opportunity
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoResourceOpportunity.java`
- **추가**: `Optional<ResourceOpportunity> detectOpportunity(CompanionEntity companion, ServerWorld world, int radius)` — 이동 경로 주변 자원 수집 기회 감지
- **상수**: `OPPORTUNITY_DETOUR_MAX = 10`
- **테스트**: `AutoResourceOpportunityTest.testSurfaceOreDetected()`
- **의존**: 없음

### C-130. Auto Chest Organization
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoChestOrganizer.java`
- **추가**: `OrganizationPlan planOrganization(ServerWorld world, BlockPos chestPos)` — 상자 내용물 분류 정리 계획 생성
- **상수**: `ORGANIZE_CATEGORY_COUNT = 6`
- **테스트**: `AutoChestOrganizerTest.testItemsCategorized()`
- **의존**: 없음

### C-131. Auto Furnace Fuel Manager
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoFurnaceFuelManager.java`
- **추가**: `boolean shouldRefuel(ServerWorld world, BlockPos furnacePos)` / `Optional<ItemStack> selectFuel(CompanionEntity companion)` — 화로 연료 부족 감지 및 최적 연료 선택
- **상수**: `FUEL_LOW_THRESHOLD = 1`
- **테스트**: `AutoFurnaceFuelManagerTest.testCoalSelectedAsFuel()`
- **의존**: 없음

### C-132. Auto Garden Concept
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoGardenPlanner.java`
- **추가**: `GardenPlan planGarden(ServerWorld world, BlockPos center, int size)` — 꽃/작물 배치 패턴 정원 계획 생성
- **상수**: `GARDEN_MIN_SIZE = 3`
- **테스트**: `AutoGardenPlannerTest.testFlowerGardenPlan()`
- **의존**: 없음

### C-133. Auto Animal Feeding
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoAnimalFeeder.java`
- **추가**: `List<AnimalFeedAction> planFeeding(ServerWorld world, BlockPos penPos, int radius)` — 배고픈 동물 감지 및 먹이 주기 계획
- **상수**: `FEED_CHECK_RADIUS = 16`
- **테스트**: `AutoAnimalFeederTest.testHungryCowDetected()`
- **의존**: 없음

### C-134. Auto Replanting
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoReplanter.java`
- **추가**: `List<BlockPos> findReplantTargets(ServerWorld world, BlockPos farmCenter, int radius)` — 수확 후 빈 밭 재파종 대상 탐지
- **상수**: `REPLANT_SCAN_RADIUS = 12`
- **테스트**: `AutoReplanterTest.testEmptyFarmlandDetected()`
- **의존**: 없음

### C-135. Auto Bridge at Gaps
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoBridgeBuilder.java`
- **추가**: `Optional<BridgePlan> planBridge(ServerWorld world, BlockPos gapStart, BlockPos gapEnd)` — 이동 경로의 틈새에 자동 다리 건설 계획
- **상수**: `BRIDGE_MAX_LENGTH = 10`
- **테스트**: `AutoBridgeBuilderTest.testGapBridgePlanned()`
- **의존**: 없음

### C-136. Auto Stairs at Cliffs
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoStairBuilder.java`
- **추가**: `Optional<StairPlan> planStairs(ServerWorld world, BlockPos cliffBase, int heightDiff)` — 절벽에 자동 계단 건설 계획
- **상수**: `STAIR_MAX_HEIGHT = 15`
- **테스트**: `AutoStairBuilderTest.testCliffStairPlanned()`
- **의존**: 없음

### C-137. Auto Cave Lighting
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoCaveLighter.java`
- **추가**: `List<BlockPos> planLighting(ServerWorld world, BlockPos caveEntrance, int depth)` — 동굴 진입 시 자동 조명 설치 위치 계획
- **상수**: `CAVE_LIGHT_INTERVAL = 8`
- **테스트**: `AutoCaveLighterTest.testLightingPositionsPlanned()`
- **의존**: A-015

### C-138. Auto Marking Explored Areas
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoExploredMarker.java`
- **추가**: `void markExplored(BlockPos pos, long gameTick)` / `boolean isExplored(BlockPos pos)` — 탐사 완료 영역 표시
- **상수**: `EXPLORED_CHUNK_RESOLUTION = 16`
- **테스트**: `AutoExploredMarkerTest.testAreaMarkedExplored()`
- **의존**: 없음

### C-139. Auto Return When Inventory Full
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoReturnOnFull.java`
- **추가**: `boolean shouldReturn(CompanionEntity companion)` / `Optional<BlockPos> findNearestStorage(CompanionEntity companion)` — 인벤토리 가득 시 자동 귀환 판단
- **상수**: `INVENTORY_FULL_THRESHOLD = 2`
- **테스트**: `AutoReturnOnFullTest.testReturnWhenTwoSlotsLeft()`
- **의존**: 없음

### C-140. Auto Depositing Items
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoDepositor.java`
- **추가**: `DepositPlan planDeposit(CompanionEntity companion, BlockPos storagePos)` — 아이템 분류별 자동 저장 계획
- **상수**: `DEPOSIT_KEEP_ESSENTIALS = true`
- **테스트**: `AutoDepositorTest.testOresDeposited()`
- **의존**: 없음

### C-141. Auto Restocking
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoRestocker.java`
- **추가**: `RestockPlan planRestock(CompanionEntity companion, BlockPos storagePos, List<String> essentialItems)` — 필수 아이템 자동 보충 계획
- **상수**: `RESTOCK_MIN_TORCH = 16`
- **테스트**: `AutoRestockerTest.testTorchRestocked()`
- **의존**: 없음

### C-142. Auto Reporting Discoveries
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoDiscoveryReporter.java`
- **추가**: `Optional<String> generateReport(DiscoveryType type, BlockPos location)` — 발견 사항 status code 형태로 자동 보고
- **상수**: `REPORT_COOLDOWN_TICKS = 200`
- **테스트**: `AutoDiscoveryReporterTest.testVillageDiscoveryReported()`
- **의존**: 없음

### C-143. Auto Danger Warning
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoDangerWarner.java`
- **추가**: `Optional<String> generateWarning(CompanionEntity companion, int threatScore)` — 위험 감지 시 플레이어에게 status code 경고
- **상수**: `WARNING_THREAT_THRESHOLD = 50`
- **테스트**: `AutoDangerWarnerTest.testHighThreatWarning()`
- **의존**: A-002

### C-144. Auto Milestone Celebration
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoMilestoneCelebrator.java`
- **추가**: `Optional<String> celebrate(String milestoneType, int value)` — 마일스톤 달성 시 축하 status code 생성
- **상수**: `CELEBRATION_COOLDOWN_TICKS = 1200`
- **테스트**: `AutoMilestoneCelebratorTest.testFirstDiamondCelebration()`
- **의존**: 없음

### C-145. Auto Boredom Expression
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoBoredomExpressor.java`
- **추가**: `Optional<String> expressBoredom(long idleTicks, float curiosityLevel)` — 장시간 유휴 시 지루함 표현 status code
- **상수**: `BOREDOM_IDLE_THRESHOLD_TICKS = 2400`
- **테스트**: `AutoBoredomExpressorTest.testLongIdleBoredom()`
- **의존**: 없음

### C-146. Auto Seek Player When Lonely
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoPlayerSeeker.java`
- **추가**: `boolean shouldSeekPlayer(CompanionEntity companion, long ticksAlone, float distanceToPlayer)` — 고립 시간 기반 플레이어 찾기 결정
- **상수**: `LONELY_THRESHOLD_TICKS = 3600`
- **테스트**: `AutoPlayerSeekerTest.testLongAloneSeeksPlayer()`
- **의존**: 없음

### C-147. Auto Combat Practice When Idle
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoCombatPractice.java`
- **추가**: `Optional<PracticePlan> planPractice(CompanionEntity companion, ServerWorld world)` — 유휴 시 무해한 대상으로 전투 연습 계획
- **상수**: `PRACTICE_COOLDOWN_TICKS = 6000`
- **테스트**: `AutoCombatPracticeTest.testPracticePlanCreated()`
- **의존**: 없음

### C-148. Auto Inventory Organizer
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoInventoryOrganizer.java`
- **추가**: `OrganizationResult organize(CompanionEntity companion)` — 인벤토리 아이템 카테고리별 자동 정렬
- **상수**: `ORGANIZE_COOLDOWN_TICKS = 1200`
- **테스트**: `AutoInventoryOrganizerTest.testToolsGrouped()`
- **의존**: 없음

### C-149. Auto Scouting Ahead
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoScoutAhead.java`
- **추가**: `ScoutReport scoutAhead(CompanionEntity companion, BlockPos destination, int scoutDistance)` — 목적지 방향 선행 정찰 및 위험 보고
- **상수**: `SCOUT_DISTANCE = 32`
- **테스트**: `AutoScoutAheadTest.testDangerAheadReported()`
- **의존**: 없음

### C-150. Auto Checking Behind
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoRearChecker.java`
- **추가**: `Optional<String> checkBehind(CompanionEntity companion, ServerWorld world)` — 후방 위협 주기적 확인
- **상수**: `REAR_CHECK_INTERVAL_TICKS = 100`
- **테스트**: `AutoRearCheckerTest.testCreeperBehindDetected()`
- **의존**: 없음

### C-151. Auto Gathering Dropped Items
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoDropGatherer.java`
- **추가**: `List<ItemEntity> findNearbyDrops(CompanionEntity companion, int radius)` — 근처 드롭 아이템 자동 수집 대상 탐지
- **상수**: `DROP_GATHER_RADIUS = 8`
- **테스트**: `AutoDropGathererTest.testDroppedSwordGathered()`
- **의존**: 없음

### C-152. Auto Mining Surface Ores
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoSurfaceOreMiner.java`
- **추가**: `List<BlockPos> findSurfaceOres(ServerWorld world, BlockPos center, int radius)` — 지표 노출 광석 자동 채굴 대상 탐지
- **상수**: `SURFACE_ORE_RADIUS = 12`
- **테스트**: `AutoSurfaceOreMinerTest.testExposedIronFound()`
- **의존**: 없음

### C-153. Auto Collecting Flowers
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoFlowerCollector.java`
- **추가**: `List<BlockPos> findFlowers(ServerWorld world, BlockPos center, int radius)` — 이동 경로 주변 꽃 자동 수집
- **상수**: `FLOWER_COLLECT_RADIUS = 6`
- **테스트**: `AutoFlowerCollectorTest.testPoppyCollected()`
- **의존**: 없음

### C-154. Auto Noting Structures
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoStructureNoter.java`
- **추가**: `Optional<String> noteStructure(ServerWorld world, BlockPos pos, int radius)` — 발견 구조물 자동 기록 status code 생성
- **상수**: `STRUCTURE_NOTE_RADIUS = 64`
- **테스트**: `AutoStructureNoterTest.testTempleNoted()`
- **의존**: A-017

### C-155. Auto Remembering Death Locations
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoDeathLocationMemory.java`
- **추가**: `void recordDeath(BlockPos deathPos, String cause, long gameTick)` / `List<DeathRecord> getDeathLocations()` — 사망 위치와 원인 자동 기록
- **상수**: `DEATH_MEMORY_MAX = 10`
- **테스트**: `AutoDeathLocationMemoryTest.testDeathRecorded()`
- **의존**: 없음

### C-156. Auto Avoiding Known Traps
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoTrapAvoider.java`
- **추가**: `boolean isNearKnownTrap(BlockPos pos, List<BlockPos> knownTraps, int safeDistance)` — 기록된 함정 위치 회피 판단
- **상수**: `TRAP_SAFE_DISTANCE = 5`
- **테스트**: `AutoTrapAvoiderTest.testTrapAvoided()`
- **의존**: 없음

### C-157. Auto Following Roads
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoRoadFollower.java`
- **추가**: `Optional<List<BlockPos>> findRoad(ServerWorld world, BlockPos pos, int searchRadius)` — 길/경로 블록 패턴 탐지 및 따라가기
- **상수**: `ROAD_SEARCH_RADIUS = 8`
- **테스트**: `AutoRoadFollowerTest.testPathBlocksDetected()`
- **의존**: 없음

### C-158. Auto Using Maps
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoMapUser.java`
- **추가**: `boolean hasMap(CompanionEntity companion)` / `Optional<BlockPos> getMapCenter(ItemStack mapItem)` — 보유 지도 활용하여 탐색 범위 결정
- **상수**: `MAP_USE_COOLDOWN_TICKS = 600`
- **테스트**: `AutoMapUserTest.testMapCenterExtracted()`
- **의존**: 없음

### C-159. Auto Investigating Sounds
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoSoundInvestigator.java`
- **추가**: `Optional<BlockPos> investigateSound(String soundType, BlockPos sourcePos, float confidence)` — 특이한 소리 감지 시 조사 대상 위치 결정
- **상수**: `INVESTIGATE_CONFIDENCE_MIN = 0.5f`
- **테스트**: `AutoSoundInvestigatorTest.testExplosionSoundInvestigated()`
- **의존**: A-014

### C-160. Auto Responding to Explosions
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoExplosionResponder.java`
- **추가**: `ExplosionResponse planResponse(BlockPos explosionPos, float power, CompanionEntity companion)` — 폭발 발생 시 대응 행동 결정 (확인/도주/수리)
- **상수**: `EXPLOSION_SAFE_DISTANCE = 16`
- **테스트**: `AutoExplosionResponderTest.testNearbyExplosionFleeResponse()`
- **의존**: 없음

### C-161. Auto Protecting Crops
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoCropProtector.java`
- **추가**: `List<BlockPos> findThreatenedCrops(ServerWorld world, BlockPos farmCenter, int radius)` — 몹/물 등에 위협받는 작물 감지
- **상수**: `CROP_PROTECT_RADIUS = 16`
- **테스트**: `AutoCropProtectorTest.testMobNearCropsDetected()`
- **의존**: 없음

### C-162. Auto Defending Livestock
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoLivestockDefender.java`
- **추가**: `Optional<LivingEntity> findThreateningMob(ServerWorld world, BlockPos penCenter, int radius)` — 가축 근처 위협 몹 감지
- **상수**: `LIVESTOCK_DEFEND_RADIUS = 24`
- **테스트**: `AutoLivestockDefenderTest.testWolfNearSheepDetected()`
- **의존**: 없음

### C-163. Auto Monitoring Food Supply
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoFoodSupplyMonitor.java`
- **추가**: `FoodSupplyStatus checkFoodSupply(CompanionEntity companion)` — 보유 식량 현황 및 부족 경고
- **상수**: `FOOD_LOW_THRESHOLD = 4`
- **테스트**: `AutoFoodSupplyMonitorTest.testLowFoodWarning()`
- **의존**: 없음

### C-164. Auto Crafting Arrows
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoArrowCrafter.java`
- **추가**: `boolean shouldCraftArrows(CompanionEntity companion)` / `int calculateCraftableArrows(CompanionEntity companion)` — 화살 부족 시 자동 제작 판단
- **상수**: `ARROW_LOW_THRESHOLD = 16`
- **테스트**: `AutoArrowCrafterTest.testLowArrowsCraftTriggered()`
- **의존**: 없음

### C-165. Auto Repairing Tools
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoToolRepairer.java`
- **추가**: `Optional<RepairAction> planRepair(CompanionEntity companion)` — 내구도 낮은 도구 자동 수리 계획 (모루/재료 필요)
- **상수**: `REPAIR_DURABILITY_THRESHOLD = 0.1f`
- **테스트**: `AutoToolRepairerTest.testPickaxeRepairPlanned()`
- **의존**: A-032

### C-166. Auto Enchanting Priority
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoEnchantPrioritizer.java`
- **추가**: `Optional<EnchantPlan> prioritizeEnchant(CompanionEntity companion, int xpLevel)` — XP 레벨 기반 최적 인챈트 대상 선택
- **상수**: `ENCHANT_MIN_XP_LEVEL = 15`
- **테스트**: `AutoEnchantPrioritizerTest.testPickaxeEnchantPrioritized()`
- **의존**: 없음

### C-167. Auto Brewing Priority
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoBrewingPrioritizer.java`
- **추가**: `Optional<BrewPlan> prioritizeBrew(CompanionEntity companion, ServerWorld world)` — 상황에 맞는 최적 포션 양조 대상 선택
- **상수**: `BREW_CHECK_INTERVAL = 3000`
- **테스트**: `AutoBrewingPrioritizerTest.testHealingPotionPrioritized()`
- **의존**: 없음

### C-168. Auto Placing Signs
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoSignPlacer.java`
- **추가**: `Optional<SignPlacement> planSign(String message, BlockPos location)` — 중요 위치에 표지판 자동 설치 계획
- **상수**: `SIGN_MAX_TEXT_LENGTH = 15`
- **테스트**: `AutoSignPlacerTest.testMineEntranceSignPlanned()`
- **의존**: 없음

### C-169. Auto Mapping Progress
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoMappingProgress.java`
- **추가**: `float getExplorationPercent(BlockPos center, int radius)` / `List<BlockPos> getUnexploredChunks(BlockPos center, int radius)` — 탐색 진행률 및 미탐사 영역 보고
- **상수**: `MAP_CHUNK_RADIUS = 8`
- **테스트**: `AutoMappingProgressTest.testExplorationPercentCalculated()`
- **의존**: C-138

### C-170. Auto Daily Routine
- **파일**: `src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java`
- **추가**: `DailyPlan generateRoutine(CompanionEntity companion, ServerWorld world, long dayStartTick)` — 게임 하루 단위 자동 루틴 생성 (아침:작업, 낮:탐색, 저녁:정리, 밤:경비)
- **상수**: `ROUTINE_MORNING_TICK = 0`
- **테스트**: `AutoDailyRoutineTest.testRoutineHasFourPhases()`
- **의존**: 없음

---

## D. 학습 엔진 v2 (171-230)

### D-171. Positive Feedback Detector
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/PositiveFeedbackDetector.java`
- **추가**: `boolean isPositive(String statusCode)` — status code에서 긍정적 피드백 패턴 탐지
- **상수**: `POSITIVE_PATTERNS_COUNT = 8`
- **테스트**: `PositiveFeedbackDetectorTest.testSuccessCodeDetected()`
- **의존**: 없음

### D-172. Negative Feedback Detector
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/NegativeFeedbackDetector.java`
- **추가**: `boolean isNegative(String statusCode)` — status code에서 부정적 피드백 패턴 탐지
- **상수**: `NEGATIVE_PATTERNS_COUNT = 8`
- **테스트**: `NegativeFeedbackDetectorTest.testFailureCodeDetected()`
- **의존**: 없음

### D-173. Pattern Generalizer
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/PatternGeneralizer.java`
- **추가**: `Optional<GeneralizedPattern> generalize(List<ActionOutcome> outcomes, int minSamples)` — 여러 결과에서 일반화된 패턴 추출
- **상수**: `GENERALIZE_MIN_SAMPLES = 5`
- **테스트**: `PatternGeneralizerTest.testMiningPatternGeneralized()`
- **의존**: 없음

### D-174. Failure Root Cause Analyzer
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/FailureRootCauseAnalyzer.java`
- **추가**: `RootCause analyze(CompanionTask failedTask, FailureReason reason, Map<String, Object> context)` — 실패 근본 원인 분석 (자원/위치/시간/능력 부족)
- **상수**: `ANALYSIS_CONTEXT_KEYS = 10`
- **테스트**: `FailureRootCauseAnalyzerTest.testToolBreakageCause()`
- **의존**: 없음

### D-175. Skill Level Tracker
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/SkillLevelTracker.java`
- **추가**: `int getSkillLevel(String skillName)` / `void recordOutcome(String skillName, boolean success)` — 기술별 숙련도 레벨 (0-100) 추적
- **상수**: `SKILL_MAX_LEVEL = 100`
- **테스트**: `SkillLevelTrackerTest.testMiningSkillIncrease()`
- **의존**: 없음

### D-176. Competency Self-Assessment
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/CompetencySelfAssessor.java`
- **추가**: `CompetencyReport selfAssess(Map<String, Integer> skillLevels)` — 전체 역량 자가 평가 보고서 생성
- **상수**: `COMPETENCY_CATEGORIES = 6`
- **테스트**: `CompetencySelfAssessorTest.testOverallCompetencyCalculated()`
- **의존**: D-175

### D-177. Learning Rate Adapter
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningRateAdapter.java`
- **추가**: `float adaptRate(String skillName, int currentLevel, int recentSuccessCount)` — 현재 숙련도와 최근 성과 기반 학습 속도 조절
- **상수**: `BASE_LEARNING_RATE = 0.1f`
- **테스트**: `LearningRateAdapterTest.testHighLevelSlowerLearning()`
- **의존**: D-175

### D-178. Knowledge Transfer Engine
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/KnowledgeTransferEngine.java`
- **추가**: `float calculateTransferBonus(String sourceSkill, String targetSkill)` — 관련 기술 간 학습 전이 보너스 계산
- **상수**: `MAX_TRANSFER_BONUS = 0.3f`
- **테스트**: `KnowledgeTransferEngineTest.testMiningToDiggingTransfer()`
- **의존**: D-175

### D-179. Expertise Status Code Generator
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/ExpertiseStatusCodeGenerator.java`
- **추가**: `String generateStatusCode(String skillName, int level, String milestone)` — 전문성 달성 status code 생성
- **상수**: `EXPERTISE_NOVICE_THRESHOLD = 20`
- **테스트**: `ExpertiseStatusCodeGeneratorTest.testExpertLevelCode()`
- **의존**: D-175

### D-180. Learning Milestone Notifier
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningMilestoneNotifier.java`
- **추가**: `Optional<String> checkMilestone(String skillName, int oldLevel, int newLevel)` — 숙련도 마일스톤 도달 시 알림 status code
- **상수**: `MILESTONE_INTERVALS = 25`
- **테스트**: `LearningMilestoneNotifierTest.testLevel50Milestone()`
- **의존**: D-175

### D-181. Forgetting Curve Simulator
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/ForgettingCurveSimulator.java`
- **추가**: `int applyForgetting(String skillName, int currentLevel, long ticksSinceLastUse)` — 미사용 기술의 망각 곡선 적용
- **상수**: `FORGETTING_HALF_LIFE_TICKS = 72000`
- **테스트**: `ForgettingCurveSimulatorTest.testLongUnusedSkillDecays()`
- **의존**: D-175

### D-182. Practice Scheduler
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/PracticeScheduler.java`
- **추가**: `Optional<String> suggestPractice(Map<String, Integer> skillLevels, Map<String, Long> lastUsedTicks, long currentTick)` — 망각 방지를 위한 연습 스케줄 제안
- **상수**: `PRACTICE_REMINDER_TICKS = 36000`
- **테스트**: `PracticeSchedulerTest.testForgottenSkillSuggested()`
- **의존**: D-181

### D-183. Learning from Observation
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/ObservationalLearner.java`
- **추가**: `float learnFromObservation(String skillName, PlayerEntity observedPlayer, String actionType)` — 플레이어 행동 관찰을 통한 간접 학습
- **상수**: `OBSERVATION_LEARNING_RATE = 0.03f`
- **테스트**: `ObservationalLearnerTest.testWatchingPlayerMine()`
- **의존**: 없음

### D-184. Learning from Instruction
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/InstructionLearner.java`
- **추가**: `float learnFromInstruction(String skillName, String instructionType)` — 명시적 지시를 통한 빠른 학습 (관찰 대비 보너스)
- **상수**: `INSTRUCTION_LEARNING_RATE = 0.08f`
- **테스트**: `InstructionLearnerTest.testDirectTeachingBonus()`
- **의존**: 없음

### D-185. Trial and Error Learner
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/TrialAndErrorLearner.java`
- **추가**: `float learnFromTrial(String skillName, boolean success, int attemptNumber)` — 시행착오 기반 학습 (반복 실패 시 학습 감소 방지)
- **상수**: `TRIAL_MAX_ATTEMPTS = 5`
- **테스트**: `TrialAndErrorLearnerTest.testSecondAttemptSuccess()`
- **의존**: 없음

### D-186. Success Pattern Extractor
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/SuccessPatternExtractor.java`
- **추가**: `List<SuccessPattern> extractPatterns(List<ActionOutcome> successes, int minOccurrences)` — 성공 사례에서 공통 패턴 추출
- **상수**: `PATTERN_MIN_OCCURRENCES = 3`
- **테스트**: `SuccessPatternExtractorTest.testMiningAtY11Pattern()`
- **의존**: 없음

### D-187. Failure Pattern Extractor v2
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/FailurePatternExtractorV2.java`
- **추가**: `List<FailurePattern> extractPatterns(List<ActionOutcome> failures, int minOccurrences)` — 실패 사례에서 공통 패턴 추출 (회피 학습용)
- **상수**: `FAILURE_PATTERN_MIN = 2`
- **테스트**: `FailurePatternExtractorV2Test.testNightMiningFailPattern()`
- **의존**: 없음

### D-188. Optimal Strategy Selector
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/OptimalStrategySelector.java`
- **추가**: `String selectStrategy(String taskType, Map<String, Float> strategyScores)` — 과거 성공률 기반 최적 전략 선택
- **상수**: `STRATEGY_EXPLORE_RATE = 0.1f`
- **테스트**: `OptimalStrategySelectorTest.testBestStrategySelected()`
- **의존**: D-186

### D-189. NBT Learning Data Serializer
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/NbtLearningSerializer.java`
- **추가**: `NbtCompound serialize(LearningEngine engine)` / `void deserialize(NbtCompound nbt, LearningEngine engine)` — 학습 데이터 NBT 직렬화/역직렬화
- **상수**: `NBT_VERSION_KEY = 2`
- **테스트**: `NbtLearningSerializerTest.testSerializeAndDeserialize()`
- **의존**: 없음

### D-190. Learning Data Compressor v2
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningDataCompressorV2.java`
- **추가**: `CompressedData compress(Map<String, List<ActionOutcome>> data, int maxEntriesPerSkill)` — 학습 데이터 압축 (오래된 데이터 통계 요약으로 대체)
- **상수**: `MAX_ENTRIES_PER_SKILL = 50`
- **테스트**: `LearningDataCompressorV2Test.testOldDataCompressed()`
- **의존**: 없음

### D-191. Confidence Per Skill Calculator
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/SkillConfidenceCalculator.java`
- **추가**: `float calculateConfidence(String skillName, int level, int totalAttempts, int recentSuccessRate)` — 기술별 자신감 0.0-1.0 계산
- **상수**: `CONFIDENCE_BASE = 0.3f`
- **테스트**: `SkillConfidenceCalculatorTest.testHighLevelHighConfidence()`
- **의존**: D-175

### D-192. Skill Dependency Graph Builder
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/SkillDependencyGraphBuilder.java`
- **추가**: `Map<String, List<String>> buildGraph(List<String> allSkills)` — 기술 간 선행 관계 그래프 구축
- **상수**: `MAX_SKILL_DEPENDENCIES = 5`
- **테스트**: `SkillDependencyGraphBuilderTest.testMiningDependsOnToolUse()`
- **의존**: 없음

### D-193. Prerequisite Skill Checker
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/PrerequisiteSkillChecker.java`
- **추가**: `List<String> checkPrerequisites(String targetSkill, Map<String, Integer> skillLevels)` — 목표 기술의 선행 기술 충족 여부 확인
- **상수**: `PREREQUISITE_MIN_LEVEL = 20`
- **테스트**: `PrerequisiteSkillCheckerTest.testMissingPrerequisite()`
- **의존**: D-192

### D-194. Skill Unlock Notifier
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/SkillUnlockNotifier.java`
- **추가**: `Optional<String> checkUnlock(String skillName, Map<String, Integer> skillLevels)` — 선행 조건 충족 시 새 기술 해금 알림
- **상수**: `UNLOCK_NOTIFICATION_COOLDOWN = 600`
- **테스트**: `SkillUnlockNotifierTest.testAdvancedMiningUnlocked()`
- **의존**: D-193

### D-195. Learning Progress Visualization Data
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningProgressData.java`
- **추가**: `String toStatusCode(Map<String, Integer> skillLevels, Map<String, Float> confidences)` — 학습 진행 현황 status code 변환
- **상수**: `PROGRESS_SUMMARY_MAX_SKILLS = 10`
- **테스트**: `LearningProgressDataTest.testStatusCodeGenerated()`
- **의존**: D-175

### D-196. Adaptive Difficulty Tuner
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/AdaptiveDifficultyTuner.java`
- **추가**: `float tuneDifficulty(String skillName, int level, float recentSuccessRate)` — 성공률 기반 태스크 난이도 자동 조절
- **상수**: `TARGET_SUCCESS_RATE = 0.7f`
- **테스트**: `AdaptiveDifficultyTunerTest.testTooEasyIncreaseDifficulty()`
- **의존**: D-175

### D-197. Performance Comparator
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/PerformanceComparator.java`
- **추가**: `ComparisonResult compare(String skillName, int currentLevel, int previousLevel, long intervalTicks)` — 기간별 성과 비교
- **상수**: `COMPARISON_INTERVAL_TICKS = 24000`
- **테스트**: `PerformanceComparatorTest.testImprovementDetected()`
- **의존**: D-175

### D-198. Improvement Rate Calculator
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/ImprovementRateCalculator.java`
- **추가**: `float calculateRate(String skillName, List<Integer> levelHistory)` — 학습 속도 (레벨/시간) 계산
- **상수**: `RATE_WINDOW_SIZE = 10`
- **테스트**: `ImprovementRateCalculatorTest.testSteadyImprovement()`
- **의존**: D-175

### D-199. Plateau Detector
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/PlateauDetector.java`
- **추가**: `boolean isOnPlateau(String skillName, List<Integer> levelHistory, int windowSize)` — 학습 정체기 탐지
- **상수**: `PLATEAU_VARIANCE_THRESHOLD = 2`
- **테스트**: `PlateauDetectorTest.testPlateauDetected()`
- **의존**: D-198

### D-200. Breakthrough Detector
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/BreakthroughDetector.java`
- **추가**: `boolean isBreakthrough(String skillName, int levelJump, float previousRate)` — 급격한 성장 (돌파구) 탐지
- **상수**: `BREAKTHROUGH_JUMP_THRESHOLD = 10`
- **테스트**: `BreakthroughDetectorTest.testSuddenImprovementDetected()`
- **의존**: D-198

### D-201. Learning Style Preference Tracker
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningStylePreference.java`
- **추가**: `String getPreferredStyle(Map<String, Float> styleEffectiveness)` — 관찰/지시/시행착오 중 가장 효과적인 학습 스타일 추적
- **상수**: `STYLE_COUNT = 3`
- **테스트**: `LearningStylePreferenceTest.testObservationPreferred()`
- **의존**: D-183, D-184, D-185

### D-202. Teaching Effectiveness Scorer
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/TeachingEffectivenessScorer.java`
- **추가**: `float scoreEffectiveness(String teachingMethod, String skillName, float levelGain)` — 교육 방법별 효과성 점수
- **상수**: `EFFECTIVENESS_DECAY_FACTOR = 0.95f`
- **테스트**: `TeachingEffectivenessScorerTest.testDemoMethodHighScore()`
- **의존**: 없음

### D-203. Learning Event History
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningEventHistory.java`
- **추가**: `void recordEvent(LearningEvent event)` / `List<LearningEvent> getEvents(String skillName, int limit)` — 학습 이벤트 이력 기록
- **상수**: `EVENT_HISTORY_MAX = 200`
- **테스트**: `LearningEventHistoryTest.testEventRecorded()`
- **의존**: 없음

### D-204. Cross-Session Persistence Manager
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/CrossSessionPersistence.java`
- **추가**: `void saveToNbt(NbtCompound root)` / `void loadFromNbt(NbtCompound root)` — 세션 간 학습 데이터 영속성 관리
- **상수**: `PERSISTENCE_VERSION = 2`
- **테스트**: `CrossSessionPersistenceTest.testSaveAndLoad()`
- **의존**: D-189

### D-205. Learning Data Backup
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningDataBackup.java`
- **추가**: `NbtCompound createBackup(LearningEngine engine)` / `void restoreBackup(NbtCompound backup, LearningEngine engine)` — 학습 데이터 백업/복원
- **상수**: `BACKUP_MAX_COUNT = 3`
- **테스트**: `LearningDataBackupTest.testBackupAndRestore()`
- **의존**: D-189

### D-206. Learning Reset Option
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningResetOption.java`
- **추가**: `void resetSkill(String skillName, LearningEngine engine)` / `void resetAll(LearningEngine engine)` — 특정 기술 또는 전체 학습 초기화
- **상수**: `RESET_CONFIRMATION_REQUIRED = true`
- **테스트**: `LearningResetOptionTest.testSingleSkillReset()`
- **의존**: 없음

### D-207. Partial Skill Learning
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/PartialSkillLearner.java`
- **추가**: `float learnPartial(String skillName, float completionPercent)` — 태스크 미완료 시에도 부분 학습 반영
- **상수**: `PARTIAL_LEARNING_FACTOR = 0.5f`
- **테스트**: `PartialSkillLearnerTest.testHalfCompletedLearning()`
- **의존**: 없음

### D-208. Incremental Improvement Tracker
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/IncrementalImprovementTracker.java`
- **추가**: `List<Improvement> getRecentImprovements(int tickWindow)` — 최근 시간 윈도우 내 미세 향상 추적
- **상수**: `IMPROVEMENT_WINDOW_TICKS = 12000`
- **테스트**: `IncrementalImprovementTrackerTest.testSmallGainTracked()`
- **의존**: 없음

### D-209. Mastery Threshold Manager
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/MasteryThresholdManager.java`
- **추가**: `boolean isMastered(String skillName, int level, float successRate)` — 기술 마스터 여부 판단
- **상수**: `MASTERY_LEVEL_THRESHOLD = 90`
- **테스트**: `MasteryThresholdManagerTest.testMasteryAchieved()`
- **의존**: D-175

### D-210. Skill Category Grouper
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/SkillCategoryGrouper.java`
- **추가**: `Map<String, List<String>> groupByCategory(List<String> allSkills)` — 기술을 카테고리(전투/채굴/건축 등)로 분류
- **상수**: `CATEGORY_COUNT = 8`
- **테스트**: `SkillCategoryGrouperTest.testMiningInGatheringCategory()`
- **의존**: 없음

### D-211. Learning Priority Queue
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningPriorityQueue.java`
- **추가**: `String getHighestPriority(Map<String, Float> priorities)` / `void updatePriority(String skillName, float priority)` — 학습 우선순위 큐 관리
- **상수**: `PRIORITY_QUEUE_MAX = 20`
- **테스트**: `LearningPriorityQueueTest.testHighestPriorityReturned()`
- **의존**: 없음

### D-212. Daily Learning Summary v2
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/DailyLearningSummaryV2.java`
- **추가**: `String generateDailySummary(Map<String, Integer> levelChanges, int tasksCompleted, long dayTick)` — 일일 학습 요약 status code 생성
- **상수**: `DAILY_SUMMARY_TICK = 24000`
- **테스트**: `DailyLearningSummaryV2Test.testSummaryGenerated()`
- **의존**: 없음

### D-213. Weekly Learning Report
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/WeeklyLearningReport.java`
- **추가**: `String generateWeeklyReport(List<String> dailySummaries, Map<String, Integer> weeklyLevelChanges)` — 주간 학습 보고서 status code
- **상수**: `WEEKLY_REPORT_DAYS = 7`
- **테스트**: `WeeklyLearningReportTest.testWeeklyReportGenerated()`
- **의존**: D-212

### D-214. Skill Regression Detector
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/SkillRegressionDetector.java`
- **추가**: `Optional<String> detectRegression(String skillName, List<Integer> levelHistory)` — 숙련도 하락 탐지 및 경고
- **상수**: `REGRESSION_DROP_THRESHOLD = 5`
- **테스트**: `SkillRegressionDetectorTest.testSkillDropDetected()`
- **의존**: D-175

### D-215. Maintenance Requirement Checker
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/MaintenanceRequirementChecker.java`
- **추가**: `List<String> checkMaintenanceNeeded(Map<String, Integer> skillLevels, Map<String, Long> lastUsedTicks, long currentTick)` — 숙련도 유지를 위한 연습 필요 기술 목록
- **상수**: `MAINTENANCE_INTERVAL_TICKS = 48000`
- **테스트**: `MaintenanceRequirementCheckerTest.testUnusedSkillNeedsMaintenance()`
- **의존**: D-181

### D-216. Competitive Learning Score
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/CompetitiveLearningScore.java`
- **추가**: `int calculateCompetitiveScore(Map<String, Integer> companionSkills, Map<String, Integer> playerEstimatedSkills)` — 플레이어 대비 경쟁적 학습 점수
- **상수**: `COMPETITIVE_BONUS = 5`
- **테스트**: `CompetitiveLearningScoreTest.testScoreCalculated()`
- **의존**: D-175

### D-217. Cooperative Learning Tracker
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/CooperativeLearningTracker.java`
- **추가**: `float trackCoopBonus(String skillName, boolean wasCooperative)` — 플레이어와 협력 시 학습 보너스 추적
- **상수**: `COOP_BONUS_RATE = 0.05f`
- **테스트**: `CooperativeLearningTrackerTest.testCoopBonusApplied()`
- **의존**: 없음

### D-218. Environmental Learning Tracker
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/EnvironmentalLearningTracker.java`
- **추가**: `void recordEnvironmentOutcome(String biome, String taskType, boolean success)` / `float getSuccessRate(String biome, String taskType)` — 환경(바이옴)별 태스크 성공률 학습
- **상수**: `ENV_LEARNING_MIN_SAMPLES = 3`
- **테스트**: `EnvironmentalLearningTrackerTest.testDesertMiningRate()`
- **의존**: 없음

### D-219. Social Learning from Player
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/SocialLearningTracker.java`
- **추가**: `float learnSocially(String skillName, float playerDemonstrationQuality)` — 플레이어 시연 품질 기반 사회적 학습
- **상수**: `SOCIAL_LEARNING_RATE = 0.06f`
- **테스트**: `SocialLearningTrackerTest.testHighQualityDemoBonus()`
- **의존**: 없음

### D-220. Tool Usage Learning
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/ToolUsageLearner.java`
- **추가**: `void recordToolUse(String toolType, String taskType, boolean effective)` / `String getBestTool(String taskType)` — 도구별 효율 학습
- **상수**: `TOOL_LEARNING_SAMPLES = 5`
- **테스트**: `ToolUsageLearnerTest.testBestToolSelected()`
- **의존**: 없음

### D-221. Block Interaction Learning
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/BlockInteractionLearner.java`
- **추가**: `void recordBlockInteraction(String blockType, String action, boolean success)` / `float getSuccessRate(String blockType, String action)` — 블록별 상호작용 성공률 학습
- **상수**: `BLOCK_LEARNING_MIN_SAMPLES = 3`
- **테스트**: `BlockInteractionLearnerTest.testObsidianMiningRate()`
- **의존**: 없음

### D-222. Mob Combat Learning v2
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/MobCombatLearnerV2.java`
- **추가**: `void recordCombat(String mobType, String strategy, boolean won, float damageReceived)` / `CombatAdvice getAdvice(String mobType)` — 몹별 전투 전략 학습
- **상수**: `COMBAT_LEARNING_SAMPLES = 3`
- **테스트**: `MobCombatLearnerV2Test.testCreeperStrategyLearned()`
- **의존**: 없음

### D-223. Resource Gathering Efficiency Learning
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/GatheringEfficiencyLearner.java`
- **추가**: `void recordGathering(String resourceType, int amount, int ticksSpent)` / `float getEfficiency(String resourceType)` — 자원 수집 효율 (개/틱) 학습
- **상수**: `EFFICIENCY_BASELINE = 0.1f`
- **테스트**: `GatheringEfficiencyLearnerTest.testIronGatheringEfficiency()`
- **의존**: 없음

### D-224. Building Style Learning
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/BuildingStyleLearner.java`
- **추가**: `void recordBuildFeedback(String styleType, float satisfactionScore)` / `String getPreferredStyle()` — 건축 스타일 선호도 학습
- **상수**: `STYLE_LEARNING_DECAY = 0.9f`
- **테스트**: `BuildingStyleLearnerTest.testCabinStylePreferred()`
- **의존**: 없음

### D-225. Navigation Efficiency Learning
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/NavigationEfficiencyLearner.java`
- **추가**: `void recordNavigation(BlockPos from, BlockPos to, int actualTicks, int estimatedTicks)` / `float getNavigationAccuracy()` — 이동 경로 효율 학습
- **상수**: `NAV_ACCURACY_TARGET = 0.8f`
- **테스트**: `NavigationEfficiencyLearnerTest.testAccuracyImproves()`
- **의존**: 없음

### D-226. Timing Optimization Learning
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/TimingOptimizationLearner.java`
- **추가**: `void recordTiming(String taskType, long timeOfDay, boolean success)` / `Optional<Long> getBestTime(String taskType)` — 시간대별 태스크 성공률 학습
- **상수**: `TIMING_BUCKETS = 4`
- **테스트**: `TimingOptimizationLearnerTest.testDayMiningBetter()`
- **의존**: 없음

### D-227. Efficiency Score Calculator
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/EfficiencyScoreCalculator.java`
- **추가**: `float calculateEfficiency(String taskType, int resourcesUsed, int outputGained, int ticksSpent)` — 입출력 대비 종합 효율 점수
- **상수**: `EFFICIENCY_WEIGHT_TIME = 0.4f`
- **테스트**: `EfficiencyScoreCalculatorTest.testHighEfficiencyScore()`
- **의존**: 없음

### D-228. Quality Score Calculator
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/QualityScoreCalculator.java`
- **추가**: `float calculateQuality(String taskType, float completionPercent, int errorCount, float satisfactionScore)` — 결과물 품질 종합 점수
- **상수**: `QUALITY_ERROR_PENALTY = 0.1f`
- **테스트**: `QualityScoreCalculatorTest.testPerfectQuality()`
- **의존**: 없음

### D-229. Safety Learning Tracker
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/SafetyLearningTracker.java`
- **추가**: `void recordSafetyIncident(String incidentType, String location, boolean avoided)` / `float getSafetyScore(String locationType)` — 안전 사고 회피 학습
- **상수**: `SAFETY_INCIDENT_MAX = 50`
- **테스트**: `SafetyLearningTrackerTest.testLavaIncidentLearned()`
- **의존**: 없음

### D-230. Learning System Integrator Tick
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningSystemIntegrator.java`
- **추가**: `void tick(CompanionEntity companion, ServerWorld world, long gameTick)` — 모든 학습 서브시스템을 통합 틱으로 호출
- **상수**: `INTEGRATOR_TICK_INTERVAL = 100`
- **테스트**: `LearningSystemIntegratorTest.testAllSubsystemsTicked()`
- **의존**: D-175, D-181, D-189, D-203

---

## E. 품질 보증 시스템 (231-270)

### E-231. Pre-Execution Validator
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/PreExecutionValidator.java`
- **추가**: `List<ValidationIssue> validateBeforeExecution(CompanionTask task, CompanionEntity companion, ServerWorld world)` — 태스크 실행 전 종합 검증 (도구, 자원, 위치, 위험도)
- **상수**: `PRE_VALIDATION_MAX_ISSUES = 10`
- **테스트**: `PreExecutionValidatorTest.testMissingToolIssue()`
- **의존**: 없음

### E-232. Post-Execution Verifier
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/PostExecutionVerifier.java`
- **추가**: `VerificationResult verifyAfterExecution(CompanionTask task, TaskResult result)` — 태스크 완료 후 결과 검증 (목표 달성 여부)
- **상수**: `VERIFICATION_TOLERANCE = 0.05f`
- **테스트**: `PostExecutionVerifierTest.testMiningOutputVerified()`
- **의존**: 없음

### E-233. Quality Regression Detector
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/QualityRegressionDetector.java`
- **추가**: `Optional<String> detectRegression(String taskType, List<Float> recentScores)` — 품질 점수 하락 추세 탐지
- **상수**: `REGRESSION_WINDOW = 10`
- **테스트**: `QualityRegressionDetectorTest.testScoreDropDetected()`
- **의존**: 없음

### E-234. Performance Metrics Collector
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/PerformanceMetricsCollector.java`
- **추가**: `void recordMetric(String metricName, float value, long tick)` / `Map<String, Float> getAverages(int windowTicks)` — 성능 지표 수집 및 평균 계산
- **상수**: `METRICS_RETENTION_TICKS = 72000`
- **테스트**: `PerformanceMetricsCollectorTest.testAverageCalculated()`
- **의존**: 없음

### E-235. Error Rate Tracker
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/ErrorRateTracker.java`
- **추가**: `float getErrorRate(String taskType, int windowSize)` / `void recordError(String taskType, String errorCode)` — 태스크 유형별 에러율 추적
- **상수**: `ERROR_RATE_WARNING = 0.3f`
- **테스트**: `ErrorRateTrackerTest.testHighErrorRateWarning()`
- **의존**: 없음

### E-236. Self-Diagnostic Runner
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/SelfDiagnosticRunner.java`
- **추가**: `DiagnosticReport runDiagnostics(CompanionEntity companion, ServerWorld world)` — 전체 시스템 자가 진단 (메모리, 학습, 관찰 하위 시스템 상태)
- **상수**: `DIAGNOSTIC_INTERVAL_TICKS = 12000`
- **테스트**: `SelfDiagnosticRunnerTest.testAllSystemsChecked()`
- **의존**: 없음

### E-237. Health Check Monitor
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/HealthCheckMonitor.java`
- **추가**: `HealthStatus checkHealth(CompanionEntity companion)` — 동료 엔티티 상태 종합 건강 점검 (체력/장비/식량/위치)
- **상수**: `HEALTH_CHECK_INTERVAL = 200`
- **테스트**: `HealthCheckMonitorTest.testLowHealthDetected()`
- **의존**: 없음

### E-238. State Consistency Validator
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/StateConsistencyValidator.java`
- **추가**: `List<String> validateConsistency(CompanionEntity companion)` — 내부 상태 일관성 검증 (태스크 큐 <-> 실행 상태 <-> 메모리)
- **상수**: `CONSISTENCY_CHECK_FIELDS = 8`
- **테스트**: `StateConsistencyValidatorTest.testInconsistentStateDetected()`
- **의존**: 없음

### E-239. Player Satisfaction Inferrer
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/PlayerSatisfactionInferrer.java`
- **추가**: `float inferSatisfaction(List<String> recentStatusCodes, float taskCompletionRate)` — 플레이어 만족도 간접 추론 (칭찬/불만 status code 빈도)
- **상수**: `SATISFACTION_BASELINE = 0.5f`
- **테스트**: `PlayerSatisfactionInferrerTest.testHighCompletionHighSatisfaction()`
- **의존**: 없음

### E-240. Quality Score Aggregator
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/QualityScoreAggregator.java`
- **추가**: `float aggregateScore(Map<String, Float> subScores, Map<String, Float> weights)` — 여러 품질 지표를 가중 평균으로 통합
- **상수**: `AGGREGATE_MIN_SUBSCORE_COUNT = 3`
- **테스트**: `QualityScoreAggregatorTest.testWeightedAverage()`
- **의존**: 없음

### E-241. Task Success Rate Monitor
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/TaskSuccessRateMonitor.java`
- **추가**: `Map<String, Float> getSuccessRates(int windowSize)` — 태스크 유형별 성공률 모니터링
- **상수**: `SUCCESS_RATE_MIN_SAMPLES = 5`
- **테스트**: `TaskSuccessRateMonitorTest.testMiningSuccessRate()`
- **의존**: 없음

### E-242. Response Quality Scorer
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/ResponseQualityScorer.java`
- **추가**: `float scoreResponse(String statusCode, long responseTimeTicks, boolean wasRelevant)` — 응답 품질 점수 (적시성, 관련성)
- **상수**: `RESPONSE_TIME_MAX_TICKS = 100`
- **테스트**: `ResponseQualityScorerTest.testFastRelevantHighScore()`
- **의존**: 없음

### E-243. Build Quality Validator v2
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/BuildQualityValidatorV2.java`
- **추가**: `BuildQualityReport validate(ServerWorld world, BlockPos buildCenter, int radius)` — 건축물 품질 종합 검증 (구조/조명/안전/미관)
- **상수**: `BUILD_QUALITY_MIN_SCORE = 60`
- **테스트**: `BuildQualityValidatorV2Test.testCompleteBuildHighScore()`
- **의존**: 없음

### E-244. Combat Effectiveness Scorer
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/CombatEffectivenessScorer.java`
- **추가**: `float scoreCombat(int damageDealt, int damageReceived, int mobsKilled, int ticksElapsed)` — 전투 효과성 점수 (피해 비율, 처치 속도)
- **상수**: `COMBAT_EFFICIENCY_WEIGHT = 0.6f`
- **테스트**: `CombatEffectivenessScorerTest.testNoHitHighScore()`
- **의존**: 없음

### E-245. Gathering Efficiency Scorer
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/GatheringEfficiencyScorer.java`
- **추가**: `float scoreGathering(int itemsCollected, int ticksSpent, int toolDurabilityUsed)` — 수집 효율 점수 (수량/시간/도구 소모)
- **상수**: `GATHERING_EFFICIENCY_BASELINE = 0.5f`
- **테스트**: `GatheringEfficiencyScorerTest.testHighYieldHighScore()`
- **의존**: 없음

### E-246. Memory Accuracy Checker
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/MemoryAccuracyChecker.java`
- **추가**: `float checkAccuracy(List<MemoryRecord> memories, ServerWorld world)` — 기억된 위치/자원 정보의 현재 정확도 검증
- **상수**: `MEMORY_STALE_TICKS = 24000`
- **테스트**: `MemoryAccuracyCheckerTest.testStaleMemoryLowAccuracy()`
- **의존**: 없음

### E-247. Task Completion Rate Monitor
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/TaskCompletionRateMonitor.java`
- **추가**: `float getCompletionRate(int windowTicks)` — 시간 윈도우 내 태스크 완료율
- **상수**: `COMPLETION_RATE_TARGET = 0.8f`
- **테스트**: `TaskCompletionRateMonitorTest.testHighCompletionRate()`
- **의존**: 없음

### E-248. Pathfinding Efficiency Scorer
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/PathfindingEfficiencyScorer.java`
- **추가**: `float scorePathfinding(double directDistance, double actualDistance, int ticksSpent)` — 경로 탐색 효율 (직선 대비 실제 거리)
- **상수**: `PATH_EFFICIENCY_OPTIMAL = 1.2f`
- **테스트**: `PathfindingEfficiencyScorerTest.testNearDirectPathHighScore()`
- **의존**: 없음

### E-249. Inventory Management Scorer
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/InventoryManagementScorer.java`
- **추가**: `float scoreInventory(CompanionEntity companion)` — 인벤토리 관리 품질 (정리도, 필수품 보유, 공간 활용)
- **상수**: `INVENTORY_SCORE_WEIGHTS = 3`
- **테스트**: `InventoryManagementScorerTest.testOrganizedInventoryHighScore()`
- **의존**: 없음

### E-250. Relationship Progression Tracker
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/RelationshipProgressionTracker.java`
- **추가**: `float trackProgression(float currentTrust, float previousTrust, long intervalTicks)` — 관계 진전 속도 추적
- **상수**: `RELATIONSHIP_TRACK_INTERVAL = 12000`
- **테스트**: `RelationshipProgressionTrackerTest.testTrustIncreaseDetected()`
- **의존**: 없음

### E-251. Overall Quality Score Calculator
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/OverallQualityScore.java`
- **추가**: `int calculateOverall(Map<String, Float> allScores)` — 모든 품질 지표 종합 0-100 점수
- **상수**: `OVERALL_EXCELLENT_THRESHOLD = 80`
- **테스트**: `OverallQualityScoreTest.testExcellentOverallScore()`
- **의존**: E-240

### E-252. Quality Trend Analyzer
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/QualityTrendAnalyzer.java`
- **추가**: `TrendDirection analyzeTrend(List<Float> historicalScores)` — 품질 점수 추세 분석 (IMPROVING/STABLE/DECLINING)
- **상수**: `TREND_MIN_DATA_POINTS = 5`
- **테스트**: `QualityTrendAnalyzerTest.testImprovingTrend()`
- **의존**: 없음

### E-253. Quality Alert System
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/QualityAlertSystem.java`
- **추가**: `List<QualityAlert> checkAlerts(Map<String, Float> currentScores, Map<String, Float> thresholds)` — 품질 지표 임계값 위반 시 알림 생성
- **상수**: `ALERT_COOLDOWN_TICKS = 6000`
- **테스트**: `QualityAlertSystemTest.testLowScoreAlert()`
- **의존**: 없음

### E-254. Quality Report Generator
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/QualityReportGenerator.java`
- **추가**: `String generateReport(Map<String, Float> scores, List<QualityAlert> alerts, TrendDirection trend)` — 품질 종합 보고서 status code 생성
- **상수**: `REPORT_MAX_ALERTS = 5`
- **테스트**: `QualityReportGeneratorTest.testReportGenerated()`
- **의존**: E-253

### E-255. Auto Quality Test Runner
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/AutoQualityTestRunner.java`
- **추가**: `TestReport runAutoTests(CompanionEntity companion, ServerWorld world)` — 주기적 자동 품질 테스트 실행
- **상수**: `AUTO_TEST_INTERVAL_TICKS = 24000`
- **테스트**: `AutoQualityTestRunnerTest.testAutoTestsRun()`
- **의존**: E-236

### E-256. Edge Case Detector
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/EdgeCaseDetector.java`
- **추가**: `List<String> detectEdgeCases(CompanionTask task, CompanionEntity companion, ServerWorld world)` — 태스크 실행 시 예외적 상황 사전 감지
- **상수**: `EDGE_CASE_CHECK_COUNT = 12`
- **테스트**: `EdgeCaseDetectorTest.testBorderChunkEdgeCase()`
- **의존**: 없음

### E-257. Null Guard Checker
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/NullGuardChecker.java`
- **추가**: `List<String> checkNullRisks(Object... objects)` — 핵심 객체 null 체크 및 위험 필드 보고
- **상수**: `NULL_CHECK_MAX_DEPTH = 3`
- **테스트**: `NullGuardCheckerTest.testNullFieldDetected()`
- **의존**: 없음

### E-258. State Corruption Detector
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/StateCorruptionDetector.java`
- **추가**: `Optional<String> detectCorruption(CompanionEntity companion)` — 내부 상태 손상 감지 (범위 초과 값, 불가능 상태 조합)
- **상수**: `CORRUPTION_CHECK_INTERVAL = 600`
- **테스트**: `StateCorruptionDetectorTest.testNegativeHealthDetected()`
- **의존**: 없음

### E-259. Infinite Loop Detector
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/InfiniteLoopDetector.java`
- **추가**: `boolean detectLoop(List<String> recentActions, int maxRepetitions)` — 반복 행동 패턴으로 무한 루프 탐지
- **상수**: `LOOP_REPETITION_THRESHOLD = 5`
- **테스트**: `InfiniteLoopDetectorTest.testRepeatingActionsDetected()`
- **의존**: 없음

### E-260. Resource Leak Checker
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/ResourceLeakChecker.java`
- **추가**: `List<String> checkLeaks(Map<String, Integer> reservations, Map<String, Long> reservationTimes, long currentTick)` — 해제되지 않은 자원 예약 누수 감지
- **상수**: `LEAK_TIMEOUT_TICKS = 12000`
- **테스트**: `ResourceLeakCheckerTest.testStaleReservationDetected()`
- **의존**: 없음

### E-261. Overflow Prevention Guard
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/OverflowPreventionGuard.java`
- **추가**: `int clampValue(int value, int min, int max, String fieldName)` / `float clampValue(float value, float min, float max, String fieldName)` — 수치 범위 초과 방지 가드
- **상수**: `OVERFLOW_LOG_ENABLED = true`
- **테스트**: `OverflowPreventionGuardTest.testValueClamped()`
- **의존**: 없음

### E-262. Status Code Format Validator
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/StatusCodeValidator.java`
- **추가**: `boolean isValidFormat(String statusCode)` / `List<String> findInvalidCodes(List<String> codes)` — status code 형식 유효성 검증
- **상수**: `STATUS_CODE_PATTERN = "^[a-z]+:[a-z_]+"`
- **테스트**: `StatusCodeValidatorTest.testValidCodeAccepted()`
- **의존**: 없음

### E-263. NBT Data Integrity Checker
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/NbtIntegrityChecker.java`
- **추가**: `List<String> checkIntegrity(NbtCompound data, List<String> requiredKeys)` — NBT 데이터 무결성 검증 (필수 키, 타입, 범위)
- **상수**: `NBT_MAX_SIZE_BYTES = 65536`
- **테스트**: `NbtIntegrityCheckerTest.testMissingKeyDetected()`
- **의존**: 없음

### E-264. Tick Performance Profiler
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/TickPerformanceProfiler.java`
- **추가**: `void startProfile(String systemName)` / `void endProfile(String systemName)` / `Map<String, Long> getAverageNanos()` — 시스템별 틱 소요 시간 프로파일링
- **상수**: `PROFILE_SAMPLE_COUNT = 100`
- **테스트**: `TickPerformanceProfilerTest.testProfileRecorded()`
- **의존**: 없음

### E-265. Performance Baseline Establisher
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/PerformanceBaseline.java`
- **추가**: `void establishBaseline(Map<String, Float> currentMetrics)` / `Map<String, Float> getBaseline()` — 성능 기준선 수립
- **상수**: `BASELINE_SAMPLE_COUNT = 50`
- **테스트**: `PerformanceBaselineTest.testBaselineEstablished()`
- **의존**: E-234

### E-266. Baseline Comparison Engine
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/BaselineComparisonEngine.java`
- **추가**: `Map<String, Float> compareToBaseline(Map<String, Float> current, Map<String, Float> baseline)` — 현재 성능과 기준선 비교 (차이 %)
- **상수**: `DEVIATION_WARNING_PERCENT = 20`
- **테스트**: `BaselineComparisonEngineTest.testDeviationDetected()`
- **의존**: E-265

### E-267. Improvement Suggestion Engine
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/ImprovementSuggestionEngine.java`
- **추가**: `List<String> suggestImprovements(Map<String, Float> scores, Map<String, Float> baseline)` — 품질 개선 제안 status code 목록 생성
- **상수**: `MAX_SUGGESTIONS = 5`
- **테스트**: `ImprovementSuggestionEngineTest.testSuggestionGenerated()`
- **의존**: E-266

### E-268. Quality Log Rotator
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/QualityLogRotator.java`
- **추가**: `void rotate(List<QualityLogEntry> logs, int maxEntries)` — 품질 로그 순환 (오래된 항목 제거, 요약 보존)
- **상수**: `LOG_MAX_ENTRIES = 500`
- **테스트**: `QualityLogRotatorTest.testOldEntriesRemoved()`
- **의존**: 없음

### E-269. Quality Data NBT Exporter
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/QualityDataExporter.java`
- **추가**: `NbtCompound exportToNbt(Map<String, Float> scores, List<QualityAlert> alerts)` — 품질 데이터 NBT 내보내기
- **상수**: `EXPORT_VERSION = 1`
- **테스트**: `QualityDataExporterTest.testExportToNbt()`
- **의존**: 없음

### E-270. Quality System NBT Serializer
- **파일**: `src/main/java/dev/aicompanion/mod/task/quality/QualitySystemSerializer.java`
- **추가**: `NbtCompound serialize(QualityScoreAggregator aggregator, PerformanceBaseline baseline)` / `void deserialize(NbtCompound nbt, QualityScoreAggregator aggregator, PerformanceBaseline baseline)` — 품질 시스템 전체 NBT 직렬화
- **상수**: `SERIALIZER_VERSION = 1`
- **테스트**: `QualitySystemSerializerTest.testSerializeAndDeserialize()`
- **의존**: E-240, E-265

---

## F. 멀티태스크 지능 (271-300)

### F-271. Context Switch Cost Calculator
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/ContextSwitchCostCalculator.java`
- **추가**: `int calculateSwitchCost(CompanionTask from, CompanionTask to)` — 두 태스크 간 컨텍스트 전환 비용 (틱 단위)
- **상수**: `SWITCH_BASE_COST_TICKS = 20`
- **테스트**: `ContextSwitchCostCalculatorTest.testDifferentTypesHighCost()`
- **의존**: 없음

### F-272. Interleaving Priority Engine
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/InterleavingPriorityEngine.java`
- **추가**: `CompanionTask selectNext(List<CompanionTask> activeTasks, long currentTick)` — 인터리빙 실행 시 다음 실행할 태스크 선택
- **상수**: `INTERLEAVE_QUANTUM_TICKS = 40`
- **테스트**: `InterleavingPriorityEngineTest.testHighPrioritySelected()`
- **의존**: 없음

### F-273. Dynamic Rebalancer
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/DynamicRebalancer.java`
- **추가**: `void rebalance(List<CompanionTask> tasks, CompanionEntity companion, ServerWorld world)` — 환경 변화에 따른 동적 태스크 비중 재조정
- **상수**: `REBALANCE_TRIGGER_INTERVAL = 100`
- **테스트**: `DynamicRebalancerTest.testCombatRebalance()`
- **의존**: 없음

### F-274. Attention Allocator
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/AttentionAllocator.java`
- **추가**: `Map<String, Float> allocateAttention(List<CompanionTask> tasks, float totalCapacity)` — 태스크별 주의력 자원 할당
- **상수**: `TOTAL_ATTENTION_CAPACITY = 1.0f`
- **테스트**: `AttentionAllocatorTest.testEqualAllocation()`
- **의존**: 없음

### F-275. Progress Consolidator
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/ProgressConsolidator.java`
- **추가**: `ConsolidatedProgress consolidate(List<CompanionTask> tasks)` — 여러 태스크의 진행 상태를 하나의 보고로 통합
- **상수**: `CONSOLIDATION_MAX_TASKS = 10`
- **테스트**: `ProgressConsolidatorTest.testThreeTasksConsolidated()`
- **의존**: 없음

### F-276. Interruption Recovery Manager
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/InterruptionRecoveryManager.java`
- **추가**: `RecoveryPlan planRecovery(CompanionTask interruptedTask, String interruptionReason)` — 중단된 태스크 복구 계획 생성
- **상수**: `RECOVERY_MAX_RETRIES = 3`
- **테스트**: `InterruptionRecoveryManagerTest.testRecoveryPlanCreated()`
- **의존**: 없음

### F-277. Background Tick Allocator
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/BackgroundTickAllocator.java`
- **추가**: `Map<String, Integer> allocateTicks(List<CompanionTask> backgroundTasks, int availableTicks)` — 백그라운드 태스크에 틱 자원 분배
- **상수**: `BACKGROUND_MAX_TICKS = 5`
- **테스트**: `BackgroundTickAllocatorTest.testTicksDistributed()`
- **의존**: 없음

### F-278. Task Batching Engine
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/TaskBatchingEngine.java`
- **추가**: `List<TaskBatch> createBatches(List<CompanionTask> tasks)` — 유사 태스크를 배치로 묶어 전환 비용 절감
- **상수**: `BATCH_SIMILARITY_THRESHOLD = 0.7f`
- **테스트**: `TaskBatchingEngineTest.testMiningTasksBatched()`
- **의존**: F-271

### F-279. Cognitive Load Simulator
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/CognitiveLoadSimulator.java`
- **추가**: `float simulateLoad(List<CompanionTask> activeTasks)` — 동시 태스크에 의한 인지 부하 시뮬레이션 0.0-1.0
- **상수**: `COGNITIVE_OVERLOAD_THRESHOLD = 0.8f`
- **테스트**: `CognitiveLoadSimulatorTest.testOverloadDetected()`
- **의존**: 없음

### F-280. Deadlock Detector
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/DeadlockDetector.java`
- **추가**: `Optional<List<String>> detectDeadlock(Map<String, List<String>> taskWaitGraph)` — 태스크 간 순환 대기 (교착) 감지
- **상수**: `DEADLOCK_CHECK_INTERVAL = 200`
- **테스트**: `DeadlockDetectorTest.testCyclicWaitDetected()`
- **의존**: 없음

### F-281. Starvation Prevention Guard
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/StarvationPreventionGuard.java`
- **추가**: `Optional<String> checkStarvation(Map<String, Long> taskLastRunTick, long currentTick)` — 장시간 미실행 태스크 기아 상태 감지
- **상수**: `STARVATION_THRESHOLD_TICKS = 6000`
- **테스트**: `StarvationPreventionGuardTest.testStarvedTaskDetected()`
- **의존**: 없음

### F-282. Fair Scheduler
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/FairScheduler.java`
- **추가**: `CompanionTask selectFairNext(List<CompanionTask> tasks, Map<String, Long> executionHistory)` — 공정성 기반 태스크 선택 (최소 실행 시간 우선)
- **상수**: `FAIRNESS_WEIGHT = 0.5f`
- **테스트**: `FairSchedulerTest.testLeastRunTaskSelected()`
- **의존**: 없음

### F-283. Preemptive Switch Handler
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/PreemptiveSwitchHandler.java`
- **추가**: `boolean shouldPreempt(CompanionTask current, CompanionTask incoming)` — 긴급 태스크에 의한 선점 전환 판단
- **상수**: `PREEMPT_PRIORITY_GAP = 2`
- **테스트**: `PreemptiveSwitchHandlerTest.testCriticalPreempts()`
- **의존**: 없음

### F-284. Cooperative Yielding Controller
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/CooperativeYieldController.java`
- **추가**: `boolean shouldYield(CompanionTask current, int ticksRun, int quantum)` — 협력적 양보 시점 판단
- **상수**: `YIELD_QUANTUM_TICKS = 40`
- **테스트**: `CooperativeYieldControllerTest.testYieldAfterQuantum()`
- **의존**: 없음

### F-285. Synchronization Barrier
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/SynchronizationBarrier.java`
- **추가**: `boolean awaitBarrier(String barrierId, String taskId, int requiredCount)` / `void resetBarrier(String barrierId)` — 여러 태스크 동기화 지점 관리
- **상수**: `BARRIER_TIMEOUT_TICKS = 600`
- **테스트**: `SynchronizationBarrierTest.testBarrierReleasedOnCount()`
- **의존**: 없음

### F-286. Shared Resource Lock Manager
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/SharedResourceLockManager.java`
- **추가**: `boolean tryLock(String resourceId, String taskId)` / `void unlock(String resourceId, String taskId)` — 태스크 간 공유 자원 잠금
- **상수**: `LOCK_TIMEOUT_TICKS = 200`
- **테스트**: `SharedResourceLockManagerTest.testLockAndUnlock()`
- **의존**: 없음

### F-287. Task Communication Channel
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/TaskCommunicationChannel.java`
- **추가**: `void send(String fromTaskId, String toTaskId, String message)` / `Optional<String> receive(String taskId)` — 태스크 간 메시지 전달 채널
- **상수**: `CHANNEL_BUFFER_SIZE = 20`
- **테스트**: `TaskCommunicationChannelTest.testMessageDelivered()`
- **의존**: 없음

### F-288. Task Event Bus
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/TaskEventBus.java`
- **추가**: `void publish(String eventType, String data)` / `void subscribe(String eventType, String taskId)` — 태스크 이벤트 발행/구독
- **상수**: `EVENT_BUS_MAX_SUBSCRIBERS = 20`
- **테스트**: `TaskEventBusTest.testEventDelivered()`
- **의존**: 없음

### F-289. Priority Inversion Preventer
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/PriorityInversionPreventer.java`
- **추가**: `void checkAndPrevent(Map<String, TaskPriority> taskPriorities, Map<String, List<String>> lockOwners)` — 우선순위 역전 감지 및 방지 (우선순위 상속)
- **상수**: `INVERSION_CHECK_INTERVAL = 100`
- **테스트**: `PriorityInversionPreventerTest.testPriorityInherited()`
- **의존**: F-286

### F-290. Task Aging Manager
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/TaskAgingManager.java`
- **추가**: `void applyAging(List<CompanionTask> tasks, long currentTick)` — 대기 시간에 따라 태스크 우선순위 점진적 증가
- **상수**: `AGING_RATE_PER_1000_TICKS = 1`
- **테스트**: `TaskAgingManagerTest.testOldTaskPriorityIncreased()`
- **의존**: 없음

### F-291. Domain Quota Manager
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/DomainQuotaManager.java`
- **추가**: `boolean canExecute(String domain, Map<String, Integer> domainUsage, Map<String, Integer> domainQuotas)` — 도메인(전투/채굴/건축)별 실행 할당량 관리
- **상수**: `DEFAULT_DOMAIN_QUOTA = 5`
- **테스트**: `DomainQuotaManagerTest.testQuotaExceeded()`
- **의존**: 없음

### F-292. Emergency Preemption Handler
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/EmergencyPreemptionHandler.java`
- **추가**: `void preemptAll(List<CompanionTask> activeTasks, CompanionTask emergencyTask)` — 긴급 상황 시 모든 활성 태스크 즉시 중단
- **상수**: `EMERGENCY_SAVE_STATE = true`
- **테스트**: `EmergencyPreemptionHandlerTest.testAllTasksSuspended()`
- **의존**: 없음

### F-293. Dependency Chain Resolver
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/DependencyChainResolver.java`
- **추가**: `List<CompanionTask> resolveChain(CompanionTask target, Map<String, List<String>> dependencies)` — 태스크의 전체 의존성 체인 해석
- **상수**: `MAX_CHAIN_DEPTH = 15`
- **테스트**: `DependencyChainResolverTest.testFullChainResolved()`
- **의존**: 없음

### F-294. Cancel Cascade Handler
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/CancelCascadeHandler.java`
- **추가**: `List<String> cascadeCancel(String cancelledTaskId, Map<String, List<String>> dependencyMap)` — 태스크 취소 시 의존 태스크 연쇄 취소
- **상수**: `CASCADE_MAX_DEPTH = 10`
- **테스트**: `CancelCascadeHandlerTest.testDependentTasksCancelled()`
- **의존**: 없음

### F-295. Parallel Result Aggregator
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/ParallelResultAggregator.java`
- **추가**: `AggregatedResult aggregate(Map<String, TaskResult> results)` — 병렬 태스크 결과 통합
- **상수**: `AGGREGATE_TIMEOUT_TICKS = 200`
- **테스트**: `ParallelResultAggregatorTest.testThreeResultsAggregated()`
- **의존**: 없음

### F-296. Timeout Enforcer
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/TimeoutEnforcer.java`
- **추가**: `List<String> enforceTimeouts(Map<String, Long> taskStartTicks, Map<String, Long> taskTimeouts, long currentTick)` — 태스크 타임아웃 강제 적용
- **상수**: `DEFAULT_TIMEOUT_TICKS = 6000`
- **테스트**: `TimeoutEnforcerTest.testTimedOutTaskReturned()`
- **의존**: 없음

### F-297. Retry with Backoff Controller
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/RetryBackoffController.java`
- **추가**: `int calculateBackoff(String taskId, int attemptNumber)` / `boolean shouldRetry(String taskId, int attemptNumber, int maxAttempts)` — 지수 백오프 기반 재시도
- **상수**: `BACKOFF_BASE_TICKS = 40`
- **테스트**: `RetryBackoffControllerTest.testExponentialBackoff()`
- **의존**: 없음

### F-298. Task Migration Handler
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/TaskMigrationHandler.java`
- **추가**: `MigrationResult migrate(CompanionTask task, String fromDomain, String toDomain)` — 태스크를 한 도메인에서 다른 도메인으로 이동
- **상수**: `MIGRATION_COST_TICKS = 10`
- **테스트**: `TaskMigrationHandlerTest.testTaskMigrated()`
- **의존**: 없음

### F-299. Multitask Metrics Dashboard
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/MultitaskMetricsDashboard.java`
- **추가**: `String generateDashboard(Map<String, Float> metrics, List<CompanionTask> activeTasks)` — 멀티태스크 현황 대시보드 status code 생성
- **상수**: `DASHBOARD_UPDATE_INTERVAL = 200`
- **테스트**: `MultitaskMetricsDashboardTest.testDashboardGenerated()`
- **의존**: 없음

### F-300. Multitask System Integrator Tick
- **파일**: `src/main/java/dev/aicompanion/mod/task/multitask/MultitaskSystemIntegrator.java`
- **추가**: `void tick(CompanionEntity companion, ServerWorld world, long gameTick)` — 모든 멀티태스크 하위 시스템을 통합 틱으로 호출
- **상수**: `INTEGRATOR_TICK_INTERVAL = 20`
- **테스트**: `MultitaskSystemIntegratorTest.testAllSubsystemsTicked()`
- **의존**: F-271, F-280, F-286, F-288

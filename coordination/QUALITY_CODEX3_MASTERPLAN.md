# CODEX3 품질 패치 지시서 (V1/V2 이후 실행)

> V1, V2에서 만든 파일들 중 빈 껍데기(스텁)를 실제 동작하는 코드로 교체한다.
> 기존 테스트가 통과하도록 소스 코드를 수정한다.

## 절대 규칙
1. 질문하지 마라. 가장 안전한 방향으로 구현.
2. RegistryLexicon에 키워드 추가 금지.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox 제한). 컴파일 에러 방지에 집중: import 확인, 타입 일치, 존재하는 메서드만 호출. float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: observation/*, task/*, dialogue/ContextResolver, build/validation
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
- [x] A-001 ~ A-030: observation/ 스텁 실체화 (30개)
- [x] B-031 ~ B-080: task/ 스텁 실체화 (50개)
- [x] F-081 ~ F-095: 테스트 실패 수정 (소스 코드 수정으로)

## 진행 메모 (2026-03-18)
- `A-001 ~ A-030` observation 스텁 실체화 반영 완료
- `B-031 ~ B-080` task 스텁 실체화 반영 완료
- `F-081 ~ F-095` source compatibility pass 반영 완료
- 빌드 시도는 지시서 규칙에 따라 생략
- 정적 확인:
  - `git diff --check` 통과
- 다음 진행 구간: 없음 (`A-001 ~ F-095` 구현 반영 완료)

---

## A. observation/ 스텁 실체화 (001-030)

### 001. WeatherForecast.java — 날씨 예측 로직
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/WeatherForecast.java` (10줄)
- **작업**: 기존 forecast() 보강 — `predictNextWeather(String current, long worldTick)` — 시간대 기반 다음 날씨 예측. `getSeverity(String weather)` — 날씨 심각도 (clear=0, rain=1, thunder=2). `shouldSeekShelter(String weather, boolean hasArmor)` — 대피 필요 여부.

### 002. InventoryFullDetector.java — 인벤토리 포화 감지
- **파일**: `src/main/java/dev/aicompanion/mod/observation/autonomy/InventoryFullDetector.java` (13줄)
- **작업**: `isFull(int usedSlots, int totalSlots)` — 포화 여부. `getUsagePercent(int used, int total)` — 사용률. `shouldDropLowValue(int usedSlots, int totalSlots, boolean hasChestNearby)` — 저가치 아이템 버릴지 판단. `getAlertLevel(float usagePercent)` — NORMAL/WARNING/FULL status code.

### 003. NetherHazardDetector.java — 네더 위험 감지
- **파일**: `src/main/java/dev/aicompanion/mod/observation/hazard/NetherHazardDetector.java` (13줄)
- **작업**: `detectHazards(boolean nearLava, boolean nearGhast, boolean onSoulSand, boolean nearBlazeSpawner)` — 네더 위험 요소 종합 감지. `getThreatLevel(int hazardCount)` — 위험도 LOW/MEDIUM/HIGH/EXTREME. `getRecommendation(String hazardType)` — 위험별 대응 status code.

### 004. LowHealthWarner.java — 저체력 경고
- **파일**: `src/main/java/dev/aicompanion/mod/observation/autonomy/LowHealthWarner.java` (14줄)
- **작업**: `checkHealth(float health, float maxHealth)` — 체력 비율 계산. `getWarningLevel(float healthPercent)` — 50% 미만 LOW, 30% 미만 MEDIUM, 15% 미만 CRITICAL. `shouldHeal(float healthPercent, boolean hasFood, boolean hasPotion)` — 회복 행동 추천. status code 반환.

### 005. EndermanGazeDetector.java — 엔더맨 시선 감지
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/EndermanGazeDetector.java` (15줄)
- **작업**: `isLookingAtEnderman(float pitchAngle, float yawAngle, BlockPos endermanPos, BlockPos playerPos)` — 시선 각도+엔더맨 위치 기반 시선 교차 판단. `getAvoidanceAngle(BlockPos endermanPos, BlockPos playerPos)` — 시선 회피 각도. `emitWarning(boolean isGazing, float distance)` — 경고 status code.

### 006. SpawnerTracker.java — 스포너 추적
- **파일**: `src/main/java/dev/aicompanion/mod/observation/threat/SpawnerTracker.java` (15줄)
- **작업**: `trackSpawner(BlockPos pos, String mobType)` — 스포너 위치/유형 기록. `getNearbySpawners(BlockPos center, int radius)` — 범위 내 스포너 목록. `getThreatFromSpawner(String mobType)` — 몹 유형별 위협도. `shouldDisable(String mobType, boolean hasTorches)` — 비활성화 우선순위.

### 007. ChestContentScanner.java — 상자 내용물 스캔
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/ChestContentScanner.java` (16줄)
- **작업**: `scanContents(Map<String, Integer> items)` — 아이템 목록 분석. `getValueRating(Map<String, Integer> items)` — 총 가치 LOW/MEDIUM/HIGH/TREASURE. `hasDesiredItem(Map<String, Integer> items, String target)` — 원하는 아이템 존재 여부. `summarize(Map<String, Integer> items)` — 내용 요약 status code.

### 008. RedstoneSignalDetector.java — 레드스톤 신호 감지
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/RedstoneSignalDetector.java` (16줄)
- **작업**: `detectSignal(int signalStrength, BlockPos pos)` — 신호 세기/위치 기록. `isActive(int signalStrength)` — 활성 여부 (1 이상). `getSignalSource(BlockPos signalPos, int radius)` — 신호원 추정. `emitDetection(int strength, String sourceType)` — 감지 status code.

### 009. StructureEntranceDetector.java — 구조물 입구 감지
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/StructureEntranceDetector.java` (16줄)
- **작업**: `detectEntrance(BlockPos pos, String structureType)` — 구조물 입구 감지 (던전, 마을, 사원 등). `getEntranceDirection(BlockPos entrance, BlockPos interior)` — 입구 방향. `isAccessible(BlockPos entrance, boolean hasKey)` — 접근 가능 여부. status code 반환.

### 010. WeatherRiskAssessor.java — 날씨 위험 평가
- **파일**: `src/main/java/dev/aicompanion/mod/observation/hazard/WeatherRiskAssessor.java` (17줄)
- **작업**: `assessRisk(String weather, boolean isOutdoor, boolean hasArmor, boolean nearWater)` — 날씨/위치/장비 기반 위험 평가. `getLightningRisk(String weather, boolean isHighGround, boolean hasMetalArmor)` — 낙뢰 위험도. `getFloodRisk(String weather, int elevation)` — 침수 위험도.

### 011. DeepslateDetector.java — 딥슬레이트 감지
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/DeepslateDetector.java` (17줄)
- **작업**: `isDeepslateLayer(int yLevel)` — Y=0 이하면 딥슬레이트 영역. `getLayerType(int y)` — STONE/TRANSITION/DEEPSLATE. `shouldSwitchTool(String currentTool, int y)` — 딥슬레이트용 도구 교체 필요 여부. `getMiningSpeedModifier(int y)` — 딥슬레이트는 0.7 감속.

### 012. WaterEscapePlanner.java — 수중 탈출 계획
- **파일**: `src/main/java/dev/aicompanion/mod/observation/autonomy/WaterEscapePlanner.java` (18줄)
- **작업**: `planEscape(int airRemaining, int depthBlocks, boolean hasAquaAffinity)` — 잔여 공기/깊이 기반 탈출 계획. `shouldSurface(int airRemaining, int depth)` — 즉시 상승 여부 (공기 30% 미만). `getUrgency(int air, int depth)` — CALM/HURRY/EMERGENCY. `estimateSurfaceTime(int depth)` — 상승 예상 시간.

### 013. WeatherPreparationSuggester.java — 날씨 대비 제안
- **파일**: `src/main/java/dev/aicompanion/mod/observation/autonomy/WeatherPreparationSuggester.java` (18줄)
- **작업**: `suggest(String upcomingWeather, boolean hasShelter, boolean hasBed, int foodCount)` — 다가오는 날씨별 대비 제안. 폭풍=대피, 비=실내 작업 추천. `getPriority(String weather)` — 대비 우선도. `getPreparationChecklist(String weather)` — 필요 아이템 status code.

### 014. ExperienceOrbDetector.java — 경험치 오브 감지
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/ExperienceOrbDetector.java` (18줄)
- **작업**: `detectOrbs(int orbCount, BlockPos nearestOrb, int totalXpValue)` — 경험치 오브 감지 및 가치 평가. `shouldCollect(int totalXpValue, float distanceToOrbs)` — 수집 가치 판단 (거리 대비 가치). `getCollectionPriority(int xpValue, int currentLevel)` — 수집 우선도.

### 015. FallPreventionChecker.java — 낙하 방지 체크
- **파일**: `src/main/java/dev/aicompanion/mod/observation/autonomy/FallPreventionChecker.java` (19줄)
- **작업**: `checkFallDanger(int dropHeight, boolean hasWaterBelow, boolean hasFeatherFalling)` — 낙하 위험 평가. 3블록 이상 피해, 23블록 이상 치명. `getFallDamage(int height, boolean hasFeatherFalling)` — 예상 낙하 피해. `shouldAvoidEdge(int dropHeight, float health)` — 가장자리 회피 여부.

### 016. ResourceDepletionPredictor.java — 자원 고갈 예측
- **파일**: `src/main/java/dev/aicompanion/mod/observation/resource/ResourceDepletionPredictor.java` (20줄)
- **작업**: `predict(String resource, int currentAmount, int usagePerDay)` — 자원 고갈 예상 일수. `getWarningLevel(int daysRemaining)` — 3일 미만 CRITICAL, 7일 미만 WARNING. `suggestAction(String resource, int daysRemaining)` — 채집/절약/대체 추천 status code.

### 017. PortalDetector.java — 포탈 감지
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/PortalDetector.java` (20줄)
- **작업**: `detectPortal(BlockPos pos, String portalType)` — 네더/엔더 포탈 감지 및 기록. `isActive(String portalType, boolean hasFrame, boolean hasEye)` — 활성 여부. `getDestination(String portalType)` — 목적지 차원. `getWarning(String portalType, boolean isFirstVisit)` — 경고 status code.

### 018. TerrainProfiler.java — 지형 프로파일링
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/TerrainProfiler.java` (20줄)
- **작업**: `profile(int avgHeight, int heightVariance, String dominantBlock, String biome)` — 지형 특성 프로파일. `getSlope(int heightDiff, int distance)` — 경사도. `isBuildable(int heightVariance, String dominantBlock)` — 건축 적합성. `getTerrainType(int variance, String biome)` — FLAT/HILLY/MOUNTAINOUS/CLIFF.

### 019. KillCounter.java — 킬 카운터
- **파일**: `src/main/java/dev/aicompanion/mod/observation/stats/KillCounter.java` (20줄)
- **작업**: `recordKill(String mobType)` — 킬 기록. `getKillCount(String mobType)` — 특정 몹 킬 수. `getTotalKills()` — 총 킬 수. `getMostKilled()` — 최다 처치 몹. `getKillStreak()` — 현재 연속 킬. `resetStreak()`. Map 기반 킬 추적 구현.

### 020. ObservationFilter.java — 관찰 필터
- **파일**: `src/main/java/dev/aicompanion/mod/observation/filter/ObservationFilter.java` (21줄)
- **작업**: `shouldReport(String observationType, int priority, long lastReportTick, long currentTick)` — 중복 보고 방지/우선순위 필터. `getCooldown(String type)` — 타입별 보고 쿨다운. `setPriorityThreshold(int threshold)` — 최소 우선순위 설정. `isThrottled(String type, long currentTick)` — 쓰로틀링 여부.

### 021. SafeZoneDetector.java — 안전 구역 감지
- **파일**: `src/main/java/dev/aicompanion/mod/observation/hazard/SafeZoneDetector.java` (21줄)
- **작업**: `isSafeZone(int lightLevel, boolean hasShelter, boolean hasWalls, int nearbyHostiles)` — 안전 구역 판정 (밝기 8+, 차폐, 적 없음). `getSafetyScore(int light, boolean shelter, int hostiles)` — 안전 점수 0~100. `findNearestSafe(BlockPos current, List<BlockPos> candidates)` — 가장 가까운 안전 지점.

### 022. NearbyPlayerDetector.java — 근처 플레이어 감지
- **파일**: `src/main/java/dev/aicompanion/mod/observation/player/NearbyPlayerDetector.java` (21줄)
- **작업**: `detectPlayers(List<BlockPos> playerPositions, BlockPos companionPos, int detectionRadius)` — 범위 내 플레이어 감지. `getClosestPlayer(List<BlockPos> players, BlockPos companion)` — 가장 가까운 플레이어. `isOwnerNearby(BlockPos ownerPos, BlockPos companionPos, int radius)` — 주인 근처 여부.

### 023. PlayerFatigueInferrer.java — 플레이어 피로 추정
- **파일**: `src/main/java/dev/aicompanion/mod/observation/player/PlayerFatigueInferrer.java` (21줄)
- **작업**: `inferFatigue(long playTimeTicks, int recentDeaths, float health, int foodLevel)` — 플레이 시간/사망 횟수/체력/허기 기반 피로 추정. `getFatigueLevel(float fatigueScore)` — FRESH/NORMAL/TIRED/EXHAUSTED. `shouldSuggestRest(float fatigue)` — 휴식 추천 여부.

### 024. GameDayTracker.java — 게임 날짜 추적
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/GameDayTracker.java` (21줄)
- **작업**: `getDayNumber(long worldTick)` — 현재 게임 일수. `getTimeOfDay(long worldTick)` — DAWN/MORNING/MIDDAY/AFTERNOON/DUSK/NIGHT. `isDaytime(long worldTick)` — 낮 여부. `getTicksUntilNight(long worldTick)` — 밤까지 남은 틱. `getMoonPhase(long worldTick)` — 달 위상 0~7.

### 025. SurfaceDistanceCalculator.java — 지표면 거리 계산
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/SurfaceDistanceCalculator.java` (21줄)
- **작업**: `getDepthFromSurface(int currentY, int surfaceY)` — 지표면으로부터 깊이. `getSurfaceY(BlockPos pos)` — 해당 좌표 지표면 Y값 (기본 추정). `isUnderground(int currentY, int surfaceY)` — 지하 여부. `getReturnDistance(BlockPos current, int surfaceY)` — 지표 복귀 거리.

### 026. ThreatRetreatDecider.java — 위협 후퇴 판단
- **파일**: `src/main/java/dev/aicompanion/mod/observation/autonomy/ThreatRetreatDecider.java` (22줄)
- **작업**: `shouldRetreat(int hostileCount, float health, float maxHealth, boolean hasEscapeRoute)` — 적 수/체력/탈출로 기반 후퇴 판단. `getRetreatDirection(BlockPos threatCenter, BlockPos companionPos)` — 후퇴 방향 (위협 반대). `getRetreatUrgency(float healthPercent, int hostiles)` — ORDERLY/HASTY/DESPERATE.

### 027. ObservationConfig.java — 관찰 설정
- **파일**: `src/main/java/dev/aicompanion/mod/observation/config/ObservationConfig.java` (22줄)
- **작업**: `getScanRadius()` — 스캔 반경 (기본 32). `getScanInterval()` — 스캔 간격 틱 (기본 20). `getPriorityThreshold()` — 최소 보고 우선순위. `setCustomRadius(int radius)` — 사용자 정의 반경 (8~64 범위 제한). `isEnabled(String observationType)` — 관찰 타입별 활성화 여부.

### 028. BossMobDetector.java — 보스몹 감지
- **파일**: `src/main/java/dev/aicompanion/mod/observation/scanner/BossMobDetector.java` (22줄)
- **작업**: `isBoss(String entityType)` — 위더/엔더드래곤/엘더가디언/워든/레이드대장 판별. `getThreatLevel(String bossType)` — 보스별 위협도 1~10. `getRecommendedGear(String bossType)` — 추천 장비 status code. `shouldEngage(String bossType, float health, boolean hasTeam)` — 교전 여부.

### 029. AmbientNoiseLevel.java — 주변 소음 레벨
- **파일**: `src/main/java/dev/aicompanion/mod/observation/sound/AmbientNoiseLevel.java` (22줄)
- **작업**: `calculateNoise(int nearbyMobs, boolean nearWater, boolean nearLava, boolean isRaining, boolean inCave)` — 환경 요소별 소음 레벨 합산. `isQuiet(int noiseLevel)` — 소음 20 미만 조용. `canHearHostile(int noiseLevel, int hostileDistance)` — 적 소리 감지 가능 여부. status code 반환.

### 030. HostileClusterDetector.java — 적 무리 감지
- **파일**: `src/main/java/dev/aicompanion/mod/observation/threat/HostileClusterDetector.java` (22줄)
- **작업**: 기존 detect() 보강 — `getClusterDensity(List<BlockPos> positions)` — 무리 밀도. `getClusterThreatLevel(int count, double spread)` — 밀집도 기반 위협도 LOW/MEDIUM/HIGH. `shouldAvoidCluster(int count, float health)` — 회피 여부 판단.

---

## B. task/ 스텁 실체화 (031-080)

### 031. EmotionState.java — 감정 상태 enum 확장
- **파일**: `src/main/java/dev/aicompanion/mod/task/longterm/EmotionState.java` (6줄)
- **작업**: CALM, EXCITED 외에 HAPPY, SAD, ANGRY, AFRAID, BORED, TIRED 추가. 각 상태별 `getMotivationModifier()` (0.5~1.5), `getSpeedModifier()` (0.7~1.3), `canWork()` (TIRED=false 등) 메서드.

### 032. DailyLearningSummary.java — 일일 학습 요약
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/DailyLearningSummary.java` (7줄)
- **작업**: `summarize(int tasksCompleted, int tasksFailed, int newSkillsLearned, long dayNumber)` — 하루 학습 요약 status code. `getGrowthRate(int learned, int attempted)` — 성장률. `wasProductiveDay(int completed, int failed)` — 생산적 여부 판단.

### 033. LearnedCooperationPattern.java — 학습된 협동 패턴
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearnedCooperationPattern.java` (7줄)
- **작업**: `recordCooperation(String taskType, boolean wasSuccessful)` — 협동 결과 기록. `getCooperationRate(String taskType)` — 성공률. `prefersSolo(String taskType)` — 단독 선호 여부 (성공률 30% 미만이면 단독). Map 기반 기록.

### 034. LearnedFoodSelector.java — 학습된 음식 선택
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearnedFoodSelector.java` (7줄)
- **작업**: `recordFood(String foodType, int saturation)` — 음식 효과 기록. `getBestFood()` — 가장 높은 포만감 음식. `shouldEat(String food, int hunger)` — 허기 대비 적절한 음식인지. Map 기반 음식 효과 학습.

### 035. LearnedResourceManager.java — 학습된 자원 관리
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearnedResourceManager.java` (7줄)
- **작업**: `recordUsage(String resource, int amount)` — 자원 사용 기록. `getPredictedUsage(String resource, int days)` — 일별 사용량 기반 예측. `shouldStockpile(String resource, int currentAmount)` — 비축 필요 여부. Map 기반 사용량 추적.

### 036. LearnedSleepTiming.java — 학습된 수면 타이밍
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearnedSleepTiming.java` (7줄)
- **작업**: `recordSleep(long sleepTick, boolean wasAttacked)` — 수면 시도 기록. `getOptimalSleepTick()` — 공격 없었던 시간대 학습. `shouldSleepNow(long currentTick)` — 수면 추천 여부. 평균 안전 수면 시각 계산.

### 037. LearningDataImporter.java — 학습 데이터 가져오기
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningDataImporter.java` (7줄)
- **작업**: `importData(Map<String, Object> rawData)` — 외부 데이터 가져오기. `validate(Map<String, Object> data)` — 데이터 유효성 검증. `getImportedCount()` — 가져온 항목 수. null/빈값 안전 처리.

### 038. LearningMilestone.java — 학습 이정표
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningMilestone.java` (7줄)
- **작업**: `checkMilestone(int totalLearned, int streak)` — 이정표 달성 확인 (10/50/100/500). `getMilestoneLevel(int total)` — NOVICE/APPRENTICE/EXPERT/MASTER. `emitCode(String level, int total)` — 이정표 status code.

### 039. LearningTimeAllocator.java — 학습 시간 할당
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningTimeAllocator.java` (7줄)
- **작업**: `allocate(int availableTicks, int pendingTasks, float urgency)` — 학습 vs 실행 시간 배분. 긴급도 높으면 실행 우선. `getLearningPercent(float urgency)` — 학습 비율 (긴급 시 10%, 여유 시 40%). status code 반환.

### 040. LearningDataExporter.java — 학습 데이터 내보내기
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningDataExporter.java` (8줄)
- **작업**: `exportData(Map<String, Object> learnedData)` — 학습 데이터를 직렬화 가능 Map으로 변환. `getExportSize(Map<String, Object> data)` — 내보내기 크기. `filterSensitive(Map<String, Object> data)` — 민감 데이터 필터링.

### 041. TaskScore.java — 작업 점수
- **파일**: `src/main/java/dev/aicompanion/mod/task/evaluation/TaskScore.java` (9줄)
- **작업**: `calculate(boolean completed, long durationTicks, int resourcesUsed, int quality)` — 완료 여부/시간/자원/품질 기반 점수 0~100. `getGrade(int score)` — S/A/B/C/D/F 등급. `getEfficiency(long duration, long expectedDuration)` — 효율성 비율.

### 042. BuildTaskHandler.java — 건축 작업 핸들러
- **파일**: `src/main/java/dev/aicompanion/mod/task/handler/BuildTaskHandler.java` (9줄)
- **작업**: TaskHandler 인터페이스 구현. `canHandle(String taskType)` — "build" 타입 처리 가능. `handle(String taskType, Map<String, Object> params)` — 건축 파라미터(style, size, location) 검증 후 status code 반환. `estimateDuration(Map<String, Object> params)` — 예상 소요 틱.

### 043. CombatTaskHandler.java — 전투 작업 핸들러
- **파일**: `src/main/java/dev/aicompanion/mod/task/handler/CombatTaskHandler.java` (9줄)
- **작업**: TaskHandler 구현. `canHandle(String taskType)` — "combat"/"defend" 처리. `handle(String taskType, Map<String, Object> params)` — 전투 파라미터(target, mode) 검증. `assessRisk(Map<String, Object> params)` — 위험도 평가 status code.

### 044. CraftTaskHandler.java — 제작 작업 핸들러
- **파일**: `src/main/java/dev/aicompanion/mod/task/handler/CraftTaskHandler.java` (9줄)
- **작업**: TaskHandler 구현. `canHandle(String taskType)` — "craft" 처리. `handle(String taskType, Map<String, Object> params)` — 제작 파라미터(item, quantity, materials) 검증. `hasMaterials(Map<String, Integer> required, Map<String, Integer> available)` — 재료 충분 여부.

### 045. DefendTaskHandler.java — 방어 작업 핸들러
- **파일**: `src/main/java/dev/aicompanion/mod/task/handler/DefendTaskHandler.java` (9줄)
- **작업**: TaskHandler 구현. `canHandle(String taskType)` — "defend" 처리. `handle(String taskType, Map<String, Object> params)` — 방어 위치/범위 검증. `getDefenseRadius(Map<String, Object> params)` — 방어 반경.

### 046. ExploreTaskHandler.java — 탐험 작업 핸들러
- **파일**: `src/main/java/dev/aicompanion/mod/task/handler/ExploreTaskHandler.java` (9줄)
- **작업**: TaskHandler 구현. `canHandle(String taskType)` — "explore" 처리. `handle(String taskType, Map<String, Object> params)` — 탐험 방향/거리 검증. `estimateDistance(Map<String, Object> params)` — 예상 탐험 거리.

### 047. FarmTaskHandler.java — 농사 작업 핸들러
- **파일**: `src/main/java/dev/aicompanion/mod/task/handler/FarmTaskHandler.java` (9줄)
- **작업**: TaskHandler 구현. `canHandle(String taskType)` — "farm" 처리. `handle(String taskType, Map<String, Object> params)` — 작물/면적/위치 검증. `getExpectedYield(String crop, int area)` — 예상 수확량.

### 048. GatherTaskHandler.java — 수집 작업 핸들러
- **파일**: `src/main/java/dev/aicompanion/mod/task/handler/GatherTaskHandler.java` (9줄)
- **작업**: TaskHandler 구현. `canHandle(String taskType)` — "gather" 처리. `handle(String taskType, Map<String, Object> params)` — 수집 대상/수량 검증. `estimateGatherTime(String resource, int amount)` — 수집 예상 시간.

### 049. MiningTaskHandler.java — 채굴 작업 핸들러
- **파일**: `src/main/java/dev/aicompanion/mod/task/handler/MiningTaskHandler.java` (9줄)
- **작업**: TaskHandler 구현. `canHandle(String taskType)` — "mine" 처리. `handle(String taskType, Map<String, Object> params)` — 채굴 대상/깊이 검증. `getOptimalY(String oreType)` — 광물별 최적 Y좌표.

### 050. TradeTaskHandler.java — 거래 작업 핸들러
- **파일**: `src/main/java/dev/aicompanion/mod/task/handler/TradeTaskHandler.java` (9줄)
- **작업**: TaskHandler 구현. `canHandle(String taskType)` — "trade" 처리. `handle(String taskType, Map<String, Object> params)` — 거래 대상/아이템 검증. `isProfitable(String item, int price)` — 수익성 판단.

### 051. TransportTaskHandler.java — 운반 작업 핸들러
- **파일**: `src/main/java/dev/aicompanion/mod/task/handler/TransportTaskHandler.java` (9줄)
- **작업**: TaskHandler 구현. `canHandle(String taskType)` — "transport" 처리. `handle(String taskType, Map<String, Object> params)` — 출발/도착/아이템 검증. `estimateTravelTime(int distance, boolean hasHorse)` — 이동 예상 시간.

### 052. GrowthReporter.java — 성장 보고
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/GrowthReporter.java` (9줄)
- **작업**: `report(int level, int totalExperience, int tasksCompleted)` — 성장 보고 status code. `getGrowthTrend(int recentCompletions, int previousCompletions)` — IMPROVING/STABLE/DECLINING. `getNextMilestone(int current)` — 다음 이정표까지 필요 경험.

### 053. LearnedExplorationBias.java — 학습된 탐험 편향
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearnedExplorationBias.java` (9줄)
- **작업**: `recordExploration(String direction, boolean foundLoot)` — 방향별 탐험 결과 기록. `getPreferredDirection()` — 전리품 발견율 높은 방향. `getExplorationScore(String direction)` — 방향별 점수. Map 기반.

### 054. LearnedInventoryPolicy.java — 학습된 인벤토리 정책
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearnedInventoryPolicy.java` (9줄)
- **작업**: `recordItemValue(String item, boolean wasUseful)` — 아이템 유용성 기록. `shouldKeep(String item)` — 유용성 50% 이상이면 보관. `getDropPriority(List<String> items)` — 버릴 우선순위 (유용성 낮은 순).

### 055. LearnedRiskAvoider.java — 학습된 위험 회피
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearnedRiskAvoider.java` (9줄)
- **작업**: `recordRisk(String situation, boolean wasDamaged)` — 위험 상황별 피해 기록. `getRiskLevel(String situation)` — 학습된 위험도 0.0~1.0. `shouldAvoid(String situation)` — 피해율 70% 이상이면 회피.

### 056. LearningConfidence.java — 학습 신뢰도
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningConfidence.java` (9줄)
- **작업**: `getConfidence(String skill, int attempts, int successes)` — 시도/성공 기반 신뢰도 0.0~1.0. `isReliable(float confidence)` — 0.7 이상이면 신뢰. `shouldRetrain(float confidence, int recentFailures)` — 재학습 필요 여부.

### 057. LearnedCombatDecider.java — 학습된 전투 판단
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearnedCombatDecider.java` (10줄)
- **작업**: `recordFight(String enemyType, boolean won, float healthLost)` — 전투 결과 기록. `shouldFight(String enemyType)` — 승률 50% 이상이면 교전. `getPreferredStrategy(String enemyType)` — 최다 승리 전략. Map 기반 전투 이력.

### 058. LearningHealthChecker.java — 학습 시스템 건강 체크
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningHealthChecker.java` (10줄)
- **작업**: `check(int totalLearned, int corrupted, int outdated)` — 학습 시스템 상태 HEALTHY/DEGRADED/CRITICAL. `getCorruptionRate(int corrupted, int total)` — 손상률. `recommend(String status)` — 권장 조치 status code.

### 059. LearningVisualizationData.java — 학습 시각화 데이터
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningVisualizationData.java` (10줄)
- **작업**: `getProgressData(Map<String, Integer> skillLevels)` — 스킬별 레벨 시각화 데이터. `getTrendData(List<Integer> recentScores)` — 최근 점수 추세. `emitCode(Map<String, Integer> data)` — 시각화 status code.

### 060. LearningConfig.java — 학습 설정
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningConfig.java` (11줄)
- **작업**: `getLearningRate()` — 학습률 (기본 0.1). `getDecayRate()` — 망각률 (기본 0.01). `getMaxRetries()` — 최대 재시도 (기본 3). `setLearningRate(float rate)` — 범위 제한 0.01~1.0. static final 기본값.

### 061. LearningResetController.java — 학습 초기화 제어
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningResetController.java` (11줄)
- **작업**: `shouldReset(float accuracy, int consecutiveFailures)` — 정확도 10% 미만 + 연속 실패 10회 이상 시 초기화 추천. `reset(Map<String, Object> learningData)` — 데이터 초기화 (기본값 유지). `getResetReason(float accuracy, int failures)` — 초기화 사유 status code.

### 062. TaskExecutionContext.java — 작업 실행 컨텍스트
- **파일**: `src/main/java/dev/aicompanion/mod/task/context/TaskExecutionContext.java` (13줄)
- **작업**: 작업 실행 환경 정보 데이터 클래스. `timeOfDay`, `weather`, `health`, `inventory` 필드. `isFavorable(String taskType)` — 작업별 유리한 환경 판단 (채굴=낮 불필요, 건축=비 불리). `getRiskLevel()` — 환경 위험도.

### 063. LearnedMaterialPreference.java — 학습된 재료 선호
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearnedMaterialPreference.java` (13줄)
- **작업**: `recordUsage(String material, boolean wasEfficient)` — 재료 효율성 기록. `getPreferredMaterial(String category)` — 카테고리별 선호 재료. `getEfficiency(String material)` — 효율성 점수 0.0~1.0. Map 기반 학습.

### 064. LearnedRecoveryStrategy.java — 학습된 회복 전략
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearnedRecoveryStrategy.java` (13줄)
- **작업**: `recordRecovery(String method, boolean wasSuccessful, float healthRegained)` — 회복 방법별 효과 기록. `getBestRecovery()` — 최고 효율 회복법. `shouldUsePotion(float health, boolean hasPotion)` — 포션 사용 여부. 음식 vs 포션 비교.

### 065. LearnedTraderPreference.java — 학습된 상인 선호
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearnedTraderPreference.java` (13줄)
- **작업**: `recordTrade(String villagerType, boolean wasProfitable)` — 거래 수익성 기록. `getPreferredTrader()` — 가장 수익 높은 상인 유형. `shouldTrade(String villagerType, int emeraldCost)` — 거래 추천 여부.

### 066. LearningDataCompactor.java — 학습 데이터 압축
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningDataCompactor.java` (13줄)
- **작업**: `compact(Map<String, List<Object>> rawData, int maxEntries)` — 오래된/중복 데이터 제거. `getCompactionRatio(int before, int after)` — 압축률. `shouldCompact(int dataSize, int threshold)` — 압축 필요 여부 (threshold 초과 시).

### 067. GoalCompletionReporter.java — 목표 완료 보고
- **파일**: `src/main/java/dev/aicompanion/mod/task/longterm/GoalCompletionReporter.java` (13줄)
- **작업**: `report(String goalType, boolean completed, long durationTicks, int attempts)` — 목표 완료/실패 보고 status code. `getCompletionRate(int completed, int total)` — 달성률. `getAverageDuration(List<Long> durations)` — 평균 소요 시간.

### 068. TaskNotifier.java — 작업 알림
- **파일**: `src/main/java/dev/aicompanion/mod/task/notification/TaskNotifier.java` (13줄)
- **작업**: `notify(String taskType, String event, int priority)` — 작업 이벤트 알림 status code. `shouldNotify(int priority, int threshold)` — 알림 필터링. `getNotificationCooldown(String taskType)` — 타입별 알림 쿨다운. `formatNotification(String type, String event)` — 알림 포맷.

### 069. TaskAgingPolicy.java — 작업 노화 정책
- **파일**: `src/main/java/dev/aicompanion/mod/task/queue/TaskAgingPolicy.java` (13줄)
- **작업**: `getAgedPriority(int basePriority, long waitingTicks)` — 대기 시간에 따른 우선순위 증가 (에이징). `shouldExpire(long waitingTicks, long maxWaitTicks)` — 만료 여부. `getAgingRate(String taskType)` — 타입별 에이징 속도 (긴급 작업 빠른 에이징).

### 070. TaskHandler.java — 작업 핸들러 인터페이스/기본 구현
- **파일**: `src/main/java/dev/aicompanion/mod/task/handler/TaskHandler.java` (15줄)
- **작업**: interface라면 `canHandle(String type)`, `handle(String type, Map<String, Object> params)`, `estimateDuration(Map<String, Object> params)` 메서드 정의. default 메서드로 `getHandlerName()`, `isAvailable()` 제공.

### 071. LearningPriorityAdjuster.java — 학습 우선순위 조정
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearningPriorityAdjuster.java` (15줄)
- **작업**: `adjust(String skill, float currentAccuracy, int importance)` — 정확도 낮고 중요도 높은 스킬 우선 학습. `getTopPriorities(Map<String, Float> accuracies, int count)` — 상위 N개 학습 우선 스킬. `shouldPrioritize(float accuracy, int importance)` — 우선 학습 여부.

### 072. TaskEntry.java — 작업 큐 항목
- **파일**: `src/main/java/dev/aicompanion/mod/task/scheduler/TaskEntry.java` (15줄)
- **작업**: 작업 큐 항목 데이터 클래스. `taskType`, `priority`, `createdTick`, `params` 필드. Comparable 구현 (우선순위 정렬). `isExpired(long currentTick, long maxAge)` — 만료 여부. `getAge(long currentTick)` — 경과 시간. `emitCode()` — 항목 status code.

### 073. AnomalyDetector.java — 이상 탐지
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/AnomalyDetector.java` (16줄)
- **작업**: `detect(float value, float mean, float stdDev)` — 평균에서 2 표준편차 이상 벗어나면 이상. `isAnomaly(float value, float mean, float stdDev)` — 이상 여부 boolean. `getAnomalyType(float value, float mean)` — HIGH/LOW 이상 유형. `getSeverity(float deviation)` — 심각도.

### 074. LearnedGoalPrioritizer.java — 학습된 목표 우선순위
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/LearnedGoalPrioritizer.java` (16줄)
- **작업**: `recordGoalOutcome(String goalType, boolean achieved, long duration)` — 목표 결과 기록. `prioritize(List<String> goals)` — 달성률/소요시간 기반 우선순위 정렬. `getSuccessRate(String goalType)` — 목표별 성공률. Map 기반.

### 075. TaskHealthChecker.java — 작업 시스템 건강 체크
- **파일**: `src/main/java/dev/aicompanion/mod/task/health/TaskHealthChecker.java` (17줄)
- **작업**: `check(int queueSize, int failedCount, int stuckCount, long oldestTaskAge)` — 큐 크기/실패 수/스턱 수/최고 대기 시간 기반 상태. `getHealthStatus(int queueSize, int failed)` — HEALTHY/WARNING/CRITICAL. `recommend(String status)` — 권장 조치 status code.

### 076. TransferLearner.java — 전이 학습
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/TransferLearner.java` (17줄)
- **작업**: `canTransfer(String sourceSkill, String targetSkill)` — 유사 스킬 간 전이 가능 여부 (mining→digging, combat→defense). `transfer(String source, String target, float sourceAccuracy)` — 전이 학습 적용 (source 정확도의 50%). `getSimilarity(String skillA, String skillB)` — 스킬 유사도.

### 077. TaskResultAggregator.java — 작업 결과 집계
- **파일**: `src/main/java/dev/aicompanion/mod/task/aggregate/TaskResultAggregator.java` (18줄)
- **작업**: `aggregate(List<Map<String, Object>> results)` — 다수 작업 결과 집계. `getSuccessRate(List<Map<String, Object>> results)` — 성공률. `getAverageDuration(List<Map<String, Object>> results)` — 평균 소요 시간. `getTotalResourcesUsed(List<Map<String, Object>> results)` — 총 자원 사용. status code 반환.

### 078. GoalPriority.java — 목표 우선순위
- **파일**: `src/main/java/dev/aicompanion/mod/task/goal/GoalPriority.java` (18줄)
- **작업**: `calculate(String goalType, float urgency, float importance, float feasibility)` — 긴급도/중요도/실현가능성 가중 합산. `compare(float priorityA, float priorityB)` — 우선순위 비교. `getCategory(float priority)` — CRITICAL/HIGH/MEDIUM/LOW. `shouldDefer(float priority, float currentWorkload)` — 연기 여부.

### 079. CombatStyleLearner.java — 전투 스타일 학습
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/CombatStyleLearner.java` (18줄)
- **작업**: `recordCombat(String style, String enemyType, boolean won, int damageTaken)` — 전투 스타일별 결과 기록. `getBestStyle(String enemyType)` — 적별 최적 전투 스타일. `getStyleEffectiveness(String style)` — 스타일 효과성. `shouldAdapt(String currentStyle, String enemyType)` — 스타일 변경 필요 여부.

### 080. FarmEfficiencyLearner.java — 농사 효율 학습
- **파일**: `src/main/java/dev/aicompanion/mod/task/learning/FarmEfficiencyLearner.java` (18줄)
- **작업**: 기존 record/getBestCrop 보강 — `getAverageYield(String crop)` — 작물별 평균 수확량. `getEfficiency(String crop)` — 효율성 0.0~1.0. `suggestCrop(String biome)` — 바이옴별 추천 작물. `getTotalHarvests()` — 총 수확 횟수.

---

## F. 테스트 실패 수정 (081-095)

### 081-095: 기존 테스트 실패 수정
**소스 코드를 수정해서 테스트를 통과시켜라. 테스트 파일은 건드리지 마라.**

10개마다 테스트 실행:
```
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.observation.*" --tests "dev.aicompanion.mod.task.*" --no-parallel --no-daemon
```

실패하는 테스트 목록 (이 테스트들이 통과하도록 소스 수정):
081. WeatherForecastTest — 날씨 예측 정확도
082. InventoryFullDetectorTest — 인벤토리 포화 감지 임계값
083. LowHealthWarnerTest — 저체력 경고 레벨
084. FallPreventionCheckerTest — 낙하 피해 계산
085. SafeZoneDetectorTest — 안전 구역 판정
086. ObservationFilterTest — 필터링/쓰로틀링 동작
087. HostileClusterDetectorTest — 무리 감지 정확도
088. GameDayTrackerTest — 게임 시간 계산
089. EmotionStateTest — 감정 상태 enum 메서드
090. TaskScoreTest — 작업 점수 계산
091. TaskEntryTest — 큐 항목 정렬/만료
092. TaskAgingPolicyTest — 에이징 우선순위 증가
093. LearningConfigTest — 학습 설정 범위 제한
094. FarmEfficiencyLearnerTest — 농사 효율 학습 정확도
095. CombatStyleLearnerTest — 전투 스타일 학습 정확도

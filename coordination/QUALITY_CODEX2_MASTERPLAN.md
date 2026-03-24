# CODEX2 품질 패치 지시서 (V1/V2 이후 실행)

> V1, V2에서 만든 파일들 중 빈 껍데기(스텁)를 실제 동작하는 코드로 교체한다.
> 기존 테스트가 통과하도록 소스 코드를 수정한다.

## 절대 규칙
1. 질문하지 마라. 가장 안전한 방향으로 구현.
2. RegistryLexicon에 키워드 추가 금지.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox 제한). 컴파일 에러 방지에 집중: import 확인, 타입 일치, 존재하는 메서드만 호출. float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: build/*, gather/GatherController, memory/MemorySystem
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
- [ ] A-001 ~ A-050: build/ 스텁 실체화 (50개)
- [ ] B-051 ~ B-069: memory/ 스텁 실체화 (19개)
- [ ] F-070 ~ F-085: 테스트 실패 수정 (소스 코드 수정으로)

---

## A. build/ 스텁 실체화 (001-050)

### 001. StorageOptimizer.java — 저장소 배치 최적화
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/StorageOptimizer.java` (7줄)
- **작업**: `optimizeLayout(int roomWidth, int roomDepth, int chestCount)` — 공간 크기 대비 최적 상자 배치 계산. 벽면 우선 배치, 이중 상자 활용 여부 판단. `getAccessibilityScore(int chestCount, int openSides)` — 상자 접근성 점수.
- **참고**: BuildFurniturePlanner.java의 가구 배치 로직 참고

### 002. BuildValidationMetric.java — 건축 검증 메트릭
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/BuildValidationMetric.java` (8줄)
- **작업**: enum에 검증 메트릭 타입 추가 (STRUCTURAL_INTEGRITY, LIGHTING, ACCESSIBILITY, FIRE_SAFETY, FLOOD_RISK, MOB_SPAWN_RISK). 각 메트릭별 `getWeight()`, `getThreshold()` 반환 메서드 구현.

### 003. StructurePlacement.java — 구조물 배치 계산
- **파일**: `src/main/java/dev/aicompanion/mod/build/StructurePlacement.java` (10줄)
- **작업**: `calculatePlacement(BlockPos origin, int width, int depth, int height)` — 지형 기반 최적 배치 좌표 계산. 경사면 감지 및 평탄화 필요 블록 수 반환. `validatePlacement(BlockPos pos, int sizeX, int sizeZ)` — 배치 가능 여부 검증.
- **참고**: BuildController.java의 블록 배치 패턴 참고

### 004. ExpansionPlan.java — 건물 확장 계획
- **파일**: `src/main/java/dev/aicompanion/mod/build/evolution/ExpansionPlan.java` (10줄)
- **작업**: `planExpansion(int currentRooms, int requiredRooms, String direction)` — 확장 방향/규모 결정. `estimateExpansionCost(int additionalBlocks)` — 확장에 필요한 자원 계산. 동서남북/위 방향별 확장 전략 반환.
- **참고**: BuildExpansionPlanner.java 패턴 참고

### 005. AutoLightingPlacer.java — 자동 조명 배치
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/AutoLightingPlacer.java` (10줄)
- **작업**: `calculateLightPositions(int roomWidth, int roomDepth, int roomHeight)` — 몹 스폰 방지 최소 조명 수 및 좌표 계산. 광원 간격 최대 12블록 규칙 적용. `getLightLevel(BlockPos pos)` — 해당 좌표 밝기 추정.
- **참고**: BuildDecorationController.java 참고

### 006. BuildScheduler.java — 건축 작업 스케줄링
- **파일**: `src/main/java/dev/aicompanion/mod/build/queue/BuildScheduler.java` (10줄)
- **작업**: `schedule(List<BuildTask> tasks)` — 우선순위/의존성 기반 작업 순서 결정. 기초>벽>천장>인테리어 순. `getNextTask()` — 다음 실행할 작업 반환. `estimateCompletion(int remainingTasks)` — 예상 완료 시간.

### 007. BuildNamer.java — 건물 이름 생성
- **파일**: `src/main/java/dev/aicompanion/mod/build/catalog/BuildNamer.java` (11줄)
- **작업**: `generateName(String style, int roomCount, String primaryMaterial)` — 스타일/크기/재료 기반 status code 반환. `formatBuildId(String name, BlockPos pos)` — 고유 빌드 ID 생성. 자연어 문자열이 아닌 구조화된 status code로.

### 008. BedPlacer.java — 침대 배치 로직
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/BedPlacer.java` (11줄)
- **작업**: `findBedPosition(int roomWidth, int roomDepth, BlockPos roomOrigin)` — 벽면 인접 + 문에서 떨어진 최적 침대 위치 계산. `validateBedPlacement(BlockPos headPos, BlockPos footPos)` — 2블록 공간 확인. 침대 방향(남/북/동/서) 결정.

### 009. AccessibilityChecker.java — 접근성 검증
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/AccessibilityChecker.java` (11줄)
- **작업**: `checkAccess(BlockPos entrance, List<BlockPos> rooms)` — 입구에서 모든 방까지 경로 존재 여부 검증. `getInaccessibleRooms(BlockPos entrance, List<BlockPos> rooms)` — 접근 불가 방 목록. BFS/DFS 경로 탐색 구현.

### 010. BuildComparator.java — 건축물 비교
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/BuildComparator.java` (11줄)
- **작업**: `compare(int blocksA, int roomsA, int blocksB, int roomsB)` — 두 건축물 규모/품질 비교 status code 반환. `getSimilarityScore(String styleA, String styleB, int sizeA, int sizeB)` — 유사도 0.0~1.0 계산.

### 011. BuildCostCalculator.java — 건축 비용 계산
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/BuildCostCalculator.java` (11줄)
- **작업**: `calculateCost(Map<String, Integer> materialCounts)` — 재료별 가치 가중치 적용한 총 비용 계산. 희귀 재료(다이아몬드, 네더라이트)는 높은 가중치. `estimateMaterials(int width, int depth, int height, String style)` — 필요 재료 추정.

### 012. FireRiskChecker.java — 화재 위험 검증
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/FireRiskChecker.java` (11줄)
- **작업**: `checkFireRisk(List<String> materials, boolean hasLavaNeighbor, boolean hasWoodNearFurnace)` — 가연성 재료(나무, 양털) 근처 화원(용암, 화로) 감지. 위험도 LOW/MEDIUM/HIGH/CRITICAL 반환.

### 013. InteriorPathValidator.java — 실내 동선 검증
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/InteriorPathValidator.java` (11줄)
- **작업**: `validatePaths(int roomWidth, int roomDepth, List<BlockPos> furniture)` — 가구 배치 후 이동 가능 경로 검증. 최소 1블록 폭 통로 확보 확인. `getBlockedPaths()` — 막힌 경로 좌표 목록 반환.

### 014. MobSpawnRiskChecker.java — 몹 스폰 위험 체크
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/MobSpawnRiskChecker.java` (11줄)
- **작업**: `checkSpawnRisk(int lightLevel, boolean hasSlabs, boolean hasCarpet)` — 밝기 0 이하면 스폰 위험. 반블록/카펫 여부로 위험 감소 판단. `getDarkSpots(List<BlockPos> positions, Map<BlockPos, Integer> lightLevels)` — 어두운 지점 목록.

### 015. FurnaceOptimizer.java — 화로 배치 최적화
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/FurnaceOptimizer.java` (12줄)
- **작업**: `optimizePlacement(int furnaceCount, int roomWidth, boolean hasHoppers)` — 화로 배치 최적화. 호퍼 연결 시 일렬 배치, 수동이면 접근 용이 배치. `calculateSmeltingTime(int itemCount, int furnaceCount)` — 병렬 제련 시간 추정.

### 016. WorkstationPlacer.java — 작업대 배치
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/WorkstationPlacer.java` (12줄)
- **작업**: `placeWorkstations(List<String> stationTypes, int roomWidth, int roomDepth)` — 작업대/모루/인챈트 테이블 등 용도별 최적 위치 계산. 관련 장비 근접 배치(인챈트 테이블 + 책장). status code 반환.

### 017. BuildSecurityChecker.java — 건축물 보안 검사
- **파일**: `src/main/java/dev/aicompanion/mod/build/security/BuildSecurityChecker.java` (12줄)
- **작업**: `checkSecurity(boolean hasDoor, boolean hasLighting, boolean hasFence, int openings)` — 출입구/조명/울타리/개구부 기반 보안 점수 0~100. `getVulnerabilities()` — 취약점 목록 status code.

### 018. AreaCalculator.java — 면적 계산
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/AreaCalculator.java` (12줄)
- **작업**: `calculateFloorArea(int width, int depth)` — 바닥 면적 계산. `calculateVolume(int width, int depth, int height)` — 부피 계산. `calculateWallArea(int width, int depth, int height, int doorCount, int windowCount)` — 개구부 제외 벽 면적. `isSpaceSufficient(int area, int occupants)` — 인당 최소 면적 검증.

### 019. MiningExpansionDecider.java — 채굴 확장 판단
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningExpansionDecider.java` (13줄)
- **작업**: `shouldExpand(int oresFound, int blocksMinedSinceLastOre, int branchLength)` — 최근 채굴 대비 광물 발견률 기반 확장/축소/방향 전환 판단. 40블록 이상 광물 없으면 방향 전환 추천.
- **참고**: MiningPatternSelector.java 참고

### 020. ToolBreakPreventor.java — 도구 파손 방지
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/ToolBreakPreventor.java` (13줄)
- **작업**: `shouldStopMining(int toolDurability, int maxDurability)` — 내구도 10% 미만 시 중단 권고. `getToolWarningLevel(int durability, int maxDurability)` — SAFE/LOW/CRITICAL 레벨 반환. `estimateBlocksRemaining(int durability)` — 남은 채굴 블록 수 추정.

### 021. BuildTask.java — 건축 작업 단위
- **파일**: `src/main/java/dev/aicompanion/mod/build/queue/BuildTask.java` (13줄)
- **작업**: 건축 작업 데이터 클래스 완성. `priority`, `blockCount`, `estimatedTicks`, `dependencies` 필드. `isReady(Set<String> completedTasks)` — 의존성 충족 여부. `getProgress(int placedBlocks)` — 진행률 0.0~1.0. Comparable 구현으로 우선순위 정렬.

### 022. DefenseStructurePlanner.java — 방어 구조물 계획
- **파일**: `src/main/java/dev/aicompanion/mod/build/security/DefenseStructurePlanner.java` (15줄)
- **작업**: `planDefense(int baseWidth, int baseDepth, String threatLevel)` — 위협 레벨별 방어 구조 계획 (LOW=울타리, MEDIUM=벽+문, HIGH=해자+감시탑). `estimateDefenseMaterials(String defenseType, int perimeter)` — 방어용 재료 추정.

### 023. BuildTemplateLoader.java — 건축 템플릿 로드
- **파일**: `src/main/java/dev/aicompanion/mod/build/catalog/BuildTemplateLoader.java` (16줄)
- **작업**: `loadTemplate(String templateName)` — 템플릿 이름으로 빌드 데이터 로드. 내장 기본 템플릿(cabin, house, tower) Map 기반 관리. `getAvailableTemplates()` — 사용 가능 템플릿 목록. `getTemplateSize(String name)` — 템플릿 크기 반환.
- **참고**: BuildCatalog.java 참고

### 024. MiningProfitCalculator.java — 채굴 수익 계산
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningProfitCalculator.java` (16줄)
- **작업**: `calculateProfit(Map<String, Integer> oresCollected, int toolDurabilityUsed)` — 광물별 가치 계산 (다이아몬드=최고, 석탄=최저). 도구 소모 대비 순이익 반환. `isSessionProfitable(int totalValue, int toolCost)` — 수익성 판단.

### 025. BuildCelebration.java — 건축 완료 축하
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildCelebration.java` (17줄)
- **작업**: `celebrate(int totalBlocks, long buildDurationTicks, String style)` — 건축 규모/시간/스타일 기반 축하 status code 반환. 대형 건축(500+블록)이면 특별 status code. `getBuildRating(int blocks, long duration)` — 효율성 등급.

### 026. FatigueWorkModifier.java — 피로 작업 보정
- **파일**: `src/main/java/dev/aicompanion/mod/build/human/FatigueWorkModifier.java` (17줄)
- **작업**: `getSpeedModifier(int continuousWorkTicks)` — 연속 작업 시간에 따른 속도 감소 계수. 1200틱마다 10% 감소, 최소 0.5. `shouldTakeBreak(int continuousWorkTicks, float health)` — 휴식 필요 여부. `getBreakDuration(int fatigue)` — 권장 휴식 시간.

### 027. LavaExploiter.java — 용암 활용 채굴
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/LavaExploiter.java` (17줄)
- **작업**: `canExploitLava(boolean hasBucket, boolean hasFireResistance)` — 용암 활용 가능 여부. `planLavaRoute(BlockPos lavaPos, BlockPos targetPos)` — 안전 경로 계획. `calculateObsidianYield(int waterBuckets, int lavaExposedBlocks)` — 흑요석 생산 추정.
- **참고**: MiningPatternSelector.java 참고

### 028. BuildInterruptHandler.java — 건축 중단 처리
- **파일**: `src/main/java/dev/aicompanion/mod/build/safety/BuildInterruptHandler.java` (17줄)
- **작업**: `handleInterrupt(String reason, int completionPercent, boolean canResume)` — 중단 사유별 처리 (COMBAT=즉시중단, NIGHT=안전중단, RESOURCE=대기). `saveProgress(int placedBlocks, int totalBlocks)` — 진행 상태 저장. `canResume(String interruptReason)` — 재개 가능 여부.

### 029. BuildDefenseHandler.java — 건축 중 방어 처리
- **파일**: `src/main/java/dev/aicompanion/mod/build/defense/BuildDefenseHandler.java` (18줄)
- **작업**: `handleThreat(int threatCount, float companionHealth, int buildProgress)` — 건축 중 위협 감지 시 대응 (소수=무시/건축계속, 다수=건축중단/전투). `shouldFortifyFirst(int threatLevel, int wallsCompleted)` — 벽부터 쌓을지 판단.

### 030. TimedMiningSession.java — 시간 제한 채굴 세션
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/TimedMiningSession.java` (18줄)
- **작업**: `startSession(int maxDurationTicks, int targetOreCount)` — 채굴 세션 시작. `shouldEnd(int elapsedTicks, int oresFound, int toolDurability)` — 시간/목표/도구 상태 기반 종료 판단. `getSessionReport(int blocksMinned, int oresFound, long duration)` — 세션 결과 status code.

### 031. BuildRecommender.java — 건축 추천
- **파일**: `src/main/java/dev/aicompanion/mod/build/planning/BuildRecommender.java` (18줄)
- **작업**: `recommend(String biome, int availableMaterials, boolean hasNearbyWater)` — 바이옴/자원/지형 기반 건축 스타일 추천. 사막=사암, 눈=이글루, 숲=통나무집. `getTopRecommendations(int count)` — 상위 N개 추천 반환.

### 032. BuildGradeSystem.java — 건축물 등급
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/BuildGradeSystem.java` (18줄)
- **작업**: `grade(int structuralScore, int aestheticScore, int functionalScore)` — 구조/미관/기능 점수 기반 S/A/B/C/D 등급 부여. `getDetailedReport(String grade, int structural, int aesthetic, int functional)` — 등급 상세 status code.

### 033. BuildStructuralSafety.java — 구조 안전성 검사
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/BuildStructuralSafety.java` (18줄)
- **작업**: `checkSafety(int supportColumns, int roofSpan, boolean hasFoundation)` — 지지 기둥/지붕 경간/기초 기반 안전도 검증. 경간 6블록 초과 시 기둥 필수. `isStable(int width, int height, String material)` — 높이 대비 폭 안정성.

### 034. CopperOxidationManager.java — 구리 산화 관리
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/CopperOxidationManager.java` (19줄)
- **작업**: `getOxidationStage(long placedTick, long currentTick)` — 설치 후 경과 시간 기반 산화 단계 (NONE/EXPOSED/WEATHERED/OXIDIZED). `shouldWax(String desiredStage, String currentStage)` — 밀랍 처리 필요 여부. `estimateOxidationTime(String targetStage)` — 목표 단계까지 예상 시간.

### 035. DarkCaveHandler.java — 어두운 동굴 대응
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/DarkCaveHandler.java` (19줄)
- **작업**: `handleDarkArea(int lightLevel, int torchCount, boolean hasNightVision)` — 밝기/횃불/야간투시 기반 대응. `placeTorchInterval()` — 횃불 배치 간격 (최대 12블록). `isDangerous(int lightLevel, int nearbyHostiles)` — 위험도 판단. `getRecommendedTorches(int tunnelLength)` — 필요 횃불 수.

### 036. BuildImprovementSuggester.java — 건축 개선 제안
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/BuildImprovementSuggester.java` (19줄)
- **작업**: `suggest(int lightScore, int securityScore, int aestheticScore, int functionalScore)` — 가장 낮은 점수 영역에 개선 제안 status code. `getPrioritizedSuggestions(Map<String, Integer> scores)` — 우선순위별 개선 목록. 50점 미만 항목 우선.

### 037. BuildCostEstimator.java — 건축 비용 사전 추정
- **파일**: `src/main/java/dev/aicompanion/mod/build/planning/BuildCostEstimator.java` (20줄)
- **작업**: `estimate(String style, int width, int depth, int height)` — 스타일별 재료 단가 적용한 총 비용 사전 추정. `getMaterialList(String style, int volume)` — 필요 재료 목록과 수량. `estimateTime(int totalBlocks, float speedModifier)` — 예상 건축 시간 틱.

### 038. BuildSpeedController.java — 건축 속도 제어
- **파일**: `src/main/java/dev/aicompanion/mod/build/progress/BuildSpeedController.java` (20줄)
- **작업**: `getBlocksPerTick(float fatigue, boolean hasHaste, int toolTier)` — 피로/효과/도구 등급별 건축 속도. `adjustSpeed(float currentSpeed, String reason)` — 상황별 속도 조정 (비=감속, 야간=감속). `getOptimalWorkPeriod(float fatigue)` — 최적 연속 작업 시간.

### 039. BuildState.java — 건축 상태 관리
- **파일**: `src/main/java/dev/aicompanion/mod/build/progress/BuildState.java` (20줄)
- **작업**: 건축 진행 상태 데이터 클래스. PLANNING/GATHERING/BUILDING/DECORATING/COMPLETE 상태 enum. `transition(BuildPhase from, BuildPhase to)` — 상태 전이 유효성 검증. `getProgress()` — 전체 진행률 0.0~1.0. `getElapsedTicks()`, `getRemainingEstimate()`.

### 040. BuildRepairTaskGenerator.java — 수리 작업 생성
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/BuildRepairTaskGenerator.java` (20줄)
- **작업**: `generateRepairTasks(List<String> damages)` — 손상 목록에서 수리 작업 생성. `prioritizeRepairs(List<String> tasks)` — 구조적 손상 우선, 미관 손상 후순위. `estimateRepairCost(String damageType, int severity)` — 수리 비용 추정.
- **참고**: BuildRepairGenerator.java 참고

### 041. FloodRiskChecker.java — 침수 위험 검사
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/FloodRiskChecker.java` (20줄)
- **작업**: `checkFloodRisk(int buildY, boolean nearWater, boolean nearRiver, String biome)` — 수위/지형/바이옴 기반 침수 위험도 LOW/MEDIUM/HIGH. `getWaterProofingNeeded(String riskLevel)` — 필요한 방수 조치. 해수면(Y=63) 근처면 위험 증가.

### 042. FatigueSighEmitter.java — 피로 한숨 status code
- **파일**: `src/main/java/dev/aicompanion/mod/build/human/FatigueSighEmitter.java` (21줄)
- **작업**: `emitSigh(int fatigueTicks, float health, boolean isNight)` — 피로도/체력/시간대별 한숨 status code. 피로 단계별 다른 코드 (경미/보통/심각). `getSighInterval(int fatigue)` — 한숨 빈도 (피로 높을수록 잦음).

### 043. AmethystCollector.java — 자수정 수집 로직
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/AmethystCollector.java` (21줄)
- **작업**: `canCollect(String blockType, int toolTier)` — 자수정 수집 가능 여부 (실크터치 여부). `getGrowthStage(String budType)` — 성장 단계 (SMALL/MEDIUM/LARGE/CLUSTER). `shouldWaitForGrowth(String stage)` — CLUSTER 아니면 대기 추천. `calculateYield(int clusterCount)` — 예상 수확량.

### 044. MiningAutoReporter.java — 채굴 자동 보고
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningAutoReporter.java` (21줄)
- **작업**: `generateReport(int blocksMinned, Map<String, Integer> oresFound, int toolDurability, long sessionTicks)` — 채굴 세션 자동 보고 status code. `shouldReport(int blocksSinceLastReport)` — 50블록마다 중간 보고. `getEfficiencyRating(int ores, int blocks)` — 효율 등급.

### 045. CabinStyle.java — 오두막 건축 스타일
- **파일**: `src/main/java/dev/aicompanion/mod/build/style/CabinStyle.java` (21줄)
- **작업**: `getMaterials()` — 오두막 기본 재료 (원목, 나무 판자, 조약돌). `getWallPattern(int width, int height)` — 벽 패턴 (통나무+판자 교차). `getRoofType()` — 박공 지붕. `getDefaultSize()` — 7x7x5 기본 크기. status code 반환 형태.
- **참고**: BuildStyleChecker.java 참고

### 046. MedievalStyle.java — 중세 건축 스타일
- **파일**: `src/main/java/dev/aicompanion/mod/build/style/MedievalStyle.java` (21줄)
- **작업**: `getMaterials()` — 중세 재료 (석재, 원목 프레임, 석재 벽돌). `getWallPattern(int width, int height)` — 목골 구조(half-timber) 패턴. `getRoofType()` — 급경사 지붕. `getDefaultSize()` — 9x9x7.

### 047. ModernStyle.java — 현대 건축 스타일
- **파일**: `src/main/java/dev/aicompanion/mod/build/style/ModernStyle.java` (21줄)
- **작업**: `getMaterials()` — 현대 재료 (콘크리트, 유리, 철). `getWallPattern(int width, int height)` — 대형 유리+콘크리트 교차. `getRoofType()` — 평지붕. `getDefaultSize()` — 11x11x6.

### 048. BuildValidationReport.java — 건축 검증 보고서
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/BuildValidationReport.java` (21줄)
- **작업**: `generate(Map<String, Integer> scores, String grade)` — 전체 검증 결과 status code. `addIssue(String category, String description, String severity)` — 이슈 추가. `getIssueCount()`, `getCriticalIssueCount()`. `isPassable(int minScore)` — 최소 점수 이상 통과 여부.

### 049. WaterproofValidator.java — 방수 검증
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/WaterproofValidator.java` (21줄)
- **작업**: `validate(List<String> wallMaterials, boolean hasRoof, int basementDepth)` — 벽 재료 방수성/지붕 유무/지하 깊이 기반 검증. `getLeakPoints(int openings, boolean belowWaterLevel)` — 누수 지점 수. `recommendFix(String leakType)` — 수정 방법 status code.

### 050. DiamondMiningMode.java — 다이아몬드 채굴 모드
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/DiamondMiningMode.java` (22줄)
- **작업**: `activateDiamondMode(BlockPos currentPos)` 보강 — 기존 Y=-59 분기 채굴에 추가로 `shouldDeepslateShift(String currentBlock)` — 딥슬레이트 감지 시 도구 교체 판단. `getOptimalBranches(int toolDurability)` — 도구 내구도 기반 최적 분기 수. `estimateDiamondChance(int y)` — Y좌표별 다이아몬드 확률.

---

## B. memory/ 스텁 실체화 (051-069)

### 051. PlayerFeedbackSignal.java — 플레이어 피드백 enum 확장
- **파일**: `src/main/java/dev/aicompanion/mod/memory/PlayerFeedbackSignal.java` (9줄)
- **작업**: 기존 enum에 `getWeight()` 메서드 추가 — AFFIRMED=1.0, RESUMED=0.5, PAUSED=-0.3, REINSTRUCTED=-0.5, CANCELLED=-1.0. `isPositive()`, `isNegative()` 편의 메서드.
- **참고**: PlayerFeedbackLearning.java 사용 패턴 확인

### 052. PlayerPreferenceProfile.java — 플레이어 선호도 프로필
- **파일**: `src/main/java/dev/aicompanion/mod/memory/PlayerPreferenceProfile.java` (12줄)
- **작업**: `recordPreference(String category, String value)` — 선호도 기록 (건축스타일, 전투모드, 탐험방향 등). `getPreference(String category)` — 가장 빈번한 선호값 반환. `getConfidence(String category)` — 데이터 충분성 0.0~1.0.
- **참고**: PlayerPreferenceModel.java 참고

### 053. HabitProfile.java — 습관 프로필
- **파일**: `src/main/java/dev/aicompanion/mod/memory/HabitProfile.java` (14줄)
- **작업**: `recordActivity(String activity, long tick)` — 활동 시간대별 기록. `getMostActiveHour()` — 가장 활발한 시간대. `getPreferredActivities()` — 빈도순 활동 목록. `getHabitStrength(String activity)` — 습관 강도 0.0~1.0.
- **참고**: PlayerHabitAnalyzer.java 참고

### 054. MemoryEventType.java — 메모리 이벤트 타입 enum
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryEventType.java` (15줄)
- **작업**: enum에 `getDefaultImportance()` — 타입별 기본 중요도 (COMBAT=0.8, BUILD=0.6, EXPLORE=0.5 등). `getDecayRate()` — 타입별 망각 속도. `shouldAutoLog()` — 자동 기록 여부.
- **참고**: MemoryEvent.java, MemorySystem.java 사용 패턴 확인

### 055. MemoryCleanupScheduler.java — 메모리 정리 스케줄러
- **파일**: `src/main/java/dev/aicompanion/mod/memory/management/MemoryCleanupScheduler.java` (15줄)
- **작업**: `shouldCleanup(int memoryCount, long lastCleanupTick, long currentTick)` — 메모리 수/경과 시간 기반 정리 시점 판단. `getCleanupInterval(int memoryCount)` — 메모리 많을수록 짧은 간격. `selectForRemoval(int targetCount)` — 중요도 낮은 순 제거 대상 선택.

### 056. EmotionBehaviorModifier.java — 감정 행동 보정
- **파일**: `src/main/java/dev/aicompanion/mod/memory/emotion/EmotionBehaviorModifier.java` (17줄)
- **작업**: `modifyBehavior(String emotion, String baseAction)` — 감정 상태별 행동 보정. 슬픔=느린동작, 기쁨=빠른동작, 두려움=회피 우선. `getMotivationMultiplier(String emotion)` — 동기 계수. `shouldOverrideAction(String emotion, String action)` — 감정이 행동을 덮어쓸지 판단.

### 057. ImportanceRanker.java — 중요도 랭킹
- **파일**: `src/main/java/dev/aicompanion/mod/memory/index/ImportanceRanker.java` (19줄)
- **작업**: `rank(float baseImportance, long ageTicks, int accessCount, boolean playerInvolved)` — 기본 중요도/경과 시간/접근 횟수/플레이어 관여 가중 계산. `getTopN(List<MemoryEvent> events, int n)` — 상위 N개 반환. 시간 경과에 따른 중요도 감쇠(decay) 적용.

### 058. MemoryMigrator.java — 메모리 마이그레이션
- **파일**: `src/main/java/dev/aicompanion/mod/memory/migration/MemoryMigrator.java` (19줄)
- **작업**: `migrate(int fromVersion, int toVersion, Map<String, Object> data)` — 버전 간 데이터 변환. `needsMigration(int currentVersion, int targetVersion)` — 마이그레이션 필요 여부. `getLatestVersion()` — 최신 스키마 버전. 누락 필드 기본값 채우기.

### 059. DiaryGenerator.java — 일지 생성
- **파일**: `src/main/java/dev/aicompanion/mod/memory/narrative/DiaryGenerator.java` (20줄)
- **작업**: `generateEntry(List<MemoryEvent> dayEvents, long dayNumber)` — 하루 이벤트를 요약한 일지 status code. `categorizeDay(int combatEvents, int buildEvents, int exploreEvents)` — 하루 유형 분류 (전투의 날/건축의 날 등). `getHighlight(List<MemoryEvent> events)` — 가장 중요한 이벤트 선택.

### 060. NearbyEventFinder.java — 근처 이벤트 검색
- **파일**: `src/main/java/dev/aicompanion/mod/memory/query/NearbyEventFinder.java` (20줄)
- **작업**: `findNearby(BlockPos center, int radius, List<MemoryEvent> events)` — 좌표/반경 기반 이벤트 검색. `findRecent(long currentTick, long maxAge, List<MemoryEvent> events)` — 최근 이벤트 검색. `findByType(MemoryEventType type, List<MemoryEvent> events)` — 타입별 필터.

### 061. MemoryCapacityManager.java — 메모리 용량 관리
- **파일**: `src/main/java/dev/aicompanion/mod/memory/management/MemoryCapacityManager.java` (21줄)
- **작업**: `isNearCapacity(int currentCount, int maxCapacity)` — 80% 이상이면 true. `getUsagePercent(int current, int max)` — 사용률. `evict(int countToRemove, List<MemoryEvent> events)` — 중요도 낮은 순 제거. `getCapacityStatus(int current, int max)` — NORMAL/WARNING/CRITICAL status code.

### 062. TrustBasedBehavior.java — 신뢰 기반 행동
- **파일**: `src/main/java/dev/aicompanion/mod/memory/social/TrustBasedBehavior.java` (21줄)
- **작업**: `modifyAction(float trustLevel, String action)` — 신뢰도별 행동 보정. 낮은 신뢰=거부/경계, 높은 신뢰=적극 수행. `shouldShareResources(float trustLevel)` — 자원 공유 의향. `getResponseDelay(float trustLevel)` — 신뢰 낮으면 응답 지연.

### 063. MemoryHealthChecker.java — 메모리 시스템 건강 체크
- **파일**: `src/main/java/dev/aicompanion/mod/memory/management/MemoryHealthChecker.java` (22줄)
- **작업**: `checkHealth(int totalMemories, int corruptedCount, long lastCleanupAge)` — 메모리 시스템 상태 HEALTHY/DEGRADED/CRITICAL. `getCorruptionRate(int corrupted, int total)` — 손상률. `recommend(String healthStatus)` — 상태별 권장 조치 status code.

### 064. AdventureSummarizer.java — 모험 요약
- **파일**: `src/main/java/dev/aicompanion/mod/memory/narrative/AdventureSummarizer.java` (24줄)
- **작업**: `summarize(List<MemoryEvent> events, long startTick, long endTick)` — 기간 내 이벤트 요약 status code. `getAdventureType(int combatRatio, int exploreRatio, int buildRatio)` — 모험 유형 분류. `getMilestones(List<MemoryEvent> events)` — 주요 이정표 추출. `getCompletionRate(int goalsSet, int goalsCompleted)` — 목표 달성률.

### 065. ImportanceRecalculator.java — 중요도 재계산
- **파일**: `src/main/java/dev/aicompanion/mod/memory/importance/ImportanceRecalculator.java` (25줄)
- **작업**: `recalculate(MemoryEvent event, long currentTick)` — 시간 경과/접근 빈도/관련 이벤트 수 기반 중요도 재계산. `applyDecay(float importance, long ageTicks)` — 시간 감쇠 적용 (지수 감소). `boost(float importance, String reason)` — 재접근/관련 이벤트 발생 시 중요도 부스트.

### 066. MemoryNbtSerializer.java — NBT 직렬화
- **파일**: `src/main/java/dev/aicompanion/mod/memory/persistence/MemoryNbtSerializer.java` (25줄)
- **작업**: `serialize(MemoryEvent event)` — MemoryEvent를 NbtCompound로 변환. `deserialize(NbtCompound nbt)` — NbtCompound에서 MemoryEvent 복원. `serializeAll(List<MemoryEvent> events)` — 전체 직렬화. `getVersion()` — 직렬화 버전.
- **참고**: net.minecraft.nbt.NbtCompound 사용

### 067. ResourceDepletionLearner.java — 자원 고갈 학습
- **파일**: `src/main/java/dev/aicompanion/mod/memory/learning/ResourceDepletionLearner.java` (26줄)
- **작업**: `recordDepletion(String resource, BlockPos location, long tick)` — 자원 고갈 기록. `predictDepletion(String resource, int currentAmount, int usageRate)` — 고갈 시점 예측. `getAlternativeResource(String depletedResource)` — 대체 자원 추천. `getDepletionHistory(String resource)` — 고갈 이력.

### 068. AchievementTracker.java — 업적 추적
- **파일**: `src/main/java/dev/aicompanion/mod/memory/narrative/AchievementTracker.java` (26줄)
- **작업**: `recordAchievement(String type, String detail, long tick)` — 업적 기록. `getAchievements()` — 전체 업적 목록. `hasAchievement(String type)` — 특정 업적 보유 여부. `getRecentAchievements(long sinceTick)` — 최근 업적. `getAchievementCount()` — 총 업적 수. `generateSummary()` — 업적 요약 status code.

### 069. MemoryStatistics.java — 메모리 통계
- **파일**: `src/main/java/dev/aicompanion/mod/memory/stats/MemoryStatistics.java` (26줄)
- **작업**: 기존 구현 보강 — `getAverageImportance(MemorySystem memorySystem)` 추가, `getOldestEventAge(MemorySystem ms, long currentTick)` 추가, `getAccessFrequency(MemorySystem ms)` — 접근 빈도 통계, `getHealthReport(MemorySystem ms)` — 전체 건강 status code.

---

## F. 테스트 실패 수정 (070-085)

### 070-085: 기존 테스트 실패 수정
**소스 코드를 수정해서 테스트를 통과시켜라. 테스트 파일은 건드리지 마라.**

10개마다 테스트 실행:
```
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.build.*" --tests "dev.aicompanion.mod.memory.*" --no-parallel --no-daemon
```

실패하는 테스트 목록 (이 테스트들이 통과하도록 소스 수정):
070. BuildValidationMetricTest — 메트릭 가중치/임계값 검증
071. BuildGradeSystemTest — 등급 부여 정확도
072. BuildCostCalculatorTest — 비용 계산 정확도
073. FireRiskCheckerTest — 화재 위험 판정
074. MobSpawnRiskCheckerTest — 몹 스폰 위험 판정
075. FloodRiskCheckerTest — 침수 위험 판정
076. BuildSchedulerTest — 작업 스케줄링 순서
077. DiamondMiningModeTest — 다이아몬드 채굴 활성화
078. MiningProfitCalculatorTest — 채굴 수익 계산
079. ToolBreakPreventorTest — 도구 파손 방지 임계값
080. MemoryEventTypeTest — 이벤트 타입 중요도/감쇠율
081. MemoryCleanupSchedulerTest — 정리 스케줄 판단
082. MemoryCapacityManagerTest — 용량 관리 임계값
083. ImportanceRankerTest — 중요도 랭킹 정확도
084. MemoryNbtSerializerTest — NBT 직렬화/역직렬화 왕복
085. MemoryStatisticsTest — 통계 정확도

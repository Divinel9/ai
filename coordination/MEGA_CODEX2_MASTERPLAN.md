# CODEX2 메가 지시서 (001-320)

## 절대 규칙
1. 질문하지 마라. 가장 안전한 방향으로 구현.
2. RegistryLexicon에 키워드 추가 금지.
3. 자연어 문자열 금지. status code만.
4. 5개마다 빌드: GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon
5. 소유권: build/*, gather/GatherController, memory/MemorySystem
6. 하드코딩 금지.
7. 멈추지 마라.
8. 에러 시 TODO 남기고 다음.

---

## A. 건축 완전체 (001-035)

### 001. [FORT 템플릿 15x8x15]
- **파일**: `src/main/java/dev/aicompanion/mod/build/StructureTemplate.java`
- **추가**: FORT 템플릿 — 15x8x15 크기, 4개 코너 타워(3x3) + 중앙 게이트(3폭)
- **상수**: `FORT_WIDTH = 15`, `FORT_HEIGHT = 8`, `FORT_DEPTH = 15`, `TOWER_SIZE = 3`, `GATE_WIDTH = 3`
- **테스트**: `StructureTemplateTest.testFortTemplate()` — 크기 검증 + 코너 타워 4개 + 게이트 존재
- **의존**: 없음

### 002. [건축 방향 자동 판단]
- **파일**: `src/main/java/dev/aicompanion/mod/build/planning/BuildOrientationDecider.java`
- **추가**: `decideFacing(playerYaw)` — 플레이어 facing 방향으로 문 배치 방향 결정 (N/S/E/W)
- **상수**: 없음
- **테스트**: `BuildOrientationDeciderTest.testFacingDecision()` — yaw 0→남, 90→서, 180→북, 270→동
- **의존**: 없음

### 003. [지형 스캔 — 건축 영역 내 장애물 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/build/TerrainScanner.java`
- **추가**: `scanObstacles(BlockPos origin, int width, int depth)` — 물/용암/비평탄 블록 리스트 반환
- **상수**: 없음
- **테스트**: `TerrainScannerTest.testObstacleDetection()` — 물/용암/공기 감지 확인
- **의존**: 없음

### 004. [지형 평탄화]
- **파일**: `src/main/java/dev/aicompanion/mod/build/planning/TerrainFlattener.java`
- **추가**: `flatten(BlockPos origin, int width, int depth)` — 불규칙 지형 자동 매움 (가장 빈번한 y레벨 기준)
- **상수**: 없음
- **테스트**: `TerrainFlattenerTest.testFlatten()` — 불규칙 지형 → 평탄 검증
- **의존**: 003 완료 후

### 005. [건축 재료 보유량 체크]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildMaterialProvisioner.java`
- **추가**: `computeRequiredMaterials(StructureTemplate template)` — 템플릿 기반 필요 재료 Map<Item, Integer> 반환
- **상수**: 없음
- **테스트**: `BuildMaterialProvisionerTest.testComputeRequired()` — FORT 템플릿 재료 수량 검증
- **의존**: 001 완료 후

### 006. [부족 재료 status code]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildMaterialProvisioner.java`
- **추가**: `checkMaterialShortage(template, inventory)` — 부족 시 status code `"build:materials_needed:oak_planks:24"` 반환
- **상수**: 없음
- **테스트**: `BuildMaterialProvisionerTest.testShortageStatusCode()` — 부족 재료 status code 형식 검증
- **의존**: 005 완료 후

### 007. [재료 fallback]
- **파일**: `src/main/java/dev/aicompanion/mod/build/material/MaterialSubstituter.java`
- **추가**: `substitute(Item required)` — oak→birch→cobblestone 순서로 대체 재료 반환
- **상수**: `WOOD_FALLBACK_ORDER` (oak, birch, spruce, cobblestone)
- **테스트**: `MaterialSubstituterTest.testFallbackOrder()` — oak 없으면 birch, birch 없으면 cobblestone
- **의존**: 006 완료 후

### 008. [건축 진행률 10% 단위 보고]
- **파일**: `src/main/java/dev/aicompanion/mod/build/progress/BuildProgressReporter.java`
- **추가**: `reportProgress(int placed, int total)` — 10% 단위로 status code `"build:progress:40"` 반환
- **상수**: `PROGRESS_STEP = 10`
- **테스트**: `BuildProgressReporterTest.testProgressStep()` — 39%→보고 안 함, 40%→보고
- **의존**: 없음

### 009. [건축 중단 → pausedBuildState 저장]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildController.java`
- **추가**: `pauseBuild()` — 현재 진행 상태를 `pausedBuildState` 필드에 저장 (위치, 진행률, 템플릿)
- **상수**: 없음
- **테스트**: `BuildControllerTest.testPauseBuild()` — 중단 후 pausedBuildState != null
- **의존**: 008 완료 후

### 010. [건축 재개 → pausedBuildState 복구]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildController.java`
- **추가**: `resumeBuild()` — pausedBuildState에서 복구하여 이어 건축
- **상수**: 없음
- **테스트**: `BuildControllerTest.testResumeBuild()` — 재개 후 pausedBuildState == null, 진행 계속
- **의존**: 009 완료 후

### 011. [건축 중 Torch 자동 설치]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/LightingPlanner.java`
- **추가**: `planTorches(BlockPos origin, int width, int depth)` — 내부 4블록 간격으로 횃불 위치 리스트 반환
- **상수**: `TORCH_INTERVAL = 4`
- **테스트**: `LightingPlannerTest.testTorchSpacing()` — 4블록 간격 검증
- **의존**: 없음

### 012. [건축 완료 → POI shelter 등록]
- **파일**: `src/main/java/dev/aicompanion/mod/build/MiningPoiRegistrar.java`
- **추가**: `registerShelterPoi(BlockPos center, String name)` — POI kind="shelter" MemorySystem에 등록
- **상수**: `POI_KIND_SHELTER = "shelter"`
- **테스트**: `MiningPoiRegistrarTest.testShelterPoiRegistered()` — MemorySystem에 shelter POI 존재 확인
- **의존**: 없음

### 013. [건축 완료 → 완성도 점수]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildQualityScorer.java`
- **추가**: `validateStructure(StructureTemplate template, BlockPos origin)` — 실제 배치 vs 템플릿 비교 → 0-100 점수
- **상수**: 없음
- **테스트**: `BuildQualityScorerTest.testValidateStructure()` — 완벽 배치 = 100점, 50% 누락 = 50점
- **의존**: 001 완료 후

### 014. [점수 80 미만 → 수리 태스크 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildRepairGenerator.java`
- **추가**: `generateRepairTask(int score, BlockPos origin)` — score < 80이면 수리 태스크 생성
- **상수**: `REPAIR_THRESHOLD = 80`
- **테스트**: `BuildRepairGeneratorTest.testRepairTaskGenerated()` — 점수 79 → 태스크 생성, 80 → 생성 안 함
- **의존**: 013 완료 후

### 015. [내부 가구 배치: 침대]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/FurniturePlacer.java`
- **추가**: `placeBed(BlockPos roomOrigin, Direction doorDir)` — 문 반대편 벽에 침대 배치 위치 계산
- **상수**: 없음
- **테스트**: `FurniturePlacerTest.testBedPlacement()` — 문이 남쪽이면 침대는 북쪽 벽
- **의존**: 002 완료 후

### 016. [내부 가구: 상자]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/FurniturePlacer.java`
- **추가**: `placeChest(BlockPos roomOrigin)` — 벽 옆 빈 공간에 상자 배치 위치 계산
- **상수**: 없음
- **테스트**: `FurniturePlacerTest.testChestPlacement()` — 벽 인접 + 침대와 겹치지 않음
- **의존**: 015 완료 후

### 017. [내부 가구: 화로]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/FurniturePlacer.java`
- **추가**: `placeFurnace(BlockPos roomOrigin)` — 코너에 화로 배치 위치 계산
- **상수**: 없음
- **테스트**: `FurniturePlacerTest.testFurnacePlacement()` — 코너 위치 검증
- **의존**: 016 완료 후

### 018. [2층 건물 중간 바닥 + 계단]
- **파일**: `src/main/java/dev/aicompanion/mod/build/multilevel/MultiFloorPlanner.java`
- **추가**: `planSecondFloor(BlockPos origin, int width, int depth, int floorY)` — 2층 바닥 블록 + 계단 위치 반환
- **상수**: `FLOOR_HEIGHT = 4`
- **테스트**: `MultiFloorPlannerTest.testSecondFloor()` — 바닥 블록 수 + 계단 존재 검증
- **의존**: 없음

### 019. [지하실]
- **파일**: `src/main/java/dev/aicompanion/mod/build/evolution/UndergroundExpander.java`
- **추가**: `planBasement(BlockPos origin, int width, int depth, int depthY)` — y-3까지 파고 바닥/벽 블록 리스트
- **상수**: `BASEMENT_DEPTH = 3`
- **테스트**: `UndergroundExpanderTest.testBasement()` — 깊이 3 + 바닥/벽 존재 검증
- **의존**: 없음

### 020. [발코니]
- **파일**: `src/main/java/dev/aicompanion/mod/build/multilevel/MultiFloorPlanner.java`
- **추가**: `planBalcony(BlockPos origin, Direction facing, int width)` — 2층 외부 돌출 플랫폼 + 울타리 블록 리스트
- **상수**: `BALCONY_DEPTH = 2`
- **테스트**: `MultiFloorPlannerTest.testBalcony()` — 돌출 2블록 + 울타리 존재
- **의존**: 018 완료 후

### 021. [건물 확장 — 기존 벽에 방 추가]
- **파일**: `src/main/java/dev/aicompanion/mod/build/expansion/BuildingExpander.java`
- **추가**: `expandRoom(BlockPos existingWall, Direction expandDir, int width, int depth)` — 기존 벽 한쪽에 방 추가
- **상수**: 없음
- **테스트**: `BuildingExpanderTest.testExpandRoom()` — 확장 후 문 연결 + 벽 공유
- **의존**: 없음

### 022. [건물 해체]
- **파일**: `src/main/java/dev/aicompanion/mod/build/demolition/BuildingDemolisher.java`
- **추가**: `demolish(BlockPos origin, StructureTemplate template)` — 위→아래 순차 제거 + 회수 가능 블록 리스트 반환
- **상수**: 없음
- **테스트**: `BuildingDemolisherTest.testDemolish()` — 제거 순서 위→아래 + 회수 리스트 크기 검증
- **의존**: 001 완료 후

### 023. [건물 스타일 학습]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/BuildingTypeLearner.java`
- **추가**: `learnStyle(StructureTemplate template, String styleName)` — 템플릿에서 재료 비율, 크기 패턴 학습하여 저장
- **상수**: 없음
- **테스트**: `BuildingTypeLearnerTest.testLearnStyle()` — 학습 후 getStyle(name) 반환 확인
- **의존**: 없음

### 024. [건물 카탈로그 — MemorySystem 저장]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildCatalog.java`
- **추가**: `saveToCatalog(BuildingData data)`, `listCatalog()` — 지은 건물 리스트를 MemorySystem에 저장/조회
- **상수**: 없음
- **테스트**: `BuildCatalogTest.testSaveAndList()` — 저장 후 리스트에 존재 확인
- **의존**: 없음

### 025. [건물 주변 울타리/펜스 자동 추가]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/LandscapePlanner.java`
- **추가**: `planFence(BlockPos buildingOrigin, int width, int depth, int offset)` — 건물 외곽 +offset 위치에 펜스 배치
- **상수**: `FENCE_OFFSET = 2`
- **테스트**: `LandscapePlannerTest.testFencePlacement()` — 4면 울타리 + 게이트 1개
- **의존**: 없음

### 026. [건물 주변 정원]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/GardenPlanner.java`
- **추가**: `planGarden(BlockPos buildingOrigin, int width, int depth)` — 울타리 안쪽에 꽃/잔디 배치 위치 반환
- **상수**: 없음
- **테스트**: `GardenPlannerTest.testGardenLayout()` — 꽃+잔디 위치가 건물 내부와 겹치지 않음
- **의존**: 025 완료 후

### 027. [건물 외부 조명]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/LandscapePlanner.java`
- **추가**: `planExteriorLighting(BlockPos fenceOrigin, int perimeter)` — 울타리 위 횃불 배치 (6블록 간격)
- **상수**: `EXTERIOR_TORCH_INTERVAL = 6`
- **테스트**: `LandscapePlannerTest.testExteriorLighting()` — 6블록 간격 횃불 검증
- **의존**: 025 완료 후

### 028. [재료 절약 — 이미 있는 블록 스킵]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildController.java`
- **추가**: `shouldSkipPlacement(BlockPos pos, Block expected)` — 이미 올바른 블록이면 true 반환 (배치 스킵)
- **상수**: 없음
- **테스트**: `BuildControllerTest.testSkipExistingBlock()` — 동일 블록 → 스킵, 다른 블록 → 배치
- **의존**: 없음

### 029. [건축 실패 원인 세분화 5가지]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildFeedbackGenerator.java`
- **추가**: `classifyFailure(BuildContext ctx)` — 5가지: `"build:fail:no_material"`, `"build:fail:obstructed"`, `"build:fail:out_of_reach"`, `"build:fail:unsafe_terrain"`, `"build:fail:interrupted"`
- **상수**: 없음
- **테스트**: `BuildFeedbackGeneratorTest.testFailureClassification()` — 각 원인별 올바른 status code
- **의존**: 없음

### 030. [건물 크기 파라미터]
- **파일**: `src/main/java/dev/aicompanion/mod/build/scale/BuildingScaler.java`
- **추가**: `scaleTemplate(String sizeHint)` — "큰"→11x7x11, "보통"→7x5x7, "작은"→5x4x5 크기 반환
- **상수**: `SIZE_LARGE = {11,7,11}`, `SIZE_MEDIUM = {7,5,7}`, `SIZE_SMALL = {5,4,5}`
- **테스트**: `BuildingScalerTest.testScaleHints()` — 각 힌트별 크기 검증
- **의존**: 없음

### 031. [건물 복제]
- **파일**: `src/main/java/dev/aicompanion/mod/build/clone/BuildingCloner.java`
- **추가**: `cloneBuilding(BuildingData source, BlockPos newOrigin)` — 이전 건물과 동일 구조를 새 위치에 재건
- **상수**: 없음
- **테스트**: `BuildingClonerTest.testClone()` — 원본과 복제본 블록 리스트 동일
- **의존**: 024 완료 후

### 032. [건물 미러링]
- **파일**: `src/main/java/dev/aicompanion/mod/build/clone/BuildingCloner.java`
- **추가**: `mirrorBuilding(BuildingData source, BlockPos newOrigin, Axis axis)` — 좌우(X축) 또는 전후(Z축) 반전
- **상수**: 없음
- **테스트**: `BuildingClonerTest.testMirror()` — X축 미러 시 좌표 반전 검증
- **의존**: 031 완료 후

### 033. [건물 회전]
- **파일**: `src/main/java/dev/aicompanion/mod/build/clone/BuildingCloner.java`
- **추가**: `rotateBuilding(BuildingData source, BlockPos newOrigin, int degrees)` — 90/180/270도 회전
- **상수**: 없음
- **테스트**: `BuildingClonerTest.testRotate()` — 90도 회전 시 (x,z)→(-z,x)
- **의존**: 031 완료 후

### 034. [건축 중 적 감지 → 일시정지 + 경고]
- **파일**: `src/main/java/dev/aicompanion/mod/build/safety/BuildSafetyChecker.java`
- **추가**: `checkHostileDuringBuild(int nearbyHostileCount)` — 적 감지 시 건축 일시정지 + status code `"build:hostile_detected"` 반환
- **상수**: 없음
- **테스트**: `BuildSafetyCheckerTest.testHostileDetection()` — 적 1+ → 일시정지 + 경고
- **의존**: 009 완료 후

### 035. [건축 완료 축하]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildFeedbackGenerator.java`
- **추가**: `celebrateCompletion(String buildingType)` — status code `"build:celebrate:house"` 등 반환
- **상수**: 없음
- **테스트**: `BuildFeedbackGeneratorTest.testCelebrate()` — "house" → "build:celebrate:house"
- **의존**: 없음

---

## B. 채굴 완전체 (036-065)

### 036. [광맥 추적 — 인접 동일 광석 스캔]
- **파일**: `src/main/java/dev/aicompanion/mod/build/VeinTracker.java`
- **추가**: `trackVein(BlockPos start, Block oreType)` — BFS로 인접 동일 광석 블록 리스트 반환
- **상수**: `MAX_VEIN_SIZE = 64`
- **테스트**: `VeinTrackerTest.testTrackVein()` — 8개 연결 광석 → 8개 반환
- **의존**: 없음

### 037. [branch mining 패턴]
- **파일**: `src/main/java/dev/aicompanion/mod/build/MiningPatternSelector.java`
- **추가**: `planBranchMine(BlockPos start, Direction mainDir, int length, int branches)` — 2블록 간격 수평 갱도 리스트
- **상수**: `BRANCH_SPACING = 2`
- **테스트**: `MiningPatternSelectorTest.testBranchMine()` — 간격 2 + 좌우 대칭 검증
- **의존**: 없음

### 038. [strip mining 패턴]
- **파일**: `src/main/java/dev/aicompanion/mod/build/MiningPatternSelector.java`
- **추가**: `planStripMine(BlockPos start, Direction dir, int length)` — 직선 수평 채굴 경로
- **상수**: 없음
- **테스트**: `MiningPatternSelectorTest.testStripMine()` — 직선 length 블록 검증
- **의존**: 없음

### 039. [도구 내구도 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/EquipmentManager.java`
- **추가**: `getToolDurability(ItemStack tool)` — 현재 내구도 / 최대 내구도 비율 반환
- **상수**: 없음
- **테스트**: `EquipmentManagerTest.testToolDurability()` — 100/250 → 0.4
- **의존**: 없음

### 040. [도구 교체 시점 알림]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/EquipmentManager.java`
- **추가**: `checkToolLow(ItemStack tool)` — 내구도 5 이하 → status code `"dig:tool_low:pickaxe:5"` 반환
- **상수**: `TOOL_LOW_THRESHOLD = 5`
- **테스트**: `EquipmentManagerTest.testToolLowAlert()` — 내구도 5 → 알림, 6 → null
- **의존**: 039 완료 후

### 041. [광석별 최적 y레벨]
- **파일**: `src/main/java/dev/aicompanion/mod/build/OreDepthOptimizer.java`
- **추가**: `getOptimalY(String oreId)` — diamond=-59, iron=16, gold=-16, coal=96, emerald=232, lapis=-1, redstone=-59, copper=48
- **상수**: 각 광석별 최적 Y값 static final 맵
- **테스트**: `OreDepthOptimizerTest.testOptimalY()` — diamond=-59, iron=16, coal=96
- **의존**: 없음

### 042. [채굴 안전: 용암 감지 → 즉시 정지]
- **파일**: `src/main/java/dev/aicompanion/mod/build/safety/BuildSafetyChecker.java`
- **추가**: `checkLavaAdjacent(BlockPos miningPos)` — 인접 6방향 용암 감지 시 status code `"dig:lava_danger"` + 정지
- **상수**: 없음
- **테스트**: `BuildSafetyCheckerTest.testLavaDetection()` — 인접 용암 → 정지
- **의존**: 없음

### 043. [채굴 안전: 물 감지 → 블록으로 막기]
- **파일**: `src/main/java/dev/aicompanion/mod/build/safety/BuildSafetyChecker.java`
- **추가**: `checkWaterAdjacent(BlockPos miningPos)` — 인접 물 감지 시 status code `"dig:water_block"` + 막기 위치 반환
- **상수**: 없음
- **테스트**: `BuildSafetyCheckerTest.testWaterDetection()` — 인접 물 → 막기 위치 반환
- **의존**: 없음

### 044. [채굴 안전: gravel 감지 → 옆에서 파기]
- **파일**: `src/main/java/dev/aicompanion/mod/build/safety/BuildSafetyChecker.java`
- **추가**: `checkGravelAbove(BlockPos miningPos)` — 위에 gravel/sand 감지 시 status code `"dig:gravel_above"` + 안전 방향 반환
- **상수**: 없음
- **테스트**: `BuildSafetyCheckerTest.testGravelDetection()` — 위 gravel → 옆 방향 반환
- **의존**: 없음

### 045. [채굴 경로 기억 — 왕복 네비게이션]
- **파일**: `src/main/java/dev/aicompanion/mod/build/DigController.java`
- **추가**: `recordPath(BlockPos pos)`, `getReturnPath()` — 채굴 경로 스택 저장 + 역순 반환
- **상수**: `MAX_PATH_LENGTH = 256`
- **테스트**: `DigControllerTest.testPathRecording()` — 기록 후 역순 검증
- **의존**: 없음

### 046. [수직 갱도 — 계단식 하강]
- **파일**: `src/main/java/dev/aicompanion/mod/build/DigController.java`
- **추가**: `planStaircase(BlockPos start, int targetY)` — 계단식(지그재그) 하강 경로 반환
- **상수**: 없음
- **테스트**: `DigControllerTest.testStaircase()` — 각 단계 y-1 + 수평 1블록 이동
- **의존**: 없음

### 047. [채굴 효율 통계 — 광석/분]
- **파일**: `src/main/java/dev/aicompanion/mod/build/DigController.java`
- **추가**: `computeOrePerMinute(int oreCount, long elapsedTicks)` — 분당 광석 수 계산
- **상수**: `TICKS_PER_MINUTE = 1200`
- **테스트**: `DigControllerTest.testOrePerMinute()` — 12광석/2400틱 → 6.0/분
- **의존**: 없음

### 048. [광석 우선순위]
- **파일**: `src/main/java/dev/aicompanion/mod/build/OreDepthOptimizer.java`
- **추가**: `getOrePriority(String oreId)` — diamond=1, emerald=2, iron=3, gold=4, coal=5 (낮을수록 높은 우선순위)
- **상수**: `ORE_PRIORITY` static final 맵
- **테스트**: `OreDepthOptimizerTest.testOrePriority()` — diamond < emerald < iron
- **의존**: 없음

### 049. [채굴 중 몹 감지 → 전투 또는 회피]
- **파일**: `src/main/java/dev/aicompanion/mod/build/safety/BuildSafetyChecker.java`
- **추가**: `checkHostileDuringMining(int hostileCount, float healthPercent)` — 체력 높으면 `"dig:mob_fight"`, 낮으면 `"dig:mob_flee"`
- **상수**: `FLEE_HEALTH_THRESHOLD = 0.3F`
- **테스트**: `BuildSafetyCheckerTest.testMobDuringMining()` — 체력 80%+적 → fight, 체력 20%+적 → flee
- **의존**: 없음

### 050. [인벤토리 꽉 찰 때 → 상자로 이동]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/InventoryController.java`
- **추가**: `checkInventoryFull()` — 인벤토리 꽉 차면 status code `"dig:inventory_full"` + 가장 가까운 상자 POI 반환
- **상수**: 없음
- **테스트**: `InventoryControllerTest.testInventoryFullRedirect()` — 꽉 참 → 상자 위치 반환
- **의존**: 없음

### 051. [채굴 후 쓸모없는 블록 버리기]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/InventoryController.java`
- **추가**: `shouldDiscard(Item item, int count)` — cobblestone 128개 이상이면 초과분 버리기 판단
- **상수**: `COBBLE_DISCARD_THRESHOLD = 128`
- **테스트**: `InventoryControllerTest.testDiscardCobblestone()` — 128→버림, 127→유지
- **의존**: 없음

### 052. [폐광 탐색 — 레일/거미줄 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/build/DigController.java`
- **추가**: `detectMineshaft(BlockPos pos)` — 주변 레일/거미줄 감지 시 status code `"dig:mineshaft_found"`
- **상수**: 없음
- **테스트**: `DigControllerTest.testMineshaftDetection()` — 레일 감지 → true
- **의존**: 없음

### 053. [보물 상자 탐지]
- **파일**: `src/main/java/dev/aicompanion/mod/build/DigController.java`
- **추가**: `detectTreasureChest(BlockPos pos)` — 체스트 + 근처 모스스톤 감지 시 status code `"dig:treasure_found"`
- **상수**: `TREASURE_SCAN_RADIUS = 4`
- **테스트**: `DigControllerTest.testTreasureDetection()` — 체스트+모스스톤 → true
- **의존**: 없음

### 054. [희귀 광석 발견 알림]
- **파일**: `src/main/java/dev/aicompanion/mod/build/DigController.java`
- **추가**: `notifyRareOre(String oreId, int count)` — status code `"dig:rare_find:diamond:3"` 반환
- **상수**: `RARE_ORES` (diamond, emerald, ancient_debris)
- **테스트**: `DigControllerTest.testRareOreNotification()` — diamond 3개 → "dig:rare_find:diamond:3"
- **의존**: 없음

### 055. [채굴 깊이 자동 결정]
- **파일**: `src/main/java/dev/aicompanion/mod/build/OreDepthOptimizer.java`
- **추가**: `decideTargetY(String targetOre)` — 목표 광석 기반 최적 y 반환
- **상수**: 없음 (041의 맵 재사용)
- **테스트**: `OreDepthOptimizerTest.testDecideTargetY()` — "diamond" → -59
- **의존**: 041 완료 후

### 056. [채굴 계획 수립]
- **파일**: `src/main/java/dev/aicompanion/mod/build/DigController.java`
- **추가**: `planMiningSession(String targetOre, int targetCount)` — 목표 수량 → 예상 시간(틱) + 경로 계획
- **상수**: 없음
- **테스트**: `DigControllerTest.testMiningPlan()` — diamond 10개 → 예상 시간 > 0
- **의존**: 047, 055 완료 후

### 057. [네더 채굴 적응]
- **파일**: `src/main/java/dev/aicompanion/mod/build/OreDepthOptimizer.java`
- **추가**: `getNetherOptimalY(String oreId)` — ancient_debris → y=15
- **상수**: `NETHER_ANCIENT_DEBRIS_Y = 15`
- **테스트**: `OreDepthOptimizerTest.testNetherY()` — ancient_debris → 15
- **의존**: 041 완료 후

### 058. [엔드 채굴 적응]
- **파일**: `src/main/java/dev/aicompanion/mod/build/OreDepthOptimizer.java`
- **추가**: `getEndMiningStrategy()` — 엔드 스톤 수집 전략 (y=60 주변 수평 채굴)
- **상수**: `END_STONE_Y = 60`
- **테스트**: `OreDepthOptimizerTest.testEndStrategy()` — y=60 검증
- **의존**: 없음

### 059. [채굴 중 동굴 발견 → POI cave 등록]
- **파일**: `src/main/java/dev/aicompanion/mod/build/MiningPoiRegistrar.java`
- **추가**: `detectAndRegisterCave(BlockPos pos)` — 큰 공기 공간 감지 시 POI kind="cave" 등록
- **상수**: `POI_KIND_CAVE = "cave"`, `CAVE_AIR_THRESHOLD = 20`
- **테스트**: `MiningPoiRegistrarTest.testCavePoiRegistered()` — 공기 20블록 이상 → cave POI
- **의존**: 없음

### 060. [채굴 효율 개선: 적절한 도구 자동 선택]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/EquipmentManager.java`
- **추가**: `selectBestTool(Block targetBlock)` — 블록 타입에 최적 도구 선택 (돌→곡괭이, 흙→삽)
- **상수**: 없음
- **테스트**: `EquipmentManagerTest.testBestToolSelection()` — stone → pickaxe, dirt → shovel
- **의존**: 039 완료 후

### 061. [VeinTracker 광맥 추적 로직 완성]
- **파일**: `src/main/java/dev/aicompanion/mod/build/VeinTracker.java`
- **추가**: `getVeinSize(BlockPos start)`, `getVeinBlocks()`, `isVeinComplete()` — 광맥 전체 크기 + 잔여 블록 + 완료 여부
- **상수**: 없음
- **테스트**: `VeinTrackerTest.testVeinCompletion()` — 모두 채굴 → isVeinComplete true
- **의존**: 036 완료 후

### 062. [연속 채굴 모드]
- **파일**: `src/main/java/dev/aicompanion/mod/build/DigController.java`
- **추가**: `startContinuousMining(String targetOre)` — 자동 반복: 채굴→광맥추적→다음위치 이동
- **상수**: 없음
- **테스트**: `DigControllerTest.testContinuousMining()` — 다회 반복 후 광석 수 증가 검증
- **의존**: 036, 046 완료 후

### 063. [채굴 영역 마킹]
- **파일**: `src/main/java/dev/aicompanion/mod/build/DigController.java`
- **추가**: `markMiningArea(BlockPos start, BlockPos end)` — 시작점/끝점 저장 + 영역 블록 수 계산
- **상수**: 없음
- **테스트**: `DigControllerTest.testMarkArea()` — 영역 크기 검증
- **의존**: 없음

### 064. [채굴 완료 보고]
- **파일**: `src/main/java/dev/aicompanion/mod/build/DigController.java`
- **추가**: `generateMiningReport()` — status code `"dig:report:iron:32:diamond:5:elapsed:3600"` 형태로 총 수량, 종류, 소요 시간 반환
- **상수**: 없음
- **테스트**: `DigControllerTest.testMiningReport()` — 보고 형식 검증
- **의존**: 047 완료 후

### 065. [채굴 경험치 기록]
- **파일**: `src/main/java/dev/aicompanion/mod/build/DigController.java`
- **추가**: `recordMiningXp(int xpGained)` — 채굴 세션별 경험치 누적 기록 → MemorySystem 저장
- **상수**: 없음
- **테스트**: `DigControllerTest.testMiningXpRecord()` — 누적 경험치 검증
- **의존**: 없음

---

## C. 수집+메모리 (066-100)

### 066. [아이템 가치 점수]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/GatherController.java`
- **추가**: `computeItemValue(String itemId)` — 아이템별 가치 점수 (diamond=100, iron_ingot=10, cobblestone=1)
- **상수**: `ITEM_VALUE` static final 맵
- **테스트**: `GatherControllerTest.testItemValue()` — diamond=100, cobblestone=1
- **의존**: 없음

### 067. [가치 기반 수집 우선순위]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/GatherController.java`
- **추가**: `prioritizeGatherTargets(List<ItemEntity> items)` — 가치 높은 순으로 정렬
- **상수**: 없음
- **테스트**: `GatherControllerTest.testGatherPriority()` — diamond > iron > cobblestone 순서
- **의존**: 066 완료 후

### 068. [수집 반경 동적 조정]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/GatherController.java`
- **추가**: `adjustGatherRadius(int foundCount, int currentRadius)` — 가까운 것 없으면 반경 확대 (16→32→48, 최대 48)
- **상수**: `MIN_GATHER_RADIUS = 16`, `MAX_GATHER_RADIUS = 48`, `RADIUS_STEP = 16`
- **테스트**: `GatherControllerTest.testRadiusExpansion()` — 0개 발견 → 반경 +16
- **의존**: 없음

### 069. [수집 경로 최적화 — 최근접 우선]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/GatherController.java`
- **추가**: `optimizeGatherPath(BlockPos current, List<BlockPos> targets)` — 가장 가까운 순으로 정렬 (greedy nearest neighbor)
- **상수**: 없음
- **테스트**: `GatherControllerTest.testPathOptimization()` — 가까운 것 먼저 방문
- **의존**: 없음

### 070. [이미 충분한 아이템 스킵]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/GatherController.java`
- **추가**: `shouldSkipItem(String itemId, int currentCount)` — 64개 이상 보유 시 수집 스킵
- **상수**: `SUFFICIENT_ITEM_COUNT = 64`
- **테스트**: `GatherControllerTest.testSkipSufficientItem()` — 64개 → 스킵, 63개 → 수집
- **의존**: 없음

### 071. [수집 후 자동 분류 태그]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/GatherController.java`
- **추가**: `classifyItem(String itemId)` — "combat"/"build"/"food"/"tool"/"misc" 분류 반환
- **상수**: `ITEM_CATEGORY` static final 맵
- **테스트**: `GatherControllerTest.testItemClassification()` — sword→combat, oak_planks→build, bread→food
- **의존**: 없음

### 072. [MemorySystem 타입별 검색 최적화]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemorySystem.java`
- **추가**: `findByType(String memoryType, int limit)` — 타입별 인덱스로 O(1) 조회 (내부 HashMap<String, List<MemoryEvent>>)
- **상수**: 없음
- **테스트**: `MemorySystemTest.testFindByType()` — 타입 "poi" → POI 메모리만 반환
- **의존**: 없음

### 073. [POI 자동 만료 — 30분 미방문]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/PointOfInterestMemory.java`
- **추가**: `isExpired(long currentTick)` — 마지막 방문으로부터 36000틱(30분) 경과 시 true
- **상수**: `POI_EXPIRY_TICKS = 36000`
- **테스트**: `PointOfInterestMemoryTest.testExpiry()` — 36000틱 경과 → expired
- **의존**: 없음

### 074. [POI 신뢰도 — sightings 기반 가중치]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/PointOfInterestMemory.java`
- **추가**: `getConfidence()` — sightings 횟수 기반 신뢰도 0.0-1.0 (1회=0.2, 5회+=1.0)
- **상수**: `MAX_SIGHTINGS_FOR_FULL_CONFIDENCE = 5`
- **테스트**: `PointOfInterestMemoryTest.testConfidence()` — 1회=0.2, 3회=0.6, 5회=1.0
- **의존**: 없음

### 075. [수집 실패 패턴 기억]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemorySystem.java`
- **추가**: `recordGatherFailure(BlockPos pos)`, `isBlacklisted(BlockPos pos)` — 같은 위치 3회 실패 → 블랙리스트
- **상수**: `BLACKLIST_FAIL_COUNT = 3`
- **테스트**: `MemorySystemTest.testGatherBlacklist()` — 3회 실패 → blacklisted
- **의존**: 없음

### 076. [드랍 아이템 긴급도 판단]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/GatherController.java`
- **추가**: `assessUrgency(String itemId)` — 희귀 아이템(diamond, emerald) → 즉시 수집, 일반 → 대기 가능
- **상수**: `URGENT_ITEMS` (diamond, emerald, netherite_scrap)
- **테스트**: `GatherControllerTest.testUrgency()` — diamond → urgent, cobblestone → not urgent
- **의존**: 066 완료 후

### 077. [물속 아이템 수집 회피]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/GatherController.java`
- **추가**: `isUnderwaterItem(BlockPos itemPos)` — 아이템 위치가 물속이면 수집 회피 (true)
- **상수**: 없음
- **테스트**: `GatherControllerTest.testUnderwaterAvoidance()` — 물속 → true
- **의존**: 없음

### 078. [수집량 목표 달성 자동 종료]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/GatherController.java`
- **추가**: `checkGatherGoal(String itemId, int targetCount, int currentCount)` — 목표 달성 시 status code `"gather:goal_reached:iron:32"` 반환
- **상수**: 없음
- **테스트**: `GatherControllerTest.testGoalReached()` — 32/32 → goal_reached
- **의존**: 없음

### 079. [findRecentEvents 메서드]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemorySystem.java`
- **추가**: `findRecentEvents(String type, int limit)` — 최근 N개 이벤트를 타입별로 조회 (시간 역순)
- **상수**: 없음
- **테스트**: `MemorySystemTest.testFindRecentEvents()` — 최근 5개 → 시간 역순 정렬
- **의존**: 072 완료 후

### 080. [중요 아이템 분실 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/InventoryDeltaAnalyzer.java`
- **추가**: `detectItemLoss(Map<String,Integer> before, Map<String,Integer> after)` — 중요 아이템 감소 감지 → status code `"inventory:lost:diamond:2"`
- **상수**: `IMPORTANT_ITEMS` (diamond, netherite_ingot, elytra)
- **테스트**: `InventoryDeltaAnalyzerTest.testItemLoss()` — diamond 5→3 → "inventory:lost:diamond:2"
- **의존**: 없음

### 081. [수집 통계 요약]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/GatherController.java`
- **추가**: `generateGatherSummary()` — status code `"gather:summary:items:45:types:8:elapsed:2400"` 형태
- **상수**: 없음
- **테스트**: `GatherControllerTest.testGatherSummary()` — 형식 검증
- **의존**: 없음

### 082. [인벤토리 자동 분류]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/InventoryController.java`
- **추가**: `categorizeInventory()` — 전투/건축/식량/기타로 분류한 Map<String, List<ItemStack>> 반환
- **상수**: 없음
- **테스트**: `InventoryControllerTest.testCategorize()` — sword → combat, bread → food
- **의존**: 071 완료 후

### 083. [쓸모없는 아이템 버리기 정책]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/InventoryController.java`
- **추가**: `getDiscardPolicy()` — 버릴 아이템 + 수량 임계값 맵 반환 (cobblestone>128, dirt>64, gravel>64)
- **상수**: `DISCARD_THRESHOLDS` static final 맵
- **테스트**: `InventoryControllerTest.testDiscardPolicy()` — cobblestone 128 초과 → 버림
- **의존**: 051 완료 후

### 084. [도구 자동 교체 — 내구도 기반]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/EquipmentManager.java`
- **추가**: `autoSwapTool(ItemStack current, List<ItemStack> inventory)` — 현재 도구 내구도 낮으면 동종 더 좋은 도구로 교체
- **상수**: `AUTO_SWAP_THRESHOLD = 10`
- **테스트**: `EquipmentManagerTest.testAutoSwap()` — 내구도 5 → 다른 곡괭이로 교체
- **의존**: 039, 040 완료 후

### 085. [자동 제련 루틴]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/CraftingTaskController.java`
- **추가**: `planSmelting(String oreId, int count)` — 광석→인곳 제련 계획 (화로 필요, 연료 필요) 반환
- **상수**: `SMELT_TICKS_PER_ITEM = 200`
- **테스트**: `CraftingTaskControllerTest.testSmeltingPlan()` — iron_ore 16개 → 3200틱 예상
- **의존**: 없음

### 086. [제련 완료 알림/회수]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/CraftingTaskController.java`
- **추가**: `checkSmeltingDone(long elapsedTicks, int itemCount)` — 완료 시 status code `"smelt:done:iron_ingot:16"` 반환
- **상수**: 없음
- **테스트**: `CraftingTaskControllerTest.testSmeltingDone()` — 3200틱 경과 → done
- **의존**: 085 완료 후

### 087. [자원 예측]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/GatherController.java`
- **추가**: `predictResourceDepletion(String itemId, int currentCount, float usagePerMinute)` — N분 후 고갈 예측
- **상수**: 없음
- **테스트**: `GatherControllerTest.testResourcePrediction()` — iron 32개, 사용 4/분 → 8분 후 고갈
- **의존**: 없음

### 088. [장비 업그레이드 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/EquipmentManager.java`
- **추가**: `detectUpgrade(ItemStack current, ItemStack candidate)` — candidate가 더 좋은 등급이면 status code `"equip:upgrade:diamond_pickaxe"` 반환
- **상수**: `TIER_ORDER` (wood < stone < iron < diamond < netherite)
- **테스트**: `EquipmentManagerTest.testUpgradeDetection()` — stone→diamond → upgrade
- **의존**: 없음

### 089. [공간 기억 — 방문한 위치 3D 맵]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemorySystem.java`
- **추가**: `recordVisitedPosition(BlockPos pos)`, `hasVisited(BlockPos pos)` — 방문 위치를 청크 단위로 기록
- **상수**: `VISITED_CHUNK_RESOLUTION = 16`
- **테스트**: `MemorySystemTest.testVisitedPositions()` — 기록 후 hasVisited true
- **의존**: 없음

### 090. [시간 기억 — 이벤트 타임라인]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemorySystem.java`
- **추가**: `recordTimedEvent(String type, String detail, long tick)`, `getTimeline(int limit)` — 시간순 이벤트 리스트
- **상수**: `MAX_TIMELINE_SIZE = 500`
- **테스트**: `MemorySystemTest.testTimeline()` — 이벤트 시간순 정렬 검증
- **의존**: 없음

### 091. [연관 기억 — A 근처에서 B 자주 발견]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemorySystem.java`
- **추가**: `recordAssociation(String itemA, String itemB, BlockPos pos)`, `getAssociations(String item)` — 아이템 간 동시 출현 빈도
- **상수**: `ASSOCIATION_RADIUS = 16`
- **테스트**: `MemorySystemTest.testAssociation()` — iron+coal 5회 → 연관도 높음
- **의존**: 없음

### 092. [망각 곡선 — 오래된 기억 importance 감소]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemorySystem.java`
- **추가**: `decayImportance(long currentTick)` — 기억 나이에 따라 importance *= 0.99^(경과일수)
- **상수**: `DECAY_RATE = 0.99`, `TICKS_PER_DAY = 24000`
- **테스트**: `MemorySystemTest.testImportanceDecay()` — 10일 후 importance 약 0.9배
- **의존**: 없음

### 093. [중요 기억 고정 — pin 플래그]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemorySystem.java`
- **추가**: `pinMemory(String memoryId)`, `unpinMemory(String memoryId)` — 핀 고정된 기억은 망각 곡선 적용 안 됨
- **상수**: 없음
- **테스트**: `MemorySystemTest.testPinMemory()` — 핀 기억 decay 후 importance 변화 없음
- **의존**: 092 완료 후

### 094. [기억 요약 — N개 → 1개 압축]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemorySystem.java`
- **추가**: `compressMemories(String type, int threshold)` — 동일 타입 N개 이상이면 1개 요약 기억으로 압축
- **상수**: `COMPRESS_THRESHOLD = 20`
- **테스트**: `MemorySystemTest.testCompressMemories()` — 25개 → 1개 요약
- **의존**: 072 완료 후

### 095. [기억 기반 예측]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemorySystem.java`
- **추가**: `predictResource(BlockPos area)` — 해당 영역 과거 기록 기반 "여기선 철이 잘 나옴" 등 status code 반환
- **상수**: 없음
- **테스트**: `MemorySystemTest.testResourcePrediction()` — iron 다수 기록 영역 → "memory:predict:iron:high"
- **의존**: 091 완료 후

### 096. [기억 시각화 API — AgentContextBuilder용]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemorySystem.java`
- **추가**: `buildMemoryContext(int maxEntries)` — AgentContextBuilder에 전달할 기억 요약 문자열 맵 반환
- **상수**: `DEFAULT_CONTEXT_ENTRIES = 10`
- **테스트**: `MemorySystemTest.testMemoryContext()` — 맵 크기 <= maxEntries
- **의존**: 없음

### 097. [환경 적응: 바이옴 감지 status code]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/BiomeDetector.java`
- **추가**: `detectBiome(BlockPos pos)` — status code `"env:biome:desert"`, `"env:biome:forest"` 등 반환
- **상수**: 없음
- **테스트**: `BiomeDetectorTest.testBiomeDetection()` — 바이옴별 status code 형식 검증
- **의존**: 없음

### 098. [환경 적응: 날씨별 행동 조정]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/WeatherBehaviorPolicy.java`
- **추가**: `adjustForWeather(String weatherType)` — rain→실내 우선, thunder→완전 회피, clear→정상
- **상수**: 없음
- **테스트**: `WeatherBehaviorPolicyTest.testWeatherAdjustment()` — thunder → 회피 status code
- **의존**: 없음

### 099. [환경 적응: 시간대별 행동]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TimeOfDayPolicy.java`
- **추가**: `adjustForTime(long dayTick)` — 0-12000(낮)→정상, 12000-24000(밤)→경계 강화 + 실내 우선
- **상수**: `NIGHT_START_TICK = 12000`
- **테스트**: `TimeOfDayPolicyTest.testNightBehavior()` — 13000틱 → 경계 모드
- **의존**: 없음

### 100. [환경 적응: 고도별 행동]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/AltitudeBehaviorPolicy.java`
- **추가**: `adjustForAltitude(int y)` — y<0→채굴 안전 강화, y>200→낙하 주의, 0-200→정상
- **상수**: `DEEP_Y = 0`, `HIGH_Y = 200`
- **테스트**: `AltitudeBehaviorPolicyTest.testAltitudeBehavior()` — y=-10 → 안전 강화, y=210 → 낙하 주의
- **의존**: 없음


---

## D. 건축 고급 (101-150)

### 101. [건물 내부 조명 계획 — 4블록마다 Torch]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/AdvancedLightingPlanner.java`
- **추가**: `planInteriorLighting(BlockPos origin, int width, int depth, int height)` — 각 층 4블록 간격 Torch + 코너 보정
- **상수**: `INTERIOR_TORCH_INTERVAL = 4`
- **테스트**: `AdvancedLightingPlannerTest.testInteriorLighting()` — 4블록 간격 + 각 층별 검증
- **의존**: 011 완료 후

### 102. [건물 2층 계단 자동 배치]
- **파일**: `src/main/java/dev/aicompanion/mod/build/multilevel/StairPlacer.java`
- **추가**: `placeStairs(BlockPos floorOrigin, Direction facing, int floorHeight)` — L자형/직선형 계단 블록 리스트 반환
- **상수**: `STAIR_TYPES = {OAK_STAIRS, COBBLESTONE_STAIRS, STONE_BRICK_STAIRS}`
- **테스트**: `StairPlacerTest.testStairPlacement()` — 계단 블록 수 = floorHeight + 방향 검증
- **의존**: 018 완료 후

### 103. [지하실 파기 — y-3 바닥/벽/계단]
- **파일**: `src/main/java/dev/aicompanion/mod/build/evolution/BasementDigger.java`
- **추가**: `digBasement(BlockPos origin, int width, int depth, int basementDepth)` — 하향 파기 + 바닥(석재) + 벽(석벽돌) + 입구 계단
- **상수**: `BASEMENT_DEFAULT_DEPTH = 3`, `BASEMENT_WALL = STONE_BRICKS`, `BASEMENT_FLOOR = STONE`
- **테스트**: `BasementDiggerTest.testDigBasement()` — 깊이 3 + 바닥/벽 블록 종류 + 계단 존재 검증
- **의존**: 019 완료 후

### 104. [발코니 — 2층 외부 돌출]
- **파일**: `src/main/java/dev/aicompanion/mod/build/multilevel/BalconyBuilder.java`
- **추가**: `buildBalcony(BlockPos secondFloorOrigin, Direction facing, int width, int depth)` — 외벽 돌출 플랫폼 + 울타리 + 하부 지지대
- **상수**: `BALCONY_DEFAULT_DEPTH = 2`, `BALCONY_RAILING = OAK_FENCE`
- **테스트**: `BalconyBuilderTest.testBalcony()` — 돌출 2블록 + 울타리 3면 + 지지대 존재
- **의존**: 020 완료 후

### 105. [정원 — 건물 외부 꽃/잔디 배치]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/GardenBuilder.java`
- **추가**: `buildGarden(BlockPos buildingOrigin, int buildingWidth, int buildingDepth, int gardenWidth)` — 잔디블록 + 랜덤 꽃 배치 + 길 경계
- **상수**: `GARDEN_FLOWERS = {POPPY, DANDELION, BLUE_ORCHID, ALLIUM, AZURE_BLUET}`, `FLOWER_DENSITY = 0.3`
- **테스트**: `GardenBuilderTest.testGarden()` — 꽃 비율 20-40% + 건물 내부 겹침 없음
- **의존**: 026 완료 후

### 106. [건물 주변 길 만들기 — 돌 경로]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/PathBuilder.java`
- **추가**: `buildPath(BlockPos from, BlockPos to, int width)` — 두 지점 사이 직선/L자 경로 (coarse dirt + gravel 패턴)
- **상수**: `PATH_BLOCK_PRIMARY = COARSE_DIRT`, `PATH_BLOCK_SECONDARY = GRAVEL`
- **테스트**: `PathBuilderTest.testPath()` — 경로 길이 검증 + 블록 종류 교차 패턴
- **의존**: 없음

### 107. [건물 연결 통로 — 두 건물 사이 다리]
- **파일**: `src/main/java/dev/aicompanion/mod/build/expansion/BridgeBuilder.java`
- **추가**: `buildBridge(BlockPos buildingA, BlockPos buildingB, int height)` — 두 건물 2층 연결 통로 (바닥 + 벽 + 지붕)
- **상수**: `BRIDGE_WIDTH = 3`, `BRIDGE_WALL_HEIGHT = 3`
- **테스트**: `BridgeBuilderTest.testBridge()` — 양쪽 건물 접합점 + 통로 크기 검증
- **의존**: 018 완료 후

### 108. [건물 방어: 성벽 자동 추가]
- **파일**: `src/main/java/dev/aicompanion/mod/build/defense/WallBuilder.java`
- **추가**: `buildDefenseWall(BlockPos center, int radius, int height)` — 원형/사각 성벽 + 흉벽(crenellation) 패턴
- **상수**: `WALL_DEFAULT_HEIGHT = 4`, `WALL_BLOCK = COBBLESTONE`, `CRENELLATION_INTERVAL = 2`
- **테스트**: `WallBuilderTest.testDefenseWall()` — 높이 4 + 흉벽 2블록 간격
- **의존**: 없음

### 109. [건물 방어: 관측탑 추가]
- **파일**: `src/main/java/dev/aicompanion/mod/build/defense/WatchTowerBuilder.java`
- **추가**: `buildWatchTower(BlockPos wallCorner, int height)` — 성벽 코너에 관측탑 (3x3 기둥 + 상부 확장 + 횃불)
- **상수**: `TOWER_BASE_SIZE = 3`, `TOWER_DEFAULT_HEIGHT = 8`
- **테스트**: `WatchTowerBuilderTest.testWatchTower()` — 높이 8 + 상부 확장 + 횃불 4개
- **의존**: 108 완료 후

### 110. [건축 중 적 감지 → 일시정지]
- **파일**: `src/main/java/dev/aicompanion/mod/build/safety/BuildInterruptHandler.java`
- **추가**: `handleHostileInterrupt(int hostileCount, float healthPercent)` — 적 감지 시 건축 일시정지 + 체력 기반 fight/flee 판단
- **상수**: `INTERRUPT_SCAN_RADIUS = 16`, `FLEE_HEALTH_THRESHOLD = 0.3F`
- **테스트**: `BuildInterruptHandlerTest.testHostileInterrupt()` — 적 감지 → 일시정지, 체력 높음 → fight, 낮음 → flee
- **의존**: 034 완료 후

### 111. [건축 속도 조절 — 피로 시 느려짐]
- **파일**: `src/main/java/dev/aicompanion/mod/build/progress/BuildSpeedController.java`
- **추가**: `calculateBuildDelay(int blocksPlaced, float healthPercent, float hungerPercent)` — 피로도 기반 배치 딜레이(틱) 계산
- **상수**: `BASE_DELAY_TICKS = 2`, `FATIGUE_MULTIPLIER = 2.0`, `FATIGUE_THRESHOLD = 500`
- **테스트**: `BuildSpeedControllerTest.testBuildDelay()` — 500블록 미만 → 2틱, 500+ → 4틱, 체력 낮음 → 6틱
- **의존**: 없음

### 112. [건물 복제 — 이전 구조 재현]
- **파일**: `src/main/java/dev/aicompanion/mod/build/clone/StructureReplicator.java`
- **추가**: `replicateFromMemory(String buildingId, BlockPos newOrigin)` — MemorySystem에서 건물 데이터 로드 → 새 위치에 동일 구조 재건
- **상수**: 없음
- **테스트**: `StructureReplicatorTest.testReplicate()` — 원본 블록 리스트 == 복제본 블록 리스트
- **의존**: 024, 031 완료 후

### 113. [건물 미러링 — 좌우 반전]
- **파일**: `src/main/java/dev/aicompanion/mod/build/clone/StructureMirror.java`
- **추가**: `mirrorX(List<BlockPlacement> blocks, int centerX)` / `mirrorZ(List<BlockPlacement> blocks, int centerZ)` — X축/Z축 기준 좌표 반전 + 방향성 블록(계단/문) 보정
- **상수**: 없음
- **테스트**: `StructureMirrorTest.testMirrorX()` — (5,0,3) centerX=4 → (3,0,3), 계단 방향 반전
- **의존**: 032 완료 후

### 114. [건물 회전 — 90도 단위]
- **파일**: `src/main/java/dev/aicompanion/mod/build/clone/StructureRotator.java`
- **추가**: `rotate(List<BlockPlacement> blocks, BlockPos pivot, int degrees)` — 90/180/270도 회전 + 방향성 블록 보정
- **상수**: 없음
- **테스트**: `StructureRotatorTest.testRotate90()` — (x,y,z) pivot 기준 → (-z,y,x), 문/계단 방향 보정
- **의존**: 033 완료 후

### 115. [건물 스케일 조정 — 1.5배/2배]
- **파일**: `src/main/java/dev/aicompanion/mod/build/scale/StructureScaler.java`
- **추가**: `scale(List<BlockPlacement> blocks, float factor)` — 각 좌표 * factor (반올림) + 빈 공간 동일 블록 충전
- **상수**: `SCALE_OPTIONS = {1.0F, 1.5F, 2.0F}`
- **테스트**: `StructureScalerTest.testScale2x()` — 5x5 → 10x10, 블록 수 약 4배
- **의존**: 030 완료 후

### 116. [다양한 문 종류 — 오크/철/자작나무]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/DoorSelector.java`
- **추가**: `selectDoor(String buildStyle, boolean isExterior)` — 스타일+용도 기반 문 선택 (외부=오크/철, 내부=자작나무)
- **상수**: `DOOR_MAP` (rustic→OAK, modern→IRON, light→BIRCH)
- **테스트**: `DoorSelectorTest.testDoorSelection()` — rustic+exterior → OAK, modern+exterior → IRON
- **의존**: 없음

### 117. [다양한 창문 배치 패턴]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/WindowPlacer.java`
- **추가**: `placeWindows(BlockPos wallStart, int wallLength, int wallHeight, String pattern)` — "single"(1블록 간격), "double"(2블록 연속), "panorama"(전체 유리)
- **상수**: `WINDOW_PATTERNS = {"single", "double", "panorama"}`
- **테스트**: `WindowPlacerTest.testWindowPatterns()` — single: 1블록 유리판, double: 2블록 연속, panorama: 벽 전체
- **의존**: 없음

### 118. [지붕 스타일 3가지 — gable/hip/flat]
- **파일**: `src/main/java/dev/aicompanion/mod/build/roof/RoofStyleBuilder.java`
- **추가**: `buildRoof(BlockPos origin, int width, int depth, String style)` — gable(삼각), hip(사방경사), flat(평지붕+울타리)
- **상수**: `ROOF_STYLES = {"gable", "hip", "flat"}`, `ROOF_BLOCK = OAK_STAIRS`, `FLAT_EDGE = OAK_FENCE`
- **테스트**: `RoofStyleBuilderTest.testRoofStyles()` — gable: 삼각형 높이=width/2, hip: 4면 경사, flat: 높이 0+울타리
- **의존**: 없음

### 119. [굴뚝 — 코블스톤 + 화로 연결]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/ChimneyBuilder.java`
- **추가**: `buildChimney(BlockPos roofTop, int height)` — 지붕 위 코블스톤 기둥 + 내부 화로 연결 + 상부 캠프파이어
- **상수**: `CHIMNEY_BLOCK = COBBLESTONE`, `CHIMNEY_TOP = CAMPFIRE`, `CHIMNEY_DEFAULT_HEIGHT = 3`
- **테스트**: `ChimneyBuilderTest.testChimney()` — 높이 3 + 상부 캠프파이어 + 하부 화로 연결
- **의존**: 017, 118 완료 후

### 120. [건축 완료 축하 행동]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildCelebration.java`
- **추가**: `celebrate(String buildingType, int qualityScore)` — 점수별 축하 레벨: ≥90 → firework status, ≥70 → jump, <70 → nod
- **상수**: `CELEBRATE_EXCELLENT = 90`, `CELEBRATE_GOOD = 70`
- **테스트**: `BuildCelebrationTest.testCelebrate()` — 95점 → "build:celebrate:firework", 75점 → "build:celebrate:jump"
- **의존**: 013, 035 완료 후

### 121. [건축 큐 — 다중 건물 순차 건설]
- **파일**: `src/main/java/dev/aicompanion/mod/build/queue/BuildQueue.java`
- **추가**: `enqueue(BuildTask task)`, `dequeue()`, `peekNext()`, `getQueueSize()` — FIFO 건축 대기열
- **상수**: `MAX_QUEUE_SIZE = 10`
- **테스트**: `BuildQueueTest.testEnqueueDequeue()` — 3개 추가 → 순서대로 반환
- **의존**: 없음

### 122. [건축 우선순위 큐]
- **파일**: `src/main/java/dev/aicompanion/mod/build/queue/BuildQueue.java`
- **추가**: `enqueuePriority(BuildTask task, int priority)` — 우선순위 기반 정렬 (shelter > storage > decoration)
- **상수**: `PRIORITY_SHELTER = 1`, `PRIORITY_STORAGE = 2`, `PRIORITY_DECORATION = 3`
- **테스트**: `BuildQueueTest.testPriorityOrder()` — decoration 먼저 추가해도 shelter 먼저 반환
- **의존**: 121 완료 후

### 123. [건축 자동 스케줄링 — 낮에만 건설]
- **파일**: `src/main/java/dev/aicompanion/mod/build/queue/BuildScheduler.java`
- **추가**: `shouldBuildNow(long dayTick)` — 낮(0-12000)이면 true, 밤이면 false
- **상수**: `DAY_END_TICK = 12000`
- **테스트**: `BuildSchedulerTest.testDaytimeOnly()` — 6000틱 → true, 15000틱 → false
- **의존**: 099 완료 후

### 124. [리모델링 — 벽 재료 교체]
- **파일**: `src/main/java/dev/aicompanion/mod/build/remodel/WallRemodeler.java`
- **추가**: `remodelWalls(BlockPos origin, int width, int depth, int height, Block oldBlock, Block newBlock)` — 벽 블록만 교체
- **상수**: 없음
- **테스트**: `WallRemodelerTest.testWallRemodel()` — 오크→석벽돌, 내부 블록 변경 없음
- **의존**: 없음

### 125. [리모델링 — 바닥 재료 교체]
- **파일**: `src/main/java/dev/aicompanion/mod/build/remodel/FloorRemodeler.java`
- **추가**: `remodelFloor(BlockPos origin, int width, int depth, Block newBlock)` — 바닥 블록만 교체
- **상수**: 없음
- **테스트**: `FloorRemodelerTest.testFloorRemodel()` — dirt→oak_planks, 벽 블록 변경 없음
- **의존**: 없음

### 126. [리모델링 — 지붕 스타일 변경]
- **파일**: `src/main/java/dev/aicompanion/mod/build/remodel/RoofRemodeler.java`
- **추가**: `remodelRoof(BlockPos origin, int width, int depth, String oldStyle, String newStyle)` — 기존 지붕 제거 + 새 스타일 적용
- **상수**: 없음
- **테스트**: `RoofRemodelerTest.testRoofRemodel()` — flat→gable, 블록 수 변화 검증
- **의존**: 118 완료 후

### 127. [마을 계획 — 건물 배치도 자동 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/build/village/VillagePlanner.java`
- **추가**: `planVillage(BlockPos center, int buildingCount)` — 중앙 광장 + 방사형 건물 배치 좌표 리스트
- **상수**: `BUILDING_SPACING = 8`, `PLAZA_SIZE = 10`
- **테스트**: `VillagePlannerTest.testVillagePlan()` — 건물 간 최소 간격 8 + 중앙 광장 존재
- **의존**: 없음

### 128. [마을 도로 네트워크]
- **파일**: `src/main/java/dev/aicompanion/mod/build/village/VillageRoadBuilder.java`
- **추가**: `buildRoadNetwork(BlockPos plaza, List<BlockPos> buildings)` — 광장→각 건물 경로 생성
- **상수**: `ROAD_WIDTH = 3`, `ROAD_BLOCK = GRAVEL`
- **테스트**: `VillageRoadBuilderTest.testRoadNetwork()` — 모든 건물 도달 가능 + 도로 폭 3
- **의존**: 106, 127 완료 후

### 129. [마을 공용 시설 — 우물]
- **파일**: `src/main/java/dev/aicompanion/mod/build/village/WellBuilder.java`
- **추가**: `buildWell(BlockPos plazaCenter)` — 3x3 물+코블스톤 벽+지붕 구조물
- **상수**: `WELL_SIZE = 3`, `WELL_DEPTH = 5`
- **테스트**: `WellBuilderTest.testWell()` — 물 블록 존재 + 코블스톤 벽 + 지붕
- **의존**: 127 완료 후

### 130. [마을 공용 시설 — 농장]
- **파일**: `src/main/java/dev/aicompanion/mod/build/village/FarmBuilder.java`
- **추가**: `buildFarm(BlockPos origin, int width, int depth)` — 물+밭+울타리 자동 배치
- **상수**: `WATER_INTERVAL = 4`, `FARM_CROP = WHEAT`
- **테스트**: `FarmBuilderTest.testFarm()` — 물 4블록 간격 + 밭 블록 존재 + 울타리 경계
- **의존**: 127 완료 후

### 131. [건축 블루프린트 내보내기]
- **파일**: `src/main/java/dev/aicompanion/mod/build/blueprint/BlueprintExporter.java`
- **추가**: `exportBlueprint(BuildingData data)` — 건물 데이터 → JSON 직렬화 문자열
- **상수**: 없음
- **테스트**: `BlueprintExporterTest.testExport()` — JSON 파싱 성공 + 블록 수 일치
- **의존**: 024 완료 후

### 132. [건축 블루프린트 가져오기]
- **파일**: `src/main/java/dev/aicompanion/mod/build/blueprint/BlueprintImporter.java`
- **추가**: `importBlueprint(String json)` — JSON → BuildingData 역직렬화
- **상수**: 없음
- **테스트**: `BlueprintImporterTest.testImport()` — 내보낸 JSON → 원본과 동일한 BuildingData
- **의존**: 131 완료 후

### 133. [건축 자재 자동 조달]
- **파일**: `src/main/java/dev/aicompanion/mod/build/material/MaterialAutoProvisioner.java`
- **추가**: `autoProcure(Map<Item,Integer> needed, Map<Item,Integer> inventory)` — 부족 재료 → 수집/제작/대체 계획 반환
- **상수**: 없음
- **테스트**: `MaterialAutoProvisionerTest.testAutoProcure()` — oak_planks 부족 → "gather oak_log" 또는 "substitute birch_planks"
- **의존**: 005, 007 완료 후

### 134. [건축 시뮬레이션 — 충돌 사전 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/build/planning/BuildSimulator.java`
- **추가**: `simulate(StructureTemplate template, BlockPos origin)` — 가상 배치 후 충돌/겹침/불안정 감지
- **상수**: 없음
- **테스트**: `BuildSimulatorTest.testCollisionDetection()` — 기존 건물 영역 겹침 → 충돌 보고
- **의존**: 003 완료 후

### 135. [건축 되돌리기 — undo 최근 N블록]
- **파일**: `src/main/java/dev/aicompanion/mod/build/progress/BuildUndoManager.java`
- **추가**: `recordPlacement(BlockPos pos, Block placed, Block previous)`, `undo(int count)` — 최근 배치 N개 되돌리기
- **상수**: `MAX_UNDO_HISTORY = 64`
- **테스트**: `BuildUndoManagerTest.testUndo()` — 10블록 배치 → undo(5) → 5블록 원복
- **의존**: 없음

### 136. [건축 템플릿: HOUSE 7x5x7]
- **파일**: `src/main/java/dev/aicompanion/mod/build/StructureTemplate.java`
- **추가**: HOUSE 템플릿 — 7x5x7 크기, 문 1개 + 창문 2개 + 지붕
- **상수**: `HOUSE_WIDTH = 7`, `HOUSE_HEIGHT = 5`, `HOUSE_DEPTH = 7`
- **테스트**: `StructureTemplateTest.testHouseTemplate()` — 크기 검증 + 문 1 + 창문 2
- **의존**: 001 완료 후

### 137. [건축 템플릿: TOWER 5x12x5]
- **파일**: `src/main/java/dev/aicompanion/mod/build/StructureTemplate.java`
- **추가**: TOWER 템플릿 — 5x12x5 크기, 나선 계단 + 상부 관측대
- **상수**: `TOWER_WIDTH = 5`, `TOWER_HEIGHT = 12`, `TOWER_DEPTH = 5`
- **테스트**: `StructureTemplateTest.testTowerTemplate()` — 크기 검증 + 나선 계단 존재
- **의존**: 001 완료 후

### 138. [건축 템플릿: BARN 11x6x9]
- **파일**: `src/main/java/dev/aicompanion/mod/build/StructureTemplate.java`
- **추가**: BARN 템플릿 — 11x6x9 크기, 대형 문 + 내부 칸막이
- **상수**: `BARN_WIDTH = 11`, `BARN_HEIGHT = 6`, `BARN_DEPTH = 9`
- **테스트**: `StructureTemplateTest.testBarnTemplate()` — 크기 검증 + 대형 문(2폭) + 칸막이
- **의존**: 001 완료 후

### 139. [건축 템플릿: WORKSHOP 9x5x9]
- **파일**: `src/main/java/dev/aicompanion/mod/build/StructureTemplate.java`
- **추가**: WORKSHOP 템플릿 — 9x5x9 크기, 화로 2개 + 작업대 + 상자 4개
- **상수**: `WORKSHOP_WIDTH = 9`, `WORKSHOP_HEIGHT = 5`, `WORKSHOP_DEPTH = 9`
- **테스트**: `StructureTemplateTest.testWorkshopTemplate()` — 화로 2 + 작업대 1 + 상자 4
- **의존**: 001 완료 후

### 140. [건축 스타일: 중세풍]
- **파일**: `src/main/java/dev/aicompanion/mod/build/style/MedievalStyle.java`
- **추가**: `getMaterialPalette()` — 석벽돌+오크+코블스톤 조합 반환, `getRoofStyle()` → gable
- **상수**: `MEDIEVAL_WALL = STONE_BRICKS`, `MEDIEVAL_FRAME = OAK_LOG`, `MEDIEVAL_ROOF = "gable"`
- **테스트**: `MedievalStyleTest.testPalette()` — 벽=석벽돌, 프레임=오크, 지붕=gable
- **의존**: 118 완료 후

### 141. [건축 스타일: 현대풍]
- **파일**: `src/main/java/dev/aicompanion/mod/build/style/ModernStyle.java`
- **추가**: `getMaterialPalette()` — 석영+유리+콘크리트 조합, `getRoofStyle()` → flat
- **상수**: `MODERN_WALL = QUARTZ_BLOCK`, `MODERN_WINDOW = GLASS`, `MODERN_ROOF = "flat"`
- **테스트**: `ModernStyleTest.testPalette()` — 벽=석영, 창=유리, 지붕=flat
- **의존**: 118 완료 후

### 142. [건축 스타일: 나무 오두막풍]
- **파일**: `src/main/java/dev/aicompanion/mod/build/style/CabinStyle.java`
- **추가**: `getMaterialPalette()` — 가문비+오크판자+조약돌 조합, `getRoofStyle()` → gable
- **상수**: `CABIN_WALL = SPRUCE_LOG`, `CABIN_FLOOR = OAK_PLANKS`, `CABIN_ROOF = "gable"`
- **테스트**: `CabinStyleTest.testPalette()` — 벽=가문비, 바닥=오크, 지붕=gable
- **의존**: 118 완료 후

### 143. [건축 자동 수리]
- **파일**: `src/main/java/dev/aicompanion/mod/build/repair/AutoRepairer.java`
- **추가**: `scanDamage(BlockPos origin, StructureTemplate template)` — 누락/변경 블록 감지 → 수리 블록 리스트
- **상수**: `DAMAGE_SCAN_INTERVAL_TICKS = 6000`
- **테스트**: `AutoRepairerTest.testScanDamage()` — 3블록 제거 → 3개 수리 대상 반환
- **의존**: 013, 014 완료 후

### 144. [건축 진행 상태 NBT 직렬화]
- **파일**: `src/main/java/dev/aicompanion/mod/build/progress/BuildStateSerializer.java`
- **추가**: `serialize(BuildState state)` → CompoundTag, `deserialize(CompoundTag tag)` → BuildState
- **상수**: 없음
- **테스트**: `BuildStateSerializerTest.testSerializeDeserialize()` — 직렬화→역직렬화 후 동일 상태
- **의존**: 009 완료 후

### 145. [건축 멀티플레이어 — 건물 소유자 태깅]
- **파일**: `src/main/java/dev/aicompanion/mod/build/ownership/BuildOwnershipManager.java`
- **추가**: `tagOwner(BlockPos buildingOrigin, String ownerUuid)`, `getOwner(BlockPos pos)` — 건물별 소유자 등록/조회
- **상수**: 없음
- **테스트**: `BuildOwnershipManagerTest.testOwnership()` — 태깅 후 조회 → 동일 UUID
- **의존**: 024 완료 후

### 146. [건축 비용 추정]
- **파일**: `src/main/java/dev/aicompanion/mod/build/planning/BuildCostEstimator.java`
- **추가**: `estimateCost(StructureTemplate template)` — 필요 재료 + 예상 시간(틱) + 난이도 점수 반환
- **상수**: `TICKS_PER_BLOCK = 3`
- **테스트**: `BuildCostEstimatorTest.testCostEstimate()` — 100블록 템플릿 → 300틱 + 재료 맵
- **의존**: 005 완료 후

### 147. [건축 진행 로그]
- **파일**: `src/main/java/dev/aicompanion/mod/build/progress/BuildLog.java`
- **추가**: `log(String event, long tick)`, `getLog(int limit)` — 건축 이벤트 시간순 기록
- **상수**: `MAX_LOG_SIZE = 200`
- **테스트**: `BuildLogTest.testLog()` — 5개 이벤트 기록 → 시간순 반환
- **의존**: 없음

### 148. [건물 조명 레벨 검증]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/LightLevelChecker.java`
- **추가**: `checkLightLevel(BlockPos origin, int width, int depth, int height)` — 내부 모든 블록 조명 레벨 >= 8 검증
- **상수**: `MIN_SAFE_LIGHT = 8`
- **테스트**: `LightLevelCheckerTest.testLightLevel()` — 횃불 부족 → 어두운 위치 리스트 반환
- **의존**: 011, 101 완료 후

### 149. [건축 성능 프로파일링]
- **파일**: `src/main/java/dev/aicompanion/mod/build/progress/BuildProfiler.java`
- **추가**: `startProfile()`, `endProfile()`, `getStats()` — 건축 소요 시간, 블록/초, 중단 횟수 통계
- **상수**: 없음
- **테스트**: `BuildProfilerTest.testProfile()` — 시작→종료 후 소요 시간 > 0
- **의존**: 없음

### 150. [건축 AI 추천 — 상황별 건물 제안]
- **파일**: `src/main/java/dev/aicompanion/mod/build/planning/BuildRecommender.java`
- **추가**: `recommend(String biome, int playerLevel, Map<String,Integer> inventory)` — 바이옴+레벨+재료 기반 건물 타입 추천
- **상수**: 없음
- **테스트**: `BuildRecommenderTest.testRecommend()` — 사막+초보 → "shelter", 숲+고수 → "fort"
- **의존**: 097 완료 후

---

## E. 채굴 고급 (151-210)

### 151. [채굴 중 경험치 오브 자동 수집]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/XpOrbCollector.java`
- **추가**: `collectNearbyXpOrbs(BlockPos miningPos, int radius)` — 반경 내 경험치 오브 감지 → 이동+수집 경로 반환
- **상수**: `XP_COLLECT_RADIUS = 4`
- **테스트**: `XpOrbCollectorTest.testCollectXpOrbs()` — 반경 4 내 오브 3개 → 3개 수집 경로
- **의존**: 065 완료 후

### 152. [채굴 중 발견한 상자 내용물 스캔]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/ChestScanner.java`
- **추가**: `scanChestContents(BlockPos chestPos)` — 상자 내용물 리스트 반환 + MemorySystem에 기록
- **상수**: 없음
- **테스트**: `ChestScannerTest.testScanChest()` — 상자 내용물 리스트 크기 > 0 + 메모리 기록 확인
- **의존**: 053 완료 후

### 153. [다이아몬드 전용 채굴 모드 — y=-59 집중]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/DiamondMiningMode.java`
- **추가**: `activateDiamondMode(BlockPos currentPos)` — y=-59로 이동 + branch mining 패턴 + 다이아몬드 우선 감지
- **상수**: `DIAMOND_OPTIMAL_Y = -59`, `DIAMOND_BRANCH_SPACING = 2`
- **테스트**: `DiamondMiningModeTest.testDiamondMode()` — 목표 y=-59 + branch 간격 2
- **의존**: 041, 037 완료 후

### 154. [에메랄드 전용 모드 — 극한 산악 바이옴]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/EmeraldMiningMode.java`
- **추가**: `activateEmeraldMode(BlockPos currentPos, String currentBiome)` — 산악 바이옴 확인 + y=232 주변 strip mining
- **상수**: `EMERALD_OPTIMAL_Y = 232`, `EMERALD_BIOME = "mountains"`
- **테스트**: `EmeraldMiningModeTest.testEmeraldMode()` — 산악 바이옴 → y=232, 비산악 → status "dig:wrong_biome"
- **의존**: 041, 097 완료 후

### 155. [네더라이트 채굴 — 고대 잔해 bed 폭파 근사]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/NetheriteMiningMode.java`
- **추가**: `activateNetheriteMode(BlockPos currentPos)` — y=15 strip mining + 폭파 위치 계산(bed 배치 시뮬레이션)
- **상수**: `ANCIENT_DEBRIS_Y = 15`, `BED_BLAST_RADIUS = 5`
- **테스트**: `NetheriteMiningModeTest.testNetheriteMode()` — y=15 + 폭파 반경 5 안전거리 검증
- **의존**: 057 완료 후

### 156. [채굴 후 광석 밀도 리포트]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/OreDensityReporter.java`
- **추가**: `generateDensityReport(Map<String,Integer> oreCount, int totalBlocksMined)` — 광석별 밀도(%) + 총 블록 대비 광석 비율
- **상수**: 없음
- **테스트**: `OreDensityReporterTest.testDensityReport()` — iron 10/1000블록 → 1.0% 밀도
- **의존**: 064 완료 후

### 157. [채굴 영역 확장 판단 — 광석 밀도 기반]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningExpansionDecider.java`
- **추가**: `shouldExpand(float currentDensity, float threshold)` — 밀도 > threshold → 확장 추천, 아니면 이동 추천
- **상수**: `DENSITY_EXPAND_THRESHOLD = 0.02F`
- **테스트**: `MiningExpansionDeciderTest.testExpansion()` — 3% 밀도 → expand, 1% → relocate
- **의존**: 156 완료 후

### 158. [채굴 도중 동굴 몹 대응 전략]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/CaveMobHandler.java`
- **추가**: `handleCaveMob(String mobType, float healthPercent, int distance)` — 거리+체력 기반: 근접→전투, 원거리→무시, 체력 낮음→후퇴+벽 막기
- **상수**: `ENGAGE_DISTANCE = 5`, `IGNORE_DISTANCE = 12`
- **테스트**: `CaveMobHandlerTest.testCaveMob()` — 좀비 거리3 체력80% → fight, 스켈레톤 거리15 → ignore
- **의존**: 049 완료 후

### 159. [채굴 후 갱도 조명 자동 설치]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/TunnelLighter.java`
- **추가**: `lightTunnel(List<BlockPos> tunnelPath, int interval)` — 갱도 경로에 interval 간격으로 횃불 배치
- **상수**: `TUNNEL_TORCH_INTERVAL = 6`
- **테스트**: `TunnelLighterTest.testTunnelLighting()` — 30블록 갱도 → 횃불 5개
- **의존**: 045 완료 후

### 160. [채굴 경로 최적화 — 최소 이동]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningPathOptimizer.java`
- **추가**: `optimizePath(List<BlockPos> orePositions, BlockPos start)` — 최근접 이웃 알고리즘으로 채굴 순서 결정
- **상수**: 없음
- **테스트**: `MiningPathOptimizerTest.testPathOptimization()` — 총 이동 거리 최소화 검증
- **의존**: 069 완료 후

### 161. [채굴 효율 리더보드 — 일간/주간 통계]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningLeaderboard.java`
- **추가**: `recordSession(long tick, int oreCount, long duration)`, `getDailyStats()`, `getWeeklyStats()` — 세션별 기록 + 일간/주간 합산
- **상수**: `TICKS_PER_DAY = 24000`, `DAYS_PER_WEEK = 7`
- **테스트**: `MiningLeaderboardTest.testStats()` — 3세션 기록 → 일간 합산 정확
- **의존**: 047 완료 후

### 162. [채굴 자동 보고 — 10분마다 요약]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningAutoReporter.java`
- **추가**: `checkReportDue(long lastReportTick, long currentTick)`, `generatePeriodicReport()` — 12000틱(10분)마다 자동 요약
- **상수**: `REPORT_INTERVAL_TICKS = 12000`
- **테스트**: `MiningAutoReporterTest.testPeriodicReport()` — 12000틱 경과 → 보고, 미경과 → null
- **의존**: 064 완료 후

### 163. [채굴 중 물 잠김 자동 탈출]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/WaterEscapeHandler.java`
- **추가**: `handleWaterSubmersion(BlockPos currentPos, int airBubbles)` — 공기 부족 시 위로 이동 경로 + 블록 배치로 물 차단
- **상수**: `CRITICAL_AIR_BUBBLES = 3`
- **테스트**: `WaterEscapeHandlerTest.testWaterEscape()` — 공기 3 이하 → 탈출 경로 반환
- **의존**: 043 완료 후

### 164. [채굴 중 용암 만남 → 조약돌 생성 이용]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/LavaExploiter.java`
- **추가**: `exploitLavaForCobble(BlockPos lavaPos)` — 용암+물 → 조약돌/흑요석 생성 위치 계산
- **상수**: `WATER_PLACE_OFFSET = 1`
- **테스트**: `LavaExploiterTest.testCobbleGeneration()` — 용암 위치 → 물 배치 → 조약돌 생성 위치
- **의존**: 042 완료 후

### 165. [채굴 도구 자동 제작 — 나무 → 돌 → 철]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/ToolAutocrafter.java`
- **추가**: `craftBestPickaxe(Map<String,Integer> inventory)` — 보유 재료 기반 최상급 곡괭이 제작 레시피 반환
- **상수**: `PICKAXE_TIERS = {"wooden", "stone", "iron", "diamond"}`
- **테스트**: `ToolAutocrafterTest.testCraftBestPickaxe()` — iron_ingot 3개 → iron_pickaxe 레시피
- **의존**: 060 완료 후

### 166. [채굴 전략: 목표 광석 자동 선택]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningStrategySelector.java`
- **추가**: `selectTargetOre(Map<String,Integer> inventory, List<String> needs)` — 부족한 자원 기반 목표 광석 자동 결정
- **상수**: 없음
- **테스트**: `MiningStrategySelectorTest.testTargetSelection()` — iron 부족 → "iron_ore" 타겟
- **의존**: 048 완료 후

### 167. [채굴 전략: 시간 제한 모드]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/TimedMiningSession.java`
- **추가**: `startTimedSession(int maxTicks)`, `isSessionExpired(long elapsed)` — 제한 시간 내 최대 효율 채굴
- **상수**: `DEFAULT_SESSION_TICKS = 24000`
- **테스트**: `TimedMiningSessionTest.testSessionExpiry()` — 24000틱 → expired, 23999 → not
- **의존**: 056 완료 후

### 168. [채굴 전략: 다중 광석 동시 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MultiOreTracker.java`
- **추가**: `trackMultipleOres(List<String> targetOres, BlockPos pos)` — 여러 광석 동시 감지 + 우선순위별 채굴
- **상수**: 없음
- **테스트**: `MultiOreTrackerTest.testMultiTrack()` — iron+diamond 동시 감지 → diamond 먼저
- **의존**: 036, 048 완료 후

### 169. [채굴 환경: 어두운 동굴 대응]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/DarkCaveHandler.java`
- **추가**: `assessDarkness(BlockPos pos, int lightLevel)` — 조명 레벨 < 4 → 횃불 배치 후 진행
- **상수**: `DARK_THRESHOLD = 4`
- **테스트**: `DarkCaveHandlerTest.testDarkness()` — 조명 3 → 횃불 필요, 조명 8 → 정상
- **의존**: 159 완료 후

### 170. [채굴 환경: 협소 공간 대응]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/TightSpaceHandler.java`
- **추가**: `assessSpace(BlockPos pos, int clearance)` — 1블록 높이 → 웅크리기, 0.5블록 → 우회
- **상수**: `MIN_CLEARANCE = 2`
- **테스트**: `TightSpaceHandlerTest.testTightSpace()` — clearance 1 → crouch, 0 → reroute
- **의존**: 없음

### 171. [채굴 환경: 낙하 위험 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/FallHazardDetector.java`
- **추가**: `detectFallHazard(BlockPos pos)` — 아래 3블록 이상 공기 → status "dig:fall_hazard" + 다리 놓기 계획
- **상수**: `FALL_DANGER_HEIGHT = 3`
- **테스트**: `FallHazardDetectorTest.testFallHazard()` — 아래 5블록 공기 → hazard, 2블록 → safe
- **의존**: 없음

### 172. [채굴 특수: 네더 석영 채굴]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/NetherQuartzMiner.java`
- **추가**: `mineNetherQuartz(BlockPos start)` — 네더 석영 광맥 추적 + 가스트 주의 경고
- **상수**: `NETHER_QUARTZ_Y_RANGE = {10, 117}`
- **테스트**: `NetherQuartzMinerTest.testQuartzMining()` — y범위 10-117 + 석영 블록 감지
- **의존**: 057 완료 후

### 173. [채굴 특수: 글로우스톤 채집]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/GlowstoneMiner.java`
- **추가**: `mineGlowstone(BlockPos clusterPos)` — 천장 글로우스톤 클러스터 접근 + 안전 채집
- **상수**: `GLOWSTONE_CLUSTER_MIN = 3`
- **테스트**: `GlowstoneMinerTest.testGlowstoneMining()` — 클러스터 크기 >= 3 → 채집, < 3 → 스킵
- **의존**: 057 완료 후

### 174. [채굴 특수: 아메시스트 수집]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/AmethystCollector.java`
- **추가**: `collectAmethyst(BlockPos geodePos)` — 자수정 정동 감지 + 성숙 클러스터만 수집
- **상수**: `AMETHYST_MATURE_STAGE = 3`
- **테스트**: `AmethystCollectorTest.testAmethystCollection()` — 성숙 stage 3 → 수집, stage 1 → 스킵
- **의존**: 없음

### 175. [채굴 특수: 구리 산화 관리]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/CopperOxidationManager.java`
- **추가**: `assessOxidation(String copperBlockId)` — 산화 단계 판별 + 밀랍 도포 필요 여부
- **상수**: `OXIDATION_STAGES = {"copper_block", "exposed_copper", "weathered_copper", "oxidized_copper"}`
- **테스트**: `CopperOxidationManagerTest.testOxidation()` — "weathered_copper" → 밀랍 추천
- **의존**: 없음

### 176. [채굴 자동화: 반복 채굴 루프]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningLoop.java`
- **추가**: `startLoop(String targetOre, int targetCount, BlockPos base)` — 채굴→인벤토리 확인→상자 저장→재개 자동 루프
- **상수**: `LOOP_INVENTORY_CHECK_INTERVAL = 100`
- **테스트**: `MiningLoopTest.testMiningLoop()` — 루프 3회 반복 → 총 채굴량 증가
- **의존**: 050, 062 완료 후

### 177. [채굴 자동화: 광맥 완전 채굴]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/VeinExhauster.java`
- **추가**: `exhaustVein(BlockPos veinStart, Block oreType)` — 광맥 전체 블록 순차 채굴 + 완료 보고
- **상수**: 없음
- **테스트**: `VeinExhausterTest.testVeinExhaustion()` — 8블록 광맥 → 8개 전부 채굴
- **의존**: 036, 061 완료 후

### 178. [채굴 자동화: 청크 단위 완전 탐사]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/ChunkExplorer.java`
- **추가**: `exploreChunk(int chunkX, int chunkZ, int targetY)` — 16x16 영역 체계적 채굴 + 광석 맵 생성
- **상수**: `CHUNK_SIZE = 16`
- **테스트**: `ChunkExplorerTest.testChunkExplore()` — 16x16 탐사 후 광석 맵 크기 > 0
- **의존**: 063 완료 후

### 179. [채굴 자동화: 갱도 교차점 관리]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/TunnelJunctionManager.java`
- **추가**: `markJunction(BlockPos pos, List<Direction> directions)`, `getJunctions()` — 갱도 교차점 표시 + 미탐사 방향 추적
- **상수**: `JUNCTION_MARKER = REDSTONE_TORCH`
- **테스트**: `TunnelJunctionManagerTest.testJunction()` — 교차점 3방향 중 1방향 미탐사 → 미탐사 방향 반환
- **의존**: 045 완료 후

### 180. [채굴 자동화: 수직 갱도 환기구]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/ShaftVentilator.java`
- **추가**: `planVentShaft(BlockPos deepPos, int surfaceY)` — 지하→지상 수직 통로 (사다리 + 횃불)
- **상수**: `VENT_WIDTH = 2`, `LADDER_SIDE = NORTH`
- **테스트**: `ShaftVentilatorTest.testVentShaft()` — 사다리 블록 수 = (surfaceY - deepY) + 횃불 간격 검증
- **의존**: 046 완료 후

### 181. [채굴 안전: 산소 레벨 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/OxygenTracker.java`
- **추가**: `trackOxygen(int airBubbles, boolean isUnderwater)` — 산소 레벨 모니터링 + 위험 시 경고
- **상수**: `OXYGEN_WARNING = 5`, `OXYGEN_CRITICAL = 2`
- **테스트**: `OxygenTrackerTest.testOxygenTracking()` — 공기 5 → warning, 2 → critical
- **의존**: 163 완료 후

### 182. [채굴 안전: TNT 감지 회피]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/TntDetector.java`
- **추가**: `detectTnt(BlockPos pos, int radius)` — 주변 TNT 블록 감지 → 우회 경로 계산
- **상수**: `TNT_SCAN_RADIUS = 3`
- **테스트**: `TntDetectorTest.testTntDetection()` — TNT 인접 → 우회 경로 반환
- **의존**: 없음

### 183. [채굴 안전: 스폰러 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/SpawnerDetector.java`
- **추가**: `detectSpawner(BlockPos pos, int radius)` — 몹 스포너 감지 → 횃불 배치 계획 또는 우회
- **상수**: `SPAWNER_SCAN_RADIUS = 8`
- **테스트**: `SpawnerDetectorTest.testSpawnerDetection()` — 스포너 감지 → 횃불 위치 리스트 반환
- **의존**: 없음

### 184. [채굴 보상: 희귀 발견 기록]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/RareDiscoveryLog.java`
- **추가**: `logDiscovery(String itemId, BlockPos pos, long tick)`, `getRareFinds(int limit)` — 희귀 발견 기록 + 조회
- **상수**: `RARE_ITEMS = {"diamond", "emerald", "ancient_debris", "spawner"}`
- **테스트**: `RareDiscoveryLogTest.testLogDiscovery()` — diamond 기록 → getRareFinds에 포함
- **의존**: 054 완료 후

### 185. [채굴 보상: 광석 가치 총합 계산]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningValueCalculator.java`
- **추가**: `calculateTotalValue(Map<String,Integer> oreCount)` — 광석별 가치 * 수량 총합
- **상수**: `ORE_VALUES` (diamond_ore=100, iron_ore=10, coal_ore=2, gold_ore=30)
- **테스트**: `MiningValueCalculatorTest.testTotalValue()` — diamond 3 + iron 10 → 400
- **의존**: 066 완료 후

### 186. [채굴 도구: 인챈트 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/EnchantmentDetector.java`
- **추가**: `detectEnchantments(ItemStack tool)` — Fortune/Silk Touch/Efficiency 등 인챈트 감지 + 최적 용도 추천
- **상수**: `FORTUNE_ID = "fortune"`, `SILK_TOUCH_ID = "silk_touch"`
- **테스트**: `EnchantmentDetectorTest.testEnchantDetect()` — Fortune 3 곡괭이 → "use for diamond"
- **의존**: 060 완료 후

### 187. [채굴 도구: Fortune 활용 전략]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/FortuneStrategy.java`
- **추가**: `shouldUseFortune(String oreId, int fortuneLevel)` — Fortune 곡괭이 사용 판단 (diamond/lapis/coal → yes, iron → no)
- **상수**: `FORTUNE_EFFECTIVE_ORES = {"diamond_ore", "lapis_ore", "coal_ore", "emerald_ore"}`
- **테스트**: `FortuneStrategyTest.testFortuneUse()` — diamond + Fortune3 → use, iron → don't use
- **의존**: 186 완료 후

### 188. [채굴 도구: Silk Touch 활용 전략]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/SilkTouchStrategy.java`
- **추가**: `shouldUseSilkTouch(String blockId)` — 유리/빙하/석재 등 Silk Touch 필요 블록 판단
- **상수**: `SILK_TOUCH_BLOCKS = {"glass", "ice", "stone", "ender_chest"}`
- **테스트**: `SilkTouchStrategyTest.testSilkTouchUse()` — glass → use, dirt → don't use
- **의존**: 186 완료 후

### 189. [채굴 지도: 탐사 범위 시각화]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningMapBuilder.java`
- **추가**: `buildMiningMap(List<BlockPos> minedPositions)` — 채굴 위치 2D 맵 (chunk 단위 밀도)
- **상수**: 없음
- **테스트**: `MiningMapBuilderTest.testMiningMap()` — 100블록 채굴 → 맵 엔트리 > 0
- **의존**: 089 완료 후

### 190. [채굴 지도: 광석 분포 히트맵]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/OreHeatmap.java`
- **추가**: `generateHeatmap(Map<BlockPos,String> orePositions)` — 영역별 광석 밀도 히트맵 (chunk 단위)
- **상수**: 없음
- **테스트**: `OreHeatmapTest.testHeatmap()` — 한 청크에 iron 20개 → 해당 청크 "high" 밀도
- **의존**: 156 완료 후

### 191. [채굴 전략: 나선형 채굴]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/SpiralMiningPattern.java`
- **추가**: `planSpiralMine(BlockPos center, int radius)` — 중심→외곽 나선형 채굴 경로
- **상수**: 없음
- **테스트**: `SpiralMiningPatternTest.testSpiral()` — 경로가 중심에서 시작 + 반경 내 모든 블록 포함
- **의존**: 없음

### 192. [채굴 전략: 격자형 채굴]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/GridMiningPattern.java`
- **추가**: `planGridMine(BlockPos origin, int width, int depth, int spacing)` — 격자 간격 채굴 + 교차점 확인
- **상수**: `DEFAULT_GRID_SPACING = 3`
- **테스트**: `GridMiningPatternTest.testGrid()` — spacing 3 → 매 3블록마다 채굴 위치
- **의존**: 없음

### 193. [채굴 전략: 계단식 하강 최적화]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/OptimizedStaircase.java`
- **추가**: `planOptimizedStairs(BlockPos start, int targetY, boolean exposeSides)` — 양옆 노출 계단(광석 발견 확률 증가)
- **상수**: `STAIR_EXPOSE_WIDTH = 1`
- **테스트**: `OptimizedStaircaseTest.testOptimizedStairs()` — 양옆 노출 → 각 단계 3블록 파기
- **의존**: 046 완료 후

### 194. [채굴 환경: 수중 채굴]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/UnderwaterMiner.java`
- **추가**: `planUnderwaterMining(BlockPos orePos, int airBubbles)` — 수중 광석 채굴 + 공기 방울 관리
- **상수**: `MIN_AIR_FOR_MINING = 5`
- **테스트**: `UnderwaterMinerTest.testUnderwaterMining()` — 공기 5+ → 채굴 진행, 4 → 수면 이동
- **의존**: 163, 181 완료 후

### 195. [채굴 환경: 고온 지역 대응]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/HeatZoneHandler.java`
- **추가**: `handleHeatZone(BlockPos pos, boolean isNether, int lavaProximity)` — 네더/용암 근접 시 화염 저항 필요 여부 판단
- **상수**: `LAVA_DANGER_PROXIMITY = 3`
- **테스트**: `HeatZoneHandlerTest.testHeatZone()` — 네더+용암 거리2 → "dig:need_fire_resistance"
- **의존**: 042, 057 완료 후

### 196. [채굴 환경: 낙석 대응]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/FallingBlockHandler.java`
- **추가**: `handleFallingBlock(BlockPos above, Block blockType)` — gravel/sand 감지 → 옆에서 파기 또는 지지대 설치
- **상수**: `FALLING_BLOCKS = {"gravel", "sand", "concrete_powder"}`
- **테스트**: `FallingBlockHandlerTest.testFallingBlock()` — gravel 위 → 옆 방향 채굴
- **의존**: 044 완료 후

### 197. [채굴 통계: 세션별 효율 비교]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/SessionComparator.java`
- **추가**: `compareSessions(MiningSession a, MiningSession b)` — 두 세션의 광석/분, 가치/분 비교
- **상수**: 없음
- **테스트**: `SessionComparatorTest.testCompare()` — 세션A(10광석/5분) vs 세션B(8광석/3분) → B가 효율적
- **의존**: 047, 161 완료 후

### 198. [채굴 통계: 누적 채굴량 트래커]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/CumulativeMiningTracker.java`
- **추가**: `addToTotal(String oreId, int count)`, `getCumulativeTotal()` — 전체 누적 채굴량 관리
- **상수**: 없음
- **테스트**: `CumulativeMiningTrackerTest.testCumulative()` — 3회 추가 → 누적합 정확
- **의존**: 없음

### 199. [채굴 통계: 시간당 수익률]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningProfitCalculator.java`
- **추가**: `calculateProfitPerHour(int totalValue, long elapsedTicks)` — 시간당 가치 환산
- **상수**: `TICKS_PER_HOUR = 72000`
- **테스트**: `MiningProfitCalculatorTest.testProfitPerHour()` — 1000가치/36000틱 → 2000/시간
- **의존**: 185 완료 후

### 200. [채굴 마일스톤 달성 알림]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningMilestoneTracker.java`
- **추가**: `checkMilestone(String oreId, int cumulativeCount)` — 100/500/1000개 달성 시 status "dig:milestone:iron:500"
- **상수**: `MILESTONES = {100, 500, 1000, 5000}`
- **테스트**: `MiningMilestoneTrackerTest.testMilestone()` — 500번째 iron → "dig:milestone:iron:500"
- **의존**: 198 완료 후

### 201. [채굴 자동화: 야간 자동 채굴]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/NightMiningScheduler.java`
- **추가**: `shouldMineNow(long dayTick, boolean hasShelter)` — 밤+쉘터 있음 → 지하 채굴, 밤+쉘터 없음 → 대기
- **상수**: `NIGHT_START = 12000`
- **테스트**: `NightMiningSchedulerTest.testNightSchedule()` — 밤+쉘터 → mine, 밤+노쉘터 → wait
- **의존**: 099, 123 완료 후

### 202. [채굴 자동화: 목표 달성 자동 종료]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningGoalChecker.java`
- **추가**: `checkGoal(String oreId, int targetCount, int currentCount)` — 목표 달성 → "dig:goal_reached:diamond:10"
- **상수**: 없음
- **테스트**: `MiningGoalCheckerTest.testGoalReached()` — 10/10 → goal_reached
- **의존**: 078 완료 후

### 203. [채굴 자동화: 도구 파손 전 자동 복귀]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/ToolBreakPreventor.java`
- **추가**: `shouldReturn(int durability, int distanceToBase)` — 내구도 < 거리*2 → 복귀 권장
- **상수**: `DURABILITY_SAFETY_MULTIPLIER = 2`
- **테스트**: `ToolBreakPreventorTest.testShouldReturn()` — 내구도 10, 거리 8 → return
- **의존**: 040, 045 완료 후

### 204. [채굴 자동화: 인벤토리 압축]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/InventoryCompressor.java`
- **추가**: `compressInventory(List<ItemStack> inventory)` — 동일 아이템 스택 합치기 + 불필요 아이템 버리기
- **상수**: 없음
- **테스트**: `InventoryCompressorTest.testCompress()` — cobblestone 32+32 → 64 한 스택
- **의존**: 051 완료 후

### 205. [채굴 특수: 스컬크 센서 주의]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/SculkSensorHandler.java`
- **추가**: `detectSculkSensor(BlockPos pos, int radius)` — 스컬크 센서 감지 → 조용한 이동 모드
- **상수**: `SCULK_SCAN_RADIUS = 8`, `QUIET_MOVE_SPEED = 0.5F`
- **테스트**: `SculkSensorHandlerTest.testSculkDetection()` — 스컬크 감지 → quiet 모드
- **의존**: 없음

### 206. [채굴 특수: 드립스톤 동굴 활용]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/DripstoneExploiter.java`
- **추가**: `exploitDripstone(BlockPos dripstonePos)` — 뾰족한 드립스톤 회피 + 재활용 가능 블록 수집
- **상수**: 없음
- **테스트**: `DripstoneExploiterTest.testDripstone()` — pointed dripstone → avoid, dripstone block → collect
- **의존**: 없음

### 207. [채굴 특수: 루시 동굴 식물 수집]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/LushCaveCollector.java`
- **추가**: `collectLushCaveItems(BlockPos pos)` — 이끼블록/발광열매/아잘레아 수집 우선순위
- **상수**: `LUSH_CAVE_ITEMS = {"moss_block", "glow_berries", "azalea"}`
- **테스트**: `LushCaveCollectorTest.testLushCaveCollection()` — glow_berries 감지 → 수집 목록에 추가
- **의존**: 없음

### 208. [채굴 특수: 심층암 대응]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/DeepslateMiner.java`
- **추가**: `handleDeepslate(BlockPos pos, ItemStack tool)` — 심층암 채굴 시간 증가 인식 + 적절한 도구 등급 확인
- **상수**: `DEEPSLATE_HARDNESS_MULTIPLIER = 1.5F`
- **테스트**: `DeepslateMinerTest.testDeepslate()` — 나무 곡괭이 → "dig:tool_too_weak", 철 곡괭이 → OK
- **의존**: 060 완료 후

### 209. [채굴 특수: 현무암 삼각주 대응]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/BasaltDeltaHandler.java`
- **추가**: `handleBasaltDelta(BlockPos pos)` — 불규칙 지형 + 용암 호수 주의 + 마그마 큐브 경고
- **상수**: 없음
- **테스트**: `BasaltDeltaHandlerTest.testBasaltDelta()` — 용암 인접 → caution, 마그마큐브 → flee
- **의존**: 057 완료 후

### 210. [채굴 총괄 보고 — 전체 세션 요약]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningGrandReport.java`
- **추가**: `generateGrandReport(List<MiningSession> sessions)` — 전체 세션 종합: 총 광석, 총 가치, 평균 효율, 최고 세션
- **상수**: 없음
- **테스트**: `MiningGrandReportTest.testGrandReport()` — 5세션 → 총합+평균+최고 검증
- **의존**: 161, 185, 198 완료 후

---

## F. 수집 고급 (211-260)

### 211. [수집 목표 자동 설정 — 건축 예정 재료]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/goal/GatherGoalPlanner.java`
- **추가**: `planGatherGoals(StructureTemplate nextBuild, Map<String,Integer> inventory)` — 건축 예정 재료 부족분 → 수집 목표 자동 설정
- **상수**: 없음
- **테스트**: `GatherGoalPlannerTest.testGoalPlanning()` — FORT 템플릿 + oak_planks 부족 → "gather:goal:oak_planks:48"
- **의존**: 005, 078 완료 후

### 212. [수집 중 위험 회피 — 적 → 우회]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/safety/GatherSafetyChecker.java`
- **추가**: `assessDanger(BlockPos targetPos, List<BlockPos> hostilePositions)` — 적 근처 아이템 → 우회 경로 또는 스킵
- **상수**: `DANGER_RADIUS = 10`
- **테스트**: `GatherSafetyCheckerTest.testDangerAssessment()` — 적 거리 5 → 우회, 적 거리 15 → 정상 수집
- **의존**: 없음

### 213. [수집 후 상자 자동 정리]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/storage/ChestOrganizer.java`
- **추가**: `organizeChest(BlockPos chestPos, List<ItemStack> items)` — 카테고리별 분류 (전투/건축/식량/기타) 후 상자 배치
- **상수**: 없음
- **테스트**: `ChestOrganizerTest.testOrganize()` — sword → combat 상자, bread → food 상자
- **의존**: 071, 082 완료 후

### 214. [수집 경쟁 — 다른 엔티티와 경쟁 인식]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/awareness/GatherCompetitor.java`
- **추가**: `detectCompetitors(BlockPos itemPos, int radius)` — 같은 아이템을 향하는 다른 엔티티 감지 → 속도 우선 수집
- **상수**: `COMPETITOR_SCAN_RADIUS = 8`
- **테스트**: `GatherCompetitorTest.testCompetitorDetection()` — 다른 엔티티 거리 5 → rush 모드
- **의존**: 없음

### 215. [수집 제한 — 특정 아이템만]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/filter/GatherFilter.java`
- **추가**: `setFilter(List<String> allowedItems)`, `isAllowed(String itemId)` — 허용 목록 기반 수집 필터
- **상수**: 없음
- **테스트**: `GatherFilterTest.testFilter()` — 필터 [iron,diamond] → iron 허용, cobblestone 거부
- **의존**: 없음

### 216. [수집 보고서 — 종류별 수량]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/report/GatherReporter.java`
- **추가**: `generateDetailedReport(Map<String,Integer> collected)` — 종류별 수량 + 총 가치 + 시간 효율
- **상수**: 없음
- **테스트**: `GatherReporterTest.testDetailedReport()` — iron:10, diamond:2 → 총 가치 300, 보고 형식 검증
- **의존**: 066, 081 완료 후

### 217. [드랍 아이템 소멸 전 긴급 수집]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/urgency/DespawnPreventor.java`
- **추가**: `assessDespawnRisk(long itemAge, int despawnTicks)` — 소멸까지 남은 시간 < 1200틱 → 긴급 수집
- **상수**: `DESPAWN_TICKS = 6000`, `URGENT_THRESHOLD_TICKS = 1200`
- **테스트**: `DespawnPreventorTest.testDespawnRisk()` — 5000틱 경과 → urgent, 3000틱 → normal
- **의존**: 076 완료 후

### 218. [아이템 교환 — 플레이어에게 전달]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/trade/ItemTrader.java`
- **추가**: `prepareDelivery(String itemId, int count, String targetPlayerUuid)` — 플레이어에게 전달할 아이템 준비 + 이동 경로
- **상수**: `DELIVERY_RANGE = 32`
- **테스트**: `ItemTraderTest.testPrepareDelivery()` — iron 10개 → 전달 준비 완료
- **의존**: 없음

### 219. [아이템 선물 — 관계도 높을 때]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/trade/GiftSelector.java`
- **추가**: `selectGift(float relationshipScore, Map<String,Integer> inventory)` — 관계도 0.8+ → 희귀 아이템 선물, 0.5+ → 일반
- **상수**: `GIFT_THRESHOLD_HIGH = 0.8F`, `GIFT_THRESHOLD_LOW = 0.5F`
- **테스트**: `GiftSelectorTest.testGiftSelection()` — 관계 0.9 → diamond, 관계 0.6 → iron
- **의존**: 없음

### 220. [아이템 보관 전략 — 희귀한 것 먼저 상자]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/storage/StoragePrioritizer.java`
- **추가**: `prioritizeStorage(List<ItemStack> inventory)` — 가치 높은 순으로 상자 보관 우선순위
- **상수**: 없음
- **테스트**: `StoragePrioritizerTest.testStoragePriority()` — diamond → 최우선, cobblestone → 최후
- **의존**: 066 완료 후

### 221. [수집 자동화: 주기적 수집 루프]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/automation/GatherLoop.java`
- **추가**: `startGatherLoop(int intervalTicks, int radius)` — 주기적 주변 스캔 → 아이템 수집 → 상자 저장 반복
- **상수**: `DEFAULT_GATHER_INTERVAL = 200`
- **테스트**: `GatherLoopTest.testGatherLoop()` — 3회 루프 → 총 수집량 증가
- **의존**: 068 완료 후

### 222. [수집 자동화: 농작물 자동 수확]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/automation/CropHarvester.java`
- **추가**: `harvestCrops(BlockPos farmOrigin, int width, int depth)` — 성숙 농작물 감지 → 수확 + 재심기
- **상수**: `WHEAT_MATURE_AGE = 7`
- **테스트**: `CropHarvesterTest.testHarvest()` — age 7 → 수확, age 3 → 스킵
- **의존**: 130 완료 후

### 223. [수집 자동화: 나무 자동 벌목]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/automation/TreeChopper.java`
- **추가**: `chopTree(BlockPos trunkBase)` — 나무 줄기 전체 벌목 (아래→위) + 잎 드롭 대기
- **상수**: `MAX_TREE_HEIGHT = 32`
- **테스트**: `TreeChopperTest.testChopTree()` — oak 나무 → 줄기 블록 수 + 묘목 드롭
- **의존**: 없음

### 224. [수집 자동화: 동물 관련 아이템 수집]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/automation/AnimalDropCollector.java`
- **추가**: `collectAnimalDrops(BlockPos center, int radius)` — 양모/깃털/가죽 등 동물 드롭 수집
- **상수**: `ANIMAL_DROP_ITEMS = {"wool", "feather", "leather", "egg"}`
- **테스트**: `AnimalDropCollectorTest.testAnimalDrops()` — wool 감지 → 수집 목록에 포함
- **의존**: 없음

### 225. [수집 자동화: 몹 드롭 자동 수집]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/automation/MobDropCollector.java`
- **추가**: `collectMobDrops(BlockPos battlePos, int radius)` — 전투 후 주변 드롭 아이템 자동 수집
- **상수**: `MOB_DROP_SCAN_RADIUS = 6`
- **테스트**: `MobDropCollectorTest.testMobDrops()` — zombie 처치 → rotten_flesh 수집
- **의존**: 없음

### 226. [아이템 관리: 스택 최적화]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/inventory/StackOptimizer.java`
- **추가**: `optimizeStacks(List<ItemStack> inventory)` — 부분 스택 합치기 → 빈 슬롯 확보
- **상수**: 없음
- **테스트**: `StackOptimizerTest.testOptimize()` — cobblestone 32+32 → 64, 빈 슬롯 +1
- **의존**: 204 완료 후

### 227. [아이템 관리: 호퍼 자동 연결]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/storage/HopperManager.java`
- **추가**: `planHopperChain(BlockPos source, BlockPos target)` — 호퍼 체인 경로 계획 (아이템 자동 이동)
- **상수**: `MAX_HOPPER_CHAIN = 8`
- **테스트**: `HopperManagerTest.testHopperChain()` — 거리 5 → 호퍼 5개 체인
- **의존**: 없음

### 228. [아이템 관리: 상자 라벨링]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/storage/ChestLabeler.java`
- **추가**: `labelChest(BlockPos chestPos, String category)` — 상자 옆에 표지판+아이템 프레임 배치
- **상수**: 없음
- **테스트**: `ChestLabelerTest.testLabel()` — "combat" → 표지판 텍스트 + 검 아이템 프레임
- **의존**: 213 완료 후

### 229. [아이템 관리: 자동 쓰레기통]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/storage/TrashDisposer.java`
- **추가**: `dispose(List<ItemStack> trash)` — 쓸모없는 아이템 선인장/용암 위에 드롭
- **상수**: `TRASH_ITEMS = {"poisonous_potato", "rotten_flesh"}`
- **테스트**: `TrashDisposerTest.testDispose()` — rotten_flesh → 버림, iron → 보관
- **의존**: 083 완료 후

### 230. [아이템 관리: 엔더 상자 활용]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/storage/EnderChestManager.java`
- **추가**: `storeInEnderChest(List<ItemStack> valuables)` — 희귀 아이템 엔더 상자에 보관
- **상수**: `ENDER_CHEST_PRIORITY_ITEMS = {"diamond", "emerald", "netherite_ingot"}`
- **테스트**: `EnderChestManagerTest.testEnderStorage()` — diamond → 엔더 상자, cobblestone → 일반 상자
- **의존**: 220 완료 후

### 231. [인벤토리 최적화: 핫바 자동 배치]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/inventory/HotbarOptimizer.java`
- **추가**: `optimizeHotbar(String currentActivity)` — 활동별 핫바 배치 (채굴→곡괭이/횃불/음식, 건축→블록/도구)
- **상수**: `HOTBAR_SIZE = 9`
- **테스트**: `HotbarOptimizerTest.testHotbar()` — mining → slot0=pickaxe, slot1=torch, slot8=food
- **의존**: 060 완료 후

### 232. [인벤토리 최적화: 음식 자동 보충]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/inventory/FoodManager.java`
- **추가**: `checkFoodSupply(int hungerLevel, List<ItemStack> food)` — 허기 ≤ 6 → 음식 섭취 추천
- **상수**: `HUNGER_EAT_THRESHOLD = 6`
- **테스트**: `FoodManagerTest.testFoodSupply()` — 허기 5 → eat, 허기 10 → ok
- **의존**: 없음

### 233. [인벤토리 최적화: 갑옷 자동 장착]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/inventory/ArmorManager.java`
- **추가**: `equipBestArmor(List<ItemStack> inventory)` — 인벤토리에서 최상급 갑옷 자동 장착
- **상수**: `ARMOR_TIERS = {"leather", "chain", "iron", "diamond", "netherite"}`
- **테스트**: `ArmorManagerTest.testEquipArmor()` — diamond 헬멧+iron 흉갑 → diamond 먼저
- **의존**: 088 완료 후

### 234. [인벤토리 최적화: 방패 자동 장착]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/inventory/ShieldManager.java`
- **추가**: `equipShield(List<ItemStack> inventory)` — 방패 보유 시 오프핸드에 자동 장착
- **상수**: 없음
- **테스트**: `ShieldManagerTest.testEquipShield()` — 방패 있음 → 오프핸드 장착
- **의존**: 없음

### 235. [인벤토리 최적화: 도구 등급별 정리]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/inventory/ToolSorter.java`
- **추가**: `sortTools(List<ItemStack> tools)` — 등급 높은 순 정렬 (netherite > diamond > iron > stone > wood)
- **상수**: 없음
- **테스트**: `ToolSorterTest.testSortTools()` — diamond_pickaxe > stone_pickaxe > wooden_pickaxe
- **의존**: 088 완료 후

### 236. [수집 경로: A* 경로 탐색]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/pathfinding/AStarPathfinder.java`
- **추가**: `findPath(BlockPos start, BlockPos end, int maxIterations)` — A* 알고리즘 경로 탐색
- **상수**: `MAX_PATH_ITERATIONS = 1000`
- **테스트**: `AStarPathfinderTest.testFindPath()` — 장애물 우회 경로 존재 검증
- **의존**: 069 완료 후

### 237. [수집 경로: 위험 지역 회피]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/pathfinding/DangerAvoidancePathfinder.java`
- **추가**: `findSafePath(BlockPos start, BlockPos end, List<BlockPos> dangerZones)` — 위험 지역 비용 증가 + 우회
- **상수**: `DANGER_COST_MULTIPLIER = 10`
- **테스트**: `DangerAvoidancePathfinderTest.testSafePath()` — 용암 근처 → 우회 경로
- **의존**: 236 완료 후

### 238. [수집 경로: 수직 이동 최적화]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/pathfinding/VerticalMoveOptimizer.java`
- **추가**: `optimizeVerticalPath(List<BlockPos> path)` — 불필요한 오르내림 제거 + 점프 최소화
- **상수**: `MAX_JUMP_HEIGHT = 1`
- **테스트**: `VerticalMoveOptimizerTest.testVerticalOpt()` — 지그재그 경로 → 평탄화
- **의존**: 236 완료 후

### 239. [수집 필터: 바이옴별 수집 대상]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/filter/BiomeGatherFilter.java`
- **추가**: `getGatherTargets(String biome)` — 바이옴별 우선 수집 아이템 (사막→선인장/사암, 정글→코코아/대나무)
- **상수**: `BIOME_GATHER_MAP` (desert→{cactus,sandstone}, jungle→{cocoa,bamboo})
- **테스트**: `BiomeGatherFilterTest.testBiomeFilter()` — desert → cactus 포함
- **의존**: 097 완료 후

### 240. [수집 필터: 시간대별 수집 대상]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/filter/TimeGatherFilter.java`
- **추가**: `getTimeBasedTargets(long dayTick)` — 낮→야외 자원, 밤→실내 자원(상자 정리)
- **상수**: 없음
- **테스트**: `TimeGatherFilterTest.testTimeFilter()` — 낮 → "outdoor_resources", 밤 → "indoor_tasks"
- **의존**: 099 완료 후

### 241. [수집 통계: 수집 효율 그래프 데이터]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/stats/GatherEfficiencyTracker.java`
- **추가**: `recordEfficiency(long tick, int itemsCollected)`, `getEfficiencyHistory(int periods)` — 시간대별 수집 효율 기록
- **상수**: `EFFICIENCY_PERIOD_TICKS = 2400`
- **테스트**: `GatherEfficiencyTrackerTest.testEfficiency()` — 5구간 기록 → 히스토리 5개
- **의존**: 081 완료 후

### 242. [수집 통계: 아이템별 수집 빈도]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/stats/ItemFrequencyTracker.java`
- **추가**: `recordCollection(String itemId)`, `getFrequency(String itemId)` — 아이템별 수집 횟수 추적
- **상수**: 없음
- **테스트**: `ItemFrequencyTrackerTest.testFrequency()` — iron 10회 수집 → frequency 10
- **의존**: 없음

### 243. [수집 통계: 영역별 자원 밀도]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/stats/AreaResourceDensity.java`
- **추가**: `recordResource(BlockPos pos, String itemId)`, `getDensity(BlockPos area)` — 청크별 자원 밀도 기록
- **상수**: 없음
- **테스트**: `AreaResourceDensityTest.testDensity()` — 한 청크 iron 20회 → "high" 밀도
- **의존**: 089 완료 후

### 244. [수집 안전: 절벽 근처 수집 주의]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/safety/CliffSafetyChecker.java`
- **추가**: `checkCliff(BlockPos itemPos)` — 아이템 근처 3블록 이상 낙하 → 주의 경로
- **상수**: `CLIFF_HEIGHT = 3`
- **테스트**: `CliffSafetyCheckerTest.testCliff()` — 아이템 옆 절벽 5블록 → caution
- **의존**: 171 완료 후

### 245. [수집 안전: 선인장/마그마블록 근처 주의]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/safety/HazardBlockChecker.java`
- **추가**: `checkHazardBlocks(BlockPos path)` — 경로상 선인장/마그마블록/달콤한열매 감지 → 우회
- **상수**: `HAZARD_BLOCKS = {"cactus", "magma_block", "sweet_berry_bush"}`
- **테스트**: `HazardBlockCheckerTest.testHazardBlocks()` — cactus 인접 → 우회 경로
- **의존**: 없음

### 246. [수집 안전: 엔더맨 시선 회피]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/safety/EndermanAvoidance.java`
- **추가**: `avoidEndermanGaze(BlockPos endermanPos, BlockPos playerPos)` — 엔더맨 시야각 밖으로 이동
- **상수**: `ENDERMAN_GAZE_ANGLE = 60`
- **테스트**: `EndermanAvoidanceTest.testGazeAvoidance()` — 시선 내 → 회피, 시선 외 → 정상
- **의존**: 306 완료 후

### 247. [수집 자동화: 낚시 자동화]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/automation/AutoFisher.java`
- **추가**: `startFishing(BlockPos waterPos)` — 낚시대 던지기 → 찌 감지 → 회수 반복
- **상수**: `FISHING_TIMEOUT_TICKS = 600`
- **테스트**: `AutoFisherTest.testFishing()` — 물 위치 → 낚시 시작, 비물 → 거부
- **의존**: 없음

### 248. [수집 자동화: 꿀 수확]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/automation/HoneyHarvester.java`
- **추가**: `harvestHoney(BlockPos beehivePos)` — 벌집 레벨 5 → 수확 + 캠프파이어 확인
- **상수**: `HONEY_LEVEL_MAX = 5`
- **테스트**: `HoneyHarvesterTest.testHoneyHarvest()` — level 5 → 수확, level 3 → 대기
- **의존**: 없음

### 249. [수집 자동화: 켈프/해초 수확]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/automation/KelpHarvester.java`
- **추가**: `harvestKelp(BlockPos waterArea, int radius)` — 수중 켈프/해초 수집
- **상수**: `KELP_HARVEST_RADIUS = 8`
- **테스트**: `KelpHarvesterTest.testKelpHarvest()` — 수중 → 켈프 수집, 지상 → 스킵
- **의존**: 194 완료 후

### 250. [수집 자동화: 선인장 농장 수확]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/automation/CactusHarvester.java`
- **추가**: `harvestCactus(BlockPos farmPos)` — 2블록 이상 선인장 상부 수확 (기반 유지)
- **상수**: `CACTUS_HARVEST_HEIGHT = 2`
- **테스트**: `CactusHarvesterTest.testCactusHarvest()` — 높이 3 → 상부 2블록 수확
- **의존**: 없음

### 251. [수집 자동화: 사탕수수 수확]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/automation/SugarCaneHarvester.java`
- **추가**: `harvestSugarCane(BlockPos farmPos)` — 2블록 이상 사탕수수 상부 수확
- **상수**: `SUGAR_CANE_HARVEST_HEIGHT = 2`
- **테스트**: `SugarCaneHarvesterTest.testSugarCaneHarvest()` — 높이 3 → 상부 2블록 수확
- **의존**: 없음

### 252. [아이템 관리: 수리 가능 아이템 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/inventory/RepairDetector.java`
- **추가**: `detectRepairableItems(List<ItemStack> inventory)` — 내구도 낮은 도구/갑옷 → 수리 추천
- **상수**: `REPAIR_THRESHOLD_PERCENT = 0.25F`
- **테스트**: `RepairDetectorTest.testRepairDetection()` — 내구도 20% → 수리 추천
- **의존**: 039 완료 후

### 253. [아이템 관리: 중복 도구 정리]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/inventory/DuplicateToolCleaner.java`
- **추가**: `cleanDuplicateTools(List<ItemStack> inventory)` — 동일 종류 도구 중 최상급만 보관
- **상수**: 없음
- **테스트**: `DuplicateToolCleanerTest.testClean()` — stone_pickaxe + diamond_pickaxe → diamond만 보관
- **의존**: 235 완료 후

### 254. [아이템 관리: 제작 재료 자동 계산]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/crafting/RecipeMaterialCalculator.java`
- **추가**: `calculateMaterials(String targetItem, int count)` — 목표 아이템 제작에 필요한 원재료 총량
- **상수**: 없음
- **테스트**: `RecipeMaterialCalculatorTest.testCalculate()` — diamond_pickaxe 1개 → diamond 3 + stick 2
- **의존**: 없음

### 255. [아이템 관리: 자동 제작 큐]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/crafting/CraftingQueue.java`
- **추가**: `enqueue(String itemId, int count)`, `processNext(Map<String,Integer> inventory)` — 제작 대기열 + 재료 충족 시 자동 제작
- **상수**: `MAX_CRAFT_QUEUE = 20`
- **테스트**: `CraftingQueueTest.testCraftQueue()` — 큐에 추가 → 재료 충족 → 제작 완료
- **의존**: 254 완료 후

### 256. [인벤토리 최적화: 무게 기반 우선순위]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/inventory/WeightPrioritizer.java`
- **추가**: `prioritizeByWeight(List<ItemStack> inventory, int maxSlots)` — 가치/스택크기 비율 기반 우선순위
- **상수**: 없음
- **테스트**: `WeightPrioritizerTest.testWeightPriority()` — diamond(가치100/스택64) > cobblestone(가치1/스택64)
- **의존**: 066 완료 후

### 257. [인벤토리 최적화: 활동별 로드아웃]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/inventory/LoadoutManager.java`
- **추가**: `prepareLoadout(String activity)` — mining/building/combat/exploring 별 최적 인벤토리 구성
- **상수**: `LOADOUT_MINING = {"pickaxe", "torch", "food", "bucket"}`
- **테스트**: `LoadoutManagerTest.testLoadout()` — "mining" → pickaxe+torch+food 포함
- **의존**: 231 완료 후

### 258. [인벤토리 최적화: 비상 키트]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/inventory/EmergencyKit.java`
- **추가**: `checkEmergencyKit(List<ItemStack> inventory)` — 필수 아이템 (음식/횃불/무기) 보유 확인
- **상수**: `EMERGENCY_ITEMS = {"food", "torch", "weapon"}`
- **테스트**: `EmergencyKitTest.testEmergencyKit()` — 음식 없음 → "gather:emergency:food_needed"
- **의존**: 232 완료 후

### 259. [수집 이벤트: 아이템 발견 로그]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/event/ItemDiscoveryLogger.java`
- **추가**: `logDiscovery(String itemId, BlockPos pos, long tick)`, `getDiscoveries(int limit)` — 아이템 발견 이력 기록
- **상수**: `MAX_DISCOVERY_LOG = 200`
- **테스트**: `ItemDiscoveryLoggerTest.testLog()` — 5개 기록 → 시간순 반환
- **의존**: 090 완료 후

### 260. [수집 총괄 보고 — 전체 세션 요약]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/report/GatherGrandReport.java`
- **추가**: `generateGrandReport(List<GatherSession> sessions)` — 전체 수집 세션 종합: 총 아이템, 총 가치, 효율, 최고 세션
- **상수**: 없음
- **테스트**: `GatherGrandReportTest.testGrandReport()` — 5세션 → 총합+평균+최고 검증
- **의존**: 216, 241 완료 후

---

## G. 메모리 고급 (261-300)

### 261. [메모리 이벤트 태깅 — 카테고리별]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/tagging/MemoryTagger.java`
- **추가**: `tagEvent(MemoryEvent event, List<String> tags)`, `findByTag(String tag)` — 이벤트에 다중 태그 부여 + 태그별 검색
- **상수**: `STANDARD_TAGS = {"combat", "build", "gather", "explore", "danger", "social"}`
- **테스트**: `MemoryTaggerTest.testTagging()` — "combat"+"danger" 태그 → 두 태그 모두로 검색 가능
- **의존**: 072 완료 후

### 262. [메모리 검색 API — 키워드 기반]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/search/MemorySearchEngine.java`
- **추가**: `search(String keyword, int limit)` — 키워드로 메모리 이벤트 검색 (타입+태그+상세 필드 매칭)
- **상수**: `DEFAULT_SEARCH_LIMIT = 20`
- **테스트**: `MemorySearchEngineTest.testSearch()` — "diamond" 검색 → diamond 관련 이벤트만 반환
- **의존**: 261 완료 후

### 263. [메모리 중요도 자동 재계산]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/importance/ImportanceRecalculator.java`
- **추가**: `recalculate(MemoryEvent event, long currentTick)` — 시간경과+참조횟수+관련이벤트 수 기반 중요도 재계산
- **상수**: `BASE_IMPORTANCE = 1.0F`, `REFERENCE_BONUS = 0.1F`
- **테스트**: `ImportanceRecalculatorTest.testRecalculate()` — 참조 5회 → 중요도 1.5, 참조 0회+오래됨 → 0.5
- **의존**: 092 완료 후

### 264. [메모리 연결 — 이벤트 간 인과관계]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/graph/MemoryGraphBuilder.java`
- **추가**: `linkCause(String eventId, String causeEventId)`, `getCausalChain(String eventId)` — 인과관계 그래프 구축
- **상수**: `MAX_CHAIN_DEPTH = 5`
- **테스트**: `MemoryGraphBuilderTest.testCausalChain()` — A→B→C 연결 → getCausalChain(C) = [A,B,C]
- **의존**: 없음

### 265. [메모리 기반 위험 예측]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/prediction/DangerPredictor.java`
- **추가**: `predictDanger(BlockPos pos)` — 해당 위치 과거 위험 이벤트 빈도 기반 위험도 0.0-1.0
- **상수**: `DANGER_MEMORY_RADIUS = 32`
- **테스트**: `DangerPredictorTest.testDangerPrediction()` — 과거 전투 5회 → 위험도 0.8+
- **의존**: 075, 091 완료 후

### 266. [메모리 기반 자원 위치 추천]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/prediction/ResourceRecommender.java`
- **추가**: `recommendResourceLocation(String itemId)` — 과거 수집 기록 기반 최적 수집 위치 추천
- **상수**: 없음
- **테스트**: `ResourceRecommenderTest.testRecommend()` — iron 다수 수집 영역 → 해당 영역 추천
- **의존**: 095, 243 완료 후

### 267. [메모리 압축 — 오래된 이벤트 요약]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/compression/MemoryCompressor.java`
- **추가**: `compress(String type, long olderThanTick)` — 지정 시점 이전 이벤트 → 통계 요약 1개로 압축
- **상수**: `COMPRESS_AGE_TICKS = 168000` (7일)
- **테스트**: `MemoryCompressorTest.testCompress()` — 7일 전 이벤트 30개 → 요약 1개
- **의존**: 094 완료 후

### 268. [메모리 백업 — NBT 완전 직렬화]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/persistence/MemoryNbtSerializer.java`
- **추가**: `serializeAll(MemorySystem memory)` → CompoundTag, `deserializeAll(CompoundTag tag)` → MemorySystem
- **상수**: 없음
- **테스트**: `MemoryNbtSerializerTest.testFullSerialization()` — 직렬화→역직렬화 후 이벤트 수 동일
- **의존**: 144 완료 후

### 269. [메모리 통계 — 타입별 분포]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/stats/MemoryStatistics.java`
- **추가**: `getTypeDistribution()` — Map<String,Integer> 타입별 이벤트 수, `getTotalCount()` — 전체 이벤트 수
- **상수**: 없음
- **테스트**: `MemoryStatisticsTest.testDistribution()` — poi:5, combat:3 → 분포 맵 정확
- **의존**: 072 완료 후

### 270. [메모리 정리 — 중복 제거]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/cleanup/MemoryDeduplicator.java`
- **추가**: `deduplicate(String type)` — 동일 위치+동일 타입+10틱 이내 → 하나만 유지
- **상수**: `DEDUP_TIME_WINDOW = 10`, `DEDUP_DISTANCE = 1`
- **테스트**: `MemoryDeduplicatorTest.testDeduplicate()` — 같은 위치 3이벤트 → 1개만 유지
- **의존**: 없음

### 271. [메모리 학습: 패턴 인식 — 시간대별]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/learning/TemporalPatternLearner.java`
- **추가**: `learnTimePattern(String eventType)` — 특정 이벤트가 자주 발생하는 시간대 학습
- **상수**: `TIME_SLOTS = 6` (4000틱 단위)
- **테스트**: `TemporalPatternLearnerTest.testTimePattern()` — combat 이벤트 밤에 집중 → 밤 슬롯 높은 빈도
- **의존**: 090 완료 후

### 272. [메모리 학습: 패턴 인식 — 위치별]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/learning/SpatialPatternLearner.java`
- **추가**: `learnSpatialPattern(String eventType)` — 특정 이벤트가 자주 발생하는 위치 클러스터링
- **상수**: `CLUSTER_RADIUS = 32`
- **테스트**: `SpatialPatternLearnerTest.testSpatialPattern()` — iron 채굴 이벤트 → 특정 영역 클러스터
- **의존**: 089 완료 후

### 273. [메모리 학습: 행동 시퀀스 학습]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/learning/BehaviorSequenceLearner.java`
- **추가**: `learnSequence(List<String> actions)` — 자주 반복되는 행동 시퀀스 감지 (채굴→제련→건축)
- **상수**: `MIN_SEQUENCE_LENGTH = 3`, `MIN_OCCURRENCE = 3`
- **테스트**: `BehaviorSequenceLearnerTest.testSequence()` — [mine,smelt,build] 3회 → 패턴 학습
- **의존**: 264 완료 후

### 274. [메모리 학습: 위험 회피 학습]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/learning/DangerAvoidanceLearner.java`
- **추가**: `learnDangerAvoidance(BlockPos dangerPos, String dangerType)` — 위험 위치+유형 학습 → 향후 회피
- **상수**: `DANGER_MEMORY_TTL = 72000` (1시간)
- **테스트**: `DangerAvoidanceLearnerTest.testAvoidanceLearning()` — 같은 위치 creeper 3회 → 회피 학습
- **의존**: 265 완료 후

### 275. [메모리 학습: 자원 고갈 학습]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/learning/ResourceDepletionLearner.java`
- **추가**: `learnDepletion(BlockPos area, String resourceType, int remaining)` — 영역별 자원 고갈 추적
- **상수**: `DEPLETION_THRESHOLD = 0.1F`
- **테스트**: `ResourceDepletionLearnerTest.testDepletion()` — iron 90% 채굴 → "depleted" 표시
- **의존**: 266 완료 후

### 276. [메모리 예측: 다음 행동 추천]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/prediction/NextActionPredictor.java`
- **추가**: `predictNextAction(List<String> recentActions)` — 학습된 시퀀스 기반 다음 행동 추천
- **상수**: 없음
- **테스트**: `NextActionPredictorTest.testPrediction()` — [mine,smelt] → "build" 추천
- **의존**: 273 완료 후

### 277. [메모리 예측: 플레이어 요청 예측]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/prediction/PlayerRequestPredictor.java`
- **추가**: `predictRequest(String lastRequest, long timeSinceLastRequest)` — 과거 패턴 기반 다음 요청 예측
- **상수**: 없음
- **테스트**: `PlayerRequestPredictorTest.testRequestPrediction()` — "build house" 후 → "build fence" 가능성 높음
- **의존**: 273 완료 후

### 278. [메모리 예측: 자원 필요량 예측]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/prediction/ResourceNeedPredictor.java`
- **추가**: `predictResourceNeeds(int horizonTicks)` — 향후 N틱 내 필요 자원 예측
- **상수**: 없음
- **테스트**: `ResourceNeedPredictorTest.testResourcePrediction()` — 건축 예정 → oak_planks 필요 예측
- **의존**: 087, 276 완료 후

### 279. [메모리 인덱스: 위치 기반 인덱스]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/index/SpatialMemoryIndex.java`
- **추가**: `indexByPosition(MemoryEvent event)`, `queryByArea(BlockPos center, int radius)` — 위치 기반 빠른 검색
- **상수**: `INDEX_GRID_SIZE = 16`
- **테스트**: `SpatialMemoryIndexTest.testSpatialQuery()` — 반경 32 내 이벤트 정확히 반환
- **의존**: 089 완료 후

### 280. [메모리 인덱스: 시간 기반 인덱스]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/index/TemporalMemoryIndex.java`
- **추가**: `indexByTime(MemoryEvent event)`, `queryByTimeRange(long startTick, long endTick)` — 시간 범위 검색
- **상수**: 없음
- **테스트**: `TemporalMemoryIndexTest.testTemporalQuery()` — 시간 범위 내 이벤트만 반환
- **의존**: 090 완료 후

### 281. [메모리 인덱스: 중요도 기반 정렬]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/index/ImportanceRanker.java`
- **추가**: `rankByImportance(List<MemoryEvent> events)` — 중요도 높은 순 정렬
- **상수**: 없음
- **테스트**: `ImportanceRankerTest.testRanking()` — importance 0.9 > 0.5 > 0.1 순서
- **의존**: 263 완료 후

### 282. [메모리 관리: 용량 제한 정책]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/management/MemoryCapacityManager.java`
- **추가**: `enforceCapacity(int maxEvents)` — 최대 이벤트 수 초과 시 중요도 낮은 순 삭제
- **상수**: `MAX_MEMORY_EVENTS = 1000`
- **테스트**: `MemoryCapacityManagerTest.testCapacity()` — 1050개 → 1000개 (낮은 중요도 50개 삭제)
- **의존**: 281 완료 후

### 283. [메모리 관리: 타입별 용량 할당]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/management/TypeCapacityAllocator.java`
- **추가**: `allocateCapacity(Map<String,Integer> typeQuotas)` — 타입별 최대 이벤트 수 할당
- **상수**: `DEFAULT_QUOTA = {poi:200, combat:100, gather:200, build:200, explore:300}`
- **테스트**: `TypeCapacityAllocatorTest.testAllocation()` — combat 150개 → 100개로 축소
- **의존**: 282 완료 후

### 284. [메모리 관리: 자동 정리 스케줄]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/management/MemoryCleanupScheduler.java`
- **추가**: `scheduleCleanup(int intervalTicks)`, `runCleanup()` — 주기적 중복제거+압축+용량관리
- **상수**: `CLEANUP_INTERVAL = 24000` (하루)
- **테스트**: `MemoryCleanupSchedulerTest.testSchedule()` — 24000틱 경과 → cleanup 실행
- **의존**: 267, 270, 282 완료 후

### 285. [메모리 관리: 메모리 상태 진단]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/management/MemoryHealthChecker.java`
- **추가**: `checkHealth()` — 총 이벤트 수, 타입별 분포, 평균 중요도, 오래된 이벤트 비율 진단
- **상수**: `STALE_EVENT_THRESHOLD = 168000`
- **테스트**: `MemoryHealthCheckerTest.testHealth()` — 건강 → "memory:health:good", 비정상 → "memory:health:needs_cleanup"
- **의존**: 269 완료 후

### 286. [메모리 공유: 다른 AI와 메모리 교환]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/sharing/MemoryExchanger.java`
- **추가**: `exportSharedMemory(String targetAgentId)`, `importSharedMemory(CompoundTag data)` — AI 간 메모리 교환
- **상수**: `MAX_SHARED_EVENTS = 50`
- **테스트**: `MemoryExchangerTest.testExchange()` — 내보내기 50개 → 가져오기 50개 일치
- **의존**: 268 완료 후

### 287. [메모리 공유: POI 공유]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/sharing/PoiSharer.java`
- **추가**: `sharePois(List<PointOfInterestMemory> pois)`, `receivePois(List<PointOfInterestMemory> pois)` — POI 정보 공유
- **상수**: 없음
- **테스트**: `PoiSharerTest.testPoiSharing()` — 공유 3개 → 수신 3개, 중복 제거 확인
- **의존**: 286 완료 후

### 288. [메모리 감정: 이벤트별 감정 태그]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/emotion/EmotionTagger.java`
- **추가**: `tagEmotion(MemoryEvent event)` — 이벤트 유형 기반 감정 태그 (danger→fear, success→joy, loss→sadness)
- **상수**: `EMOTION_MAP` (danger→fear, build_complete→joy, item_lost→sadness)
- **테스트**: `EmotionTaggerTest.testEmotionTag()` — 건축 완료 → joy, 아이템 분실 → sadness
- **의존**: 261 완료 후

### 289. [메모리 감정: 감정 상태 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/emotion/EmotionStateTracker.java`
- **추가**: `updateEmotion(String emotion, float intensity)`, `getCurrentMood()` — 감정 상태 누적 + 현재 기분
- **상수**: `EMOTION_DECAY_RATE = 0.95F`
- **테스트**: `EmotionStateTrackerTest.testEmotionState()` — joy 3회 → 기분 positive, fear 5회 → 기분 negative
- **의존**: 288 완료 후

### 290. [메모리 감정: 감정 기반 행동 변화]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/emotion/EmotionBehaviorModifier.java`
- **추가**: `modifyBehavior(String currentMood)` — 기분별 행동 조정 (positive→적극적, negative→방어적)
- **상수**: 없음
- **테스트**: `EmotionBehaviorModifierTest.testBehaviorMod()` — positive → "aggressive_gather", negative → "defensive_mode"
- **의존**: 289 완료 후

### 291. [메모리 관계: 플레이어 친밀도]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/social/PlayerRelationship.java`
- **추가**: `updateRelationship(String playerUuid, float delta)`, `getRelationship(String playerUuid)` — 상호작용 기반 친밀도 0.0-1.0
- **상수**: `RELATIONSHIP_DECAY = 0.001F`
- **테스트**: `PlayerRelationshipTest.testRelationship()` — 선물 → +0.1, 공격 → -0.3
- **의존**: 219 완료 후

### 292. [메모리 관계: 신뢰도 기반 행동]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/social/TrustBasedBehavior.java`
- **추가**: `decideTrustAction(String playerUuid, String requestType)` — 신뢰도별 요청 수락 여부
- **상수**: `TRUST_THRESHOLD_LOW = 0.3F`, `TRUST_THRESHOLD_HIGH = 0.7F`
- **테스트**: `TrustBasedBehaviorTest.testTrustAction()` — 신뢰 0.8 → 모든 요청 수락, 0.2 → 위험한 요청 거부
- **의존**: 291 완료 후

### 293. [메모리 내러티브: 일기 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/narrative/DiaryGenerator.java`
- **추가**: `generateDailyDiary(long dayStart, long dayEnd)` — 하루 이벤트 요약 → status code 형태 일기
- **상수**: 없음
- **테스트**: `DiaryGeneratorTest.testDiary()` — 건축+채굴+전투 이벤트 → 요약 포함
- **의존**: 090, 269 완료 후

### 294. [메모리 내러티브: 업적 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/narrative/AchievementTracker.java`
- **추가**: `checkAchievements()` — 누적 기록 기반 업적 달성 감지 (첫 집, 100번째 채굴, 1000블록 탐험)
- **상수**: `ACHIEVEMENTS = {"first_house", "100_ores", "1000_blocks_explored"}`
- **테스트**: `AchievementTrackerTest.testAchievements()` — 첫 건축 완료 → "first_house" 달성
- **의존**: 198, 293 완료 후

### 295. [메모리 내러티브: 모험 요약]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/narrative/AdventureSummarizer.java`
- **추가**: `summarizeAdventure(int lastNDays)` — 최근 N일 모험 하이라이트 (최고 발견, 최대 위험, 최대 건축)
- **상수**: 없음
- **테스트**: `AdventureSummarizerTest.testSummary()` — 3일 요약 → 하이라이트 3개 이상
- **의존**: 293 완료 후

### 296. [메모리 쿼리: 복합 조건 검색]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/query/MemoryQueryBuilder.java`
- **추가**: `query().type("poi").tag("danger").after(tick).limit(10).execute()` — 빌더 패턴 복합 검색
- **상수**: 없음
- **테스트**: `MemoryQueryBuilderTest.testComplexQuery()` — type+tag+시간 조건 → 정확한 결과
- **의존**: 261, 262, 280 완료 후

### 297. [메모리 쿼리: 근처 이벤트 검색]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/query/NearbyEventFinder.java`
- **추가**: `findNearby(BlockPos center, int radius, String type)` — 위치+반경+타입 기반 이벤트 검색
- **상수**: 없음
- **테스트**: `NearbyEventFinderTest.testNearbySearch()` — 반경 16 내 poi 이벤트만 반환
- **의존**: 279 완료 후

### 298. [메모리 마이그레이션: 버전 업그레이드]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/migration/MemoryMigrator.java`
- **추가**: `migrate(CompoundTag oldData, int fromVersion, int toVersion)` — 이전 버전 메모리 → 새 버전 마이그레이션
- **상수**: `CURRENT_MEMORY_VERSION = 2`
- **테스트**: `MemoryMigratorTest.testMigration()` — v1 → v2 마이그레이션 후 데이터 무결성
- **의존**: 268 완료 후

### 299. [메모리 디버그: 메모리 덤프]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/debug/MemoryDumper.java`
- **추가**: `dumpMemory(MemorySystem memory)` — 전체 메모리 상태 → 가독성 좋은 문자열 출력
- **상수**: 없음
- **테스트**: `MemoryDumperTest.testDump()` — 이벤트 10개 → 덤프 문자열 10라인 이상
- **의존**: 269 완료 후

### 300. [메모리 총괄 보고 — 전체 시스템 상태]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/report/MemoryGrandReport.java`
- **추가**: `generateGrandReport()` — 전체 메모리: 이벤트 수, 타입 분포, 건강 상태, 업적, 감정 상태 종합
- **상수**: 없음
- **테스트**: `MemoryGrandReportTest.testGrandReport()` — 종합 보고서 필드 5개 이상 존재
- **의존**: 269, 285, 289, 294 완료 후

---

## H. 환경 적응 (301-320)

### 301. [바이옴 감지 → 행동 변화]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/biome/BiomeBehaviorAdapter.java`
- **추가**: `adaptToBiome(String biomeId)` — 바이옴별 행동 정책 반환 (이동속도/수집우선/건축재료/위험요소)
- **상수**: `BIOME_POLICIES` 맵
- **테스트**: `BiomeBehaviorAdapterTest.testBiomeAdaptation()` — desert → 물 탐색 우선, forest → 나무 수집 우선
- **의존**: 097 완료 후

### 302. [사막 → 물 탐색 우선]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/biome/DesertPolicy.java`
- **추가**: `getDesertPolicy()` — 물 탐색 최우선 + 선인장 회피 + 사암 건축 재료
- **상수**: `DESERT_WATER_PRIORITY = 1`, `DESERT_BUILD_MATERIAL = SANDSTONE`
- **테스트**: `DesertPolicyTest.testDesertPolicy()` — 수집 우선순위 1위=water_bucket
- **의존**: 301 완료 후

### 303. [정글 → 시야 제한 인식]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/biome/JunglePolicy.java`
- **추가**: `getJunglePolicy()` — 시야 제한 → 스캔 반경 축소 + 대나무/코코아 수집 + 오셀롯 주의
- **상수**: `JUNGLE_SCAN_RADIUS_MODIFIER = 0.5F`
- **테스트**: `JunglePolicyTest.testJunglePolicy()` — 스캔 반경 기본의 50%
- **의존**: 301 완료 후

### 304. [설원 → 이동속도 감소]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/biome/SnowPolicy.java`
- **추가**: `getSnowPolicy()` — 이동속도 감소 인식 + 가죽 부츠 추천 + 화로/횃불 우선
- **상수**: `SNOW_SPEED_MODIFIER = 0.7F`
- **테스트**: `SnowPolicyTest.testSnowPolicy()` — 이동속도 70% + 화로 우선순위 높음
- **의존**: 301 완료 후

### 305. [네더 → 화염 주의]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/biome/NetherPolicy.java`
- **추가**: `getNetherPolicy()` — 화염 저항 필수 + 용암 호수 회피 + 가스트/피글린 대응
- **상수**: `NETHER_FIRE_RESISTANCE_REQUIRED = true`
- **테스트**: `NetherPolicyTest.testNetherPolicy()` — 화염저항 없음 → "env:nether:need_fire_resistance"
- **의존**: 301 완료 후

### 306. [엔드 → 엔더맨 주의]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/biome/EndPolicy.java`
- **추가**: `getEndPolicy()` — 엔더맨 시선 회피 + 낙하 주의 + 엔드 스톤 수집
- **상수**: `END_VOID_Y = 0`
- **테스트**: `EndPolicyTest.testEndPolicy()` — 엔더맨 근처 → 시선 회피 모드
- **의존**: 301 완료 후

### 307. [날씨별 행동 — 비→실내, 폭풍→대피]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/weather/WeatherBehaviorAdapter.java`
- **추가**: `adaptToWeather(String weatherType, boolean hasShelter)` — rain→실내 우선, thunder→완전 대피, clear→정상
- **상수**: 없음
- **테스트**: `WeatherBehaviorAdapterTest.testWeatherAdaptation()` — thunder+쉘터 → 대피, thunder+노쉘터 → 긴급 쉘터 건설
- **의존**: 098 완료 후

### 308. [시간대별 — 낮→야외, 밤→실내]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/time/TimeBehaviorAdapter.java`
- **추가**: `adaptToTime(long dayTick, boolean hasShelter, int hostileNearby)` — 낮→야외 활동, 밤+쉘터→실내, 밤+노쉘터→경계
- **상수**: `DUSK_TICK = 11000`, `DAWN_TICK = 500`
- **테스트**: `TimeBehaviorAdapterTest.testTimeAdaptation()` — 15000틱+쉘터 → indoor, 15000틱+노쉘터 → alert
- **의존**: 099 완료 후

### 309. [고도별 — y<0→채굴집중, y>100→낙하주의]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/altitude/AltitudeBehaviorAdapter.java`
- **추가**: `adaptToAltitude(int y)` — y<0→채굴 안전 강화+용암 주의, 0-100→정상, y>100→낙하 주의+느린 이동
- **상수**: `UNDERGROUND_Y = 0`, `HIGH_ALTITUDE_Y = 100`, `EXTREME_Y = 200`
- **테스트**: `AltitudeBehaviorAdapterTest.testAltitudeAdaptation()` — y=-30 → 채굴 모드, y=150 → 낙하 주의
- **의존**: 100 완료 후

### 310. [물속 행동 — 숨참기 시간 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/environment/UnderwaterBehavior.java`
- **추가**: `trackBreathing(int airBubbles, boolean hasRespiration)` — 공기 방울 추적 + 수면 이동 타이밍 계산
- **상수**: `MAX_AIR_BUBBLES = 15`, `SURFACE_THRESHOLD = 5`
- **테스트**: `UnderwaterBehaviorTest.testBreathing()` — 공기 5 → 수면 이동, 공기 10 → 계속 활동
- **의존**: 163 완료 후

### 311. [환경 세분화: 동굴 내부 행동]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/environment/CaveBehavior.java`
- **추가**: `adaptToCave(int lightLevel, int caveSize)` — 어둠+좁은공간 → 횃불 우선 + 조심 이동
- **상수**: `CAVE_DARK_THRESHOLD = 4`, `CAVE_SMALL_THRESHOLD = 50`
- **테스트**: `CaveBehaviorTest.testCaveAdaptation()` — 어두움+좁음 → cautious 모드
- **의존**: 169 완료 후

### 312. [환경 세분화: 해저 신전 탐험]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/environment/OceanMonumentBehavior.java`
- **추가**: `adaptToMonument(boolean hasWaterBreathing, boolean hasDepthStrider)` — 수중 호흡+깊이 걸음 필수 확인
- **상수**: 없음
- **테스트**: `OceanMonumentBehaviorTest.testMonumentAdaptation()` — 수중호흡 없음 → "env:monument:need_water_breathing"
- **의존**: 310 완료 후

### 313. [환경 세분화: 네더 요새 탐험]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/environment/NetherFortressBehavior.java`
- **추가**: `adaptToFortress(boolean hasFireResistance)` — 블레이즈/위더스켈레톤 대응 + 전투 준비
- **상수**: `BLAZE_ENGAGE_DISTANCE = 12`
- **테스트**: `NetherFortressBehaviorTest.testFortressAdaptation()` — 화염저항+무기 → 진행, 미보유 → 회피
- **의존**: 305 완료 후

### 314. [환경 세분화: 엔드 시티 탐험]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/environment/EndCityBehavior.java`
- **추가**: `adaptToEndCity(boolean hasElytra)` — 셜커 대응 + 높은 구조물 낙하 주의 + 엘리트라 활용
- **상수**: `SHULKER_SCAN_RADIUS = 16`
- **테스트**: `EndCityBehaviorTest.testEndCityAdaptation()` — 셜커 감지 → 방패 사용
- **의존**: 306 완료 후

### 315. [환경 세분화: 버섯 섬 행동]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/environment/MushroomIslandBehavior.java`
- **추가**: `adaptToMushroomIsland()` — 적대 몹 없음 인식 + 뿌리곰팡이/버섯 수집 우선
- **상수**: `MUSHROOM_ITEMS = {"red_mushroom", "brown_mushroom", "mycelium"}`
- **테스트**: `MushroomIslandBehaviorTest.testMushroomAdaptation()` — 적 스캔 스킵 + 버섯 수집
- **의존**: 301 완료 후

### 316. [환경 세분화: 바다 행동]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/environment/OceanBehavior.java`
- **추가**: `adaptToOcean(boolean hasBoat, int depth)` — 보트 이동 + 수중 구조물 스캔 + 익사자 주의
- **상수**: `OCEAN_SCAN_DEPTH = 30`
- **테스트**: `OceanBehaviorTest.testOceanAdaptation()` — 보트 있음 → 수면이동, 없음 → 수영+주의
- **의존**: 310 완료 후

### 317. [환경 세분화: 늪지대 행동]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/environment/SwampBehavior.java`
- **추가**: `adaptToSwamp()` — 슬라임 감지 + 수련잎 경로 + 점토 수집
- **상수**: `SWAMP_ITEMS = {"lily_pad", "clay_ball", "slime_ball"}`
- **테스트**: `SwampBehaviorTest.testSwampAdaptation()` — 슬라임 감지 → 주의 + clay 수집
- **의존**: 301 완료 후

### 318. [환경 세분화: 산악 행동]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/environment/MountainBehavior.java`
- **추가**: `adaptToMountain(int altitude)` — 낙하 주의 강화 + 에메랄드 채굴 + 염소 회피
- **상수**: `MOUNTAIN_EMERALD_Y = 232`
- **테스트**: `MountainBehaviorTest.testMountainAdaptation()` — 고도 200+ → 낙하 최대 주의
- **의존**: 154, 309 완료 후

### 319. [환경 세분화: 깊은 어둠 행동]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/environment/DeepDarkBehavior.java`
- **추가**: `adaptToDeepDark(boolean hasSilkTouch)` — 스컬크 센서/슈리커 감지 → 조용한 이동 + 워든 회피
- **상수**: `SCULK_SHRIEKER_RADIUS = 8`, `WARDEN_FLEE_DISTANCE = 24`
- **테스트**: `DeepDarkBehaviorTest.testDeepDarkAdaptation()` — 슈리커 근처 → 조용한 이동, 워든 감지 → 즉시 도주
- **의존**: 205, 311 완료 후

### 320. [환경 총괄 — 복합 환경 적응 엔진]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/environment/EnvironmentAdaptationEngine.java`
- **추가**: `adapt(String biome, String weather, long dayTick, int altitude, int lightLevel)` — 모든 환경 변수 종합 → 최종 행동 정책
- **상수**: 없음
- **테스트**: `EnvironmentAdaptationEngineTest.testComprehensiveAdaptation()` — 네더+낮+고도15 → 네더 정책+채굴 모드
- **의존**: 301, 307, 308, 309, 310 완료 후

---

## 체크리스트

- [x] 001. FORT 템플릿 15x8x15
- [x] 002. 건축 방향 자동 판단
- [x] 003. 지형 스캔 장애물 감지
- [x] 004. 지형 평탄화
- [x] 005. 건축 재료 보유량 체크
- [x] 006. 부족 재료 status code
- [x] 007. 재료 fallback
- [x] 008. 건축 진행률 10% 단위 보고
- [x] 009. 건축 중단 pausedBuildState 저장
- [x] 010. 건축 재개 pausedBuildState 복구
- [x] 011. Torch 자동 설치
- [x] 012. 건축 완료 POI shelter 등록
- [x] 013. 건축 완료 완성도 점수
- [x] 014. 점수 80 미만 수리 태스크
- [x] 015. 내부 가구 침대
- [x] 016. 내부 가구 상자
- [x] 017. 내부 가구 화로
- [x] 018. 2층 건물 중간 바닥 계단
- [x] 019. 지하실
- [x] 020. 발코니
- [x] 021. 건물 확장
- [x] 022. 건물 해체
- [x] 023. 건물 스타일 학습
- [x] 024. 건물 카탈로그
- [x] 025. 건물 주변 울타리
- [x] 026. 건물 주변 정원
- [x] 027. 건물 외부 조명
- [x] 028. 재료 절약
- [x] 029. 건축 실패 원인 세분화
- [x] 030. 건물 크기 파라미터
- [x] 031. 건물 복제
- [x] 032. 건물 미러링
- [x] 033. 건물 회전
- [x] 034. 건축 중 적 감지
- [x] 035. 건축 완료 축하
- [x] 036. 광맥 추적
- [x] 037. branch mining 패턴
- [x] 038. strip mining 패턴
- [x] 039. 도구 내구도 추적
- [x] 040. 도구 교체 시점 알림
- [x] 041. 광석별 최적 y레벨
- [x] 042. 채굴 안전 용암
- [x] 043. 채굴 안전 물
- [x] 044. 채굴 안전 gravel
- [x] 045. 채굴 경로 기억
- [x] 046. 수직 갱도
- [x] 047. 채굴 효율 통계
- [x] 048. 광석 우선순위
- [x] 049. 채굴 중 몹 감지
- [x] 050. 인벤토리 꽉 찰 때
- [x] 051. 채굴 후 쓸모없는 블록 버리기
- [x] 052. 폐광 탐색
- [x] 053. 보물 상자 탐지
- [x] 054. 희귀 광석 발견 알림
- [x] 055. 채굴 깊이 자동 결정
- [x] 056. 채굴 계획 수립
- [x] 057. 네더 채굴 적응
- [x] 058. 엔드 채굴 적응
- [x] 059. 채굴 중 동굴 POI 등록
- [x] 060. 채굴 도구 자동 선택
- [x] 061. VeinTracker 완성
- [x] 062. 연속 채굴 모드
- [x] 063. 채굴 영역 마킹
- [x] 064. 채굴 완료 보고
- [x] 065. 채굴 경험치 기록
- [x] 066. 아이템 가치 점수
- [x] 067. 가치 기반 수집 우선순위
- [x] 068. 수집 반경 동적 조정
- [x] 069. 수집 경로 최적화
- [x] 070. 이미 충분한 아이템 스킵
- [x] 071. 수집 후 자동 분류 태그
- [x] 072. MemorySystem 타입별 검색
- [x] 073. POI 자동 만료
- [x] 074. POI 신뢰도
- [x] 075. 수집 실패 패턴 기억
- [x] 076. 드랍 아이템 긴급도
- [x] 077. 물속 아이템 수집 회피
- [x] 078. 수집량 목표 달성 자동 종료
- [x] 079. findRecentEvents 메서드
- [x] 080. 중요 아이템 분실 감지
- [x] 081. 수집 통계 요약
- [x] 082. 인벤토리 자동 분류
- [x] 083. 쓸모없는 아이템 버리기 정책
- [x] 084. 도구 자동 교체
- [x] 085. 자동 제련 루틴
- [x] 086. 제련 완료 알림/회수
- [x] 087. 자원 예측
- [x] 088. 장비 업그레이드 감지
- [x] 089. 공간 기억 3D 맵
- [x] 090. 시간 기억 타임라인
- [x] 091. 연관 기억
- [x] 092. 망각 곡선
- [x] 093. 중요 기억 고정
- [x] 094. 기억 요약 압축
- [x] 095. 기억 기반 예측
- [x] 096. 기억 시각화 API
- [x] 097. 환경 적응 바이옴 감지
- [x] 098. 환경 적응 날씨
- [x] 099. 환경 적응 시간대
- [x] 100. 환경 적응 고도
- [x] 101. 건물 내부 조명 계획
- [x] 102. 건물 2층 계단 자동 배치
- [x] 103. 지하실 파기
- [x] 104. 발코니 2층 외부 돌출
- [x] 105. 정원 건물 외부 꽃/잔디
- [x] 106. 건물 주변 길 만들기
- [x] 107. 건물 연결 통로
- [x] 108. 건물 방어 성벽
- [x] 109. 건물 방어 관측탑
- [x] 110. 건축 중 적 감지 일시정지
- [x] 111. 건축 속도 조절
- [x] 112. 건물 복제 이전 구조 재현
- [x] 113. 건물 미러링 좌우 반전
- [x] 114. 건물 회전 90도 단위
- [x] 115. 건물 스케일 조정
- [x] 116. 다양한 문 종류
- [x] 117. 다양한 창문 배치 패턴
- [x] 118. 지붕 스타일 3가지
- [x] 119. 굴뚝
- [x] 120. 건축 완료 축하 행동
- [x] 121. 건축 큐 다중 건물
- [x] 122. 건축 우선순위 큐
- [x] 123. 건축 자동 스케줄링
- [x] 124. 리모델링 벽 재료 교체
- [x] 125. 리모델링 바닥 재료 교체
- [x] 126. 리모델링 지붕 스타일 변경
- [x] 127. 마을 계획 건물 배치도
- [x] 128. 마을 도로 네트워크
- [x] 129. 마을 공용 시설 우물
- [x] 130. 마을 공용 시설 농장
- [x] 131. 건축 블루프린트 내보내기
- [x] 132. 건축 블루프린트 가져오기
- [x] 133. 건축 자재 자동 조달
- [x] 134. 건축 시뮬레이션 충돌 감지
- [x] 135. 건축 되돌리기 undo
- [x] 136. 건축 템플릿 HOUSE
- [x] 137. 건축 템플릿 TOWER
- [x] 138. 건축 템플릿 BARN
- [x] 139. 건축 템플릿 WORKSHOP
- [x] 140. 건축 스타일 중세풍
- [x] 141. 건축 스타일 현대풍
- [x] 142. 건축 스타일 나무 오두막풍
- [x] 143. 건축 자동 수리
- [x] 144. 건축 진행 상태 NBT 직렬화
- [x] 145. 건축 멀티플레이어 소유자 태깅
- [x] 146. 건축 비용 추정
- [x] 147. 건축 진행 로그
- [x] 148. 건물 조명 레벨 검증
- [x] 149. 건축 성능 프로파일링
- [x] 150. 건축 AI 추천
- [x] 151. 채굴 중 경험치 오브 수집
- [x] 152. 채굴 중 상자 내용물 스캔
- [x] 153. 다이아몬드 전용 채굴 모드
- [x] 154. 에메랄드 전용 모드
- [x] 155. 네더라이트 채굴
- [x] 156. 채굴 후 광석 밀도 리포트
- [x] 157. 채굴 영역 확장 판단
- [x] 158. 채굴 도중 동굴 몹 대응
- [x] 159. 채굴 후 갱도 조명 설치
- [x] 160. 채굴 경로 최적화
- [x] 161. 채굴 효율 리더보드
- [x] 162. 채굴 자동 보고
- [x] 163. 채굴 중 물 잠김 탈출
- [x] 164. 채굴 중 용암 조약돌 생성
- [x] 165. 채굴 도구 자동 제작
- [x] 166. 채굴 전략 목표 광석 자동 선택
- [x] 167. 채굴 전략 시간 제한 모드
- [x] 168. 채굴 전략 다중 광석 동시 추적
- [x] 169. 채굴 환경 어두운 동굴
- [x] 170. 채굴 환경 협소 공간
- [x] 171. 채굴 환경 낙하 위험
- [x] 172. 채굴 특수 네더 석영
- [x] 173. 채굴 특수 글로우스톤
- [x] 174. 채굴 특수 아메시스트
- [x] 175. 채굴 특수 구리 산화 관리
- [x] 176. 채굴 자동화 반복 루프
- [x] 177. 채굴 자동화 광맥 완전 채굴
- [x] 178. 채굴 자동화 청크 단위 탐사
- [x] 179. 채굴 자동화 갱도 교차점
- [x] 180. 채굴 자동화 수직 갱도 환기구
- [x] 181. 채굴 안전 산소 레벨
- [x] 182. 채굴 안전 TNT 감지
- [x] 183. 채굴 안전 스폰러 감지
- [x] 184. 채굴 보상 희귀 발견 기록
- [x] 185. 채굴 보상 광석 가치 총합
- [x] 186. 채굴 도구 인챈트 감지
- [x] 187. 채굴 도구 Fortune 활용
- [x] 188. 채굴 도구 Silk Touch 활용
- [x] 189. 채굴 지도 탐사 범위
- [x] 190. 채굴 지도 광석 히트맵
- [x] 191. 채굴 전략 나선형
- [x] 192. 채굴 전략 격자형
- [x] 193. 채굴 전략 계단식 최적화
- [x] 194. 채굴 환경 수중 채굴
- [x] 195. 채굴 환경 고온 지역
- [x] 196. 채굴 환경 낙석 대응
- [x] 197. 채굴 통계 세션별 효율
- [x] 198. 채굴 통계 누적 채굴량
- [x] 199. 채굴 통계 시간당 수익률
- [x] 200. 채굴 마일스톤 달성
- [x] 201. 채굴 자동화 야간 자동 채굴
- [x] 202. 채굴 자동화 목표 달성 종료
- [x] 203. 채굴 자동화 도구 파손 전 복귀
- [x] 204. 채굴 자동화 인벤토리 압축
- [x] 205. 채굴 특수 스컬크 센서
- [x] 206. 채굴 특수 드립스톤 동굴
- [x] 207. 채굴 특수 루시 동굴
- [x] 208. 채굴 특수 심층암
- [x] 209. 채굴 특수 현무암 삼각주
- [x] 210. 채굴 총괄 보고
- [x] 211. 수집 목표 자동 설정
- [x] 212. 수집 중 위험 회피
- [x] 213. 수집 후 상자 자동 정리
- [x] 214. 수집 경쟁 인식
- [x] 215. 수집 제한 특정 아이템
- [x] 216. 수집 보고서
- [x] 217. 드랍 아이템 소멸 전 긴급 수집
- [x] 218. 아이템 교환 플레이어 전달
- [x] 219. 아이템 선물
- [x] 220. 아이템 보관 전략
- [x] 221. 수집 자동화 주기적 루프
- [x] 222. 수집 자동화 농작물 수확
- [x] 223. 수집 자동화 나무 벌목
- [x] 224. 수집 자동화 동물 드롭
- [x] 225. 수집 자동화 몹 드롭
- [x] 226. 아이템 관리 스택 최적화
- [x] 227. 아이템 관리 호퍼 자동 연결
- [x] 228. 아이템 관리 상자 라벨링
- [x] 229. 아이템 관리 자동 쓰레기통
- [x] 230. 아이템 관리 엔더 상자
- [x] 231. 인벤토리 핫바 자동 배치
- [x] 232. 인벤토리 음식 자동 보충
- [x] 233. 인벤토리 갑옷 자동 장착
- [x] 234. 인벤토리 방패 자동 장착
- [x] 235. 인벤토리 도구 등급별 정리
- [x] 236. 수집 경로 A* 탐색
- [x] 237. 수집 경로 위험 지역 회피
- [x] 238. 수집 경로 수직 이동 최적화
- [x] 239. 수집 필터 바이옴별
- [x] 240. 수집 필터 시간대별
- [x] 241. 수집 통계 효율 그래프
- [x] 242. 수집 통계 아이템별 빈도
- [x] 243. 수집 통계 영역별 밀도
- [x] 244. 수집 안전 절벽 근처
- [x] 245. 수집 안전 선인장/마그마블록
- [x] 246. 수집 안전 엔더맨 시선
- [x] 247. 수집 자동화 낚시
- [x] 248. 수집 자동화 꿀 수확
- [x] 249. 수집 자동화 켈프/해초
- [x] 250. 수집 자동화 선인장 농장
- [x] 251. 수집 자동화 사탕수수
- [x] 252. 아이템 관리 수리 가능 감지
- [x] 253. 아이템 관리 중복 도구 정리
- [x] 254. 아이템 관리 제작 재료 계산
- [x] 255. 아이템 관리 자동 제작 큐
- [x] 256. 인벤토리 무게 기반 우선순위
- [x] 257. 인벤토리 활동별 로드아웃
- [x] 258. 인벤토리 비상 키트
- [x] 259. 수집 이벤트 아이템 발견 로그
- [x] 260. 수집 총괄 보고
- [x] 261. 메모리 이벤트 태깅
- [x] 262. 메모리 검색 API
- [x] 263. 메모리 중요도 자동 재계산
- [x] 264. 메모리 연결 인과관계
- [x] 265. 메모리 기반 위험 예측
- [x] 266. 메모리 기반 자원 위치 추천
- [x] 267. 메모리 압축
- [x] 268. 메모리 백업 NBT 직렬화
- [x] 269. 메모리 통계
- [x] 270. 메모리 정리 중복 제거
- [x] 271. 메모리 학습 시간대 패턴
- [x] 272. 메모리 학습 위치 패턴
- [x] 273. 메모리 학습 행동 시퀀스
- [x] 274. 메모리 학습 위험 회피
- [x] 275. 메모리 학습 자원 고갈
- [x] 276. 메모리 예측 다음 행동
- [x] 277. 메모리 예측 플레이어 요청
- [x] 278. 메모리 예측 자원 필요량
- [x] 279. 메모리 인덱스 위치 기반
- [x] 280. 메모리 인덱스 시간 기반
- [x] 281. 메모리 인덱스 중요도 정렬
- [x] 282. 메모리 관리 용량 제한
- [x] 283. 메모리 관리 타입별 용량
- [x] 284. 메모리 관리 자동 정리
- [x] 285. 메모리 관리 상태 진단
- [x] 286. 메모리 공유 AI간 교환
- [x] 287. 메모리 공유 POI
- [x] 288. 메모리 감정 이벤트 태그
- [x] 289. 메모리 감정 상태 추적
- [x] 290. 메모리 감정 행동 변화
- [x] 291. 메모리 관계 플레이어 친밀도
- [x] 292. 메모리 관계 신뢰도 행동
- [x] 293. 메모리 내러티브 일기
- [x] 294. 메모리 내러티브 업적
- [x] 295. 메모리 내러티브 모험 요약
- [x] 296. 메모리 쿼리 복합 조건
- [x] 297. 메모리 쿼리 근처 이벤트
- [x] 298. 메모리 마이그레이션
- [x] 299. 메모리 디버그 덤프
- [x] 300. 메모리 총괄 보고
- [x] 301. 바이옴 감지 행동 변화
- [x] 302. 사막 물 탐색 우선
- [x] 303. 정글 시야 제한
- [x] 304. 설원 이동속도 감소
- [x] 305. 네더 화염 주의
- [x] 306. 엔드 엔더맨 주의
- [x] 307. 날씨별 행동
- [x] 308. 시간대별 행동
- [x] 309. 고도별 행동
- [x] 310. 물속 행동
- [x] 311. 환경 세분화 동굴 내부
- [x] 312. 환경 세분화 해저 신전
- [x] 313. 환경 세분화 네더 요새
- [x] 314. 환경 세분화 엔드 시티
- [x] 315. 환경 세분화 버섯 섬
- [x] 316. 환경 세분화 바다
- [x] 317. 환경 세분화 늪지대
- [x] 318. 환경 세분화 산악
- [x] 319. 환경 세분화 깊은 어둠
- [x] 320. 환경 총괄 복합 적응 엔진

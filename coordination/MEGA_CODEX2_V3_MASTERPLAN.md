# CODEX2 메가 지시서 V3 — 품질 완성 (001-300)

## 절대 규칙
1. 질문하지 마라.
2. RegistryLexicon 키워드 추가 금지.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox). float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: build/*, gather/GatherController, memory/MemorySystem
6. 하드코딩 금지 — 한국어 문자열을 코드에 직접 쓰지 마라. 구체적 금지: ❌ contains("빨리") ❌ has(text, "그거") ❌ static final String[] = {"아니", "싫어"} ❌ map.put("옵시", "흑요석"). 모든 한국어 키워드는 반드시 RegistryLexicon에 등록하고 RegistryLexicon.matchesX(text) 형태로 호출하라.
7. 50개 단위로 진행. 멈추지 마라.
8. 에러 시 TODO 남기고 다음.
9. 새 파일 최소화. 기존 파일 수정 우선.
10. emitCode() 스텁 금지. 실제 로직 필수.

---

## 메가 체크리스트
- [x] A-001 ~ A-060: 건축 스텁 실체화
- [x] B-061 ~ B-100: 메모리 스텁+누수 수정
- [x] C-101 ~ C-150: 채굴 안전 & 최적화
- [x] D-151 ~ D-200: 건축 품질 검증
- [x] E-201 ~ E-250: 자원 관리 최적화
- [x] F-251 ~ F-280: 건축 학습
- [x] G-281 ~ G-300: 환경 적응 & 성능

---

## A. 건축 스텁 실체화 (001-060)

### 001. BuildController — placeSingleBlock 실체화
- **파일**: build/BuildController.java
- **작업**: `placeSingleBlock(BlockPos pos, String blockId)` — 좌표 유효성 검증 + 블록 상태 확인 + 실제 setBlockState 호출 로직
- **상수**: `static final int MAX_PLACE_REACH = 5`
- **의존**: 없음

### 002. BuildController — startBuild 시퀀스 실체화
- **파일**: build/BuildController.java
- **작업**: `startBuild(BuildIntent intent)` — 자재 확인 → 지형 검사 → 기초 배치 → 상태 BUILDING 전이 순서 완성
- **상수**: `static final int BUILD_TICK_BUDGET = 3`
- **의존**: 001

### 003. BuildController — resumeBuild 중단 복원
- **파일**: build/BuildController.java
- **작업**: `resumeBuild()` — BuildState에서 마지막 배치 인덱스 로드 → 남은 블록 큐 재생성 → 빌드 재개
- **상수**: `static final int RESUME_SCAN_RADIUS = 16`
- **의존**: 002

### 004. BuildController — cancelBuild 정리
- **파일**: build/BuildController.java
- **작업**: `cancelBuild()` — 현재 큐 클리어 + 상태 IDLE 전이 + 배치된 블록 목록 BuildLog에 기록
- **상수**: 없음
- **의존**: 002

### 005. BuildIntent — validate 실체화
- **파일**: build/BuildIntent.java
- **작업**: `validate()` — structureType != null, targetPos 범위 체크, materialPalette 존재 여부 검증. boolean 반환
- **상수**: `static final int MAX_BUILD_DISTANCE = 64`
- **의존**: 없음

### 006. BuildDecorationController — decorateInterior 실체화
- **파일**: build/BuildDecorationController.java
- **작업**: `decorateInterior(BuildingData data)` — 방 목록 순회 → FurniturePlacer 호출 → 조명 배치 → 장식 완료 상태
- **상수**: `static final int MIN_ROOM_SIZE_FOR_DECORATION = 4`
- **의존**: 없음

### 007. BuildDecorationController — decorateExterior 실체화
- **파일**: build/BuildDecorationController.java
- **작업**: `decorateExterior(BuildingData data)` — 외벽 장식 + 정원 + 경로 배치 로직
- **상수**: `static final int EXTERIOR_MARGIN = 2`
- **의존**: 006

### 008. BuildExpansionPlanner — planExpansion 실체화
- **파일**: build/BuildExpansionPlanner.java
- **작업**: `planExpansion(BuildingData existing, String expansionType)` — 기존 건물 경계 계산 → 확장 방향 결정 → 새 방 좌표 생성
- **상수**: `static final int DEFAULT_EXPANSION_SIZE = 7`, `static final double EXPANSION_OVERLAP = 1.0`
- **의존**: 없음

### 009. BuildExpansionPlanner — findBestExpansionDirection
- **파일**: build/BuildExpansionPlanner.java
- **작업**: `findBestExpansionDirection(BlockPos center, int radius)` — 4방향 스캔 → 장애물 최소 방향 선택 → Direction 반환
- **상수**: `static final int DIRECTION_SCAN_DEPTH = 10`
- **의존**: 008

### 010. BuildExpansionPlanner — validateExpansionArea
- **파일**: build/BuildExpansionPlanner.java
- **작업**: `validateExpansionArea(BlockPos start, int width, int depth)` — 지형 평탄도 + 수원 없음 + 기존 구조물 충돌 검사
- **상수**: `static final double MAX_TERRAIN_SLOPE = 3.0`
- **의존**: 008

### 011. BuildFurniturePlanner — generateFurnitureLayout 실체화
- **파일**: build/BuildFurniturePlanner.java
- **작업**: `generateFurnitureLayout(int roomWidth, int roomDepth, String roomType)` — 방 유형별 가구 목록 생성 + 배치 좌표 계산
- **상수**: `static final int MIN_FURNITURE_SPACING = 1`
- **의존**: 없음

### 012. BuildFurniturePlanner — assignFurnitureToRoom
- **파일**: build/BuildFurniturePlanner.java
- **작업**: `assignFurnitureToRoom(String roomType)` — bedroom→침대+상자, kitchen→화로+작업대 등 방 유형별 가구 세트 반환
- **상수**: `static final int MAX_ITEMS_PER_ROOM = 8`
- **의존**: 011

### 013. BuildMaterialProvisioner — checkMaterialAvailability 실체화
- **파일**: build/BuildMaterialProvisioner.java
- **작업**: `checkMaterialAvailability(Map<String,Integer> required)` — 인벤토리 스캔 → 부족분 계산 → 부족 목록 반환
- **상수**: `static final double MATERIAL_BUFFER_RATIO = 1.1`
- **의존**: 없음

### 014. BuildMaterialProvisioner — reserveMaterials
- **파일**: build/BuildMaterialProvisioner.java
- **작업**: `reserveMaterials(Map<String,Integer> needed)` — 인벤토리에서 예약 마킹 → 중복 예약 방지 → 성공 여부 반환
- **상수**: 없음
- **의존**: 013

### 015. BuildMaterialProvisioner — findSubstituteMaterial
- **파일**: build/BuildMaterialProvisioner.java
- **작업**: `findSubstituteMaterial(String originalBlock)` — 원본 블록 없을 때 대체재 매핑 테이블 검색 → 대체 블록 ID 반환
- **상수**: `static final int MAX_SUBSTITUTE_TIER_DIFF = 2`
- **의존**: 013

### 016. BuildOrientationPolicy — determineFacing 실체화
- **파일**: build/BuildOrientationPolicy.java
- **작업**: `determineFacing(BlockPos buildPos, BlockPos playerPos)` — 플레이어 방향 기준 건물 정면 결정 → Direction 반환
- **상수**: 없음
- **의존**: 없음

### 017. BuildOrientationPolicy — adjustForTerrain
- **파일**: build/BuildOrientationPolicy.java
- **작업**: `adjustForTerrain(Direction preferredFacing, BlockPos buildPos)` — 경사면일 때 정면 회전 보정 → 최종 Direction
- **상수**: `static final double TERRAIN_SLOPE_THRESHOLD = 2.0`
- **의존**: 016

### 018. BuildQualityScorer — computeOverallScore 실체화
- **파일**: build/BuildQualityScorer.java
- **작업**: `computeOverallScore(BuildingData data)` — 완성도(0.3) + 구조안전(0.2) + 미학(0.2) + 기능성(0.15) + 조명(0.15) 가중합
- **상수**: `static final double W_COMPLETENESS = 0.3`, `W_STRUCTURAL = 0.2`, `W_AESTHETIC = 0.2`, `W_FUNCTIONAL = 0.15`, `W_LIGHTING = 0.15`
- **의존**: 없음

### 019. BuildRepairGenerator — detectDamage 실체화
- **파일**: build/BuildRepairGenerator.java
- **작업**: `detectDamage(BuildingData original)` — 원본 블록맵 vs 현재 월드 비교 → 손상 블록 목록 반환
- **상수**: `static final int DAMAGE_SCAN_BATCH = 64`
- **의존**: 없음

### 020. BuildRepairGenerator — generateRepairPlan
- **파일**: build/BuildRepairGenerator.java
- **작업**: `generateRepairPlan(List<BlockPos> damaged)` — 손상 위치 → 거리순 정렬 → 수리 블록 큐 생성
- **상수**: `static final int MAX_REPAIR_BATCH = 32`
- **의존**: 019

### 021. BuildStyleChecker — evaluateStyleConsistency 실체화
- **파일**: build/BuildStyleChecker.java
- **작업**: `evaluateStyleConsistency(BuildingData data, String targetStyle)` — 재질 일치율 + 비율 적합성 → 0.0~1.0 점수
- **상수**: `static final double STYLE_MATCH_THRESHOLD = 0.7`
- **의존**: 없음

### 022. BuildStyleLearner — recordPlayerStyle 실체화
- **파일**: build/BuildStyleLearner.java
- **작업**: `recordPlayerStyle(List<String> placedBlocks)` — 블록 빈도 맵 업데이트 + 재질 선호도 프로필 갱신
- **상수**: `static final int STYLE_SAMPLE_WINDOW = 200`
- **의존**: 없음

### 023. BuildStyleLearner — suggestStyle
- **파일**: build/BuildStyleLearner.java
- **작업**: `suggestStyle()` — 축적된 선호도 → 가장 높은 빈도 스타일 반환. 데이터 부족 시 기본 스타일
- **상수**: `static final int MIN_SAMPLES_FOR_SUGGESTION = 50`
- **의존**: 022

### 024. BuildUpgradeController — planUpgrade 실체화
- **파일**: build/BuildUpgradeController.java
- **작업**: `planUpgrade(BuildingData data, String upgradeType)` — 업그레이드 유형별(방어/미학/기능) 변경 블록 목록 생성
- **상수**: `static final int UPGRADE_BLOCK_LIMIT = 128`
- **의존**: 없음

### 025. BuildUpgradeController — executeUpgrade
- **파일**: build/BuildUpgradeController.java
- **작업**: `executeUpgrade(List<BlockPos> upgradeBlocks)` — 큐 순서대로 블록 교체 실행 + 진행률 갱신
- **상수**: `static final int UPGRADE_TICK_RATE = 2`
- **의존**: 024

### 026. ProceduralHouseGenerator — generateFloorPlan 실체화
- **파일**: build/ProceduralHouseGenerator.java
- **작업**: `generateFloorPlan(int width, int depth, int floors)` — 방 분할 알고리즘(BSP) → 방 목록 + 문 위치 반환
- **상수**: `static final int MIN_ROOM_DIM = 4`, `static final int MAX_ROOM_DIM = 12`
- **의존**: 없음

### 027. ProceduralHouseGenerator — generateWalls
- **파일**: build/ProceduralHouseGenerator.java
- **작업**: `generateWalls(List<Room> rooms, String wallBlock)` — 방 경계 → 벽 블록 좌표 목록 생성. 문 위치 제외
- **상수**: `static final int WALL_HEIGHT = 4`
- **의존**: 026

### 028. ProceduralHouseGenerator — generateRoof
- **파일**: build/ProceduralHouseGenerator.java
- **작업**: `generateRoof(int width, int depth, int baseY, String roofStyle)` — 박공/평지붕 좌표 계산 → 블록 목록
- **상수**: `static final double GABLE_SLOPE = 1.0`, `static final int ROOF_OVERHANG = 1`
- **의존**: 026

### 029. TerrainScanner — scanFlatArea 실체화
- **파일**: build/TerrainScanner.java
- **작업**: `scanFlatArea(BlockPos center, int radius)` — 반경 내 최고/최저 Y 차이 계산 → 평탄도 점수 반환
- **상수**: `static final int SCAN_STEP = 2`, `static final double FLAT_THRESHOLD = 2.0`
- **의존**: 없음

### 030. TerrainScanner — findBestBuildSite
- **파일**: build/TerrainScanner.java
- **작업**: `findBestBuildSite(BlockPos origin, int searchRadius, int buildSize)` — 그리드 탐색 → 평탄+수원없음+접근성 → 최적 좌표
- **상수**: `static final int SITE_SEARCH_STEP = 4`, `static final int MAX_SITE_CANDIDATES = 8`
- **의존**: 029

### 031. StructureTemplate — loadFromData 실체화
- **파일**: build/StructureTemplate.java
- **작업**: `loadFromData(Map<String,Object> templateData)` — JSON 맵 → 블록 목록 + 크기 + 메타데이터 파싱
- **상수**: `static final int MAX_TEMPLATE_SIZE = 64`
- **의존**: 없음

### 032. StructureTemplate — getBlocksForPlacement
- **파일**: build/StructureTemplate.java
- **작업**: `getBlocksForPlacement(BlockPos origin, Direction facing)` — 원점+방향 기준 절대 좌표 변환 → 배치 목록
- **상수**: 없음
- **의존**: 031

### 033. StructurePlacement — place 실체화
- **파일**: build/StructurePlacement.java
- **작업**: `place(StructureTemplate template, BlockPos origin)` — 템플릿 블록 순회 → 하단부터 상단 순서 → 실제 배치
- **상수**: `static final int PLACEMENT_BATCH = 16`
- **의존**: 031, 032

### 034. BuildingData — computeBounds 실체화
- **파일**: build/BuildingData.java
- **작업**: `computeBounds()` — 배치 블록 목록 → minX/maxX/minY/maxY/minZ/maxZ 계산 → BoundingBox 반환
- **상수**: 없음
- **의존**: 없음

### 035. BuildingData — getRoomList
- **파일**: build/BuildingData.java
- **작업**: `getRoomList()` — 내부 공간 플러드필 → 분리된 방 목록 반환. 문으로 구분
- **상수**: `static final int MAX_ROOM_SCAN = 512`
- **의존**: 034

### 036. MaterialPalette — selectForBiome 실체화
- **파일**: build/MaterialPalette.java
- **작업**: `selectForBiome(String biomeId)` — 바이옴 ID → 벽/바닥/지붕/장식 블록 세트 반환
- **상수**: `static final String DEFAULT_WALL = "minecraft:cobblestone"`, `static final String DEFAULT_FLOOR = "minecraft:oak_planks"`
- **의존**: 없음

### 037. MaterialPalette — getAccentBlock
- **파일**: build/MaterialPalette.java
- **작업**: `getAccentBlock()` — 주재질 대비 악센트 블록 반환. 벽=돌계열 → 악센트=나무계열 등
- **상수**: `static final String DEFAULT_ACCENT = "minecraft:stripped_oak_log"`
- **의존**: 036

### 038. BlueprintExporter — exportToMap 실체화
- **파일**: build/blueprint/BlueprintExporter.java
- **작업**: `exportToMap(BuildingData data)` — 건물 데이터 → 블록ID+상대좌표 맵 직렬화
- **상수**: `static final int EXPORT_VERSION = 1`
- **의존**: 없음

### 039. BlueprintImporter — importFromMap 실체화
- **파일**: build/blueprint/BlueprintImporter.java
- **작업**: `importFromMap(Map<String,Object> data)` — 맵 역직렬화 → StructureTemplate 생성. 버전 호환성 검사
- **상수**: `static final int MIN_SUPPORTED_VERSION = 1`
- **의존**: 031

### 040. BuildCatalog (catalog/) — registerBuild 실체화
- **파일**: build/catalog/BuildCatalog.java
- **작업**: `registerBuild(String name, BuildingData data)` — 이름 중복 검사 + 카탈로그 맵 추가 + 크기 제한 적용
- **상수**: `static final int MAX_CATALOG_SIZE = 64`
- **의존**: 없음

### 041. BuildHistory — recordCompletion 실체화
- **파일**: build/catalog/BuildHistory.java
- **작업**: `recordCompletion(String buildName, long ticksElapsed, double qualityScore)` — 완성 기록 추가 + 최대 기록 수 제한
- **상수**: `static final int MAX_HISTORY_ENTRIES = 128`
- **의존**: 없음

### 042. BuildNamer — generateName 실체화
- **파일**: build/catalog/BuildNamer.java
- **작업**: `generateName(String structureType, String biomeId)` — 구조+바이옴 조합으로 고유 이름 생성 (인덱스 기반)
- **상수**: `static final int NAME_MAX_LENGTH = 32`
- **의존**: 없음

### 043. BuildTemplateLoader — loadTemplate 실체화
- **파일**: build/catalog/BuildTemplateLoader.java
- **작업**: `loadTemplate(String templateId)` — 카탈로그에서 ID 검색 → StructureTemplate 반환. 없으면 Optional.empty
- **상수**: 없음
- **의존**: 040

### 044. BuildTemplateSaver — saveTemplate 실체화
- **파일**: build/catalog/BuildTemplateSaver.java
- **작업**: `saveTemplate(String templateId, StructureTemplate template)` — 카탈로그에 직렬화 저장 + 기존 템플릿 덮어쓰기 확인
- **상수**: `static final int MAX_TEMPLATE_BLOCKS = 4096`
- **의존**: 040

### 045. BuildingCloner — cloneStructure 실체화
- **파일**: build/clone/BuildingCloner.java
- **작업**: `cloneStructure(BuildingData source, BlockPos newOrigin)` — 원본 블록 복사 + 좌표 오프셋 적용 → 새 배치 큐
- **상수**: `static final int CLONE_BATCH_SIZE = 32`
- **의존**: 없음

### 046. StructureRotator — rotate90 실체화
- **파일**: build/clone/StructureRotator.java
- **작업**: `rotate90(List<BlockPos> blocks, BlockPos center)` — 90도 회전 좌표 변환: (x,z)→(-z,x) + 중심점 보정
- **상수**: 없음
- **의존**: 없음

### 047. StructureMirror — mirrorX 실체화
- **파일**: build/clone/StructureMirror.java
- **작업**: `mirrorX(List<BlockPos> blocks, int centerX)` — X축 기준 미러링: newX = 2*centerX - oldX
- **상수**: 없음
- **의존**: 없음

### 048. StructureReplicator — replicate 실체화
- **파일**: build/clone/StructureReplicator.java
- **작업**: `replicate(BuildingData source, BlockPos target, int count, int spacing)` — count개 복제본 spacing 간격 배치
- **상수**: `static final int MAX_REPLICATE_COUNT = 8`, `static final int MIN_SPACING = 3`
- **의존**: 045

### 049. BuildingDemolisher — demolish 실체화
- **파일**: build/demolition/BuildingDemolisher.java
- **작업**: `demolish(BuildingData data)` — 상단→하단 순서 블록 제거 큐 생성 + 안전 거리 검사
- **상수**: `static final int DEMOLISH_BATCH = 16`, `static final int SAFE_DISTANCE = 5`
- **의존**: 없음

### 050. BuildingDemolisher — demolishPartial
- **파일**: build/demolition/BuildingDemolisher.java
- **작업**: `demolishPartial(BuildingData data, BlockPos from, BlockPos to)` — 영역 내 블록만 선택적 제거
- **상수**: 없음
- **의존**: 049

### 051. WallBuilder — buildWallSegment 실체화
- **파일**: build/defense/WallBuilder.java
- **작업**: `buildWallSegment(BlockPos start, BlockPos end, int height, String material)` — 시작~끝 직선 벽 블록 생성
- **상수**: `static final int DEFAULT_WALL_HEIGHT = 4`, `static final int MERLON_SPACING = 2`
- **의존**: 없음

### 052. GateBuilder — buildGate 실체화
- **파일**: build/defense/GateBuilder.java
- **작업**: `buildGate(BlockPos center, Direction facing, int width, int height)` — 게이트 프레임 + 울타리 문 배치
- **상수**: `static final int DEFAULT_GATE_WIDTH = 3`, `static final int DEFAULT_GATE_HEIGHT = 4`
- **의존**: 없음

### 053. WatchTowerBuilder — buildTower 실체화
- **파일**: build/defense/WatchTowerBuilder.java
- **작업**: `buildTower(BlockPos base, int height, String material)` — 원형 기둥 + 전망대 + 사다리 배치
- **상수**: `static final int TOWER_RADIUS = 3`, `static final int LOOKOUT_OVERHANG = 1`
- **의존**: 없음

### 054. CastleKeepBuilder — buildKeep 실체화
- **파일**: build/defense/CastleKeepBuilder.java
- **작업**: `buildKeep(BlockPos center, int size)` — 정사각 성채 본관: 벽+모서리 탑+내부 방 생성
- **상수**: `static final int MIN_KEEP_SIZE = 11`, `static final int CORNER_TOWER_HEIGHT = 8`
- **의존**: 051, 053

### 055. DefenseFeaturePlanner — planDefenses 실체화
- **파일**: build/defense/DefenseFeaturePlanner.java
- **작업**: `planDefenses(BlockPos center, int perimeter)` — 벽+탑+게이트 배치 계획 좌표 목록 생성
- **상수**: `static final int TOWER_INTERVAL = 16`, `static final int GATE_COUNT = 1`
- **의존**: 051, 052, 053

### 056. BuildDefenseHandler — handleDefenseRequest 실체화
- **파일**: build/defense/BuildDefenseHandler.java
- **작업**: `handleDefenseRequest(String defenseType, BlockPos center)` — 요청 파싱 → DefenseFeaturePlanner 호출 → 빌드 큐 등록
- **상수**: 없음
- **의존**: 055

### 057. RoofStyleBuilder — buildGableRoof 실체화
- **파일**: build/roof/RoofStyleBuilder.java
- **작업**: `buildGableRoof(BlockPos base, int width, int depth, String material)` — 삼각형 박공지붕 블록 좌표 생성
- **상수**: `static final double GABLE_PITCH = 1.0`
- **의존**: 없음

### 058. RoofStyleBuilder — buildFlatRoof
- **파일**: build/roof/RoofStyleBuilder.java
- **작업**: `buildFlatRoof(BlockPos base, int width, int depth, String material)` — 평지붕 + 난간 블록 좌표 생성
- **상수**: `static final int PARAPET_HEIGHT = 1`
- **의존**: 없음

### 059. RoofStyleGenerator — selectRoofStyle 실체화
- **파일**: build/roof/RoofStyleGenerator.java
- **작업**: `selectRoofStyle(String biomeId, String architecturalStyle)` — 바이옴+스타일 조합 → 지붕 유형 반환
- **상수**: `static final String STYLE_GABLE = "gable"`, `static final String STYLE_FLAT = "flat"`, `static final String STYLE_HIP = "hip"`
- **의존**: 없음

### 060. BuildCleanupController — cleanup 실체화
- **파일**: build/BuildCleanupController.java
- **작업**: `cleanup(BuildingData data)` — 건축 잔해(떠있는 블록, 빈 공간) 탐지 → 정리 큐 생성 + 주변 지형 복원
- **상수**: `static final int CLEANUP_RADIUS = 3`, `static final int MAX_FLOATING_BLOCKS = 16`
- **의존**: 없음

---

## B. 메모리 스텁+누수 수정 (061-100)

### 061. MemorySystem — 세션 맵 크기 제한
- **파일**: memory/MemorySystem.java
- **작업**: `enforceSessionLimit()` — 활성 세션 맵 크기 MAX_SESSIONS 초과 시 가장 오래된 세션 제거
- **상수**: `static final int MAX_SESSIONS = 16`
- **의존**: 없음

### 062. MemorySystem — 죽은 동료 세션 정리
- **파일**: memory/MemorySystem.java
- **작업**: `cleanupDeadCompanionSessions()` — 매 호출 시 entityAlive 체크 → 죽은 엔티티 세션 맵에서 제거
- **상수**: `static final int CLEANUP_INTERVAL_TICKS = 1200`
- **의존**: 061

### 063. MemoryCapacityManager — enforceCapacity 실체화
- **파일**: memory/MemoryCapacityManager.java
- **작업**: `enforceCapacity(List<MemoryEvent> memories)` — 최대 용량 초과 시 중요도 최저 이벤트 제거
- **상수**: `static final int MAX_MEMORY_EVENTS = 1024`
- **의존**: 없음

### 064. MemoryCapacityManager (management/) — allocateByType 실체화
- **파일**: memory/management/MemoryCapacityManager.java
- **작업**: `allocateByType(String eventType)` — 이벤트 유형별 할당 비율에 따른 최대 개수 반환
- **상수**: `static final double COMBAT_RATIO = 0.2`, `static final double BUILD_RATIO = 0.25`, `static final double SOCIAL_RATIO = 0.2`, `static final double EXPLORE_RATIO = 0.15`, `static final double OTHER_RATIO = 0.2`
- **의존**: 063

### 065. MemoryDecayManager — applyDecay 실체화
- **파일**: memory/MemoryDecayManager.java
- **작업**: `applyDecay(MemoryEvent event, long currentTick)` — 시간 경과 비례 중요도 감쇠: importance *= e^(-DECAY_RATE * ageTicks)
- **상수**: `static final double DECAY_RATE = 0.00001`, `static final double MIN_IMPORTANCE = 0.01`
- **의존**: 없음

### 066. MemoryDecayManager — pruneDecayed
- **파일**: memory/MemoryDecayManager.java
- **작업**: `pruneDecayed(List<MemoryEvent> memories)` — MIN_IMPORTANCE 이하 이벤트 제거 + 쿨다운 적용
- **상수**: `static final int PRUNE_COOLDOWN_TICKS = 6000`
- **의존**: 065

### 067. MemoryConsolidator — consolidate 실체화
- **파일**: memory/MemoryConsolidator.java
- **작업**: `consolidate(List<MemoryEvent> recent)` — 유사 이벤트 그룹핑 → 대표 이벤트로 병합 → 건수 감소
- **상수**: `static final double SIMILARITY_THRESHOLD = 0.8`, `static final int MIN_MERGE_GROUP = 3`
- **의존**: 없음

### 068. MemoryConflictResolver — resolve 실체화
- **파일**: memory/MemoryConflictResolver.java
- **작업**: `resolve(MemoryEvent a, MemoryEvent b)` — 동일 위치+시간 충돌 시 중요도 높은 쪽 유지, 낮은 쪽 메타 병합
- **상수**: `static final double CONFLICT_TIME_WINDOW = 200.0`
- **의존**: 없음

### 069. MemoryConfidenceScorer — score 실체화
- **파일**: memory/MemoryConfidenceScorer.java
- **작업**: `score(MemoryEvent event)` — 접근 횟수 + 나이 + 중요도 기반 신뢰도 0.0~1.0 계산
- **상수**: `static final double ACCESS_WEIGHT = 0.4`, `static final double AGE_WEIGHT = 0.3`, `static final double IMPORTANCE_WEIGHT = 0.3`
- **의존**: 없음

### 070. MemoryImportanceScorer — computeImportance 실체화
- **파일**: memory/MemoryImportanceScorer.java
- **작업**: `computeImportance(MemoryEvent event)` — 이벤트 유형 가중치 + 플레이어 관련성 + 희소성 → 종합 점수
- **상수**: `static final double COMBAT_IMPORTANCE = 0.8`, `static final double BUILD_IMPORTANCE = 0.6`, `static final double SOCIAL_IMPORTANCE = 0.7`, `static final double EXPLORE_IMPORTANCE = 0.4`
- **의존**: 없음

### 071. MemoryRelevanceScorer — scoreRelevance 실체화
- **파일**: memory/MemoryRelevanceScorer.java
- **작업**: `scoreRelevance(MemoryEvent event, String currentContext)` — 현재 컨텍스트 태그 매칭 + 시간 근접도 + 공간 근접도 합산
- **상수**: `static final double CONTEXT_MATCH_WEIGHT = 0.5`, `static final double TIME_PROXIMITY_WEIGHT = 0.25`, `static final double SPATIAL_PROXIMITY_WEIGHT = 0.25`
- **의존**: 없음

### 072. MemoryLinkGraph — addLink 실체화
- **파일**: memory/MemoryLinkGraph.java
- **작업**: `addLink(String eventIdA, String eventIdB, double strength)` — 양방향 링크 추가 + 기존 링크 강도 갱신
- **상수**: `static final int MAX_LINKS_PER_NODE = 16`, `static final double MIN_LINK_STRENGTH = 0.1`
- **의존**: 없음

### 073. MemoryLinkGraph — findRelated
- **파일**: memory/MemoryLinkGraph.java
- **작업**: `findRelated(String eventId, int maxDepth)` — BFS 탐색 → 강도 임계값 이상 관련 이벤트 목록
- **상수**: `static final int DEFAULT_MAX_DEPTH = 3`, `static final double TRAVERSE_THRESHOLD = 0.3`
- **의존**: 072

### 074. MemoryPriorityQueue — enqueue 실체화
- **파일**: memory/MemoryPriorityQueue.java
- **작업**: `enqueue(MemoryEvent event)` — 중요도 기반 우선순위 삽입 + 최대 크기 초과 시 최저 제거
- **상수**: `static final int MAX_QUEUE_SIZE = 256`
- **의존**: 없음

### 075. MemoryAccessTracker — recordAccess 실체화
- **파일**: memory/MemoryAccessTracker.java
- **작업**: `recordAccess(String eventId, long tick)` — 접근 기록 맵 업데이트 + 접근 횟수 증가 + 맵 크기 제한
- **상수**: `static final int MAX_TRACKED_EVENTS = 2048`
- **의존**: 없음

### 076. MemoryAccessTracker — getAccessCount
- **파일**: memory/MemoryAccessTracker.java
- **작업**: `getAccessCount(String eventId)` — 이벤트 접근 횟수 반환. 미추적 이벤트는 0
- **상수**: 없음
- **의존**: 075

### 077. MemoryAssociationTrigger — checkTriggers 실체화
- **파일**: memory/MemoryAssociationTrigger.java
- **작업**: `checkTriggers(String currentContext, BlockPos currentPos)` — 컨텍스트+위치 조건 매칭 → 연관 기억 목록 반환
- **상수**: `static final double TRIGGER_RADIUS = 16.0`, `static final int MAX_TRIGGERED = 5`
- **의존**: 072

### 078. MemoryBehaviorPredictor — predictNextAction 실체화
- **파일**: memory/MemoryBehaviorPredictor.java
- **작업**: `predictNextAction(List<String> recentActions)` — 최근 행동 시퀀스 → 빈도 기반 다음 행동 예측
- **상수**: `static final int SEQUENCE_LENGTH = 5`, `static final double PREDICTION_THRESHOLD = 0.3`
- **의존**: 없음

### 079. MemoryBackupManager — backup 실체화
- **파일**: memory/MemoryBackupManager.java
- **작업**: `backup(List<MemoryEvent> memories)` — 현재 메모리 스냅샷 → 직렬화 맵 생성 + 백업 슬롯 순환
- **상수**: `static final int MAX_BACKUP_SLOTS = 3`
- **의존**: 없음

### 080. MemoryBackupManager — restore
- **파일**: memory/MemoryBackupManager.java
- **작업**: `restore(int slot)` — 백업 슬롯 → 메모리 이벤트 목록 역직렬화 반환
- **상수**: 없음
- **의존**: 079

### 081. SemanticTagIndex — indexEvent 실체화
- **파일**: memory/SemanticTagIndex.java
- **작업**: `indexEvent(MemoryEvent event, List<String> tags)` — 태그→이벤트ID 역인덱스 추가 + 인덱스 크기 제한
- **상수**: `static final int MAX_INDEX_SIZE = 4096`, `static final int MAX_TAGS_PER_EVENT = 8`
- **의존**: 없음

### 082. SemanticTagIndex — queryByTags
- **파일**: memory/SemanticTagIndex.java
- **작업**: `queryByTags(List<String> tags)` — 태그 교집합 검색 → 매칭 이벤트 ID 목록 반환
- **상수**: `static final int MAX_QUERY_RESULTS = 32`
- **의존**: 081

### 083. SpatialMemoryHeatmap — recordPosition 실체화
- **파일**: memory/SpatialMemoryHeatmap.java
- **작업**: `recordPosition(BlockPos pos, double value)` — 청크 좌표 기반 히트맵 값 누적 + 맵 크기 제한
- **상수**: `static final int MAX_HEATMAP_CELLS = 1024`, `static final int CELL_SIZE = 16`
- **의존**: 없음

### 084. SpatialMemoryHeatmap — getHotspot
- **파일**: memory/SpatialMemoryHeatmap.java
- **작업**: `getHotspot(int topN)` — 상위 N개 고밀도 셀 좌표 반환
- **상수**: `static final int DEFAULT_TOP_N = 5`
- **의존**: 083

### 085. PointOfInterestMemory — registerPoi 실체화
- **파일**: memory/PointOfInterestMemory.java
- **작업**: `registerPoi(BlockPos pos, String poiType, double importance)` — POI 등록 + 중복 체크(반경 내 동일 유형 병합)
- **상수**: `static final double POI_MERGE_RADIUS = 8.0`, `static final int MAX_POIS = 256`
- **의존**: 없음

### 086. PointOfInterestMemory — findNearestPoi
- **파일**: memory/PointOfInterestMemory.java
- **작업**: `findNearestPoi(BlockPos from, String poiType)` — 유형별 최근접 POI 검색 → 좌표+거리 반환
- **상수**: `static final double MAX_SEARCH_DISTANCE = 256.0`
- **의존**: 085

### 087. PoiNetworkGraph — buildNetwork 실체화
- **파일**: memory/PoiNetworkGraph.java
- **작업**: `buildNetwork(List<PointOfInterestMemory> pois)` — POI 간 거리 기반 간선 생성 → 그래프 구축
- **상수**: `static final double MAX_EDGE_DISTANCE = 128.0`
- **의존**: 085

### 088. PoiNetworkGraph — findShortestPath
- **파일**: memory/PoiNetworkGraph.java
- **작업**: `findShortestPath(String fromPoiId, String toPoiId)` — 다익스트라 → POI ID 경로 리스트
- **상수**: `static final int MAX_PATH_NODES = 32`
- **의존**: 087

### 089. ExperienceSummarizer — summarize 실체화
- **파일**: memory/ExperienceSummarizer.java
- **작업**: `summarize(List<MemoryEvent> events, int maxLength)` — 이벤트 그룹핑(유형별) → 빈도+중요도 기반 요약 데이터 생성
- **상수**: `static final int DEFAULT_SUMMARY_LENGTH = 10`
- **의존**: 없음

### 090. ActionOutcomeStats — recordOutcome 실체화
- **파일**: memory/ActionOutcomeStats.java
- **작업**: `recordOutcome(String actionType, boolean success)` — 행동별 성공/실패 카운트 갱신 + 성공률 재계산
- **상수**: `static final int MAX_ACTION_TYPES = 64`
- **의존**: 없음

### 091. ActionOutcomeStats — getSuccessRate
- **파일**: memory/ActionOutcomeStats.java
- **작업**: `getSuccessRate(String actionType)` — 행동 유형별 성공률 반환. 데이터 없으면 0.5
- **상수**: `static final double DEFAULT_SUCCESS_RATE = 0.5`
- **의존**: 090

### 092. HabitProfile — updateHabit 실체화
- **파일**: memory/HabitProfile.java
- **작업**: `updateHabit(String habitKey, double value)` — 습관 지표 이동 평균 갱신 + 맵 크기 제한
- **상수**: `static final double SMOOTHING_FACTOR = 0.1`, `static final int MAX_HABITS = 32`
- **의존**: 없음

### 093. PlayerPreferenceModel — updatePreference 실체화
- **파일**: memory/PlayerPreferenceModel.java
- **작업**: `updatePreference(String category, String item, double score)` — 카테고리별 선호도 맵 갱신 + 정규화
- **상수**: `static final int MAX_CATEGORIES = 16`, `static final int MAX_ITEMS_PER_CATEGORY = 32`
- **의존**: 없음

### 094. PlayerPreferenceProfile — getTopPreference 실체화
- **파일**: memory/PlayerPreferenceProfile.java
- **작업**: `getTopPreference(String category)` — 카테고리 내 최고 점수 아이템 반환
- **상수**: 없음
- **의존**: 093

### 095. MemoryCleanupScheduler — scheduledCleanup 실체화
- **파일**: memory/management/MemoryCleanupScheduler.java
- **작업**: `scheduledCleanup(long currentTick)` — 쿨다운 경과 확인 → 감쇠+정리+통합 순차 실행
- **상수**: `static final int CLEANUP_INTERVAL = 12000`, `static final int CONSOLIDATION_INTERVAL = 24000`
- **의존**: 065, 066, 067

### 096. MemoryHealthChecker — checkHealth 실체화
- **파일**: memory/management/MemoryHealthChecker.java
- **작업**: `checkHealth()` — 메모리 총 개수 + 유형별 분포 + 평균 중요도 + 링크 수 진단 보고
- **상수**: `static final double HEALTH_WARNING_THRESHOLD = 0.8`
- **의존**: 063, 072

### 097. TypeCapacityAllocator — allocate 실체화
- **파일**: memory/management/TypeCapacityAllocator.java
- **작업**: `allocate(int totalCapacity)` — 이벤트 유형별 비율에 따라 용량 분배 → 유형→최대개수 맵
- **상수**: 없음
- **의존**: 064

### 098. MemoryDeduplicator — deduplicate 실체화
- **파일**: memory/cleanup/MemoryDeduplicator.java
- **작업**: `deduplicate(List<MemoryEvent> events)` — 동일 유형+위치+시간 근접 이벤트 탐지 → 중복 제거
- **상수**: `static final double DEDUP_TIME_WINDOW = 100.0`, `static final double DEDUP_DISTANCE = 4.0`
- **의존**: 없음

### 099. MemoryCompressor — compress 실체화
- **파일**: memory/compression/MemoryCompressor.java
- **작업**: `compress(List<MemoryEvent> old)` — 오래된 이벤트 그룹 → 압축 요약 이벤트로 변환 + 원본 제거
- **상수**: `static final long COMPRESS_AGE_TICKS = 72000`, `static final int COMPRESS_GROUP_SIZE = 5`
- **의존**: 없음

### 100. MemoryNbtSerializer — serialize/deserialize 안전성 강화
- **파일**: memory/persistence/MemoryNbtSerializer.java
- **작업**: `serialize()` — enum valueOf 예외 처리 추가, 키 존재 확인 후 접근, null 체크 강화
- **상수**: `static final int SERIALIZER_VERSION = 2`
- **의존**: 없음

---

## C. 채굴 안전 & 최적화 (101-150)

### 101. MiningSafetyGuard — checkLavaProximity 실체화
- **파일**: build/MiningSafetyGuard.java
- **작업**: `checkLavaProximity(BlockPos minePos)` — 6방향 + 대각선 용암 블록 탐지 → 위험도 반환
- **상수**: `static final int LAVA_SCAN_RADIUS = 2`, `static final double LAVA_DANGER_SCORE = 1.0`
- **의존**: 없음

### 102. MiningSafetyGuard — checkFallRisk
- **파일**: build/MiningSafetyGuard.java
- **작업**: `checkFallRisk(BlockPos minePos)` — 아래 3블록 내 공기/공동 탐지 → 낙하 위험도
- **상수**: `static final int FALL_CHECK_DEPTH = 3`, `static final double FALL_DANGER_SCORE = 0.8`
- **의존**: 없음

### 103. MiningSafetyGuard — checkCeilingStability
- **파일**: build/MiningSafetyGuard.java
- **작업**: `checkCeilingStability(BlockPos minePos)` — 위 2블록 중력블록(모래/자갈) 탐지 → 붕괴 위험도
- **상수**: `static final int CEILING_CHECK_HEIGHT = 2`, `static final double COLLAPSE_DANGER_SCORE = 0.9`
- **의존**: 없음

### 104. MiningSafetyGuard — shouldRetreat
- **파일**: build/MiningSafetyGuard.java
- **작업**: `shouldRetreat(double totalDanger, double healthPercent)` — 위험도 합산 + 체력 비율 → 후퇴 여부 결정
- **상수**: `static final double RETREAT_THRESHOLD = 0.7`, `static final double LOW_HEALTH_THRESHOLD = 0.3`
- **의존**: 101, 102, 103

### 105. OreDepthOptimizer — getOptimalY 실체화
- **파일**: build/OreDepthOptimizer.java
- **작업**: `getOptimalY(String oreType)` — 광물별 최적 Y레벨 반환 (1.18+ 광물 분포 기준)
- **상수**: `static final int DIAMOND_Y = -59`, `static final int IRON_Y = 16`, `static final int GOLD_Y = -16`, `static final int COPPER_Y = 48`, `static final int LAPIS_Y = -1`, `static final int EMERALD_Y = 232`, `static final int REDSTONE_Y = -59`
- **의존**: 없음

### 106. OreDepthOptimizer — getYRange
- **파일**: build/OreDepthOptimizer.java
- **작업**: `getYRange(String oreType)` — 광물별 채굴 가능 Y범위(min, max) 반환
- **상수**: `static final int DIAMOND_Y_MIN = -64`, `static final int DIAMOND_Y_MAX = 16`, `static final int IRON_Y_MIN = -64`, `static final int IRON_Y_MAX = 320`
- **의존**: 105

### 107. OreDepthOptimizer — suggestMiningY
- **파일**: build/OreDepthOptimizer.java
- **작업**: `suggestMiningY(List<String> targetOres)` — 다중 광물 목표 시 교집합 최적 Y 계산
- **상수**: `static final int Y_SEARCH_STEP = 4`
- **의존**: 105, 106

### 108. VeinTracker — registerVein 실체화
- **파일**: build/VeinTracker.java
- **작업**: `registerVein(BlockPos pos, String oreType, int estimatedSize)` — 광맥 등록 + 중복 병합(근접 동일 광물)
- **상수**: `static final double VEIN_MERGE_RADIUS = 8.0`, `static final int MAX_TRACKED_VEINS = 64`
- **의존**: 없음

### 109. VeinTracker — findNearestVein
- **파일**: build/VeinTracker.java
- **작업**: `findNearestVein(BlockPos from, String oreType)` — 유형별 최근접 미완료 광맥 검색
- **상수**: `static final double MAX_VEIN_SEARCH = 64.0`
- **의존**: 108

### 110. VeinTracker — markVeinDepleted
- **파일**: build/VeinTracker.java
- **작업**: `markVeinDepleted(BlockPos veinPos)` — 광맥 완료 마킹 + 통계 갱신
- **상수**: 없음
- **의존**: 108

### 111. MiningPatternSelector — selectPattern 실체화
- **파일**: build/MiningPatternSelector.java
- **작업**: `selectPattern(String oreType, int yLevel)` — 광물+Y레벨 기반 채굴 패턴(브랜치/스트립/포켓) 선택
- **상수**: `static final String PATTERN_BRANCH = "branch"`, `static final String PATTERN_STRIP = "strip"`, `static final String PATTERN_POCKET = "pocket"`
- **의존**: 105

### 112. MiningPatternSelector — getBranchSpacing
- **파일**: build/MiningPatternSelector.java
- **작업**: `getBranchSpacing(String oreType)` — 광물별 브랜치 간격 반환 (다이아=2, 철=3 등)
- **상수**: `static final int DIAMOND_SPACING = 2`, `static final int IRON_SPACING = 3`, `static final int DEFAULT_SPACING = 2`
- **의존**: 111

### 113. MiningPoiRegistrar — registerMinePoi 실체화
- **파일**: build/MiningPoiRegistrar.java
- **작업**: `registerMinePoi(BlockPos entrance, String mineType)` — 채굴장 입구 POI 등록 + MemorySystem 연동
- **상수**: `static final String POI_TYPE_MINE = "mine_entrance"`, `static final int MAX_MINE_POIS = 16`
- **의존**: 085

### 114. MiningPoiRegistrar — findNearestMine
- **파일**: build/MiningPoiRegistrar.java
- **작업**: `findNearestMine(BlockPos from)` — 최근접 채굴장 입구 검색 → 좌표 반환
- **상수**: `static final double MINE_SEARCH_RADIUS = 128.0`
- **의존**: 113

### 115. MiningStatisticsTracker — recordMinedBlock 실체화
- **파일**: build/MiningStatisticsTracker.java
- **작업**: `recordMinedBlock(String blockType, BlockPos pos)` — 블록 유형별 채굴 수 집계 + 시간당 채굴 속도 계산
- **상수**: `static final int STATS_WINDOW_TICKS = 6000`
- **의존**: 없음

### 116. MiningStatisticsTracker — getEfficiency
- **파일**: build/MiningStatisticsTracker.java
- **작업**: `getEfficiency()` — 광물블록/총블록 비율 반환 → 채굴 효율 점수
- **상수**: `static final double GOOD_EFFICIENCY = 0.05`
- **의존**: 115

### 117. MiningStatisticsTracker — getOrePerHour
- **파일**: build/MiningStatisticsTracker.java
- **작업**: `getOrePerHour(String oreType)` — 특정 광물 시간당 채굴량 추정
- **상수**: `static final int TICKS_PER_HOUR = 72000`
- **의존**: 115

### 118. DigController — digTunnel 실체화
- **파일**: build/DigController.java
- **작업**: `digTunnel(BlockPos start, Direction dir, int length)` — 2x1 터널 굴착 + 바닥 보정 + 광물 감지 시 확장
- **상수**: `static final int TUNNEL_HEIGHT = 2`, `static final int TUNNEL_WIDTH = 1`
- **의존**: 101

### 119. DigController — digStaircase
- **파일**: build/DigController.java
- **작업**: `digStaircase(BlockPos start, int targetY)` — 나선/직선 계단 굴착 → 목표 Y까지
- **상수**: `static final int STAIR_STEP = 1`, `static final int STAIR_WIDTH = 2`
- **의존**: 101

### 120. DigController — digShaft
- **파일**: build/DigController.java
- **작업**: `digShaft(BlockPos top, int depth)` — 수직 갱도 1x1 + 사다리 배치 + 바닥 물 보호
- **상수**: `static final int MAX_SHAFT_DEPTH = 128`
- **의존**: 101, 102

### 121. 터널 조명 — placeTorches
- **파일**: build/DigController.java
- **작업**: `placeTorches(BlockPos tunnelStart, int tunnelLength, Direction dir)` — 7블록 간격 횃불 배치
- **상수**: `static final int TORCH_INTERVAL = 7`, `static final String TORCH_BLOCK = "minecraft:torch"`
- **의존**: 118

### 122. 터널 안전 — reinforceTunnel
- **파일**: build/DigController.java
- **작업**: `reinforceTunnel(BlockPos start, int length, Direction dir)` — 모래/자갈 천장 감지 시 원목 지지대 배치
- **상수**: `static final String SUPPORT_BLOCK = "minecraft:oak_log"`, `static final int SUPPORT_INTERVAL = 4`
- **의존**: 103, 118

### 123. 도구 내구도 — checkToolDurability
- **파일**: build/mining/ToolBreakPreventor.java
- **작업**: `checkToolDurability(int currentDurability, int maxDurability)` — 임계값 이하 시 도구 교체 신호
- **상수**: `static final double DURABILITY_WARNING = 0.1`, `static final int MIN_DURABILITY_RESERVE = 10`
- **의존**: 없음

### 124. 도구 내구도 — selectBestTool
- **파일**: build/mining/ToolBreakPreventor.java
- **작업**: `selectBestTool(String blockType, List<String> availableTools)` — 블록 유형별 최적 도구 선택 + 내구도 고려
- **상수**: `static final double TOOL_EFFICIENCY_WEIGHT = 0.6`, `static final double TOOL_DURABILITY_WEIGHT = 0.4`
- **의존**: 123

### 125. 채굴 경로 캐싱 — MiningPathCache
- **파일**: build/mining/MiningProfitCalculator.java
- **작업**: `cachePath(BlockPos from, BlockPos to, List<BlockPos> path)` — 경로 캐시 저장 + LRU 제거
- **상수**: `static final int MAX_CACHED_PATHS = 32`
- **의존**: 없음

### 126. 채굴 수익 — calculateProfit
- **파일**: build/mining/MiningProfitCalculator.java
- **작업**: `calculateProfit(Map<String,Integer> oresFound, int blocksDigged)` — 광물 가치 합산 / 투자 블록 수 → 수익률
- **상수**: `static final double DIAMOND_VALUE = 10.0`, `static final double IRON_VALUE = 1.0`, `static final double GOLD_VALUE = 3.0`, `static final double EMERALD_VALUE = 8.0`
- **의존**: 없음

### 127. 시간 제한 채굴 — enforceTimeLimit
- **파일**: build/mining/TimedMiningSession.java
- **작업**: `enforceTimeLimit(long startTick, long currentTick)` — 세션 시간 초과 확인 → 복귀 명령
- **상수**: `static final int DEFAULT_SESSION_TICKS = 12000`, `static final int WARNING_BEFORE_END = 1200`
- **의존**: 없음

### 128. 시간 제한 채굴 — extendSession
- **파일**: build/mining/TimedMiningSession.java
- **작업**: `extendSession(int additionalTicks)` — 세션 연장 + 최대 한도 검사
- **상수**: `static final int MAX_SESSION_TICKS = 36000`
- **의존**: 127

### 129. 어두운 동굴 — checkLightLevel
- **파일**: build/mining/DarkCaveHandler.java
- **작업**: `checkLightLevel(BlockPos pos)` — 밝기 7 이하 구간 탐지 → 횃불 필요 좌표 목록
- **상수**: `static final int SAFE_LIGHT_LEVEL = 7`, `static final int LIGHT_CHECK_RADIUS = 8`
- **의존**: 없음

### 130. 어두운 동굴 — handleDarkZone
- **파일**: build/mining/DarkCaveHandler.java
- **작업**: `handleDarkZone(List<BlockPos> darkPositions)` — 어둠 구간 횃불 우선배치 + 몹 스폰 위험 경고
- **상수**: `static final int MAX_TORCHES_PER_SCAN = 8`
- **의존**: 129

### 131. 구리 산화 — handleOxidation
- **파일**: build/mining/CopperOxidationManager.java
- **작업**: `handleOxidation(String copperBlockState)` — 구리 블록 산화 단계 감지 + 밀랍 처리 여부 결정
- **상수**: `static final int OXIDATION_STAGES = 4`, `static final String WAX_ITEM = "minecraft:honeycomb"`
- **의존**: 없음

### 132. 용암 대응 — placeLavaBridge
- **파일**: build/MiningSafetyGuard.java
- **작업**: `placeLavaBridge(BlockPos lavaEdge, Direction crossDir)` — 용암 위 내화 블록 다리 배치
- **상수**: `static final String BRIDGE_BLOCK = "minecraft:cobblestone"`, `static final int MAX_BRIDGE_LENGTH = 16`
- **의존**: 101

### 133. 용암 대응 — sealLavaSource
- **파일**: build/MiningSafetyGuard.java
- **작업**: `sealLavaSource(BlockPos lavaSource)` — 용암 원천 블록 조약돌로 차단
- **상수**: `static final String SEAL_BLOCK = "minecraft:cobblestone"`
- **의존**: 101

### 134. 수중 채굴 — checkWaterFlood
- **파일**: build/MiningSafetyGuard.java
- **작업**: `checkWaterFlood(BlockPos minePos)` — 인접 수원 탐지 → 침수 위험도
- **상수**: `static final double WATER_DANGER_SCORE = 0.5`
- **의존**: 없음

### 135. 수중 채굴 — sealWaterSource
- **파일**: build/MiningSafetyGuard.java
- **작업**: `sealWaterSource(BlockPos waterSource)` — 수원 블록 차단 + 주변 흐름 확인
- **상수**: `static final int WATER_SEAL_SCAN = 3`
- **의존**: 134

### 136. 채굴 복귀 — calculateReturnPath
- **파일**: build/DigController.java
- **작업**: `calculateReturnPath(BlockPos currentPos, BlockPos entrance)` — 현재 위치 → 입구까지 역경로 생성
- **상수**: `static final int MAX_RETURN_PATH_LENGTH = 256`
- **의존**: 없음

### 137. 채굴 복귀 — shouldReturn
- **파일**: build/DigController.java
- **작업**: `shouldReturn(double healthPercent, int foodLevel, double inventoryFullness)` — 복귀 조건 종합 판단
- **상수**: `static final double RETURN_HEALTH = 0.3`, `static final int RETURN_FOOD = 6`, `static final double RETURN_INVENTORY = 0.9`
- **의존**: 136

### 138. 광맥 추적 — traceVein
- **파일**: build/VeinTracker.java
- **작업**: `traceVein(BlockPos firstOre, String oreType)` — 첫 광물에서 BFS 인접 동일 광물 탐색 → 광맥 범위 확인
- **상수**: `static final int MAX_VEIN_BFS = 64`
- **의존**: 108

### 139. 광맥 추적 — estimateRemainingOre
- **파일**: build/VeinTracker.java
- **작업**: `estimateRemainingOre(BlockPos veinCenter, int originalSize, int minedCount)` — 남은 광물 추정
- **상수**: 없음
- **의존**: 108, 138

### 140. 네더 채굴 — isNetherSafe
- **파일**: build/MiningSafetyGuard.java
- **작업**: `isNetherSafe(BlockPos pos)` — 네더 환경 위험(용암 바다, 가스트, 피글린) 종합 평가
- **상수**: `static final int NETHER_LAVA_Y = 31`, `static final double NETHER_DANGER_MULTIPLIER = 1.5`
- **의존**: 101

### 141. 네더 채굴 — planNetherMining
- **파일**: build/MiningPatternSelector.java
- **작업**: `planNetherMining(BlockPos portalPos)` — 네더라이트용 Y=15 브랜치 + TNT 채굴 계획
- **상수**: `static final int NETHERITE_Y = 15`, `static final int NETHER_BRANCH_LENGTH = 32`
- **의존**: 111, 140

### 142. 인벤토리 관리 — shouldSmeltOres
- **파일**: build/MiningStatisticsTracker.java
- **작업**: `shouldSmeltOres(Map<String,Integer> rawOres)` — 원석 축적량 기준 제련 필요 여부 판단
- **상수**: `static final int SMELT_THRESHOLD = 16`
- **의존**: 없음

### 143. 채굴 보고 — generateMiningReport
- **파일**: build/MiningStatisticsTracker.java
- **작업**: `generateMiningReport()` — 세션 광물 수량, 효율, 시간, 위험 이벤트 수 요약 데이터
- **상수**: 없음
- **의존**: 115, 116, 117

### 144. 채굴 깊이 경고 — checkBedrock
- **파일**: build/DigController.java
- **작업**: `checkBedrock(BlockPos pos)` — Y=-64 근접 시 더 이상 굴착 불가 경고
- **상수**: `static final int BEDROCK_Y = -64`, `static final int BEDROCK_WARNING_MARGIN = 3`
- **의존**: 없음

### 145. 스트립 마이닝 — planStripMine
- **파일**: build/MiningPatternSelector.java
- **작업**: `planStripMine(BlockPos start, Direction dir, int branchCount)` — 메인 터널 + 양쪽 브랜치 좌표 목록
- **상수**: `static final int STRIP_BRANCH_LENGTH = 32`, `static final int STRIP_MAIN_LENGTH = 64`
- **의존**: 111, 112

### 146. 포켓 마이닝 — planPocketMine
- **파일**: build/MiningPatternSelector.java
- **작업**: `planPocketMine(BlockPos center, int radius)` — 구형 포켓 굴착 좌표 생성 (구 범위 내 블록)
- **상수**: `static final int DEFAULT_POCKET_RADIUS = 4`, `static final int MAX_POCKET_RADIUS = 8`
- **의존**: 111

### 147. 채굴 중 전투 — handleMiningCombat
- **파일**: build/MiningSafetyGuard.java
- **작업**: `handleMiningCombat(BlockPos minePos)` — 적 탐지 시 안전 위치 후퇴 + 좁은 통로 이용 전략
- **상수**: `static final double COMBAT_DETECT_RADIUS = 8.0`, `static final int RETREAT_DISTANCE = 5`
- **의존**: 104

### 148. 채굴 중단 복원 — saveMiningState
- **파일**: build/DigController.java
- **작업**: `saveMiningState()` — 현재 터널 위치, 방향, 진행도 직렬화 → 재개 가능
- **상수**: 없음
- **의존**: 없음

### 149. 채굴 중단 복원 — restoreMiningState
- **파일**: build/DigController.java
- **작업**: `restoreMiningState()` — 저장된 상태 로드 → 중단 지점부터 채굴 재개
- **상수**: 없음
- **의존**: 148

### 150. 채굴 자동 정렬 — sortMiningInventory
- **파일**: build/MiningStatisticsTracker.java
- **작업**: `sortMiningInventory()` — 광물/돌/도구 슬롯 분류 + 조약돌 자동 버리기 기준
- **상수**: `static final int COBBLE_KEEP_STACK = 64`, `static final int TOOL_SLOTS_RESERVE = 2`
- **의존**: 없음

---

## D. 건축 품질 검증 (151-200)

### 151. BuildCompletenessScorer — scoreCompleteness 실체화
- **파일**: build/validation/BuildCompletenessScorer.java
- **작업**: `scoreCompleteness(BuildingData data)` — 계획 블록 대비 실제 배치 비율 → 0.0~1.0
- **상수**: `static final double COMPLETE_THRESHOLD = 0.95`
- **의존**: 없음

### 152. BuildCompletenessScorer — findMissingBlocks
- **파일**: build/validation/BuildCompletenessScorer.java
- **작업**: `findMissingBlocks(BuildingData data)` — 미배치 블록 좌표 목록 반환
- **상수**: `static final int MAX_MISSING_REPORT = 64`
- **의존**: 151

### 153. BuildStructuralSafety — checkFoundation 실체화
- **파일**: build/validation/BuildStructuralSafety.java
- **작업**: `checkFoundation(BuildingData data)` — 기초 블록 연속성 + 지반 안정성 검사
- **상수**: `static final int MIN_FOUNDATION_DEPTH = 1`
- **의존**: 없음

### 154. BuildStructuralSafety — checkWallIntegrity
- **파일**: build/validation/BuildStructuralSafety.java
- **작업**: `checkWallIntegrity(BuildingData data)` — 벽 구멍/끊김 탐지 → 구조 안전 점수
- **상수**: `static final double WALL_INTEGRITY_MIN = 0.8`
- **의존**: 153

### 155. BuildStructuralSafety — checkRoofCoverage
- **파일**: build/validation/BuildStructuralSafety.java
- **작업**: `checkRoofCoverage(BuildingData data)` — 지붕 빈틈 탐지 + 비 침투 가능 영역 계산
- **상수**: `static final double ROOF_COVERAGE_MIN = 0.9`
- **의존**: 153

### 156. AccessibilityChecker — checkDoorAccess 실체화
- **파일**: build/validation/AccessibilityChecker.java
- **작업**: `checkDoorAccess(BuildingData data)` — 모든 방에서 출구 도달 가능 여부 (BFS 경로 탐색)
- **상수**: `static final int MAX_PATH_SEARCH = 256`
- **의존**: 없음

### 157. AccessibilityChecker — checkStairAccess
- **파일**: build/validation/AccessibilityChecker.java
- **작업**: `checkStairAccess(BuildingData data)` — 다층 건물 층간 계단/사다리 존재 여부 검사
- **상수**: `static final int MAX_FLOOR_HEIGHT = 5`
- **의존**: 156

### 158. FireRiskChecker — assessFireRisk 실체화
- **파일**: build/validation/FireRiskChecker.java
- **작업**: `assessFireRisk(BuildingData data)` — 나무블록 인접 용암/화로/네더랙 탐지 → 화재 위험도
- **상수**: `static final double FIRE_RISK_THRESHOLD = 0.3`, `static final int FIRE_SCAN_RADIUS = 2`
- **의존**: 없음

### 159. FireRiskChecker — suggestFireproofing
- **파일**: build/validation/FireRiskChecker.java
- **작업**: `suggestFireproofing(List<BlockPos> riskPositions)` — 위험 위치별 내화 블록 교체 제안
- **상수**: `static final String FIREPROOF_BLOCK = "minecraft:stone_bricks"`
- **의존**: 158

### 160. MobSpawnRiskChecker — checkSpawnableAreas 실체화
- **파일**: build/validation/MobSpawnRiskChecker.java
- **작업**: `checkSpawnableAreas(BuildingData data)` — 밝기 0 + 고체 바닥 + 2블록 공간 = 스폰 가능 영역 탐지
- **상수**: `static final int SPAWN_LIGHT_THRESHOLD = 0`, `static final int SPAWN_CHECK_BATCH = 64`
- **의존**: 없음

### 161. MobSpawnRiskChecker — suggestLightPlacements
- **파일**: build/validation/MobSpawnRiskChecker.java
- **작업**: `suggestLightPlacements(List<BlockPos> darkAreas)` — 최소 횃불 수로 전체 밝기 확보 배치 좌표
- **상수**: `static final int TORCH_LIGHT_RANGE = 14`, `static final int OPTIMAL_TORCH_SPACING = 7`
- **의존**: 160

### 162. BuildAestheticScorer — scoreAesthetics 실체화
- **파일**: build/validation/BuildAestheticScorer.java
- **작업**: `scoreAesthetics(BuildingData data)` — 대칭(0.3) + 비율(0.2) + 색상 조화(0.2) + 디테일(0.3) 가중합
- **상수**: `static final double W_SYMMETRY = 0.3`, `static final double W_PROPORTION = 0.2`, `static final double W_COLOR = 0.2`, `static final double W_DETAIL = 0.3`
- **의존**: 없음

### 163. BuildAestheticScorer — evaluateDetail
- **파일**: build/validation/BuildAestheticScorer.java
- **작업**: `evaluateDetail(BuildingData data)` — 장식 블록(반블록, 계단, 울타리) 비율 → 디테일 점수
- **상수**: `static final double MIN_DETAIL_RATIO = 0.05`, `static final double GOOD_DETAIL_RATIO = 0.15`
- **의존**: 162

### 164. BuildProportionValidator — validateProportion 실체화
- **파일**: build/validation/BuildProportionValidator.java
- **작업**: `validateProportion(int width, int height, int depth)` — 가로/세로/깊이 비율 황금비 근접도 계산
- **상수**: `static final double GOLDEN_RATIO = 1.618`, `static final double PROPORTION_TOLERANCE = 0.3`
- **의존**: 없음

### 165. BuildProportionValidator — suggestResize
- **파일**: build/validation/BuildProportionValidator.java
- **작업**: `suggestResize(int width, int height, int depth)` — 최적 비율 달성을 위한 크기 조정 제안
- **상수**: 없음
- **의존**: 164

### 166. ColorCoordinationChecker — checkColorHarmony 실체화
- **파일**: build/validation/ColorCoordinationChecker.java
- **작업**: `checkColorHarmony(List<String> usedBlocks)` — 블록 색상 그룹 분류 → 조화도 점수 (유사색/보색)
- **상수**: `static final int MAX_COLOR_GROUPS = 4`, `static final double HARMONY_THRESHOLD = 0.6`
- **의존**: 없음

### 167. ColorCoordinationChecker — suggestColorChange
- **파일**: build/validation/ColorCoordinationChecker.java
- **작업**: `suggestColorChange(List<String> usedBlocks)` — 불협 블록 → 대체 블록 제안
- **상수**: 없음
- **의존**: 166

### 168. LightingValidator — validateInteriorLighting 실체화
- **파일**: build/validation/LightingValidator.java
- **작업**: `validateInteriorLighting(BuildingData data)` — 모든 실내 공간 밝기 7+ 확인 → 어두운 좌표 목록
- **상수**: `static final int MIN_INTERIOR_LIGHT = 7`
- **의존**: 없음

### 169. LightingValidator — calculateLightCoverage
- **파일**: build/validation/LightingValidator.java
- **작업**: `calculateLightCoverage(BuildingData data)` — 밝기 충분 블록 / 전체 실내 블록 비율
- **상수**: `static final double GOOD_COVERAGE = 0.9`
- **의존**: 168

### 170. LightHeatmap — generateHeatmap 실체화
- **파일**: build/validation/LightHeatmap.java
- **작업**: `generateHeatmap(BuildingData data)` — 각 블록 밝기 값 2D 맵 생성 (층별)
- **상수**: `static final int HEATMAP_MAX_SIZE = 4096`
- **의존**: 없음

### 171. WindowValidator — validateWindows 실체화
- **파일**: build/validation/WindowValidator.java
- **작업**: `validateWindows(BuildingData data)` — 창문 비율(벽 면적 대비) + 분포 균일성 검사
- **상수**: `static final double MIN_WINDOW_RATIO = 0.1`, `static final double MAX_WINDOW_RATIO = 0.4`
- **의존**: 없음

### 172. RoofValidator — validateRoof 실체화
- **파일**: build/validation/RoofValidator.java
- **작업**: `validateRoof(BuildingData data)` — 지붕 완전성 + 경사 일관성 + 처마 존재 검사
- **상수**: `static final double ROOF_SLOPE_TOLERANCE = 0.5`
- **의존**: 없음

### 173. EntranceValidator — validateEntrance 실체화
- **파일**: build/validation/EntranceValidator.java
- **작업**: `validateEntrance(BuildingData data)` — 문 존재 + 문 앞 경로 확보 + 지면 접근성
- **상수**: `static final int ENTRANCE_CLEARANCE = 2`
- **의존**: 없음

### 174. InteriorSpaceValidator — validateSpace 실체화
- **파일**: build/validation/InteriorSpaceValidator.java
- **작업**: `validateSpace(BuildingData data)` — 최소 방 크기 + 천장 높이 + 통행 가능 공간 검사
- **상수**: `static final int MIN_CEILING_HEIGHT = 3`, `static final int MIN_ROOM_AREA = 9`
- **의존**: 없음

### 175. InteriorPathValidator — validatePaths 실체화
- **파일**: build/validation/InteriorPathValidator.java
- **작업**: `validatePaths(BuildingData data)` — 모든 방 간 2블록 높이 통행 경로 존재 확인
- **상수**: `static final int PATH_HEIGHT = 2`, `static final int PATH_WIDTH = 1`
- **의존**: 156

### 176. MaterialConsistencyValidator — validate 실체화
- **파일**: build/validation/MaterialConsistencyValidator.java
- **작업**: `validate(BuildingData data)` — 벽/바닥/지붕 각각 주재질 일관성 비율 검사
- **상수**: `static final double CONSISTENCY_MIN = 0.7`
- **의존**: 없음

### 177. WaterproofValidator — validate 실체화
- **파일**: build/validation/WaterproofValidator.java
- **작업**: `validate(BuildingData data)` — 지하/수면 근접 건물 방수 처리 검사
- **상수**: `static final int WATERPROOF_CHECK_DEPTH = 3`
- **의존**: 없음

### 178. FloodRiskChecker — assessFloodRisk 실체화
- **파일**: build/validation/FloodRiskChecker.java
- **작업**: `assessFloodRisk(BuildingData data)` — 근접 수원 + 건물 Y레벨 + 배수 경로 → 침수 위험도
- **상수**: `static final double FLOOD_RISK_RADIUS = 16.0`, `static final double HIGH_FLOOD_RISK = 0.7`
- **의존**: 없음

### 179. BlastResistanceChecker — checkBlastResistance 실체화
- **파일**: build/validation/BlastResistanceChecker.java
- **작업**: `checkBlastResistance(BuildingData data)` — 벽/기초 블록 폭발 저항값 평균 계산
- **상수**: `static final double MIN_BLAST_RESISTANCE = 6.0`
- **의존**: 없음

### 180. BuildGradeSystem — calculateGrade 실체화
- **파일**: build/validation/BuildGradeSystem.java
- **작업**: `calculateGrade(double overallScore)` — 점수 → S/A/B/C/D/F 등급 매핑
- **상수**: `static final double GRADE_S = 0.95`, `static final double GRADE_A = 0.85`, `static final double GRADE_B = 0.7`, `static final double GRADE_C = 0.5`, `static final double GRADE_D = 0.3`
- **의존**: 018

### 181. BuildValidationManager — runFullValidation 실체화
- **파일**: build/validation/BuildValidationManager.java
- **작업**: `runFullValidation(BuildingData data)` — 모든 검증기 순차 실행 → BuildValidationReport 생성
- **상수**: `static final int MAX_VALIDATORS = 16`
- **의존**: 151~180

### 182. BuildValidationReport — generateReport 실체화
- **파일**: build/validation/BuildValidationReport.java
- **작업**: `generateReport(List<BuildValidationResult> results)` — 검증 결과 집계 → 카테고리별 점수 + 총점
- **상수**: 없음
- **의존**: 181

### 183. BuildImprovementSuggester — suggest 실체화
- **파일**: build/validation/BuildImprovementSuggester.java
- **작업**: `suggest(BuildValidationReport report)` — 낮은 점수 항목 → 우선순위별 개선 제안 목록
- **상수**: `static final int MAX_SUGGESTIONS = 10`, `static final double SUGGESTION_THRESHOLD = 0.7`
- **의존**: 182

### 184. BuildRepairTaskGenerator — generateTasks 실체화
- **파일**: build/validation/BuildRepairTaskGenerator.java
- **작업**: `generateTasks(BuildValidationReport report)` — 검증 실패 항목 → 수리 태스크 큐 생성
- **상수**: `static final int MAX_REPAIR_TASKS = 32`
- **의존**: 182

### 185. BuildComparator — compare 실체화
- **파일**: build/validation/BuildComparator.java
- **작업**: `compare(BuildingData planA, BuildingData planB)` — 두 건물 블록 차이 목록 + 유사도 점수
- **상수**: `static final double SIMILARITY_THRESHOLD = 0.8`
- **의존**: 없음

### 186. BuildCostCalculator — calculateCost 실체화
- **파일**: build/validation/BuildCostCalculator.java
- **작업**: `calculateCost(BuildingData data)` — 블록별 가치 합산 → 총 건축 비용 + 소요 시간 추정
- **상수**: `static final double TIME_PER_BLOCK = 2.0`
- **의존**: 없음

### 187. AreaCalculator — calculateFloorArea 실체화
- **파일**: build/validation/AreaCalculator.java
- **작업**: `calculateFloorArea(BuildingData data)` — 층별 바닥 면적 계산 + 총 면적
- **상수**: 없음
- **의존**: 없음

### 188. BlockCounter — countByType 실체화
- **파일**: build/validation/BlockCounter.java
- **작업**: `countByType(BuildingData data)` — 블록 유형별 사용 수량 맵 생성
- **상수**: 없음
- **의존**: 없음

### 189. FloorCounter — countFloors 실체화
- **파일**: build/validation/FloorCounter.java
- **작업**: `countFloors(BuildingData data)` — 건물 층수 자동 감지 (바닥 블록 Y레벨 간격 기준)
- **상수**: `static final int FLOOR_HEIGHT_MIN = 3`, `static final int FLOOR_HEIGHT_MAX = 6`
- **의존**: 없음

### 190. TerrainAnalyzer — analyzeTerrain 실체화
- **파일**: build/validation/TerrainAnalyzer.java
- **작업**: `analyzeTerrain(BlockPos center, int radius)` — 경사도, 수원 근접, 바이옴, 지반 강도 종합 분석
- **상수**: `static final int TERRAIN_SAMPLE_POINTS = 16`
- **의존**: 없음

### 191. BuildQualityValidatorV2 — validateAll 실체화
- **파일**: build/validation/BuildQualityValidatorV2.java
- **작업**: `validateAll(BuildingData data)` — V2 종합 검증: 구조+미학+기능+안전 4축 점수
- **상수**: `static final double V2_PASS_THRESHOLD = 0.6`
- **의존**: 151, 153, 162, 156

### 192. BuildSecurityChecker — checkSecurity 실체화
- **파일**: build/security/BuildSecurityChecker.java
- **작업**: `checkSecurity(BuildingData data)` — 문 잠금, 벽 완전성, 몹 진입 경로, 조명 → 보안 점수
- **상수**: `static final double SECURITY_PASS = 0.7`
- **의존**: 154, 160

### 193. DefenseStructurePlanner — planDefenses 실체화
- **파일**: build/security/DefenseStructurePlanner.java
- **작업**: `planDefenses(BuildingData base)` — 건물 주변 방어 시설(벽/참호/조명) 배치 계획
- **상수**: `static final int DEFENSE_PERIMETER = 5`, `static final int TRENCH_DEPTH = 2`
- **의존**: 192

### 194. BuildSafetyChecker — checkOverallSafety 실체화
- **파일**: build/safety/BuildSafetyChecker.java
- **작업**: `checkOverallSafety(BuildingData data)` — 화재+침수+구조+몹스폰+폭발 위험 종합 안전 점수
- **상수**: `static final double SAFE_THRESHOLD = 0.8`
- **의존**: 158, 160, 178, 179

### 195. BuildInterruptHandler — handleInterrupt 실체화
- **파일**: build/safety/BuildInterruptHandler.java
- **작업**: `handleInterrupt(String interruptType)` — 전투/날씨/자원부족 등 중단 사유별 상태 저장 + 재개 조건 설정
- **상수**: `static final int INTERRUPT_COOLDOWN = 200`
- **의존**: 없음

### 196. BuildInterruptHandler — canResume
- **파일**: build/safety/BuildInterruptHandler.java
- **작업**: `canResume(long currentTick)` — 중단 후 재개 가능 여부 (위험 해소 + 쿨다운 경과)
- **상수**: 없음
- **의존**: 195

### 197. BuildValidationResult — toSummary 실체화
- **파일**: build/validation/BuildValidationResult.java
- **작업**: `toSummary()` — 검증 결과 → 카테고리, 점수, 통과여부 요약 데이터 객체
- **상수**: 없음
- **의존**: 없음

### 198. BuildValidationMetric — aggregate 실체화
- **파일**: build/validation/BuildValidationMetric.java
- **작업**: `aggregate(List<BuildValidationResult> results)` — 전체 검증 결과 → 평균/최소/최대 메트릭 계산
- **상수**: 없음
- **의존**: 197

### 199. SymmetryValidator — validateSymmetry 로직 강화
- **파일**: build/validation/SymmetryValidator.java
- **작업**: `validateSymmetry()` — 기존 로직에 Z축 대칭 + 대각선 대칭 검사 추가
- **상수**: `static final int DIAGONAL_TOLERANCE = 2`
- **의존**: 없음

### 200. SymmetryValidator — computeSymmetryScore
- **파일**: build/validation/SymmetryValidator.java
- **작업**: `computeSymmetryScore(BuildingData data)` — 대칭 블록 수 / 전체 블록 수 → 0.0~1.0 점수
- **상수**: `static final double GOOD_SYMMETRY = 0.85`
- **의존**: 199

---

## E. 자원 관리 최적화 (201-250)

### 201. 인벤토리 정리 — sortInventory
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `sortInventory()` — 아이템 유형별(도구/무기/블록/식량/기타) 슬롯 재배치 로직
- **상수**: `static final int TOOL_SLOT_START = 0`, `static final int BLOCK_SLOT_START = 9`, `static final int FOOD_SLOT_START = 27`
- **의존**: 없음

### 202. 인벤토리 정리 — compactStacks
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `compactStacks()` — 동일 아이템 분산 스택 합치기 → 빈 슬롯 최대화
- **상수**: `static final int STACK_SIZE = 64`
- **의존**: 201

### 203. 인벤토리 정리 — discardLowValue
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `discardLowValue(double inventoryFullness)` — 인벤토리 90%+ 시 저가치 아이템(조약돌/흙) 버리기 후보 결정
- **상수**: `static final double DISCARD_THRESHOLD = 0.9`, `static final int MIN_KEEP_COBBLE = 64`
- **의존**: 201

### 204. 자재 자동 조달 — autoSupplyMaterial
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `autoSupplyMaterial(String blockId, int needed)` — 상자 탐색 → 꺼내기 → 부족 시 채굴/제작 태스크 생성
- **상수**: `static final double SUPPLY_SEARCH_RADIUS = 32.0`
- **의존**: 013

### 205. 자재 자동 조달 — findNearestChest
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `findNearestChest(BlockPos from, String targetItem)` — 주변 상자 스캔 → 목표 아이템 포함 상자 좌표
- **상수**: `static final int MAX_CHEST_SCAN = 16`
- **의존**: 없음

### 206. 상자 분류 — categorizeChestContents
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `categorizeChestContents(BlockPos chestPos)` — 상자 내용물 → 카테고리별 수량 맵
- **상수**: `static final int CATEGORY_COUNT = 6`
- **의존**: 205

### 207. 상자 정리 — organizeChests
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `organizeChests(List<BlockPos> chests)` — 카테고리별 상자 분류 → 아이템 이동 계획
- **상수**: `static final int MAX_MOVES_PER_TICK = 4`
- **의존**: 206

### 208. 제작 체인 — planCraftingChain
- **파일**: build/BuildMaterialProvisioner.java
- **작업**: `planCraftingChain(String targetItem, int count)` — 최종 아이템 → 재료 역추적 → 제작 단계 목록
- **상수**: `static final int MAX_CHAIN_DEPTH = 5`
- **의존**: 없음

### 209. 제작 체인 — executeCraftingStep
- **파일**: build/BuildMaterialProvisioner.java
- **작업**: `executeCraftingStep(String item, int count)` — 단일 제작 단계 실행: 재료 확인 → 작업대 접근 → 제작
- **상수**: `static final double CRAFTING_SEARCH_RADIUS = 16.0`
- **의존**: 208

### 210. 제련 큐 — queueSmelting
- **파일**: build/BuildMaterialProvisioner.java
- **작업**: `queueSmelting(String rawItem, int count)` — 제련 큐 등록 + 화로 가용성 확인 + 연료 체크
- **상수**: `static final int SMELT_TIME_TICKS = 200`, `static final int MAX_SMELT_QUEUE = 64`
- **의존**: 없음

### 211. 제련 큐 — checkSmeltingProgress
- **파일**: build/BuildMaterialProvisioner.java
- **작업**: `checkSmeltingProgress()` — 진행 중 제련 완료 여부 확인 → 완료 아이템 수거
- **상수**: 없음
- **의존**: 210

### 212. 연료 관리 — checkFuelLevel
- **파일**: build/BuildMaterialProvisioner.java
- **작업**: `checkFuelLevel(BlockPos furnacePos)` — 화로 연료 잔량 확인 → 부족 시 연료 추가
- **상수**: `static final int COAL_BURN_TICKS = 1600`, `static final int LOW_FUEL_THRESHOLD = 400`
- **의존**: 210

### 213. 부족 경고 — checkMaterialShortage
- **파일**: build/BuildMaterialProvisioner.java
- **작업**: `checkMaterialShortage(Map<String,Integer> required)` — 부족 자재 목록 + 긴급도 계산
- **상수**: `static final double URGENT_SHORTAGE_RATIO = 0.2`
- **의존**: 013

### 214. 부족 경고 — suggestAlternativeSource
- **파일**: build/BuildMaterialProvisioner.java
- **작업**: `suggestAlternativeSource(String item)` — 부족 아이템 획득 방법(채굴/거래/제작) 제안
- **상수**: 없음
- **의존**: 213

### 215. 건축 자재 예측 — estimateMaterialNeed
- **파일**: build/BuildMaterialProvisioner.java
- **작업**: `estimateMaterialNeed(String structureType, int size)` — 구조 유형+크기 기반 필요 자재 예측
- **상수**: `static final double WALL_BLOCKS_PER_UNIT = 4.0`, `static final double ROOF_BLOCKS_PER_UNIT = 2.0`, `static final double FLOOR_BLOCKS_PER_UNIT = 1.0`
- **의존**: 없음

### 216. 건축 자재 예측 — trackActualUsage
- **파일**: build/BuildMaterialProvisioner.java
- **작업**: `trackActualUsage(String blockId)` — 실제 사용량 기록 → 예측 정확도 보정
- **상수**: `static final int USAGE_HISTORY_SIZE = 32`
- **의존**: 215

### 217. 재고 경고 시스템 — checkLowStock
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `checkLowStock(Map<String,Integer> inventory)` — 핵심 아이템 재고 임계값 이하 시 경고 목록
- **상수**: `static final int LOW_FOOD_THRESHOLD = 8`, `static final int LOW_TOOL_THRESHOLD = 1`, `static final int LOW_TORCH_THRESHOLD = 16`
- **의존**: 없음

### 218. 재고 경고 시스템 — prioritizeRestocking
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `prioritizeRestocking(List<String> lowItems)` — 부족 아이템 긴급도 순 정렬 (식량>도구>블록)
- **상수**: `static final int PRIORITY_FOOD = 3`, `static final int PRIORITY_TOOL = 2`, `static final int PRIORITY_BLOCK = 1`
- **의존**: 217

### 219. 재활용 — recycleBuildingBlocks
- **파일**: build/BuildCleanupController.java
- **작업**: `recycleBuildingBlocks(List<BlockPos> demolished)` — 철거 블록 → 인벤토리 회수 + 재사용 가능 판정
- **상수**: `static final double RECYCLE_RATE = 0.8`
- **의존**: 049

### 220. 자원 거리 최적화 — findClosestResource
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `findClosestResource(String resourceType, BlockPos from)` — 기억된 자원 위치 + POI → 최근접 자원
- **상수**: `static final double RESOURCE_SEARCH_MAX = 128.0`
- **의존**: 086

### 221. 자원 거리 최적화 — planGatherTrip
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `planGatherTrip(List<String> neededItems)` — 여러 자원 수집 최적 경로 (TSP 근사)
- **상수**: `static final int MAX_TRIP_STOPS = 5`
- **의존**: 220

### 222. 도구 제작 — shouldCraftTool
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `shouldCraftTool(String toolType, int currentDurability)` — 도구 교체/제작 필요 여부 판단
- **상수**: `static final double CRAFT_TOOL_THRESHOLD = 0.15`
- **의존**: 123

### 223. 도구 제작 — selectToolTier
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `selectToolTier(Map<String,Integer> availableMaterials)` — 보유 재료 기준 최고 등급 도구 선택
- **상수**: `static final int TIER_WOOD = 0`, `static final int TIER_STONE = 1`, `static final int TIER_IRON = 2`, `static final int TIER_DIAMOND = 3`, `static final int TIER_NETHERITE = 4`
- **의존**: 222

### 224. 식량 관리 — checkFoodLevel
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `checkFoodLevel(int currentFood)` — 배고픔 수치 기반 식량 섭취 필요 여부
- **상수**: `static final int EAT_THRESHOLD = 14`, `static final int CRITICAL_FOOD = 6`
- **의존**: 없음

### 225. 식량 관리 — selectBestFood
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `selectBestFood(List<String> availableFood)` — 포만도/포화도 최적 음식 선택
- **상수**: `static final double STEAK_VALUE = 8.0`, `static final double BREAD_VALUE = 5.0`, `static final double APPLE_VALUE = 4.0`
- **의존**: 224

### 226. 건축 자재 상자 — createMaterialChest
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `createMaterialChest(BlockPos buildSite)` — 건축 현장 인근 자재 상자 배치 위치 결정 + 배치
- **상수**: `static final int CHEST_OFFSET = 3`
- **의존**: 없음

### 227. 건축 자재 상자 — stockMaterialChest
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `stockMaterialChest(BlockPos chestPos, Map<String,Integer> materials)` — 예측 자재를 상자에 사전 적재
- **상수**: `static final int MAX_PRESTOCK_STACKS = 27`
- **의존**: 226

### 228. 자원 소모율 추적 — trackConsumptionRate
- **파일**: build/BuildMaterialProvisioner.java
- **작업**: `trackConsumptionRate(String item)` — 시간당 소모량 이동 평균 계산
- **상수**: `static final int CONSUMPTION_WINDOW = 12000`, `static final double SMOOTHING = 0.2`
- **의존**: 없음

### 229. 자원 소모율 추적 — estimateDepletion
- **파일**: build/BuildMaterialProvisioner.java
- **작업**: `estimateDepletion(String item, int currentStock)` — 현재 재고 / 소모율 → 고갈 예상 시간
- **상수**: 없음
- **의존**: 228

### 230. 무기 관리 — checkWeaponDurability
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `checkWeaponDurability(int durability, int maxDurability)` — 무기 내구도 경고 + 교체 필요 여부
- **상수**: `static final double WEAPON_WARNING = 0.15`
- **의존**: 123

### 231. 갑옷 관리 — checkArmorDurability
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `checkArmorDurability()` — 4부위 갑옷 내구도 검사 → 수리/교체 필요 부위 목록
- **상수**: `static final double ARMOR_WARNING = 0.2`
- **의존**: 123

### 232. 자원 우선순위 — calculateResourcePriority
- **파일**: build/BuildMaterialProvisioner.java
- **작업**: `calculateResourcePriority(String item, double depletionRate)` — 고갈 속도 + 대체 불가능성 → 우선순위 점수
- **상수**: `static final double IRREPLACEABLE_BONUS = 2.0`
- **의존**: 229

### 233. 자원 교환 — shouldTrade
- **파일**: build/BuildMaterialProvisioner.java
- **작업**: `shouldTrade(String excess, String needed)` — 과잉 자원 → 부족 자원 교환 수익성 판단
- **상수**: `static final double TRADE_PROFIT_MIN = 1.5`
- **의존**: 없음

### 234. 경험치 관리 — shouldRepairWithAnvil
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `shouldRepairWithAnvil(int xpLevel, int repairCost)` — 경험치 레벨 vs 모루 수리 비용 비교
- **상수**: `static final int MIN_XP_FOR_REPAIR = 5`
- **의존**: 없음

### 235. 인챈트 우선순위 — prioritizeEnchantment
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `prioritizeEnchantment(String toolType)` — 도구별 최우선 인챈트 결정 (곡괭이→효율, 검→날카로움)
- **상수**: `static final int ENCHANT_MIN_XP = 15`
- **의존**: 없음

### 236. 자동 보충 — scheduleResupply
- **파일**: build/supply/MaterialAutoSupplier.java
- **작업**: `scheduleResupply(Map<String,Integer> lowStock)` — 부족 아이템 보충 스케줄 생성 (긴급도순)
- **상수**: `static final int RESUPPLY_INTERVAL = 6000`
- **의존**: 217, 218

### 237. 건축 비용 추적 — trackBuildCost
- **파일**: build/progress/BuildProfiler.java
- **작업**: `trackBuildCost(String blockId, int count)` — 건축 중 실제 사용 자재 기록
- **상수**: 없음
- **의존**: 없음

### 238. 건축 비용 추적 — getBuildCostSummary
- **파일**: build/progress/BuildProfiler.java
- **작업**: `getBuildCostSummary()` — 누적 자재 사용량 요약 맵
- **상수**: 없음
- **의존**: 237

### 239. 건축 속도 제어 — adjustBuildSpeed
- **파일**: build/progress/BuildSpeedController.java
- **작업**: `adjustBuildSpeed(double tps, double inventoryFullness)` — TPS 낮으면 속도 감소, 자재 풍부하면 증가
- **상수**: `static final double NORMAL_TPS = 20.0`, `static final double SLOW_TPS_THRESHOLD = 15.0`, `static final int MIN_BLOCKS_PER_TICK = 1`, `static final int MAX_BLOCKS_PER_TICK = 5`
- **의존**: 없음

### 240. 건축 진행 보고 — reportProgress
- **파일**: build/progress/BuildProgressReporter.java
- **작업**: `reportProgress(int placed, int total, long elapsed)` — 진행률 + 예상 잔여 시간 계산
- **상수**: `static final int REPORT_INTERVAL_TICKS = 1200`
- **의존**: 없음

### 241. 건축 로그 — logEvent
- **파일**: build/progress/BuildLog.java
- **작업**: `logEvent(String eventType, String detail)` — 건축 이벤트 기록 + 최대 로그 수 제한
- **상수**: `static final int MAX_LOG_ENTRIES = 256`
- **의존**: 없음

### 242. 건축 프로파일러 — startProfile
- **파일**: build/progress/BuildProfiler.java
- **작업**: `startProfile(String buildName)` — 빌드 시작 시간 + 초기 자원 스냅샷 기록
- **상수**: 없음
- **의존**: 없음

### 243. 건축 프로파일러 — endProfile
- **파일**: build/progress/BuildProfiler.java
- **작업**: `endProfile()` — 빌드 완료 시간 + 최종 자원 스냅샷 → 소요 시간/자원 차이 보고
- **상수**: 없음
- **의존**: 242

### 244. 건축 큐 — enqueue
- **파일**: build/queue/BuildQueue.java
- **작업**: `enqueue(BuildTask task)` — 우선순위 기반 큐 삽입 + 최대 큐 크기 제한
- **상수**: `static final int MAX_QUEUE_SIZE = 16`
- **의존**: 없음

### 245. 건축 큐 — dequeue
- **파일**: build/queue/BuildQueue.java
- **작업**: `dequeue()` — 최고 우선순위 태스크 반환 + 큐에서 제거
- **상수**: 없음
- **의존**: 244

### 246. 건축 스케줄러 — schedule
- **파일**: build/queue/BuildScheduler.java
- **작업**: `schedule(List<BuildTask> tasks)` — 의존성 그래프 기반 실행 순서 결정 (위상 정렬)
- **상수**: `static final int MAX_CONCURRENT = 1`
- **의존**: 244

### 247. 건축 태스크 — execute
- **파일**: build/queue/BuildTask.java
- **작업**: `execute()` — 태스크 실행: 자재 확인 → 블록 배치 → 완료 콜백
- **상수**: `static final int TASK_TIMEOUT_TICKS = 6000`
- **의존**: 244

### 248. 건축 되돌리기 — undo
- **파일**: build/progress/BuildUndoManager.java
- **작업**: `undo(int steps)` — 최근 N단계 배치 블록 역순 제거 + 원본 블록 복원
- **상수**: `static final int MAX_UNDO_STEPS = 32`, `static final int UNDO_BATCH = 16`
- **의존**: 없음

### 249. 건축 상태 직렬화 — serialize
- **파일**: build/progress/BuildStateSerializer.java
- **작업**: `serialize(BuildState state)` — BuildState → NBT 맵 변환 + 버전 태그
- **상수**: `static final int STATE_VERSION = 1`
- **의존**: 없음

### 250. 건축 상태 직렬화 — deserialize
- **파일**: build/progress/BuildStateSerializer.java
- **작업**: `deserialize(Map<String,Object> nbtData)` — NBT 맵 → BuildState 복원 + 버전 호환
- **상수**: 없음
- **의존**: 249

---

## F. 건축 학습 (251-280)

### 251. 플레이어 스타일 분석 — analyzeBlockFrequency
- **파일**: build/learning/BuildingTypeLearner.java
- **작업**: `analyzeBlockFrequency(List<String> recentBlocks)` — 최근 배치 블록 빈도 분석 → 선호 재질 프로필
- **상수**: `static final int FREQUENCY_WINDOW = 500`
- **의존**: 없음

### 252. 플레이어 스타일 분석 — detectArchitecturalStyle
- **파일**: build/learning/BuildingTypeLearner.java
- **작업**: `detectArchitecturalStyle(Map<String,Integer> blockFreq)` — 블록 빈도 → 중세/모던/오두막 등 스타일 분류
- **상수**: `static final double STYLE_CONFIDENCE_MIN = 0.6`
- **의존**: 251

### 253. 플레이어 스타일 분석 — trackSizePreference
- **파일**: build/learning/BuildingTypeLearner.java
- **작업**: `trackSizePreference(int width, int height, int depth)` — 건물 크기 선호 이동 평균 갱신
- **상수**: `static final double SIZE_SMOOTHING = 0.15`
- **의존**: 없음

### 254. 바이옴 적응 — learnBiomePreference
- **파일**: build/learning/BuildingTypeLearner.java
- **작업**: `learnBiomePreference(String biomeId, String chosenStyle)` — 바이옴별 선택 스타일 기록 → 선호 맵
- **상수**: `static final int MAX_BIOME_RECORDS = 32`
- **의존**: 252

### 255. 바이옴 적응 — suggestForBiome
- **파일**: build/learning/BuildingTypeLearner.java
- **작업**: `suggestForBiome(String biomeId)` — 바이옴 선호 기록 → 추천 스타일. 기록 부족 시 기본값
- **상수**: 없음
- **의존**: 254

### 256. 실수 패턴 학습 — recordMistake
- **파일**: build/human/BuildMistakeHandler.java
- **작업**: `recordMistake(String mistakeType, BlockPos pos)` — 실수 유형+위치 기록 + 빈도 집계
- **상수**: `static final int MAX_MISTAKE_RECORDS = 128`
- **의존**: 없음

### 257. 실수 패턴 학습 — getMistakeFrequency
- **파일**: build/human/BuildMistakeHandler.java
- **작업**: `getMistakeFrequency(String mistakeType)` — 실수 유형별 발생 빈도 반환
- **상수**: 없음
- **의존**: 256

### 258. 실수 자동 수정 — autoCorrectMistake
- **파일**: build/human/BuildMistakeHandler.java
- **작업**: `autoCorrectMistake(String mistakeType, BlockPos pos)` — 빈도 높은 실수 자동 수정 (블록 교체/추가/제거)
- **상수**: `static final int AUTO_CORRECT_THRESHOLD = 3`
- **의존**: 256, 257

### 259. 피로 추적 — updateFatigue
- **파일**: build/human/FatigueTracker.java
- **작업**: `updateFatigue(long sessionTicks)` — 세션 길이 → 피로도 계산 (0.0~1.0)
- **상수**: `static final double FATIGUE_RATE = 0.00005`, `static final double MAX_FATIGUE = 1.0`
- **의존**: 없음

### 260. 피로 작업 보정 — modifyWorkRate
- **파일**: build/human/FatigueWorkModifier.java
- **작업**: `modifyWorkRate(double baserate, double fatigue)` — 피로도 비례 작업 속도 감소
- **상수**: `static final double MIN_WORK_RATE = 0.3`, `static final double FATIGUE_IMPACT = 0.7`
- **의존**: 259

### 261. 피로 회복 — recoverFatigue
- **파일**: build/human/FatigueRecovery.java
- **작업**: `recoverFatigue(double currentFatigue, boolean isResting)` — 휴식 시 빠른 회복, 비휴식 시 느린 회복
- **상수**: `static final double REST_RECOVERY_RATE = 0.001`, `static final double IDLE_RECOVERY_RATE = 0.0002`
- **의존**: 259

### 262. 피로 한숨 — shouldSigh
- **파일**: build/human/FatigueSighEmitter.java
- **작업**: `shouldSigh(double fatigue)` — 피로 0.7+ 시 한숨 이벤트 발생 확률 계산
- **상수**: `static final double SIGH_FATIGUE_MIN = 0.7`, `static final double SIGH_PROBABILITY = 0.02`
- **의존**: 259

### 263. 채굴 실수 — handleMiningMistake
- **파일**: build/human/MiningMistakeHandler.java
- **작업**: `handleMiningMistake(String mistakeType)` — 채굴 실수(잘못된 블록, 도구 낭비) 기록 + 학습
- **상수**: `static final int MAX_MINING_MISTAKES = 64`
- **의존**: 없음

### 264. 채집 실수 — handleGatherMistake
- **파일**: build/human/GatherMistakeHandler.java
- **작업**: `handleGatherMistake(String mistakeType)` — 채집 실수 기록 + 빈도별 회피 로직 학습
- **상수**: `static final int MAX_GATHER_MISTAKES = 64`
- **의존**: 없음

### 265. 건축 스타일 진화 — evolveStyle
- **파일**: build/evolution/AestheticEvaluator.java
- **작업**: `evolveStyle(double qualityScore, String currentStyle)` — 품질 점수 기반 스타일 개선 방향 결정
- **상수**: `static final double EVOLUTION_THRESHOLD = 0.7`
- **의존**: 018

### 266. 미학 평가 — evaluateBuilding
- **파일**: build/evolution/AestheticEvaluator.java
- **작업**: `evaluateBuilding(BuildingData data)` — 비율+색상+디테일+환경 조화 종합 미학 점수
- **상수**: `static final double ENV_HARMONY_WEIGHT = 0.15`
- **의존**: 162

### 267. 건물 업그레이드 — planUpgrade
- **파일**: build/evolution/BuildingUpgrader.java
- **작업**: `planUpgrade(BuildingData data, double budget)` — 예산 내 최대 효과 업그레이드 블록 선택
- **상수**: `static final double UPGRADE_ROI_MIN = 0.5`
- **의존**: 024

### 268. 방어 업그레이드 — upgradeDefenses
- **파일**: build/evolution/DefenseUpgrader.java
- **작업**: `upgradeDefenses(BuildingData data)` — 기존 방어 구조물 → 상위 재질 교체 + 추가 시설 계획
- **상수**: `static final int DEFENSE_UPGRADE_TIERS = 3`
- **의존**: 056

### 269. 환경 개선 — improveEnvironment
- **파일**: build/evolution/EnvironmentImprover.java
- **작업**: `improveEnvironment(BlockPos center, int radius)` — 주변 조명+경로+정원 추가 계획
- **상수**: `static final int IMPROVEMENT_RADIUS = 8`
- **의존**: 없음

### 270. 지하 확장 — planUnderground
- **파일**: build/evolution/UndergroundExpander.java
- **작업**: `planUnderground(BuildingData data)` — 기존 건물 아래 지하실 확장 좌표 계산
- **상수**: `static final int BASEMENT_DEPTH = 4`, `static final int BASEMENT_MARGIN = 1`
- **의존**: 없음

### 271. 지하 굴착 — digBasement
- **파일**: build/evolution/BasementDigger.java
- **작업**: `digBasement(BlockPos buildingBase, int width, int depth)` — 기초 아래 굴착 + 벽/바닥 마감
- **상수**: `static final int DIG_BATCH = 16`
- **의존**: 270

### 272. 건물 연결 — connectBuildings
- **파일**: build/evolution/BuildingConnector.java
- **작업**: `connectBuildings(BlockPos buildA, BlockPos buildB)` — 두 건물 간 복도/다리 경로 계산 + 블록 목록
- **상수**: `static final int CORRIDOR_WIDTH = 3`, `static final int CORRIDOR_HEIGHT = 3`
- **의존**: 없음

### 273. 기능실 추가 — addFunctionalRoom
- **파일**: build/evolution/FunctionalRoomAdder.java
- **작업**: `addFunctionalRoom(BuildingData data, String roomType)` — 기존 건물에 방 추가 (창고/대장간/마법부여)
- **상수**: `static final int MIN_FUNC_ROOM_SIZE = 5`
- **의존**: 008

### 274. 주민 주택 계획 — planHousing
- **파일**: build/evolution/VillagerHousingPlanner.java
- **작업**: `planHousing(int villagerCount)` — 주민 수 기반 주택 수/크기 계획 + 직업 블록 배치
- **상수**: `static final int HOUSE_PER_VILLAGER = 1`, `static final int MIN_HOUSE_SIZE = 5`
- **의존**: 026

### 275. 축제 장식 — addFestiveDecor
- **파일**: build/evolution/FestiveDecorator.java
- **작업**: `addFestiveDecor(BuildingData data, String occasion)` — 이벤트별 장식 블록 배치 (랜턴, 배너 등)
- **상수**: `static final int MAX_DECOR_BLOCKS = 32`
- **의존**: 없음

### 276. 보안 계획 — planSecurity
- **파일**: build/evolution/SecurityPlanner.java
- **작업**: `planSecurity(BuildingData data)` — 철문+레드스톤 잠금+함정 배치 계획
- **상수**: `static final int MAX_SECURITY_FEATURES = 8`
- **의존**: 192

### 277. 확장 계획 — planExpansion
- **파일**: build/evolution/ExpansionPlan.java
- **작업**: `planExpansion(BuildingData data, String direction)` — 방향별 확장 가능 여부 + 블록 목록
- **상수**: `static final int MAX_EXPANSION_SIZE = 16`
- **의존**: 008

### 278. 건물 축소 — buildingScale
- **파일**: build/scale/BuildingScaler.java
- **작업**: `scaleBuilding(BuildingData data, double factor)` — 건물 크기 배율 변경 (블록 좌표 스케일링)
- **상수**: `static final double MIN_SCALE = 0.5`, `static final double MAX_SCALE = 3.0`
- **의존**: 없음

### 279. 구조 스케일러 — scaleStructure
- **파일**: build/scale/StructureScaler.java
- **작업**: `scaleStructure(List<BlockPos> blocks, double factor, BlockPos center)` — 중심점 기준 좌표 스케일
- **상수**: 없음
- **의존**: 278

### 280. 건축 추천 — recommend
- **파일**: build/planning/BuildRecommender.java
- **작업**: `recommend(String biomeId, int playerLevel, List<String> existingBuilds)` — 바이옴+레벨+기존 건물 기반 다음 건축 추천
- **상수**: `static final int BEGINNER_LEVEL = 5`, `static final int INTERMEDIATE_LEVEL = 15`, `static final int ADVANCED_LEVEL = 30`
- **의존**: 255

---

## G. 환경 적응 & 성능 (281-300)

### 281. 날씨 대응 — shouldPauseBuild
- **파일**: build/safety/BuildSafetyChecker.java
- **작업**: `shouldPauseBuild(String weatherType)` — 뇌우 시 높은 곳 건축 중단, 비 시 레드스톤 작업 중단
- **상수**: `static final int THUNDER_HEIGHT_LIMIT = 128`
- **의존**: 없음

### 282. 날씨 대응 — adjustForRain
- **파일**: build/safety/BuildSafetyChecker.java
- **작업**: `adjustForRain(BuildingData data)` — 비 노출 영역 방수 블록 우선 배치 전략
- **상수**: `static final String WATERPROOF_DEFAULT = "minecraft:stone_bricks"`
- **의존**: 281

### 283. 시간대 스케줄 — getDaylightPriority
- **파일**: build/queue/BuildScheduler.java
- **작업**: `getDaylightPriority(long dayTick)` — 낮=지상 건축, 밤=실내/지하 작업 우선순위 조정
- **상수**: `static final long DAY_START = 0`, `static final long NIGHT_START = 13000`, `static final long DAY_LENGTH = 24000`
- **의존**: 246

### 284. 시간대 스케줄 — shouldShelter
- **파일**: build/queue/BuildScheduler.java
- **작업**: `shouldShelter(long dayTick, double dangerLevel)` — 밤+위험 시 은신처 복귀 판단
- **상수**: `static final double NIGHT_DANGER_THRESHOLD = 0.4`
- **의존**: 283

### 285. 바이옴 건축 조정 — adjustForDesert
- **파일**: build/material/BiomeMaterialSelector.java
- **작업**: `adjustForDesert(BlockPos pos)` — 사막: 사암 기본 + 선인장 울타리 + 그늘 구조 추가
- **상수**: `static final String DESERT_WALL = "minecraft:sandstone"`, `static final String DESERT_SHADE = "minecraft:orange_terracotta"`
- **의존**: 036

### 286. 바이옴 건축 조정 — adjustForSnow
- **파일**: build/material/BiomeMaterialSelector.java
- **작업**: `adjustForSnow(BlockPos pos)` — 설원: 급경사 지붕 + 가문비 + 화로 필수 배치
- **상수**: `static final double SNOW_ROOF_PITCH = 1.5`, `static final String SNOW_WALL = "minecraft:spruce_planks"`
- **의존**: 036

### 287. 바이옴 건축 조정 — adjustForJungle
- **파일**: build/material/BiomeMaterialSelector.java
- **작업**: `adjustForJungle(BlockPos pos)` — 정글: 고상식 건물 + 정글나무 + 넓은 처마
- **상수**: `static final int STILTS_HEIGHT = 3`, `static final String JUNGLE_WALL = "minecraft:jungle_planks"`
- **의존**: 036

### 288. 바이옴 건축 조정 — adjustForSwamp
- **파일**: build/material/BiomeMaterialSelector.java
- **작업**: `adjustForSwamp(BlockPos pos)` — 늪지: 방수 기초 + 참나무 + 높은 바닥
- **상수**: `static final int SWAMP_ELEVATION = 2`, `static final String SWAMP_FOUNDATION = "minecraft:stone_bricks"`
- **의존**: 036

### 289. 건축 시뮬레이션 — simulate
- **파일**: build/planning/BuildSimulator.java
- **작업**: `simulate(BuildingData plan)` — 건축 계획 사전 검증: 자재 충분성 + 시간 추정 + 위험 요소
- **상수**: `static final int SIMULATION_TICK_LIMIT = 100`
- **의존**: 215, 194

### 290. 건축 시뮬레이션 — estimateTime
- **파일**: build/planning/BuildSimulator.java
- **작업**: `estimateTime(int totalBlocks, double workRate)` — 총 블록 수 / 작업 속도 → 예상 소요 틱
- **상수**: `static final double DEFAULT_WORK_RATE = 2.0`
- **의존**: 289

### 291. 지형 평탄화 — flattenTerrain
- **파일**: build/planning/TerrainFlattener.java
- **작업**: `flattenTerrain(BlockPos center, int width, int depth)` — 목표 Y 계산 → 돌출 제거 + 함몰 채우기
- **상수**: `static final int FLATTEN_BATCH = 32`
- **의존**: 029

### 292. 지하 기지 계획 — planUndergroundBase
- **파일**: build/planning/UndergroundBasePlanner.java
- **작업**: `planUndergroundBase(BlockPos entrance, int size)` — 지하 기지 방 배치 + 통로 + 환기구 계획
- **상수**: `static final int BASE_DEPTH = 10`, `static final int VENT_INTERVAL = 8`
- **의존**: 270

### 293. 방 연결 그래프 — buildGraph
- **파일**: build/planning/RoomConnectivityGraph.java
- **작업**: `buildGraph(List<BlockPos> rooms, List<BlockPos> doors)` — 방+문 → 연결 그래프 구축
- **상수**: `static final int MAX_GRAPH_NODES = 32`
- **의존**: 035

### 294. 방 연결 그래프 — isFullyConnected
- **파일**: build/planning/RoomConnectivityGraph.java
- **작업**: `isFullyConnected()` — 모든 방이 도달 가능한지 확인 (연결 컴포넌트 = 1)
- **상수**: 없음
- **의존**: 293

### 295. 건축 방향 결정 — decideBestOrientation
- **파일**: build/planning/BuildOrientationDecider.java
- **작업**: `decideBestOrientation(BlockPos site, String biomeId)` — 태양 방향 + 지형 + 바람(바이옴) → 최적 방향
- **상수**: `static final int ORIENTATION_SAMPLES = 4`
- **의존**: 016

### 296. 건축 시각화 — generatePreview
- **파일**: build/planning/BuildPlanVisualizer.java
- **작업**: `generatePreview(BuildingData plan)` — 건축 계획 → 층별 블록 맵 미리보기 데이터
- **상수**: `static final int PREVIEW_MAX_LAYERS = 16`
- **의존**: 없음

### 297. 자재 조달 계획 — planProcurement
- **파일**: build/planning/MaterialProcurementPlanner.java
- **작업**: `planProcurement(Map<String,Integer> needed, Map<String,Integer> have)` — 부족분 조달 계획: 채굴/제작/구매 분류
- **상수**: `static final int PROCUREMENT_PLAN_MAX = 16`
- **의존**: 213

### 298. 성능 데이터 — collectBuildMetrics
- **파일**: build/progress/BuildProfiler.java
- **작업**: `collectBuildMetrics()` — 틱당 블록 배치 수 + 평균 배치 시간 + 대기 시간 메트릭
- **상수**: `static final int METRIC_WINDOW = 1200`
- **의존**: 237

### 299. 성능 데이터 — detectBottleneck
- **파일**: build/progress/BuildProfiler.java
- **작업**: `detectBottleneck()` — 메트릭 분석 → 병목 원인(자재부족/경로탐색/TPS) 식별
- **상수**: `static final double BOTTLENECK_THRESHOLD = 0.5`
- **의존**: 298

### 300. 성능 최적화 — optimizeBuildPlan
- **파일**: build/progress/BuildProfiler.java
- **작업**: `optimizeBuildPlan(BuildingData plan)` — 병목 기반 건축 순서 재배치: 근접 블록 우선 + 자재 그룹핑
- **상수**: `static final int OPTIMIZATION_RADIUS = 4`
- **의존**: 299

# CODEX2 메가 지시서 V2 (001-300)

## 절대 규칙
1. 질문하지 마라. 판단이 안 되면 가장 안전한 방향으로 구현하라.
2. RegistryLexicon에 키워드 추가 금지. coordination/RULE_REGISTRY_LEXICON.md 참고.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox 제한). 컴파일 에러 방지에 집중: import 확인, 타입 일치, 존재하는 메서드만 호출. float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: build/*, gather/GatherController, memory/MemorySystem
6. 하드코딩 금지 — static final 상수.
7. 멈추지 마라. 하나 끝나면 다음으로.
8. 에러 시 스스로 해결. 못 하면 TODO 주석 남기고 다음으로.

---

## 메가 체크리스트
- [x] A-001 ~ A-050: 건축 미학
- [x] B-051 ~ B-100: 건축 대형 프로젝트
- [x] C-101 ~ C-140: 채굴 최적화
- [x] D-141 ~ D-190: 메모리 지능
- [x] E-191 ~ E-240: 자원 관리 AI
- [x] F-241 ~ F-280: 건축 학습
- [x] G-281 ~ G-300: 환경 마스터

---

## A. 건축 미학 (001-050)

### 001. [x] [바이옴 인식 MaterialPalette 자동 선택]
- **파일**: `src/main/java/dev/aicompanion/mod/build/material/BiomeMaterialSelector.java`
- **추가**: `BiomeMaterialSelector` 클래스 생성, `selectPalette(String biomeId)` — 바이옴별 최적 MaterialPalette 자동 반환
- **상수**: `BIOME_PLAINS = "minecraft:plains"`, `BIOME_FOREST = "minecraft:forest"`, `BIOME_DESERT = "minecraft:desert"`, `BIOME_TAIGA = "minecraft:taiga"`
- **테스트**: `BiomeMaterialSelectorTest.testPaletteByBiome()`
- **의존**: 없음

### 002. [x] [바이옴별 벽 재질 매핑]
- **파일**: `src/main/java/dev/aicompanion/mod/build/material/BiomeMaterialSelector.java`
- **추가**: `getWallMaterial(String biomeId)` — 바이옴별 벽 재질 (숲=참나무, 사막=사암, 타이가=가문비)
- **상수**: `WALL_PLAINS = "minecraft:cobblestone"`, `WALL_FOREST = "minecraft:oak_planks"`, `WALL_DESERT = "minecraft:sandstone"`, `WALL_TAIGA = "minecraft:spruce_planks"`
- **테스트**: `BiomeMaterialSelectorTest.testWallMaterialByBiome()`
- **의존**: 001

### 003. [x] [바이옴별 지붕 재질 매핑]
- **파일**: `src/main/java/dev/aicompanion/mod/build/material/BiomeMaterialSelector.java`
- **추가**: `getRoofMaterial(String biomeId)` — 바이옴별 지붕 재질 반환
- **상수**: `ROOF_PLAINS = "minecraft:oak_stairs"`, `ROOF_FOREST = "minecraft:dark_oak_stairs"`, `ROOF_DESERT = "minecraft:sandstone_stairs"`, `ROOF_TAIGA = "minecraft:spruce_stairs"`
- **테스트**: `BiomeMaterialSelectorTest.testRoofMaterialByBiome()`
- **의존**: 001

### 004. [x] [대칭성 검증기]
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/SymmetryValidator.java`
- **추가**: `SymmetryValidator` 클래스 생성, `validateSymmetry(BlockPos center, List<BlockPos> placedBlocks, String axis)` — 지정 축 기준 대칭 여부 검증
- **상수**: `SYMMETRY_TOLERANCE = 1`, `AXIS_X = "x"`, `AXIS_Z = "z"`
- **테스트**: `SymmetryValidatorTest.testSymmetryValidation()`
- **의존**: 없음

### 005. [x] [대칭 위반 자동 수정]
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/SymmetryValidator.java`
- **추가**: `fixAsymmetry(BlockPos center, List<BlockPos> placedBlocks, String axis)` — 대칭 위반 블록 위치 수정 제안 목록 반환
- **상수**: `MAX_FIX_BLOCKS = 20`
- **테스트**: `SymmetryValidatorTest.testAsymmetryFix()`
- **의존**: 004

### 006. [x] [실내 장식 배치 — 테이블]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/FurniturePlacer.java`
- **추가**: `placeTable(BlockPos roomCenter, int roomWidth, int roomDepth)` — 방 크기에 맞는 테이블(울타리+압력판) 배치 위치 계산 (기존 클래스 확장)
- **상수**: `TABLE_MIN_ROOM_SIZE = 5`, `TABLE_CENTER_OFFSET = 1`
- **테스트**: `FurniturePlacerTest.testTablePlacement()`
- **의존**: 없음

### 007. [x] [실내 장식 배치 — 의자]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/FurniturePlacer.java`
- **추가**: `placeChairs(BlockPos tablePos, int chairCount)` — 테이블 주변 의자(계단 블록) 배치 위치 계산
- **상수**: `MAX_CHAIRS = 4`, `CHAIR_BLOCK = "minecraft:oak_stairs"`
- **테스트**: `FurniturePlacerTest.testChairPlacement()`
- **의존**: 006

### 008. [x] [실내 장식 배치 — 선반]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/FurniturePlacer.java`
- **추가**: `placeShelves(BlockPos wallPos, String wallDirection, int shelfCount)` — 벽면 선반(반블록) 배치
- **상수**: `SHELF_HEIGHT = 2`, `SHELF_BLOCK = "minecraft:oak_slab"`
- **테스트**: `FurniturePlacerTest.testShelfPlacement()`
- **의존**: 없음

### 009. [x] [가구 충돌 검사기]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/FurnitureCollisionChecker.java`
- **추가**: `FurnitureCollisionChecker` 클래스 생성, `hasCollision(BlockPos furniturePos, List<BlockPos> existingFurniture)` — 가구 배치 충돌 검사
- **상수**: `FURNITURE_MIN_SPACING = 1`
- **테스트**: `FurnitureCollisionCheckerTest.testCollisionDetection()`
- **의존**: 없음

### 010. [x] [가구 통행로 확보 검사]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/FurnitureCollisionChecker.java`
- **추가**: `hasWalkway(BlockPos doorPos, List<BlockPos> furniture, int roomWidth)` — 문~가구 사이 통행로 확보 여부 검사
- **상수**: `MIN_WALKWAY_WIDTH = 1`
- **테스트**: `FurnitureCollisionCheckerTest.testWalkwayCheck()`
- **의존**: 009

### 011. [x] [창문 패턴 다양성 생성기]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/WindowPlacer.java`
- **추가**: `selectWindowPattern(int wallLength, String architecturalStyle)` — 벽 길이와 건축 스타일에 맞는 창문 패턴 반환 (기존 클래스 확장)
- **상수**: `PATTERN_SINGLE = "window.single"`, `PATTERN_DOUBLE = "window.double"`, `PATTERN_ARCH = "window.arch"`, `WINDOW_SPACING = 3`
- **테스트**: `WindowPlacerTest.testWindowPatternSelection()`
- **의존**: 없음

### 012. [x] [색상 조화 검증 — 팔레트 내 색상 조합]
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/ColorCoordinationChecker.java`
- **추가**: `ColorCoordinationChecker` 클래스 생성, `isColorCoordinated(MaterialPalette palette)` — 팔레트 내 블록 색상 조화 검증
- **상수**: `MAX_COLOR_CONTRAST = 3`, `COLOR_HARMONY_THRESHOLD = 0.6F`
- **테스트**: `ColorCoordinationCheckerTest.testColorCoordination()`
- **의존**: 없음

### 013. [x] [색상 부조화 대체 제안]
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/ColorCoordinationChecker.java`
- **추가**: `suggestAlternative(String blockType, MaterialPalette palette)` — 부조화 블록에 대한 대체 블록 제안
- **상수**: `MAX_ALTERNATIVES = 3`
- **테스트**: `ColorCoordinationCheckerTest.testAlternativeSuggestion()`
- **의존**: 012

### 014. [x] [건축 스타일 열거형]
- **파일**: `src/main/java/dev/aicompanion/mod/build/style/ArchitecturalStyle.java`
- **추가**: `ArchitecturalStyle` 열거형 생성 — MEDIEVAL, MODERN, RUSTIC, ASIAN 건축 스타일 정의
- **상수**: `enum ArchitecturalStyle { MEDIEVAL, MODERN, RUSTIC, ASIAN }`, 각 스타일별 특징 메타데이터
- **테스트**: `ArchitecturalStyleTest.testStyleDefinition()`
- **의존**: 없음

### 015. [x] [스타일별 팔레트 자동 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/build/style/ArchitecturalStyle.java`
- **추가**: `getDefaultPalette(ArchitecturalStyle style)` — 건축 스타일별 기본 MaterialPalette 반환
- **상수**: `MEDIEVAL_WALL = "minecraft:stone_bricks"`, `MODERN_WALL = "minecraft:quartz_block"`, `RUSTIC_WALL = "minecraft:oak_log"`, `ASIAN_WALL = "minecraft:dark_oak_planks"`
- **테스트**: `ArchitecturalStyleTest.testStylePalette()`
- **의존**: 014

### 016. [x] [정원 레이아웃 생성기]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/GardenDesigner.java`
- **추가**: `generateLayout(int width, int depth, String gardenStyle)` — 정원 레이아웃 생성 (꽃밭/나무/통로 배치) (기존 클래스 확장)
- **상수**: `GARDEN_STYLE_FORMAL = "garden.formal"`, `GARDEN_STYLE_WILD = "garden.wild"`, `GARDEN_STYLE_ZEN = "garden.zen"`, `MIN_GARDEN_SIZE = 5`
- **테스트**: `GardenDesignerTest.testGardenLayout()`
- **의존**: 없음

### 017. [x] [정원 식물 다양성 보장]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/GardenDesigner.java`
- **추가**: `ensurePlantDiversity(List<String> selectedPlants, String biomeId)` — 바이옴에 맞는 다양한 식물 선택 보장
- **상수**: `MIN_PLANT_TYPES = 3`, `MAX_SAME_PLANT_RATIO = 0.4F`
- **테스트**: `GardenDesignerTest.testPlantDiversity()`
- **의존**: 016

### 018. [x] [통로 블록 패턴 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/PathBuilder.java`
- **추가**: `generatePathPattern(int length, String pathStyle)` — 통로 블록 패턴 (일자/지그재그/곡선) 생성 (기존 클래스 확장)
- **상수**: `PATH_STRAIGHT = "path.straight"`, `PATH_ZIGZAG = "path.zigzag"`, `PATH_CURVED = "path.curved"`, `PATH_BLOCK = "minecraft:gravel"`
- **테스트**: `PathBuilderTest.testPathPatternGeneration()`
- **의존**: 없음

### 019. [x] [통로 조명 자동 배치]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/PathBuilder.java`
- **추가**: `placePathLighting(List<BlockPos> pathBlocks, int lightInterval)` — 통로를 따라 조명 자동 배치
- **상수**: `DEFAULT_LIGHT_INTERVAL = 5`, `PATH_LIGHT_BLOCK = "minecraft:lantern"`
- **테스트**: `PathBuilderTest.testPathLighting()`
- **의존**: 018

### 020. [x] [조명 미학 — 랜턴 vs 횃불 배치]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/LightingPlanner.java`
- **추가**: `selectLightSource(ArchitecturalStyle style, boolean isExterior)` — 건축 스타일과 위치에 맞는 조명 선택 (기존 클래스 확장)
- **상수**: `LIGHT_MEDIEVAL_INTERIOR = "minecraft:lantern"`, `LIGHT_MODERN_INTERIOR = "minecraft:sea_lantern"`, `LIGHT_RUSTIC_EXTERIOR = "minecraft:torch"`, `LIGHT_ASIAN_INTERIOR = "minecraft:soul_lantern"`
- **테스트**: `LightingPlannerTest.testLightSourceSelection()`
- **의존**: 014

### 021. [x] [조명 간격 최적화]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/LightingPlanner.java`
- **추가**: `optimizeLightSpacing(int roomWidth, int roomDepth, String lightSource)` — 광원별 최적 배치 간격 계산 (광원 범위 기반)
- **상수**: `TORCH_LIGHT_RADIUS = 7`, `LANTERN_LIGHT_RADIUS = 8`, `MIN_LIGHT_LEVEL = 8`
- **테스트**: `LightingPlannerTest.testLightSpacingOptimization()`
- **의존**: 020

### 022. [x] [벽 텍스처 다양성]
- **파일**: `src/main/java/dev/aicompanion/mod/build/style/WallTextureVariator.java`
- **추가**: `WallTextureVariator` 클래스 생성, `addTextureVariety(List<BlockPos> wallBlocks, MaterialPalette palette)` — 벽면에 부분적으로 다른 텍스처(이끼 돌, 금간 벽돌) 삽입
- **상수**: `VARIETY_RATIO = 0.15F`, `VARIANT_MOSS_STONE = "minecraft:mossy_stone_bricks"`, `VARIANT_CRACKED = "minecraft:cracked_stone_bricks"`
- **테스트**: `WallTextureVariatorTest.testTextureVariety()`
- **의존**: 없음

### 023. [x] [벽 텍스처 랜덤 패턴 시드]
- **파일**: `src/main/java/dev/aicompanion/mod/build/style/WallTextureVariator.java`
- **추가**: `generateVarietyPattern(int wallLength, int wallHeight, long seed)` — 재현 가능한 랜덤 텍스처 패턴 생성
- **상수**: `MIN_VARIETY_WALL_SIZE = 3`
- **테스트**: `WallTextureVariatorTest.testVarietyPatternReproducibility()`
- **의존**: 022

### 024. [x] [바닥 패턴 생성기]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/FloorPatternGenerator.java`
- **추가**: `FloorPatternGenerator` 클래스 생성, `generatePattern(int width, int depth, String patternType)` — 바닥 패턴 (체커보드/테두리/중앙무늬) 생성
- **상수**: `PATTERN_CHECKERBOARD = "floor.checker"`, `PATTERN_BORDER = "floor.border"`, `PATTERN_CENTER = "floor.center"`
- **테스트**: `FloorPatternGeneratorTest.testPatternGeneration()`
- **의존**: 없음

### 025. [x] [바닥 패턴 블록 매핑]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/FloorPatternGenerator.java`
- **추가**: `mapPatternToBlocks(String patternType, MaterialPalette palette)` — 패턴 유형에 따른 블록 매핑
- **상수**: `CHECKER_PRIMARY = "minecraft:oak_planks"`, `CHECKER_SECONDARY = "minecraft:dark_oak_planks"`
- **테스트**: `FloorPatternGeneratorTest.testBlockMapping()`
- **의존**: 024

### 026. [x] [천장 디테일 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/CeilingDetailPlacer.java`
- **추가**: `CeilingDetailPlacer` 클래스 생성, `placeCeilingDetail(BlockPos roomOrigin, int roomWidth, int roomDepth, ArchitecturalStyle style)` — 천장 장식 (빔/샹들리에/무늬) 배치
- **상수**: `BEAM_BLOCK = "minecraft:stripped_oak_log"`, `CHANDELIER_BLOCK = "minecraft:chain"`, `BEAM_INTERVAL = 3`
- **테스트**: `CeilingDetailPlacerTest.testCeilingDetailPlacement()`
- **의존**: 014

### 027. [x] [문 스타일 선택]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/DoorSelector.java`
- **추가**: `selectDoorType(ArchitecturalStyle style, boolean isMainEntrance)` — 건축 스타일/입구 유형별 문 블록 선택 (기존 클래스 확장)
- **상수**: `DOOR_MEDIEVAL = "minecraft:oak_door"`, `DOOR_MODERN = "minecraft:iron_door"`, `DOOR_RUSTIC = "minecraft:spruce_door"`, `DOOR_DOUBLE_WIDTH = 2`
- **테스트**: `DoorSelectorTest.testDoorTypeSelection()`
- **의존**: 014

### 028. [x] [외부 장식 — 화분/배너]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/ExteriorDecorator.java`
- **추가**: `placeExteriorDecoration(BlockPos buildingOrigin, int buildingWidth, String decorType)` — 건물 외부 화분/배너 배치 위치 계산 (기존 클래스 확장)
- **상수**: `DECOR_FLOWER_POT = "minecraft:flower_pot"`, `DECOR_BANNER = "minecraft:white_banner"`, `DECOR_INTERVAL = 4`
- **테스트**: `ExteriorDecoratorTest.testExteriorDecoration()`
- **의존**: 없음

### 029. [x] [건물 비율 검증기]
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/BuildProportionValidator.java`
- **추가**: `BuildProportionValidator` 클래스 생성, `validateProportion(int width, int height, int depth)` — 건물 비율(너비:높이:깊이) 검증
- **상수**: `MIN_HEIGHT_RATIO = 0.4F`, `MAX_HEIGHT_RATIO = 2.0F`, `IDEAL_WIDTH_DEPTH_RATIO = 1.5F`
- **테스트**: `BuildProportionValidatorTest.testProportionValidation()`
- **의존**: 없음

### 030. [x] [비율 위반 자동 조정]
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/BuildProportionValidator.java`
- **추가**: `suggestProportionFix(int width, int height, int depth)` — 비율 위반 시 수정 치수 제안
- **상수**: 없음 (029 상수 재사용)
- **테스트**: `BuildProportionValidatorTest.testProportionFixSuggestion()`
- **의존**: 029

### 031. [x] [자재 낭비 최소화]
- **파일**: `src/main/java/dev/aicompanion/mod/build/material/MaterialWasteMinimizer.java`
- **추가**: `MaterialWasteMinimizer` 클래스 생성, `calculateWaste(Map<String, Integer> required, Map<String, Integer> available)` — 필요량 vs 가용량 비교, 낭비 최소화 대체 블록 제안
- **상수**: `WASTE_THRESHOLD_PCT = 0.1F`
- **테스트**: `MaterialWasteMinimizerTest.testWasteCalculation()`
- **의존**: 없음

### 032. [x] [대체 자재 자동 선택]
- **파일**: `src/main/java/dev/aicompanion/mod/build/material/MaterialWasteMinimizer.java`
- **추가**: `findSubstitute(String originalBlock, Map<String, Integer> available)` — 원본 블록 부족 시 유사 대체 블록 찾기
- **상수**: `MAX_SUBSTITUTION_SEARCH = 10`
- **테스트**: `MaterialWasteMinimizerTest.testSubstituteFinding()`
- **의존**: 031

### 033. [x] [장식 블록 회전 핸들러]
- **파일**: `src/main/java/dev/aicompanion/mod/build/evolution/BlockPlacement.java`
- **추가**: `calculateBlockRotation(BlockPos pos, String facingDirection)` — 계단/반블록/배너 등 방향성 블록의 올바른 회전 계산 (기존 클래스 확장)
- **상수**: `FACING_NORTH = "north"`, `FACING_SOUTH = "south"`, `FACING_EAST = "east"`, `FACING_WEST = "west"`
- **테스트**: `BlockPlacementTest.testBlockRotation()`
- **의존**: 없음

### 034. [x] [계단 블록 자동 방향 결정]
- **파일**: `src/main/java/dev/aicompanion/mod/build/evolution/BlockPlacement.java`
- **추가**: `determineStairOrientation(BlockPos stairPos, BlockPos adjacentWall)` — 인접 벽 기준 계단 방향 자동 결정
- **상수**: 없음
- **테스트**: `BlockPlacementTest.testStairOrientation()`
- **의존**: 033

### 035. [x] [악센트 블록 배치 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/build/style/AccentBlockPlacer.java`
- **추가**: `AccentBlockPlacer` 클래스 생성, `placeAccents(List<BlockPos> wallBlocks, MaterialPalette palette, float accentRatio)` — 벽면에 악센트 블록(기둥/띠) 배치
- **상수**: `DEFAULT_ACCENT_RATIO = 0.1F`, `ACCENT_PILLAR_INTERVAL = 4`, `ACCENT_BAND_HEIGHT = 1`
- **테스트**: `AccentBlockPlacerTest.testAccentPlacement()`
- **의존**: 없음

### 036. [x] [악센트 블록 위치 규칙]
- **파일**: `src/main/java/dev/aicompanion/mod/build/style/AccentBlockPlacer.java`
- **추가**: `calculateAccentPositions(int wallWidth, int wallHeight, String accentType)` — 악센트 유형(기둥/띠/모서리)별 배치 위치 계산
- **상수**: `ACCENT_PILLAR = "accent.pillar"`, `ACCENT_BAND = "accent.band"`, `ACCENT_CORNER = "accent.corner"`
- **테스트**: `AccentBlockPlacerTest.testAccentPositionCalculation()`
- **의존**: 035

### 037. [x] [지붕 장식 — 굴뚝]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/ChimneyBuilder.java`
- **추가**: `buildChimney(BlockPos roofTop, int chimneyHeight)` — 지붕 위 굴뚝 블록 배치 계획 생성 (기존 클래스 확장)
- **상수**: `DEFAULT_CHIMNEY_HEIGHT = 3`, `CHIMNEY_BASE_BLOCK = "minecraft:stone_bricks"`, `CHIMNEY_TOP_BLOCK = "minecraft:campfire"`
- **테스트**: `ChimneyBuilderTest.testChimneyBuild()`
- **의존**: 없음

### 038. [x] [지붕 장식 — 풍향계/깃발]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/RoofDecorator.java`
- **추가**: `RoofDecorator` 클래스 생성, `placeRoofDecoration(BlockPos roofPeak, ArchitecturalStyle style)` — 지붕 꼭대기 장식(울타리+현수막=풍향계) 배치
- **상수**: `VANE_BLOCK = "minecraft:lightning_rod"`, `FLAG_BLOCK = "minecraft:white_banner"`
- **테스트**: `RoofDecoratorTest.testRoofDecoration()`
- **의존**: 014

### 039. [x] [외벽 기초 블록 패턴]
- **파일**: `src/main/java/dev/aicompanion/mod/build/style/FoundationStyler.java`
- **추가**: `FoundationStyler` 클래스 생성, `generateFoundation(int width, int depth, ArchitecturalStyle style)` — 건축 스타일별 기초(1~2블록 높이) 패턴 생성
- **상수**: `FOUNDATION_HEIGHT_SMALL = 1`, `FOUNDATION_HEIGHT_LARGE = 2`, `FOUNDATION_MEDIEVAL = "minecraft:cobblestone"`, `FOUNDATION_MODERN = "minecraft:smooth_stone"`
- **테스트**: `FoundationStylerTest.testFoundationGeneration()`
- **의존**: 014

### 040. [x] [기초 경사지 적응]
- **파일**: `src/main/java/dev/aicompanion/mod/build/style/FoundationStyler.java`
- **추가**: `adaptToSlope(BlockPos origin, int width, int depth, int[] terrainHeights)` — 경사지에서 기초 높이 자동 조정
- **상수**: `MAX_SLOPE_ADAPTATION = 3`
- **테스트**: `FoundationStylerTest.testSlopeAdaptation()`
- **의존**: 039

### 041. [x] [난간/발코니 디테일]
- **파일**: `src/main/java/dev/aicompanion/mod/build/multilevel/BalconyBuilder.java`
- **추가**: `buildRailing(BlockPos balconyEdge, int length, ArchitecturalStyle style)` — 발코니/테라스 난간 스타일 배치 (기존 클래스 확장)
- **상수**: `RAILING_FENCE = "minecraft:oak_fence"`, `RAILING_WALL = "minecraft:stone_brick_wall"`, `RAILING_GLASS = "minecraft:glass_pane"`
- **테스트**: `BalconyBuilderTest.testRailingBuild()`
- **의존**: 014

### 042. [x] [화단 블록 배치]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/GardenBuilder.java`
- **추가**: `buildFlowerBed(BlockPos origin, int width, int depth, String biomeId)` — 바이옴 적합 화단 블록 배치 (기존 클래스 확장)
- **상수**: `FLOWERBED_BORDER = "minecraft:stone_brick_slab"`, `FLOWERBED_SOIL = "minecraft:farmland"`, `MIN_FLOWERBED_SIZE = 3`
- **테스트**: `GardenBuilderTest.testFlowerBedBuild()`
- **의존**: 001

### 043. [x] [입구 아치 장식]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/ExteriorDecorator.java`
- **추가**: `buildEntranceArch(BlockPos doorPos, int archHeight, ArchitecturalStyle style)` — 입구 위 아치 장식 블록 배치 계획
- **상수**: `ARCH_MIN_HEIGHT = 3`, `ARCH_BLOCK_MEDIEVAL = "minecraft:stone_brick_stairs"`, `ARCH_BLOCK_MODERN = "minecraft:quartz_stairs"`
- **테스트**: `ExteriorDecoratorTest.testEntranceArch()`
- **의존**: 014

### 044. [x] [건물 외벽 기둥 장식]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/ExteriorDecorator.java`
- **추가**: `placePillars(List<BlockPos> corners, int height, MaterialPalette palette)` — 건물 모서리 기둥 장식 배치
- **상수**: `PILLAR_BLOCK = "minecraft:stone_brick_wall"`, `PILLAR_BASE_BLOCK = "minecraft:chiseled_stone_bricks"`
- **테스트**: `ExteriorDecoratorTest.testPillarPlacement()`
- **의존**: 없음

### 045. [x] [지붕 처마 디테일]
- **파일**: `src/main/java/dev/aicompanion/mod/build/roof/RoofStyleBuilder.java`
- **추가**: `addEavesDetail(List<BlockPos> roofEdge, ArchitecturalStyle style)` — 지붕 처마(오버행) 디테일 블록 추가 (기존 클래스 확장)
- **상수**: `EAVE_OVERHANG = 1`, `EAVE_BLOCK_DEFAULT = "minecraft:oak_slab"`
- **테스트**: `RoofStyleBuilderTest.testEavesDetail()`
- **의존**: 014

### 046. [x] [계단 난간 자동 배치]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/StairPlanner.java`
- **추가**: `addStairRailing(List<BlockPos> stairBlocks, String railingType)` — 계단 옆 난간 자동 배치 (기존 클래스 확장)
- **상수**: `STAIR_RAILING_FENCE = "minecraft:oak_fence"`, `STAIR_RAILING_WALL = "minecraft:cobblestone_wall"`
- **테스트**: `StairPlannerTest.testStairRailing()`
- **의존**: 없음

### 047. [x] [벽감/알코브 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/AlcoveBuilder.java`
- **추가**: `AlcoveBuilder` 클래스 생성, `buildAlcove(BlockPos wallPos, String wallDirection, int alcoveDepth)` — 벽면 움푹 파인 장식 공간(벽감) 생성
- **상수**: `ALCOVE_WIDTH = 1`, `ALCOVE_HEIGHT = 2`, `ALCOVE_MAX_DEPTH = 1`
- **테스트**: `AlcoveBuilderTest.testAlcoveBuild()`
- **의존**: 없음

### 048. [x] [블록 팔레트 그라데이션]
- **파일**: `src/main/java/dev/aicompanion/mod/build/style/GradientBlockPlacer.java`
- **추가**: `GradientBlockPlacer` 클래스 생성, `createGradient(BlockPos start, BlockPos end, List<String> blockGradient)` — 시작~끝 사이 블록 색상 그라데이션 배치
- **상수**: `MIN_GRADIENT_LENGTH = 3`, `MAX_GRADIENT_BLOCKS = 5`
- **테스트**: `GradientBlockPlacerTest.testGradientPlacement()`
- **의존**: 없음

### 049. [x] [미학 종합 점수 계산]
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/BuildAestheticScorer.java`
- **추가**: `scoreAesthetics(boolean symmetric, boolean colorCoordinated, boolean proportional, boolean wellLit, boolean decorated)` — 건물 미학 종합 점수 0~100 계산 (기존 클래스 확장)
- **상수**: `SCORE_SYMMETRY = 20`, `SCORE_COLOR = 20`, `SCORE_PROPORTION = 20`, `SCORE_LIGHTING = 20`, `SCORE_DECORATION = 20`
- **테스트**: `BuildAestheticScorerTest.testAestheticScoring()`
- **의존**: 004, 012, 029

### 050. [x] [미학 개선 제안 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/build/validation/BuildAestheticScorer.java`
- **추가**: `suggestImprovements(int aestheticScore, Map<String, Boolean> criteria)` — 미학 점수 기반 개선 제안 코드 목록 반환
- **상수**: `SUGGEST_ADD_SYMMETRY = "suggest.symmetry"`, `SUGGEST_ADD_LIGHT = "suggest.lighting"`, `SUGGEST_ADD_DECOR = "suggest.decoration"`
- **테스트**: `BuildAestheticScorerTest.testImprovementSuggestions()`
- **의존**: 049

---

## B. 건축 대형 프로젝트 (051-100)

### 051. [x] [마을 레이아웃 플래너 — 도로 네트워크]
- **파일**: `src/main/java/dev/aicompanion/mod/build/village/VillagePlanner.java`
- **추가**: `generateRoadNetwork(BlockPos villageCenter, int villageRadius, int buildingCount)` — 마을 도로 네트워크 생성 (기존 클래스 확장)
- **상수**: `ROAD_WIDTH = 3`, `ROAD_BLOCK = "minecraft:gravel"`, `MIN_ROAD_LENGTH = 10`, `MAX_VILLAGE_RADIUS = 50`
- **테스트**: `VillagePlannerTest.testRoadNetworkGeneration()`
- **의존**: 없음

### 052. [x] [마을 건물 배치 — 도로 연결]
- **파일**: `src/main/java/dev/aicompanion/mod/build/village/VillagePlanner.java`
- **추가**: `placeBuildingsAlongRoads(List<BlockPos> roadNodes, int buildingCount)` — 도로를 따라 건물 배치 위치 결정
- **상수**: `BUILDING_ROAD_OFFSET = 2`, `MIN_BUILDING_SPACING = 5`
- **테스트**: `VillagePlannerTest.testBuildingPlacement()`
- **의존**: 051

### 053. [x] [마을 건물 유형 다양성]
- **파일**: `src/main/java/dev/aicompanion/mod/build/village/VillagePlanner.java`
- **추가**: `assignBuildingTypes(int buildingCount)` — 건물 유형(주거/상점/작업장/공공) 비율 조절
- **상수**: `RESIDENTIAL_RATIO = 0.5F`, `SHOP_RATIO = 0.2F`, `WORKSHOP_RATIO = 0.15F`, `PUBLIC_RATIO = 0.15F`
- **테스트**: `VillagePlannerTest.testBuildingTypeDistribution()`
- **의존**: 052

### 054. [x] [성 생성기 — 천수각]
- **파일**: `src/main/java/dev/aicompanion/mod/build/defense/CastleKeepBuilder.java`
- **추가**: `CastleKeepBuilder` 클래스 생성, `generateKeep(BlockPos center, int size, ArchitecturalStyle style)` — 성의 중심 건물(천수각) 생성 계획
- **상수**: `KEEP_MIN_SIZE = 9`, `KEEP_MAX_SIZE = 15`, `KEEP_HEIGHT_RATIO = 1.5F`
- **테스트**: `CastleKeepBuilderTest.testKeepGeneration()`
- **의존**: 014

### 055. [x] [성 생성기 — 외벽]
- **파일**: `src/main/java/dev/aicompanion/mod/build/defense/WallBuilder.java`
- **추가**: `generateCastleWall(BlockPos start, BlockPos end, int wallHeight, int wallThickness)` — 성벽 생성 (기존 클래스 확장)
- **상수**: `CASTLE_WALL_HEIGHT = 5`, `CASTLE_WALL_THICKNESS = 2`, `MERLON_HEIGHT = 1`, `MERLON_SPACING = 2`
- **테스트**: `WallBuilderTest.testCastleWallGeneration()`
- **의존**: 없음

### 056. [x] [성 생성기 — 탑]
- **파일**: `src/main/java/dev/aicompanion/mod/build/defense/WatchTowerBuilder.java`
- **추가**: `generateCastleTower(BlockPos cornerPos, int towerRadius, int towerHeight)` — 성벽 모서리 탑 생성 (기존 클래스 확장)
- **상수**: `TOWER_MIN_RADIUS = 3`, `TOWER_MAX_RADIUS = 5`, `TOWER_ROOF_STYLE = "conical"`
- **테스트**: `WatchTowerBuilderTest.testCastleTowerGeneration()`
- **의존**: 없음

### 057. [x] [성 생성기 — 성문]
- **파일**: `src/main/java/dev/aicompanion/mod/build/defense/GateBuilder.java`
- **추가**: `GateBuilder` 클래스 생성, `generateGatehouse(BlockPos wallCenter, int gateWidth, int gateHeight)` — 성문/정문 생성
- **상수**: `GATE_WIDTH = 3`, `GATE_HEIGHT = 4`, `GATE_BLOCK = "minecraft:dark_oak_door"`, `PORTCULLIS_BLOCK = "minecraft:iron_bars"`
- **테스트**: `GateBuilderTest.testGatehouseGeneration()`
- **의존**: 055

### 058. [x] [지하 기지 레이아웃]
- **파일**: `src/main/java/dev/aicompanion/mod/build/planning/UndergroundBasePlanner.java`
- **추가**: `UndergroundBasePlanner` 클래스 생성, `generateLayout(BlockPos entrance, int roomCount, int depth)` — 지하 기지 방 배치 레이아웃 생성
- **상수**: `ROOM_MIN_SIZE = 5`, `ROOM_MAX_SIZE = 9`, `CORRIDOR_WIDTH = 2`, `MAX_DEPTH = 30`
- **테스트**: `UndergroundBasePlannerTest.testLayoutGeneration()`
- **의존**: 없음

### 059. [x] [지하 기지 입구 설계]
- **파일**: `src/main/java/dev/aicompanion/mod/build/planning/UndergroundBasePlanner.java`
- **추가**: `designEntrance(BlockPos surfacePos, BlockPos basePos)` — 지상에서 지하 기지까지 입구(계단/엘리베이터) 설계
- **상수**: `ENTRANCE_STAIRCASE = "entrance.stair"`, `ENTRANCE_LADDER = "entrance.ladder"`, `ENTRANCE_SPIRAL = "entrance.spiral"`
- **테스트**: `UndergroundBasePlannerTest.testEntranceDesign()`
- **의존**: 058

### 060. [x] [다리 구조 공학]
- **파일**: `src/main/java/dev/aicompanion/mod/build/expansion/BridgeBuilder.java`
- **추가**: `designBridge(BlockPos startPos, BlockPos endPos, int bridgeWidth)` — 두 지점 간 다리 설계(아치/현수/평면) (기존 클래스 확장)
- **상수**: `BRIDGE_MIN_WIDTH = 3`, `BRIDGE_SUPPORT_INTERVAL = 5`, `BRIDGE_RAIL_HEIGHT = 1`
- **테스트**: `BridgeBuilderTest.testBridgeDesign()`
- **의존**: 없음

### 061. [x] [다리 지지대 자동 배치]
- **파일**: `src/main/java/dev/aicompanion/mod/build/expansion/BridgeBuilder.java`
- **추가**: `placeBridgeSupports(BlockPos bridgeStart, BlockPos bridgeEnd, int supportInterval)` — 계곡/강 위 다리 지지대 자동 배치
- **상수**: `SUPPORT_BLOCK = "minecraft:stone_bricks"`, `SUPPORT_MIN_HEIGHT = 3`
- **테스트**: `BridgeBuilderTest.testBridgeSupportPlacement()`
- **의존**: 060

### 062. [x] [둘레 벽 시스템 — 게이트 포함]
- **파일**: `src/main/java/dev/aicompanion/mod/build/defense/WallBuilder.java`
- **추가**: `generatePerimeterWall(BlockPos center, int radius, int gateCount)` — 둘레 벽 + 게이트 위치 자동 결정
- **상수**: `PERIMETER_WALL_HEIGHT = 3`, `GATE_SPACING_MIN = 20`
- **테스트**: `WallBuilderTest.testPerimeterWallGeneration()`
- **의존**: 055

### 063. [x] [망루 다양성]
- **파일**: `src/main/java/dev/aicompanion/mod/build/defense/WatchTowerBuilder.java`
- **추가**: `selectTowerVariant(ArchitecturalStyle style, boolean isCorner)` — 스타일/위치별 망루 변형 선택
- **상수**: `VARIANT_SQUARE = "tower.square"`, `VARIANT_ROUND = "tower.round"`, `VARIANT_OCTAGONAL = "tower.octagonal"`
- **테스트**: `WatchTowerBuilderTest.testTowerVariantSelection()`
- **의존**: 014

### 064. [x] [최적화된 창고 레이아웃]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/StorageOptimizer.java`
- **추가**: `designStorageRoom(int width, int depth, int chestCount)` — 접근성 최적화된 상자 배치 레이아웃 (기존 클래스 확장)
- **상수**: `CHEST_SPACING = 1`, `AISLE_WIDTH = 1`, `MAX_CHEST_ROWS = 6`
- **테스트**: `StorageOptimizerTest.testStorageRoomDesign()`
- **의존**: 없음

### 065. [x] [창고 카테고리 표지판 배치]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/StorageOptimizer.java`
- **추가**: `placeSignsForChests(List<BlockPos> chestPositions, List<String> categories)` — 상자 위 카테고리 표지판 배치 계획
- **상수**: `SIGN_BLOCK = "minecraft:oak_sign"`, `CATEGORY_TOOLS = "category.tools"`, `CATEGORY_BLOCKS = "category.blocks"`, `CATEGORY_FOOD = "category.food"`
- **테스트**: `StorageOptimizerTest.testSignPlacement()`
- **의존**: 064

### 066. [x] [기본 레드스톤 문/조명 통합]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/RedstoneIntegrator.java`
- **추가**: `RedstoneIntegrator` 클래스 생성, `planRedstoneDoor(BlockPos doorPos, String triggerType)` — 레드스톤 작동 문(버튼/압력판) 설계
- **상수**: `TRIGGER_BUTTON = "minecraft:stone_button"`, `TRIGGER_PRESSURE_PLATE = "minecraft:stone_pressure_plate"`, `REDSTONE_DUST = "minecraft:redstone"`
- **테스트**: `RedstoneIntegratorTest.testRedstoneDoorPlan()`
- **의존**: 없음

### 067. [x] [레드스톤 자동 조명]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/RedstoneIntegrator.java`
- **추가**: `planRedstoneLighting(BlockPos roomOrigin, int roomWidth, int roomDepth, String triggerType)` — 레드스톤 토글 조명 시스템 설계
- **상수**: `REDSTONE_LAMP = "minecraft:redstone_lamp"`, `DAYLIGHT_SENSOR = "minecraft:daylight_detector"`
- **테스트**: `RedstoneIntegratorTest.testRedstoneLightingPlan()`
- **의존**: 066

### 068. [x] [수경 시설 — 분수/연못]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/WaterFeatureBuilder.java`
- **추가**: `WaterFeatureBuilder` 클래스 생성, `buildFountain(BlockPos center, int radius, int height)` — 분수 설계 (물 흐름 + 장식 블록)
- **상수**: `FOUNTAIN_MIN_RADIUS = 2`, `FOUNTAIN_BASIN_BLOCK = "minecraft:stone_brick_slab"`, `FOUNTAIN_WATER = "minecraft:water"`
- **테스트**: `WaterFeatureBuilderTest.testFountainBuild()`
- **의존**: 없음

### 069. [x] [연못 설계]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/WaterFeatureBuilder.java`
- **추가**: `buildPool(BlockPos center, int width, int depth, int poolDepth)` — 연못/수영장 설계
- **상수**: `POOL_MAX_DEPTH = 3`, `POOL_EDGE_BLOCK = "minecraft:smooth_stone_slab"`
- **테스트**: `WaterFeatureBuilderTest.testPoolBuild()`
- **의존**: 068

### 070. [x] [네더 안전 건축 자재]
- **파일**: `src/main/java/dev/aicompanion/mod/build/material/NetherSafeMaterialSelector.java`
- **추가**: `NetherSafeMaterialSelector` 클래스 생성, `selectNetherSafePalette()` — 네더에서 안전한(불연성) 건축 자재 팔레트 반환
- **상수**: `NETHER_WALL = "minecraft:nether_bricks"`, `NETHER_FLOOR = "minecraft:blackstone"`, `NETHER_ROOF = "minecraft:polished_blackstone_brick_slab"`, `NETHER_ACCENT = "minecraft:crimson_fence"`
- **테스트**: `NetherSafeMaterialSelectorTest.testNetherSafePalette()`
- **의존**: 없음

### 071. [x] [다층 건물 계단 변형]
- **파일**: `src/main/java/dev/aicompanion/mod/build/multilevel/MultiFloorPlanner.java`
- **추가**: `selectStaircaseType(int floors, int buildingWidth, ArchitecturalStyle style)` — 층수/건물 크기에 맞는 계단 유형(직선/L자/나선) 선택 (기존 클래스 확장)
- **상수**: `STAIRCASE_STRAIGHT = "stair.straight"`, `STAIRCASE_L_SHAPE = "stair.l_shape"`, `STAIRCASE_SPIRAL = "stair.spiral"`, `SPIRAL_MIN_WIDTH = 3`
- **테스트**: `MultiFloorPlannerTest.testStaircaseTypeSelection()`
- **의존**: 없음

### 072. [x] [나선 계단 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/build/multilevel/StairPlacer.java`
- **추가**: `generateSpiralStaircase(BlockPos bottom, int height, int radius)` — 나선 계단 블록 배치 계획 (기존 클래스 확장)
- **상수**: `SPIRAL_STEP_RISE = 1`, `SPIRAL_STEPS_PER_TURN = 8`
- **테스트**: `StairPlacerTest.testSpiralStaircaseGeneration()`
- **의존**: 071

### 073. [x] [방 연결 그래프]
- **파일**: `src/main/java/dev/aicompanion/mod/build/planning/RoomConnectivityGraph.java`
- **추가**: `RoomConnectivityGraph` 클래스 생성, `addRoom(String roomId, BlockPos position, int width, int depth)`, `connect(String roomA, String roomB)` — 방 간 연결 관계 그래프 관리
- **상수**: `MAX_ROOMS = 30`, `CORRIDOR_MIN_WIDTH = 2`
- **테스트**: `RoomConnectivityGraphTest.testRoomConnection()`
- **의존**: 없음

### 074. [x] [방 연결 최적화 — 최단 경로]
- **파일**: `src/main/java/dev/aicompanion/mod/build/planning/RoomConnectivityGraph.java`
- **추가**: `optimizeConnections()` — 방 간 복도 총 길이 최소화 최적화
- **상수**: `MAX_CORRIDOR_LENGTH = 15`
- **테스트**: `RoomConnectivityGraphTest.testConnectionOptimization()`
- **의존**: 073

### 075. [x] [건물 기초 평탄화]
- **파일**: `src/main/java/dev/aicompanion/mod/build/planning/TerrainFlattener.java`
- **추가**: `flattenArea(BlockPos center, int width, int depth, int targetHeight)` — 건물 부지 평탄화 블록 계획 생성 (기존 클래스 확장)
- **상수**: `MAX_FLATTEN_DEPTH = 5`, `MAX_FILL_HEIGHT = 5`, `FILL_BLOCK = "minecraft:dirt"`
- **테스트**: `TerrainFlattenerTest.testAreaFlattening()`
- **의존**: 없음

### 076. [x] [건물 부지 나무/장애물 제거]
- **파일**: `src/main/java/dev/aicompanion/mod/build/planning/TerrainFlattener.java`
- **추가**: `clearObstacles(BlockPos center, int width, int depth)` — 건축 부지 내 나무/꽃/풀 등 장애물 제거 계획
- **상수**: `OBSTACLE_TYPES_CODE = "terrain.obstacles"`, `CLEAR_MARGIN = 2`
- **테스트**: `TerrainFlattenerTest.testObstacleClearing()`
- **의존**: 075

### 077. [x] [건물 확장 계획]
- **파일**: `src/main/java/dev/aicompanion/mod/build/expansion/BuildingExpander.java`
- **추가**: `planExpansion(BlockPos existingBuilding, int currentWidth, int currentDepth, String expansionDirection)` — 기존 건물 확장 계획 (벽 제거 + 새 구역 추가) (기존 클래스 확장)
- **상수**: `EXPANSION_MIN_SIZE = 3`, `EXPANSION_WALL_BREAK_CODE = "expand.wall_break"`
- **테스트**: `BuildingExpanderTest.testExpansionPlan()`
- **의존**: 없음

### 078. [x] [안뜰 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/CourtyardBuilder.java`
- **추가**: `CourtyardBuilder` 클래스 생성, `generateCourtyard(BlockPos center, int width, int depth, ArchitecturalStyle style)` — 안뜰 (포장+정원+벤치) 생성 계획
- **상수**: `COURTYARD_MIN_SIZE = 7`, `COURTYARD_BENCH_BLOCK = "minecraft:oak_stairs"`, `COURTYARD_PAVING = "minecraft:stone_bricks"`
- **테스트**: `CourtyardBuilderTest.testCourtyardGeneration()`
- **의존**: 014

### 079. [x] [방어 구조물 계획]
- **파일**: `src/main/java/dev/aicompanion/mod/build/defense/DefenseFeaturePlanner.java`
- **추가**: `planDefenseFeatures(BlockPos perimeterCenter, int perimeterRadius)` — 방어 구조물(해자/함정/화살구) 배치 계획 (기존 클래스 확장)
- **상수**: `MOAT_WIDTH = 2`, `MOAT_DEPTH = 3`, `ARROW_SLIT_INTERVAL = 4`
- **테스트**: `DefenseFeaturePlannerTest.testDefensePlanning()`
- **의존**: 없음

### 080. [x] [해자 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/build/defense/DefenseFeaturePlanner.java`
- **추가**: `generateMoat(BlockPos wallBase, int moatWidth, int moatDepth, boolean fillWithWater)` — 성벽 주변 해자 굴착 + 물 채우기 계획
- **상수**: `MOAT_WATER_BLOCK = "minecraft:water"`
- **테스트**: `DefenseFeaturePlannerTest.testMoatGeneration()`
- **의존**: 079

### 081. [x] [농장 건물 통합]
- **파일**: `src/main/java/dev/aicompanion/mod/build/village/FarmBuilder.java`
- **추가**: `designFarmBuilding(BlockPos origin, int cropRows, String cropType)` — 농장 건물(창고+밭+울타리) 통합 설계 (기존 클래스 확장)
- **상수**: `FARM_ROW_WIDTH = 2`, `FARM_WATER_INTERVAL = 4`, `FARM_FENCE = "minecraft:oak_fence"`
- **테스트**: `FarmBuilderTest.testFarmBuildingDesign()`
- **의존**: 없음

### 082. [x] [작업장 레이아웃]
- **파일**: `src/main/java/dev/aicompanion/mod/build/interior/WorkstationPlacer.java`
- **추가**: `designWorkshop(BlockPos roomOrigin, int roomWidth, int roomDepth)` — 작업장(화로/작업대/모루/인챈트 테이블) 레이아웃 (기존 클래스 확장)
- **상수**: `WORKSTATION_SPACING = 2`, `ANVIL_BLOCK = "minecraft:anvil"`, `ENCHANT_TABLE = "minecraft:enchanting_table"`
- **테스트**: `WorkstationPlacerTest.testWorkshopDesign()`
- **의존**: 없음

### 083. [x] [시장 노점 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/build/village/MarketStallBuilder.java`
- **추가**: `MarketStallBuilder` 클래스 생성, `generateStall(BlockPos position, int stallWidth, String stallType)` — 시장 노점(차양+카운터+표지판) 생성
- **상수**: `STALL_WIDTH = 3`, `STALL_DEPTH = 2`, `STALL_AWNING_BLOCK = "minecraft:white_wool"`, `STALL_COUNTER = "minecraft:oak_slab"`
- **테스트**: `MarketStallBuilderTest.testStallGeneration()`
- **의존**: 없음

### 084. [x] [우물 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/build/village/WellBuilder.java`
- **추가**: `buildWell(BlockPos center, ArchitecturalStyle style)` — 마을 우물 생성 (기존 클래스 확장)
- **상수**: `WELL_RADIUS = 2`, `WELL_DEPTH = 5`, `WELL_ROOF_HEIGHT = 3`
- **테스트**: `WellBuilderTest.testWellBuild()`
- **의존**: 014

### 085. [x] [도로 포장 블록 패턴]
- **파일**: `src/main/java/dev/aicompanion/mod/build/village/VillageRoadBuilder.java`
- **추가**: `generateRoadSurface(BlockPos start, BlockPos end, int roadWidth, String biomeId)` — 바이옴별 도로 포장 블록 패턴 (기존 클래스 확장)
- **상수**: `ROAD_SURFACE_PLAINS = "minecraft:gravel"`, `ROAD_SURFACE_DESERT = "minecraft:smooth_sandstone"`, `ROAD_BORDER = "minecraft:stone_slab"`
- **테스트**: `VillageRoadBuilderTest.testRoadSurface()`
- **의존**: 001

### 086. [x] [건물 건축 순서 큐]
- **파일**: `src/main/java/dev/aicompanion/mod/build/queue/BuildScheduler.java`
- **추가**: `scheduleConstructionOrder(List<String> buildingIds, Map<String, List<String>> dependencies)` — 의존성 기반 건축 순서 스케줄링 (기존 클래스 확장)
- **상수**: `MAX_CONCURRENT_BUILDS = 1`
- **테스트**: `BuildSchedulerTest.testConstructionOrder()`
- **의존**: 없음

### 087. [x] [건축 자재 사전 확보 계획]
- **파일**: `src/main/java/dev/aicompanion/mod/build/planning/MaterialProcurementPlanner.java`
- **추가**: `planProcurement(Map<String, Integer> requiredMaterials, Map<String, Integer> currentInventory)` — 부족 자재 확보 계획 (채굴/벌목/거래) 생성 (기존 클래스 확장)
- **상수**: `PROCUREMENT_MINE = "procure.mine"`, `PROCUREMENT_CHOP = "procure.chop"`, `PROCUREMENT_TRADE = "procure.trade"`
- **테스트**: `MaterialProcurementPlannerTest.testProcurementPlan()`
- **의존**: 없음

### 088. [x] [건물 청사진 저장]
- **파일**: `src/main/java/dev/aicompanion/mod/build/blueprint/BlueprintExporter.java`
- **추가**: `exportBlueprint(BlockPos corner1, BlockPos corner2, String blueprintName)` — 건물 영역을 청사진으로 저장 (기존 클래스 확장)
- **상수**: `MAX_BLUEPRINT_SIZE = 50`, `BLUEPRINT_FORMAT_VERSION = 1`
- **테스트**: `BlueprintExporterTest.testBlueprintExport()`
- **의존**: 없음

### 089. [x] [건물 청사진 로드]
- **파일**: `src/main/java/dev/aicompanion/mod/build/blueprint/BlueprintImporter.java`
- **추가**: `importBlueprint(String blueprintName, BlockPos targetPos, int rotation)` — 청사진에서 건물 로드 + 회전 적용 (기존 클래스 확장)
- **상수**: `ROTATION_0 = 0`, `ROTATION_90 = 90`, `ROTATION_180 = 180`, `ROTATION_270 = 270`
- **테스트**: `BlueprintImporterTest.testBlueprintImport()`
- **의존**: 088

### 090. [x] [건물 복제 — 미러링]
- **파일**: `src/main/java/dev/aicompanion/mod/build/clone/StructureMirror.java`
- **추가**: `mirrorStructure(BlockPos source, BlockPos target, String mirrorAxis)` — 건물 좌우/전후 미러링 복제 (기존 클래스 확장)
- **상수**: `MIRROR_X = "mirror.x"`, `MIRROR_Z = "mirror.z"`
- **테스트**: `StructureMirrorTest.testStructureMirroring()`
- **의존**: 없음

### 091. [x] [다층 건물 발코니 추가]
- **파일**: `src/main/java/dev/aicompanion/mod/build/multilevel/BalconyBuilder.java`
- **추가**: `addBalcony(BlockPos floorEdge, int balconyWidth, int balconyDepth, ArchitecturalStyle style)` — 2층+ 건물에 발코니 추가
- **상수**: `BALCONY_MIN_FLOOR = 2`, `BALCONY_SUPPORT = "minecraft:oak_fence"`, `BALCONY_FLOOR_BLOCK = "minecraft:oak_slab"`
- **테스트**: `BalconyBuilderTest.testBalconyAddition()`
- **의존**: 041

### 092. [x] [지하실 굴착]
- **파일**: `src/main/java/dev/aicompanion/mod/build/evolution/BasementDigger.java`
- **추가**: `digBasement(BlockPos buildingBase, int width, int depth, int basementDepth)` — 기존 건물 아래 지하실 굴착 계획 (기존 클래스 확장)
- **상수**: `BASEMENT_DEFAULT_DEPTH = 4`, `BASEMENT_SUPPORT_INTERVAL = 4`, `BASEMENT_SUPPORT_BLOCK = "minecraft:oak_log"`
- **테스트**: `BasementDiggerTest.testBasementDigging()`
- **의존**: 없음

### 093. [x] [옥상 정원]
- **파일**: `src/main/java/dev/aicompanion/mod/build/exterior/GardenBuilder.java`
- **추가**: `buildRooftopGarden(BlockPos roofTop, int width, int depth)` — 옥상 정원(화분+벤치+울타리) 생성
- **상수**: `ROOFTOP_SOIL = "minecraft:grass_block"`, `ROOFTOP_FENCE = "minecraft:oak_fence"`, `ROOFTOP_BENCH = "minecraft:oak_stairs"`
- **테스트**: `GardenBuilderTest.testRooftopGarden()`
- **의존**: 016

### 094. [x] [건물 연결 통로/복도]
- **파일**: `src/main/java/dev/aicompanion/mod/build/expansion/CorridorPlanner.java`
- **추가**: `planCorridor(BlockPos buildingA, BlockPos buildingB, int corridorWidth, boolean covered)` — 두 건물 간 연결 통로 계획 (기존 클래스 확장)
- **상수**: `CORRIDOR_DEFAULT_WIDTH = 2`, `CORRIDOR_HEIGHT = 3`, `COVERED_ROOF_BLOCK = "minecraft:oak_slab"`
- **테스트**: `CorridorPlannerTest.testCorridorPlan()`
- **의존**: 없음

### 095. [x] [건물 NBT 저장 (건축 상태)]
- **파일**: `src/main/java/dev/aicompanion/mod/build/progress/BuildStateSerializer.java`
- **추가**: `serializeBuildState(NbtCompound nbt, BlockPos origin, List<BlockPos> placedBlocks, String buildType)` — 건축 진행 상태 NBT 저장 (기존 클래스 확장)
- **상수**: `BUILD_STATE_NBT_KEY = "build_state"`, `BUILD_STATE_VERSION = 2`
- **테스트**: `BuildStateSerializerTest.testBuildStateSerialization()`
- **의존**: 없음

### 096. [x] [건물 NBT 로드]
- **파일**: `src/main/java/dev/aicompanion/mod/build/progress/BuildStateSerializer.java`
- **추가**: `deserializeBuildState(NbtCompound nbt)` — 건축 상태 NBT 역직렬화
- **상수**: 없음 (095 상수 재사용)
- **테스트**: `BuildStateSerializerTest.testBuildStateDeserialization()`
- **의존**: 095

### 097. [x] [건축 취소/되돌리기 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/build/progress/BuildUndoManager.java`
- **추가**: `recordPlacement(BlockPos pos, String blockBefore, String blockAfter)` — 블록 배치 기록 (되돌리기용) (기존 클래스 확장)
- **상수**: `MAX_UNDO_HISTORY = 500`
- **테스트**: `BuildUndoManagerTest.testPlacementRecording()`
- **의존**: 없음

### 098. [x] [되돌리기 실행]
- **파일**: `src/main/java/dev/aicompanion/mod/build/progress/BuildUndoManager.java`
- **추가**: `undoLastPlacements(int count)` — 최근 N개 블록 배치 되돌리기
- **상수**: `DEFAULT_UNDO_COUNT = 10`
- **테스트**: `BuildUndoManagerTest.testUndoExecution()`
- **의존**: 097

### 099. [x] [건축 속도 제어]
- **파일**: `src/main/java/dev/aicompanion/mod/build/progress/BuildSpeedController.java`
- **추가**: `setBlocksPerTick(int blocksPerTick)`, `getBlocksPerTick()` — 틱당 배치 블록 수 제어 (기존 클래스 확장)
- **상수**: `DEFAULT_BLOCKS_PER_TICK = 1`, `MAX_BLOCKS_PER_TICK = 5`, `MIN_BLOCKS_PER_TICK = 1`
- **테스트**: `BuildSpeedControllerTest.testSpeedControl()`
- **의존**: 없음

### 100. [x] [건축 대형 프로젝트 통합 매니저]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildController.java`
- **추가**: `tickLargeProject(CompanionEntity companion, long gameTick)` — B-051~099의 대형 프로젝트 모듈 통합 틱 (기존 BuildController 확장)
- **상수**: `LARGE_PROJECT_TICK_INTERVAL = 5`
- **테스트**: `BuildControllerTest.testLargeProjectTick()`
- **의존**: 051~099

---

## C. 채굴 최적화 (101-140)

### 101. [x] [광맥 경계 예측]
- **파일**: `src/main/java/dev/aicompanion/mod/build/VeinTracker.java`
- **추가**: `predictVeinBoundary(BlockPos lastOrePos, int oreMinedCount, String oreType)` — 채굴된 광석 위치에서 광맥 경계 예측 (기존 클래스 확장)
- **상수**: `VEIN_SEARCH_RADIUS = 3`, `MAX_VEIN_SIZE_IRON = 13`, `MAX_VEIN_SIZE_DIAMOND = 8`
- **테스트**: `VeinTrackerTest.testVeinBoundaryPrediction()`
- **의존**: 없음

### 102. [x] [광맥 완전 채굴 확인]
- **파일**: `src/main/java/dev/aicompanion/mod/build/VeinTracker.java`
- **추가**: `isVeinExhausted(BlockPos center, int searchRadius, String oreType)` — 광맥 주변 추가 광석 없는지 확인
- **상수**: `EXHAUSTION_SEARCH_EXTRA = 1`
- **테스트**: `VeinTrackerTest.testVeinExhaustionCheck()`
- **의존**: 101

### 103. [x] [최적 가지 채굴 간격]
- **파일**: `src/main/java/dev/aicompanion/mod/build/MiningPatternSelector.java`
- **추가**: `calculateBranchSpacing(String targetOre)` — 목표 광석에 따른 최적 가지 채굴 간격 계산 (기존 클래스 확장)
- **상수**: `DIAMOND_BRANCH_SPACING = 4`, `IRON_BRANCH_SPACING = 3`, `GOLD_BRANCH_SPACING = 4`
- **테스트**: `MiningPatternSelectorTest.testBranchSpacing()`
- **의존**: 없음

### 104. [x] [스트립 마인 최적 층 선택]
- **파일**: `src/main/java/dev/aicompanion/mod/build/OreDepthOptimizer.java`
- **추가**: `getOptimalStripMineLevel(String targetOre)` — 광석별 최적 채굴 Y좌표 반환 (기존 클래스 확장)
- **상수**: `DIAMOND_OPTIMAL_Y = -59`, `IRON_OPTIMAL_Y = 16`, `GOLD_OPTIMAL_Y = -16`, `ANCIENT_DEBRIS_OPTIMAL_Y = 15`
- **테스트**: `OreDepthOptimizerTest.testOptimalLevel()`
- **의존**: 없음

### 105. [x] [동굴 탐험 웨이포인트 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/CaveWaypointSystem.java`
- **추가**: `CaveWaypointSystem` 클래스 생성, `addWaypoint(BlockPos pos, String label)` — 동굴 탐험 중 웨이포인트 기록
- **상수**: `MAX_WAYPOINTS = 50`, `WAYPOINT_ENTRANCE = "waypoint.entrance"`, `WAYPOINT_ORE = "waypoint.ore"`, `WAYPOINT_DANGER = "waypoint.danger"`
- **테스트**: `CaveWaypointSystemTest.testWaypointAddition()`
- **의존**: 없음

### 106. [x] [웨이포인트 기반 귀환 경로]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/CaveWaypointSystem.java`
- **추가**: `getReturnPath(BlockPos currentPos)` — 현재 위치에서 입구까지 웨이포인트 경유 귀환 경로
- **상수**: `RETURN_SEARCH_RADIUS = 5`
- **테스트**: `CaveWaypointSystemTest.testReturnPath()`
- **의존**: 105

### 107. [x] [다이아몬드 레벨 Y좌표 타겟팅]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/DiamondMiningMode.java`
- **추가**: `navigateToOptimalLevel(BlockPos currentPos, int optimalY)` — 현재 위치에서 최적 Y좌표까지 안전한 경로 계산 (기존 클래스 확장)
- **상수**: `DIAMOND_Y_RANGE_MIN = -64`, `DIAMOND_Y_RANGE_MAX = -54`, `SAFE_DESCENT_ANGLE = 45`
- **테스트**: `DiamondMiningModeTest.testOptimalLevelNavigation()`
- **의존**: 104

### 108. [x] [고대 잔해 탐색 패턴]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/NetheriteMiningMode.java`
- **추가**: `generateDebrisSearchPattern(BlockPos center)` — 네더에서 고대 잔해 탐색 패턴 (TNT 채굴/침대 폭발 패턴) 생성 (기존 클래스 확장)
- **상수**: `DEBRIS_SEARCH_RADIUS = 8`, `DEBRIS_OPTIMAL_Y = 15`, `TNT_SPACING = 2`
- **테스트**: `NetheriteMiningModeTest.testDebrisSearchPattern()`
- **의존**: 104

### 109. [x] [채굴 세션 자원 카운터]
- **파일**: `src/main/java/dev/aicompanion/mod/build/MiningStatisticsTracker.java`
- **추가**: `startSession()`, `recordMined(String blockType, int count)`, `getSessionSummary()` — 채굴 세션별 자원 수집량 추적 (기존 클래스 확장)
- **상수**: `SESSION_TIMEOUT_TICKS = 6000`
- **테스트**: `MiningStatisticsTrackerTest.testSessionResourceCount()`
- **의존**: 없음

### 110. [x] [세션 간 효율 비교]
- **파일**: `src/main/java/dev/aicompanion/mod/build/MiningStatisticsTracker.java`
- **추가**: `compareSessionEfficiency(int sessionA, int sessionB)` — 두 채굴 세션 효율(자원/분) 비교
- **상수**: `EFFICIENCY_METRIC = "ore_per_minute"`
- **테스트**: `MiningStatisticsTrackerTest.testSessionComparison()`
- **의존**: 109

### 111. [x] [도구 내구도 추적 및 교체]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/ToolDurabilityManager.java`
- **추가**: `ToolDurabilityManager` 클래스 생성, `checkDurability(ItemStack tool)`, `shouldSwapTool(ItemStack tool)` — 도구 내구도 추적 + 교체 시점 판단
- **상수**: `LOW_DURABILITY_THRESHOLD = 10`, `CRITICAL_DURABILITY_THRESHOLD = 3`
- **테스트**: `ToolDurabilityManagerTest.testDurabilityCheck()`
- **의존**: 없음

### 112. [x] [도구 자동 교체]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/ToolDurabilityManager.java`
- **추가**: `findReplacementTool(List<ItemStack> inventory, String toolType)` — 인벤토리에서 동종 교체 도구 탐색
- **상수**: `TOOL_TYPE_PICKAXE = "pickaxe"`, `TOOL_TYPE_SHOVEL = "shovel"`, `TOOL_TYPE_AXE = "axe"`
- **테스트**: `ToolDurabilityManagerTest.testToolReplacement()`
- **의존**: 111

### 113. [x] [횃불 배치 간격 최적화]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/TunnelLighter.java`
- **추가**: `calculateTorchInterval(int tunnelWidth)` — 터널 너비 기반 횃불 배치 최적 간격 계산 (기존 클래스 확장)
- **상수**: `TORCH_LIGHT_REACH = 14`, `MOB_SPAWN_LIGHT_LEVEL = 0`, `DEFAULT_TORCH_INTERVAL = 6`
- **테스트**: `TunnelLighterTest.testTorchIntervalCalculation()`
- **의존**: 없음

### 114. [x] [자갈 낙하 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/FallingBlockHandler.java`
- **추가**: `detectFallingBlockAbove(BlockPos miningPos)` — 채굴 위치 위 자갈/모래 존재 감지 (기존 클래스 확장)
- **상수**: `FALLING_BLOCK_CHECK_HEIGHT = 5`
- **테스트**: `FallingBlockHandlerTest.testFallingBlockDetection()`
- **의존**: 없음

### 115. [x] [자갈 안전 처리]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/FallingBlockHandler.java`
- **추가**: `handleFallingBlock(BlockPos fallingBlockPos)` — 자갈/모래 안전 처리 전략 (횃불 설치 or 측면 채굴)
- **상수**: `TORCH_TRICK_ENABLED = true`
- **테스트**: `FallingBlockHandlerTest.testFallingBlockHandling()`
- **의존**: 114

### 116. [x] [용암 포켓 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/LavaExploiter.java`
- **추가**: `detectLavaNearby(BlockPos miningPos, int scanRadius)` — 채굴 인접 용암 감지 (기존 클래스 확장)
- **상수**: `LAVA_SCAN_RADIUS = 2`, `LAVA_DANGER_DISTANCE = 1`
- **테스트**: `LavaExploiterTest.testLavaDetection()`
- **의존**: 없음

### 117. [x] [용암 차단 처리]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/LavaExploiter.java`
- **추가**: `blockLavaFlow(BlockPos lavaPos)` — 용암 흐름 차단 블록 배치 계획
- **상수**: `LAVA_BLOCK_MATERIAL = "minecraft:cobblestone"`
- **테스트**: `LavaExploiterTest.testLavaBlocking()`
- **의존**: 116

### 118. [x] [물 흐름 관리]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/WaterEscapeHandler.java`
- **추가**: `handleWaterFlow(BlockPos waterSource, BlockPos miningArea)` — 채굴 중 물 침입 관리 (기존 클래스 확장)
- **상수**: `WATER_BLOCK_MATERIAL = "minecraft:sponge"`, `WATER_REDIRECT_BLOCK = "minecraft:cobblestone"`
- **테스트**: `WaterEscapeHandlerTest.testWaterFlowManagement()`
- **의존**: 없음

### 119. [x] [채굴 효율 점수]
- **파일**: `src/main/java/dev/aicompanion/mod/build/MiningStatisticsTracker.java`
- **추가**: `calculateEfficiencyScore(int oreCount, int stoneCount, long durationTicks)` — 채굴 효율 점수 (광석비율/시간) 계산
- **상수**: `EFFICIENCY_ORE_WEIGHT = 10.0F`, `EFFICIENCY_TIME_PENALTY = 0.01F`
- **테스트**: `MiningStatisticsTrackerTest.testEfficiencyScore()`
- **의존**: 109

### 120. [x] [광석 우선순위 랭킹]
- **파일**: `src/main/java/dev/aicompanion/mod/build/OreDepthOptimizer.java`
- **추가**: `rankOrePriority(List<String> targetOres)` — 가치 기반 광석 채굴 우선순위 정렬
- **상수**: `PRIORITY_DIAMOND = 100`, `PRIORITY_EMERALD = 90`, `PRIORITY_GOLD = 60`, `PRIORITY_IRON = 50`, `PRIORITY_COPPER = 30`, `PRIORITY_COAL = 20`
- **테스트**: `OreDepthOptimizerTest.testOrePriorityRanking()`
- **의존**: 없음

### 121. [x] [채굴 경로 최적화]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningPathOptimizer.java`
- **추가**: `optimizePath(List<BlockPos> orePositions, BlockPos currentPos)` — 여러 광석 위치 최단 경로 계산 (기존 클래스 확장)
- **상수**: `MAX_PATH_NODES = 20`
- **테스트**: `MiningPathOptimizerTest.testPathOptimization()`
- **의존**: 없음

### 122. [x] [막다른 길 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningExpansionDecider.java`
- **추가**: `isDeadEnd(BlockPos currentPos, List<BlockPos> visitedPositions)` — 터널 막다른 길 감지 → 방향 전환 판단 (기존 클래스 확장)
- **상수**: `DEAD_END_CHECK_DEPTH = 3`
- **테스트**: `MiningExpansionDeciderTest.testDeadEndDetection()`
- **의존**: 없음

### 123. [x] [채굴 통풍(횃불 기반)]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/ShaftVentilator.java`
- **추가**: `calculateVentilationStatus(List<BlockPos> torchPositions, int tunnelLength)` — 터널 횃불 밀도 기반 "통풍" 상태 (몹 스폰 방지) (기존 클래스 확장)
- **상수**: `VENTILATION_GOOD_INTERVAL = 6`, `VENTILATION_POOR_INTERVAL = 12`
- **테스트**: `ShaftVentilatorTest.testVentilationStatus()`
- **의존**: 113

### 124. [x] [채굴 깊이 진행 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/CumulativeMiningTracker.java`
- **추가**: `trackDepthProgress(int currentY, int startY)` — 채굴 깊이 진행도 추적 (기존 클래스 확장)
- **상수**: `DEPTH_MILESTONE_INTERVAL = 10`
- **테스트**: `CumulativeMiningTrackerTest.testDepthProgress()`
- **의존**: 없음

### 125. [x] [지표면 귀환 길찾기]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningPathOptimizer.java`
- **추가**: `findSurfaceReturnPath(BlockPos currentPos, BlockPos entrancePos)` — 지하에서 지표면까지 안전 귀환 경로
- **상수**: `MAX_RETURN_PATH_LENGTH = 200`
- **테스트**: `MiningPathOptimizerTest.testSurfaceReturnPath()`
- **의존**: 105

### 126. [x] [채굴 인벤토리 관리]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/InventoryCompressor.java`
- **추가**: `shouldReturnForStorage(int emptySlots, int valuableItemCount)` — 인벤토리 가득 참/가치 아이템 보호 판단 (기존 클래스 확장)
- **상수**: `INVENTORY_FULL_THRESHOLD = 3`, `VALUABLE_ITEM_THRESHOLD = 5`
- **테스트**: `InventoryCompressorTest.testStorageReturnDecision()`
- **의존**: 없음

### 127. [x] [쓸모없는 블록 자동 버리기]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/InventoryCompressor.java`
- **추가**: `identifyJunkBlocks(List<ItemStack> inventory)` — 채굴 중 쓸모없는 블록(조약돌/안산암 과다) 식별
- **상수**: `JUNK_THRESHOLD_COUNT = 128`, `JUNK_COBBLESTONE = "minecraft:cobblestone"`, `JUNK_ANDESITE = "minecraft:andesite"`
- **테스트**: `InventoryCompressorTest.testJunkBlockIdentification()`
- **의존**: 126

### 128. [x] [포춘 인챈트 전략]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/FortuneStrategy.java`
- **추가**: `shouldUseFortune(String oreType, ItemStack fortunePick, ItemStack normalPick)` — 광석 유형별 포춘 곡괭이 사용 판단 (기존 클래스 확장)
- **상수**: `FORTUNE_ORES_CODE = "fortune.applicable_ores"`, `FORTUNE_PRIORITY_DIAMOND = true`, `FORTUNE_PRIORITY_IRON = false`
- **테스트**: `FortuneStrategyTest.testFortuneDecision()`
- **의존**: 없음

### 129. [x] [실크터치 전략]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/SilkTouchStrategy.java`
- **추가**: `shouldUseSilkTouch(String blockType, boolean hasSmelter)` — 실크터치 사용 판단 (제련 가능 여부 고려) (기존 클래스 확장)
- **상수**: `SILK_TOUCH_ORES_CODE = "silk.applicable"`, `SILK_TOUCH_DECORATIVE = true`
- **테스트**: `SilkTouchStrategyTest.testSilkTouchDecision()`
- **의존**: 없음

### 130. [x] [광석 히트맵]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/OreHeatmap.java`
- **추가**: `recordOreLocation(BlockPos pos, String oreType)`, `getHighDensityAreas(String oreType, int topN)` — 광석 발견 위치 히트맵 + 고밀도 지역 조회 (기존 클래스 확장)
- **상수**: `HEATMAP_GRID_SIZE = 16`, `MAX_HEATMAP_ENTRIES = 500`
- **테스트**: `OreHeatmapTest.testHeatmapRecordAndQuery()`
- **의존**: 없음

### 131. [x] [격자형 채굴 패턴]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/GridMiningPattern.java`
- **추가**: `generateGrid(BlockPos origin, int gridSize, int tunnelSpacing)` — 격자형 채굴 터널 배치 계획 (기존 클래스 확장)
- **상수**: `DEFAULT_GRID_SIZE = 32`, `DEFAULT_TUNNEL_SPACING = 4`
- **테스트**: `GridMiningPatternTest.testGridGeneration()`
- **의존**: 103

### 132. [x] [나선형 채굴 패턴]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/SpiralMiningPattern.java`
- **추가**: `generateSpiral(BlockPos center, int radius, int depthPerLoop)` — 나선형 하강 채굴 패턴 (기존 클래스 확장)
- **상수**: `SPIRAL_WIDTH = 2`, `SPIRAL_DEPTH_PER_LOOP = 3`
- **테스트**: `SpiralMiningPatternTest.testSpiralGeneration()`
- **의존**: 없음

### 133. [x] [채굴 안전 점수]
- **파일**: `src/main/java/dev/aicompanion/mod/build/MiningSafetyGuard.java`
- **추가**: `calculateSafetyScore(BlockPos pos, boolean hasLavaNearby, boolean hasMobsNearby, int lightLevel)` — 현재 위치 채굴 안전 점수 (기존 클래스 확장)
- **상수**: `SAFETY_LAVA_PENALTY = 30`, `SAFETY_MOB_PENALTY = 20`, `SAFETY_DARK_PENALTY = 10`
- **테스트**: `MiningSafetyGuardTest.testSafetyScore()`
- **의존**: 없음

### 134. [x] [위험 시 자동 후퇴]
- **파일**: `src/main/java/dev/aicompanion/mod/build/MiningSafetyGuard.java`
- **추가**: `shouldRetreatFromMining(float safetyScore, float healthPct)` — 안전 점수 낮을 때 채굴 중단 판단
- **상수**: `SAFETY_RETREAT_THRESHOLD = 30.0F`, `HEALTH_RETREAT_THRESHOLD = 0.3F`
- **테스트**: `MiningSafetyGuardTest.testMiningRetreat()`
- **의존**: 133

### 135. [x] [자동 보고 — 희귀 발견]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningAutoReporter.java`
- **추가**: `reportRareDiscovery(String oreType, int count, BlockPos location)` — 희귀 광석 발견 시 자동 보고 코드 생성 (기존 클래스 확장)
- **상수**: `RARE_ORES_CODE = "mining.rare_ores"`, `REPORT_DIAMOND = "report.diamond"`, `REPORT_EMERALD = "report.emerald"`, `REPORT_ANCIENT_DEBRIS = "report.ancient_debris"`
- **테스트**: `MiningAutoReporterTest.testRareDiscoveryReport()`
- **의존**: 없음

### 136. [x] [채굴 총합 리포트]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningGrandReport.java`
- **추가**: `generateGrandReport(List<Map<String, Integer>> allSessions)` — 전체 채굴 세션 총합 리포트 (기존 클래스 확장)
- **상수**: `REPORT_CODE = "mining.grand_report"`
- **테스트**: `MiningGrandReportTest.testGrandReportGeneration()`
- **의존**: 109

### 137. [x] [스포너 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/SpawnerDetector.java`
- **추가**: `detectSpawner(BlockPos miningPos, int scanRadius)` — 채굴 중 스포너 감지 → 보고 (기존 클래스 확장)
- **상수**: `SPAWNER_SCAN_RADIUS = 8`, `SPAWNER_REPORT_CODE = "mining.spawner_found"`
- **테스트**: `SpawnerDetectorTest.testSpawnerDetection()`
- **의존**: 없음

### 138. [x] [채굴 마일스톤 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/MiningMilestoneTracker.java`
- **추가**: `checkMilestone(int totalOresMined)` — 총 채굴량 마일스톤 도달 시 알림 코드 (기존 클래스 확장)
- **상수**: `MILESTONE_100 = 100`, `MILESTONE_500 = 500`, `MILESTONE_1000 = 1000`, `MILESTONE_CODE = "mining.milestone"`
- **테스트**: `MiningMilestoneTrackerTest.testMilestoneCheck()`
- **의존**: 없음

### 139. [x] [XP 오브 수집 최적화]
- **파일**: `src/main/java/dev/aicompanion/mod/build/mining/XpOrbCollector.java`
- **추가**: `collectNearbyXpOrbs(BlockPos currentPos, int collectRadius)` — 채굴 중 근처 XP 오브 수집 경로 최적화 (기존 클래스 확장)
- **상수**: `XP_COLLECT_RADIUS = 5`
- **테스트**: `XpOrbCollectorTest.testXpOrbCollection()`
- **의존**: 없음

### 140. [x] [채굴 시스템 통합 틱]
- **파일**: `src/main/java/dev/aicompanion/mod/build/DigController.java`
- **추가**: `tickMiningOptimization(CompanionEntity companion, long gameTick)` — C-101~139의 모든 채굴 최적화 모듈 통합 틱 (기존 DigController 확장)
- **상수**: `MINING_OPT_TICK_INTERVAL = 5`
- **테스트**: `DigControllerTest.testMiningOptimizationTick()`
- **의존**: 101~139

---

## D. 메모리 지능 (141-190)

### 141. [x] [시맨틱 태그 기반 메모리 인덱싱]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/SemanticTagIndex.java`
- **추가**: `SemanticTagIndex` 클래스 생성, `indexMemory(MemoryEvent event, List<String> tags)` — 기억에 시맨틱 태그 부여 및 인덱싱
- **상수**: `MAX_TAGS_PER_MEMORY = 5`, `TAG_COMBAT = "tag.combat"`, `TAG_BUILD = "tag.build"`, `TAG_GATHER = "tag.gather"`, `TAG_SOCIAL = "tag.social"`
- **테스트**: `SemanticTagIndexTest.testMemoryIndexing()`
- **의존**: 없음

### 142. [x] [태그 기반 메모리 검색]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/SemanticTagIndex.java`
- **추가**: `searchByTag(String tag, int maxResults)` — 태그로 관련 기억 검색
- **상수**: `DEFAULT_MAX_RESULTS = 10`
- **테스트**: `SemanticTagIndexTest.testTagSearch()`
- **의존**: 141

### 143. [x] [메모리 중요도 자동 채점]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryImportanceScorer.java`
- **추가**: `MemoryImportanceScorer` 클래스 생성, `scoreImportance(MemoryEvent event)` — 기억 중요도 0.0~1.0 자동 채점 (전투/발견=높음, 일상=낮음)
- **상수**: `IMPORTANCE_COMBAT = 0.9F`, `IMPORTANCE_DISCOVERY = 0.8F`, `IMPORTANCE_BUILD = 0.6F`, `IMPORTANCE_ROUTINE = 0.2F`
- **테스트**: `MemoryImportanceScorerTest.testImportanceScoring()`
- **의존**: 없음

### 144. [x] [중요도 기반 메모리 유지/삭제]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryImportanceScorer.java`
- **추가**: `shouldRetain(float importanceScore, long ageInTicks)` — 중요도와 나이 기반 유지/삭제 판단
- **상수**: `RETENTION_THRESHOLD = 0.3F`, `AGE_DECAY_RATE = 0.001F`
- **테스트**: `MemoryImportanceScorerTest.testRetentionDecision()`
- **의존**: 143

### 145. [x] [유사 기억 통합 — 중복 병합]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryConsolidator.java`
- **추가**: `MemoryConsolidator` 클래스 생성, `findDuplicates(List<MemoryEvent> memories)` — 유사 기억 찾기 (같은 유형+위치+시간대)
- **상수**: `SIMILARITY_TIME_WINDOW_TICKS = 2400`, `SIMILARITY_DISTANCE = 10`, `SIMILARITY_THRESHOLD = 0.8F`
- **테스트**: `MemoryConsolidatorTest.testDuplicateDetection()`
- **의존**: 없음

### 146. [x] [중복 기억 병합 실행]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryConsolidator.java`
- **추가**: `mergeMemories(MemoryEvent primary, MemoryEvent duplicate)` — 두 유사 기억을 하나로 병합 (빈도 카운터 증가)
- **상수**: `MERGE_KEEP_LATEST = true`
- **테스트**: `MemoryConsolidatorTest.testMemoryMerge()`
- **의존**: 145

### 147. [x] [공간 기억 히트맵 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/SpatialMemoryHeatmap.java`
- **추가**: `SpatialMemoryHeatmap` 클래스 생성, `recordSpatialEvent(BlockPos pos, String eventType)` — 위치별 이벤트 빈도 히트맵
- **상수**: `HEATMAP_CELL_SIZE = 16`, `MAX_HEATMAP_CELLS = 200`
- **테스트**: `SpatialMemoryHeatmapTest.testSpatialEventRecording()`
- **의존**: 없음

### 148. [x] [히트맵 기반 위험/안전 지역 식별]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/SpatialMemoryHeatmap.java`
- **추가**: `identifyHotspots(String eventType, int topN)` — 이벤트 유형별 핫스팟(위험 지역/자원 풍부 지역) 식별
- **상수**: `HOTSPOT_MIN_COUNT = 3`
- **테스트**: `SpatialMemoryHeatmapTest.testHotspotIdentification()`
- **의존**: 147

### 149. [x] [시간 가중 기억 감쇠]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryDecayManager.java`
- **추가**: `MemoryDecayManager` 클래스 생성, `applyTimeDecay(List<MemoryEvent> memories, long currentTick)` — 시간 경과에 따른 기억 중요도 감쇠
- **상수**: `DECAY_HALF_LIFE_TICKS = 72000`, `MIN_IMPORTANCE_AFTER_DECAY = 0.05F`
- **테스트**: `MemoryDecayManagerTest.testTimeDecay()`
- **의존**: 143

### 150. [x] [중요 기억 감쇠 면제]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryDecayManager.java`
- **추가**: `isDecayExempt(MemoryEvent event)` — 중요 기억(보스 전투/발견/마일스톤) 감쇠 면제
- **상수**: `EXEMPT_IMPORTANCE_THRESHOLD = 0.9F`
- **테스트**: `MemoryDecayManagerTest.testDecayExemption()`
- **의존**: 149

### 151. [x] [크로스 도메인 기억 연결 — 전투+위치]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryLinkGraph.java`
- **추가**: `MemoryLinkGraph` 클래스 생성, `linkMemories(MemoryEvent a, MemoryEvent b, String linkType)` — 관련 기억 간 연결 (전투+위치, 건축+자원)
- **상수**: `LINK_SPATIAL = "link.spatial"`, `LINK_TEMPORAL = "link.temporal"`, `LINK_CAUSAL = "link.causal"`, `MAX_LINKS = 500`
- **테스트**: `MemoryLinkGraphTest.testMemoryLinking()`
- **의존**: 없음

### 152. [x] [연결된 기억 체인 조회]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryLinkGraph.java`
- **추가**: `getLinkedMemories(MemoryEvent event, int depth)` — 연결된 기억 체인 N단계까지 조회
- **상수**: `MAX_LINK_DEPTH = 3`
- **테스트**: `MemoryLinkGraphTest.testLinkedMemoryRetrieval()`
- **의존**: 151

### 153. [x] [기억 기반 행동 예측]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryBehaviorPredictor.java`
- **추가**: `MemoryBehaviorPredictor` 클래스 생성, `predictNextAction(List<MemoryEvent> recentMemories)` — 최근 기억 패턴에서 다음 행동 예측 코드 반환
- **상수**: `PREDICTION_CONFIDENCE_MIN = 0.4F`, `PREDICTION_WINDOW = 10`
- **테스트**: `MemoryBehaviorPredictorTest.testActionPrediction()`
- **의존**: 없음

### 154. [x] [예측 기반 선제 준비]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryBehaviorPredictor.java`
- **추가**: `getPreparationAction(String predictedAction)` — 예측된 행동에 대한 선제 준비 코드 (채굴 예측→곡괭이 장비)
- **상수**: `PREP_EQUIP_PICKAXE = "prep.equip_pickaxe"`, `PREP_EQUIP_SWORD = "prep.equip_sword"`, `PREP_HEAL = "prep.heal"`
- **테스트**: `MemoryBehaviorPredictorTest.testPreparationAction()`
- **의존**: 153

### 155. [x] [POI 네트워크 그래프 — 거리 포함]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/PoiNetworkGraph.java`
- **추가**: `PoiNetworkGraph` 클래스 생성, `addPoi(String poiId, BlockPos pos, String poiType)`, `calculateDistance(String poiA, String poiB)` — POI 간 거리 네트워크 관리
- **상수**: `MAX_POI_NODES = 100`, `POI_TYPE_HOME = "poi.home"`, `POI_TYPE_MINE = "poi.mine"`, `POI_TYPE_FARM = "poi.farm"`
- **테스트**: `PoiNetworkGraphTest.testPoiDistanceCalculation()`
- **의존**: 없음

### 156. [x] [POI 최근접 탐색]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/PoiNetworkGraph.java`
- **추가**: `findNearestPoi(BlockPos currentPos, String poiType)` — 현재 위치에서 가장 가까운 특정 유형 POI 반환
- **상수**: 없음
- **테스트**: `PoiNetworkGraphTest.testNearestPoiSearch()`
- **의존**: 155

### 157. [x] [경험 요약 — 일일]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/ExperienceSummarizer.java`
- **추가**: `ExperienceSummarizer` 클래스 생성, `summarizeDay(List<MemoryEvent> dailyEvents)` — 하루 경험 요약 데이터 생성 (주요 활동/발견/전투)
- **상수**: `SUMMARY_MAX_ITEMS = 5`, `DAY_TICKS = 24000`
- **테스트**: `ExperienceSummarizerTest.testDailySummary()`
- **의존**: 없음

### 158. [x] [경험 요약 — 주간]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/ExperienceSummarizer.java`
- **추가**: `summarizeWeek(List<Map<String, Object>> dailySummaries)` — 주간 경험 요약 (트렌드/성과/아쉬운 점)
- **상수**: `WEEK_DAYS = 7`
- **테스트**: `ExperienceSummarizerTest.testWeeklySummary()`
- **의존**: 157

### 159. [x] [기억 용량 관리]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryCapacityManager.java`
- **추가**: `MemoryCapacityManager` 클래스 생성, `checkCapacity(int currentSize, int maxSize)` — 기억 용량 초과 시 정리 트리거
- **상수**: `MAX_MEMORIES = 500`, `CLEANUP_TRIGGER_PCT = 0.9F`, `CLEANUP_TARGET_PCT = 0.7F`
- **테스트**: `MemoryCapacityManagerTest.testCapacityCheck()`
- **의존**: 없음

### 160. [x] [용량 초과 시 정리 — 낮은 중요도 제거]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryCapacityManager.java`
- **추가**: `cleanup(List<MemoryEvent> memories, float targetUsage)` — 중요도 낮은 기억부터 제거하여 용량 목표 달성
- **상수**: 없음 (159 상수 재사용)
- **테스트**: `MemoryCapacityManagerTest.testCleanup()`
- **의존**: 143, 159

### 161. [x] [메모리 우선순위 큐]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryPriorityQueue.java`
- **추가**: `MemoryPriorityQueue` 클래스 생성, `enqueue(MemoryEvent event, float priority)`, `dequeue()` — 중요도 기반 메모리 우선순위 큐
- **상수**: `QUEUE_MAX_SIZE = 100`
- **테스트**: `MemoryPriorityQueueTest.testPriorityOrdering()`
- **의존**: 143

### 162. [x] [에피소딕 vs 시맨틱 기억 분리]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryTypeClassifier.java`
- **추가**: `MemoryTypeClassifier` 클래스 생성, `classify(MemoryEvent event)` — 에피소딕(일회성 사건) vs 시맨틱(일반 지식) 기억 분류
- **상수**: `enum MemoryCategory { EPISODIC, SEMANTIC }`, `EPISODIC_TYPES = "COMBAT,DISCOVERY"`, `SEMANTIC_TYPES = "LOCATION,RECIPE"`
- **테스트**: `MemoryTypeClassifierTest.testMemoryClassification()`
- **의존**: 없음

### 163. [x] [시맨틱 기억 빈도 기반 강화]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryTypeClassifier.java`
- **추가**: `strengthenSemantic(MemoryEvent event, int repeatCount)` — 반복 경험으로 시맨틱 기억 강화
- **상수**: `SEMANTIC_STRENGTH_PER_REPEAT = 0.1F`
- **테스트**: `MemoryTypeClassifierTest.testSemanticStrengthening()`
- **의존**: 162

### 164. [x] [메모리 신뢰도 채점]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryConfidenceScorer.java`
- **추가**: `MemoryConfidenceScorer` 클래스 생성, `scoreConfidence(MemoryEvent event, long currentTick)` — 기억 신뢰도 (시간 경과/반복 검증) 점수
- **상수**: `INITIAL_CONFIDENCE = 0.8F`, `CONFIDENCE_DECAY_RATE = 0.01F`, `VERIFICATION_BOOST = 0.1F`
- **테스트**: `MemoryConfidenceScorerTest.testConfidenceScoring()`
- **의존**: 없음

### 165. [x] [기억 충돌 해결]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryConflictResolver.java`
- **추가**: `MemoryConflictResolver` 클래스 생성, `resolveConflict(MemoryEvent older, MemoryEvent newer)` — 모순된 기억(같은 장소에 대한 다른 정보) 해결
- **상수**: `CONFLICT_STRATEGY_NEWER_WINS = "conflict.newer"`, `CONFLICT_STRATEGY_HIGHER_CONFIDENCE = "conflict.confidence"`
- **테스트**: `MemoryConflictResolverTest.testConflictResolution()`
- **의존**: 164

### 166. [x] [메모리 백업/복원]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryBackupManager.java`
- **추가**: `MemoryBackupManager` 클래스 생성, `createBackup(MemorySystem system, NbtCompound nbt)` — 전체 메모리 시스템 NBT 백업
- **상수**: `BACKUP_NBT_KEY = "memory_backup"`, `BACKUP_VERSION = 2`
- **테스트**: `MemoryBackupManagerTest.testBackupCreation()`
- **의존**: 없음

### 167. [x] [백업에서 복원]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryBackupManager.java`
- **추가**: `restoreFromBackup(NbtCompound nbt)` — NBT 백업에서 메모리 시스템 복원
- **상수**: 없음 (166 상수 재사용)
- **테스트**: `MemoryBackupManagerTest.testBackupRestore()`
- **의존**: 166

### 168. [x] [메모리 통계 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryStatsGenerator.java`
- **추가**: `MemoryStatsGenerator` 클래스 생성, `generateStats(MemorySystem system)` — 메모리 통계 (총 기억 수/유형 분포/평균 중요도/가장 오래된 기억)
- **상수**: `STAT_TOTAL = "stat.total"`, `STAT_BY_TYPE = "stat.by_type"`, `STAT_AVG_IMPORTANCE = "stat.avg_importance"`
- **테스트**: `MemoryStatsGeneratorTest.testStatsGeneration()`
- **의존**: 없음

### 169. [x] [메모리 접근 빈도 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryAccessTracker.java`
- **추가**: `MemoryAccessTracker` 클래스 생성, `recordAccess(String memoryId, long tick)` — 기억 접근 빈도 추적
- **상수**: `MAX_ACCESS_RECORDS = 1000`
- **테스트**: `MemoryAccessTrackerTest.testAccessRecording()`
- **의존**: 없음

### 170. [x] [자주 접근 기억 캐시]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryAccessTracker.java`
- **추가**: `getFrequentlyAccessed(int topN)` — 가장 자주 접근하는 기억 N개 반환 (캐시 후보)
- **상수**: `FREQUENT_ACCESS_THRESHOLD = 5`
- **테스트**: `MemoryAccessTrackerTest.testFrequentAccessRetrieval()`
- **의존**: 169

### 171. [x] [LLM 컨텍스트용 메모리 관련성 점수]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryRelevanceScorer.java`
- **추가**: `MemoryRelevanceScorer` 클래스 생성, `scoreRelevance(MemoryEvent event, String currentContext, BlockPos currentPos)` — 현재 상황과의 관련성 점수
- **상수**: `RELEVANCE_SPATIAL_WEIGHT = 0.3F`, `RELEVANCE_TEMPORAL_WEIGHT = 0.2F`, `RELEVANCE_TYPE_WEIGHT = 0.3F`, `RELEVANCE_IMPORTANCE_WEIGHT = 0.2F`
- **테스트**: `MemoryRelevanceScorerTest.testRelevanceScoring()`
- **의존**: 143

### 172. [x] [LLM 컨텍스트 메모리 선택]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryRelevanceScorer.java`
- **추가**: `selectForLlmContext(List<MemoryEvent> allMemories, String context, int maxCount)` — LLM에 전달할 가장 관련 높은 기억 선택
- **상수**: `DEFAULT_LLM_MEMORY_COUNT = 6`
- **테스트**: `MemoryRelevanceScorerTest.testLlmContextSelection()`
- **의존**: 171

### 173. [x] [오래된 기억 압축]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryCompressor.java`
- **추가**: `MemoryCompressor` 클래스 생성, `compressOldMemories(List<MemoryEvent> memories, long currentTick, long ageThreshold)` — 오래된 기억을 요약으로 압축
- **상수**: `COMPRESSION_AGE_THRESHOLD_TICKS = 144000`, `COMPRESSED_SUMMARY_MAX_LENGTH = 50`
- **테스트**: `MemoryCompressorTest.testMemoryCompression()`
- **의존**: 없음

### 174. [x] [압축 기억 조회]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryCompressor.java`
- **추가**: `getCompressedMemories(int count)` — 압축된 요약 기억 조회
- **상수**: 없음
- **테스트**: `MemoryCompressorTest.testCompressedRetrieval()`
- **의존**: 173

### 175. [x] [메모리 자동 태깅 규칙]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/SemanticTagIndex.java`
- **추가**: `autoTag(MemoryEvent event)` — 이벤트 유형/위치/관련 엔티티에서 자동 태그 추출
- **상수**: `AUTO_TAG_MAX = 3`
- **테스트**: `SemanticTagIndexTest.testAutoTagging()`
- **의존**: 141

### 176. [x] [기억 시간대 분류]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryTimeClassifier.java`
- **추가**: `MemoryTimeClassifier` 클래스 생성, `classifyByTime(MemoryEvent event, long currentTick)` — 기억 시간대 분류 (방금/최근/오래된/아주 오래된)
- **상수**: `TIME_JUST_NOW_TICKS = 1200`, `TIME_RECENT_TICKS = 24000`, `TIME_OLD_TICKS = 144000`
- **테스트**: `MemoryTimeClassifierTest.testTimeClassification()`
- **의존**: 없음

### 177. [x] [기억 연상 트리거]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryAssociationTrigger.java`
- **추가**: `MemoryAssociationTrigger` 클래스 생성, `triggerAssociation(String currentContext, BlockPos currentPos)` — 현재 상황에서 관련 기억 연상 트리거
- **상수**: `ASSOCIATION_SPATIAL_RADIUS = 20`, `ASSOCIATION_MAX_RESULTS = 3`
- **테스트**: `MemoryAssociationTriggerTest.testAssociationTrigger()`
- **의존**: 147, 151

### 178. [x] [연상된 기억 대화 소재화]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemoryAssociationTrigger.java`
- **추가**: `convertToDialogueTopic(MemoryEvent associatedMemory)` — 연상된 기억을 대화 소재 코드로 변환
- **상수**: `TOPIC_REMEMBER_COMBAT = "topic.remember_combat"`, `TOPIC_REMEMBER_BUILD = "topic.remember_build"`, `TOPIC_REMEMBER_DISCOVER = "topic.remember_discover"`
- **테스트**: `MemoryAssociationTriggerTest.testDialogueTopicConversion()`
- **의존**: 177

### 179. [x] [플레이어 피드백 학습 기억]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/PlayerFeedbackLearning.java`
- **추가**: `recordFeedback(String actionType, boolean positive, long tick)` — 플레이어 피드백(칭찬/불만)을 학습 기억에 저장 (기존 클래스 확장)
- **상수**: `POSITIVE_FEEDBACK_BOOST = 0.2F`, `NEGATIVE_FEEDBACK_PENALTY = 0.3F`
- **테스트**: `PlayerFeedbackLearningTest.testFeedbackRecording()`
- **의존**: 없음

### 180. [x] [피드백 기반 행동 조정]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/PlayerFeedbackLearning.java`
- **추가**: `getActionAdjustment(String actionType)` — 누적 피드백에 따른 행동 빈도/방식 조정 계수
- **상수**: `ADJUSTMENT_MAX = 0.5F`, `ADJUSTMENT_MIN = -0.5F`
- **테스트**: `PlayerFeedbackLearningTest.testActionAdjustment()`
- **의존**: 179

### 181. [x] [학습 에피소드 결과 기반 전략 선호도]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/LearningEpisodeTracker.java`
- **추가**: `recordEpisodeResult(String strategy, boolean success, float reward)` — 전략별 성공/실패 기록 (기존 클래스 확장)
- **상수**: `MAX_EPISODES = 200`
- **테스트**: `LearningEpisodeTrackerTest.testEpisodeRecording()`
- **의존**: 없음

### 182. [x] [전략 성공률 기반 자동 선택]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/LearningEpisodeTracker.java`
- **추가**: `selectBestStrategy(List<String> availableStrategies)` — 성공률 기반 최적 전략 자동 선택
- **상수**: `MIN_EPISODES_FOR_SELECTION = 5`, `EXPLORATION_RATE = 0.1F`
- **테스트**: `LearningEpisodeTrackerTest.testStrategySelection()`
- **의존**: 181

### 183. [x] [습관 프로필 — 시간대별 행동]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/HabitProfile.java`
- **추가**: `recordHabit(String activity, long worldTimeTicks)` — 시간대별 활동 습관 기록 (기존 클래스 확장)
- **상수**: `HABIT_SLOTS = 4`, `HABIT_MORNING = 0`, `HABIT_AFTERNOON = 1`, `HABIT_EVENING = 2`, `HABIT_NIGHT = 3`
- **테스트**: `HabitProfileTest.testHabitRecording()`
- **의존**: 없음

### 184. [x] [습관 기반 선제 준비]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/HabitProfile.java`
- **추가**: `predictActivity(long worldTimeTicks)` — 시간대별 습관 패턴에서 다음 활동 예측
- **상수**: `PREDICTION_MIN_CONFIDENCE = 0.5F`
- **테스트**: `HabitProfileTest.testActivityPrediction()`
- **의존**: 183

### 185. [x] [인벤토리 변화 분석]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/InventoryDeltaAnalyzer.java`
- **추가**: `analyzeDelta(Map<String, Integer> before, Map<String, Integer> after)` — 인벤토리 변화(획득/소비) 분석 (기존 클래스 확장)
- **상수**: `DELTA_GAINED = "delta.gained"`, `DELTA_LOST = "delta.lost"`
- **테스트**: `InventoryDeltaAnalyzerTest.testDeltaAnalysis()`
- **의존**: 없음

### 186. [x] [인벤토리 변화 기억 자동 기록]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/InventoryDeltaAnalyzer.java`
- **추가**: `recordSignificantDelta(Map<String, Integer> delta, MemorySystem memory)` — 중요한 인벤토리 변화만 기억에 기록
- **상수**: `SIGNIFICANT_DELTA_THRESHOLD = 10`
- **테스트**: `InventoryDeltaAnalyzerTest.testSignificantDeltaRecording()`
- **의존**: 185

### 187. [x] [플레이어 선호 모델]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/PlayerPreferenceModel.java`
- **추가**: `updatePreference(String category, String preference, float score)` — 플레이어 선호도 모델 갱신 (기존 클래스 확장)
- **상수**: `MAX_PREFERENCES = 50`, `PREFERENCE_DECAY_RATE = 0.01F`
- **테스트**: `PlayerPreferenceModelTest.testPreferenceUpdate()`
- **의존**: 없음

### 188. [x] [선호도 기반 자발적 행동 선택]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/PlayerPreferenceModel.java`
- **추가**: `suggestAction(List<String> availableActions)` — 플레이어 선호도에 맞는 자발적 행동 제안
- **상수**: `SUGGESTION_CONFIDENCE_MIN = 0.5F`
- **테스트**: `PlayerPreferenceModelTest.testActionSuggestion()`
- **의존**: 187

### 189. [x] [메모리 시스템 NBT 통합 직렬화]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemorySystem.java`
- **추가**: `writeFullMemoryNbt(NbtCompound nbt)` — D-141~188의 모든 메모리 확장 데이터 통합 NBT 저장 (기존 MemorySystem 확장)
- **상수**: `MEMORY_NBT_VERSION = 2`
- **테스트**: `MemorySystemTest.testFullNbtSerialization()`
- **의존**: 166

### 190. [x] [메모리 시스템 통합 틱]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemorySystem.java`
- **추가**: `tickMemoryIntelligence(CompanionEntity companion, long gameTick)` — D-141~189의 모든 메모리 지능 모듈 통합 틱 (기존 MemorySystem 확장)
- **상수**: `MEMORY_INTELLIGENCE_TICK_INTERVAL = 20`
- **테스트**: `MemorySystemTest.testMemoryIntelligenceTick()`
- **의존**: 141~189

---

## E. 자원 관리 AI (191-240)

### 191. [x] [인벤토리 슬롯 최적화]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/InventoryOrganizer.java`
- **추가**: `optimizeSlots(List<ItemStack> inventory)` — 인벤토리 슬롯 정리 (같은 아이템 합치기/유형별 정렬) (기존 클래스 확장)
- **상수**: `SORT_CATEGORY_TOOLS = 0`, `SORT_CATEGORY_WEAPONS = 1`, `SORT_CATEGORY_BLOCKS = 2`, `SORT_CATEGORY_FOOD = 3`, `SORT_CATEGORY_OTHER = 4`
- **테스트**: `InventoryOrganizerTest.testSlotOptimization()`
- **의존**: 없음

### 192. [x] [상자 카테고리 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ChestCategorizer.java`
- **추가**: `ChestCategorizer` 클래스 생성, `categorizeChest(BlockPos chestPos, List<ItemStack> contents)` — 상자 내용물 분석 후 카테고리 할당
- **상수**: `CATEGORY_TOOLS = "chest.tools"`, `CATEGORY_BLOCKS = "chest.blocks"`, `CATEGORY_FOOD = "chest.food"`, `CATEGORY_VALUABLES = "chest.valuables"`, `CATEGORY_MIXED = "chest.mixed"`
- **테스트**: `ChestCategorizerTest.testChestCategorization()`
- **의존**: 없음

### 193. [x] [상자 카테고리 기억]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ChestCategorizer.java`
- **추가**: `rememberChestCategory(BlockPos chestPos, String category, MemorySystem memory)` — 상자 카테고리 기억 시스템에 저장
- **상수**: `MAX_REMEMBERED_CHESTS = 50`
- **테스트**: `ChestCategorizerTest.testChestCategoryMemory()`
- **의존**: 192

### 194. [x] [태스크용 자원 우선순위 큐]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ResourcePriorityQueue.java`
- **추가**: `ResourcePriorityQueue` 클래스 생성, `enqueueResource(String itemType, int quantity, String taskId, int priority)` — 태스크별 필요 자원 우선순위 큐
- **상수**: `PRIORITY_URGENT = 0`, `PRIORITY_HIGH = 1`, `PRIORITY_NORMAL = 5`, `MAX_QUEUE_SIZE = 50`
- **테스트**: `ResourcePriorityQueueTest.testResourcePrioritization()`
- **의존**: 없음

### 195. [x] [크래프팅 의존성 체인 풀기]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/CraftingDependencyResolver.java`
- **추가**: `CraftingDependencyResolver` 클래스 생성, `resolveDependencyChain(String targetItem, int quantity)` — 제작 의존성 트리 해석 (다이아 검 → 다이아 2 + 막대 1)
- **상수**: `MAX_DEPENDENCY_DEPTH = 5`
- **테스트**: `CraftingDependencyResolverTest.testDependencyChain()`
- **의존**: 없음

### 196. [x] [의존성 기반 부족 자원 목록 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/CraftingDependencyResolver.java`
- **추가**: `getMissingResources(String targetItem, int quantity, Map<String, Integer> inventory)` — 제작에 필요하지만 부족한 자원 목록
- **상수**: 없음
- **테스트**: `CraftingDependencyResolverTest.testMissingResources()`
- **의존**: 195

### 197. [x] [제련 배치 큐 최적화]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/SmeltingBatchOptimizer.java`
- **추가**: `SmeltingBatchOptimizer` 클래스 생성, `optimizeBatch(Map<String, Integer> smeltableItems, int fuelCount)` — 연료 효율 최대화 제련 배치 순서
- **상수**: `COAL_SMELT_COUNT = 8`, `WOOD_SMELT_COUNT = 1`, `LAVA_BUCKET_SMELT_COUNT = 100`
- **테스트**: `SmeltingBatchOptimizerTest.testBatchOptimization()`
- **의존**: 없음

### 198. [x] [플레이어와 자원 공유 프로토콜]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ResourceSharingProtocol.java`
- **추가**: `ResourceSharingProtocol` 클래스 생성, `shouldShareWith Player(String itemType, int companionCount, int playerCount, float trustLevel)` — 플레이어에게 자원 공유 판단
- **상수**: `SHARE_TRUST_THRESHOLD = 30.0F`, `SHARE_FOOD_ALWAYS = true`, `SHARE_RATIO = 0.5F`
- **테스트**: `ResourceSharingProtocolTest.testSharingDecision()`
- **의존**: 없음

### 199. [x] [여분 아이템 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/SurplusDetector.java`
- **추가**: `SurplusDetector` 클래스 생성, `detectSurplus(Map<String, Integer> inventory, Map<String, Integer> reservedAmounts)` — 예약량 초과 아이템 식별
- **상수**: `SURPLUS_THRESHOLD_MULTIPLIER = 2.0F`
- **테스트**: `SurplusDetectorTest.testSurplusDetection()`
- **의존**: 없음

### 200. [x] [부족 조기 경고 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ShortageWarningSystem.java`
- **추가**: `ShortageWarningSystem` 클래스 생성, `checkShortage(Map<String, Integer> inventory, Map<String, Integer> minRequired)` — 필수 자원 부족 조기 경고
- **상수**: `WARNING_FOOD_MIN = 5`, `WARNING_TOOL_DURABILITY_PCT = 0.2F`, `SHORTAGE_CODE = "resource.shortage"`
- **테스트**: `ShortageWarningSystemTest.testShortageDetection()`
- **의존**: 없음

### 201. [x] [부족 경고 우선순위]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ShortageWarningSystem.java`
- **추가**: `prioritizeShortages(List<String> shortageItems)` — 부족 자원 우선순위 정렬 (식량>도구>블록)
- **상수**: `SHORTAGE_PRIORITY_FOOD = 100`, `SHORTAGE_PRIORITY_TOOL = 80`, `SHORTAGE_PRIORITY_BLOCK = 40`
- **테스트**: `ShortageWarningSystemTest.testShortagePrioritization()`
- **의존**: 200

### 202. [x] [알려진 상자에서 자동 보충]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/AutoRestockController.java`
- **추가**: `AutoRestockController` 클래스 생성, `planRestock(String itemType, int neededCount, List<BlockPos> knownChests)` — 알려진 상자에서 자동 보충 계획
- **상수**: `RESTOCK_SEARCH_RADIUS = 50`, `MAX_RESTOCK_TRIPS = 3`
- **테스트**: `AutoRestockControllerTest.testRestockPlanning()`
- **의존**: 192

### 203. [x] [가장 가까운 자원 상자 찾기]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/AutoRestockController.java`
- **추가**: `findNearestChestWithItem(String itemType, BlockPos currentPos, List<BlockPos> knownChests)` — 특정 아이템이 있는 가장 가까운 상자 찾기
- **상수**: 없음
- **테스트**: `AutoRestockControllerTest.testNearestChestFind()`
- **의존**: 192, 202

### 204. [x] [계획된 태스크용 자원 예약]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ResourceReservationManager.java`
- **추가**: `ResourceReservationManager` 클래스 생성, `reserve(String taskId, Map<String, Integer> requiredResources)` — 태스크에 필요한 자원 미리 예약
- **상수**: `MAX_RESERVATIONS = 10`, `RESERVATION_TIMEOUT_TICKS = 6000`
- **테스트**: `ResourceReservationManagerTest.testResourceReservation()`
- **의존**: 없음

### 205. [x] [예약 해제 — 태스크 완료/취소]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ResourceReservationManager.java`
- **추가**: `release(String taskId)` — 태스크 완료/취소 시 예약 해제
- **상수**: 없음
- **테스트**: `ResourceReservationManagerTest.testReservationRelease()`
- **의존**: 204

### 206. [x] [스택 가능 아이템 합치기]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/InventoryOrganizer.java`
- **추가**: `consolidateStacks(List<ItemStack> inventory)` — 같은 아이템 불완전 스택 합치기
- **상수**: `CONSOLIDATION_MIN_PARTIAL_STACKS = 2`
- **테스트**: `InventoryOrganizerTest.testStackConsolidation()`
- **의존**: 191

### 207. [x] [쓰레기 아이템 식별]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/JunkItemIdentifier.java`
- **추가**: `JunkItemIdentifier` 클래스 생성, `identifyJunk(List<ItemStack> inventory, Map<String, Integer> reservedItems)` — 예약되지 않은 저가치 아이템 식별
- **상수**: `JUNK_VALUE_THRESHOLD = 5`, `JUNK_ITEMS_CODE = "junk.common_items"`
- **테스트**: `JunkItemIdentifierTest.testJunkIdentification()`
- **의존**: 없음

### 208. [x] [쓰레기 자동 처리 — 버리기/상자 넣기]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/JunkItemIdentifier.java`
- **추가**: `getDisposalAction(String itemType, boolean hasNearbyChest)` — 쓰레기 아이템 처리 방법(버리기/상자) 결정
- **상수**: `DISPOSAL_DROP = "disposal.drop"`, `DISPOSAL_CHEST = "disposal.chest"`
- **테스트**: `JunkItemIdentifierTest.testDisposalAction()`
- **의존**: 207

### 209. [x] [자원 사용률 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ResourceUsageTracker.java`
- **추가**: `ResourceUsageTracker` 클래스 생성, `recordUsage(String itemType, int amount, String purpose)` — 자원 사용량/용도 추적
- **상수**: `MAX_USAGE_RECORDS = 200`, `USAGE_PURPOSE_BUILD = "usage.build"`, `USAGE_PURPOSE_CRAFT = "usage.craft"`, `USAGE_PURPOSE_COMBAT = "usage.combat"`
- **테스트**: `ResourceUsageTrackerTest.testUsageRecording()`
- **의존**: 없음

### 210. [x] [자원 소비 예측]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ResourceUsageTracker.java`
- **추가**: `predictUsage(String itemType, long futureTicks)` — 과거 사용률에서 미래 소비량 예측
- **상수**: `PREDICTION_MIN_DATA_POINTS = 10`
- **테스트**: `ResourceUsageTrackerTest.testUsagePrediction()`
- **의존**: 209

### 211. [x] [크래프팅 자재 계산기]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/CraftingMaterialCalculator.java`
- **추가**: `CraftingMaterialCalculator` 클래스 생성, `calculateRequired(String targetItem, int quantity)` — 최종 제품 제작에 필요한 원자재 총량 계산
- **상수**: `MAX_RECIPE_LOOKUP_DEPTH = 5`
- **테스트**: `CraftingMaterialCalculatorTest.testMaterialCalculation()`
- **의존**: 195

### 212. [x] [도구 제작 우선순위]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ToolCraftingPrioritizer.java`
- **추가**: `ToolCraftingPrioritizer` 클래스 생성, `prioritizeToolCrafting(List<ItemStack> currentTools, Map<String, Integer> availableMaterials)` — 부족한/마모된 도구 제작 우선순위
- **상수**: `TOOL_PRIORITY_PICKAXE = 100`, `TOOL_PRIORITY_SWORD = 90`, `TOOL_PRIORITY_AXE = 70`, `TOOL_PRIORITY_SHOVEL = 50`
- **테스트**: `ToolCraftingPrioritizerTest.testToolPrioritization()`
- **의존**: 없음

### 213. [x] [식량 비축 관리]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/FoodReserveManager.java`
- **추가**: `FoodReserveManager` 클래스 생성, `checkFoodReserve(List<ItemStack> inventory)` — 식량 비축량 확인 및 부족 경고
- **상수**: `MIN_FOOD_RESERVE = 10`, `FOOD_WARNING_THRESHOLD = 5`, `FOOD_CRITICAL_THRESHOLD = 2`
- **테스트**: `FoodReserveManagerTest.testFoodReserveCheck()`
- **의존**: 없음

### 214. [x] [식량 품질 우선순위]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/FoodReserveManager.java`
- **추가**: `rankFoodQuality(List<ItemStack> foodItems)` — 식량 품질(회복량) 기반 소비 우선순위 정렬
- **상수**: `FOOD_STEAK_QUALITY = 8`, `FOOD_BREAD_QUALITY = 5`, `FOOD_APPLE_QUALITY = 4`, `FOOD_POTATO_QUALITY = 3`
- **테스트**: `FoodReserveManagerTest.testFoodQualityRanking()`
- **의존**: 213

### 215. [x] [가치 아이템 보호]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ValuableItemProtector.java`
- **추가**: `ValuableItemProtector` 클래스 생성, `isValuable(ItemStack item)` — 가치 아이템(다이아/에메랄드/인챈트 장비) 식별
- **상수**: `VALUABLE_DIAMOND = "minecraft:diamond"`, `VALUABLE_EMERALD = "minecraft:emerald"`, `VALUABLE_NETHERITE = "minecraft:netherite_ingot"`
- **테스트**: `ValuableItemProtectorTest.testValuableIdentification()`
- **의존**: 없음

### 216. [x] [가치 아이템 우선 보관]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ValuableItemProtector.java`
- **추가**: `shouldStoreImmediately(ItemStack item, int emptySlots)` — 가치 아이템 즉시 안전한 상자에 보관 필요 여부
- **상수**: `STORE_THRESHOLD_EMPTY_SLOTS = 5`
- **테스트**: `ValuableItemProtectorTest.testImmediateStorageDecision()`
- **의존**: 215

### 217. [x] [자원 운반 계획]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ResourceTransportPlanner.java`
- **추가**: `ResourceTransportPlanner` 클래스 생성, `planTransport(BlockPos from, BlockPos to, Map<String, Integer> items)` — 자원 운반 경로 + 트립 수 계획
- **상수**: `INVENTORY_CAPACITY = 36`, `TRANSPORT_EFFICIENCY_THRESHOLD = 0.7F`
- **테스트**: `ResourceTransportPlannerTest.testTransportPlan()`
- **의존**: 없음

### 218. [x] [운반 경로 최적화]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ResourceTransportPlanner.java`
- **추가**: `optimizeTransportRoute(List<BlockPos> pickupPoints, BlockPos destination)` — 여러 수집 지점에서 목적지까지 최적 경로
- **상수**: `MAX_PICKUP_POINTS = 5`
- **테스트**: `ResourceTransportPlannerTest.testRouteOptimization()`
- **의존**: 217

### 219. [x] [상자 위치 기억]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/StorageLocationMemory.java`
- **추가**: `StorageLocationMemory` 클래스 생성, `rememberChest(BlockPos pos, String category, long lastAccessTick)` — 상자 위치/카테고리 기억
- **상수**: `MAX_STORED_LOCATIONS = 50`, `LOCATION_EXPIRE_TICKS = 288000`
- **테스트**: `StorageLocationMemoryTest.testChestMemory()`
- **의존**: 없음

### 220. [x] [상자 위치 카테고리 검색]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/StorageLocationMemory.java`
- **추가**: `findChestByCategory(String category, BlockPos nearPos)` — 카테고리별 가장 가까운 상자 위치 검색
- **상수**: 없음
- **테스트**: `StorageLocationMemoryTest.testChestSearchByCategory()`
- **의존**: 219

### 221. [x] [인벤토리 무게 시뮬레이션]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/InventoryWeightSimulator.java`
- **추가**: `InventoryWeightSimulator` 클래스 생성, `calculateWeight(List<ItemStack> inventory)` — 인벤토리 총 "무게"(아이템 유형별 가중치) 시뮬레이션
- **상수**: `WEIGHT_BLOCK = 1.0F`, `WEIGHT_INGOT = 0.5F`, `WEIGHT_FOOD = 0.3F`, `WEIGHT_TOOL = 2.0F`, `MAX_WEIGHT = 100.0F`
- **테스트**: `InventoryWeightSimulatorTest.testWeightCalculation()`
- **의존**: 없음

### 222. [x] [무게 기반 이동속도 페널티]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/InventoryWeightSimulator.java`
- **추가**: `getSpeedPenalty(float currentWeight, float maxWeight)` — 무게 기반 이동속도 감쇠 계수
- **상수**: `SPEED_PENALTY_START_PCT = 0.7F`, `MAX_SPEED_PENALTY = 0.3F`
- **테스트**: `InventoryWeightSimulatorTest.testSpeedPenalty()`
- **의존**: 221

### 223. [x] [인벤토리 상태 보고 코드]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/InventoryController.java`
- **추가**: `generateInventoryReport(List<ItemStack> inventory)` — 인벤토리 상태(빈 슬롯/가치 아이템/부족 아이템) 보고 코드 (기존 클래스 확장)
- **상수**: `REPORT_INVENTORY_CODE = "inventory.report"`, `REPORT_FULL_CODE = "inventory.full"`, `REPORT_LOW_FOOD_CODE = "inventory.low_food"`
- **테스트**: `InventoryControllerTest.testInventoryReport()`
- **의존**: 없음

### 224. [x] [자동 정리 트리거]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/InventoryOrganizer.java`
- **추가**: `shouldAutoOrganize(int emptySlots, long lastOrganizeTick, long currentTick)` — 인벤토리 자동 정리 시점 판단
- **상수**: `AUTO_ORGANIZE_EMPTY_THRESHOLD = 3`, `AUTO_ORGANIZE_COOLDOWN_TICKS = 2400`
- **테스트**: `InventoryOrganizerTest.testAutoOrganizeTrigger()`
- **의존**: 191

### 225. [x] [장비 관리 — EquipmentManager 확장]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/EquipmentManager.java`
- **추가**: `evaluateEquipmentUpgrade(ItemStack current, ItemStack candidate)` — 현재 장비 vs 후보 장비 업그레이드 여부 평가 (기존 클래스 확장)
- **상수**: `UPGRADE_SCORE_THRESHOLD = 1.5F`
- **테스트**: `EquipmentManagerTest.testEquipmentUpgradeEvaluation()`
- **의존**: 없음

### 226. [x] [자원 순환 — 재제작]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ResourceRecycler.java`
- **추가**: `ResourceRecycler` 클래스 생성, `canRecycle(ItemStack item)` — 저 내구도 장비→재료 재활용 가능 여부
- **상수**: `RECYCLE_DURABILITY_THRESHOLD = 0.05F`
- **테스트**: `ResourceRecyclerTest.testRecycleEligibility()`
- **의존**: 없음

### 227. [x] [자원 예산 계획]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ResourceBudgetPlanner.java`
- **추가**: `ResourceBudgetPlanner` 클래스 생성, `planBudget(String taskType, Map<String, Integer> available)` — 태스크별 자원 예산 배분 계획
- **상수**: `BUDGET_BUILD_RESERVE_PCT = 0.3F`, `BUDGET_COMBAT_RESERVE_PCT = 0.2F`
- **테스트**: `ResourceBudgetPlannerTest.testBudgetPlanning()`
- **의존**: 없음

### 228. [x] [자원 획득 방법 결정]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ResourceAcquisitionPlanner.java`
- **추가**: `ResourceAcquisitionPlanner` 클래스 생성, `planAcquisition(String itemType, int quantity)` — 자원 획득 최적 방법(채굴/벌목/거래/제작) 결정
- **상수**: `METHOD_MINE = "acquire.mine"`, `METHOD_CHOP = "acquire.chop"`, `METHOD_TRADE = "acquire.trade"`, `METHOD_CRAFT = "acquire.craft"`
- **테스트**: `ResourceAcquisitionPlannerTest.testAcquisitionPlanning()`
- **의존**: 195

### 229. [x] [자원 거래 가치 평가]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ResourceValueAssessor.java`
- **추가**: `ResourceValueAssessor` 클래스 생성, `assessValue(String itemType, int quantity)` — 아이템 가치(에메랄드 환산) 평가
- **상수**: `VALUE_DIAMOND = 10`, `VALUE_IRON = 2`, `VALUE_GOLD = 4`, `VALUE_EMERALD = 1`
- **테스트**: `ResourceValueAssessorTest.testValueAssessment()`
- **의존**: 없음

### 230. [x] [자원 교환 제안]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ResourceValueAssessor.java`
- **추가**: `suggestTrade(Map<String, Integer> surplus, Map<String, Integer> shortage)` — 여분 자원↔부족 자원 교환 제안 코드
- **상수**: `TRADE_SUGGEST_CODE = "resource.trade_suggest"`
- **테스트**: `ResourceValueAssessorTest.testTradeSuggestion()`
- **의존**: 199, 229

### 231. [x] [식량 다양성 관리]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/FoodDiversityTracker.java`
- **추가**: `FoodDiversityTracker` 클래스 생성, `trackFoodDiversity(List<String> recentFoodConsumed)` — 식사 다양성 추적 (같은 음식 연속 섭취 방지)
- **상수**: `DIVERSITY_WINDOW = 10`, `SAME_FOOD_MAX_RATIO = 0.5F`
- **테스트**: `FoodDiversityTrackerTest.testDiversityTracking()`
- **의존**: 없음

### 232. [x] [연료 효율 관리]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/FuelEfficiencyManager.java`
- **추가**: `FuelEfficiencyManager` 클래스 생성, `selectOptimalFuel(Map<String, Integer> availableFuels, int smeltCount)` — 제련량에 맞는 최적 연료 선택
- **상수**: `FUEL_COAL_ITEMS = 8`, `FUEL_CHARCOAL_ITEMS = 8`, `FUEL_WOOD_ITEMS = 1`, `FUEL_BLAZE_ROD_ITEMS = 12`
- **테스트**: `FuelEfficiencyManagerTest.testOptimalFuelSelection()`
- **의존**: 없음

### 233. [x] [자원 현황 대시보드 데이터]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ResourceDashboard.java`
- **추가**: `ResourceDashboard` 클래스 생성, `generateDashboardData(List<ItemStack> inventory, List<BlockPos> knownChests)` — 전체 자원 현황 데이터 생성
- **상수**: `DASHBOARD_CODE = "resource.dashboard"`
- **테스트**: `ResourceDashboardTest.testDashboardGeneration()`
- **의존**: 192, 219

### 234. [x] [자원 수집 효율 분석]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/GatherEfficiencyAnalyzer.java`
- **추가**: `GatherEfficiencyAnalyzer` 클래스 생성, `analyzeGatherEfficiency(String resourceType, int gathered, long durationTicks)` — 자원 수집 효율(자원/분) 분석
- **상수**: `EFFICIENCY_GOOD_THRESHOLD = 5.0F`, `EFFICIENCY_POOR_THRESHOLD = 1.0F`
- **테스트**: `GatherEfficiencyAnalyzerTest.testEfficiencyAnalysis()`
- **의존**: 없음

### 235. [x] [자원 관리 NBT 직렬화]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ResourceManagementSerializer.java`
- **추가**: `ResourceManagementSerializer` 클래스 생성, `writeNbt(NbtCompound nbt)` — 상자 카테고리/예약/사용 기록 NBT 저장
- **상수**: `RESOURCE_NBT_KEY = "resource_management"`, `RESOURCE_NBT_VERSION = 1`
- **테스트**: `ResourceManagementSerializerTest.testNbtSerialization()`
- **의존**: 없음

### 236. [x] [자원 관리 NBT 역직렬화]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/ResourceManagementSerializer.java`
- **추가**: `readNbt(NbtCompound nbt)` — NBT에서 자원 관리 데이터 복원
- **상수**: 없음 (235 상수 재사용)
- **테스트**: `ResourceManagementSerializerTest.testNbtDeserialization()`
- **의존**: 235

### 237. [x] [자원 수집 목표 설정]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/GatherGoalManager.java`
- **추가**: `GatherGoalManager` 클래스 생성, `setGatherGoal(String itemType, int targetAmount)`, `checkGoalProgress(String itemType, int currentAmount)` — 수집 목표 관리
- **상수**: `MAX_ACTIVE_GOALS = 5`
- **테스트**: `GatherGoalManagerTest.testGoalManagement()`
- **의존**: 없음

### 238. [x] [수집 목표 달성 보고]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/GatherGoalManager.java`
- **추가**: `onGoalComplete(String itemType, int amount)` — 수집 목표 달성 시 보고 코드
- **상수**: `GOAL_COMPLETE_CODE = "gather.goal_complete"`
- **테스트**: `GatherGoalManagerTest.testGoalCompletion()`
- **의존**: 237

### 239. [x] [자원 위기 대응 — 긴급 조달]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/EmergencyResourceHandler.java`
- **추가**: `EmergencyResourceHandler` 클래스 생성, `handleResourceCrisis(String crisisType)` — 긴급 자원 조달 (식량 없음→즉시 사냥/채집, 도구 없음→나무 곡괭이 제작)
- **상수**: `CRISIS_NO_FOOD = "crisis.no_food"`, `CRISIS_NO_TOOL = "crisis.no_tool"`, `CRISIS_CODE = "resource.emergency"`
- **테스트**: `EmergencyResourceHandlerTest.testCrisisHandling()`
- **의존**: 213

### 240. [x] [자원 관리 AI 통합 틱]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/GatherController.java`
- **추가**: `tickResourceManagement(CompanionEntity companion, long gameTick)` — E-191~239의 모든 자원 관리 모듈 통합 틱 (기존 GatherController 확장)
- **상수**: `RESOURCE_MGMT_TICK_INTERVAL = 20`
- **테스트**: `GatherControllerTest.testResourceManagementTick()`
- **의존**: 191~239

---

## F. 건축 학습 (241-280)

### 241. [x] [플레이어 배치 블록 패턴 분석]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/PlayerBuildPatternAnalyzer.java`
- **추가**: `PlayerBuildPatternAnalyzer` 클래스 생성, `recordPlacement(BlockPos pos, String blockType, long tick)` — 플레이어 블록 배치 기록
- **상수**: `MAX_PLACEMENT_RECORDS = 500`, `PATTERN_ANALYSIS_INTERVAL_TICKS = 600`
- **테스트**: `PlayerBuildPatternAnalyzerTest.testPlacementRecording()`
- **의존**: 없음

### 242. [x] [배치 패턴에서 구조 추출]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/PlayerBuildPatternAnalyzer.java`
- **추가**: `extractStructurePattern(List<BlockPos> placements)` — 연속 배치에서 구조 패턴(벽/바닥/지붕) 추출
- **상수**: `MIN_PATTERN_SIZE = 5`, `PATTERN_CLUSTER_RADIUS = 5`
- **테스트**: `PlayerBuildPatternAnalyzerTest.testStructureExtraction()`
- **의존**: 241

### 243. [x] [선호 자재 빈도 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/MaterialPreferenceTracker.java`
- **추가**: `MaterialPreferenceTracker` 클래스 생성, `recordMaterial(String blockType)`, `getTopMaterials(int count)` — 자주 사용하는 블록 빈도 추적
- **상수**: `MAX_MATERIAL_RECORDS = 200`
- **테스트**: `MaterialPreferenceTrackerTest.testMaterialFrequency()`
- **의존**: 없음

### 244. [x] [선호 자재 기반 팔레트 추천]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/MaterialPreferenceTracker.java`
- **추가**: `recommendPalette(List<String> topMaterials)` — 선호 자재에서 MaterialPalette 자동 추천
- **상수**: `RECOMMEND_MIN_USAGE_COUNT = 10`
- **테스트**: `MaterialPreferenceTrackerTest.testPaletteRecommendation()`
- **의존**: 243

### 245. [x] [건축 피드백 코드 처리]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildFeedbackGenerator.java`
- **추가**: `processFeedback(String feedbackCode, String buildId)` — 플레이어 건축 피드백(좋아요/싫어요/수정요청) 처리 (기존 클래스 확장)
- **상수**: `FEEDBACK_POSITIVE = "feedback.positive"`, `FEEDBACK_NEGATIVE = "feedback.negative"`, `FEEDBACK_MODIFY = "feedback.modify"`
- **테스트**: `BuildFeedbackGeneratorTest.testFeedbackProcessing()`
- **의존**: 없음

### 246. [x] [피드백 기반 스타일 조정]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildFeedbackGenerator.java`
- **추가**: `adjustStyleFromFeedback(String feedbackCode, String currentStyle)` — 피드백에 따른 건축 스타일 미세 조정
- **상수**: `STYLE_ADJUST_STEP = 0.1F`
- **테스트**: `BuildFeedbackGeneratorTest.testStyleAdjustment()`
- **의존**: 245

### 247. [x] [건축 스타일 진화 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildStyleLearner.java`
- **추가**: `trackStyleEvolution(String buildId, ArchitecturalStyle style, float score)` — 시간에 따른 건축 스타일 변화 추적 (기존 클래스 확장)
- **상수**: `MAX_STYLE_HISTORY = 100`
- **테스트**: `BuildStyleLearnerTest.testStyleEvolutionTracking()`
- **의존**: 없음

### 248. [x] [스타일 트렌드 분석]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildStyleLearner.java`
- **추가**: `analyzeStyleTrend()` — 최근 건축 스타일 트렌드(선호도 변화) 분석
- **상수**: `TREND_WINDOW = 20`
- **테스트**: `BuildStyleLearnerTest.testStyleTrendAnalysis()`
- **의존**: 247

### 249. [x] [플레이어 건축물에서 템플릿 추출]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/TemplateExtractor.java`
- **추가**: `TemplateExtractor` 클래스 생성, `extractTemplate(BlockPos corner1, BlockPos corner2, String templateName)` — 플레이어 건축물을 재사용 가능한 템플릿으로 추출
- **상수**: `MAX_TEMPLATE_SIZE = 30`, `MAX_TEMPLATES = 20`
- **테스트**: `TemplateExtractorTest.testTemplateExtraction()`
- **의존**: 없음

### 250. [x] [추출 템플릿 저장/로드]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/TemplateExtractor.java`
- **추가**: `saveTemplate(String name, NbtCompound nbt)`, `loadTemplate(String name, NbtCompound nbt)` — 템플릿 NBT 직렬화
- **상수**: `TEMPLATE_NBT_KEY = "learned_templates"`
- **테스트**: `TemplateExtractorTest.testTemplateSaveLoad()`
- **의존**: 249

### 251. [x] [건축 선호 프로필]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/ArchitecturalPreferenceProfile.java`
- **추가**: `ArchitecturalPreferenceProfile` 클래스 생성, `updatePreference(String category, String value, float score)` — 건축 선호(스타일/크기/장식도) 프로필 갱신
- **상수**: `PREF_STYLE = "pref.style"`, `PREF_SIZE = "pref.size"`, `PREF_DECORATION_LEVEL = "pref.decoration"`
- **테스트**: `ArchitecturalPreferenceProfileTest.testPreferenceUpdate()`
- **의존**: 없음

### 252. [x] [선호 프로필 기반 자동 설계]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/ArchitecturalPreferenceProfile.java`
- **추가**: `applyPreferences(BuildIntent intent)` — 선호 프로필을 건축 의도에 자동 적용
- **상수**: 없음
- **테스트**: `ArchitecturalPreferenceProfileTest.testPreferenceApplication()`
- **의존**: 251

### 253. [x] [건축 오류 감지 및 자체 수정]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildQualityScorer.java`
- **추가**: `detectErrors(List<BlockPos> placedBlocks, List<BlockPos> plannedBlocks)` — 계획 vs 실제 배치 차이(오류) 감지 (기존 클래스 확장)
- **상수**: `ERROR_MISSING_BLOCK = "error.missing"`, `ERROR_WRONG_BLOCK = "error.wrong"`, `ERROR_TOLERANCE = 0`
- **테스트**: `BuildQualityScorerTest.testErrorDetection()`
- **의존**: 없음

### 254. [x] [오류 자동 수정 실행]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildQualityScorer.java`
- **추가**: `generateFixPlan(List<String> errors)` — 감지된 오류 수정 계획 생성
- **상수**: `MAX_AUTO_FIX = 10`
- **테스트**: `BuildQualityScorerTest.testAutoFix()`
- **의존**: 253

### 255. [x] [건축 품질 점수 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildQualityScorer.java`
- **추가**: `calculateQualityScore(int totalBlocks, int errorCount, float aestheticScore, boolean complete)` — 건축 품질 종합 점수
- **상수**: `QUALITY_COMPLETENESS_WEIGHT = 0.3F`, `QUALITY_ACCURACY_WEIGHT = 0.3F`, `QUALITY_AESTHETIC_WEIGHT = 0.4F`
- **테스트**: `BuildQualityScorerTest.testQualityScoring()`
- **의존**: 253

### 256. [x] [바이옴 적합 스타일 학습]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/BiomeStyleLearner.java`
- **추가**: `BiomeStyleLearner` 클래스 생성, `recordBiomeBuild(String biomeId, ArchitecturalStyle style, float score)` — 바이옴별 건축 스타일 점수 기록으로 학습
- **상수**: `BIOME_STYLE_RECORDS_MAX = 50`
- **테스트**: `BiomeStyleLearnerTest.testBiomeBuildRecording()`
- **의존**: 없음

### 257. [x] [바이옴별 최적 스타일 추천]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/BiomeStyleLearner.java`
- **추가**: `recommendStyleForBiome(String biomeId)` — 학습 데이터에서 바이옴별 최적 스타일 추천
- **상수**: `RECOMMEND_MIN_RECORDS = 3`
- **테스트**: `BiomeStyleLearnerTest.testStyleRecommendation()`
- **의존**: 256

### 258. [x] [자재 대체 학습]
- **파일**: `src/main/java/dev/aicompanion/mod/build/material/MaterialSubstituter.java`
- **추가**: `learnSubstitution(String original, String substitute, float qualityScore)` — 자재 대체 경험 학습 (기존 클래스 확장)
- **상수**: `MAX_SUBSTITUTION_RECORDS = 100`, `SUBSTITUTION_MIN_QUALITY = 0.5F`
- **테스트**: `MaterialSubstituterTest.testSubstitutionLearning()`
- **의존**: 없음

### 259. [x] [학습된 대체 자재 자동 적용]
- **파일**: `src/main/java/dev/aicompanion/mod/build/material/MaterialSubstituter.java`
- **추가**: `getLearnedSubstitute(String original)` — 학습된 대체 자재 자동 반환
- **상수**: 없음 (258 상수 재사용)
- **테스트**: `MaterialSubstituterTest.testLearnedSubstituteRetrieval()`
- **의존**: 258

### 260. [x] [방 크기 선호 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/RoomSizePreferenceTracker.java`
- **추가**: `RoomSizePreferenceTracker` 클래스 생성, `recordRoomSize(int width, int depth, int height, float feedback)` — 방 크기 선호도 기록
- **상수**: `MAX_SIZE_RECORDS = 50`
- **테스트**: `RoomSizePreferenceTrackerTest.testRoomSizeRecording()`
- **의존**: 없음

### 261. [x] [선호 방 크기 반환]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/RoomSizePreferenceTracker.java`
- **추가**: `getPreferredSize(String roomType)` — 방 유형별 선호 크기 반환
- **상수**: `ROOM_TYPE_BEDROOM = "room.bedroom"`, `ROOM_TYPE_STORAGE = "room.storage"`, `ROOM_TYPE_WORKSHOP = "room.workshop"`
- **테스트**: `RoomSizePreferenceTrackerTest.testPreferredSizeRetrieval()`
- **의존**: 260

### 262. [x] [문/창문 배치 선호]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/DoorWindowPreferenceLearner.java`
- **추가**: `DoorWindowPreferenceLearner` 클래스 생성, `recordDoorPlacement(BlockPos pos, String wallSide)`, `recordWindowPlacement(BlockPos pos, int height)` — 문/창문 배치 선호 기록
- **상수**: `MAX_PLACEMENT_RECORDS = 100`
- **테스트**: `DoorWindowPreferenceLearnerTest.testPlacementRecording()`
- **의존**: 없음

### 263. [x] [선호 기반 문/창문 자동 배치]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/DoorWindowPreferenceLearner.java`
- **추가**: `suggestDoorPlacement(int wallLength)`, `suggestWindowPlacement(int wallLength, int wallHeight)` — 학습된 선호에 따른 배치 제안
- **상수**: 없음
- **테스트**: `DoorWindowPreferenceLearnerTest.testPlacementSuggestion()`
- **의존**: 262

### 264. [x] [조명 선호 학습]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/LightingPreferenceLearner.java`
- **추가**: `LightingPreferenceLearner` 클래스 생성, `recordLightChoice(String lightBlock, String context)` — 상황별 조명 선택 기록
- **상수**: `MAX_LIGHT_RECORDS = 50`
- **테스트**: `LightingPreferenceLearnerTest.testLightChoiceRecording()`
- **의존**: 없음

### 265. [x] [학습 기반 조명 자동 선택]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/LightingPreferenceLearner.java`
- **추가**: `recommendLight(String context)` — 학습된 선호 기반 조명 자동 추천
- **상수**: 없음
- **테스트**: `LightingPreferenceLearnerTest.testLightRecommendation()`
- **의존**: 264

### 266. [x] [구조 안정성 학습]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/StructuralIntegrityLearner.java`
- **추가**: `StructuralIntegrityLearner` 클래스 생성, `recordStructuralIssue(String issueType, BlockPos location)` — 구조 문제(붕괴/누수) 기록
- **상수**: `ISSUE_OVERHANG = "issue.overhang"`, `ISSUE_UNSUPPORTED = "issue.unsupported"`, `MAX_ISSUE_RECORDS = 50`
- **테스트**: `StructuralIntegrityLearnerTest.testIssueRecording()`
- **의존**: 없음

### 267. [x] [구조 문제 예방]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/StructuralIntegrityLearner.java`
- **추가**: `preventKnownIssues(BlockPos buildPos, String blockType)` — 학습된 구조 문제 예방 체크
- **상수**: 없음
- **테스트**: `StructuralIntegrityLearnerTest.testIssuePrevention()`
- **의존**: 266

### 268. [x] [장식 vs 기능 선호]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/DecorativePreferenceLearner.java`
- **추가**: `DecorativePreferenceLearner` 클래스 생성, `recordPreference(boolean decorative, float score)` — 장식적 vs 기능적 건축 선호 추적
- **상수**: `DECORATIVE_WEIGHT = 0.5F`, `FUNCTIONAL_WEIGHT = 0.5F`
- **테스트**: `DecorativePreferenceLearnerTest.testPreferenceRecording()`
- **의존**: 없음

### 269. [x] [선호 기반 장식 수준 결정]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/DecorativePreferenceLearner.java`
- **추가**: `getDecorationLevel()` — 학습된 장식 선호도 기반 장식 수준 (MINIMAL/MODERATE/LAVISH) 반환
- **상수**: `enum DecorationLevel { MINIMAL, MODERATE, LAVISH }`, `MODERATE_THRESHOLD = 0.4F`, `LAVISH_THRESHOLD = 0.7F`
- **테스트**: `DecorativePreferenceLearnerTest.testDecorationLevel()`
- **의존**: 268

### 270. [x] [건축 시간 추정 학습]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/BuildTimeEstimator.java`
- **추가**: `BuildTimeEstimator` 클래스 생성, `recordBuildTime(int blockCount, long durationTicks)` — 건축 시간 기록 + 학습
- **상수**: `MAX_TIME_RECORDS = 100`
- **테스트**: `BuildTimeEstimatorTest.testTimeRecording()`
- **의존**: 없음

### 271. [x] [건축 시간 예측]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/BuildTimeEstimator.java`
- **추가**: `estimateTime(int blockCount)` — 블록 수 기반 건축 시간 예측
- **상수**: `MIN_RECORDS_FOR_ESTIMATE = 5`
- **테스트**: `BuildTimeEstimatorTest.testTimeEstimation()`
- **의존**: 270

### 272. [x] [자원 추정 정확도 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/ResourceEstimationTracker.java`
- **추가**: `ResourceEstimationTracker` 클래스 생성, `recordEstimation(Map<String, Integer> estimated, Map<String, Integer> actual)` — 자원 추정 vs 실제 사용량 비교 기록
- **상수**: `MAX_ESTIMATION_RECORDS = 50`, `ACCURACY_GOOD_THRESHOLD = 0.9F`
- **테스트**: `ResourceEstimationTrackerTest.testEstimationRecording()`
- **의존**: 없음

### 273. [x] [추정 정확도 개선 보정]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/ResourceEstimationTracker.java`
- **추가**: `getEstimationBias(String blockType)` — 블록 유형별 추정 편향 보정 값 반환
- **상수**: `BIAS_CORRECTION_FACTOR = 0.1F`
- **테스트**: `ResourceEstimationTrackerTest.testBiasCorrection()`
- **의존**: 272

### 274. [x] [건축 만족도 추론]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/BuildSatisfactionInferrer.java`
- **추가**: `BuildSatisfactionInferrer` 클래스 생성, `inferSatisfaction(String feedbackCode, boolean playerModified, long timeSpentInBuilding)` — 건축 만족도 추론
- **상수**: `SATISFACTION_HIGH = 0.8F`, `SATISFACTION_MEDIUM = 0.5F`, `SATISFACTION_LOW = 0.2F`
- **테스트**: `BuildSatisfactionInferrerTest.testSatisfactionInference()`
- **의존**: 없음

### 275. [x] [적응형 방 레이아웃]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/AdaptiveRoomLayoutPlanner.java`
- **추가**: `AdaptiveRoomLayoutPlanner` 클래스 생성, `planLayout(String roomType, int width, int depth)` — 학습된 선호/피드백 반영한 적응형 방 레이아웃
- **상수**: `LAYOUT_RECORDS_MIN = 3`
- **테스트**: `AdaptiveRoomLayoutPlannerTest.testAdaptiveLayout()`
- **의존**: 260, 262, 264

### 276. [x] [건축 복잡도 점진적 증가]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/BuildComplexityProgression.java`
- **추가**: `BuildComplexityProgression` 클래스 생성, `getCurrentComplexityLevel(int totalBuilds, float averageQuality)` — 건축 경험 기반 복잡도 레벨 (초보→중급→고급)
- **상수**: `COMPLEXITY_BEGINNER_MAX_BUILDS = 5`, `COMPLEXITY_INTERMEDIATE_MAX_BUILDS = 20`, `COMPLEXITY_QUALITY_THRESHOLD = 0.7F`
- **테스트**: `BuildComplexityProgressionTest.testComplexityProgression()`
- **의존**: 255

### 277. [x] [복잡도별 가용 기능]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/BuildComplexityProgression.java`
- **추가**: `getAvailableFeatures(int complexityLevel)` — 복잡도 레벨별 사용 가능한 건축 기능 목록
- **상수**: `FEATURE_BASIC_HOUSE = "feature.basic_house"`, `FEATURE_MULTI_FLOOR = "feature.multi_floor"`, `FEATURE_CASTLE = "feature.castle"`
- **테스트**: `BuildComplexityProgressionTest.testFeatureAvailability()`
- **의존**: 276

### 278. [x] [건축 학습 데이터 NBT 직렬화]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/BuildLearningSerializer.java`
- **추가**: `BuildLearningSerializer` 클래스 생성, `writeNbt(NbtCompound nbt)` — F-241~277의 모든 학습 데이터 NBT 저장
- **상수**: `LEARNING_NBT_KEY = "build_learning"`, `LEARNING_NBT_VERSION = 1`
- **테스트**: `BuildLearningSerializerTest.testNbtSerialization()`
- **의존**: 없음

### 279. [x] [건축 학습 데이터 NBT 역직렬화]
- **파일**: `src/main/java/dev/aicompanion/mod/build/learning/BuildLearningSerializer.java`
- **추가**: `readNbt(NbtCompound nbt)` — NBT에서 학습 데이터 복원
- **상수**: 없음 (278 상수 재사용)
- **테스트**: `BuildLearningSerializerTest.testNbtDeserialization()`
- **의존**: 278

### 280. [x] [건축 학습 통합 틱]
- **파일**: `src/main/java/dev/aicompanion/mod/build/BuildController.java`
- **추가**: `tickBuildLearning(CompanionEntity companion, long gameTick)` — F-241~279의 모든 학습 모듈 통합 틱 (기존 BuildController 확장)
- **상수**: `BUILD_LEARNING_TICK_INTERVAL = 40`
- **테스트**: `BuildControllerLearningSurfaceTest.buildLearningTickUsesComplexityAndEstimate()`
- **의존**: 241~279

---

## G. 환경 마스터 (281-300)

### 281. [x] [날씨 긴급 대피소 건축]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/WeatherBehaviorPolicy.java`
- **추가**: `shouldBuildEmergencyShelter(String weather, boolean hasNearbyShel ter)` — 폭풍우/천둥 시 긴급 대피소 건축 판단 (기존 클래스 확장)
- **상수**: `SHELTER_TRIGGER_WEATHER = "thunderstorm"`, `SHELTER_SEARCH_RADIUS = 20`
- **테스트**: `WeatherBehaviorPolicyTest.testEmergencyShelterDecision()`
- **의존**: 없음

### 282. [x] [바이옴 자재 자동 적응]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/BiomeDetector.java`
- **추가**: `getAvailableMaterials(String biomeId)` — 바이옴에서 자연적으로 구할 수 있는 건축 자재 목록 반환 (기존 클래스 확장)
- **상수**: `BIOME_PLAINS_MATERIALS = "oak,cobblestone,dirt"`, `BIOME_DESERT_MATERIALS = "sandstone,cactus"`, `BIOME_TAIGA_MATERIALS = "spruce,cobblestone,snow"`
- **테스트**: `BiomeDetectorTest.testBiomeMaterialDetection()`
- **의존**: 없음

### 283. [x] [계절 행동 시뮬레이션 — 잎 색상 인식]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/SeasonalBehaviorSimulator.java`
- **추가**: `SeasonalBehaviorSimulator` 클래스 생성, `detectSeason(String biomeId, long worldAge)` — 월드 나이 기반 계절 시뮬레이션
- **상수**: `SEASON_SPRING = "season.spring"`, `SEASON_SUMMER = "season.summer"`, `SEASON_AUTUMN = "season.autumn"`, `SEASON_WINTER = "season.winter"`, `SEASON_LENGTH_TICKS = 168000`
- **테스트**: `SeasonalBehaviorSimulatorTest.testSeasonDetection()`
- **의존**: 없음

### 284. [x] [계절별 행동 변화]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/SeasonalBehaviorSimulator.java`
- **추가**: `getSeasonalBehavior(String season)` — 계절별 행동 코드 (봄=농사, 여름=건축, 가을=수확, 겨울=실내)
- **상수**: `BEHAVIOR_SPRING = "behavior.farm"`, `BEHAVIOR_SUMMER = "behavior.build"`, `BEHAVIOR_AUTUMN = "behavior.harvest"`, `BEHAVIOR_WINTER = "behavior.indoor"`
- **테스트**: `SeasonalBehaviorSimulatorTest.testSeasonalBehavior()`
- **의존**: 283

### 285. [x] [시간대별 작업 스케줄]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TimeOfDayPolicy.java`
- **추가**: `getScheduledTask(long worldTimeTicks)` — 시간대별 최적 작업 반환 (낮=건축/채굴, 밤=실내 정리/제작) (기존 클래스 확장)
- **상수**: `SCHEDULE_DAY_BUILD = "schedule.build"`, `SCHEDULE_DAY_MINE = "schedule.mine"`, `SCHEDULE_NIGHT_CRAFT = "schedule.craft"`, `SCHEDULE_NIGHT_ORGANIZE = "schedule.organize"`
- **테스트**: `TimeOfDayPolicyTest.testScheduledTask()`
- **의존**: 없음

### 286. [x] [지하 안전 프로토콜]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/UnderwaterBehaviorPolicy.java`
- **추가**: `getUndergroundSafetyChecks(int currentY, int lightLevel, boolean hasLavaNearby)` — 지하 안전 체크리스트 반환 (기존 클래스 확장)
- **상수**: `UNDERGROUND_Y_THRESHOLD = 50`, `DARK_DANGER_LIGHT_LEVEL = 4`, `SAFETY_CHECK_CODE = "safety.underground"`
- **테스트**: `UnderwaterBehaviorPolicyTest.testUndergroundSafetyChecks()`
- **의존**: 없음

### 287. [x] [지상 활동 계획]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/TimeOfDayPolicy.java`
- **추가**: `planSurfaceActivity(String weather, long worldTimeTicks, String biomeId)` — 날씨/시간/바이옴 종합 지상 활동 계획
- **상수**: `ACTIVITY_EXPLORE = "activity.explore"`, `ACTIVITY_GATHER = "activity.gather"`, `ACTIVITY_BUILD = "activity.build"`, `ACTIVITY_REST = "activity.rest"`
- **테스트**: `TimeOfDayPolicyTest.testSurfaceActivityPlan()`
- **의존**: 285

### 288. [x] [온도 시뮬레이션 행동]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/EnvironmentStatusResolver.java`
- **추가**: `simulateTemperature(String biomeId, long worldTimeTicks, int altitude)` — 바이옴/시간/고도 기반 체감 온도 시뮬레이션 (기존 클래스 확장)
- **상수**: `TEMP_HOT_THRESHOLD = 35`, `TEMP_COLD_THRESHOLD = 5`, `ALTITUDE_TEMP_DROP_PER_10 = 1`
- **테스트**: `EnvironmentStatusResolverTest.testTemperatureSimulation()`
- **의존**: 없음

### 289. [x] [온도 기반 행동 조절]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/EnvironmentStatusResolver.java`
- **추가**: `getTemperatureBehavior(int temperature)` — 온도별 행동 코드 (더움=그늘/물, 추움=모닥불/실내)
- **상수**: `HOT_BEHAVIOR = "temp.seek_shade"`, `COLD_BEHAVIOR = "temp.seek_warmth"`, `COMFORTABLE_BEHAVIOR = "temp.normal"`
- **테스트**: `EnvironmentStatusResolverTest.testTemperatureBehavior()`
- **의존**: 288

### 290. [x] [고도 기반 행동 정책]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/AltitudeBehaviorPolicy.java`
- **추가**: `getAltitudeBehavior(int currentY)` — 고도별 행동 정책 (높은 곳=낙하 주의, 낮은 곳=용암 주의) (기존 클래스 확장)
- **상수**: `HIGH_ALTITUDE_Y = 128`, `LOW_ALTITUDE_Y = 16`, `FALL_CAUTION_CODE = "altitude.fall_caution"`, `LAVA_CAUTION_CODE = "altitude.lava_caution"`
- **테스트**: `AltitudeBehaviorPolicyTest.testAltitudeBehavior()`
- **의존**: 없음

### 291. [x] [환경 데이터 NBT 직렬화]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/EnvironmentDataSerializer.java`
- **추가**: `EnvironmentDataSerializer` 클래스 생성, `writeNbt(NbtCompound nbt)` — 바이옴 경험/계절/온도 데이터 NBT 저장
- **상수**: `ENV_NBT_KEY = "environment_data"`, `ENV_NBT_VERSION = 1`
- **테스트**: `EnvironmentDataSerializerTest.testNbtSerialization()`
- **의존**: 없음

### 292. [x] [바이옴 경험 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/BiomeExperienceTracker.java`
- **추가**: `BiomeExperienceTracker` 클래스 생성, `recordBiomeVisit(String biomeId, long durationTicks)` — 바이옴별 체류 시간/경험 추적
- **상수**: `MAX_BIOME_RECORDS = 30`
- **테스트**: `BiomeExperienceTrackerTest.testBiomeVisitRecording()`
- **의존**: 없음

### 293. [x] [바이옴 익숙도 기반 행동 보정]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/BiomeExperienceTracker.java`
- **추가**: `getFamiliarity(String biomeId)` — 바이옴 익숙도 점수 반환 (높으면 효율적, 낮으면 신중)
- **상수**: `FAMILIAR_THRESHOLD_TICKS = 24000`, `EXPERT_THRESHOLD_TICKS = 72000`
- **테스트**: `BiomeExperienceTrackerTest.testBiomeFamiliarity()`
- **의존**: 292

### 294. [x] [환경 장비 추천]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/EnvironmentGearRecommender.java`
- **추가**: `recommendGear(String biomeId, String weather, boolean isNight)` — 환경 조건별 장비 추천 코드 (기존 클래스 확장)
- **상수**: `GEAR_ARMOR_COLD = "gear.leather_armor"`, `GEAR_WEAPON_NIGHT = "gear.sword"`, `GEAR_TOOL_DESERT = "gear.shovel"`
- **테스트**: `EnvironmentGearRecommenderTest.testGearRecommendation()`
- **의존**: 없음

### 295. [x] [환경 변화 알림]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/EnvironmentChangeAlertSystem.java`
- **추가**: `EnvironmentChangeAlertSystem` 클래스 생성, `detectChange(String previousBiome, String currentBiome, String previousWeather, String currentWeather)` — 환경 변화(바이옴/날씨) 감지 알림
- **상수**: `ALERT_BIOME_CHANGE = "env.biome_change"`, `ALERT_WEATHER_CHANGE = "env.weather_change"`
- **테스트**: `EnvironmentChangeAlertSystemTest.testChangeDetection()`
- **의존**: 없음

### 296. [x] [비 농사 기회 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/WeatherBehaviorPolicy.java`
- **추가**: `detectRainFarmingOpportunity(String weather, boolean hasNearbyFarm)` — 비 올 때 농사 기회 감지 (작물 성장 가속)
- **상수**: `RAIN_FARM_OPPORTUNITY_CODE = "env.rain_farm"`, `RAIN_GROWTH_BONUS = 1.5F`
- **테스트**: `WeatherBehaviorPolicyTest.testRainFarmOpportunity()`
- **의존**: 없음

### 297. [x] [천둥 번개 위험 대응]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/WeatherBehaviorPolicy.java`
- **추가**: `handleThunderstorm(boolean isOutdoors, boolean hasHighGround)` — 천둥번개 시 안전 행동 (실내 이동/높은 곳 회피)
- **상수**: `THUNDER_DANGER_CODE = "env.thunder_danger"`, `THUNDER_SAFE_BEHAVIOR = "behavior.seek_shelter"`
- **테스트**: `WeatherBehaviorPolicyTest.testThunderstormResponse()`
- **의존**: 없음

### 298. [x] [눈 쌓임 처리]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/SnowMovementPolicy.java`
- **추가**: `handleSnowAccumulation(boolean isSnowing, BlockPos currentPos)` — 눈 쌓인 지역 이동 속도/행동 조정 (기존 클래스 확장)
- **상수**: `SNOW_SPEED_PENALTY = 0.8F`, `SNOW_CLEAR_RADIUS = 3`
- **테스트**: `SnowMovementPolicyTest.testSnowHandling()`
- **의존**: 없음

### 299. [x] [동굴 어둠 반응]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/DarknessDetector.java`
- **추가**: `handleDarkness(int lightLevel, boolean hasTorches)` — 어두운 동굴 진입 시 횃불 배치/경계 강화 반응 (기존 클래스 확장)
- **상수**: `DARKNESS_THRESHOLD = 4`, `TORCH_PLACE_INTERVAL = 6`, `DARKNESS_ALERT_CODE = "env.darkness_alert"`
- **테스트**: `DarknessDetectorTest.testDarknessHandling()`
- **의존**: 없음

### 300. [x] [환경 시스템 통합 틱]
- **파일**: `src/main/java/dev/aicompanion/mod/gather/EnvironmentSystemIntegrator.java`
- **추가**: `EnvironmentSystemIntegrator` 클래스 생성, `tickEnvironmentSystem(CompanionEntity companion, long gameTick)` — G-281~299의 모든 환경 마스터 모듈 통합 틱
- **상수**: `ENVIRONMENT_TICK_INTERVAL = 20`
- **테스트**: `EnvironmentSystemIntegratorTest.testEnvironmentSystemTick()`
- **의존**: 281~299

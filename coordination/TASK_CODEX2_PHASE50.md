# TASK_CODEX2_PHASE50 — 대형 지시서 (50개 작업)

> **소유권**: `build/*`, `gather/GatherController`, `memory/MemorySystem`
> **금지**: 자연어 문자열 직접 삽입 금지(status code만), NLU 황금 테스트셋 추가 없음, 절대 하드코딩 금지
> **빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
> **절대 하드코딩 금지** — 임계값/상수는 `static final` 상수로 선언
> **각 기능은 테스트 코드로 검증** (최소 2-3개 테스트 케이스)

---

## 최종 목표

Phase 46에서 기초를 잡은 건축/채굴/메모리 시스템을 **인간형 행동으로 확장**:
- **의도적 실수 + 임기응변**: 확률적 실수, 대체 재료, 주저함 표현
- **피로 시뮬레이션**: 연속 작업 → 속도 저하, 플레이어 근처 회복
- **건축 지능 확장**: 재료 자동 조달, 지형 스캔, 조명/가구
- **커스텀 스킨 + 장비 렌더링**: 텍스처, 장비 표시, 자동 장착

---

## A. 의도적 실수 + 임기응변 (15개)

### A-01. MistakeSimulator 클래스

**파일**: `ai/mistake/MistakeSimulator.java` (신규)

**목표**:
- 실수 확률 관리 중앙 컨트롤러
- 행동별 기본 실수 확률 관리
- 피로/자신감/숙련도에 따른 확률 조정
- `getAdjustedRate(String actionType, double fatigue, double confidence, int mastery)` → double

**추가 클래스/메서드**:
```
static final double BASE_MINING_MISTAKE = 0.02
static final double BASE_BUILD_MISTAKE = 0.01
static final double BASE_GATHER_MISTAKE = 0.015
static final double FATIGUE_MULTIPLIER = 2.0
Map<String, Double> baseRates
double getAdjustedRate(String actionType, double fatigue, double confidence, int mastery) → double
boolean rollMistake(String actionType, double fatigue, double confidence, int mastery, Random rng) → boolean
```

**테스트** (`ai/mistake/MistakeSimulatorTest.java`):
1. "mining" 기본 확률 = 0.02
2. 피로 상태(fatigue=1.0) → 확률 2배
3. mastery=50 → 확률 감소

---

### A-02. 채굴 시 2% 확률 인접 블록 파괴

**파일**: `ai/mistake/MiningMistakeHandler.java` (신규)

**목표**:
- 채굴 시 2% 확률로 인접 블록 파괴
- 실수 발생 → status code: `"mistake:mining:wrong_block:intended=<target>:actual=<adjacent>"`
- 즉시 "앗" status code + 원래 블록 재채굴

**추가 클래스/메서드**:
```
record MiningMistake(String intendedBlock, String actualBlock, String statusCode)
Optional<MiningMistake> checkMistake(String targetBlock, List<String> adjacentBlocks, Random rng, double adjustedRate) → Optional
String emitMistakeCode(MiningMistake mistake) → String
String emitCorrectionCode(String correctBlock) → String  // "mistake:correcting:block=<correct>"
```

**테스트** (`ai/mistake/MiningMistakeHandlerTest.java`):
1. 고정 시드(실수 발생) → MiningMistake 반환
2. 고정 시드(정상) → Optional.empty()
3. emitMistakeCode 형식 확인

---

### A-03. 건축 시 1% 확률 블록 잘못 배치

**파일**: `ai/mistake/BuildMistakeHandler.java` (신규)

**목표**:
- 건축 시 1% 확률로 블록 잘못 배치
- 실수 발생 → 1초(20틱) 후 재배치
- status code: `"mistake:build:wrong_placement:expected=<pos>:actual=<wrong_pos>"`

**추가 클래스/메서드**:
```
static final int CORRECTION_DELAY = 20
record BuildMistake(String blockType, String expectedPos, String actualPos, int correctionDelay)
Optional<BuildMistake> checkMistake(String blockType, String expectedPos, Random rng, double adjustedRate) → Optional
```

**테스트** (`ai/mistake/BuildMistakeHandlerTest.java`):
1. 실수 발생 → correctionDelay=20
2. 정상 → Optional.empty()
3. status code 형식 확인

---

### A-04. 수집 시 가끔 잘못된 아이템 줍기

**파일**: `ai/mistake/GatherMistakeHandler.java` (신규)

**목표**:
- 수집 시 1.5% 확률로 잘못된 아이템 줍기 → 버리기
- status code: `"mistake:gather:wrong_item:intended=<target>:picked=<wrong>"`

**추가 클래스/메서드**:
```
record GatherMistake(String intendedItem, String pickedItem)
Optional<GatherMistake> checkMistake(String targetItem, List<String> nearbyItems, Random rng, double adjustedRate) → Optional
```

**테스트** (`ai/mistake/GatherMistakeHandlerTest.java`):
1. 실수 발생 → wrong item 반환
2. 정상 → Optional.empty()
3. nearby items 비어있으면 → Optional.empty()

---

### A-05. 실수 후 같은 실수 확률 감소 (학습)

**파일**: `ai/mistake/MistakeLearningTracker.java` (신규)

**목표**:
- 같은 유형 실수 반복 시 확률 감소
- 공식: `adjustedRate = baseRate * (0.7 ^ mistakeCount)`
- 최소 확률: 0.002
- `recordMistake(String mistakeType)` → 카운트 증가

**추가 클래스/메서드**:
```
static final double DECAY_FACTOR = 0.7
static final double MIN_RATE = 0.002
Map<String, Integer> mistakeCounts
void recordMistake(String mistakeType)
double getDecayedRate(String mistakeType, double baseRate) → double
```

**테스트** (`ai/mistake/MistakeLearningTrackerTest.java`):
1. 실수 0회 → baseRate 그대로
2. 실수 3회 → baseRate * 0.343
3. 실수 20회 → MIN_RATE 이하 방지

---

### A-06. 피로(TIRED) 시 실수 확률 2배

**파일**: `ai/mistake/MistakeSimulator.java` (수정)

**목표**:
- EmotionState가 TIRED일 때 실수 확률 2배 적용
- `FATIGUE_MULTIPLIER = 2.0`

**테스트** (`ai/mistake/MistakeSimulatorTest.java`):
1. fatigue=1.0 → 확률 2배
2. fatigue=0.0 → 확률 그대로
3. fatigue=0.5 → 확률 1.5배

---

### A-07. 자신감 높을 때 실수 확률 감소

**파일**: `ai/mistake/MistakeSimulator.java` (수정)

**목표**:
- confidence > 0.7 → 실수 확률 0.8배
- confidence < 0.3 → 실수 확률 1.2배
- `getConfidenceModifier(double confidence)` → double

**추가 클래스/메서드**:
```
double getConfidenceModifier(double confidence) → double
```

**테스트** (`ai/mistake/MistakeSimulatorTest.java`):
1. confidence=0.9 → modifier=0.8
2. confidence=0.1 → modifier=1.2
3. confidence=0.5 → modifier=1.0

---

### A-08. 실수 기록 MemorySystem에 저장

**파일**: `ai/mistake/MistakeMemoryBridge.java` (신규)

**목표**:
- 실수 발생 시 MemorySystem에 MemoryEvent로 기록
- eventType: MISTAKE, 요약: status code 형태
- `recordToMemory(String mistakeStatusCode, long gameTick)` → MemoryEvent

**추가 클래스/메서드**:
```
void recordToMemory(String mistakeStatusCode, long gameTick)
List<String> getRecentMistakes(int count) → List<String>
```

**테스트** (`ai/mistake/MistakeMemoryBridgeTest.java`):
1. recordToMemory → MemorySystem에 이벤트 추가
2. getRecentMistakes(5) → 최근 5개 실수
3. 빈 상태 → 빈 리스트

---

### A-09. 건축 재료 부족 시 대체 재료 자동 선택

**파일**: `build/material/MaterialSubstituter.java` (신규)

**목표**:
- 재료 부족 시 대체 재료 자동 선택
- oak_planks → birch_planks, cobblestone → stone
- `findSubstitute(String originalMaterial)` → Optional<String>

**추가 클래스/메서드**:
```
static final Map<String, List<String>> SUBSTITUTION_MAP = Map.of(
    "oak_planks", List.of("birch_planks", "spruce_planks", "jungle_planks"),
    "cobblestone", List.of("stone", "andesite", "diorite"),
    "oak_log", List.of("birch_log", "spruce_log")
)
Optional<String> findSubstitute(String originalMaterial) → Optional<String>
Optional<String> findSubstitute(String originalMaterial, List<String> availableItems) → Optional<String>
```

**테스트** (`build/material/MaterialSubstituterTest.java`):
1. "oak_planks" → "birch_planks" (첫 번째 대체재)
2. "diamond_block" → Optional.empty() (대체재 없음)
3. available에 "spruce_planks"만 있을 때 → "spruce_planks"

---

### A-10. 대체 재료 사용 시 status code

**파일**: `build/material/MaterialSubstituter.java` (수정)

**목표**:
- 대체 재료 사용 시 status code 발행
- `"build:substituted:<original>→<substitute>"`

**추가 클래스/메서드**:
```
String emitSubstitutionCode(String original, String substitute) → String
```

**테스트** (`build/material/MaterialSubstituterTest.java`):
1. emitSubstitutionCode("oak_planks", "birch_planks") → "build:substituted:oak_planks→birch_planks"
2. 형식 확인

---

### A-11. 채굴 중 예상 못한 동굴 발견 → 주저함 20틱

**파일**: `ai/mistake/HesitationController.java` (신규)

**목표**:
- 채굴 중 동굴(빈 공간) 발견 → 20틱 주저함
- `onCaveDiscovered()` → 20틱 대기 상태
- status code: `"hesitation:cave_discovered:duration=20"`

**추가 클래스/메서드**:
```
static final int CAVE_HESITATION = 20
static final int DEEP_HESITATION = 40
static final int FIRST_MOB_HESITATION = 30
boolean isHesitating = false
int hesitationTicks = 0
void onCaveDiscovered()
void onDeepDescent(int yLevel)
void onFirstMobEncounter(String mobType)
boolean tick() → boolean  // 주저 중이면 true
int getRemainingTicks() → int
```

**테스트** (`ai/mistake/HesitationControllerTest.java`):
1. onCaveDiscovered() → isHesitating=true, ticks=20
2. tick() 20번 → isHesitating=false
3. onDeepDescent(y=-10) → ticks=40

---

### A-12. 깊은 곳 진입 전 주저함 (y < 0, 40틱)

**파일**: `ai/mistake/HesitationController.java` (수정)

**목표**:
- y좌표 < 0 진입 시 40틱 주저함
- `DEEP_Y_THRESHOLD = 0`

**추가 클래스/메서드**:
```
static final int DEEP_Y_THRESHOLD = 0
```

**테스트** (`ai/mistake/HesitationControllerTest.java`):
1. y=-5 → hesitation=40
2. y=10 → hesitation=0
3. y=0 → hesitation=0 (미만만)

---

### A-13. 처음 보는 몹 조우 시 망설임 30틱

**파일**: `ai/mistake/HesitationController.java` (수정)

**목표**:
- 처음 보는 몹 타입 조우 → 30틱 망설임
- `encounteredMobs` Set으로 이전 조우 추적
- 두 번째부터는 망설임 없음

**추가 클래스/메서드**:
```
Set<String> encounteredMobs
void onFirstMobEncounter(String mobType)
boolean isFirstEncounter(String mobType) → boolean
```

**테스트** (`ai/mistake/HesitationControllerTest.java`):
1. "warden" 첫 조우 → 30틱
2. "warden" 두 번째 → 0틱
3. "enderman" 첫 조우 → 30틱

---

### A-14. 주저함 중 lookAround 빈도 증가

**파일**: `ai/mistake/HesitationController.java` (수정)

**목표**:
- 주저 중 lookAround status code 발행 빈도 증가
- `getLookAroundRate()` → 주저 중 5틱마다 (기본 20틱마다)

**추가 클래스/메서드**:
```
static final int NORMAL_LOOK_RATE = 20
static final int HESITATING_LOOK_RATE = 5
int getLookAroundRate() → int
String emitHesitationCode() → String  // "hesitation:active:remaining=<n>:nervous=true"
```

**테스트** (`ai/mistake/HesitationControllerTest.java`):
1. 주저 중 → lookRate=5
2. 정상 → lookRate=20
3. emitHesitationCode 형식 확인

---

### A-15. 경험 많은 상황은 주저함 없음

**파일**: `ai/mistake/HesitationController.java` (수정)

**목표**:
- 숙련도(mastery) 연동: 경험 10회 이상 → 주저함 없음
- `shouldHesitate(String situationType, int experienceCount)` → boolean

**추가 클래스/메서드**:
```
static final int HESITATION_EXPERIENCE_THRESHOLD = 10
boolean shouldHesitate(String situationType, int experienceCount) → boolean
```

**테스트** (`ai/mistake/HesitationControllerTest.java`):
1. exp=0 → shouldHesitate=true
2. exp=10 → shouldHesitate=false
3. exp=5 → shouldHesitate=true

---

## B. 피로 시뮬레이션 (10개)

### B-01. FatigueTracker 클래스

**파일**: `ai/fatigue/FatigueTracker.java` (신규)

**목표**:
- 연속 작업 틱 카운트 추적
- `tick(boolean isWorking)` → 작업 중이면 카운트 증가, 아니면 감소
- `TIRED_THRESHOLD = 600` (30초)

**추가 클래스/메서드**:
```
static final long TIRED_THRESHOLD = 600
static final double RECOVERY_RATE = 2.0  // 회복은 2배속
long continuousWorkTicks = 0
long totalDayWorkTicks = 0
void tick(boolean isWorking)
boolean isTired() → boolean
double getFatigueLevel() → double  // 0.0~1.0
void reset()
```

**테스트** (`ai/fatigue/FatigueTrackerTest.java`):
1. 600틱 작업 → isTired=true
2. 300틱 작업 → isTired=false
3. 600틱 작업 후 300틱 휴식(2배속) → isTired=false

---

### B-02. 600틱 연속 작업 → TIRED 신호

**파일**: `ai/fatigue/FatigueEmotionBridge.java` (신규)

**목표**:
- FatigueTracker가 TIRED 임계 도달 시 EmotionController에 TIRED 전이 요청
- `evaluate(FatigueTracker tracker)` → Optional<EmotionState>

**추가 클래스/메서드**:
```
Optional<EmotionState> evaluate(boolean isTired) → Optional<EmotionState>
```

**테스트** (`ai/fatigue/FatigueEmotionBridgeTest.java`):
1. isTired=true → TIRED
2. isTired=false → Optional.empty()

---

### B-03. TIRED → 이동속도 감소 modifier 적용

**파일**: `ai/fatigue/FatigueSpeedModifier.java` (신규)

**목표**:
- TIRED 상태 → 이동속도 0.8x modifier
- CompanionEntity에 AttributeModifier 적용

**추가 클래스/메서드**:
```
static final double TIRED_SPEED_MODIFIER = 0.8
double getSpeedModifier(boolean isTired) → double
String emitCode(boolean isTired) → String  // "fatigue:speed_modifier=0.8"
```

**테스트** (`ai/fatigue/FatigueSpeedModifierTest.java`):
1. isTired=true → 0.8
2. isTired=false → 1.0
3. emitCode 형식 확인

---

### B-04. TIRED → 작업 속도 10% 감소

**파일**: `ai/fatigue/FatigueWorkModifier.java` (신규)

**목표**:
- TIRED → 작업 틱 딜레이 10% 추가
- `getWorkDelayMultiplier(boolean isTired)` → double

**추가 클래스/메서드**:
```
static final double TIRED_WORK_DELAY = 1.1
double getWorkDelayMultiplier(boolean isTired) → double
int addDelay(int baseTicks, boolean isTired) → int  // (int)(baseTicks * multiplier)
```

**테스트** (`ai/fatigue/FatigueWorkModifierTest.java`):
1. isTired=true, baseTicks=100 → 110
2. isTired=false, baseTicks=100 → 100
3. baseTicks=1 → 최소 1

---

### B-05. 플레이어 근처 120틱 대기 → 피로 해제

**파일**: `ai/fatigue/FatigueRecovery.java` (신규)

**목표**:
- 플레이어 8블록 이내 120틱 대기 → 피로 해제
- `RECOVERY_PROXIMITY = 8`, `RECOVERY_TICKS = 120`

**추가 클래스/메서드**:
```
static final int RECOVERY_PROXIMITY = 8
static final long RECOVERY_TICKS = 120
long nearPlayerTicks = 0
boolean tick(double distanceToPlayer) → boolean  // 회복 완료 시 true
void reset()
```

**테스트** (`ai/fatigue/FatigueRecoveryTest.java`):
1. distance=5, 120틱 → 회복 완료
2. distance=10, 120틱 → 회복 안 됨
3. distance=5, 60틱 → 아직

---

### B-06. 피로 누적 (하루 전체 작업량 추적)

**파일**: `ai/fatigue/FatigueTracker.java` (수정)

**목표**:
- 하루 전체 작업량(totalDayWorkTicks) 추적
- 하루 24000틱마다 리셋
- 누적 피로가 높으면 TIRED 더 빨리 진입

**추가 클래스/메서드**:
```
static final long DAY_TICKS = 24000
void onDayReset()
double getDayFatigueRatio() → double  // totalDayWorkTicks / DAY_TICKS
long getTiredThresholdAdjusted() → long  // 누적 높으면 임계값 낮아짐
```

**테스트** (`ai/fatigue/FatigueTrackerTest.java`):
1. 총 12000틱 작업 → dayFatigueRatio=0.5
2. onDayReset() → totalDayWorkTicks=0
3. 높은 누적 → tiredThreshold 감소

---

### B-07. 누적 피로 높으면 밤에 자동 수면 제안

**파일**: `ai/fatigue/FatigueSleepSuggester.java` (신규)

**목표**:
- 누적 피로 > 0.7 + 밤 시간 → 수면 제안 status code
- `"fatigue:suggest_sleep:day_fatigue=<ratio>"`

**추가 클래스/메서드**:
```
static final double SLEEP_SUGGEST_THRESHOLD = 0.7
Optional<String> evaluate(double dayFatigueRatio, boolean isNight) → Optional<String>
```

**테스트** (`ai/fatigue/FatigueSleepSuggesterTest.java`):
1. ratio=0.8, night=true → status code
2. ratio=0.8, night=false → Optional.empty()
3. ratio=0.5, night=true → Optional.empty()

---

### B-08. 피로도 NBT 직렬화

**파일**: `ai/fatigue/FatigueNbtSerializer.java` (신규)

**목표**:
- continuousWorkTicks, totalDayWorkTicks를 NBT로 저장/로드
- 키: `"fatigue_continuous"`, `"fatigue_day_total"`

**추가 클래스/메서드**:
```
void writeNbt(NbtCompound nbt, long continuousWork, long dayTotal)
record FatigueSnapshot(long continuousWork, long dayTotal)
FatigueSnapshot readNbt(NbtCompound nbt) → FatigueSnapshot
```

**테스트** (`ai/fatigue/FatigueNbtSerializerTest.java`):
1. writeNbt → readNbt 라운드트립
2. 빈 NBT → 기본값 (0, 0)
3. 음수 값 → clamp(0)

---

### B-09. 피로 상태 AgentContextBuilder 포함

**파일**: `agent/AgentContextBuilder.java` (수정)

**목표**:
- AgentContextBuilder JSON에 `"fatigue"` 필드 추가
- `"fatigue": {"level": 0.6, "is_tired": true, "day_ratio": 0.4}`

**테스트** (`agent/AgentContextBuilderFatigueTest.java`):
1. isTired=true → fatigue.is_tired=true
2. fatigueLevel=0.0 → fatigue.level=0.0
3. null tracker → 기본값

---

### B-10. 피로 시 한숨 status code

**파일**: `ai/fatigue/FatigueSighEmitter.java` (신규)

**목표**:
- TIRED 상태에서 랜덤으로 한숨 status code 발행
- `SIGH_INTERVAL = 200` 틱마다 10% 확률
- `"fatigue:sigh"`

**추가 클래스/메서드**:
```
static final int SIGH_INTERVAL = 200
static final double SIGH_CHANCE = 0.1
Optional<String> tick(boolean isTired, long currentTick, Random rng) → Optional<String>
```

**테스트** (`ai/fatigue/FatigueSighEmitterTest.java`):
1. isTired=true + 적절한 시드 → "fatigue:sigh"
2. isTired=false → Optional.empty()
3. 200틱 미만 경과 → Optional.empty()

---

## C. 건축 지능 확장 (15개)

### C-01. 건축 전 재료 자동 조달 계획

**파일**: `build/planning/MaterialProcurementPlanner.java` (신규)

**목표**:
- 건축 시작 전 필요 재료 목록 생성 + 인벤토리 비교 → 부족분 조달 계획
- `planProcurement(List<String> needed, List<String> available)` → List<ProcurementTask>

**추가 클래스/메서드**:
```
record ProcurementTask(String material, int needed, String source)  // source: "inventory"/"craft"/"gather"
List<ProcurementTask> planProcurement(Map<String, Integer> needed, Map<String, Integer> available) → List
boolean canCraft(String material) → boolean
```

**테스트** (`build/planning/MaterialProcurementPlannerTest.java`):
1. 필요 oak_planks=20, 보유 10 → 부족 10개 조달 계획
2. 모든 재료 충분 → 빈 리스트
3. craft 가능한 재료 → source="craft"

---

### C-02. 건축 방향 자동 결정

**파일**: `build/planning/BuildOrientationDecider.java` (신규)

**목표**:
- 플레이어/태양 방향 기반 건물 정면 방향 결정
- `decideFacing(BlockPos buildPos, BlockPos playerPos)` → Direction

**추가 클래스/메서드**:
```
String decideFacing(double buildX, double buildZ, double playerX, double playerZ) → String  // "north"/"south"/"east"/"west"
```

**테스트** (`build/planning/BuildOrientationDeciderTest.java`):
1. 플레이어가 남쪽 → 정면 "south"
2. 플레이어가 동쪽 → 정면 "east"
3. 같은 위치 → 기본 "south"

---

### C-03. 지형 평탄화 스캔

**파일**: `build/planning/TerrainFlattener.java` (신규)

**목표**:
- 건축 부지 지형 스캔 → 평탄화 필요 블록 계산
- `scanTerrain(BlockPos corner, int width, int depth)` → TerrainReport

**추가 클래스/메서드**:
```
record TerrainReport(int minY, int maxY, int avgY, List<BlockPos> fillPositions, List<BlockPos> digPositions)
TerrainReport scanTerrain(int cornerX, int cornerZ, int width, int depth, int[] heightMap) → TerrainReport
int calculateFlatY(int[] heightMap) → int
```

**테스트** (`build/planning/TerrainFlattenerTest.java`):
1. 평탄한 지형 → 빈 fill/dig 리스트
2. 울퉁불퉁 → fill/dig 리스트 생성
3. calculateFlatY → 평균 높이

---

### C-04. 자동 조명 배치

**파일**: `build/interior/LightingPlanner.java` (신규)

**목표**:
- 건물 내부에 조명(횃불/랜턴) 자동 배치
- `LIGHT_SPACING = 4` 블록 간격
- `planLighting(int roomWidth, int roomDepth, int roomHeight)` → List<BlockPos>

**추가 클래스/메서드**:
```
static final int LIGHT_SPACING = 4
static final String DEFAULT_LIGHT = "torch"
List<BlockPos> planLighting(int width, int depth, int height) → List<BlockPos>
String selectLightSource(List<String> available) → String  // 랜턴 우선, 없으면 횃불
```

**테스트** (`build/interior/LightingPlannerTest.java`):
1. 8x8 방 → 4개 조명
2. 간격 4블록 확인
3. 랜턴 있으면 → "lantern" 선택

---

### C-05. 문/창문 자동 배치

**파일**: `build/interior/DoorWindowPlanner.java` (신규)

**목표**:
- 벽면에 문(정면 중앙) + 창문(좌우 대칭) 자동 배치
- `planDoors(int wallWidth, String facing)` → List<BlockPos>
- `planWindows(int wallWidth, int wallHeight, String facing)` → List<BlockPos>

**추가 클래스/메서드**:
```
static final int WINDOW_HEIGHT = 2  // 바닥에서 2블록 높이
List<BlockPos> planDoors(int wallWidth, String facing) → List<BlockPos>
List<BlockPos> planWindows(int wallWidth, int wallHeight, String facing) → List<BlockPos>
```

**테스트** (`build/interior/DoorWindowPlannerTest.java`):
1. 9블록 벽 → 문 중앙(4번째)
2. 9블록 벽 → 창문 좌우 대칭
3. 3블록 벽(좁음) → 문만, 창문 없음

---

### C-06. 지붕 스타일 다양화

**파일**: `build/roof/RoofStyleGenerator.java` (신규)

**목표**:
- 평지붕/삼각지붕/피라미드 지붕 생성
- `generateRoof(String style, int width, int depth)` → List<BlockPlacement>

**추가 클래스/메서드**:
```
enum RoofStyle { FLAT, GABLE, PYRAMID, HIP }
List<BlockPlacement> generateRoof(RoofStyle style, int width, int depth, String material) → List
int calculateHeight(RoofStyle style, int width) → int
```

**테스트** (`build/roof/RoofStyleGeneratorTest.java`):
1. FLAT 5x5 → 25 블록
2. GABLE 5x5 → 삼각형 높이 계산
3. PYRAMID 5x5 → 중앙 수렴

---

### C-07. 계단 자동 생성

**파일**: `build/interior/StairPlanner.java` (신규)

**목표**:
- 다층 건물에 계단 자동 배치
- `planStairs(int floorHeight, int floors, String cornerPosition)` → List<BlockPlacement>

**추가 클래스/메서드**:
```
static final String DEFAULT_STAIR_MATERIAL = "oak_stairs"
List<BlockPlacement> planStairs(int floorHeight, int floors, int startX, int startZ) → List
int getTotalBlocks(int floorHeight, int floors) → int
```

**테스트** (`build/interior/StairPlannerTest.java`):
1. 높이4, 2층 → 계단 블록 계산
2. 1층짜리 → 빈 리스트
3. 계단이 방 범위 내

---

### C-08. 건물 복제

**파일**: `build/copy/BuildingCopier.java` (신규)

**목표**:
- 기존 건물 구조 저장 → 다른 위치에 복제
- `capture(BlockPos corner, int w, int h, int d)` → BuildingBlueprint
- `paste(BuildingBlueprint bp, BlockPos newCorner)` → List<BlockPlacement>

**추가 클래스/메서드**:
```
record BuildingBlueprint(Map<BlockPos, String> blocks, int width, int height, int depth)
BuildingBlueprint capture(Map<BlockPos, String> worldBlocks, BlockPos corner, int w, int h, int d) → BuildingBlueprint
List<BlockPlacement> paste(BuildingBlueprint bp, BlockPos newCorner) → List
```

**테스트** (`build/copy/BuildingCopierTest.java`):
1. capture → paste → 같은 블록 배치
2. 빈 영역 → 빈 blueprint
3. offset 계산 정확

---

### C-09. 건축 진행도 보고

**파일**: `build/progress/BuildProgressReporter.java` (신규)

**목표**:
- 건축 진행도 추적 및 보고
- `"build:progress:<placed>/<total>=<pct>%"`
- `update(int placed, int total)` → String

**추가 클래스/메서드**:
```
int placed = 0
int total = 0
void update(int placed, int total)
String emitProgress() → String
double getPercentage() → double
boolean isComplete() → boolean
```

**테스트** (`build/progress/BuildProgressReporterTest.java`):
1. placed=5, total=20 → "build:progress:5/20=25%"
2. placed=20, total=20 → isComplete=true
3. total=0 → 안전 처리

---

### C-10. 건물 수리 감지

**파일**: `build/repair/BuildRepairDetector.java` (신규)

**목표**:
- 건물 손상(블록 누락) 감지 → 수리 계획
- `detectDamage(BuildingBlueprint bp, Map<BlockPos, String> currentWorld)` → List<BlockPos>

**추가 클래스/메서드**:
```
List<BlockPos> detectDamage(Map<BlockPos, String> expected, Map<BlockPos, String> actual) → List<BlockPos>
String emitDamageCode(int damagedCount) → String  // "build:damage_detected:count=<n>"
```

**테스트** (`build/repair/BuildRepairDetectorTest.java`):
1. 모든 블록 일치 → 빈 리스트
2. 3개 블록 누락 → 3개 반환
3. emitDamageCode(3) → 형식 확인

---

### C-11. 건축 대기열 시스템

**파일**: `build/queue/BuildQueue.java` (신규)

**목표**:
- 여러 건축 작업을 대기열로 관리
- FIFO 순서, 우선순위 지원
- `enqueue(BuildTask task)`, `dequeue()` → BuildTask

**추가 클래스/메서드**:
```
record BuildTask(String type, BlockPos position, int priority, Map<String, Integer> materials)
void enqueue(BuildTask task)
Optional<BuildTask> dequeue() → Optional<BuildTask>
int size() → int
boolean isEmpty() → boolean
```

**테스트** (`build/queue/BuildQueueTest.java`):
1. enqueue 3개 → dequeue 순서 확인
2. 빈 큐 → Optional.empty()
3. 우선순위 높은 것 먼저

---

### C-12. 건축 스타일 기억

**파일**: `build/memory/BuildStyleMemory.java` (신규)

**목표**:
- 이전 건축 스타일(재료/지붕/크기) 기억
- 다음 건축 시 동일 스타일 제안
- `recordStyle(String buildingType, String material, String roofStyle)`
- `suggestStyle(String buildingType)` → Optional<BuildStyle>

**추가 클래스/메서드**:
```
record BuildStyle(String material, String roofStyle, String accent)
void recordStyle(String buildingType, BuildStyle style)
Optional<BuildStyle> suggestStyle(String buildingType) → Optional<BuildStyle>
```

**테스트** (`build/memory/BuildStyleMemoryTest.java`):
1. record → suggest → 같은 스타일
2. 미기록 → Optional.empty()
3. 여러 건물 타입 독립 관리

---

### C-13. 건축 효율 분석

**파일**: `build/analytics/BuildEfficiencyAnalyzer.java` (신규)

**목표**:
- 건축 소요 시간, 재료 사용량, 실수율 분석
- `analyze(long startTick, long endTick, int blocksPlaced, int mistakes)` → BuildReport

**추가 클래스/메서드**:
```
record BuildReport(long durationTicks, int blocksPlaced, int mistakes, double efficiencyScore)
BuildReport analyze(long startTick, long endTick, int blocksPlaced, int mistakes) → BuildReport
double calculateEfficiency(long duration, int blocks, int mistakes) → double
String emitReportCode(BuildReport report) → String
```

**테스트** (`build/analytics/BuildEfficiencyAnalyzerTest.java`):
1. 1000틱, 50블록, 0실수 → 높은 효율
2. 1000틱, 50블록, 10실수 → 낮은 효율
3. emitReportCode 형식 확인

---

### C-14. 건축 안전 검사

**파일**: `build/safety/BuildSafetyChecker.java` (신규)

**목표**:
- 건축 위치 안전성 검사 (용암/물/절벽 근처 경고)
- `checkSafety(BlockPos buildPos, int radius)` → SafetyReport

**추가 클래스/메서드**:
```
record SafetyReport(boolean isSafe, List<String> hazards)
SafetyReport checkSafety(List<String> nearbyBlocks, int edgeDistance) → SafetyReport
boolean hasLava(List<String> blocks) → boolean
boolean hasCliff(int edgeDistance) → boolean
```

**테스트** (`build/safety/BuildSafetyCheckerTest.java`):
1. 안전한 위치 → isSafe=true
2. 용암 근처 → hazards에 "lava" 포함
3. 절벽 가장자리 → hazards에 "cliff" 포함

---

### C-15. 건축 중 주변 정리

**파일**: `build/cleanup/BuildAreaCleaner.java` (신규)

**목표**:
- 건축 시작 전 주변 잡초/나무 등 정리 계획
- `planCleanup(List<String> blocksInArea)` → List<BlockPos>

**추가 클래스/메서드**:
```
static final Set<String> CLEARABLE_BLOCKS = Set.of("tall_grass", "fern", "dead_bush", "dandelion", "poppy")
List<String> planCleanup(Map<BlockPos, String> areaBlocks) → List<String>
boolean shouldClear(String blockType) → boolean
```

**테스트** (`build/cleanup/BuildAreaCleanerTest.java`):
1. tall_grass 포함 → 정리 대상
2. stone → 정리 안 함
3. 빈 영역 → 빈 리스트

---

## D. 커스텀 스킨 + 장비 렌더링 (10개)

### D-01. companion.png 텍스처 리소스

**파일**: `resources/assets/aicompanion/textures/entity/companion.png` (신규)

**목표**:
- Steve 베이스 변형 커스텀 텍스처 파일 생성
- 64x64 PNG 텍스처 (스킨 포맷)
- 기본 제공 (수정 가능한 기본 스킨)

**테스트**:
1. 파일 존재 확인
2. 64x64 크기 확인 (가능하면)

---

### D-02. CompanionEntityRenderer.getTexture() 오버라이드

**파일**: `client/renderer/CompanionEntityRenderer.java` (수정)

**목표**:
- getTexture() → 커스텀 텍스처 경로 반환
- `Identifier.of("aicompanion", "textures/entity/companion.png")`

**추가 클래스/메서드**:
```
static final Identifier TEXTURE = Identifier.of("aicompanion", "textures/entity/companion.png")
@Override Identifier getTexture(CompanionEntity entity) → Identifier
```

**테스트** (`client/renderer/CompanionEntityRendererTest.java`):
1. getTexture() → 올바른 Identifier
2. 경로 문자열 확인

---

### D-03. CompanionEntity.getEquippedStack(EquipmentSlot) 구현

**파일**: `entity/CompanionEntity.java` (수정)

**목표**:
- getEquippedStack(EquipmentSlot) → 인벤토리에서 해당 슬롯 아이템 반환
- EquipmentSlot.MAINHAND, HEAD, CHEST, LEGS, FEET 지원

**추가 클래스/메서드**:
```
@Override ItemStack getEquippedStack(EquipmentSlot slot) → ItemStack
void equipToSlot(EquipmentSlot slot, ItemStack stack)
Map<EquipmentSlot, ItemStack> equipmentSlots
```

**테스트** (`entity/CompanionEntityEquipmentTest.java`):
1. MAINHAND에 장착 → getEquippedStack(MAINHAND) 반환
2. 빈 슬롯 → ItemStack.EMPTY
3. 장착 후 교체 → 새 아이템

---

### D-04. 손에 든 도구 렌더 (MAINHAND)

**파일**: `entity/CompanionEntity.java` (수정)

**목표**:
- MAINHAND 슬롯에 도구 장착 시 바닐라 렌더러가 자동 표시
- 현재 작업에 맞는 도구 자동 장착 (채굴→곡괭이, 벌목→도끼)

**추가 클래스/메서드**:
```
String selectToolForTask(String taskType) → String  // "iron_pickaxe" 등
void autoEquipForTask(String taskType)
```

**테스트** (`entity/CompanionEntityEquipmentTest.java`):
1. "mining" → "pickaxe" 계열
2. "chopping" → "axe" 계열
3. "combat" → "sword" 계열

---

### D-05. 갑옷 렌더 (HEAD/CHEST/LEGS/FEET)

**파일**: `entity/CompanionEntity.java` (수정)

**목표**:
- 갑옷 슬롯에 장착 시 바닐라 렌더러가 자동 표시
- BipedEntityRenderer가 자동으로 갑옷 레이어 렌더

**테스트** (`entity/CompanionEntityEquipmentTest.java`):
1. CHEST에 iron_chestplate → getEquippedStack 확인
2. 4개 갑옷 슬롯 모두 장착
3. 갑옷 없을 때 → ItemStack.EMPTY

---

### D-06. 장비 변경 시 자동 장착 (최강 장비 우선)

**파일**: `ai/equipment/AutoEquipController.java` (신규)

**목표**:
- 인벤토리에서 가장 좋은 장비 자동 장착
- 무기: 공격력 기준, 갑옷: 방어력 기준
- `selectBest(EquipmentSlot slot, List<String> inventory)` → Optional<String>

**추가 클래스/메서드**:
```
static final Map<String, Integer> WEAPON_TIERS = Map.of("wooden_sword", 1, "stone_sword", 2, "iron_sword", 3, "diamond_sword", 4, "netherite_sword", 5)
static final Map<String, Integer> ARMOR_TIERS = Map.of("leather_chestplate", 1, "chainmail_chestplate", 2, "iron_chestplate", 3, "diamond_chestplate", 4, "netherite_chestplate", 5)
Optional<String> selectBest(String slotType, List<String> inventory) → Optional<String>
boolean shouldUpgrade(String current, String candidate) → boolean
```

**테스트** (`ai/equipment/AutoEquipControllerTest.java`):
1. [wooden_sword, iron_sword] → iron_sword
2. [iron_chestplate, diamond_chestplate] → diamond_chestplate
3. 빈 인벤 → Optional.empty()

---

### D-07. 장비 내구도 추적 → 교체 시점

**파일**: `ai/equipment/DurabilityTracker.java` (신규)

**목표**:
- 장비 내구도 추적, 10% 이하 시 교체 경고
- `DURABILITY_WARNING_THRESHOLD = 0.1`
- `checkDurability(String item, int current, int max)` → DurabilityStatus

**추가 클래스/메서드**:
```
static final double DURABILITY_WARNING_THRESHOLD = 0.1
enum DurabilityStatus { OK, WARNING, CRITICAL }
DurabilityStatus checkDurability(int current, int max) → DurabilityStatus
String emitCode(String item, DurabilityStatus status) → String  // "equipment:durability:<item>=<status>"
```

**테스트** (`ai/equipment/DurabilityTrackerTest.java`):
1. current=100, max=250 → OK
2. current=20, max=250 → WARNING
3. current=0, max=250 → CRITICAL

---

### D-08. 장비 없을 때 맨손 표시

**파일**: `entity/CompanionEntity.java` (수정)

**목표**:
- 모든 장비 슬롯 비어있을 때 기본 맨손 표시
- getEquippedStack이 ItemStack.EMPTY 반환 → 바닐라 렌더러가 맨손 표시

**테스트** (`entity/CompanionEntityEquipmentTest.java`):
1. 빈 MAINHAND → ItemStack.EMPTY
2. 빈 모든 슬롯 → 모두 EMPTY

---

### D-09. 장비 상태 AgentContextBuilder에 포함

**파일**: `agent/AgentContextBuilder.java` (수정)

**목표**:
- `"equipment"` 필드 추가
- 형식: `"equipment": {"mainhand": "iron_sword", "armor": "iron", "durability_warnings": []}`

**추가 클래스/메서드**:
```
Map<String, String> buildEquipmentContext(Map<EquipmentSlot, String> equipment) → Map<String, String>
```

**테스트** (`agent/AgentContextBuilderEquipmentTest.java`):
1. mainhand=iron_sword → context에 포함
2. 빈 장비 → "mainhand"="none"
3. durability warning → 리스트에 포함

---

### D-10. 장비 status code

**파일**: `ai/equipment/EquipmentStatusEmitter.java` (신규)

**목표**:
- `"equipment:mainhand=iron_sword:armor=iron"` 형식 status code
- 장비 변경 시 발행

**추가 클래스/메서드**:
```
String emitStatus(String mainhand, String armorTier) → String
String emitChange(String slot, String oldItem, String newItem) → String
```

**테스트** (`ai/equipment/EquipmentStatusEmitterTest.java`):
1. emitStatus("iron_sword", "iron") → 형식 확인
2. emitChange("mainhand", "stone_sword", "iron_sword") → 형식 확인
3. null 처리 안전

---

## 공통 규칙 재확인

1. **status code만**: 컨트롤러에서 자연어 문자열 직접 삽입 금지. 모든 상태 전달은 `controller:category:detail` 형식 status code
2. **RegistryLexicon**: synonym→canonical ID 매핑만 담당. 비즈니스 로직 없음
3. **하드코딩 금지**: 모든 임계값은 `static final` 상수 선언
4. **테스트**: 각 작업당 최소 2-3개. 순수 단위 테스트 우선 (Minecraft 서버 mock 없이 작동하는 테스트)
5. **빌드**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 작업 완료 체크리스트

- [ ] A-01. MistakeSimulator 클래스
- [ ] A-02. 채굴 시 2% 확률 인접 블록 파괴
- [ ] A-03. 건축 시 1% 확률 블록 잘못 배치
- [ ] A-04. 수집 시 잘못된 아이템 줍기
- [ ] A-05. 실수 후 같은 실수 확률 감소
- [ ] A-06. 피로 시 실수 확률 2배
- [ ] A-07. 자신감 높을 때 실수 확률 감소
- [ ] A-08. 실수 기록 MemorySystem에 저장
- [ ] A-09. 건축 재료 부족 시 대체 재료 자동 선택
- [ ] A-10. 대체 재료 사용 시 status code
- [ ] A-11. 채굴 중 동굴 발견 → 주저함 20틱
- [ ] A-12. 깊은 곳 진입 전 주저함 (y < 0)
- [ ] A-13. 처음 보는 몹 조우 시 망설임 30틱
- [ ] A-14. 주저함 중 lookAround 빈도 증가
- [ ] A-15. 경험 많은 상황은 주저함 없음
- [ ] B-01. FatigueTracker 클래스
- [ ] B-02. 600틱 연속 작업 → TIRED 신호
- [ ] B-03. TIRED → 이동속도 감소
- [ ] B-04. TIRED → 작업 속도 10% 감소
- [ ] B-05. 플레이어 근처 120틱 → 피로 해제
- [ ] B-06. 피로 누적 (하루 전체)
- [ ] B-07. 누적 피로 높으면 수면 제안
- [ ] B-08. 피로도 NBT 직렬화
- [ ] B-09. 피로 상태 AgentContextBuilder 포함
- [ ] B-10. 피로 시 한숨 status code
- [x] C-01. 건축 전 재료 자동 조달 계획
- [x] C-02. 건축 방향 자동 결정
- [x] C-03. 지형 평탄화 스캔
- [x] C-04. 자동 조명 배치
- [x] C-05. 문/창문 자동 배치
- [x] C-06. 지붕 스타일 다양화
- [x] C-07. 계단 자동 생성
- [ ] C-08. 건물 복제
- [x] C-09. 건축 진행도 보고
- [x] C-10. 건물 수리 감지
- [ ] C-11. 건축 대기열 시스템
- [ ] C-12. 건축 스타일 기억
- [ ] C-13. 건축 효율 분석
- [x] C-14. 건축 안전 검사
- [ ] C-15. 건축 중 주변 정리
- [ ] D-01. companion.png 텍스처 리소스
- [ ] D-02. CompanionEntityRenderer.getTexture() 오버라이드
- [ ] D-03. getEquippedStack(EquipmentSlot) 구현
- [ ] D-04. 손에 든 도구 렌더
- [ ] D-05. 갑옷 렌더
- [ ] D-06. 장비 자동 장착 (최강 우선)
- [ ] D-07. 장비 내구도 추적
- [ ] D-08. 장비 없을 때 맨손
- [ ] D-09. 장비 상태 AgentContextBuilder
- [ ] D-10. 장비 status code
- [ ] 모든 50개 작업이 위 명세대로 구현됨
- [ ] 각 작업당 최소 2-3개 테스트 케이스 통과
- [ ] `./gradlew test` 전체 통과
- [ ] `coordination/STATE.md` Phase 50 열 업데이트

## 2026-03-17 CODEX2 진행 메모

- 이번 세션 추가 연결:
  - `build/human/*`에 mistake/fatigue/hesitation helper 추가
  - `build/material/MaterialSubstituter` 추가
  - `DigController`에 fatigue cooldown, cave/deep hesitation, wrong-block mining mistake runtime 연결
  - `GatherController`에 fatigue pacing, wrong-item pickup mistake 후 discard runtime 연결
  - `BuildController`에 fatigue placement pacing과 substitute material runtime 연결
  - `MemorySystem`에 `recordMistakeStatus(...)`, `findRecentMistakeStatuses(...)` 추가
- 추가 테스트:
  - `dev.aicompanion.mod.build.human.*`
  - `dev.aicompanion.mod.build.material.MaterialSubstituterTest`
  - `dev.aicompanion.mod.build.BuildHumanizationRuntimeTest`
  - `dev.aicompanion.mod.build.DigHumanizationRuntimeTest`
  - `dev.aicompanion.mod.gather.GatherHumanizationRuntimeTest`
  - `dev.aicompanion.mod.memory.MistakeMemoryStatusTest`
- 검증:
  - `git diff --check` 통과
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon` 시도
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon` 시도
  - 결과: single-use daemon bootstrap socket 생성 단계에서 `java.net.SocketException: Operation not permitted`로 실패

## 2026-03-17 CODEX2 continuation 메모

- 이번 continuation 추가 연결:
  - `build/planning/BuildOrientationDecider`를 추가하고 `BuildController`의 실제 방향 결정 경로를 그 decider로 통합
  - `build/interior/LightingPlanner`, `DoorWindowPlanner`, `StairPlanner`, `build/roof/RoofStyleGenerator`를 추가
  - `ProceduralHouseGenerator`가 house/cabin/tower/two-story generation에서 문/창문/지붕/계단 planner를 실제로 사용
  - `BuildController.placeTorchesInside(...)`와 `planInteriorTorchOffsets(...)`가 같은 `LightingPlanner` 기준을 사용하고 lantern 우선 선택을 지원
- 플레이어 체감 발화:
  - `집 지어`
  - `통나무집 지어`
  - `2층 집 지어`
  - `탑 지어`
- 공통 병목:
  - house/cabin/tower/two-story 레이아웃이 각각 제각각 하드코딩돼 있어서, 방향/창문/지붕/계단/실내 조명 같은 건축 지능이 구조물마다 따로 놀고 있었다. 이번 continuation은 그 공통 planner 병목을 build generation과 build completion runtime 양쪽에 같이 연결했다.
- 추가 테스트:
  - `dev.aicompanion.mod.build.planning.BuildOrientationDeciderTest`
  - `dev.aicompanion.mod.build.interior.LightingPlannerTest`
  - `dev.aicompanion.mod.build.interior.DoorWindowPlannerTest`
  - `dev.aicompanion.mod.build.interior.StairPlannerTest`
  - `dev.aicompanion.mod.build.roof.RoofStyleGeneratorTest`
  - `dev.aicompanion.mod.build.ProceduralHouseGeneratorPlannerTest`
- 검증:
  - `git diff --check` 통과
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon` 시도
  - 결과: single-use daemon bootstrap socket 생성 단계에서 `java.net.SocketException: Operation not permitted`로 실패

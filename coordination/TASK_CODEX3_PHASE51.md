# TASK_CODEX3_PHASE51 — 대형 지시서 (50개 작업)

> **소유권**: `build/BuildController`, `observation/*`, `task/*`, `dialogue/ContextResolver`
> **금지**: 자연어 문자열 직접 삽입 금지(status code만), NLU 황금 테스트셋 추가 없음, 절대 하드코딩 금지
> **빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
> **절대 하드코딩 금지** — 임계값/상수는 `static final` 상수로 선언
> **각 기능은 테스트 코드로 검증** (최소 2-3개 테스트 케이스)

---

## 최종 목표

Phase 47에서 기초를 잡은 관찰/태스크/컨텍스트 시스템을 **자율 행동과 NLU로 확장**:
- **자율 행동 Level 2-4**: 위험 자동 회피, 자발적 제안, 장기 목표 추구
- **NLU 문맥 이해 + 복합 명령**: 대명사 해석, 복합 명령 파싱, 톤/긴급도 감지
- **태스크 시스템 확장**: 의존성 그래프, 병렬 실행, 인터럽트, 자동 분해

---

## A. 자율 행동 Level 2-4 완전 구현 (20개)

### Level 2 — 위험 자동 회피 (A-01 ~ A-05)

### A-01. 적 감지 → 후퇴 판단

**파일**: `observation/autonomy/ThreatRetreatDecider.java` (신규)

**목표**:
- 적 감지 시 전투 vs 후퇴 판단
- 적 수 > 능력 → 후퇴, 적 수 ≤ 능력 → 전투
- `decide(int enemyCount, double hpRatio, double confidence)` → "engage"/"retreat"

**추가 클래스/메서드**:
```
static final int BASE_MAX_ENEMIES = 2
String decide(int enemyCount, double hpRatio, double confidence) → String
String emitCode(String decision, int enemyCount) → String  // "autonomy:threat:decision=retreat:enemies=5"
```

**테스트** (`observation/autonomy/ThreatRetreatDeciderTest.java`):
1. enemies=5, hp=0.3 → "retreat"
2. enemies=1, hp=0.8 → "engage"
3. enemies=3, confidence=0.2 → "retreat"

---

### A-02. 용암 → 경로 우회

**파일**: `observation/autonomy/LavaAvoidancePlanner.java` (신규)

**목표**:
- 경로상 용암 감지 → 우회 경로 생성
- `LAVA_DANGER_RADIUS = 3` 블록
- `shouldAvoid(String blockType)` → boolean
- `planDetour(List<String> pathBlocks)` → Optional<String> (우회 status code)

**추가 클래스/메서드**:
```
static final int LAVA_DANGER_RADIUS = 3
static final Set<String> DANGEROUS_BLOCKS = Set.of("lava", "fire", "magma_block", "cactus")
boolean shouldAvoid(String blockType) → boolean
Optional<String> planDetour(List<String> pathBlocks) → Optional<String>
```

**테스트** (`observation/autonomy/LavaAvoidancePlannerTest.java`):
1. "lava" → shouldAvoid=true
2. "stone" → shouldAvoid=false
3. 경로에 lava 포함 → 우회 status code

---

### A-03. 크리퍼 → 거리 유지

**파일**: `observation/autonomy/CreeperDistanceKeeper.java` (신규)

**목표**:
- 크리퍼 감지 → 5블록 이상 거리 유지
- `CREEPER_SAFE_DISTANCE = 5`
- `evaluate(String mobType, double distance)` → Optional<String>

**추가 클래스/메서드**:
```
static final double CREEPER_SAFE_DISTANCE = 5.0
Optional<String> evaluate(String mobType, double distance) → Optional<String>
boolean isTooClose(String mobType, double distance) → boolean
```

**테스트** (`observation/autonomy/CreeperDistanceKeeperTest.java`):
1. "creeper", distance=3 → 경고 코드
2. "creeper", distance=7 → Optional.empty()
3. "zombie", distance=3 → Optional.empty()

---

### A-04. 낙하 위험 → 정지

**파일**: `observation/autonomy/FallPreventionChecker.java` (신규)

**목표**:
- 앞에 3블록 이상 낙하 감지 → 정지
- `FALL_DANGER_HEIGHT = 3`
- `checkFallDanger(int heightDiff)` → boolean

**추가 클래스/메서드**:
```
static final int FALL_DANGER_HEIGHT = 3
boolean checkFallDanger(int heightDiff) → boolean
String emitCode(int height) → String  // "autonomy:fall_prevented:height=<n>"
```

**테스트** (`observation/autonomy/FallPreventionCheckerTest.java`):
1. heightDiff=5 → true
2. heightDiff=2 → false
3. heightDiff=3 → true (경계)

---

### A-05. 물 속 → 부상

**파일**: `observation/autonomy/WaterEscapePlanner.java` (신규)

**목표**:
- 물 속에 빠지면 자동 부상 시도
- `isSubmerged(boolean inWater, boolean headUnderwater)` → boolean
- status code: `"autonomy:water_escape:attempting=true"`

**추가 클래스/메서드**:
```
boolean isSubmerged(boolean inWater, boolean headUnderwater) → boolean
String emitCode() → String
```

**테스트** (`observation/autonomy/WaterEscapePlannerTest.java`):
1. inWater=true, head=true → submerged
2. inWater=true, head=false → not submerged
3. inWater=false → not submerged

---

### Level 3 — 자발적 제안 (A-06 ~ A-10)

### A-06. 밭 수확 가능 감지

**파일**: `observation/autonomy/HarvestDetector.java` (신규)

**목표**:
- 주변에 성숙한 작물 감지 → 수확 제안
- `DETECTION_RADIUS = 16`
- `detectMatureCrops(List<String> nearbyBlocks)` → Optional<String>

**추가 클래스/메서드**:
```
static final int DETECTION_RADIUS = 16
static final Set<String> MATURE_CROP_STATES = Set.of("wheat_age_7", "carrot_age_7", "potato_age_7")
Optional<String> detectMatureCrops(List<String> nearbyBlocks) → Optional<String>
String emitSuggestion(String cropType, int count) → String  // "suggestion:harvest:<crop>:count=<n>"
```

**테스트** (`observation/autonomy/HarvestDetectorTest.java`):
1. wheat_age_7 3개 → 수확 제안
2. wheat_age_3 → Optional.empty()
3. 빈 리스트 → Optional.empty()

---

### A-07. 상인 발견 보고

**파일**: `observation/autonomy/VillagerDetector.java` (신규)

**목표**:
- 주변에 주민(villager) 감지 → 거래 가능 보고
- `detectVillager(List<String> nearbyEntities)` → Optional<String>

**추가 클래스/메서드**:
```
Optional<String> detectVillager(List<String> nearbyEntities) → Optional<String>
String emitSuggestion(String villagerType) → String  // "suggestion:villager_found:<type>"
```

**테스트** (`observation/autonomy/VillagerDetectorTest.java`):
1. ["villager", "cow"] → villager 감지
2. ["cow", "pig"] → Optional.empty()
3. emitSuggestion("farmer") → 형식 확인

---

### A-08. 위험 경고 제안

**파일**: `observation/autonomy/DangerWarningProposer.java` (신규)

**목표**:
- 야간 접근/폭풍/적 다수 → 위험 경고 자발 발행
- `evaluateDanger(boolean isNight, String weather, int hostileCount)` → Optional<String>

**추가 클래스/메서드**:
```
Optional<String> evaluateDanger(boolean isNight, String weather, int hostileCount) → Optional<String>
int getDangerLevel(boolean isNight, String weather, int hostileCount) → int  // 0~3
```

**테스트** (`observation/autonomy/DangerWarningProposerTest.java`):
1. night=true, hostiles=3 → 위험 경고
2. night=false, hostiles=0 → Optional.empty()
3. weather="thunder" → 위험 경고

---

### A-09. 아이템 발견 보고

**파일**: `observation/autonomy/ItemDiscoveryReporter.java` (신규)

**목표**:
- 바닥에 가치 있는 아이템 감지 → 보고
- `VALUABLE_ITEMS`: diamond, emerald, enchanted_book 등
- `detectValuableItems(List<String> groundItems)` → Optional<String>

**추가 클래스/메서드**:
```
static final Set<String> VALUABLE_ITEMS = Set.of("diamond", "emerald", "enchanted_book", "golden_apple", "totem_of_undying")
Optional<String> detectValuableItems(List<String> groundItems) → Optional<String>
String emitCode(String itemType) → String  // "suggestion:item_found:<item>"
```

**테스트** (`observation/autonomy/ItemDiscoveryReporterTest.java`):
1. ["diamond", "dirt"] → diamond 보고
2. ["dirt", "cobblestone"] → Optional.empty()
3. emitCode("emerald") → 형식 확인

---

### A-10. 날씨 대비 제안

**파일**: `observation/autonomy/WeatherPreparationSuggester.java` (신규)

**목표**:
- 비/눈/뇌우 → 실내 작업 제안
- `suggest(String weather, boolean hasRoof)` → Optional<String>

**추가 클래스/메서드**:
```
Optional<String> suggest(String weather, boolean hasRoof) → Optional<String>
boolean needsShelter(String weather) → boolean
```

**테스트** (`observation/autonomy/WeatherPreparationSuggesterTest.java`):
1. "rain", hasRoof=false → 대피 제안
2. "clear" → Optional.empty()
3. "rain", hasRoof=true → Optional.empty()

---

### Level 3 — 관찰 기반 보고 (A-11 ~ A-15)

### A-11. 새 구조물 발견 보고

**파일**: `observation/autonomy/StructureDiscoveryReporter.java` (신규)

**목표**:
- 마을/사원/요새 등 구조물 발견 → 보고
- `detectStructure(List<String> nearbyBlocks)` → Optional<String>
- 구조물 특징 블록으로 추론 (bookshelf→도서관, spawner→던전)

**추가 클래스/메서드**:
```
static final Map<String, String> STRUCTURE_INDICATORS = Map.of("bookshelf", "library", "spawner", "dungeon", "end_portal_frame", "stronghold")
Optional<String> detectStructure(List<String> nearbyBlocks) → Optional<String>
```

**테스트** (`observation/autonomy/StructureDiscoveryReporterTest.java`):
1. bookshelf 다수 → "library" 보고
2. spawner → "dungeon" 보고
3. stone/dirt → Optional.empty()

---

### A-12. 동물 과밀 감지

**파일**: `observation/autonomy/AnimalOvercrowdingDetector.java` (신규)

**목표**:
- 같은 종 동물 `OVERCROWD_THRESHOLD = 10`마리 이상 → 과밀 보고
- `detect(Map<String, Integer> animalCounts)` → Optional<String>

**추가 클래스/메서드**:
```
static final int OVERCROWD_THRESHOLD = 10
Optional<String> detect(Map<String, Integer> animalCounts) → Optional<String>
String emitCode(String animalType, int count) → String
```

**테스트** (`observation/autonomy/AnimalOvercrowdingDetectorTest.java`):
1. cow=15 → 과밀 보고
2. cow=5 → Optional.empty()
3. cow=10 → 보고 (경계)

---

### A-13. 인벤토리 꽉참 감지

**파일**: `observation/autonomy/InventoryFullDetector.java` (신규)

**목표**:
- 인벤토리 빈 슬롯 < 3 → 경고
- `check(int emptySlots)` → Optional<String>

**추가 클래스/메서드**:
```
static final int WARNING_THRESHOLD = 3
Optional<String> check(int emptySlots) → Optional<String>
```

**테스트** (`observation/autonomy/InventoryFullDetectorTest.java`):
1. emptySlots=2 → 경고
2. emptySlots=10 → Optional.empty()
3. emptySlots=0 → 경고 (꽉참)

---

### A-14. 도구 내구도 경고

**파일**: `observation/autonomy/ToolDurabilityWarner.java` (신규)

**목표**:
- 현재 도구 내구도 10% 이하 → 교체 제안
- `check(int currentDurability, int maxDurability)` → Optional<String>

**추가 클래스/메서드**:
```
static final double WARNING_THRESHOLD = 0.1
Optional<String> check(int current, int max) → Optional<String>
```

**테스트** (`observation/autonomy/ToolDurabilityWarnerTest.java`):
1. 20/200 → 경고
2. 100/200 → Optional.empty()
3. 0/200 → 경고 (긴급)

---

### A-15. 체력 낮음 경고

**파일**: `observation/autonomy/LowHealthWarner.java` (신규)

**목표**:
- 동반자 체력 < 30% → 자동 경고
- `check(double healthPct)` → Optional<String>

**추가 클래스/메서드**:
```
static final double WARNING_THRESHOLD = 0.3
Optional<String> check(double healthPct) → Optional<String>
```

**테스트** (`observation/autonomy/LowHealthWarnerTest.java`):
1. 0.2 → 경고
2. 0.5 → Optional.empty()
3. 0.3 → Optional.empty()

---

### Level 4 — 장기 목표 (A-16 ~ A-20)

### A-16. 장기 목표 설정

**파일**: `task/longterm/LongTermGoalManager.java` (신규)

**목표**:
- 장기 목표 설정 (에메랄드 100개, 다이아 갑옷 세트 등)
- `setGoal(String goalType, String target, int targetCount)`
- NBT 직렬화

**추가 클래스/메서드**:
```
record LongTermGoal(String goalType, String target, int targetCount, int currentCount, long startTick)
void setGoal(LongTermGoal goal)
Optional<LongTermGoal> getActiveGoal() → Optional
List<LongTermGoal> getCompletedGoals() → List
```

**테스트** (`task/longterm/LongTermGoalManagerTest.java`):
1. setGoal → getActiveGoal 확인
2. 완료 → completedGoals에 이동
3. 목표 없을 때 → Optional.empty()

---

### A-17. 장기 목표 진행 추적

**파일**: `task/longterm/LongTermGoalManager.java` (수정)

**목표**:
- `updateProgress(String target, int amount)` → 진행도 업데이트
- 목표 달성 시 status code: `"goal:completed:<type>=<target>"`

**추가 클래스/메서드**:
```
boolean updateProgress(String target, int amount) → boolean  // 완료 시 true
double getProgressPercent() → double
String emitProgressCode() → String  // "goal:progress:<target>:<current>/<total>"
```

**테스트** (`task/longterm/LongTermGoalManagerTest.java`):
1. target=100, update(50) → 50%
2. update(50) 추가 → 완료(true)
3. emitProgressCode 형식 확인

---

### A-18. 자원 계획 (장기 목표용)

**파일**: `task/longterm/ResourcePlanner.java` (신규)

**목표**:
- 장기 목표 달성을 위한 자원 필요량 계산
- `planResources(LongTermGoal goal)` → List<ResourceRequirement>

**추가 클래스/메서드**:
```
record ResourceRequirement(String resource, int needed, String obtainMethod)  // "mine"/"trade"/"craft"
List<ResourceRequirement> planResources(String goalType, String target, int remaining) → List
```

**테스트** (`task/longterm/ResourcePlannerTest.java`):
1. "collect", "emerald", 50 → 거래/채굴 계획
2. "craft", "diamond_chestplate" → diamond 8개 필요
3. 이미 완료 → 빈 리스트

---

### A-19. 장기 목표 완료 보고

**파일**: `task/longterm/GoalCompletionReporter.java` (신규)

**목표**:
- 장기 목표 완료 시 보고 + 감정 EXCITED 트리거
- `report(LongTermGoal goal)` → status code

**추가 클래스/메서드**:
```
String report(String goalType, String target, long durationTicks) → String
EmotionState getCompletionEmotion() → EmotionState  // EXCITED
```

**테스트** (`task/longterm/GoalCompletionReporterTest.java`):
1. 완료 보고 → status code 형식 확인
2. getCompletionEmotion → EXCITED
3. duration 포함 확인

---

### A-20. 장기 목표 변경/포기

**파일**: `task/longterm/LongTermGoalManager.java` (수정)

**목표**:
- 플레이어 요청 또는 자동 판단으로 목표 변경/포기
- `abandonGoal(String reason)` → status code
- `changeGoal(LongTermGoal newGoal)` → 이전 목표 아카이브

**추가 클래스/메서드**:
```
String abandonGoal(String reason) → String  // "goal:abandoned:<type>:reason=<reason>"
void changeGoal(LongTermGoal newGoal)
List<LongTermGoal> getArchivedGoals() → List
```

**테스트** (`task/longterm/LongTermGoalManagerTest.java`):
1. abandon → archived에 추가
2. change → 이전 목표 아카이브 + 새 목표 활성
3. abandonGoal status code 형식

---

## B. NLU 문맥 이해 + 복합 명령 (15개)

### B-01. "그거" → 마지막 작업 참조

**파일**: `dialogue/context/PronounResolver.java` (신규)

**목표**:
- "그거", "그것", "아까 거" → 마지막 수행 작업 참조
- `resolve(String pronoun, String lastTaskType)` → Optional<String>
- 최근 작업 히스토리에서 참조 대상 찾기

**추가 클래스/메서드**:
```
static final Set<String> PRONOUNS_THAT = Set.of("그거", "그것", "아까 거", "방금 거")
Optional<String> resolve(String input, String lastTaskType, String lastTarget) → Optional<String>
boolean containsPronoun(String input) → boolean
```

**테스트** (`dialogue/context/PronounResolverTest.java`):
1. "그거 더 해" + lastTask="mining" → "mining"
2. "그거" + lastTask=null → Optional.empty()
3. containsPronoun("그거 해줘") → true

---

### B-02. "아까 그곳" → 최근 위치 참조

**파일**: `dialogue/context/LocationReferenceResolver.java` (신규)

**목표**:
- "아까 그곳", "그 자리", "거기" → MemorySystem의 최근 POI/위치
- `resolve(String input, List<String> recentLocations)` → Optional<String>

**추가 클래스/메서드**:
```
static final Set<String> LOCATION_PRONOUNS = Set.of("아까 그곳", "그 자리", "거기", "저기")
Optional<String> resolve(String input, List<String> recentLocations) → Optional<String>
boolean containsLocationRef(String input) → boolean
```

**테스트** (`dialogue/context/LocationReferenceResolverTest.java`):
1. "거기 가" + recent=["mine_entrance"] → "mine_entrance"
2. "거기" + empty → Optional.empty()
3. containsLocationRef("아까 그곳으로") → true

---

### B-03. "더 해" → 현재 작업 반복

**파일**: `dialogue/context/RepeatCommandResolver.java` (신규)

**목표**:
- "더 해", "계속 해", "한 번 더" → 현재/마지막 작업 반복
- `resolve(String input, String currentTask)` → Optional<String>

**추가 클래스/메서드**:
```
static final Set<String> REPEAT_KEYWORDS = Set.of("더 해", "계속 해", "한 번 더", "또 해")
Optional<String> resolve(String input, String currentTask) → Optional<String>
boolean isRepeatRequest(String input) → boolean
```

**테스트** (`dialogue/context/RepeatCommandResolverTest.java`):
1. "더 해" + task="mining" → "mining" 반복
2. "더 해" + task=null → Optional.empty()
3. isRepeatRequest("계속 해줘") → true

---

### B-04. "그만" → 현재 작업 중단

**파일**: `dialogue/context/StopCommandResolver.java` (신규)

**목표**:
- "그만", "멈춰", "중지" → 현재 작업 중단 명령
- `isStopCommand(String input)` → boolean

**추가 클래스/메서드**:
```
static final Set<String> STOP_KEYWORDS = Set.of("그만", "멈춰", "중지", "스톱", "그만해")
boolean isStopCommand(String input) → boolean
String emitCode() → String  // "command:stop_current_task"
```

**테스트** (`dialogue/context/StopCommandResolverTest.java`):
1. "그만해" → true
2. "광석 캐줘" → false
3. "이제 그만" → true

---

### B-05. "다시" → 마지막 실패 작업 재시도

**파일**: `dialogue/context/RetryCommandResolver.java` (신규)

**목표**:
- "다시", "다시 해봐", "재시도" → 마지막 실패 작업 재시도
- `resolve(String input, String lastFailedTask)` → Optional<String>

**추가 클래스/메서드**:
```
static final Set<String> RETRY_KEYWORDS = Set.of("다시", "다시 해봐", "재시도", "한번만 더")
Optional<String> resolve(String input, String lastFailedTask) → Optional<String>
boolean isRetryRequest(String input) → boolean
```

**테스트** (`dialogue/context/RetryCommandResolverTest.java`):
1. "다시 해봐" + lastFailed="build_house" → "build_house"
2. "다시" + lastFailed=null → Optional.empty()
3. isRetryRequest("다시 해") → true

---

### B-06. 복합 명령: "A하고 B해줘" → 2개 태스크

**파일**: `dialogue/parsing/CompoundCommandParser.java` (신규)

**목표**:
- "A하고 B해줘" 패턴 파싱 → 2개 이상 명령 분리
- 접속사: "하고", "그리고", "이랑", "랑"
- `parse(String input)` → List<String>

**추가 클래스/메서드**:
```
static final List<String> SEQUENTIAL_CONJUNCTIONS = List.of("하고", "그리고", "이랑", "랑", "다음에")
List<String> parse(String input) → List<String>
boolean isCompound(String input) → boolean
```

**테스트** (`dialogue/parsing/CompoundCommandParserTest.java`):
1. "광석 캐고 집 지어줘" → ["광석 캐", "집 지어줘"]
2. "광석 캐줘" → ["광석 캐줘"] (단일)
3. "A하고 B하고 C해줘" → 3개 분리

---

### B-07. "A하면서 B" → 병렬 태스크

**파일**: `dialogue/parsing/ParallelCommandParser.java` (신규)

**목표**:
- "A하면서 B", "A하는 동안 B" → 병렬 실행
- `parse(String input)` → ParallelCommand

**추가 클래스/메서드**:
```
static final List<String> PARALLEL_KEYWORDS = List.of("하면서", "하는 동안", "하는 사이")
record ParallelCommand(String taskA, String taskB)
Optional<ParallelCommand> parse(String input) → Optional<ParallelCommand>
boolean isParallel(String input) → boolean
```

**테스트** (`dialogue/parsing/ParallelCommandParserTest.java`):
1. "캐면서 경계해" → ("캐", "경계해")
2. "캐줘" → Optional.empty()
3. isParallel("하면서") → true

---

### B-08. "A 먼저 그다음 B" → 순서 명령

**파일**: `dialogue/parsing/SequentialCommandParser.java` (신규)

**목표**:
- "A 먼저 그다음 B", "A부터 하고 B" → 순서 지정
- `parse(String input)` → List<String> (순서 보장)

**추가 클래스/메서드**:
```
static final List<String> ORDER_KEYWORDS = List.of("먼저", "그다음", "그 다음", "부터 하고", "후에")
List<String> parse(String input) → List<String>
boolean hasOrderKeywords(String input) → boolean
```

**테스트** (`dialogue/parsing/SequentialCommandParserTest.java`):
1. "광석 먼저 캐고 그다음 집 지어" → ["광석 캐", "집 지어"]
2. 순서 키워드 없음 → 단일 리스트
3. "A부터 하고 B 후에 C" → 3개 순서

---

### B-09. "A 대신 B" → 교체

**파일**: `dialogue/parsing/SubstitutionCommandParser.java` (신규)

**목표**:
- "A 대신 B", "A 말고 B" → A 취소, B 실행
- `parse(String input)` → Optional<SubstitutionCommand>

**추가 클래스/메서드**:
```
static final List<String> SUBSTITUTION_KEYWORDS = List.of("대신", "말고")
record SubstitutionCommand(String cancelTask, String newTask)
Optional<SubstitutionCommand> parse(String input) → Optional<SubstitutionCommand>
```

**테스트** (`dialogue/parsing/SubstitutionCommandParserTest.java`):
1. "광석 대신 나무 해줘" → cancel="광석", new="나무 해줘"
2. "광석 캐줘" → Optional.empty()
3. "채굴 말고 건축해" → cancel="채굴", new="건축해"

---

### B-10. "A 말고" → A 제외

**파일**: `dialogue/parsing/ExclusionParser.java` (신규)

**목표**:
- "다이아 말고 캐줘" → 다이아몬드 제외
- `parseExclusion(String input)` → Optional<ExclusionCommand>

**추가 클래스/메서드**:
```
record ExclusionCommand(String excluded, String remainingCommand)
Optional<ExclusionCommand> parseExclusion(String input) → Optional<ExclusionCommand>
```

**테스트** (`dialogue/parsing/ExclusionParserTest.java`):
1. "다이아 말고 광석 캐" → excluded="다이아", remaining="광석 캐"
2. "광석 캐줘" → Optional.empty()
3. "금 말고 철 말고 캐줘" → 복수 제외

---

### B-11. 톤/긴급도 감지: "빨리!" → 우선순위↑

**파일**: `dialogue/tone/UrgencyDetector.java` (신규)

**목표**:
- "빨리!", "어서!", "급해" → 우선순위 증가
- `detectUrgency(String input)` → UrgencyLevel (NORMAL/HIGH/CRITICAL)

**추가 클래스/메서드**:
```
enum UrgencyLevel { NORMAL, HIGH, CRITICAL }
static final Set<String> HIGH_KEYWORDS = Set.of("빨리", "어서", "급해", "서둘러")
static final Set<String> CRITICAL_KEYWORDS = Set.of("지금 당장", "위험", "빨리빨리")
UrgencyLevel detectUrgency(String input) → UrgencyLevel
```

**테스트** (`dialogue/tone/UrgencyDetectorTest.java`):
1. "빨리 캐줘!" → HIGH
2. "캐줘" → NORMAL
3. "지금 당장 도망쳐!" → CRITICAL

---

### B-12. 감정 감지: "고마워" → cooperation+

**파일**: `dialogue/tone/PlayerSentimentAnalyzer.java` (신규)

**목표**:
- 플레이어 메시지에서 감정 감지 → 관계 영향
- "고마워"/"감사" → cooperation +5
- "못하네"/"바보" → confidence -0.05

**추가 클래스/메서드**:
```
static final Set<String> POSITIVE_WORDS = Set.of("고마워", "감사", "잘했어", "멋져", "최고")
static final Set<String> NEGATIVE_WORDS = Set.of("못하네", "바보", "멍청", "쓸모없")
record SentimentResult(String sentiment, double cooperationDelta, double confidenceDelta)
SentimentResult analyze(String input) → SentimentResult
```

**테스트** (`dialogue/tone/PlayerSentimentAnalyzerTest.java`):
1. "고마워" → positive, cooperation+5
2. "못하네" → negative, confidence-0.05
3. "광석 캐줘" → neutral

---

### B-13. 칭찬 감지: "잘했어" → confidence+

**파일**: `dialogue/tone/PlayerSentimentAnalyzer.java` (수정)

**목표**:
- "잘했어", "멋져", "최고" → confidence +0.1
- `detectPraise(String input)` → boolean

**테스트** (`dialogue/tone/PlayerSentimentAnalyzerTest.java`):
1. "잘했어!" → confidence+0.1
2. "더 잘해봐" → 중립

---

### B-14. 비판 감지: "못하네" → confidence-

**파일**: `dialogue/tone/PlayerSentimentAnalyzer.java` (수정)

**목표**:
- "못하네", "바보" → confidence -0.1, cooperation -3

**테스트** (`dialogue/tone/PlayerSentimentAnalyzerTest.java`):
1. "못하네 진짜" → confidence-0.1
2. "바보" → cooperation-3

---

### B-15. 반복 요청 감지 (3회 → 짜증 표현)

**파일**: `dialogue/tone/RepetitionDetector.java` (신규)

**목표**:
- 같은 명령 3회 반복 → 짜증 status code
- `record(String command)` → 카운트 증가
- 3회 이상 → `"dialogue:repeated_request:count=<n>"`

**추가 클래스/메서드**:
```
static final int IRRITATION_THRESHOLD = 3
Map<String, Integer> requestCounts
void record(String normalizedCommand)
boolean isRepeated(String command) → boolean
Optional<String> checkIrritation(String command) → Optional<String>
```

**테스트** (`dialogue/tone/RepetitionDetectorTest.java`):
1. "캐줘" 3회 → irritation status code
2. "캐줘" 2회 → Optional.empty()
3. 다른 명령 사이 → 카운트 리셋

---

## C. 태스크 시스템 확장 (15개)

### C-01. 태스크 의존성 그래프

**파일**: `task/dependency/TaskDependencyGraph.java` (신규)

**목표**:
- 태스크 간 의존성 정의 (A→B: A 완료 후 B)
- `addDependency(String taskA, String taskB)` → A가 B의 선행 조건
- `getReady()` → 선행 조건 충족된 태스크 리스트

**추가 클래스/메서드**:
```
Map<String, Set<String>> dependencies
void addDependency(String prerequisite, String task)
void markComplete(String task)
List<String> getReady() → List<String>
boolean isBlocked(String task) → boolean
```

**테스트** (`task/dependency/TaskDependencyGraphTest.java`):
1. A→B, A 완료 → B ready
2. A→B, A 미완료 → B blocked
3. 의존성 없는 C → 항상 ready

---

### C-02. 병렬 태스크 실행기

**파일**: `task/parallel/ParallelTaskExecutor.java` (신규)

**목표**:
- 독립적인 태스크 동시 실행 관리
- `submit(String taskId)` → 실행 대기열에 추가
- `tick()` → 실행 중인 태스크들 업데이트

**추가 클래스/메서드**:
```
static final int MAX_PARALLEL = 2
List<String> runningTasks
void submit(String taskId)
void tick()
boolean hasCapacity() → boolean
List<String> getRunning() → List
```

**테스트** (`task/parallel/ParallelTaskExecutorTest.java`):
1. 2개 submit → 둘 다 running
2. 3개 submit → 2개 running + 1개 대기
3. 완료 후 → 대기 태스크 시작

---

### C-03. 태스크 인터럽트 시스템

**파일**: `task/interrupt/TaskInterruptManager.java` (신규)

**목표**:
- 긴급 태스크가 현재 태스크를 인터럽트
- `interrupt(String urgentTask)` → 현재 태스크 일시정지 + 긴급 태스크 실행
- 긴급 태스크 완료 → 이전 태스크 복귀

**추가 클래스/메서드**:
```
record InterruptState(String pausedTask, int progress, long pauseTick)
Optional<InterruptState> interrupt(String currentTask, int currentProgress, String urgentTask) → Optional
Optional<InterruptState> resume() → Optional  // 복귀할 태스크
boolean isInterrupted() → boolean
```

**테스트** (`task/interrupt/TaskInterruptManagerTest.java`):
1. interrupt → 이전 태스크 저장
2. resume → 이전 태스크 복귀
3. 인터럽트 없을 때 resume → Optional.empty()

---

### C-04. 태스크 자동 분해

**파일**: `task/decompose/TaskDecomposer.java` (신규)

**목표**:
- 복합 태스크를 하위 태스크로 자동 분해
- "집 지어줘" → [지형 정리, 벽 건설, 지붕 건설, 문/창문, 내부 가구]
- `decompose(String taskType)` → List<SubTask>

**추가 클래스/메서드**:
```
record SubTask(String name, int order, List<String> dependencies)
List<SubTask> decompose(String taskType) → List<SubTask>
boolean isDecomposable(String taskType) → boolean
```

**테스트** (`task/decompose/TaskDecomposerTest.java`):
1. "build_house" → 5+ 하위 태스크
2. "mine_ore" → 단순 (분해 불필요)
3. 의존성 순서 확인

---

### C-05. 태스크 우선순위 큐

**파일**: `task/queue/TaskPriorityQueue.java` (신규)

**목표**:
- 우선순위 기반 태스크 큐
- 긴급도/중요도에 따른 정렬
- `enqueue(String task, int priority)`, `dequeue()` → String

**추가 클래스/메서드**:
```
void enqueue(String taskId, int priority)
Optional<String> dequeue() → Optional<String>
Optional<String> peek() → Optional<String>
int size() → int
```

**테스트** (`task/queue/TaskPriorityQueueTest.java`):
1. 우선순위 높은 것 먼저 dequeue
2. 같은 우선순위 → FIFO
3. 빈 큐 → Optional.empty()

---

### C-06. 태스크 타임아웃

**파일**: `task/timeout/TaskTimeoutManager.java` (신규)

**목표**:
- 태스크별 최대 실행 시간 설정
- 타임아웃 → 자동 취소 + 보고
- `DEFAULT_TIMEOUT = 6000` 틱 (5분)

**추가 클래스/메서드**:
```
static final long DEFAULT_TIMEOUT = 6000
void startTimer(String taskId, long startTick, long timeout)
boolean isTimedOut(String taskId, long currentTick) → boolean
String emitTimeoutCode(String taskId) → String
```

**테스트** (`task/timeout/TaskTimeoutManagerTest.java`):
1. start=0, current=6001 → timedOut
2. start=0, current=5999 → not timedOut
3. emitTimeoutCode 형식 확인

---

### C-07. 태스크 재시도 정책

**파일**: `task/retry/TaskRetryPolicy.java` (신규)

**목표**:
- 태스크 실패 시 재시도 정책
- `MAX_RETRIES = 3`, 지수 백오프
- `shouldRetry(String taskId, int failCount)` → boolean

**추가 클래스/메서드**:
```
static final int MAX_RETRIES = 3
static final long BASE_BACKOFF = 100  // 틱
boolean shouldRetry(int failCount) → boolean
long getBackoffTicks(int failCount) → long  // BASE_BACKOFF * 2^(failCount-1)
```

**테스트** (`task/retry/TaskRetryPolicyTest.java`):
1. failCount=1 → retry, backoff=100
2. failCount=3 → retry, backoff=400
3. failCount=4 → no retry

---

### C-08. 태스크 진행도 보고

**파일**: `task/progress/TaskProgressReporter.java` (신규)

**목표**:
- 태스크 진행도 주기적 보고
- `REPORT_INTERVAL = 600` 틱 (30초)
- `"task:progress:<taskId>:<current>/<total>=<pct>%"`

**추가 클래스/메서드**:
```
static final long REPORT_INTERVAL = 600
String emitProgress(String taskId, int current, int total) → String
boolean shouldReport(long lastReportTick, long currentTick) → boolean
```

**테스트** (`task/progress/TaskProgressReporterTest.java`):
1. current=5, total=10 → "50%"
2. shouldReport: 600틱 경과 → true
3. shouldReport: 300틱 → false

---

### C-09. 태스크 히스토리

**파일**: `task/history/TaskHistory.java` (신규)

**목표**:
- 완료된 태스크 히스토리 기록
- 최근 50개 유지
- `record(String taskId, boolean success, long duration)`

**추가 클래스/메서드**:
```
static final int MAX_HISTORY = 50
record TaskRecord(String taskId, boolean success, long durationTicks, long completeTick)
void record(TaskRecord entry)
List<TaskRecord> getHistory() → List
double getSuccessRate() → double
```

**테스트** (`task/history/TaskHistoryTest.java`):
1. 기록 추가 → history에 포함
2. 51개 → 50개 유지
3. getSuccessRate 계산 확인

---

### C-10. 태스크 추정 시간

**파일**: `task/estimation/TaskTimeEstimator.java` (신규)

**목표**:
- 과거 히스토리 기반 태스크 예상 소요 시간 계산
- `estimate(String taskType, TaskHistory history)` → long (예상 틱)

**추가 클래스/메서드**:
```
long estimate(String taskType, List<TaskRecord> history) → long
long getAverage(List<Long> durations) → long
String emitEstimate(String taskType, long estimatedTicks) → String
```

**테스트** (`task/estimation/TaskTimeEstimatorTest.java`):
1. mining 히스토리 [100, 200, 300] → 평균 200
2. 히스토리 없음 → 기본값
3. emitEstimate 형식 확인

---

### C-11. 태스크 자동 배치 스케줄러

**파일**: `task/scheduler/TaskBatchScheduler.java` (신규)

**목표**:
- 유사 태스크 묶어서 배치 실행 (채굴 여러 개 → 한 번에)
- `batch(List<String> tasks)` → List<TaskBatch>

**추가 클래스/메서드**:
```
record TaskBatch(String batchType, List<String> taskIds, int totalCount)
List<TaskBatch> batch(List<String> taskIds, Map<String, String> taskTypes) → List<TaskBatch>
```

**테스트** (`task/scheduler/TaskBatchSchedulerTest.java`):
1. [mine_iron, mine_gold, build_house] → 2배치 (채굴1, 건축1)
2. 같은 타입 3개 → 1배치
3. 빈 리스트 → 빈 리스트

---

### C-12. 태스크 취소 핸들러

**파일**: `task/cancel/TaskCancelHandler.java` (신규)

**목표**:
- 태스크 취소 시 정리 작업 수행
- 진행 중 작업 안전 중단, 상태 저장

**추가 클래스/메서드**:
```
record CancelResult(String taskId, int progress, String reason)
CancelResult cancel(String taskId, int currentProgress, String reason) → CancelResult
String emitCode(CancelResult result) → String
```

**테스트** (`task/cancel/TaskCancelHandlerTest.java`):
1. 진행 중 취소 → progress 저장
2. emitCode 형식 확인
3. 이미 완료된 태스크 취소 → 무시

---

### C-13. 태스크 위임 (플레이어에게 도움 요청)

**파일**: `task/delegate/TaskDelegator.java` (신규)

**목표**:
- 능력 부족 시 플레이어에게 도움 요청
- "이건 제가 못해요, 도와주세요" status code
- `shouldDelegate(String taskType, double confidence, boolean hasTools)` → boolean

**추가 클래스/메서드**:
```
boolean shouldDelegate(String taskType, double confidence, boolean hasTools) → boolean
String emitDelegateCode(String taskType, String reason) → String
```

**테스트** (`task/delegate/TaskDelegatorTest.java`):
1. confidence=0.1, hasTools=false → delegate
2. confidence=0.8, hasTools=true → no delegate
3. emitDelegateCode 형식 확인

---

### C-14. 태스크 성공률 기반 자동 난이도 조정

**파일**: `task/difficulty/TaskDifficultyAdjuster.java` (신규)

**목표**:
- 성공률 높으면 → 더 어려운 태스크 수락
- 성공률 낮으면 → 쉬운 태스크만
- `getMaxDifficulty(double successRate)` → int (1~5)

**추가 클래스/메서드**:
```
int getMaxDifficulty(double successRate) → int
boolean canAccept(int taskDifficulty, double successRate) → boolean
```

**테스트** (`task/difficulty/TaskDifficultyAdjusterTest.java`):
1. successRate=0.9 → maxDifficulty=5
2. successRate=0.3 → maxDifficulty=2
3. canAccept(3, 0.5) → true

---

### C-15. 태스크 보고서 생성

**파일**: `task/report/TaskReportGenerator.java` (신규)

**목표**:
- 완료된 태스크에 대한 종합 보고서 생성
- `generate(TaskHistory history)` → TaskReport

**추가 클래스/메서드**:
```
record TaskReport(int totalTasks, int successes, int failures, double avgDuration, String topTask)
TaskReport generate(List<TaskRecord> history) → TaskReport
String toStatusCode(TaskReport report) → String
```

**테스트** (`task/report/TaskReportGeneratorTest.java`):
1. 10 성공, 2 실패 → 정확한 통계
2. 빈 히스토리 → 기본 보고서
3. toStatusCode 형식 확인

---

## 공통 규칙 재확인

1. **status code만**: 컨트롤러에서 자연어 문자열 직접 삽입 금지. 모든 상태 전달은 `controller:category:detail` 형식 status code
2. **RegistryLexicon**: synonym→canonical ID 매핑만 담당. 비즈니스 로직 없음
3. **하드코딩 금지**: 모든 임계값은 `static final` 상수 선언
4. **테스트**: 각 작업당 최소 2-3개. 순수 단위 테스트 우선 (Minecraft 서버 mock 없이 작동하는 테스트)
5. **빌드**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 작업 완료 체크리스트

- [x] A-01. 적 감지 → 후퇴 판단
- [x] A-02. 용암 → 경로 우회
- [x] A-03. 크리퍼 → 거리 유지
- [x] A-04. 낙하 위험 → 정지
- [x] A-05. 물 속 → 부상
- [x] A-06. 밭 수확 가능 감지
- [x] A-07. 상인 발견 보고
- [x] A-08. 위험 경고 제안
- [x] A-09. 아이템 발견 보고
- [x] A-10. 날씨 대비 제안
- [x] A-11. 새 구조물 발견 보고
- [x] A-12. 동물 과밀 감지
- [x] A-13. 인벤토리 꽉참 감지
- [x] A-14. 도구 내구도 경고
- [x] A-15. 체력 낮음 경고
- [x] A-16. 장기 목표 설정
- [x] A-17. 장기 목표 진행 추적
- [x] A-18. 자원 계획 (장기 목표용)
- [x] A-19. 장기 목표 완료 보고
- [x] A-20. 장기 목표 변경/포기
- [x] B-01. "그거" → 마지막 작업 참조
- [x] B-02. "아까 그곳" → 최근 위치 참조
- [x] B-03. "더 해" → 현재 작업 반복
- [x] B-04. "그만" → 현재 작업 중단
- [x] B-05. "다시" → 마지막 실패 작업 재시도
- [x] B-06. "A하고 B해줘" → 2개 태스크
- [x] B-07. "A하면서 B" → 병렬 태스크
- [x] B-08. "A 먼저 그다음 B" → 순서 명령
- [x] B-09. "A 대신 B" → 교체
- [x] B-10. "A 말고" → A 제외
- [x] B-11. "빨리!" → 우선순위↑
- [x] B-12. "고마워" → cooperation+
- [x] B-13. "잘했어" → confidence+
- [x] B-14. "못하네" → confidence-
- [x] B-15. 반복 요청 감지 (3회 → 짜증)
- [x] C-01. 태스크 의존성 그래프
- [x] C-02. 병렬 태스크 실행기
- [x] C-03. 태스크 인터럽트 시스템
- [x] C-04. 태스크 자동 분해
- [x] C-05. 태스크 우선순위 큐
- [x] C-06. 태스크 타임아웃
- [x] C-07. 태스크 재시도 정책
- [x] C-08. 태스크 진행도 보고
- [x] C-09. 태스크 히스토리
- [x] C-10. 태스크 추정 시간
- [x] C-11. 태스크 자동 배치 스케줄러
- [x] C-12. 태스크 취소 핸들러
- [x] C-13. 태스크 위임 (도움 요청)
- [x] C-14. 성공률 기반 난이도 조정
- [x] C-15. 태스크 보고서 생성
- [x] 모든 50개 작업이 위 명세대로 구현됨
- [ ] 각 작업당 최소 2-3개 테스트 케이스 통과
- [ ] `./gradlew test` 전체 통과
- [x] `coordination/STATE.md` Phase 51 열 업데이트

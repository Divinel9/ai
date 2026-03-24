# TASK_CODEX3_PHASE47 — 대형 지시서 (50개 작업)

> **소유권**: `build/BuildController`, `observation/*`, `task/*`, `dialogue/ContextResolver`
> **금지**: 자연어 문자열 직접 삽입 금지(status code만), NLU 황금 테스트셋 추가 없음, 절대 하드코딩 금지
> **빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
> **절대 하드코딩 금지** — 임계값/상수는 `static final` 상수로 선언
> **각 기능은 테스트 코드로 검증** (최소 2-3개 테스트 케이스)

---

## 최종 목표

이 모드의 AI 동반자가 마치 사람이 플레이하는 것처럼 보이도록:
- **관찰 AI**: 360도 환경 인식, 소리 감지, 위협 예측
- **태스크 오케스트레이션**: 멀티 태스크 관리, 파이프라인, 협업
- **컨텍스트 해석**: 복합 문장, 비유, 암묵적 의도 이해
- **건물 진화**: 자동 업그레이드, 방어 강화, 기능 추가

---

## A. 관찰 AI 완전체 (15가지)

### A-01. 360도 환경 스캔

**파일**: `observation/scanner/FullScanController.java` (신규)

**목표**:
- 동반자 주변 360도 환경 스캔
- `scan(BlockPos center, int radius)` → ScanResult (블록/엔티티 목록)
- `DEFAULT_SCAN_RADIUS = 16`, `SCAN_COOLDOWN = 20` 틱
- 스캔 결과 캐싱 (같은 위치 반복 스캔 방지)

**추가 클래스/메서드**:
```
static final int DEFAULT_SCAN_RADIUS = 16
static final int SCAN_COOLDOWN = 20
record ScanResult(List<String> blocks, List<String> entities, long scanTick)
ScanResult scan(BlockPos center, int radius) → ScanResult
boolean canScan(long currentTick, long lastScanTick) → boolean
```

**테스트** (`observation/scanner/FullScanControllerTest.java`):
1. canScan: lastScan=0, current=21 → true
2. canScan: lastScan=0, current=10 → false
3. ScanResult 생성 확인

---

### A-02. 소리 감지 시스템

**파일**: `observation/sound/SoundDetector.java` (신규)

**목표**:
- 폭발/발걸음/채굴 소리 감지
- `detectSound(String soundType, double distance)` → SoundEvent
- 소리 감쇠: `audible = distance < MAX_SOUND_RANGE`, `MAX_SOUND_RANGE = 32`
- 소리 유형별 위험도: explosion=HIGH, footstep=LOW, mining=MEDIUM

**추가 클래스/메서드**:
```
static final int MAX_SOUND_RANGE = 32
enum SoundThreat { LOW, MEDIUM, HIGH }
record SoundEvent(String type, double distance, SoundThreat threat)
Optional<SoundEvent> detectSound(String soundType, double distance) → Optional
SoundThreat assessThreat(String soundType) → SoundThreat
```

**테스트** (`observation/sound/SoundDetectorTest.java`):
1. "explosion", distance=20 → SoundEvent(threat=HIGH)
2. "footstep", distance=40 → Optional.empty() (범위 초과)
3. "mining" → threat=MEDIUM

---

### A-03. 블록 변화 감지

**파일**: `observation/change/BlockChangeDetector.java` (신규)

**목표**:
- 관찰 범위 내 블록 변화 감지 (이전 스캔과 비교)
- `detectChanges(ScanResult previous, ScanResult current)` → List<BlockChange>
- `record BlockChange(BlockPos pos, String from, String to)`
- status code: `"observation:block_change:pos=<x>,<y>,<z>:from=<f>:to=<t>"`

**추가 클래스/메서드**:
```
record BlockChange(BlockPos pos, String from, String to)
List<BlockChange> detectChanges(Map<BlockPos, String> previous, Map<BlockPos, String> current) → List
String emitChangeCode(BlockChange change) → String
```

**테스트** (`observation/change/BlockChangeDetectorTest.java`):
1. 이전=stone, 현재=air → 변화 감지
2. 변화 없음 → 빈 리스트
3. emitChangeCode 형식 확인

---

### A-04. 플레이어 행동 분석

**파일**: `observation/player/PlayerBehaviorAnalyzer.java` (신규)

**목표**:
- 플레이어의 현재 행동 패턴 분석
- `analyze(String heldItem, boolean isMoving, boolean isSneaking, boolean isSprinting)` → String (행동 코드)
- "mining" (곡괭이+정지), "exploring" (이동+달리기), "building" (블록+웅크림)
- status code: `"observation:player_behavior=<behavior>"`

**추가 클래스/메서드**:
```
String analyze(String heldItem, boolean isMoving, boolean isSneaking, boolean isSprinting) → String
String emitBehaviorCode(String behavior) → String
boolean isToolItem(String item) → boolean
```

**테스트** (`observation/player/PlayerBehaviorAnalyzerTest.java`):
1. "diamond_pickaxe" + 정지 → "mining"
2. null + 달리기 → "exploring"
3. "cobblestone" + 웅크림 → "building"

---

### A-05. 위협 예측 (몹 스폰 타이밍)

**파일**: `observation/threat/ThreatPredictor.java` (신규)

**목표**:
- 시간대/밝기로 몹 스폰 예측
- `predictThreat(long timeOfDay, int lightLevel)` → ThreatForecast
- 야간(13000~23000) + 밝기 < 7 → HIGH
- `NIGHT_START = 13000`, `NIGHT_END = 23000`, `DARK_THRESHOLD = 7`

**추가 클래스/메서드**:
```
static final long NIGHT_START = 13000
static final long NIGHT_END = 23000
static final int DARK_THRESHOLD = 7
enum ThreatForecast { SAFE, CAUTION, DANGER }
ThreatForecast predictThreat(long timeOfDay, int lightLevel) → ThreatForecast
boolean isNight(long timeOfDay) → boolean
```

**테스트** (`observation/threat/ThreatPredictorTest.java`):
1. time=15000, light=3 → DANGER
2. time=6000, light=15 → SAFE
3. time=13000 → isNight=true

---

### A-06. 환경 변화 보고

**파일**: `observation/report/EnvironmentReporter.java` (신규)

**목표**:
- 날씨/시간 변화 보고
- `report(String weather, long timeOfDay, String biome)` → String status code
- 비 시작/정지, 낮→밤 전환, 바이옴 변경
- `"observation:environment:weather=<w>:time=<t>:biome=<b>"`

**추가 클래스/메서드**:
```
String report(String weather, long timeOfDay, String biome) → String
boolean hasChanged(String previous, String current) → boolean
String getTimePhase(long timeOfDay) → String  // "dawn"/"day"/"dusk"/"night"
```

**테스트** (`observation/report/EnvironmentReporterTest.java`):
1. weather="rain" → status code 포함
2. timeOfDay=6000 → "day"
3. hasChanged("clear","rain") → true

---

### A-07. 관찰 우선순위

**파일**: `observation/priority/ObservationPrioritizer.java` (신규)

**목표**:
- 관찰 대상 우선순위 결정
- 적 > 플레이어 > 자원 > 환경
- `prioritize(List<String> observations)` → 정렬된 리스트
- `ENEMY_PRIORITY = 4`, `PLAYER_PRIORITY = 3`, `RESOURCE_PRIORITY = 2`, `ENV_PRIORITY = 1`

**추가 클래스/메서드**:
```
static final int ENEMY_PRIORITY = 4
static final int PLAYER_PRIORITY = 3
static final int RESOURCE_PRIORITY = 2
static final int ENV_PRIORITY = 1
int getPriority(String observationType) → int
List<String> prioritize(List<String> observations) → List
```

**테스트** (`observation/priority/ObservationPrioritizerTest.java`):
1. ["resource","enemy","player"] → ["enemy","player","resource"]
2. 빈 리스트 → 빈 리스트
3. getPriority("enemy") == 4

---

### A-08. 관찰 기반 경로 추천

**파일**: `observation/pathfinding/ObservationPathRecommender.java` (신규)

**목표**:
- 관찰 정보를 기반으로 안전한 경로 추천
- `recommend(BlockPos start, BlockPos goal, List<BlockPos> threats)` → List<BlockPos>
- 위협 지점 회피 경로 (위협으로부터 `AVOIDANCE_DISTANCE = 10` 이상)
- 직선 경로가 위협을 통과하면 우회

**추가 클래스/메서드**:
```
static final int AVOIDANCE_DISTANCE = 10
List<BlockPos> recommend(BlockPos start, BlockPos goal, List<BlockPos> threats) → List
boolean isPathSafe(BlockPos point, List<BlockPos> threats) → boolean
```

**테스트** (`observation/pathfinding/ObservationPathRecommenderTest.java`):
1. 위협 없음 → 직선 경로
2. 중간에 위협 → 우회 경로
3. 모든 포인트가 threats로부터 10블록 이상

---

### A-09. 관찰 정보 공유

**파일**: `observation/sharing/ObservationSharer.java` (신규)

**목표**:
- 관찰 정보를 다른 동반자/플레이어에게 공유
- `share(String observationType, String details)` → status code
- `"observation:shared:type=<type>:details=<details>"`
- 공유 쿨다운: `SHARE_COOLDOWN = 100` 틱

**추가 클래스/메서드**:
```
static final int SHARE_COOLDOWN = 100
String share(String type, String details) → String
boolean canShare(long currentTick, long lastShareTick) → boolean
```

**테스트** (`observation/sharing/ObservationSharerTest.java`):
1. share("enemy","zombie_north") → 형식 확인
2. canShare: lastShare=0, current=101 → true
3. canShare: lastShare=0, current=50 → false

---

### A-10. 관찰 이력 분석

**파일**: `observation/history/ObservationHistoryAnalyzer.java` (신규)

**목표**:
- 관찰 이력에서 패턴 분석
- `findPattern(List<String> history)` → 반복 패턴
- 같은 관찰이 `PATTERN_THRESHOLD = 3`회 이상 → 패턴 인식
- status code: `"observation:pattern:type=<type>:frequency=<n>"`

**추가 클래스/메서드**:
```
static final int PATTERN_THRESHOLD = 3
Map<String, Integer> findPattern(List<String> history) → Map  // type→count (threshold 이상만)
String emitPatternCode(String type, int frequency) → String
```

**테스트** (`observation/history/ObservationHistoryAnalyzerTest.java`):
1. "zombie" 4회 → 패턴 인식
2. "zombie" 2회 → 미인식
3. 여러 패턴 → 모두 반환

---

### A-11. 야간 시야 제한

**파일**: `observation/visibility/NightVisionLimiter.java` (신규)

**목표**:
- 야간에 관찰 반경 축소
- `getEffectiveRadius(int baseRadius, long timeOfDay, boolean hasTorch)` → int
- 야간: `NIGHT_VISION_FACTOR = 0.5` (반경 50% 감소)
- 횃불 소지 시: `TORCH_BONUS = 4` 추가

**추가 클래스/메서드**:
```
static final double NIGHT_VISION_FACTOR = 0.5
static final int TORCH_BONUS = 4
int getEffectiveRadius(int baseRadius, long timeOfDay, boolean hasTorch) → int
```

**테스트** (`observation/visibility/NightVisionLimiterTest.java`):
1. base=16, night → 8
2. base=16, night, torch → 12
3. base=16, day → 16

---

### A-12. 관찰 반경 동적 조정

**파일**: `observation/dynamic/DynamicScanRadius.java` (신규)

**목표**:
- 상황에 따라 관찰 반경 동적 조정
- 전투 중: `COMBAT_RADIUS = 24` (넓게), 건축 중: `BUILD_RADIUS = 8` (좁게)
- `getRadius(String currentActivity)` → int

**추가 클래스/메서드**:
```
static final int COMBAT_RADIUS = 24
static final int BUILD_RADIUS = 8
static final int DEFAULT_RADIUS = 16
static final int EXPLORE_RADIUS = 20
int getRadius(String currentActivity) → int
```

**테스트** (`observation/dynamic/DynamicScanRadiusTest.java`):
1. "combat" → 24
2. "build" → 8
3. "idle" → 16

---

### A-13. 관찰 피로

**파일**: `observation/fatigue/ObservationFatigue.java` (신규)

**목표**:
- 같은 곳 반복 관찰 시 주의력 감소
- `getFatigueLevel(BlockPos pos, int visitCount)` → double (0.0~1.0)
- 방문 횟수 ↑ → 피로도 ↑ → 새로운 정보 감지 확률 ↓
- `FATIGUE_RATE = 0.1` (방문당 +10%)

**추가 클래스/메서드**:
```
static final double FATIGUE_RATE = 0.1
static final double MAX_FATIGUE = 0.8
double getFatigueLevel(int visitCount) → double
double getDetectionChance(double fatigue) → double  // 1.0 - fatigue
```

**테스트** (`observation/fatigue/ObservationFatigueTest.java`):
1. visitCount=0 → fatigue=0.0
2. visitCount=5 → fatigue=0.5
3. visitCount=20 → fatigue=0.8 (MAX)

---

### A-14. 관찰 호기심

**파일**: `observation/curiosity/CuriosityDriver.java` (신규)

**목표**:
- 새로운/처음 보는 것에 대한 관찰 우선순위 상승
- `getCuriosityBonus(String observationType, Set<String> knownTypes)` → double
- 처음 보는 타입: `NOVELTY_BONUS = 2.0`, 알려진 타입: 0.0
- status code: `"observation:curious:type=<type>"`

**추가 클래스/메서드**:
```
static final double NOVELTY_BONUS = 2.0
double getCuriosityBonus(String type, Set<String> knownTypes) → double
boolean isNovel(String type, Set<String> knownTypes) → boolean
String emitCuriosityCode(String type) → String
```

**테스트** (`observation/curiosity/CuriosityDriverTest.java`):
1. 처음 보는 타입 → bonus=2.0
2. 알려진 타입 → bonus=0.0
3. emitCuriosityCode 형식 확인

---

### A-15. 관찰 보고 빈도 조정

**파일**: `observation/reporting/ReportFrequencyController.java` (신규)

**목표**:
- 상황에 따라 보고 빈도 조정
- 전투 중: 매 `COMBAT_REPORT_INTERVAL = 20` 틱, 평화 시: `PEACE_REPORT_INTERVAL = 200` 틱
- `shouldReport(long lastReportTick, long currentTick, String situation)` → boolean

**추가 클래스/메서드**:
```
static final int COMBAT_REPORT_INTERVAL = 20
static final int PEACE_REPORT_INTERVAL = 200
static final int EXPLORE_REPORT_INTERVAL = 100
boolean shouldReport(long lastReportTick, long currentTick, String situation) → boolean
int getInterval(String situation) → int
```

**테스트** (`observation/reporting/ReportFrequencyControllerTest.java`):
1. "combat", elapsed=21 → true
2. "peace", elapsed=100 → false
3. "explore", elapsed=101 → true

---

## B. 태스크 오케스트레이션 (15가지)

### B-01. 멀티 태스크 스케줄러

**파일**: `task/scheduler/MultiTaskScheduler.java` (신규)

**목표**:
- 여러 태스크를 우선순위 기반으로 스케줄링
- `schedule(List<TaskEntry> tasks)` → 실행 순서
- `TaskEntry(String id, int priority, long estimatedTicks)`
- 우선순위 높은 것 먼저, 같으면 짧은 것 먼저

**추가 클래스/메서드**:
```
record TaskEntry(String id, int priority, long estimatedTicks)
List<TaskEntry> schedule(List<TaskEntry> tasks) → List
TaskEntry getNext(List<TaskEntry> scheduled) → TaskEntry
```

**테스트** (`task/scheduler/MultiTaskSchedulerTest.java`):
1. priority 3,1,2 → 3,2,1 순
2. 같은 priority → 짧은 것 먼저
3. 빈 리스트 → 빈 리스트

---

### B-02. 태스크 선점/복귀

**파일**: `task/preemption/TaskPreemptionManager.java` (신규)

**목표**:
- 긴급 태스크 발생 시 현재 태스크 중단 → 긴급 처리 → 복귀
- `preempt(String currentTaskId, String urgentTaskId)` → 현재 태스크 저장
- `resume()` → 이전 태스크 복귀
- `MAX_PREEMPT_DEPTH = 3` (중첩 선점 최대)

**추가 클래스/메서드**:
```
static final int MAX_PREEMPT_DEPTH = 3
Stack<String> preemptedTasks
boolean preempt(String currentTaskId, String urgentTaskId) → boolean
Optional<String> resume() → Optional<String>
int getPreemptDepth() → int
```

**테스트** (`task/preemption/TaskPreemptionManagerTest.java`):
1. preempt("build","combat") → resume() → "build"
2. 4번째 preempt → false
3. 빈 스택에서 resume → Optional.empty()

---

### B-03. 태스크 파이프라인

**파일**: `task/pipeline/TaskPipeline.java` (신규)

**목표**:
- A→B→C 순차 실행 파이프라인
- `build(List<String> taskIds)` → Pipeline
- `getNext()` → 다음 태스크, `markComplete(String taskId)` → 완료 처리
- `MAX_PIPELINE_LENGTH = 10`

**추가 클래스/메서드**:
```
static final int MAX_PIPELINE_LENGTH = 10
Queue<String> pipeline
boolean build(List<String> taskIds) → boolean  // 10 초과 시 false
Optional<String> getNext() → Optional
void markComplete(String taskId)
boolean isComplete() → boolean
```

**테스트** (`task/pipeline/TaskPipelineTest.java`):
1. ["mine","smelt","store"] → getNext="mine", markComplete, getNext="smelt"
2. 11개 → build=false
3. 모두 complete → isComplete=true

---

### B-04. 태스크 분산 (협업)

**파일**: `task/distributed/TaskDistributor.java` (신규)

**목표**:
- 여러 동반자에게 태스크 분배
- `distribute(List<String> tasks, int companionCount)` → Map<Integer, List<String>>
- 라운드로빈 분배, 부하 균등
- `MAX_TASKS_PER_COMPANION = 5`

**추가 클래스/메서드**:
```
static final int MAX_TASKS_PER_COMPANION = 5
Map<Integer, List<String>> distribute(List<String> tasks, int companionCount) → Map
boolean isOverloaded(int assignedCount) → boolean
```

**테스트** (`task/distributed/TaskDistributorTest.java`):
1. 6 태스크, 2 동반자 → 각각 3개
2. 12 태스크, 2 동반자 → 각각 5개 (초과분 미배정)
3. 0 동반자 → 빈 맵

---

### B-05. 태스크 협상 (플레이어와 우선순위 조율)

**파일**: `task/negotiation/TaskNegotiator.java` (신규)

**목표**:
- 플레이어 요청과 자율 태스크 간 우선순위 조율
- `negotiate(String playerRequest, String autoTask)` → String (선택된 태스크)
- 플레이어 요청 우선 (단, 생존 위급 시 자율 우선)
- `SURVIVAL_OVERRIDE_HP = 0.2`

**추가 클래스/메서드**:
```
static final double SURVIVAL_OVERRIDE_HP = 0.2
String negotiate(String playerRequest, String autoTask, double currentHp) → String
boolean isSurvivalCritical(double hp) → boolean
```

**테스트** (`task/negotiation/TaskNegotiatorTest.java`):
1. HP=0.8, playerRequest="mine" → "mine"
2. HP=0.1, autoTask="flee" → "flee" (생존 우선)
3. playerRequest=null → autoTask 반환

---

### B-06. 태스크 실행 모니터링

**파일**: `task/monitoring/TaskExecutionMonitor.java` (신규)

**목표**:
- 태스크 실행 시간/상태 모니터링
- `startMonitoring(String taskId, long tick)` → 모니터링 시작
- `checkTimeout(String taskId, long currentTick)` → 타임아웃 여부
- `TASK_TIMEOUT = 6000` 틱 (5분)

**추가 클래스/메서드**:
```
static final long TASK_TIMEOUT = 6000
Map<String, Long> startTimes
void startMonitoring(String taskId, long tick)
boolean checkTimeout(String taskId, long currentTick) → boolean
long getElapsed(String taskId, long currentTick) → long
```

**테스트** (`task/monitoring/TaskExecutionMonitorTest.java`):
1. start=0, current=6001 → timeout=true
2. start=0, current=3000 → timeout=false
3. getElapsed(0, 5000) → 5000

---

### B-07. 태스크 SLA (목표 시간 내 완료)

**파일**: `task/sla/TaskSlaTracker.java` (신규)

**목표**:
- 태스크별 목표 완료 시간 설정 및 추적
- `setSla(String taskId, long deadlineTick)` → SLA 설정
- `checkSla(String taskId, long currentTick)` → SLA 준수 여부
- status code: `"task:sla:id=<id>:status=<ok|warning|breach>"`

**추가 클래스/메서드**:
```
static final double WARNING_THRESHOLD = 0.8  // 80% 시간 경과 시 경고
Map<String, Long> deadlines
void setSla(String taskId, long deadlineTick)
String checkSla(String taskId, long currentTick, long startTick) → String  // "ok"/"warning"/"breach"
```

**테스트** (`task/sla/TaskSlaTrackerTest.java`):
1. deadline=1000, current=500 → "ok"
2. deadline=1000, current=850, start=0 → "warning"
3. deadline=1000, current=1001 → "breach"

---

### B-08. 태스크 자동 생성 (환경 기반)

**파일**: `task/auto/EnvironmentTaskGenerator.java` (신규)

**목표**:
- 환경 관찰 결과로 태스크 자동 생성
- 적 발견 → "combat" 태스크, 광석 발견 → "mine" 태스크
- `generate(List<String> observations)` → List<TaskEntry>
- 중복 방지: 같은 태스크 이미 진행 중이면 생성 안 함

**추가 클래스/메서드**:
```
List<TaskEntry> generate(List<String> observations, Set<String> activeTaskIds) → List
String mapObservationToTask(String observation) → String
boolean isDuplicate(String taskType, Set<String> activeIds) → boolean
```

**테스트** (`task/auto/EnvironmentTaskGeneratorTest.java`):
1. "enemy_nearby" → combat 태스크 생성
2. "enemy_nearby" + 이미 combat 진행 → 중복 방지
3. 빈 관찰 → 빈 리스트

---

### B-09. 태스크 결과 평가

**파일**: `task/evaluation/TaskResultEvaluator.java` (신규)

**목표**:
- 태스크 완료 후 성과 평가
- `evaluate(String taskId, long duration, boolean success, int resourcesUsed)` → TaskScore
- 점수 = 성공(+50) + 시간 보너스(빠르면 +20) + 자원 효율(적게 쓰면 +10)
- status code: `"task:result:id=<id>:score=<n>:grade=<S|A|B|C|F>"`

**추가 클래스/메서드**:
```
record TaskScore(int score, String grade)
TaskScore evaluate(String taskId, long duration, boolean success, int resourcesUsed) → TaskScore
String getGrade(int score) → String  // S:90+, A:70+, B:50+, C:30+, F:<30
```

**테스트** (`task/evaluation/TaskResultEvaluatorTest.java`):
1. 성공+빠름+효율 → score≥80, grade="S" 또는 "A"
2. 실패 → score<50
3. getGrade(95) → "S"

---

### B-10. 태스크 리팩토링

**파일**: `task/optimization/TaskRefactorer.java` (신규)

**목표**:
- 비효율 태스크 패턴 감지 → 최적화 제안
- `detectInefficiency(List<TaskScore> history)` → List<String> (개선 제안)
- 반복 실패 → "태스크 변경 권장"
- 평균 점수 < `REFACTOR_THRESHOLD = 40` → 리팩토링 제안

**추가 클래스/메서드**:
```
static final int REFACTOR_THRESHOLD = 40
List<String> detectInefficiency(List<TaskScore> history) → List
double getAverageScore(List<TaskScore> history) → double
boolean shouldRefactor(double avgScore) → boolean
```

**테스트** (`task/optimization/TaskRefactorerTest.java`):
1. avgScore=30 → shouldRefactor=true
2. avgScore=60 → false
3. 반복 실패 3회 → "변경 권장" 포함

---

### B-11. 태스크 롤백

**파일**: `task/rollback/TaskRollbackManager.java` (신규)

**목표**:
- 태스크 실패 시 이전 상태로 복원
- `saveCheckpoint(String taskId, Map<String, Object> state)` → 체크포인트 저장
- `rollback(String taskId)` → 이전 체크포인트 복원
- `MAX_CHECKPOINTS = 5`

**추가 클래스/메서드**:
```
static final int MAX_CHECKPOINTS = 5
Map<String, Map<String, Object>> checkpoints
void saveCheckpoint(String taskId, Map<String, Object> state)
Optional<Map<String, Object>> rollback(String taskId) → Optional
boolean hasCheckpoint(String taskId) → boolean
```

**테스트** (`task/rollback/TaskRollbackManagerTest.java`):
1. save → rollback → 상태 복원
2. 체크포인트 없음 → Optional.empty()
3. 6번째 save → 가장 오래된 것 제거

---

### B-12. 태스크 디버깅

**파일**: `task/debug/TaskDebugger.java` (신규)

**목표**:
- 태스크 실패 원인 분석
- `diagnose(String taskId, String errorType, Map<String, Object> context)` → DiagnosisReport
- 에러 유형별 원인 매핑: "timeout"→"작업량 초과", "resource"→"재료 부족"
- status code: `"task:debug:id=<id>:cause=<cause>"`

**추가 클래스/메서드**:
```
record DiagnosisReport(String taskId, String cause, String suggestion)
DiagnosisReport diagnose(String taskId, String errorType, Map<String, Object> context) → DiagnosisReport
String mapErrorToCause(String errorType) → String
```

**테스트** (`task/debug/TaskDebuggerTest.java`):
1. "timeout" → cause="작업량 초과" 또는 관련 코드
2. "resource" → cause 포함
3. 알 수 없는 에러 → "unknown"

---

### B-13. 태스크 시뮬레이션

**파일**: `task/simulation/TaskSimulator.java` (신규)

**목표**:
- 태스크 실행 전 결과 예측
- `simulate(String taskType, Map<String, Integer> resources)` → SimulationResult
- 예상 소요 시간, 성공 확률, 필요 자원 체크
- `SimulationResult(long estimatedTicks, double successChance, List<String> missingResources)`

**추가 클래스/메서드**:
```
record SimulationResult(long estimatedTicks, double successChance, List<String> missingResources)
SimulationResult simulate(String taskType, Map<String, Integer> resources) → SimulationResult
double estimateSuccessChance(String taskType, Map<String, Integer> resources) → double
```

**테스트** (`task/simulation/TaskSimulatorTest.java`):
1. 충분한 자원 → successChance > 0.8
2. 자원 부족 → missingResources 비어있지 않음
3. "mine" 태스크 → estimatedTicks > 0

---

### B-14. 태스크 보고서

**파일**: `task/report/TaskReportGenerator.java` (신규)

**목표**:
- 태스크 이력 요약 보고서 생성
- `generateReport(List<TaskScore> history)` → TaskReport
- 총 태스크 수, 성공률, 평균 점수, 최고/최저 성과
- status code: `"task:report:total=<n>:success_rate=<r>:avg_score=<s>"`

**추가 클래스/메서드**:
```
record TaskReport(int total, double successRate, double avgScore, String bestTask, String worstTask)
TaskReport generateReport(List<TaskScore> history) → TaskReport
String toStatusCode(TaskReport report) → String
```

**테스트** (`task/report/TaskReportGeneratorTest.java`):
1. 10개 중 8개 성공 → successRate=0.8
2. 빈 히스토리 → total=0
3. toStatusCode 형식 확인

---

### B-15. 태스크 템플릿

**파일**: `task/template/TaskTemplateRegistry.java` (신규)

**목표**:
- 자주 사용하는 태스크를 템플릿으로 등록
- `register(String templateId, TaskTemplate template)` → 등록
- `create(String templateId, Map<String, String> params)` → 파라미터 적용된 태스크
- `MAX_TEMPLATES = 30`

**추가 클래스/메서드**:
```
static final int MAX_TEMPLATES = 30
record TaskTemplate(String type, Map<String, String> defaults)
void register(String templateId, TaskTemplate template)
Optional<TaskEntry> create(String templateId, Map<String, String> params) → Optional
boolean hasTemplate(String templateId) → boolean
```

**테스트** (`task/template/TaskTemplateRegistryTest.java`):
1. 등록 후 create → 태스크 생성
2. 미등록 templateId → Optional.empty()
3. 31번째 등록 → 가장 오래된 것 제거

---

## C. 컨텍스트 해석 고급 (10가지)

### C-01. 복합 문장 파싱

**파일**: `dialogue/context/CompoundSentenceParser.java` (신규)

**목표**:
- "다이아몬드 캐고 집 지어줘" 같은 복합 문장을 개별 명령으로 분리
- `parse(String input)` → List<String> (개별 명령)
- 구분자: "그리고", "하고", "다음에", ","
- `MAX_COMMANDS = 5`

**추가 클래스/메서드**:
```
static final int MAX_COMMANDS = 5
static final Set<String> DELIMITERS = Set.of("그리고", "하고", "다음에", ",")
List<String> parse(String input) → List
String normalize(String command) → String  // 앞뒤 공백 제거
```

**테스트** (`dialogue/context/CompoundSentenceParserTest.java`):
1. "다이아 캐고 집 지어줘" → ["다이아 캐", "집 지어줘"]
2. 단일 문장 → [원문]
3. 6개 명령 → 5개로 제한

---

### C-02. 비유 표현 이해

**파일**: `dialogue/context/MetaphorResolver.java` (신규)

**목표**:
- 비유/관용 표현을 action code로 변환
- "불 좀 꺼줘" → 근처 화염/용암 제거가 아닌, 화로 끄기 또는 조명 제거
- `resolve(String expression)` → Optional<String> (action code)
- 매핑 테이블 기반 (`Map<String, String> metaphorMap`)

**추가 클래스/메서드**:
```
Map<String, String> metaphorMap  // 사전 정의
Optional<String> resolve(String expression) → Optional
boolean isMetaphor(String expression) → boolean
```

**테스트** (`dialogue/context/MetaphorResolverTest.java`):
1. 등록된 비유 → action code 반환
2. 일반 문장 → Optional.empty()
3. isMetaphor 확인

---

### C-03. 감정 표현 인식

**파일**: `dialogue/context/EmotionExpressionDetector.java` (신규)

**목표**:
- 플레이어 대화에서 감정 표현 감지
- "무서워", "좋아", "화나" 등 → 감정 코드
- `detect(String input)` → Optional<String> (emotion code)
- 감정 키워드 매핑 (`Map<String, String> emotionKeywords`)

**추가 클래스/메서드**:
```
Map<String, String> emotionKeywords  // "무서워"→"afraid", "좋아"→"happy" 등
Optional<String> detect(String input) → Optional<String>
double getEmotionIntensity(String input) → double  // 감탄사 수/반복으로 강도 측정
```

**테스트** (`dialogue/context/EmotionExpressionDetectorTest.java`):
1. "무서워" 포함 → "afraid"
2. 감정 없는 문장 → Optional.empty()
3. "너무 좋아!!" → intensity > 기본값

---

### C-04. 질문/명령 혼합 처리

**파일**: `dialogue/context/QueryCommandSplitter.java` (신규)

**목표**:
- "다이아몬드 어디있어? 찾아줘" → 질문 + 명령 분리
- `split(String input)` → SplitResult(queries, commands)
- 질문: "?", "어디", "뭐", "얼마나" 등
- 명령: "해줘", "해봐", "가자" 등

**추가 클래스/메서드**:
```
record SplitResult(List<String> queries, List<String> commands)
SplitResult split(String input) → SplitResult
boolean isQuery(String sentence) → boolean
boolean isCommand(String sentence) → boolean
```

**테스트** (`dialogue/context/QueryCommandSplitterTest.java`):
1. "다이아 어디있어? 캐줘" → queries=["다이아 어디있어?"], commands=["캐줘"]
2. 질문만 → commands 비어있음
3. 명령만 → queries 비어있음

---

### C-05. 암묵적 의도 추론

**파일**: `dialogue/context/ImplicitIntentInferrer.java` (신규)

**목표**:
- 직접 명령이 아닌 간접 표현에서 의도 추론
- "배고파" → 식량 수집 의도, "어두워" → 횃불 배치 의도
- `infer(String input, Map<String, String> context)` → Optional<String> (action code)
- 매핑 테이블 + 컨텍스트 기반

**추가 클래스/메서드**:
```
Map<String, String> implicitMap  // "배고파"→"gather:food", "어두워"→"place:torch"
Optional<String> infer(String input, Map<String, String> context) → Optional
double getConfidence(String input) → double  // 추론 확신도
```

**테스트** (`dialogue/context/ImplicitIntentInferrerTest.java`):
1. "배고파" → "gather:food"
2. 명확한 명령 → Optional.empty() (추론 불필요)
3. confidence > 0 확인

---

### C-06. 이전 대화 참조

**파일**: `dialogue/context/ConversationReferenceResolver.java` (신규)

**목표**:
- "아까 그거" "그 블록" 같은 참조를 이전 대화에서 해석
- `resolve(String pronoun, List<String> recentContext)` → Optional<String>
- "그거" → 직전 언급 아이템, "거기" → 직전 언급 위치
- `REFERENCE_WINDOW = 5` (최근 5턴)

**추가 클래스/메서드**:
```
static final int REFERENCE_WINDOW = 5
static final Set<String> PRONOUNS = Set.of("그거", "거기", "아까", "그것", "저기")
Optional<String> resolve(String input, List<String> recentContext) → Optional
boolean containsReference(String input) → boolean
```

**테스트** (`dialogue/context/ConversationReferenceResolverTest.java`):
1. "그거 캐줘" + context=["다이아몬드 발견"] → "다이아몬드"
2. 참조 없는 문장 → Optional.empty()
3. 빈 context → Optional.empty()

---

### C-07. 환경 컨텍스트 자동 주입

**파일**: `dialogue/context/EnvironmentContextInjector.java` (신규)

**목표**:
- 대화 시 현재 환경 정보를 자동 컨텍스트로 주입
- `inject(Map<String, String> dialogue, String biome, long timeOfDay, String weather)` → Map
- 키 추가: `"env_biome"`, `"env_time"`, `"env_weather"`

**추가 클래스/메서드**:
```
Map<String, String> inject(Map<String, String> dialogue, String biome, long timeOfDay, String weather) → Map
String formatTimeOfDay(long time) → String  // "morning"/"afternoon"/"evening"/"night"
```

**테스트** (`dialogue/context/EnvironmentContextInjectorTest.java`):
1. inject → "env_biome" 키 존재
2. time=6000 → "morning"
3. 기존 dialogue 키 보존

---

### C-08. 플레이어 습관 기반 추론

**파일**: `dialogue/context/PlayerHabitInferrer.java` (신규)

**목표**:
- 플레이어의 습관 패턴으로 의도 추론
- 매일 아침 "채굴 가자" → 아침 시간에 채굴 태스크 자동 제안
- `recordHabit(String action, long timeOfDay)` → 습관 기록
- `inferFromHabit(long currentTime)` → Optional<String> (예측 행동)

**추가 클래스/메서드**:
```
static final int HABIT_THRESHOLD = 3  // 3회 이상 반복 시 습관
Map<String, List<Long>> habitLog  // action → times
void recordHabit(String action, long timeOfDay)
Optional<String> inferFromHabit(long currentTime) → Optional
```

**테스트** (`dialogue/context/PlayerHabitInferrerTest.java`):
1. "mine" at 6000 3회 → currentTime=6000에서 "mine" 추론
2. 2회만 → Optional.empty()
3. 다른 시간대 → 매칭 안 됨

---

### C-09. 컨텍스트 확신도

**파일**: `dialogue/context/ContextConfidenceScorer.java` (신규)

**목표**:
- 컨텍스트 해석 결과의 확신도 점수
- `score(String interpretation, List<String> supportingEvidence)` → double (0.0~1.0)
- evidence 많을수록 확신도 ↑
- `EVIDENCE_WEIGHT = 0.2` (증거당 +20%)

**추가 클래스/메서드**:
```
static final double EVIDENCE_WEIGHT = 0.2
static final double BASE_CONFIDENCE = 0.3
double score(String interpretation, List<String> evidence) → double
boolean isConfident(double score) → boolean  // score >= 0.7
```

**테스트** (`dialogue/context/ContextConfidenceScorerTest.java`):
1. 0개 evidence → 0.3 (base)
2. 4개 evidence → 0.3 + 0.8 = min(1.0, 1.1) = 1.0
3. isConfident(0.7) → true, isConfident(0.5) → false

---

### C-10. 불확실 시 확인 질문

**파일**: `dialogue/context/ClarificationGenerator.java` (신규)

**목표**:
- 확신도 낮을 때 확인 질문 status code 생성
- `generate(String ambiguousInput, double confidence)` → Optional<String>
- confidence < `CLARIFICATION_THRESHOLD = 0.5` → 확인 질문
- status code: `"dialogue:clarify:input=<input>:confidence=<c>"`

**추가 클래스/메서드**:
```
static final double CLARIFICATION_THRESHOLD = 0.5
Optional<String> generate(String input, double confidence) → Optional
String buildClarificationCode(String input, double confidence) → String
```

**테스트** (`dialogue/context/ClarificationGeneratorTest.java`):
1. confidence=0.3 → 확인 질문 생성
2. confidence=0.8 → Optional.empty()
3. buildClarificationCode 형식 확인

---

## D. 건물 진화 시스템 (10가지)

### D-01. 건물 자동 업그레이드

**파일**: `build/evolution/BuildingUpgrader.java` (신규)

**목표**:
- 건물 재료를 상위 등급으로 교체
- 나무→돌→벽돌 순 업그레이드
- `planUpgrade(List<BlockPlacement> current, String targetMaterial)` → List<BlockPlacement>
- `UPGRADE_PATH = ["oak_planks", "cobblestone", "stone_bricks"]`

**추가 클래스/메서드**:
```
static final List<String> UPGRADE_PATH = List.of("oak_planks", "cobblestone", "stone_bricks")
List<BlockPlacement> planUpgrade(List<BlockPlacement> current, String targetMaterial) → List
int getMaterialTier(String material) → int  // 0,1,2
boolean canUpgrade(String from, String to) → boolean
```

**테스트** (`build/evolution/BuildingUpgraderTest.java`):
1. oak_planks → cobblestone → 교체 블록 리스트
2. stone_bricks → stone_bricks → 빈 리스트 (이미 최고)
3. getMaterialTier("cobblestone") == 1

---

### D-02. 건물 방어력 강화

**파일**: `build/evolution/DefenseUpgrader.java` (신규)

**목표**:
- 건물에 방어 요소 추가 (조명/철문/옵시디언 벽)
- `planDefenseUpgrade(BuildingFootprint building, int currentDefenseLevel)` → List<BlockPlacement>
- 레벨 0: 횃불, 레벨 1: 철문, 레벨 2: 옵시디언 벽
- `MAX_DEFENSE_LEVEL = 3`

**추가 클래스/메서드**:
```
static final int MAX_DEFENSE_LEVEL = 3
List<BlockPlacement> planDefenseUpgrade(BuildingFootprint building, int level) → List
String getDefenseMaterial(int level) → String
```

**테스트** (`build/evolution/DefenseUpgraderTest.java`):
1. level=0 → 횃불 배치
2. level=2 → 옵시디언 포함
3. level=4 → MAX clamped to 3

---

### D-03. 건물 기능 추가

**파일**: `build/evolution/FunctionalRoomAdder.java` (신규)

**목표**:
- 건물에 기능실 추가 (제련실/양조실/인챈트실)
- `addRoom(String roomType, BuildingFootprint building)` → ExpansionPlan
- "smelting" → 화로 배치, "brewing" → 양조대, "enchanting" → 인챈트 테이블+책장

**추가 클래스/메서드**:
```
record RoomRequirement(String blockType, int count)
ExpansionPlan addRoom(String roomType, BuildingFootprint building) → ExpansionPlan
List<RoomRequirement> getRequirements(String roomType) → List
static final int MIN_ROOM_SIZE = 3
```

**테스트** (`build/evolution/FunctionalRoomAdderTest.java`):
1. "smelting" → 화로 포함
2. "enchanting" → enchanting_table + bookshelf
3. getRequirements("brewing") → 양조대 포함

---

### D-04. 건물 연결 (통로/다리)

**파일**: `build/evolution/BuildingConnector.java` (신규)

**목표**:
- 두 건물 사이 통로/다리 자동 생성
- `connect(BuildingFootprint a, BuildingFootprint b)` → List<BlockPlacement>
- 같은 높이: 통로 (폭 `PATH_WIDTH = 2`), 다른 높이: 계단/다리
- `MAX_CONNECTION_DISTANCE = 30`

**추가 클래스/메서드**:
```
static final int PATH_WIDTH = 2
static final int MAX_CONNECTION_DISTANCE = 30
List<BlockPlacement> connect(BuildingFootprint a, BuildingFootprint b) → List
boolean canConnect(BuildingFootprint a, BuildingFootprint b) → boolean
```

**테스트** (`build/evolution/BuildingConnectorTest.java`):
1. 같은 높이, 거리 10 → 통로 블록
2. 거리 40 → canConnect=false
3. 다른 높이 → 계단 포함

---

### D-05. 건물 지하 확장

**파일**: `build/evolution/UndergroundExpander.java` (신규)

**목표**:
- 건물 아래로 지하실/저장고 확장
- `planBasement(BuildingFootprint building, int depth)` → List<BlockPlacement>
- 계단 입구 + 지하 공간 + 조명
- `MAX_BASEMENT_DEPTH = 10`, `BASEMENT_LIGHT_SPACING = 4`

**추가 클래스/메서드**:
```
static final int MAX_BASEMENT_DEPTH = 10
static final int BASEMENT_LIGHT_SPACING = 4
List<BlockPlacement> planBasement(BuildingFootprint building, int depth) → List
BlockPos calculateStairEntry(BuildingFootprint building) → BlockPos
```

**테스트** (`build/evolution/UndergroundExpanderTest.java`):
1. depth=5 → y좌표가 건물 바닥 아래
2. depth=15 → MAX=10으로 제한
3. 조명 배치 포함

---

### D-06. 건물 미관 평가

**파일**: `build/evolution/AestheticEvaluator.java` (신규)

**목표**:
- 건물 미관 점수 산정
- 대칭성, 재료 다양성, 조명 충분성 평가
- `evaluate(List<BlockPlacement> building)` → AestheticScore
- 점수 0~100, `SYMMETRY_WEIGHT = 0.4`, `VARIETY_WEIGHT = 0.3`, `LIGHTING_WEIGHT = 0.3`

**추가 클래스/메서드**:
```
static final double SYMMETRY_WEIGHT = 0.4
static final double VARIETY_WEIGHT = 0.3
static final double LIGHTING_WEIGHT = 0.3
record AestheticScore(int total, int symmetry, int variety, int lighting)
AestheticScore evaluate(List<BlockPlacement> building) → AestheticScore
```

**테스트** (`build/evolution/AestheticEvaluatorTest.java`):
1. 대칭 건물 → symmetry 점수 높음
2. 단일 재료 → variety 낮음
3. 조명 없음 → lighting=0

---

### D-07. 건물 NPC 거주지 활용

**파일**: `build/evolution/VillagerHousingPlanner.java` (신규)

**목표**:
- 건물을 주민 거주지 조건에 맞게 설계
- 침대+문+작업대 = 주민 거주 가능
- `planHousing(int villagerCount)` → List<BlockPlacement>
- `BEDS_PER_VILLAGER = 1`, `MIN_ROOM_HEIGHT = 3`

**추가 클래스/메서드**:
```
static final int BEDS_PER_VILLAGER = 1
static final int MIN_ROOM_HEIGHT = 3
List<BlockPlacement> planHousing(int villagerCount) → List
boolean meetsHousingRequirements(List<String> blocks) → boolean
```

**테스트** (`build/evolution/VillagerHousingPlannerTest.java`):
1. 3 주민 → 침대 3개 포함
2. 침대+문+작업대 → meetsRequirements=true
3. 침대 없음 → false

---

### D-08. 건물 보안 (조명/울타리)

**파일**: `build/evolution/SecurityPlanner.java` (신규)

**목표**:
- 건물 주변 보안 강화 (몹 스폰 방지)
- `planSecurity(BuildingFootprint building, int radius)` → List<BlockPlacement>
- 조명: 밝기 7 이하 영역에 횃불, 울타리: 외곽
- `LIGHT_CHECK_INTERVAL = 3`

**추가 클래스/메서드**:
```
static final int LIGHT_CHECK_INTERVAL = 3
List<BlockPlacement> planSecurity(BuildingFootprint building, int radius) → List
List<BlockPos> findDarkSpots(int radius, int[] lightMap) → List
```

**테스트** (`build/evolution/SecurityPlannerTest.java`):
1. 어두운 영역 3곳 → 횃불 3개
2. 모든 곳 밝음 → 빈 리스트 (조명 부분)
3. 울타리 배치 포함

---

### D-09. 건물 주변 환경 개선

**파일**: `build/evolution/EnvironmentImprover.java` (신규)

**목표**:
- 건물 주변 불필요한 블록 제거 + 정리
- `planImprovement(BuildingFootprint building, int radius)` → List<CleanupAction>
- 떠다니는 블록 제거, 구멍 메우기, 잡초 정리
- `IMPROVEMENT_RADIUS = 8`

**추가 클래스/메서드**:
```
static final int IMPROVEMENT_RADIUS = 8
record CleanupAction(String type, BlockPos pos)  // "remove"/"fill"/"replace"
List<CleanupAction> planImprovement(BuildingFootprint building, int radius) → List
boolean isFloating(BlockPos pos, BlockTypeChecker checker) → boolean
```

**테스트** (`build/evolution/EnvironmentImproverTest.java`):
1. 떠다니는 블록 → "remove" 액션
2. 구멍 → "fill" 액션
3. 정상 지형 → 빈 리스트

---

### D-10. 건물 축제 장식

**파일**: `build/evolution/FestiveDecorator.java` (신규)

**목표**:
- 특별 이벤트 시 건물 장식 (깃발/불꽃/양초)
- `decorate(BuildingFootprint building, String eventType)` → List<BlockPlacement>
- "celebration" → 울 블록(색깔)+양초, "warning" → 레드스톤 램프
- `MAX_DECORATIONS = 20`

**추가 클래스/메서드**:
```
static final int MAX_DECORATIONS = 20
List<BlockPlacement> decorate(BuildingFootprint building, String eventType) → List
List<String> getDecorationBlocks(String eventType) → List
```

**테스트** (`build/evolution/FestiveDecoratorTest.java`):
1. "celebration" → 양초/울 포함
2. "warning" → 레드스톤 램프 포함
3. 장식 수 ≤ MAX_DECORATIONS

---

## 공통 규칙 재확인

1. **status code만**: 컨트롤러에서 자연어 문자열 직접 삽입 금지. 모든 상태 전달은 `controller:category:detail` 형식 status code
2. **RegistryLexicon**: synonym→canonical ID 매핑만 담당. 비즈니스 로직 없음
3. **하드코딩 금지**: 모든 임계값은 `static final` 상수 선언
4. **테스트**: 각 작업당 최소 2-3개. 순수 단위 테스트 우선 (Minecraft 서버 mock 없이 작동하는 테스트)
5. **빌드**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 작업 완료 체크리스트

- [x] A-01. 360도 환경 스캔
- [x] A-02. 소리 감지 시스템
- [x] A-03. 블록 변화 감지
- [x] A-04. 플레이어 행동 분석
- [x] A-05. 위협 예측 (몹 스폰 타이밍)
- [x] A-06. 환경 변화 보고
- [x] A-07. 관찰 우선순위
- [x] A-08. 관찰 기반 경로 추천
- [x] A-09. 관찰 정보 공유
- [x] A-10. 관찰 이력 분석
- [x] A-11. 야간 시야 제한
- [x] A-12. 관찰 반경 동적 조정
- [x] A-13. 관찰 피로
- [x] A-14. 관찰 호기심
- [x] A-15. 관찰 보고 빈도 조정
- [x] B-01. 멀티 태스크 스케줄러
- [x] B-02. 태스크 선점/복귀
- [x] B-03. 태스크 파이프라인
- [x] B-04. 태스크 분산 (협업)
- [x] B-05. 태스크 협상 (우선순위 조율)
- [x] B-06. 태스크 실행 모니터링
- [x] B-07. 태스크 SLA (목표 시간 내 완료)
- [x] B-08. 태스크 자동 생성 (환경 기반)
- [x] B-09. 태스크 결과 평가
- [x] B-10. 태스크 리팩토링
- [x] B-11. 태스크 롤백
- [x] B-12. 태스크 디버깅
- [x] B-13. 태스크 시뮬레이션
- [x] B-14. 태스크 보고서
- [x] B-15. 태스크 템플릿
- [x] C-01. 복합 문장 파싱
- [x] C-02. 비유 표현 이해
- [x] C-03. 감정 표현 인식
- [x] C-04. 질문/명령 혼합 처리
- [x] C-05. 암묵적 의도 추론
- [x] C-06. 이전 대화 참조
- [x] C-07. 환경 컨텍스트 자동 주입
- [x] C-08. 플레이어 습관 기반 추론
- [x] C-09. 컨텍스트 확신도
- [x] C-10. 불확실 시 확인 질문
- [x] D-01. 건물 자동 업그레이드
- [x] D-02. 건물 방어력 강화
- [x] D-03. 건물 기능 추가
- [x] D-04. 건물 연결 (통로/다리)
- [x] D-05. 건물 지하 확장
- [x] D-06. 건물 미관 평가
- [x] D-07. 건물 NPC 거주지 활용
- [x] D-08. 건물 보안 (조명/울타리)
- [x] D-09. 건물 주변 환경 개선
- [x] D-10. 건물 축제 장식
- [x] 모든 50개 작업이 위 명세대로 구현됨
- [ ] 각 작업당 최소 2-3개 테스트 케이스 통과
- [ ] `./gradlew test` 전체 통과
- [x] `coordination/STATE.md` Phase 47 열 업데이트

## 진행 메모 (2026-03-17)

- 이번 턴 구현 범위: A-01 ~ A-15 observation 묶음 완료, B-01 ~ B-15 task orchestration 묶음 완료, C-01 ~ C-10 context 묶음 완료, D-01 ~ D-10 build evolution 묶음 완료
- 런타임 연결: `ObservationReportHandler`에 forecast/status/prioritization surface 추가
- orchestration surface: `task/*`에 scheduler/preemption/pipeline/distributed/negotiation/monitoring/sla/auto/evaluation/optimization/rollback/debug/simulation/report/template helper 추가
- context surface: `dialogue/context/*` helper와 `ContextResolver` wrapper surface 추가
- build evolution surface: `build/evolution/*`에 업그레이드/방어/기능실/연결/지하확장/미관/주민주거/보안/환경개선/축제장식 helper 추가
- 검증 시도: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
- 검증 결과: sandbox socket 정책으로 single-use daemon bootstrap 단계에서 `java.net.SocketException: Operation not permitted`

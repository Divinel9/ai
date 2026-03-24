# TASK_CODEX3_PHASE43 — 대형 지시서 (50개 작업)

> **소유권**: `build/BuildController`, `observation/*`, `task/CompanionTask*`, `dialogue/ContextResolver`
> **금지**: 자연어 문자열 직접 삽입 금지(status code만), NLU 황금 테스트셋 추가 없음, 절대 하드코딩 금지
> **빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
> **절대 하드코딩 금지** — 임계값/상수는 `static final` 상수로 선언
> **각 기능은 테스트 코드로 검증** (최소 2-3개 테스트 케이스)

---

## 최종 목표

이 모드의 AI 동반자가 마치 사람이 플레이하는 것처럼 보이도록:
- **장기 계획**: 즉흥적이 아닌 목표 지향적 행동 (에메랄드 100개 목표 → 하위 태스크 자동 생성)
- **학습 능력**: 실패를 기억하고 전략을 바꿈 (같은 실수 반복 안 함)
- **건축 미학**: 단순 상자 집이 아닌 점점 나아지는 건물 품질
- **태스크 지능**: 복잡한 작업을 쪼개고, 우선순위 조정하고, 인터럽트 처리

---

## A. 장기 목표 시스템 (15가지)

### A-01. LongTermGoal 레코드 정의

**파일**: `task/goal/LongTermGoal.java` (신규)

**목표**:
- `LongTermGoal` record 정의: goalId(String), description(String), targetMetric(String), targetValue(int), currentValue(int), createdTick(long)
- `progress()` 메서드: currentValue / targetValue 비율 (0.0 ~ 1.0)
- `isComplete()` 메서드: currentValue >= targetValue
- `withCurrentValue(int newValue)` 메서드: 불변 업데이트

**추가 필드/메서드**:
```
record LongTermGoal(String goalId, String description, String targetMetric,
                    int targetValue, int currentValue, long createdTick)
double progress()
boolean isComplete()
LongTermGoal withCurrentValue(int newValue)
```

**테스트** (`task/goal/LongTermGoalTest.java`):
1. progress() = 0.45 (currentValue=45, targetValue=100)
2. isComplete() = true (currentValue=100, targetValue=100)
3. withCurrentValue(50) → 새 인스턴스, 원본 불변 확인

---

### A-02. GoalTracker 클래스 — 동시 목표 관리

**파일**: `task/goal/GoalTracker.java` (신규)

**목표**:
- 최대 `MAX_CONCURRENT_GOALS` (기본 3) 개 동시 목표 관리
- `addGoal(LongTermGoal)` → 최대 초과 시 false 반환
- `removeGoal(String goalId)` → 목표 제거
- `getActiveGoals()` → 현재 활성 목표 리스트 (불변)
- `getGoal(String goalId)` → Optional<LongTermGoal>

**추가 필드/메서드**:
```
static final int MAX_CONCURRENT_GOALS = 3
private final List<LongTermGoal> activeGoals
boolean addGoal(LongTermGoal goal)
boolean removeGoal(String goalId)
List<LongTermGoal> getActiveGoals()
Optional<LongTermGoal> getGoal(String goalId)
```

**테스트** (`task/goal/GoalTrackerTest.java`):
1. 3개 목표 추가 성공, 4번째 false
2. removeGoal 후 다시 추가 가능
3. getGoal 존재/비존재 확인

---

### A-03. 목표 진행률 추적

**파일**: `task/goal/GoalTracker.java` (수정)

**목표**:
- `updateProgress(String goalId, int newValue)` 메서드
- 진행률 변경 시 status code 반환: `"goal:progress:<goalId>:current=<value>"`
- 완료 시 `"goal:complete:<goalId>"` status code

**추가 필드/메서드**:
```
String updateProgress(String goalId, int newValue)
```

**테스트** (`task/goal/GoalProgressTest.java`):
1. updateProgress("emerald_100", 45) → "goal:progress:emerald_100:current=45"
2. updateProgress("emerald_100", 100) → "goal:complete:emerald_100"
3. updateProgress("nonexistent", 10) → null

---

### A-04. 목표 완료 시 보상

**파일**: `task/goal/GoalTracker.java` (수정)

**목표**:
- 목표 완료 시 RelationshipState의 cooperation 점수 +`GOAL_COMPLETE_REWARD` (기본 3) 증가
- 완료된 목표는 activeGoals에서 제거
- 완료 이벤트 status code: `"goal:reward:cooperation:+3"`

**추가 필드/메서드**:
```
static final int GOAL_COMPLETE_REWARD = 3
void onGoalComplete(String goalId, RelationshipState relationship)
```

**테스트** (`task/goal/GoalRewardTest.java`):
1. 목표 완료 → cooperation +3 확인
2. 완료 후 activeGoals에서 제거 확인
3. 보상 status code 형식 확인

---

### A-05. 목표 실패 시 대안 자동 생성

**파일**: `task/goal/GoalTracker.java` (수정)

**목표**:
- `failGoal(String goalId, String reason)` 메서드
- 실패 시 대안 목표 자동 생성 (targetValue를 `FALLBACK_RATIO` (기본 0.5) 배로 축소)
- status code: `"goal:failed:<goalId>:alternative:<newGoalId>"`

**추가 필드/메서드**:
```
static final double FALLBACK_RATIO = 0.5D
String failGoal(String goalId, String reason)
LongTermGoal createFallbackGoal(LongTermGoal original)
```

**테스트** (`task/goal/GoalFallbackTest.java`):
1. 목표(100) 실패 → 대안 목표(50) 자동 생성
2. 대안 목표가 activeGoals에 추가됨
3. 원본 목표는 제거됨

---

### A-06. 플레이어 명령으로 목표 설정

**파일**: `dialogue/ContextResolver.java` (수정), `task/goal/GoalTracker.java` (수정)

**목표**:
- ContextResolver에서 목표 관련 인텐트 감지 시 GoalTracker에 목표 추가
- 인텐트 status code: `"intent:set_goal"` → GoalTracker.addGoal() 호출
- 목표 설정 성공: `"goal:created:<goalId>"`, 실패(슬롯 부족): `"goal:slots_full"`

**추가 필드/메서드**:
```
GoalTracker.createGoalFromIntent(String metric, int targetValue) → LongTermGoal
```

**테스트** (`task/goal/GoalFromCommandTest.java`):
1. 목표 설정 요청 → goal 생성 확인
2. 슬롯 가득 찼을 때 → "goal:slots_full"
3. 생성된 목표 ID 형식 확인

---

### A-07. 자동 목표 생성

**파일**: `task/goal/AutoGoalGenerator.java` (신규)

**목표**:
- 상황 기반 자동 목표 생성 (집 없으면 → "집 짓기", 도구 없으면 → "도구 제작")
- `evaluateAndGenerate(CompanionEntity companion)` 매 `AUTO_GOAL_CHECK_INTERVAL` (기본 6000틱) 마다 호출
- 이미 같은 metric 목표가 있으면 중복 생성 방지

**추가 필드/메서드**:
```
static final int AUTO_GOAL_CHECK_INTERVAL = 6000
Optional<LongTermGoal> evaluateAndGenerate(CompanionEntity companion)
boolean hasShelter(CompanionEntity companion)
boolean hasBasicTools(CompanionEntity companion)
```

**테스트** (`task/goal/AutoGoalGeneratorTest.java`):
1. 집 없음 → "shelter" 목표 생성
2. 이미 "shelter" 목표 있음 → 생성 안 함
3. 기본 도구 없음 → "basic_tools" 목표 생성

---

### A-08. 목표 우선순위

**파일**: `task/goal/GoalPriority.java` (신규)

**목표**:
- 우선순위 enum: SURVIVAL(0) > RESOURCE(1) > BUILDING(2) > EXPLORATION(3)
- GoalTracker가 activeGoals를 우선순위 순으로 정렬
- `getHighestPriorityGoal()` → 현재 가장 중요한 목표 반환

**추가 필드/메서드**:
```
enum GoalPriority { SURVIVAL(0), RESOURCE(1), BUILDING(2), EXPLORATION(3) }
LongTermGoal에 priority 필드 추가
GoalTracker.getHighestPriorityGoal() → Optional<LongTermGoal>
```

**테스트** (`task/goal/GoalPriorityTest.java`):
1. SURVIVAL 목표가 BUILDING보다 먼저 반환
2. 같은 우선순위 → createdTick 빠른 순
3. 빈 목표 리스트 → Optional.empty()

---

### A-09. 목표 간 의존성

**파일**: `task/goal/GoalDependency.java` (신규)

**목표**:
- 목표 간 의존성 정의 (집 짓기 → 나무 수집 → 도끼 제작)
- `addDependency(String goalId, String dependsOnGoalId)` → 의존성 등록
- `canStart(String goalId)` → 의존 목표가 모두 완료되었는지 확인
- 순환 의존성 감지 → 거부

**추가 필드/메서드**:
```
Map<String, Set<String>> dependencies
void addDependency(String goalId, String dependsOnGoalId)
boolean canStart(String goalId)
boolean hasCycle(String goalId)
```

**테스트** (`task/goal/GoalDependencyTest.java`):
1. A→B 의존: B 미완 → A canStart=false, B 완료 → A canStart=true
2. 순환 의존성 A→B→A → 거부
3. 의존성 없는 목표 → canStart=true

---

### A-10. 목표 진행 보고

**파일**: `task/goal/GoalReporter.java` (신규)

**목표**:
- 플레이어에게 주기적으로 목표 진행 보고
- `REPORT_INTERVAL` (기본 12000틱) 마다 활성 목표 진행률 status code 생성
- status code: `"goal:report:<goalId>:<percent>%"`

**추가 필드/메서드**:
```
static final int REPORT_INTERVAL = 12000
private long lastReportTick
List<String> generateReport(GoalTracker tracker, long currentTick)
```

**테스트** (`task/goal/GoalReporterTest.java`):
1. 12000틱 경과 → 보고 생성
2. 12000틱 미만 → 빈 리스트
3. 여러 목표 → 각각 보고

---

### A-11. 목표 NBT 직렬화

**파일**: `task/goal/GoalTracker.java` (수정)

**목표**:
- `saveToNbt()` → CompoundTag로 모든 활성 목표 직렬화
- `loadFromNbt(CompoundTag tag)` → 활성 목표 복원
- LongTermGoal의 모든 필드 직렬화/역직렬화

**추가 필드/메서드**:
```
CompoundTag saveToNbt()
void loadFromNbt(CompoundTag tag)
static CompoundTag goalToNbt(LongTermGoal goal)
static LongTermGoal goalFromNbt(CompoundTag tag)
```

**테스트** (`task/goal/GoalNbtTest.java`):
1. 저장 후 로드 → 동일 목표 복원
2. 빈 목표 리스트 → 빈 태그 저장/로드
3. 3개 목표 저장/로드 → 순서 보존

---

### A-12. 목표 취소/변경 지원

**파일**: `task/goal/GoalTracker.java` (수정)

**목표**:
- `cancelGoal(String goalId)` → 목표 취소, status code: `"goal:cancelled:<goalId>"`
- `modifyGoalTarget(String goalId, int newTarget)` → 목표치 변경
- status code: `"goal:modified:<goalId>:target=<newTarget>"`

**추가 필드/메서드**:
```
String cancelGoal(String goalId)
String modifyGoalTarget(String goalId, int newTarget)
```

**테스트** (`task/goal/GoalModificationTest.java`):
1. 취소 → activeGoals에서 제거 확인
2. 변경 → targetValue 업데이트 확인
3. 존재하지 않는 goalId → null 반환

---

### A-13. 목표 달성 시 자축 행동

**파일**: `task/goal/GoalCelebration.java` (신규)

**목표**:
- 목표 완료 시 자축 행동 트리거
- 점프 `CELEBRATION_JUMPS` (기본 3) 회
- status code: `"goal:celebrate:<goalId>"`
- 자축 쿨다운 `CELEBRATION_COOLDOWN` (기본 200틱) — 연속 자축 방지

**추가 필드/메서드**:
```
static final int CELEBRATION_JUMPS = 3
static final int CELEBRATION_COOLDOWN = 200
private long lastCelebrationTick
String triggerCelebration(String goalId, long currentTick)
```

**테스트** (`task/goal/GoalCelebrationTest.java`):
1. 목표 완료 → 자축 트리거
2. 쿨다운 내 재호출 → null (자축 안 함)
3. 쿨다운 후 재호출 → 자축 트리거

---

### A-14. 목표 추천 시스템

**파일**: `task/goal/GoalRecommender.java` (신규)

**목표**:
- 현재 상황 분석 → 적합한 목표 추천
- 인벤토리 분석 (자원 부족 → 자원 수집 목표), 건물 상태 (없으면 건축), 장비 상태 (약하면 업그레이드)
- `recommend(CompanionEntity companion)` → 추천 목표 리스트 (최대 `MAX_RECOMMENDATIONS` = 3)

**추가 필드/메서드**:
```
static final int MAX_RECOMMENDATIONS = 3
List<LongTermGoal> recommend(CompanionEntity companion)
```

**테스트** (`task/goal/GoalRecommenderTest.java`):
1. 자원 부족 → 자원 수집 목표 추천
2. 이미 활성 목표와 겹치면 추천 제외
3. 최대 3개까지만 추천

---

### A-15. 목표 히스토리

**파일**: `task/goal/GoalHistory.java` (신규)

**목표**:
- 완료/실패/취소된 목표 기록 유지 (최대 `MAX_HISTORY` = 50)
- `addToHistory(LongTermGoal goal, String outcome)` → 기록 추가 (outcome: "complete"/"failed"/"cancelled")
- `getHistory()` → 불변 리스트 반환
- `getCompletionRate()` → 완료/전체 비율

**추가 필드/메서드**:
```
static final int MAX_HISTORY = 50
record GoalRecord(LongTermGoal goal, String outcome, long endTick)
void addToHistory(LongTermGoal goal, String outcome, long endTick)
List<GoalRecord> getHistory()
double getCompletionRate()
```

**테스트** (`task/goal/GoalHistoryTest.java`):
1. 3개 추가 (2 complete, 1 failed) → completionRate = 0.667
2. 50개 초과 시 가장 오래된 것 제거
3. 빈 히스토리 → completionRate = 0.0

---

## B. 학습 엔진 (15가지)

### B-01. 태스크 성공률 학습

**파일**: `task/learning/TaskSuccessTracker.java` (신규)

**목표**:
- actionId별 성공/실패 횟수 기록
- `recordResult(String actionId, boolean success)` → 결과 기록
- `getSuccessRate(String actionId)` → 성공률 (0.0 ~ 1.0)
- 데이터 없으면 `DEFAULT_SUCCESS_RATE` (기본 0.5) 반환

**추가 필드/메서드**:
```
static final double DEFAULT_SUCCESS_RATE = 0.5D
private final Map<String, int[]> results  // [successes, failures]
void recordResult(String actionId, boolean success)
double getSuccessRate(String actionId)
```

**테스트** (`task/learning/TaskSuccessTrackerTest.java`):
1. 3성공 2실패 → 0.6
2. 기록 없음 → 0.5
3. 전부 실패 → 0.0

---

### B-02. 실패 원인 패턴 분석

**파일**: `task/learning/FailurePatternAnalyzer.java` (신규)

**목표**:
- 실패 원인(reason 문자열)별 빈도 추적
- 같은 원인 `STRATEGY_CHANGE_THRESHOLD` (기본 3) 회 → status code: `"learning:strategy_change_needed:<reason>"`
- `recordFailure(String actionId, String reason)` → 기록 및 분석

**추가 필드/메서드**:
```
static final int STRATEGY_CHANGE_THRESHOLD = 3
Map<String, Map<String, Integer>> failureCounts  // actionId → reason → count
Optional<String> recordFailure(String actionId, String reason)
int getFailureCount(String actionId, String reason)
```

**테스트** (`task/learning/FailurePatternAnalyzerTest.java`):
1. 같은 원인 3회 → strategy_change_needed 반환
2. 같은 원인 2회 → Optional.empty()
3. 다른 원인 각 1회 → Optional.empty()

---

### B-03. 최적 행동 시퀀스 학습

**파일**: `task/learning/ActionSequenceLearner.java` (신규)

**목표**:
- 연속 행동 쌍의 성공률 추적 (A 후 B → 성공률)
- `recordSequence(String actionA, String actionB, boolean success)` → 기록
- `getBestFollowUp(String actionA)` → A 후 가장 성공률 높은 행동 반환
- 최소 `MIN_SAMPLES` (기본 5) 회 데이터 필요

**추가 필드/메서드**:
```
static final int MIN_SAMPLES = 5
Map<String, Map<String, int[]>> sequenceResults  // actionA → actionB → [success, fail]
void recordSequence(String actionA, String actionB, boolean success)
Optional<String> getBestFollowUp(String actionA)
```

**테스트** (`task/learning/ActionSequenceLearnerTest.java`):
1. A→B 8성공 2실패, A→C 3성공 7실패 → getBestFollowUp("A") = "B"
2. 데이터 4회(MIN_SAMPLES 미만) → Optional.empty()
3. 데이터 없는 action → Optional.empty()

---

### B-04. 시간대별 효율 학습

**파일**: `task/learning/TimeEfficiencyTracker.java` (신규)

**목표**:
- 시간대(day/night)별 행동 성공률 추적
- `recordWithTime(String actionId, boolean isDay, boolean success)` → 기록
- `getPreferredTime(String actionId)` → 성공률 높은 시간대 반환 ("day" or "night")
- status code: `"learning:efficiency:<actionId>:best=<time>"`

**추가 필드/메서드**:
```
Map<String, int[]> dayResults    // actionId → [success, fail]
Map<String, int[]> nightResults  // actionId → [success, fail]
void recordWithTime(String actionId, boolean isDay, boolean success)
String getPreferredTime(String actionId)
```

**테스트** (`task/learning/TimeEfficiencyTrackerTest.java`):
1. 채굴 낮 80% 밤 40% → preferredTime = "day"
2. 데이터 없음 → "day" (기본값)
3. 동일 성공률 → "day" (기본값)

---

### B-05. 환경별 위험도 학습

**파일**: `task/learning/EnvironmentRiskTracker.java` (신규)

**목표**:
- 환경 유형별(cave/surface/nether) 위험 이벤트 빈도 추적
- `recordDanger(String environment, String dangerType)` → 기록
- `getRiskLevel(String environment)` → LOW/MEDIUM/HIGH (이벤트 빈도 기반)
- 임계값: LOW < `MEDIUM_THRESHOLD` (5) < `HIGH_THRESHOLD` (15)

**추가 필드/메서드**:
```
static final int MEDIUM_THRESHOLD = 5
static final int HIGH_THRESHOLD = 15
Map<String, List<String>> dangerEvents
void recordDanger(String environment, String dangerType)
String getRiskLevel(String environment)
```

**테스트** (`task/learning/EnvironmentRiskTrackerTest.java`):
1. cave에 위험 이벤트 3회 → "LOW"
2. cave에 위험 이벤트 8회 → "MEDIUM"
3. cave에 위험 이벤트 20회 → "HIGH"

---

### B-06. 플레이어 행동 패턴 학습

**파일**: `task/learning/PlayerPatternTracker.java` (신규)

**목표**:
- 플레이어 행동을 시간대별로 기록 (밤에 집 돌아옴, 아침에 채굴 등)
- `recordPlayerAction(String action, long timeOfDay)` → 기록
- `predictPlayerAction(long timeOfDay)` → 해당 시간대 가장 빈번한 행동 예측
- 시간대 구간: `TIME_BUCKET_SIZE` (기본 3000틱)

**추가 필드/메서드**:
```
static final int TIME_BUCKET_SIZE = 3000
Map<Integer, Map<String, Integer>> bucketActions  // bucket → action → count
void recordPlayerAction(String action, long timeOfDay)
Optional<String> predictPlayerAction(long timeOfDay)
```

**테스트** (`task/learning/PlayerPatternTrackerTest.java`):
1. 밤 시간대에 "return_home" 5회 기록 → predictPlayerAction(13500) = "return_home"
2. 데이터 없는 시간대 → Optional.empty()
3. 동일 빈도 → 아무거나 하나 반환

---

### B-07. 학습 데이터 MemorySystem 저장

**파일**: `task/learning/LearningMemoryBridge.java` (신규)

**목표**:
- 학습 데이터를 MemorySystem에 저장/로드
- `saveToMemory(MemorySystem memory)` → 각 Tracker 데이터를 MemorySystem에 직렬화
- `loadFromMemory(MemorySystem memory)` → MemorySystem에서 복원
- 저장 키 prefix: `"learning:"`

**추가 필드/메서드**:
```
static final String MEMORY_PREFIX = "learning:"
void saveToMemory(MemorySystem memory, TaskSuccessTracker tracker)
void loadFromMemory(MemorySystem memory, TaskSuccessTracker tracker)
```

**테스트** (`task/learning/LearningMemoryBridgeTest.java`):
1. 저장 후 로드 → 데이터 일치
2. 빈 데이터 저장/로드 → 에러 없음
3. 기존 데이터 위에 덮어쓰기 → 최신 데이터 반영

---

### B-08. 학습 기반 자율 행동 결정

**파일**: `task/learning/LearningBasedDecider.java` (신규)

**목표**:
- 학습 데이터 기반으로 다음 행동 결정
- 성공률 높은 행동 우선 선택 (exploitation) vs 탐색 (exploration)
- `EXPLORATION_RATE` (기본 0.15) 확률로 랜덤 행동 선택
- `decideBestAction(List<String> candidates)` → 선택된 actionId

**추가 필드/메서드**:
```
static final double EXPLORATION_RATE = 0.15D
private final TaskSuccessTracker tracker
private final Random random
String decideBestAction(List<String> candidates)
```

**테스트** (`task/learning/LearningBasedDeciderTest.java`):
1. 성공률 0.9 vs 0.3 → 높은 쪽 선택 (exploration 비활성 시드)
2. 빈 후보 리스트 → null
3. 모든 후보 동일 성공률 → 랜덤 선택 (에러 없음)

---

### B-09. 학습 리셋 기능

**파일**: `task/learning/TaskSuccessTracker.java` (수정)

**목표**:
- `resetAll()` → 모든 학습 데이터 초기화
- `resetAction(String actionId)` → 특정 행동 데이터만 초기화
- 리셋 시 status code: `"learning:reset:<scope>"`

**추가 필드/메서드**:
```
String resetAll()
String resetAction(String actionId)
```

**테스트** (`task/learning/LearningResetTest.java`):
1. resetAll → 모든 데이터 비어있음
2. resetAction → 해당 actionId만 초기화, 나머지 유지
3. status code 형식 확인

---

### B-10. 학습 통계 보고

**파일**: `task/learning/LearningReporter.java` (신규)

**목표**:
- 학습 통계를 status code로 보고
- `generateReport(TaskSuccessTracker tracker)` → status code 리스트
- 형식: `"learning:stat:<actionId>:rate=<successRate>:samples=<count>"`
- 상위 `MAX_REPORT_ACTIONS` (기본 5) 개 행동만 보고

**추가 필드/메서드**:
```
static final int MAX_REPORT_ACTIONS = 5
List<String> generateReport(TaskSuccessTracker tracker)
```

**테스트** (`task/learning/LearningReporterTest.java`):
1. 3개 행동 데이터 → 3개 status code
2. 10개 행동 → 상위 5개만 보고
3. 데이터 없음 → 빈 리스트

---

### B-11. 실패 후 대안 탐색 알고리즘

**파일**: `task/learning/AlternativeExplorer.java` (신규)

**목표**:
- 실패한 행동의 대안 탐색
- 같은 카테고리(prefix)의 다른 행동 중 성공률 높은 것 추천
- `findAlternative(String failedActionId, TaskSuccessTracker tracker)` → 대안 actionId
- 카테고리 추출: actionId에서 `_` 앞부분 (예: "mine_diamond" → "mine")

**추가 필드/메서드**:
```
Optional<String> findAlternative(String failedActionId, TaskSuccessTracker tracker)
String extractCategory(String actionId)
```

**테스트** (`task/learning/AlternativeExplorerTest.java`):
1. "mine_diamond" 실패 → "mine_iron" (같은 카테고리, 높은 성공률) 추천
2. 카테고리 내 대안 없음 → Optional.empty()
3. 모든 대안 성공률 0 → Optional.empty()

---

### B-12. 보상 기반 행동 강화

**파일**: `task/learning/RewardReinforcer.java` (신규)

**목표**:
- 성공 시 해당 행동의 가중치 증가 (`REWARD_BOOST` = 1.2배)
- 실패 시 가중치 감소 (`PENALTY_FACTOR` = 0.8배)
- `getWeight(String actionId)` → 현재 가중치 (기본 1.0)
- LearningBasedDecider와 연동하여 행동 선택에 반영

**추가 필드/메서드**:
```
static final double REWARD_BOOST = 1.2D
static final double PENALTY_FACTOR = 0.8D
static final double DEFAULT_WEIGHT = 1.0D
Map<String, Double> weights
void onSuccess(String actionId)
void onFailure(String actionId)
double getWeight(String actionId)
```

**테스트** (`task/learning/RewardReinforcerTest.java`):
1. 성공 1회 → 가중치 1.2
2. 실패 1회 → 가중치 0.8
3. 성공 2회 → 가중치 1.44 (1.2 * 1.2)

---

### B-13. 최근 N회 이동 평균 성공률

**파일**: `task/learning/MovingAverageTracker.java` (신규)

**목표**:
- 최근 `WINDOW_SIZE` (기본 10) 회 결과만으로 성공률 계산
- 오래된 데이터보다 최근 데이터 반영 → 환경 변화에 적응
- `recordResult(String actionId, boolean success)` → 기록
- `getMovingAverage(String actionId)` → 최근 N회 성공률

**추가 필드/메서드**:
```
static final int WINDOW_SIZE = 10
Map<String, Deque<Boolean>> recentResults
void recordResult(String actionId, boolean success)
double getMovingAverage(String actionId)
```

**테스트** (`task/learning/MovingAverageTrackerTest.java`):
1. 10회 중 7성공 → 0.7
2. 15회 기록 → 최근 10회만 반영
3. 기록 없음 → 0.5 (기본값)

---

### B-14. 이상 감지

**파일**: `task/learning/AnomalyDetector.java` (신규)

**목표**:
- 평소 패턴과 다른 행동 감지 (성공률 급락 등)
- 이동 평균 대비 `ANOMALY_THRESHOLD` (기본 0.3) 이상 차이 → 이상 감지
- status code: `"learning:anomaly:<actionId>:rate_drop=<delta>"`

**추가 필드/메서드**:
```
static final double ANOMALY_THRESHOLD = 0.3D
Optional<String> checkAnomaly(String actionId, double currentRate, double historicalRate)
```

**테스트** (`task/learning/AnomalyDetectorTest.java`):
1. historical=0.8, current=0.4 → 이상 감지 (delta=0.4)
2. historical=0.8, current=0.7 → 정상 (delta=0.1)
3. historical=0.0, current=0.0 → 정상

---

### B-15. 학습 결과 AgentContextBuilder 반영

**파일**: `dialogue/ContextResolver.java` (수정)

**목표**:
- AgentContextBuilder 호출 시 학습 데이터 컨텍스트에 포함
- 상위 3개 행동의 성공률 정보를 컨텍스트에 추가
- 형식: `"learned:<actionId>=<rate>"`
- 위험 환경 정보도 포함: `"risk:<environment>=<level>"`

**추가 필드/메서드**:
```
List<String> buildLearningContext(TaskSuccessTracker tracker, EnvironmentRiskTracker riskTracker)
```

**테스트** (`task/learning/LearningContextTest.java`):
1. 학습 데이터 있을 때 → 컨텍스트에 포함
2. 학습 데이터 없을 때 → 빈 리스트
3. 위험 환경 정보 포함 확인

---

## C. 건물 품질 자동 개선 (10가지)

### C-01. 건물 완성도 점수 자동 계산

**파일**: `build/BuildQualityScorer.java` (신규)

**목표**:
- 건물 완성도 점수 계산 (0~100점)
- 평가 항목: 조명(`LIGHT_WEIGHT` = 25), 문(`DOOR_WEIGHT` = 25), 지붕(`ROOF_WEIGHT` = 25), 공간(`SPACE_WEIGHT` = 25)
- `calculateScore(BuildingData building)` → int (0~100)
- 각 항목별 점수도 개별 반환

**추가 필드/메서드**:
```
static final int LIGHT_WEIGHT = 25
static final int DOOR_WEIGHT = 25
static final int ROOF_WEIGHT = 25
static final int SPACE_WEIGHT = 25
int calculateScore(BuildingData building)
int scoreLighting(BuildingData building)
int scoreDoors(BuildingData building)
int scoreRoof(BuildingData building)
int scoreSpace(BuildingData building)
```

**테스트** (`build/BuildQualityScorerTest.java`):
1. 모든 항목 완벽 → 100점
2. 조명 없음 → 75점
3. 아무것도 없음 → 0점

---

### C-02. 점수 낮은 부분 자동 수리 태스크 생성

**파일**: `build/BuildRepairGenerator.java` (신규)

**목표**:
- 점수 `REPAIR_THRESHOLD` (기본 60) 미만 항목 → 수리 태스크 자동 생성
- `generateRepairTasks(BuildingData building, int score)` → 태스크 리스트
- 태스크 형식: status code `"build:repair:<category>:<buildingId>"`

**추가 필드/메서드**:
```
static final int REPAIR_THRESHOLD = 60
List<String> generateRepairTasks(BuildingData building, BuildQualityScorer scorer)
```

**테스트** (`build/BuildRepairGeneratorTest.java`):
1. 조명 점수 40 → "build:repair:lighting:<id>" 태스크 생성
2. 모든 항목 80점 이상 → 빈 리스트
3. 여러 항목 부족 → 여러 태스크 생성

---

### C-03. 건물 업그레이드 (나무→돌 교체)

**파일**: `build/BuildUpgradeController.java` (신규)

**목표**:
- 건물 자재 업그레이드 (나무→돌→벽돌 순서)
- `planUpgrade(BuildingData building)` → 교체할 블록 리스트
- 교체 우선순위: 벽 → 바닥 → 지붕
- status code: `"build:upgrade:<buildingId>:<material>"`

**추가 필드/메서드**:
```
static final String[] MATERIAL_TIERS = {"wood", "stone", "brick"}
List<BlockReplacement> planUpgrade(BuildingData building)
int getMaterialTier(String material)
```

**테스트** (`build/BuildUpgradeControllerTest.java`):
1. 나무 건물 → 돌로 업그레이드 계획
2. 이미 최고 자재 → 빈 리스트
3. 교체 순서 확인 (벽 우선)

---

### C-04. 건물 확장 (기존 벽에 방 추가)

**파일**: `build/BuildExpansionPlanner.java` (신규)

**목표**:
- 기존 건물에 방 추가 계획 생성
- `planExpansion(BuildingData building, String direction)` → 확장 블루프린트
- 확장 크기: `EXPANSION_SIZE` (기본 5x5)
- 기존 벽에 문 추가 자동 계획

**추가 필드/메서드**:
```
static final int EXPANSION_SIZE = 5
ExpansionBlueprint planExpansion(BuildingData building, String direction)
boolean canExpand(BuildingData building, String direction)
```

**테스트** (`build/BuildExpansionPlannerTest.java`):
1. 동쪽 확장 가능 → 블루프린트 생성
2. 장애물 있으면 → canExpand = false
3. 블루프린트에 문 포함 확인

---

### C-05. 건물 주변 정리

**파일**: `build/BuildCleanupController.java` (신규)

**목표**:
- 건물 주변 `CLEANUP_RADIUS` (기본 5블록) 내 잡초/자갈/불필요 블록 감지
- `findCleanupTargets(BuildingData building)` → 제거 대상 블록 리스트
- 대상: tall_grass, dead_bush, gravel (겉에만)
- status code: `"build:cleanup:<buildingId>:blocks=<count>"`

**추가 필드/메서드**:
```
static final int CLEANUP_RADIUS = 5
static final Set<String> CLEANUP_TARGETS = Set.of("tall_grass", "dead_bush")
List<BlockPos> findCleanupTargets(BuildingData building)
```

**테스트** (`build/BuildCleanupControllerTest.java`):
1. 주변 잡초 3개 → 3개 블록 반환
2. 주변 깨끗 → 빈 리스트
3. 범위 밖 잡초 → 무시

---

### C-06. 건물 내부 가구 자동 배치

**파일**: `build/BuildFurniturePlanner.java` (신규)

**목표**:
- 건물 내부에 기본 가구 배치 계획 생성
- 필수 가구: 침대, 제작대, 화로, 상자
- `planFurniture(BuildingData building)` → 가구 배치 리스트
- 공간 충분한지 검사 (최소 `MIN_INTERIOR_SIZE` = 3x3)

**추가 필드/메서드**:
```
static final int MIN_INTERIOR_SIZE = 3
static final List<String> ESSENTIAL_FURNITURE = List.of("bed", "crafting_table", "furnace", "chest")
List<FurniturePlacement> planFurniture(BuildingData building)
```

**테스트** (`build/BuildFurniturePlannerTest.java`):
1. 5x5 방 → 4가지 가구 배치
2. 2x2 방 (너무 작음) → 빈 리스트
3. 이미 가구 있으면 중복 배치 안 함

---

### C-07. 건물 외부 장식

**파일**: `build/BuildDecorationController.java` (신규)

**목표**:
- 건물 외부에 장식 요소 배치 계획
- 장식: 울타리, 화분, 등불 (`DECORATION_TYPES`)
- `planDecorations(BuildingData building)` → 장식 배치 리스트
- 건물 크기에 비례하여 장식 수 결정 (`DECORATIONS_PER_WALL_BLOCK` = 0.3)

**추가 필드/메서드**:
```
static final double DECORATIONS_PER_WALL_BLOCK = 0.3D
static final List<String> DECORATION_TYPES = List.of("fence", "flower_pot", "lantern")
List<DecorationPlacement> planDecorations(BuildingData building)
```

**테스트** (`build/BuildDecorationControllerTest.java`):
1. 벽 20블록 건물 → 약 6개 장식
2. 작은 건물 (벽 4블록) → 1~2개 장식
3. 장식 타입이 DECORATION_TYPES 내에 있음 확인

---

### C-08. 건물 카탈로그

**파일**: `build/BuildCatalog.java` (신규)

**목표**:
- 지은 건물 목록 관리 (최대 `MAX_CATALOG_SIZE` = 20)
- `registerBuilding(BuildingData building)` → 카탈로그에 추가
- `getBuildings()` → 불변 리스트 반환
- `findBuilding(String buildingId)` → Optional<BuildingData>

**추가 필드/메서드**:
```
static final int MAX_CATALOG_SIZE = 20
List<BuildingData> buildings
void registerBuilding(BuildingData building)
List<BuildingData> getBuildings()
Optional<BuildingData> findBuilding(String buildingId)
```

**테스트** (`build/BuildCatalogTest.java`):
1. 등록 후 조회 → 일치
2. 20개 초과 시 가장 오래된 것 제거
3. 존재하지 않는 ID → Optional.empty()

---

### C-09. 건물 평가 피드백

**파일**: `build/BuildFeedbackGenerator.java` (신규)

**목표**:
- 건물 점수 기반 피드백 status code 생성
- `generateFeedback(String buildingId, int score)` → status code
- 형식: `"build:feedback:<buildingId>:score=<score>:grade=<grade>"`
- 등급: A(90+), B(70+), C(50+), D(50 미만)

**추가 필드/메서드**:
```
static final int GRADE_A = 90
static final int GRADE_B = 70
static final int GRADE_C = 50
String generateFeedback(String buildingId, int score)
String getGrade(int score)
```

**테스트** (`build/BuildFeedbackGeneratorTest.java`):
1. 점수 95 → grade=A
2. 점수 45 → grade=D
3. 점수 70 → grade=B

---

### C-10. 건물 스타일 일관성 검사

**파일**: `build/BuildStyleChecker.java` (신규)

**목표**:
- 건물 내 자재 일관성 검사 (같은 종류 블록 비율)
- `checkConsistency(BuildingData building)` → 일관성 점수 (0.0~1.0)
- 주 자재가 전체의 `CONSISTENCY_THRESHOLD` (기본 0.6) 이상이면 일관적
- status code: `"build:style:<buildingId>:consistency=<score>"`

**추가 필드/메서드**:
```
static final double CONSISTENCY_THRESHOLD = 0.6D
double checkConsistency(BuildingData building)
String getDominantMaterial(BuildingData building)
```

**테스트** (`build/BuildStyleCheckerTest.java`):
1. 80% 돌 → 일관성 0.8 (일관적)
2. 30% 돌, 30% 나무, 40% 기타 → 0.4 (비일관적)
3. 단일 자재 100% → 1.0

---

## D. 태스크 시스템 고급 기능 (10가지)

### D-01. 태스크 의존성 그래프

**파일**: `task/TaskDependencyGraph.java` (신규)

**목표**:
- 태스크 간 의존성 그래프 관리 (A→B→C 순서 보장)
- `addDependency(String taskId, String dependsOn)` → 의존성 추가
- `getExecutionOrder()` → 위상 정렬된 실행 순서
- 순환 의존성 감지 → IllegalStateException

**추가 필드/메서드**:
```
Map<String, Set<String>> adjacency
void addDependency(String taskId, String dependsOn)
List<String> getExecutionOrder()
boolean hasCycle()
```

**테스트** (`task/TaskDependencyGraphTest.java`):
1. A→B→C → 실행 순서 [C, B, A]
2. 순환 의존성 → IllegalStateException
3. 독립 태스크 → 아무 순서나 유효

---

### D-02. 병렬 태스크 지원

**파일**: `task/ParallelTaskExecutor.java` (신규)

**목표**:
- 의존성 없는 태스크 동시 실행 지원
- `getParallelBatch(TaskDependencyGraph graph)` → 동시 실행 가능한 태스크 그룹
- 최대 `MAX_PARALLEL` (기본 2) 개 동시 실행
- 한 배치 완료 후 다음 배치 진행

**추가 필드/메서드**:
```
static final int MAX_PARALLEL = 2
List<Set<String>> getParallelBatches(TaskDependencyGraph graph)
Set<String> getReadyTasks(TaskDependencyGraph graph, Set<String> completed)
```

**테스트** (`task/ParallelTaskExecutorTest.java`):
1. A, B 독립 → 한 배치에 {A, B}
2. A→B, C 독립 → 배치1: {A, C}, 배치2: {B}
3. 모두 의존 → 각각 별개 배치

---

### D-03. 태스크 비용 추정

**파일**: `task/TaskCostEstimator.java` (신규)

**목표**:
- 태스크 예상 실행 틱 수 추정
- `estimateCost(String taskType)` → 예상 틱 수
- 학습 데이터 기반: 이전 실행 시간 이동 평균
- 데이터 없으면 `DEFAULT_COST` (기본 200틱) 반환

**추가 필드/메서드**:
```
static final int DEFAULT_COST = 200
static final int COST_WINDOW = 5
Map<String, Deque<Integer>> executionTimes
void recordExecution(String taskType, int ticks)
int estimateCost(String taskType)
```

**테스트** (`task/TaskCostEstimatorTest.java`):
1. 5회 기록 [100, 200, 150, 180, 170] → 평균 160
2. 기록 없음 → 200 (기본값)
3. 6회 기록 → 최근 5회만 반영

---

### D-04. 태스크 자동 분해

**파일**: `task/TaskDecomposer.java` (신규)

**목표**:
- 큰 목표를 작은 태스크로 자동 분해
- `decompose(String goalType)` → 하위 태스크 리스트
- 분해 규칙 테이블: build_house → [gather_wood, craft_planks, place_walls, place_roof, place_door]
- 규칙 없으면 단일 태스크 반환

**추가 필드/메서드**:
```
Map<String, List<String>> decompositionRules
List<String> decompose(String goalType)
void registerRule(String goalType, List<String> subtasks)
```

**테스트** (`task/TaskDecomposerTest.java`):
1. build_house → 5개 하위 태스크
2. 규칙 없는 goalType → [goalType] 단일 반환
3. 등록 후 분해 확인

---

### D-05. 태스크 인터럽트 처리

**파일**: `task/TaskInterruptHandler.java` (신규)

**목표**:
- 태스크 실행 중 인터럽트 이벤트 처리 (적 출현 → 현재 태스크 일시정지)
- `interrupt(String reason)` → 현재 태스크 스택에 push, 인터럽트 태스크 실행
- `resume()` → 인터럽트 태스크 완료 후 원래 태스크 복귀
- 최대 `MAX_INTERRUPT_DEPTH` (기본 3) 중첩

**추가 필드/메서드**:
```
static final int MAX_INTERRUPT_DEPTH = 3
private final Deque<String> taskStack
String interrupt(String currentTask, String reason)
Optional<String> resume()
int getInterruptDepth()
```

**테스트** (`task/TaskInterruptHandlerTest.java`):
1. 인터럽트 → 스택에 push, resume → 원래 태스크
2. 3중 인터럽트 → 성공
3. 4중 인터럽트 → 거부 (MAX_INTERRUPT_DEPTH 초과)

---

### D-06. 태스크 결과 요약 API

**파일**: `task/TaskResultSummary.java` (신규)

**목표**:
- 태스크 실행 결과를 구조화된 형태로 요약
- `record TaskResult(String taskId, String status, int ticksUsed, String detail)`
- `summarize(List<TaskResult> results)` → status code: `"task:summary:completed=<n>:failed=<m>:ticks=<total>"`

**추가 필드/메서드**:
```
record TaskResult(String taskId, String status, int ticksUsed, String detail)
String summarize(List<TaskResult> results)
int countByStatus(List<TaskResult> results, String status)
```

**테스트** (`task/TaskResultSummaryTest.java`):
1. 3 completed, 1 failed → "task:summary:completed=3:failed=1:ticks=..."
2. 빈 리스트 → "task:summary:completed=0:failed=0:ticks=0"
3. 전체 틱 합산 확인

---

### D-07. 태스크 실행 로그

**파일**: `task/TaskExecutionLog.java` (신규)

**목표**:
- 디버그용 태스크 실행 이력 기록
- `log(String taskId, String event, long tick)` → 이벤트 기록
- `getLog(String taskId)` → 해당 태스크 이벤트 리스트
- 최대 `MAX_LOG_ENTRIES` (기본 200) 유지

**추가 필드/메서드**:
```
static final int MAX_LOG_ENTRIES = 200
record LogEntry(String taskId, String event, long tick)
void log(String taskId, String event, long tick)
List<LogEntry> getLog(String taskId)
List<LogEntry> getAllLogs()
```

**테스트** (`task/TaskExecutionLogTest.java`):
1. 로그 기록 후 조회 → 일치
2. 200개 초과 시 오래된 것 제거
3. 존재하지 않는 taskId → 빈 리스트

---

### D-08. 태스크 재시도 정책 고도화

**파일**: `task/TaskRetryPolicy.java` (신규)

**목표**:
- 실패 시 재시도 정책 (지수 백오프)
- `getRetryDelay(String taskId)` → 다음 재시도까지 대기 틱 수
- 기본 딜레이 `BASE_DELAY` (100틱) × 2^(재시도 횟수)
- 최대 `MAX_RETRIES` (기본 3) 회

**추가 필드/메서드**:
```
static final int BASE_DELAY = 100
static final int MAX_RETRIES = 3
static final int MAX_DELAY = 800
Map<String, Integer> retryCounts
int getRetryDelay(String taskId)
boolean canRetry(String taskId)
void recordRetry(String taskId)
void resetRetries(String taskId)
```

**테스트** (`task/TaskRetryPolicyTest.java`):
1. 1차 재시도 → 200틱, 2차 → 400틱, 3차 → 800틱
2. 4차 시도 → canRetry = false
3. resetRetries 후 → 다시 재시도 가능

---

### D-09. 태스크 취소 시 롤백

**파일**: `task/TaskRollbackHandler.java` (신규)

**목표**:
- 태스크 취소 시 반쯤 완료된 작업 정리
- `registerRollback(String taskId, Runnable rollbackAction)` → 롤백 액션 등록
- `rollback(String taskId)` → 등록된 롤백 실행
- status code: `"task:rollback:<taskId>"`

**추가 필드/메서드**:
```
Map<String, Runnable> rollbackActions
void registerRollback(String taskId, Runnable rollbackAction)
String rollback(String taskId)
void clearRollback(String taskId)
```

**테스트** (`task/TaskRollbackHandlerTest.java`):
1. 롤백 등록 후 실행 → 액션 실행됨
2. 등록 안 된 taskId → null (아무 일 없음)
3. clearRollback 후 → 롤백 없음

---

### D-10. 태스크 스케줄러

**파일**: `task/TaskScheduler.java` (신규)

**목표**:
- 시간 기반 태스크 예약 실행
- `schedule(String taskId, long executionTick)` → 예약 등록
- `getReadyTasks(long currentTick)` → 실행 시점 도래한 태스크 리스트
- 최대 `MAX_SCHEDULED` (기본 10) 개 예약

**추가 필드/메서드**:
```
static final int MAX_SCHEDULED = 10
PriorityQueue<ScheduledTask> queue  // executionTick 기준 정렬
record ScheduledTask(String taskId, long executionTick)
boolean schedule(String taskId, long executionTick)
List<String> getReadyTasks(long currentTick)
void cancel(String taskId)
```

**테스트** (`task/TaskSchedulerTest.java`):
1. tick=100에 예약, currentTick=150 → 실행 대상
2. tick=200에 예약, currentTick=150 → 아직 안 됨
3. 10개 초과 예약 → false 반환

## 체크리스트

- [ ] A-01. LongTermGoal 레코드 정의
- [ ] A-02. GoalTracker 클래스 — 동시 목표 관리
- [ ] A-03. 목표 진행률 추적
- [ ] A-04. 목표 완료 시 보상
- [ ] A-05. 목표 실패 시 대안 자동 생성
- [ ] A-06. 플레이어 명령으로 목표 설정
- [ ] A-07. 자동 목표 생성
- [ ] A-08. 목표 우선순위
- [ ] A-09. 목표 간 의존성
- [ ] A-10. 목표 진행 보고
- [ ] A-11. 목표 NBT 직렬화
- [ ] A-12. 목표 취소/변경 지원
- [ ] A-13. 목표 달성 시 자축 행동
- [ ] A-14. 목표 추천 시스템
- [ ] A-15. 목표 히스토리
- [ ] B-01. 태스크 성공률 학습
- [ ] B-02. 실패 원인 패턴 분석
- [ ] B-03. 최적 행동 시퀀스 학습
- [ ] B-04. 시간대별 효율 학습
- [ ] B-05. 환경별 위험도 학습
- [ ] B-06. 플레이어 행동 패턴 학습
- [ ] B-07. 학습 데이터 MemorySystem 저장
- [ ] B-08. 학습 기반 자율 행동 결정
- [ ] B-09. 학습 리셋 기능
- [ ] B-10. 학습 통계 보고
- [ ] B-11. 실패 후 대안 탐색 알고리즘
- [ ] B-12. 보상 기반 행동 강화
- [ ] B-13. 최근 N회 이동 평균 성공률
- [ ] B-14. 이상 감지
- [ ] B-15. 학습 결과 AgentContextBuilder 반영
- [ ] C-01. 건물 완성도 점수 자동 계산
- [ ] C-02. 점수 낮은 부분 자동 수리 태스크 생성
- [ ] C-03. 건물 업그레이드 (나무→돌 교체)
- [ ] C-04. 건물 확장 (기존 벽에 방 추가)
- [ ] C-05. 건물 주변 정리
- [ ] C-06. 건물 내부 가구 자동 배치
- [ ] C-07. 건물 외부 장식
- [ ] C-08. 건물 카탈로그
- [ ] C-09. 건물 평가 피드백
- [ ] C-10. 건물 스타일 일관성 검사
- [ ] D-01. 태스크 의존성 그래프
- [ ] D-02. 병렬 태스크 지원
- [ ] D-03. 태스크 비용 추정
- [ ] D-04. 태스크 자동 분해
- [ ] D-05. 태스크 인터럽트 처리
- [ ] D-06. 태스크 결과 요약 API
- [ ] D-07. 태스크 실행 로그
- [ ] D-08. 태스크 재시도 정책 고도화
- [ ] D-09. 태스크 취소 시 롤백
- [ ] D-10. 태스크 스케줄러

- [ ] 전체 빌드 통과
- [ ] STATE.md 업데이트

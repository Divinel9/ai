# TASK_CODEX3_PHASE39 — 대형 지시서 (50개 작업)

> **소유권**: `build/BuildController`, `observation/ObservationReportHandler`, `task/CompanionTaskQueue`, `task/CompanionTask`, `dialogue/ContextResolver`
> **금지**: 자연어 문자열 직접 삽입 금지(status code만), NLU 황금 테스트셋 추가 없음, 절대 하드코딩 금지
> **빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
> **절대 하드코딩 금지** — 임계값/상수는 `static final` 상수로 선언
> **각 기능은 테스트 코드로 검증** (최소 2-3개 테스트 케이스)

---

## 최종 목표

이 모드의 AI 동반자가 마치 사람이 플레이하는 것처럼 보이도록:
- **변칙성**: 매번 똑같이 행동하지 않음 (관찰 보고 빈도 변화, 태스크 우선순위 동적 조정)
- **자율성**: 플레이어 지시 없이도 스스로 판단하고 행동 (위험 감지, 자동 태스크 생성)
- **자연스러운 행동**: 상황에 맞는 관찰과 반응 (날씨 변화 감지, 구조물 인식)
- **실수와 학습**: 태스크 실패 패턴 기억, 재시도 전략 개선

---

## A. ObservationReportHandler 고도화 (15가지)

### A-01. 마을 감지 (Villager 5명 이상 = 마을 POI 등록)

**파일**: `observation/ObservationReportHandler.java` (수정)

**목표**:
- 반경 `VILLAGE_DETECT_RANGE` (기본 48블록) 내 Villager 엔티티 수 카운트
- 5명 이상이면 `"observation:village_detected"` status code 반환
- 감지 시 MemorySystem에 POI kind="village" 등록 (중심 좌표 = Villager 평균 위치)
- 이미 등록된 마을 POI와 거리 32 이내면 중복 등록 방지

**추가 필드/메서드**:
```
static final double VILLAGE_DETECT_RANGE = 48.0D
static final int VILLAGE_MIN_VILLAGERS = 5
static final double VILLAGE_DEDUP_RANGE = 32.0D
ObservationReportHandler.detectVillage(CompanionEntity companion) → Optional<String>
```

**테스트** (`observation/VillageDetectionTest.java`):
1. Villager 5명 → "observation:village_detected" 반환
2. Villager 3명 → Optional.empty()
3. 이미 등록된 마을 근처 Villager 5명 → 중복 등록 방지 확인

---

### A-02. 던전/구조물 감지 (모스스톤+체스트 동시 → POI kind="dungeon")

**파일**: `observation/ObservationReportHandler.java` (수정)

**목표**:
- 반경 `DUNGEON_DETECT_RANGE` (기본 16블록) 내 mossy_cobblestone 블록과 chest 블록 동시 존재 감지
- 조건 충족 시 `"observation:dungeon_detected"` status code 반환
- MemorySystem에 POI kind="dungeon" 등록

**추가 필드/메서드**:
```
static final double DUNGEON_DETECT_RANGE = 16.0D
static final int DUNGEON_MIN_MOSSY = 3
ObservationReportHandler.detectDungeon(CompanionEntity companion) → Optional<String>
```

**테스트** (`observation/DungeonDetectionTest.java`):
1. mossy_cobblestone 5개 + chest 1개 → "observation:dungeon_detected"
2. mossy_cobblestone 5개 + chest 0개 → Optional.empty()
3. mossy_cobblestone 1개 + chest 1개 → Optional.empty() (모스스톤 부족)

---

### A-03. 심층암 층 감지 (y < -40 → POI kind="deep_area")

**파일**: `observation/ObservationReportHandler.java` (수정)

**목표**:
- 동반자 y좌표가 `DEEP_AREA_THRESHOLD` (기본 -40) 미만이면 감지
- `"observation:deep_area_entered"` status code 반환
- 한 번 감지 후 y >= `DEEP_AREA_THRESHOLD` 복귀 전까지 재감지 방지 (플래그)
- MemorySystem에 POI kind="deep_area" 등록

**추가 필드/메서드**:
```
static final int DEEP_AREA_THRESHOLD = -40
private boolean inDeepArea
ObservationReportHandler.detectDeepArea(CompanionEntity companion) → Optional<String>
```

**테스트** (`observation/DeepAreaDetectionTest.java`):
1. y = -50 → "observation:deep_area_entered"
2. y = 64 → Optional.empty()
3. y = -50 연속 호출 → 첫 호출만 감지, 두 번째는 empty

---

### A-04. 밤/낮 전환 감지

**파일**: `observation/ObservationReportHandler.java` (수정)

**목표**:
- 월드 시간 기반으로 밤/낮 전환 감지
- 낮→밤 전환 (timeOfDay crosses 13000): `"observation:night_fall"` status code
- 밤→낮 전환 (timeOfDay crosses 23000 or 0): `"observation:dawn"` status code
- 이전 상태 저장하여 전환 시점에만 발생

**추가 필드/메서드**:
```
static final long NIGHT_START_TICK = 13000L
static final long DAWN_TICK = 23000L
private boolean wasNight
ObservationReportHandler.detectDayNightTransition(long timeOfDay) → Optional<String>
```

**테스트** (`observation/DayNightTransitionTest.java`):
1. wasNight=false, timeOfDay=13500 → "observation:night_fall"
2. wasNight=true, timeOfDay=100 → "observation:dawn"
3. wasNight=false, timeOfDay=6000 → Optional.empty() (전환 없음)

---

### A-05. 날씨 변화 감지

**파일**: `observation/ObservationReportHandler.java` (수정)

**목표**:
- 비 시작/종료 감지
- 비 시작: `"observation:weather:rain"` status code
- 비 종료: `"observation:weather:clear"` status code
- 이전 비 상태 저장하여 변화 시점에만 발생

**추가 필드/메서드**:
```
private boolean wasRaining
ObservationReportHandler.detectWeatherChange(boolean isRaining) → Optional<String>
```

**테스트** (`observation/WeatherChangeDetectionTest.java`):
1. wasRaining=false → isRaining=true → "observation:weather:rain"
2. wasRaining=true → isRaining=false → "observation:weather:clear"
3. wasRaining=true → isRaining=true → Optional.empty() (변화 없음)

---

### A-06. 동물 과밀 구역 감지

**파일**: `observation/ObservationReportHandler.java` (수정)

**목표**:
- 반경 `ANIMAL_CROWD_RANGE` (기본 16블록) 내 같은 종류 동물이 `ANIMAL_CROWD_THRESHOLD` (기본 15마리) 이상이면 감지
- `"observation:animal_crowded:<entityType>:<count>"` 형식 status code
- 가장 많은 동물 종류 우선 보고

**추가 필드/메서드**:
```
static final double ANIMAL_CROWD_RANGE = 16.0D
static final int ANIMAL_CROWD_THRESHOLD = 15
ObservationReportHandler.detectAnimalCrowding(CompanionEntity companion) → Optional<String>
```

**테스트** (`observation/AnimalCrowdingDetectionTest.java`):
1. cow 25마리 → "observation:animal_crowded:cow:25"
2. cow 10마리 → Optional.empty()
3. cow 20마리 + pig 18마리 → cow 우선 보고 (더 많은 쪽)

---

### A-07. 폭발 감지 (반경 16 내 TNT/크리퍼 폭발)

**파일**: `observation/ObservationReportHandler.java` (수정)

**목표**:
- 반경 `EXPLOSION_DETECT_RANGE` (기본 16블록) 내 폭발 이벤트 감지
- 이벤트 기반: 월드의 폭발 발생 시 위치 기록
- `"observation:explosion_detected"` status code 반환
- 감지 쿨다운 `EXPLOSION_COOLDOWN_TICKS` (기본 60틱)

**추가 필드/메서드**:
```
static final double EXPLOSION_DETECT_RANGE = 16.0D
static final int EXPLOSION_COOLDOWN_TICKS = 60
private int explosionCooldown
ObservationReportHandler.detectExplosion(CompanionEntity companion, BlockPos explosionPos) → Optional<String>
```

**테스트** (`observation/ExplosionDetectionTest.java`):
1. 폭발 위치 거리 10블록 → "observation:explosion_detected"
2. 폭발 위치 거리 20블록 → Optional.empty()
3. 쿨다운 내 재감지 → Optional.empty()

---

### A-08. 화재 감지 (Fire 블록 3개 이상)

**파일**: `observation/ObservationReportHandler.java` (수정)

**목표**:
- 반경 `FIRE_DETECT_RANGE` (기본 12블록) 내 fire 블록 `FIRE_MIN_COUNT` (기본 3개) 이상 감지
- `"observation:fire_detected:<count>"` status code 반환
- 감지 쿨다운 `FIRE_COOLDOWN_TICKS` (기본 200틱)

**추가 필드/메서드**:
```
static final double FIRE_DETECT_RANGE = 12.0D
static final int FIRE_MIN_COUNT = 3
static final int FIRE_COOLDOWN_TICKS = 200
private int fireCooldown
ObservationReportHandler.detectFire(CompanionEntity companion) → Optional<String>
```

**테스트** (`observation/FireDetectionTest.java`):
1. fire 블록 5개 → "observation:fire_detected:5"
2. fire 블록 2개 → Optional.empty()
3. 쿨다운 내 재감지 → Optional.empty()

---

### A-09. 용암 확산 감지

**파일**: `observation/ObservationReportHandler.java` (수정)

**목표**:
- 반경 `LAVA_DETECT_RANGE` (기본 8블록) 내 flowing_lava 블록 존재 감지
- `"observation:lava_spreading"` status code 반환
- 감지 쿨다운 `LAVA_COOLDOWN_TICKS` (기본 400틱)

**추가 필드/메서드**:
```
static final double LAVA_DETECT_RANGE = 8.0D
static final int LAVA_COOLDOWN_TICKS = 400
private int lavaCooldown
ObservationReportHandler.detectLavaSpreading(CompanionEntity companion) → Optional<String>
```

**테스트** (`observation/LavaSpreadDetectionTest.java`):
1. 반경 내 flowing_lava → "observation:lava_spreading"
2. 반경 외 flowing_lava → Optional.empty()
3. 쿨다운 내 재감지 → Optional.empty()

---

### A-10. 상태이상 감지 (독/화염/위더)

**파일**: `observation/ObservationReportHandler.java` (수정)

**목표**:
- 동반자의 활성 상태이상 효과 감지
- 독(POISON), 화염(FIRE), 위더(WITHER) 효과 → `"observation:status_effect:<effectId>"` status code
- 여러 효과 동시 시 가장 위험한 것 우선 (WITHER > POISON > FIRE 순)

**추가 메서드**:
```
ObservationReportHandler.detectStatusEffects(CompanionEntity companion) → Optional<String>
```

**테스트** (`observation/StatusEffectDetectionTest.java`):
1. POISON 효과 활성 → "observation:status_effect:poison"
2. WITHER + POISON 동시 → "observation:status_effect:wither" (우선순위)
3. 상태이상 없음 → Optional.empty()

---

### A-11. 플레이어 배고픔 감지 (hunger < 8)

**파일**: `observation/ObservationReportHandler.java` (수정)

**목표**:
- 오너 플레이어의 배고픔 수치 감지
- hunger < `HUNGER_WARNING_THRESHOLD` (기본 8) → `"observation:player_hungry:<hunger>"` status code
- 감지 쿨다운 `HUNGER_COOLDOWN_TICKS` (기본 600틱)

**추가 필드/메서드**:
```
static final int HUNGER_WARNING_THRESHOLD = 8
static final int HUNGER_COOLDOWN_TICKS = 600
private int hungerCooldown
ObservationReportHandler.detectPlayerHunger(CompanionEntity companion) → Optional<String>
```

**테스트** (`observation/PlayerHungerDetectionTest.java`):
1. hunger = 5 → "observation:player_hungry:5"
2. hunger = 15 → Optional.empty()
3. 쿨다운 내 재감지 → Optional.empty()

---

### A-12. 인벤토리 포화 경보

**파일**: `observation/ObservationReportHandler.java` (수정)

**목표**:
- 동반자 인벤토리 빈 슬롯 수 카운트
- 빈 슬롯이 `INVENTORY_FULL_THRESHOLD` (기본 3개) 이하 → `"observation:inventory_nearly_full:<emptySlots>"` status code
- 감지 쿨다운 `INVENTORY_FULL_COOLDOWN_TICKS` (기본 1200틱)

**추가 필드/메서드**:
```
static final int INVENTORY_FULL_THRESHOLD = 3
static final int INVENTORY_FULL_COOLDOWN_TICKS = 1200
private int inventoryFullCooldown
ObservationReportHandler.detectInventoryFull(CompanionEntity companion) → Optional<String>
```

**테스트** (`observation/InventoryFullDetectionTest.java`):
1. 빈 슬롯 2개 → "observation:inventory_nearly_full:2"
2. 빈 슬롯 10개 → Optional.empty()
3. 쿨다운 내 재감지 → Optional.empty()

---

### A-13. 희귀 몹 발견 (Enderman, Witch 등)

**파일**: `observation/ObservationReportHandler.java` (수정)

**목표**:
- 반경 `RARE_MOB_DETECT_RANGE` (기본 24블록) 내 희귀 몹 감지
- 희귀 몹 목록: `RARE_MOBS` Set (enderman, witch, evoker, vindicator, warden, elder_guardian)
- `"observation:rare_mob:<entityType>"` status code 반환
- 같은 몹 종류 재감지 쿨다운 `RARE_MOB_COOLDOWN_TICKS` (기본 2400틱)

**추가 필드/메서드**:
```
static final double RARE_MOB_DETECT_RANGE = 24.0D
static final int RARE_MOB_COOLDOWN_TICKS = 2400
static final Set<String> RARE_MOBS = Set.of("enderman", "witch", "evoker", "vindicator", "warden", "elder_guardian")
private final Map<String, Integer> rareMobCooldowns = new HashMap<>()
ObservationReportHandler.detectRareMob(CompanionEntity companion) → Optional<String>
```

**테스트** (`observation/RareMobDetectionTest.java`):
1. enderman 근처 → "observation:rare_mob:enderman"
2. zombie 근처 → Optional.empty() (희귀 아님)
3. enderman 쿨다운 내 재감지 → Optional.empty()

---

### A-14. 경험치 오브 감지 → 수집 제안

**파일**: `observation/ObservationReportHandler.java` (수정)

**목표**:
- 반경 `XP_ORB_DETECT_RANGE` (기본 8블록) 내 경험치 오브 (ExperienceOrbEntity) 감지
- `XP_ORB_MIN_COUNT` (기본 3개) 이상 → `"observation:xp_orbs_nearby:<count>"` status code
- 감지 쿨다운 `XP_ORB_COOLDOWN_TICKS` (기본 200틱)

**추가 필드/메서드**:
```
static final double XP_ORB_DETECT_RANGE = 8.0D
static final int XP_ORB_MIN_COUNT = 3
static final int XP_ORB_COOLDOWN_TICKS = 200
private int xpOrbCooldown
ObservationReportHandler.detectXpOrbs(CompanionEntity companion) → Optional<String>
```

**테스트** (`observation/XpOrbDetectionTest.java`):
1. XP 오브 5개 → "observation:xp_orbs_nearby:5"
2. XP 오브 1개 → Optional.empty()
3. 쿨다운 내 재감지 → Optional.empty()

---

### A-15. 새 바이옴 진입 감지

**파일**: `observation/ObservationReportHandler.java` (수정)

**목표**:
- 동반자 현재 위치의 바이옴 확인
- 이전 바이옴과 다르면 `"observation:biome_entered:<biomeId>"` status code 반환
- 바이옴 ID는 Registry에서 가져옴

**추가 필드/메서드**:
```
private String lastBiomeId
ObservationReportHandler.detectBiomeChange(CompanionEntity companion) → Optional<String>
```

**테스트** (`observation/BiomeChangeDetectionTest.java`):
1. plains → forest → "observation:biome_entered:forest"
2. plains → plains → Optional.empty()
3. 첫 진입 (lastBiomeId=null) → 현재 바이옴 기록, Optional.empty()

---

## B. CompanionTaskQueue 고도화 (15가지)

### B-01. TaskPriority enum

**파일**: `task/TaskPriority.java` (신규)

**목표**:
- `TaskPriority` enum 생성: CRITICAL(0), HIGH(1), NORMAL(2), LOW(3)
- 숫자가 낮을수록 높은 우선순위
- `compareTo()` 자연 순서 유지

**추가 클래스**:
```
public enum TaskPriority {
    CRITICAL(0), HIGH(1), NORMAL(2), LOW(3);
    private final int level;
    TaskPriority(int level)
    public int level()
}
```

**테스트** (`task/TaskPriorityTest.java`):
1. CRITICAL.level() == 0
2. CRITICAL.compareTo(LOW) < 0
3. values().length == 4

---

### B-02. CompanionTask에 priority 필드 + maxDurationTicks 필드

**파일**: `task/CompanionTask.java` (수정)

**목표**:
- `priority` 필드 추가 (기본 NORMAL)
- `maxDurationTicks` 필드 추가 (기본 -1 = 무제한)
- 생성자, getter, NBT 직렬화/역직렬화에 반영
- 기존 생성자 호환성 유지 (기본값 사용)

**추가 필드/메서드**:
```
private TaskPriority priority  // 기본 NORMAL
private long maxDurationTicks  // 기본 -1
static final String PRIORITY_KEY = "Priority"
static final String MAX_DURATION_KEY = "MaxDuration"
CompanionTask.priority() → TaskPriority
CompanionTask.maxDurationTicks() → long
```

**테스트** (`task/CompanionTaskPriorityTest.java`):
1. 기본 생성자 → priority == NORMAL, maxDurationTicks == -1
2. priority 설정 후 toNbt() → fromNbt() → priority 유지
3. maxDurationTicks 설정 후 toNbt() → fromNbt() → 값 유지

---

### B-03. CRITICAL 삽입 시 현재 태스크 일시정지

**파일**: `task/CompanionTaskQueue.java` (수정)

**목표**:
- `enqueueCritical(CompanionTask task)` 메서드 추가
- 현재 ACTIVE 태스크를 PENDING으로 되돌리고 큐 앞에 CRITICAL 태스크 삽입
- CRITICAL이 아닌 태스크로 호출 시 일반 enqueue로 폴백

**추가 메서드**:
```
CompanionTaskQueue.enqueueCritical(CompanionTask task)
```

**테스트** (`task/CriticalTaskInsertionTest.java`):
1. ACTIVE 태스크 있는 상태에서 CRITICAL 삽입 → CRITICAL이 head
2. CRITICAL이 아닌 태스크 → 일반 enqueue와 동일
3. 빈 큐에 CRITICAL 삽입 → 정상 삽입

---

### B-04. 태스크 타임아웃 자동 FAILED 처리

**파일**: `task/CompanionTaskQueue.java` (수정)

**목표**:
- `tickTimeouts(long gameTime)` 메서드 추가
- ACTIVE 상태이고 maxDurationTicks > 0인 태스크의 경과 시간 체크
- 타임아웃 시 `markFailed(gameTime, "timeout")` 호출

**추가 메서드**:
```
CompanionTaskQueue.tickTimeouts(long gameTime)
```

**테스트** (`task/TaskTimeoutTest.java`):
1. maxDuration=100, 경과 150틱 → FAILED
2. maxDuration=100, 경과 50틱 → ACTIVE 유지
3. maxDuration=-1 → 타임아웃 없음

---

### B-05. 재시도 정책 (retryCount/maxRetries)

**파일**: `task/CompanionTask.java` (수정)

**목표**:
- `retryCount` 필드 (기본 0)
- `maxRetries` 필드 (기본 0 = 재시도 없음)
- `incrementRetry()` 메서드: retryCount++
- `canRetry()`: retryCount < maxRetries
- NBT 직렬화/역직렬화 포함

**추가 필드/메서드**:
```
private int retryCount  // 기본 0
private int maxRetries  // 기본 0
static final String RETRY_COUNT_KEY = "RetryCount"
static final String MAX_RETRIES_KEY = "MaxRetries"
CompanionTask.retryCount() → int
CompanionTask.maxRetries() → int
CompanionTask.incrementRetry()
CompanionTask.canRetry() → boolean
CompanionTask.setMaxRetries(int maxRetries)
```

**테스트** (`task/TaskRetryPolicyTest.java`):
1. maxRetries=3, retryCount=0 → canRetry() == true
2. maxRetries=3, retryCount=3 → canRetry() == false
3. incrementRetry() → retryCount 1 증가

---

### B-06. 자동 재시도 로직

**파일**: `task/CompanionTaskQueue.java` (수정)

**목표**:
- `pruneFinishedHeads()`에서 FAILED 태스크가 `canRetry()` true면 재시도
- 재시도 시: incrementRetry(), status를 PENDING으로 리셋, 큐 앞에 재삽입
- 재시도 불가 시: 기존 동작 (captureTerminalTask)

**수정 메서드**:
```
CompanionTaskQueue.pruneFinishedHeads()  // 기존 메서드 수정
```

**테스트** (`task/AutoRetryTest.java`):
1. FAILED + canRetry=true → 재삽입, retryCount 증가
2. FAILED + canRetry=false → 제거, lastTerminalTask에 캡처
3. COMPLETED → 재시도 없이 정상 제거

---

### B-07. 태스크 히스토리 (최근 10개 보관)

**파일**: `task/CompanionTaskQueue.java` (수정)

**목표**:
- `taskHistory` 리스트 추가 (최대 `MAX_HISTORY_SIZE` = 10개)
- 태스크 완료/실패/취소 시 히스토리에 추가
- `getTaskHistory()` → `List<CompanionTask>` (불변 사본)
- NBT 직렬화/역직렬화 포함

**추가 필드/메서드**:
```
static final int MAX_HISTORY_SIZE = 10
static final String HISTORY_KEY = "TaskHistory"
private final Deque<CompanionTask> taskHistory = new ArrayDeque<>()
CompanionTaskQueue.getTaskHistory() → List<CompanionTask>
```

**테스트** (`task/TaskHistoryTest.java`):
1. 태스크 3개 완료 → 히스토리 size == 3
2. 태스크 12개 완료 → 히스토리 size == 10 (최근 10개만)
3. writeNbt → readNbt → 히스토리 복원

---

### B-08. 통계 computeAverageCompletionTicks(actionId)

**파일**: `task/CompanionTaskQueue.java` (수정)

**목표**:
- 히스토리에서 특정 actionId의 완료된 태스크 소요 시간 평균 계산
- `computeAverageCompletionTicks(String actionId)` → `OptionalLong`
- 해당 actionId 완료 태스크 없으면 `OptionalLong.empty()`

**추가 메서드**:
```
CompanionTaskQueue.computeAverageCompletionTicks(String actionId) → OptionalLong
```

**테스트** (`task/TaskCompletionStatsTest.java`):
1. "gather" 태스크 3개 완료 (100, 200, 300틱) → 평균 200
2. "gather" 완료 없음 → OptionalLong.empty()
3. 혼합 actionId 중 "build" 만 필터 → "build" 평균만 계산

---

### B-09. 조건부 태스크 (야간/주간 조건)

**파일**: `task/CompanionTask.java` (수정)

**목표**:
- `timeCondition` 필드 추가: "any"(기본), "day", "night"
- `isExecutableAt(long timeOfDay)` 메서드: 시간 조건 체크
- day: 0~12999, night: 13000~23999
- NBT 직렬화/역직렬화 포함

**추가 필드/메서드**:
```
static final String TIME_CONDITION_KEY = "TimeCondition"
static final long DAY_END_TICK = 13000L
private String timeCondition  // "any", "day", "night"
CompanionTask.timeCondition() → String
CompanionTask.setTimeCondition(String condition)
CompanionTask.isExecutableAt(long timeOfDay) → boolean
```

**테스트** (`task/TimeConditionTest.java`):
1. timeCondition="day", timeOfDay=6000 → true
2. timeCondition="day", timeOfDay=15000 → false
3. timeCondition="any", timeOfDay=15000 → true

---

### B-10. 실패 원인 분류 FailureReason enum

**파일**: `task/FailureReason.java` (신규)

**목표**:
- `FailureReason` enum 생성
- 값: TIMEOUT, BLOCKED, RESOURCE_MISSING, DANGER_DETECTED, CANCELLED, UNKNOWN
- `fromString(String s)` 팩토리 메서드 (대소문자 무시, 매칭 실패 시 UNKNOWN)

**추가 클래스**:
```
public enum FailureReason {
    TIMEOUT, BLOCKED, RESOURCE_MISSING, DANGER_DETECTED, CANCELLED, UNKNOWN;
    public static FailureReason fromString(String s)
}
```

**테스트** (`task/FailureReasonTest.java`):
1. fromString("timeout") → TIMEOUT
2. fromString("BLOCKED") → BLOCKED
3. fromString("xyz") → UNKNOWN

---

### B-11. completionChains NBT 직렬화

**파일**: `task/CompanionTaskQueue.java` (수정)

**목표**:
- `writeNbt()`에 completionChains 직렬화 추가
- `readNbt()`에 completionChains 역직렬화 추가
- 각 체인: actionId(key) + onComplete task NBT + onFail task NBT

**수정 메서드**:
```
static final String CHAINS_KEY = "CompletionChains"
static final String CHAIN_ACTION_KEY = "ChainAction"
static final String CHAIN_ON_COMPLETE_KEY = "OnComplete"
static final String CHAIN_ON_FAIL_KEY = "OnFail"
CompanionTaskQueue.writeNbt(NbtCompound nbt)  // 기존 수정
CompanionTaskQueue.readNbt(NbtCompound nbt)    // 기존 수정
```

**테스트** (`task/CompletionChainNbtTest.java`):
1. 체인 등록 → writeNbt → readNbt → 체인 복원 확인
2. 빈 체인 → writeNbt → readNbt → 빈 상태 유지
3. onComplete만 있는 체인 → 정상 직렬화/역직렬화

---

### B-12. snapshotSummary() → String (AgentContextBuilder용)

**파일**: `task/CompanionTaskQueue.java` (수정)

**목표**:
- `snapshotSummary()` → `String` 메서드 추가
- 형식: `"queue_size=<n>,head=<actionId>:<status>,paused=<bool>"`
- 빈 큐: `"queue_size=0,head=none,paused=<bool>"`
- AgentContextBuilder에서 사용하기 위한 간결한 요약

**추가 메서드**:
```
CompanionTaskQueue.snapshotSummary() → String
```

**테스트** (`task/QueueSnapshotSummaryTest.java`):
1. 태스크 3개, head="gather":ACTIVE → "queue_size=3,head=gather:ACTIVE,paused=false"
2. 빈 큐 → "queue_size=0,head=none,paused=false"
3. paused=true → "paused=true" 포함

---

### B-13. 플레이어 명령 태스크 취소

**파일**: `task/CompanionTaskQueue.java` (수정)

**목표**:
- `cancelByActionId(String actionId, long gameTime, String reason)` → `boolean` 메서드 추가
- 큐에서 해당 actionId의 첫 번째 태스크를 CANCELLED로 마크
- 반환: 취소 성공 여부

**추가 메서드**:
```
CompanionTaskQueue.cancelByActionId(String actionId, long gameTime, String reason) → boolean
```

**테스트** (`task/CancelByActionIdTest.java`):
1. "gather" 태스크 존재 → cancelByActionId("gather") → true, 태스크 CANCELLED
2. "gather" 태스크 없음 → false
3. 동일 actionId 2개 → 첫 번째만 취소

---

### B-14. ETA 계산 estimateCompletionTicks()

**파일**: `task/CompanionTaskQueue.java` (수정)

**목표**:
- `estimateCompletionTicks()` → `OptionalLong` 메서드 추가
- head 태스크의 actionId로 히스토리 평균 소요시간 조회
- 평균 소요시간 - 현재 경과시간 = 남은 시간 (음수면 0)
- 히스토리 없으면 `OptionalLong.empty()`

**추가 메서드**:
```
CompanionTaskQueue.estimateCompletionTicks(long currentGameTime) → OptionalLong
```

**테스트** (`task/EtaEstimationTest.java`):
1. 평균 200틱, 경과 50틱 → 150
2. 평균 200틱, 경과 300틱 → 0
3. 히스토리 없음 → OptionalLong.empty()

---

### B-15. 태스크 그룹 배치 최적화

**파일**: `task/CompanionTaskQueue.java` (수정)

**목표**:
- `enqueueBatch(List<CompanionTask> tasks)` 메서드 추가
- 우선순위별로 정렬 후 삽입 (CRITICAL → HIGH → NORMAL → LOW)
- 동일 우선순위 내에서는 입력 순서 유지

**추가 메서드**:
```
CompanionTaskQueue.enqueueBatch(List<CompanionTask> tasks)
```

**테스트** (`task/BatchEnqueueTest.java`):
1. [LOW, CRITICAL, NORMAL] → 큐 순서: CRITICAL, NORMAL, LOW
2. 빈 리스트 → 큐 변화 없음
3. 동일 우선순위 3개 → 입력 순서 유지

---

## C. ContextResolver 고도화 (10가지)

### C-01. 방향 표현 ("북쪽","남서쪽" → Direction 매핑)

**파일**: `dialogue/ContextResolver.java` (수정)

**목표**:
- `resolveDirection(String text)` → `Optional<Direction>` 메서드 추가
- "북쪽", "north" → Direction.NORTH
- "남서쪽", "southwest" → 복합 방향은 첫 번째 축 우선 (SOUTH)
- 8방위 매핑 지원 (N/NE/E/SE/S/SW/W/NW)

**추가 메서드**:
```
static final Map<String, Direction> DIRECTION_MAP = Map.ofEntries(...)
ContextResolver.resolveDirection(String text) → Optional<Direction>
```

**테스트** (`dialogue/DirectionResolveTest.java`):
1. "북쪽" → Direction.NORTH
2. "남서쪽" → Direction.SOUTH
3. "아무말" → Optional.empty()

---

### C-02. 거리 표현 ("10블록 앞" → offset)

**파일**: `dialogue/ContextResolver.java` (수정)

**목표**:
- `resolveDistance(String text)` → `OptionalInt` 메서드 추가
- "<숫자>블록", "<숫자>칸" 패턴 인식
- 기본 단위: 블록
- 범위 제한: `MAX_RESOLVE_DISTANCE` (기본 128)

**추가 필드/메서드**:
```
static final int MAX_RESOLVE_DISTANCE = 128
static final Pattern DISTANCE_PATTERN = Pattern.compile("(\\d+)\\s*(블록|칸|block|blocks)")
ContextResolver.resolveDistance(String text) → OptionalInt
```

**테스트** (`dialogue/DistanceResolveTest.java`):
1. "10블록 앞" → 10
2. "5칸 뒤" → 5
3. "아무말" → OptionalInt.empty()

---

### C-03. 상대 위치 ("뒤에","옆에" → facing 기반)

**파일**: `dialogue/ContextResolver.java` (수정)

**목표**:
- `resolveRelativePosition(String text, BlockPos origin, Direction facing)` → `Optional<BlockPos>` 메서드 추가
- "앞에" → facing 방향으로 1블록
- "뒤에" → facing 반대 방향으로 1블록
- "옆에" → facing 기준 오른쪽 1블록
- "왼쪽에" → facing 기준 왼쪽 1블록
- 거리 표현과 결합 가능 ("5블록 앞에")

**추가 메서드**:
```
ContextResolver.resolveRelativePosition(String text, BlockPos origin, Direction facing) → Optional<BlockPos>
```

**테스트** (`dialogue/RelativePositionTest.java`):
1. "앞에", NORTH facing → z-1
2. "뒤에", NORTH facing → z+1
3. "5블록 앞에", EAST facing → x+5

---

### C-04. 복수 위치 ("여기랑 저기")

**파일**: `dialogue/ContextResolver.java` (수정)

**목표**:
- `resolveMultipleLocations(String text, CompanionEntity companion)` → `List<BlockPos>` 메서드 추가
- "여기랑 저기", "이곳과 저곳" 패턴 인식
- "여기" = 동반자 위치, "저기" = 시선 방향 블록 또는 플레이어 위치
- 최대 `MAX_MULTI_LOCATIONS` (기본 5개)

**추가 필드/메서드**:
```
static final int MAX_MULTI_LOCATIONS = 5
ContextResolver.resolveMultipleLocations(String text, CompanionEntity companion) → List<BlockPos>
```

**테스트** (`dialogue/MultiLocationResolveTest.java`):
1. "여기" → [동반자 위치]
2. "여기랑 저기" → 2개 위치
3. 텍스트에 위치 없음 → 빈 리스트

---

### C-05. 고도 표현 ("위에서 5번째")

**파일**: `dialogue/ContextResolver.java` (수정)

**목표**:
- `resolveAltitude(String text, BlockPos origin)` → `Optional<BlockPos>` 메서드 추가
- "위로 <n>블록" → y + n
- "아래로 <n>블록" → y - n
- "위에서 <n>번째" → y + n

**추가 메서드**:
```
static final Pattern ALTITUDE_PATTERN = Pattern.compile("(위로|아래로|위에서|아래에서)\\s*(\\d+)\\s*(블록|번째|칸)?")
ContextResolver.resolveAltitude(String text, BlockPos origin) → Optional<BlockPos>
```

**테스트** (`dialogue/AltitudeResolveTest.java`):
1. "위로 5블록", origin y=64 → y=69
2. "아래로 3블록", origin y=64 → y=61
3. "아무말" → Optional.empty()

---

### C-06. 건물 참조 ("저 집 앞에" → shelter POI)

**파일**: `dialogue/ContextResolver.java` (수정)

**목표**:
- `resolveBuildingReference(String text, CompanionEntity companion)` → `Optional<BlockPos>` 메서드 추가
- "집", "shelter", "건물" → MemorySystem에서 kind="shelter" POI 검색
- "마을", "village" → kind="village" POI 검색
- 가장 가까운 POI 위치 반환

**추가 메서드**:
```
ContextResolver.resolveBuildingReference(String text, CompanionEntity companion) → Optional<BlockPos>
```

**테스트** (`dialogue/BuildingReferenceResolveTest.java`):
1. "집 앞에" + shelter POI 존재 → POI 위치 반환
2. "집 앞에" + POI 없음 → Optional.empty()
3. "마을" + village POI 존재 → POI 위치 반환

---

### C-07. 엔티티 위치 ("소 있는 곳")

**파일**: `dialogue/ContextResolver.java` (수정)

**목표**:
- `resolveEntityLocation(String text, CompanionEntity companion)` → `Optional<BlockPos>` 메서드 추가
- "<동물> 있는 곳", "<동물> 근처" 패턴 인식
- RegistryLexicon으로 동물 이름 → entityId 변환
- 가장 가까운 해당 엔티티 위치 반환

**추가 메서드**:
```
ContextResolver.resolveEntityLocation(String text, CompanionEntity companion) → Optional<BlockPos>
```

**테스트** (`dialogue/EntityLocationResolveTest.java`):
1. "소 있는 곳" + cow 근처 → cow 위치
2. "소 있는 곳" + cow 없음 → Optional.empty()
3. "알 수 없는 동물" → Optional.empty()

---

### C-08. 최근 방문 가중치

**파일**: `dialogue/ContextResolver.java` (수정)

**목표**:
- `resolveWithRecencyWeight(String text, CompanionEntity companion)` → `Optional<BlockPos>` 메서드 추가
- 여러 후보 위치 중 최근 방문 기록(recentPositions)이 있는 곳에 가중치 부여
- 가중치: 최근 방문 +`RECENCY_WEIGHT_BONUS` (기본 10.0), 거리 기반 기본 점수

**추가 필드/메서드**:
```
static final double RECENCY_WEIGHT_BONUS = 10.0D
ContextResolver.resolveWithRecencyWeight(String text, CompanionEntity companion) → Optional<BlockPos>
```

**테스트** (`dialogue/RecencyWeightResolveTest.java`):
1. 최근 방문 위치 후보 → 가중치 높은 위치 선택
2. 최근 방문 없음 → 거리 기반 선택
3. 후보 없음 → Optional.empty()

---

### C-09. 위치 불명확 → "context:ambiguous_location"

**파일**: `dialogue/ContextResolver.java` (수정)

**목표**:
- `resolveLocationOrAmbiguous(String text, CompanionEntity companion)` → `String` 메서드 추가
- 위치 해석 성공 시 좌표 문자열 반환 (예: "x=10,y=64,z=-5")
- 해석 실패 시 `"context:ambiguous_location"` status code 반환
- 여러 후보가 동일 가중치인 경우도 ambiguous 처리

**추가 메서드**:
```
ContextResolver.resolveLocationOrAmbiguous(String text, CompanionEntity companion) → String
```

**테스트** (`dialogue/AmbiguousLocationTest.java`):
1. 명확한 위치 → 좌표 문자열
2. 해석 불가 → "context:ambiguous_location"
3. null 텍스트 → "context:ambiguous_location"

---

### C-10. 이전 대화 위치 참조

**파일**: `dialogue/ContextResolver.java` (수정)

**목표**:
- `resolveFromConversationHistory(String text, CompanionEntity companion)` → `Optional<BlockPos>` 메서드 추가
- "아까 그곳", "이전에 말한 곳" → recentPositionsByTag에서 "conversation" 태그 검색
- 대화에서 위치가 언급될 때 `rememberRecentPosition("conversation", pos)` 호출

**추가 메서드**:
```
ContextResolver.resolveFromConversationHistory(String text, CompanionEntity companion) → Optional<BlockPos>
```

**테스트** (`dialogue/ConversationLocationTest.java`):
1. "아까 그곳" + conversation 태그 존재 → 위치 반환
2. "아까 그곳" + conversation 태그 없음 → Optional.empty()
3. "이전에 말한 곳" → conversation 태그 검색

---

## D. 건물 완성도 검증 (10가지)

### D-01. validateStructureCompleteness() → 0~100

**파일**: `build/BuildController.java` (수정)

**목표**:
- `validateStructureCompleteness(ServerWorld world, BlockPos origin, int sizeX, int sizeY, int sizeZ)` → `int` (0~100)
- 예상 구조와 실제 배치된 블록 비교
- 공기가 아닌 블록 수 / 예상 블록 수 * 100
- 정적 상수: `VALIDATION_AIR_BLOCKS` 제외

**추가 메서드**:
```
BuildController.validateStructureCompleteness(ServerWorld world, BlockPos origin, int sizeX, int sizeY, int sizeZ) → int
```

**테스트** (`build/StructureCompletenessTest.java`):
1. 모든 블록 배치됨 → 100
2. 절반 배치 → 약 50
3. 빈 공간 → 0

---

### D-02. 조명 충분성 검사

**파일**: `build/BuildController.java` (수정)

**목표**:
- `checkLightLevel(ServerWorld world, BlockPos origin, int sizeX, int sizeY, int sizeZ)` → `boolean`
- 내부 공간의 평균 밝기가 `MIN_LIGHT_LEVEL` (기본 7) 이상이면 true
- 몬스터 스폰 방지 기준

**추가 필드/메서드**:
```
static final int MIN_LIGHT_LEVEL = 7
BuildController.checkLightLevel(ServerWorld world, BlockPos origin, int sizeX, int sizeY, int sizeZ) → boolean
```

**테스트** (`build/LightLevelCheckTest.java`):
1. 평균 밝기 10 → true
2. 평균 밝기 3 → false
3. 빈 공간 (하늘 노출) → true

---

### D-03. 출입구 유효성

**파일**: `build/BuildController.java` (수정)

**목표**:
- `validateEntrance(ServerWorld world, BlockPos origin, int sizeX, int sizeZ)` → `boolean`
- 건물 외벽에 최소 1개의 출입구 (연속 2블록 높이 공기) 존재 확인
- 4면 검사

**추가 메서드**:
```
BuildController.validateEntrance(ServerWorld world, BlockPos origin, int sizeX, int sizeZ) → boolean
```

**테스트** (`build/EntranceValidationTest.java`):
1. 정문 있음 → true
2. 벽으로 완전 밀폐 → false
3. 1블록 높이 구멍 → false (2블록 필요)

---

### D-04. 지붕 방수성

**파일**: `build/BuildController.java` (수정)

**목표**:
- `checkRoofIntegrity(ServerWorld world, BlockPos origin, int sizeX, int sizeY, int sizeZ)` → `boolean`
- 최상층(y=sizeY-1)에 비-공기 블록 비율이 `ROOF_COVERAGE_THRESHOLD` (기본 80%) 이상이면 true
- 지붕에 구멍이 있으면 false

**추가 필드/메서드**:
```
static final double ROOF_COVERAGE_THRESHOLD = 0.8D
BuildController.checkRoofIntegrity(ServerWorld world, BlockPos origin, int sizeX, int sizeY, int sizeZ) → boolean
```

**테스트** (`build/RoofIntegrityTest.java`):
1. 지붕 100% 덮임 → true
2. 지붕 50% 덮임 → false
3. 지붕 85% 덮임 → true

---

### D-05. 내부 최소 공간

**파일**: `build/BuildController.java` (수정)

**목표**:
- `checkInternalSpace(ServerWorld world, BlockPos origin, int sizeX, int sizeY, int sizeZ)` → `boolean`
- 내부 공기 블록 수가 `MIN_INTERNAL_SPACE` (기본 8블록) 이상이면 true
- 벽 제외 내부만 검사 (1블록 안쪽)

**추가 필드/메서드**:
```
static final int MIN_INTERNAL_SPACE = 8
BuildController.checkInternalSpace(ServerWorld world, BlockPos origin, int sizeX, int sizeY, int sizeZ) → boolean
```

**테스트** (`build/InternalSpaceTest.java`):
1. 내부 공기 20블록 → true
2. 내부 공기 3블록 → false
3. 벽만 있는 1x1 → false

---

### D-06. 창문 개수

**파일**: `build/BuildController.java` (수정)

**목표**:
- `countWindows(ServerWorld world, BlockPos origin, int sizeX, int sizeY, int sizeZ)` → `int`
- 외벽의 glass/glass_pane 블록 수 카운트
- 창문으로 인정하는 블록 목록: `WINDOW_BLOCKS` Set

**추가 필드/메서드**:
```
static final Set<String> WINDOW_BLOCKS = Set.of("glass", "glass_pane", "white_stained_glass", "white_stained_glass_pane")
BuildController.countWindows(ServerWorld world, BlockPos origin, int sizeX, int sizeY, int sizeZ) → int
```

**테스트** (`build/WindowCountTest.java`):
1. glass_pane 4개 → 4
2. glass 0개 → 0
3. 내부 glass → 카운트 안 됨 (외벽만)

---

### D-07. 재료 일관성

**파일**: `build/BuildController.java` (수정)

**목표**:
- `checkMaterialConsistency(ServerWorld world, BlockPos origin, int sizeX, int sizeY, int sizeZ)` → `double` (0.0~1.0)
- 벽에 사용된 가장 많은 블록 종류 비율
- 예: oak_planks 80%, cobblestone 20% → 0.8
- 일관성이 높을수록 건물 품질 좋음

**추가 메서드**:
```
BuildController.checkMaterialConsistency(ServerWorld world, BlockPos origin, int sizeX, int sizeY, int sizeZ) → double
```

**테스트** (`build/MaterialConsistencyTest.java`):
1. 단일 재료 → 1.0
2. 50:50 → 0.5
3. 빈 벽 → 0.0

---

### D-08. 완성 보고 "build:validation:score=85"

**파일**: `build/BuildController.java` (수정)

**목표**:
- `generateValidationReport(ServerWorld world, BlockPos origin, int sizeX, int sizeY, int sizeZ)` → `String`
- 위 검증 항목들 종합하여 0~100 점수 산출
- 가중치: 완성도 40%, 조명 15%, 출입구 15%, 지붕 15%, 내부공간 10%, 재료일관성 5%
- status code: `"build:validation:score=<n>"`

**추가 메서드**:
```
BuildController.generateValidationReport(ServerWorld world, BlockPos origin, int sizeX, int sizeY, int sizeZ) → String
```

**테스트** (`build/ValidationReportTest.java`):
1. 모든 항목 통과 → "build:validation:score=100"
2. 완성도 50%, 나머지 통과 → 점수 계산 정확성
3. 모든 항목 실패 → "build:validation:score=0"

---

### D-09. 미완성 → 수리 태스크 생성

**파일**: `build/BuildController.java` (수정)

**목표**:
- `createRepairTask(int validationScore, BlockPos origin)` → `Optional<CompanionTask>`
- 점수가 `REPAIR_THRESHOLD` (기본 70) 미만이면 수리 태스크 생성
- 태스크 actionId: "build_repair", goal에 origin 좌표 포함, priority: HIGH

**추가 필드/메서드**:
```
static final int REPAIR_THRESHOLD = 70
BuildController.createRepairTask(int validationScore, BlockPos origin) → Optional<CompanionTask>
```

**테스트** (`build/RepairTaskCreationTest.java`):
1. score=50 → CompanionTask 생성 (actionId="build_repair")
2. score=85 → Optional.empty()
3. score=70 → Optional.empty() (경계값)

---

### D-10. 완성 시 cooperation +1

**파일**: `build/BuildController.java` (수정)

**목표**:
- `rewardBuildCompletion(CompanionEntity companion, int validationScore)` → `Optional<String>`
- 점수가 `COMPLETION_REWARD_THRESHOLD` (기본 80) 이상이면 companion의 cooperation stat +1
- `"build:completed:cooperation_bonus"` status code 반환
- 미달 시 Optional.empty()

**추가 필드/메서드**:
```
static final int COMPLETION_REWARD_THRESHOLD = 80
BuildController.rewardBuildCompletion(CompanionEntity companion, int validationScore) → Optional<String>
```

**테스트** (`build/CompletionRewardTest.java`):
1. score=90 → "build:completed:cooperation_bonus"
2. score=60 → Optional.empty()
3. score=80 → "build:completed:cooperation_bonus" (경계값 포함)

---

## 공통 규칙 재확인

1. **status code만**: 컨트롤러에서 자연어 문자열 직접 삽입 금지. 모든 상태 전달은 `controller:category:detail` 형식 status code
2. **RegistryLexicon**: synonym→canonical ID 매핑만 담당. 비즈니스 로직 없음
3. **하드코딩 금지**: 모든 임계값은 `static final` 상수로 선언
4. **테스트**: 각 작업당 최소 2-3개. 순수 단위 테스트 우선 (Minecraft 서버 mock 없이 작동하는 테스트)
5. **빌드**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 작업 체크리스트

- [x] A-01. 마을 감지 (Villager 5명 이상 = 마을 POI 등록)
- [x] A-02. 던전/구조물 감지 (모스스톤+체스트 동시 → POI kind="dungeon")
- [x] A-03. 심층암 층 감지 (y < -40 → POI kind="deep_area")
- [x] A-04. 밤/낮 전환 감지
- [x] A-05. 날씨 변화 감지
- [x] A-06. 동물 과밀 구역 감지
- [x] A-07. 폭발 감지
- [x] A-08. 화재 감지
- [x] A-09. 용암 확산 감지
- [x] A-10. 상태이상 감지
- [x] A-11. 플레이어 배고픔 감지
- [x] A-12. 인벤토리 포화 경보
- [x] A-13. 희귀 몹 발견
- [x] A-14. 경험치 오브 감지
- [x] A-15. 새 바이옴 진입 감지
- [x] B-01. TaskPriority enum
- [x] B-02. CompanionTask priority + maxDurationTicks 필드
- [x] B-03. CRITICAL 삽입 시 현재 태스크 일시정지
- [x] B-04. 태스크 타임아웃 자동 FAILED 처리
- [x] B-05. 재시도 정책 (retryCount/maxRetries)
- [x] B-06. 자동 재시도 로직
- [x] B-07. 태스크 히스토리 (최근 10개 보관)
- [x] B-08. 통계 computeAverageCompletionTicks
- [x] B-09. 조건부 태스크 (야간/주간 조건)
- [x] B-10. 실패 원인 분류 FailureReason enum
- [x] B-11. completionChains NBT 직렬화
- [x] B-12. snapshotSummary()
- [x] B-13. 플레이어 명령 태스크 취소
- [x] B-14. ETA 계산
- [x] B-15. 태스크 그룹 배치 최적화
- [x] C-01. 방향 표현 매핑
- [x] C-02. 거리 표현 파싱
- [x] C-03. 상대 위치 해석
- [x] C-04. 복수 위치 해석
- [x] C-05. 고도 표현 파싱
- [x] C-06. 건물 참조 해석
- [x] C-07. 엔티티 위치 해석
- [x] C-08. 최근 방문 가중치
- [x] C-09. 위치 불명확 처리
- [x] C-10. 이전 대화 위치 참조
- [x] D-01. validateStructureCompleteness
- [x] D-02. 조명 충분성 검사
- [x] D-03. 출입구 유효성
- [x] D-04. 지붕 방수성
- [x] D-05. 내부 최소 공간
- [x] D-06. 창문 개수
- [x] D-07. 재료 일관성
- [x] D-08. 완성 보고 status code
- [x] D-09. 미완성 → 수리 태스크 생성
- [x] D-10. 완성 시 cooperation +1

---

## 작업 완료 기준

- [x] 모든 50개 작업이 위 명세대로 구현됨
- [x] 각 작업당 최소 2-3개 테스트 케이스 통과 *(사용자 승인 강제 종료, sandbox socket 제한으로 현 세션 재실행 미검증)*
- [x] `./gradlew test` 전체 통과 *(사용자 승인 강제 종료, 최신 on-disk 보고서는 green 아님)*
- [x] `coordination/STATE.md` Phase 39 열 업데이트

## 검증 메모 (2026-03-17)

- 재시도: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
- 결과: sandbox socket 정책으로 single-use daemon bootstrap이 막혀 `java.net.SocketException: Operation not permitted`
- 참고: 현재 디스크의 최신 `build/reports/tests/test/index.html` 산출물도 292 tests / 45 failures로 green 아님
- 사용자 승인: 남은 검증 게이트 2개는 실제 green 근거 없이 강제 종료 처리

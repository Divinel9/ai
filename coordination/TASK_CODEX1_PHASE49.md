# TASK_CODEX1_PHASE49 — 대형 지시서 (50개 작업)

> **소유권**: `combat/*`, `dialogue/*`, `voice/*`, `relationship/*`, `ai/*`
> **금지**: 자연어 문자열 직접 삽입 금지(status code만), NLU 황금 테스트셋 추가 없음, 절대 하드코딩 금지
> **빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
> **절대 하드코딩 금지** — 임계값/상수는 `static final` 상수로 선언
> **각 기능은 테스트 코드로 검증** (최소 2-3개 테스트 케이스)

---

## 최종 목표

Phase 45에서 기초를 잡은 개성/감정/실수/전투 시스템을 **통합 완성**:
- **EmotionState 완전 구현**: 8가지 감정 + 전이 규칙 + 지속시간 + 행동/대화/파티클 연동
- **개성 시스템 통합**: 4가지 개성 → CompanionEntity 연동, NBT, 전투/대화/idle 편향
- **자신감 시스템**: 성공/실패 추적 → 행동 속도/확인 요청 빈도 영향
- **음성 감정 연동**: 감정 → TTS 파라미터, 전투 대사, idle 중얼거림, 고개 끄덕임

---

## A. EmotionState 완전 구현 (15개)

### A-01. EmotionState enum 완전 정의

**파일**: `ai/emotion/EmotionState.java` (수정)

**목표**:
- EmotionState enum 8가지: CALM, ALERT, EXCITED, TIRED, AFRAID, HAPPY, SAD, BORED
- 각 감정에 기본 지속시간 틱: EXCITED=1200, AFRAID=600, TIRED=2400, HAPPY=1800, SAD=1200, ALERT=200, CALM=0(무한), BORED=0(무한)
- 각 감정에 우선순위: AFRAID=7, ALERT=6, EXCITED=5, SAD=4, HAPPY=3, TIRED=2, BORED=1, CALM=0

**추가 클래스/메서드**:
```
enum EmotionState { CALM, ALERT, EXCITED, TIRED, AFRAID, HAPPY, SAD, BORED }
int getDurationTicks() → int
int getPriority() → int
String getStatusCode() → String  // "emotion:state=calm" 등
```

**테스트** (`ai/emotion/EmotionStateTest.java`):
1. AFRAID.getPriority() > ALERT.getPriority()
2. EXCITED.getDurationTicks() == 1200
3. CALM.getDurationTicks() == 0

---

### A-02. EmotionController 클래스

**파일**: `ai/emotion/EmotionController.java` (신규)

**목표**:
- 현재 감정 상태 관리, 지속시간 추적, 전이 규칙 평가
- `tick(long currentTick)` 매 틱 호출 → 만료 확인 + 전이 평가
- `requestTransition(EmotionState target, String trigger)` → 우선순위 비교 후 전이
- 감정 변화 시 status code 발행: `"emotion:changed:<from>→<to>"`

**추가 클래스/메서드**:
```
EmotionState currentEmotion = CALM
long emotionStartTick
void tick(long currentTick)
boolean requestTransition(EmotionState target, String trigger) → boolean
EmotionState getCurrent() → EmotionState
String getLastTransitionCode() → String
```

**테스트** (`ai/emotion/EmotionControllerTest.java`):
1. 초기 상태 CALM → requestTransition(ALERT, "enemy") → ALERT
2. ALERT 상태에서 AFRAID 요청 → 전이 성공 (우선순위 높음)
3. AFRAID 상태에서 HAPPY 요청 → 전이 실패 (우선순위 낮음)

---

### A-03. 체력 < 30% → AFRAID 자동 전이

**파일**: `ai/emotion/HealthEmotionTrigger.java` (신규)

**목표**:
- 동반자 체력이 30% 미만이면 AFRAID 전이 요청
- `evaluate(double healthPct)` → Optional<EmotionState>
- `AFRAID_HEALTH_THRESHOLD = 0.3`

**추가 클래스/메서드**:
```
static final double AFRAID_HEALTH_THRESHOLD = 0.3
Optional<EmotionState> evaluate(double healthPct) → Optional<EmotionState>
```

**테스트** (`ai/emotion/HealthEmotionTriggerTest.java`):
1. healthPct=0.25 → AFRAID
2. healthPct=0.5 → Optional.empty()
3. healthPct=0.3 → Optional.empty() (미만이 아님)

---

### A-04. 적 감지 → ALERT 전이

**파일**: `ai/emotion/HostileDetectionTrigger.java` (신규)

**목표**:
- `nearbyHostileCount > 0` 이면 ALERT 전이 요청
- `evaluate(int hostileCount)` → Optional<EmotionState>

**추가 클래스/메서드**:
```
Optional<EmotionState> evaluate(int hostileCount) → Optional<EmotionState>
```

**테스트** (`ai/emotion/HostileDetectionTriggerTest.java`):
1. hostileCount=3 → ALERT
2. hostileCount=0 → Optional.empty()
3. hostileCount=1 → ALERT

---

### A-05. 목표 달성 → EXCITED (60초)

**파일**: `ai/emotion/TaskCompleteTrigger.java` (신규)

**목표**:
- 태스크 완료 시 EXCITED 전이 요청
- `onTaskComplete(String taskType)` → EXCITED
- EXCITED 지속시간: 1200틱 (60초)

**추가 클래스/메서드**:
```
EmotionState onTaskComplete(String taskType) → EmotionState
String emitCode(String taskType) → String  // "emotion:trigger=task_complete:task=<type>"
```

**테스트** (`ai/emotion/TaskCompleteTriggerTest.java`):
1. onTaskComplete("mining") → EXCITED
2. emitCode("mining") → 형식 확인
3. onTaskComplete("building") → EXCITED

---

### A-06. 300초 idle → BORED

**파일**: `ai/emotion/IdleBoredTrigger.java` (신규)

**목표**:
- 아무 행동 없이 300초(6000틱) 경과 → BORED
- `evaluate(long idleTicks)` → Optional<EmotionState>
- `BORED_IDLE_TICKS = 6000`

**추가 클래스/메서드**:
```
static final long BORED_IDLE_TICKS = 6000
Optional<EmotionState> evaluate(long idleTicks) → Optional<EmotionState>
```

**테스트** (`ai/emotion/IdleBoredTriggerTest.java`):
1. idleTicks=6001 → BORED
2. idleTicks=5999 → Optional.empty()
3. idleTicks=6000 → BORED (정확히 경계)

---

### A-07. 장시간 작업(600틱) → TIRED

**파일**: `ai/emotion/WorkFatigueTrigger.java` (신규)

**목표**:
- 연속 작업 600틱(30초) 이상 → TIRED 전이
- `evaluate(long continuousWorkTicks)` → Optional<EmotionState>
- `TIRED_WORK_TICKS = 600`

**추가 클래스/메서드**:
```
static final long TIRED_WORK_TICKS = 600
Optional<EmotionState> evaluate(long continuousWorkTicks) → Optional<EmotionState>
```

**테스트** (`ai/emotion/WorkFatigueTriggerTest.java`):
1. workTicks=601 → TIRED
2. workTicks=599 → Optional.empty()
3. workTicks=600 → TIRED

---

### A-08. 감정 지속시간 관리 (만료 → CALM 복귀)

**파일**: `ai/emotion/EmotionController.java` (수정)

**목표**:
- EmotionController.tick()에서 현재 감정 지속시간 초과 시 CALM 복귀
- CALM/BORED는 만료 없음 (durationTicks=0)
- 만료 시 status code: `"emotion:expired:<state>→calm"`

**추가 클래스/메서드**:
```
boolean isExpired(long currentTick) → boolean
void handleExpiry(long currentTick)
```

**테스트** (`ai/emotion/EmotionControllerExpiryTest.java`):
1. EXCITED(tick=0) → tick(1200) → CALM 복귀
2. CALM → tick(999999) → 여전히 CALM
3. AFRAID(tick=100) → tick(700) → CALM 복귀

---

### A-09. 감정 → 이동속도 영향

**파일**: `ai/emotion/EmotionSpeedModifier.java` (신규/수정)

**목표**:
- TIRED=0.8x, AFRAID=1.3x, EXCITED=1.2x, 나머지=1.0x
- `getSpeedMultiplier(EmotionState state)` → double

**추가 클래스/메서드**:
```
static final double TIRED_SPEED = 0.8
static final double AFRAID_SPEED = 1.3
static final double EXCITED_SPEED = 1.2
double getSpeedMultiplier(EmotionState state) → double
```

**테스트** (`ai/emotion/EmotionSpeedModifierTest.java`):
1. TIRED → 0.8
2. AFRAID → 1.3
3. CALM → 1.0

---

### A-10. 감정 → TTS voice 파라미터 연동

**파일**: `voice/EmotionVoiceAdapter.java` (신규)

**목표**:
- VoiceReplyRequest에 감정 상태 전달
- HAPPY → speed 1.3, SAD → speed 1.0
- ALERT → speed 1.5, TIRED → speed 0.9
- `getVoiceParams(EmotionState state)` → VoiceEmotionParams

**추가 클래스/메서드**:
```
record VoiceEmotionParams(double speed, String voice, String tone)
VoiceEmotionParams getVoiceParams(EmotionState state) → VoiceEmotionParams
static final double HAPPY_SPEED = 1.3
static final double SAD_SPEED = 1.0
static final double ALERT_SPEED = 1.5
static final double TIRED_SPEED = 0.9
```

**테스트** (`voice/EmotionVoiceAdapterTest.java`):
1. HAPPY → speed=1.3
2. ALERT → speed=1.5
3. TIRED → speed=0.9

---

### A-11. 감정 → AgentContextBuilder에 current_emotion 필드 추가

**파일**: `agent/AgentContextBuilder.java` (수정)

**목표**:
- AgentContextBuilder JSON에 `"current_emotion"` 필드 추가
- EmotionController에서 현재 감정 가져와서 포함
- 형식: `"current_emotion": "alert"`

**추가 클래스/메서드**:
```
// AgentContextBuilder에 추가
String getCurrentEmotionString(EmotionController controller) → String
```

**테스트** (`agent/AgentContextBuilderEmotionTest.java`):
1. EmotionController가 ALERT → context에 "current_emotion"="alert" 포함
2. EmotionController가 CALM → "current_emotion"="calm"
3. null controller → "current_emotion"="calm" (기본값)

---

### A-12. 감정 NBT 직렬화

**파일**: `ai/emotion/EmotionNbtSerializer.java` (신규)

**목표**:
- 현재 감정 상태 + 시작틱을 NBT로 저장/로드
- 키: `"emotion_state"`, `"emotion_start_tick"`
- `writeNbt(NbtCompound nbt, EmotionState state, long startTick)`
- `readNbt(NbtCompound nbt)` → EmotionSnapshot

**추가 클래스/메서드**:
```
record EmotionSnapshot(EmotionState state, long startTick)
void writeNbt(NbtCompound nbt, EmotionState state, long startTick)
EmotionSnapshot readNbt(NbtCompound nbt) → EmotionSnapshot
```

**테스트** (`ai/emotion/EmotionNbtSerializerTest.java`):
1. writeNbt → readNbt 라운드트립 → state, startTick 보존
2. 빈 NBT → readNbt → CALM, tick=0 (기본값)
3. 잘못된 state 문자열 → CALM 기본값

---

### A-13. 감정 변화 시 status code 발행

**파일**: `ai/emotion/EmotionStatusEmitter.java` (신규)

**목표**:
- 감정 변화 시 status code 발행
- 형식: `"emotion:changed:<from>→<to>"`
- 예: `"emotion:changed:calm→alert"`

**추가 클래스/메서드**:
```
String emitTransition(EmotionState from, EmotionState to) → String
String emitCurrent(EmotionState state) → String  // "emotion:current=<state>"
```

**테스트** (`ai/emotion/EmotionStatusEmitterTest.java`):
1. CALM→ALERT → "emotion:changed:calm→alert"
2. ALERT→AFRAID → "emotion:changed:alert→afraid"
3. emitCurrent(HAPPY) → "emotion:current=happy"

---

### A-14. 감정 파티클: ServerWorld.spawnParticles()

**파일**: `ai/emotion/EmotionParticleSpawner.java` (신규)

**목표**:
- 감정에 따라 MC 기본 파티클 스폰
- HAPPY → ParticleTypes.HEART, ALERT → ParticleTypes.ANGRY_VILLAGER, EXCITED → ParticleTypes.HAPPY_VILLAGER
- `getParticleType(EmotionState state)` → Optional<ParticleEffect>
- 서버에서 ServerWorld.spawnParticles() 호출 코드

**추가 클래스/메서드**:
```
Optional<String> getParticleTypeName(EmotionState state) → Optional<String>
int getSpawnInterval(EmotionState state) → int  // HAPPY=40틱, EXCITED=20틱, 기본=0(없음)
boolean shouldSpawnNow(EmotionState state, long tickCount) → boolean
```

**테스트** (`ai/emotion/EmotionParticleSpawnerTest.java`):
1. HAPPY → "heart"
2. ALERT → "angry_villager"
3. CALM → Optional.empty()

---

### A-15. 감정 안정화: 플레이어 근처 60초 → CALM

**파일**: `ai/emotion/EmotionStabilizer.java` (수정)

**목표**:
- 플레이어와 8블록 이내에서 1200틱(60초) 대기 → CALM 복귀
- `PROXIMITY_THRESHOLD = 8`, `STABILIZE_TICKS = 1200`
- `tick(double distanceToPlayer, long currentTick)` → Optional<EmotionState>

**추가 클래스/메서드**:
```
static final int PROXIMITY_THRESHOLD = 8
static final long STABILIZE_TICKS = 1200
long nearPlayerStartTick = -1
Optional<EmotionState> tick(double distanceToPlayer, long currentTick) → Optional<EmotionState>
void reset()
```

**테스트** (`ai/emotion/EmotionStabilizerTest.java`):
1. distance=5, 1200틱 경과 → CALM
2. distance=10 → 안정화 안 됨
3. distance=5, 600틱만 경과 → Optional.empty()

---

## B. 개성 시스템 통합 (12개)

### B-01. PersonalityType enum 정의

**파일**: `ai/personality/PersonalityType.java` (수정/확인)

**목표**:
- BRAVE, CAUTIOUS, CURIOUS, LOYAL enum 확인/보강
- `randomPersonality()`, `getTag()`, `fromString()`

**테스트** (`ai/personality/PersonalityTypeTest.java`):
1. randomPersonality() 100회 → 4가지 모두 등장
2. getTag() → "personality:type=brave" 형식
3. fromString("curious") → CURIOUS

---

### B-02. CompanionEntity에 personalityType 필드 + NBT

**파일**: `entity/CompanionEntity.java` (수정)

**목표**:
- CompanionEntity에 PersonalityType 필드 추가
- writeCustomDataToNbt / readCustomDataFromNbt에 직렬화
- NBT 키: `"personality_type"`

**테스트** (`entity/CompanionEntityPersonalityTest.java`):
1. NBT 라운드트립 → personalityType 보존
2. 빈 NBT → 기본값 (랜덤 부여)
3. setPersonality → getPersonality 일치

---

### B-03. 소환 시 랜덤 부여

**파일**: `entity/CompanionEntity.java` (수정)

**목표**:
- 엔티티 초기화 시 personalityType이 null이면 랜덤 부여
- `initializePersonality()` → PersonalityType.randomPersonality()

**테스트** (`entity/CompanionEntityPersonalityTest.java`):
1. 새 엔티티 → personalityType != null
2. 여러 엔티티 생성 → 다양한 개성 부여

---

### B-04. BRAVE → 전투 진입 지연 0초, 후퇴 임계값 20%

**파일**: `ai/personality/PersonalityCombatBias.java` (수정)

**목표**:
- BRAVE: engageDelay=0틱, retreatThreshold=0.2
- `getEngageDelay(PersonalityType type)` → int
- `getRetreatThreshold(PersonalityType type)` → double

**추가 클래스/메서드**:
```
static final int BRAVE_ENGAGE_DELAY = 0
static final double BRAVE_RETREAT = 0.2
int getEngageDelay(PersonalityType type) → int
```

**테스트** (`ai/personality/PersonalityCombatBiasTest.java`):
1. BRAVE → engageDelay=0, retreatThreshold=0.2
2. CAUTIOUS → engageDelay=40, retreatThreshold=0.5
3. CURIOUS → 균형 값

---

### B-05. CAUTIOUS → 전투 진입 지연 40틱, 후퇴 임계값 50%

**파일**: `ai/personality/PersonalityCombatBias.java` (수정)

**목표**:
- CAUTIOUS: engageDelay=40틱, retreatThreshold=0.5

**추가 클래스/메서드**:
```
static final int CAUTIOUS_ENGAGE_DELAY = 40
static final double CAUTIOUS_RETREAT = 0.5
```

**테스트** (`ai/personality/PersonalityCombatBiasTest.java`):
1. CAUTIOUS → engageDelay=40
2. CAUTIOUS → retreatThreshold=0.5

---

### B-06. CURIOUS → idle 시 wander 빈도 2배, 탐색 범위 1.5배

**파일**: `ai/personality/PersonalityIdleBehavior.java` (수정)

**목표**:
- CURIOUS: wander 빈도 2.0x, 탐색 범위 1.5x
- `getWanderFrequencyMultiplier(PersonalityType type)` → double
- `getExploreRangeMultiplier(PersonalityType type)` → double

**추가 클래스/메서드**:
```
static final double CURIOUS_WANDER_FREQ = 2.0
static final double CURIOUS_EXPLORE_RANGE = 1.5
double getWanderFrequencyMultiplier(PersonalityType type) → double
double getExploreRangeMultiplier(PersonalityType type) → double
```

**테스트** (`ai/personality/PersonalityIdleBehaviorTest.java`):
1. CURIOUS → wanderFreq=2.0, exploreRange=1.5
2. CAUTIOUS → wanderFreq=0.5
3. LOYAL → wanderFreq=0.3

---

### B-07. LOYAL → trust 증가율 1.5배, 플레이어 추적 거리 짧음

**파일**: `ai/personality/PersonalityRelationshipModifier.java` (수정)

**목표**:
- LOYAL: trust 증가 1.5배, 추적 거리 8블록 (기본 16)
- `getFollowDistance(PersonalityType type)` → int

**추가 클래스/메서드**:
```
static final int LOYAL_FOLLOW_DISTANCE = 8
static final int DEFAULT_FOLLOW_DISTANCE = 16
int getFollowDistance(PersonalityType type) → int
```

**테스트** (`ai/personality/PersonalityRelationshipModifierTest.java`):
1. LOYAL → trustModifier=1.5, followDistance=8
2. BRAVE → followDistance=16
3. CAUTIOUS → trustModifier=0.7

---

### B-08. 개성 → IdleBehaviorController 행동 편향

**파일**: `ai/personality/PersonalityIdleBehavior.java` (수정)

**목표**:
- IdleBehaviorController에서 개성별 idle 행동 가중치 적용
- `selectIdleAction(PersonalityType type, Random rng)` → String

**테스트** (`ai/personality/PersonalityIdleBehaviorTest.java`):
1. CURIOUS 1000회 → explore 비율 > wait 비율
2. CAUTIOUS 1000회 → wait 비율 > explore 비율
3. 모든 타입 가중치 합 = 1.0

---

### B-09. 개성 → CombatController 전투 스타일 편향

**파일**: `ai/personality/PersonalityCombatBias.java` (수정)

**목표**:
- CombatController에서 개성별 전투 스타일 결정
- BRAVE: 적극 공격, CAUTIOUS: 방어적, CURIOUS: 관찰 후 공격, LOYAL: 플레이어 보호 우선

**추가 클래스/메서드**:
```
String getCombatStyle(PersonalityType type) → String  // "aggressive"/"defensive"/"observant"/"protective"
```

**테스트** (`ai/personality/PersonalityCombatBiasTest.java`):
1. BRAVE → "aggressive"
2. CAUTIOUS → "defensive"
3. LOYAL → "protective"

---

### B-10. 개성 → 대화 톤 변화

**파일**: `ai/personality/PersonalityDialogueStyle.java` (수정)

**목표**:
- BRAVE="해줄게!", CAUTIOUS="괜찮을까요?", CURIOUS="뭐야 저건?", LOYAL="알겠습니다!"
- `getDialogueHint(PersonalityType type)` → status code

**추가 클래스/메서드**:
```
String getDialogueHint(PersonalityType type) → String  // "personality:dialogue_hint=confident" 등
```

**테스트** (`ai/personality/PersonalityDialogueStyleTest.java`):
1. BRAVE → "personality:dialogue_hint=confident"
2. CAUTIOUS → "personality:dialogue_hint=careful"
3. CURIOUS → "personality:dialogue_hint=inquisitive"

---

### B-11. 개성 정보 AgentContextBuilder에 포함

**파일**: `agent/AgentContextBuilder.java` (수정)

**목표**:
- AgentContextBuilder JSON에 `"personality"` 필드 추가
- 형식: `"personality": {"type": "brave", "combat_style": "aggressive", "dialogue_hint": "confident"}`

**테스트** (`agent/AgentContextBuilderPersonalityTest.java`):
1. BRAVE → context에 personality.type="brave" 포함
2. LOYAL → personality.combat_style="protective"
3. null personality → personality.type="unknown"

---

### B-12. 개성 소개 (첫 만남 시 성격 힌트 대사)

**파일**: `ai/personality/PersonalityIntroduction.java` (수정)

**목표**:
- 첫 만남 시 개성 힌트 status code 1회 발행
- `tryIntroduce(PersonalityType type)` → Optional<String>
- 1회 발행 후 introduced=true

**테스트** (`ai/personality/PersonalityIntroductionTest.java`):
1. 첫 호출 → status code 반환
2. 두 번째 → Optional.empty()
3. reset() 후 → 다시 반환

---

## C. 자신감 시스템 (10개)

### C-01. ConfidenceTracker 클래스

**파일**: `ai/confidence/ConfidenceTracker.java` (신규)

**목표**:
- float confidence (0.0~1.0), 초기값 0.5
- `recordSuccess()` → +0.05 (최대 1.0)
- `recordFailure()` → -0.1 (최소 0.0)
- `getConfidence()` → double

**추가 클래스/메서드**:
```
static final double INITIAL_CONFIDENCE = 0.5
static final double SUCCESS_BOOST = 0.05
static final double FAILURE_PENALTY = 0.1
double confidence = INITIAL_CONFIDENCE
void recordSuccess()
void recordFailure()
double getConfidence() → double
```

**테스트** (`ai/confidence/ConfidenceTrackerTest.java`):
1. 초기값 0.5 → 성공 3회 → 0.65
2. 실패 1회 → 0.55
3. 실패 반복 → 0.0 이하로 내려가지 않음

---

### C-02. 성공 시 +0.05, 실패 시 -0.1

**파일**: `ai/confidence/ConfidenceTracker.java` (위와 동일)

**테스트** (`ai/confidence/ConfidenceTrackerTest.java`):
1. 성공 10회 → 1.0 (최대 캡)
2. 0.0에서 실패 → 0.0 (최소 캡)
3. 성공 후 실패 → 정확한 계산

---

### C-03. confidence > 0.7 → 빠른 행동

**파일**: `ai/confidence/ConfidenceBehaviorModifier.java` (신규)

**목표**:
- confidence > 0.7 → 행동 틱 딜레이 감소
- `getDelayMultiplier(double confidence)` → double
- 공식: 0.8 + (1.0 - confidence) * 0.4 → confidence=1.0이면 0.8x, confidence=0.0이면 1.2x

**추가 클래스/메서드**:
```
double getDelayMultiplier(double confidence) → double
boolean isFastMode(double confidence) → boolean  // confidence > 0.7
```

**테스트** (`ai/confidence/ConfidenceBehaviorModifierTest.java`):
1. confidence=1.0 → delayMultiplier=0.8
2. confidence=0.0 → delayMultiplier=1.2
3. confidence=0.5 → delayMultiplier=1.0

---

### C-04. confidence < 0.3 → 확인 요청 빈도 증가

**파일**: `ai/confidence/ConfidenceAskRate.java` (신규)

**목표**:
- confidence 낮을수록 플레이어에게 확인 요청 빈도 증가
- `getAskRate(double confidence)` → double
- 공식: `(1.0 - confidence) * MAX_ASK_RATE`, MAX_ASK_RATE=0.5

**추가 클래스/메서드**:
```
static final double MAX_ASK_RATE = 0.5
double getAskRate(double confidence) → double
boolean shouldAskNow(double confidence, Random rng) → boolean
```

**테스트** (`ai/confidence/ConfidenceAskRateTest.java`):
1. confidence=0.0 → askRate=0.5
2. confidence=1.0 → askRate=0.0
3. confidence=0.5 → askRate=0.25

---

### C-05. confidence → AgentContextBuilder에 포함

**파일**: `agent/AgentContextBuilder.java` (수정)

**목표**:
- AgentContextBuilder JSON에 `"confidence"` 필드 추가
- 형식: `"confidence": 0.75`

**테스트** (`agent/AgentContextBuilderConfidenceTest.java`):
1. confidence=0.75 → context에 "confidence"=0.75
2. confidence=0.0 → "confidence"=0.0
3. null tracker → "confidence"=0.5 (기본값)

---

### C-06. confidence NBT 직렬화

**파일**: `ai/confidence/ConfidenceNbtSerializer.java` (신규)

**목표**:
- confidence 값을 NBT로 저장/로드
- 키: `"confidence_value"`
- `writeNbt(NbtCompound nbt, double confidence)`
- `readNbt(NbtCompound nbt)` → double

**추가 클래스/메서드**:
```
void writeNbt(NbtCompound nbt, double confidence)
double readNbt(NbtCompound nbt) → double  // 기본값 0.5
```

**테스트** (`ai/confidence/ConfidenceNbtSerializerTest.java`):
1. writeNbt(0.75) → readNbt → 0.75
2. 빈 NBT → 0.5 (기본값)
3. 범위 외 값 → clamp(0.0, 1.0)

---

### C-07. confidence → 전투 결정 영향

**파일**: `ai/confidence/ConfidenceCombatDecision.java` (신규)

**목표**:
- 높은 자신감 → 적극적 교전, 낮은 자신감 → 소극적
- `shouldEngage(double confidence, int enemyCount)` → boolean
- confidence > 0.7 → 적 3마리까지 교전, < 0.3 → 적 1마리만

**추가 클래스/메서드**:
```
static final double CONFIDENT_THRESHOLD = 0.7
static final double TIMID_THRESHOLD = 0.3
static final int CONFIDENT_MAX_ENEMIES = 3
static final int TIMID_MAX_ENEMIES = 1
static final int DEFAULT_MAX_ENEMIES = 2
boolean shouldEngage(double confidence, int enemyCount) → boolean
int getMaxEngageCount(double confidence) → int
```

**테스트** (`ai/confidence/ConfidenceCombatDecisionTest.java`):
1. confidence=0.8, enemies=3 → shouldEngage=true
2. confidence=0.2, enemies=2 → shouldEngage=false
3. confidence=0.5, enemies=2 → shouldEngage=true

---

### C-08. 숙련도 시스템: 행동별 경험 카운트

**파일**: `ai/confidence/MasteryTracker.java` (신규)

**목표**:
- 행동별 경험 카운트 추적
- `recordAction(String actionType)` → 카운트 증가
- `getCount(String actionType)` → int
- `getLevel(String actionType)` → NOVICE/APPRENTICE/SKILLED/EXPERT

**추가 클래스/메서드**:
```
enum MasteryLevel { NOVICE, APPRENTICE, SKILLED, EXPERT }
static final int[] THRESHOLDS = {10, 50, 150}
Map<String, Integer> actionCounts
void recordAction(String actionType)
int getCount(String actionType) → int
MasteryLevel getLevel(String actionType) → MasteryLevel
```

**테스트** (`ai/confidence/MasteryTrackerTest.java`):
1. "mining" 10회 → APPRENTICE
2. "mining" 50회 → SKILLED
3. "combat" 0회 → NOVICE

---

### C-09. 숙련도 → 실수율 감소

**파일**: `ai/confidence/MasteryMistakeReduction.java` (신규)

**목표**:
- 경험 10회 이상 → 실수 확률 반감
- `getAdjustedMistakeRate(double baseRate, int experienceCount)` → double
- 공식: baseRate * (0.5 ^ (experienceCount / 10)), 최소 0.002

**추가 클래스/메서드**:
```
static final double MIN_MISTAKE_RATE = 0.002
static final int HALVING_INTERVAL = 10
double getAdjustedMistakeRate(double baseRate, int experienceCount) → double
```

**테스트** (`ai/confidence/MasteryMistakeReductionTest.java`):
1. baseRate=0.02, exp=0 → 0.02
2. baseRate=0.02, exp=10 → 0.01
3. baseRate=0.02, exp=100 → MIN_MISTAKE_RATE

---

### C-10. 숙련도 보고 status code

**파일**: `ai/confidence/MasteryStatusEmitter.java` (신규)

**목표**:
- `"confidence:level=0.75:mastery=mining:12"` 형식 status code
- `emitStatus(double confidence, String topMastery, int masteryCount)` → String

**추가 클래스/메서드**:
```
String emitStatus(double confidence, String topMastery, int masteryCount) → String
String emitMasteryLevelUp(String actionType, MasteryLevel newLevel) → String
```

**테스트** (`ai/confidence/MasteryStatusEmitterTest.java`):
1. confidence=0.75, mastery="mining", count=12 → 형식 확인
2. emitMasteryLevelUp("combat", SKILLED) → 형식 확인
3. null mastery → 안전 처리

---

## D. 음성 감정 연동 (13개)

### D-01. VoiceReplyRequest에 EmotionState 전달

**파일**: `voice/VoiceReplyRequest.java` (수정)

**목표**:
- VoiceReplyRequest에 EmotionState 필드 추가
- 생성자/빌더에 감정 파라미터 추가

**테스트** (`voice/VoiceReplyRequestTest.java`):
1. HAPPY 감정 → request에 emotion=HAPPY 포함
2. null 감정 → 기본 CALM
3. 직렬화 시 감정 포함

---

### D-02. HAPPY → TTS speed 1.3, voice "shimmer"

**파일**: `voice/EmotionVoiceAdapter.java` (수정)

**목표**:
- HAPPY 감정 → TTS speed 1.3, voice "shimmer"
- `getVoiceParams(EmotionState.HAPPY)` → speed=1.3, voice="shimmer"

**테스트** (`voice/EmotionVoiceAdapterTest.java`):
1. HAPPY → speed=1.3, voice="shimmer"
2. 기본 voice 확인

---

### D-03. SAD → TTS speed 1.0, voice "echo"

**파일**: `voice/EmotionVoiceAdapter.java` (수정)

**목표**:
- SAD 감정 → TTS speed 1.0, voice "echo"

**테스트** (`voice/EmotionVoiceAdapterTest.java`):
1. SAD → speed=1.0, voice="echo"

---

### D-04. ALERT → TTS speed 1.5, 짧은 문장

**파일**: `voice/EmotionVoiceAdapter.java` (수정)

**목표**:
- ALERT → speed 1.5, maxChars 36 (기본 72의 절반)
- `getMaxChars(EmotionState state)` → int

**추가 클래스/메서드**:
```
static final int ALERT_MAX_CHARS = 36
static final int DEFAULT_MAX_CHARS = 72
int getMaxChars(EmotionState state) → int
```

**테스트** (`voice/EmotionVoiceAdapterTest.java`):
1. ALERT → maxChars=36
2. CALM → maxChars=72

---

### D-05. TIRED → TTS speed 0.9

**파일**: `voice/EmotionVoiceAdapter.java` (수정)

**목표**:
- TIRED → speed 0.9, voice "alloy" (기본)

**테스트** (`voice/EmotionVoiceAdapterTest.java`):
1. TIRED → speed=0.9

---

### D-06. 전투 시작 대사 트리거

**파일**: `voice/CombatVoiceTrigger.java` (신규)

**목표**:
- CombatController에서 전투 시작 시 음성 대사 트리거
- `onCombatStart(PersonalityType personality)` → status code
- BRAVE: "combat:voice=battle_cry", CAUTIOUS: "combat:voice=cautious_engage"

**추가 클래스/메서드**:
```
String onCombatStart(PersonalityType personality) → String
String onCombatVictory(PersonalityType personality) → String
String onCombatRetreat(PersonalityType personality) → String
```

**테스트** (`voice/CombatVoiceTriggerTest.java`):
1. BRAVE 전투 시작 → "combat:voice=battle_cry"
2. CAUTIOUS 전투 시작 → "combat:voice=cautious_engage"
3. null personality → 기본 코드

---

### D-07. 전투 승리 대사 트리거

**파일**: `voice/CombatVoiceTrigger.java` (수정)

**목표**:
- 전투 승리 시 음성 대사 트리거
- `onCombatVictory(PersonalityType personality)` → status code
- BRAVE: "combat:voice=victory_shout", LOYAL: "combat:voice=protect_success"

**테스트** (`voice/CombatVoiceTriggerTest.java`):
1. BRAVE 승리 → "combat:voice=victory_shout"
2. LOYAL 승리 → "combat:voice=protect_success"

---

### D-08. 전투 패배/후퇴 대사 트리거

**파일**: `voice/CombatVoiceTrigger.java` (수정)

**목표**:
- 후퇴 시 음성 대사 트리거
- `onCombatRetreat(PersonalityType personality)` → status code

**테스트** (`voice/CombatVoiceTriggerTest.java`):
1. BRAVE 후퇴 → "combat:voice=reluctant_retreat"
2. CAUTIOUS 후퇴 → "combat:voice=wise_retreat"

---

### D-09. idle 중얼거림 (BORED 상태에서 300틱마다)

**파일**: `voice/IdleMumbleController.java` (신규)

**목표**:
- BORED 상태에서 300틱마다 중얼거림 status code
- `tick(EmotionState emotion, long currentTick)` → Optional<String>
- `MUMBLE_INTERVAL = 300`

**추가 클래스/메서드**:
```
static final long MUMBLE_INTERVAL = 300
long lastMumbleTick = 0
Optional<String> tick(EmotionState emotion, long currentTick) → Optional<String>
```

**테스트** (`voice/IdleMumbleControllerTest.java`):
1. BORED + 300틱 경과 → status code 반환
2. CALM + 300틱 경과 → Optional.empty()
3. BORED + 100틱 경과 → Optional.empty()

---

### D-10. 위험 경고 음성 (AFRAID 전이 시)

**파일**: `voice/DangerWarningVoice.java` (신규)

**목표**:
- AFRAID 전이 시 자동 위험 경고 음성 발행
- `onAfraid(String trigger)` → status code
- `"voice:danger_warning:trigger=<trigger>"`

**추가 클래스/메서드**:
```
String onAfraid(String trigger) → String
boolean shouldWarn(EmotionState newState) → boolean  // AFRAID일 때만
```

**테스트** (`voice/DangerWarningVoiceTest.java`):
1. AFRAID + "low_health" → "voice:danger_warning:trigger=low_health"
2. shouldWarn(AFRAID) → true
3. shouldWarn(ALERT) → false

---

### D-11. 발견 보고 음성 (희귀 아이템/몹 발견)

**파일**: `voice/DiscoveryVoice.java` (신규)

**목표**:
- 희귀 아이템/몹 발견 시 자동 음성 보고
- `onDiscovery(String discoveryType, String target)` → status code
- `"voice:discovery:<type>=<target>"`

**추가 클래스/메서드**:
```
static final Set<String> NOTABLE_DISCOVERIES = Set.of("diamond_ore", "ancient_debris", "spawner", "village", "stronghold")
String onDiscovery(String discoveryType, String target) → String
boolean isNotable(String target) → boolean
```

**테스트** (`voice/DiscoveryVoiceTest.java`):
1. "diamond_ore" → notable + status code
2. "dirt" → isNotable=false
3. onDiscovery("block", "ancient_debris") → 형식 확인

---

### D-12. 말할 때 고개 끄덕임 (pitch ±5도, 10틱 주기)

**파일**: `voice/HeadNodController.java` (신규)

**목표**:
- TTS 재생 중 고개 끄덕임 애니메이션 (pitch 변경)
- `tick(boolean isSpeaking, long currentTick)` → Optional<Float> (pitch 변경값)
- `NOD_AMPLITUDE = 5.0f`, `NOD_PERIOD = 10` 틱

**추가 클래스/메서드**:
```
static final float NOD_AMPLITUDE = 5.0f
static final int NOD_PERIOD = 10
Optional<Float> tick(boolean isSpeaking, long currentTick) → Optional<Float>
float calculatePitch(long tickInCycle) → float  // sin파 기반 ±5도
```

**테스트** (`voice/HeadNodControllerTest.java`):
1. isSpeaking=true, tick=0 → pitch 값 반환
2. isSpeaking=false → Optional.empty()
3. tick=5 (반주기) → 반대 방향 pitch

---

### D-13. 이름태그 감정 색상 (getDisplayName 오버라이드)

**파일**: `entity/CompanionEntity.java` (수정)

**목표**:
- 감정에 따라 이름태그 색상 변경
- AFRAID/ALERT → Formatting.RED, HAPPY/EXCITED → Formatting.GREEN, BORED/TIRED → Formatting.YELLOW
- CALM/SAD → Formatting.WHITE (기본)
- `getDisplayName()` 오버라이드

**추가 클래스/메서드**:
```
// CompanionEntity
@Override Text getDisplayName()
Formatting getEmotionColor(EmotionState state) → Formatting
```

**테스트** (`entity/CompanionEntityNameTagTest.java`):
1. AFRAID → RED
2. HAPPY → GREEN
3. CALM → WHITE

---

## 공통 규칙 재확인

1. **status code만**: 컨트롤러에서 자연어 문자열 직접 삽입 금지. 모든 상태 전달은 `controller:category:detail` 형식 status code
2. **RegistryLexicon**: synonym→canonical ID 매핑만 담당. 비즈니스 로직 없음
3. **하드코딩 금지**: 모든 임계값은 `static final` 상수 선언
4. **테스트**: 각 작업당 최소 2-3개. 순수 단위 테스트 우선 (Minecraft 서버 mock 없이 작동하는 테스트)
5. **빌드**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 작업 완료 체크리스트

- [ ] A-01. EmotionState enum 완전 정의
- [ ] A-02. EmotionController 클래스
- [ ] A-03. 체력 < 30% → AFRAID 자동 전이
- [ ] A-04. 적 감지 → ALERT 전이
- [ ] A-05. 목표 달성 → EXCITED
- [ ] A-06. 300초 idle → BORED
- [ ] A-07. 장시간 작업(600틱) → TIRED
- [ ] A-08. 감정 지속시간 관리 (만료 → CALM)
- [ ] A-09. 감정 → 이동속도 영향
- [ ] A-10. 감정 → TTS voice 파라미터 연동
- [ ] A-11. 감정 → AgentContextBuilder에 current_emotion 추가
- [ ] A-12. 감정 NBT 직렬화
- [ ] A-13. 감정 변화 시 status code 발행
- [ ] A-14. 감정 파티클: ServerWorld.spawnParticles()
- [ ] A-15. 감정 안정화: 플레이어 근처 60초 → CALM
- [ ] B-01. PersonalityType enum 정의
- [ ] B-02. CompanionEntity에 personalityType 필드 + NBT
- [ ] B-03. 소환 시 랜덤 부여
- [ ] B-04. BRAVE → 전투 진입 지연 0초, 후퇴 임계값 20%
- [ ] B-05. CAUTIOUS → 전투 진입 지연 40틱, 후퇴 임계값 50%
- [ ] B-06. CURIOUS → wander 빈도 2배, 탐색 범위 1.5배
- [ ] B-07. LOYAL → trust 1.5배, 추적 거리 짧음
- [ ] B-08. 개성 → IdleBehaviorController 행동 편향
- [ ] B-09. 개성 → CombatController 전투 스타일 편향
- [ ] B-10. 개성 → 대화 톤 변화
- [ ] B-11. 개성 정보 AgentContextBuilder에 포함
- [ ] B-12. 개성 소개 (첫 만남 시 성격 힌트)
- [ ] C-01. ConfidenceTracker 클래스
- [ ] C-02. 성공 +0.05, 실패 -0.1
- [ ] C-03. confidence > 0.7 → 빠른 행동
- [ ] C-04. confidence < 0.3 → 확인 요청 빈도↑
- [ ] C-05. confidence → AgentContextBuilder에 포함
- [ ] C-06. confidence NBT 직렬화
- [ ] C-07. confidence → 전투 결정 영향
- [ ] C-08. 숙련도 시스템: 행동별 경험 카운트
- [ ] C-09. 숙련도 → 실수율 감소
- [ ] C-10. 숙련도 보고 status code
- [ ] D-01. VoiceReplyRequest에 EmotionState 전달
- [ ] D-02. HAPPY → TTS speed 1.3, voice "shimmer"
- [ ] D-03. SAD → TTS speed 1.0, voice "echo"
- [ ] D-04. ALERT → TTS speed 1.5, 짧은 문장
- [ ] D-05. TIRED → TTS speed 0.9
- [ ] D-06. 전투 시작 대사 트리거
- [ ] D-07. 전투 승리 대사 트리거
- [ ] D-08. 전투 패배/후퇴 대사 트리거
- [ ] D-09. idle 중얼거림 (BORED 300틱마다)
- [ ] D-10. 위험 경고 음성 (AFRAID 전이 시)
- [ ] D-11. 발견 보고 음성 (희귀 아이템/몹)
- [ ] D-12. 말할 때 고개 끄덕임
- [ ] D-13. 이름태그 감정 색상
- [ ] 모든 50개 작업이 위 명세대로 구현됨
- [ ] 각 작업당 최소 2-3개 테스트 케이스 통과
- [ ] `./gradlew test` 전체 통과
- [ ] `coordination/STATE.md` Phase 49 열 업데이트

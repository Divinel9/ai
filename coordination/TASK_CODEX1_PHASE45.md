# TASK_CODEX1_PHASE45 — 대형 지시서 (50개 작업)

> **소유권**: `combat/*`, `dialogue/*`, `voice/*`, `relationship/*`, `ai/*`
> **금지**: 자연어 문자열 직접 삽입 금지(status code만), NLU 황금 테스트셋 추가 없음, 절대 하드코딩 금지
> **빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
> **절대 하드코딩 금지** — 임계값/상수는 `static final` 상수로 선언
> **각 기능은 테스트 코드로 검증** (최소 2-3개 테스트 케이스)

---

## 최종 목표

이 모드의 AI 동반자가 마치 사람이 플레이하는 것처럼 보이도록:
- **변칙성**: 매번 똑같이 행동하지 않음 (확률적 편차, 개성별 편향)
- **자율성**: 플레이어 지시 없이도 스스로 판단하고 행동
- **실수와 학습**: 가끔 실수하고 개선하는 패턴 (경험 누적)
- **감정 전이**: 상황에 따라 감정이 변하고 행동에 반영

---

## A. 개성 시스템 (Personality) (12가지)

### A-01. PersonalityType enum 정의

**파일**: `ai/personality/PersonalityType.java` (신규)

**목표**:
- `PersonalityType` enum: `BRAVE`, `CAUTIOUS`, `CURIOUS`, `LOYAL`
- 소환 시 랜덤 부여 (`randomPersonality()`)
- 각 타입에 설명 태그 (`getTag()` → `"personality:type=brave"` 등)

**추가 클래스/메서드**:
```
enum PersonalityType { BRAVE, CAUTIOUS, CURIOUS, LOYAL }
PersonalityType.randomPersonality() → PersonalityType  // Random 기반
PersonalityType.getTag() → String  // "personality:type=<lowercase>"
PersonalityType.fromString(String name) → Optional<PersonalityType>
```

**테스트** (`ai/personality/PersonalityTypeTest.java`):
1. randomPersonality() 100회 호출 → 4가지 모두 최소 1회 등장
2. getTag() → "personality:type=brave" 등 형식 정확
3. fromString("curious") → CURIOUS, fromString("unknown") → empty

---

### A-02. 개성별 전투 행동 편향

**파일**: `ai/personality/PersonalityCombatBias.java` (신규)

**목표**:
- 개성에 따라 전투 행동 편향값 반환
- `BRAVE`: 공격 가중치 1.5, 방어 가중치 0.7, 후퇴 임계값 20% HP
- `CAUTIOUS`: 공격 가중치 0.7, 방어 가중치 1.5, 후퇴 임계값 50% HP
- `CURIOUS`/`LOYAL`: 균형 (1.0/1.0, 30%)
- `getCombatBias(PersonalityType type)` → `CombatBias` record

**추가 클래스/메서드**:
```
record CombatBias(double attackWeight, double defenseWeight, double retreatThreshold)
static final double BRAVE_ATTACK = 1.5
static final double BRAVE_DEFENSE = 0.7
static final double BRAVE_RETREAT = 0.2
static final double CAUTIOUS_ATTACK = 0.7
static final double CAUTIOUS_DEFENSE = 1.5
static final double CAUTIOUS_RETREAT = 0.5
CombatBias getCombatBias(PersonalityType type) → CombatBias
```

**테스트** (`ai/personality/PersonalityCombatBiasTest.java`):
1. BRAVE → attackWeight=1.5, retreatThreshold=0.2
2. CAUTIOUS → defenseWeight=1.5, retreatThreshold=0.5
3. CURIOUS → 균형 값 (1.0, 1.0, 0.3)

---

### A-03. 개성별 대화 스타일

**파일**: `ai/personality/PersonalityDialogueStyle.java` (신규)

**목표**:
- 개성별 대화 스타일 코드 반환
- `CURIOUS`: 질문 빈도 높음 → `"dialogue:style=inquisitive"`
- `LOYAL`: 플레이어 중심 → `"dialogue:style=devoted"`
- `BRAVE`: 자신감 → `"dialogue:style=confident"`
- `CAUTIOUS`: 신중함 → `"dialogue:style=careful"`
- `getDialogueStyle(PersonalityType type)` → status code

**추가 클래스/메서드**:
```
String getDialogueStyle(PersonalityType type) → String
static final double CURIOUS_QUESTION_RATE = 0.4  // 40% 확률로 질문형
static final double DEFAULT_QUESTION_RATE = 0.1
double getQuestionRate(PersonalityType type) → double
```

**테스트** (`ai/personality/PersonalityDialogueStyleTest.java`):
1. CURIOUS → "dialogue:style=inquisitive"
2. LOYAL → "dialogue:style=devoted"
3. CURIOUS questionRate=0.4, BRAVE questionRate=0.1

---

### A-04. 개성별 idle 행동

**파일**: `ai/personality/PersonalityIdleBehavior.java` (신규)

**목표**:
- 개성에 따라 idle 시 선호 행동 반환
- `CURIOUS`: 탐색(explore) 60%, 관찰(observe) 30%, 대기(wait) 10%
- `CAUTIOUS`: 대기(wait) 60%, 관찰(observe) 30%, 탐색(explore) 10%
- `BRAVE`: 순찰(patrol) 50%, 탐색(explore) 30%, 대기(wait) 20%
- `LOYAL`: 따라가기(follow) 60%, 대기(wait) 30%, 관찰(observe) 10%
- `selectIdleAction(PersonalityType type, Random rng)` → 행동 코드

**추가 클래스/메서드**:
```
String selectIdleAction(PersonalityType type, Random rng) → String  // "idle:explore" 등
Map<String, Double> getIdleWeights(PersonalityType type) → Map<String, Double>
```

**테스트** (`ai/personality/PersonalityIdleBehaviorTest.java`):
1. CURIOUS + 고정 시드 → 탐색 비율이 대기보다 높음 (1000회 시뮬)
2. CAUTIOUS + 고정 시드 → 대기 비율이 탐색보다 높음
3. 모든 PersonalityType에 대해 가중치 합이 1.0

---

### A-05. 개성 NBT 직렬화

**파일**: `ai/personality/PersonalityData.java` (신규)

**목표**:
- 동반자의 개성 정보를 NBT로 저장/로드
- `PersonalityData`: PersonalityType + 생성 시각(gameTick) 포함
- `writeNbt(NbtCompound nbt)` / `readNbt(NbtCompound nbt)`
- NBT 키: `"personality_type"`, `"personality_assigned_tick"`

**추가 클래스/메서드**:
```
class PersonalityData {
    PersonalityType type
    long assignedTick
    PersonalityData(PersonalityType type, long assignedTick)
    void writeNbt(NbtCompound nbt)
    static PersonalityData readNbt(NbtCompound nbt)
}
```

**테스트** (`ai/personality/PersonalityDataTest.java`):
1. writeNbt → readNbt 라운드트립 → type, assignedTick 보존
2. 빈 NBT → readNbt → null 또는 기본값 (BRAVE, tick=0)
3. 잘못된 type 문자열 → 기본값 적용

---

### A-06. 개성 변화 (경험에 의한 경향 강화)

**파일**: `ai/personality/PersonalityEvolution.java` (신규)

**목표**:
- 장기간 전투 경험 → BRAVE 경향 강화
- 장기간 탐색 경험 → CURIOUS 경향 강화
- `recordExperience(String experienceType)` → 내부 카운터 증가
- `evaluateEvolution()` → 개성 변화 여부 + 새 PersonalityType (임계값: `EVOLUTION_THRESHOLD = 100`)
- 개성 변화 시 status code: `"personality:evolved:from=cautious:to=brave"`

**추가 클래스/메서드**:
```
static final int EVOLUTION_THRESHOLD = 100
Map<String, Integer> experienceCounts
void recordExperience(String experienceType)  // "combat", "explore", "follow", "defend"
Optional<PersonalityType> evaluateEvolution(PersonalityType current) → Optional<PersonalityType>
```

**테스트** (`ai/personality/PersonalityEvolutionTest.java`):
1. "combat" 100회 → CAUTIOUS에서 BRAVE로 진화 제안
2. "combat" 50회 → 아직 진화 안 됨
3. 이미 BRAVE인데 "combat" 100회 → 변화 없음 (Optional.empty)

---

### A-07. 개성 → RelationshipState 영향

**파일**: `ai/personality/PersonalityRelationshipModifier.java` (신규)

**목표**:
- 개성이 관계 형성 속도에 영향
- `LOYAL`: trust 증가 속도 1.5배, `CAUTIOUS`: trust 증가 속도 0.7배
- `BRAVE`/`CURIOUS`: 기본 1.0배
- `getTrustModifier(PersonalityType type)` → double 배율

**추가 클래스/메서드**:
```
static final double LOYAL_TRUST_MODIFIER = 1.5
static final double CAUTIOUS_TRUST_MODIFIER = 0.7
static final double DEFAULT_TRUST_MODIFIER = 1.0
double getTrustModifier(PersonalityType type) → double
int applyModifier(PersonalityType type, int baseTrustGain) → int  // (int)(baseTrustGain * modifier)
```

**테스트** (`ai/personality/PersonalityRelationshipModifierTest.java`):
1. LOYAL + baseTrustGain=10 → 15
2. CAUTIOUS + baseTrustGain=10 → 7
3. BRAVE + baseTrustGain=10 → 10

---

### A-08. 개성 표현 status code

**파일**: `ai/personality/PersonalityStatusEmitter.java` (신규)

**목표**:
- 개성 관련 상태를 status code로 발행
- 포맷: `"personality:trait=<type>:influence=<behavior>"`
- 예: `"personality:trait=curious:influence=explore"`
- `emit(PersonalityType type, String currentBehavior)` → status code 문자열

**추가 클래스/메서드**:
```
String emit(PersonalityType type, String currentBehavior) → String
String emitSummary(PersonalityType type) → String  // "personality:summary:type=brave:trust_mod=1.0"
```

**테스트** (`ai/personality/PersonalityStatusEmitterTest.java`):
1. CURIOUS + "explore" → "personality:trait=curious:influence=explore"
2. BRAVE + "attack" → "personality:trait=brave:influence=attack"
3. emitSummary(LOYAL) → "personality:summary:type=loyal:trust_mod=1.5" 형식

---

### A-09. 개성별 위험 판단 임계값

**파일**: `ai/personality/PersonalityRiskThreshold.java` (신규)

**목표**:
- 개성에 따라 위험 판단 기준이 다름
- `BRAVE`: 적 3마리까지 교전, `CAUTIOUS`: 적 1마리만 교전
- `CURIOUS`: 적 2마리 + 미지 적도 일단 접근, `LOYAL`: 플레이어 동행 시 2마리, 혼자면 1마리
- `getMaxEngageCount(PersonalityType type, boolean withPlayer)` → int

**추가 클래스/메서드**:
```
static final int BRAVE_MAX_ENGAGE = 3
static final int CAUTIOUS_MAX_ENGAGE = 1
static final int CURIOUS_MAX_ENGAGE = 2
static final int LOYAL_WITH_PLAYER = 2
static final int LOYAL_ALONE = 1
int getMaxEngageCount(PersonalityType type, boolean withPlayer) → int
boolean shouldEngage(PersonalityType type, int enemyCount, boolean withPlayer) → boolean
```

**테스트** (`ai/personality/PersonalityRiskThresholdTest.java`):
1. BRAVE, 적 3마리 → shouldEngage=true
2. CAUTIOUS, 적 2마리 → shouldEngage=false
3. LOYAL, 플레이어 동행, 적 2마리 → true; 혼자, 적 2마리 → false

---

### A-10. 개성 정보 AgentContextBuilder에 포함

**파일**: `ai/personality/PersonalityContextProvider.java` (신규), `ai/AgentContextBuilder.java` (수정)

**목표**:
- AgentContextBuilder에 개성 정보를 컨텍스트로 주입
- `PersonalityContextProvider.buildContext(PersonalityData data)` → Map<String, String>
- 키: `"personality_type"`, `"personality_trust_modifier"`, `"personality_combat_bias"`
- AgentContextBuilder에서 호출하여 LLM 프롬프트에 포함

**추가 클래스/메서드**:
```
Map<String, String> buildContext(PersonalityData data) → Map<String, String>
String toContextString(PersonalityData data) → String  // 한 줄 요약
```

**테스트** (`ai/personality/PersonalityContextProviderTest.java`):
1. BRAVE → context에 "personality_type"="brave" 포함
2. LOYAL → "personality_trust_modifier"="1.5" 포함
3. toContextString → "personality:brave|trust_mod:1.0|combat:aggressive" 형식

---

### A-11. 개성 소개 (처음 만날 때 성격 힌트)

**파일**: `ai/personality/PersonalityIntroduction.java` (신규)

**목표**:
- 첫 만남 시 개성 힌트를 status code로 발행
- `BRAVE` → `"personality:intro:hint=fearless"`
- `CAUTIOUS` → `"personality:intro:hint=careful"`
- `CURIOUS` → `"personality:intro:hint=inquisitive"`
- `LOYAL` → `"personality:intro:hint=devoted"`
- 1회만 발행 (이후 `introduced=true` 플래그)

**추가 클래스/메서드**:
```
boolean introduced  // 기본 false
Optional<String> tryIntroduce(PersonalityType type) → Optional<String>
boolean isIntroduced() → boolean
void reset()
```

**테스트** (`ai/personality/PersonalityIntroductionTest.java`):
1. 첫 호출 → status code 반환
2. 두 번째 호출 → Optional.empty()
3. reset() 후 다시 호출 → status code 반환

---

### A-12. 개성 충돌 표현

**파일**: `ai/personality/PersonalityConflict.java` (신규)

**목표**:
- 개성과 상황이 충돌할 때 내부 갈등 표현
- BRAVE인데 체력 20% 이하 → `"personality:conflict:brave_but_endangered"`
- CAUTIOUS인데 플레이어가 돌격 → `"personality:conflict:cautious_but_must_follow"`
- LOYAL인데 플레이어가 위험한 곳으로 → `"personality:conflict:loyal_but_dangerous"`
- `evaluateConflict(PersonalityType type, String situation)` → Optional<String>

**추가 클래스/메서드**:
```
static final double BRAVE_DANGER_HP = 0.2
Optional<String> evaluateConflict(PersonalityType type, String situation) → Optional<String>
List<String> getConflictHistory() → List<String>  // 최근 5개 갈등 기록
```

**테스트** (`ai/personality/PersonalityConflictTest.java`):
1. BRAVE + "low_health" → "personality:conflict:brave_but_endangered"
2. CAUTIOUS + "player_charging" → "personality:conflict:cautious_but_must_follow"
3. BRAVE + "safe" → Optional.empty() (갈등 없음)

---

## B. 실수와 학습 시스템 (13가지)

### B-01. 잘못된 블록 채굴 (확률적 실수)

**파일**: `ai/mistake/MiningMistakeSimulator.java` (신규)

**목표**:
- 채굴 시 `MISTAKE_RATE = 0.02` (2%) 확률로 잘못된 블록 채굴
- 실수 발생 → status code: `"mistake:mining:wrong_block:intended=<target>:actual=<actual>"`
- 실수 직후 자동 수정 행동 트리거 (`shouldCorrect() = true`)

**추가 클래스/메서드**:
```
static final double MISTAKE_RATE = 0.02
boolean rollMistake(Random rng) → boolean
String generateMistakeCode(String intendedBlock, String actualBlock) → String
boolean shouldCorrect() → boolean  // 실수 후 항상 true
```

**테스트** (`ai/mistake/MiningMistakeSimulatorTest.java`):
1. 고정 시드(실수 발생) → rollMistake=true
2. 고정 시드(정상) → rollMistake=false
3. 실수 후 generateMistakeCode 형식 확인

---

### B-02. 길을 헤맴 (경로 탐색 실패 시뮬레이션)

**파일**: `ai/mistake/PathLostSimulator.java` (신규)

**목표**:
- 경로 탐색 시 `PATH_LOST_RATE = 0.03` (3%) 확률로 길을 잃음
- 길을 잃으면 `WANDER_DURATION = 60` 틱 동안 랜덤 이동
- 이후 재탐색 시작 → `"mistake:pathing:lost:duration=<ticks>:recovered=true"`

**추가 클래스/메서드**:
```
static final double PATH_LOST_RATE = 0.03
static final int WANDER_DURATION = 60
boolean rollPathLost(Random rng) → boolean
boolean isWandering() → boolean
void startWandering(long currentTick)
boolean checkRecovery(long currentTick) → boolean
```

**테스트** (`ai/mistake/PathLostSimulatorTest.java`):
1. startWandering(100) → checkRecovery(159)=false, checkRecovery(160)=true
2. 고정 시드 → rollPathLost 확률 확인
3. isWandering 상태 전환 확인

---

### B-03. 처음 보는 몹에 망설임

**파일**: `ai/mistake/FirstEncounterHesitation.java` (신규)

**목표**:
- 첫 조우 몹에 `HESITATION_TICKS = 20` (1초) 지연
- `isFirstEncounter(String mobType)` → 이전에 조우한 적 없으면 true
- 조우 기록 저장 (`Set<String> encounteredMobs`)
- status code: `"mistake:hesitation:first_encounter:mob=<type>"`

**추가 클래스/메서드**:
```
static final int HESITATION_TICKS = 20
Set<String> encounteredMobs
boolean isFirstEncounter(String mobType) → boolean
void recordEncounter(String mobType)
int getHesitationTicks(String mobType) → int  // 첫 조우면 20, 아니면 0
```

**테스트** (`ai/mistake/FirstEncounterHesitationTest.java`):
1. "zombie" 첫 조우 → hesitationTicks=20
2. "zombie" 두 번째 → hesitationTicks=0
3. "skeleton" 첫 조우 (zombie 이후) → hesitationTicks=20

---

### B-04. 실수 반복 확률 감소 (학습 곡선)

**파일**: `ai/mistake/MistakeLearningCurve.java` (신규)

**목표**:
- 같은 유형의 실수를 할 때마다 확률 감소
- 공식: `currentRate = baseRate * (DECAY_FACTOR ^ mistakeCount)`, `DECAY_FACTOR = 0.7`
- 최소 확률: `MIN_MISTAKE_RATE = 0.002`
- `getAdjustedRate(String mistakeType, double baseRate)` → double

**추가 클래스/메서드**:
```
static final double DECAY_FACTOR = 0.7
static final double MIN_MISTAKE_RATE = 0.002
Map<String, Integer> mistakeCounts
void recordMistake(String mistakeType)
double getAdjustedRate(String mistakeType, double baseRate) → double
```

**테스트** (`ai/mistake/MistakeLearningCurveTest.java`):
1. 실수 0회 → baseRate 그대로
2. 실수 3회 → baseRate * 0.7^3 = ~0.343 * baseRate
3. 실수 20회 → MIN_MISTAKE_RATE 이하로 내려가지 않음

---

### B-05. 플레이어에게 물어보기

**파일**: `ai/mistake/ConfirmationRequest.java` (신규)

**목표**:
- 불확실한 상황에서 플레이어에게 확인 요청
- status code: `"dialogue:confirm_request:action=<action>:target=<target>"`
- 예: `"dialogue:confirm_request:action=mine:target=diamond_ore"`
- `shouldAsk(double confidence)` → confidence < `ASK_THRESHOLD = 0.6` 이면 true

**추가 클래스/메서드**:
```
static final double ASK_THRESHOLD = 0.6
boolean shouldAsk(double confidence) → boolean
String generateRequest(String action, String target) → String
```

**테스트** (`ai/mistake/ConfirmationRequestTest.java`):
1. confidence=0.5 → shouldAsk=true
2. confidence=0.8 → shouldAsk=false
3. generateRequest("mine","diamond_ore") → 형식 확인

---

### B-06. 자신감 시스템

**파일**: `ai/mistake/ConfidenceSystem.java` (신규)

**목표**:
- 성공 연속 → 자신감 증가, 실패 → 감소
- `confidence` 값: 0.0~1.0, 초기 `INITIAL_CONFIDENCE = 0.5`
- 성공: `+SUCCESS_BOOST = 0.05`, 실패: `-FAILURE_PENALTY = 0.1`
- 자신감 높으면 행동 속도 보너스: `getSpeedMultiplier()` = 0.8 + confidence * 0.4

**추가 클래스/메서드**:
```
static final double INITIAL_CONFIDENCE = 0.5
static final double SUCCESS_BOOST = 0.05
static final double FAILURE_PENALTY = 0.1
double confidence
void recordSuccess()
void recordFailure()
double getConfidence() → double
double getSpeedMultiplier() → double
```

**테스트** (`ai/mistake/ConfidenceSystemTest.java`):
1. 초기값 0.5 → 성공 3회 → 0.65
2. 실패 1회 → 0.55 (0.65 - 0.1)
3. getSpeedMultiplier at 0.5 → 1.0 (0.8 + 0.5*0.4)

---

### B-07. 자신감 낮을 때 확인 요청 빈도 증가

**파일**: `ai/mistake/ConfidenceBasedAsking.java` (신규)

**목표**:
- 자신감이 낮을수록 플레이어에게 확인 요청 빈도 증가
- `getAskRate(double confidence)` → 확인 요청 확률
- 공식: `askRate = (1.0 - confidence) * MAX_ASK_RATE`, `MAX_ASK_RATE = 0.5`
- confidence=0.0 → 50%, confidence=1.0 → 0%

**추가 클래스/메서드**:
```
static final double MAX_ASK_RATE = 0.5
double getAskRate(double confidence) → double
boolean shouldAskNow(double confidence, Random rng) → boolean
```

**테스트** (`ai/mistake/ConfidenceBasedAskingTest.java`):
1. confidence=0.0 → askRate=0.5
2. confidence=1.0 → askRate=0.0
3. confidence=0.5 → askRate=0.25

---

### B-08. 경험 레벨 시스템

**파일**: `ai/mistake/ExperienceLevel.java` (신규)

**목표**:
- 특정 행동 N회 수행 → 숙련도 레벨 증가
- 레벨: `NOVICE`(0~9), `APPRENTICE`(10~49), `SKILLED`(50~149), `EXPERT`(150+)
- `THRESHOLDS = [10, 50, 150]`
- `recordAction(String actionType)` → 카운트 증가 + 레벨 자동 갱신

**추가 클래스/메서드**:
```
enum Level { NOVICE, APPRENTICE, SKILLED, EXPERT }
static final int[] THRESHOLDS = {10, 50, 150}
Map<String, Integer> actionCounts
void recordAction(String actionType)
Level getLevel(String actionType) → Level
int getCount(String actionType) → int
```

**테스트** (`ai/mistake/ExperienceLevelTest.java`):
1. "mining" 10회 → APPRENTICE
2. "mining" 50회 → SKILLED
3. "combat" 0회 → NOVICE

---

### B-09. 숙련도 → 행동 속도/정확도 향상

**파일**: `ai/mistake/ProficiencyBonus.java` (신규)

**목표**:
- 숙련도 레벨에 따라 속도/정확도 보너스
- `NOVICE`: 속도 1.0x, 정확도 0.9
- `APPRENTICE`: 속도 1.1x, 정확도 0.95
- `SKILLED`: 속도 1.2x, 정확도 0.98
- `EXPERT`: 속도 1.3x, 정확도 0.99

**추가 클래스/메서드**:
```
double getSpeedBonus(ExperienceLevel.Level level) → double
double getAccuracyBonus(ExperienceLevel.Level level) → double
record ProficiencyStats(double speed, double accuracy)
ProficiencyStats getStats(ExperienceLevel.Level level) → ProficiencyStats
```

**테스트** (`ai/mistake/ProficiencyBonusTest.java`):
1. NOVICE → speed=1.0, accuracy=0.9
2. EXPERT → speed=1.3, accuracy=0.99
3. 모든 레벨에 대해 speed ≥ 1.0, accuracy ≤ 1.0

---

### B-10. 실수 기록 (MemorySystem 연동)

**파일**: `ai/mistake/MistakeMemoryRecorder.java` (신규)

**목표**:
- 실수 발생 시 MemorySystem에 기록
- 기록 형식: `"mistake:<type>:tick=<tick>:context=<context>"`
- 최근 `MAX_MISTAKE_RECORDS = 50`개 유지
- `record(String mistakeType, long tick, String context)` → 기록 추가

**추가 클래스/메서드**:
```
static final int MAX_MISTAKE_RECORDS = 50
record MistakeRecord(String type, long tick, String context)
void record(String mistakeType, long tick, String context)
List<MistakeRecord> getRecords() → List<MistakeRecord>
List<MistakeRecord> getByType(String mistakeType) → List<MistakeRecord>
```

**테스트** (`ai/mistake/MistakeMemoryRecorderTest.java`):
1. 기록 추가 후 getRecords()에 포함
2. 51개 기록 → 가장 오래된 것 제거, size=50
3. getByType("mining") → mining 관련 기록만 반환

---

### B-11. 실수 패턴 분석 → 자동 회피

**파일**: `ai/mistake/MistakePatternAnalyzer.java` (신규)

**목표**:
- 같은 유형 실수가 `PATTERN_THRESHOLD = 3`회 이상 → 자동 회피 등록
- `analyze(List<MistakeRecord> records)` → 회피해야 할 패턴 리스트
- 회피 등록 시 해당 행동에 추가 확인 단계 삽입
- status code: `"mistake:pattern_detected:type=<type>:count=<n>"`

**추가 클래스/메서드**:
```
static final int PATTERN_THRESHOLD = 3
List<String> analyze(List<MistakeRecord> records) → List<String>
boolean shouldAvoid(String mistakeType, List<MistakeRecord> records) → boolean
```

**테스트** (`ai/mistake/MistakePatternAnalyzerTest.java`):
1. "mining" 실수 3회 → analyze에 "mining" 포함
2. "mining" 실수 2회 → 포함 안 됨
3. "mining" 3회 + "pathing" 3회 → 둘 다 포함

---

### B-12. 신규 상황 인식

**파일**: `ai/mistake/NovelSituationDetector.java` (신규)

**목표**:
- 처음 방문하는 바이옴/구조물 감지
- `isNovel(String locationId)` → 이전에 방문한 적 없으면 true
- 방문 기록: `Set<String> visitedLocations`
- status code: `"observation:novel_location:id=<locationId>"`

**추가 클래스/메서드**:
```
Set<String> visitedLocations
boolean isNovel(String locationId) → boolean
void recordVisit(String locationId)
String emitNovelStatus(String locationId) → String
```

**테스트** (`ai/mistake/NovelSituationDetectorTest.java`):
1. "desert" 첫 방문 → isNovel=true
2. "desert" 두 번째 → isNovel=false
3. emitNovelStatus 형식 확인

---

### B-13. 학습 진행 보고

**파일**: `ai/mistake/LearningProgressReporter.java` (신규)

**목표**:
- 숙련도 레벨 변화 시 보고 status code 발행
- `"learning:progress:action=<type>:level=<level>:count=<n>"`
- `"learning:milestone:action=combat:reached=expert"`
- `checkAndReport(String actionType, ExperienceLevel.Level prev, ExperienceLevel.Level current)` → Optional<String>

**추가 클래스/메서드**:
```
Optional<String> checkAndReport(String actionType, ExperienceLevel.Level prev, ExperienceLevel.Level current) → Optional<String>
String generateMilestone(String actionType, ExperienceLevel.Level level) → String
```

**테스트** (`ai/mistake/LearningProgressReporterTest.java`):
1. NOVICE→APPRENTICE → status code 반환
2. APPRENTICE→APPRENTICE → Optional.empty()
3. milestone("combat", EXPERT) → 형식 확인

---

## C. 감정 전이 시스템 (12가지)

### C-01. EmotionState enum 확장

**파일**: `ai/emotion/EmotionState.java` (수정/확장)

**목표**:
- EmotionState 확장: `CALM`, `ALERT`, `EXCITED`, `TIRED`, `AFRAID`, `HAPPY`, `SAD`, `BORED`
- 각 감정에 기본 지속 시간 (`getDurationTicks()`)
- 각 감정에 우선순위 (`getPriority()` — AFRAID > ALERT > EXCITED > ...)

**추가 클래스/메서드**:
```
enum EmotionState { CALM, ALERT, EXCITED, TIRED, AFRAID, HAPPY, SAD, BORED }
int getDurationTicks() → int  // CALM=0(무한), ALERT=100, EXCITED=60*20, TIRED=120*20, AFRAID=30*20, HAPPY=90*20, SAD=60*20, BORED=0(무한)
int getPriority() → int  // AFRAID=7, ALERT=6, EXCITED=5, SAD=4, HAPPY=3, TIRED=2, BORED=1, CALM=0
```

**테스트** (`ai/emotion/EmotionStateTest.java`):
1. AFRAID.getPriority() > ALERT.getPriority()
2. EXCITED.getDurationTicks() == 1200 (60초 * 20틱)
3. CALM.getDurationTicks() == 0 (무한)

---

### C-02. 감정 전이 규칙

**파일**: `ai/emotion/EmotionTransitionRule.java` (신규)

**목표**:
- 상황(trigger)에 따른 감정 전이 규칙 정의
- `CALM→ALERT`: trigger="enemy_detected"
- `CALM→BORED`: trigger="idle_300s" (300초 idle)
- `ALERT→AFRAID`: trigger="overwhelming_enemies"
- `ALERT→EXCITED`: trigger="enemy_killed"
- `evaluateTransition(EmotionState current, String trigger)` → Optional<EmotionState>

**추가 클래스/메서드**:
```
static final int BORED_IDLE_SECONDS = 300
record TransitionRule(EmotionState from, String trigger, EmotionState to)
List<TransitionRule> rules  // 사전 정의
Optional<EmotionState> evaluateTransition(EmotionState current, String trigger) → Optional<EmotionState>
```

**테스트** (`ai/emotion/EmotionTransitionRuleTest.java`):
1. CALM + "enemy_detected" → ALERT
2. CALM + "idle_300s" → BORED
3. HAPPY + "enemy_detected" → ALERT (긴급 전이)

---

### C-03. 감정 지속 시간 관리

**파일**: `ai/emotion/EmotionTimer.java` (신규)

**목표**:
- 현재 감정의 시작 시각 추적, 지속 시간 초과 시 CALM으로 복귀
- `setEmotion(EmotionState state, long currentTick)` → 감정 설정
- `update(long currentTick)` → 만료 여부 확인 → 만료 시 CALM 반환
- CALM/BORED는 만료 없음 (durationTicks=0)

**추가 클래스/메서드**:
```
EmotionState currentEmotion
long startTick
void setEmotion(EmotionState state, long currentTick)
EmotionState update(long currentTick) → EmotionState  // 만료 시 CALM
EmotionState getCurrent() → EmotionState
long getElapsed(long currentTick) → long
```

**테스트** (`ai/emotion/EmotionTimerTest.java`):
1. EXCITED at tick=0, update(1199) → EXCITED, update(1200) → CALM
2. CALM at tick=0, update(999999) → CALM (만료 없음)
3. setEmotion으로 교체 시 타이머 리셋

---

### C-04. 감정 → 이동 속도 영향

**파일**: `ai/emotion/EmotionSpeedModifier.java` (신규)

**목표**:
- 감정에 따른 이동 속도 배율
- `EXCITED`: 1.2x, `TIRED`: 0.8x, `AFRAID`: 1.3x (도주 속도)
- `CALM`/`ALERT`/`HAPPY`/`SAD`/`BORED`: 1.0x
- `getSpeedMultiplier(EmotionState state)` → double

**추가 클래스/메서드**:
```
static final double EXCITED_SPEED = 1.2
static final double TIRED_SPEED = 0.8
static final double AFRAID_SPEED = 1.3
double getSpeedMultiplier(EmotionState state) → double
```

**테스트** (`ai/emotion/EmotionSpeedModifierTest.java`):
1. EXCITED → 1.2
2. TIRED → 0.8
3. CALM → 1.0

---

### C-05. 감정 → 대화 톤

**파일**: `ai/emotion/EmotionDialogueTone.java` (신규)

**목표**:
- 감정에 따른 대화 톤 status code
- `HAPPY` → `"emotion:tone=cheerful"`, `SAD` → `"emotion:tone=melancholy"`
- `BORED` → `"emotion:tone=listless"`, `AFRAID` → `"emotion:tone=trembling"`
- `ALERT` → `"emotion:tone=tense"`, `EXCITED` → `"emotion:tone=energetic"`

**추가 클래스/메서드**:
```
String getTone(EmotionState state) → String  // "emotion:tone=<tone>"
String getToneLabel(EmotionState state) → String  // "cheerful" 등
```

**테스트** (`ai/emotion/EmotionDialogueToneTest.java`):
1. HAPPY → "emotion:tone=cheerful"
2. AFRAID → "emotion:tone=trembling"
3. CALM → "emotion:tone=neutral"

---

### C-06. 감정 → 자율 행동

**파일**: `ai/emotion/EmotionAutonomousBehavior.java` (신규)

**목표**:
- 감정 상태에 따른 자율 행동 제안
- `BORED` → `"action:autonomous=explore"` (탐색)
- `AFRAID` → `"action:autonomous=seek_player"` (플레이어 근처로)
- `HAPPY` → `"action:autonomous=interact"` (상호작용 시도)
- `TIRED` → `"action:autonomous=rest"` (휴식)

**추가 클래스/메서드**:
```
String suggestAction(EmotionState state) → String
boolean isUrgent(EmotionState state) → boolean  // AFRAID=true, 나머지=false
```

**테스트** (`ai/emotion/EmotionAutonomousBehaviorTest.java`):
1. BORED → "action:autonomous=explore"
2. AFRAID → isUrgent=true
3. CALM → "action:autonomous=idle"

---

### C-07. 감정 시각 이펙트

**파일**: `ai/emotion/EmotionParticleEffect.java` (신규)

**목표**:
- 감정에 따른 파티클 이펙트 코드
- `HAPPY` → `"particle:heart"`, `ALERT` → `"particle:exclamation"`
- `SAD` → `"particle:raindrop"`, `AFRAID` → `"particle:sweat"`
- `EXCITED` → `"particle:sparkle"`, `TIRED` → `"particle:zzz"`

**추가 클래스/메서드**:
```
String getParticle(EmotionState state) → String  // "particle:<type>"
int getParticleRate(EmotionState state) → int  // 틱당 파티클 수 (HAPPY=1, EXCITED=2, 기본=0)
```

**테스트** (`ai/emotion/EmotionParticleEffectTest.java`):
1. HAPPY → "particle:heart"
2. ALERT → "particle:exclamation"
3. CALM → particleRate=0

---

### C-08. 감정 전파 (플레이어 상태 감지)

**파일**: `ai/emotion/EmotionContagion.java` (신규)

**목표**:
- 플레이어 상태에 따라 동반자 감정 영향
- 플레이어 공격받음 → 동반자 ALERT
- 플레이어 체력 낮음 → 동반자 AFRAID (보호 본능)
- `evaluateContagion(String playerEvent)` → Optional<EmotionState>

**추가 클래스/메서드**:
```
static final double PLAYER_LOW_HP_THRESHOLD = 0.3
Optional<EmotionState> evaluateContagion(String playerEvent) → Optional<EmotionState>
// playerEvent: "player_attacked", "player_low_hp", "player_eating", "player_idle"
```

**테스트** (`ai/emotion/EmotionContagionTest.java`):
1. "player_attacked" → ALERT
2. "player_low_hp" → AFRAID
3. "player_idle" → Optional.empty()

---

### C-09. 감정 기록

**파일**: `ai/emotion/EmotionHistoryRecorder.java` (신규)

**목표**:
- 감정 변화 이벤트를 기록
- 기록: `EmotionEvent(EmotionState from, EmotionState to, long tick, String trigger)`
- 최근 `MAX_EMOTION_HISTORY = 100`개 유지
- MemorySystem 연동용 직렬화

**추가 클래스/메서드**:
```
static final int MAX_EMOTION_HISTORY = 100
record EmotionEvent(EmotionState from, EmotionState to, long tick, String trigger)
void record(EmotionState from, EmotionState to, long tick, String trigger)
List<EmotionEvent> getHistory() → List<EmotionEvent>
List<EmotionEvent> getRecent(int count) → List<EmotionEvent>
```

**테스트** (`ai/emotion/EmotionHistoryRecorderTest.java`):
1. 기록 추가 후 getHistory()에 포함
2. 101개 기록 → size=100 (FIFO)
3. getRecent(5) → 최근 5개

---

### C-10. 감정 통계

**파일**: `ai/emotion/EmotionStatistics.java` (신규)

**목표**:
- 감정 비율 통계 계산
- `calculateDistribution(List<EmotionEvent> history)` → Map<EmotionState, Double> (비율)
- 예: HAPPY 40%, ALERT 30%, CALM 30%
- status code: `"emotion:stats:happy=40:alert=30:calm=30"`

**추가 클래스/메서드**:
```
Map<EmotionState, Double> calculateDistribution(List<EmotionEvent> history) → Map
String toStatusCode(Map<EmotionState, Double> distribution) → String
EmotionState getDominantEmotion(List<EmotionEvent> history) → EmotionState
```

**테스트** (`ai/emotion/EmotionStatisticsTest.java`):
1. HAPPY 4회, ALERT 3회, CALM 3회 → HAPPY=0.4
2. 빈 히스토리 → 빈 맵
3. getDominantEmotion → 가장 빈도 높은 감정

---

### C-11. 감정 영향 누적

**파일**: `ai/emotion/EmotionCumulativeEffect.java` (신규)

**목표**:
- 계속 AFRAID → trust 감소 (위험한 환경에 불만)
- 계속 HAPPY → trust 증가
- `calculateTrustEffect(List<EmotionEvent> recentHistory)` → int (trust 변화량)
- `AFRAID_TRUST_PENALTY = -1` (AFRAID 이벤트당), `HAPPY_TRUST_BONUS = 1`

**추가 클래스/메서드**:
```
static final int AFRAID_TRUST_PENALTY = -1
static final int HAPPY_TRUST_BONUS = 1
int calculateTrustEffect(List<EmotionEvent> recentHistory) → int
String emitCumulativeStatus(int trustChange) → String  // "emotion:cumulative:trust_change=<n>"
```

**테스트** (`ai/emotion/EmotionCumulativeEffectTest.java`):
1. AFRAID 5회 → trustChange=-5
2. HAPPY 3회 + AFRAID 1회 → trustChange=2
3. 빈 히스토리 → 0

---

### C-12. 감정 안정화

**파일**: `ai/emotion/EmotionStabilizer.java` (신규)

**목표**:
- 플레이어 근처에서 서서히 CALM으로 안정화
- `STABILIZE_RATE = 0.1` (틱당 안정화 진행 10%)
- 플레이어와 거리 `PROXIMITY_THRESHOLD = 8` 블록 이내일 때 활성
- `shouldStabilize(double distanceToPlayer, EmotionState current)` → boolean

**추가 클래스/메서드**:
```
static final double STABILIZE_RATE = 0.1
static final int PROXIMITY_THRESHOLD = 8
boolean shouldStabilize(double distanceToPlayer, EmotionState current) → boolean
EmotionState stabilize(EmotionState current, double progress) → EmotionState  // progress >= 1.0이면 CALM
```

**테스트** (`ai/emotion/EmotionStabilizerTest.java`):
1. distance=5, AFRAID → shouldStabilize=true
2. distance=10, AFRAID → shouldStabilize=false
3. stabilize(AFRAID, 1.0) → CALM

---

## D. 전투 고급 전략 (13가지)

### D-01. 팀 전투 패턴 (협공)

**파일**: `combat/strategy/CooperativeAttackStrategy.java` (신규)

**목표**:
- 플레이어와 반대편에서 적을 공격 (협공)
- `calculateFlankPosition(BlockPos playerPos, BlockPos enemyPos)` → 적 기준 반대편 위치
- 플레이어-적 벡터의 반대 방향으로 `FLANK_DISTANCE = 3` 블록 이동
- status code: `"combat:strategy=flank:target=<enemyType>"`

**추가 클래스/메서드**:
```
static final int FLANK_DISTANCE = 3
BlockPos calculateFlankPosition(BlockPos playerPos, BlockPos enemyPos) → BlockPos
boolean isInFlankPosition(BlockPos companionPos, BlockPos playerPos, BlockPos enemyPos) → boolean
String emitStrategyCode(String enemyType) → String
```

**테스트** (`combat/strategy/CooperativeAttackStrategyTest.java`):
1. player=(0,0,0), enemy=(5,0,0) → flank=(8,0,0) 또는 (10,0,0) 방향
2. isInFlankPosition 정확성 검증
3. emitStrategyCode("zombie") → 형식 확인

---

### D-02. 유인 전략

**파일**: `combat/strategy/LureStrategy.java` (신규)

**목표**:
- 적 그룹에서 1마리를 유인하여 분리 처리
- `selectTarget(List<EnemyInfo> enemies)` → 가장 가까운 적
- `calculateLurePosition(BlockPos enemyPos, BlockPos groupCenter)` → 그룹에서 멀어지는 방향
- `LURE_DISTANCE = 10` 블록 떨어진 위치로 유인

**추가 클래스/메서드**:
```
static final int LURE_DISTANCE = 10
record EnemyInfo(String type, BlockPos pos, double health)
Optional<EnemyInfo> selectTarget(List<EnemyInfo> enemies, BlockPos companionPos) → Optional<EnemyInfo>
BlockPos calculateLurePosition(BlockPos enemyPos, BlockPos groupCenter) → BlockPos
```

**테스트** (`combat/strategy/LureStrategyTest.java`):
1. 3마리 중 가장 가까운 적 선택
2. lurePosition이 groupCenter에서 멀어지는 방향
3. 빈 리스트 → Optional.empty()

---

### D-03. 방어 진형

**파일**: `combat/strategy/DefensiveFormation.java` (신규)

**목표**:
- 플레이어 앞에 서서 방패 역할
- `calculateShieldPosition(BlockPos playerPos, BlockPos threatDirection)` → 플레이어와 위협 사이
- `SHIELD_DISTANCE = 2` 블록 앞에 위치
- status code: `"combat:formation=defensive:protecting=player"`

**추가 클래스/메서드**:
```
static final int SHIELD_DISTANCE = 2
BlockPos calculateShieldPosition(BlockPos playerPos, BlockPos threatDirection) → BlockPos
boolean isInShieldPosition(BlockPos companionPos, BlockPos playerPos, BlockPos threatDirection) → boolean
```

**테스트** (`combat/strategy/DefensiveFormationTest.java`):
1. player=(0,0,0), threat=(10,0,0) → shield=(2,0,0) 방향
2. isInShieldPosition 정확성
3. threat 없음 → 플레이어 바로 옆 위치

---

### D-04. 전투 중 아이템 사용 판단

**파일**: `combat/strategy/CombatItemDecision.java` (신규)

**목표**:
- 체력 기준 아이템 사용 판단
- HP < `GOLDEN_APPLE_THRESHOLD = 0.3` → 황금사과 사용 제안
- 적 다수(3+) → 힘 물약 제안
- `suggestItem(double hpRatio, int enemyCount, List<String> inventory)` → Optional<String>

**추가 클래스/메서드**:
```
static final double GOLDEN_APPLE_THRESHOLD = 0.3
static final int STRENGTH_POTION_ENEMY_COUNT = 3
Optional<String> suggestItem(double hpRatio, int enemyCount, List<String> inventory) → Optional<String>
boolean hasItem(String itemId, List<String> inventory) → boolean
```

**테스트** (`combat/strategy/CombatItemDecisionTest.java`):
1. HP=0.2, 인벤에 golden_apple → "golden_apple"
2. HP=0.8, 적3, 인벤에 strength_potion → "strength_potion"
3. 인벤 비어있음 → Optional.empty()

---

### D-05. 전투 후 회복 행동

**파일**: `combat/strategy/PostCombatRecovery.java` (신규)

**목표**:
- 전투 종료 후 안전한 장소에서 회복
- `needsRecovery(double hpRatio)` → HP < `RECOVERY_THRESHOLD = 0.7`
- `findSafeSpot(BlockPos currentPos, int searchRadius)` → 적 없는 위치 (간이 탐색)
- status code: `"combat:post_recovery:hp=<percentage>"`

**추가 클래스/메서드**:
```
static final double RECOVERY_THRESHOLD = 0.7
static final int SAFE_SEARCH_RADIUS = 10
boolean needsRecovery(double hpRatio) → boolean
String emitRecoveryStatus(double hpRatio) → String
```

**테스트** (`combat/strategy/PostCombatRecoveryTest.java`):
1. HP=0.5 → needsRecovery=true
2. HP=0.9 → needsRecovery=false
3. emitRecoveryStatus(0.5) → "combat:post_recovery:hp=50"

---

### D-06. 전투 지형 활용

**파일**: `combat/strategy/TerrainAdvantage.java` (신규)

**목표**:
- 고지대/좁은 통로 등 지형 이점 평가
- `evaluateTerrain(BlockPos pos, BlockPos enemyPos)` → `TerrainScore`
- 고도 차이 양수 → 유리 (높은 곳), 1블록 폭 통로 → 방어 유리
- `HEIGHT_ADVANTAGE_BONUS = 2.0`, `NARROW_PASSAGE_BONUS = 1.5`

**추가 클래스/메서드**:
```
static final double HEIGHT_ADVANTAGE_BONUS = 2.0
static final double NARROW_PASSAGE_BONUS = 1.5
record TerrainScore(double advantage, String reason)
TerrainScore evaluateTerrain(BlockPos pos, BlockPos enemyPos, int passageWidth) → TerrainScore
boolean shouldReposition(TerrainScore current) → boolean  // advantage < 0이면 true
```

**테스트** (`combat/strategy/TerrainAdvantageTest.java`):
1. 고도 +3 → advantage에 HEIGHT_ADVANTAGE_BONUS 포함
2. passageWidth=1 → advantage에 NARROW_PASSAGE_BONUS 포함
3. 고도 -2 → shouldReposition=true

---

### D-07. 다대다 전투 우선순위

**파일**: `combat/strategy/MultiTargetPrioritizer.java` (신규)

**목표**:
- 여러 적 중 우선 처리 대상 선정
- 우선순위: 체력 낮은 적 > 가까운 적 > 위험한 적
- `prioritize(List<EnemyInfo> enemies)` → 정렬된 리스트
- `HEALTH_WEIGHT = 0.4`, `DISTANCE_WEIGHT = 0.3`, `THREAT_WEIGHT = 0.3`

**추가 클래스/메서드**:
```
static final double HEALTH_WEIGHT = 0.4
static final double DISTANCE_WEIGHT = 0.3
static final double THREAT_WEIGHT = 0.3
record EnemyInfo(String type, double health, double distance, double threatLevel)
List<EnemyInfo> prioritize(List<EnemyInfo> enemies) → List<EnemyInfo>
double calculateScore(EnemyInfo enemy) → double
```

**테스트** (`combat/strategy/MultiTargetPrioritizerTest.java`):
1. 체력 낮은 적이 첫 번째
2. 같은 체력이면 가까운 적이 우선
3. 빈 리스트 → 빈 리스트

---

### D-08. 전투 포기 임계값 동적 조정

**파일**: `combat/strategy/DynamicRetreatThreshold.java` (신규)

**목표**:
- 개성별 + 상황별 후퇴 임계값 동적 조정
- 기본 임계값은 PersonalityCombatBias에서 가져옴
- 적이 많을수록 임계값 상승: `adjustedThreshold = base + (enemyCount - 1) * ENEMY_ADJUSTMENT`
- `ENEMY_ADJUSTMENT = 0.05`

**추가 클래스/메서드**:
```
static final double ENEMY_ADJUSTMENT = 0.05
double calculateThreshold(double baseThreshold, int enemyCount) → double
boolean shouldRetreat(double hpRatio, double threshold) → boolean
```

**테스트** (`combat/strategy/DynamicRetreatThresholdTest.java`):
1. base=0.2, enemyCount=1 → 0.2
2. base=0.2, enemyCount=5 → 0.4
3. hpRatio=0.3, threshold=0.4 → shouldRetreat=true

---

### D-09. 원거리 공격 회피 (지그재그)

**파일**: `combat/strategy/RangedEvasionPattern.java` (신규)

**목표**:
- 스켈레톤 등 원거리 공격 회피 패턴
- 지그재그 이동 경로 생성
- `generateZigzag(BlockPos current, BlockPos target, int steps)` → 경로 포인트 리스트
- `ZIGZAG_AMPLITUDE = 3` (좌우 진폭), `ZIGZAG_STEP = 2` (전진 거리)

**추가 클래스/메서드**:
```
static final int ZIGZAG_AMPLITUDE = 3
static final int ZIGZAG_STEP = 2
List<BlockPos> generateZigzag(BlockPos current, BlockPos target, int steps) → List<BlockPos>
boolean isRangedThreat(String mobType) → boolean  // "skeleton", "blaze" 등
```

**테스트** (`combat/strategy/RangedEvasionPatternTest.java`):
1. 5 스텝 → 5개 포인트, 좌우 교대
2. "skeleton" → isRangedThreat=true
3. "zombie" → isRangedThreat=false

---

### D-10. 크리퍼 특수 대응

**파일**: `combat/strategy/CreeperCounterStrategy.java` (신규)

**목표**:
- 크리퍼와 `SAFE_DISTANCE = 5` 블록 이상 유지
- 활 공격 우선 (근접 금지)
- `shouldUseRanged(String mobType, double distance)` → 크리퍼이고 거리 < SAFE_DISTANCE면 true
- status code: `"combat:counter=creeper:action=ranged_attack"`

**추가 클래스/메서드**:
```
static final int SAFE_DISTANCE = 5
boolean shouldUseRanged(String mobType, double distance) → boolean
boolean isTooClose(String mobType, double distance) → boolean
String emitCounterCode(String mobType) → String
```

**테스트** (`combat/strategy/CreeperCounterStrategyTest.java`):
1. "creeper", distance=3 → shouldUseRanged=true, isTooClose=true
2. "creeper", distance=7 → shouldUseRanged=false
3. "zombie", distance=3 → shouldUseRanged=false

---

### D-11. 엔더맨 대응

**파일**: `combat/strategy/EndermanCounterStrategy.java` (신규)

**목표**:
- 엔더맨과 시선 회피 (머리 각도 하향)
- `shouldAvoidEyeContact(String mobType)` → "enderman"이면 true
- `getSafeLookAngle()` → 하향 각도 (`SAFE_PITCH = 45.0f`)
- 공격 시에만 시선 허용, 이동 중에는 회피
- status code: `"combat:counter=enderman:action=avoid_eyes"`

**추가 클래스/메서드**:
```
static final float SAFE_PITCH = 45.0f
boolean shouldAvoidEyeContact(String mobType) → boolean
float getSafeLookAngle() → float
boolean canAttackNow(boolean isEngaging) → boolean  // 교전 중이면 true
```

**테스트** (`combat/strategy/EndermanCounterStrategyTest.java`):
1. "enderman" → shouldAvoidEyeContact=true
2. getSafeLookAngle() == 45.0f
3. "skeleton" → shouldAvoidEyeContact=false

---

### D-12. 위더 스켈레톤 대응

**파일**: `combat/strategy/WitherSkeletonCounterStrategy.java` (신규)

**목표**:
- 위더 효과(wither) 회피를 위해 빠른 교전 후 이탈
- `getMaxEngageTicks()` → `MAX_ENGAGE_TICKS = 40` (2초 교전 후 이탈)
- 히트 앤 런 전략: 공격 → 이탈 → 재접근
- status code: `"combat:counter=wither_skeleton:action=hit_and_run"`

**추가 클래스/메서드**:
```
static final int MAX_ENGAGE_TICKS = 40
static final int DISENGAGE_DISTANCE = 4
boolean shouldDisengage(long engageStartTick, long currentTick) → boolean
boolean isWitherSkeleton(String mobType) → boolean
```

**테스트** (`combat/strategy/WitherSkeletonCounterStrategyTest.java`):
1. engageStart=0, current=41 → shouldDisengage=true
2. engageStart=0, current=30 → shouldDisengage=false
3. "wither_skeleton" → isWitherSkeleton=true

---

### D-13. 전투 후 전리품 분배 제안

**파일**: `combat/strategy/LootDistributor.java` (신규)

**목표**:
- 전투 후 획득 아이템 분배 제안
- 플레이어에게 희귀 아이템 우선 제안
- `proposeSplit(List<String> loot)` → Map<String, String> (아이템→"player"/"companion")
- 희귀 아이템 기준: `RARE_ITEMS` 집합 (diamond, emerald, enchanted_book 등)

**추가 클래스/메서드**:
```
static final Set<String> RARE_ITEMS = Set.of("diamond", "emerald", "enchanted_book", "totem_of_undying")
Map<String, String> proposeSplit(List<String> loot) → Map<String, String>
boolean isRare(String itemId) → boolean
String emitLootCode(Map<String, String> split) → String  // "combat:loot_split:player=<n>:companion=<m>"
```

**테스트** (`combat/strategy/LootDistributorTest.java`):
1. ["diamond", "rotten_flesh"] → diamond→"player", rotten_flesh→"companion"
2. 빈 리스트 → 빈 맵
3. 희귀 아이템 없음 → 균등 분배

---

## 공통 규칙 재확인

1. **status code만**: 컨트롤러에서 자연어 문자열 직접 삽입 금지. 모든 상태 전달은 `controller:category:detail` 형식 status code
2. **RegistryLexicon**: synonym→canonical ID 매핑만 담당. 비즈니스 로직 없음
3. **하드코딩 금지**: 모든 임계값은 `static final` 상수 선언
4. **테스트**: 각 작업당 최소 2-3개. 순수 단위 테스트 우선 (Minecraft 서버 mock 없이 작동하는 테스트)
5. **빌드**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 작업 완료 체크리스트

- [ ] A-01. PersonalityType enum 정의
- [ ] A-02. 개성별 전투 행동 편향
- [ ] A-03. 개성별 대화 스타일
- [ ] A-04. 개성별 idle 행동
- [ ] A-05. 개성 NBT 직렬화
- [ ] A-06. 개성 변화 (경험에 의한 경향 강화)
- [ ] A-07. 개성 → RelationshipState 영향
- [ ] A-08. 개성 표현 status code
- [ ] A-09. 개성별 위험 판단 임계값
- [ ] A-10. 개성 정보 AgentContextBuilder에 포함
- [ ] A-11. 개성 소개 (처음 만날 때 성격 힌트)
- [ ] A-12. 개성 충돌 표현
- [ ] B-01. 잘못된 블록 채굴 (확률적 실수)
- [ ] B-02. 길을 헤맴 (경로 탐색 실패 시뮬레이션)
- [ ] B-03. 처음 보는 몹에 망설임
- [ ] B-04. 실수 반복 확률 감소 (학습 곡선)
- [ ] B-05. 플레이어에게 물어보기
- [ ] B-06. 자신감 시스템
- [ ] B-07. 자신감 낮을 때 확인 요청 빈도 증가
- [ ] B-08. 경험 레벨 시스템
- [ ] B-09. 숙련도 → 행동 속도/정확도 향상
- [ ] B-10. 실수 기록 (MemorySystem 연동)
- [ ] B-11. 실수 패턴 분석 → 자동 회피
- [ ] B-12. 신규 상황 인식
- [ ] B-13. 학습 진행 보고
- [ ] C-01. EmotionState enum 확장
- [ ] C-02. 감정 전이 규칙
- [ ] C-03. 감정 지속 시간 관리
- [ ] C-04. 감정 → 이동 속도 영향
- [ ] C-05. 감정 → 대화 톤
- [ ] C-06. 감정 → 자율 행동
- [ ] C-07. 감정 시각 이펙트
- [ ] C-08. 감정 전파 (플레이어 상태 감지)
- [ ] C-09. 감정 기록
- [ ] C-10. 감정 통계
- [ ] C-11. 감정 영향 누적
- [ ] C-12. 감정 안정화
- [ ] D-01. 팀 전투 패턴 (협공)
- [ ] D-02. 유인 전략
- [ ] D-03. 방어 진형
- [ ] D-04. 전투 중 아이템 사용 판단
- [ ] D-05. 전투 후 회복 행동
- [ ] D-06. 전투 지형 활용
- [ ] D-07. 다대다 전투 우선순위
- [ ] D-08. 전투 포기 임계값 동적 조정
- [ ] D-09. 원거리 공격 회피 (지그재그)
- [ ] D-10. 크리퍼 특수 대응
- [ ] D-11. 엔더맨 대응
- [ ] D-12. 위더 스켈레톤 대응
- [ ] D-13. 전투 후 전리품 분배 제안
- [ ] 모든 50개 작업이 위 명세대로 구현됨
- [ ] 각 작업당 최소 2-3개 테스트 케이스 통과
- [ ] `./gradlew test` 전체 통과
- [ ] `coordination/STATE.md` Phase 45 열 업데이트

# TASK_CODEX1_PHASE41 — 대형 지시서 (50개 작업)

> **소유권**: `combat/CombatController`, `dialogue/*`, `voice/*`, `relationship/RelationshipState`, `ai/IdleBehaviorController`
> **금지**: 자연어 문자열 직접 삽입 금지(status code만), NLU 황금 테스트셋 추가 없음, RegistryLexicon은 synonym→canonical ID 매핑만
> **빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
> **절대 하드코딩 금지** — 임계값/상수는 `static final` 상수로 선언
> **각 기능은 테스트 코드로 검증** (최소 3개 테스트 케이스)

---

## 최종 목표

이 모드의 AI 동반자가 마치 사람이 플레이하는 것처럼 보이도록:
- **변칙성**: 매번 똑같이 행동하지 않음 (확률적 편차, 개성별 편향)
- **자율성**: 플레이어 지시 없이도 스스로 판단하고 행동
- **자연스러운 대화**: 상황에 맞는 반응 (감정 상태 반영, 과거 대화 기억)
- **실수와 학습**: 가끔 실수하고 개선하는 패턴 (전투 경험 누적)

---

## A. 멀티플레이어 대화 관리 (12가지)

### A-01. 플레이어별 RelationshipState 분리 (UUID→RelationshipState 맵)

**파일**: `relationship/MultiPlayerRelationshipManager.java` (신규), `relationship/RelationshipState.java` (수정)

**목표**:
- `MultiPlayerRelationshipManager`: `UUID→RelationshipState` 맵 관리
- `getOrCreate(UUID playerUuid)` → 해당 플레이어의 RelationshipState 반환 (없으면 초기값 생성)
- 기존 단일 RelationshipState 사용처를 UUID 기반으로 전환
- NBT 저장/로드: `"relationships"` CompoundTag 하위에 UUID 키로 각 RelationshipState 저장

**추가 클래스/메서드**:
```
MultiPlayerRelationshipManager.getOrCreate(UUID playerUuid) → RelationshipState
MultiPlayerRelationshipManager.get(UUID playerUuid) → Optional<RelationshipState>
MultiPlayerRelationshipManager.writeNbt(NbtCompound nbt)
MultiPlayerRelationshipManager.readNbt(NbtCompound nbt)
MultiPlayerRelationshipManager.allPlayers() → Set<UUID>
```

**테스트** (`relationship/MultiPlayerRelationshipManagerTest.java`):
1. 서로 다른 UUID 2개 → 각각 독립적인 RelationshipState 반환
2. 같은 UUID 2회 호출 → 동일 인스턴스 반환
3. writeNbt → readNbt 라운드트립 → 데이터 보존 확인

---

### A-02. 대화 히스토리 5턴 기억 (플레이어별)

**파일**: `dialogue/PlayerConversationHistory.java` (신규), `dialogue/AsyncDialogueOrchestrator.java` (수정)

**목표**:
- `PlayerConversationHistory`: 플레이어 UUID별 최근 5턴 대화 기록 (LinkedList, FIFO)
- 각 턴: `ConversationTurn(String playerMessage, String companionResponse, long gameTick)`
- `AsyncDialogueOrchestrator`에서 응답 생성 시 히스토리를 컨텍스트로 전달
- `MAX_HISTORY_TURNS = 5` static final 상수

**추가 클래스/메서드**:
```
PlayerConversationHistory.addTurn(UUID playerUuid, ConversationTurn turn)
PlayerConversationHistory.getHistory(UUID playerUuid) → List<ConversationTurn>
PlayerConversationHistory.clear(UUID playerUuid)
ConversationTurn(String playerMessage, String companionResponse, long gameTick)
```

**테스트** (`dialogue/PlayerConversationHistoryTest.java`):
1. 5턴 추가 후 getHistory().size() == 5
2. 6턴 추가 후 가장 오래된 턴 제거됨 (FIFO)
3. 서로 다른 UUID → 독립적인 히스토리

---

### A-03. 플레이어 이름 기억 및 호칭 사용

**파일**: `relationship/PlayerNameRegistry.java` (신규), `relationship/MultiPlayerRelationshipManager.java` (수정)

**목표**:
- `PlayerNameRegistry`: UUID→플레이어 이름 매핑 저장
- 첫 상호작용 시 이름 등록, 이후 `relationship:name_known:<playerName>` status code 발행
- NBT 저장/로드 지원 (`"player_names"` CompoundTag)

**추가 클래스/메서드**:
```
PlayerNameRegistry.register(UUID playerUuid, String name)
PlayerNameRegistry.getName(UUID playerUuid) → Optional<String>
PlayerNameRegistry.isKnown(UUID playerUuid) → boolean
PlayerNameRegistry.writeNbt(NbtCompound nbt)
PlayerNameRegistry.readNbt(NbtCompound nbt)
```

**테스트** (`relationship/PlayerNameRegistryTest.java`):
1. register 후 getName() → 등록된 이름 반환
2. 미등록 UUID → Optional.empty()
3. writeNbt → readNbt 라운드트립 → 이름 보존

---

### A-04. 플레이어 선호 아이템 학습 (자주 요청하는 것 기록)

**파일**: `relationship/PlayerPreferenceTracker.java` (신규)

**목표**:
- 플레이어가 요청한 아이템 canonical ID를 카운트 (`UUID→Map<String, Integer>`)
- `recordRequest(UUID playerUuid, String canonicalItemId)` → 카운트 증가
- `getTopPreferences(UUID playerUuid, int limit)` → 빈도 내림차순 상위 N개
- `MAX_TRACKED_ITEMS = 50` 상수 (넘으면 가장 빈도 낮은 것 제거)

**추가 클래스/메서드**:
```
PlayerPreferenceTracker.recordRequest(UUID playerUuid, String canonicalItemId)
PlayerPreferenceTracker.getTopPreferences(UUID playerUuid, int limit) → List<Map.Entry<String, Integer>>
PlayerPreferenceTracker.getRequestCount(UUID playerUuid, String canonicalItemId) → int
PlayerPreferenceTracker.writeNbt(NbtCompound nbt)
PlayerPreferenceTracker.readNbt(NbtCompound nbt)
```

**테스트** (`relationship/PlayerPreferenceTrackerTest.java`):
1. "iron_ore" 3회 기록 → getRequestCount() == 3
2. 여러 아이템 기록 → getTopPreferences(2) → 상위 2개 정확히 반환
3. 51개 아이템 기록 → 사이즈 50 유지 (최저 빈도 제거)

---

### A-05. 플레이어 활동 패턴 기억 (주로 하는 행동)

**파일**: `relationship/PlayerActivityTracker.java` (신규)

**목표**:
- 플레이어가 자주 요청하는 행동 유형 추적 (`UUID→Map<String, Integer>`, 행동유형="mining"/"building"/"combat"/...)
- `recordActivity(UUID playerUuid, String activityType)` → 카운트 증가
- `getDominantActivity(UUID playerUuid)` → 가장 빈도 높은 활동 유형
- `relationship:activity_dominant:<type>` status code 발행 시 활용

**추가 클래스/메서드**:
```
PlayerActivityTracker.recordActivity(UUID playerUuid, String activityType)
PlayerActivityTracker.getDominantActivity(UUID playerUuid) → Optional<String>
PlayerActivityTracker.getActivityCounts(UUID playerUuid) → Map<String, Integer>
PlayerActivityTracker.writeNbt(NbtCompound nbt)
PlayerActivityTracker.readNbt(NbtCompound nbt)
```

**테스트** (`relationship/PlayerActivityTrackerTest.java`):
1. "mining" 5회, "building" 2회 → getDominantActivity() == "mining"
2. 활동 기록 없음 → Optional.empty()
3. writeNbt → readNbt 라운드트립 → 카운트 보존

---

### A-06. 멀티서버에서 여러 플레이어 동시 대화 처리

**파일**: `dialogue/ConcurrentDialogueRouter.java` (신규), `dialogue/AsyncDialogueOrchestrator.java` (수정)

**목표**:
- `ConcurrentDialogueRouter`: UUID별 독립 대화 세션 관리 (`ConcurrentHashMap<UUID, DialogueSession>`)
- 동시에 여러 플레이어가 말 걸어도 각각 독립적으로 처리
- 세션 타임아웃 `SESSION_TIMEOUT_TICKS = 600` (30초) — 타임아웃 시 세션 정리
- `dialogue:session_active:<playerUuid>` / `dialogue:session_timeout:<playerUuid>` status code

**추가 클래스/메서드**:
```
ConcurrentDialogueRouter.getOrCreateSession(UUID playerUuid) → DialogueSession
ConcurrentDialogueRouter.removeSession(UUID playerUuid)
ConcurrentDialogueRouter.cleanupExpired(long currentTick)
ConcurrentDialogueRouter.activeSessionCount() → int
DialogueSession(UUID playerUuid, long startTick)
```

**테스트** (`dialogue/ConcurrentDialogueRouterTest.java`):
1. UUID 3개 동시 생성 → activeSessionCount() == 3
2. 타임아웃 경과 후 cleanupExpired() → 만료 세션 제거
3. 같은 UUID → 기존 세션 반환 (중복 생성 방지)

---

### A-07. 마지막 대화 시간 추적

**파일**: `relationship/LastInteractionTracker.java` (신규)

**목표**:
- UUID별 마지막 대화 gameTick 기록
- `getTicksSinceLastInteraction(UUID playerUuid, long currentTick)` → 경과 틱 수
- `LONG_ABSENCE_THRESHOLD = 24000` (게임 1일) — 이 이상이면 `relationship:long_absence:<playerUuid>` status code
- `isLongAbsence(UUID playerUuid, long currentTick)` → boolean

**추가 클래스/메서드**:
```
LastInteractionTracker.recordInteraction(UUID playerUuid, long gameTick)
LastInteractionTracker.getTicksSinceLastInteraction(UUID playerUuid, long currentTick) → long
LastInteractionTracker.isLongAbsence(UUID playerUuid, long currentTick) → boolean
LastInteractionTracker.writeNbt(NbtCompound nbt)
LastInteractionTracker.readNbt(NbtCompound nbt)
```

**테스트** (`relationship/LastInteractionTrackerTest.java`):
1. tick=1000에서 기록, currentTick=2000 → 경과 1000
2. 경과 25000틱 → isLongAbsence() == true
3. 경과 10000틱 → isLongAbsence() == false

---

### A-08. 플레이어가 준 선물 기억

**파일**: `relationship/GiftMemory.java` (신규)

**목표**:
- 플레이어가 동반자에게 준 아이템 기록 (`UUID→List<GiftRecord>`)
- `GiftRecord(String canonicalItemId, int count, long gameTick)`
- 최대 `MAX_GIFT_RECORDS = 20`개 유지 (FIFO)
- 선물 기록 시 `relationship:gift_received:<itemId>` status code
- `RelationshipState.trust` +2 연동

**추가 클래스/메서드**:
```
GiftMemory.recordGift(UUID playerUuid, String canonicalItemId, int count, long gameTick)
GiftMemory.getGifts(UUID playerUuid) → List<GiftRecord>
GiftMemory.hasReceivedGift(UUID playerUuid, String canonicalItemId) → boolean
GiftMemory.writeNbt(NbtCompound nbt)
GiftMemory.readNbt(NbtCompound nbt)
GiftRecord(String canonicalItemId, int count, long gameTick)
```

**테스트** (`relationship/GiftMemoryTest.java`):
1. 선물 기록 → getGifts() 목록에 포함
2. hasReceivedGift("diamond") → true (기록한 경우)
3. 21개 기록 → 가장 오래된 것 제거, 사이즈 20

---

### A-09. 플레이어가 싫어하는 것 기억 (거부한 제안)

**파일**: `relationship/PlayerDislikeTracker.java` (신규)

**목표**:
- 플레이어가 거부한 제안/아이템 기록 (`UUID→Set<String>`)
- `recordDislike(UUID playerUuid, String canonicalId)` → 거부 목록 추가
- `isDisliked(UUID playerUuid, String canonicalId)` → 이전에 거부했는지 확인
- `relationship:dislike_recorded:<canonicalId>` status code
- `MAX_DISLIKE_ENTRIES = 30` 상수

**추가 클래스/메서드**:
```
PlayerDislikeTracker.recordDislike(UUID playerUuid, String canonicalId)
PlayerDislikeTracker.isDisliked(UUID playerUuid, String canonicalId) → boolean
PlayerDislikeTracker.getDislikes(UUID playerUuid) → Set<String>
PlayerDislikeTracker.writeNbt(NbtCompound nbt)
PlayerDislikeTracker.readNbt(NbtCompound nbt)
```

**테스트** (`relationship/PlayerDislikeTrackerTest.java`):
1. recordDislike("cobblestone") → isDisliked("cobblestone") == true
2. 미등록 아이템 → isDisliked() == false
3. writeNbt → readNbt 라운드트립 → 데이터 보존

---

### A-10. 대화 중 이전 맥락 참조

**파일**: `dialogue/ConversationContextResolver.java` (신규), `dialogue/PlayerConversationHistory.java` (수정)

**목표**:
- "아까 말한 거", "그거", "이전에 부탁한 거" 등 대명사/참조 표현 감지
- `resolveReference(String input, List<ConversationTurn> history)` → 가장 최근 관련 턴에서 핵심 키워드 추출
- 참조 패턴: `REFERENCE_PATTERNS` = ["아까", "그거", "이전에", "방금", "전에 말한"] (상수 배열)
- `dialogue:context_reference_resolved` / `dialogue:context_reference_unresolved` status code

**추가 클래스/메서드**:
```
ConversationContextResolver.hasReference(String input) → boolean
ConversationContextResolver.resolveReference(String input, List<ConversationTurn> history) → Optional<String>
static final String[] REFERENCE_PATTERNS
```

**테스트** (`dialogue/ConversationContextResolverTest.java`):
1. "아까 말한 거 해줘" + 히스토리에 "iron_ore" 채굴 요청 → "iron_ore" 참조 해석
2. 참조 패턴 없는 입력 → hasReference() == false
3. 히스토리 비어있을 때 참조 → Optional.empty()

---

### A-11. 플레이어 닉네임 축약 사용 (친밀도 높을 때)

**파일**: `relationship/NicknameGenerator.java` (신규)

**목표**:
- 친밀도(familiarity) >= `NICKNAME_THRESHOLD = 60` 이상이면 닉네임 축약 활성화
- `generateNickname(String fullName)` → 이름 앞 2글자 + "아" (한국어) 또는 앞 3글자 (영어)
- `shouldUseNickname(RelationshipState state)` → boolean
- `relationship:nickname_active:<nickname>` status code

**추가 클래스/메서드**:
```
NicknameGenerator.generateNickname(String fullName) → String
NicknameGenerator.shouldUseNickname(RelationshipState state) → boolean
static final int NICKNAME_THRESHOLD = 60
```

**테스트** (`relationship/NicknameGeneratorTest.java`):
1. "Steve" → "Ste" (영어 3글자)
2. "김철수" → "김철아" (한국어 2글자+"아")
3. familiarity=50 → shouldUseNickname() == false, familiarity=70 → true

---

### A-12. 다른 플레이어에 대해 이야기할 때 구분

**파일**: `dialogue/PlayerMentionDetector.java` (신규)

**목표**:
- 대화에서 다른 플레이어 이름 언급 감지 (`PlayerNameRegistry` 활용)
- `detectMentionedPlayers(String input, PlayerNameRegistry registry)` → 언급된 UUID 목록
- 현재 대화 상대와 다른 플레이어가 언급되면 `dialogue:mention_other_player:<playerName>` status code
- 대상 플레이어의 RelationshipState를 참고하여 응답 맥락 설정

**추가 클래스/메서드**:
```
PlayerMentionDetector.detectMentionedPlayers(String input, PlayerNameRegistry registry) → List<UUID>
PlayerMentionDetector.extractMentionedNames(String input, PlayerNameRegistry registry) → List<String>
```

**테스트** (`dialogue/PlayerMentionDetectorTest.java`):
1. "Steve가 도와준다고 했어" + Steve 등록됨 → [SteveUUID]
2. 등록되지 않은 이름 언급 → 빈 목록
3. 2명 이상 언급 → 모두 감지

---

## B. 대화 품질 대폭 개선 (13가지)

### B-01. 상황별 인사 (아침/저녁/전투 후/오랜만)

**파일**: `dialogue/GreetingContextClassifier.java` (신규)

**목표**:
- 현재 상황을 기반으로 인사 컨텍스트 분류
- `GreetingContext` enum: `MORNING`, `EVENING`, `POST_COMBAT`, `LONG_ABSENCE`, `GENERAL`
- `classify(long worldTimeTicks, boolean recentCombat, boolean longAbsence)` → GreetingContext
- MORNING: 0~6000틱, EVENING: 12000~18000틱, POST_COMBAT: 최근 200틱 내 전투 완료
- `dialogue:greeting:<context>` status code

**추가 클래스/메서드**:
```
GreetingContextClassifier.classify(long worldTimeTicks, boolean recentCombat, boolean longAbsence) → GreetingContext
GreetingContext { MORNING, EVENING, POST_COMBAT, LONG_ABSENCE, GENERAL }
static final long MORNING_START = 0, MORNING_END = 6000
static final long EVENING_START = 12000, EVENING_END = 18000
```

**테스트** (`dialogue/GreetingContextClassifierTest.java`):
1. worldTime=3000, recentCombat=false, longAbsence=false → MORNING
2. worldTime=15000 → EVENING
3. recentCombat=true (아무 시간대) → POST_COMBAT (우선순위 높음)

---

### B-02. 감정 상태에 따른 응답 톤 변화

**파일**: `dialogue/EmotionToneMapper.java` (신규)

**목표**:
- 현재 감정 상태 → 응답 톤 코드 매핑
- `mapToToneCode(String emotionState)` → `"tone:cheerful"` / `"tone:worried"` / `"tone:calm"` / `"tone:urgent"` / `"tone:tired"`
- `VoiceEmotionTone`과 연동: 톤 코드 → VoiceEmotionTone enum 변환
- `dialogue:tone_applied:<toneCode>` status code

**추가 클래스/메서드**:
```
EmotionToneMapper.mapToToneCode(String emotionState) → String
EmotionToneMapper.toVoiceEmotionTone(String toneCode) → VoiceEmotionTone
```

**테스트** (`dialogue/EmotionToneMapperTest.java`):
1. "EXCITED" → "tone:cheerful"
2. "ALERT" → "tone:urgent"
3. toVoiceEmotionTone("tone:worried") → VoiceEmotionTone.WORRIED

---

### B-03. 플레이어 체력 낮을 때 걱정 표현

**파일**: `dialogue/PlayerHealthObserver.java` (신규)

**목표**:
- 플레이어 체력 비율 감시, 임계값 미만 시 status code 발행
- `LOW_HEALTH_THRESHOLD = 0.30` (30% 이하)
- `CRITICAL_HEALTH_THRESHOLD = 0.15` (15% 이하)
- `checkHealth(float currentHealth, float maxHealth)` → `"dialogue:player_health_low"` / `"dialogue:player_health_critical"` / `Optional.empty()`
- 중복 경고 방지: 동일 임계값 도달 시 `COOLDOWN_TICKS = 200` 이내 재경고 방지

**추가 클래스/메서드**:
```
PlayerHealthObserver.checkHealth(float currentHealth, float maxHealth) → Optional<String>
PlayerHealthObserver.isOnCooldown(long currentTick) → boolean
PlayerHealthObserver.resetCooldown(long currentTick)
static final double LOW_HEALTH_THRESHOLD = 0.30
static final double CRITICAL_HEALTH_THRESHOLD = 0.15
static final int COOLDOWN_TICKS = 200
```

**테스트** (`dialogue/PlayerHealthObserverTest.java`):
1. health=4, maxHealth=20 (20%) → "dialogue:player_health_low"
2. health=2, maxHealth=20 (10%) → "dialogue:player_health_critical"
3. health=16, maxHealth=20 (80%) → Optional.empty()

---

### B-04. 성공 후 기쁨 표현 다양화 (5가지 이상 변형)

**파일**: `dialogue/SuccessResponseVariator.java` (신규)

**목표**:
- 태스크 성공 시 다양한 기쁨 표현 코드 중 랜덤 선택
- `SUCCESS_CODES` 배열: 최소 5가지 (`"dialogue:success:variant_1"` ~ `"dialogue:success:variant_5"`)
- `selectVariant(Random random)` → 랜덤 success code
- 동일 코드 연속 사용 방지 (`lastUsedIndex` 추적)

**추가 클래스/메서드**:
```
SuccessResponseVariator.selectVariant(Random random) → String
SuccessResponseVariator.getVariantCount() → int
static final String[] SUCCESS_CODES
```

**테스트** (`dialogue/SuccessResponseVariatorTest.java`):
1. selectVariant() → SUCCESS_CODES 중 하나 반환
2. 연속 2회 호출 → 다른 코드 반환 (중복 방지)
3. getVariantCount() >= 5

---

### B-05. 실패 후 미안함 표현 다양화

**파일**: `dialogue/FailureResponseVariator.java` (신규)

**목표**:
- 태스크 실패 시 다양한 미안함 표현 코드 중 랜덤 선택
- `FAILURE_CODES` 배열: 최소 5가지 (`"dialogue:failure:variant_1"` ~ `"dialogue:failure:variant_5"`)
- `selectVariant(Random random)` → 랜덤 failure code
- 동일 코드 연속 사용 방지

**추가 클래스/메서드**:
```
FailureResponseVariator.selectVariant(Random random) → String
FailureResponseVariator.getVariantCount() → int
static final String[] FAILURE_CODES
```

**테스트** (`dialogue/FailureResponseVariatorTest.java`):
1. selectVariant() → FAILURE_CODES 중 하나 반환
2. 연속 2회 호출 → 다른 코드 반환
3. getVariantCount() >= 5

---

### B-06. 위험 경고 긴급도 3단계 (주의/경고/위험)

**파일**: `dialogue/DangerAlertLevel.java` (신규)

**목표**:
- `DangerAlertLevel` enum: `CAUTION`, `WARNING`, `DANGER`
- `classify(int hostileCount, double playerHealthPct, double distanceToThreat)` → DangerAlertLevel
- CAUTION: 적 1~2마리, 플레이어 체력 > 50%
- WARNING: 적 3~4마리 또는 체력 30~50%
- DANGER: 적 5마리+ 또는 체력 < 30%
- `dialogue:danger_alert:<level>` status code

**추가 클래스/메서드**:
```
DangerAlertLevel { CAUTION, WARNING, DANGER }
DangerAlertLevel.classify(int hostileCount, double playerHealthPct, double distanceToThreat) → DangerAlertLevel
static final int WARNING_HOSTILE_THRESHOLD = 3
static final int DANGER_HOSTILE_THRESHOLD = 5
static final double WARNING_HEALTH_THRESHOLD = 0.50
static final double DANGER_HEALTH_THRESHOLD = 0.30
```

**테스트** (`dialogue/DangerAlertLevelTest.java`):
1. 적 2마리, 체력 80% → CAUTION
2. 적 4마리, 체력 40% → WARNING
3. 적 6마리, 체력 20% → DANGER

---

### B-07. 질문에 정확한 수치로 답변 (인벤토리 몇 개 등)

**파일**: `dialogue/QuantitativeAnswerBuilder.java` (신규)

**목표**:
- 인벤토리/상태 관련 질문에 정확한 수치 포함 응답 코드 생성
- `buildInventoryCount(String itemId, int count)` → `"dialogue:quantity:<itemId>:<count>"`
- `buildHealthReport(float health, float maxHealth)` → `"dialogue:health_report:<health>:<maxHealth>"`
- `buildDistanceReport(double distance)` → `"dialogue:distance_report:<distance>"`

**추가 클래스/메서드**:
```
QuantitativeAnswerBuilder.buildInventoryCount(String itemId, int count) → String
QuantitativeAnswerBuilder.buildHealthReport(float health, float maxHealth) → String
QuantitativeAnswerBuilder.buildDistanceReport(double distance) → String
```

**테스트** (`dialogue/QuantitativeAnswerBuilderTest.java`):
1. buildInventoryCount("iron_ingot", 15) → "dialogue:quantity:iron_ingot:15"
2. buildHealthReport(14f, 20f) → "dialogue:health_report:14.0:20.0"
3. buildDistanceReport(25.5) → "dialogue:distance_report:25.5"

---

### B-08. "모르겠어요" 대신 대안 제시

**파일**: `dialogue/AlternativeSuggestionEngine.java` (신규)

**목표**:
- 요청을 처리할 수 없을 때 대안 제시 코드 생성
- `suggestAlternative(String failedIntent)` → `"dialogue:suggest_alternative:<alternativeIntent>"`
- 매핑 테이블: mining 실패 → gather 제안, build 실패 → craft 제안 등
- `ALTERNATIVE_MAP` static final Map<String, String>
- 대안 없으면 `"dialogue:no_alternative"` 반환

**추가 클래스/메서드**:
```
AlternativeSuggestionEngine.suggestAlternative(String failedIntent) → String
static final Map<String, String> ALTERNATIVE_MAP
```

**테스트** (`dialogue/AlternativeSuggestionEngineTest.java`):
1. "mining" 실패 → "dialogue:suggest_alternative:gather"
2. 매핑 없는 intent → "dialogue:no_alternative"
3. ALTERNATIVE_MAP 최소 4개 항목 존재

---

### B-09. 반복 명령 시 짜증 표현 (3회 이상)

**파일**: `dialogue/RepeatCommandAnnoyanceTracker.java` (신규)

**목표**:
- 동일 플레이어의 동일 intent 연속 반복 횟수 추적
- `ANNOYANCE_THRESHOLD = 3` — 3회 이상 연속 반복 시 `"dialogue:annoyance:repeat_command:<count>"` status code
- `recordCommand(UUID playerUuid, String intent)` → 연속 횟수 반환
- 다른 intent 입력 시 카운터 리셋

**추가 클래스/메서드**:
```
RepeatCommandAnnoyanceTracker.recordCommand(UUID playerUuid, String intent) → int
RepeatCommandAnnoyanceTracker.isAnnoyed(UUID playerUuid) → boolean
RepeatCommandAnnoyanceTracker.reset(UUID playerUuid)
static final int ANNOYANCE_THRESHOLD = 3
```

**테스트** (`dialogue/RepeatCommandAnnoyanceTrackerTest.java`):
1. 같은 intent 3회 → isAnnoyed() == true
2. 같은 intent 2회 → isAnnoyed() == false
3. 3회 후 다른 intent → isAnnoyed() == false (리셋)

---

### B-10. 칭찬 받으면 기뻐하는 반응

**파일**: `dialogue/PraiseDetector.java` (신규)

**목표**:
- 플레이어 입력에서 칭찬 패턴 감지
- `PRAISE_PATTERNS` 상수 배열: ["잘했", "대단", "고마워", "최고", "훌륭"] 등 키워드
- `isPraise(String normalizedInput)` → boolean
- 칭찬 감지 시 `"dialogue:praise_detected"` status code + RelationshipState.trust +1

**추가 클래스/메서드**:
```
PraiseDetector.isPraise(String normalizedInput) → boolean
static final String[] PRAISE_PATTERNS
```

**테스트** (`dialogue/PraiseDetectorTest.java`):
1. "잘했어" → isPraise() == true
2. "철광석 캐줘" → isPraise() == false
3. "정말 대단해" → isPraise() == true

---

### B-11. 비판 받으면 개선 약속

**파일**: `dialogue/CriticismDetector.java` (신규)

**목표**:
- 플레이어 입력에서 비판/불만 패턴 감지
- `CRITICISM_PATTERNS` 상수 배열: ["못했", "실망", "왜 그래", "이상해", "잘못"] 등
- `isCriticism(String normalizedInput)` → boolean
- 비판 감지 시 `"dialogue:criticism_detected"` status code + RelationshipState.cooperation -1

**추가 클래스/메서드**:
```
CriticismDetector.isCriticism(String normalizedInput) → boolean
static final String[] CRITICISM_PATTERNS
```

**테스트** (`dialogue/CriticismDetectorTest.java`):
1. "왜 그렇게 못해" → isCriticism() == true
2. "철광석 캐줘" → isCriticism() == false
3. "실망이야" → isCriticism() == true

---

### B-12. 농담/유머 가끔 섞기

**파일**: `dialogue/HumorInjector.java` (신규)

**목표**:
- 일정 확률로 유머 코드 삽입
- `HUMOR_CHANCE = 0.05` (5% 확률)
- `shouldInjectHumor(Random random)` → boolean
- `selectHumorCode(Random random)` → `"dialogue:humor:variant_1"` ~ `"dialogue:humor:variant_5"` 중 랜덤
- 전투 중/위험 상황에서는 유머 비활성: `isAppropriate(boolean inCombat, boolean isDangerous)` → boolean

**추가 클래스/메서드**:
```
HumorInjector.shouldInjectHumor(Random random) → boolean
HumorInjector.selectHumorCode(Random random) → String
HumorInjector.isAppropriate(boolean inCombat, boolean isDangerous) → boolean
static final double HUMOR_CHANCE = 0.05
static final String[] HUMOR_CODES
```

**테스트** (`dialogue/HumorInjectorTest.java`):
1. inCombat=true → isAppropriate() == false
2. inCombat=false, isDangerous=false → isAppropriate() == true
3. HUMOR_CODES 최소 5개 존재

---

### B-13. 독백 (혼잣말) — idle 시 가끔 중얼거림

**파일**: `ai/IdleMonologueScheduler.java` (신규), `ai/IdleBehaviorController.java` (수정)

**목표**:
- idle 상태에서 일정 간격으로 독백 status code 발행
- `MONOLOGUE_INTERVAL_TICKS = 2400` (2분 간격), `MONOLOGUE_CHANCE = 0.15` (15% 확률)
- `tryScheduleMonologue(long currentTick, Random random)` → `Optional<String>`
- 독백 코드: `"idle:monologue:variant_1"` ~ `"idle:monologue:variant_8"` (8가지 변형)
- 플레이어와 대화 중이거나 전투 중이면 독백 억제

**추가 클래스/메서드**:
```
IdleMonologueScheduler.tryScheduleMonologue(long currentTick, Random random) → Optional<String>
IdleMonologueScheduler.isSuppressed(boolean inConversation, boolean inCombat) → boolean
static final int MONOLOGUE_INTERVAL_TICKS = 2400
static final double MONOLOGUE_CHANCE = 0.15
static final String[] MONOLOGUE_CODES
```

**테스트** (`ai/IdleMonologueSchedulerTest.java`):
1. inConversation=true → isSuppressed() == true
2. inCombat=true → isSuppressed() == true
3. MONOLOGUE_CODES 최소 8개 존재

---

## C. 음성 시스템 고도화 (12가지)

### C-01. STT confidence 임계값 조정 가능하게 (환경변수)

**파일**: `voice/VoiceRuntimeConfig.java` (수정)

**목표**:
- `sttMinConfidence` 필드를 환경변수 `AI_COMPANION_STT_MIN_CONFIDENCE`에서 읽도록 로드 로직 확인/보강
- 환경변수 미설정 시 기본값 0.60 사용
- 런타임 중 변경 가능하도록 `VoiceRuntimeConfig.withSttMinConfidence(double)` 복사 메서드 추가
- `voice:config:stt_confidence_updated:<value>` status code (변경 시)

**추가/수정 메서드**:
```
VoiceRuntimeConfig.withSttMinConfidence(double newValue) → VoiceRuntimeConfig
VoiceRuntimeConfig.loadFromEnvironment() // 기존 메서드에서 환경변수 로드 보강
```

**테스트** (`voice/VoiceRuntimeConfigSttConfidenceTest.java`):
1. 기본 생성 → sttMinConfidence() == 0.60 (또는 레거시 0.0)
2. withSttMinConfidence(0.80) → 새 인스턴스의 sttMinConfidence() == 0.80
3. 나머지 필드 불변 확인 (withSttMinConfidence 후 ttsModel 동일)

---

### C-02. TTS 감정 톤 파라미터 (기쁨/슬픔/경계/흥분)

**파일**: `voice/VoiceEmotionTone.java` (수정), `voice/OpenAiTextToSpeechProvider.java` (수정)

**목표**:
- `VoiceEmotionTone`에 `SAD` 추가 (기존: CALM, URGENT, CHEERFUL, WORRIED, TIRED)
- `EXCITED` 추가 (흥분 톤)
- `OpenAiTextToSpeechProvider.synthesize()`에서 SAD/EXCITED 톤의 instruction 접미어 추가
- 각 tone의 instructionSuffix()가 고유한 비어있지 않은 문자열 보장

**추가/수정**:
```
VoiceEmotionTone.SAD    // "Speak softly with a somber tone."
VoiceEmotionTone.EXCITED // "Speak with high energy and excitement."
```

**테스트** (`voice/VoiceEmotionToneExtendedTest.java`):
1. SAD.instructionSuffix() → null이 아닌 비어있지 않은 문자열
2. EXCITED.instructionSuffix() → null이 아닌 비어있지 않은 문자열
3. 모든 VoiceEmotionTone 값의 instructionSuffix()가 서로 다름

---

### C-03. 음성 응답 큐 관리 (이전 재생 중이면 취소 후 새 응답)

**파일**: `voice/VoiceQueuePolicy.java` (수정), `voice/RoutedVoiceSystem.java` (수정)

**목표**:
- `VoiceQueuePolicy.OVERRIDE` 시 현재 재생 중인 음성 즉시 취소 후 새 음성 재생
- `RoutedVoiceSystem`에 현재 재생 중 트래킹: `isPlaying(UUID playerUuid)` → boolean
- `cancelCurrentPlayback(UUID playerUuid)` → 현재 재생 취소
- `voice:queue:override_cancelled` / `voice:queue:queued` / `voice:queue:discarded` status code

**추가/수정 메서드**:
```
RoutedVoiceSystem.isPlaying(UUID playerUuid) → boolean
RoutedVoiceSystem.cancelCurrentPlayback(UUID playerUuid)
RoutedVoiceSystem.queueWithPolicy(UUID playerUuid, VoiceReplyRequest request, VoiceQueuePolicy policy)
```

**테스트** (`voice/VoiceQueueOverrideTest.java`):
1. OVERRIDE 정책 + 재생 중 → cancelCurrentPlayback 호출됨
2. QUEUE 정책 + 재생 중 → 큐에 추가 (취소 없음)
3. DISCARD 정책 + 재생 중 → 새 요청 폐기

---

### C-04. 전투 중 짧은 음성 (최대 20자)

**파일**: `voice/CombatVoiceLimiter.java` (신규)

**목표**:
- 전투 상황에서 음성 응답 길이를 `COMBAT_MAX_CHARS = 20`으로 제한
- `limitForCombat(String text)` → 20자 초과 시 문장 경계에서 자르거나 앞 20자 + 말줄임
- `TtsPriorityContext.COMBAT`과 연동하여 자동 적용

**추가 클래스/메서드**:
```
CombatVoiceLimiter.limitForCombat(String text) → String
CombatVoiceLimiter.isInCombatContext(TtsPriorityContext context) → boolean
static final int COMBAT_MAX_CHARS = 20
```

**테스트** (`voice/CombatVoiceLimiterTest.java`):
1. 30자 텍스트 → 20자 이하로 잘림
2. 15자 텍스트 → 그대로 유지
3. isInCombatContext(COMBAT) == true, isInCombatContext(NORMAL) == false

---

### C-05. 평상시 음성 (최대 72자)

**파일**: `voice/NormalVoiceLimiter.java` (신규)

**목표**:
- 평상시 음성 응답 길이를 `NORMAL_MAX_CHARS = 72`로 제한
- `limitForNormal(String text)` → 72자 초과 시 문장 경계에서 자르기
- `TtsPriorityContext.NORMAL` / `TtsPriorityContext.CASUAL`과 연동

**추가 클래스/메서드**:
```
NormalVoiceLimiter.limitForNormal(String text) → String
static final int NORMAL_MAX_CHARS = 72
```

**테스트** (`voice/NormalVoiceLimiterTest.java`):
1. 100자 텍스트 → 72자 이하로 잘림
2. 50자 텍스트 → 그대로 유지
3. 정확히 72자 → 그대로 유지

---

### C-06. 음성 입력 노이즈 필터링 (VoiceNoiseFilter 활용)

**파일**: `voice/VoiceNoiseFilter.java` (수정), `voice/RoutedVoiceSystem.java` (수정)

**목표**:
- 기존 `VoiceNoiseFilter`에 고급 노이즈 패턴 감지 추가
- `detectNoisePattern(byte[] pcm16le)` → `NoiseType` enum (`SILENCE`, `STATIC`, `WIND`, `CLEAN`)
- STATIC/WIND 패턴 감지 시 `voice:noise:filtered:<type>` status code
- `audioMinRmsDb` 임계값과 별도로 주파수 분석 기반 노이즈 판정

**추가 클래스/메서드**:
```
VoiceNoiseFilter.detectNoisePattern(byte[] pcm16le) → NoiseType
NoiseType { SILENCE, STATIC, WIND, CLEAN }
NoiseType.shouldFilter() → boolean
```

**테스트** (`voice/VoiceNoiseFilterPatternTest.java`):
1. 전부 0 바이트 → SILENCE
2. 랜덤 고빈도 데이터 → STATIC
3. 정상 음성 범위 데이터 → CLEAN

---

### C-07. STT 실패 시 "못 알아들었어요" 응답

**파일**: `voice/SttFailureHandler.java` (신규), `voice/RoutedVoiceSystem.java` (수정)

**목표**:
- STT 실패(confidence 미달, 빈 결과, 에러) 시 `"voice:stt_failure:<reason>"` status code 발행
- 실패 이유: `LOW_CONFIDENCE`, `EMPTY_RESULT`, `TIMEOUT`, `ERROR`
- 연속 실패 `MAX_CONSECUTIVE_FAILURES = 3`회 시 `"voice:stt_failure:suggest_text_input"` 추가 코드
- 자연어 응답은 음성 레이어에서 status code 기반 생성 (컨트롤러에서 자연어 삽입 금지)

**추가 클래스/메서드**:
```
SttFailureHandler.handleFailure(SttFailureReason reason) → String  // status code 반환
SttFailureHandler.recordFailure() → int  // 연속 실패 횟수 반환
SttFailureHandler.resetFailureCount()
SttFailureReason { LOW_CONFIDENCE, EMPTY_RESULT, TIMEOUT, ERROR }
static final int MAX_CONSECUTIVE_FAILURES = 3
```

**테스트** (`voice/SttFailureHandlerTest.java`):
1. LOW_CONFIDENCE → "voice:stt_failure:low_confidence"
2. 3회 연속 실패 → "voice:stt_failure:suggest_text_input" 포함
3. 성공 후 resetFailureCount() → 카운터 0

---

### C-08. TTS 속도 상황별 조정 (전투=1.5x, 평시=1.2x)

**파일**: `voice/TtsSpeedAdjuster.java` (신규)

**목표**:
- 상황별 TTS 속도 자동 조정
- `COMBAT_SPEED = 1.5`, `ALERT_SPEED = 1.4`, `NORMAL_SPEED = 1.2`, `CASUAL_SPEED = 1.0`
- `getSpeed(TtsPriorityContext context)` → double
- `VoiceRuntimeConfig.ttsSpeed()` 기본값을 오버라이드하는 구조

**추가 클래스/메서드**:
```
TtsSpeedAdjuster.getSpeed(TtsPriorityContext context) → double
static final double COMBAT_SPEED = 1.5
static final double ALERT_SPEED = 1.4
static final double NORMAL_SPEED = 1.2
static final double CASUAL_SPEED = 1.0
```

**테스트** (`voice/TtsSpeedAdjusterTest.java`):
1. COMBAT → 1.5
2. NORMAL → 1.2
3. CASUAL → 1.0

---

### C-09. 음성 중복 억제 쿨다운 조정 (1.6초→상황별)

**파일**: `voice/VoiceCooldownPolicy.java` (신규), `voice/RoutedVoiceSystem.java` (수정)

**목표**:
- 상황별 음성 중복 억제 쿨다운 차등 적용
- `COMBAT_COOLDOWN_MS = 800`, `ALERT_COOLDOWN_MS = 1000`, `NORMAL_COOLDOWN_MS = 1600`, `IDLE_COOLDOWN_MS = 3000`
- `getCooldownMs(TtsPriorityContext context)` → long
- 기존 고정 1.6초 → 동적 쿨다운으로 교체

**추가 클래스/메서드**:
```
VoiceCooldownPolicy.getCooldownMs(TtsPriorityContext context) → long
VoiceCooldownPolicy.isOnCooldown(UUID playerUuid, TtsPriorityContext context, long currentTimeMs) → boolean
VoiceCooldownPolicy.recordReply(UUID playerUuid, long currentTimeMs)
static final long COMBAT_COOLDOWN_MS = 800
static final long NORMAL_COOLDOWN_MS = 1600
```

**테스트** (`voice/VoiceCooldownPolicyTest.java`):
1. COMBAT → 800ms
2. NORMAL → 1600ms
3. 쿨다운 내 요청 → isOnCooldown() == true, 경과 후 → false

---

### C-10. 음성 우선순위 (전투>경고>일반>독백)

**파일**: `voice/VoicePriorityQueue.java` (신규)

**목표**:
- 음성 요청을 우선순위에 따라 정렬 처리
- 우선순위: COMBAT(4) > ALERT(3) > NORMAL(2) > IDLE(1)
- `enqueue(VoiceReplyRequest request, TtsPriorityContext context)` → 우선순위 큐에 삽입
- `dequeue()` → 가장 높은 우선순위 요청 반환
- `MAX_QUEUE_SIZE = 10` — 초과 시 가장 낮은 우선순위 폐기

**추가 클래스/메서드**:
```
VoicePriorityQueue.enqueue(VoiceReplyRequest request, TtsPriorityContext context)
VoicePriorityQueue.dequeue() → Optional<VoiceReplyRequest>
VoicePriorityQueue.size() → int
VoicePriorityQueue.clear()
static final int MAX_QUEUE_SIZE = 10
```

**테스트** (`voice/VoicePriorityQueueTest.java`):
1. NORMAL 후 COMBAT 삽입 → dequeue() == COMBAT 요청
2. 큐 비었을 때 dequeue() → Optional.empty()
3. 11개 삽입 → size() == 10, IDLE 요청 폐기

---

### C-11. 마이크 감도 자동 조정

**파일**: `voice/MicrophoneSensitivityGate.java` (수정)

**목표**:
- 환경 노이즈 레벨 기반 마이크 감도 자동 조정
- `calibrate(byte[] ambientNoiseSample)` → 배경 노이즈 RMS 측정 후 임계값 자동 설정
- `AUTO_CALIBRATION_MARGIN_DB = 6.0` — 배경 노이즈 + 마진 = 새 임계값
- 수동 설정 시 자동 조정 비활성: `setManualThreshold(double dbThreshold)`

**추가/수정 메서드**:
```
MicrophoneSensitivityGate.calibrate(byte[] ambientNoiseSample)
MicrophoneSensitivityGate.getEffectiveThresholdDb() → double
MicrophoneSensitivityGate.setManualThreshold(double dbThreshold)
MicrophoneSensitivityGate.isAutoCalibrated() → boolean
static final double AUTO_CALIBRATION_MARGIN_DB = 6.0
```

**테스트** (`voice/MicrophoneSensitivityGateAutoCalibrationTest.java`):
1. 배경 노이즈 RMS=-30dB → 임계값=-24dB (마진 6dB)
2. setManualThreshold(-20dB) → isAutoCalibrated() == false
3. calibrate 후 isAutoCalibrated() == true

---

### C-12. 음성 전사 후처리 강화 (반복 단어, 필러 제거)

**파일**: `voice/VoiceTranscriptPostProcessor.java` (수정)

**목표**:
- 기존 연속 중복 단어 제거에 추가: 3단어 이상 반복 구문도 제거
- `deduplicatePhrase(String text, int phraseLength)` → N-gram 반복 구문 제거
- 필러 제거 대상 확장: 웃음소리("ㅋㅋ", "하하"), 감탄사("아", "음", "그") 패턴
- `EXTENDED_FILLER_PATTERNS` 상수 배열

**추가/수정 메서드**:
```
VoiceTranscriptPostProcessor.deduplicatePhrase(String text, int phraseLength) → String
VoiceTranscriptPostProcessor.removeExtendedFillers(String text) → String
static final String[] EXTENDED_FILLER_PATTERNS
```

**테스트** (`voice/VoiceTranscriptPostProcessorExtendedTest.java`):
1. "캐줘 캐줘 캐줘" → "캐줘" (구문 반복 제거)
2. "ㅋㅋㅋ 철광석 캐줘" → "철광석 캐줘" (필러 제거)
3. "아 음 그 다이아 캐줘" → "다이아 캐줘" (감탄사 필러 제거)

---

## D. 전투 대화 통합 (13가지)

### D-01. 전투 시작 시 선언

**파일**: `combat/CombatDialogueEmitter.java` (신규), `combat/CombatController.java` (수정)

**목표**:
- 전투 진입 시 `"combat:dialogue:engage:<targetTypeKey>"` status code 발행
- `emitEngageCode(String targetTypeKey)` → status code 문자열 반환
- `CombatController`의 전투 시작 로직에서 호출
- 동일 대상 연속 교전 시 중복 발행 방지 (`lastEngageTargetType` 추적)

**추가 클래스/메서드**:
```
CombatDialogueEmitter.emitEngageCode(String targetTypeKey) → String
CombatDialogueEmitter.shouldEmit(String targetTypeKey) → boolean
CombatDialogueEmitter.resetTracking()
```

**테스트** (`combat/CombatDialogueEmitterTest.java`):
1. "zombie" → "combat:dialogue:engage:zombie"
2. 같은 targetType 연속 → shouldEmit() == false (중복 방지)
3. 다른 targetType → shouldEmit() == true

---

### D-02. 전투 중 상황 보고

**파일**: `combat/CombatProgressReporter.java` (신규), `combat/CombatController.java` (수정)

**목표**:
- 전투 중 적 체력 비율 기반 진행 보고 status code
- `checkProgress(float targetHealthPct)` → `Optional<String>`
- 50% 이하: `"combat:progress:half_defeated"`, 25% 이하: `"combat:progress:almost_defeated"`
- 보고 쿨다운 `REPORT_COOLDOWN_TICKS = 60` (3초)

**추가 클래스/메서드**:
```
CombatProgressReporter.checkProgress(float targetHealthPct, long currentTick) → Optional<String>
CombatProgressReporter.resetCooldown()
static final int REPORT_COOLDOWN_TICKS = 60
static final float HALF_THRESHOLD = 0.50f
static final float ALMOST_THRESHOLD = 0.25f
```

**테스트** (`combat/CombatProgressReporterTest.java`):
1. targetHealthPct=0.45 → "combat:progress:half_defeated"
2. targetHealthPct=0.20 → "combat:progress:almost_defeated"
3. 쿨다운 내 재호출 → Optional.empty()

---

### D-03. 전투 승리 후 한마디

**파일**: `combat/CombatVictoryEmitter.java` (신규)

**목표**:
- 전투 승리 시 `"combat:dialogue:victory:<variant>"` status code (5가지 변형)
- `emitVictoryCode(Random random)` → 랜덤 변형 선택
- 연속 동일 변형 방지
- `VICTORY_CODES` static final 배열

**추가 클래스/메서드**:
```
CombatVictoryEmitter.emitVictoryCode(Random random) → String
CombatVictoryEmitter.getVariantCount() → int
static final String[] VICTORY_CODES
```

**테스트** (`combat/CombatVictoryEmitterTest.java`):
1. emitVictoryCode() → VICTORY_CODES 중 하나
2. 연속 2회 → 다른 변형
3. getVariantCount() >= 5

---

### D-04. 전투 패배/후퇴 시

**파일**: `combat/CombatDefeatEmitter.java` (신규)

**목표**:
- 전투 포기/후퇴 시 `"combat:dialogue:defeat:<reason>"` status code
- reason: `"overwhelming"`, `"low_health"`, `"too_far"` (CombatAbandonPolicy 사유와 연동)
- `emitDefeatCode(String abandonReason)` → status code

**추가 클래스/메서드**:
```
CombatDefeatEmitter.emitDefeatCode(String abandonReason) → String
CombatDefeatEmitter.isValidReason(String reason) → boolean
```

**테스트** (`combat/CombatDefeatEmitterTest.java`):
1. "low_health" → "combat:dialogue:defeat:low_health"
2. "overwhelming" → "combat:dialogue:defeat:overwhelming"
3. 잘못된 reason → isValidReason() == false

---

### D-05. 크리퍼 감지 시 특별 경고

**파일**: `combat/CreeperAlertEmitter.java` (신규), `combat/CombatController.java` (수정)

**목표**:
- 크리퍼 감지 시 즉시 `"combat:alert:creeper:<distance>"` status code 발행
- `CREEPER_ALERT_RANGE = 12.0` 블록 이내
- 크리퍼 폭발 감지 (fuse 시작) 시 `"combat:alert:creeper_fusing"` 긴급 코드
- `TtsPriorityContext.ALERT` 자동 적용

**추가 클래스/메서드**:
```
CreeperAlertEmitter.checkCreeper(String targetTypeKey, double distance) → Optional<String>
CreeperAlertEmitter.isCreeperFusing(boolean targetFusing) → boolean
static final double CREEPER_ALERT_RANGE = 12.0
```

**테스트** (`combat/CreeperAlertEmitterTest.java`):
1. targetType="creeper", distance=8.0 → present, "combat:alert:creeper:8.0"
2. targetType="zombie", distance=5.0 → Optional.empty()
3. fusing=true → "combat:alert:creeper_fusing"

---

### D-06. 보스 몹 감지 시 반응

**파일**: `combat/BossMobDetector.java` (신규)

**목표**:
- 보스 몹 타입 목록: `BOSS_TYPES` = ["wither", "ender_dragon", "elder_guardian", "warden"]
- `isBoss(String targetTypeKey)` → boolean
- 보스 감지 시 `"combat:alert:boss:<typeKey>"` status code
- `TtsPriorityContext.ALERT` 강제 적용

**추가 클래스/메서드**:
```
BossMobDetector.isBoss(String targetTypeKey) → boolean
BossMobDetector.emitBossAlert(String targetTypeKey) → String
static final String[] BOSS_TYPES
```

**테스트** (`combat/BossMobDetectorTest.java`):
1. "wither" → isBoss() == true
2. "zombie" → isBoss() == false
3. "ender_dragon" → "combat:alert:boss:ender_dragon"

---

### D-07. 전투 후 전리품 보고

**파일**: `combat/LootReportEmitter.java` (신규)

**목표**:
- 전투 승리 후 획득한 전리품 요약 status code
- `emitLootReport(Map<String, Integer> lootMap)` → `"combat:loot_report:<item1>:<count1>,<item2>:<count2>"`
- 빈 전리품 → `"combat:loot_report:none"`
- `MAX_REPORT_ITEMS = 5` (상위 5개만 보고)

**추가 클래스/메서드**:
```
LootReportEmitter.emitLootReport(Map<String, Integer> lootMap) → String
LootReportEmitter.formatLootEntry(String itemId, int count) → String
static final int MAX_REPORT_ITEMS = 5
```

**테스트** (`combat/LootReportEmitterTest.java`):
1. {"rotten_flesh": 3, "iron_sword": 1} → "combat:loot_report:rotten_flesh:3,iron_sword:1"
2. 빈 맵 → "combat:loot_report:none"
3. 6개 아이템 → 상위 5개만 포함

---

### D-08. 연속 전투 시 피로 표현

**파일**: `combat/CombatFatigueTracker.java` (신규)

**목표**:
- 연속 전투 횟수 추적, 일정 횟수 이상 시 피로 status code
- `FATIGUE_THRESHOLD = 5` — 5회 연속 전투 시 `"combat:fatigue:tired"`
- `EXHAUSTION_THRESHOLD = 10` — 10회 시 `"combat:fatigue:exhausted"`
- 전투 없이 `REST_TICKS = 6000` (5분) 경과 시 카운터 리셋

**추가 클래스/메서드**:
```
CombatFatigueTracker.recordCombat(long currentTick)
CombatFatigueTracker.checkFatigue(long currentTick) → Optional<String>
CombatFatigueTracker.getCombatCount() → int
CombatFatigueTracker.reset()
static final int FATIGUE_THRESHOLD = 5
static final int EXHAUSTION_THRESHOLD = 10
static final int REST_TICKS = 6000
```

**테스트** (`combat/CombatFatigueTrackerTest.java`):
1. 5회 전투 → checkFatigue() == "combat:fatigue:tired"
2. 10회 전투 → "combat:fatigue:exhausted"
3. REST_TICKS 경과 후 → checkFatigue() == Optional.empty() (리셋)

---

### D-09. 전투 모드 전환 알림

**파일**: `combat/CombatModeTransitionEmitter.java` (신규), `combat/CombatController.java` (수정)

**목표**:
- 전투 모드 전환(DEFENSIVE↔BALANCED↔AGGRESSIVE) 시 `"combat:mode_change:<newMode>"` status code
- `emitModeChange(CombatMode oldMode, CombatMode newMode)` → status code (같은 모드면 Optional.empty())
- 음성 레이어에서 status code → 자연어 변환 처리

**추가 클래스/메서드**:
```
CombatModeTransitionEmitter.emitModeChange(CombatMode oldMode, CombatMode newMode) → Optional<String>
```

**테스트** (`combat/CombatModeTransitionEmitterTest.java`):
1. DEFENSIVE → AGGRESSIVE → "combat:mode_change:AGGRESSIVE"
2. BALANCED → BALANCED → Optional.empty()
3. null(초기) → DEFENSIVE → "combat:mode_change:DEFENSIVE"

---

### D-10. 전투 중 플레이어 보호 시 대사

**파일**: `combat/ProtectionDialogueEmitter.java` (신규)

**목표**:
- 플레이어 보호 모드(DEFENSIVE + 플레이어 근처 적) 시 `"combat:dialogue:protecting"` status code
- `shouldEmitProtection(CombatMode mode, double distToPlayer, boolean hostileNearPlayer)` → boolean
- `PROTECTION_RANGE = 8.0` — 플레이어 8블록 이내에 적이 있을 때
- 쿨다운 `PROTECTION_EMIT_COOLDOWN_TICKS = 200`

**추가 클래스/메서드**:
```
ProtectionDialogueEmitter.shouldEmitProtection(CombatMode mode, double distToPlayer, boolean hostileNearPlayer) → boolean
ProtectionDialogueEmitter.emitProtectionCode() → String
ProtectionDialogueEmitter.isOnCooldown(long currentTick) → boolean
static final double PROTECTION_RANGE = 8.0
static final int PROTECTION_EMIT_COOLDOWN_TICKS = 200
```

**테스트** (`combat/ProtectionDialogueEmitterTest.java`):
1. DEFENSIVE + distToPlayer=5 + hostileNearPlayer=true → shouldEmitProtection() == true
2. AGGRESSIVE + hostileNearPlayer=true → false (공격 모드에선 보호 대사 없음)
3. 쿨다운 내 → isOnCooldown() == true

---

### D-11. 치명적 위험 시 강제 후퇴 + 경고

**파일**: `combat/CriticalDangerHandler.java` (신규), `combat/CombatController.java` (수정)

**목표**:
- 치명적 위험 조건: 동반자 체력 < `CRITICAL_HEALTH_PCT = 0.10` (10%) 또는 크리퍼 3블록 이내 폭발 중
- 조건 충족 시 `"combat:critical_danger:forced_retreat"` status code + 즉시 전투 중단 + 플레이어 방향 이동
- `TtsPriorityContext.COMBAT` + `VoiceQueuePolicy.OVERRIDE` 강제 적용

**추가 클래스/메서드**:
```
CriticalDangerHandler.isCriticalDanger(float healthPct, boolean creeperFusingNearby) → boolean
CriticalDangerHandler.emitCriticalDangerCode() → String
static final double CRITICAL_HEALTH_PCT = 0.10
static final double CREEPER_CRITICAL_RANGE = 3.0
```

**테스트** (`combat/CriticalDangerHandlerTest.java`):
1. healthPct=0.08 → isCriticalDanger() == true
2. creeperFusingNearby=true → isCriticalDanger() == true
3. healthPct=0.50, creeperFusingNearby=false → false

---

### D-12. 전투 경험 자랑

**파일**: `combat/CombatExperienceBragger.java` (신규)

**목표**:
- 특정 몹 유형 일정 횟수 이상 처치 시 `"combat:experience:confident:<typeKey>:<count>"` status code
- `CONFIDENCE_THRESHOLD = 10` — 10회 이상 처치한 몹
- `checkConfidence(String targetTypeKey, int defeatedCount)` → Optional<String>
- `CombatController`의 전투 완료 후 호출

**추가 클래스/메서드**:
```
CombatExperienceBragger.checkConfidence(String targetTypeKey, int defeatedCount) → Optional<String>
static final int CONFIDENCE_THRESHOLD = 10
```

**테스트** (`combat/CombatExperienceBraggerTest.java`):
1. "zombie", count=12 → present, "combat:experience:confident:zombie:12"
2. "skeleton", count=5 → Optional.empty()
3. "creeper", count=10 → present (정확히 임계값)

---

### D-13. 새로운 적 조우 시 호기심/경계 반응

**파일**: `combat/NewEnemyReactionEmitter.java` (신규)

**목표**:
- 처음 만나는 몹 유형 감지 → `"combat:new_enemy:<typeKey>"` status code
- `isNewEnemy(String targetTypeKey, Set<String> encounteredTypes)` → boolean
- 새 적 조우 시 `encounteredTypes`에 추가
- 개성(CompanionPersonality)에 따라 호기심/경계 분기: `"combat:new_enemy:curious:<typeKey>"` / `"combat:new_enemy:cautious:<typeKey>"`

**추가 클래스/메서드**:
```
NewEnemyReactionEmitter.isNewEnemy(String targetTypeKey, Set<String> encounteredTypes) → boolean
NewEnemyReactionEmitter.emitNewEnemyCode(String targetTypeKey, String personality) → String
NewEnemyReactionEmitter.registerEncounter(String targetTypeKey, Set<String> encounteredTypes)
```

**테스트** (`combat/NewEnemyReactionEmitterTest.java`):
1. "blaze" + 빈 Set → isNewEnemy() == true
2. "zombie" + {"zombie"} → isNewEnemy() == false
3. personality="CURIOUS" → "combat:new_enemy:curious:blaze"

---

## 공통 규칙 재확인

1. **status code만**: 컨트롤러에서 자연어 문자열 직접 삽입 금지. 모든 상태 전달은 `controller:category:detail` 형식 status code
2. **RegistryLexicon**: synonym→canonical ID 매핑만 담당. 비즈니스 로직 없음
3. **하드코딩 금지**: 모든 임계값은 `static final` 상수 또는 `VoiceRuntimeConfig`/`VoiceRuntimeDiagnostics` 경유
4. **테스트**: 각 작업당 최소 3개. 순수 단위 테스트 우선 (Minecraft 서버 mock 없이 작동하는 테스트)
5. **빌드**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 작업 완료 체크리스트

- [ ] A-01. 플레이어별 RelationshipState 분리 (UUID→RelationshipState 맵)
- [ ] A-02. 대화 히스토리 5턴 기억 (플레이어별)
- [ ] A-03. 플레이어 이름 기억 및 호칭 사용
- [ ] A-04. 플레이어 선호 아이템 학습
- [ ] A-05. 플레이어 활동 패턴 기억
- [ ] A-06. 멀티서버 동시 대화 처리
- [ ] A-07. 마지막 대화 시간 추적
- [ ] A-08. 플레이어가 준 선물 기억
- [ ] A-09. 플레이어 싫어하는 것 기억
- [ ] A-10. 대화 중 이전 맥락 참조
- [ ] A-11. 플레이어 닉네임 축약 사용
- [ ] A-12. 다른 플레이어 언급 구분
- [ ] B-01. 상황별 인사
- [ ] B-02. 감정→응답 톤 변화
- [ ] B-03. 플레이어 체력 걱정
- [ ] B-04. 성공 기쁨 다양화
- [ ] B-05. 실패 미안함 다양화
- [ ] B-06. 위험 경고 3단계
- [ ] B-07. 정확한 수치 답변
- [ ] B-08. 대안 제시
- [ ] B-09. 반복 명령 짜증
- [ ] B-10. 칭찬 반응
- [ ] B-11. 비판 반응
- [ ] B-12. 유머 삽입
- [ ] B-13. idle 독백
- [ ] C-01. STT confidence 환경변수
- [ ] C-02. TTS 감정 톤 확장
- [ ] C-03. 음성 큐 Override
- [ ] C-04. 전투 음성 20자 제한
- [ ] C-05. 평상시 음성 72자 제한
- [ ] C-06. 노이즈 필터링 강화
- [ ] C-07. STT 실패 응답
- [ ] C-08. TTS 속도 상황별
- [ ] C-09. 음성 쿨다운 상황별
- [ ] C-10. 음성 우선순위 큐
- [ ] C-11. 마이크 감도 자동 조정
- [ ] C-12. 전사 후처리 강화
- [ ] D-01. 전투 시작 선언
- [ ] D-02. 전투 중 상황 보고
- [ ] D-03. 전투 승리 후 대사
- [ ] D-04. 전투 패배/후퇴 대사
- [ ] D-05. 크리퍼 특별 경고
- [ ] D-06. 보스 몹 반응
- [ ] D-07. 전리품 보고
- [ ] D-08. 연속 전투 피로
- [ ] D-09. 전투 모드 전환 알림
- [ ] D-10. 플레이어 보호 대사
- [ ] D-11. 치명적 위험 강제 후퇴
- [ ] D-12. 전투 경험 자랑
- [ ] D-13. 새로운 적 호기심/경계
- [ ] 모든 50개 작업이 위 명세대로 구현됨
- [ ] 각 작업당 최소 3개 테스트 케이스 통과
- [ ] `./gradlew test` 전체 통과
- [ ] `coordination/STATE.md` Phase 41 열 업데이트

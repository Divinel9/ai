# TASK_CODEX1_PHASE37 — 대형 지시서 (50개 작업)

> **소유권**: `combat/CombatController`, `dialogue/*`, `voice/*`, `relationship/RelationshipState`
> **금지**: 자연어 문자열 직접 삽입 금지(status code만), NLU 황금 테스트셋 추가 없음, RegistryLexicon은 synonym→canonical ID 매핑만
> **빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
> **절대 하드코딩 금지** — 임계값/상수는 `static final` 상수로 선언
> **각 기능은 테스트 코드로 검증** (최소 3개 테스트 케이스)

---

## 최종 목표

이 모드의 AI 동반자가 마치 사람이 플레이하는 것처럼 보이도록:
- **변칙성**: 매번 똑같이 행동하지 않음 (확률적 편차, 개성별 편향)
- **자율성**: 플레이어 지시 없이도 스스로 판단하고 행동
- **자연스러운 대화**: 상황에 맞는 반응 (감정 상태 반영)
- **실수와 학습**: 가끔 실수하고 개선하는 패턴 (전투 경험 누적)

---

## A. 음성 시스템 완성 (10가지)

### A-01. STT confidence 임계값 설정 및 필터링

**파일**: `voice/VoiceTranscriptSanitizer.java` (수정), `voice/VoiceRuntimeConfig.java` (수정)

**목표**:
- `VoiceRuntimeConfig`에 `sttMinConfidence()` 메서드 추가 (기본값 0.60, 환경변수 `AI_COMPANION_STT_MIN_CONFIDENCE`)
- `VoiceTranscriptSanitizer.sanitize(SpeechInput)`에서 `input.confidence() < config.sttMinConfidence()`이면 `Optional.empty()` 반환
- confidence가 0.0(미설정)인 경우에는 필터링 통과 (레거시 호환)

**추가 메서드**:
```
VoiceRuntimeConfig.sttMinConfidence() → double
VoiceTranscriptSanitizer.sanitize(SpeechInput, VoiceRuntimeConfig) → Optional<SpeechInput>  // 오버로드
```

**테스트** (`voice/SttConfidenceFilterTest.java`):
1. confidence=0.85, threshold=0.60 → sanitize 통과 (결과 present)
2. confidence=0.40, threshold=0.60 → sanitize 차단 (결과 empty)
3. confidence=0.0 (기본/미설정) → 필터 없이 통과

---

### A-02. TTS 응답 우선순위 시스템 (전투 중엔 짧게, 평시엔 길게)

**파일**: `voice/RoutedVoiceSystem.java` (수정), `voice/TtsPriorityContext.java` (신규)

**목표**:
- `TtsPriorityContext` enum: `COMBAT`, `ALERT`, `NORMAL`, `CASUAL`
- `RoutedVoiceSystem.queueReply(companion, player, text, lowLatencyPreferred, TtsPriorityContext)` 오버로드 추가
- `COMBAT` → hard limit 36자, `ALERT` → 48자, `NORMAL` → 기존 96자, `CASUAL` → 120자
- 기존 `boolean lowLatencyPreferred` 로직과 병합: COMBAT/ALERT는 lowLatencyPreferred=true 강제

**추가 클래스/메서드**:
```
TtsPriorityContext { COMBAT, ALERT, NORMAL, CASUAL }
TtsPriorityContext.hardLimit() → int
RoutedVoiceSystem.queueReply(companion, player, text, lowLatencyPreferred, TtsPriorityContext)
```

**테스트** (`voice/TtsPriorityContextTest.java`):
1. COMBAT 컨텍스트 → hardLimit()=36 반환
2. queueReply COMBAT: 50자 입력 → 36자 이하로 잘림
3. queueReply CASUAL: 100자 입력 → 100자 그대로 유지 (120 이하)

---

### A-03. 음성 응답 감정 톤 조절 (상황별)

**파일**: `voice/VoiceEmotionTone.java` (신규), `voice/OpenAiTextToSpeechProvider.java` (수정)

**목표**:
- `VoiceEmotionTone` enum: `CALM`, `URGENT`, `CHEERFUL`, `WORRIED`, `TIRED`
- `VoiceReplyRequest`에 `emotionTone()` 필드 추가 (기본 `CALM`)
- `OpenAiTextToSpeechProvider.synthesize()`에서 `instructions` 파라미터에 tone 기술어 포함
  - `URGENT`: "Speak urgently and briefly."
  - `CHEERFUL`: "Speak with an upbeat, friendly tone."
  - `WORRIED`: "Speak with a concerned, careful tone."
  - `TIRED`: "Speak slowly and with less energy."
  - `CALM`: 기존 기본 문자열

**추가 클래스/메서드**:
```
VoiceEmotionTone { CALM, URGENT, CHEERFUL, WORRIED, TIRED }
VoiceEmotionTone.instructionSuffix() → String   // TTS instruction에 추가될 접미어
VoiceReplyRequest  // emotionTone 필드 추가 (record 갱신)
```

**테스트** (`voice/VoiceEmotionToneTest.java`):
1. `URGENT.instructionSuffix()`가 null이 아닌 비어 있지 않은 문자열 반환
2. `VoiceReplyRequest` 생성 시 emotionTone=null → CALM으로 폴백
3. 각 tone의 instructionSuffix()가 서로 다른 값 반환

---

### A-04. V키 입력 중 배경음 필터링 로직

**파일**: `voice/VoiceNoiseFilter.java` (신규), `voice/RoutedVoiceSystem.java` (수정)

**목표**:
- `VoiceNoiseFilter`: PCM 바이트 배열의 RMS 에너지를 계산해 임계값 미만이면 무음 판정
- `VoiceRuntimeConfig`에 `audioMinRmsDb()` 추가 (기본 -40 dBFS, 환경변수 `AI_COMPANION_AUDIO_MIN_RMS_DB`)
- `RoutedVoiceSystem.acceptPlayerAudio()` 진입부에서 `VoiceNoiseFilter.isSilent(rawAudioPcm, config)` 검사
- 무음 판정 시 STT 전송 없이 `Optional.empty()` 즉시 반환

**추가 클래스/메서드**:
```
VoiceNoiseFilter.computeRmsDb(byte[] pcm16le) → double
VoiceNoiseFilter.isSilent(byte[] pcm16le, VoiceRuntimeConfig config) → boolean
```

**테스트** (`voice/VoiceNoiseFilterTest.java`):
1. 모두 0인 PCM → isSilent()=true
2. 크기가 충분한 사인파 PCM → isSilent()=false
3. RMS가 정확히 threshold와 같을 때 → isSilent()=false (경계값: >= 통과)

---

### A-05. 음성 전사 후처리 (반복 단어 제거)

**파일**: `voice/VoiceTranscriptPostProcessor.java` (신규), `voice/RoutedVoiceSystem.java` (수정)

**목표**:
- STT 전사 결과에서 연속 중복 단어 제거 ("좋아 좋아 좋아" → "좋아")
- 필러 어구 제거 목록은 `RegistryLexicon`에 `getFillerPhrases()` 추가 (목록만, 하드코딩 금지)
- `acceptPlayerAudio()` 파이프라인에서 sanitize 이후 postProcess 단계 삽입

**추가 클래스/메서드**:
```
VoiceTranscriptPostProcessor.deduplicateConsecutive(String text) → String
VoiceTranscriptPostProcessor.removeFillers(String text, List<String> fillerPhrases) → String
VoiceTranscriptPostProcessor.process(SpeechInput input) → SpeechInput
RegistryLexicon.getFillerPhrases() → List<String>
```

**테스트** (`voice/VoiceTranscriptPostProcessorTest.java`):
1. "가줘 가줘 가줘" → "가줘"
2. 연속 중복 없는 문장 → 변경 없음
3. 필러 포함 문장 → 필러 제거 후 내용 보존

---

### A-06. 음성 큐 관리 (재생 중이면 덮어쓰기 vs 대기)

**파일**: `voice/VoiceQueuePolicy.java` (신규), `voice/RoutedVoiceSystem.java` (수정)

**목표**:
- `VoiceQueuePolicy` enum: `OVERRIDE` (전투/긴급), `QUEUE` (일반), `DISCARD` (중요도 낮음)
- `RoutedVoiceSystem`에 플레이어별 현재 재생 중인 `StreamingSpeechHandle` 추적 맵 추가
- `OVERRIDE`: 현재 재생 중인 핸들 `cancel()` 후 새 것 재생
- `QUEUE`: 현재 재생이 완료될 때까지 보류 (CompletableFuture 체인)
- `DISCARD`: 재생 중이면 새 요청 무시

**추가 클래스/메서드**:
```
VoiceQueuePolicy { OVERRIDE, QUEUE, DISCARD }
RoutedVoiceSystem.queueReply(companion, player, text, lowLatencyPreferred, TtsPriorityContext, VoiceQueuePolicy)
RoutedVoiceSystem.isCurrentlyPlaying(UUID playerUuid) → boolean
```

**테스트** (`voice/VoiceQueuePolicyTest.java`):
1. DISCARD 정책 + 재생 중 → 새 reply가 큐에 들어가지 않음
2. OVERRIDE 정책 + 재생 중 → 이전 handle.cancel() 호출됨
3. 재생 중 아닐 때 모든 정책 → 즉시 재생

---

### A-07. STT 실패 시 재시도 로직

**파일**: `voice/SttRetryPolicy.java` (신규), `voice/OpenAiSpeechToTextProvider.java` (수정)

**목표**:
- `VoiceRuntimeConfig`에 `sttMaxRetries()` (기본 2, 환경변수 `AI_COMPANION_STT_MAX_RETRIES`) 추가
- `VoiceRuntimeConfig`에 `sttRetryDelayMs()` (기본 500ms) 추가
- `OpenAiSpeechToTextProvider.transcribe()`에서 HTTP 오류(5xx) 또는 IOException 시 재시도
- 재시도 횟수 초과 시 `voice:stt_failed:max_retries` 상태 코드 로그 후 `Optional.empty()` 반환

**추가 클래스/메서드**:
```
SttRetryPolicy.executeWithRetry(Supplier<Optional<SpeechInput>>, int maxRetries, long delayMs) → Optional<SpeechInput>
VoiceRuntimeConfig.sttMaxRetries() → int
VoiceRuntimeConfig.sttRetryDelayMs() → long
```

**테스트** (`voice/SttRetryPolicyTest.java`):
1. 첫 시도 성공 → 재시도 없이 결과 반환
2. 1회 실패 후 2회 성공 → 최종적으로 결과 반환
3. maxRetries 초과 실패 → Optional.empty() 반환

---

### A-08. 음성 응답 캐싱 (같은 말 반복 방지)

**파일**: `voice/VoiceReplyCache.java` (신규), `voice/RoutedVoiceSystem.java` (수정)

**목표**:
- 기존 `recentRepliesByPlayer`의 단순 중복 비교를 확장
- `VoiceReplyCache`: 플레이어별 최근 N개 응답 해시 보관 (기본 5개, `AI_COMPANION_VOICE_CACHE_SIZE`)
- 의미론적 유사도 대신 exact match + 편집거리(Levenshtein) 임계값 이하이면 suppress
- 캐시 만료: `AI_COMPANION_VOICE_CACHE_TTL_MS` (기본 30000ms=30초)

**추가 클래스/메서드**:
```
VoiceReplyCache.shouldSuppress(UUID playerUuid, String text, long nowMs) → boolean
VoiceReplyCache.record(UUID playerUuid, String text, long nowMs)
VoiceReplyCache.levenshteinDistance(String a, String b) → int  // static, 순수 함수
VoiceRuntimeConfig.voiceCacheSize() → int
VoiceRuntimeConfig.voiceCacheTtlMs() → long
```

**테스트** (`voice/VoiceReplyCacheTest.java`):
1. 동일 문자열 30초 내 재시도 → suppress=true
2. 동일 문자열 30초 이후 → suppress=false
3. 완전히 다른 문자열 → suppress=false

---

### A-09. 음성 입력 타임아웃 처리

**파일**: `voice/VoiceInputSession.java` (신규), `voice/RoutedVoiceSystem.java` (수정)

**목표**:
- V키를 누른 시점부터 audio bytes 수신 완료까지의 시간 추적
- `VoiceRuntimeConfig.voiceInputTimeoutMs()` (기본 8000ms, `AI_COMPANION_VOICE_INPUT_TIMEOUT_MS`)
- timeout 초과 시 현재 세션 취소 + 상태 코드 `voice:input_timeout` 로그
- 정상 완료 시 세션 종료 + latency 기록 (VoiceRuntimeDiagnostics)

**추가 클래스/메서드**:
```
VoiceInputSession.start(UUID playerUuid, long nowMs)
VoiceInputSession.complete(UUID playerUuid, long nowMs) → boolean  // false if timeout
VoiceInputSession.isTimedOut(UUID playerUuid, long nowMs, long timeoutMs) → boolean
VoiceRuntimeConfig.voiceInputTimeoutMs() → long
```

**테스트** (`voice/VoiceInputSessionTest.java`):
1. 5초 내 complete → isTimedOut()=false
2. 10초 후 complete (timeout=8000ms) → isTimedOut()=true
3. start 없이 complete → false 반환 (NPE 없음)

---

### A-10. 마이크 감도 임계값 설정

**파일**: `voice/MicrophoneSensitivityGate.java` (신규), `voice/VoiceNoiseFilter.java` (수정)

**목표**:
- `MicrophoneSensitivityGate`: 슬라이딩 윈도우(최근 10프레임)로 배경 소음 레벨 자동 추적
- 현재 프레임 RMS가 배경 소음 평균 + `AI_COMPANION_MIC_SENSITIVITY_DB` (기본 6 dBFS) 이상이면 유의미한 입력 판정
- 자동 보정 모드: 조용한 환경에서는 임계값이 낮아지고, 시끄러운 환경에서는 높아짐

**추가 클래스/메서드**:
```
MicrophoneSensitivityGate.updateBackgroundLevel(double rmsDb)
MicrophoneSensitivityGate.isSignificantInput(double rmsDb) → boolean
MicrophoneSensitivityGate.getAdaptiveThresholdDb() → double
VoiceRuntimeConfig.micSensitivityOffsetDb() → double
```

**테스트** (`voice/MicrophoneSensitivityGateTest.java`):
1. 배경 -50dB 환경에서 -44dB 입력 → isSignificantInput()=true
2. 배경 -30dB 환경에서 -44dB 입력 → isSignificantInput()=false (배경+6 초과 못 함)
3. 10프레임 배경 노출 후 getAdaptiveThresholdDb() → 배경평균+offset 값 반환

---

## B. NLU 강화 (10가지)

### B-01. 복합 명령 파싱 ("A 하고 나서 B 해줘")

**파일**: `dialogue/CompoundCommandParser.java` (신규), `dialogue/KoreanIntentHeuristics.java` (수정)

**목표**:
- "A 하고 나서 B 해줘" 형식을 `[IntentA, IntentB]` 순서 목록으로 파싱
- 분리 키워드: RegistryLexicon에 `getSequenceConjunctions()` 추가 (예: "하고 나서", "그 다음에", "이후에")
- `KoreanIntentHeuristics.inferSequence(text)` → `List<DialogueIntent>` (1개이면 기존 경로)
- `ActionRegistry`에서 순서 목록이면 순차 큐에 넣기

**추가 클래스/메서드**:
```
CompoundCommandParser.splitSequential(String text, List<String> conjunctions) → List<String>
CompoundCommandParser.parseSequence(String text, KoreanIntentHeuristics heuristics) → List<DialogueIntent>
RegistryLexicon.getSequenceConjunctions() → List<String>
KoreanIntentHeuristics.inferSequence(String normalized, String original) → List<DialogueIntent>
```

**테스트** (`dialogue/CompoundCommandParserTest.java`):
1. "나무 베고 나서 돌 캐줘" → 2개의 DialogueIntent 반환
2. 단일 명령 "나무 베줘" → 1개의 DialogueIntent 반환
3. 3단계 "A 하고 나서 B 하고 나서 C 해줘" → 3개 반환

---

### B-02. 부정 명령 인식 ("하지 마", "그만해")

**파일**: `dialogue/NegationDetector.java` (신규), `dialogue/KoreanIntentHeuristics.java` (수정)

**목표**:
- 부정 접두/접미 패턴 목록: RegistryLexicon에 `getNegationSuffixes()`, `getNegationPrefixes()` 추가
- 부정이 감지되면 기존 intent의 `subaction`에 `negated:` 접두사 붙임 또는 CANCEL_TASK intent 반환
- "공격하지 마" → `stop_combat` 또는 `negated:attack_target` intent

**추가 클래스/메서드**:
```
NegationDetector.isNegated(String text, List<String> suffixes, List<String> prefixes) → boolean
NegationDetector.extractNegatedCore(String text) → String  // 부정어 제거 후 핵심 동사구
RegistryLexicon.getNegationSuffixes() → List<String>
RegistryLexicon.getNegationPrefixes() → List<String>
```

**테스트** (`dialogue/NegationDetectorTest.java`):
1. "공격하지 마" → isNegated()=true
2. "공격해줘" → isNegated()=false
3. "절대 가지 마" → isNegated()=true, extractNegatedCore()에서 "가" 추출

---

### B-03. 조건부 명령 인식 ("적이 오면 알려줘")

**파일**: `dialogue/ConditionalCommandParser.java` (신규)

**목표**:
- 조건 트리거 키워드: RegistryLexicon에 `getConditionalTriggers()` (예: "오면", "되면", "발견하면")
- 파싱 결과: `ConditionalIntent { condition: String, action: DialogueIntent }`
- 조건 등록 → `MemorySystem`에 pending condition으로 저장 (별도 구조 추가)
- 틱마다 조건 평가 로직은 stub으로 남기고 인터페이스만 정의

**추가 클래스/메서드**:
```
ConditionalIntent { conditionText: String, actionIntent: DialogueIntent }
ConditionalCommandParser.parse(String text, KoreanIntentHeuristics heuristics) → Optional<ConditionalIntent>
RegistryLexicon.getConditionalTriggers() → List<String>
```

**테스트** (`dialogue/ConditionalCommandParserTest.java`):
1. "적이 오면 알려줘" → ConditionalIntent present, conditionText 포함
2. 조건어 없는 단순 명령 → Optional.empty()
3. "체력이 낮아지면 도망가줘" → ConditionalIntent present

---

### B-04. 수량 표현 확장 ("조금", "많이", "전부")

**파일**: `dialogue/SlotExtractor.java` (수정)

**목표**:
- 기존 숫자 파싱에 퍼지 수량 어휘 추가
- RegistryLexicon에 `getQuantityMappings()` → `Map<String, Integer>` 반환 ("조금"→3, "많이"→16, "전부"→-1)
- -1은 "인벤 허용치 전부" 또는 "발견한 전부"로 컨트롤러에서 처리
- `SlotExtractor.extractQuantity(text)` 기존 로직에 fuzzy quantity 단계 추가

**추가 메서드**:
```
RegistryLexicon.getQuantityMappings() → Map<String, Integer>
SlotExtractor.extractFuzzyQuantity(String text, Map<String, Integer> mappings) → OptionalInt
```

**테스트** (`dialogue/SlotExtractorQuantityTest.java`):
1. "조금 캐줘" → extractFuzzyQuantity()=3
2. "전부 가져와" → extractFuzzyQuantity()=-1
3. "10개 캐줘" → 기존 숫자 파싱 우선 (fuzzy 미개입)

---

### B-05. 감탄사/욕설 감지 및 무시

**파일**: `dialogue/ExclamationFilter.java` (신규), `dialogue/KoreanIntentHeuristics.java` (수정)

**목표**:
- RegistryLexicon에 `getExclamationPatterns()` 추가 (욕설/감탄사 패턴 목록, 정규표현식 금지, 단어 목록으로)
- `infer()` 최상단에서 exclamation-only 입력이면 `Optional.empty()` 반환 (동작 없음)
- 감탄사 + 실질 명령 혼합이면 감탄사 제거 후 명령만 파싱 계속

**추가 클래스/메서드**:
```
ExclamationFilter.isExclamationOnly(String text, List<String> patterns) → boolean
ExclamationFilter.stripExclamations(String text, List<String> patterns) → String
RegistryLexicon.getExclamationPatterns() → List<String>
```

**테스트** (`dialogue/ExclamationFilterTest.java`):
1. 순수 감탄사 입력 → isExclamationOnly()=true
2. 감탄사 + "나무 캐줘" → isExclamationOnly()=false, strip 후 "나무 캐줘"만 남음
3. 일반 명령문 → isExclamationOnly()=false

---

### B-06. 의문문 vs 명령문 구분

**파일**: `dialogue/SentenceTypeDetector.java` (신규)

**목표**:
- 의문문 어미 목록: RegistryLexicon에 `getInterrogativeSuffixes()` (예: "야?", "니?", "어?", "나?")
- 의문문이면 intent category를 `observation_reporting` 쪽으로 편향
- 명령문이면 기존 action intent 흐름 유지
- `SentenceType` enum: `INTERROGATIVE`, `IMPERATIVE`, `DECLARATIVE`

**추가 클래스/메서드**:
```
SentenceType { INTERROGATIVE, IMPERATIVE, DECLARATIVE }
SentenceTypeDetector.detect(String text) → SentenceType
RegistryLexicon.getInterrogativeSuffixes() → List<String>
```

**테스트** (`dialogue/SentenceTypeDetectorTest.java`):
1. "지금 어디야?" → INTERROGATIVE
2. "나무 캐줘" → IMPERATIVE
3. "알겠어" → DECLARATIVE

---

### B-07. 반복 요청 감지 (같은 명령 연속 2회 → 확인 요청)

**파일**: `dialogue/RepeatRequestDetector.java` (신규), `dialogue/AsyncDialogueOrchestrator.java` (수정)

**목표**:
- 플레이어별 마지막 intent subaction + 타임스탬프 추적
- 동일 subaction이 30초 이내 2회 연속 → `confirm_repeated_request` status code 발생 후 플레이어에게 확인 요청
- 3회 이상 → 무조건 실행 (이미 확인된 것으로 간주)

**추가 클래스/메서드**:
```
RepeatRequestDetector.record(UUID playerUuid, String subaction, long nowMs)
RepeatRequestDetector.getConsecutiveCount(UUID playerUuid, String subaction, long nowMs, long windowMs) → int
RepeatRequestDetector.shouldRequestConfirmation(UUID playerUuid, String subaction, long nowMs) → boolean
```

**테스트** (`dialogue/RepeatRequestDetectorTest.java`):
1. 동일 subaction 2회 30초 내 → shouldRequestConfirmation()=true
2. 동일 subaction 2회지만 30초 이후 → shouldRequestConfirmation()=false
3. 3회 → shouldRequestConfirmation()=false (이미 확인됨)

---

### B-08. 불완전 문장 처리 ("그거... 좀...")

**파일**: `dialogue/IncompleteSentenceHandler.java` (신규), `dialogue/KoreanIntentHeuristics.java` (수정)

**목표**:
- 줄임말/말줄임표 패턴 감지: 3단어 이하 + `...` 또는 말 끊김 패턴
- 감지 시 마지막 성공 intent를 재사용하거나 `request_clarification` status code 발생
- 플레이어별 `lastSuccessfulIntent` 캐시 유지 (30초 TTL)

**추가 클래스/메서드**:
```
IncompleteSentenceHandler.isIncomplete(String text) → boolean
IncompleteSentenceHandler.recoverFromContext(UUID playerUuid, long nowMs) → Optional<DialogueIntent>
IncompleteSentenceHandler.recordSuccess(UUID playerUuid, DialogueIntent intent, long nowMs)
```

**테스트** (`dialogue/IncompleteSentenceHandlerTest.java`):
1. "그거... 좀..." → isIncomplete()=true
2. 완전한 문장 → isIncomplete()=false
3. 불완전 + 이전 컨텍스트 있음 → recoverFromContext()가 이전 intent 반환

---

### B-09. 긴급도 파싱 ("빨리", "급해", "천천히")

**파일**: `dialogue/UrgencyExtractor.java` (신규)

**목표**:
- `UrgencyLevel` enum: `HIGH`, `NORMAL`, `LOW`
- RegistryLexicon에 `getHighUrgencyKeywords()`, `getLowUrgencyKeywords()` 추가
- `DialogueIntent`에 `urgencyLevel` 필드 추가
- HIGH urgency → TtsPriorityContext.ALERT 연동, 작업 속도 파라미터에 영향

**추가 클래스/메서드**:
```
UrgencyLevel { HIGH, NORMAL, LOW }
UrgencyExtractor.extract(String text) → UrgencyLevel
RegistryLexicon.getHighUrgencyKeywords() → List<String>
RegistryLexicon.getLowUrgencyKeywords() → List<String>
```

**테스트** (`dialogue/UrgencyExtractorTest.java`):
1. "빨리 캐줘" → HIGH
2. "천천히 가줘" → LOW
3. "나무 캐줘" (중립) → NORMAL

---

### B-10. 대상 지시어 파싱 ("저기 있는 거", "아까 그거")

**파일**: `dialogue/ReferentResolver.java` (신규), `dialogue/ContextResolver.java` (수정)

**목표**:
- 지시어 목록: RegistryLexicon에 `getProximalDeictic()` ("이거", "여기"), `getDistalDeictic()` ("저거", "저기"), `getAnaphoricDeictic()` ("그거", "아까 그거")
- PROXIMAL → 플레이어 반경 5블록 내 가장 가까운 개체/블록
- DISTAL → 플레이어 시선 방향 개체/블록
- ANAPHORIC → MemorySystem에서 마지막으로 언급된 개체/블록 ID 조회
- 해석 결과를 `DialogueIntent`의 slot에 채워서 반환

**추가 클래스/메서드**:
```
ReferentResolver.resolveProximal(CompanionPerceptionSnapshot perception) → Optional<String> // entity/block ID
ReferentResolver.resolveDistal(ServerPlayerEntity player) → Optional<String>
ReferentResolver.resolveAnaphoric(MemorySystem memory) → Optional<String>
RegistryLexicon.getProximalDeictic() → List<String>
RegistryLexicon.getDistalDeictic() → List<String>
RegistryLexicon.getAnaphoricDeictic() → List<String>
```

**테스트** (`dialogue/ReferentResolverTest.java`):
1. PROXIMAL 지시어 + perception에 인근 개체 → Optional present
2. ANAPHORIC 지시어 + MemorySystem에 기록 없음 → Optional.empty()
3. DISTAL 지시어 + 플레이어 시선 방향 블록 → 블록 ID 반환

---

## C. 전투 AI 고도화 (15가지)

### C-01. 다중 적 동시 처리 우선순위 알고리즘

**파일**: `combat/CombatTargeting.java` (수정), `combat/ThreatPriorityCalculator.java` (신규)

**목표**:
- 기존 단순 위협도(CREEPER=100, RANGED=60, MELEE=30)를 `ThreatPriorityCalculator`로 분리
- 거리·체력·공격력·개체 수를 조합한 복합 위협 점수 계산
- 다중 적 목록을 정렬해 최고 위협 대상부터 순서대로 처리

**추가 클래스/메서드**:
```
ThreatPriorityCalculator.computeScore(MobEntity mob, CompanionEntity companion) → int
ThreatPriorityCalculator.rankByThreat(List<MobEntity> mobs, CompanionEntity companion) → List<MobEntity>
```

**테스트** (`combat/ThreatPriorityCalculatorTest.java`):
1. 크리퍼 vs 좀비 → 크리퍼가 더 높은 점수
2. 동일 몹 종류지만 거리가 다름 → 가까운 쪽이 더 높은 점수
3. 빈 목록 → 빈 정렬 결과 반환

---

### C-02. 크리퍼 근접 시 자동 후퇴 거리 동적 조정

**파일**: `combat/CombatController.java` (수정)

**목표**:
- 기존 `CREEPER_SAFE_DISTANCE_SQUARED=16.0` 고정을 동적화
- 크리퍼가 팽창(charged) 상태이면 안전 거리 2배 증가
- 여러 크리퍼 동시 존재 시 안전 거리 = `base * (1 + 0.5 * creeperCount)`
- 계산 결과를 `dynamicCreeperSafeDistanceSq` 필드에 매 틱 갱신

**추가 메서드**:
```
CombatController.computeDynamicCreeperSafeDistanceSq(List<CreeperEntity> nearbyCreeperEntities) → double
CombatController.isChargedCreeper(CreeperEntity creeper) → boolean
```

**테스트** (`combat/CombatCreeperRetreatTest.java`):
1. 일반 크리퍼 1마리 → 기본 거리 반환
2. Charged 크리퍼 1마리 → 2배 거리 반환
3. 일반 크리퍼 2마리 → 1.5배 거리 반환

---

### C-03. 화살/발사체 회피 패턴

**파일**: `combat/ProjectileEvader.java` (신규), `combat/CombatController.java` (수정)

**목표**:
- `ProjectileEvader`: 주변 발사체(화살, 불덩이) 감지 + 예상 경로 계산
- 발사체가 자신을 향하면 수직 방향으로 회피 이동
- 회피 쿨다운: `PROJECTILE_EVADE_COOLDOWN_TICKS=8` (상수로 선언)
- 발사체 위험도 판단: 발사체 velocity 방향이 동반자 방향과 60도 이내이면 위험

**추가 클래스/메서드**:
```
ProjectileEvader.detectIncomingProjectiles(ServerWorld world, CompanionEntity companion, double radius) → List<ProjectileEntity>
ProjectileEvader.isThreateningProjectile(ProjectileEntity proj, CompanionEntity companion, double angleThresholdDeg) → boolean
ProjectileEvader.computeEvadeDirection(ProjectileEntity proj, CompanionEntity companion) → Vec3d
```

**테스트** (`combat/ProjectileEvaderTest.java`):
1. 발사체가 동반자 정면에서 접근 → isThreateningProjectile()=true
2. 발사체가 수직으로 지나감 → isThreateningProjectile()=false
3. computeEvadeDirection()이 발사체 속도와 수직 방향 반환

---

### C-04. 전투 중 플레이어 보호 포지셔닝

**파일**: `combat/ProtectionPositioningStrategy.java` (신규), `combat/CombatController.java` (수정)

**목표**:
- protect_player 모드 활성화 시 동반자는 플레이어와 적 사이 중간 지점에 포지셔닝
- 플레이어 후방이 아닌 전방에서 방패 역할
- 인터포징 각도: 플레이어→적 벡터 방향에서 플레이어로부터 3블록 앞
- 매 틱 재계산, 타겟 이동 시 재포지셔닝

**추가 클래스/메서드**:
```
ProtectionPositioningStrategy.computeInterpositionPos(Vec3d playerPos, Vec3d targetPos, double distance) → Vec3d
ProtectionPositioningStrategy.isInProtectionRange(CompanionEntity companion, ServerPlayerEntity player, MobEntity target) → boolean
```

**테스트** (`combat/ProtectionPositioningStrategyTest.java`):
1. 플레이어(0,0,0) 적(10,0,0) → 인터포징 위치가 (3,0,0) 근방
2. 이미 올바른 위치에 있으면 재이동 없음
3. 플레이어 이동 시 재포지셔닝 목표 갱신

---

### C-05. 적 패턴 학습 (같은 몹 3회 이상 만날 시 전략 변경)

**파일**: `combat/EnemyPatternLearner.java` (신규), `combat/CombatController.java` (수정)

**목표**:
- 몹 종류별 전투 결과(승리/패배/무승부) 기록 (`combatDefeatedTypeCounts` 확장)
- 같은 종류 3회 이상 조우 → "learned" 상태 플래그 활성화
- learned 상태에서는 전투 시작 전 `combat:learned_strategy:<mobType>` status code 발생
- 학습된 전략: 크리퍼 → 원거리 유지 강제, 스켈레톤 → 지그재그 접근, 기타 → 기본값

**추가 클래스/메서드**:
```
EnemyPatternLearner.recordEncounter(String mobTypeKey, boolean won)
EnemyPatternLearner.getEncounterCount(String mobTypeKey) → int
EnemyPatternLearner.isLearnedEnemy(String mobTypeKey) → boolean
EnemyPatternLearner.getLearnedStrategy(String mobTypeKey) → CombatStrategyHint
CombatStrategyHint { KEEP_RANGE, ZIGZAG_APPROACH, DEFAULT }
```

**테스트** (`combat/EnemyPatternLearnerTest.java`):
1. 2회 조우 → isLearnedEnemy()=false
2. 3회 조우 → isLearnedEnemy()=true
3. learned creeper → getLearnedStrategy()=KEEP_RANGE

---

### C-06. 근접/원거리 무기 자동 전환 판단

**파일**: `combat/WeaponSwitchAdvisor.java` (신규), `combat/CombatController.java` (수정)

**목표**:
- 인벤토리에서 활/석궁 존재 여부 확인
- 적과의 거리 > `RANGED_PREFERRED_DISTANCE_M` (기본 8.0m): 원거리 무기로 전환
- 적과의 거리 < `MELEE_PREFERRED_DISTANCE_M` (기본 3.0m): 근접 무기로 전환
- 전환 시 `combat:weapon_switch:ranged|melee` status code 발생

**추가 클래스/메서드**:
```
WeaponSwitchAdvisor.recommendWeapon(double distanceToTarget, CompanionEntity companion) → WeaponType
WeaponType { MELEE, RANGED, NONE }
WeaponSwitchAdvisor.hasRangedWeapon(CompanionEntity companion) → boolean
```

**테스트** (`combat/WeaponSwitchAdvisorTest.java`):
1. 거리 10m + 활 보유 → RANGED
2. 거리 2m + 활 보유 → MELEE (근접이 유리)
3. 거리 10m + 활 없음 → MELEE (선택지 없음)

---

### C-07. 전투 후 자동 회복 대기 (체력 < 50% 시)

**파일**: `combat/CombatController.java` (수정)

**목표**:
- 전투 종료 직후 체력 비율 확인
- 체력 < `AUTO_RECOVERY_HEALTH_THRESHOLD` (기본 0.50f)이면 `combat:recovery_wait` status code
- 회복 대기 중 적 없으면 WAIT 상태 진입, 배고픔 bar가 충분하면 자동 재생 대기
- 회복 완료(체력 90% 이상) 또는 새 적 감지 시 대기 종료

**추가 필드/메서드**:
```
private boolean awaitingRecovery
private long recoveryStartTick
CombatController.startRecoveryWait()
CombatController.isRecoveryComplete(CompanionEntity companion) → boolean
static final float AUTO_RECOVERY_HEALTH_THRESHOLD = 0.50f
static final float AUTO_RECOVERY_TARGET_RATIO = 0.90f
```

**테스트** (`combat/CombatRecoveryWaitTest.java`):
1. 체력 40% → startRecoveryWait() 후 isRecoveryComplete()=false
2. 체력 95% → isRecoveryComplete()=true
3. 회복 대기 중 적 감지 → 대기 중단

---

### C-08. 야간 전투 시 추가 경계 강화

**파일**: `combat/NightCombatModifier.java` (신규), `combat/CombatController.java` (수정)

**목표**:
- 게임 시간이 야간(13000~23000 ticks)이면 SCAN_RANGE를 1.5배 확대
- 야간에는 target 탐색 주기를 절반으로 줄임 (매 틱 → 매 5틱)
- 야간 경계 상태 진입 시 `combat:night_alert` status code 발생 (세션당 1회)

**추가 클래스/메서드**:
```
NightCombatModifier.isNight(long worldTimeTicks) → boolean
NightCombatModifier.adjustedScanRange(double baseScanRange, boolean isNight) → double
NightCombatModifier.adjustedScanInterval(int baseInterval, boolean isNight) → int
```

**테스트** (`combat/NightCombatModifierTest.java`):
1. worldTime=14000 → isNight()=true
2. worldTime=6000 → isNight()=false
3. 야간 → adjustedScanRange()가 baseScanRange * 1.5 반환

---

### C-09. 몹 그룹 감지 (3마리 이상 = 위험 판단)

**파일**: `combat/MobGroupDetector.java` (신규), `combat/CombatController.java` (수정)

**목표**:
- 스캔 범위 내 적대 몹 수 집계
- `GROUP_DANGER_THRESHOLD=3` 이상이면 "group danger" 상태 → `combat:group_danger:<count>` status code
- 그룹 위험 시 단독 교전 금지 → 플레이어에게 경보 후 후퇴 유도

**추가 클래스/메서드**:
```
MobGroupDetector.countNearbyHostiles(ServerWorld world, Vec3d center, double radius) → int
MobGroupDetector.isGroupDanger(int hostileCount) → boolean
static final int GROUP_DANGER_THRESHOLD = 3
```

**테스트** (`combat/MobGroupDetectorTest.java`):
1. 적 2마리 → isGroupDanger()=false
2. 적 3마리 → isGroupDanger()=true
3. 적 5마리 → isGroupDanger()=true, count=5

---

### C-10. 전투 포기 및 플레이어에게 달려가기 조건

**파일**: `combat/CombatAbandonPolicy.java` (신규), `combat/CombatController.java` (수정)

**목표**:
- 전투 포기 조건 (OR): 체력 < 20%, 플레이어와 거리 > 30블록, 적 그룹 위험 + 체력 < 50%
- 조건 충족 시 `combat:abandon:<reason>` status code + 플레이어 방향으로 전력 이동
- 전투 포기 후 10초 내 재전투 진입 방지 (cooldown)

**추가 클래스/메서드**:
```
CombatAbandonPolicy.shouldAbandon(CompanionEntity companion, ServerPlayerEntity player, int nearbyHostiles) → Optional<String>  // reason
CombatAbandonPolicy.startAbandonCooldown(long nowTick)
CombatAbandonPolicy.isInAbandonCooldown(long nowTick) → boolean
```

**테스트** (`combat/CombatAbandonPolicyTest.java`):
1. 체력 15% → shouldAbandon() present, reason="low_health"
2. 체력 60% + 플레이어 거리 35블록 → shouldAbandon() present, reason="too_far"
3. 체력 80% + 플레이어 거리 5블록 + 적 1마리 → shouldAbandon() empty

---

### C-11. 화염저항 상태에서 용암 인근 전투 허용

**파일**: `combat/HazardCombatAllowlist.java` (신규), `combat/CombatController.java` (수정)

**목표**:
- 기존 용암 근처 전투 회피 로직에 화염저항 포션 효과 체크 추가
- `HazardCombatAllowlist.isFireResistanceActive(CompanionEntity companion)` → StatusEffect 확인
- 화염저항 활성 시 `combat:lava_allowed` 로그, 용암 근처 이동 제한 해제

**추가 클래스/메서드**:
```
HazardCombatAllowlist.isFireResistanceActive(CompanionEntity companion) → boolean
HazardCombatAllowlist.isLavaNearby(ServerWorld world, Vec3d pos, int radius) → boolean
HazardCombatAllowlist.canFightNearLava(CompanionEntity companion, ServerWorld world) → boolean
```

**테스트** (`combat/HazardCombatAllowlistTest.java`):
1. 화염저항 없음 + 용암 근처 → canFightNearLava()=false
2. 화염저항 있음 + 용암 근처 → canFightNearLava()=true
3. 화염저항 없음 + 용암 없음 → canFightNearLava()=true

---

### C-12. 전투 경험치 누적 → RelationshipState cooperation +

**파일**: `combat/CombatController.java` (수정), `relationship/RelationshipState.java` (수정)

**목표**:
- 적 처치 시 `RelationshipState.addCooperation(amount)` 호출
- amount = `BASE_COMBAT_COOP_GAIN(2.0f)` * 몹 위협도 배율 (크리퍼=2x, 일반=1x)
- 100% 이상은 cap
- 전투 세션당 cooperation 증가분 누적 → 세션 종료 시 `combat:cooperation_gained:<amount>` 로그

**추가 메서드**:
```
RelationshipState.addCooperation(float amount)
CombatController.recordCombatCooperationGain(String mobTypeKey, RelationshipState relationship)
static final float BASE_COMBAT_COOP_GAIN = 2.0f
```

**테스트** (`combat/CombatCooperationTest.java`):
1. 좀비 처치 → cooperation += 2.0f
2. 크리퍼 처치 → cooperation += 4.0f (2x 배율)
3. cooperation 99.0 + 좀비 처치 → cooperation = 100.0 (cap)

---

### C-13. 보스 몹 감지 및 특수 전략

**파일**: `combat/BossMobDetector.java` (신규), `combat/CombatController.java` (수정)

**목표**:
- 보스 판정 기준: `EntityType`이 `wither`, `ender_dragon`, `elder_guardian`이거나 max health > 100
- 보스 감지 시 `combat:boss_detected:<bossType>` status code + 특수 전략 플래그 활성
- 보스 특수 전략: 원거리 유지 강제, 플레이어 위치로 자주 확인 이동, 피해 30% 증가 판정 로직

**추가 클래스/메서드**:
```
BossMobDetector.isBoss(MobEntity mob) → boolean
BossMobDetector.getBossType(MobEntity mob) → String
BossMobDetector.applyBossStrategy(CombatController controller, MobEntity boss)
```

**테스트** (`combat/BossMobDetectorTest.java`):
1. Wither → isBoss()=true, getBossType()="wither"
2. 일반 좀비 → isBoss()=false
3. max health 150인 커스텀 몹 → isBoss()=true

---

### C-14. 아이템 드랍 전투 후 자동 수거

**파일**: `combat/CombatController.java` (수정) — 기존 loot after combat 로직 강화

**목표**:
- 기존 `pendingLootAnchor` 로직에 우선순위 기반 수거 추가
- 아이템 가치 점수 (희귀 아이템 > 일반): `RegistryLexicon`에 `getLootPriorityItems()` 추가
- 인벤토리 70% 이상 찼을 때는 가치 높은 아이템만 수거
- 수거 완료 후 `combat:loot_collected:<count>items` status code

**추가 메서드**:
```
CombatController.scoreLootItem(ItemStack stack) → int
CombatController.shouldCollectItem(ItemStack stack, boolean inventoryPressured) → boolean
RegistryLexicon.getLootPriorityItems() → Set<String>  // canonical item IDs
```

**테스트** (`combat/CombatLootCollectionTest.java`):
1. 다이아몬드 드랍 + 인벤 70% → 수거함
2. 흙 드랍 + 인벤 70% → 수거 안 함
3. 흙 드랍 + 인벤 30% → 수거함

---

### C-15. 전투 중 인벤토리 꽉 찰 경우 중요 아이템 우선 보관

**파일**: `combat/CombatInventoryManager.java` (신규), `combat/CombatController.java` (수정)

**목표**:
- 전투 중 인벤 100% 찼을 때 버려야 할 아이템 목록 우선순위화
- 버릴 순서: 흙/자갈/모래 → 조약돌 → 일반 목재 → 기타
- 중요 아이템(장비, 광석, 희귀 아이템)은 절대 버리지 않음
- `RegistryLexicon.getDiscardableItems()` — 버릴 수 있는 아이템 목록 반환

**추가 클래스/메서드**:
```
CombatInventoryManager.getDiscardPriority(ItemStack stack) → int  // 높을수록 먼저 버림
CombatInventoryManager.findItemToDiscard(CompanionEntity companion) → Optional<ItemStack>
RegistryLexicon.getDiscardableItems() → List<String>  // canonical IDs, 버릴 수 있는 순서
```

**테스트** (`combat/CombatInventoryManagerTest.java`):
1. 인벤에 흙 + 철광석 → discard 대상 = 흙
2. 인벤에 다이아몬드만 → findItemToDiscard()=empty (버릴 것 없음)
3. 인벤에 조약돌 + 흙 → 흙이 더 높은 우선순위 (먼저 버림)

---

## D. 감정/자율성 시스템 (15가지)

### D-01. EmotionState enum 정의

**파일**: `emotion/EmotionState.java` (신규)

**목표**:
- `EmotionState` enum: `CALM`, `ALERT`, `AFRAID`, `EXCITED`, `TIRED`
- 각 상태에 `baseSpeedModifier()` (float), `scanRangeModifier()` (float) 메서드
- `AFRAID`: speed=0.8f, scan=1.5f / `EXCITED`: speed=1.2f, scan=1.0f / `TIRED`: speed=0.7f, scan=0.8f
- 모든 modifier는 상수로 선언 (하드코딩 금지)

**추가 클래스**:
```
EmotionState { CALM, ALERT, AFRAID, EXCITED, TIRED }
EmotionState.baseSpeedModifier() → float
EmotionState.scanRangeModifier() → float
EmotionState.movementDescription() → String  // 로그용 설명자 (영문, 하드코딩 아닌 enum 내 상수)
```

**테스트** (`emotion/EmotionStateTest.java`):
1. TIRED.baseSpeedModifier() < CALM.baseSpeedModifier()
2. AFRAID.scanRangeModifier() > CALM.scanRangeModifier()
3. 모든 enum 값에 대해 null이 아닌 movementDescription() 반환

---

### D-02. 체력 % → EmotionState 자동 전환

**파일**: `emotion/EmotionStateEngine.java` (신규), `ai/CompanionBrain.java` (수정)

**목표**:
- `EmotionStateEngine.computeFromHealth(float healthPct)` → EmotionState
  - healthPct < 20% → AFRAID
  - healthPct < 50% → ALERT
  - healthPct >= 80% → CALM 또는 EXCITED (랜덤 10% 확률로 EXCITED)
- 매 20틱마다 재계산 (매 틱 재계산 금지 — 성능 이유)
- 상태 변경 시 `emotion:transition:<prev>-><next>` 로그

**추가 클래스/메서드**:
```
EmotionStateEngine.computeFromHealth(float healthPct) → EmotionState
EmotionStateEngine.computeFromHealth(float healthPct, Random random) → EmotionState  // 테스트용 오버로드
EmotionStateEngine.tick(CompanionEntity companion, long worldTick) → Optional<EmotionState>  // 20틱마다 갱신
```

**테스트** (`emotion/EmotionStateEngineHealthTest.java`):
1. healthPct=15% → AFRAID
2. healthPct=45% → ALERT
3. healthPct=90%, random=seeded(excited 확률) → EXCITED 가능

---

### D-03. 야간 → ALERT 상태 자동 전환

**파일**: `emotion/EmotionStateEngine.java` (수정)

**목표**:
- `computeFromEnvironment(float healthPct, boolean isNight, int nearbyHostiles)` 오버로드 추가
- 야간이면 최소 ALERT 보장 (CALM 불가)
- 야간 + 적 2마리 이상 → 최소 AFRAID
- 주간이면 기존 health 기반 로직만 적용

**추가 메서드**:
```
EmotionStateEngine.computeFromEnvironment(float healthPct, boolean isNight, int nearbyHostiles) → EmotionState
EmotionStateEngine.computeFromEnvironment(float healthPct, boolean isNight, int nearbyHostiles, Random random) → EmotionState
```

**테스트** (`emotion/EmotionStateEngineNightTest.java`):
1. 야간 + 체력 100% + 적 없음 → ALERT (CALM 아님)
2. 야간 + 체력 100% + 적 3마리 → AFRAID
3. 주간 + 체력 100% → CALM 가능

---

### D-04. EmotionState → 행동 패턴 변화

**파일**: `emotion/EmotionBehaviorModifier.java` (신규), `ai/CompanionBrain.java` (수정)

**목표**:
- TIRED → 이동 속도 0.7x, 탐색 반경 0.8x
- AFRAID → 플레이어와의 최소 거리 증가, 단독 행동 억제
- EXCITED → 이동 속도 1.2x, 자발적 탐색 빈도 증가
- `EmotionBehaviorModifier.apply(CompanionEntity companion, EmotionState state)` 매 틱 호출

**추가 클래스/메서드**:
```
EmotionBehaviorModifier.apply(CompanionEntity companion, EmotionState state)
EmotionBehaviorModifier.getSpeedMultiplier(EmotionState state) → float
EmotionBehaviorModifier.getScanRadiusMultiplier(EmotionState state) → float
```

**테스트** (`emotion/EmotionBehaviorModifierTest.java`):
1. TIRED → getSpeedMultiplier()=0.7f
2. EXCITED → getSpeedMultiplier()=1.2f
3. CALM → getSpeedMultiplier()=1.0f (기본값)

---

### D-05. EmotionState → RelationshipState 영향

**파일**: `emotion/EmotionRelationshipLinker.java` (신규)

**목표**:
- 장시간 AFRAID 상태(> 5분 연속) → trust -1.0f/분
- 장시간 EXCITED 상태 → familiarity +0.5f/분
- CALM 상태 유지 → cooperation +0.2f/분
- 하루(24000틱) 1회 한도로 관계 조정

**추가 클래스/메서드**:
```
EmotionRelationshipLinker.applyDailyModifiers(EmotionState dominantState, long stateDurationTicks, RelationshipState relationship)
EmotionRelationshipLinker.getDominantState(Map<EmotionState, Long> stateDurationMap) → EmotionState
```

**테스트** (`emotion/EmotionRelationshipLinkerTest.java`):
1. AFRAID 6분 → trust -= 6.0f
2. EXCITED 10분 → familiarity += 5.0f
3. CALM 30분 → cooperation += 6.0f

---

### D-06. 플레이어 부재 시 자율 루틴 (탐색/수집/대기 랜덤)

**파일**: `emotion/AutonomousRoutineScheduler.java` (신규), `ai/CompanionBrain.java` (수정)

**목표**:
- 플레이어가 10블록 이상 떨어져 있거나 오프라인이면 자율 루틴 시작
- 루틴 선택 가중치: 탐색 40%, 수집 35%, 대기 25% (가중 랜덤)
- 각 루틴 지속시간: 탐색 2~5분, 수집 1~3분, 대기 30초~2분 (랜덤 범위)
- 자율 루틴 시작 시 `autonomy:routine_start:<routine>` 로그

**추가 클래스/메서드**:
```
AutonomousRoutineScheduler.selectRoutine(Random random) → AutonomousRoutine
AutonomousRoutine { EXPLORE, GATHER, IDLE }
AutonomousRoutineScheduler.scheduleDuration(AutonomousRoutine routine, Random random) → long  // ticks
AutonomousRoutineScheduler.isPlayerAbsent(CompanionEntity companion, ServerPlayerEntity player) → boolean
```

**테스트** (`emotion/AutonomousRoutineSchedulerTest.java`):
1. 편향된 랜덤(seeded) → 40번 중 EXPLORE가 가장 많이 선택됨
2. isPlayerAbsent: 플레이어 5블록 → false
3. isPlayerAbsent: 플레이어 15블록 → true

---

### D-07. 오래 기다리면 자발적으로 말 걸기

**파일**: `emotion/ProactiveSpeechTrigger.java` (신규), `ai/CompanionBrain.java` (수정)

**목표**:
- 플레이어 마지막 발화 후 `PROACTIVE_SPEECH_IDLE_TICKS` (기본 2400틱=2분) 경과 시 자발 발화 트리거
- 자발 발화 종류: 상태 보고, 주변 관찰, 관계 기반 발화 (관계 레벨에 따라 다름)
- status code `autonomy:proactive_speech:<reason>` 발생 후 ActionRegistry를 통해 실행
- 발화 후 cooldown 4800틱 (4분)

**추가 클래스/메서드**:
```
ProactiveSpeechTrigger.shouldTrigger(long lastPlayerSpeechTick, long currentTick) → boolean
ProactiveSpeechTrigger.selectSpeechType(RelationshipState relationship, EmotionState emotion) → ProactiveSpeechType
ProactiveSpeechType { STATUS_REPORT, OBSERVATION, RELATIONSHIP_COMMENT }
```

**테스트** (`emotion/ProactiveSpeechTriggerTest.java`):
1. 1분 경과 → shouldTrigger()=false (2분 미만)
2. 3분 경과 → shouldTrigger()=true
3. 친한_친구 관계 → RELATIONSHIP_COMMENT 선택 가능성 포함

---

### D-08. 위험 감지 시 자율 경보 발령

**파일**: `emotion/DangerAlertSystem.java` (신규), `ai/CompanionBrain.java` (수정)

**목표**:
- 적대 몹 스캔에서 `GROUP_DANGER_THRESHOLD` 이상 감지 시 자율 경보
- 경보 종류: `MILD` (2마리), `SEVERE` (4마리+), `CRITICAL` (보스 또는 8마리+)
- 경보 발령 시 `autonomy:danger_alert:<level>:<count>` status code
- 경보 쿨다운 60초 (같은 레벨 반복 방지)

**추가 클래스/메서드**:
```
DangerAlertLevel { MILD, SEVERE, CRITICAL }
DangerAlertSystem.evaluate(int nearbyHostiles, boolean bossPresent) → Optional<DangerAlertLevel>
DangerAlertSystem.shouldAlert(DangerAlertLevel level, long lastAlertTick, long currentTick) → boolean
```

**테스트** (`emotion/DangerAlertSystemTest.java`):
1. hostiles=2 → MILD
2. hostiles=5 → SEVERE
3. bossPresent=true → CRITICAL (무조건)

---

### D-09. 아이템 발견 시 자발적 보고

**파일**: `emotion/ItemDiscoveryReporter.java` (신규), `gather/GatherController.java` (수정)

**목표**:
- 수집 중 희귀 아이템(다이아몬드, 에메랄드, 네더라이트 등) 발견 시 자발 보고
- `RegistryLexicon.getNoteworthyItems()` — 보고할 가치가 있는 아이템 목록
- 보고 status code: `autonomy:notable_item_found:<itemId>`
- 보고 후 30초 쿨다운 (같은 아이템 반복 보고 방지)

**추가 클래스/메서드**:
```
ItemDiscoveryReporter.isNoteworthy(ItemStack stack) → boolean
ItemDiscoveryReporter.shouldReport(String itemId, long lastReportTick, long currentTick) → boolean
RegistryLexicon.getNoteworthyItems() → Set<String>
```

**테스트** (`emotion/ItemDiscoveryReporterTest.java`):
1. 다이아몬드 → isNoteworthy()=true
2. 흙 → isNoteworthy()=false
3. 30초 내 재발견 → shouldReport()=false

---

### D-10. 플레이어가 다치면 자동 도움 시도

**파일**: `emotion/PlayerHurtResponder.java` (신규), `ai/CompanionBrain.java` (수정)

**목표**:
- 플레이어 체력이 이전 틱 대비 10% 이상 감소 시 감지
- 감지 시 `autonomy:player_hurt_response` status code + 가장 가까운 적 자동 공격 전환
- 관계 레벨 친구(50+) 이상일 때만 자동 도움 (신뢰 충분 시)
- 도움 시도 후 10초 내 적 처치 실패 시 포기

**추가 클래스/메서드**:
```
PlayerHurtResponder.detectSignificantDamage(float prevHealth, float currentHealth, float maxHealth) → boolean
PlayerHurtResponder.shouldAutoHelp(RelationshipState relationship) → boolean
PlayerHurtResponder.tick(CompanionEntity companion, ServerPlayerEntity player, RelationshipState relationship)
```

**테스트** (`emotion/PlayerHurtResponderTest.java`):
1. 체력 80→60 (20% 감소) → detectSignificantDamage()=true
2. 체력 80→72 (8% 감소) → detectSignificantDamage()=false
3. trust=40 (지인) → shouldAutoHelp()=false

---

### D-11. 지루함 시뮬레이션

**파일**: `emotion/BoredomSimulator.java` (신규), `ai/CompanionBrain.java` (수정)

**목표**:
- 명령이 없는 시간 누적: `idleTicks` 카운터
- `BOREDOM_THRESHOLD_TICKS` (기본 12000틱=10분) 초과 시 자율 행동 모드 진입
- 자율 행동: 주변 탐색, 알려진 POI 방문, 아이템 정리 (중 랜덤 선택)
- `autonomy:boredom_action:<action>` status code 발생
- 플레이어 명령 수신 시 즉시 idleTicks 리셋

**추가 클래스/메서드**:
```
BoredomSimulator.recordCommand(long currentTick)
BoredomSimulator.isBored(long currentTick) → boolean
BoredomSimulator.selectBoredomAction(Random random) → String  // action code
static final long BOREDOM_THRESHOLD_TICKS = 12000L
```

**테스트** (`emotion/BoredomSimulatorTest.java`):
1. 9분 경과 → isBored()=false
2. 11분 경과 → isBored()=true
3. 명령 수신 후 → isBored()=false (리셋됨)

---

### D-12. 기쁨 표현 (목표 달성 시 행동 변화)

**파일**: `emotion/JoyExpressor.java` (신규), `ai/CompanionBrain.java` (수정)

**목표**:
- 목표 달성(전투 승리, 건축 완료, 채굴 목표 달성) 시 EmotionState → EXCITED 전환
- EXCITED 지속: 60초 (1200틱)
- EXCITED 중 이동 속도 1.2x, 탐색 반경 10% 확대
- `emotion:joy:<reason>` status code

**추가 클래스/메서드**:
```
JoyExpressor.triggerJoy(CompanionEntity companion, String reason, EmotionStateEngine engine)
JoyExpressor.isJoyActive(long joyStartTick, long currentTick) → boolean
static final long JOY_DURATION_TICKS = 1200L
```

**테스트** (`emotion/JoyExpressorTest.java`):
1. 전투 승리 후 → EmotionState=EXCITED
2. 기쁨 발동 후 59초 → isJoyActive()=true
3. 기쁨 발동 후 61초 → isJoyActive()=false

---

### D-13. 두려움 표현 (강한 적 감지 시)

**파일**: `emotion/FearExpressor.java` (신규), `ai/CompanionBrain.java` (수정)

**목표**:
- 보스 몹 또는 charged 크리퍼 + 자신 체력 < 60% 조합 시 두려움 트리거
- EmotionState → AFRAID 전환, 이동 속도 -20%
- 두려움 상태에서는 자율 교전 금지, 플레이어 근처 대기
- `emotion:fear:<reason>` status code

**추가 클래스/메서드**:
```
FearExpressor.shouldTriggerFear(CompanionEntity companion, List<MobEntity> nearbyThreats) → boolean
FearExpressor.triggerFear(CompanionEntity companion, String reason, EmotionStateEngine engine)
```

**테스트** (`emotion/FearExpressorTest.java`):
1. 보스 몹 감지 + 체력 50% → shouldTriggerFear()=true
2. 일반 좀비 + 체력 50% → shouldTriggerFear()=false
3. 보스 몹 감지 + 체력 90% → shouldTriggerFear()=false (체력 충분)

---

### D-14. 동료 개성 설정 (용감함/신중함/호기심 중 1개 랜덤)

**파일**: `emotion/CompanionPersonality.java` (신규), `entity/CompanionEntity.java` (수정)

**목표**:
- `CompanionPersonality` enum: `BRAVE`, `CAUTIOUS`, `CURIOUS`
- 동반자 초기화 시 랜덤 배정 (세션 간 지속 — NBT 저장)
- 개성은 `companion_personality` NBT 키로 저장/로드
- `CompanionPersonality.getEmotionBias()` → 해당 개성에서 더 자주 나타날 감정 상태 반환

**추가 클래스/메서드**:
```
CompanionPersonality { BRAVE, CAUTIOUS, CURIOUS }
CompanionPersonality.getEmotionBias() → EmotionState
CompanionPersonality.fromNbt(String key) → CompanionPersonality
CompanionPersonality.randomAssign(Random random) → CompanionPersonality
```

**테스트** (`emotion/CompanionPersonalityTest.java`):
1. BRAVE.getEmotionBias() == EXCITED
2. CAUTIOUS.getEmotionBias() == ALERT
3. randomAssign() → 3가지 값 중 하나 반환 (1000회 반복 → 모든 값 출현)

---

### D-15. 개성에 따른 행동 편향

**파일**: `emotion/PersonalityBehaviorBias.java` (신규), `ai/CompanionBrain.java` (수정)

**목표**:
- BRAVE: 전투 자동 개입 확률 +30%, 후퇴 임계값 체력 15% (기본 30%)
- CAUTIOUS: 자율 탐색 범위 -40%, 위험 경보 임계값 적 2마리 (기본 3마리)
- CURIOUS: 새로운 POI 발견 시 자동 접근, 자발 보고 빈도 +50%
- 각 편향은 상수로 선언, 개성 값을 기반으로 동적 계산

**추가 클래스/메서드**:
```
PersonalityBehaviorBias.getCombatEngageChanceBonus(CompanionPersonality personality) → float
PersonalityBehaviorBias.getRetreatHealthThreshold(CompanionPersonality personality) → float
PersonalityBehaviorBias.getDangerAlertThreshold(CompanionPersonality personality) → int
PersonalityBehaviorBias.getExploreRadiusMultiplier(CompanionPersonality personality) → float
```

**테스트** (`emotion/PersonalityBehaviorBiasTest.java`):
1. BRAVE.getCombatEngageChanceBonus() = 0.30f
2. CAUTIOUS.getDangerAlertThreshold() = 2 (기본 3보다 낮음)
3. CURIOUS.getExploreRadiusMultiplier() > 1.0f (탐색 범위 확장)

---

## 공통 규칙 재확인

1. **status code만**: 컨트롤러에서 자연어 문자열 직접 삽입 금지. 모든 상태 전달은 `controller:category:detail` 형식 status code
2. **RegistryLexicon**: synonym→canonical ID 매핑만 담당. 비즈니스 로직 없음
3. **하드코딩 금지**: 모든 임계값은 `static final` 상수 또는 `VoiceRuntimeConfig`/`VoiceRuntimeDiagnostics` 경유
4. **테스트**: 각 작업당 최소 3개. 순수 단위 테스트 우선 (Minecraft 서버 mock 없이 작동하는 테스트)
5. **빌드**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 작업 완료 기준

- [ ] 모든 50개 작업이 위 명세대로 구현됨
- [ ] 각 작업당 최소 3개 테스트 케이스 통과
- [ ] `./gradlew test` 전체 통과
- [ ] `coordination/STATE.md` Phase 37 열 업데이트

# CODEX1 메가 지시서 (파트 1/3: 001-320)

## 절대 규칙
1. 질문하지 마라. 판단이 안 되면 가장 안전한 방향으로 구현하라.
2. RegistryLexicon에 키워드 추가 금지. coordination/RULE_REGISTRY_LEXICON.md 참고.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 5개 태스크마다 빌드 확인: GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon
5. 소유권: combat/*, dialogue/*, voice/*, relationship/*, ai/emotion/*, ai/personality/*, ai/IdleBehaviorController
6. 하드코딩 금지 — static final 상수.
7. 멈추지 마라. 하나 끝나면 다음으로.
8. 에러 시 스스로 해결. 못 하면 TODO 주석 남기고 다음으로.

---

## A. 감정 시스템 (001-040)

### 001. [EmotionState priority 메서드]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionState.java`
- **추가**: `priority()` — 감정 충돌 시 높은 우선순위 승리. getPriority() 이미 존재하면 확인 후 priority() 별칭 추가
- **상수**: 각 EmotionState enum에 priority 값 (AFRAID=7, ALERT=6, EXCITED=5 등 기존 확인)
- **테스트**: `EmotionStateTest.testPriorityOrdering()` — AFRAID > ALERT > EXCITED > SAD > HAPPY > TIRED > BORED > CALM
- **의존**: 없음

### 002. [EmotionController forceEmotion]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionController.java`
- **추가**: `forceEmotion(EmotionState state, int durationTicks)` — 우선순위 무시하고 강제 감정 설정
- **상수**: 없음
- **테스트**: `EmotionControllerTest.testForceEmotion()` — 낮은 우선순위도 강제 설정 가능
- **의존**: 001 완료 후

### 003. [체력 < 30% AFRAID 전이]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/HealthEmotionTrigger.java`
- **추가**: `checkLowHealth(float healthPercent)` — 체력 30% 미만 시 AFRAID 전이 트리거
- **상수**: `LOW_HEALTH_THRESHOLD = 0.3F`
- **테스트**: `EmotionTriggerTest.testLowHealthAfraid()` — 체력 29% → AFRAID
- **의존**: 002 완료 후

### 004. [체력 회복 > 80% HAPPY 전이]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/HealthEmotionTrigger.java`
- **추가**: `checkHealthRecovery(float healthPercent)` — 체력 80% 이상 회복 시 HAPPY(30초=600틱) 전이
- **상수**: `RECOVERY_THRESHOLD = 0.8F`, `RECOVERY_HAPPY_DURATION = 600`
- **테스트**: `EmotionTriggerTest.testHealthRecoveryHappy()` — 체력 81% → HAPPY 600틱
- **의존**: 003 완료 후

### 005. [적 감지 ALERT 전이]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/HostileDetectionTrigger.java`
- **추가**: `checkHostilePresence(int nearbyHostileCount)` — nearbyHostileCount > 0 → ALERT
- **상수**: 없음
- **테스트**: `EmotionTriggerTest.testHostileDetectionAlert()` — hostileCount=1 → ALERT
- **의존**: 002 완료 후

### 006. [적 3+ AFRAID 강제 전이]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/HostileDetectionTrigger.java`
- **추가**: `checkOverwhelmingHostiles(int nearbyHostileCount)` — 적 3마리 이상 → AFRAID 강제 전이
- **상수**: `OVERWHELMING_HOSTILE_COUNT = 3`
- **테스트**: `EmotionTriggerTest.testOverwhelmingHostilesAfraid()` — hostileCount=3 → AFRAID
- **의존**: 005 완료 후

### 007. [300초 idle BORED]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/IdleBoredTrigger.java`
- **추가**: `checkIdleDuration(long idleTicks)` — 300초(6000틱) idle → BORED
- **상수**: `IDLE_BORED_TICKS = 6000`
- **테스트**: `EmotionTriggerTest.testIdleBored()` — 6000틱 idle → BORED
- **의존**: 002 완료 후

### 008. [600틱 연속작업 TIRED]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/WorkFatigueTrigger.java`
- **추가**: `checkWorkFatigue(long continuousWorkTicks)` — 600틱 연속작업 → TIRED
- **상수**: `WORK_FATIGUE_TICKS = 600`
- **테스트**: `EmotionTriggerTest.testWorkFatigueTired()` — 600틱 작업 → TIRED
- **의존**: 002 완료 후

### 009. [태스크 완료 EXCITED]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/TaskCompleteTrigger.java`
- **추가**: `onTaskComplete()` — 태스크 완료 시 EXCITED(60초=1200틱) 전이
- **상수**: `TASK_COMPLETE_EXCITED_DURATION = 1200`
- **테스트**: `EmotionTriggerTest.testTaskCompleteExcited()` — 태스크 완료 → EXCITED 1200틱
- **의존**: 002 완료 후

### 010. [플레이어 근처 120초 CALM]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionStabilizer.java`
- **추가**: `checkPlayerProximityCalm(long nearPlayerTicks)` — 플레이어 근처 120초(2400틱) → CALM 안정화
- **상수**: `NEAR_PLAYER_CALM_TICKS = 2400`
- **테스트**: `EmotionStabilizerTest.testPlayerProximityCalm()` — 2400틱 근처 → CALM
- **의존**: 002 완료 후

### 011. [AFRAID 이동속도 1.3배]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionSpeedModifier.java`
- **추가**: `getSpeedMultiplier(EmotionState state)` — AFRAID 상태 이동속도 1.3배 (도주)
- **상수**: `AFRAID_SPEED_MULTIPLIER = 1.3F`
- **테스트**: `EmotionSpeedModifierTest.testAfraidSpeed()` — AFRAID → 1.3배
- **의존**: 001 완료 후

### 012. [TIRED 이동속도 0.8배]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionSpeedModifier.java`
- **추가**: `getSpeedMultiplier(EmotionState state)` — TIRED 상태 이동속도 0.8배
- **상수**: `TIRED_SPEED_MULTIPLIER = 0.8F`
- **테스트**: `EmotionSpeedModifierTest.testTiredSpeed()` — TIRED → 0.8배
- **의존**: 011 완료 후

### 013. [EXCITED 이동속도 1.1배]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionSpeedModifier.java`
- **추가**: `getSpeedMultiplier(EmotionState state)` — EXCITED 상태 이동속도 1.1배
- **상수**: `EXCITED_SPEED_MULTIPLIER = 1.1F`
- **테스트**: `EmotionSpeedModifierTest.testExcitedSpeed()` — EXCITED → 1.1배
- **의존**: 012 완료 후

### 014. [감정 만료 CALM 복귀]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionController.java`
- **추가**: `tickExpiry()` — 감정 만료 시 CALM 자동 복귀
- **상수**: 없음
- **테스트**: `EmotionControllerExpiryTest.testExpiryReturnToCalm()` — 지속시간 종료 → CALM
- **의존**: 002 완료 후

### 015. [감정 변화 status code]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionStatusEmitter.java`
- **추가**: `emitChange(EmotionState from, EmotionState to)` — "emotion:changed:calm_to_alert" 형식 status code
- **상수**: `STATUS_PREFIX = "emotion:changed:"`
- **테스트**: `EmotionStatusEmitterTest.testEmitChange()` — CALM→ALERT = "emotion:changed:calm_to_alert"
- **의존**: 002 완료 후

### 016. [감정 히스토리 저장]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionController.java`
- **추가**: 감정 변경 시 최근 10개 히스토리 저장 (내부 Deque)
- **상수**: `MAX_EMOTION_HISTORY = 10`
- **테스트**: `EmotionControllerTest.testEmotionHistoryMaxSize()` — 11번째 변경 시 가장 오래된 것 제거
- **의존**: 015 완료 후

### 017. [감정 히스토리 조회]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionController.java`
- **추가**: `getRecentEmotionChanges(int limit)` — 최근 감정 변화 목록 반환
- **상수**: 없음
- **테스트**: `EmotionControllerTest.testGetRecentEmotionChanges()` — limit=5 → 최근 5개 반환
- **의존**: 016 완료 후

### 018. [EmotionState 파티클 매핑]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionParticleSpawner.java`
- **추가**: `getParticleType(EmotionState state)` — HAPPY=HEART, ALERT=ANGRY_VILLAGER 등 매핑
- **상수**: 없음 (EnumMap 사용)
- **테스트**: `EmotionParticleSpawnerTest.testParticleMapping()` — HAPPY → ParticleTypes.HEART
- **의존**: 001 완료 후

### 019. [서버 파티클 스폰]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionParticleSpawner.java`
- **추가**: `spawnParticle(ServerWorld world, CompanionEntity entity)` — ServerWorld.spawnParticles 호출
- **상수**: 없음
- **테스트**: `EmotionParticleSpawnerTest.testSpawnParticle()` — 서버 월드에서 파티클 호출 확인
- **의존**: 018 완료 후

### 020. [감정 파티클 빈도]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionParticleSpawner.java`
- **추가**: `getSpawnIntervalTicks(EmotionState state)` — HAPPY=200틱(10초), ALERT=100틱(5초)
- **상수**: `HAPPY_PARTICLE_INTERVAL = 200`, `ALERT_PARTICLE_INTERVAL = 100`
- **테스트**: `EmotionParticleSpawnerTest.testSpawnInterval()` — HAPPY=200, ALERT=100
- **의존**: 019 완료 후

### 021. [감정 전파: 플레이어 피격 ALERT]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionController.java`
- **추가**: `onPlayerDamaged()` — 플레이어 피격 감지 시 ALERT 전이
- **상수**: 없음
- **테스트**: `EmotionControllerTest.testPlayerDamagedAlert()` — 플레이어 피격 → ALERT
- **의존**: 005 완료 후

### 022. [감정 전파: 플레이어 사망 SAD]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionController.java`
- **추가**: `onPlayerDeath()` — 플레이어 사망 근처 감지 시 SAD 전이
- **상수**: 없음
- **테스트**: `EmotionControllerTest.testPlayerDeathSad()` — 플레이어 사망 → SAD
- **의존**: 002 완료 후

### 023. [감정 둔감화]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionController.java`
- **추가**: `checkDesensitization(EmotionState state)` — ALERT 5회 연속 → 반응 지연 20%
- **상수**: `DESENSITIZE_THRESHOLD = 5`, `DESENSITIZE_DELAY_MULTIPLIER = 1.2F`
- **테스트**: `EmotionControllerTest.testDesensitization()` — ALERT 5회 → 지연 20% 추가
- **의존**: 016 완료 후

### 024. [감정 기반 자발적 대사 트리거]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionStatusEmitter.java`
- **추가**: `emitSpeakTrigger(EmotionState state)` — 감정에 따른 대사 status code 발생
- **상수**: `SPEAK_PREFIX = "emotion:speak:"`
- **테스트**: `EmotionStatusEmitterTest.testSpeakTrigger()` — AFRAID → "emotion:speak:afraid"
- **의존**: 015 완료 후

### 025. [AFRAID 대사 status code]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionStatusEmitter.java`
- **추가**: AFRAID 상태 시 "emotion:speak:afraid" status code 발행
- **상수**: 없음
- **테스트**: `EmotionStatusEmitterTest.testAfraidSpeak()` — AFRAID → "emotion:speak:afraid"
- **의존**: 024 완료 후

### 026. [HAPPY 대사 status code]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionStatusEmitter.java`
- **추가**: HAPPY 상태 시 "emotion:speak:happy" status code 발행
- **상수**: 없음
- **테스트**: `EmotionStatusEmitterTest.testHappySpeak()` — HAPPY → "emotion:speak:happy"
- **의존**: 024 완료 후

### 027. [BORED 대사 status code]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionStatusEmitter.java`
- **추가**: BORED 상태 시 "emotion:speak:bored" status code 발행
- **상수**: 없음
- **테스트**: `EmotionStatusEmitterTest.testBoredSpeak()` — BORED → "emotion:speak:bored"
- **의존**: 024 완료 후

### 028. [AgentContextBuilder current_emotion 필드]
- **파일**: `src/main/java/dev/aicompanion/mod/agent/AgentContextBuilder.java`
- **추가**: `withCurrentEmotion(EmotionState state)` — current_emotion 필드 추가
- **상수**: `KEY_CURRENT_EMOTION = "current_emotion"`
- **테스트**: `AgentContextBuilderEmotionTest.testCurrentEmotion()` — ALERT → context에 "current_emotion=ALERT"
- **의존**: 001 완료 후

### 029. [AgentContextBuilder emotion_history 필드]
- **파일**: `src/main/java/dev/aicompanion/mod/agent/AgentContextBuilder.java`
- **추가**: `withEmotionHistory(List<String> history)` — emotion_history 필드 추가
- **상수**: `KEY_EMOTION_HISTORY = "emotion_history"`
- **테스트**: `AgentContextBuilderEmotionTest.testEmotionHistory()` — 히스토리 리스트 → context 포함
- **의존**: 028 완료 후

### 030. [감정 NBT 직렬화]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionNbtSerializer.java`
- **추가**: `writeNbt(NbtCompound nbt, EmotionController controller)` — 현재 감정 + 히스토리 NBT 저장
- **상수**: `NBT_KEY_EMOTION = "CurrentEmotion"`, `NBT_KEY_HISTORY = "EmotionHistory"`
- **테스트**: `EmotionNbtSerializerTest.testWriteNbt()` — 직렬화 후 키 존재 확인
- **의존**: 016 완료 후

### 031. [감정 readNbt/writeNbt CompanionEntity 연동]
- **파일**: `src/main/java/dev/aicompanion/mod/entity/CompanionEntity.java`
- **추가**: readNbt/writeNbt에 EmotionNbtSerializer 호출 연동
- **상수**: 없음
- **테스트**: `CompanionEntityNbtTest.testEmotionPersistence()` — 저장/로드 후 감정 유지
- **의존**: 030 완료 후

### 032. [EmotionState별 쿨다운]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionController.java`
- **추가**: `isOnCooldown(EmotionState state)` — 같은 감정 연속 전이 방지 쿨다운
- **상수**: `EMOTION_COOLDOWN_TICKS = 100`
- **테스트**: `EmotionControllerTest.testEmotionCooldown()` — 쿨다운 중 같은 감정 전이 거부
- **의존**: 002 완료 후

### 033. [CALM 최소 지속시간]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionStabilizer.java`
- **추가**: `enforceCalmMinDuration(long ticksSinceCalm)` — CALM 최소 60틱 유지
- **상수**: `CALM_MIN_DURATION = 60`
- **테스트**: `EmotionStabilizerTest.testCalmMinDuration()` — CALM 후 30틱에 전이 시도 → 거부
- **의존**: 014 완료 후

### 034. [감정 강도 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionController.java`
- **추가**: `getIntensity()` / `setIntensity(float value)` — 0.0~1.0 강도, 시간 경과 시 감소
- **상수**: `INTENSITY_DECAY_PER_TICK = 0.001F`
- **테스트**: `EmotionControllerTest.testIntensityDecay()` — 100틱 후 강도 0.1 감소
- **의존**: 002 완료 후

### 035. [감정 강도 행동 영향도]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionSpeedModifier.java`
- **추가**: `getAdjustedMultiplier(EmotionState state, float intensity)` — 강도에 비례한 행동 영향
- **상수**: 없음
- **테스트**: `EmotionSpeedModifierTest.testIntensityAdjustedSpeed()` — intensity=0.5 → 절반 효과
- **의존**: 034 완료 후

### 036. [복합 감정 처리]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionController.java`
- **추가**: `resolveConflict(EmotionState a, EmotionState b)` — 우선순위 높은 감정 승리 (ALERT+TIRED → ALERT)
- **상수**: 없음
- **테스트**: `EmotionControllerTest.testResolveConflict()` — ALERT(6) vs TIRED(2) → ALERT
- **의존**: 001 완료 후

### 037. [감정 통계]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionController.java`
- **추가**: `getEmotionStats()` — 오늘 각 감정 비율 (Map<EmotionState, Float>)
- **상수**: 없음
- **테스트**: `EmotionControllerTest.testEmotionStats()` — CALM 80%, ALERT 20% 등
- **의존**: 016 완료 후

### 038. [감정 통계 AgentContextBuilder]
- **파일**: `src/main/java/dev/aicompanion/mod/agent/AgentContextBuilder.java`
- **추가**: `withEmotionStats(Map<EmotionState, Float> stats)` — 감정 통계 context 포함
- **상수**: `KEY_EMOTION_STATS = "emotion_stats"`
- **테스트**: `AgentContextBuilderEmotionTest.testEmotionStats()` — 통계 데이터 context 포함 확인
- **의존**: 037 완료 후

### 039. [이름태그 색상 변경]
- **파일**: `src/main/java/dev/aicompanion/mod/entity/CompanionEntity.java`
- **추가**: 감정별 이름태그 색상 (HAPPY=GREEN, AFRAID=RED, ALERT=YELLOW, CALM=WHITE)
- **상수**: 없음 (EnumMap<EmotionState, Formatting> 사용)
- **테스트**: `CompanionEntityTest.testNametagColorByEmotion()` — HAPPY → Formatting.GREEN
- **의존**: 028 완료 후

### 040. [getDisplayName 감정색상 연동]
- **파일**: `src/main/java/dev/aicompanion/mod/entity/CompanionEntity.java`
- **추가**: `getDisplayName()` 오버라이드에 감정 색상 적용
- **상수**: 없음
- **테스트**: `CompanionEntityTest.testDisplayNameEmotionColor()` — AFRAID → 빨간색 이름
- **의존**: 039 완료 후

---

## B. 개성 시스템 (041-070)

### 041. [BRAVE 전투 진입 딜레이 0틱]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityCombatBias.java`
- **추가**: `getCombatEntryDelay(PersonalityType type)` — BRAVE=0틱
- **상수**: `BRAVE_COMBAT_ENTRY_DELAY = 0`
- **테스트**: `PersonalityCombatBiasTest.testBraveCombatEntryDelay()` — BRAVE → 0
- **의존**: 없음

### 042. [BRAVE 후퇴 임계값 20%]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityCombatBias.java`
- **추가**: `getRetreatThreshold(PersonalityType type)` — BRAVE=0.2 (기본 0.3)
- **상수**: `BRAVE_RETREAT_THRESHOLD = 0.2F`, `DEFAULT_RETREAT_THRESHOLD = 0.3F`
- **테스트**: `PersonalityCombatBiasTest.testBraveRetreatThreshold()` — BRAVE → 0.2
- **의존**: 041 완료 후

### 043. [BRAVE 위험 블록 접근 거리 -2블록]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityRiskThreshold.java`
- **추가**: `getDangerBlockDistance(PersonalityType type)` — BRAVE=기본-2블록
- **상수**: `BRAVE_DANGER_DISTANCE_OFFSET = -2`
- **테스트**: `PersonalityRiskThresholdTest.testBraveDangerDistance()` — BRAVE → 기본-2
- **의존**: 없음

### 044. [BRAVE idle 적 탐색 빈도 2배]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityIdleBehavior.java`
- **추가**: `getHostileScanFrequency(PersonalityType type)` — BRAVE=2배
- **상수**: `BRAVE_SCAN_MULTIPLIER = 2.0F`
- **테스트**: `PersonalityIdleBehaviorTest.testBraveScanFrequency()` — BRAVE → 2.0배
- **의존**: 없음

### 045. [CAUTIOUS 전투 진입 딜레이 60틱]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityCombatBias.java`
- **추가**: `getCombatEntryDelay(PersonalityType type)` — CAUTIOUS=60틱 (주저함)
- **상수**: `CAUTIOUS_COMBAT_ENTRY_DELAY = 60`
- **테스트**: `PersonalityCombatBiasTest.testCautiousCombatEntryDelay()` — CAUTIOUS → 60
- **의존**: 041 완료 후

### 046. [CAUTIOUS 후퇴 임계값 50%]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityCombatBias.java`
- **추가**: `getRetreatThreshold(PersonalityType type)` — CAUTIOUS=0.5
- **상수**: `CAUTIOUS_RETREAT_THRESHOLD = 0.5F`
- **테스트**: `PersonalityCombatBiasTest.testCautiousRetreatThreshold()` — CAUTIOUS → 0.5
- **의존**: 042 완료 후

### 047. [CAUTIOUS 플레이어 근처 유지]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityIdleBehavior.java`
- **추가**: `getMaxPlayerDistance(PersonalityType type)` — CAUTIOUS idle 시 플레이어 8블록 이내 유지
- **상수**: `CAUTIOUS_MAX_PLAYER_DISTANCE = 8.0D`
- **테스트**: `PersonalityIdleBehaviorTest.testCautiousPlayerDistance()` — CAUTIOUS → 8블록
- **의존**: 없음

### 048. [CAUTIOUS 새 지역 진입 멈춤]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityIdleBehavior.java`
- **추가**: `getNewAreaPauseTicks(PersonalityType type)` — CAUTIOUS=30틱 멈춤
- **상수**: `CAUTIOUS_NEW_AREA_PAUSE = 30`
- **테스트**: `PersonalityIdleBehaviorTest.testCautiousNewAreaPause()` — CAUTIOUS → 30틱
- **의존**: 047 완료 후

### 049. [CURIOUS idle wander 빈도 2배]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityIdleBehavior.java`
- **추가**: `getWanderFrequencyMultiplier(PersonalityType type)` — CURIOUS=2배
- **상수**: `CURIOUS_WANDER_MULTIPLIER = 2.0F`
- **테스트**: `PersonalityIdleBehaviorTest.testCuriousWanderFrequency()` — CURIOUS → 2.0배
- **의존**: 없음

### 050. [CURIOUS 탐색 범위 1.5배]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityIdleBehavior.java`
- **추가**: `getWanderRadiusMultiplier(PersonalityType type)` — CURIOUS=WANDER_RADIUS * 1.5
- **상수**: `CURIOUS_WANDER_RADIUS_MULTIPLIER = 1.5F`
- **테스트**: `PersonalityIdleBehaviorTest.testCuriousWanderRadius()` — CURIOUS → 1.5배
- **의존**: 049 완료 후

### 051. [CURIOUS 새 블록/몹 접근]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityIdleBehavior.java`
- **추가**: `shouldApproachNewEntity(PersonalityType type)` — CURIOUS=true, 새 블록/몹 발견 시 접근
- **상수**: 없음
- **테스트**: `PersonalityIdleBehaviorTest.testCuriousApproachNew()` — CURIOUS → true
- **의존**: 050 완료 후

### 052. [CURIOUS 질문 빈도]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityStatusEmitter.java`
- **추가**: `emitCuriousQuestion()` — "personality:curious:question" status code
- **상수**: `STATUS_CURIOUS_QUESTION = "personality:curious:question"`
- **테스트**: `PersonalityStatusEmitterTest.testCuriousQuestion()` — status code 확인
- **의존**: 없음

### 053. [LOYAL 플레이어 추적 거리]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityIdleBehavior.java`
- **추가**: `getFollowDistance(PersonalityType type)` — LOYAL=최대 5블록
- **상수**: `LOYAL_MAX_FOLLOW_DISTANCE = 5.0D`
- **테스트**: `PersonalityIdleBehaviorTest.testLoyalFollowDistance()` — LOYAL → 5블록
- **의존**: 없음

### 054. [LOYAL trust 증가율 1.5배]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityRelationshipModifier.java`
- **추가**: `getTrustGainMultiplier(PersonalityType type)` — LOYAL=1.5배
- **상수**: `LOYAL_TRUST_MULTIPLIER = 1.5F`
- **테스트**: `PersonalityRelationshipModifierTest.testLoyalTrustGain()` — LOYAL → 1.5배
- **의존**: 없음

### 055. [LOYAL 명령 실행 속도]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityCombatBias.java`
- **추가**: `getCommandDelayMultiplier(PersonalityType type)` — LOYAL=0.8 (딜레이 -20%)
- **상수**: `LOYAL_COMMAND_DELAY_MULTIPLIER = 0.8F`
- **테스트**: `PersonalityCombatBiasTest.testLoyalCommandDelay()` — LOYAL → 0.8배
- **의존**: 없음

### 056. [LOYAL 플레이어 자동 보호]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityCombatBias.java`
- **추가**: `shouldAutoProtectPlayer(PersonalityType type)` — LOYAL=true, 플레이어 위험 시 자동 보호 포지셔닝
- **상수**: 없음
- **테스트**: `PersonalityCombatBiasTest.testLoyalAutoProtect()` — LOYAL → true
- **의존**: 055 완료 후

### 057. [개성 IdleBehaviorController 연동]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/IdleBehaviorController.java`
- **추가**: PersonalityIdleBehavior 참조하여 행동 편향 적용
- **상수**: 없음
- **테스트**: `IdleBehaviorControllerTest.testPersonalityBias()` — CURIOUS → wander 빈도 2배
- **의존**: 049 완료 후

### 058. [개성 CombatController 연동]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatController.java`
- **추가**: PersonalityCombatBias 참조하여 전투 스타일 편향 적용
- **상수**: 없음
- **테스트**: `CombatControllerPersonalityBiasTest.testPersonalityCombatStyle()` — BRAVE → 공격적
- **의존**: 041 완료 후

### 059. [개성 대화 톤]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityDialogueStyle.java`
- **추가**: `getDialogueTone(PersonalityType type)` — BRAVE="해줄게!", CAUTIOUS="괜찮을까요?" (status code)
- **상수**: `BRAVE_TONE = "personality:tone:brave"`, `CAUTIOUS_TONE = "personality:tone:cautious"`
- **테스트**: `PersonalityDialogueStyleTest.testDialogueTone()` — 각 타입별 톤 status code
- **의존**: 없음

### 060. [개성 성장: 전투 BRAVE]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityEvolution.java`
- **추가**: `recordCombat()` — 전투 10회 → BRAVE 경향 +5%
- **상수**: `COMBAT_EVOLVE_THRESHOLD = 10`, `EVOLVE_INCREMENT = 0.05F`
- **테스트**: `PersonalityEvolutionTest.testCombatBraveGrowth()` — 10회 전투 → BRAVE +5%
- **의존**: 없음

### 061. [개성 성장: 탐색 CURIOUS]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityEvolution.java`
- **추가**: `recordExploration()` — 탐색 10회 → CURIOUS 경향 +5%
- **상수**: `EXPLORE_EVOLVE_THRESHOLD = 10`
- **테스트**: `PersonalityEvolutionTest.testExplorationCuriousGrowth()` — 10회 탐색 → CURIOUS +5%
- **의존**: 060 완료 후

### 062. [개성 성장: 명령 LOYAL]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityEvolution.java`
- **추가**: `recordCommand()` — 명령 20회 → LOYAL 경향 +5%
- **상수**: `COMMAND_EVOLVE_THRESHOLD = 20`
- **테스트**: `PersonalityEvolutionTest.testCommandLoyalGrowth()` — 20회 명령 → LOYAL +5%
- **의존**: 061 완료 후

### 063. [개성 성장 NBT 직렬화]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityData.java`
- **추가**: `writeNbt(NbtCompound nbt)` / `readNbt(NbtCompound nbt)` — 개성 성장 데이터 NBT 저장/로드
- **상수**: `NBT_KEY_PERSONALITY = "PersonalityData"`
- **테스트**: `PersonalityDataTest.testNbtRoundTrip()` — 저장/로드 후 데이터 일치
- **의존**: 062 완료 후

### 064. [개성 AgentContextBuilder 포함]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityContextProvider.java`
- **추가**: `addToContext(AgentContextBuilder builder)` — 개성 정보 context 포함
- **상수**: `KEY_PERSONALITY = "personality_type"`, `KEY_PERSONALITY_TENDENCIES = "personality_tendencies"`
- **테스트**: `PersonalityContextProviderTest.testContextInclusion()` — 개성 데이터 context 확인
- **의존**: 063 완료 후

### 065. [개성 소개 대사]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityIntroduction.java`
- **추가**: `getIntroductionStatusCode(PersonalityType type)` — 첫 만남 시 "personality:introduce:brave" 등
- **상수**: `INTRO_PREFIX = "personality:introduce:"`
- **테스트**: `PersonalityIntroductionTest.testIntroStatusCode()` — BRAVE → "personality:introduce:brave"
- **의존**: 없음

### 066. [개성 기반 자율 행동]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityIdleBehavior.java`
- **추가**: `getPreferredAction(PersonalityType type)` — CURIOUS→탐색 우선, BRAVE→전투 우선
- **상수**: 없음
- **테스트**: `PersonalityIdleBehaviorTest.testPreferredAction()` — CURIOUS → EXPLORE, BRAVE → COMBAT
- **의존**: 057 완료 후

### 067. [개성 기반 위험 판단]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityRiskThreshold.java`
- **추가**: `getDangerThreshold(PersonalityType type)` — BRAVE=높음, CAUTIOUS=낮음
- **상수**: `BRAVE_DANGER_THRESHOLD = 0.7F`, `CAUTIOUS_DANGER_THRESHOLD = 0.3F`
- **테스트**: `PersonalityRiskThresholdTest.testDangerThreshold()` — 각 타입별 위험 임계값
- **의존**: 043 완료 후

### 068. [개성별 피로 내성]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityIdleBehavior.java`
- **추가**: `getFatigueResistanceTicks(PersonalityType type)` — BRAVE=700틱, CAUTIOUS=500틱
- **상수**: `BRAVE_FATIGUE_TICKS = 700`, `CAUTIOUS_FATIGUE_TICKS = 500`
- **테스트**: `PersonalityIdleBehaviorTest.testFatigueResistance()` — BRAVE=700, CAUTIOUS=500
- **의존**: 없음

### 069. [개성별 실수 확률]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityRiskThreshold.java`
- **추가**: `getMistakeRate(PersonalityType type)` — CAUTIOUS=0.01, BRAVE=0.03
- **상수**: `CAUTIOUS_MISTAKE_RATE = 0.01F`, `BRAVE_MISTAKE_RATE = 0.03F`
- **테스트**: `PersonalityRiskThresholdTest.testMistakeRate()` — CAUTIOUS=1%, BRAVE=3%
- **의존**: 없음

### 070. [개성 충돌 표현]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/personality/PersonalityConflict.java`
- **추가**: `getConflictStatusCode(PersonalityType type, EmotionState emotion)` — BRAVE+AFRAID → "personality:conflict:brave_afraid"
- **상수**: `CONFLICT_PREFIX = "personality:conflict:"`
- **테스트**: `PersonalityConflictTest.testConflictStatusCode()` — BRAVE+AFRAID → "personality:conflict:brave_afraid"
- **의존**: 001 완료 후

---

## C. 자신감+실수 시스템 (071-100)

### 071. [ConfidenceTracker 클래스]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/confidence/ConfidenceTracker.java`
- **추가**: 기존 클래스 확인 — float 0.0~1.0 범위 confidence 관리 (이미 존재하면 검증만)
- **상수**: `INITIAL_CONFIDENCE = 0.5D`
- **테스트**: `ConfidenceTrackerTest.testInitialConfidence()` — 초기값 0.5
- **의존**: 없음

### 072. [성공/실패 confidence 변동]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/confidence/ConfidenceTracker.java`
- **추가**: `recordSuccess()` +0.05, `recordFailure()` -0.1 (이미 존재하면 검증만)
- **상수**: `SUCCESS_BOOST = 0.05D`, `FAILURE_PENALTY = 0.1D`
- **테스트**: `ConfidenceTrackerTest.testSuccessFailure()` — 성공 → +0.05, 실패 → -0.1
- **의존**: 071 완료 후

### 073. [confidence 높으면 빠른 행동]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/confidence/ConfidenceBehaviorModifier.java`
- **추가**: `getActionDelayMultiplier(double confidence)` — confidence > 0.7 → 딜레이 감소
- **상수**: `HIGH_CONFIDENCE_THRESHOLD = 0.7D`, `HIGH_CONFIDENCE_DELAY_MULTIPLIER = 0.7F`
- **테스트**: `ConfidenceBehaviorModifierTest.testHighConfidenceSpeed()` — 0.8 → 딜레이 0.7배
- **의존**: 072 완료 후

### 074. [confidence 낮으면 확인 요청]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/confidence/ConfidenceAskRate.java`
- **추가**: `shouldAskConfirmation(double confidence)` — confidence < 0.3 → 확인 요청 빈도 증가
- **상수**: `LOW_CONFIDENCE_THRESHOLD = 0.3D`
- **테스트**: `ConfidenceAskRateTest.testLowConfidenceAsk()` — 0.2 → true
- **의존**: 072 완료 후

### 075. [confidence AgentContextBuilder]
- **파일**: `src/main/java/dev/aicompanion/mod/agent/AgentContextBuilder.java`
- **추가**: `withConfidence(double confidence)` — confidence 값 context 포함
- **상수**: `KEY_CONFIDENCE = "confidence"`
- **테스트**: `AgentContextBuilderTest.testConfidence()` — confidence=0.8 → context 포함
- **의존**: 071 완료 후

### 076. [confidence NBT 직렬화]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/confidence/ConfidenceNbtSerializer.java`
- **추가**: `writeNbt(NbtCompound nbt, ConfidenceTracker tracker)` / `readNbt(NbtCompound nbt, ConfidenceTracker tracker)` — confidence NBT 저장/로드
- **상수**: `NBT_KEY_CONFIDENCE = "Confidence"`
- **테스트**: `ConfidenceNbtSerializerTest.testNbtRoundTrip()` — 저장/로드 후 값 일치
- **의존**: 071 완료 후

### 077. [confidence 전투 결정]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/confidence/ConfidenceCombatDecision.java`
- **추가**: `shouldEngageCombat(double confidence)` — 높으면 적극, 낮으면 회피
- **상수**: `COMBAT_CONFIDENCE_THRESHOLD = 0.5D`
- **테스트**: `ConfidenceCombatDecisionTest.testHighConfidenceEngage()` — 0.8 → true
- **의존**: 072 완료 후

### 078. [숙련도: 행동별 경험 카운트]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/confidence/MasteryTracker.java`
- **추가**: `recordAction(String actionType)` / `getExperience(String actionType)` — 행동별 경험 카운트
- **상수**: 없음
- **테스트**: `MasteryTrackerTest.testRecordAction()` — "mining" 5회 → getExperience=5
- **의존**: 없음

### 079. [숙련도 실수율 감소]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/confidence/MasteryMistakeReduction.java`
- **추가**: `getMistakeMultiplier(int experience)` — 10회 이상 → 실수율 반감
- **상수**: `MASTERY_THRESHOLD = 10`, `MASTERY_REDUCTION = 0.5F`
- **테스트**: `MasteryMistakeReductionTest.testMasteryReduction()` — exp=12 → 0.5배
- **의존**: 078 완료 후

### 080. [숙련도 보고 status code]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/confidence/MasteryStatusEmitter.java`
- **추가**: `emitMasteryStatus(String actionType, int experience)` — "mastery:mining=12" 형식
- **상수**: `MASTERY_PREFIX = "mastery:"`
- **테스트**: `MasteryStatusEmitterTest.testMasteryStatus()` — "mastery:mining=12"
- **의존**: 078 완료 후

### 081. [의도적 실수: 채굴 인접 블록 파괴]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/MistakeSimulator.java`
- **추가**: `shouldMineAdjacentBlock()` — 채굴 시 2% 확률로 인접 블록 파괴
- **상수**: `MINE_MISTAKE_RATE = 0.02F`
- **테스트**: `MistakeSimulatorTest.testMineMistakeRate()` — 확률 2% 검증
- **의존**: 없음

### 082. [의도적 실수: 건축 블록 잘못 배치]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/MistakeSimulator.java`
- **추가**: `shouldMisplaceBlock()` — 건축 시 1% 확률로 블록 잘못 배치
- **상수**: `BUILD_MISTAKE_RATE = 0.01F`
- **테스트**: `MistakeSimulatorTest.testBuildMistakeRate()` — 확률 1% 검증
- **의존**: 081 완료 후

### 083. [실수 후 status code + 수정]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/MistakeSimulator.java`
- **추가**: `onMistake()` — "mistake:oops" status code + 20틱(1초) 후 수정 스케줄
- **상수**: `MISTAKE_STATUS = "mistake:oops"`, `MISTAKE_CORRECTION_DELAY = 20`
- **테스트**: `MistakeSimulatorTest.testMistakeStatusCode()` — 실수 시 "mistake:oops"
- **의존**: 082 완료 후

### 084. [실수 후 같은 실수 확률 감소]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/MistakeSimulator.java`
- **추가**: `recordMistake(String type)` — 같은 실수 기록 후 확률 감소
- **상수**: `MISTAKE_LEARNING_FACTOR = 0.5F`
- **테스트**: `MistakeSimulatorTest.testMistakeLearning()` — 같은 실수 2회 후 확률 절반
- **의존**: 083 완료 후

### 085. [피로 시 실수 확률 2배]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/MistakeSimulator.java`
- **추가**: `getFatigueMultiplier(boolean isTired)` — TIRED 상태 실수 확률 2배
- **상수**: `FATIGUE_MISTAKE_MULTIPLIER = 2.0F`
- **테스트**: `MistakeSimulatorTest.testFatigueMistakeRate()` — TIRED → 2배
- **의존**: 081 완료 후

### 086. [자신감 높을 때 실수 감소]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/MistakeSimulator.java`
- **추가**: `getConfidenceMultiplier(double confidence)` — 자신감 높으면 실수 확률 감소
- **상수**: `HIGH_CONFIDENCE_MISTAKE_REDUCTION = 0.7F`
- **테스트**: `MistakeSimulatorTest.testConfidenceMistakeReduction()` — confidence=0.9 → 0.7배
- **의존**: 071 완료 후

### 087. [실수 기록 MemorySystem 저장]
- **파일**: `src/main/java/dev/aicompanion/mod/memory/MemorySystem.java`
- **추가**: `recordMistake(String mistakeType, long timestamp)` — 실수 기록 저장
- **상수**: `MEMORY_KEY_MISTAKES = "mistakes"`
- **테스트**: `MemorySystemTest.testRecordMistake()` — 실수 기록 저장 및 조회
- **의존**: 084 완료 후

### 088. [주저함: 깊은 곳 진입 대기]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/MistakeSimulator.java`
- **추가**: `getHesitationTicks(int yLevel)` — y < 0 진입 전 40틱 대기
- **상수**: `DEEP_HESITATION_TICKS = 40`, `DEEP_Y_THRESHOLD = 0`
- **테스트**: `MistakeSimulatorTest.testDeepHesitation()` — y=-10 → 40틱
- **의존**: 없음

### 089. [주저함: 처음 보는 몹 망설임]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/MistakeSimulator.java`
- **추가**: `getNewMobHesitationTicks(boolean isNewMob)` — 처음 보는 몹 30틱 망설임
- **상수**: `NEW_MOB_HESITATION_TICKS = 30`
- **테스트**: `MistakeSimulatorTest.testNewMobHesitation()` — 새 몹 → 30틱
- **의존**: 088 완료 후

### 090. [주저함 중 lookAround 빈도 증가]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/MistakeSimulator.java`
- **추가**: `getLookAroundFrequency(boolean isHesitating)` — 주저함 중 lookAround 빈도 3배
- **상수**: `HESITATION_LOOK_MULTIPLIER = 3.0F`
- **테스트**: `MistakeSimulatorTest.testHesitationLookAround()` — 주저함 → 3배
- **의존**: 089 완료 후

### 091. [경험 많은 상황 주저함 없음]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/MistakeSimulator.java`
- **추가**: `shouldHesitate(String situationType, int experience)` — 경험 5회 이상 → 주저함 없음
- **상수**: `HESITATION_EXPERIENCE_THRESHOLD = 5`
- **테스트**: `MistakeSimulatorTest.testExperiencedNoHesitation()` — exp=6 → false
- **의존**: 078 완료 후

### 092. [학습 곡선 레벨]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/confidence/MasteryTracker.java`
- **추가**: `getMasteryLevel(int experience)` — 1-5=NOVICE, 5-15=INTERMEDIATE, 15+=SKILLED
- **상수**: `NOVICE_MAX = 5`, `INTERMEDIATE_MAX = 15`
- **테스트**: `MasteryTrackerTest.testMasteryLevel()` — 3→NOVICE, 10→INTERMEDIATE, 20→SKILLED
- **의존**: 078 완료 후

### 093. [숙련 레벨별 행동 속도]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/confidence/ConfidenceBehaviorModifier.java`
- **추가**: `getMasterySpeedMultiplier(String level)` — NOVICE=1.0, INTERMEDIATE=1.15, SKILLED=1.3
- **상수**: `NOVICE_SPEED = 1.0F`, `INTERMEDIATE_SPEED = 1.15F`, `SKILLED_SPEED = 1.3F`
- **테스트**: `ConfidenceBehaviorModifierTest.testMasterySpeed()` — SKILLED → 1.3배
- **의존**: 092 완료 후

### 094. [학습 진행 보고]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/confidence/MasteryStatusEmitter.java`
- **추가**: `emitProgressReport(String actionType, int exp, String level)` — "mining:mastery=12:level=skilled"
- **상수**: 없음
- **테스트**: `MasteryStatusEmitterTest.testProgressReport()` — "mining:mastery=12:level=skilled"
- **의존**: 092 완료 후

### 095. [자신감 기반 자발적 제안]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/confidence/ConfidenceAskRate.java`
- **추가**: `getSuggestionFrequency(double confidence)` — 자신감 높으면 자발적 제안 빈도 증가
- **상수**: `SUGGESTION_CONFIDENCE_THRESHOLD = 0.6D`
- **테스트**: `ConfidenceAskRateTest.testSuggestionFrequency()` — 0.8 → 높은 빈도
- **의존**: 074 완료 후

### 096. [실수 연속 3회 SAD 감정]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/MistakeSimulator.java`
- **추가**: `checkConsecutiveMistakes(int count)` — 연속 3회 실수 → SAD 감정 전이 요청
- **상수**: `CONSECUTIVE_MISTAKE_SAD_THRESHOLD = 3`
- **테스트**: `MistakeSimulatorTest.testConsecutiveMistakesSad()` — 3회 연속 → SAD
- **의존**: 002 완료 후

### 097. [성공 연속 5회 EXCITED 감정]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/confidence/ConfidenceTracker.java`
- **추가**: `checkConsecutiveSuccesses(int count)` — 연속 5회 성공 → EXCITED 감정 전이 요청
- **상수**: `CONSECUTIVE_SUCCESS_EXCITED_THRESHOLD = 5`
- **테스트**: `ConfidenceTrackerTest.testConsecutiveSuccessExcited()` — 5회 연속 → EXCITED
- **의존**: 002 완료 후

### 098. [자신감 시각화 status code]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/confidence/ConfidenceTracker.java`
- **추가**: `getConfidenceDisplayCode()` — 이름태그 옆 별 마크 status code ("confidence:display:high")
- **상수**: `DISPLAY_PREFIX = "confidence:display:"`
- **테스트**: `ConfidenceTrackerTest.testConfidenceDisplayCode()` — 0.8 → "confidence:display:high"
- **의존**: 071 완료 후

### 099. [경험 데이터 NBT 직렬화]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/confidence/ConfidenceNbtSerializer.java`
- **추가**: `writeMasteryNbt(NbtCompound nbt, MasteryTracker tracker)` / `readMasteryNbt(...)` — 경험 데이터 NBT 저장/로드
- **상수**: `NBT_KEY_MASTERY = "MasteryData"`
- **테스트**: `ConfidenceNbtSerializerTest.testMasteryNbtRoundTrip()` — 경험 데이터 저장/로드 일치
- **의존**: 078 완료 후

### 100. [경험 데이터 AgentContextBuilder 포함]
- **파일**: `src/main/java/dev/aicompanion/mod/agent/AgentContextBuilder.java`
- **추가**: `withMasteryData(Map<String, Integer> mastery)` — 경험 데이터 context 포함
- **상수**: `KEY_MASTERY = "mastery_data"`
- **테스트**: `AgentContextBuilderTest.testMasteryData()` — mastery 맵 → context 포함
- **의존**: 099 완료 후

---

## D. 음성 시스템 완전체 (101-150)

### 101. [TTS 감정 톤: HAPPY]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/TtsEmotionTone.java`
- **추가**: `getTtsConfig(EmotionState state)` — HAPPY → speed 1.3, voice "shimmer"
- **상수**: `HAPPY_SPEED = 1.3F`, `HAPPY_VOICE = "shimmer"`
- **테스트**: `TtsEmotionToneTest.testHappyTone()` — HAPPY → speed=1.3, voice="shimmer"
- **의존**: 없음

### 102. [TTS 감정 톤: SAD]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/TtsEmotionTone.java`
- **추가**: SAD → speed 1.0, voice "echo"
- **상수**: `SAD_SPEED = 1.0F`, `SAD_VOICE = "echo"`
- **테스트**: `TtsEmotionToneTest.testSadTone()` — SAD → speed=1.0, voice="echo"
- **의존**: 101 완료 후

### 103. [TTS 감정 톤: ALERT]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/TtsEmotionTone.java`
- **추가**: ALERT → speed 1.5, 짧은 문장 제한 20자
- **상수**: `ALERT_SPEED = 1.5F`, `ALERT_MAX_CHARS = 20`
- **테스트**: `TtsEmotionToneTest.testAlertTone()` — ALERT → speed=1.5, maxChars=20
- **의존**: 101 완료 후

### 104. [TTS 감정 톤: TIRED]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/TtsEmotionTone.java`
- **추가**: TIRED → speed 0.9
- **상수**: `TIRED_SPEED = 0.9F`
- **테스트**: `TtsEmotionToneTest.testTiredTone()` — TIRED → speed=0.9
- **의존**: 101 완료 후

### 105. [TTS 감정 톤: AFRAID]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/TtsEmotionTone.java`
- **추가**: AFRAID → speed 1.4, 떨리는 톤
- **상수**: `AFRAID_SPEED = 1.4F`, `AFRAID_TREMOLO = true`
- **테스트**: `TtsEmotionToneTest.testAfraidTone()` — AFRAID → speed=1.4, tremolo=true
- **의존**: 101 완료 후

### 106. [TTS 감정 톤: EXCITED]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/TtsEmotionTone.java`
- **추가**: EXCITED → speed 1.3, 높은 톤
- **상수**: `EXCITED_SPEED = 1.3F`, `EXCITED_PITCH_HIGH = true`
- **테스트**: `TtsEmotionToneTest.testExcitedTone()` — EXCITED → speed=1.3, highPitch=true
- **의존**: 101 완료 후

### 107. [TTS 감정 톤: BORED]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/TtsEmotionTone.java`
- **추가**: BORED → speed 0.8, 낮은 톤
- **상수**: `BORED_SPEED = 0.8F`, `BORED_PITCH_LOW = true`
- **테스트**: `TtsEmotionToneTest.testBoredTone()` — BORED → speed=0.8, lowPitch=true
- **의존**: 101 완료 후

### 108. [VoiceReplyRequest EmotionState 필드]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceReplyRequest.java`
- **추가**: `EmotionState emotionState` 필드 + getter/setter, TtsEmotionTone 참조
- **상수**: 없음
- **테스트**: `VoiceReplyRequestTest.testEmotionField()` — emotionState 설정/조회
- **의존**: 101 완료 후

### 109. [음성 큐 관리]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceQueueManager.java`
- **추가**: `enqueue(VoiceReplyRequest req)` — 최대 3개, 오래된 것 드랍
- **상수**: `MAX_VOICE_QUEUE_SIZE = 3`
- **테스트**: `VoiceQueueManagerTest.testQueueOverflow()` — 4번째 추가 시 가장 오래된 것 제거
- **의존**: 108 완료 후

### 110. [음성 우선순위]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceQueueManager.java`
- **추가**: `getPriority(VoiceCategory category)` — 전투>경고>일반>독백 우선순위
- **상수**: `PRIORITY_COMBAT = 4`, `PRIORITY_ALERT = 3`, `PRIORITY_NORMAL = 2`, `PRIORITY_MUMBLE = 1`
- **테스트**: `VoiceQueueManagerTest.testPriorityOrder()` — COMBAT > ALERT > NORMAL > MUMBLE
- **의존**: 109 완료 후

### 111. [전투 중 짧은 음성 제한]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceLengthLimiter.java`
- **추가**: `getMaxChars(boolean inCombat)` — 전투 중 20자 제한
- **상수**: `COMBAT_MAX_CHARS = 20`
- **테스트**: `VoiceLengthLimiterTest.testCombatLimit()` — inCombat=true → 20자
- **의존**: 없음

### 112. [평상시 음성 제한]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceLengthLimiter.java`
- **추가**: `getMaxChars(boolean inCombat)` — 평상시 72자 제한
- **상수**: `NORMAL_MAX_CHARS = 72`
- **테스트**: `VoiceLengthLimiterTest.testNormalLimit()` — inCombat=false → 72자
- **의존**: 111 완료 후

### 113. [idle 중얼거림]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/IdleMumbleController.java`
- **추가**: `shouldMumble(EmotionState state, long idleTicks)` — BORED 상태, 300틱마다 중얼거림
- **상수**: `MUMBLE_INTERVAL_TICKS = 300`
- **테스트**: `IdleMumbleControllerTest.testBoredMumble()` — BORED + 300틱 → true
- **의존**: 107 완료 후

### 114. [중얼거림 status code]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/IdleMumbleController.java`
- **추가**: `getMumbleStatusCode()` — "voice:mumble:bored" status code
- **상수**: `STATUS_MUMBLE_BORED = "voice:mumble:bored"`
- **테스트**: `IdleMumbleControllerTest.testMumbleStatusCode()` — "voice:mumble:bored"
- **의존**: 113 완료 후

### 115. [음성 전사 후처리: 반복 단어 제거]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/SttPostProcessor.java`
- **추가**: `removeRepeatedWords(String transcript)` — 연속 반복 단어 제거
- **상수**: 없음
- **테스트**: `SttPostProcessorTest.testRemoveRepeatedWords()` — "가자 가자 가자" → "가자"
- **의존**: 없음

### 116. [음성 전사 후처리: 필러 제거]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/SttPostProcessor.java`
- **추가**: `removeFillers(String transcript)` — "음", "어", "그" 등 필러 제거
- **상수**: `FILLER_WORDS = Set.of("음", "어", "그", "에")`
- **테스트**: `SttPostProcessorTest.testRemoveFillers()` — "음 저기 어 가자" → "저기 가자"
- **의존**: 115 완료 후

### 117. [STT confidence 임계값 환경변수]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/SttConfidenceConfig.java`
- **추가**: `getMinConfidence()` — 환경변수 `STT_MIN_CONFIDENCE` 읽기 (기본 0.6)
- **상수**: `DEFAULT_STT_MIN_CONFIDENCE = 0.6F`
- **테스트**: `SttConfidenceConfigTest.testDefaultConfidence()` — 기본값 0.6
- **의존**: 없음

### 118. [STT 실패 시 재시도]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/SttRetryHandler.java`
- **추가**: `retryTranscription(byte[] audio)` — 최대 3회 재시도
- **상수**: `MAX_STT_RETRIES = 3`
- **테스트**: `SttRetryHandlerTest.testMaxRetries()` — 3회 실패 후 중단
- **의존**: 117 완료 후

### 119. [STT 실패 후 status code]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/SttRetryHandler.java`
- **추가**: `onFinalFailure()` — "voice:stt:failed" status code
- **상수**: `STATUS_STT_FAILED = "voice:stt:failed"`
- **테스트**: `SttRetryHandlerTest.testFailureStatusCode()` — 3회 실패 → "voice:stt:failed"
- **의존**: 118 완료 후

### 120. [노이즈 필터 연동]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceNoiseFilter.java`
- **추가**: `filterNoise(byte[] rawAudio)` — 노이즈 필터링 후 깨끗한 오디오 반환
- **상수**: `NOISE_THRESHOLD_DB = -40.0F`
- **테스트**: `VoiceNoiseFilterTest.testNoiseFiltering()` — 노이즈 레벨 확인
- **의존**: 없음

### 121. [마이크 감도 자동 조정]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/MicSensitivityAdjuster.java`
- **추가**: `adjustSensitivity(float ambientNoiseLevel)` — 주변 소음에 따라 감도 자동 조정
- **상수**: `MIN_SENSITIVITY = 0.1F`, `MAX_SENSITIVITY = 1.0F`
- **테스트**: `MicSensitivityAdjusterTest.testAutoAdjust()` — 높은 소음 → 낮은 감도
- **의존**: 120 완료 후

### 122. [음성 중복 억제 쿨다운 상황별 조정]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceCooldownManager.java`
- **추가**: `getCooldownTicks(VoiceCategory category)` — 전투=20틱, 일반=60틱, 독백=200틱
- **상수**: `COMBAT_COOLDOWN = 20`, `NORMAL_COOLDOWN = 60`, `MUMBLE_COOLDOWN = 200`
- **테스트**: `VoiceCooldownManagerTest.testCategoryCooldown()` — 각 카테고리별 쿨다운
- **의존**: 110 완료 후

### 123. [전투 시작 대사 트리거]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/CombatVoiceTrigger.java`
- **추가**: `onCombatStart()` — "voice:combat:start" status code
- **상수**: `STATUS_COMBAT_START = "voice:combat:start"`
- **테스트**: `CombatVoiceTriggerTest.testCombatStart()` — 전투 시작 → status code
- **의존**: 없음

### 124. [전투 승리 대사 트리거]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/CombatVoiceTrigger.java`
- **추가**: `onCombatVictory()` — "voice:combat:victory" status code
- **상수**: `STATUS_COMBAT_VICTORY = "voice:combat:victory"`
- **테스트**: `CombatVoiceTriggerTest.testCombatVictory()` — 전투 승리 → status code
- **의존**: 123 완료 후

### 125. [전투 패배/후퇴 대사 트리거]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/CombatVoiceTrigger.java`
- **추가**: `onCombatRetreat()` — "voice:combat:retreat" status code
- **상수**: `STATUS_COMBAT_RETREAT = "voice:combat:retreat"`
- **테스트**: `CombatVoiceTriggerTest.testCombatRetreat()` — 후퇴 → status code
- **의존**: 123 완료 후

### 126. [크리퍼 감지 경고 대사]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/CombatVoiceTrigger.java`
- **추가**: `onCreeperDetected()` — "voice:alert:creeper" status code
- **상수**: `STATUS_ALERT_CREEPER = "voice:alert:creeper"`
- **테스트**: `CombatVoiceTriggerTest.testCreeperAlert()` — 크리퍼 감지 → status code
- **의존**: 123 완료 후

### 127. [희귀 아이템 발견 대사]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/DiscoveryVoiceTrigger.java`
- **추가**: `onRareItemFound(String itemName)` — "voice:discovery:rare_item" status code
- **상수**: `STATUS_DISCOVERY_RARE = "voice:discovery:rare_item"`
- **테스트**: `DiscoveryVoiceTriggerTest.testRareItemFound()` — 다이아몬드 발견 → status code
- **의존**: 없음

### 128. [위험 경고 3단계 대사]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/DangerVoiceTrigger.java`
- **추가**: `getDangerLevel(float dangerScore)` — LOW/MEDIUM/HIGH 3단계 경고
- **상수**: `DANGER_LOW_THRESHOLD = 0.3F`, `DANGER_HIGH_THRESHOLD = 0.7F`
- **테스트**: `DangerVoiceTriggerTest.testDangerLevels()` — 0.2→LOW, 0.5→MEDIUM, 0.8→HIGH
- **의존**: 없음

### 129. [목표 달성 축하 대사]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/DiscoveryVoiceTrigger.java`
- **추가**: `onGoalAchieved()` — "voice:celebration:goal" status code
- **상수**: `STATUS_CELEBRATION_GOAL = "voice:celebration:goal"`
- **테스트**: `DiscoveryVoiceTriggerTest.testGoalCelebration()` — 목표 달성 → status code
- **의존**: 127 완료 후

### 130. [말할 때 고개 끄덕임]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/SpeakingAnimation.java`
- **추가**: `nodHead(CompanionEntity entity)` — pitch ±5도, 10틱 주기 고개 끄덕임
- **상수**: `NOD_PITCH_DEGREES = 5.0F`, `NOD_INTERVAL_TICKS = 10`
- **테스트**: `SpeakingAnimationTest.testHeadNod()` — pitch 변화량 ±5도
- **의존**: 없음

### 131-135. [음성 캐싱 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceCache.java`
- **추가**:
  - 131: `VoiceCache` 클래스 — LRU 캐시 기반 음성 데이터 캐싱
  - 132: `cacheVoice(String text, byte[] audioData)` — 텍스트 기반 캐시 저장
  - 133: `getCachedVoice(String text)` — 캐시 조회 (Optional 반환)
  - 134: `evictOldest()` — 최대 50개 초과 시 가장 오래된 것 제거
  - 135: `clearCache()` — 전체 캐시 초기화
- **상수**: `MAX_CACHE_SIZE = 50`, `CACHE_TTL_MINUTES = 30`
- **테스트**: `VoiceCacheTest.testCacheHitMiss()`, `testCacheEviction()`, `testCacheClear()`
- **의존**: 없음

### 136-140. [음성 감정 변형: 기본 감정]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceEmotionVariant.java`
- **추가**:
  - 136: `getVariant(EmotionState state, int seed)` — CALM 변형 3가지 (기본/차분/평온)
  - 137: HAPPY 변형 3가지 (밝은/활기찬/즐거운)
  - 138: SAD 변형 3가지 (슬픈/우울한/조용한)
  - 139: ALERT 변형 3가지 (경계/긴장/날카로운)
  - 140: AFRAID 변형 2가지 (두려운/공포)
- **상수**: 없음 (EnumMap + List 사용)
- **테스트**: `VoiceEmotionVariantTest.testVariantDiversity()` — 같은 감정 다른 seed → 다른 변형
- **의존**: 101 완료 후

### 141-145. [음성 감정 변형: 확장 감정]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceEmotionVariant.java`
- **추가**:
  - 141: EXCITED 변형 3가지 (신난/흥분/열정)
  - 142: BORED 변형 2가지 (지루한/무관심)
  - 143: TIRED 변형 2가지 (피곤한/졸린)
  - 144: 전투 중 감정 변형 — 긴박한/공격적
  - 145: 발견 시 감정 변형 — 놀란/감탄
- **상수**: 없음
- **테스트**: `VoiceEmotionVariantTest.testExtendedVariants()` — 확장 감정 변형 확인
- **의존**: 136 완료 후

### 146-150. [음성 시스템 통합]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceSystemIntegrator.java`
- **추가**:
  - 146: `VoiceSystemIntegrator` — 모든 음성 컴포넌트 통합 관리
  - 147: `processVoiceRequest(VoiceReplyRequest req)` — 감정톤 + 캐시 + 큐 통합 처리
  - 148: `getActiveVoiceCount()` — 현재 재생 중인 음성 수
  - 149: `cancelAll()` — 모든 대기 음성 취소
  - 150: 음성 시스템 상태 status code — "voice:system:ready" / "voice:system:busy"
- **상수**: `STATUS_VOICE_READY = "voice:system:ready"`, `STATUS_VOICE_BUSY = "voice:system:busy"`
- **테스트**: `VoiceSystemIntegratorTest.testFullPipeline()`, `testCancelAll()`
- **의존**: 109, 131 완료 후

---

## E. NLU 고도화 (151-210)

### 151. [복합 명령 파싱: "A하고 B해줘"]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/CompoundCommandParser.java`
- **추가**: `parseCompound(String input)` — "A하고 B해줘" → [A, B] 태스크 리스트
- **상수**: `COMPOUND_DELIMITERS = Set.of("하고", "그리고", "이랑")`
- **테스트**: `CompoundCommandParserTest.testAndCommand()` — "나무 캐고 집 지어줘" → [나무 캐기, 집 짓기]
- **의존**: 없음

### 152. ["A하고 나서 B" → 순차 태스크]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/CompoundCommandParser.java`
- **추가**: `parseSequential(String input)` — "A하고 나서 B" → 순차 태스크 큐
- **상수**: `SEQUENTIAL_MARKERS = Set.of("하고 나서", "한 다음", "끝나면")`
- **테스트**: `CompoundCommandParserTest.testSequentialCommand()` — "캐고 나서 가져와" → 순차 [캐기, 가져오기]
- **의존**: 151 완료 후

### 153. ["A하면서 B" → 병렬 태스크]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/CompoundCommandParser.java`
- **추가**: `parseParallel(String input)` — "A하면서 B" → 병렬 태스크
- **상수**: `PARALLEL_MARKERS = Set.of("하면서", "동시에")`
- **테스트**: `CompoundCommandParserTest.testParallelCommand()` — "캐면서 지켜봐" → 병렬 [캐기, 감시]
- **의존**: 151 완료 후

### 154. ["A 대신 B" → 교체]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/CompoundCommandParser.java`
- **추가**: `parseReplacement(String input)` — "A 대신 B" → A 취소 + B 실행
- **상수**: `REPLACEMENT_MARKERS = Set.of("대신", "말고 그냥")`
- **테스트**: `CompoundCommandParserTest.testReplacement()` — "나무 대신 돌 캐줘" → 나무 취소 + 돌 캐기
- **의존**: 151 완료 후

### 155. ["A 말고" → A 제외]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/ExclusionParser.java`
- **추가**: `parseExclusion(String input)` — "A 말고" → A 제외 필터
- **상수**: `EXCLUSION_MARKERS = Set.of("말고", "빼고", "제외하고")`
- **테스트**: `ExclusionParserTest.testExclusion()` — "돌 말고 캐줘" → 돌 제외
- **의존**: 없음

### 156. [부정 명령 "하지 마"]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/NegationParser.java`
- **추가**: `parseNegation(String input)` — "하지 마" → 현재 작업 중단
- **상수**: `NEGATION_MARKERS = Set.of("하지 마", "하지마", "멈춰", "중단")`
- **테스트**: `NegationParserTest.testNegation()` — "캐지 마" → 채굴 중단
- **의존**: 없음

### 157. ["그만해" → 전체 중단]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/NegationParser.java`
- **추가**: `parseFullStop(String input)` — "그만해" → 모든 태스크 중단
- **상수**: `FULL_STOP_MARKERS = Set.of("그만해", "그만", "다 멈춰", "전부 중단")`
- **테스트**: `NegationParserTest.testFullStop()` — "그만해" → 전체 태스크 큐 클리어
- **의존**: 156 완료 후

### 158. [조건부 "적 오면 싸워줘"]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/ConditionalCommandParser.java`
- **추가**: `parseCondition(String input)` — "적 오면 싸워줘" → 조건 등록
- **상수**: `CONDITION_MARKERS = Set.of("오면", "되면", "나타나면")`
- **테스트**: `ConditionalCommandParserTest.testEnemyCondition()` — "적 오면 싸워줘" → 적 감지 조건 + 전투 태스크
- **의존**: 없음

### 159. [조건부 "밤 되면 집으로"]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/ConditionalCommandParser.java`
- **추가**: `parseTimeCondition(String input)` — "밤 되면" → 시간 조건 등록
- **상수**: `TIME_CONDITION_MARKERS = Set.of("밤 되면", "아침 되면", "낮 되면")`
- **테스트**: `ConditionalCommandParserTest.testTimeCondition()` — "밤 되면 집으로" → 시간 조건 + 이동 태스크
- **의존**: 158 완료 후

### 160. [문맥 "그거 더 해"]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/ContextReferenceParser.java`
- **추가**: `resolveReference(String input, String lastAction)` — "그거 더 해" → 마지막 작업 반복
- **상수**: `REPEAT_MARKERS = Set.of("그거", "또", "더")`
- **테스트**: `ContextReferenceParserTest.testRepeatLast()` — "그거 더 해" + lastAction="mining" → mining 반복
- **의존**: 없음

### 161. ["아까 그곳" → 최근 위치 참조]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/ContextReferenceParser.java`
- **추가**: `resolveLocationReference(String input, BlockPos lastPos)` — "아까 그곳" → 최근 위치
- **상수**: `LOCATION_MARKERS = Set.of("그곳", "거기", "아까")`
- **테스트**: `ContextReferenceParserTest.testLocationReference()` — "아까 그곳" → lastPos 반환
- **의존**: 160 완료 후

### 162. ["다시" → 마지막 실패 재시도]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/ContextReferenceParser.java`
- **추가**: `resolveRetry(String input, String lastFailedAction)` — "다시" → 마지막 실패 재시도
- **상수**: `RETRY_MARKERS = Set.of("다시", "다시 해", "재시도")`
- **테스트**: `ContextReferenceParserTest.testRetryLast()` — "다시" + lastFailed="building" → building 재시도
- **의존**: 160 완료 후

### 163. [수량 "조금/많이/전부"]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/QuantityParser.java`
- **추가**: `parseQuantity(String input)` — "조금"→5, "많이"→32, "전부"→최대
- **상수**: `QUANTITY_FEW = 5`, `QUANTITY_MANY = 32`, `QUANTITY_ALL = Integer.MAX_VALUE`
- **테스트**: `QuantityParserTest.testQuantityWords()` — "조금"→5, "많이"→32, "전부"→MAX
- **의존**: 없음

### 164. ["반" → 현재의 50%]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/QuantityParser.java`
- **추가**: `parseRatio(String input, int currentAmount)` — "반" → currentAmount * 0.5
- **상수**: `RATIO_HALF = 0.5F`
- **테스트**: `QuantityParserTest.testHalfRatio()` — "반" + current=64 → 32
- **의존**: 163 완료 후

### 165. [긴급도 "빨리!"]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/UrgencyParser.java`
- **추가**: `parseUrgency(String input)` — "빨리" → 우선순위 HIGH
- **상수**: `URGENCY_HIGH_MARKERS = Set.of("빨리", "급해", "어서", "빨리!")`
- **테스트**: `UrgencyParserTest.testHighUrgency()` — "빨리!" → Priority.HIGH
- **의존**: 없음

### 166. ["천천히" → 이동속도 0.7]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/UrgencyParser.java`
- **추가**: `parseSlowDown(String input)` — "천천히" → 이동속도 0.7
- **상수**: `SLOW_SPEED_MULTIPLIER = 0.7F`, `SLOW_MARKERS = Set.of("천천히", "느리게", "조심히")`
- **테스트**: `UrgencyParserTest.testSlowDown()` — "천천히" → speed=0.7
- **의존**: 165 완료 후

### 167. [의문문 "뭐 하고 있어?"]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/QuestionParser.java`
- **추가**: `parseStatusQuestion(String input)` — "뭐 하고 있어?" → 상태 보고 요청
- **상수**: `STATUS_QUESTION_MARKERS = Set.of("뭐 하고", "뭐해", "지금 뭐")`
- **테스트**: `QuestionParserTest.testStatusQuestion()` — "뭐 하고 있어?" → StatusReportRequest
- **의존**: 없음

### 168. ["체력 얼마야?" → 수치 답변]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/QuestionParser.java`
- **추가**: `parseStatQuestion(String input)` — "체력 얼마야?" → 수치 답변 요청
- **상수**: `STAT_MARKERS = Set.of("체력", "배고픔", "경험치")`
- **테스트**: `QuestionParserTest.testStatQuestion()` — "체력 얼마야?" → HealthStatRequest
- **의존**: 167 완료 후

### 169. ["인벤토리 뭐 있어?" → 목록 답변]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/QuestionParser.java`
- **추가**: `parseInventoryQuestion(String input)` — "인벤토리" 키워드 → 인벤토리 목록 답변
- **상수**: `INVENTORY_MARKERS = Set.of("인벤토리", "인벤", "가방", "뭐 있어")`
- **테스트**: `QuestionParserTest.testInventoryQuestion()` — "인벤토리 뭐 있어?" → InventoryListRequest
- **의존**: 167 완료 후

### 170. [칭찬 "잘했어" → confidence +0.1]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/SentimentParser.java`
- **추가**: `parsePraise(String input)` — "잘했어" → confidence +0.1
- **상수**: `PRAISE_CONFIDENCE_BOOST = 0.1D`, `PRAISE_MARKERS = Set.of("잘했어", "좋아", "훌륭해", "대단해")`
- **테스트**: `SentimentParserTest.testPraise()` — "잘했어" → confidence +0.1
- **의존**: 없음

### 171. [비판 "못하네" → confidence -0.15]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/SentimentParser.java`
- **추가**: `parseCriticism(String input)` — "못하네" → confidence -0.15
- **상수**: `CRITICISM_CONFIDENCE_PENALTY = 0.15D`, `CRITICISM_MARKERS = Set.of("못하네", "별로", "왜 이래")`
- **테스트**: `SentimentParserTest.testCriticism()` — "못하네" → confidence -0.15
- **의존**: 170 완료 후

### 172. ["고마워" → cooperation +1]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/SentimentParser.java`
- **추가**: `parseGratitude(String input)` — "고마워" → cooperation +1
- **상수**: `GRATITUDE_COOP_BOOST = 1`, `GRATITUDE_MARKERS = Set.of("고마워", "감사", "땡큐")`
- **테스트**: `SentimentParserTest.testGratitude()` — "고마워" → cooperation +1
- **의존**: 170 완료 후

### 173. ["미안" → 사과 인식, 분노 해제]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/SentimentParser.java`
- **추가**: `parseApology(String input)` — "미안" → 분노 상태 해제
- **상수**: `APOLOGY_MARKERS = Set.of("미안", "미안해", "죄송", "잘못했어")`
- **테스트**: `SentimentParserTest.testApology()` — "미안해" → 분노 해제
- **의존**: 170 완료 후

### 174. [반복 요청 3회 → 짜증 표현]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/RepetitionTracker.java`
- **추가**: `trackRepetition(String command)` — 같은 명령 3회 반복 → "nlu:annoyed:repeat" status code
- **상수**: `REPEAT_ANNOYANCE_THRESHOLD = 3`, `STATUS_ANNOYED_REPEAT = "nlu:annoyed:repeat"`
- **테스트**: `RepetitionTrackerTest.testRepeatAnnoyance()` — 3회 동일 명령 → status code
- **의존**: 없음

### 175. [불완전 문장 "저기... 그거..."]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/IncompleteParser.java`
- **추가**: `detectIncomplete(String input)` — 불완전 문장 감지 → 확인 요청
- **상수**: `INCOMPLETE_MARKERS = Set.of("저기", "그거", "음...", "그니까")`
- **테스트**: `IncompleteParserTest.testIncomplete()` — "저기... 그거..." → 확인 요청
- **의존**: 없음

### 176. [감탄사 인식 "와!"]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/ExclamationParser.java`
- **추가**: `parseExclamation(String input)` — "와!" → 감정 공유 status code
- **상수**: `EXCLAMATION_MARKERS = Set.of("와", "우와", "대박", "헐")`, `STATUS_EMOTION_SHARE = "nlu:emotion:share"`
- **테스트**: `ExclamationParserTest.testExclamation()` — "와!" → "nlu:emotion:share"
- **의존**: 없음

### 177. [욕설 필터]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/ProfanityFilter.java`
- **추가**: `filterProfanity(String input)` — 욕설 감지 → 무시 + "nlu:profanity:warning" status code
- **상수**: `STATUS_PROFANITY_WARNING = "nlu:profanity:warning"`
- **테스트**: `ProfanityFilterTest.testProfanityDetection()` — 욕설 포함 → warning status code
- **의존**: 없음

### 178-182. [대상 지시어 파싱]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/TargetReferenceParser.java`
- **추가**:
  - 178: `parseTarget(String input)` — "저 좀비", "그 크리퍼" → 대상 엔티티 참조
  - 179: "이것", "저것" → 가리키는 방향 기반 엔티티/블록
  - 180: "가장 가까운 적" → 최근접 적 대상
  - 181: "전부", "모든 적" → 다중 대상
  - 182: "나", "내" → 플레이어 자신 참조
- **상수**: `TARGET_NEAR_MARKERS = Set.of("가장 가까운", "제일 가까운")`
- **테스트**: `TargetReferenceParserTest.testTargetParsing()` — 각 지시어별 대상 해석
- **의존**: 없음

### 183-187. [시간 표현 파싱]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/TimeExpressionParser.java`
- **추가**:
  - 183: `parseTimeExpression(String input)` — "조금 후" → 200틱 지연
  - 184: "나중에" → 태스크 큐 맨 뒤
  - 185: "지금 당장" → 즉시 실행, 현재 태스크 중단
  - 186: "잠깐만" → 현재 태스크 일시정지
  - 187: "계속" → 일시정지 해제
- **상수**: `DELAY_SOON_TICKS = 200`, `STATUS_PAUSE = "nlu:task:pause"`, `STATUS_RESUME = "nlu:task:resume"`
- **테스트**: `TimeExpressionParserTest.testTimeExpressions()` — 각 시간 표현별 파싱
- **의존**: 없음

### 188-192. [방향 표현 파싱]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/DirectionParser.java`
- **추가**:
  - 188: `parseDirection(String input)` — "왼쪽", "오른쪽" → 플레이어 시점 기준 방향
  - 189: "앞", "뒤" → 플레이어 facing 방향 기준
  - 190: "위", "아래" → Y축 방향
  - 191: "저기" → 플레이어 시선 방향 원거리
  - 192: "이쪽으로" → 플레이어 위치 방향
- **상수**: `DIRECTION_FORWARD_DISTANCE = 10`, `DIRECTION_FAR_DISTANCE = 30`
- **테스트**: `DirectionParserTest.testDirections()` — 각 방향 표현별 파싱
- **의존**: 없음

### 193-197. [비유/관용 표현 파싱]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/IdiomsParser.java`
- **추가**:
  - 193: `parseIdiom(String input)` — "한 무더기" → 64개 (1스택)
  - 194: "엄청 많이" → 128개 (2스택)
  - 195: "살짝만" → 1개
  - 196: "끝까지" → 완료까지 지속
  - 197: "적당히" → 기본 수량
- **상수**: `STACK_SIZE = 64`, `DOUBLE_STACK = 128`
- **테스트**: `IdiomsParserTest.testIdioms()` — "한 무더기" → 64
- **의존**: 없음

### 198-202. [복합 의도 해석]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/IntentResolver.java`
- **추가**:
  - 198: `resolveIntent(String input)` — 복합 의도 해석 총괄
  - 199: 명령 + 감정 동시 해석 ("화나니까 저거 처리해" → 감정=화남 + 태스크=전투)
  - 200: 암시적 명령 해석 ("배고프다..." → 음식 제공 제안)
  - 201: 농담 vs 진심 구분 ("죽여줘" 문맥 분석)
  - 202: 우선순위 충돌 해결 (긴급 + 천천히 → 긴급 우선)
- **상수**: 없음
- **테스트**: `IntentResolverTest.testComplexIntent()` — 복합 의도 정확 해석
- **의존**: 151, 165 완료 후

### 203-207. [NLU 피드백 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/NluFeedbackTracker.java`
- **추가**:
  - 203: `recordParseFeedback(String input, boolean correct)` — 파싱 결과 피드백 기록
  - 204: `getParseAccuracy()` — 최근 100건 파싱 정확도
  - 205: 파싱 실패 시 "nlu:parse:failed" status code + 재입력 요청
  - 206: 파싱 성공률 낮은 패턴 로깅
  - 207: AgentContextBuilder에 NLU 정확도 포함
- **상수**: `STATUS_PARSE_FAILED = "nlu:parse:failed"`, `FEEDBACK_WINDOW = 100`
- **테스트**: `NluFeedbackTrackerTest.testFeedbackAccuracy()` — 정확도 계산
- **의존**: 없음

### 208-210. [NLU 통합]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/nlu/NluPipeline.java`
- **추가**:
  - 208: `NluPipeline` — 모든 NLU 파서 파이프라인 통합
  - 209: `process(String input)` — 입력 → 전처리 → 파싱 → 의도 해석 → 결과
  - 210: NLU 처리 시간 측정 + 로깅
- **상수**: `MAX_PARSE_TIME_MS = 100`
- **테스트**: `NluPipelineTest.testFullPipeline()` — 전체 파이프라인 동작 확인
- **의존**: 151, 158, 160, 163, 165, 167, 170, 198 완료 후

---

## F. 대화 품질 완전체 (211-270)

### 211. [상황별 인사: 아침]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/GreetingGenerator.java`
- **추가**: `getMorningGreeting()` — "dialogue:greet:morning" status code (아침 06:00-12:00)
- **상수**: `STATUS_GREET_MORNING = "dialogue:greet:morning"`, `MORNING_START_TICK = 0`, `MORNING_END_TICK = 6000`
- **테스트**: `GreetingGeneratorTest.testMorningGreeting()` — 아침 시간 → morning status code
- **의존**: 없음

### 212. [상황별 인사: 저녁]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/GreetingGenerator.java`
- **추가**: `getEveningGreeting()` — "dialogue:greet:evening" status code (저녁 12:00-18:00)
- **상수**: `STATUS_GREET_EVENING = "dialogue:greet:evening"`, `EVENING_START_TICK = 6000`
- **테스트**: `GreetingGeneratorTest.testEveningGreeting()` — 저녁 시간 → evening status code
- **의존**: 211 완료 후

### 213. [상황별 인사: 전투 후]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/GreetingGenerator.java`
- **추가**: `getPostCombatGreeting()` — "dialogue:greet:post_combat" status code
- **상수**: `STATUS_GREET_POST_COMBAT = "dialogue:greet:post_combat"`
- **테스트**: `GreetingGeneratorTest.testPostCombatGreeting()` — 전투 종료 후 → status code
- **의존**: 211 완료 후

### 214. [상황별 인사: 오랜만]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/GreetingGenerator.java`
- **추가**: `getLongAbsenceGreeting(long absentTicks)` — 12000틱(10분) 이상 부재 시 "dialogue:greet:long_absence"
- **상수**: `LONG_ABSENCE_TICKS = 12000`, `STATUS_GREET_LONG_ABSENCE = "dialogue:greet:long_absence"`
- **테스트**: `GreetingGeneratorTest.testLongAbsenceGreeting()` — 12000틱 부재 → status code
- **의존**: 211 완료 후

### 215. [성공 표현 5가지 변형]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ResponseVariant.java`
- **추가**: `getSuccessVariant(int seed)` — 5가지 성공 status code 변형
- **상수**: `STATUS_SUCCESS_PREFIX = "dialogue:success:"`, variants: v1~v5
- **테스트**: `ResponseVariantTest.testSuccessVariants()` — 5가지 서로 다른 변형
- **의존**: 없음

### 216. [실패 표현 5가지 변형]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ResponseVariant.java`
- **추가**: `getFailureVariant(int seed)` — 5가지 실패 status code 변형
- **상수**: `STATUS_FAILURE_PREFIX = "dialogue:failure:"`, variants: v1~v5
- **테스트**: `ResponseVariantTest.testFailureVariants()` — 5가지 서로 다른 변형
- **의존**: 215 완료 후

### 217. [위험 경고 표현 5가지 변형]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ResponseVariant.java`
- **추가**: `getDangerVariant(int seed)` — 5가지 위험 경고 status code 변형
- **상수**: `STATUS_DANGER_PREFIX = "dialogue:danger:"`, variants: v1~v5
- **테스트**: `ResponseVariantTest.testDangerVariants()` — 5가지 서로 다른 변형
- **의존**: 215 완료 후

### 218. [발견 보고 표현 5가지 변형]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ResponseVariant.java`
- **추가**: `getDiscoveryVariant(int seed)` — 5가지 발견 보고 status code 변형
- **상수**: `STATUS_DISCOVERY_PREFIX = "dialogue:discovery:"`, variants: v1~v5
- **테스트**: `ResponseVariantTest.testDiscoveryVariants()` — 5가지 서로 다른 변형
- **의존**: 215 완료 후

### 219. [감정별 응답 톤 매핑 8가지]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/EmotionToneMapper.java`
- **추가**: `getTone(EmotionState state)` — 8가지 감정 각각 응답 톤 status code
- **상수**: `TONE_PREFIX = "dialogue:tone:"` (calm/happy/sad/alert/afraid/excited/bored/tired)
- **테스트**: `EmotionToneMapperTest.testAllTones()` — 8가지 감정 → 8가지 톤
- **의존**: 없음

### 220. [플레이어 체력 낮을 때 걱정 표현]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/PlayerCareDialogue.java`
- **추가**: `checkPlayerHealth(float healthPercent)` — 체력 30% 미만 "dialogue:care:low_health"
- **상수**: `PLAYER_LOW_HEALTH = 0.3F`, `STATUS_CARE_LOW_HEALTH = "dialogue:care:low_health"`
- **테스트**: `PlayerCareDialogueTest.testLowHealthCare()` — 29% → status code
- **의존**: 없음

### 221. [플레이어 체력 회복 시 안도]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/PlayerCareDialogue.java`
- **추가**: `checkPlayerRecovery(float prev, float current)` — 30% 미만 → 80% 이상 회복 시 "dialogue:care:relief"
- **상수**: `STATUS_CARE_RELIEF = "dialogue:care:relief"`
- **테스트**: `PlayerCareDialogueTest.testRecoveryRelief()` — 20%→85% → status code
- **의존**: 220 완료 후

### 222. [독백 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/MonologueGenerator.java`
- **추가**: `getIdleMonologue(int seed)` — idle 혼잣말 10가지 status code 변형
- **상수**: `STATUS_MONOLOGUE_PREFIX = "dialogue:monologue:"`, `MONOLOGUE_VARIANTS = 10`
- **테스트**: `MonologueGeneratorTest.testMonologueVariety()` — 10가지 서로 다른 독백
- **의존**: 없음

### 223. [전투 대사 10가지]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/CombatDialogue.java`
- **추가**: `getCombatLine(CombatPhase phase, int seed)` — 시작/중간/종료 각 대사 변형
- **상수**: `STATUS_COMBAT_DIALOGUE_PREFIX = "dialogue:combat:"`, phases: start/mid/end
- **테스트**: `CombatDialogueTest.testCombatLines()` — 3단계 각 변형 존재
- **의존**: 없음

### 224. [질문에 정확한 수치 답변]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/PreciseAnswerGenerator.java`
- **추가**: `generateStatAnswer(String statType, float value)` — "dialogue:answer:stat" + 수치 status code
- **상수**: `STATUS_ANSWER_STAT = "dialogue:answer:stat"`
- **테스트**: `PreciseAnswerGeneratorTest.testStatAnswer()` — health=15.0 → 정확한 수치
- **의존**: 없음

### 225. ["모르겠어" 대신 대안 제시]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/AlternativeSuggester.java`
- **추가**: `suggestAlternative(String failedAction)` — "dialogue:suggest:alternative" status code
- **상수**: `STATUS_SUGGEST_ALTERNATIVE = "dialogue:suggest:alternative"`
- **테스트**: `AlternativeSuggesterTest.testAlternative()` — 실패 시 대안 제시
- **의존**: 없음

### 226. [반복 요청 짜증 표현 단계적]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/AnnoyanceEscalator.java`
- **추가**: `getAnnoyanceLevel(int repeatCount)` — 2회=약간, 3회=짜증, 5회+=불쾌
- **상수**: `ANNOYANCE_MILD = 2`, `ANNOYANCE_MODERATE = 3`, `ANNOYANCE_SEVERE = 5`
- **테스트**: `AnnoyanceEscalatorTest.testEscalation()` — 반복 횟수별 단계
- **의존**: 174 완료 후

### 227. [칭찬 반응 다양화]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ResponseVariant.java`
- **추가**: `getPraiseResponse(int seed)` — 5가지 칭찬 반응 변형
- **상수**: `STATUS_PRAISE_RESPONSE_PREFIX = "dialogue:praise_response:"`
- **테스트**: `ResponseVariantTest.testPraiseResponses()` — 5가지 서로 다른 변형
- **의존**: 215 완료 후

### 228. [비판 반응 다양화]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ResponseVariant.java`
- **추가**: `getCriticismResponse(int seed)` — 5가지 비판 반응 변형
- **상수**: `STATUS_CRITICISM_RESPONSE_PREFIX = "dialogue:criticism_response:"`
- **테스트**: `ResponseVariantTest.testCriticismResponses()` — 5가지 서로 다른 변형
- **의존**: 215 완료 후

### 229. [농담 가끔 섞기]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/HumorInjector.java`
- **추가**: `shouldInjectHumor(Random rng)` — 10% 확률로 농담 섞기
- **상수**: `HUMOR_CHANCE = 0.1F`, `STATUS_HUMOR = "dialogue:humor:joke"`
- **테스트**: `HumorInjectorTest.testHumorChance()` — 10% 확률 검증
- **의존**: 없음

### 230-235. [야간 대화]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/SituationalDialogue.java`
- **추가**:
  - 230: `getNightDialogue(int seed)` — 밤 시간 대화 6가지 (무서움/별/조용함/경계/모닥불/잠)
  - 231: 야간 경계 대사 — "dialogue:night:alert"
  - 232: 야간 독백 — "dialogue:night:monologue"
  - 233: 야간 귀환 제안 — "dialogue:night:suggest_return"
  - 234: 야간 횃불 확인 — "dialogue:night:torch_check"
  - 235: 야간 안전 확인 — "dialogue:night:safety_check"
- **상수**: `STATUS_NIGHT_PREFIX = "dialogue:night:"`
- **테스트**: `SituationalDialogueTest.testNightDialogue()` — 야간 대화 확인
- **의존**: 없음

### 236-240. [비/날씨 대화]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/SituationalDialogue.java`
- **추가**:
  - 236: `getWeatherDialogue(String weather, int seed)` — 비/눈/천둥 대화
  - 237: 비 시작 반응 — "dialogue:weather:rain_start"
  - 238: 비 중 불평 — "dialogue:weather:rain_complain"
  - 239: 천둥 반응 — "dialogue:weather:thunder"
  - 240: 맑은 날 반응 — "dialogue:weather:clear"
- **상수**: `STATUS_WEATHER_PREFIX = "dialogue:weather:"`
- **테스트**: `SituationalDialogueTest.testWeatherDialogue()` — 날씨별 대화 확인
- **의존**: 없음

### 241-245. [전투 중 대화]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/SituationalDialogue.java`
- **추가**:
  - 241: `getCombatSituationalLine(CombatSituation sit, int seed)` — 전투 상황별 대화
  - 242: 체력 위험 시 — "dialogue:combat:health_warning"
  - 243: 적 처치 시 — "dialogue:combat:kill_confirm"
  - 244: 다수 적 — "dialogue:combat:outnumbered"
  - 245: 전투 장기화 — "dialogue:combat:prolonged"
- **상수**: `STATUS_COMBAT_SIT_PREFIX = "dialogue:combat:"`
- **테스트**: `SituationalDialogueTest.testCombatSituational()` — 전투 상황별 대화
- **의존**: 없음

### 246-250. [채굴 중 대화]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/SituationalDialogue.java`
- **추가**:
  - 246: `getMiningDialogue(MiningEvent event, int seed)` — 채굴 상황별 대화
  - 247: 광물 발견 — "dialogue:mining:ore_found"
  - 248: 채굴 진행 보고 — "dialogue:mining:progress"
  - 249: 용암 근처 경고 — "dialogue:mining:lava_warning"
  - 250: 인벤 가득 — "dialogue:mining:inventory_full"
- **상수**: `STATUS_MINING_PREFIX = "dialogue:mining:"`
- **테스트**: `SituationalDialogueTest.testMiningDialogue()` — 채굴 상황별 대화
- **의존**: 없음

### 251-255. [건축 중 대화]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/SituationalDialogue.java`
- **추가**:
  - 251: `getBuildingDialogue(BuildingEvent event, int seed)` — 건축 상황별 대화
  - 252: 건축 시작 — "dialogue:build:start"
  - 253: 건축 진행 — "dialogue:build:progress"
  - 254: 재료 부족 — "dialogue:build:material_needed"
  - 255: 건축 완료 — "dialogue:build:complete"
- **상수**: `STATUS_BUILD_PREFIX = "dialogue:build:"`
- **테스트**: `SituationalDialogueTest.testBuildingDialogue()` — 건축 상황별 대화
- **의존**: 없음

### 256-260. [탐험 대화]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/SituationalDialogue.java`
- **추가**:
  - 256: `getExplorationDialogue(ExploreEvent event, int seed)` — 탐험 상황별 대화
  - 257: 새 바이옴 발견 — "dialogue:explore:new_biome"
  - 258: 구조물 발견 — "dialogue:explore:structure_found"
  - 259: 길 잃음 — "dialogue:explore:lost"
  - 260: 집으로 귀환 제안 — "dialogue:explore:suggest_home"
- **상수**: `STATUS_EXPLORE_PREFIX = "dialogue:explore:"`
- **테스트**: `SituationalDialogueTest.testExplorationDialogue()` — 탐험 상황별 대화
- **의존**: 없음

### 261-265. [관계 기반 대화]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/RelationshipDialogue.java`
- **추가**:
  - 261: `getRelationshipLine(float trustLevel, int seed)` — 신뢰도별 대화 변형
  - 262: 낮은 신뢰 (0.0-0.3) — 형식적/경계
  - 263: 중간 신뢰 (0.3-0.7) — 친근/협력적
  - 264: 높은 신뢰 (0.7-1.0) — 친밀/장난
  - 265: 최고 신뢰 (0.9+) — 특별 대사/비밀 공유
- **상수**: `TRUST_LOW = 0.3F`, `TRUST_MID = 0.7F`, `TRUST_HIGH = 0.9F`
- **테스트**: `RelationshipDialogueTest.testTrustLevelDialogue()` — 신뢰도별 대화 톤 변화
- **의존**: 없음

### 266-270. [대화 시스템 통합]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/DialogueSystemIntegrator.java`
- **추가**:
  - 266: `DialogueSystemIntegrator` — 모든 대화 컴포넌트 통합 관리
  - 267: `generateResponse(DialogueContext ctx)` — 상황+감정+관계 통합 응답 생성
  - 268: 대화 이력 유지 (최근 20개)
  - 269: 대화 다양성 보장 (최근 5개 중복 방지)
  - 270: 대화 품질 메트릭 로깅
- **상수**: `MAX_DIALOGUE_HISTORY = 20`, `DIVERSITY_WINDOW = 5`
- **테스트**: `DialogueSystemIntegratorTest.testFullIntegration()`, `testDiversityCheck()`
- **의존**: 211, 215, 219, 222, 223 완료 후

---

## G. 전투 AI 고급 전략 (271-320)

### 271. [팀 전투: 플레이어 반대편 공격]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/TeamCombatStrategy.java`
- **추가**: `getFlankingPosition(BlockPos playerPos, BlockPos targetPos)` — 플레이어 반대편 위치 계산
- **상수**: `FLANKING_OFFSET_BLOCKS = 3`
- **테스트**: `TeamCombatStrategyTest.testFlankingPosition()` — 플레이어-적 반대편 위치
- **의존**: 없음

### 272. [유인 전략: 적 1마리 분리]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/LureCombatStrategy.java`
- **추가**: `lureSingleTarget(LivingEntity target, BlockPos safePos)` — 적 1마리를 안전 지점으로 유인
- **상수**: `LURE_DISTANCE_BLOCKS = 15`, `LURE_SAFE_DISTANCE = 20`
- **테스트**: `LureCombatStrategyTest.testLureSingle()` — 1마리 분리 유인
- **의존**: 없음

### 273. [방어 진형: 플레이어 앞에 서기]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/DefensiveStrategy.java`
- **추가**: `getShieldPosition(BlockPos playerPos, BlockPos threatPos)` — 플레이어-위협 사이 위치
- **상수**: `SHIELD_DISTANCE_FROM_PLAYER = 2`
- **테스트**: `DefensiveStrategyTest.testShieldPosition()` — 플레이어 앞 2블록 위치
- **의존**: 없음

### 274. [전투 중 아이템 사용 판단]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatItemUsage.java`
- **추가**: `shouldUseItem(ItemStack item, float healthPercent)` — 체력/상황에 따른 아이템 사용 판단
- **상수**: `POTION_USE_THRESHOLD = 0.4F`, `FOOD_USE_THRESHOLD = 0.6F`
- **테스트**: `CombatItemUsageTest.testPotionUse()` — 체력 35% → 포션 사용
- **의존**: 없음

### 275. [전투 후 즉시 회복 대기]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/PostCombatBehavior.java`
- **추가**: `shouldWaitForRecovery(float healthPercent)` — 전투 종료 후 체력 50% 미만 시 회복 대기
- **상수**: `POST_COMBAT_RECOVERY_THRESHOLD = 0.5F`, `RECOVERY_WAIT_TICKS = 200`
- **테스트**: `PostCombatBehaviorTest.testRecoveryWait()` — 체력 40% → 200틱 대기
- **의존**: 없음

### 276. [전투 지형 활용 (고지대)]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/TerrainCombatStrategy.java`
- **추가**: `findHighGround(BlockPos currentPos, int searchRadius)` — 주변 고지대 탐색
- **상수**: `HIGH_GROUND_SEARCH_RADIUS = 8`, `MIN_HEIGHT_ADVANTAGE = 2`
- **테스트**: `TerrainCombatStrategyTest.testHighGround()` — 2블록 이상 높은 위치 탐색
- **의존**: 없음

### 277. [다대다 전투 우선순위 (약한 적 먼저)]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/TargetPrioritizer.java`
- **추가**: `prioritizeTargets(List<LivingEntity> enemies)` — 체력 낮은 적 우선순위
- **상수**: `PRIORITY_LOW_HEALTH_BONUS = 10`
- **테스트**: `TargetPrioritizerTest.testWeakFirst()` — 체력 낮은 적 먼저
- **의존**: 없음

### 278. [원거리 회피 지그재그]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/EvasionStrategy.java`
- **추가**: `getZigzagPath(BlockPos from, BlockPos to)` — 원거리 공격 회피용 지그재그 경로
- **상수**: `ZIGZAG_OFFSET = 3`, `ZIGZAG_INTERVAL_BLOCKS = 5`
- **테스트**: `EvasionStrategyTest.testZigzag()` — 직선이 아닌 경로 확인
- **의존**: 없음

### 279. [크리퍼 특수 (8블록 + 활)]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/MobSpecificStrategy.java`
- **추가**: `getCreeperStrategy()` — 8블록 거리 유지 + 활 공격
- **상수**: `CREEPER_SAFE_DISTANCE = 8`, `CREEPER_PREFERRED_WEAPON = "bow"`
- **테스트**: `MobSpecificStrategyTest.testCreeperStrategy()` — 8블록 + 활
- **의존**: 없음

### 280. [엔더맨 특수 (시선 회피)]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/MobSpecificStrategy.java`
- **추가**: `getEndermanStrategy()` — 시선 회피 + 다리 공격
- **상수**: `ENDERMAN_LOOK_PITCH_MIN = 45.0F`
- **테스트**: `MobSpecificStrategyTest.testEndermanStrategy()` — 시선 아래로 + 근접 공격
- **의존**: 279 완료 후

### 281. [위더 스켈레톤 특수]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/MobSpecificStrategy.java`
- **추가**: `getWitherSkeletonStrategy()` — 방패 사용 + 짧은 접근 공격
- **상수**: `WITHER_SKELETON_ATTACK_DISTANCE = 3`
- **테스트**: `MobSpecificStrategyTest.testWitherSkeletonStrategy()` — 방패 + 근접
- **의존**: 279 완료 후

### 282. [전투 경험 학습]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatExperienceTracker.java`
- **추가**: `recordCombat(String mobType, boolean won, int damageDealt, int damageTaken)` — 전투 데이터 기록
- **상수**: 없음
- **테스트**: `CombatExperienceTrackerTest.testRecordCombat()` — 전투 데이터 저장
- **의존**: 없음

### 283. [전투 후 전리품 수거]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/PostCombatBehavior.java`
- **추가**: `collectLoot(BlockPos combatArea, int searchRadius)` — 전투 지역 아이템 수거
- **상수**: `LOOT_SEARCH_RADIUS = 8`, `LOOT_COLLECT_DELAY_TICKS = 40`
- **테스트**: `PostCombatBehaviorTest.testLootCollection()` — 전투 후 아이템 수거
- **의존**: 275 완료 후

### 284. [전투 중 인벤 꽉 차면 중요 아이템 보관]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatInventoryManager.java`
- **추가**: `prioritizeInventory()` — 인벤 가득 시 덜 중요한 아이템 드랍
- **상수**: 없음 (아이템 가치 EnumMap 사용)
- **테스트**: `CombatInventoryManagerTest.testInventoryPrioritize()` — 흙 드랍, 다이아 유지
- **의존**: 없음

### 285. [전투 포기 동적 임계값]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatDisengageDecision.java`
- **추가**: `shouldDisengage(float health, int enemyCount, float confidence)` — 동적 포기 임계값
- **상수**: `BASE_DISENGAGE_HEALTH = 0.3F`
- **테스트**: `CombatDisengageDecisionTest.testDynamicDisengage()` — 적 수+자신감 기반 동적 판단
- **의존**: 없음

### 286. [보스 몹 감지 특수 전략]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/MobSpecificStrategy.java`
- **추가**: `getBossStrategy(String bossType)` — 보스별 특수 전략 (위더, 엔더 드래곤 등)
- **상수**: `BOSS_SAFE_DISTANCE = 12`, `BOSS_HIT_AND_RUN_INTERVAL = 40`
- **테스트**: `MobSpecificStrategyTest.testBossStrategy()` — 보스 특수 전략
- **의존**: 279 완료 후

### 287. [화염저항 → 용암 근처 전투 허용]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/TerrainCombatStrategy.java`
- **추가**: `canFightNearLava(boolean hasFireResistance)` — 화염저항 있으면 용암 근처 전투
- **상수**: `LAVA_SAFE_DISTANCE_DEFAULT = 5`, `LAVA_SAFE_DISTANCE_FIRE_RES = 1`
- **테스트**: `TerrainCombatStrategyTest.testLavaCombat()` — 화염저항 → 용암 근처 허용
- **의존**: 276 완료 후

### 288. [전투 통계 기록]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatStatsTracker.java`
- **추가**: `recordBattle(CombatResult result)` — 승/패/피해/처치 등 통계 기록
- **상수**: `NBT_KEY_COMBAT_STATS = "CombatStats"`
- **테스트**: `CombatStatsTrackerTest.testRecordBattle()` — 전투 통계 저장
- **의존**: 282 완료 후

### 289. [전투 승률 계산]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatStatsTracker.java`
- **추가**: `getWinRate(String mobType)` — 몹 타입별 승률 계산
- **상수**: 없음
- **테스트**: `CombatStatsTrackerTest.testWinRate()` — 5전 3승 → 0.6
- **의존**: 288 완료 후

### 290. [전투 스타일 자동 조정 (승률 기반)]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/AdaptiveCombatStyle.java`
- **추가**: `adjustStyle(String mobType, float winRate)` — 승률 낮으면 방어적, 높으면 공격적
- **상수**: `AGGRESSIVE_WIN_RATE = 0.7F`, `DEFENSIVE_WIN_RATE = 0.3F`
- **테스트**: `AdaptiveCombatStyleTest.testStyleAdjustment()` — 승률 0.2 → 방어적
- **의존**: 289 완료 후

### 291-295. [다중 적 전투 세분화]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/MultiTargetCombat.java`
- **추가**:
  - 291: `evaluateMultiThreat(List<LivingEntity> enemies)` — 다중 적 위협 평가
  - 292: 2-3마리 → 각개격파 전략
  - 293: 4-5마리 → 좁은 통로 유인 전략
  - 294: 6마리+ → 즉시 후퇴 판단
  - 295: 혼합 적 (원거리+근거리) → 원거리 우선 처리
- **상수**: `MULTI_KITE_THRESHOLD = 4`, `MULTI_RETREAT_THRESHOLD = 6`
- **테스트**: `MultiTargetCombatTest.testMultiThreatEval()` — 적 수별 전략 변화
- **의존**: 277 완료 후

### 296-300. [환경 활용 전투]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/EnvironmentCombat.java`
- **추가**:
  - 296: `useEnvironment(BlockPos pos, World world)` — 주변 환경 전투 활용
  - 297: 물 활용 — 적을 물로 밀어 감속
  - 298: 절벽 활용 — 적을 절벽으로 유도
  - 299: 문/울타리 활용 — 차단 후 원거리 공격
  - 300: 빛 활용 — 어두운 곳에 횃불 설치하여 스폰 방지
- **상수**: `CLIFF_MIN_HEIGHT = 5`, `WATER_SLOW_FACTOR = 0.6F`
- **테스트**: `EnvironmentCombatTest.testEnvironmentUse()` — 환경 전투 전략
- **의존**: 276 완료 후

### 301-305. [무기 선택 전략]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/WeaponSelector.java`
- **추가**:
  - 301: `selectBestWeapon(LivingEntity target, List<ItemStack> weapons)` — 상대별 최적 무기 선택
  - 302: 근접 몹 → 검 우선
  - 303: 원거리 몹/크리퍼 → 활 우선
  - 304: 갑옷 있는 적 → 도끼 우선 (갑옷 무시)
  - 305: 무기 내구도 관리 — 낮은 내구도 무기 교체
- **상수**: `DURABILITY_LOW_THRESHOLD = 0.1F`
- **테스트**: `WeaponSelectorTest.testWeaponSelection()` — 상황별 무기 선택
- **의존**: 없음

### 306-310. [방어 전략 세분화]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/DefensiveStrategy.java`
- **추가**:
  - 306: `getDefenseAction(float healthPercent, int enemyCount)` — 방어 행동 결정
  - 307: 방패 타이밍 — 적 공격 애니메이션 감지 후 방패
  - 308: 후퇴 경로 계산 — 안전한 후퇴 경로
  - 309: 전략적 후퇴 — 체력 회복 후 재진입
  - 310: 아군 보호 — 플레이어 위험 시 끌어오기
- **상수**: `SHIELD_TIMING_TICKS = 5`, `RETREAT_PATH_LENGTH = 15`
- **테스트**: `DefensiveStrategyTest.testDefenseActions()` — 방어 행동 결정
- **의존**: 273 완료 후

### 311-315. [전투 커뮤니케이션]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatCommunication.java`
- **추가**:
  - 311: `reportCombatStatus(CombatState state)` — 전투 상황 보고 status code
  - 312: "combat:status:engaging" — 교전 중
  - 313: "combat:status:retreating" — 후퇴 중
  - 314: "combat:status:need_help" — 도움 요청
  - 315: "combat:status:all_clear" — 안전 확인
- **상수**: `STATUS_COMBAT_PREFIX = "combat:status:"`
- **테스트**: `CombatCommunicationTest.testStatusReports()` — 각 상황별 status code
- **의존**: 없음

### 316-320. [전투 AI 통합]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatAIIntegrator.java`
- **추가**:
  - 316: `CombatAIIntegrator` — 모든 전투 전략 통합 관리
  - 317: `evaluateSituation(CombatContext ctx)` — 상황 평가 → 최적 전략 선택
  - 318: 전략 전환 부드럽게 (전환 딜레이 10틱)
  - 319: 전투 AI 상태 AgentContextBuilder 포함
  - 320: 전투 AI 전체 성능 메트릭 로깅
- **상수**: `STRATEGY_SWITCH_DELAY_TICKS = 10`, `KEY_COMBAT_AI_STATE = "combat_ai_state"`
- **테스트**: `CombatAIIntegratorTest.testFullIntegration()`, `testStrategySwitching()`
- **의존**: 271, 277, 279, 282, 288 완료 후

---

## 체크리스트 (001-320)

- [x] 001. EmotionState priority 메서드
- [x] 002. EmotionController forceEmotion
- [x] 003. 체력 < 30% AFRAID 전이
- [x] 004. 체력 회복 > 80% HAPPY 전이
- [x] 005. 적 감지 ALERT 전이
- [x] 006. 적 3+ AFRAID 강제 전이
- [x] 007. 300초 idle BORED
- [x] 008. 600틱 연속작업 TIRED
- [x] 009. 태스크 완료 EXCITED
- [x] 010. 플레이어 근처 120초 CALM
- [x] 011. AFRAID 이동속도 1.3배
- [x] 012. TIRED 이동속도 0.8배
- [x] 013. EXCITED 이동속도 1.1배
- [x] 014. 감정 만료 CALM 복귀
- [x] 015. 감정 변화 status code
- [x] 016. 감정 히스토리 저장
- [x] 017. 감정 히스토리 조회
- [x] 018. EmotionState 파티클 매핑
- [x] 019. 서버 파티클 스폰
- [x] 020. 감정 파티클 빈도
- [x] 021. 감정 전파: 플레이어 피격 ALERT
- [x] 022. 감정 전파: 플레이어 사망 SAD
- [x] 023. 감정 둔감화
- [x] 024. 감정 기반 자발적 대사 트리거
- [x] 025. AFRAID 대사 status code
- [x] 026. HAPPY 대사 status code
- [x] 027. BORED 대사 status code
- [x] 028. AgentContextBuilder current_emotion
- [x] 029. AgentContextBuilder emotion_history
- [x] 030. 감정 NBT 직렬화
- [x] 031. 감정 readNbt/writeNbt CompanionEntity
- [x] 032. EmotionState별 쿨다운
- [x] 033. CALM 최소 지속시간
- [x] 034. 감정 강도 시스템
- [x] 035. 감정 강도 행동 영향도
- [x] 036. 복합 감정 처리
- [x] 037. 감정 통계
- [x] 038. 감정 통계 AgentContextBuilder
- [x] 039. 이름태그 색상 변경
- [x] 040. getDisplayName 감정색상 연동
- [x] 041. BRAVE 전투 진입 딜레이 0틱
- [x] 042. BRAVE 후퇴 임계값 20%
- [x] 043. BRAVE 위험 블록 접근 거리 -2블록
- [x] 044. BRAVE idle 적 탐색 빈도 2배
- [x] 045. CAUTIOUS 전투 진입 딜레이 60틱
- [x] 046. CAUTIOUS 후퇴 임계값 50%
- [x] 047. CAUTIOUS 플레이어 근처 유지
- [x] 048. CAUTIOUS 새 지역 진입 멈춤
- [x] 049. CURIOUS idle wander 빈도 2배
- [x] 050. CURIOUS 탐색 범위 1.5배
- [x] 051. CURIOUS 새 블록/몹 접근
- [x] 052. CURIOUS 질문 빈도
- [x] 053. LOYAL 플레이어 추적 거리
- [x] 054. LOYAL trust 증가율 1.5배
- [x] 055. LOYAL 명령 실행 속도
- [x] 056. LOYAL 플레이어 자동 보호
- [x] 057. 개성 IdleBehaviorController 연동
- [x] 058. 개성 CombatController 연동
- [x] 059. 개성 대화 톤
- [x] 060. 개성 성장: 전투 BRAVE
- [x] 061. 개성 성장: 탐색 CURIOUS
- [x] 062. 개성 성장: 명령 LOYAL
- [x] 063. 개성 성장 NBT 직렬화
- [x] 064. 개성 AgentContextBuilder 포함
- [x] 065. 개성 소개 대사
- [x] 066. 개성 기반 자율 행동
- [x] 067. 개성 기반 위험 판단
- [x] 068. 개성별 피로 내성
- [x] 069. 개성별 실수 확률
- [x] 070. 개성 충돌 표현
- [x] 071. ConfidenceTracker 클래스
- [x] 072. 성공/실패 confidence 변동
- [x] 073. confidence 높으면 빠른 행동
- [x] 074. confidence 낮으면 확인 요청
- [x] 075. confidence AgentContextBuilder
- [x] 076. confidence NBT 직렬화
- [x] 077. confidence 전투 결정
- [x] 078. 숙련도: 행동별 경험 카운트
- [x] 079. 숙련도 실수율 감소
- [x] 080. 숙련도 보고 status code
- [x] 081. 의도적 실수: 채굴 인접 블록 파괴
- [x] 082. 의도적 실수: 건축 블록 잘못 배치
- [x] 083. 실수 후 status code + 수정
- [x] 084. 실수 후 같은 실수 확률 감소
- [x] 085. 피로 시 실수 확률 2배
- [x] 086. 자신감 높을 때 실수 감소
- [x] 087. 실수 기록 MemorySystem 저장
- [x] 088. 주저함: 깊은 곳 진입 대기
- [x] 089. 주저함: 처음 보는 몹 망설임
- [x] 090. 주저함 중 lookAround 빈도 증가
- [x] 091. 경험 많은 상황 주저함 없음
- [x] 092. 학습 곡선 레벨
- [x] 093. 숙련 레벨별 행동 속도
- [x] 094. 학습 진행 보고
- [x] 095. 자신감 기반 자발적 제안
- [x] 096. 실수 연속 3회 SAD 감정
- [x] 097. 성공 연속 5회 EXCITED 감정
- [x] 098. 자신감 시각화 status code
- [x] 099. 경험 데이터 NBT 직렬화
- [x] 100. 경험 데이터 AgentContextBuilder 포함
- [x] 101. TTS 감정 톤: HAPPY
- [x] 102. TTS 감정 톤: SAD
- [x] 103. TTS 감정 톤: ALERT
- [x] 104. TTS 감정 톤: TIRED
- [x] 105. TTS 감정 톤: AFRAID
- [x] 106. TTS 감정 톤: EXCITED
- [x] 107. TTS 감정 톤: BORED
- [x] 108. VoiceReplyRequest EmotionState 필드
- [x] 109. 음성 큐 관리
- [x] 110. 음성 우선순위
- [x] 111. 전투 중 짧은 음성 제한
- [x] 112. 평상시 음성 제한
- [x] 113. idle 중얼거림
- [x] 114. 중얼거림 status code
- [x] 115. 음성 전사 후처리: 반복 단어 제거
- [x] 116. 음성 전사 후처리: 필러 제거
- [x] 117. STT confidence 임계값 환경변수
- [x] 118. STT 실패 시 재시도
- [x] 119. STT 실패 후 status code
- [x] 120. 노이즈 필터 연동
- [x] 121. 마이크 감도 자동 조정
- [x] 122. 음성 중복 억제 쿨다운 상황별
- [x] 123. 전투 시작 대사 트리거
- [x] 124. 전투 승리 대사 트리거
- [x] 125. 전투 패배/후퇴 대사 트리거
- [x] 126. 크리퍼 감지 경고 대사
- [x] 127. 희귀 아이템 발견 대사
- [x] 128. 위험 경고 3단계 대사
- [x] 129. 목표 달성 축하 대사
- [x] 130. 말할 때 고개 끄덕임
- [x] 131. 음성 캐시 LRU
- [x] 132. 음성 캐시 저장
- [x] 133. 음성 캐시 조회
- [x] 134. 음성 캐시 최대 크기
- [x] 135. 음성 캐시 초기화
- [x] 136. 감정 변형: CALM
- [x] 137. 감정 변형: HAPPY
- [x] 138. 감정 변형: SAD
- [x] 139. 감정 변형: ALERT
- [x] 140. 감정 변형: AFRAID
- [x] 141. 감정 변형: EXCITED
- [x] 142. 감정 변형: BORED
- [x] 143. 감정 변형: TIRED
- [x] 144. 감정 변형: 전투 중
- [x] 145. 감정 변형: 발견 시
- [x] 146. VoiceSystemIntegrator
- [x] 147. 음성 통합 처리
- [x] 148. 활성 음성 수 조회
- [x] 149. 음성 전체 취소
- [x] 150. 음성 시스템 상태 status code
- [x] 151. 복합 명령 파싱: "A하고 B해줘"
- [x] 152. "A하고 나서 B" 순차 태스크
- [x] 153. "A하면서 B" 병렬 태스크
- [x] 154. "A 대신 B" 교체
- [x] 155. "A 말고" 제외
- [x] 156. 부정 명령 "하지 마"
- [x] 157. "그만해" 전체 중단
- [x] 158. 조건부 "적 오면 싸워줘"
- [x] 159. 조건부 "밤 되면 집으로"
- [x] 160. 문맥 "그거 더 해"
- [x] 161. "아까 그곳" 위치 참조
- [x] 162. "다시" 마지막 실패 재시도
- [x] 163. 수량 "조금/많이/전부"
- [x] 164. "반" 현재의 50%
- [x] 165. 긴급도 "빨리!"
- [x] 166. "천천히" 이동속도 0.7
- [x] 167. 의문문 "뭐 하고 있어?"
- [x] 168. "체력 얼마야?" 수치 답변
- [x] 169. "인벤토리 뭐 있어?" 목록 답변
- [x] 170. 칭찬 "잘했어" confidence +0.1
- [x] 171. 비판 "못하네" confidence -0.15
- [x] 172. "고마워" cooperation +1
- [x] 173. "미안" 사과 인식
- [x] 174. 반복 요청 3회 짜증
- [x] 175. 불완전 문장 확인 요청
- [x] 176. 감탄사 인식
- [x] 177. 욕설 필터
- [x] 178. 대상 지시어: 엔티티 참조
- [x] 179. 대상 지시어: 이것/저것
- [x] 180. 대상 지시어: 가장 가까운
- [x] 181. 대상 지시어: 전부/모든
- [x] 182. 대상 지시어: 나/내
- [x] 183. 시간 표현: 조금 후
- [x] 184. 시간 표현: 나중에
- [x] 185. 시간 표현: 지금 당장
- [x] 186. 시간 표현: 잠깐만
- [x] 187. 시간 표현: 계속
- [x] 188. 방향: 왼쪽/오른쪽
- [x] 189. 방향: 앞/뒤
- [x] 190. 방향: 위/아래
- [x] 191. 방향: 저기
- [x] 192. 방향: 이쪽으로
- [x] 193. 비유: 한 무더기
- [x] 194. 비유: 엄청 많이
- [x] 195. 비유: 살짝만
- [x] 196. 비유: 끝까지
- [x] 197. 비유: 적당히
- [x] 198. 복합 의도 해석 총괄
- [x] 199. 명령+감정 동시 해석
- [x] 200. 암시적 명령 해석
- [x] 201. 농담 vs 진심 구분
- [x] 202. 우선순위 충돌 해결
- [x] 203. NLU 피드백 기록
- [x] 204. NLU 파싱 정확도
- [x] 205. NLU 파싱 실패 status code
- [x] 206. NLU 실패 패턴 로깅
- [x] 207. NLU 정확도 AgentContextBuilder
- [x] 208. NluPipeline 통합
- [x] 209. NLU 전체 처리 파이프라인
- [x] 210. NLU 처리 시간 측정
- [x] 211. 상황별 인사: 아침
- [x] 212. 상황별 인사: 저녁
- [x] 213. 상황별 인사: 전투 후
- [x] 214. 상황별 인사: 오랜만
- [x] 215. 성공 표현 5가지 변형
- [x] 216. 실패 표현 5가지 변형
- [x] 217. 위험 경고 표현 5가지 변형
- [x] 218. 발견 보고 표현 5가지 변형
- [x] 219. 감정별 응답 톤 매핑 8가지
- [x] 220. 플레이어 체력 낮을 때 걱정
- [x] 221. 플레이어 체력 회복 시 안도
- [x] 222. 독백 시스템 10가지
- [x] 223. 전투 대사 10가지
- [x] 224. 질문에 정확한 수치 답변
- [x] 225. "모르겠어" 대신 대안 제시
- [x] 226. 반복 요청 짜증 단계적
- [x] 227. 칭찬 반응 다양화
- [x] 228. 비판 반응 다양화
- [x] 229. 농담 가끔 섞기
- [x] 230. 야간 대화 6가지
- [x] 231. 야간 경계 대사
- [x] 232. 야간 독백
- [x] 233. 야간 귀환 제안
- [x] 234. 야간 횃불 확인
- [x] 235. 야간 안전 확인
- [x] 236. 날씨 대화 총괄
- [x] 237. 비 시작 반응
- [x] 238. 비 중 불평
- [x] 239. 천둥 반응
- [x] 240. 맑은 날 반응
- [x] 241. 전투 상황별 대화
- [x] 242. 체력 위험 시 대화
- [x] 243. 적 처치 시 대화
- [x] 244. 다수 적 대화
- [x] 245. 전투 장기화 대화
- [x] 246. 채굴 상황별 대화
- [x] 247. 광물 발견 대화
- [x] 248. 채굴 진행 보고
- [x] 249. 용암 근처 경고
- [x] 250. 인벤 가득 대화
- [x] 251. 건축 상황별 대화
- [x] 252. 건축 시작 대화
- [x] 253. 건축 진행 대화
- [x] 254. 재료 부족 대화
- [x] 255. 건축 완료 대화
- [x] 256. 탐험 상황별 대화
- [x] 257. 새 바이옴 발견
- [x] 258. 구조물 발견
- [x] 259. 길 잃음 대화
- [x] 260. 집으로 귀환 제안
- [x] 261. 관계 기반 대화 총괄
- [x] 262. 낮은 신뢰 대화
- [x] 263. 중간 신뢰 대화
- [x] 264. 높은 신뢰 대화
- [x] 265. 최고 신뢰 대화
- [x] 266. DialogueSystemIntegrator
- [x] 267. 통합 응답 생성
- [x] 268. 대화 이력 유지
- [x] 269. 대화 다양성 보장
- [x] 270. 대화 품질 메트릭
- [x] 271. 팀 전투: 플레이어 반대편
- [x] 272. 유인 전략: 적 1마리 분리
- [x] 273. 방어 진형: 플레이어 앞
- [x] 274. 전투 중 아이템 사용
- [x] 275. 전투 후 즉시 회복 대기
- [x] 276. 전투 지형 활용 (고지대)
- [x] 277. 다대다 전투 우선순위
- [x] 278. 원거리 회피 지그재그
- [x] 279. 크리퍼 특수 (8블록+활)
- [x] 280. 엔더맨 특수 (시선 회피)
- [x] 281. 위더 스켈레톤 특수
- [x] 282. 전투 경험 학습
- [x] 283. 전투 후 전리품 수거
- [x] 284. 전투 중 인벤 관리
- [x] 285. 전투 포기 동적 임계값
- [x] 286. 보스 몹 특수 전략
- [x] 287. 화염저항 용암 전투
- [x] 288. 전투 통계 기록
- [x] 289. 전투 승률 계산
- [x] 290. 전투 스타일 자동 조정
- [x] 291. 다중 적 위협 평가
- [x] 292. 2-3마리 각개격파
- [x] 293. 4-5마리 통로 유인
- [x] 294. 6마리+ 즉시 후퇴
- [x] 295. 혼합 적 원거리 우선
- [x] 296. 환경 활용 전투 총괄
- [x] 297. 물 활용 감속
- [x] 298. 절벽 활용 유도
- [x] 299. 문/울타리 차단
- [x] 300. 빛 활용 스폰 방지
- [x] 301. 무기 선택 총괄
- [x] 302. 근접 몹 → 검
- [x] 303. 원거리/크리퍼 → 활
- [x] 304. 갑옷 적 → 도끼
- [x] 305. 무기 내구도 관리
- [x] 306. 방어 행동 결정
- [x] 307. 방패 타이밍
- [x] 308. 후퇴 경로 계산
- [x] 309. 전략적 후퇴
- [x] 310. 아군 보호 끌어오기
- [x] 311. 전투 상황 보고 총괄
- [x] 312. 교전 중 status code
- [x] 313. 후퇴 중 status code
- [x] 314. 도움 요청 status code
- [x] 315. 안전 확인 status code
- [x] 316. CombatAIIntegrator
- [x] 317. 상황 평가 → 전략 선택
- [x] 318. 전략 전환 부드럽게
- [x] 319. 전투 AI AgentContextBuilder
- [x] 320. 전투 AI 성능 메트릭
- [x] 빌드 통과
- [x] STATE.md 업데이트

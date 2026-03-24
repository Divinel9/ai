# CODEX1 품질 패치 지시서 (V1/V2 이후 실행)

> V1, V2에서 만든 파일들 중 빈 껍데기(스텁)를 실제 동작하는 코드로 교체한다.
> 기존 테스트가 통과하도록 소스 코드를 수정한다.

## 절대 규칙
1. 질문하지 마라. 가장 안전한 방향으로 구현.
2. RegistryLexicon에 키워드 추가 금지.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox 제한). 컴파일 에러 방지에 집중: import 확인, 타입 일치, 존재하는 메서드만 호출. float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: combat/*, dialogue/*, voice/*, relationship/*, ai/emotion/*, ai/personality/*, ai/IdleBehaviorController
6. 하드코딩 금지 — static final 상수.
7. 멈추지 마라. 하나 끝나면 다음으로.
8. 에러 시 스스로 해결. 못 하면 TODO 주석 남기고 다음으로.
9. **새 파일을 만들지 마라. 기존 파일만 수정하라.**
10. **테스트 파일을 수정하지 마라. 소스 코드를 테스트에 맞춰라.**

---

## 작업 방식

각 스텁 파일에 대해:
1. 파일을 읽는다
2. 같은 패키지의 다른 구현 완료된 파일을 참고한다
3. emitCode() 한 줄 대신 실제 비즈니스 로직을 구현한다
4. 필요한 Minecraft import를 추가한다 (net.minecraft.*)
5. CompanionEntity나 다른 컨트롤러와 상호작용하는 실제 로직을 넣는다

---

## 메가 체크리스트
- [ ] A-001 ~ A-029: combat/ 스텁 실체화 (29개)
- [ ] B-030 ~ B-069: dialogue/ 스텁 실체화 (40개)
- [ ] C-070 ~ C-095: voice/ 스텁 실체화 (26개)
- [ ] D-096 ~ D-101: ai/emotion/ 스텁 실체화 (6개)
- [ ] E-102 ~ E-106: ai/personality/ 스텁 실체화 (5개)
- [ ] F-107 ~ F-120: 테스트 실패 수정 (소스 코드 수정으로)

---

## A. combat/ 스텁 실체화 (001-029)

### 001. CombatMode.java — enum에 행동 메서드 추가
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatMode.java` (7줄)
- **작업**: enum에 `getAttackRange()`, `getDefenseMultiplier()`, `shouldRetreat(float healthPercent)` 추가. 각 모드별 다른 값 반환.
- **참고**: CombatController.java의 모드 사용 패턴 확인 후 맞춤

### 002. CombatDisengageDecision.java — 전투 이탈 판단 로직
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatDisengageDecision.java` (10줄)
- **작업**: `shouldDisengage(float companionHealth, float enemyHealth, int enemyCount, boolean playerNearby)` — 체력/적 수/플레이어 위치 기반 이탈 판단 로직 구현

### 003. CombatDefeatEmitter.java — 패배 시 status code 발행
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDefeatEmitter.java` (11줄)
- **작업**: `emitDefeat(String enemyType, float healthRemaining, int fightDurationTicks)` — 패배 상황별 다른 status code 반환 (retreat/death/overwhelmed)

### 004. CombatModeTransitionEmitter.java — 모드 전환 status code
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatModeTransitionEmitter.java` (11줄)
- **작업**: `emitTransition(CombatMode from, CombatMode to, String reason)` — 전환 이유별 status code

### 005. CombatExperienceBragger.java — 전투 경험 자랑 status code
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatExperienceBragger.java` (14줄)
- **작업**: `emitBrag(int totalKills, int currentStreak, String lastKillType)` — 킬 수/연속 킬/적 타입 기반 status code

### 006. CriticalDangerHandler.java — 위험 상황 대응 로직
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CriticalDangerHandler.java` (14줄)
- **작업**: `handleCriticalDanger(float health, int nearbyHostiles, boolean hasEscapeRoute)` — 체력 20% 미만 + 적 다수일 때 회피/도주/텔레포트 판단

### 007. BossMobDetector.java — 보스몹 감지 로직
- **파일**: `src/main/java/dev/aicompanion/mod/combat/BossMobDetector.java` (16줄)
- **작업**: `isBossMob(String entityType)` — 위더/엔더드래곤/엘더가디언/워든 등 보스급 몹 판별. `getBossThreatLevel(String entityType)` — 보스별 위협도 반환

### 008. AdaptiveCombatStyle.java — 적 유형별 전투 스타일
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/AdaptiveCombatStyle.java` (16줄)
- **작업**: `selectStyle(String enemyType, float distance, boolean hasShield, boolean hasBow)` — 크리퍼(거리 유지), 스켈레톤(지그재그 접근), 좀비(정면 공격) 등 적별 전략

### 009. TeamCombatStrategy.java — 플레이어와 협동 전투
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/TeamCombatStrategy.java` (16줄)
- **작업**: `selectRole(boolean playerEngaged, float playerHealth, int enemyCount)` — TANK/SUPPORT/RANGED 역할 선택. 플레이어가 공격 중이면 보조, 플레이어 체력 낮으면 보호

### 010. CombatCommunication.java — 전투 상황 보고
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatCommunication.java` (17줄)
- **작업**: `generateCombatReport(int kills, int damageTaken, int damageDealt, long durationTicks)` — 전투 요약 status code 생성

### 011. EvasionStrategy.java — 회피 전략
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/EvasionStrategy.java` (17줄)
- **작업**: `selectEvasion(String threatType, float distance, boolean hasShield)` — 크리퍼 폭발 회피, 화살 회피, 근접 회피 등 전략 선택

### 012. LureCombatStrategy.java — 유인 전략
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/LureCombatStrategy.java` (17줄)
- **작업**: `shouldLure(int enemyCount, boolean hasAdvantageousTerrain)` — 적이 많을 때 한 마리씩 유인하는 전략 판단

### 013. TargetPrioritizer.java — 타겟 우선순위
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/TargetPrioritizer.java` (18줄)
- **작업**: `prioritize(List targets, float playerHealth, boolean playerEngaged)` — 위협도/거리/플레이어 위험/적 체력 기반 우선순위 점수 계산

### 014. CombatDialogueEmitter.java — 전투 대사 status code
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java` (19줄)
- **작업**: `emitCombatDialogue(String phase, String enemyType, float companionHealth)` — 전투 단계별(engage/mid/victory/retreat) status code

### 015. CombatExperienceTracker.java — 전투 경험 누적
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatExperienceTracker.java` (19줄)
- **작업**: `recordKill(String enemyType)`, `getKillCount(String enemyType)`, `getMostKilledType()`, `getTotalKills()` — Map 기반 킬 추적

### 016. EnvironmentCombat.java — 환경 활용 전투
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/EnvironmentCombat.java` (19줄)
- **작업**: `evaluateEnvironment(boolean nearCliff, boolean nearLava, boolean nearWater, boolean inNarrowSpace)` — 환경 요소별 전투 보너스/패널티 계산. 절벽 근처면 넉백 활용 등

### 017. TerrainCombatStrategy.java — 지형 전투 전략
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/TerrainCombatStrategy.java` (19줄)
- **작업**: `selectTerrainAdvantage(boolean isHighGround, boolean isInWater, boolean isInCave)` — 고지대 유리, 수중 불리, 동굴 좁은 공간 전략

### 018. NewEnemyReactionEmitter.java — 새 적 조우 반응
- **파일**: `src/main/java/dev/aicompanion/mod/combat/NewEnemyReactionEmitter.java` (20줄)
- **작업**: `emitReaction(String enemyType, boolean firstEncounter, float confidence)` — 처음 보는 적이면 망설임 status code, 경험 있으면 자신감 status code

### 019. CreeperAlertEmitter.java — 크리퍼 경보
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CreeperAlertEmitter.java` (21줄)
- **작업**: `emitAlert(float distance, boolean isFusing, boolean playerNearby)` — 거리/퓨즈 상태/플레이어 위치별 긴급도 다른 status code

### 020. PostCombatBehavior.java — 전투 후 행동
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/PostCombatBehavior.java` (21줄)
- **작업**: `selectPostCombatAction(float health, boolean hasDrops, boolean playerNearby)` — 전투 종료 후 루팅/치료/플레이어 복귀/경계 유지 선택

### 021. LootReportEmitter.java — 루팅 보고
- **파일**: `src/main/java/dev/aicompanion/mod/combat/LootReportEmitter.java` (22줄)
- **작업**: `emitLootReport(int itemCount, boolean hasRareItem, String bestItemType)` — 루팅 결과 status code

### 022. CombatItemUsage.java — 전투 아이템 사용
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatItemUsage.java` (22줄)
- **작업**: `shouldUsePotion(float health, boolean hasHealPotion, boolean hasStrengthPotion)` — 체력 포션 사용 시점 판단. `shouldUseShield(String incomingAttackType)` — 방패 사용 판단. `shouldSwitchWeapon(String enemyType, boolean currentIsSword, boolean hasBow)` — 무기 교체 판단

### 023. ProtectionDialogueEmitter.java — 보호 대사
- **파일**: `src/main/java/dev/aicompanion/mod/combat/ProtectionDialogueEmitter.java` (23줄)
- **작업**: `emitProtection(float playerHealth, int threatCount, boolean isShielding)` — 플레이어 보호 상황별 status code

### 024. MultiTargetCombat.java — 다수 적 대응
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/MultiTargetCombat.java` (23줄)
- **작업**: `selectMultiStrategy(int enemyCount, boolean hasAoeWeapon, boolean canRetreat)` — 2마리 이하: 각개격파, 3~5: 유인분리, 6+: 후퇴/플레이어 합류

### 025. CombatInventoryManager.java — 전투 인벤토리 관리
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatInventoryManager.java` (24줄)
- **작업**: `prioritizeInventory(boolean hasSword, boolean hasBow, boolean hasShield, boolean hasPotion, int arrowCount)` — 전투 장비 우선순위. `getBestWeaponSlot()` — 최적 무기 슬롯

### 026. CombatAIIntegrator.java — 전투 AI 통합
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatAIIntegrator.java` (25줄)
- **작업**: `integrate(CombatMode mode, String enemyType, float health, int enemyCount, boolean playerNearby)` — 모든 전투 전략을 종합해서 최종 행동 결정. AdaptiveCombatStyle + TeamCombatStrategy + EnvironmentCombat + CombatItemUsage 결과 합산

### 027. CombatVictoryEmitter.java — 승리 축하
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatVictoryEmitter.java` (26줄)
- **작업**: `emitVictory(String enemyType, int killCount, float remainingHealth, long fightDuration, boolean wasBoss)` — 상황별 승리 status code (일반/보스/연속킬/위기 극복)

### 028. NightCombatModifier.java — 야간 전투 보정
- **파일**: `src/main/java/dev/aicompanion/mod/combat/NightCombatModifier.java` (27줄)
- **작업**: `modifyCombat(boolean isNight, boolean hasTorches, float moonBrightness)` — 야간 시야 제한으로 전투 범위 축소, 횃불 보유시 완화. 보름달이면 몹 증가 경고

### 029. CombatProgressReporter.java — 전투 진행 보고
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatProgressReporter.java` (29줄)
- **작업**: `report(int totalEnemies, int killed, float companionHealth, float playerHealth, long elapsed)` — 전투 진행률 status code

---

## B. dialogue/ 스텁 실체화 (030-069)

### 030-069: dialogue/ 패키지 40개 스텁
각 파일에 대해:
1. 파일을 읽고 현재 내용 확인
2. 같은 패키지의 KoreanIntentHeuristics.java, AsyncDialogueOrchestrator.java 등 구현 완료된 파일의 패턴 참고
3. interface는 구현체가 있는지 확인 — 없으면 기본 구현 추가
4. emitCode() 한 줄 → 실제 텍스트 분석/파싱/상태 관리 로직으로 교체
5. Minecraft import가 필요하면 추가

대상 파일 (알파벳순, 한 번에 하나씩):
030. AlternativeSuggester.java — 대안 제안 로직
031. AlternativeSuggestionEngine.java — 대안 생성 엔진
032. AnnoyanceEscalator.java — 반복 요청 짜증 에스컬레이션
033. CombatDialogue.java — 전투 대화 컨텍스트
034. CompanionLocator.java — 동료 위치 찾기
035. CriticismDetector.java — 비판/불만 감지
036. DangerAlertLevel.java — 위험 알림 레벨
037. DialogueChatRouter.java — 대화 라우팅
038. DialogueContext.java — 대화 컨텍스트 관리
039. DialogueIntentType.java — 의도 유형 enum 확장
040. DialogueSystem.java — 대화 시스템 기본 구현
041. DirectionParser.java — 방향 파싱 (동/서/남/북/위/아래)
042. ExclamationParser.java — 감탄사 파싱
043. ExclusionParser.java — 제외 표현 파싱 ("~말고", "~빼고")
044. GreetingContextClassifier.java — 인사 컨텍스트 분류
045. IdiomsParser.java — 관용어 파싱
046. IncompleteParser.java — 불완전 명령 파싱
047. IntentDrivenDialogueSystem.java — 의도 기반 대화
048. LlmClientFactory.java — LLM 클라이언트 팩토리
049. MonologueGenerator.java — 독백 생성
050. NegationParser.java — 부정 표현 파싱 ("하지 마", "안 해")
051. NluPipeline.java — NLU 파이프라인 연결
052. NoOpDialogueModelClient.java — NoOp 클라이언트
053. PlayerCareDialogue.java — 플레이어 케어 대화
054. PraiseDetector.java — 칭찬 감지
055. PreciseAnswerGenerator.java — 정확한 답변 생성
056. PreparedDialogueRequest.java — 준비된 대화 요청
057. ProfanityFilter.java — 욕설 필터
058. PromptAssetLoader.java — 프롬프트 에셋 로더
059. QuantitativeAnswerBuilder.java — 수량 답변 빌더
060. QuestionParser.java — 질문 파싱
061. RelationshipDialogue.java — 관계 기반 대화
062. RepetitionTracker.java — 반복 감지
063. ResponseGenerationAdapter.java — 응답 생성 어댑터
064. SentenceType.java — 문장 유형 enum
065. UrgencyLevel.java — 긴급도 enum
066. UrgencyLevelDetector.java — 긴급도 감지
067. context/ContextConfidenceScorer.java — 컨텍스트 신뢰도
068. DialogueInterpreter.java — 인터페이스 기본 구현
069. DialogueModelClient.java — 인터페이스 기본 구현

---

## C. voice/ 스텁 실체화 (070-095)

### 070-095: voice/ 패키지 26개 스텁
대상 파일:
070. CombatVoiceLimiter.java
071. DangerVoiceTrigger.java
072. DangerWarningVoice.java
073. DiscoveryVoice.java
074. DiscoveryVoiceTrigger.java
075. HeadNodController.java
076. IdleMumbleController.java
077. MicSensitivityAdjuster.java
078. NormalVoiceLimiter.java
079. SpeakingAnimation.java
080. SpeechInput.java
081. SpeechToTextProvider.java — 인터페이스 확인
082. SttConfidenceConfig.java
083. SttFailureHandler.java
084. SttPostProcessor.java
085. SttRetryHandler.java
086. StreamingSpeechHandle.java — 인터페이스 확인
087. TextToSpeechProvider.java — 인터페이스 확인
088. TtsPriorityContext.java
089. TtsSpeedAdjuster.java
090. VoiceCooldownManager.java
091. VoiceEmotionTone.java
092. VoiceLengthLimiter.java
093. VoicePlaybackAdapter.java — 인터페이스 확인
094. VoiceQueuePolicy.java
095. VoiceResponseVariation.java

---

## D. ai/emotion/ 스텁 실체화 (096-101)

096. EmotionSpeedModifier.java — 감정별 이동속도 배율 (AFRAID=1.3, TIRED=0.8 등). EmotionState의 모든 값에 대해 배율 반환.
097. HealthEmotionTrigger.java — 체력 기반 감정 전이. 30% 미만 AFRAID, 80% 이상 회복 시 HAPPY.
098. HostileDetectionTrigger.java — 적 감지 기반 감정 전이. 적 1+ ALERT, 적 3+ AFRAID.
099. IdleBoredTrigger.java — 6000틱 idle시 BORED.
100. WorkFatigueTrigger.java — 600틱 연속작업시 TIRED.
101. TaskCompleteTrigger.java — 태스크 완료시 EXCITED 1200틱.

---

## E. ai/personality/ 스텁 실체화 (102-106)

102. PersonalityStatusEmitter.java — 개성별 status code 발행
103. PersonalityIntroduction.java — 소환 시 개성별 자기소개 status code
104. PersonalityConflict.java — 개성 간 충돌 판단
105. PersonalityContextProvider.java — LLM 컨텍스트에 개성 정보 제공
106. PersonalityRelationshipModifier.java — 개성별 관계 점수 보정

---

## F. 테스트 실패 수정 (107-120)

### 107-120: 기존 테스트 실패 수정
**소스 코드를 수정해서 테스트를 통과시켜라. 테스트 파일은 건드리지 마라.**

10개마다 테스트 실행:
```
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.combat.*" --tests "dev.aicompanion.mod.ai.*" --tests "dev.aicompanion.mod.dialogue.*" --tests "dev.aicompanion.mod.voice.*" --no-parallel --no-daemon
```

실패하는 테스트 목록 (이 테스트들이 통과하도록 소스 수정):
107. EmotionSpeedModifierTest — AFRAID/TIRED/EXCITED 속도 배율
108. EmotionParticleSpawnerTest — 파티클 매핑/간격/컨텍스트
109. EmotionControllerTest — 감정 둔감화(desensitization)
110. EmotionSupportTest — 파티클+속도 일관성
111. ConfidenceBehaviorTest — 자신감 기반 속도
112. CreeperProximityAlertTest — 적 수 기반 위험도
113. PersonalityCombatBiasTest — 개성별 전투 편향
114. PersonalityEvolutionTest — 개성 성장
115. PersonalityRiskThresholdTest — 위험 임계값
116. CombatAIIntegratorTest — 통합 테스트
117. CombatInventoryManagerTest — 인벤토리 우선순위
118. CombatItemUsageTest — 포션 사용
119. EnvironmentCombatTest — 환경 전투
120. 나머지 dialogue/voice 테스트 전부 (AsyncDialogueOrchestrator*, ContextResolver*, NluGoldenSet*, NegationParser*, VoiceQueuePolicy*)

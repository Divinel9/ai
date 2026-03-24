# CODEX1 메가 지시서 V3 — 품질 완성 (001-300)

## 절대 규칙
1. 질문하지 마라.
2. RegistryLexicon 키워드 추가 금지.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox). float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: combat/*, dialogue/*, voice/*, relationship/*, ai/emotion/*, ai/personality/*
6. 하드코딩 금지 — 한국어 문자열을 코드에 직접 쓰지 마라. 구체적 금지: ❌ contains("빨리") ❌ has(text, "그거") ❌ static final String[] = {"아니", "싫어"} ❌ map.put("옵시", "흑요석"). 모든 한국어 키워드는 반드시 RegistryLexicon에 등록하고 RegistryLexicon.matchesX(text) 형태로 호출하라.
7. 50개 단위로 진행. 멈추지 마라.
8. 에러 시 TODO 남기고 다음.
9. 새 파일 최소화. 기존 파일 수정 우선.
10. emitCode() 스텁 금지. 실제 로직 필수.

---

## 메가 체크리스트
- [ ] A-001 ~ A-050: 보스 전투 전략
- [ ] B-051 ~ B-100: NLU 문맥 인식 강화
- [ ] C-101 ~ C-130: 입력 검증 & 보안
- [ ] D-131 ~ D-180: 전투 스텁 실체화
- [ ] E-181 ~ E-230: 대화 스텁 실체화
- [ ] F-231 ~ F-260: 음성 스텁 실체화
- [ ] G-261 ~ G-300: 감정+개성+관계 고도화

---

## A. 보스 전투 전략 (001-050)

### 001. [위더 보스 단계별 전략 — BossPatternRecognizer]
- **파일**: `combat/strategy/BossPatternRecognizer.java`
- **작업**: `recognizeWitherPhase(int currentHealth, int maxHealth)` — HP 50% 기준 1/2단계 판별, 2단계 돌입 시 근접 회피 플래그 세팅
- **상수**: `WITHER_PHASE2_THRESHOLD = 0.5`
- **의존**: BossMobDetector

### 002. [엔더드래곤 패턴 감지 — BossPatternRecognizer]
- **파일**: `combat/strategy/BossPatternRecognizer.java`
- **작업**: `recognizeDragonPhase(boolean isPerching, boolean isDiving)` — 착지/비행/다이브 3패턴 분류, 착지 시 공격 신호 반환
- **상수**: `DRAGON_PERCH_ATTACK_WINDOW_TICKS = 200`
- **의존**: BossMobDetector

### 003. [워든 회피 전략 — MobSpecificStrategy]
- **파일**: `combat/strategy/MobSpecificStrategy.java`
- **작업**: `getWardenStrategy()` — 소음 최소화 우선, 직접 전투 회피, 거리 유지 로직
- **상수**: `WARDEN_SAFE_DISTANCE = 16.0`, `WARDEN_SNEAK_RANGE = 24.0`
- **의존**: EvasionStrategy

### 004. [위더 2단계 폭발 회피 — EvasionStrategy]
- **파일**: `combat/strategy/EvasionStrategy.java`
- **작업**: `evadeWitherSkull(double distToSkull)` — 위더 해골 접근 시 좌우 회피 벡터 계산
- **상수**: `WITHER_SKULL_DODGE_DIST = 3.0`
- **의존**: BossPatternRecognizer

### 005. [드래곤 브레스 회피 — EvasionStrategy]
- **파일**: `combat/strategy/EvasionStrategy.java`
- **작업**: `evadeDragonBreath(double distToCloud)` — 브레스 구름 반경 밖으로 이동 벡터 반환
- **상수**: `DRAGON_BREATH_RADIUS = 5.0`
- **의존**: BossPatternRecognizer

### 006. [보스전 무기 선택 — WeaponSelector]
- **파일**: `combat/strategy/WeaponSelector.java`
- **작업**: `selectBossWeapon(String bossType)` — 보스별 최적 무기 슬롯 반환 (위더=활, 드래곤=검, 워든=없음)
- **상수**: `BOSS_BOW_PRIORITY = 0.9`, `BOSS_SWORD_PRIORITY = 0.8`
- **의존**: CombatInventoryManager

### 007. [보스전 포션 관리 — CombatItemUsage]
- **파일**: `combat/strategy/CombatItemUsage.java`
- **작업**: `useBossPotion(String bossType, double currentHealth)` — 보스별 포션 사용 전략 (위더=밀크, 드래곤=느린낙하)
- **상수**: `BOSS_HEALTH_POTION_THRESHOLD = 0.4`
- **의존**: CombatInventoryManager

### 008. [위더 소환 위치 선정 — TerrainCombatStrategy]
- **파일**: `combat/strategy/TerrainCombatStrategy.java`
- **작업**: `findWitherArenaPosition()` — 지하 3블록 높이 터널형 전투 공간 탐색
- **상수**: `WITHER_ARENA_HEIGHT = 3.0`, `WITHER_ARENA_MIN_LENGTH = 20.0`
- **의존**: EnvironmentCombat

### 009. [드래곤 엔드 크리스탈 파괴 우선순위 — TargetPrioritizer]
- **파일**: `combat/strategy/TargetPrioritizer.java`
- **작업**: `prioritizeEndCrystals(List<Entity> entities)` — 크리스탈을 몹보다 최우선, 철장 크리스탈은 추가 가중치
- **상수**: `CRYSTAL_PRIORITY_WEIGHT = 10.0`, `CAGED_CRYSTAL_EXTRA = 5.0`
- **의존**: BossMobDetector

### 010. [보스전 퇴각 판단 — CombatDisengageDecision]
- **파일**: `combat/strategy/CombatDisengageDecision.java`
- **작업**: `shouldDisengageBoss(double health, double bossHealthRatio)` — 본인 HP 20% 이하이면서 보스 HP 50% 이상이면 퇴각
- **상수**: `BOSS_DISENGAGE_SELF_HP = 0.2`, `BOSS_DISENGAGE_BOSS_HP = 0.5`
- **의존**: CombatRetreatPlanner

### 011. [보스전 팀 포지셔닝 — TeamCombatStrategy]
- **파일**: `combat/strategy/TeamCombatStrategy.java`
- **작업**: `assignBossRoles(boolean hasRanged, boolean hasTank)` — 탱커/딜러/힐러 역할 분배
- **상수**: `TANK_DISTANCE = 3.0`, `RANGED_DISTANCE = 12.0`
- **의존**: GroupFormationManager

### 012. [보스전 대화 이벤트 — CombatDialogueEmitter]
- **파일**: `combat/CombatDialogueEmitter.java`
- **작업**: `emitBossEncounterLine(String bossType)` — 보스 조우 시 상태 코드 기반 대사 트리거
- **상수**: 없음 (status code 사용)
- **의존**: CombatCommunication

### 013. [위더 폭발 대미지 예측 — ThreatPriorityCalculator]
- **파일**: `combat/ThreatPriorityCalculator.java`
- **작업**: `calculateWitherExplosionThreat(double distance)` — 거리 기반 폭발 피해 위협도 계산
- **상수**: `WITHER_EXPLOSION_RADIUS = 7.0`, `WITHER_EXPLOSION_MAX_DMG = 49.0`
- **의존**: 없음

### 014. [드래곤 비행 패턴 추적 — BossPatternRecognizer]
- **파일**: `combat/strategy/BossPatternRecognizer.java`
- **작업**: `trackDragonFlight(double x, double z, long tick)` — 최근 10틱 위치 기록으로 다음 위치 예측
- **상수**: `DRAGON_TRACK_WINDOW = 10`
- **의존**: 없음

### 015. [보스전 방어구 최적화 — CombatInventoryManager]
- **파일**: `combat/strategy/CombatInventoryManager.java`
- **작업**: `equipBossArmor(String bossType)` — 보스별 최적 방어구 장착 (위더=폭발방호, 드래곤=화염보호)
- **상수**: `BLAST_PROTECTION_PRIORITY = 0.95`
- **의존**: WeaponSelector

### 016. [보스 처치 후 전리품 수집 — PostCombatBehavior]
- **파일**: `combat/strategy/PostCombatBehavior.java`
- **작업**: `collectBossLoot(String bossType)` — 보스 드롭 우선 수집, 네더스타/드래곤에그 특별 처리
- **상수**: `BOSS_LOOT_SEARCH_RADIUS = 10.0`
- **의존**: LootReportEmitter

### 017. [엔더드래곤 착지 공격 타이밍 — AdaptiveCombatStyle]
- **파일**: `combat/strategy/AdaptiveCombatStyle.java`
- **작업**: `calculateDragonPerchAttackWindow(long perchStartTick, long currentTick)` — 착지 후 공격 가능 시간 계산
- **상수**: `DRAGON_PERCH_MAX_ATTACK_TICKS = 160`
- **의존**: BossPatternRecognizer

### 018. [워든 음파 공격 회피 — EvasionStrategy]
- **파일**: `combat/strategy/EvasionStrategy.java`
- **작업**: `evadeWardenSonicBoom(double distToWarden)` — 음파 공격 범위 밖으로 즉시 이동
- **상수**: `WARDEN_SONIC_RANGE = 15.0`
- **의존**: MobSpecificStrategy

### 019. [보스 HP 추적 — CombatStatsTracker]
- **파일**: `combat/strategy/CombatStatsTracker.java`
- **작업**: `trackBossHealth(String bossId, double currentHp, double maxHp)` — 보스 HP 이력 기록, DPS 계산
- **상수**: `BOSS_HP_HISTORY_SIZE = 100`
- **의존**: 없음

### 020. [보스전 아이템 소비 예산 — CombatItemUsage]
- **파일**: `combat/strategy/CombatItemUsage.java`
- **작업**: `calculateItemBudget(String bossType, int availablePotions, int availableArrows)` — 보스전 소비 아이템 배분 전략
- **상수**: `MIN_ARROWS_FOR_WITHER = 64`, `MIN_POTIONS_FOR_BOSS = 4`
- **의존**: CombatInventoryManager

### 021. [위더 1단계 원거리 전략 — RangedCombatController]
- **파일**: `combat/strategy/RangedCombatController.java`
- **작업**: `witherPhase1RangedLogic(double distance)` — 1단계에서 활 사용 최적 거리 유지
- **상수**: `WITHER_P1_OPTIMAL_RANGE = 20.0`, `WITHER_P1_MIN_RANGE = 10.0`
- **의존**: BossPatternRecognizer

### 022. [위더 2단계 근접 전략 — DefensiveStrategy]
- **파일**: `combat/strategy/DefensiveStrategy.java`
- **작업**: `witherPhase2MeleeDefense(double selfHealth)` — 2단계 근접 전환 시 방패 블로킹 + 칼 연타
- **상수**: `WITHER_P2_SHIELD_BLOCK_INTERVAL = 20`
- **의존**: BossPatternRecognizer

### 023. [드래곤 엔드 포탈 위치 기억 — EnvironmentCombat]
- **파일**: `combat/strategy/EnvironmentCombat.java`
- **작업**: `memorizeEndPortalPosition(double x, double y, double z)` — 포탈 좌표 캐시, 귀환 경로 계산
- **상수**: `END_PORTAL_SEARCH_RADIUS = 64.0`
- **의존**: 없음

### 024. [엔더맨 회피 (드래곤전) — MobSpecificStrategy]
- **파일**: `combat/strategy/MobSpecificStrategy.java`
- **작업**: `avoidEndermanDuringDragon()` — 드래곤전 중 엔더맨 시선 회피 로직, 호박 장비 체크
- **상수**: `ENDERMAN_LOOK_AVOID_ANGLE = 0.5`
- **의존**: BossMobDetector

### 025. [보스전 힐링 타이밍 — CombatItemUsage]
- **파일**: `combat/strategy/CombatItemUsage.java`
- **작업**: `shouldHealDuringBoss(double health, double maxHealth, boolean bossIsAttacking)` — 보스 공격 중이 아닐 때 힐링 우선
- **상수**: `BOSS_HEAL_SAFE_THRESHOLD = 0.6`
- **의존**: CombatStatsTracker

### 026. [보스 전투 개시 판단 — CombatController]
- **파일**: `combat/CombatController.java`
- **작업**: `shouldEngageBoss(String bossType, int armorTier, int weaponTier)` — 장비 수준 기반 보스전 개시 가능 여부
- **상수**: `MIN_ARMOR_TIER_WITHER = 3`, `MIN_ARMOR_TIER_DRAGON = 2`
- **의존**: CombatInventoryManager

### 027. [보스 소환 준비 체크 — CombatInventoryManager]
- **파일**: `combat/strategy/CombatInventoryManager.java`
- **작업**: `hasBossSummonMaterials(String bossType)` — 위더=소울샌드+위더스켈머리, 체크
- **상수**: `WITHER_SKULLS_NEEDED = 3`, `SOUL_SAND_NEEDED = 4`
- **의존**: 없음

### 028. [보스전 피해 로그 — CombatExperienceTracker]
- **파일**: `combat/strategy/CombatExperienceTracker.java`
- **작업**: `logBossDamage(String bossType, double damageDealt, double damageTaken)` — 보스전 피해 통계 기록
- **상수**: `BOSS_LOG_MAX_ENTRIES = 50`
- **의존**: CombatStatsTracker

### 029. [보스전 사망 리스폰 전략 — CombatRetreatPlanner]
- **파일**: `combat/strategy/CombatRetreatPlanner.java`
- **작업**: `planBossDeathRecovery(String bossType, double bossHpRatio)` — 사망 시 장비 회수 경로 + 재도전 판단
- **상수**: `BOSS_RETRY_HP_THRESHOLD = 0.3`
- **의존**: PostCombatBehavior

### 030. [보스전 긴급 탈출 — CriticalDangerHandler]
- **파일**: `combat/CriticalDangerHandler.java`
- **작업**: `emergencyBossEscape(double health, boolean hasTotem)` — HP 10% 이하 + 토템 없으면 즉시 이탈
- **상수**: `BOSS_EMERGENCY_HP = 0.1`
- **의존**: CombatRetreatPlanner

### 031. [보스 전투 경험 학습 — CombatExperienceTracker]
- **파일**: `combat/strategy/CombatExperienceTracker.java`
- **작업**: `learnFromBossFight(String bossType, boolean won, long durationTicks)` — 승패 기록으로 다음 전략 개선
- **상수**: `BOSS_FIGHT_HISTORY_SIZE = 10`
- **의존**: AdaptiveCombatStyle

### 032. [엔더드래곤 침대 폭발 전략 — TerrainCombatStrategy]
- **파일**: `combat/strategy/TerrainCombatStrategy.java`
- **작업**: `planBedExplosionAttack(double distToDragon)` — 착지 시 침대 폭발 위치/타이밍 계산
- **상수**: `BED_EXPLOSION_RANGE = 5.0`, `BED_EXPLOSION_DAMAGE = 100.0`
- **의존**: BossPatternRecognizer

### 033. [보스전 동료 보호 — ProtectionDialogueEmitter]
- **파일**: `combat/ProtectionDialogueEmitter.java`
- **작업**: `emitBossProtectionWarning(double ownerHealth, String bossType)` — 주인 위험 시 보호 대사 + 탱킹 전환
- **상수**: `OWNER_DANGER_HP_RATIO = 0.3`
- **의존**: TeamCombatStrategy

### 034. [보스전 야간 전투 보정 — NightCombatModifier]
- **파일**: `combat/NightCombatModifier.java`
- **작업**: `adjustBossNightModifier(String bossType, boolean isNight)` — 위더 야간 추가 위험도 보정
- **상수**: `NIGHT_WITHER_THREAT_MULTIPLIER = 1.3`
- **의존**: ThreatPriorityCalculator

### 035. [보스전 그룹 감지 — MobGroupDetector]
- **파일**: `combat/MobGroupDetector.java`
- **작업**: `detectBossMinions(String bossType, int nearbyMobCount)` — 보스 주변 잡몹 수 기반 위협 평가
- **상수**: `BOSS_MINION_THRESHOLD = 5`
- **의존**: TargetPrioritizer

### 036. [크리퍼 보스급 처리 — CreeperAlertEmitter]
- **파일**: `combat/CreeperAlertEmitter.java`
- **작업**: `handleChargedCreeper(double distance, boolean isCharged)` — 충전 크리퍼 보스급 위협 처리
- **상수**: `CHARGED_CREEPER_FLEE_DIST = 10.0`
- **의존**: EvasionStrategy

### 037. [보스전 피로도 관리 — CombatFatigueTracker]
- **파일**: `combat/CombatFatigueTracker.java`
- **작업**: `trackBossFatigue(long fightDurationTicks)` — 장기전 피로 누적, 전략 변경 신호
- **상수**: `BOSS_FATIGUE_THRESHOLD_TICKS = 6000`, `FATIGUE_ACCURACY_PENALTY = 0.15`
- **의존**: AdaptiveCombatStyle

### 038. [엔더드래곤 공중 활 사격 — RangedCombatController]
- **파일**: `combat/strategy/RangedCombatController.java`
- **작업**: `aimAtFlyingDragon(double dx, double dy, double dz, double speed)` — 비행 중 드래곤 리드샷 각도 계산
- **상수**: `ARROW_SPEED = 3.0`, `DRAGON_FLIGHT_SPEED = 1.5`
- **의존**: BossPatternRecognizer

### 039. [보스전 진행률 보고 — CombatProgressReporter]
- **파일**: `combat/CombatProgressReporter.java`
- **작업**: `reportBossProgress(String bossType, double bossHpRatio, long elapsedTicks)` — 25%/50%/75% 단위 진행 보고
- **상수**: `PROGRESS_REPORT_INTERVALS = {0.75, 0.50, 0.25}`
- **의존**: CombatStatsTracker

### 040. [보스전 승리 축하 — CombatVictoryEmitter]
- **파일**: `combat/CombatVictoryEmitter.java`
- **작업**: `emitBossVictory(String bossType, long fightDurationTicks)` — 보스 처치 시 특별 승리 이벤트
- **상수**: 없음 (status code 사용)
- **의존**: CombatExperienceTracker

### 041. [보스전 패배 반응 — CombatDefeatEmitter]
- **파일**: `combat/CombatDefeatEmitter.java`
- **작업**: `emitBossDefeat(String bossType, double bossHpRemaining)` — 보스전 패배 시 대사 + 경험 저장
- **상수**: 없음 (status code 사용)
- **의존**: CombatExperienceTracker

### 042. [위더 스켈레톤 파밍 전략 — MobSpecificStrategy]
- **파일**: `combat/strategy/MobSpecificStrategy.java`
- **작업**: `getWitherSkeletonFarmStrategy()` — 네더 요새 내 위더스켈 우선 타겟, 두개골 수집
- **상수**: `WITHER_SKELETON_PRIORITY = 8.0`
- **의존**: TargetPrioritizer

### 043. [보스전 엔더 진주 활용 — CombatItemUsage]
- **파일**: `combat/strategy/CombatItemUsage.java`
- **작업**: `useEnderPearlForBoss(double distToSafe, boolean isLowHealth)` — 긴급 시 엔더진주 탈출
- **상수**: `PEARL_EMERGENCY_DISTANCE = 20.0`
- **의존**: CriticalDangerHandler

### 044. [보스전 토템 관리 — CombatInventoryManager]
- **파일**: `combat/strategy/CombatInventoryManager.java`
- **작업**: `ensureTotemEquipped(String bossType)` — 보스전 진입 시 토템 오프핸드 장착 확인
- **상수**: 없음
- **의존**: 없음

### 045. [보스 약점 데이터 — MobSpecificStrategy]
- **파일**: `combat/strategy/MobSpecificStrategy.java`
- **작업**: `getBossWeakness(String bossType)` — 보스별 약점 반환 (강타, 화염 등 인챈트 우선순위)
- **상수**: `SMITE_VS_WITHER_BONUS = 2.5`
- **의존**: WeaponSelector

### 046. [보스전 경계 범위 확대 — CombatTargeting]
- **파일**: `combat/CombatTargeting.java`
- **작업**: `expandBossDetectionRange(boolean isBossFight)` — 보스전 시 감지 범위 2배 확장
- **상수**: `BOSS_DETECTION_MULTIPLIER = 2.0`
- **의존**: BossMobDetector

### 047. [보스전 도주 경로 계산 — CombatRetreatPlanner]
- **파일**: `combat/strategy/CombatRetreatPlanner.java`
- **작업**: `calculateBossEscapeRoute(double bossX, double bossZ)` — 보스 반대 방향 안전 경로
- **상수**: `BOSS_ESCAPE_MIN_DIST = 32.0`
- **의존**: TerrainCombatStrategy

### 048. [보스전 상태이상 관리 — CombatItemUsage]
- **파일**: `combat/strategy/CombatItemUsage.java`
- **작업**: `handleBossStatusEffects(String effectType)` — 위더 효과=밀크, 드래곤 브레스=즉시 이동
- **상수**: `WITHER_EFFECT_CURE_DELAY_TICKS = 40`
- **의존**: 없음

### 049. [보스전 LureCombat 무효화 — LureCombatStrategy]
- **파일**: `combat/strategy/LureCombatStrategy.java`
- **작업**: `disableLureForBoss(String bossType)` — 보스에게는 유인 전략 비활성화
- **상수**: 없음
- **의존**: BossMobDetector

### 050. [보스 전투 통계 요약 — CombatExperienceTracker]
- **파일**: `combat/strategy/CombatExperienceTracker.java`
- **작업**: `summarizeBossFight(String bossType)` — 전투 종료 후 DPS/피해량/소비 아이템 요약 반환
- **상수**: 없음
- **의존**: CombatStatsTracker, CombatProgressReporter

---

## B. NLU 문맥 인식 강화 (051-100)

### 051. [대화 문맥 스택 구현 — ConversationContextResolver]
- **파일**: `dialogue/ConversationContextResolver.java`
- **작업**: `pushContext(String topic)`, `peekContext()`, `popContext()` — 최근 5개 토픽 스택 유지
- **상수**: `MAX_CONTEXT_STACK_SIZE = 5`
- **의존**: DialogueContext

### 052. [행동 기반 의도 추론 — IntentResolver]
- **파일**: `dialogue/IntentResolver.java`
- **작업**: `inferFromRecentAction(String lastAction, String input)` — 최근 행동과 입력 결합하여 모호한 의도 해소
- **상수**: `ACTION_CONTEXT_WEIGHT = 0.6`
- **의존**: ConversationContextResolver

### 053. [동음이의어 해소 — KoreanIntentHeuristics]
- **파일**: `dialogue/KoreanIntentHeuristics.java`
- **작업**: `disambiguateHomonym(String word, String contextTopic)` — "밀" = 농업 컨텍스트면 wheat, 거래면 push, status code 반환
- **상수**: `DISAMBIGUATION_CONFIDENCE_THRESHOLD = 0.7`
- **의존**: ConversationContextResolver

### 054. [대명사 참조 해석 — ContextReferenceParser]
- **파일**: `dialogue/ContextReferenceParser.java`
- **작업**: `resolveReference(String pronoun, String lastMentionedEntity)` — "그거", "저기" 등 대명사를 최근 엔티티로 해석
- **상수**: `PRONOUN_RESOLVE_WINDOW = 3`
- **의존**: PlayerConversationHistory

### 055. [문맥 연속 질문 처리 — TopicTracker]
- **파일**: `dialogue/TopicTracker.java`
- **작업**: `handleFollowUp(String input, String currentTopic)` — 이전 토픽 이어가기 판단 (주어 생략 시)
- **상수**: `FOLLOW_UP_TIMEOUT_TICKS = 600`
- **의존**: ConversationContextResolver

### 056. [감정 맥락 의도 보정 — EmotionKeywordDetector]
- **파일**: `dialogue/EmotionKeywordDetector.java`
- **작업**: `adjustIntentByEmotion(String detectedEmotion, String rawIntent)` — 화남 상태에서 "가" = 명령, 평온 시 "가" = 질문
- **상수**: `EMOTION_INTENT_WEIGHT = 0.3`
- **의존**: EmotionToneMapper

### 057. [시간 표현 문맥화 — TimeExpressionParser]
- **파일**: `dialogue/TimeExpressionParser.java`
- **작업**: `resolveRelativeTime(String expr, long currentTick)` — "아까", "조금 전" → 실제 틱 범위 변환
- **상수**: `RECENT_TICKS = 1200`, `A_WHILE_AGO_TICKS = 6000`
- **의존**: 없음

### 058. [방향 표현 문맥화 — DirectionExpressionParser]
- **파일**: `dialogue/DirectionExpressionParser.java`
- **작업**: `resolveRelativeDirection(String expr, double yaw)` — "왼쪽", "뒤" → 실제 방위각 변환
- **상수**: `DIRECTION_TOLERANCE_DEGREES = 15.0`
- **의존**: 없음

### 059. [부정문 의도 반전 — NegationParser]
- **파일**: `dialogue/NegationParser.java`
- **작업**: `detectNegation(String input)` — "하지 마", "그만", "안" 패턴 감지하여 의도 반전 플래그
- **상수**: 없음
- **의존**: IntentResolver

### 060. [배제 표현 파싱 — ExclusionParser]
- **파일**: `dialogue/ExclusionParser.java`
- **작업**: `parseExclusion(String input)` — "다이아 빼고", "좀비 말고" → 제외 대상 추출
- **상수**: 없음
- **의존**: SlotExtractor

### 061. [긴급도 문맥 판단 — UrgencyExtractor]
- **파일**: `dialogue/UrgencyExtractor.java`
- **작업**: `extractUrgency(String input, boolean inCombat)` — 전투 중이면 기본 긴급도 상향
- **상수**: `COMBAT_URGENCY_BOOST = 2`
- **의존**: UrgencyLevelDetector

### 062. [반복 요청 감지 — RepeatRequestDetector]
- **파일**: `dialogue/RepeatRequestDetector.java`
- **작업**: `detectRepeat(String input, String lastInput)` — 같은 요청 반복 시 확인 응답 대신 즉시 실행
- **상수**: `REPEAT_SIMILARITY_THRESHOLD = 0.85`
- **의존**: PlayerConversationHistory

### 063. [비판/불만 강도 분류 — CriticismDetector]
- **파일**: `dialogue/CriticismDetector.java`
- **작업**: `classifyCriticismLevel(String input)` — 경미/보통/심각 3단계 분류, 심각 시 사과 모드
- **상수**: `MILD_THRESHOLD = 0.3`, `SEVERE_THRESHOLD = 0.7`
- **의존**: EmotionKeywordDetector

### 064. [문장 유형 정밀 분류 — SentenceTypeDetector]
- **파일**: `dialogue/SentenceTypeDetector.java`
- **작업**: `detectPreciseType(String input)` — 명령/질문/감탄/서술 4종 + 혼합형 감지
- **상수**: 없음
- **의존**: 없음

### 065. [슬롯 타입 검증 — SlotExtractor]
- **파일**: `dialogue/SlotExtractor.java`
- **작업**: `validateSlotType(String slotName, String slotValue)` — 추출된 슬롯 값 유효성 검증 (아이템명, 좌표, 수량)
- **상수**: `MAX_QUANTITY_SLOT = 64`, `MAX_COORDINATE = 30000000`
- **의존**: 없음

### 066. [인사 문맥 분류 확장 — GreetingContextClassifier]
- **파일**: `dialogue/GreetingContextClassifier.java`
- **작업**: `classifyGreetingContext(String input, long ticksSinceLastInteraction)` — 오랜만/짧은 부재/첫만남 3종 분류
- **상수**: `LONG_ABSENCE_TICKS = 72000`, `SHORT_ABSENCE_TICKS = 1200`
- **의존**: LastInteractionTracker

### 067. [작별 문맥 분류 — FarewellContextDetector]
- **파일**: `dialogue/FarewellContextDetector.java`
- **작업**: `classifyFarewellContext(String input, boolean isLoggingOut)` — 임시이탈/로그아웃/위험상황 3종 분류
- **상수**: 없음
- **의존**: PlayerHealthObserver

### 068. [NLU 파이프라인 신뢰도 점수 — NluPipeline]
- **파일**: `dialogue/NluPipeline.java`
- **작업**: `calculateConfidence(String input, String resolvedIntent)` — 문맥+패턴+슬롯 3축 신뢰도 합산
- **상수**: `LLM_FALLBACK_THRESHOLD = 0.4`
- **의존**: IntentResolver

### 069. [LLM 폴백 개선 — IntentDrivenDialogueSystem]
- **파일**: `dialogue/IntentDrivenDialogueSystem.java`
- **작업**: `enhanceLlmFallbackPrompt(String input, String context, String emotion)` — 문맥+감정을 LLM 프롬프트에 주입
- **상수**: `LLM_CONTEXT_WINDOW_CHARS = 500`
- **의존**: NluPipeline, ConversationContextResolver

### 070. [대화 히스토리 압축 — PlayerConversationHistory]
- **파일**: `dialogue/PlayerConversationHistory.java`
- **작업**: `compressHistory(int maxEntries)` — 오래된 대화 요약, 최근 것만 전문 유지
- **상수**: `HISTORY_FULL_KEEP = 10`, `HISTORY_SUMMARY_KEEP = 50`
- **의존**: 없음

### 071. [행동 클러스터 문맥 바인딩 — ActionClusterBinding]
- **파일**: `dialogue/ActionClusterBinding.java`
- **작업**: `bindActionToContext(String action, String contextTopic)` — 실행된 행동을 현재 대화 문맥에 연결
- **상수**: 없음
- **의존**: ConversationContextResolver

### 072. [규칙 기반 해석기 문맥 주입 — RuleBasedDialogueInterpreter]
- **파일**: `dialogue/RuleBasedDialogueInterpreter.java`
- **작업**: `interpretWithContext(String input, String currentContext)` — 규칙 매칭 시 문맥 가중치 적용
- **상수**: `CONTEXT_MATCH_BONUS = 0.3`
- **의존**: ConversationContextResolver

### 073. [한국어 텍스트 정규화 확장 — KoreanTextNormalizer]
- **파일**: `dialogue/KoreanTextNormalizer.java`
- **작업**: `normalizeSlang(String input)` — 줄임말/은어 정규화 ("ㅋ"→웃음, "ㅇㅇ"→네)
- **상수**: 없음
- **의존**: 없음

### 074. [대안 제안 문맥화 — AlternativeSuggestionEngine]
- **파일**: `dialogue/AlternativeSuggestionEngine.java`
- **작업**: `suggestWithContext(String failedIntent, String currentContext)` — 실패한 의도에 대해 문맥 기반 대안 제안
- **상수**: `MAX_SUGGESTIONS = 3`
- **의존**: ConversationContextResolver

### 075. [대화 인터럽트 문맥 보존 — ConversationInterruptHandler]
- **파일**: `dialogue/ConversationInterruptHandler.java`
- **작업**: `preserveContextOnInterrupt(String interruptInput, String previousTopic)` — 인터럽트 후 이전 토픽 복원 가능
- **상수**: `INTERRUPT_RESUME_TIMEOUT_TICKS = 600`
- **의존**: TopicTracker

### 076. [상황별 대화 생성 — SituationalDialogue]
- **파일**: `dialogue/SituationalDialogue.java`
- **작업**: `generateSituationalResponse(String situation, String emotion)` — 상황(전투/탐험/건축)+감정 조합 대화
- **상수**: 없음 (status code 사용)
- **의존**: EmotionToneMapper

### 077. [독백 문맥 인식 — MonologueGenerator]
- **파일**: `dialogue/MonologueGenerator.java`
- **작업**: `generateContextualMonologue(String currentActivity, String emotion)` — 현재 활동 기반 독백
- **상수**: `MONOLOGUE_COOLDOWN_TICKS = 2400`
- **의존**: SituationalDialogue

### 078. [정밀 답변 문맥 — PreciseAnswerGenerator]
- **파일**: `dialogue/PreciseAnswerGenerator.java`
- **작업**: `generatePreciseAnswer(String question, String context)` — 질문+문맥으로 정확한 답변 생성
- **상수**: 없음
- **의존**: ConversationContextResolver

### 079. [응답 길이 문맥 적응 — ResponseLengthAdapter]
- **파일**: `dialogue/ResponseLengthAdapter.java`
- **작업**: `adaptLength(String response, boolean inCombat, boolean isUrgent)` — 전투 중 짧게, 평화 시 길게
- **상수**: `COMBAT_MAX_CHARS = 30`, `IDLE_MAX_CHARS = 150`
- **의존**: UrgencyExtractor

### 080. [응답 메타데이터 빌더 확장 — ResponseMetadataBuilder]
- **파일**: `dialogue/ResponseMetadataBuilder.java`
- **작업**: `addContextMetadata(String topic, String emotion, double confidence)` — 응답에 문맥 메타데이터 첨부
- **상수**: 없음
- **의존**: NluPipeline

### 081. [대화 쿨다운 문맥 조정 — DialogueCooldownManager]
- **파일**: `dialogue/DialogueCooldownManager.java`
- **작업**: `adjustCooldownByContext(String situation)` — 전투=짧은 쿨다운, 탐험=보통, 대기=긴 쿨다운
- **상수**: `COMBAT_COOLDOWN_TICKS = 20`, `IDLE_COOLDOWN_TICKS = 200`
- **의존**: 없음

### 082. [대화 타이밍 문맥 — DialogueTimingController]
- **파일**: `dialogue/DialogueTimingController.java`
- **작업**: `calculateResponseDelay(boolean isUrgent, boolean inCombat)` — 긴급 시 0틱, 전투 시 5틱, 평시 20틱
- **상수**: `URGENT_DELAY = 0`, `COMBAT_DELAY = 5`, `NORMAL_DELAY = 20`
- **의존**: UrgencyExtractor

### 083. [감정 톤 매퍼 문맥 — EmotionToneMapper]
- **파일**: `dialogue/EmotionToneMapper.java`
- **작업**: `mapToneWithContext(String emotion, String topic)` — 감정+토픽 조합으로 톤 결정
- **상수**: 없음
- **의존**: EmotionKeywordDetector

### 084. [유머 주입 문맥 — HumorInjector]
- **파일**: `dialogue/HumorInjector.java`
- **작업**: `shouldInjectHumor(String emotion, String situation, double trust)` — 신뢰도 높고 평화 시에만 유머
- **상수**: `HUMOR_TRUST_THRESHOLD = 0.6`, `HUMOR_CHANCE = 0.15`
- **의존**: RelationshipDialogue

### 085. [관계 대화 문맥 — RelationshipDialogue]
- **파일**: `dialogue/RelationshipDialogue.java`
- **작업**: `adjustDialogueByRelationship(double trust, double familiarity)` — 신뢰/친밀도 기반 말투 변경
- **상수**: `FORMAL_THRESHOLD = 0.3`, `CASUAL_THRESHOLD = 0.7`
- **의존**: 없음

### 086. [첫 만남 대사 문맥 — FirstContactLineGenerator]
- **파일**: `dialogue/FirstContactLineGenerator.java`
- **작업**: `generateFirstContact(String personality, String biome)` — 개성+바이옴 기반 첫 대사 status code 선택
- **상수**: 없음 (status code 사용)
- **의존**: PersonalityDialogueStyle

### 087. [능동적 보고 트리거 문맥 — ProactiveReportTrigger]
- **파일**: `dialogue/ProactiveReportTrigger.java`
- **작업**: `shouldTriggerReport(String eventType, double importance)` — 중요도+문맥 기반 자발적 보고 판단
- **상수**: `REPORT_IMPORTANCE_THRESHOLD = 0.5`
- **의존**: ConversationContextResolver

### 088. [대화 라우터 문맥 전달 — DialogueChatRouter]
- **파일**: `dialogue/DialogueChatRouter.java`
- **작업**: `routeWithContext(String input, String context)` — 문맥 정보를 라우팅 결정에 반영
- **상수**: 없음
- **의존**: ConversationContextResolver

### 089. [동시 대화 문맥 분리 — ConcurrentDialogueRouter]
- **파일**: `dialogue/ConcurrentDialogueRouter.java`
- **작업**: `isolatePlayerContext(String playerId)` — 멀티플레이어 시 플레이어별 문맥 분리
- **상수**: `MAX_CONCURRENT_CONTEXTS = 8`
- **의존**: MultiPlayerRelationshipManager

### 090. [이벤트 로거 문맥 기록 — DialogueEventLogger]
- **파일**: `dialogue/DialogueEventLogger.java`
- **작업**: `logWithContext(String event, String context, String emotion)` — 대화 이벤트+문맥+감정 동시 기록
- **상수**: `EVENT_LOG_MAX_SIZE = 200`
- **의존**: 없음

### 091. [LLM 런타임 진단 문맥 — LlmRuntimeDiagnostics]
- **파일**: `dialogue/LlmRuntimeDiagnostics.java`
- **작업**: `diagnoseWithContext(long responseTimeMs, boolean wasSuccessful)` — LLM 응답 시간+성공률 추적
- **상수**: `LLM_TIMEOUT_MS = 5000`, `LLM_SLOW_THRESHOLD_MS = 3000`
- **의존**: 없음

### 092. [OpenAI 설정 문맥 — OpenAiRuntimeConfig]
- **파일**: `dialogue/OpenAiRuntimeConfig.java`
- **작업**: `adjustTemperatureByContext(String situation)` — 전투=낮은 temperature, 잡담=높은 temperature
- **상수**: `COMBAT_TEMPERATURE = 0.3`, `CHAT_TEMPERATURE = 0.8`
- **의존**: 없음

### 093. [프롬프트 자산 문맥 선택 — PromptAssetLoader]
- **파일**: `dialogue/PromptAssetLoader.java`
- **작업**: `selectPromptByContext(String situation, String personality)` — 상황+개성 조합 프롬프트 선택
- **상수**: 없음
- **의존**: PersonalityContextProvider

### 094. [NLI 문맥 기반 해석 — NaturalLanguageInterpreter]
- **파일**: `dialogue/NaturalLanguageInterpreter.java`
- **작업**: `interpretWithFullContext(String input, String topic, String emotion, String lastAction)` — 4축 문맥 통합 해석
- **상수**: 없음
- **의존**: IntentResolver, ConversationContextResolver

### 095. [대화 위치 찾기 문맥 — CompanionLocator]
- **파일**: `dialogue/CompanionLocator.java`
- **작업**: `describeLocationInContext(double x, double y, double z, String biome)` — 좌표를 문맥 기반 위치 설명으로 변환
- **상수**: `NEARBY_DISTANCE = 16.0`
- **의존**: 없음

### 096. [플레이어 HP 관찰 대화 — PlayerHealthObserver]
- **파일**: `dialogue/PlayerHealthObserver.java`
- **작업**: `generateHealthComment(double healthRatio, double previousRatio)` — HP 변화에 따른 대화 트리거
- **상수**: `HEALTH_CONCERN_THRESHOLD = 0.3`, `HEALTH_CRITICAL_THRESHOLD = 0.15`
- **의존**: UrgencyLevelDetector

### 097. [위험 경고 레벨 문맥 — DangerAlertLevel]
- **파일**: `dialogue/DangerAlertLevel.java`
- **작업**: `calculateAlertLevel(int hostileCount, double ownerHealth, boolean isNight)` — 복합 위험도 계산
- **상수**: `ALERT_LOW = 1`, `ALERT_MEDIUM = 2`, `ALERT_HIGH = 3`
- **의존**: 없음

### 098. [대안 제안자 문맥 — AlternativeSuggester]
- **파일**: `dialogue/AlternativeSuggester.java`
- **작업**: `suggestAlternative(String failedAction, String context)` — 실패 행동에 문맥 기반 대안 제안
- **상수**: `MAX_ALTERNATIVES = 3`
- **의존**: ConversationContextResolver

### 099. [다이나믹 응답 생성 문맥 — DynamicResponseGenerationAdapter]
- **파일**: `dialogue/DynamicResponseGenerationAdapter.java`
- **작업**: `generateWithFullContext(String intent, String context, String emotion, double trust)` — 전체 문맥 통합 응답 생성
- **상수**: 없음
- **의존**: NluPipeline, EmotionToneMapper

### 100. [LLM 클라이언트 문맥 헤더 — LlmClientFactory]
- **파일**: `dialogue/LlmClientFactory.java`
- **작업**: `createContextAwareClient(String context, String personality)` — 문맥+개성을 시스템 프롬프트에 주입하여 클라이언트 생성
- **상수**: `SYSTEM_PROMPT_MAX_CHARS = 2000`
- **의존**: PersonalityContextProvider, OpenAiRuntimeConfig

---

## C. 입력 검증 & 보안 (101-130)

### 101. [채팅 입력 길이 제한 — DialogueChatRouter]
- **파일**: `dialogue/DialogueChatRouter.java`
- **작업**: `validateInputLength(String input)` — 500자 초과 시 잘라내고 경고 status code 반환
- **상수**: `MAX_INPUT_LENGTH = 500`
- **의존**: 없음

### 102. [제어 문자 필터 — KoreanTextNormalizer]
- **파일**: `dialogue/KoreanTextNormalizer.java`
- **작업**: `stripControlChars(String input)` — \u0000-\u001F 범위 문자 제거 (탭/개행 제외)
- **상수**: `ALLOWED_CONTROL_CHARS = {'\t', '\n'}`
- **의존**: 없음

### 103. [프롬프트 인젝션 방지 — ProfanityFilter]
- **파일**: `dialogue/ProfanityFilter.java`
- **작업**: `detectPromptInjection(String input)` — "ignore previous", "system:" 등 인젝션 패턴 감지
- **상수**: `INJECTION_PATTERN_COUNT = 10`
- **의존**: 없음

### 104. [좌표 범위 검증 — SlotExtractor]
- **파일**: `dialogue/SlotExtractor.java`
- **작업**: `validateCoordinate(double x, double y, double z)` — MC 월드 범위 내 좌표 검증
- **상수**: `MIN_Y = -64.0`, `MAX_Y = 320.0`, `MAX_XZ = 30000000.0`
- **의존**: 없음

### 105. [수량 범위 검증 — SlotExtractor]
- **파일**: `dialogue/SlotExtractor.java`
- **작업**: `validateQuantity(int qty)` — 1~2304(36스택) 범위 검증
- **상수**: `MIN_QUANTITY = 1`, `MAX_QUANTITY = 2304`
- **의존**: 없음

### 106. [NPC 이름 길이 검증 — DialogueManager]
- **파일**: `dialogue/DialogueManager.java`
- **작업**: `validateNpcName(String name)` — 16자 초과/빈 문자열/특수문자 포함 시 거부
- **상수**: `MAX_NPC_NAME_LENGTH = 16`
- **의존**: 없음

### 107. [대화 속도 제한 — DialogueCooldownManager]
- **파일**: `dialogue/DialogueCooldownManager.java`
- **작업**: `enforceRateLimit(String playerId, long currentTick)` — 초당 3회 초과 입력 무시
- **상수**: `MAX_INPUTS_PER_SECOND = 3`, `RATE_LIMIT_WINDOW_TICKS = 20`
- **의존**: 없음

### 108. [LLM 응답 길이 제한 — IntentDrivenDialogueSystem]
- **파일**: `dialogue/IntentDrivenDialogueSystem.java`
- **작업**: `truncateLlmResponse(String response)` — 1000자 초과 응답 잘라내기
- **상수**: `MAX_LLM_RESPONSE_LENGTH = 1000`
- **의존**: 없음

### 109. [아이템 이름 화이트리스트 — SlotExtractor]
- **파일**: `dialogue/SlotExtractor.java`
- **작업**: `isValidItemName(String itemName)` — 레지스트리에 존재하는 아이템인지 검증
- **상수**: 없음
- **의존**: 없음

### 110. [음성 입력 길이 검증 — VoiceTranscriptSanitizer]
- **파일**: `voice/VoiceTranscriptSanitizer.java`
- **작업**: `validateTranscriptLength(String transcript)` — 500자 초과 음성 입력 잘라내기
- **상수**: `MAX_TRANSCRIPT_LENGTH = 500`
- **의존**: 없음

### 111. [음성 특수문자 제거 — VoiceTranscriptSanitizer]
- **파일**: `voice/VoiceTranscriptSanitizer.java`
- **작업**: `sanitizeTranscript(String transcript)` — 비인쇄 문자/이모지 제거
- **상수**: 없음
- **의존**: 없음

### 112. [음성 노이즈 입력 거부 — VoiceNoiseFilter]
- **파일**: `voice/VoiceNoiseFilter.java`
- **작업**: `rejectNoiseInput(String transcript)` — 2자 미만 또는 의미 없는 반복 거부
- **상수**: `MIN_MEANINGFUL_LENGTH = 2`
- **의존**: 없음

### 113. [전투 명령 파라미터 검증 — CombatController]
- **파일**: `combat/CombatController.java`
- **작업**: `validateCombatCommand(String target, double range)` — 타겟 이름 길이, 사거리 범위 검증
- **상수**: `MAX_TARGET_NAME_LENGTH = 50`, `MAX_COMBAT_RANGE = 64.0`
- **의존**: 없음

### 114. [전투 모드 전환 검증 — CombatMode]
- **파일**: `combat/CombatMode.java`
- **작업**: `validateModeTransition(String fromMode, String toMode)` — 유효한 모드 전환만 허용
- **상수**: 없음
- **의존**: 없음

### 115. [관계 점수 범위 검증 — RelationshipState]
- **파일**: `relationship/RelationshipState.java`
- **작업**: `clampValues()` — trust/familiarity/cooperation 0.0-1.0 범위 강제
- **상수**: `MIN_SCORE = 0.0`, `MAX_SCORE = 1.0`
- **의존**: 없음

### 116. [감정 상태 전이 검증 — EmotionController]
- **파일**: `ai/emotion/EmotionController.java`
- **작업**: `validateTransition(String fromState, String toState)` — 불가능한 전이 차단 (예: HAPPY→TERRIFIED 직접 불가)
- **상수**: 없음
- **의존**: EmotionState

### 117. [개성 수치 범위 검증 — PersonalityData]
- **파일**: `ai/personality/PersonalityData.java`
- **작업**: `clampPersonalityValues()` — 모든 개성 수치 0.0-1.0 범위 강제
- **상수**: `MIN_PERSONALITY = 0.0`, `MAX_PERSONALITY = 1.0`
- **의존**: 없음

### 118. [NBT 감정 역직렬화 안전 — EmotionNbtSerializer]
- **파일**: `ai/emotion/EmotionNbtSerializer.java`
- **작업**: `safeDeserialize(NbtCompound nbt)` — enum 파싱 예외 처리, 누락 키 기본값
- **상수**: `DEFAULT_EMOTION = "NEUTRAL"`
- **의존**: EmotionState

### 119. [선물 기록 크기 제한 — GiftMemory]
- **파일**: `relationship/GiftMemory.java`
- **작업**: `enforceMaxEntries()` — 최대 100개 초과 시 오래된 것부터 제거
- **상수**: `MAX_GIFT_ENTRIES = 100`
- **의존**: 없음

### 120. [관계 이벤트 로그 크기 제한 — RelationshipEventLogger]
- **파일**: `relationship/RelationshipEventLogger.java`
- **작업**: `enforceLogLimit()` — 최대 500개 초과 시 오래된 것부터 제거
- **상수**: `MAX_LOG_ENTRIES = 500`
- **의존**: 없음

### 121. [플레이어 이름 검증 — PlayerNameRegistry]
- **파일**: `relationship/PlayerNameRegistry.java`
- **작업**: `validatePlayerName(String name)` — 16자 제한, 영숫자+언더스코어만 허용
- **상수**: `MAX_PLAYER_NAME_LENGTH = 16`
- **의존**: 없음

### 122. [별명 생성 안전 검증 — NicknameGenerator]
- **파일**: `relationship/NicknameGenerator.java`
- **작업**: `validateNickname(String nickname)` — 비속어/빈문자열/과도한 길이 검증
- **상수**: `MAX_NICKNAME_LENGTH = 20`
- **의존**: ProfanityFilter

### 123. [전투 통계 오버플로우 방지 — CombatStatsTracker]
- **파일**: `combat/strategy/CombatStatsTracker.java`
- **작업**: `clampStats(double value)` — 통계 수치 최대값 제한
- **상수**: `MAX_STAT_VALUE = 999999.0`
- **의존**: 없음

### 124. [위협도 범위 검증 — ThreatPriorityCalculator]
- **파일**: `combat/ThreatPriorityCalculator.java`
- **작업**: `clampThreatScore(double score)` — 0.0-100.0 범위 강제
- **상수**: `MAX_THREAT_SCORE = 100.0`
- **의존**: 없음

### 125. [음성 쿨다운 검증 — VoiceCooldownManager]
- **파일**: `voice/VoiceCooldownManager.java`
- **작업**: `validateCooldown(long cooldownTicks)` — 음수 쿨다운 방지
- **상수**: `MIN_COOLDOWN_TICKS = 0`, `MAX_COOLDOWN_TICKS = 12000`
- **의존**: 없음

### 126. [음성 우선순위 범위 검증 — VoicePriorityQueue]
- **파일**: `voice/VoicePriorityQueue.java`
- **작업**: `validatePriority(int priority)` — 0-10 범위 강제
- **상수**: `MIN_PRIORITY = 0`, `MAX_PRIORITY = 10`
- **의존**: 없음

### 127. [TTS 속도 범위 검증 — TtsSpeedAdjuster]
- **파일**: `voice/TtsSpeedAdjuster.java`
- **작업**: `clampSpeed(double speed)` — 0.5-2.0 범위 강제
- **상수**: `MIN_TTS_SPEED = 0.5`, `MAX_TTS_SPEED = 2.0`
- **의존**: 없음

### 128. [마이크 감도 범위 검증 — MicrophoneSensitivityGate]
- **파일**: `voice/MicrophoneSensitivityGate.java`
- **작업**: `clampSensitivity(double sensitivity)` — 0.0-1.0 범위 강제
- **상수**: `MIN_SENSITIVITY = 0.0`, `MAX_SENSITIVITY = 1.0`
- **의존**: 없음

### 129. [STT 재시도 횟수 제한 — SttRetryPolicy]
- **파일**: `voice/SttRetryPolicy.java`
- **작업**: `enforceMaxRetries(int currentRetry)` — 최대 3회 초과 시 실패 처리
- **상수**: `MAX_STT_RETRIES = 3`
- **의존**: SttRetryHandler

### 130. [음성 캐시 크기 제한 — VoiceCache]
- **파일**: `voice/VoiceCache.java`
- **작업**: `enforceMaxCacheSize(int currentSize)` — 50개 초과 시 LRU 제거
- **상수**: `MAX_VOICE_CACHE_SIZE = 50`
- **의존**: 없음

---

## D. 전투 스텁 실체화 (131-180)

### 131. [적응형 전투 스타일 학습 — AdaptiveCombatStyle]
- **파일**: `combat/strategy/AdaptiveCombatStyle.java`
- **작업**: `learnFromCombat(double damageDealt, double damageTaken, String strategy)` — 전략별 효율 기록, 최적 전략 추천
- **상수**: `LEARNING_RATE = 0.1`, `MIN_SAMPLES = 5`
- **의존**: CombatStatsTracker

### 132. [적응형 난이도 조절 — AdaptiveCombatStyle]
- **파일**: `combat/strategy/AdaptiveCombatStyle.java`
- **작업**: `adjustDifficulty(double recentWinRate)` — 승률 기반 공격성 조절
- **상수**: `HIGH_WIN_RATE = 0.8`, `LOW_WIN_RATE = 0.3`
- **의존**: CombatExperienceTracker

### 133. [방어 전략 실체화 — DefensiveStrategy]
- **파일**: `combat/strategy/DefensiveStrategy.java`
- **작업**: `executeDefense(double health, int shieldDurability, boolean hasTotem)` — HP 기반 방어 행동 (방패 올리기/후퇴/포션)
- **상수**: `SHIELD_RAISE_HP = 0.5`, `RETREAT_HP = 0.25`
- **의존**: CombatItemUsage

### 134. [방어 쿨다운 관리 — DefensiveStrategy]
- **파일**: `combat/strategy/DefensiveStrategy.java`
- **작업**: `manageDefenseCooldowns(long currentTick)` — 방패 쿨다운 5초 추적
- **상수**: `SHIELD_COOLDOWN_TICKS = 100`
- **의존**: 없음

### 135. [회피 방향 계산 — EvasionStrategy]
- **파일**: `combat/strategy/EvasionStrategy.java`
- **작업**: `calculateEvasionVector(double threatX, double threatZ, double selfX, double selfZ)` — 위협 반대 방향 벡터
- **상수**: `EVASION_DISTANCE = 4.0`
- **의존**: 없음

### 136. [회피 타이밍 최적화 — EvasionStrategy]
- **파일**: `combat/strategy/EvasionStrategy.java`
- **작업**: `calculateEvasionTiming(double projectileSpeed, double distance)` — 투사체 도달 시간 계산, 최적 회피 시점
- **상수**: `EVASION_LEAD_TIME_TICKS = 5`
- **의존**: 없음

### 137. [지형 전투 고도 활용 — TerrainCombatStrategy]
- **파일**: `combat/strategy/TerrainCombatStrategy.java`
- **작업**: `useHeightAdvantage(double selfY, double enemyY)` — 높은 위치 확보 시 공격력 보너스 판정
- **상수**: `HEIGHT_ADVANTAGE_MIN = 3.0`, `HEIGHT_DAMAGE_BONUS = 0.15`
- **의존**: EnvironmentCombat

### 138. [지형 전투 물 활용 — TerrainCombatStrategy]
- **파일**: `combat/strategy/TerrainCombatStrategy.java`
- **작업**: `useWaterTerrain(boolean enemyInWater, boolean selfInWater)` — 물 속 적 공격 유리 판정
- **상수**: `WATER_SLOWDOWN_FACTOR = 0.6`
- **의존**: EnvironmentCombat

### 139. [환경 전투 용암 활용 — EnvironmentCombat]
- **파일**: `combat/strategy/EnvironmentCombat.java`
- **작업**: `useLavaHazard(double lavaDistFromEnemy)` — 적을 용암 쪽으로 유도 판정
- **상수**: `LAVA_PUSH_RANGE = 3.0`
- **의존**: LureCombatStrategy

### 140. [환경 전투 절벽 활용 — EnvironmentCombat]
- **파일**: `combat/strategy/EnvironmentCombat.java`
- **작업**: `useCliffHazard(double cliffEdgeDist, double cliffHeight)` — 적 넉백으로 절벽 낙하 유도
- **상수**: `CLIFF_MIN_HEIGHT = 10.0`, `CLIFF_KNOCKBACK_RANGE = 2.0`
- **의존**: 없음

### 141. [원거리 전투 거리 유지 — RangedCombatController]
- **파일**: `combat/strategy/RangedCombatController.java`
- **작업**: `maintainOptimalRange(double currentDist, double enemySpeed)` — 적 접근 시 후퇴하며 사격
- **상수**: `BOW_OPTIMAL_RANGE = 15.0`, `BOW_MIN_RANGE = 8.0`
- **의존**: 없음

### 142. [원거리 전투 리드샷 — RangedCombatController]
- **파일**: `combat/strategy/RangedCombatController.java`
- **작업**: `calculateLeadShot(double dx, double dz, double targetSpeed, double yaw)` — 이동 중 적에게 리드샷 각도 계산
- **상수**: `ARROW_TRAVEL_SPEED = 3.0`
- **의존**: 없음

### 143. [다중 타겟 우선순위 — MultiTargetCombat]
- **파일**: `combat/strategy/MultiTargetCombat.java`
- **작업**: `prioritizeMultipleTargets(List<Double> distances, List<Double> healths, List<Double> threats)` — 거리/HP/위협도 가중 정렬
- **상수**: `DISTANCE_WEIGHT = 0.3`, `HEALTH_WEIGHT = 0.3`, `THREAT_WEIGHT = 0.4`
- **의존**: TargetPrioritizer

### 144. [다중 타겟 전환 로직 — MultiTargetCombat]
- **파일**: `combat/strategy/MultiTargetCombat.java`
- **작업**: `shouldSwitchTarget(double currentTargetHp, double newTargetThreat)` — 현재 타겟 vs 새 타겟 비교
- **상수**: `TARGET_SWITCH_THRESHOLD = 1.5`
- **의존**: ThreatPriorityCalculator

### 145. [팀 전투 역할 분배 — TeamCombatStrategy]
- **파일**: `combat/strategy/TeamCombatStrategy.java`
- **작업**: `assignRole(double health, boolean hasShield, boolean hasBow)` — 장비 기반 탱크/원거리/근접 역할
- **상수**: `TANK_HP_THRESHOLD = 0.7`
- **의존**: CombatInventoryManager

### 146. [팀 전투 협공 — TeamCombatStrategy]
- **파일**: `combat/strategy/TeamCombatStrategy.java`
- **작업**: `coordinateFlankAttack(double allyAngle, double selfAngle)` — 협공 각도 계산 (90도 이상 차이)
- **상수**: `FLANK_ANGLE_MIN = 90.0`
- **의존**: GroupFormationManager

### 147. [그룹 대형 유지 — GroupFormationManager]
- **파일**: `combat/strategy/GroupFormationManager.java`
- **작업**: `maintainFormation(double[] allyPositions, String formationType)` — V/라인/원형 대형 위치 계산
- **상수**: `FORMATION_SPACING = 3.0`
- **의존**: 없음

### 148. [그룹 대형 전환 — GroupFormationManager]
- **파일**: `combat/strategy/GroupFormationManager.java`
- **작업**: `transitionFormation(String fromType, String toType, int allyCount)` — 상황별 대형 전환 (공격→방어)
- **상수**: `FORMATION_TRANSITION_TICKS = 40`
- **의존**: 없음

### 149. [유인 전략 실체화 — LureCombatStrategy]
- **파일**: `combat/strategy/LureCombatStrategy.java`
- **작업**: `executeLure(double targetDist, double trapDist)` — 적을 함정/유리한 지형으로 유인
- **상수**: `LURE_MAX_DISTANCE = 20.0`, `LURE_SPEED_FACTOR = 0.8`
- **의존**: TerrainCombatStrategy

### 150. [유인 전략 함정 배치 — LureCombatStrategy]
- **파일**: `combat/strategy/LureCombatStrategy.java`
- **작업**: `placeTrap(String trapType, double x, double y, double z)` — 용암/낙하/물 함정 위치 선정
- **상수**: `TRAP_PLACEMENT_RANGE = 10.0`
- **의존**: EnvironmentCombat

### 151. [무기 선택 거리별 — WeaponSelector]
- **파일**: `combat/strategy/WeaponSelector.java`
- **작업**: `selectByDistance(double distance, boolean hasBow, boolean hasSword)` — 거리별 최적 무기 선택
- **상수**: `MELEE_RANGE = 3.0`, `RANGED_SWITCH_DIST = 8.0`
- **의존**: CombatInventoryManager

### 152. [무기 내구도 고려 — WeaponSelector]
- **파일**: `combat/strategy/WeaponSelector.java`
- **작업**: `considerDurability(int durability, int maxDurability)` — 내구도 10% 이하 시 교체 권장
- **상수**: `DURABILITY_SWITCH_THRESHOLD = 0.1`
- **의존**: CombatInventoryManager

### 153. [전투 인벤토리 정리 — CombatInventoryManager]
- **파일**: `combat/strategy/CombatInventoryManager.java`
- **작업**: `organizeForCombat()` — 핫바에 검/활/포션/음식/방패 최적 배치
- **상수**: `SWORD_SLOT = 0`, `BOW_SLOT = 1`, `FOOD_SLOT = 8`
- **의존**: 없음

### 154. [전투 아이템 사용 판단 — CombatItemUsage]
- **파일**: `combat/strategy/CombatItemUsage.java`
- **작업**: `shouldUseItem(String itemType, double health, int enemyCount)` — 상황별 아이템 사용 판단
- **상수**: `GOLDEN_APPLE_HP = 0.3`, `SPLASH_POTION_ENEMIES = 3`
- **의존**: CombatStatsTracker

### 155. [전투 후 행동 실체화 — PostCombatBehavior]
- **파일**: `combat/strategy/PostCombatBehavior.java`
- **작업**: `executePostCombat(boolean won, double healthRemaining)` — 승리=루팅+축하, 패배=회복+경험기록
- **상수**: `POST_COMBAT_LOOT_TICKS = 100`
- **의존**: CombatVictoryEmitter, CombatDefeatEmitter

### 156. [전투 퇴각 판단 — CombatDisengageDecision]
- **파일**: `combat/strategy/CombatDisengageDecision.java`
- **작업**: `evaluateDisengage(double health, int enemyCount, double strongestEnemyHp)` — HP/적수/적HP 종합 퇴각 판단
- **상수**: `DISENGAGE_HP = 0.2`, `DISENGAGE_ENEMY_RATIO = 3.0`
- **의존**: CombatRetreatPlanner

### 157. [퇴각 경로 계획 — CombatRetreatPlanner]
- **파일**: `combat/strategy/CombatRetreatPlanner.java`
- **작업**: `planRetreatRoute(double enemyX, double enemyZ, double selfX, double selfZ)` — 적 반대 방향 안전 경로
- **상수**: `RETREAT_DISTANCE = 30.0`
- **의존**: TerrainCombatStrategy

### 158. [전투 대화 이벤트 확장 — CombatCommunication]
- **파일**: `combat/strategy/CombatCommunication.java`
- **작업**: `emitCombatCallout(String eventType, String targetName)` — 전투 중 상황 보고 (타겟 변경/위험/승리)
- **상수**: 없음 (status code 사용)
- **의존**: CombatDialogueEmitter

### 159. [전투 경험 랭킹 — CombatExperienceTracker]
- **파일**: `combat/strategy/CombatExperienceTracker.java`
- **작업**: `rankMobDifficulty(String mobType, double avgDamageTaken)` — 몹별 난이도 랭킹 기록
- **상수**: `DIFFICULTY_RANK_SIZE = 20`
- **의존**: 없음

### 160. [전투 통계 요약 — CombatStatsTracker]
- **파일**: `combat/strategy/CombatStatsTracker.java`
- **작업**: `getSummary()` — 총 킬/데스/DPS/최고피해 요약 반환
- **상수**: 없음
- **의존**: 없음

### 161. [몹별 전략 스켈레톤 — MobSpecificStrategy]
- **파일**: `combat/strategy/MobSpecificStrategy.java`
- **작업**: `getSkeletonStrategy(double distance)` — 방패 블로킹하며 접근, 근접 전환
- **상수**: `SKELETON_CLOSE_RANGE = 4.0`
- **의존**: DefensiveStrategy

### 162. [몹별 전략 크리퍼 — MobSpecificStrategy]
- **파일**: `combat/strategy/MobSpecificStrategy.java`
- **작업**: `getCreeperStrategy(double distance, boolean isCharged)` — 히트앤런, 충전 시 도주
- **상수**: `CREEPER_HIT_RANGE = 2.5`, `CREEPER_FLEE_RANGE = 6.0`
- **의존**: EvasionStrategy

### 163. [몹별 전략 엔더맨 — MobSpecificStrategy]
- **파일**: `combat/strategy/MobSpecificStrategy.java`
- **작업**: `getEndermanStrategy()` — 시선 회피, 물 근처 유도, 2블록 높이 공간 활용
- **상수**: `ENDERMAN_WATER_LURE_RANGE = 10.0`
- **의존**: TerrainCombatStrategy

### 164. [몹별 전략 팬텀 — MobSpecificStrategy]
- **파일**: `combat/strategy/MobSpecificStrategy.java`
- **작업**: `getPhantomStrategy(double phantomY, double selfY)` — 다이브 타이밍 예측, 상향 공격
- **상수**: `PHANTOM_DIVE_PREDICT_TICKS = 10`
- **의존**: 없음

### 165. [전투 모드 전환 이벤트 — CombatModeTransitionEmitter]
- **파일**: `combat/CombatModeTransitionEmitter.java`
- **작업**: `emitTransition(String fromMode, String toMode, String reason)` — 모드 전환 시 이유 포함 이벤트
- **상수**: 없음 (status code 사용)
- **의존**: CombatMode

### 166. [적 반응 이벤트 — NewEnemyReactionEmitter]
- **파일**: `combat/NewEnemyReactionEmitter.java`
- **작업**: `emitReaction(String mobType, int count, double distance)` — 새 적 발견 시 반응 이벤트
- **상수**: `REACTION_COOLDOWN_TICKS = 100`
- **의존**: MobGroupDetector

### 167. [전투 피로 영향 — CombatFatigueTracker]
- **파일**: `combat/CombatFatigueTracker.java`
- **작업**: `applyFatigueEffects(long combatDurationTicks)` — 장기전 시 정확도/반응속도 감소 수치
- **상수**: `FATIGUE_START_TICKS = 3000`, `ACCURACY_DECAY_RATE = 0.0001`
- **의존**: AdaptiveCombatStyle

### 168. [전투 경험 자랑 — CombatExperienceBragger]
- **파일**: `combat/CombatExperienceBragger.java`
- **작업**: `shouldBrag(int totalKills, String lastKilledMob)` — 킬 마일스톤 도달 시 자랑 이벤트
- **상수**: `BRAG_MILESTONES = {10, 50, 100, 500}`
- **의존**: CombatExperienceTracker

### 169. [루트 보고 이벤트 — LootReportEmitter]
- **파일**: `combat/LootReportEmitter.java`
- **작업**: `emitLootReport(String itemName, int count, double rarity)` — 희귀 아이템 획득 시 보고
- **상수**: `RARE_LOOT_THRESHOLD = 0.7`
- **의존**: PostCombatBehavior

### 170. [보호 대사 이벤트 — ProtectionDialogueEmitter]
- **파일**: `combat/ProtectionDialogueEmitter.java`
- **작업**: `emitProtectionLine(double ownerHealth, int nearbyEnemies)` — 주인 위험 시 보호 대사
- **상수**: `PROTECTION_TRIGGER_HP = 0.4`
- **의존**: CombatCommunication

### 171. [야간 전투 보정 실체화 — NightCombatModifier]
- **파일**: `combat/NightCombatModifier.java`
- **작업**: `applyNightModifiers(boolean isNight, String mobType)` — 야간 몹 강화 수치 적용
- **상수**: `NIGHT_THREAT_BONUS = 0.2`, `NIGHT_ACCURACY_PENALTY = 0.1`
- **의존**: ThreatPriorityCalculator

### 172. [몹 그룹 위협 평가 — MobGroupDetector]
- **파일**: `combat/MobGroupDetector.java`
- **작업**: `evaluateGroupThreat(int mobCount, double avgDistance)` — 근접 몹 수 기반 그룹 위협도
- **상수**: `GROUP_THREAT_MULTIPLIER = 1.5`, `DANGER_GROUP_SIZE = 4`
- **의존**: ThreatPriorityCalculator

### 173. [타겟팅 우선순위 실체화 — CombatTargeting]
- **파일**: `combat/CombatTargeting.java`
- **작업**: `selectTarget(List<Double> distances, List<Double> threats, List<String> types)` — 종합 타겟 선택
- **상수**: 없음
- **의존**: TargetPrioritizer, ThreatPriorityCalculator

### 174. [위협 계산 실체화 — ThreatPriorityCalculator]
- **파일**: `combat/ThreatPriorityCalculator.java`
- **작업**: `calculateThreat(String mobType, double distance, double health)` — 몹타입+거리+HP 종합 위협 점수
- **상수**: `BASE_THREAT_ZOMBIE = 3.0`, `BASE_THREAT_SKELETON = 5.0`, `BASE_THREAT_CREEPER = 8.0`
- **의존**: 없음

### 175. [크리퍼 경보 개선 — CreeperAlertEmitter]
- **파일**: `combat/CreeperAlertEmitter.java`
- **작업**: `emitAlert(double distance, boolean isCharged, boolean isFusing)` — 거리+상태별 경보 등급
- **상수**: `FUSING_ALERT_DISTANCE = 5.0`
- **의존**: 없음

### 176. [전투 승리 감정 연동 — CombatVictoryEmitter]
- **파일**: `combat/CombatVictoryEmitter.java`
- **작업**: `triggerVictoryEmotion(int killCount, boolean wasBoss)` — 승리 시 감정 상태 변경 트리거
- **상수**: 없음
- **의존**: EmotionController

### 177. [전투 패배 감정 연동 — CombatDefeatEmitter]
- **파일**: `combat/CombatDefeatEmitter.java`
- **작업**: `triggerDefeatEmotion(double healthLost, boolean ownerDied)` — 패배 시 감정 상태 변경 트리거
- **상수**: 없음
- **의존**: EmotionController

### 178. [전투 진행 보고 개선 — CombatProgressReporter]
- **파일**: `combat/CombatProgressReporter.java`
- **작업**: `reportProgress(int killCount, int remaining, double selfHpRatio)` — 전투 진행 상황 정기 보고
- **상수**: `REPORT_INTERVAL_TICKS = 200`
- **의존**: CombatStatsTracker

### 179. [위기 대처 핸들러 — CriticalDangerHandler]
- **파일**: `combat/CriticalDangerHandler.java`
- **작업**: `handleCriticalDanger(double health, int enemyCount, boolean hasEscape)` — HP 10% 이하 긴급 대처
- **상수**: `CRITICAL_HP = 0.1`
- **의존**: CombatRetreatPlanner, CombatItemUsage

### 180. [전투 AI 통합자 — CombatAIIntegrator]
- **파일**: `combat/strategy/CombatAIIntegrator.java`
- **작업**: `integrateSystems(String situation, double health, int enemies)` — 모든 전투 서브시스템 통합 판단
- **상수**: 없음
- **의존**: AdaptiveCombatStyle, DefensiveStrategy, EvasionStrategy

---

## E. 대화 스텁 실체화 (181-230)

### 181. [대화 매니저 초기화 — DialogueManager]
- **파일**: `dialogue/DialogueManager.java`
- **작업**: `initializeSystems()` — 모든 대화 서브시스템 초기화 순서 보장
- **상수**: `INIT_TIMEOUT_MS = 5000`
- **의존**: NluPipeline, IntentDrivenDialogueSystem

### 182. [대화 매니저 틱 루프 — DialogueManager]
- **파일**: `dialogue/DialogueManager.java`
- **작업**: `tick(long currentTick)` — 쿨다운/독백/능동보고 틱 처리
- **상수**: `TICK_INTERVAL = 1`
- **의존**: DialogueCooldownManager, MonologueGenerator

### 183. [의도 기반 대화 실행 — IntentDrivenDialogueSystem]
- **파일**: `dialogue/IntentDrivenDialogueSystem.java`
- **작업**: `processIntent(String intent, Map<String, String> slots)` — 의도+슬롯으로 행동 매핑 실행
- **상수**: 없음
- **의존**: ActionClusterBinding

### 184. [NLU 파이프라인 전체 흐름 — NluPipeline]
- **파일**: `dialogue/NluPipeline.java`
- **작업**: `process(String input)` — 정규화→의도분류→슬롯추출→검증→문맥해소 전체 파이프라인
- **상수**: 없음
- **의존**: KoreanTextNormalizer, IntentResolver, SlotExtractor

### 185. [대화 이벤트 로깅 실체화 — DialogueEventLogger]
- **파일**: `dialogue/DialogueEventLogger.java`
- **작업**: `logEvent(String type, String input, String response, long latencyMs)` — 이벤트 저장+오래된 것 제거
- **상수**: `MAX_LOG_SIZE = 500`
- **의존**: 없음

### 186. [준비된 대화 요청 빌드 — PreparedDialogueRequest]
- **파일**: `dialogue/PreparedDialogueRequest.java`
- **작업**: `build(String intent, String context, String emotion, String personality)` — 대화 요청 객체 빌드
- **상수**: 없음
- **의존**: 없음

### 187. [문맥 해석기 실체화 — ContextResolver]
- **파일**: `dialogue/ContextResolver.java`
- **작업**: `resolve(String input, String lastTopic, String lastAction)` — 입력+최근토픽+최근행동 종합 문맥 반환
- **상수**: 없음
- **의존**: ConversationContextResolver

### 188. [대화 의도 매핑 — DialogueIntent]
- **파일**: `dialogue/DialogueIntent.java`
- **작업**: 의도 enum 값별 행동 매핑 메서드 `getActionMapping()` — 의도→행동 코드 반환
- **상수**: 없음
- **의존**: 없음

### 189. [긴급도 파서 실체화 — UrgencyParser]
- **파일**: `dialogue/UrgencyParser.java`
- **작업**: `parse(String input)` — "빨리", "급해", "지금 당장" 등 긴급 표현 → 1-5 레벨
- **상수**: `URGENCY_LEVELS = 5`
- **의존**: 없음

### 190. [긴급도 레벨 판정 — UrgencyLevelDetector]
- **파일**: `dialogue/UrgencyLevelDetector.java`
- **작업**: `detectLevel(String input, boolean inCombat, double ownerHealth)` — 텍스트+상황 종합 긴급도
- **상수**: `COMBAT_URGENCY_MIN = 3`
- **의존**: UrgencyParser

### 191. [토픽 트래커 전환 감지 — TopicTracker]
- **파일**: `dialogue/TopicTracker.java`
- **작업**: `detectTopicChange(String currentInput, String lastTopic)` — 토픽 변경 감지 및 스택 업데이트
- **상수**: `TOPIC_SIMILARITY_THRESHOLD = 0.4`
- **의존**: ConversationContextResolver

### 192. [독백 생성기 타이밍 — MonologueGenerator]
- **파일**: `dialogue/MonologueGenerator.java`
- **작업**: `shouldGenerateMonologue(long ticksSinceLastSpeech, String currentActivity)` — 침묵 시간 기반 독백 판단
- **상수**: `MONOLOGUE_MIN_SILENCE_TICKS = 1200`
- **의존**: DialogueTimingController

### 193. [능동 보고 트리거 실체화 — ProactiveReportTrigger]
- **파일**: `dialogue/ProactiveReportTrigger.java`
- **작업**: `checkTriggers(String event, double importance, long ticksSinceLastReport)` — 중요 이벤트 발생 시 자발적 보고
- **상수**: `MIN_REPORT_INTERVAL_TICKS = 600`
- **의존**: DialogueTimingController

### 194. [대화 인터럽트 핸들러 — ConversationInterruptHandler]
- **파일**: `dialogue/ConversationInterruptHandler.java`
- **작업**: `handleInterrupt(String urgentInput, String currentTask)` — 긴급 입력 시 현재 대화 중단 처리
- **상수**: `INTERRUPT_PRIORITY_THRESHOLD = 4`
- **의존**: UrgencyLevelDetector

### 195. [대안 제안자 실체화 — AlternativeSuggester]
- **파일**: `dialogue/AlternativeSuggester.java`
- **작업**: `suggest(String failedIntent, String reason)` — 실패 원인별 대안 목록 반환
- **상수**: `MAX_SUGGESTIONS = 3`
- **의존**: 없음

### 196. [대안 제안 엔진 실체화 — AlternativeSuggestionEngine]
- **파일**: `dialogue/AlternativeSuggestionEngine.java`
- **작업**: `generateSuggestions(String intent, String context, List<String> availableActions)` — 가능한 행동 중 유사 대안 추출
- **상수**: `SUGGESTION_SIMILARITY_MIN = 0.3`
- **의존**: AlternativeSuggester

### 197. [상황별 대화 생성 실체화 — SituationalDialogue]
- **파일**: `dialogue/SituationalDialogue.java`
- **작업**: `selectDialogueCode(String situation, String emotion, String personality)` — 상황+감정+개성 조합 대화 코드
- **상수**: 없음 (status code 사용)
- **의존**: PersonalityDialogueStyle

### 198. [정밀 답변 생성 실체화 — PreciseAnswerGenerator]
- **파일**: `dialogue/PreciseAnswerGenerator.java`
- **작업**: `answer(String questionType, String context, Map<String, String> data)` — 좌표/아이템/상태 등 데이터 기반 정밀 답변
- **상수**: 없음
- **의존**: CompanionLocator

### 199. [응답 길이 조절 실체화 — ResponseLengthAdapter]
- **파일**: `dialogue/ResponseLengthAdapter.java`
- **작업**: `adapt(String response, String situation, String personality)` — 개성별 기본 길이 + 상황 보정
- **상수**: `BRAVE_LENGTH_BONUS = 10`, `SHY_LENGTH_PENALTY = -20`
- **의존**: PersonalityDialogueStyle

### 200. [다이나믹 응답 생성 — DynamicResponseGenerationAdapter]
- **파일**: `dialogue/DynamicResponseGenerationAdapter.java`
- **작업**: `generate(String intent, String context, String emotion, String personality)` — 전체 문맥 통합 동적 응답
- **상수**: 없음
- **의존**: ResponseLengthAdapter, EmotionToneMapper

### 201. [LLM 클라이언트 생성 — LlmClientFactory]
- **파일**: `dialogue/LlmClientFactory.java`
- **작업**: `createClient(String model, double temperature, int maxTokens)` — 파라미터 검증 후 클라이언트 인스턴스 생성
- **상수**: `DEFAULT_MAX_TOKENS = 256`, `DEFAULT_MODEL = "gpt-4o-mini"`
- **의존**: OpenAiRuntimeConfig

### 202. [LLM 진단 실체화 — LlmRuntimeDiagnostics]
- **파일**: `dialogue/LlmRuntimeDiagnostics.java`
- **작업**: `recordCall(long latencyMs, boolean success, int tokenCount)` — 호출 기록 + 이상 감지
- **상수**: `ANOMALY_LATENCY_MS = 10000`, `ANOMALY_WINDOW = 10`
- **의존**: 없음

### 203. [OpenAI 설정 실체화 — OpenAiRuntimeConfig]
- **파일**: `dialogue/OpenAiRuntimeConfig.java`
- **작업**: `loadConfig()` — 환경변수/프로퍼티에서 설정 로드, 기본값 폴백
- **상수**: `DEFAULT_TEMPERATURE = 0.7`, `DEFAULT_TOP_P = 1.0`
- **의존**: 없음

### 204. [프롬프트 자산 로더 실체화 — PromptAssetLoader]
- **파일**: `dialogue/PromptAssetLoader.java`
- **작업**: `loadPrompt(String promptName)` — 리소스에서 프롬프트 파일 로드, 캐싱
- **상수**: `PROMPT_CACHE_SIZE = 20`
- **의존**: 없음

### 205. [한국어 의도 분류 정밀화 — KoreanIntentHeuristics]
- **파일**: `dialogue/KoreanIntentHeuristics.java`
- **작업**: `classifyWithContext(String input, String context)` — 문맥 기반 의도 분류 정밀도 향상
- **상수**: `CONTEXT_BONUS = 0.2`
- **의존**: ConversationContextResolver

### 206. [규칙 기반 해석기 실체화 — RuleBasedDialogueInterpreter]
- **파일**: `dialogue/RuleBasedDialogueInterpreter.java`
- **작업**: `interpret(String input)` — 패턴 매칭 규칙 실행, 최고 점수 의도 반환
- **상수**: `MIN_MATCH_SCORE = 0.3`
- **의존**: KoreanIntentHeuristics

### 207. [슬롯 추출기 확장 — SlotExtractor]
- **파일**: `dialogue/SlotExtractor.java`
- **작업**: `extractAll(String input)` — 아이템/수량/좌표/방향/시간 슬롯 일괄 추출
- **상수**: 없음
- **의존**: DirectionExpressionParser, TimeExpressionParser

### 208. [대화 쿨다운 관리 실체화 — DialogueCooldownManager]
- **파일**: `dialogue/DialogueCooldownManager.java`
- **작업**: `isOnCooldown(String eventType, long currentTick)` — 이벤트별 쿨다운 잔여 시간 확인
- **상수**: 없음
- **의존**: 없음

### 209. [대화 타이밍 컨트롤러 — DialogueTimingController]
- **파일**: `dialogue/DialogueTimingController.java`
- **작업**: `getNextSpeechTick(long currentTick, String eventType)` — 다음 발화 가능 틱 계산
- **상수**: `MIN_SPEECH_GAP_TICKS = 10`
- **의존**: DialogueCooldownManager

### 210. [문장 유형별 처리 — SentenceType]
- **파일**: `dialogue/SentenceType.java`
- **작업**: enum 값별 `getProcessingHint()` — 명령/질문/감탄/서술 처리 힌트 반환
- **상수**: 없음
- **의존**: 없음

### 211. [반복 요청 처리 로직 — RepeatRequestDetector]
- **파일**: `dialogue/RepeatRequestDetector.java`
- **작업**: `handleRepeat(String input, int repeatCount)` — 2회 반복=즉시실행, 3회+=짜증 감정
- **상수**: `IMMEDIATE_EXEC_REPEATS = 2`, `ANNOYANCE_REPEATS = 3`
- **의존**: EmotionController

### 212. [비판 대응 로직 — CriticismDetector]
- **파일**: `dialogue/CriticismDetector.java`
- **작업**: `generateCriticismResponse(int level, double trust)` — 비판 강도+신뢰도 기반 대응 코드
- **상수**: 없음 (status code 사용)
- **의존**: RelationshipDialogue

### 213. [관계 대화 실체화 — RelationshipDialogue]
- **파일**: `dialogue/RelationshipDialogue.java`
- **작업**: `generateDialogue(double trust, double familiarity, String topic)` — 관계 수준별 말투+내용 차별화
- **상수**: 없음 (status code 사용)
- **의존**: RelationshipState

### 214. [첫 만남 대사 실체화 — FirstContactLineGenerator]
- **파일**: `dialogue/FirstContactLineGenerator.java`
- **작업**: `generate(String personality, String biome, String timeOfDay)` — 3축 조합 첫 대사 코드 선택
- **상수**: 없음 (status code 사용)
- **의존**: PersonalityDialogueStyle

### 215. [감정 톤 매핑 실체화 — EmotionToneMapper]
- **파일**: `dialogue/EmotionToneMapper.java`
- **작업**: `mapTone(String emotion)` — 감정→톤 매핑 (HAPPY→밝음, SAD→조용, ANGRY→거침)
- **상수**: 없음 (status code 사용)
- **의존**: EmotionState

### 216. [유머 주입 실체화 — HumorInjector]
- **파일**: `dialogue/HumorInjector.java`
- **작업**: `inject(String response, String personality, double trust)` — 개성+신뢰도 기반 유머 삽입 판단
- **상수**: `HUMOR_MIN_TRUST = 0.5`
- **의존**: PersonalityDialogueStyle

### 217. [감정 키워드 감지 실체화 — EmotionKeywordDetector]
- **파일**: `dialogue/EmotionKeywordDetector.java`
- **작업**: `detect(String input)` — 입력에서 감정 키워드 추출, 감정 상태 코드 반환
- **상수**: `MIN_KEYWORD_MATCH = 1`
- **의존**: 없음

### 218. [작별 문맥 감지 실체화 — FarewellContextDetector]
- **파일**: `dialogue/FarewellContextDetector.java`
- **작업**: `detect(String input, boolean isDisconnecting)` — 작별 인사 + 상황 종합 판단
- **상수**: 없음
- **의존**: PlayerConversationHistory

### 219. [인사 문맥 분류 실체화 — GreetingContextClassifier]
- **파일**: `dialogue/GreetingContextClassifier.java`
- **작업**: `classify(String input, long absenceTicks)` — 부재 기간별 인사 분류
- **상수**: 없음
- **의존**: LastInteractionTracker

### 220. [대화 히스토리 관리 — PlayerConversationHistory]
- **파일**: `dialogue/PlayerConversationHistory.java`
- **작업**: `addEntry(String input, String response, long tick)`, `getRecent(int count)` — 히스토리 FIFO 관리
- **상수**: `MAX_HISTORY_SIZE = 100`
- **의존**: 없음

### 221. [부정문 처리 실체화 — NegationParser]
- **파일**: `dialogue/NegationParser.java`
- **작업**: `processNegation(String input, String detectedIntent)` — 부정 감지 시 의도 반전/취소
- **상수**: 없음
- **의존**: IntentResolver

### 222. [배제 표현 처리 — ExclusionParser]
- **파일**: `dialogue/ExclusionParser.java`
- **작업**: `processExclusion(String input)` — "~빼고", "~말고", "~제외" 패턴에서 제외 대상 추출
- **상수**: 없음
- **의존**: SlotExtractor

### 223. [대명사 해석 실체화 — ContextReferenceParser]
- **파일**: `dialogue/ContextReferenceParser.java`
- **작업**: `resolve(String input, List<String> recentEntities)` — "그거"→최근 언급 아이템, "거기"→최근 언급 위치
- **상수**: `MAX_REFERENCE_HISTORY = 5`
- **의존**: PlayerConversationHistory

### 224. [응답 메타데이터 빌더 — ResponseMetadataBuilder]
- **파일**: `dialogue/ResponseMetadataBuilder.java`
- **작업**: `build(String intent, double confidence, String emotion, long latencyMs)` — 응답 메타데이터 객체 생성
- **상수**: 없음
- **의존**: 없음

### 225. [동시 대화 라우터 — ConcurrentDialogueRouter]
- **파일**: `dialogue/ConcurrentDialogueRouter.java`
- **작업**: `route(String playerId, String input)` — 플레이어별 독립 대화 세션 관리
- **상수**: `MAX_SESSIONS = 8`
- **의존**: DialogueChatRouter

### 226. [행동 클러스터 바인딩 — ActionClusterBinding]
- **파일**: `dialogue/ActionClusterBinding.java`
- **작업**: `bind(String intent, List<String> actionCodes)` — 의도를 실행 가능한 행동 코드 목록에 바인딩
- **상수**: 없음
- **의존**: 없음

### 227. [한국어 텍스트 정규화 — KoreanTextNormalizer]
- **파일**: `dialogue/KoreanTextNormalizer.java`
- **작업**: `normalize(String input)` — 조사 분리, 띄어쓰기 정규화, 반복 문자 축소
- **상수**: `MAX_CHAR_REPEAT = 3`
- **의존**: 없음

### 228. [대화 문맥 객체 — DialogueContext]
- **파일**: `dialogue/DialogueContext.java`
- **작업**: `update(String topic, String emotion, String lastAction, long tick)` — 문맥 객체 갱신
- **상수**: `CONTEXT_EXPIRE_TICKS = 1200`
- **의존**: 없음

### 229. [위험 경고 레벨 실체화 — DangerAlertLevel]
- **파일**: `dialogue/DangerAlertLevel.java`
- **작업**: `getAlertResponse(int level)` — 경고 레벨별 대화 코드 반환
- **상수**: 없음 (status code 사용)
- **의존**: 없음

### 230. [대화 런타임 통합 — CompanionInteractionRuntime]
- **파일**: `dialogue/CompanionInteractionRuntime.java`
- **작업**: `processPlayerInput(String playerId, String input, long tick)` — 전체 대화 런타임 오케스트레이션
- **상수**: 없음
- **의존**: NluPipeline, IntentDrivenDialogueSystem, DialogueManager

---

## F. 음성 스텁 실체화 (231-260)

### 231. [음성 재생 어댑터 — VoicePlaybackAdapter]
- **파일**: `voice/VoicePlaybackAdapter.java`
- **작업**: `playVoice(byte[] audioData, double volume, double pitch)` — 오디오 바이트 재생, 볼륨/피치 조절
- **상수**: `DEFAULT_VOLUME = 0.8`, `DEFAULT_PITCH = 1.0`
- **의존**: VoiceRuntimeConfig

### 232. [서버 음성 재생 — ServerVoicePlaybackAdapter]
- **파일**: `voice/ServerVoicePlaybackAdapter.java`
- **작업**: `broadcastVoice(byte[] audioData, double range)` — 서버측 범위 내 플레이어에게 음성 전송
- **상수**: `DEFAULT_VOICE_RANGE = 16.0`
- **의존**: VoicePlaybackAdapter

### 233. [음성 감정 톤 매핑 — VoiceEmotionTone]
- **파일**: `voice/VoiceEmotionTone.java`
- **작업**: `getToneParams(String emotion)` — 감정별 피치/속도/볼륨 파라미터 반환
- **상수**: `HAPPY_PITCH = 1.2`, `SAD_PITCH = 0.8`, `ANGRY_SPEED = 1.3`
- **의존**: EmotionState

### 234. [음성 감정 변형 — VoiceEmotionVariant]
- **파일**: `voice/VoiceEmotionVariant.java`
- **작업**: `applyVariant(byte[] audioData, String emotion)` — 오디오에 감정 변형 적용
- **상수**: 없음
- **의존**: VoiceEmotionTone

### 235. [감정 음성 어댑터 — EmotionVoiceAdapter]
- **파일**: `voice/EmotionVoiceAdapter.java`
- **작업**: `adaptVoice(String text, String emotion, String personality)` — 텍스트+감정+개성 종합 음성 파라미터 결정
- **상수**: 없음
- **의존**: VoiceEmotionTone, PersonalityDialogueStyle

### 236. [STT 후처리 실체화 — SttPostProcessor]
- **파일**: `voice/SttPostProcessor.java`
- **작업**: `process(String rawTranscript)` — STT 결과 정제 (노이즈 제거, 오탈자 보정)
- **상수**: `MIN_CONFIDENCE_WORD = 0.5`
- **의존**: VoiceTranscriptSanitizer

### 237. [음성 전사 후처리 — VoiceTranscriptPostProcessor]
- **파일**: `voice/VoiceTranscriptPostProcessor.java`
- **작업**: `postProcess(String transcript)` — 구두점 추가, 숫자 정규화, 명령어 패턴 감지
- **상수**: 없음
- **의존**: SttPostProcessor

### 238. [STT 실패 핸들러 — SttFailureHandler]
- **파일**: `voice/SttFailureHandler.java`
- **작업**: `handleFailure(String errorType, int retryCount)` — 실패 유형별 대처 (재시도/대체/알림)
- **상수**: `MAX_RETRIES = 3`
- **의존**: SttRetryHandler

### 239. [STT 재시도 핸들러 — SttRetryHandler]
- **파일**: `voice/SttRetryHandler.java`
- **작업**: `retry(byte[] audioData, int attempt)` — 지수 백오프 재시도
- **상수**: `BASE_RETRY_DELAY_MS = 1000`, `RETRY_MULTIPLIER = 2.0`
- **의존**: SttRetryPolicy

### 240. [STT 재시도 정책 — SttRetryPolicy]
- **파일**: `voice/SttRetryPolicy.java`
- **작업**: `shouldRetry(int attempt, String errorType)` — 재시도 가능 여부 판단
- **상수**: `RETRYABLE_ERRORS = {"TIMEOUT", "NETWORK"}`
- **의존**: 없음

### 241. [NoOp 음성 시스템 — NoOpVoiceSystem]
- **파일**: `voice/NoOpVoiceSystem.java`
- **작업**: `initialize()`, `speak(String text)`, `listen()` — API 미설정 시 무동작 구현
- **상수**: 없음
- **의존**: 없음

### 242. [음성 우선순위 큐 실체화 — VoicePriorityQueue]
- **파일**: `voice/VoicePriorityQueue.java`
- **작업**: `enqueue(String text, int priority)`, `dequeue()` — 우선순위 기반 음성 큐 관리
- **상수**: `MAX_QUEUE_SIZE = 10`
- **의존**: 없음

### 243. [음성 쿨다운 관리 — VoiceCooldownManager]
- **파일**: `voice/VoiceCooldownManager.java`
- **작업**: `isOnCooldown(String eventType, long currentTick)`, `setCooldown(String eventType, long ticks)` — 이벤트별 쿨다운
- **상수**: `DEFAULT_COOLDOWN_TICKS = 60`
- **의존**: 없음

### 244. [음성 설정 로드 — VoiceRuntimeConfig]
- **파일**: `voice/VoiceRuntimeConfig.java`
- **작업**: `loadConfig()` — 환경변수/프로퍼티에서 음성 설정 로드
- **상수**: `DEFAULT_STT_MODEL = "gpt-4o-transcribe"`, `DEFAULT_TTS_MODEL = "gpt-4o-mini-tts"`
- **의존**: 없음

### 245. [음성 노이즈 필터 — VoiceNoiseFilter]
- **파일**: `voice/VoiceNoiseFilter.java`
- **작업**: `filter(byte[] audioData, double noiseThreshold)` — 노이즈 임계값 이하 오디오 무시
- **상수**: `DEFAULT_NOISE_THRESHOLD = 0.05`
- **의존**: MicrophoneSensitivityGate

### 246. [마이크 감도 게이트 — MicrophoneSensitivityGate]
- **파일**: `voice/MicrophoneSensitivityGate.java`
- **작업**: `shouldCapture(double audioLevel, double sensitivity)` — 감도 기반 캡처 여부
- **상수**: `DEFAULT_SENSITIVITY = 0.5`
- **의존**: 없음

### 247. [음성 입력 객체 — SpeechInput]
- **파일**: `voice/SpeechInput.java`
- **작업**: `create(byte[] audioData, long timestamp, double confidence)` — 음성 입력 데이터 객체 생성
- **상수**: 없음
- **의존**: 없음

### 248. [스트리밍 음성 핸들 — StreamingSpeechHandle]
- **파일**: `voice/StreamingSpeechHandle.java`
- **작업**: `startStream()`, `appendChunk(byte[] chunk)`, `endStream()` — 스트리밍 TTS 처리
- **상수**: `CHUNK_SIZE_BYTES = 4096`
- **의존**: VoicePlaybackAdapter

### 249. [TTS 속도 조절 — TtsSpeedAdjuster]
- **파일**: `voice/TtsSpeedAdjuster.java`
- **작업**: `adjustSpeed(String emotion, boolean isUrgent)` — 감정+긴급도 기반 TTS 속도
- **상수**: `URGENT_SPEED = 1.4`, `CALM_SPEED = 0.9`
- **의존**: VoiceEmotionTone

### 250. [TTS 우선순위 컨텍스트 — TtsPriorityContext]
- **파일**: `voice/TtsPriorityContext.java`
- **작업**: `calculatePriority(String eventType, boolean inCombat)` — 이벤트+상황 기반 TTS 우선순위
- **상수**: `COMBAT_PRIORITY_BOOST = 3`
- **의존**: 없음

### 251. [전투 음성 트리거 — CombatVoiceTrigger]
- **파일**: `voice/CombatVoiceTrigger.java`
- **작업**: `trigger(String combatEvent, String emotion)` — 전투 이벤트별 음성 트리거
- **상수**: `COMBAT_VOICE_COOLDOWN_TICKS = 60`
- **의존**: VoicePriorityQueue, VoiceCooldownManager

### 252. [위험 음성 트리거 — DangerVoiceTrigger]
- **파일**: `voice/DangerVoiceTrigger.java`
- **작업**: `trigger(String dangerType, int dangerLevel)` — 위험 등급별 경고 음성
- **상수**: `DANGER_VOICE_COOLDOWN_TICKS = 100`
- **의존**: VoicePriorityQueue

### 253. [발견 음성 트리거 — DiscoveryVoiceTrigger]
- **파일**: `voice/DiscoveryVoiceTrigger.java`
- **작업**: `trigger(String discoveryType, double rarity)` — 발견 희귀도별 음성 트리거
- **상수**: `DISCOVERY_VOICE_COOLDOWN_TICKS = 200`
- **의존**: VoicePriorityQueue

### 254. [발견 음성 데이터 — DiscoveryVoice]
- **파일**: `voice/DiscoveryVoice.java`
- **작업**: `getVoiceCode(String discoveryType)` — 발견 유형별 음성 코드 매핑
- **상수**: 없음 (status code 사용)
- **의존**: 없음

### 255. [인사 음성 선택 — VoiceGreetingSelector]
- **파일**: `voice/VoiceGreetingSelector.java`
- **작업**: `selectGreeting(String timeOfDay, double trust, long absenceTicks)` — 시간+관계+부재기간 기반 인사 음성 코드
- **상수**: `MORNING_START_TICK = 0`, `EVENING_START_TICK = 12000`
- **의존**: 없음

### 256. [일반 음성 제한 — NormalVoiceLimiter]
- **파일**: `voice/NormalVoiceLimiter.java`
- **작업**: `shouldSpeak(long ticksSinceLastSpeech, String situation)` — 과도한 음성 출력 방지
- **상수**: `MIN_NORMAL_SPEECH_INTERVAL_TICKS = 200`
- **의존**: VoiceCooldownManager

### 257. [대기 중얼거림 — IdleMumbleController]
- **파일**: `voice/IdleMumbleController.java`
- **작업**: `shouldMumble(long idleTicks, String emotion)` — 대기 시간+감정 기반 중얼거림 판단
- **상수**: `MUMBLE_MIN_IDLE_TICKS = 2400`, `MUMBLE_CHANCE = 0.1`
- **의존**: NormalVoiceLimiter

### 258. [말하기 애니메이션 — SpeakingAnimation]
- **파일**: `voice/SpeakingAnimation.java`
- **작업**: `startAnimation(int durationTicks)`, `stopAnimation()` — 음성 출력 시 입 움직임 애니메이션 제어
- **상수**: `ANIMATION_TICK_RATE = 4`
- **의존**: 없음

### 259. [음성 캐시 실체화 — VoiceCache]
- **파일**: `voice/VoiceCache.java`
- **작업**: `get(String textHash)`, `put(String textHash, byte[] audioData)` — 동일 텍스트 재생성 방지 LRU 캐시
- **상수**: `MAX_CACHE_SIZE = 50`, `CACHE_EXPIRE_MS = 300000`
- **의존**: 없음

### 260. [음성 전사 세정 — VoiceTranscriptSanitizer]
- **파일**: `voice/VoiceTranscriptSanitizer.java`
- **작업**: `sanitize(String transcript)` — 전사 결과 세정 (빈 문자열/과도한 공백/특수문자 제거)
- **상수**: `MAX_WHITESPACE_RUN = 2`
- **의존**: 없음

---

## G. 감정+개성+관계 고도화 (261-300)

### 261. [감정 컨트롤러 틱 안정화 — EmotionController]
- **파일**: `ai/emotion/EmotionController.java`
- **작업**: `tickStabilize(long currentTick)` — 극단 감정 자연 감쇠, 중립으로 복귀
- **상수**: `EMOTION_DECAY_RATE = 0.005`, `NEUTRAL_PULL = 0.01`
- **의존**: EmotionStabilizer

### 262. [감정 안정화 실체화 — EmotionStabilizer]
- **파일**: `ai/emotion/EmotionStabilizer.java`
- **작업**: `stabilize(String currentEmotion, double intensity, long durationTicks)` — 장시간 동일 감정 시 강도 감소
- **상수**: `STABILIZE_START_TICKS = 600`, `INTENSITY_DECAY = 0.002`
- **의존**: 없음

### 263. [감정 파티클 스포너 확장 — EmotionParticleSpawner]
- **파일**: `ai/emotion/EmotionParticleSpawner.java`
- **작업**: `spawnParticles(String emotion, double intensity)` — 감정 강도별 파티클 양/크기 차등
- **상수**: `MAX_PARTICLES = 10`, `INTENSITY_PARTICLE_SCALE = 5.0`
- **의존**: EmotionState

### 264. [감정 속도 보정 확장 — EmotionSpeedModifier]
- **파일**: `ai/emotion/EmotionSpeedModifier.java`
- **작업**: `getSpeedMultiplier(String emotion, double intensity)` — 감정+강도 기반 이동속도 보정
- **상수**: `HAPPY_SPEED_BONUS = 0.1`, `SAD_SPEED_PENALTY = -0.15`, `FEAR_SPEED_BONUS = 0.2`
- **의존**: EmotionState

### 265. [감정 상태 이벤트 발행 — EmotionStatusEmitter]
- **파일**: `ai/emotion/EmotionStatusEmitter.java`
- **작업**: `emitStatusChange(String oldEmotion, String newEmotion, String cause)` — 감정 변화 이벤트 발행
- **상수**: `EMIT_COOLDOWN_TICKS = 100`
- **의존**: EmotionController

### 266. [작업 완료 감정 트리거 — TaskCompleteTrigger]
- **파일**: `ai/emotion/TaskCompleteTrigger.java`
- **작업**: `onTaskComplete(String taskType, boolean success, double difficulty)` — 성공=기쁨, 실패=슬픔, 난이도 비례 강도
- **상수**: `SUCCESS_JOY_BASE = 0.3`, `FAILURE_SADNESS_BASE = 0.2`
- **의존**: EmotionController

### 267. [작업 피로 감정 트리거 — WorkFatigueTrigger]
- **파일**: `ai/emotion/WorkFatigueTrigger.java`
- **작업**: `onFatigue(long workDurationTicks)` — 장시간 작업 시 지루함 트리거
- **상수**: `FATIGUE_THRESHOLD_TICKS = 6000`, `BOREDOM_INTENSITY = 0.4`
- **의존**: EmotionController

### 268. [대기 지루함 트리거 — IdleBoredTrigger]
- **파일**: `ai/emotion/IdleBoredTrigger.java`
- **작업**: `onIdle(long idleTicks)` — 장시간 대기 시 지루함 강도 증가
- **상수**: `IDLE_BOREDOM_START_TICKS = 1200`, `BOREDOM_GROWTH_RATE = 0.001`
- **의존**: EmotionController

### 269. [체력 감정 트리거 — HealthEmotionTrigger]
- **파일**: `ai/emotion/HealthEmotionTrigger.java`
- **작업**: `onHealthChange(double healthRatio, double previousRatio)` — HP 급감=공포, HP 회복=안도
- **상수**: `FEAR_HP_THRESHOLD = 0.2`, `RELIEF_RECOVERY = 0.3`
- **의존**: EmotionController

### 270. [적 감지 감정 트리거 — HostileDetectionTrigger]
- **파일**: `ai/emotion/HostileDetectionTrigger.java`
- **작업**: `onHostileDetected(int hostileCount, double closestDistance)` — 다수 적/근접 적 감지 시 공포/경계
- **상수**: `FEAR_ENEMY_COUNT = 5`, `FEAR_CLOSE_DISTANCE = 5.0`
- **의존**: EmotionController

### 271. [감정 NBT 직렬화 확장 — EmotionNbtSerializer]
- **파일**: `ai/emotion/EmotionNbtSerializer.java`
- **작업**: `serialize(String emotion, double intensity, long lastChangeTick)` — 감정 상태 NBT 저장
- **상수**: `NBT_KEY_EMOTION = "emotion"`, `NBT_KEY_INTENSITY = "intensity"`
- **의존**: 없음

### 272. [개성 대화 스타일 실체화 — PersonalityDialogueStyle]
- **파일**: `ai/personality/PersonalityDialogueStyle.java`
- **작업**: `getStyle(String personalityType)` — 개성별 대화 톤/길이/어미 스타일 반환
- **상수**: `BRAVE_TONE = "assertive"`, `CAUTIOUS_TONE = "careful"`
- **의존**: PersonalityType

### 273. [개성 전투 편향 실체화 — PersonalityCombatBias]
- **파일**: `ai/personality/PersonalityCombatBias.java`
- **작업**: `getCombatBias(String personalityType)` — 개성별 공격성/방어성/회피성 수치
- **상수**: `BRAVE_AGGRESSION = 0.8`, `CAUTIOUS_AGGRESSION = 0.3`
- **의존**: PersonalityType

### 274. [개성 위험 임계값 실체화 — PersonalityRiskThreshold]
- **파일**: `ai/personality/PersonalityRiskThreshold.java`
- **작업**: `getRiskThreshold(String personalityType)` — 개성별 위험 감수 수준
- **상수**: `BRAVE_RISK = 0.8`, `CAUTIOUS_RISK = 0.3`, `BALANCED_RISK = 0.5`
- **의존**: PersonalityType

### 275. [개성 진화 실체화 — PersonalityEvolution]
- **파일**: `ai/personality/PersonalityEvolution.java`
- **작업**: `evolve(String currentType, double combatExp, double socialExp, long totalTicks)` — 경험 기반 개성 수치 미세 변화
- **상수**: `EVOLUTION_RATE = 0.001`, `MIN_TICKS_FOR_EVOLUTION = 72000`
- **의존**: PersonalityData

### 276. [개성 데이터 관리 — PersonalityData]
- **파일**: `ai/personality/PersonalityData.java`
- **작업**: `update(String axis, double delta)` — 개성 축별 수치 업데이트, 범위 클램핑
- **상수**: 없음
- **의존**: 없음

### 277. [개성 갈등 해소 — PersonalityConflict]
- **파일**: `ai/personality/PersonalityConflict.java`
- **작업**: `resolveConflict(String playerCommand, String personalityPreference)` — 명령과 개성 충돌 시 해소 전략
- **상수**: `OBEY_THRESHOLD = 0.7`
- **의존**: PersonalityData, RelationshipState

### 278. [개성 자기소개 — PersonalityIntroduction]
- **파일**: `ai/personality/PersonalityIntroduction.java`
- **작업**: `generateIntroCode(String personalityType, double trust)` — 개성+신뢰도 기반 자기소개 코드
- **상수**: 없음 (status code 사용)
- **의존**: PersonalityDialogueStyle

### 279. [개성 대기 행동 — PersonalityIdleBehavior]
- **파일**: `ai/personality/PersonalityIdleBehavior.java`
- **작업**: `selectIdleBehavior(String personalityType, String biome)` — 개성별 대기 행동 (탐색/건축/관찰 등)
- **상수**: `IDLE_BEHAVIOR_COOLDOWN_TICKS = 600`
- **의존**: PersonalityType

### 280. [개성 상태 이벤트 — PersonalityStatusEmitter]
- **파일**: `ai/personality/PersonalityStatusEmitter.java`
- **작업**: `emitPersonalityStatus(String type, double dominantTrait)` — 개성 상태 주기적 보고
- **상수**: `STATUS_INTERVAL_TICKS = 12000`
- **의존**: PersonalityData

### 281. [개성 문맥 제공자 — PersonalityContextProvider]
- **파일**: `ai/personality/PersonalityContextProvider.java`
- **작업**: `provideContext(String personalityType)` — LLM 프롬프트용 개성 문맥 문자열 생성
- **상수**: `CONTEXT_MAX_CHARS = 200`
- **의존**: PersonalityData, PersonalityDialogueStyle

### 282. [개성 관계 보정 — PersonalityRelationshipModifier]
- **파일**: `ai/personality/PersonalityRelationshipModifier.java`
- **작업**: `modifyRelationshipGain(String personalityType, double baseGain)` — 개성별 관계 점수 획득 보정
- **상수**: `SOCIAL_BONUS = 1.3`, `SHY_PENALTY = 0.7`
- **의존**: PersonalityType

### 283. [관계 상태 관리 — RelationshipState]
- **파일**: `relationship/RelationshipState.java`
- **작업**: `updateScores(double trustDelta, double familiarityDelta, double cooperationDelta)` — 3축 점수 업데이트 + 클램핑
- **상수**: 없음
- **의존**: 없음

### 284. [관계 감쇠 컨트롤러 — RelationshipDecayController]
- **파일**: `relationship/RelationshipDecayController.java`
- **작업**: `applyDecay(long ticksSinceLastInteraction, double currentTrust)` — 비상호작용 시 관계 자연 감쇠
- **상수**: `DECAY_START_TICKS = 24000`, `DECAY_RATE = 0.0005`
- **의존**: RelationshipState

### 285. [관계 마일스톤 트래커 — RelationshipMilestoneTracker]
- **파일**: `relationship/RelationshipMilestoneTracker.java`
- **작업**: `checkMilestone(double trust, double familiarity)` — 마일스톤 도달 시 이벤트 트리거
- **상수**: `MILESTONES = {0.25, 0.50, 0.75, 1.0}`
- **의존**: RelationshipState

### 286. [관계 이벤트 로거 — RelationshipEventLogger]
- **파일**: `relationship/RelationshipEventLogger.java`
- **작업**: `logEvent(String eventType, double scoreBefore, double scoreAfter, long tick)` — 관계 변화 이벤트 기록
- **상수**: 없음
- **의존**: 없음

### 287. [선물 기록 관리 — GiftMemory]
- **파일**: `relationship/GiftMemory.java`
- **작업**: `recordGift(String itemName, int count, long tick)`, `getFavoriteGift()` — 선물 기록 + 선호 아이템 추적
- **상수**: `GIFT_TRUST_BONUS = 0.05`
- **의존**: RelationshipState

### 288. [플레이어 선호도 트래커 — PlayerPreferenceTracker]
- **파일**: `relationship/PlayerPreferenceTracker.java`
- **작업**: `trackPreference(String category, String value)` — 플레이어 행동 패턴에서 선호도 추출
- **상수**: `PREFERENCE_HISTORY_SIZE = 50`
- **의존**: 없음

### 289. [플레이어 활동 트래커 — PlayerActivityTracker]
- **파일**: `relationship/PlayerActivityTracker.java`
- **작업**: `trackActivity(String activityType, long durationTicks)` — 활동별 시간 기록
- **상수**: `ACTIVITY_HISTORY_SIZE = 100`
- **의존**: 없음

### 290. [플레이어 불만 트래커 — PlayerDislikeTracker]
- **파일**: `relationship/PlayerDislikeTracker.java`
- **작업**: `trackDislike(String action, int count)` — 불만 행동 기록, 반복 시 회피 학습
- **상수**: `DISLIKE_THRESHOLD = 3`, `TRUST_PENALTY = -0.02`
- **의존**: RelationshipState

### 291. [마지막 상호작용 트래커 — LastInteractionTracker]
- **파일**: `relationship/LastInteractionTracker.java`
- **작업**: `recordInteraction(String playerId, long tick)`, `getTicksSinceLastInteraction(String playerId, long currentTick)` — 마지막 상호작용 시점 추적
- **상수**: 없음
- **의존**: 없음

### 292. [별명 생성기 실체화 — NicknameGenerator]
- **파일**: `relationship/NicknameGenerator.java`
- **작업**: `generate(String playerName, double trust, String personality)` — 신뢰도+개성 기반 별명 코드 선택
- **상수**: `NICKNAME_TRUST_THRESHOLD = 0.6`
- **의존**: PersonalityDialogueStyle

### 293. [멀티플레이어 관계 관리 — MultiPlayerRelationshipManager]
- **파일**: `relationship/MultiPlayerRelationshipManager.java`
- **작업**: `getRelationship(String playerId)`, `updateRelationship(String playerId, double delta)` — 플레이어별 독립 관계 관리
- **상수**: `MAX_TRACKED_PLAYERS = 20`
- **의존**: RelationshipState

### 294. [플레이어 이름 레지스트리 — PlayerNameRegistry]
- **파일**: `relationship/PlayerNameRegistry.java`
- **작업**: `register(String playerId, String displayName)`, `getName(String playerId)` — UUID-이름 매핑
- **상수**: `MAX_REGISTRY_SIZE = 100`
- **의존**: 없음

### 295. [감정-관계 연동 — EmotionController]
- **파일**: `ai/emotion/EmotionController.java`
- **작업**: `applyRelationshipModifier(double trust, String currentEmotion)` — 높은 신뢰=긍정 감정 유지, 낮은 신뢰=부정 감정 증폭
- **상수**: `HIGH_TRUST_POSITIVE_BONUS = 0.1`, `LOW_TRUST_NEGATIVE_BONUS = 0.15`
- **의존**: RelationshipState

### 296. [개성-감정 상호작용 — EmotionController]
- **파일**: `ai/emotion/EmotionController.java`
- **작업**: `applyPersonalityModifier(String personalityType, String emotion)` — 용감한 개성=공포 감소, 신중한 개성=공포 증가
- **상수**: `BRAVE_FEAR_REDUCTION = 0.3`, `CAUTIOUS_FEAR_INCREASE = 0.2`
- **의존**: PersonalityCombatBias

### 297. [관계-대화 톤 연동 — RelationshipDialogue]
- **파일**: `dialogue/RelationshipDialogue.java`
- **작업**: `getToneByRelationship(double trust, double familiarity)` — 관계 수준별 대화 톤 코드
- **상수**: 없음 (status code 사용)
- **의존**: RelationshipState

### 298. [감정-음성 톤 연동 — EmotionVoiceAdapter]
- **파일**: `voice/EmotionVoiceAdapter.java`
- **작업**: `getVoiceParams(String emotion, double intensity)` — 감정+강도 기반 피치/속도/볼륨 미세 조절
- **상수**: `INTENSITY_PITCH_SCALE = 0.2`, `INTENSITY_SPEED_SCALE = 0.15`
- **의존**: EmotionState, VoiceEmotionTone

### 299. [개성-전투 스타일 연동 — CombatAIIntegrator]
- **파일**: `combat/strategy/CombatAIIntegrator.java`
- **작업**: `applyPersonalityToCombat(String personalityType, String currentStrategy)` — 개성 기반 전투 전략 보정
- **상수**: 없음
- **의존**: PersonalityCombatBias, AdaptiveCombatStyle

### 300. [전체 시스템 감정-개성-관계 통합 — CombatAIIntegrator]
- **파일**: `combat/strategy/CombatAIIntegrator.java`
- **작업**: `integrateEmotionPersonalityRelationship(String emotion, String personality, double trust)` — 감정+개성+관계 3축 통합 행동 결정
- **상수**: `EMOTION_WEIGHT = 0.4`, `PERSONALITY_WEIGHT = 0.35`, `RELATIONSHIP_WEIGHT = 0.25`
- **의존**: EmotionController, PersonalityData, RelationshipState
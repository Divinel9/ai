# CODEX1 메가 지시서 V2 (001-300)

## 절대 규칙
1. 질문하지 마라. 판단이 안 되면 가장 안전한 방향으로 구현하라.
2. RegistryLexicon에 키워드 추가 금지. coordination/RULE_REGISTRY_LEXICON.md 참고.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox 제한). 컴파일 에러 방지에 집중: import 확인, 타입 일치, 존재하는 메서드만 호출. float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: combat/*, dialogue/*, voice/*, relationship/*, ai/emotion/*, ai/personality/*, ai/IdleBehaviorController
6. 하드코딩 금지 — static final 상수.
7. 멈추지 마라. 하나 끝나면 다음으로.
8. 에러 시 스스로 해결. 못 하면 TODO 주석 남기고 다음으로.

---

## 메가 체크리스트
- [x] A-001 ~ A-050: 전투 AI 마스터
- [x] B-051 ~ B-100: 대화 시스템 완전체
- [x] C-101 ~ C-140: 음성 고도화
- [x] D-141 ~ D-180: 관계 시스템 심화
- [x] E-181 ~ E-220: 감정 엔진 v2
- [x] F-221 ~ F-260: 전투 표현력
- [x] G-261 ~ G-300: NLU 문맥 이해 v2

---

## A. 전투 AI 마스터 (001-050)

### 001. [보스 패턴 감지 기초 — BossPatternRecognizer 클래스]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/BossPatternRecognizer.java`
- **추가**: `BossPatternRecognizer` 클래스 생성 — BossMobDetector에서 감지된 보스의 공격 패턴을 기록
- **상수**: `PATTERN_SAMPLE_SIZE = 10`, `PATTERN_RECORD_INTERVAL_TICKS = 5`
- **테스트**: `BossPatternRecognizerTest.testPatternRecording()`
- **의존**: 없음

### 002. [보스 공격 사이클 타이밍 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/BossPatternRecognizer.java`
- **추가**: `recordAttackTiming(long gameTick)` — 보스 공격 타이밍 간격 기록, `getAverageAttackInterval()` — 평균 공격 주기 반환
- **상수**: `MAX_TIMING_HISTORY = 20`
- **테스트**: `BossPatternRecognizerTest.testAttackTimingAverage()`
- **의존**: 001

### 003. [보스 안전 거리 계산]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/BossPatternRecognizer.java`
- **추가**: `calculateSafeDistance(String bossType)` — 보스 유형별 안전 거리 반환
- **상수**: `DEFAULT_BOSS_SAFE_DISTANCE = 8.0`, `WITHER_SAFE_DISTANCE = 12.0`, `ENDER_DRAGON_SAFE_DISTANCE = 15.0`
- **테스트**: `BossPatternRecognizerTest.testSafeDistanceByBossType()`
- **의존**: 001

### 004. [보스 취약 타이밍 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/BossPatternRecognizer.java`
- **추가**: `isVulnerableWindow(long currentTick)` — 보스 공격 직후 취약 시간대인지 판별
- **상수**: `VULNERABILITY_WINDOW_TICKS = 20`
- **테스트**: `BossPatternRecognizerTest.testVulnerabilityWindowDetection()`
- **의존**: 002

### 005. [보스전 전투 전략 선택기]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/BossPatternRecognizer.java`
- **추가**: `selectBossStrategy(String bossType)` — 보스 유형에 따라 HIT_AND_RUN / RANGE_KITE / TANK_AND_HEAL 전략 반환
- **상수**: `enum BossStrategy { HIT_AND_RUN, RANGE_KITE, TANK_AND_HEAL }`
- **테스트**: `BossPatternRecognizerTest.testStrategySelection()`
- **의존**: 003, 004

### 006. [그룹 전투 포메이션 매니저]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/GroupFormationManager.java`
- **추가**: `GroupFormationManager` 클래스 생성 — 컴패니언의 역할(TANK/SUPPORT/RANGED) 관리
- **상수**: `enum CombatRole { TANK, SUPPORT, RANGED }`, `FORMATION_UPDATE_INTERVAL = 10`
- **테스트**: `GroupFormationManagerTest.testRoleAssignment()`
- **의존**: 없음

### 007. [역할 기반 위치 계산]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/GroupFormationManager.java`
- **추가**: `calculateRolePosition(CombatRole role, Vec3d targetPos, Vec3d playerPos)` — 역할별 최적 위치 반환 (TANK=타겟 앞, SUPPORT=플레이어 옆, RANGED=타겟 뒤 원거리)
- **상수**: `TANK_OFFSET = 2.0`, `SUPPORT_OFFSET = 3.0`, `RANGED_OFFSET = 10.0`
- **테스트**: `GroupFormationManagerTest.testRolePositionCalculation()`
- **의존**: 006

### 008. [장비 기반 자동 역할 배정]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/GroupFormationManager.java`
- **추가**: `autoAssignRole(ItemStack mainHand, ItemStack offHand, ItemStack chestplate)` — 장비 분석으로 최적 역할 자동 선택
- **상수**: `HEAVY_ARMOR_THRESHOLD = 5.0F`
- **테스트**: `GroupFormationManagerTest.testAutoRoleFromEquipment()`
- **의존**: 006

### 009. [포메이션 전환 트리거]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/GroupFormationManager.java`
- **추가**: `shouldSwitchFormation(float companionHealthPct, int enemyCount)` — 상황 변화 시 포메이션 전환 필요 여부 판단
- **상수**: `DEFENSIVE_FORMATION_HEALTH_THRESHOLD = 0.4F`, `SCATTER_ENEMY_COUNT = 5`
- **테스트**: `GroupFormationManagerTest.testFormationSwitchTrigger()`
- **의존**: 007

### 010. [적 유형 기반 무기 선택 AI]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/WeaponSelector.java`
- **추가**: `selectWeaponForEnemy(String enemyType, List<ItemStack> availableWeapons)` — 적 유형별 최적 무기 선택 (언데드→도끼, 거미→검, 원거리→활)
- **상수**: `UNDEAD_WEAPON_PREFERENCE = "axe"`, `SPIDER_WEAPON_PREFERENCE = "sword"`, `RANGED_WEAPON_PREFERENCE = "bow"`
- **테스트**: `WeaponSelectorTest.testEnemyTypeWeaponSelection()`
- **의존**: 없음

### 011. [무기 교체 쿨다운 관리]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/WeaponSelector.java`
- **추가**: `canSwitchWeapon(long lastSwitchTick, long currentTick)` — 무기 교체 쿨다운 확인
- **상수**: `WEAPON_SWITCH_COOLDOWN_TICKS = 20`
- **테스트**: `WeaponSelectorTest.testWeaponSwitchCooldown()`
- **의존**: 010

### 012. [무기 내구도 기반 교체 판단]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/WeaponSelector.java`
- **추가**: `shouldSwitchDueToLowDurability(ItemStack currentWeapon)` — 내구도 낮은 무기 교체 필요 여부
- **상수**: `LOW_DURABILITY_THRESHOLD_PCT = 0.1F`
- **테스트**: `WeaponSelectorTest.testLowDurabilitySwitch()`
- **의존**: 010

### 013. [최적 방어구 장착 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatInventoryManager.java`
- **추가**: `equipBestArmor(List<ItemStack> inventory)` — 인벤토리에서 최고 방어력 장비 세트 선택
- **상수**: `ARMOR_SCORE_WEIGHT_DEFENSE = 1.0F`, `ARMOR_SCORE_WEIGHT_DURABILITY = 0.3F`
- **테스트**: `CombatInventoryManagerTest.testBestArmorSelection()`
- **의존**: 없음

### 014. [인챈트 고려 방어구 점수 계산]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatInventoryManager.java`
- **추가**: `calculateArmorScore(ItemStack armorPiece)` — 방어력 + 인챈트(보호/화염저항 등) 종합 점수
- **상수**: `PROTECTION_ENCHANT_BONUS = 2.0F`, `FIRE_PROTECTION_BONUS = 1.5F`
- **테스트**: `CombatInventoryManagerTest.testArmorScoreWithEnchant()`
- **의존**: 013

### 015. [전투 중 포션 사용 AI]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatItemUsage.java`
- **추가**: `shouldUseHealingPotion(float healthPct)` — 체력 기반 치유 포션 사용 판단
- **상수**: `HEALING_POTION_THRESHOLD = 0.35F`
- **테스트**: `CombatItemUsageTest.testHealingPotionDecision()`
- **의존**: 없음

### 016. [전투 강화 포션 사용 타이밍]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatItemUsage.java`
- **추가**: `shouldUseStrengthPotion(int enemyCount, float healthPct)` — 적 수와 체력 기반 힘 포션 사용 판단
- **상수**: `STRENGTH_POTION_ENEMY_THRESHOLD = 3`, `STRENGTH_POTION_HEALTH_MIN = 0.5F`
- **테스트**: `CombatItemUsageTest.testStrengthPotionDecision()`
- **의존**: 015

### 017. [전투 중 식량 섭취 판단]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatItemUsage.java`
- **추가**: `shouldEatFood(float healthPct, int foodLevel, boolean isInCombat)` — 전투 중 안전한 거리에서 식량 섭취 판단
- **상수**: `COMBAT_EAT_HEALTH_THRESHOLD = 0.5F`, `COMBAT_EAT_FOOD_THRESHOLD = 6`
- **테스트**: `CombatItemUsageTest.testCombatFoodDecision()`
- **의존**: 015

### 018. [후퇴 패턴 — 위험 지역 기억]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatRetreatPlanner.java`
- **추가**: `CombatRetreatPlanner` 클래스 생성, `recordDangerZone(BlockPos position, String reason)` — 위험 지역 기록
- **상수**: `MAX_DANGER_ZONES = 50`, `DANGER_ZONE_RADIUS = 5`
- **테스트**: `CombatRetreatPlannerTest.testDangerZoneRecording()`
- **의존**: 없음

### 019. [후퇴 경로 계산]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatRetreatPlanner.java`
- **추가**: `calculateRetreatDirection(BlockPos current, List<BlockPos> dangerZones, BlockPos playerPos)` — 위험 지역 회피 + 플레이어 방향 후퇴 벡터 계산
- **상수**: `RETREAT_DISTANCE = 15.0`
- **테스트**: `CombatRetreatPlannerTest.testRetreatDirectionCalculation()`
- **의존**: 018

### 020. [후퇴 트리거 조건]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatRetreatPlanner.java`
- **추가**: `shouldRetreat(float healthPct, int enemyCount, boolean hasHealingItems)` — 후퇴 필요 여부 종합 판단
- **상수**: `RETREAT_HEALTH_THRESHOLD = 0.25F`, `RETREAT_ENEMY_OVERWHELMING = 4`
- **테스트**: `CombatRetreatPlannerTest.testRetreatTrigger()`
- **의존**: 019

### 021. [위험 지역 만료 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatRetreatPlanner.java`
- **추가**: `expireDangerZones(long currentTick)` — 일정 시간 경과한 위험 지역 제거
- **상수**: `DANGER_ZONE_EXPIRY_TICKS = 6000`
- **테스트**: `CombatRetreatPlannerTest.testDangerZoneExpiry()`
- **의존**: 018

### 022. [전투 학습 — 사망 원인 기록]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatExperienceTracker.java`
- **추가**: `recordDeath(String causeEntity, float healthAtDeath, BlockPos deathPos)` — 사망 정보 기록
- **상수**: `MAX_DEATH_RECORDS = 30`
- **테스트**: `CombatExperienceTrackerTest.testDeathRecording()`
- **의존**: 없음

### 023. [사망 기반 전략 조정]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatExperienceTracker.java`
- **추가**: `getLearnedCaution(String enemyType)` — 특정 적에 의한 사망 횟수 기반 경계 레벨 반환 (0.0~1.0)
- **상수**: `CAUTION_INCREASE_PER_DEATH = 0.2F`, `MAX_CAUTION_LEVEL = 1.0F`
- **테스트**: `CombatExperienceTrackerTest.testLearnedCaution()`
- **의존**: 022

### 024. [사망 지점 회피 학습]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatExperienceTracker.java`
- **추가**: `isDeathHotspot(BlockPos pos)` — 반복 사망 지점 근처인지 확인
- **상수**: `DEATH_HOTSPOT_RADIUS = 10`, `DEATH_HOTSPOT_MIN_COUNT = 2`
- **테스트**: `CombatExperienceTrackerTest.testDeathHotspotDetection()`
- **의존**: 022

### 025. [PvE 난이도 적응 스케일링]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/AdaptiveCombatStyle.java`
- **추가**: `adjustDifficulty(int recentWins, int recentLosses)` — 최근 승/패 비율로 전투 공격성 자동 조절
- **상수**: `DIFFICULTY_ADJUST_WINDOW = 10`, `AGGRESSIVE_WIN_RATIO = 0.7F`, `DEFENSIVE_LOSS_RATIO = 0.5F`
- **테스트**: `AdaptiveCombatStyleTest.testDifficultyAdjustment()`
- **의존**: 없음

### 026. [적응형 전투 거리 조절]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/AdaptiveCombatStyle.java`
- **추가**: `getAdaptiveEngageDistance(String enemyType, float cautionLevel)` — 경험 기반 교전 거리 동적 조정
- **상수**: `BASE_ENGAGE_DISTANCE = 3.0`, `CAUTION_DISTANCE_BONUS = 5.0`
- **테스트**: `AdaptiveCombatStyleTest.testAdaptiveEngageDistance()`
- **의존**: 023, 025

### 027. [원거리 전투 지원 — 활/석궁 AI]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/RangedCombatController.java`
- **추가**: `RangedCombatController` 클래스 생성, `shouldUseRangedWeapon(double distanceToTarget, boolean hasAmmo)` — 원거리 무기 사용 판단
- **상수**: `RANGED_OPTIMAL_DISTANCE = 12.0`, `RANGED_MIN_DISTANCE = 5.0`
- **테스트**: `RangedCombatControllerTest.testRangedWeaponDecision()`
- **의존**: 없음

### 028. [원거리 사격 위치 계산]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/RangedCombatController.java`
- **추가**: `calculateShootingPosition(Vec3d targetPos, Vec3d currentPos)` — 시야 확보 + 최적 거리 사격 위치 계산
- **상수**: `SHOOTING_POSITION_SEARCH_RADIUS = 5`
- **테스트**: `RangedCombatControllerTest.testShootingPositionCalculation()`
- **의존**: 027

### 029. [화살 탄약 관리]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/RangedCombatController.java`
- **추가**: `getAmmoCount(List<ItemStack> inventory)` — 인벤토리 화살 수량 확인, `isAmmoLow()` — 탄약 부족 경고
- **상수**: `LOW_AMMO_THRESHOLD = 10`
- **테스트**: `RangedCombatControllerTest.testAmmoManagement()`
- **의존**: 027

### 030. [방패 블록 타이밍 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/DefensiveStrategy.java`
- **추가**: `shouldRaiseShield(double distanceToEnemy, boolean enemyIsAttacking)` — 적 공격 감지 시 방패 올리기 판단
- **상수**: `SHIELD_RAISE_DISTANCE = 4.0`, `SHIELD_BLOCK_DURATION_TICKS = 15`
- **테스트**: `DefensiveStrategyTest.testShieldRaiseTiming()`
- **의존**: 없음

### 031. [방패 블록 후 반격 타이밍]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/DefensiveStrategy.java`
- **추가**: `calculateCounterAttackWindow(long shieldBlockTick, long currentTick)` — 방패 블록 직후 반격 가능 시간 계산
- **상수**: `COUNTER_ATTACK_WINDOW_TICKS = 10`
- **테스트**: `DefensiveStrategyTest.testCounterAttackWindow()`
- **의존**: 030

### 032. [크리퍼 안전 거리 유지]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/MobSpecificStrategy.java`
- **추가**: `handleCreeperThreat(double distanceToCreeper, boolean creeperIsCharged)` — 크리퍼 접근 시 안전 거리 유지/도주 판단
- **상수**: `CREEPER_SAFE_DISTANCE = 5.0`, `CHARGED_CREEPER_SAFE_DISTANCE = 8.0`, `CREEPER_FLEE_DISTANCE = 3.0`
- **테스트**: `MobSpecificStrategyTest.testCreeperDistanceHandling()`
- **의존**: 없음

### 033. [스켈레톤 스트레이프 회피]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/MobSpecificStrategy.java`
- **추가**: `calculateStrafeDirection(Vec3d skeletonPos, Vec3d currentPos)` — 스켈레톤 화살 회피를 위한 좌우 이동 방향 계산
- **상수**: `STRAFE_DISTANCE = 2.0`, `STRAFE_INTERVAL_TICKS = 15`
- **테스트**: `MobSpecificStrategyTest.testSkeletonStrafe()`
- **의존**: 없음

### 034. [엔더맨 시선 회피]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/MobSpecificStrategy.java`
- **추가**: `shouldAvoidEndermanGaze(String entityType, double distance)` — 엔더맨 근처에서 시선 접촉 방지
- **상수**: `ENDERMAN_GAZE_AVOIDANCE_DISTANCE = 16.0`
- **테스트**: `MobSpecificStrategyTest.testEndermanGazeAvoidance()`
- **의존**: 없음

### 035. [위더 스켈레톤 전략 — 시들기 효과 대비]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/MobSpecificStrategy.java`
- **추가**: `handleWitherSkeletonThreat(boolean hasMilkBucket, float healthPct)` — 시들기 효과 대비 우유 버킷 사용 판단
- **상수**: `WITHER_EFFECT_HEALTH_THRESHOLD = 0.5F`
- **테스트**: `MobSpecificStrategyTest.testWitherSkeletonStrategy()`
- **의존**: 없음

### 036. [전투 타겟 우선순위 점수 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/TargetPrioritizer.java`
- **추가**: `calculateTargetScore(String entityType, double distance, float healthPct, boolean isTargetingPlayer)` — 종합 우선순위 점수 반환
- **상수**: `WEIGHT_DISTANCE = 0.3F`, `WEIGHT_THREAT = 0.4F`, `WEIGHT_HEALTH = 0.15F`, `WEIGHT_PLAYER_TARGET = 0.15F`
- **테스트**: `TargetPrioritizerTest.testTargetScoreCalculation()`
- **의존**: 없음

### 037. [플레이어를 노리는 적 우선 처리]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/TargetPrioritizer.java`
- **추가**: `boostPlayerTargetingEnemy(float baseScore, boolean isTargetingPlayer)` — 플레이어를 공격 중인 적에게 추가 점수 부여
- **상수**: `PLAYER_TARGETING_BONUS = 50.0F`
- **테스트**: `TargetPrioritizerTest.testPlayerTargetingBonus()`
- **의존**: 036

### 038. [공격성 레벨 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/AdaptiveCombatStyle.java`
- **추가**: `setAggressionLevel(int level)`, `getAggressionLevel()` — 공격성 0~10 레벨 관리 (0=소극적, 10=초공격적)
- **상수**: `DEFAULT_AGGRESSION_LEVEL = 5`, `MIN_AGGRESSION = 0`, `MAX_AGGRESSION = 10`
- **테스트**: `AdaptiveCombatStyleTest.testAggressionLevelRange()`
- **의존**: 없음

### 039. [공격성 기반 교전 판단]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/AdaptiveCombatStyle.java`
- **추가**: `shouldEngage(int aggressionLevel, int enemyCount, float healthPct)` — 공격성 레벨에 따른 교전 개시 여부
- **상수**: `ENGAGE_HEALTH_MIN_AGGRESSIVE = 0.2F`, `ENGAGE_HEALTH_MIN_PASSIVE = 0.6F`
- **테스트**: `AdaptiveCombatStyleTest.testAggressionBasedEngagement()`
- **의존**: 038

### 040. [측면 우회 공격 기동]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/TeamCombatStrategy.java`
- **추가**: `calculateFlankPosition(Vec3d targetPos, Vec3d playerPos)` — 플레이어 반대편으로 측면 우회 위치 계산
- **상수**: `FLANK_ANGLE_DEGREES = 90.0`, `FLANK_DISTANCE = 4.0`
- **테스트**: `TeamCombatStrategyTest.testFlankPositionCalculation()`
- **의존**: 없음

### 041. [동반자-플레이어 협공 타이밍]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/TeamCombatStrategy.java`
- **추가**: `isCoordinatedAttackReady(double playerDistanceToTarget, double companionDistanceToTarget)` — 양쪽 모두 교전 거리 내일 때 동시 공격 신호
- **상수**: `COORDINATED_ATTACK_RANGE = 4.0`
- **테스트**: `TeamCombatStrategyTest.testCoordinatedAttackTiming()`
- **의존**: 040

### 042. [전투 스탠스 전환 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatController.java`
- **추가**: `setCombatStance(CombatStance stance)`, `getCombatStance()` — AGGRESSIVE/DEFENSIVE/SUPPORT 스탠스 전환
- **상수**: `enum CombatStance { AGGRESSIVE, DEFENSIVE, SUPPORT }`
- **테스트**: `CombatControllerTest.testCombatStanceSwitching()`
- **의존**: 없음

### 043. [스탠스별 행동 수정자]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatController.java`
- **추가**: `getStanceModifier(CombatStance stance)` — 스탠스별 공격력/방어력/거리 수정 계수 반환
- **상수**: `AGGRESSIVE_ATTACK_MODIFIER = 1.2F`, `DEFENSIVE_DEFENSE_MODIFIER = 1.3F`, `SUPPORT_HEAL_RANGE = 8.0`
- **테스트**: `CombatControllerTest.testStanceModifiers()`
- **의존**: 042

### 044. [전투 후 전리품 우선순위]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/PostCombatBehavior.java`
- **추가**: `prioritizeLoot(List<ItemStack> droppedItems)` — 전리품 수집 우선순위 정렬 (희귀→장비→자원→일반)
- **상수**: `LOOT_PRIORITY_RARE = 100`, `LOOT_PRIORITY_EQUIPMENT = 75`, `LOOT_PRIORITY_RESOURCE = 50`, `LOOT_PRIORITY_COMMON = 25`
- **테스트**: `PostCombatBehaviorTest.testLootPrioritization()`
- **의존**: 없음

### 045. [전투 후 즉시 수집 범위]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/PostCombatBehavior.java`
- **추가**: `getLootCollectionRadius(boolean areaSecure)` — 전투 후 안전 여부에 따라 수집 범위 조정
- **상수**: `SECURE_LOOT_RADIUS = 10.0`, `UNSAFE_LOOT_RADIUS = 5.0`
- **테스트**: `PostCombatBehaviorTest.testLootCollectionRadius()`
- **의존**: 044

### 046. [적 유형별 받은 피해 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatStatsTracker.java`
- **추가**: `recordDamageTaken(String enemyType, float damage)` — 적별 받은 피해 기록, `getAverageDamageFrom(String enemyType)` — 특정 적의 평균 피해량
- **상수**: `MAX_DAMAGE_RECORDS_PER_ENEMY = 50`
- **테스트**: `CombatStatsTrackerTest.testDamageTracking()`
- **의존**: 없음

### 047. [전투 준비도 평가]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatStatsTracker.java`
- **추가**: `assessCombatReadiness(float healthPct, int foodLevel, boolean hasWeapon, boolean hasArmor)` — 전투 준비 상태 0.0~1.0 점수 반환
- **상수**: `READINESS_HEALTH_WEIGHT = 0.35F`, `READINESS_FOOD_WEIGHT = 0.15F`, `READINESS_WEAPON_WEIGHT = 0.3F`, `READINESS_ARMOR_WEIGHT = 0.2F`
- **테스트**: `CombatStatsTrackerTest.testCombatReadinessAssessment()`
- **의존**: 없음

### 048. [위급 시 플레이어 텔레포트]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatController.java`
- **추가**: `emergencyTeleportToPlayer(BlockPos playerPos, float companionHealthPct)` — 체력 극히 낮고 적에게 둘러싸였을 때 플레이어 근처로 긴급 이동
- **상수**: `EMERGENCY_TP_HEALTH_THRESHOLD = 0.15F`, `EMERGENCY_TP_COOLDOWN_TICKS = 1200`
- **테스트**: `CombatControllerTest.testEmergencyTeleport()`
- **의존**: 없음

### 049. [긴급 텔레포트 쿨다운 관리]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatController.java`
- **추가**: `canEmergencyTeleport(long lastTeleportTick, long currentTick)` — 긴급 텔레포트 쿨다운 확인
- **상수**: 없음 (048의 상수 재사용)
- **테스트**: `CombatControllerTest.testEmergencyTeleportCooldown()`
- **의존**: 048

### 050. [전투 AI 통합 틱 — CombatAIIntegrator 연결]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/strategy/CombatAIIntegrator.java`
- **추가**: `tickCombatAI(CompanionEntity companion)` — A-001~049의 모든 전투 AI를 통합 틱에서 호출하는 오케스트레이터
- **상수**: `COMBAT_AI_TICK_INTERVAL = 5`
- **테스트**: `CombatAIIntegratorTest.testFullCombatAITick()`
- **의존**: 001~049

---

## B. 대화 시스템 완전체 (051-100)

### 051. [컨텍스트 인식 응답 메타데이터 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ResponseMetadataBuilder.java`
- **추가**: `ResponseMetadataBuilder` 클래스 생성, `build(DialogueContext ctx)` — 응답 생성에 필요한 메타데이터(시간/날씨/감정/관계) 수집
- **상수**: `METADATA_VERSION = 1`
- **테스트**: `ResponseMetadataBuilderTest.testMetadataBuild()`
- **의존**: 없음

### 052. [감정 기반 응답 변형 코드 매핑]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/EmotionToneMapper.java`
- **추가**: `mapEmotionToResponseVariant(EmotionState emotion)` — 감정 상태에 따른 응답 변형 코드 반환
- **상수**: `VARIANT_HAPPY = "tone.happy"`, `VARIANT_SAD = "tone.sad"`, `VARIANT_AFRAID = "tone.afraid"`, `VARIANT_BORED = "tone.bored"`, `VARIANT_CALM = "tone.calm"`
- **테스트**: `EmotionToneMapperTest.testEmotionToVariantMapping()`
- **의존**: 없음

### 053. [분위기 기반 응답 톤 강도 조절]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/EmotionToneMapper.java`
- **추가**: `getToneIntensity(EmotionState emotion, float emotionDuration)` — 감정 지속 시간에 따른 톤 강도 0.0~1.0 반환
- **상수**: `TONE_INTENSITY_RAMP_TICKS = 200`
- **테스트**: `EmotionToneMapperTest.testToneIntensityByDuration()`
- **의존**: 052

### 054. [세션 간 대화 히스토리 저장]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/PlayerConversationHistory.java`
- **추가**: `saveToNbt(NbtCompound nbt)`, `loadFromNbt(NbtCompound nbt)` — 대화 기록 NBT 직렬화/역직렬화
- **상수**: `MAX_SAVED_CONVERSATIONS = 50`, `HISTORY_NBT_KEY = "conversation_history"`
- **테스트**: `PlayerConversationHistoryTest.testNbtSerialization()`
- **의존**: 없음

### 055. [대화 히스토리 최근 N개 조회]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/PlayerConversationHistory.java`
- **추가**: `getRecentMessages(int count)` — 최근 N개 메시지 반환, `getConversationSummary()` — 대화 요약 데이터 반환
- **상수**: `DEFAULT_RECENT_COUNT = 10`
- **테스트**: `PlayerConversationHistoryTest.testRecentMessageRetrieval()`
- **의존**: 054

### 056. [대화 주제 연속성 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/TopicTracker.java`
- **추가**: `TopicTracker` 클래스 생성, `updateTopic(String playerMessage)` — 현재 대화 주제 갱신, `getCurrentTopic()` — 현재 주제 반환
- **상수**: `TOPIC_DECAY_TICKS = 600`, `MAX_TOPIC_HISTORY = 5`
- **테스트**: `TopicTrackerTest.testTopicUpdate()`
- **의존**: 없음

### 057. [주제 변경 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/TopicTracker.java`
- **추가**: `isTopicChanged(String newMessage)` — 이전 주제와 다른 새 주제인지 판별
- **상수**: `TOPIC_SIMILARITY_THRESHOLD = 0.3F`
- **테스트**: `TopicTrackerTest.testTopicChangeDetection()`
- **의존**: 056

### 058. [플레이어 선호도 대화 컨텍스트 반영]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/DialogueContext.java`
- **추가**: `injectPlayerPreferences(PlayerPreferenceProfile profile)` — 플레이어 선호도(좋아하는 활동/싫어하는 것) 대화 컨텍스트에 주입
- **상수**: 없음
- **테스트**: `DialogueContextTest.testPlayerPreferenceInjection()`
- **의존**: 없음

### 059. [멀티턴 대화 상태 머신]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ConversationStateMachine.java`
- **추가**: `ConversationStateMachine` 클래스 생성, `transition(ConversationEvent event)` — 이벤트 기반 상태 전이
- **상수**: `enum ConversationState { IDLE, GREETING, ACTIVE, CLARIFYING, FAREWELL }`, `enum ConversationEvent { PLAYER_SPEAK, SILENCE, TOPIC_CHANGE, FAREWELL_DETECT }`
- **테스트**: `ConversationStateMachineTest.testStateTransition()`
- **의존**: 없음

### 060. [대화 상태별 응답 전략]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ConversationStateMachine.java`
- **추가**: `getResponseStrategy(ConversationState state)` — 현재 대화 상태에 맞는 응답 전략 코드 반환
- **상수**: `STRATEGY_GREETING = "strategy.greeting"`, `STRATEGY_ACTIVE = "strategy.active"`, `STRATEGY_CLARIFY = "strategy.clarify"`
- **테스트**: `ConversationStateMachineTest.testResponseStrategyByState()`
- **의존**: 059

### 061. [플레이어 텍스트 감정 톤 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/context/EmotionExpressionDetector.java`
- **추가**: `detectTone(String playerMessage)` — 플레이어 메시지의 감정 톤(POSITIVE/NEGATIVE/NEUTRAL/URGENT) 감지
- **상수**: `enum PlayerTone { POSITIVE, NEGATIVE, NEUTRAL, URGENT }`
- **테스트**: `EmotionExpressionDetectorTest.testToneDetection()`
- **의존**: 없음

### 062. [감정 톤 기반 응답 조절]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/context/EmotionExpressionDetector.java`
- **추가**: `shouldAdaptResponse(PlayerTone tone, EmotionState companionEmotion)` — 플레이어 톤과 동반자 감정 조합 기반 응답 조절 필요 여부
- **상수**: 없음
- **테스트**: `EmotionExpressionDetectorTest.testResponseAdaptation()`
- **의존**: 061

### 063. [격식/비격식 레지스터 적응]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/RegisterAdapter.java`
- **추가**: `RegisterAdapter` 클래스 생성, `detectRegister(String playerMessage)` — 플레이어 말투 격식 수준 판별 (FORMAL/CASUAL)
- **상수**: `enum SpeechRegister { FORMAL, CASUAL }`, `FORMAL_INDICATOR_THRESHOLD = 2`
- **테스트**: `RegisterAdapterTest.testRegisterDetection()`
- **의존**: 없음

### 064. [관계 기반 레지스터 자동 조정]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/RegisterAdapter.java`
- **추가**: `adjustRegisterByRelationship(float trustLevel)` — 신뢰도에 따라 격식→비격식 자동 전환
- **상수**: `CASUAL_TRUST_THRESHOLD = 60.0F`
- **테스트**: `RegisterAdapterTest.testRegisterByTrust()`
- **의존**: 063

### 065. [자발적 상태 보고 트리거]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ProactiveReportTrigger.java`
- **추가**: `ProactiveReportTrigger` 클래스 생성, `shouldReport(String eventType, long lastReportTick, long currentTick)` — 자발적 보고 시점 판단
- **상수**: `REPORT_COOLDOWN_TICKS = 600`, `URGENT_REPORT_COOLDOWN_TICKS = 100`
- **테스트**: `ProactiveReportTriggerTest.testReportTiming()`
- **의존**: 없음

### 066. [보고 우선순위 관리]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ProactiveReportTrigger.java`
- **추가**: `getReportPriority(String eventType)` — 이벤트 유형별 보고 우선순위 (CRITICAL/HIGH/MEDIUM/LOW)
- **상수**: `enum ReportPriority { CRITICAL, HIGH, MEDIUM, LOW }`, `CRITICAL_EVENTS = "combat_danger,player_low_health"`
- **테스트**: `ProactiveReportTriggerTest.testReportPriority()`
- **의존**: 065

### 067. [대화 쿨다운 매니저]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/DialogueCooldownManager.java`
- **추가**: `DialogueCooldownManager` 클래스 생성, `canSpeak(String responseType, long currentTick)` — 응답 유형별 쿨다운 확인
- **상수**: `DEFAULT_COOLDOWN_TICKS = 100`, `GREETING_COOLDOWN_TICKS = 1200`, `STATUS_COOLDOWN_TICKS = 400`
- **테스트**: `DialogueCooldownManagerTest.testCooldownCheck()`
- **의존**: 없음

### 068. [쿨다운 우선순위 오버라이드]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/DialogueCooldownManager.java`
- **추가**: `overrideCooldown(String responseType, ReportPriority priority)` — 긴급 상황 시 쿨다운 무시
- **상수**: `COOLDOWN_OVERRIDE_PRIORITY = ReportPriority.CRITICAL`
- **테스트**: `DialogueCooldownManagerTest.testCooldownOverride()`
- **의존**: 066, 067

### 069. [시간/관계별 인사 변형]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/GreetingContextClassifier.java`
- **추가**: `classifyGreeting(long worldTimeTicks, float trustLevel, long lastSeenTick)` — 시간대/관계/마지막 접촉 기반 인사 유형 코드 반환
- **상수**: `GREETING_MORNING = "greeting.morning"`, `GREETING_EVENING = "greeting.evening"`, `GREETING_LONG_ABSENCE = "greeting.long_absence"`, `LONG_ABSENCE_THRESHOLD_TICKS = 24000`
- **테스트**: `GreetingContextClassifierTest.testGreetingClassification()`
- **의존**: 없음

### 070. [인사 반복 방지]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/GreetingContextClassifier.java`
- **추가**: `wasRecentlyGreeted(long lastGreetingTick, long currentTick)` — 최근 인사 여부로 중복 인사 방지
- **상수**: `GREETING_DEDUP_TICKS = 2400`
- **테스트**: `GreetingContextClassifierTest.testGreetingDedup()`
- **의존**: 069

### 071. [작별 컨텍스트 인식]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/FarewellContextDetector.java`
- **추가**: `FarewellContextDetector` 클래스 생성, `detectFarewell(String playerMessage, double playerDistance, boolean playerMovingAway)` — 작별 상황 감지
- **상수**: `FAREWELL_DISTANCE_THRESHOLD = 20.0`, `FAREWELL_KEYWORDS_CODE = "farewell.keywords"`
- **테스트**: `FarewellContextDetectorTest.testFarewellDetection()`
- **의존**: 없음

### 072. [작별 유형별 응답 코드]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/FarewellContextDetector.java`
- **추가**: `classifyFarewell(boolean isNight, boolean isDangerous, float trustLevel)` — 상황별 작별 응답 코드 반환
- **상수**: `FAREWELL_NIGHT = "farewell.night"`, `FAREWELL_DANGER = "farewell.danger"`, `FAREWELL_CASUAL = "farewell.casual"`, `FAREWELL_CLOSE_FRIEND = "farewell.close_friend"`
- **테스트**: `FarewellContextDetectorTest.testFarewellClassification()`
- **의존**: 071

### 073. [기억 기반 질문 응답 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/PreciseAnswerGenerator.java`
- **추가**: `answerFromMemory(String question, MemorySystem memory)` — 기억 시스템에서 관련 정보 검색하여 응답 코드 반환
- **상수**: `MEMORY_SEARCH_DEPTH = 20`, `ANSWER_CONFIDENCE_THRESHOLD = 0.5F`
- **테스트**: `PreciseAnswerGeneratorTest.testMemoryBasedAnswer()`
- **의존**: 없음

### 074. [답변 불가 시 응답 처리]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/PreciseAnswerGenerator.java`
- **추가**: `generateUncertainResponse(float confidence)` — 확신도 낮을 때 "모르겠어요" 류 응답 코드 생성
- **상수**: `UNCERTAIN_RESPONSE_CODE = "answer.uncertain"`, `PARTIAL_RESPONSE_CODE = "answer.partial"`
- **테스트**: `PreciseAnswerGeneratorTest.testUncertainResponse()`
- **의존**: 073

### 075. [가르침 수용 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/TeachingAcknowledger.java`
- **추가**: `TeachingAcknowledger` 클래스 생성, `detectTeaching(String playerMessage)` — 플레이어가 가르치는 상황 감지
- **상수**: `TEACHING_DETECT_CODE = "teaching.detect"`, `TEACHING_ACK_CODE = "teaching.acknowledge"`
- **테스트**: `TeachingAcknowledgerTest.testTeachingDetection()`
- **의존**: 없음

### 076. [가르침 기억 저장]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/TeachingAcknowledger.java`
- **추가**: `storeTeaching(String topic, String content, MemorySystem memory)` — 플레이어가 가르친 내용을 기억에 저장
- **상수**: `TEACHING_MEMORY_TYPE = "teaching"`
- **테스트**: `TeachingAcknowledgerTest.testTeachingStorage()`
- **의존**: 075

### 077. [불만/칭찬 감지 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/SentimentParser.java`
- **추가**: `parseSentiment(String playerMessage)` — 불만(COMPLAINT) / 칭찬(PRAISE) / 중립(NEUTRAL) 감지
- **상수**: `enum Sentiment { COMPLAINT, PRAISE, NEUTRAL }`, `SENTIMENT_CONFIDENCE_MIN = 0.4F`
- **테스트**: `SentimentParserTest.testSentimentParsing()`
- **의존**: 없음

### 078. [불만/칭찬에 대한 반응 코드]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/SentimentParser.java`
- **추가**: `getReactionCode(Sentiment sentiment, float trustLevel)` — 감정 + 관계에 따른 반응 코드
- **상수**: `REACTION_APOLOGIZE = "reaction.apologize"`, `REACTION_GRATEFUL = "reaction.grateful"`, `REACTION_HURT = "reaction.hurt"`
- **테스트**: `SentimentParserTest.testReactionCodeGeneration()`
- **의존**: 077

### 079. [대화 우선순위 큐]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/DialoguePriorityQueue.java`
- **추가**: `DialoguePriorityQueue` 클래스 생성, `enqueue(String message, ReportPriority priority)`, `dequeue()` — 우선순위별 대화 큐 관리
- **상수**: `MAX_QUEUE_SIZE = 20`, `QUEUE_EXPIRE_TICKS = 200`
- **테스트**: `DialoguePriorityQueueTest.testPriorityOrdering()`
- **의존**: 없음

### 080. [큐 만료 처리]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/DialoguePriorityQueue.java`
- **추가**: `expireOldMessages(long currentTick)` — 만료된 메시지 자동 제거
- **상수**: 없음 (079 상수 재사용)
- **테스트**: `DialoguePriorityQueueTest.testMessageExpiry()`
- **의존**: 079

### 081. [대화 인터럽트 핸들링]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ConversationInterruptHandler.java`
- **추가**: `ConversationInterruptHandler` 클래스 생성, `handleInterrupt(String newMessage, ConversationState currentState)` — 진행 중 대화에 새 메시지 끼어들기 처리
- **상수**: `INTERRUPT_GRACE_TICKS = 20`
- **테스트**: `ConversationInterruptHandlerTest.testInterruptHandling()`
- **의존**: 059

### 082. [인터럽트 후 이전 대화 복귀]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ConversationInterruptHandler.java`
- **추가**: `resumePreviousConversation()` — 인터럽트 처리 후 이전 대화 주제로 복귀
- **상수**: `RESUME_TIMEOUT_TICKS = 600`
- **테스트**: `ConversationInterruptHandlerTest.testConversationResume()`
- **의존**: 081

### 083. [대화 이벤트 로깅]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/DialogueEventLogger.java`
- **추가**: `DialogueEventLogger` 클래스 생성, `logEvent(String eventType, String details, long gameTick)` — 대화 이벤트 기록
- **상수**: `MAX_LOG_ENTRIES = 200`, `LOG_EVENT_GREETING = "event.greeting"`, `LOG_EVENT_COMMAND = "event.command"`, `LOG_EVENT_CHAT = "event.chat"`
- **테스트**: `DialogueEventLoggerTest.testEventLogging()`
- **의존**: 없음

### 084. [대화 로그 통계 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/DialogueEventLogger.java`
- **추가**: `generateStats()` — 대화 빈도/주제 분포/평균 대화 길이 등 통계 데이터 반환
- **상수**: 없음
- **테스트**: `DialogueEventLoggerTest.testStatsGeneration()`
- **의존**: 083

### 085. [응답 길이 적응]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ResponseLengthAdapter.java`
- **추가**: `ResponseLengthAdapter` 클래스 생성, `getTargetLength(ConversationState state, PlayerTone tone, float trustLevel)` — 상황별 최적 응답 길이(SHORT/MEDIUM/LONG) 반환
- **상수**: `enum ResponseLength { SHORT, MEDIUM, LONG }`, `SHORT_MAX_CHARS = 20`, `MEDIUM_MAX_CHARS = 50`, `LONG_MAX_CHARS = 100`
- **테스트**: `ResponseLengthAdapterTest.testLengthAdaptation()`
- **의존**: 061

### 086. [전투 중 짧은 응답 강제]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ResponseLengthAdapter.java`
- **추가**: `forceShortInCombat(boolean isInCombat)` — 전투 중 짧은 응답 강제
- **상수**: `COMBAT_MAX_RESPONSE_CHARS = 15`
- **테스트**: `ResponseLengthAdapterTest.testCombatShortResponse()`
- **의존**: 085

### 087. [침묵 핸들링 — 자발적 발화 시점]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/SilenceHandler.java`
- **추가**: `SilenceHandler` 클래스 생성, `shouldSpeakUnprompted(long silenceTicks, EmotionState emotion, float trustLevel)` — 침묵 지속 시 자발적 발화 여부 판단
- **상수**: `SILENCE_THRESHOLD_TICKS = 1200`, `BORED_SILENCE_THRESHOLD_TICKS = 600`
- **테스트**: `SilenceHandlerTest.testUnpromptedSpeech()`
- **의존**: 없음

### 088. [침묵 중 발화 주제 선택]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/SilenceHandler.java`
- **추가**: `selectSilenceBreakTopic(EmotionState emotion, String currentBiome, boolean isNight)` — 침묵 깨기 주제 코드 선택
- **상수**: `TOPIC_WEATHER = "silence.weather"`, `TOPIC_SCENERY = "silence.scenery"`, `TOPIC_STORY = "silence.story"`, `TOPIC_QUESTION = "silence.question"`
- **테스트**: `SilenceHandlerTest.testSilenceBreakTopicSelection()`
- **의존**: 087

### 089. [대화 시스템 통합 — 컨텍스트 빌더 연결]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/DialogueSystemIntegrator.java`
- **추가**: `buildDialogueContext(CompanionEntity companion, String playerMessage)` — B-051~088의 모든 대화 모듈을 종합한 컨텍스트 구축
- **상수**: 없음
- **테스트**: `DialogueSystemIntegratorTest.testFullContextBuild()`
- **의존**: 051~088

### 090. [대화 주제 키워드 분류기]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/TopicTracker.java`
- **추가**: `classifyTopicCategory(String message)` — 메시지를 주제 카테고리(COMBAT/BUILD/EXPLORE/SOCIAL/OTHER)로 분류
- **상수**: `enum TopicCategory { COMBAT, BUILD, EXPLORE, SOCIAL, OTHER }`
- **테스트**: `TopicTrackerTest.testTopicCategoryClassification()`
- **의존**: 056

### 091. [플레이어 대화 패턴 학습]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/PlayerConversationHistory.java`
- **추가**: `analyzePlayerPatterns()` — 플레이어 대화 패턴(자주 사용하는 명령/시간대/대화 길이) 분석
- **상수**: `PATTERN_ANALYSIS_MIN_SAMPLES = 20`
- **테스트**: `PlayerConversationHistoryTest.testPatternAnalysis()`
- **의존**: 054

### 092. [대화 감정 변화 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/DialogueStateUpdater.java`
- **추가**: `trackEmotionShift(EmotionState before, EmotionState after, String triggerMessage)` — 대화 중 감정 변화 기록
- **상수**: `MAX_EMOTION_SHIFTS = 30`
- **테스트**: `DialogueStateUpdaterTest.testEmotionShiftTracking()`
- **의존**: 없음

### 093. [대화 만족도 추론]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/DialogueStateUpdater.java`
- **추가**: `inferConversationSatisfaction(Sentiment lastSentiment, boolean taskCompleted, float trustChange)` — 대화 만족도 점수 추론
- **상수**: `SATISFACTION_BASE = 0.5F`, `SATISFACTION_TASK_BONUS = 0.2F`, `SATISFACTION_PRAISE_BONUS = 0.15F`
- **테스트**: `DialogueStateUpdaterTest.testSatisfactionInference()`
- **의존**: 077, 092

### 094. [반복 질문 처리 — 기존 RepeatCommandDetector 확장]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/RepeatCommandDetector.java`
- **추가**: `isRepeatQuestion(String currentMessage, List<String> recentMessages)` — 같은 질문 반복 감지
- **상수**: `REPEAT_QUESTION_SIMILARITY = 0.8F`
- **테스트**: `RepeatCommandDetectorTest.testRepeatQuestionDetection()`
- **의존**: 없음

### 095. [반복 질문 에스컬레이션 응답]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/RepeatCommandDetector.java`
- **추가**: `getRepeatResponseCode(int repeatCount)` — 반복 횟수에 따른 응답 코드(처음=다시 설명, 2번=짧게, 3번+=짜증 표현)
- **상수**: `REPEAT_RESPONSE_FIRST = "repeat.explain"`, `REPEAT_RESPONSE_BRIEF = "repeat.brief"`, `REPEAT_RESPONSE_ANNOYED = "repeat.annoyed"`
- **테스트**: `RepeatCommandDetectorTest.testRepeatResponseEscalation()`
- **의존**: 094

### 096. [동시 요청 처리 — ConcurrentDialogueRouter 확장]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ConcurrentDialogueRouter.java`
- **추가**: `queueConcurrentRequest(String playerUuid, String message, long tick)` — 동시 대화 요청 큐잉 및 순차 처리
- **상수**: `CONCURRENT_QUEUE_MAX = 5`, `CONCURRENT_TIMEOUT_TICKS = 100`
- **테스트**: `ConcurrentDialogueRouterTest.testConcurrentRequestQueuing()`
- **의존**: 없음

### 097. [응답 다양성 보장 — 동일 응답 방지]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/RepetitionTracker.java`
- **추가**: `isRepetitiveResponse(String responseCode, List<String> recentResponses)` — 최근 응답과 중복 여부 확인
- **상수**: `RESPONSE_DEDUP_WINDOW = 10`, `RESPONSE_SIMILARITY_THRESHOLD = 0.9F`
- **테스트**: `RepetitionTrackerTest.testResponseDedup()`
- **의존**: 없음

### 098. [응답 다양성 — 대체 응답 선택]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/RepetitionTracker.java`
- **추가**: `selectAlternative(String originalCode, List<String> recentCodes)` — 중복 시 대체 응답 코드 선택
- **상수**: `MAX_ALTERNATIVES = 5`
- **테스트**: `RepetitionTrackerTest.testAlternativeSelection()`
- **의존**: 097

### 099. [대화 타이밍 자연스럽게 — 응답 지연]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/DialogueTimingController.java`
- **추가**: `DialogueTimingController` 클래스 생성, `calculateResponseDelay(ResponseLength length, boolean isUrgent)` — 응답 길이/긴급도 기반 자연스러운 응답 지연 틱 계산
- **상수**: `BASE_RESPONSE_DELAY_TICKS = 10`, `URGENT_DELAY_TICKS = 2`, `LONG_RESPONSE_EXTRA_DELAY = 15`
- **테스트**: `DialogueTimingControllerTest.testResponseDelay()`
- **의존**: 085

### 100. [대화 시스템 메인 틱 통합]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/DialogueSystemIntegrator.java`
- **추가**: `tickDialogueSystem(CompanionEntity companion, long gameTick)` — B-051~099의 모든 대화 모듈을 메인 틱에서 호출
- **상수**: `DIALOGUE_TICK_INTERVAL = 5`
- **테스트**: `DialogueSystemIntegratorTest.testDialogueSystemTick()`
- **의존**: 051~099

---

## C. 음성 고도화 (101-140)

### 101. [감정 매핑 TTS 피치 파라미터]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/EmotionVoiceAdapter.java`
- **추가**: `getPitchForEmotion(EmotionState emotion)` — 감정별 TTS 피치 값 반환
- **상수**: `PITCH_HAPPY = 1.15F`, `PITCH_SAD = 0.85F`, `PITCH_AFRAID = 1.25F`, `PITCH_CALM = 1.0F`, `PITCH_EXCITED = 1.2F`, `PITCH_BORED = 0.9F`
- **테스트**: `EmotionVoiceAdapterTest.testPitchByEmotion()`
- **의존**: 없음

### 102. [감정 매핑 TTS 속도 파라미터]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/EmotionVoiceAdapter.java`
- **추가**: `getSpeedForEmotion(EmotionState emotion)` — 감정별 TTS 속도 값 반환
- **상수**: `SPEED_HAPPY = 1.1F`, `SPEED_SAD = 0.85F`, `SPEED_AFRAID = 1.3F`, `SPEED_CALM = 1.0F`, `SPEED_EXCITED = 1.25F`, `SPEED_TIRED = 0.8F`
- **테스트**: `EmotionVoiceAdapterTest.testSpeedByEmotion()`
- **의존**: 101

### 103. [감정 TTS 파라미터 복합 적용]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/EmotionVoiceAdapter.java`
- **추가**: `buildEmotionTtsParams(EmotionState emotion, float intensity)` — 피치+속도+볼륨 종합 TTS 파라미터 맵 반환
- **상수**: `EMOTION_VOLUME_AFRAID = 0.9F`, `EMOTION_VOLUME_EXCITED = 1.1F`
- **테스트**: `EmotionVoiceAdapterTest.testCompositeTtsParams()`
- **의존**: 101, 102

### 104. [공간 오디오 거리 계산]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/SpatialAudioCalculator.java`
- **추가**: `SpatialAudioCalculator` 클래스 생성, `calculateVolume(double distance)` — 거리 기반 볼륨 감쇠 계산
- **상수**: `MAX_VOICE_DISTANCE = 32.0`, `FALLOFF_START_DISTANCE = 8.0`, `MIN_VOLUME = 0.05F`
- **테스트**: `SpatialAudioCalculatorTest.testVolumeByDistance()`
- **의존**: 없음

### 105. [공간 오디오 방향 계산]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/SpatialAudioCalculator.java`
- **추가**: `calculatePan(Vec3d listenerPos, float listenerYaw, Vec3d sourcePos)` — 리스너 기준 좌우 패닝 값 계산
- **상수**: `PAN_RANGE = 1.0F`
- **테스트**: `SpatialAudioCalculatorTest.testDirectionalPan()`
- **의존**: 104

### 106. [음성 인터럽트 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceInterruptDetector.java`
- **추가**: `VoiceInterruptDetector` 클래스 생성, `detectInterrupt(boolean companionSpeaking, boolean playerSpeaking)` — 동반자 발화 중 플레이어 인터럽트 감지
- **상수**: `INTERRUPT_GRACE_PERIOD_MS = 500`
- **테스트**: `VoiceInterruptDetectorTest.testInterruptDetection()`
- **의존**: 없음

### 107. [인터럽트 시 TTS 중단 처리]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceInterruptDetector.java`
- **추가**: `handleInterrupt(StreamingSpeechHandle currentSpeech)` — 진행 중 TTS를 즉시 중단
- **상수**: `INTERRUPT_FADE_MS = 100`
- **테스트**: `VoiceInterruptDetectorTest.testTtsInterruption()`
- **의존**: 106

### 108. [스트리밍 TTS 버퍼 관리]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/TtsBufferManager.java`
- **추가**: `TtsBufferManager` 클래스 생성, `addChunk(byte[] audioData)`, `getNextChunk()` — 오디오 청크 버퍼 FIFO 관리
- **상수**: `MAX_BUFFER_CHUNKS = 50`, `CHUNK_SIZE_BYTES = 4096`
- **테스트**: `TtsBufferManagerTest.testChunkBuffering()`
- **의존**: 없음

### 109. [버퍼 언더런 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/TtsBufferManager.java`
- **추가**: `isBufferUnderrun()` — 재생 중 버퍼 부족 감지, `getBufferLevel()` — 현재 버퍼 수준 반환
- **상수**: `UNDERRUN_THRESHOLD_CHUNKS = 3`
- **테스트**: `TtsBufferManagerTest.testBufferUnderrunDetection()`
- **의존**: 108

### 110. [침묵 감지 임계값 조정]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/MicrophoneSensitivityGate.java`
- **추가**: `adjustSilenceThreshold(float ambientNoiseLevel)` — 주변 소음 수준 기반 침묵 감지 임계값 자동 조정
- **상수**: `BASE_SILENCE_THRESHOLD = 0.02F`, `NOISE_ADJUSTMENT_FACTOR = 1.5F`
- **테스트**: `MicrophoneSensitivityGateTest.testSilenceThresholdAdjustment()`
- **의존**: 없음

### 111. [음성 명령 우선순위 큐]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoicePriorityQueue.java`
- **추가**: `enqueueVoiceCommand(String transcription, TtsPriorityContext priority, long tick)` — 음성 명령 우선순위 큐잉
- **상수**: `VOICE_QUEUE_MAX = 10`, `VOICE_QUEUE_EXPIRE_TICKS = 100`
- **테스트**: `VoicePriorityQueueTest.testVoiceCommandQueuing()`
- **의존**: 없음

### 112. [동시 음성 방지 — 한 번에 하나]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceQueueManager.java`
- **추가**: `acquireSpeechLock()`, `releaseSpeechLock()` — 동시 TTS 재생 방지 뮤텍스
- **상수**: `SPEECH_LOCK_TIMEOUT_TICKS = 200`
- **테스트**: `VoiceQueueManagerTest.testSpeechLockMutex()`
- **의존**: 없음

### 113. [대기 중 음성 드롭 정책]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceQueuePolicy.java`
- **추가**: `shouldDropQueuedVoice(int queueSize, long queuedTick, long currentTick)` — 큐 가득 차거나 오래된 항목 드롭
- **상수**: `QUEUE_DROP_AGE_TICKS = 60`
- **테스트**: `VoiceQueuePolicyTest.testQueueDropPolicy()`
- **의존**: 111

### 114. [오디오 청크 크기 최적화]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/TtsBufferManager.java`
- **추가**: `optimizeChunkSize(int latencyMs, int sampleRate)` — 지연시간/샘플레이트 기반 최적 청크 크기 계산
- **상수**: `MIN_CHUNK_SIZE = 1024`, `MAX_CHUNK_SIZE = 8192`, `TARGET_LATENCY_MS = 100`
- **테스트**: `TtsBufferManagerTest.testChunkSizeOptimization()`
- **의존**: 108

### 115. [TTS 실패 시 재시도]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/SttRetryHandler.java`
- **추가**: `retryTts(String text, int attemptCount)` — TTS 실패 시 지수 백오프 재시도
- **상수**: `TTS_MAX_RETRIES = 3`, `TTS_BASE_RETRY_DELAY_MS = 500`
- **테스트**: `SttRetryHandlerTest.testTtsRetryWithBackoff()`
- **의존**: 없음

### 116. [TTS 실패 최종 폴백]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/SttRetryHandler.java`
- **추가**: `handleTtsFinalFailure(String text)` — 모든 재시도 실패 시 텍스트 채팅으로 폴백
- **상수**: `TTS_FALLBACK_CODE = "voice.fallback_text"`
- **테스트**: `SttRetryHandlerTest.testTtsFinalFallback()`
- **의존**: 115

### 117. [음성 활성화/비활성화 토글]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceRuntimeConfig.java`
- **추가**: `setVoiceEnabled(boolean enabled)`, `isVoiceEnabled()` — 음성 시스템 온/오프 토글
- **상수**: `DEFAULT_VOICE_ENABLED = true`
- **테스트**: `VoiceRuntimeConfigTest.testVoiceToggle()`
- **의존**: 없음

### 118. [거리 기반 볼륨 조정]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/SpatialAudioCalculator.java`
- **추가**: `adjustPlaybackVolume(double distance, float baseVolume)` — 거리에 따른 재생 볼륨 실시간 조정
- **상수**: `VOLUME_NEAR_MULTIPLIER = 1.0F`, `VOLUME_FAR_MULTIPLIER = 0.3F`
- **테스트**: `SpatialAudioCalculatorTest.testPlaybackVolumeByDistance()`
- **의존**: 104

### 119. [스텔스 모드 속삭임]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceEmotionVariant.java`
- **추가**: `applyWhisperMode(boolean isStealth)` — 스텔스 상황에서 속삭임 TTS 파라미터 적용
- **상수**: `WHISPER_VOLUME = 0.3F`, `WHISPER_SPEED = 0.8F`, `WHISPER_PITCH = 0.9F`
- **테스트**: `VoiceEmotionVariantTest.testWhisperMode()`
- **의존**: 없음

### 120. [스텔스 감지 — 근처 적 있을 때 자동 속삭임]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceEmotionVariant.java`
- **추가**: `shouldWhisper(int nearbyHostileCount, double closestHostileDistance)` — 적 근처에서 자동 속삭임 판단
- **상수**: `WHISPER_HOSTILE_DISTANCE = 10.0`, `WHISPER_AUTO_ENABLE_COUNT = 1`
- **테스트**: `VoiceEmotionVariantTest.testAutoWhisper()`
- **의존**: 119

### 121. [음성 활동 인디케이터 상태]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceSessionTracker.java`
- **추가**: `getVoiceActivityStatus()` — 현재 음성 상태(IDLE/LISTENING/SPEAKING/PROCESSING) 반환
- **상수**: `enum VoiceActivityStatus { IDLE, LISTENING, SPEAKING, PROCESSING }`
- **테스트**: `VoiceSessionTrackerTest.testVoiceActivityStatus()`
- **의존**: 없음

### 122. [음성 활동 상태 전이]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceSessionTracker.java`
- **추가**: `transitionStatus(VoiceActivityStatus newStatus)` — 상태 전이 유효성 검사 및 전환
- **상수**: 없음
- **테스트**: `VoiceSessionTrackerTest.testStatusTransition()`
- **의존**: 121

### 123. [TTS 언어 파라미터 관리]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceRuntimeConfig.java`
- **추가**: `setTtsLanguage(String language)`, `getTtsLanguage()` — TTS 언어 설정 관리
- **상수**: `DEFAULT_TTS_LANGUAGE = "ko"`, `SUPPORTED_LANGUAGES = "ko,en,ja"`
- **테스트**: `VoiceRuntimeConfigTest.testLanguageSetting()`
- **의존**: 없음

### 124. [발화 간 쿨다운 관리]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceCooldownManager.java`
- **추가**: `startCooldown(String utteranceType)`, `isCooldownActive(String utteranceType)` — 발화 유형별 쿨다운 관리
- **상수**: `DEFAULT_VOICE_COOLDOWN_TICKS = 40`, `COMBAT_VOICE_COOLDOWN_TICKS = 20`, `IDLE_VOICE_COOLDOWN_TICKS = 200`
- **테스트**: `VoiceCooldownManagerTest.testUtteranceCooldown()`
- **의존**: 없음

### 125. [긴급 음성 우선순위 — 위험 알림]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/DangerVoiceTrigger.java`
- **추가**: `triggerDangerAlert(String dangerType)` — 위험 감지 시 즉시 음성 알림 (쿨다운 무시)
- **상수**: `DANGER_VOICE_PRIORITY = 100`, `DANGER_TYPES_CREEPER = "danger.creeper"`, `DANGER_TYPES_LAVA = "danger.lava"`
- **테스트**: `DangerVoiceTriggerTest.testDangerAlertPriority()`
- **의존**: 124

### 126. [음성 시스템 상태 모니터링]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceRuntimeDiagnostics.java`
- **추가**: `getSystemHealth()` — STT/TTS 서비스 연결 상태, 에러율, 지연시간 종합 건강 점수 반환
- **상수**: `HEALTH_GOOD_THRESHOLD = 0.8F`, `HEALTH_DEGRADED_THRESHOLD = 0.5F`
- **테스트**: `VoiceRuntimeDiagnosticsTest.testSystemHealthCheck()`
- **의존**: 없음

### 127. [에러율 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceRuntimeDiagnostics.java`
- **추가**: `recordError(String component, String errorType)`, `getErrorRate(String component, long windowTicks)` — 컴포넌트별 에러율 추적
- **상수**: `ERROR_RATE_WINDOW_TICKS = 6000`, `MAX_ERROR_RECORDS = 100`
- **테스트**: `VoiceRuntimeDiagnosticsTest.testErrorRateTracking()`
- **의존**: 126

### 128. [음성 응답 지연 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceRuntimeDiagnostics.java`
- **추가**: `recordLatency(long startMs, long endMs)`, `getAverageLatency()` — STT/TTS 응답 지연시간 추적
- **상수**: `MAX_LATENCY_RECORDS = 50`, `LATENCY_WARNING_MS = 3000`
- **테스트**: `VoiceRuntimeDiagnosticsTest.testLatencyTracking()`
- **의존**: 126

### 129. [TTS 캐시 — 반복 문구]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceCache.java`
- **추가**: `getCachedAudio(String text, EmotionState emotion)` — 텍스트+감정 조합으로 캐시된 오디오 반환
- **상수**: `MAX_CACHE_ENTRIES = 100`, `CACHE_EXPIRE_TICKS = 72000`
- **테스트**: `VoiceCacheTest.testCacheHitAndMiss()`
- **의존**: 없음

### 130. [TTS 캐시 무효화]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceCache.java`
- **추가**: `invalidateExpired(long currentTick)` — 만료된 캐시 항목 제거, `clearCache()` — 전체 캐시 초기화
- **상수**: 없음 (129 상수 재사용)
- **테스트**: `VoiceCacheTest.testCacheInvalidation()`
- **의존**: 129

### 131. [음성 초기화 시퀀스]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceSystemIntegrator.java`
- **추가**: `initializeVoiceSystem()` — STT/TTS 프로바이더, 버퍼, 캐시, 큐 순차 초기화
- **상수**: `INIT_TIMEOUT_MS = 5000`, `INIT_RETRY_COUNT = 2`
- **테스트**: `VoiceSystemIntegratorTest.testInitializationSequence()`
- **의존**: 없음

### 132. [음성 초기화 실패 처리]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceSystemIntegrator.java`
- **추가**: `handleInitFailure(String component, Exception error)` — 초기화 실패 시 NoOp 폴백 + 에러 로깅
- **상수**: `INIT_FAILURE_CODE = "voice.init_failed"`
- **테스트**: `VoiceSystemIntegratorTest.testInitFailureFallback()`
- **의존**: 131

### 133. [마이크 감도 자동 보정]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/MicSensitivityAdjuster.java`
- **추가**: `calibrate(float[] noiseSamples)` — 주변 소음 샘플 기반 마이크 감도 자동 보정
- **상수**: `CALIBRATION_SAMPLE_COUNT = 50`, `CALIBRATION_MARGIN = 1.2F`
- **테스트**: `MicSensitivityAdjusterTest.testCalibration()`
- **의존**: 없음

### 134. [STT 후처리 — 잡음 필터링]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceNoiseFilter.java`
- **추가**: `filterNoise(String transcription, float confidence)` — 낮은 신뢰도 단어/잡음 필터링
- **상수**: `WORD_CONFIDENCE_MIN = 0.4F`, `NOISE_PATTERN_CODE = "noise.filter"`
- **테스트**: `VoiceNoiseFilterTest.testNoiseFiltering()`
- **의존**: 없음

### 135. [STT 후처리 — 마인크래프트 용어 보정]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/SttPostProcessor.java`
- **추가**: `correctMinecraftTerms(String transcription)` — STT 오인식된 마인크래프트 용어 보정 (예: "다이아"→"다이아몬드")
- **상수**: `CORRECTION_MAP_SIZE = 30`
- **테스트**: `SttPostProcessorTest.testMinecraftTermCorrection()`
- **의존**: 없음

### 136. [음성 피드백 감지 — 하울링 방지]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceFeedbackDetector.java`
- **추가**: `detectFeedback(byte[] audioInput, byte[] currentOutput)` — 스피커→마이크 피드백 루프 감지
- **상수**: `FEEDBACK_CORRELATION_THRESHOLD = 0.7F`, `FEEDBACK_SUPPRESS_MS = 200`
- **테스트**: `VoiceFeedbackDetectorTest.testFeedbackDetection()`
- **의존**: 없음

### 137. [음성 재생 중 마이크 자동 뮤트]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceFeedbackDetector.java`
- **추가**: `shouldMuteMic(boolean isTtsPlaying)` — TTS 재생 중 마이크 자동 음소거
- **상수**: `MIC_MUTE_DELAY_MS = 50`, `MIC_UNMUTE_DELAY_MS = 300`
- **테스트**: `VoiceFeedbackDetectorTest.testAutoMicMute()`
- **의존**: 136

### 138. [음성 시스템 틱 통합]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceSystemIntegrator.java`
- **추가**: `tickVoiceSystem(CompanionEntity companion, long gameTick)` — C-101~137의 모든 음성 모듈 통합 틱
- **상수**: `VOICE_TICK_INTERVAL = 2`
- **테스트**: `VoiceSystemIntegratorTest.testVoiceSystemTick()`
- **의존**: 101~137

### 139. [음성 로그 — 대화 녹취 기록]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceSessionTracker.java`
- **추가**: `logVoiceInteraction(String playerSaid, String companionSaid, long tick)` — 음성 대화 기록 저장
- **상수**: `MAX_VOICE_LOG_ENTRIES = 100`
- **테스트**: `VoiceSessionTrackerTest.testVoiceInteractionLog()`
- **의존**: 121

### 140. [음성 품질 메트릭 리포트]
- **파일**: `src/main/java/dev/aicompanion/mod/voice/VoiceRuntimeDiagnostics.java`
- **추가**: `generateQualityReport()` — STT 정확도, TTS 지연, 에러율, 캐시 히트율 종합 리포트 생성
- **상수**: `REPORT_INTERVAL_TICKS = 12000`
- **테스트**: `VoiceRuntimeDiagnosticsTest.testQualityReport()`
- **의존**: 126, 127, 128, 129

---

## D. 관계 시스템 심화 (141-180)

### 141. [유휴 시간 신뢰도 감쇠]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipDecayController.java`
- **추가**: `applyIdleDecay(RelationshipState state, long idleTicks)` — 유휴 시간에 비례한 신뢰도 감쇠 적용
- **상수**: `IDLE_DECAY_START_TICKS = 24000`, `DECAY_RATE_PER_DAY = 0.5F`, `MIN_TRUST_AFTER_DECAY = 5.0F`
- **테스트**: `RelationshipDecayControllerTest.testIdleDecay()`
- **의존**: 없음

### 142. [감쇠 면제 조건]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipDecayController.java`
- **추가**: `isDecayExempt(float trustLevel, long totalInteractions)` — 높은 신뢰도/다수 상호작용 시 감쇠 면제
- **상수**: `DECAY_EXEMPT_TRUST = 90.0F`, `DECAY_EXEMPT_INTERACTIONS = 500`
- **테스트**: `RelationshipDecayControllerTest.testDecayExemption()`
- **의존**: 141

### 143. [배신 감지 — 플레이어 공격]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/BetrayalDetector.java`
- **추가**: `BetrayalDetector` 클래스 생성, `onPlayerAttackCompanion(float damage, RelationshipState state)` — 플레이어 공격 시 배신 감지 및 신뢰도 대폭 하락
- **상수**: `BETRAYAL_TRUST_PENALTY = 20.0F`, `BETRAYAL_COOPERATION_PENALTY = 15.0F`
- **테스트**: `BetrayalDetectorTest.testBetrayalDetection()`
- **의존**: 없음

### 144. [반복 공격 에스컬레이션]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/BetrayalDetector.java`
- **추가**: `escalateBetrayalResponse(int attackCount)` — 반복 공격 시 반응 단계 에스컬레이션 (경고→슬픔→도주→적대)
- **상수**: `ESCALATION_WARN_COUNT = 1`, `ESCALATION_SAD_COUNT = 3`, `ESCALATION_FLEE_COUNT = 5`, `ESCALATION_HOSTILE_COUNT = 10`
- **테스트**: `BetrayalDetectorTest.testBetrayalEscalation()`
- **의존**: 143

### 145. [선물 관계 영향]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/GiftMemory.java`
- **추가**: `processGift(ItemStack gift, RelationshipState state)` — 선물의 가치에 따른 관계 점수 증가
- **상수**: `GIFT_RARE_TRUST_BONUS = 5.0F`, `GIFT_COMMON_TRUST_BONUS = 1.0F`, `GIFT_FOOD_TRUST_BONUS = 2.0F`
- **테스트**: `GiftMemoryTest.testGiftImpact()`
- **의존**: 없음

### 146. [선물 선호도 학습]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/GiftMemory.java`
- **추가**: `recordGiftPreference(String itemType, float reactionScore)` — 선물별 동반자 반응 기록으로 선호도 학습
- **상수**: `MAX_GIFT_HISTORY = 50`
- **테스트**: `GiftMemoryTest.testGiftPreferenceLearning()`
- **의존**: 145

### 147. [공동 위험 유대 가속]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/SharedDangerBonder.java`
- **추가**: `SharedDangerBonder` 클래스 생성, `onSharedCombat(RelationshipState state, int enemyCount, float combinedDamageDealt)` — 공동 전투 후 관계 가속 보너스
- **상수**: `SHARED_COMBAT_TRUST_BONUS = 3.0F`, `SHARED_COMBAT_COOPERATION_BONUS = 5.0F`, `BOSS_FIGHT_MULTIPLIER = 2.0F`
- **테스트**: `SharedDangerBonderTest.testSharedCombatBonding()`
- **의존**: 없음

### 148. [위기 생존 유대 보너스]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/SharedDangerBonder.java`
- **추가**: `onNearDeathSurvival(RelationshipState state, float lowestHealthPct)` — 저체력 생존 시 추가 유대 보너스
- **상수**: `NEAR_DEATH_THRESHOLD = 0.15F`, `NEAR_DEATH_TRUST_BONUS = 5.0F`
- **테스트**: `SharedDangerBonderTest.testNearDeathSurvivalBond()`
- **의존**: 147

### 149. [관계 마일스톤 이벤트]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipMilestoneTracker.java`
- **추가**: `checkMilestone(RelationshipState state)` — 신뢰도 임계값 도달 시 마일스톤 이벤트 트리거
- **상수**: `MILESTONE_ACQUAINTANCE = 20.0F`, `MILESTONE_FRIEND = 50.0F`, `MILESTONE_CLOSE_FRIEND = 80.0F`, `MILESTONE_BEST_FRIEND = 95.0F`
- **테스트**: `RelationshipMilestoneTrackerTest.testMilestoneDetection()`
- **의존**: 없음

### 150. [마일스톤 보상 해제]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipMilestoneTracker.java`
- **추가**: `getUnlockedReward(float trustLevel)` — 마일스톤별 해제되는 기능 코드 반환
- **상수**: `REWARD_AUTONOMOUS_GATHER = "reward.auto_gather"`, `REWARD_COMBAT_ASSIST = "reward.combat_assist"`, `REWARD_BUILD_HELP = "reward.build_help"`
- **테스트**: `RelationshipMilestoneTrackerTest.testRewardUnlock()`
- **의존**: 149

### 151. [협력 점수 — 공동 태스크]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipState.java`
- **추가**: `addCooperationFromTask(String taskType, boolean success)` — 태스크 유형/성공 여부 기반 협력 점수 증가
- **상수**: `COOPERATION_SUCCESS_BONUS = 2.0F`, `COOPERATION_FAILURE_PENALTY = 0.5F`
- **테스트**: `RelationshipStateTest.testCooperationFromTask()`
- **의존**: 없음

### 152. [방치 시 관계 후퇴]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipDecayController.java`
- **추가**: `applyNeglectPenalty(RelationshipState state, long noInteractionTicks)` — 장기간 상호작용 없을 때 관계 후퇴
- **상수**: `NEGLECT_THRESHOLD_TICKS = 72000`, `NEGLECT_PENALTY_RATE = 1.0F`
- **테스트**: `RelationshipDecayControllerTest.testNeglectPenalty()`
- **의존**: 141

### 153. [관계 NBT 저장]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipState.java`
- **추가**: `writeExtendedNbt(NbtCompound nbt)` — 확장 관계 데이터(마일스톤/선물기록/배신기록) NBT 직렬화
- **상수**: `NBT_KEY_MILESTONES = "milestones"`, `NBT_KEY_GIFT_HISTORY = "gift_history"`, `NBT_KEY_BETRAYAL_COUNT = "betrayal_count"`
- **테스트**: `RelationshipStateTest.testExtendedNbtSerialization()`
- **의존**: 없음

### 154. [관계 NBT 로드]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipState.java`
- **추가**: `readExtendedNbt(NbtCompound nbt)` — 확장 관계 데이터 NBT 역직렬화
- **상수**: 없음 (153 상수 재사용)
- **테스트**: `RelationshipStateTest.testExtendedNbtDeserialization()`
- **의존**: 153

### 155. [관계 표시 데이터 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipDisplayData.java`
- **추가**: `RelationshipDisplayData` 클래스 생성, `buildDisplayData(RelationshipState state)` — UI 표시용 관계 데이터(레벨명/아이콘코드/프로그래스바 값) 생성
- **상수**: `DISPLAY_LEVEL_STRANGER = "level.stranger"`, `DISPLAY_LEVEL_ACQUAINTANCE = "level.acquaintance"`, `DISPLAY_LEVEL_FRIEND = "level.friend"`, `DISPLAY_LEVEL_CLOSE_FRIEND = "level.close_friend"`
- **테스트**: `RelationshipDisplayDataTest.testDisplayDataBuild()`
- **의존**: 없음

### 156. [일일 상호작용 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/LastInteractionTracker.java`
- **추가**: `recordDailyInteraction(String interactionType, long gameTick)` — 일일 상호작용 유형별 기록
- **상수**: `MAX_DAILY_INTERACTIONS = 100`, `DAY_TICKS = 24000`
- **테스트**: `LastInteractionTrackerTest.testDailyInteractionRecording()`
- **의존**: 없음

### 157. [일일 상호작용 보너스]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/LastInteractionTracker.java`
- **추가**: `getDailyInteractionBonus(int interactionCount)` — 하루 상호작용 수에 따른 관계 보너스 (체감 수익)
- **상수**: `FIRST_INTERACTION_BONUS = 3.0F`, `DIMINISHING_FACTOR = 0.8F`
- **테스트**: `LastInteractionTrackerTest.testDailyInteractionBonus()`
- **의존**: 156

### 158. [관계 기반 자율성 조정]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipAutonomyAdapter.java`
- **추가**: `RelationshipAutonomyAdapter` 클래스 생성, `getAutonomyLevel(float trustLevel)` — 신뢰도에 따른 자율성 레벨 반환
- **상수**: `AUTONOMY_LEVEL_0_TRUST = 0.0F`, `AUTONOMY_LEVEL_1_TRUST = 20.0F`, `AUTONOMY_LEVEL_2_TRUST = 50.0F`, `AUTONOMY_LEVEL_3_TRUST = 80.0F`
- **테스트**: `RelationshipAutonomyAdapterTest.testAutonomyByTrust()`
- **의존**: 없음

### 159. [관계 영향 전투 우선순위]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipCombatModifier.java`
- **추가**: `RelationshipCombatModifier` 클래스 생성, `getProtectionPriority(float trustLevel)` — 높은 신뢰도일수록 플레이어 보호 우선순위 상승
- **상수**: `PROTECTION_PRIORITY_BASE = 50`, `PROTECTION_PRIORITY_TRUST_MULTIPLIER = 0.5F`
- **테스트**: `RelationshipCombatModifierTest.testProtectionPriority()`
- **의존**: 없음

### 160. [신뢰도 기반 능력 해제]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/TrustGatedAbilities.java`
- **추가**: `TrustGatedAbilities` 클래스 생성, `isAbilityUnlocked(String abilityCode, float trustLevel)` — 신뢰도 기반 특수 능력 해제 여부
- **상수**: `ABILITY_SHARE_LOOT_TRUST = 30.0F`, `ABILITY_AUTO_HEAL_TRUST = 50.0F`, `ABILITY_SACRIFICE_TRUST = 90.0F`
- **테스트**: `TrustGatedAbilitiesTest.testAbilityUnlock()`
- **의존**: 없음

### 161. [해제된 능력 목록 조회]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/TrustGatedAbilities.java`
- **추가**: `getUnlockedAbilities(float trustLevel)` — 현재 신뢰도에서 해제된 모든 능력 목록 반환
- **상수**: 없음 (160 상수 재사용)
- **테스트**: `TrustGatedAbilitiesTest.testUnlockedAbilitiesList()`
- **의존**: 160

### 162. [관계 히스토리 로그]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipEventLogger.java`
- **추가**: `logRelationshipEvent(String eventType, float trustBefore, float trustAfter, long gameTick)` — 관계 변화 이벤트 기록
- **상수**: `MAX_RELATIONSHIP_LOG = 200`, `EVENT_GIFT = "rel.gift"`, `EVENT_COMBAT = "rel.combat"`, `EVENT_BETRAYAL = "rel.betrayal"`
- **테스트**: `RelationshipEventLoggerTest.testEventLogging()`
- **의존**: 없음

### 163. [관계 히스토리 조회]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipEventLogger.java`
- **추가**: `getRecentEvents(int count)` — 최근 N개 관계 이벤트 반환
- **상수**: 없음
- **테스트**: `RelationshipEventLoggerTest.testRecentEventRetrieval()`
- **의존**: 162

### 164. [감정이 관계 점수에 미치는 영향]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipEmotionModifier.java`
- **추가**: `RelationshipEmotionModifier` 클래스 생성, `adjustGainByEmotion(float baseGain, EmotionState emotion)` — 감정 상태별 관계 점수 획득 보정
- **상수**: `HAPPY_GAIN_MULTIPLIER = 1.3F`, `SAD_GAIN_MULTIPLIER = 0.7F`, `AFRAID_GAIN_MULTIPLIER = 1.1F`
- **테스트**: `RelationshipEmotionModifierTest.testEmotionGainAdjustment()`
- **의존**: 없음

### 165. [사과/용서 사이클]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/ApologyForgivenessCycle.java`
- **추가**: `ApologyForgivenessCycle` 클래스 생성, `detectApology(String playerMessage)` — 플레이어 사과 감지
- **상수**: `APOLOGY_DETECT_CODE = "rel.apology_detect"`, `FORGIVENESS_TRUST_RECOVERY = 5.0F`
- **테스트**: `ApologyForgivenessCycleTest.testApologyDetection()`
- **의존**: 없음

### 166. [용서 가능 여부 판단]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/ApologyForgivenessCycle.java`
- **추가**: `canForgive(int betrayalCount, float currentTrust, long ticksSinceBetrayal)` — 배신 횟수/시간 기반 용서 가능 여부
- **상수**: `FORGIVENESS_COOLDOWN_TICKS = 12000`, `MAX_FORGIVABLE_BETRAYALS = 3`
- **테스트**: `ApologyForgivenessCycleTest.testForgivenessEligibility()`
- **의존**: 165

### 167. [관계 레벨 타이틀]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipState.java`
- **추가**: `getRelationshipTitle(float trust)` — 관계 레벨에 따른 호칭 코드 반환
- **상수**: `TITLE_STRANGER = "title.stranger"`, `TITLE_ACQUAINTANCE = "title.acquaintance"`, `TITLE_FRIEND = "title.friend"`, `TITLE_CLOSE_FRIEND = "title.close_friend"`, `TITLE_BEST_FRIEND = "title.best_friend"`
- **테스트**: `RelationshipStateTest.testRelationshipTitle()`
- **의존**: 없음

### 168. [동반자 충성도 점수]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/LoyaltyScoreCalculator.java`
- **추가**: `LoyaltyScoreCalculator` 클래스 생성, `calculateLoyalty(float trust, float cooperation, long totalTime, int sharedCombats)` — 종합 충성도 점수 계산
- **상수**: `LOYALTY_TRUST_WEIGHT = 0.4F`, `LOYALTY_COOPERATION_WEIGHT = 0.3F`, `LOYALTY_TIME_WEIGHT = 0.15F`, `LOYALTY_COMBAT_WEIGHT = 0.15F`
- **테스트**: `LoyaltyScoreCalculatorTest.testLoyaltyCalculation()`
- **의존**: 없음

### 169. [충성도 기반 행동 수정]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/LoyaltyScoreCalculator.java`
- **추가**: `getLoyaltyBehaviorModifier(float loyaltyScore)` — 충성도에 따른 행동 수정 계수 (복종도/자발성)
- **상수**: `HIGH_LOYALTY_THRESHOLD = 80.0F`, `LOW_LOYALTY_THRESHOLD = 30.0F`
- **테스트**: `LoyaltyScoreCalculatorTest.testLoyaltyBehaviorModifier()`
- **의존**: 168

### 170. [관계 통계 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipStatsTracker.java`
- **추가**: `RelationshipStatsTracker` 클래스 생성, `trackStat(String statType, float value)` — 관계 통계(총 대화 수/전투 수/선물 수) 추적
- **상수**: `STAT_TOTAL_CONVERSATIONS = "stat.conversations"`, `STAT_TOTAL_COMBATS = "stat.combats"`, `STAT_TOTAL_GIFTS = "stat.gifts"`
- **테스트**: `RelationshipStatsTrackerTest.testStatTracking()`
- **의존**: 없음

### 171. [관계 통계 요약 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipStatsTracker.java`
- **추가**: `generateStatsSummary()` — 전체 관계 통계 요약 데이터 반환
- **상수**: 없음
- **테스트**: `RelationshipStatsTrackerTest.testStatsSummary()`
- **의존**: 170

### 172. [관계 이벤트 알림 코드 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipNotificationEmitter.java`
- **추가**: `RelationshipNotificationEmitter` 클래스 생성, `emitNotification(String eventType, float trustLevel)` — 관계 이벤트 발생 시 알림 코드 생성
- **상수**: `NOTIFY_MILESTONE = "notify.milestone"`, `NOTIFY_DECAY = "notify.decay"`, `NOTIFY_BETRAYAL = "notify.betrayal"`
- **테스트**: `RelationshipNotificationEmitterTest.testNotificationEmission()`
- **의존**: 없음

### 173. [알림 중복 방지]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipNotificationEmitter.java`
- **추가**: `isDuplicateNotification(String eventType, long lastNotifyTick, long currentTick)` — 같은 이벤트 알림 중복 방지
- **상수**: `NOTIFICATION_COOLDOWN_TICKS = 1200`
- **테스트**: `RelationshipNotificationEmitterTest.testDuplicatePrevention()`
- **의존**: 172

### 174. [플레이어 활동 기반 관계 보너스]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/PlayerActivityTracker.java`
- **추가**: `getActivityRelationshipBonus(String activityType)` — 플레이어 활동(건축/채굴/탐험) 종류별 관계 보너스
- **상수**: `ACTIVITY_BUILD_BONUS = 1.5F`, `ACTIVITY_COMBAT_BONUS = 2.0F`, `ACTIVITY_EXPLORE_BONUS = 1.0F`
- **테스트**: `PlayerActivityTrackerTest.testActivityRelationshipBonus()`
- **의존**: 없음

### 175. [관계 단계별 대화 스타일 변화]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipDialogue.java`
- **추가**: `getDialogueStyleCode(float trustLevel)` — 관계 단계별 대화 스타일 코드 반환
- **상수**: `STYLE_FORMAL = "style.formal"`, `STYLE_FRIENDLY = "style.friendly"`, `STYLE_INTIMATE = "style.intimate"`
- **테스트**: `RelationshipDialogueTest.testDialogueStyleByTrust()`
- **의존**: 없음

### 176. [싫어하는 행동 기록]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/PlayerDislikeTracker.java`
- **추가**: `recordDislike(String actionType, float trustPenalty)` — 동반자가 싫어하는 플레이어 행동 기록
- **상수**: `MAX_DISLIKE_RECORDS = 30`, `DISLIKE_DECAY_TICKS = 48000`
- **테스트**: `PlayerDislikeTrackerTest.testDislikeRecording()`
- **의존**: 없음

### 177. [싫어하는 행동 반복 경고]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/PlayerDislikeTracker.java`
- **추가**: `getDislikeWarningCode(String actionType, int repeatCount)` — 반복 시 경고 단계 코드
- **상수**: `WARNING_MILD = "dislike.mild"`, `WARNING_ANNOYED = "dislike.annoyed"`, `WARNING_ANGRY = "dislike.angry"`
- **테스트**: `PlayerDislikeTrackerTest.testDislikeWarningEscalation()`
- **의존**: 176

### 178. [멀티플레이어 관계 분리 관리]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/MultiPlayerRelationshipManager.java`
- **추가**: `getRelationshipForPlayer(String playerUuid)` — 플레이어별 독립 관계 상태 관리
- **상수**: `MAX_TRACKED_PLAYERS = 20`
- **테스트**: `MultiPlayerRelationshipManagerTest.testPerPlayerRelationship()`
- **의존**: 없음

### 179. [관계 시스템 NBT 통합 직렬화]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipState.java`
- **추가**: `writeFullRelationshipNbt(NbtCompound nbt)` — D-141~178의 모든 확장 관계 데이터 통합 NBT 직렬화
- **상수**: `NBT_VERSION_KEY = "rel_version"`, `NBT_VERSION = 2`
- **테스트**: `RelationshipStateTest.testFullNbtSerialization()`
- **의존**: 153, 170

### 180. [관계 시스템 통합 틱]
- **파일**: `src/main/java/dev/aicompanion/mod/relationship/RelationshipSystemIntegrator.java`
- **추가**: `RelationshipSystemIntegrator` 클래스 생성, `tickRelationshipSystem(CompanionEntity companion, long gameTick)` — D-141~179의 모든 관계 모듈 통합 틱
- **상수**: `RELATIONSHIP_TICK_INTERVAL = 20`
- **테스트**: `RelationshipSystemIntegratorTest.testRelationshipSystemTick()`
- **의존**: 141~179

---

## E. 감정 엔진 v2 (181-220)

### 181. [복합 감정 상태 정의]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/CompoundEmotionState.java`
- **추가**: `CompoundEmotionState` 클래스 생성 — 두 감정 조합으로 복합 감정 표현
- **상수**: `enum CompoundEmotion { CONTENT, BATTLE_READY, MELANCHOLY, ANXIOUS, RELIEVED, PEACEFUL }` — HAPPY+TIRED=CONTENT, ALERT+EXCITED=BATTLE_READY, SAD+TIRED=MELANCHOLY
- **테스트**: `CompoundEmotionStateTest.testCompoundEmotionCreation()`
- **의존**: 없음

### 182. [복합 감정 조합 매트릭스]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/CompoundEmotionState.java`
- **추가**: `resolve(EmotionState primary, EmotionState secondary)` — 두 감정 조합으로 복합 감정 결정
- **상수**: `COMPOUND_MATRIX_SIZE = 8`
- **테스트**: `CompoundEmotionStateTest.testCompoundResolution()`
- **의존**: 181

### 183. [복합 감정 행동 영향]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/CompoundEmotionState.java`
- **추가**: `getBehaviorModifier(CompoundEmotion compound)` — 복합 감정별 행동 수정 계수 반환
- **상수**: `CONTENT_SPEED_MODIFIER = 0.9F`, `BATTLE_READY_ATTACK_MODIFIER = 1.2F`, `ANXIOUS_DEFENSE_MODIFIER = 1.3F`
- **테스트**: `CompoundEmotionStateTest.testBehaviorModifier()`
- **의존**: 182

### 184. [감정 전염 — 플레이어 전투 활동]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionContagionSystem.java`
- **추가**: `EmotionContagionSystem` 클래스 생성, `onPlayerCombatActivity(boolean playerInCombat, int playerKills)` — 플레이어 전투 시 동반자 감정 영향
- **상수**: `COMBAT_CONTAGION_ALERT_THRESHOLD = 1`, `COMBAT_CONTAGION_EXCITED_KILLS = 3`
- **테스트**: `EmotionContagionSystemTest.testCombatContagion()`
- **의존**: 없음

### 185. [감정 전염 — 플레이어 채굴 활동]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionContagionSystem.java`
- **추가**: `onPlayerMiningActivity(int blocksMinedRecently)` — 플레이어 활발한 채굴 시 동반자 감정 영향
- **상수**: `MINING_ACTIVE_THRESHOLD = 10`, `MINING_CONTAGION_EMOTION = EmotionState.EXCITED`
- **테스트**: `EmotionContagionSystemTest.testMiningContagion()`
- **의존**: 184

### 186. [감정 기억 시스템 — 트리거 기록]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionalMemory.java`
- **추가**: `EmotionalMemory` 클래스 생성, `recordEmotionalTrigger(EmotionState emotion, String triggerType, BlockPos location)` — 감정 트리거 기록
- **상수**: `MAX_EMOTIONAL_MEMORIES = 100`, `EMOTIONAL_MEMORY_EXPIRE_TICKS = 144000`
- **테스트**: `EmotionalMemoryTest.testTriggerRecording()`
- **의존**: 없음

### 187. [감정 기억 기반 선제 반응]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionalMemory.java`
- **추가**: `getEmotionalAssociation(BlockPos location)` — 특정 위치에서 과거 감정 기억 조회 (예: 전투 장소→ALERT)
- **상수**: `ASSOCIATION_RADIUS = 20`
- **테스트**: `EmotionalMemoryTest.testLocationEmotionalAssociation()`
- **의존**: 186

### 188. [감정 기반 유휴 행동 선택]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionIdleBehaviorSelector.java`
- **추가**: `EmotionIdleBehaviorSelector` 클래스 생성, `selectIdleBehavior(EmotionState emotion)` — 감정별 유휴 행동 코드 반환
- **상수**: `IDLE_HAPPY_BEHAVIOR = "idle.wander_hum"`, `IDLE_SAD_BEHAVIOR = "idle.sit_quiet"`, `IDLE_BORED_BEHAVIOR = "idle.explore"`, `IDLE_TIRED_BEHAVIOR = "idle.rest"`
- **테스트**: `EmotionIdleBehaviorSelectorTest.testIdleBehaviorByEmotion()`
- **의존**: 없음

### 189. [감정 유휴 행동 지속 시간]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionIdleBehaviorSelector.java`
- **추가**: `getIdleBehaviorDuration(EmotionState emotion)` — 감정별 유휴 행동 지속 틱 반환
- **상수**: `IDLE_DURATION_HAPPY = 400`, `IDLE_DURATION_SAD = 800`, `IDLE_DURATION_BORED = 200`
- **테스트**: `EmotionIdleBehaviorSelectorTest.testIdleBehaviorDuration()`
- **의존**: 188

### 190. [무드 사이클 — 하루 주기 시뮬레이션]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/MoodCycleSimulator.java`
- **추가**: `MoodCycleSimulator` 클래스 생성, `getBaselineMood(long worldTimeTicks)` — 시간대별 기본 무드 반환 (아침=CALM, 낮=HAPPY, 저녁=TIRED, 밤=AFRAID/ALERT)
- **상수**: `MORNING_START = 0`, `NOON_START = 6000`, `EVENING_START = 12000`, `NIGHT_START = 13000`
- **테스트**: `MoodCycleSimulatorTest.testTimeBasedMood()`
- **의존**: 없음

### 191. [무드 사이클 전이 블렌딩]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/MoodCycleSimulator.java`
- **추가**: `blendMoodTransition(EmotionState from, EmotionState to, float progress)` — 시간대 전환 시 부드러운 감정 블렌딩
- **상수**: `TRANSITION_DURATION_TICKS = 600`
- **테스트**: `MoodCycleSimulatorTest.testMoodTransitionBlending()`
- **의존**: 190

### 192. [스트레스 누적 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/StressAccumulator.java`
- **추가**: `StressAccumulator` 클래스 생성, `addStress(float amount, String source)` — 전투/위험 상황 스트레스 누적
- **상수**: `MAX_STRESS = 100.0F`, `COMBAT_STRESS_PER_HIT = 5.0F`, `DANGER_STRESS_RATE = 0.5F`
- **테스트**: `StressAccumulatorTest.testStressAccumulation()`
- **의존**: 없음

### 193. [스트레스 자연 감소]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/StressAccumulator.java`
- **추가**: `decayStress(long peacefulTicks)` — 평화로운 시간 경과에 따른 스트레스 자연 감소
- **상수**: `STRESS_DECAY_RATE = 0.1F`, `STRESS_DECAY_START_TICKS = 200`
- **테스트**: `StressAccumulatorTest.testStressDecay()`
- **의존**: 192

### 194. [감정 안정성 지수]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionalStabilityIndex.java`
- **추가**: `EmotionalStabilityIndex` 클래스 생성, `calculateStability(List<EmotionState> recentEmotions)` — 최근 감정 변화 빈도 기반 안정성 점수 (0.0=불안정, 1.0=안정)
- **상수**: `STABILITY_WINDOW_SIZE = 20`, `STABILITY_HIGH_THRESHOLD = 0.8F`
- **테스트**: `EmotionalStabilityIndexTest.testStabilityCalculation()`
- **의존**: 없음

### 195. [감정 전이 스무딩]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionTransitionSmoother.java`
- **추가**: `EmotionTransitionSmoother` 클래스 생성, `smoothTransition(EmotionState current, EmotionState target, long elapsedTicks)` — 감정 즉각 전환 방지, 점진적 전이
- **상수**: `MIN_TRANSITION_TICKS = 40`, `MAX_TRANSITION_TICKS = 200`
- **테스트**: `EmotionTransitionSmootherTest.testSmoothTransition()`
- **의존**: 없음

### 196. [긴급 감정 전이 바이패스]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionTransitionSmoother.java`
- **추가**: `isEmergencyTransition(EmotionState target)` — AFRAID 등 긴급 감정은 스무딩 우회
- **상수**: `EMERGENCY_EMOTIONS = "AFRAID"`
- **테스트**: `EmotionTransitionSmootherTest.testEmergencyBypass()`
- **의존**: 195

### 197. [감정이 태스크 성능에 미치는 영향]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionPerformanceModifier.java`
- **추가**: `EmotionPerformanceModifier` 클래스 생성, `getPerformanceModifier(EmotionState emotion)` — 감정별 태스크 수행 속도/정확도 수정 계수
- **상수**: `HAPPY_PERFORMANCE = 1.1F`, `SAD_PERFORMANCE = 0.85F`, `EXCITED_PERFORMANCE = 1.15F`, `TIRED_PERFORMANCE = 0.75F`
- **테스트**: `EmotionPerformanceModifierTest.testPerformanceByEmotion()`
- **의존**: 없음

### 198. [감정 기반 파티클 선택]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionParticleSpawner.java`
- **추가**: `selectParticle(EmotionState emotion)` — 감정별 표시 파티클 유형 반환 (기존 클래스 확장)
- **상수**: `PARTICLE_HAPPY = "HEART"`, `PARTICLE_ALERT = "ANGRY_VILLAGER"`, `PARTICLE_EXCITED = "HAPPY_VILLAGER"`, `PARTICLE_SAD = "RAIN"`, `PARTICLE_BORED = "SMOKE"`
- **테스트**: `EmotionParticleSpawnerTest.testParticleSelection()`
- **의존**: 없음

### 199. [복합 감정 파티클 조합]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionParticleSpawner.java`
- **추가**: `selectCompoundParticle(CompoundEmotion compound)` — 복합 감정용 파티클 조합 반환
- **상수**: `PARTICLE_BATTLE_READY = "FLAME"`, `PARTICLE_CONTENT = "NOTE"`
- **테스트**: `EmotionParticleSpawnerTest.testCompoundParticle()`
- **의존**: 181, 198

### 200. [웰빙 점수 종합 계산]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/WellbeingScoreAggregator.java`
- **추가**: `WellbeingScoreAggregator` 클래스 생성, `calculateWellbeing(EmotionState emotion, float stress, float healthPct, float trustLevel)` — 종합 웰빙 점수 0.0~1.0
- **상수**: `WELLBEING_EMOTION_WEIGHT = 0.3F`, `WELLBEING_STRESS_WEIGHT = 0.25F`, `WELLBEING_HEALTH_WEIGHT = 0.25F`, `WELLBEING_TRUST_WEIGHT = 0.2F`
- **테스트**: `WellbeingScoreAggregatorTest.testWellbeingCalculation()`
- **의존**: 192

### 201. [웰빙 점수 행동 영향]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/WellbeingScoreAggregator.java`
- **추가**: `getBehaviorFromWellbeing(float wellbeingScore)` — 웰빙 점수 기반 행동 코드 (높으면 적극적, 낮으면 소극적)
- **상수**: `WELLBEING_HIGH = 0.7F`, `WELLBEING_LOW = 0.3F`
- **테스트**: `WellbeingScoreAggregatorTest.testBehaviorFromWellbeing()`
- **의존**: 200

### 202. [날씨 감정 반응]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/WeatherEmotionTrigger.java`
- **추가**: `WeatherEmotionTrigger` 클래스 생성, `onWeatherChange(String weather)` — 날씨별 감정 반응 (비→SAD 경향, 맑음→HAPPY 경향)
- **상수**: `RAIN_SAD_PROBABILITY = 0.3F`, `CLEAR_HAPPY_PROBABILITY = 0.2F`, `THUNDER_AFRAID_PROBABILITY = 0.5F`
- **테스트**: `WeatherEmotionTriggerTest.testWeatherEmotionReaction()`
- **의존**: 없음

### 203. [휴식/수면 감정 리셋]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionResetHandler.java`
- **추가**: `EmotionResetHandler` 클래스 생성, `onRest(EmotionController controller)` — 휴식/수면 시 감정 CALM으로 리셋 + 스트레스 대폭 감소
- **상수**: `REST_STRESS_REDUCTION = 50.0F`, `REST_EMOTION_RESET_DELAY_TICKS = 100`
- **테스트**: `EmotionResetHandlerTest.testRestReset()`
- **의존**: 192

### 204. [감정 이벤트 충격 가중치]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionImpactWeightCalculator.java`
- **추가**: `EmotionImpactWeightCalculator` 클래스 생성, `calculateImpact(String eventType, float currentStress, float stabilityIndex)` — 이벤트 감정 충격량 계산
- **상수**: `IMPACT_COMBAT_START = 8.0F`, `IMPACT_PLAYER_HURT = 6.0F`, `IMPACT_RARE_FIND = 5.0F`, `IMPACT_TASK_COMPLETE = 3.0F`
- **테스트**: `EmotionImpactWeightCalculatorTest.testImpactCalculation()`
- **의존**: 194

### 205. [감정 이름표 표시]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionStatusEmitter.java`
- **추가**: `getNameplateEmotionCode(EmotionState emotion)` — 이름표에 표시할 감정 코드 반환 (기존 클래스 확장)
- **상수**: `NAMEPLATE_HAPPY = "😊"`, `NAMEPLATE_SAD = "😢"`, `NAMEPLATE_AFRAID = "😨"`, `NAMEPLATE_ALERT = "⚠"`, `NAMEPLATE_TIRED = "😴"`
- **테스트**: `EmotionStatusEmitterTest.testNameplateEmotionCode()`
- **의존**: 없음

### 206. [감정 이름표 색상 코드]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionStatusEmitter.java`
- **추가**: `getNameplateColor(EmotionState emotion)` — 감정별 이름표 색상 코드 반환
- **상수**: `COLOR_HAPPY = "GREEN"`, `COLOR_SAD = "GRAY"`, `COLOR_AFRAID = "RED"`, `COLOR_ALERT = "YELLOW"`, `COLOR_CALM = "WHITE"`
- **테스트**: `EmotionStatusEmitterTest.testNameplateColor()`
- **의존**: 205

### 207. [감정 히스토리 버퍼]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionHistoryBuffer.java`
- **추가**: `EmotionHistoryBuffer` 클래스 생성, `record(EmotionState state, long tick)` — 감정 변화 이력 버퍼링, `getHistory(int count)` — 최근 N개 이력 반환
- **상수**: `MAX_HISTORY_SIZE = 100`
- **테스트**: `EmotionHistoryBufferTest.testHistoryRecordAndRetrieval()`
- **의존**: 없음

### 208. [감정 이력 패턴 분석]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionHistoryBuffer.java`
- **추가**: `analyzePattern()` — 감정 이력에서 패턴(자주 반복되는 전이/오래 지속되는 감정) 분석
- **상수**: `PATTERN_MIN_OCCURRENCES = 3`
- **테스트**: `EmotionHistoryBufferTest.testPatternAnalysis()`
- **의존**: 207

### 209. [감정 회복력 성장]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionalResilienceTracker.java`
- **추가**: `EmotionalResilienceTracker` 클래스 생성, `buildResilience(String triggerType, int exposureCount)` — 같은 트리거 반복 노출 시 감정 충격 감소 (적응)
- **상수**: `RESILIENCE_GROWTH_RATE = 0.05F`, `MAX_RESILIENCE = 0.8F`
- **테스트**: `EmotionalResilienceTrackerTest.testResilienceGrowth()`
- **의존**: 없음

### 210. [회복력 기반 충격 감쇠]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionalResilienceTracker.java`
- **추가**: `getReducedImpact(float baseImpact, String triggerType)` — 회복력에 따른 감정 충격 감쇠 반환
- **상수**: 없음 (209 상수 재사용)
- **테스트**: `EmotionalResilienceTrackerTest.testImpactReduction()`
- **의존**: 209

### 211. [감정 민감도 설정]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionSensitivityConfig.java`
- **추가**: `EmotionSensitivityConfig` 클래스 생성, `setSensitivity(float level)`, `getSensitivity()` — 전체 감정 민감도 0.0~2.0 설정
- **상수**: `DEFAULT_SENSITIVITY = 1.0F`, `MIN_SENSITIVITY = 0.0F`, `MAX_SENSITIVITY = 2.0F`
- **테스트**: `EmotionSensitivityConfigTest.testSensitivityRange()`
- **의존**: 없음

### 212. [성격별 감정 민감도 조정]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionSensitivityConfig.java`
- **추가**: `adjustByPersonality(PersonalityType personality)` — 성격 유형별 감정 민감도 자동 조정
- **상수**: `BRAVE_SENSITIVITY = 0.7F`, `CAUTIOUS_SENSITIVITY = 1.3F`, `CURIOUS_SENSITIVITY = 1.0F`, `LOYAL_SENSITIVITY = 1.1F`
- **테스트**: `EmotionSensitivityConfigTest.testPersonalitySensitivity()`
- **의존**: 211

### 213. [감정 디버그 로깅]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionDebugLogger.java`
- **추가**: `EmotionDebugLogger` 클래스 생성, `logTransition(EmotionState from, EmotionState to, String trigger, float impact)` — 감정 전이 디버그 로그
- **상수**: `DEBUG_LOG_ENABLED_KEY = "emotion.debug"`, `MAX_DEBUG_ENTRIES = 500`
- **테스트**: `EmotionDebugLoggerTest.testTransitionLogging()`
- **의존**: 없음

### 214. [감정 디버그 리포트 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionDebugLogger.java`
- **추가**: `generateDebugReport()` — 감정 디버그 로그 요약 리포트 (전이 횟수/가장 빈번한 감정/평균 지속시간)
- **상수**: 없음
- **테스트**: `EmotionDebugLoggerTest.testDebugReport()`
- **의존**: 213

### 215. [감정 시스템 NBT 직렬화 통합]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionNbtSerializer.java`
- **추가**: `writeFullEmotionNbt(NbtCompound nbt)` — E-181~214의 모든 감정 데이터(복합감정/스트레스/회복력/히스토리) 통합 NBT 저장
- **상수**: `EMOTION_NBT_VERSION = 2`, `NBT_KEY_STRESS = "stress"`, `NBT_KEY_RESILIENCE = "resilience"`, `NBT_KEY_HISTORY = "emotion_history"`
- **테스트**: `EmotionNbtSerializerTest.testFullNbtSerialization()`
- **의존**: 192, 207, 209

### 216. [감정 시스템 NBT 역직렬화 통합]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionNbtSerializer.java`
- **추가**: `readFullEmotionNbt(NbtCompound nbt)` — 통합 NBT 데이터에서 모든 감정 상태 복원
- **상수**: 없음 (215 상수 재사용)
- **테스트**: `EmotionNbtSerializerTest.testFullNbtDeserialization()`
- **의존**: 215

### 217. [하루 평균 감정 추적]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionHistoryBuffer.java`
- **추가**: `getDailyEmotionAverage(long currentTick)` — 하루 동안 가장 많이 경험한 감정 통계
- **상수**: `DAY_TICKS = 24000`
- **테스트**: `EmotionHistoryBufferTest.testDailyEmotionAverage()`
- **의존**: 207

### 218. [감정 상태 알림 코드]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionStatusEmitter.java`
- **추가**: `emitEmotionStatusCode(EmotionState emotion, CompoundEmotion compound)` — 감정 상태 변화 알림 코드 생성
- **상수**: `STATUS_EMOTION_CHANGE = "emotion.change"`, `STATUS_COMPOUND_ACTIVE = "emotion.compound"`
- **테스트**: `EmotionStatusEmitterTest.testEmotionStatusCode()`
- **의존**: 181

### 219. [감정 엔진 v2 틱 통합]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionController.java`
- **추가**: `tickEmotionEngineV2(CompanionEntity companion, long gameTick)` — E-181~218의 모든 감정 v2 모듈 통합 틱 (기존 EmotionController 확장)
- **상수**: `EMOTION_V2_TICK_INTERVAL = 5`
- **테스트**: `EmotionControllerTest.testEmotionEngineV2Tick()`
- **의존**: 181~218

### 220. [감정 시스템 v2 건강 체크]
- **파일**: `src/main/java/dev/aicompanion/mod/ai/emotion/EmotionController.java`
- **추가**: `checkEmotionSystemHealth()` — 감정 시스템 전체 상태 체크 (무한 전이 루프 감지, 메모리 사용량 등)
- **상수**: `TRANSITION_LOOP_THRESHOLD = 20`, `HEALTH_CHECK_INTERVAL_TICKS = 1200`
- **테스트**: `EmotionControllerTest.testEmotionSystemHealthCheck()`
- **의존**: 219

---

## F. 전투 표현력 (221-260)

### 221. [전투 함성 상태 코드]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java`
- **추가**: `emitBattleCry(String enemyType, int enemyCount)` — 전투 개시 시 함성 상태 코드 생성
- **상수**: `BATTLE_CRY_CODE = "combat.battle_cry"`, `BATTLE_CRY_BOSS = "combat.battle_cry_boss"`, `BATTLE_CRY_COOLDOWN_TICKS = 600`
- **테스트**: `CombatDialogueEmitterTest.testBattleCryEmission()`
- **의존**: 없음

### 222. [고통 반응 상태 코드]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java`
- **추가**: `emitPainReaction(float damage, float healthPct)` — 피해 받았을 때 고통 반응 코드
- **상수**: `PAIN_LIGHT_CODE = "combat.pain_light"`, `PAIN_HEAVY_CODE = "combat.pain_heavy"`, `PAIN_CRITICAL_CODE = "combat.pain_critical"`, `HEAVY_DAMAGE_THRESHOLD = 0.2F`
- **테스트**: `CombatDialogueEmitterTest.testPainReaction()`
- **의존**: 없음

### 223. [승리 축하 상태 코드]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatVictoryEmitter.java`
- **추가**: `emitVictoryCelebration(String enemyType, boolean isBoss)` — 적 처치 시 승리 축하 코드
- **상수**: `VICTORY_NORMAL_CODE = "combat.victory"`, `VICTORY_BOSS_CODE = "combat.victory_boss"`, `VICTORY_COOLDOWN_TICKS = 200`
- **테스트**: `CombatVictoryEmitterTest.testVictoryCelebration()`
- **의존**: 없음

### 224. [아슬아슬 생존 반응]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java`
- **추가**: `emitCloseCallReaction(float lowestHealthPct)` — 저체력 생존 후 안도 반응 코드
- **상수**: `CLOSE_CALL_CODE = "combat.close_call"`, `CLOSE_CALL_THRESHOLD = 0.1F`
- **테스트**: `CombatDialogueEmitterTest.testCloseCallReaction()`
- **의존**: 없음

### 225. [킬 스트릭 카운터 + 흥분 에스컬레이션]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatExperienceBragger.java`
- **추가**: `incrementKillStreak()`, `getKillStreakExcitement()` — 연속 처치 시 흥분 코드 에스컬레이션
- **상수**: `STREAK_NORMAL = 1`, `STREAK_GOOD = 3`, `STREAK_GREAT = 5`, `STREAK_LEGENDARY = 10`, `STREAK_TIMEOUT_TICKS = 200`
- **테스트**: `CombatExperienceBraggerTest.testKillStreakEscalation()`
- **의존**: 없음

### 226. [킬 스트릭 만료]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatExperienceBragger.java`
- **추가**: `checkStreakExpiry(long lastKillTick, long currentTick)` — 킬 스트릭 타임아웃 만료 처리
- **상수**: 없음 (225 상수 재사용)
- **테스트**: `CombatExperienceBraggerTest.testStreakExpiry()`
- **의존**: 225

### 227. [죽음 근처 공포 체인]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java`
- **추가**: `emitFearEscalation(float healthPct, int escapeAttempts)` — 체력 감소에 따른 공포 에스컬레이션 코드
- **상수**: `FEAR_LEVEL_1_CODE = "combat.fear_1"`, `FEAR_LEVEL_2_CODE = "combat.fear_2"`, `FEAR_LEVEL_3_CODE = "combat.fear_3"`, `FEAR_LEVEL_1_HP = 0.3F`, `FEAR_LEVEL_2_HP = 0.15F`, `FEAR_LEVEL_3_HP = 0.05F`
- **테스트**: `CombatDialogueEmitterTest.testFearEscalation()`
- **의존**: 없음

### 228. [플레이어 저체력 보호 긴박감]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/ProtectionDialogueEmitter.java`
- **추가**: `emitProtectiveUrgency(float playerHealthPct)` — 플레이어 체력 낮을 때 보호 긴박감 코드
- **상수**: `PROTECT_ALERT_CODE = "combat.protect_alert"`, `PROTECT_URGENT_CODE = "combat.protect_urgent"`, `PROTECT_DESPERATE_CODE = "combat.protect_desperate"`, `PROTECT_ALERT_HP = 0.5F`, `PROTECT_URGENT_HP = 0.25F`
- **테스트**: `ProtectionDialogueEmitterTest.testProtectiveUrgency()`
- **의존**: 없음

### 229. [전투 나레이션 상태 코드 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatNarrationGenerator.java`
- **추가**: `CombatNarrationGenerator` 클래스 생성, `generateNarration(String actionType, String targetName)` — 전투 행동별 나레이션 상태 코드
- **상수**: `NARRATION_ENGAGE = "narration.engage"`, `NARRATION_DODGE = "narration.dodge"`, `NARRATION_BLOCK = "narration.block"`, `NARRATION_RETREAT = "narration.retreat"`
- **테스트**: `CombatNarrationGeneratorTest.testNarrationGeneration()`
- **의존**: 없음

### 230. [무기 꺼내기 상태 코드]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatModeTransitionEmitter.java`
- **추가**: `emitWeaponDraw(String weaponType)` — 무기 장착 시 상태 코드
- **상수**: `WEAPON_DRAW_CODE = "combat.weapon_draw"`, `WEAPON_DRAW_SWORD = "combat.draw_sword"`, `WEAPON_DRAW_BOW = "combat.draw_bow"`
- **테스트**: `CombatModeTransitionEmitterTest.testWeaponDrawEmission()`
- **의존**: 없음

### 231. [방패 올리기 상태 코드]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatModeTransitionEmitter.java`
- **추가**: `emitShieldRaise()` — 방패 올릴 때 상태 코드
- **상수**: `SHIELD_RAISE_CODE = "combat.shield_raise"`
- **테스트**: `CombatModeTransitionEmitterTest.testShieldRaiseEmission()`
- **의존**: 없음

### 232. [회피 시도 상태 코드]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java`
- **추가**: `emitDodgeAttempt(boolean success)` — 회피 시도/성공 상태 코드
- **상수**: `DODGE_SUCCESS_CODE = "combat.dodge_success"`, `DODGE_FAIL_CODE = "combat.dodge_fail"`
- **테스트**: `CombatDialogueEmitterTest.testDodgeAttemptEmission()`
- **의존**: 없음

### 233. [크리티컬 히트 반응]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java`
- **추가**: `emitCriticalHitReaction(boolean isDealer, float damage)` — 크리티컬 히트 가한/받은 반응 코드
- **상수**: `CRIT_DEAL_CODE = "combat.crit_deal"`, `CRIT_RECEIVE_CODE = "combat.crit_receive"`
- **테스트**: `CombatDialogueEmitterTest.testCriticalHitReaction()`
- **의존**: 없음

### 234. [아군 오사 반응]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java`
- **추가**: `emitFriendlyFireReaction(String attackerName, float damage)` — 아군 오사(플레이어가 동반자 공격) 반응 코드
- **상수**: `FRIENDLY_FIRE_CODE = "combat.friendly_fire"`, `FRIENDLY_FIRE_FORGIVE_CODE = "combat.ff_forgive"`
- **테스트**: `CombatDialogueEmitterTest.testFriendlyFireReaction()`
- **의존**: 없음

### 235. [체력 포션 사용 알림]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java`
- **추가**: `emitHealthPotionUse(float healthBefore, float healthAfter)` — 체력 포션 사용 알림 코드
- **상수**: `POTION_USE_CODE = "combat.potion_use"`, `POTION_THANKS_CODE = "combat.potion_thanks"`
- **테스트**: `CombatDialogueEmitterTest.testHealthPotionAnnouncement()`
- **의존**: 없음

### 236. [전투 스탠스 변경 알림]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatModeTransitionEmitter.java`
- **추가**: `emitStanceChange(String fromStance, String toStance)` — 전투 스탠스 변경 상태 코드
- **상수**: `STANCE_CHANGE_CODE = "combat.stance_change"`, `STANCE_AGGRESSIVE_CODE = "combat.stance_aggressive"`, `STANCE_DEFENSIVE_CODE = "combat.stance_defensive"`
- **테스트**: `CombatModeTransitionEmitterTest.testStanceChangeEmission()`
- **의존**: 042

### 237. [타겟 전환 알림]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java`
- **추가**: `emitTargetSwitch(String oldTarget, String newTarget)` — 공격 대상 변경 알림 코드
- **상수**: `TARGET_SWITCH_CODE = "combat.target_switch"`
- **테스트**: `CombatDialogueEmitterTest.testTargetSwitchEmission()`
- **의존**: 없음

### 238. [후퇴 알림]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java`
- **추가**: `emitRetreatAnnouncement(String reason)` — 후퇴 시 알림 코드 + 사유
- **상수**: `RETREAT_CODE = "combat.retreat"`, `RETREAT_LOW_HP_CODE = "combat.retreat_low_hp"`, `RETREAT_OVERWHELMED_CODE = "combat.retreat_overwhelmed"`
- **테스트**: `CombatDialogueEmitterTest.testRetreatAnnouncement()`
- **의존**: 없음

### 239. [집결 호출 상태 코드]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java`
- **추가**: `emitRallyCall(int nearbyAllies)` — 아군 집결 호출 코드
- **상수**: `RALLY_CALL_CODE = "combat.rally"`, `RALLY_COOLDOWN_TICKS = 400`
- **테스트**: `CombatDialogueEmitterTest.testRallyCallEmission()`
- **의존**: 없음

### 240. [전투 요약 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatSummaryGenerator.java`
- **추가**: `CombatSummaryGenerator` 클래스 생성, `generateSummary(int killCount, float damageDealt, float damageTaken, long durationTicks)` — 전투 종료 후 요약 데이터 생성
- **상수**: `SUMMARY_CODE = "combat.summary"`, `SUMMARY_EXCELLENT = "combat.summary_excellent"`, `SUMMARY_TOUGH = "combat.summary_tough"`, `EXCELLENT_DAMAGE_RATIO = 3.0F`
- **테스트**: `CombatSummaryGeneratorTest.testSummaryGeneration()`
- **의존**: 없음

### 241. [전투 요약 등급 평가]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatSummaryGenerator.java`
- **추가**: `rateCombatPerformance(int killCount, float damageTaken, long durationTicks)` — 전투 성과 등급(S/A/B/C/D) 평가
- **상수**: `GRADE_S_THRESHOLD = 0.9F`, `GRADE_A_THRESHOLD = 0.7F`, `GRADE_B_THRESHOLD = 0.5F`, `GRADE_C_THRESHOLD = 0.3F`
- **테스트**: `CombatSummaryGeneratorTest.testPerformanceRating()`
- **의존**: 240

### 242. [전투 하이라이트 기억 기록]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatHighlightRecorder.java`
- **추가**: `CombatHighlightRecorder` 클래스 생성, `recordHighlight(String highlightType, String details, long gameTick)` — 전투 하이라이트(보스 킬/킬스트릭/아슬아슬 생존) 기록
- **상수**: `HIGHLIGHT_BOSS_KILL = "highlight.boss_kill"`, `HIGHLIGHT_STREAK = "highlight.kill_streak"`, `HIGHLIGHT_CLOSE_CALL = "highlight.close_call"`, `MAX_HIGHLIGHTS = 50`
- **테스트**: `CombatHighlightRecorderTest.testHighlightRecording()`
- **의존**: 없음

### 243. [하이라이트 회상 — 대화에서 언급]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatHighlightRecorder.java`
- **추가**: `getRandomHighlight()` — 랜덤 하이라이트 회상 (유휴 대화 소재)
- **상수**: 없음
- **테스트**: `CombatHighlightRecorderTest.testHighlightRecall()`
- **의존**: 242

### 244. [전투 시작 감지 알림]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatModeTransitionEmitter.java`
- **추가**: `emitCombatStart(int enemyCount, String primaryEnemyType)` — 전투 시작 감지 상태 코드
- **상수**: `COMBAT_START_CODE = "combat.start"`, `COMBAT_START_MULTI_CODE = "combat.start_multi"`
- **테스트**: `CombatModeTransitionEmitterTest.testCombatStartEmission()`
- **의존**: 없음

### 245. [전투 종료 감지 알림]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatModeTransitionEmitter.java`
- **추가**: `emitCombatEnd(boolean victory)` — 전투 종료 상태 코드
- **상수**: `COMBAT_END_VICTORY_CODE = "combat.end_victory"`, `COMBAT_END_RETREAT_CODE = "combat.end_retreat"`
- **테스트**: `CombatModeTransitionEmitterTest.testCombatEndEmission()`
- **의존**: 없음

### 246. [적 강도 평가 알림]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java`
- **추가**: `emitThreatAssessment(int enemyCount, boolean hasBoss, float estimatedDifficulty)` — 적 위협 수준 평가 코드
- **상수**: `THREAT_LOW_CODE = "combat.threat_low"`, `THREAT_MEDIUM_CODE = "combat.threat_medium"`, `THREAT_HIGH_CODE = "combat.threat_high"`, `THREAT_EXTREME_CODE = "combat.threat_extreme"`
- **테스트**: `CombatDialogueEmitterTest.testThreatAssessment()`
- **의존**: 없음

### 247. [전투 팁 상태 코드]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java`
- **추가**: `emitCombatTip(String enemyType)` — 적 유형별 전투 팁 코드 (처음 만난 적에게)
- **상수**: `TIP_CREEPER_CODE = "combat.tip_creeper"`, `TIP_ENDERMAN_CODE = "combat.tip_enderman"`, `TIP_SKELETON_CODE = "combat.tip_skeleton"`, `TIP_COOLDOWN_TICKS = 6000`
- **테스트**: `CombatDialogueEmitterTest.testCombatTipEmission()`
- **의존**: 없음

### 248. [피해 누적 경고]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java`
- **추가**: `emitDamageAccumulationWarning(float totalDamageTaken, float maxHealth)` — 누적 피해량 경고 코드
- **상수**: `DAMAGE_WARNING_THRESHOLD = 0.5F`, `DAMAGE_WARNING_CODE = "combat.damage_warning"`
- **테스트**: `CombatDialogueEmitterTest.testDamageAccumulationWarning()`
- **의존**: 없음

### 249. [적 처치 카운트 보고]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatProgressReporter.java`
- **추가**: `reportKillCount(int totalKills, int remainingEnemies)` — 전투 중 처치 수/잔여 적 보고 코드
- **상수**: `KILL_REPORT_CODE = "combat.kill_report"`, `KILL_REPORT_INTERVAL = 3`
- **테스트**: `CombatProgressReporterTest.testKillCountReport()`
- **의존**: 없음

### 250. [적 약점 발견 알림]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java`
- **추가**: `emitWeaknessDiscovery(String enemyType, String weakness)` — 적 약점 발견 알림 코드
- **상수**: `WEAKNESS_DISCOVERY_CODE = "combat.weakness_found"`, `WEAKNESS_FIRE_CODE = "weakness.fire"`, `WEAKNESS_WATER_CODE = "weakness.water"`
- **테스트**: `CombatDialogueEmitterTest.testWeaknessDiscoveryEmission()`
- **의존**: 없음

### 251. [전투 환경 경고]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java`
- **추가**: `emitEnvironmentWarning(String hazardType)` — 전투 중 환경 위험(용암/절벽/물) 경고 코드
- **상수**: `ENV_WARNING_LAVA = "combat.env_lava"`, `ENV_WARNING_CLIFF = "combat.env_cliff"`, `ENV_WARNING_WATER = "combat.env_water"`
- **테스트**: `CombatDialogueEmitterTest.testEnvironmentWarning()`
- **의존**: 없음

### 252. [전투 중 응원 상태 코드]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java`
- **추가**: `emitEncouragement(float playerHealthPct, int playerKillStreak)` — 플레이어 전투 응원 코드
- **상수**: `ENCOURAGE_CODE = "combat.encourage"`, `ENCOURAGE_KILL_CODE = "combat.encourage_kill"`, `ENCOURAGE_COOLDOWN_TICKS = 300`
- **테스트**: `CombatDialogueEmitterTest.testEncouragementEmission()`
- **의존**: 없음

### 253. [전투 피로 알림]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatFatigueTracker.java`
- **추가**: `emitFatigueWarning(long combatDurationTicks)` — 장시간 전투 피로 경고 코드
- **상수**: `FATIGUE_WARNING_TICKS = 1200`, `FATIGUE_WARNING_CODE = "combat.fatigue"`, `FATIGUE_SEVERE_TICKS = 2400`, `FATIGUE_SEVERE_CODE = "combat.fatigue_severe"`
- **테스트**: `CombatFatigueTrackerTest.testFatigueWarning()`
- **의존**: 없음

### 254. [크리퍼 경고 음성 트리거]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CreeperAlertEmitter.java`
- **추가**: `emitCreeperAlert(double distance, boolean isCharged)` — 크리퍼 접근 시 긴급 경고 코드
- **상수**: `CREEPER_ALERT_CODE = "combat.creeper_alert"`, `CREEPER_CHARGED_CODE = "combat.creeper_charged"`, `CREEPER_ALERT_DISTANCE = 8.0`
- **테스트**: `CreeperAlertEmitterTest.testCreeperAlert()`
- **의존**: 없음

### 255. [새 적 첫 조우 반응]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/NewEnemyReactionEmitter.java`
- **추가**: `emitNewEnemyReaction(String enemyType, boolean firstEverEncounter)` — 처음 만나는 적 유형 반응 코드
- **상수**: `NEW_ENEMY_CODE = "combat.new_enemy"`, `NEW_ENEMY_CURIOUS_CODE = "combat.new_enemy_curious"`
- **테스트**: `NewEnemyReactionEmitterTest.testNewEnemyReaction()`
- **의존**: 없음

### 256. [적 무리 경고]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/MobGroupDetector.java`
- **추가**: `emitGroupWarning(int groupSize, String primaryType)` — 적 무리 감지 경고 코드
- **상수**: `GROUP_WARNING_CODE = "combat.group_warning"`, `GROUP_SMALL = 3`, `GROUP_LARGE = 6`, `GROUP_HORDE = 10`
- **테스트**: `MobGroupDetectorTest.testGroupWarningEmission()`
- **의존**: 없음

### 257. [전투 사망 직전 상태 코드]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CriticalDangerHandler.java`
- **추가**: `emitNearDeathStatus(float healthPct, int remainingEnemies)` — 사망 직전 상태 코드
- **상수**: `NEAR_DEATH_CODE = "combat.near_death"`, `NEAR_DEATH_THRESHOLD = 0.05F`
- **테스트**: `CriticalDangerHandlerTest.testNearDeathStatus()`
- **의존**: 없음

### 258. [전투 패배 상태 코드]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDefeatEmitter.java`
- **추가**: `emitDefeatStatus(String causeEntity)` — 전투 패배(사망) 시 상태 코드
- **상수**: `DEFEAT_CODE = "combat.defeat"`, `DEFEAT_REVENGE_CODE = "combat.defeat_revenge"`
- **테스트**: `CombatDefeatEmitterTest.testDefeatStatus()`
- **의존**: 없음

### 259. [전리품 보고 상태 코드]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/LootReportEmitter.java`
- **추가**: `emitLootReport(int itemCount, boolean hasRareItem)` — 전리품 수집 보고 코드
- **상수**: `LOOT_REPORT_CODE = "combat.loot_report"`, `LOOT_RARE_CODE = "combat.loot_rare"`, `RARE_ITEM_THRESHOLD = 1`
- **테스트**: `LootReportEmitterTest.testLootReportEmission()`
- **의존**: 없음

### 260. [전투 표현력 통합 틱]
- **파일**: `src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java`
- **추가**: `tickCombatExpressions(CompanionEntity companion, long gameTick)` — F-221~259의 모든 전투 표현 모듈 통합 틱
- **상수**: `COMBAT_EXPRESSION_TICK_INTERVAL = 5`
- **테스트**: `CombatDialogueEmitterTest.testCombatExpressionsTick()`
- **의존**: 221~259

---

## G. NLU 문맥 이해 v2 (261-300)

### 261. [복합 명령 분리 기초]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/CompoundCommandSplitter.java`
- **추가**: `splitCommands(String playerMessage)` — "이거 캐고 저거 지어" → 두 개의 개별 명령으로 분리 (기존 클래스 확장)
- **상수**: `COMPOUND_SEPARATORS_CODE = "nlu.separators"`, `MAX_COMPOUND_COMMANDS = 5`
- **테스트**: `CompoundCommandSplitterTest.testCompoundSplit()`
- **의존**: 없음

### 262. [복합 명령 순서 결정]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/CompoundCommandSplitter.java`
- **추가**: `determineExecutionOrder(List<String> commands)` — 분리된 명령의 실행 순서 결정 (의존성 분석)
- **상수**: `ORDER_SEQUENTIAL = "order.sequential"`, `ORDER_PARALLEL = "order.parallel"`
- **테스트**: `CompoundCommandSplitterTest.testExecutionOrder()`
- **의존**: 261

### 263. [대명사 해석 — 최근 컨텍스트]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/context/ConversationReferenceResolver.java`
- **추가**: `resolvePronoun(String pronoun, List<String> recentContext)` — "그거 더 캐" → 마지막 채굴 아이템으로 대명사 해석
- **상수**: `PRONOUN_THIS = "이거"`, `PRONOUN_THAT = "그거"`, `PRONOUN_IT = "저거"`, `MAX_CONTEXT_LOOKBACK = 5`
- **테스트**: `ConversationReferenceResolverTest.testPronounResolution()`
- **의존**: 없음

### 264. [대명사 해석 — 대상 추론]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/context/ConversationReferenceResolver.java`
- **추가**: `inferReferent(String pronoun, String lastAction, String lastTarget)` — 대명사가 가리키는 대상 추론
- **상수**: `REFERENT_CONFIDENCE_THRESHOLD = 0.6F`
- **테스트**: `ConversationReferenceResolverTest.testReferentInference()`
- **의존**: 263

### 265. [암시적 명령 감지 — 플레이어 활동 감시]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/context/ImplicitIntentInferrer.java`
- **추가**: `inferFromPlayerActivity(String playerActivity, float trustLevel)` — 플레이어 채굴 시작 → 동반자 도움 암시적 명령 감지
- **상수**: `IMPLICIT_MINING_ASSIST = "implicit.mining_assist"`, `IMPLICIT_COMBAT_ASSIST = "implicit.combat_assist"`, `IMPLICIT_TRUST_THRESHOLD = 60.0F`
- **테스트**: `ImplicitIntentInferrerTest.testImplicitMiningAssist()`
- **의존**: 없음

### 266. [암시적 명령 확인 요청]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/context/ImplicitIntentInferrer.java`
- **추가**: `shouldConfirmImplicit(float confidence, float trustLevel)` — 암시적 명령 확신도 낮을 때 확인 요청 여부
- **상수**: `CONFIRM_THRESHOLD = 0.5F`, `AUTO_EXECUTE_THRESHOLD = 0.8F`
- **테스트**: `ImplicitIntentInferrerTest.testConfirmationDecision()`
- **의존**: 265

### 267. [대화 수정 핸들링]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ConversationRepairHandler.java`
- **추가**: `ConversationRepairHandler` 클래스 생성, `detectRepair(String playerMessage)` — "아니 그게 아니라" → 이전 해석 취소 감지
- **상수**: `REPAIR_INDICATOR_CODE = "nlu.repair_detect"`, `REPAIR_CONFIDENCE = 0.7F`
- **테스트**: `ConversationRepairHandlerTest.testRepairDetection()`
- **의존**: 없음

### 268. [수정 후 재해석]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ConversationRepairHandler.java`
- **추가**: `reinterpretAfterRepair(String correctionMessage, String previousInterpretation)` — 수정 후 새 해석 시도
- **상수**: `REINTERPRET_MAX_ATTEMPTS = 2`
- **테스트**: `ConversationRepairHandlerTest.testReinterpretation()`
- **의존**: 267

### 269. [축약어/줄임말 확장]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/AbbreviationExpander.java`
- **추가**: `AbbreviationExpander` 클래스 생성, `expand(String input)` — "다이아"→"다이아몬드", "석탄"→"석탄", "옵시"→"흑요석" 등 축약어 확장
- **상수**: `MAX_ABBREVIATIONS = 100`
- **테스트**: `AbbreviationExpanderTest.testAbbreviationExpansion()`
- **의존**: 없음

### 270. [명령 확인 요청 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/CommandConfirmationGenerator.java`
- **추가**: `CommandConfirmationGenerator` 클래스 생성, `generateConfirmation(String interpretedCommand, float confidence)` — 명령 해석 결과 확인 요청 코드 생성
- **상수**: `CONFIRM_CODE = "nlu.confirm"`, `CONFIRM_THRESHOLD = 0.6F`
- **테스트**: `CommandConfirmationGeneratorTest.testConfirmationGeneration()`
- **의존**: 없음

### 271. [취소/실행취소 인텐트 감지]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/UndoRedoDetector.java`
- **추가**: `UndoRedoDetector` 클래스 생성, `detectUndoRedo(String playerMessage)` — "취소해", "되돌려", "다시 해" 등 취소/재실행 인텐트 감지
- **상수**: `UNDO_INTENT_CODE = "nlu.undo"`, `REDO_INTENT_CODE = "nlu.redo"`
- **테스트**: `UndoRedoDetectorTest.testUndoRedoDetection()`
- **의존**: 없음

### 272. [조건부 명령 파싱]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ConditionalCommandParser.java`
- **추가**: `parseCondition(String playerMessage)` — "비 오면 집에 가" → 조건(비)+행동(집에 가) 분리 (기존 클래스 확장)
- **상수**: `CONDITION_WEATHER = "condition.weather"`, `CONDITION_TIME = "condition.time"`, `CONDITION_HEALTH = "condition.health"`
- **테스트**: `ConditionalCommandParserTest.testConditionParsing()`
- **의존**: 없음

### 273. [조건 평가기]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ConditionalCommandParser.java`
- **추가**: `evaluateCondition(String conditionType, String conditionValue, Object currentState)` — 조건 충족 여부 평가
- **상수**: 없음 (272 상수 재사용)
- **테스트**: `ConditionalCommandParserTest.testConditionEvaluation()`
- **의존**: 272

### 274. [순차 명령 체이닝]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/SequentialCommandChainer.java`
- **추가**: `SequentialCommandChainer` 클래스 생성, `chainCommands(List<String> commands)` — 순차 명령 체인 생성 (다음 명령은 이전 완료 후 실행)
- **상수**: `MAX_CHAIN_LENGTH = 10`, `CHAIN_TIMEOUT_TICKS = 12000`
- **테스트**: `SequentialCommandChainerTest.testCommandChaining()`
- **의존**: 261

### 275. [명령 수식어 추출]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/CommandModifierExtractor.java`
- **추가**: `CommandModifierExtractor` 클래스 생성, `extractModifier(String playerMessage)` — "빨리 캐", "조심히 가" 등 수식어(빠르게/천천히/조심히) 추출
- **상수**: `MODIFIER_FAST = "modifier.fast"`, `MODIFIER_SLOW = "modifier.slow"`, `MODIFIER_CAREFUL = "modifier.careful"`
- **테스트**: `CommandModifierExtractorTest.testModifierExtraction()`
- **의존**: 없음

### 276. [수식어 행동 영향 적용]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/CommandModifierExtractor.java`
- **추가**: `applyModifier(String modifier)` — 수식어에 따른 행동 파라미터 수정 (속도/주의도)
- **상수**: `FAST_SPEED_MULTIPLIER = 1.3F`, `CAREFUL_SPEED_MULTIPLIER = 0.7F`, `CAREFUL_ACCURACY_BONUS = 0.2F`
- **테스트**: `CommandModifierExtractorTest.testModifierApplication()`
- **의존**: 275

### 277. [부정 핸들링 — 금지 명령]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/NegationDetector.java`
- **추가**: `detectNegation(String playerMessage)` — "그거 하지 마", "캐지 마" 등 부정/금지 명령 감지 (기존 클래스 확장)
- **상수**: `NEGATION_CODE = "nlu.negation"`, `NEGATION_STOP_CODE = "nlu.negation_stop"`
- **테스트**: `NegationDetectorTest.testNegationDetection()`
- **의존**: 없음

### 278. [부정 대상 추출]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/NegationDetector.java`
- **추가**: `extractNegatedAction(String playerMessage)` — 부정된 행동(캐지 마 → 채굴 중지) 추출
- **상수**: 없음
- **테스트**: `NegationDetectorTest.testNegatedActionExtraction()`
- **의존**: 277

### 279. [수량 수식어 파싱]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/QuantityParser.java`
- **추가**: `parseRelativeQuantity(String expression)` — "좀 더", "많이", "조금만" 등 상대적 수량 파싱 (기존 클래스 확장)
- **상수**: `QUANTITY_A_BIT = 0.3F`, `QUANTITY_MORE = 0.5F`, `QUANTITY_A_LOT = 1.0F`, `QUANTITY_LESS = -0.3F`
- **테스트**: `QuantityParserTest.testRelativeQuantityParsing()`
- **의존**: 없음

### 280. [상대 수량 절대값 변환]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/QuantityParser.java`
- **추가**: `resolveToAbsolute(float relativeQuantity, int currentAmount, String itemType)` — 상대적 수량을 절대값으로 변환 ("좀 더" + 현재 10개 → 3개 추가)
- **상수**: `DEFAULT_MORE_AMOUNT = 5`, `DEFAULT_LESS_AMOUNT = 3`
- **테스트**: `QuantityParserTest.testRelativeToAbsoluteConversion()`
- **의존**: 279

### 281. [위치 추론 — 컨텍스트 기반]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java`
- **추가**: `inferLocation(String expression, BlockPos playerPos, MemorySystem memory)` — "저기", "여기", "집" 등 위치 표현 컨텍스트 기반 해석 (기존 클래스 확장)
- **상수**: `LOCATION_HERE_RADIUS = 3`, `LOCATION_THERE_DISTANCE = 20`
- **테스트**: `ContextResolverTest.testLocationInference()`
- **의존**: 없음

### 282. [시간 기반 명령 파싱]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/TimeExpressionCommandParser.java`
- **추가**: `parseTimeCommand(String playerMessage)` — "아침에 캐", "밤에 집에 가" 등 시간 조건 명령 파싱 (기존 클래스 확장)
- **상수**: `TIME_MORNING_TICKS = 0`, `TIME_NOON_TICKS = 6000`, `TIME_EVENING_TICKS = 12000`, `TIME_NIGHT_TICKS = 13000`
- **테스트**: `TimeExpressionCommandParserTest.testTimeCommandParsing()`
- **의존**: 없음

### 283. [시간 조건 대기 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/TimeExpressionCommandParser.java`
- **추가**: `shouldWaitForTime(long targetTick, long currentWorldTick)` — 시간 조건 충족 대기 판단
- **상수**: `TIME_TOLERANCE_TICKS = 500`
- **테스트**: `TimeExpressionCommandParserTest.testTimeWaitDecision()`
- **의존**: 282

### 284. [긴급도 추론 — 긴급 단어]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/UrgencyExtractor.java`
- **추가**: `inferUrgency(String playerMessage)` — "빨리!", "급해", "위험해" 등 긴급도 추론 (기존 클래스 확장)
- **상수**: `URGENCY_CRITICAL = 3`, `URGENCY_HIGH = 2`, `URGENCY_NORMAL = 1`, `URGENCY_LOW = 0`
- **테스트**: `UrgencyExtractorTest.testUrgencyInference()`
- **의존**: 없음

### 285. [긴급도 기반 실행 우선순위]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/UrgencyExtractor.java`
- **추가**: `getExecutionPriority(int urgencyLevel)` — 긴급도에 따른 태스크 실행 우선순위 반환
- **상수**: `PRIORITY_IMMEDIATE = 0`, `PRIORITY_HIGH = 1`, `PRIORITY_NORMAL = 5`, `PRIORITY_LOW = 10`
- **테스트**: `UrgencyExtractorTest.testExecutionPriority()`
- **의존**: 284

### 286. [반복 명령 감지 — 중복 실행 방지]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/RepeatCommandDetector.java`
- **추가**: `isDuplicateExecution(String command, long lastExecutionTick, long currentTick)` — 최근 실행된 동일 명령 중복 방지
- **상수**: `DUPLICATE_WINDOW_TICKS = 100`, `DUPLICATE_SIMILARITY_THRESHOLD = 0.9F`
- **테스트**: `RepeatCommandDetectorTest.testDuplicateExecutionPrevention()`
- **의존**: 없음

### 287. [모호한 명령 해명 코드 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/context/ClarificationGenerator.java`
- **추가**: `generateClarification(String ambiguousCommand, List<String> possibleInterpretations)` — 모호한 명령에 대한 해명 요청 코드 생성 (기존 클래스 확장)
- **상수**: `CLARIFY_CODE = "nlu.clarify"`, `MAX_INTERPRETATIONS = 3`
- **테스트**: `ClarificationGeneratorTest.testClarificationGeneration()`
- **의존**: 없음

### 288. [해명 응답 매칭]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/context/ClarificationGenerator.java`
- **추가**: `matchClarificationResponse(String response, List<String> interpretations)` — 플레이어 해명 응답을 가능한 해석과 매칭
- **상수**: `MATCH_THRESHOLD = 0.5F`
- **테스트**: `ClarificationGeneratorTest.testClarificationResponseMatch()`
- **의존**: 287

### 289. [명령 자동완성 제안]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/CommandCompletionSuggester.java`
- **추가**: `CommandCompletionSuggester` 클래스 생성, `suggestCompletion(String partialCommand, List<String> recentCommands)` — 부분 명령에 대한 자동완성 제안
- **상수**: `MAX_SUGGESTIONS = 3`, `COMPLETION_CONFIDENCE_MIN = 0.4F`
- **테스트**: `CommandCompletionSuggesterTest.testCompletionSuggestion()`
- **의존**: 없음

### 290. [미완성 명령 처리]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/IncompleteSentenceHandler.java`
- **추가**: `handleIncomplete(String partialMessage, List<String> conversationHistory)` — 미완성 문장에서 의도 추론 시도 (기존 클래스 확장)
- **상수**: `INCOMPLETE_CONFIDENCE_THRESHOLD = 0.3F`
- **테스트**: `IncompleteSentenceHandlerTest.testIncompleteHandling()`
- **의존**: 없음

### 291. [컨텍스트 윈도우 관리]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/NluContextWindowManager.java`
- **추가**: `NluContextWindowManager` 클래스 생성, `updateWindow(String message, long tick)` — NLU 문맥 윈도우에 메시지 추가
- **상수**: `CONTEXT_WINDOW_SIZE = 10`, `CONTEXT_WINDOW_EXPIRE_TICKS = 1200`
- **테스트**: `NluContextWindowManagerTest.testWindowUpdate()`
- **의존**: 없음

### 292. [컨텍스트 윈도우 조회]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/NluContextWindowManager.java`
- **추가**: `getRelevantContext(String currentMessage)` — 현재 메시지와 관련된 최근 컨텍스트 반환
- **상수**: `RELEVANCE_THRESHOLD = 0.3F`
- **테스트**: `NluContextWindowManagerTest.testRelevantContextRetrieval()`
- **의존**: 291

### 293. [NLU 파이프라인 피드백 기록]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/NluFeedbackTracker.java`
- **추가**: `recordFeedback(String originalMessage, String interpretedIntent, boolean correct)` — NLU 해석 정확도 피드백 기록 (기존 클래스 확장)
- **상수**: `MAX_FEEDBACK_RECORDS = 200`
- **테스트**: `NluFeedbackTrackerTest.testFeedbackRecording()`
- **의존**: 없음

### 294. [NLU 정확도 리포트 생성]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/NluFeedbackTracker.java`
- **추가**: `generateAccuracyReport()` — 인텐트별 NLU 정확도 리포트 생성
- **상수**: 없음
- **테스트**: `NluFeedbackTrackerTest.testAccuracyReport()`
- **의존**: 293

### 295. [방향 표현 파싱 확장]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/DirectionExpressionParser.java`
- **추가**: `parseRelativeDirection(String expression, float playerYaw)` — "왼쪽", "뒤에", "앞으로" 등 상대적 방향 파싱 (기존 클래스 확장)
- **상수**: `DIRECTION_FORWARD = "direction.forward"`, `DIRECTION_BACKWARD = "direction.backward"`, `DIRECTION_LEFT = "direction.left"`, `DIRECTION_RIGHT = "direction.right"`
- **테스트**: `DirectionExpressionParserTest.testRelativeDirectionParsing()`
- **의존**: 없음

### 296. [감탄사/느낌표 의도 추론]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/ExclamationParser.java`
- **추가**: `inferFromExclamation(String exclamation)` — "와!", "으악!", "오!" 등 감탄사에서 의도/감정 추론 (기존 클래스 확장)
- **상수**: `EXCL_SURPRISE = "excl.surprise"`, `EXCL_FEAR = "excl.fear"`, `EXCL_JOY = "excl.joy"`
- **테스트**: `ExclamationParserTest.testExclamationInference()`
- **의존**: 없음

### 297. [대상 참조 해석 — 시야 기반]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/TargetReferenceParser.java`
- **추가**: `resolveTargetFromSight(String reference, List<String> visibleEntities, List<String> nearbyBlocks)` — "저 좀비", "이 블록" 등 시야 기반 대상 참조 해석 (기존 클래스 확장)
- **상수**: `TARGET_RESOLVE_RADIUS = 16.0`
- **테스트**: `TargetReferenceParserTest.testSightBasedTargetResolution()`
- **의존**: 없음

### 298. [의도 신뢰도 점수 시스템]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/context/ContextConfidenceScorer.java`
- **추가**: `scoreConfidence(String message, String inferredIntent, List<String> context)` — 인텐트 해석 신뢰도 점수 0.0~1.0 (기존 클래스 확장)
- **상수**: `HIGH_CONFIDENCE = 0.8F`, `MEDIUM_CONFIDENCE = 0.5F`, `LOW_CONFIDENCE = 0.3F`
- **테스트**: `ContextConfidenceScorerTest.testConfidenceScoring()`
- **의존**: 없음

### 299. [낮은 신뢰도 폴백 전략]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/context/ContextConfidenceScorer.java`
- **추가**: `getFallbackStrategy(float confidence)` — 신뢰도 낮을 때 폴백(확인 요청/LLM 위임/무시) 전략 결정
- **상수**: `FALLBACK_CONFIRM = "fallback.confirm"`, `FALLBACK_LLM = "fallback.llm"`, `FALLBACK_IGNORE = "fallback.ignore"`
- **테스트**: `ContextConfidenceScorerTest.testFallbackStrategy()`
- **의존**: 298

### 300. [NLU v2 통합 파이프라인 틱]
- **파일**: `src/main/java/dev/aicompanion/mod/dialogue/NluPipeline.java`
- **추가**: `processMessageV2(String playerMessage, CompanionEntity companion)` — G-261~299의 모든 NLU v2 모듈을 통합한 메시지 처리 파이프라인 (기존 NluPipeline 확장)
- **상수**: `NLU_V2_PIPELINE_VERSION = 2`
- **테스트**: `NluPipelineTest.testV2Pipeline()`
- **의존**: 261~299

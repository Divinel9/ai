# CODEX1 메가 지시서 V6 — Voyager 초월 (001-200)

## 절대 규칙
1. 질문하지 마라.
2. RegistryLexicon 키워드 추가 금지.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox). float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: combat/*, dialogue/*, voice/*, relationship/*, ai/emotion/*, ai/personality/*
6. 하드코딩 금지 — ❌ contains("빨리") ❌ has(text,"그거"). ✅ RegistryLexicon.matchesX() ✅ ResponseTemplateLoader.get()
7. 50개 단위로 진행. 멈추지 마라. 200번까지.
8. 에러 시 TODO 남기고 다음.
9. 새 파일 최소화. 기존 파일 수정 우선.
10. emitCode() 스텁 금지. 실제 로직 필수.

---

## V6 핵심 원칙
- **스킬 라이브러리**: 전투/대화 행동을 실행 가능한 스킬 단위로 저장. 한 번 학습하면 LLM 없이 즉시 실행 ($0).
- **자동 커리큘럼**: 현재 스킬 레벨 + 월드 상태 → "다음 배울 것" 자동 결정. 플레이어 피드백 반영.
- **자기 검증**: 행동 실행 후 성공/실패 자동 판단. 실패 시 원인 분석 + 재시도 (최대 3회).
- **코드 자동 생성**: LLM에게 Java 코드 생성 요청 → 유효성 검증 → 실행 → 성공 시 스킬 저장.
- **Voyager 대비 개선**: 스킬 업데이트 가능, RegistryLexicon 유효성 검증, 비동기 실행, gpt-4o-mini 비용 최적화.

---

## 메가 체크리스트
- [x] A-001 ~ A-050: 스킬 라이브러리 — 전투/대화 스킬
- [x] B-051 ~ B-090: 자동 커리큘럼 — 대화/전투 영역
- [x] C-091 ~ C-130: 자기 검증 — 전투/대화
- [x] D-131 ~ D-160: 코드 자동 생성 — LLM 기반
- [x] E-161 ~ E-180: 감정/관계 기반 학습
- [x] F-181 ~ F-200: 음성/대화 스킬 진화

---

## A. 스킬 라이브러리 — 전투/대화 스킬 (001-050)

### 001. SkillLibrary — 코어 클래스 생성
- **파일**: dialogue/skill/SkillLibrary.java
- **작업**: 스킬 저장/검색/실행을 관리하는 중앙 클래스. Map<String, Skill> skillMap 필드. registerSkill(), getSkill(), executeSkill() 메서드. 싱글턴 패턴.
- **상수**: `MAX_SKILLS = 500`
- **의존**: 없음

### 002. Skill — 스킬 인터페이스 정의
- **파일**: dialogue/skill/Skill.java
- **작업**: 인터페이스 정의. String getName(), String getDescription(), SkillCategory getCategory(), boolean execute(CompanionEntity, SkillContext), int getVersion(). 스킬 = 실행 가능한 행동 단위.
- **상수**: 없음
- **의존**: 없음

### 003. SkillCategory — 스킬 분류 enum
- **파일**: dialogue/skill/SkillCategory.java
- **작업**: enum 정의 — COMBAT, DIALOGUE, BUILDING, MINING, FARMING, TRADING, UTILITY. 각 카테고리별 설명 문자열 포함.
- **상수**: 없음
- **의존**: 없음

### 004. SkillContext — 스킬 실행 컨텍스트
- **파일**: dialogue/skill/SkillContext.java
- **작업**: 스킬 실행에 필요한 정보 번들. 대상 엔티티, 목표 위치, 아이템 목록, 파라미터 Map<String, Object>. 불변 객체.
- **상수**: 없음
- **의존**: 없음

### 005. SkillResult — 스킬 실행 결과
- **파일**: dialogue/skill/SkillResult.java
- **작업**: 실행 결과 record. boolean success, String statusCode, long executionTimeMs, Map<String, Object> output. 실패 시 failureReason 포함.
- **상수**: 없음
- **의존**: 없음

### 006. AbstractSkill — 스킬 공통 구현
- **파일**: dialogue/skill/AbstractSkill.java
- **작업**: Skill 인터페이스의 공통 구현. name, description, category, version 필드 + getter. execute()는 abstract. preValidate() 훅 제공.
- **상수**: 없음
- **의존**: 002

### 007. SkillLibrary — registerSkill() 구현
- **파일**: dialogue/skill/SkillLibrary.java
- **작업**: 스킬 등록. 이름 중복 시 버전 비교 → 높은 버전만 등록. 등록 시 카테고리별 인덱스에도 추가. 등록 이벤트 발행.
- **상수**: 없음
- **의존**: 001, 002

### 008. SkillLibrary — searchSkillsByCategory()
- **파일**: dialogue/skill/SkillLibrary.java
- **작업**: 카테고리별 스킬 검색. Map<SkillCategory, List<Skill>> categoryIndex 유지. 카테고리 + 성공률 순 정렬 반환.
- **상수**: 없음
- **의존**: 001, 003

### 009. SkillLibrary — executeSkill() 구현
- **파일**: dialogue/skill/SkillLibrary.java
- **작업**: 스킬 이름으로 검색 → 존재하면 execute() 호출 → SkillResult 반환. 실행 시간 측정. 실행 기록 저장.
- **상수**: `SKILL_TIMEOUT_TICKS = 6000`
- **의존**: 001, 005

### 010. SkillExecutionRecord — 실행 기록
- **파일**: dialogue/skill/SkillExecutionRecord.java
- **작업**: 스킬 실행 이력 기록. skillName, timestamp, success, executionTimeMs, context 요약. List로 최근 100건 유지.
- **상수**: `MAX_RECORDS = 100`
- **의존**: 005

### 011. CreeperCombatSkill — 크리퍼 대응 스킬
- **파일**: combat/skill/CreeperCombatSkill.java
- **작업**: AbstractSkill 구현. 크리퍼 감지 → 3블록 이상 거리 유지 → 활 사용 or 접근 후 타격+후퇴. execute()에 실제 로직. CombatController와 연동.
- **상수**: `CREEPER_SAFE_DISTANCE = 3.0`
- **의존**: 006

### 012. SkeletonCombatSkill — 스켈레톤 대응 스킬
- **파일**: combat/skill/SkeletonCombatSkill.java
- **작업**: 스켈레톤 감지 → 방패 사용 → 화살 방어 후 접근 → 근접 타격. 방패 없으면 지그재그 접근. execute()에 실제 CombatController 연동.
- **상수**: `SKELETON_APPROACH_ZIGZAG_ANGLE = 30.0`
- **의존**: 006

### 013. ZombieCombatSkill — 좀비 대응 스킬
- **파일**: combat/skill/ZombieCombatSkill.java
- **작업**: 좀비 감지 → 직선 접근 → 연속 타격. 다수 좀비 시 후퇴하며 한 마리씩. 베이비 좀비 우선 처리 (빠르므로).
- **상수**: `ZOMBIE_GROUP_THRESHOLD = 3`
- **의존**: 006

### 014. SpiderCombatSkill — 거미 대응 스킬
- **파일**: combat/skill/SpiderCombatSkill.java
- **작업**: 거미 감지 → 낮에는 무시(중립), 밤에는 선제 공격. 동굴 거미는 독 대비 우유/해독. 천장 거미 감지.
- **상수**: `CAVE_SPIDER_POISON_DURATION = 7`
- **의존**: 006

### 015. EndermanCombatSkill — 엔더맨 대응 스킬
- **파일**: combat/skill/EndermanCombatSkill.java
- **작업**: 엔더맨 시선 회피. 공격 시 발밑 바라보며 타격. 텔레포트 후 위치 재탐색. 물 근처 유인 전략.
- **상수**: `ENDERMAN_LOOK_DOWN_PITCH = 70.0`
- **의존**: 006

### 016. WitherBossSkill — 위더 보스 전략
- **파일**: combat/skill/WitherBossSkill.java
- **작업**: 위더 소환 감지 → 1단계(원거리 폭탄) 엄폐+활 → 2단계(근접 돌진) 네더라이트 검. 체력 관리, 위더 효과 대비 우유.
- **상수**: `WITHER_PHASE2_HEALTH_RATIO = 0.5`
- **의존**: 006

### 017. EnderDragonBossSkill — 엔더드래곤 전략
- **파일**: combat/skill/EnderDragonBossSkill.java
- **작업**: 드래곤 착지 시 근접 공격 → 비행 중 활 → 엔더 크리스탈 우선 파괴. 브레스 회피. 단계별 대응.
- **상수**: `DRAGON_LANDING_ATTACK_RANGE = 4.0`
- **의존**: 006

### 018. WardenBossSkill — 워든 대응 전략
- **파일**: combat/skill/WardenBossSkill.java
- **작업**: 워든 감지 → 최우선 회피. 전투 불가 판단 (150HP). 소리 최소화, 웅크리기 이동. 불가피 시 원거리 공격만.
- **상수**: `WARDEN_FLEE_DISTANCE = 30.0`
- **의존**: 006

### 019. SkillLibrary — 전투 스킬 일괄 등록
- **파일**: dialogue/skill/SkillLibrary.java
- **작업**: registerDefaultCombatSkills() 메서드. 011-018 스킬 인스턴스 생성 → registerSkill(). 초기화 시 자동 호출.
- **상수**: 없음
- **의존**: 011-018

### 020. CombatSkillSelector — 전투 스킬 자동 선택
- **파일**: combat/skill/CombatSkillSelector.java
- **작업**: 적 엔티티 타입 → 최적 전투 스킬 매칭. SkillLibrary에서 COMBAT 카테고리 검색 → 적 타입별 매핑. 매칭 실패 시 기본 근접 전투.
- **상수**: 없음
- **의존**: 001, 011-018

### 021. CombatController — 스킬 기반 전투 통합
- **파일**: combat/CombatController.java
- **작업**: 기존 전투 로직에 CombatSkillSelector 통합. 스킬 존재 시 스킬 실행, 없으면 기존 로직 폴백. 스킬 실행 결과로 성공률 업데이트.
- **상수**: 없음
- **의존**: 020

### 022. GreetingDialogueSkill — 인사 대화 스킬
- **파일**: dialogue/skill/GreetingDialogueSkill.java
- **작업**: AbstractSkill 구현. 시간대별 인사 → ResponseTemplateLoader.get("greeting_morning/afternoon/night"). 관계 레벨별 친밀도 반영. DIALOGUE 카테고리.
- **상수**: 없음
- **의존**: 006

### 023. DangerWarningDialogueSkill — 위험 경고 대화 스킬
- **파일**: dialogue/skill/DangerWarningDialogueSkill.java
- **작업**: 적 감지/위험 상황 → ResponseTemplateLoader.get("danger_warning_" + threatLevel). 위협 종류별 경고 메시지 분기. 긴급도에 따라 짧은/긴 경고.
- **상수**: `THREAT_LEVELS = 3`
- **의존**: 006

### 024. DiscoveryDialogueSkill — 발견 보고 대화 스킬
- **파일**: dialogue/skill/DiscoveryDialogueSkill.java
- **작업**: 새 바이옴/구조물/희귀 아이템 발견 시 보고. ResponseTemplateLoader.get("discovery_" + type). 감정 상태 EXCITED로 전환 트리거.
- **상수**: 없음
- **의존**: 006

### 025. ComfortDialogueSkill — 위로 대화 스킬
- **파일**: dialogue/skill/ComfortDialogueSkill.java
- **작업**: 플레이어 사망/실패 감지 → 위로 대화. ResponseTemplateLoader.get("comfort_player"). 관계 레벨 높으면 더 진심어린 위로.
- **상수**: 없음
- **의존**: 006

### 026. MemoryReferenceDialogueSkill — 기억 참조 대화 스킬
- **파일**: dialogue/skill/MemoryReferenceDialogueSkill.java
- **작업**: MemorySystem에서 현재 위치/상황 관련 기억 검색 → 대화에 반영. "저번에 여기서..." 패턴. ResponseTemplateLoader.get("memory_reference").
- **상수**: `MEMORY_SEARCH_RADIUS = 32`
- **의존**: 006, MemorySystem(CODEX2)

### 027. HumorDialogueSkill — 유머 대화 스킬
- **파일**: dialogue/skill/HumorDialogueSkill.java
- **작업**: 한가한 상황 → 유머 시도. ResponseTemplateLoader.get("humor_" + humorType). 성공률 추적 (플레이어 반응 기반). 실패 유머 재사용 자제.
- **상수**: `HUMOR_COOLDOWN_MINUTES = 10`
- **의존**: 006

### 028. StatusReportDialogueSkill — 상태 보고 대화 스킬
- **파일**: dialogue/skill/StatusReportDialogueSkill.java
- **작업**: 플레이어 요청 시 동료 상태 보고. 체력, 인벤토리, 현재 작업, 감정. ResponseTemplateLoader.get("status_report"). 간결하게.
- **상수**: 없음
- **의존**: 006

### 029. DialogueSkillRegistry — 대화 스킬 일괄 등록
- **파일**: dialogue/skill/DialogueSkillRegistry.java
- **작업**: registerDefaultDialogueSkills() 메서드. 022-028 스킬 등록. SkillLibrary에 DIALOGUE 카테고리로 등록. 초기화 시 자동 호출.
- **상수**: 없음
- **의존**: 022-028

### 030. DialogueSkillSelector — 대화 스킬 자동 선택
- **파일**: dialogue/skill/DialogueSkillSelector.java
- **작업**: 현재 상황(전투 중/한가/발견/위험) → 최적 대화 스킬 매칭. 복수 후보 시 감정 상태 + 관계 레벨로 최종 선택.
- **상수**: 없음
- **의존**: 029

### 031. SkillEmbedding — 스킬 임베딩 벡터
- **파일**: dialogue/skill/SkillEmbedding.java
- **작업**: 스킬 설명 텍스트 → 간단한 키워드 기반 벡터(double[]). TF-IDF 방식. 유사도 비교용 cosineSimilarity() 메서드.
- **상수**: `EMBEDDING_DIMENSION = 64`
- **의존**: 없음

### 032. SkillLibrary — 임베딩 기반 검색
- **파일**: dialogue/skill/SkillLibrary.java
- **작업**: searchByEmbedding(String query) — 쿼리 텍스트 → 임베딩 → 모든 스킬 임베딩과 코사인 유사도 → 상위 5개 반환. 정확한 이름 매치 우선.
- **상수**: `TOP_K_RESULTS = 5`
- **의존**: 031

### 033. SkillLibrary — 스킬 성공률 추적
- **파일**: dialogue/skill/SkillLibrary.java
- **작업**: Map<String, SkillStats> 필드. 실행 시 성공/실패 카운트 업데이트. getSuccessRate(skillName) 메서드. 성공률 낮은 스킬 자동 플래그.
- **상수**: `LOW_SUCCESS_THRESHOLD = 0.3`
- **의존**: 001

### 034. SkillStats — 스킬 통계 데이터
- **파일**: dialogue/skill/SkillStats.java
- **작업**: 스킬별 통계. totalExecutions, successCount, failCount, avgExecutionTimeMs, lastExecuted. 성공률 계산 메서드.
- **상수**: 없음
- **의존**: 없음

### 035. CompositeSkill — 복합 스킬
- **파일**: dialogue/skill/CompositeSkill.java
- **작업**: AbstractSkill 확장. List<Skill> subSkills 필드. execute() 시 순서대로 실행. 하나 실패 시 전체 실패. 단순 스킬 → 복잡 스킬 조합.
- **상수**: `MAX_SUB_SKILLS = 10`
- **의존**: 006

### 036. CompositeSkill — 병렬 실행 모드
- **파일**: dialogue/skill/CompositeSkill.java
- **작업**: ExecutionMode enum (SEQUENTIAL, PARALLEL). PARALLEL 시 독립 스킬 동시 실행. 전투+대화 동시 등. 결과 취합.
- **상수**: 없음
- **의존**: 035

### 037. SkillVersionManager — 스킬 버전 관리
- **파일**: dialogue/skill/SkillVersionManager.java
- **작업**: 스킬 업데이트 시 이전 버전 보존. Map<String, List<Skill>> versionHistory. 롤백 가능. 최대 3개 버전 유지.
- **상수**: `MAX_VERSION_HISTORY = 3`
- **의존**: 001

### 038. SkillLibrary — updateSkill() 메서드
- **파일**: dialogue/skill/SkillLibrary.java
- **작업**: 기존 스킬 업데이트. 버전 증가 → SkillVersionManager에 이전 버전 저장 → 새 버전 등록. 성공률 리셋.
- **상수**: 없음
- **의존**: 037

### 039. SkillLibrary — removeSkill() 메서드
- **파일**: dialogue/skill/SkillLibrary.java
- **작업**: 스킬 삭제. categoryIndex에서도 제거. 삭제 이벤트 발행. 실행 기록은 유지 (통계용).
- **상수**: 없음
- **의존**: 001

### 040. SkillSerializer — NBT 직렬화
- **파일**: dialogue/skill/SkillSerializer.java
- **작업**: Skill → NbtCompound 변환. name, description, category, version, stats 직렬화. deserialize()로 복원. 월드 저장 시 스킬 보존.
- **상수**: 없음
- **의존**: 034

### 041. SkillSerializer — JSON 직렬화
- **파일**: dialogue/skill/SkillSerializer.java
- **작업**: Skill → JsonObject 변환. 내보내기/공유용. toJson(), fromJson() 메서드. 코드 스킬은 소스 코드 문자열 포함.
- **상수**: 없음
- **의존**: 040

### 042. SkillLibrary — loadFromNbt() 구현
- **파일**: dialogue/skill/SkillLibrary.java
- **작업**: 월드 로드 시 NBT에서 스킬 복원. NbtList 순회 → SkillSerializer.deserialize() → registerSkill(). 손상된 엔트리 스킵.
- **상수**: 없음
- **의존**: 040

### 043. SkillLibrary — saveToNbt() 구현
- **파일**: dialogue/skill/SkillLibrary.java
- **작업**: 월드 저장 시 모든 스킬 NBT로 직렬화. NbtList 생성 → 각 스킬 SkillSerializer.serialize() → CompanionEntity NBT에 추가.
- **상수**: 없음
- **의존**: 040

### 044. CombatComboSkill — 전투 콤보 스킬
- **파일**: combat/skill/CombatComboSkill.java
- **작업**: CompositeSkill 활용. 방패 들기 → 접근 → 타격 → 후퇴 콤보. CreeperCombatSkill + 기본 공격 조합. 콤보 타이밍 관리.
- **상수**: `COMBO_INTERVAL_TICKS = 10`
- **의존**: 035, 011

### 045. DefensiveRetreatSkill — 방어 후퇴 스킬
- **파일**: combat/skill/DefensiveRetreatSkill.java
- **작업**: 체력 30% 이하 시 후퇴 전투. 후퇴하며 활 사격. 안전 거리 확보 후 체력 회복 대기. 포션 사용 판단.
- **상수**: `RETREAT_HEALTH_RATIO = 0.3`, `SAFE_RETREAT_DISTANCE = 15.0`
- **의존**: 006

### 046. GroupCombatSkill — 그룹 전투 스킬
- **파일**: combat/skill/GroupCombatSkill.java
- **작업**: 3마리 이상 적 → 그룹 전투 모드. 좁은 공간으로 유인 → 1:1 전투. 넓은 공간이면 원거리 견제 + 각개격파. 우선순위: 원거리→근접.
- **상수**: `GROUP_ENEMY_THRESHOLD = 3`
- **의존**: 006

### 047. NightSurvivalSkill — 야간 생존 스킬
- **파일**: combat/skill/NightSurvivalSkill.java
- **작업**: 밤 감지 → 횃불 설치 + 방어 태세. 적 접근 시 전투, 아니면 경계. 새벽까지 대기 또는 이동 최소화.
- **상수**: `NIGHT_START_TICK = 13000`
- **의존**: 006

### 048. SkillLibrary — 스킬 추천 엔진
- **파일**: dialogue/skill/SkillLibrary.java
- **작업**: recommendSkill(situation) — 현재 상황 분석 → 최적 스킬 추천. 상황 태그(COMBAT, IDLE, DANGER, EXPLORE) + 성공률 + 최근 미사용 가중치.
- **상수**: 없음
- **의존**: 032, 033

### 049. SkillLibrary — 스킬 쿨다운 관리
- **파일**: dialogue/skill/SkillLibrary.java
- **작업**: Map<String, Long> cooldowns. 스킬 실행 후 쿨다운 설정. isOnCooldown(skillName) 체크. 같은 스킬 반복 실행 방지.
- **상수**: `DEFAULT_COOLDOWN_TICKS = 200`
- **의존**: 001

### 050. SkillLibrary — 전체 초기화 통합
- **파일**: dialogue/skill/SkillLibrary.java
- **작업**: initialize(CompanionEntity) 메서드. 전투 스킬 등록(019) + 대화 스킬 등록(029) + NBT 로드(042) + 임베딩 빌드(032). CompanionBrain에서 호출.
- **상수**: 없음
- **의존**: 019, 029, 042, 032

---

## B. 자동 커리큘럼 — 대화/전투 영역 (051-090)

### 051. AutoCurriculum — 코어 클래스 생성
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: 자동 커리큘럼 엔진. 현재 스킬 레벨 + 월드 상태 → 다음 학습 목표 결정. nextObjective() 메서드. CompanionBrain에서 틱마다 체크.
- **상수**: `CURRICULUM_CHECK_INTERVAL_TICKS = 12000`
- **의존**: 001

### 052. SkillLevel — 스킬 레벨 추적
- **파일**: dialogue/curriculum/SkillLevel.java
- **작업**: 스킬별 숙련도 추적. enum Level { NOVICE, BEGINNER, INTERMEDIATE, ADVANCED, EXPERT }. 성공 횟수 기반 자동 레벨업. getLevelFor(skillName).
- **상수**: `LEVEL_UP_THRESHOLDS = {5, 15, 30, 50}`
- **의존**: 034

### 053. WorldStateAnalyzer — 월드 상태 분석
- **파일**: dialogue/curriculum/WorldStateAnalyzer.java
- **작업**: 현재 바이옴, 시간대, 근처 엔티티, 인벤토리 상태, 동료 체력/장비 분석. WorldState 객체 생성. 커리큘럼 판단 입력.
- **상수**: 없음
- **의존**: 없음

### 054. WorldState — 월드 상태 데이터
- **파일**: dialogue/curriculum/WorldState.java
- **작업**: 불변 record. biome, timeOfDay, nearbyEnemyTypes, inventoryQuality, equipmentTier, companionHealth, availableResources 필드.
- **상수**: 없음
- **의존**: 없음

### 055. CombatCurriculum — 전투 커리큘럼
- **파일**: dialogue/curriculum/CombatCurriculum.java
- **작업**: 전투 학습 경로 정의. 좀비 → 스켈레톤 → 거미 → 크리퍼 → 엔더맨 → 보스. 현재 레벨에서 다음 단계 반환. 각 단계 스킬 요구사항 정의.
- **상수**: 없음
- **의존**: 052

### 056. CombatCurriculum — 전투 전제조건 체크
- **파일**: dialogue/curriculum/CombatCurriculum.java
- **작업**: 다음 단계 진행 가능 여부. 좀비 INTERMEDIATE 이상이어야 스켈레톤 학습 시작. 장비 요구사항 체크 (크리퍼는 방패 필수).
- **상수**: 없음
- **의존**: 052, 053

### 057. CombatCurriculum — 보스 전투 전제조건
- **파일**: dialogue/curriculum/CombatCurriculum.java
- **작업**: 보스 전투 학습 시작 조건. 모든 일반 몹 ADVANCED 이상 + 다이아/네더라이트 장비 + 포션 보유. 미충족 시 필요 아이템 목록 반환.
- **상수**: 없음
- **의존**: 056

### 058. DialogueCurriculum — 대화 커리큘럼
- **파일**: dialogue/curriculum/DialogueCurriculum.java
- **작업**: 대화 학습 경로. 기본 대화 → 감정 대화 → 유머 → 기억 참조 → 상황 판단 대화. 각 단계 숙련도 기준 정의.
- **상수**: 없음
- **의존**: 052

### 059. DialogueCurriculum — 기본 대화 단계
- **파일**: dialogue/curriculum/DialogueCurriculum.java
- **작업**: 기본 대화 학습 목표. 인사, 상태 보고, 위험 경고, 발견 보고. 각 스킬 성공률 60% 이상 달성 시 다음 단계.
- **상수**: `BASIC_DIALOGUE_PASS_RATE = 0.6`
- **의존**: 058

### 060. DialogueCurriculum — 감정 대화 단계
- **파일**: dialogue/curriculum/DialogueCurriculum.java
- **작업**: 감정 기반 대화 학습. 감정 상태별 적절한 톤 선택. 플레이어 감정 감지 → 공감 대화. 위로/격려/축하 분기.
- **상수**: 없음
- **의존**: 059

### 061. DialogueCurriculum — 유머 단계
- **파일**: dialogue/curriculum/DialogueCurriculum.java
- **작업**: 유머 학습. HumorDialogueSkill 성공률 추적. 실패 유머 패턴 분석 → 피드백 반영. 관계 레벨 FRIENDLY 이상에서만 학습 시작.
- **상수**: `HUMOR_MIN_RELATIONSHIP = RelationshipLevel.FRIENDLY`
- **의존**: 027, 060

### 062. DialogueCurriculum — 기억 참조 대화 단계
- **파일**: dialogue/curriculum/DialogueCurriculum.java
- **작업**: MemorySystem 연동 대화 학습. 과거 이벤트 참조 정확도 추적. 관련 없는 기억 참조(오류) 감지 → 수정.
- **상수**: 없음
- **의존**: 026, 061

### 063. AutoCurriculum — 커리큘럼 선택 로직
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: 전투/대화 커리큘럼 중 현재 상황에 맞는 것 선택. 위험 환경 → 전투 우선. 안전 환경 → 대화 우선. 둘 다 가능하면 레벨 낮은 쪽 우선.
- **상수**: 없음
- **의존**: 055, 058

### 064. AutoCurriculum — nextObjective() 구현
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: 커리큘럼 선택(063) → 현재 단계 확인 → 다음 학습 목표 반환. LearningObjective 객체 생성 (목표명, 필요 스킬, 예상 난이도).
- **상수**: 없음
- **의존**: 063

### 065. LearningObjective — 학습 목표 데이터
- **파일**: dialogue/curriculum/LearningObjective.java
- **작업**: record. String name, SkillCategory category, Level requiredLevel, List<String> prerequisites, int estimatedAttempts. 커리큘럼이 생성.
- **상수**: 없음
- **의존**: 052

### 066. AutoCurriculum — 플레이어 피드백 수집
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: 플레이어 반응 분석. 칭찬 키워드 → RegistryLexicon.matchesPraise() → 현재 학습 강화. 불만 → RegistryLexicon.matchesComplaint() → 학습 방향 수정.
- **상수**: 없음
- **의존**: 064

### 067. AutoCurriculum — 칭찬 반영 로직
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: 칭찬 감지 시 현재 스킬 경험치 1.5배 보너스. 해당 카테고리 학습 우선순위 +1. 감정 HAPPY 트리거.
- **상수**: `PRAISE_XP_MULTIPLIER = 1.5`
- **의존**: 066

### 068. AutoCurriculum — 불만 반영 로직
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: 불만 감지 시 현재 학습 목표 재평가. 같은 실수 패턴 분석 → 학습 경로 조정. 감정 SAD/WORRIED 트리거. 3회 연속 불만 → 해당 스킬 재학습.
- **상수**: `COMPLAINT_RELEARN_THRESHOLD = 3`
- **의존**: 066

### 069. AutoCurriculum — 바이옴별 커리큘럼 조정
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: 사막 → 허스크 대응 우선. 숲 → 크리퍼 위장 대응. 네더 → 가스트/블레이즈 대응. 바이옴 감지 → 해당 몹 전투 커리큘럼 우선순위 상향.
- **상수**: 없음
- **의존**: 053, 055

### 070. AutoCurriculum — 장비 기반 커리큘럼 조정
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: 철 장비 → 보스 전투 학습 보류. 다이아 이상 → 보스 학습 허용. 활 보유 → 원거리 전투 스킬 우선. 방패 보유 → 방어 전투 스킬 우선.
- **상수**: 없음
- **의존**: 053

### 071. CurriculumProgress — 진행도 추적
- **파일**: dialogue/curriculum/CurriculumProgress.java
- **작업**: 카테고리별 진행도 퍼센트. 완료 목표 수 / 전체 목표 수. 전투 진행도, 대화 진행도 개별 추적. NBT 저장.
- **상수**: 없음
- **의존**: 065

### 072. CurriculumProgress — NBT 직렬화
- **파일**: dialogue/curriculum/CurriculumProgress.java
- **작업**: toNbt(), fromNbt() 메서드. 진행도 데이터 월드 저장 시 보존. 카테고리별 레벨, 완료 목표 리스트, 실패 기록 직렬화.
- **상수**: 없음
- **의존**: 071

### 073. AutoCurriculum — 학습 속도 조절
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: 연속 성공 → 학습 속도 증가 (더 어려운 목표 빠르게). 연속 실패 → 속도 감소 (쉬운 목표로 복귀). 적응형 난이도.
- **상수**: `SPEED_UP_STREAK = 3`, `SLOW_DOWN_STREAK = 3`
- **의존**: 064

### 074. AutoCurriculum — 학습 세션 관리
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: 학습 세션 시작/종료 관리. 세션 = 하나의 목표 달성 시도. 시작 시 목표 설정, 종료 시 결과 기록. 세션 타임아웃.
- **상수**: `SESSION_TIMEOUT_TICKS = 24000`
- **의존**: 064

### 075. AutoCurriculum — 학습 기록 히스토리
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: List<LearningRecord> history. 각 세션 결과(목표, 성공여부, 소요시간, 시도횟수) 기록. 최근 50건 유지. 패턴 분석용.
- **상수**: `MAX_HISTORY = 50`
- **의존**: 074

### 076. LearningRecord — 학습 기록 데이터
- **파일**: dialogue/curriculum/LearningRecord.java
- **작업**: record. objectiveName, category, success, attemptCount, durationTicks, failureReasons, timestamp. 불변.
- **상수**: 없음
- **의존**: 없음

### 077. CombatCurriculum — 팀 전투 학습 경로
- **파일**: dialogue/curriculum/CombatCurriculum.java
- **작업**: 플레이어와 협동 전투 학습. 탱킹(어그로 유지), 지원(원거리 공격), 힐링(포션 투척). 플레이어 역할 감지 → 보완 역할.
- **상수**: 없음
- **의존**: 055

### 078. CombatCurriculum — 환경 활용 전투 학습
- **파일**: dialogue/curriculum/CombatCurriculum.java
- **작업**: 환경 이용 전투 학습. 높은 곳 확보, 좁은 길 유인, 물/용암 활용, 선인장 뒤 유인. 환경 분석 → 전술 선택.
- **상수**: 없음
- **의존**: 053

### 079. DialogueCurriculum — 상황 판단 대화 학습
- **파일**: dialogue/curriculum/DialogueCurriculum.java
- **작업**: 최고 단계 대화 학습. 복합 상황 판단 → 적절한 대화 선택. 전투 중 짧게, 탐색 중 발견 보고, 건축 중 제안. 상황 인식 정확도 추적.
- **상수**: 없음
- **의존**: 062

### 080. AutoCurriculum — 목표 우선순위 큐
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: PriorityQueue<LearningObjective> 관리. 긴급도(위험 환경=높음), 효율(레벨업 근접=높음), 플레이어 선호 가중치로 정렬. peek()로 다음 목표.
- **상수**: 없음
- **의존**: 065

### 081. AutoCurriculum — 장기 목표 연동
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: V4 장기 목표 엔진과 연동. 장기 목표 "네더 탐사" → 자동으로 블레이즈/가스트 전투 커리큘럼 활성화. 목표 변경 → 커리큘럼 재조정.
- **상수**: 없음
- **의존**: 064

### 082. AutoCurriculum — 스킬 갭 분석
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: 현재 보유 스킬 vs 필요 스킬 갭 분석. 장기 목표 달성에 필요한 스킬 중 미보유/저레벨 식별 → 학습 목표 자동 생성.
- **상수**: 없음
- **의존**: 081

### 083. CombatCurriculum — 무기별 전투 학습
- **파일**: dialogue/curriculum/CombatCurriculum.java
- **작업**: 검, 도끼, 활, 삼지창 각 무기별 전투 학습 경로. 현재 보유 무기 감지 → 해당 무기 전투 스킬 우선 학습. 무기 스위칭 타이밍.
- **상수**: 없음
- **의존**: 055

### 084. DialogueCurriculum — 대화 빈도 학습
- **파일**: dialogue/curriculum/DialogueCurriculum.java
- **작업**: 플레이어 반응 빈도 분석. 많이 대답하는 플레이어 → 대화 빈도 증가. 무시하는 플레이어 → 빈도 감소. SocialStyle 연동.
- **상수**: `RESPONSE_ANALYSIS_WINDOW = 20`
- **의존**: 058

### 085. AutoCurriculum — 야간/주간 커리큘럼
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: 야간 → 생존/방어 스킬 학습 우선. 주간 → 탐색/대화 스킬 학습 우선. 시간대별 자동 전환.
- **상수**: 없음
- **의존**: 053

### 086. AutoCurriculum — 반복 학습 방지
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: 이미 EXPERT 레벨 스킬은 학습 목표에서 제외. 최근 3회 연속 성공한 목표도 스킵. 새로운 도전 우선.
- **상수**: `SKIP_CONSECUTIVE_SUCCESS = 3`
- **의존**: 075

### 087. AutoCurriculum — 커리큘럼 리셋
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: resetCurriculum() — 특수 상황 시 커리큘럼 재설정. 차원 이동(오버월드→네더) 시 커리큘럼 전면 재평가. 진행도는 유지.
- **상수**: 없음
- **의존**: 051

### 088. AutoCurriculum — 커리큘럼 보고
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: 플레이어 요청 시 현재 학습 상태 보고. 진행도, 현재 목표, 다음 목표, 약한 영역. ResponseTemplateLoader.get("curriculum_report").
- **상수**: 없음
- **의존**: 071

### 089. AutoCurriculum — NBT 직렬화
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: 커리큘럼 전체 상태 NBT 저장/로드. 진행도(072) + 학습 기록(075) + 현재 목표 + 우선순위 큐 직렬화.
- **상수**: 없음
- **의존**: 072, 075

### 090. AutoCurriculum — CompanionBrain 통합
- **파일**: dialogue/curriculum/AutoCurriculum.java
- **작업**: CompanionBrain 틱 루프에 통합. CURRICULUM_CHECK_INTERVAL_TICKS 간격으로 nextObjective() 호출 → 학습 세션 시작. 전투/위험 시 일시 중단.
- **상수**: 없음
- **의존**: 051, 074

---

## C. 자기 검증 — 전투/대화 (091-130)

### 091. SelfVerifier — 코어 클래스 생성
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 행동 실행 후 성공/실패 자동 판단 엔진. verify(SkillResult, VerificationCriteria) → VerificationResult. 스킬 실행 후 자동 호출.
- **상수**: 없음
- **의존**: 005

### 092. VerificationCriteria — 검증 기준 정의
- **파일**: dialogue/verify/VerificationCriteria.java
- **작업**: 스킬별 성공 판단 기준. List<Predicate<VerificationContext>> conditions. 전투: 적 처치, 아군 생존. 대화: 플레이어 반응. 빌더 패턴.
- **상수**: 없음
- **의존**: 없음

### 093. VerificationResult — 검증 결과
- **파일**: dialogue/verify/VerificationResult.java
- **작업**: record. boolean passed, List<String> failedCriteria, String analysis, SuggestedAction suggestedAction. 실패 시 원인 목록.
- **상수**: 없음
- **의존**: 없음

### 094. VerificationContext — 검증 컨텍스트
- **파일**: dialogue/verify/VerificationContext.java
- **작업**: 검증 시점의 환경 정보. 실행 전 스냅샷 vs 실행 후 상태 비교용. 적 수, 동료 체력, 인벤토리 변화, 시간 경과.
- **상수**: 없음
- **의존**: 없음

### 095. SelfVerifier — 전투 검증 기준 빌더
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: buildCombatCriteria() — 전투 스킬용 기본 검증 기준 생성. 적 처치 여부, 동료 생존, 체력 50% 이상 유지, 전투 시간 30초 이내.
- **상수**: `COMBAT_MAX_DURATION_TICKS = 600`, `MIN_HEALTH_RATIO = 0.5`
- **의존**: 092

### 096. SelfVerifier — 적 처치 검증
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 전투 후 타겟 엔티티 사망 확인. entity.isDead() || entity.isRemoved(). 다중 적 시 전체 처치 or 생존자 카운트.
- **상수**: 없음
- **의존**: 094

### 097. SelfVerifier — 아군 피해 검증
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 전투 중 플레이어/동료 피해량 추적. 시작 체력 - 종료 체력. 과도한 아군 피해 → 실패 판정 (전투는 이겼어도 비효율).
- **상수**: `MAX_ALLY_DAMAGE_RATIO = 0.3`
- **의존**: 094

### 098. SelfVerifier — 전투 효율성 검증
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 전투 시간 대비 적 수. DPS(초당 피해량) 계산. 이전 전투 대비 개선 여부. 아이템 소모량(화살, 포션) 효율.
- **상수**: 없음
- **의존**: 094

### 099. SelfVerifier — 대화 검증 기준 빌더
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: buildDialogueCriteria() — 대화 스킬용 기본 검증 기준. 플레이어 반응 존재 여부, 반응 긍정/부정 분류, 대화 지속 여부.
- **상수**: 없음
- **의존**: 092

### 100. SelfVerifier — 플레이어 반응 분석
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 대화 후 플레이어 반응 감지. 30초 이내 반응 여부. RegistryLexicon.matchesPraise() → 긍정. RegistryLexicon.matchesComplaint() → 부정. 무반응 → 중립.
- **상수**: `RESPONSE_WAIT_TICKS = 600`
- **의존**: 094

### 101. SelfVerifier — 대화 연속성 검증
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 대화 스킬 실행 후 플레이어가 대화를 이어가는지. 후속 대화 존재 → 성공적 대화. 화제 전환 → 부분 성공. 무시 → 실패.
- **상수**: 없음
- **의존**: 100

### 102. SelfVerifier — 실패 원인 분석 엔진
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: analyzeFailure(VerificationResult) — 실패 기준 목록 분석 → 근본 원인 분류. INSUFFICIENT_EQUIPMENT, WRONG_STRATEGY, LOW_SKILL, BAD_TIMING, RESOURCE_SHORTAGE.
- **상수**: 없음
- **의존**: 093

### 103. FailureCause — 실패 원인 enum
- **파일**: dialogue/verify/FailureCause.java
- **작업**: enum 정의. INSUFFICIENT_EQUIPMENT, WRONG_STRATEGY, LOW_SKILL_LEVEL, BAD_TIMING, RESOURCE_SHORTAGE, ENVIRONMENTAL_HAZARD, UNKNOWN. 각 원인별 가중치.
- **상수**: 없음
- **의존**: 없음

### 104. SelfVerifier — 개선 방안 생성
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: generateImprovement(FailureCause) — 원인별 개선 방안. INSUFFICIENT_EQUIPMENT → 장비 업그레이드 목표. WRONG_STRATEGY → 다른 스킬 시도. 커리큘럼에 피드백.
- **상수**: 없음
- **의존**: 103

### 105. SuggestedAction — 개선 행동 데이터
- **파일**: dialogue/verify/SuggestedAction.java
- **작업**: record. ActionType type (RETRY, LEARN_NEW_SKILL, UPGRADE_EQUIPMENT, CHANGE_STRATEGY, GIVE_UP), String details, int priority.
- **상수**: 없음
- **의존**: 없음

### 106. SelfVerifier — 재시도 매니저
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 실패 시 자동 재시도 관리. Map<String, Integer> retryCount. 최대 3회. 매 시도마다 SuggestedAction 기반 전략 변경. 3회 후 포기.
- **상수**: `MAX_RETRY_COUNT = 3`
- **의존**: 105

### 107. SelfVerifier — 포기 + 보고
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 3회 재시도 후 포기. ResponseTemplateLoader.get("skill_failed_report") 메시지 전송. 실패 원인 + 시도 내역 포함. 커리큘럼에 "학습 실패" 기록.
- **상수**: 없음
- **의존**: 106

### 108. SelfVerifier — 전투 후 자동 검증 트리거
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: CombatController에 전투 종료 훅. 전투 끝 → VerificationContext 스냅샷 → verify() 호출 → 결과 SkillStats에 반영.
- **상수**: 없음
- **의존**: 091, 095

### 109. SelfVerifier — 대화 후 자동 검증 트리거
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: DialogueController에 대화 종료 훅. 대화 끝 → 30초 대기(반응 수집) → verify() 호출 → 결과 SkillStats에 반영.
- **상수**: 없음
- **의존**: 091, 099

### 110. CombatVerificationCriteria — 크리퍼 전투 검증
- **파일**: dialogue/verify/CombatVerificationCriteria.java
- **작업**: 크리퍼 전투 특수 기준. 폭발 방지 여부 (동료 피해 없이 처치). 크리퍼 폭발 시 → WRONG_STRATEGY. 안전 거리 유지 검증.
- **상수**: `CREEPER_EXPLOSION_RADIUS = 3.0`
- **의존**: 092

### 111. CombatVerificationCriteria — 스켈레톤 전투 검증
- **파일**: dialogue/verify/CombatVerificationCriteria.java
- **작업**: 스켈레톤 전투 특수 기준. 화살 피격 횟수 추적. 0회 → EXPERT 판정. 3회 이상 → LOW_SKILL. 방패 사용 여부 체크.
- **상수**: `MAX_ARROW_HITS = 3`
- **의존**: 092

### 112. CombatVerificationCriteria — 보스 전투 검증
- **파일**: dialogue/verify/CombatVerificationCriteria.java
- **작업**: 보스 전투 특수 기준. 생존 자체가 성공 (위더/드래곤). 플레이어와 협동 점수. 포션 효율적 사용. 단계별 전환 타이밍.
- **상수**: 없음
- **의존**: 092

### 113. DialogueVerificationCriteria — 유머 검증
- **파일**: dialogue/verify/DialogueVerificationCriteria.java
- **작업**: 유머 스킬 특수 기준. 플레이어 웃음 반응(RegistryLexicon 매칭) → 성공. 무반응 → 중립. 부정 반응 → 실패. 유머 타입별 성공률.
- **상수**: 없음
- **의존**: 092

### 114. DialogueVerificationCriteria — 위험 경고 검증
- **파일**: dialogue/verify/DialogueVerificationCriteria.java
- **작업**: 위험 경고 후 플레이어 회피 행동 여부. 경고 후 5초 내 이동 → 성공. 무반응+피해 → 경고 타이밍/강도 문제.
- **상수**: `WARNING_EFFECTIVENESS_TICKS = 100`
- **의존**: 092

### 115. SelfVerifier — 검증 결과 통계
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 검증 결과 집계. 카테고리별 성공률, 가장 많은 실패 원인, 개선 추세(최근 vs 과거). getVerificationStats() 메서드.
- **상수**: 없음
- **의존**: 093

### 116. SelfVerifier — 전략 자동 전환
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 같은 전략 2회 연속 실패 → 자동으로 다른 스킬 시도. SkillLibrary에서 같은 카테고리 대안 검색. 성공률 높은 대안 우선.
- **상수**: `STRATEGY_SWITCH_THRESHOLD = 2`
- **의존**: 001, 106

### 117. SelfVerifier — 장비 부족 감지
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 전투 실패 원인이 INSUFFICIENT_EQUIPMENT → 필요 장비 목록 생성. 자동 커리큘럼에 "장비 수집" 목표 추가. ResponseTemplateLoader.get("need_better_equipment").
- **상수**: 없음
- **의존**: 104

### 118. SelfVerifier — 학습 곡선 추적
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 스킬별 시간 경과에 따른 성공률 변화 추적. 상승 → 학습 진행 중. 정체 → 커리큘럼 조정 필요. 하락 → 경고.
- **상수**: `LEARNING_CURVE_WINDOW = 20`
- **의존**: 115

### 119. SelfVerifier — 환경 요인 분리
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 실패가 스킬 문제인지 환경 문제인지 분리. 용암 근처 전투 → ENVIRONMENTAL_HAZARD. 같은 스킬 다른 환경 성공 → 환경 원인. 스킬 성공률에 환경 실패 미반영.
- **상수**: 없음
- **의존**: 102

### 120. SelfVerifier — 타임아웃 검증
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 스킬 실행 시간이 타임아웃 초과 → 자동 실패 판정. BAD_TIMING 원인. 타임아웃 횟수 추적. 반복 시 스킬 재설계 제안.
- **상수**: 없음
- **의존**: 091

### 121. SelfVerifier — 크리티컬 실패 처리
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 동료 사망 → 크리티컬 실패. 해당 스킬 즉시 비활성. 전략 완전 재평가. 사망 원인 분석 후 방지 조건 스킬에 추가.
- **상수**: 없음
- **의존**: 106

### 122. SelfVerifier — 대화 감정 일치 검증
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 대화 톤과 상황 감정 일치 여부 검증. SAD 상황에 유머 → 부적절(실패). HAPPY 상황에 위로 → 부적절. 감정-대화 매칭 점수.
- **상수**: 없음
- **의존**: 099

### 123. SelfVerifier — 연속 성공 보너스
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 같은 스킬 5회 연속 성공 → EXPERT 레벨 자동 승격. 커리큘럼에 "마스터됨" 알림. ResponseTemplateLoader.get("skill_mastered").
- **상수**: `MASTERY_STREAK = 5`
- **의존**: 115

### 124. SelfVerifier — 비교 검증 (이전 vs 현재)
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 이전 실행과 현재 실행 비교. 전투 시간 단축 → 개선. 피해량 감소 → 개선. 개선 점수 계산 → 학습 효과 측정.
- **상수**: 없음
- **의존**: 010

### 125. SelfVerifier — 플레이어 교정 감지
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 플레이어가 동료 행동 교정 ("그거 하지마", "다른 거 해") → RegistryLexicon 매칭 → 현재 스킬 즉시 실패 판정 + 행동 중단.
- **상수**: 없음
- **의존**: 091

### 126. SelfVerifier — 검증 결과 NBT 저장
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 최근 검증 결과 50건 NBT 직렬화. 월드 저장 시 보존. 로드 시 복원하여 학습 연속성 유지.
- **상수**: `MAX_SAVED_RESULTS = 50`
- **의존**: 093

### 127. SelfVerifier — 검증 비활성화 옵션
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: CompanionConfig에서 자기 검증 on/off 설정. off 시 스킬 실행만 하고 검증 스킵. 서버 성능 이슈 시 비활성화 가능.
- **상수**: 없음
- **의존**: 091

### 128. SelfVerifier — 종합 검증 리포트
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: generateReport() — 전체 검증 통계 요약. 가장 강한 스킬, 가장 약한 스킬, 최근 추세, 추천 학습. 플레이어 요청 시 출력.
- **상수**: 없음
- **의존**: 115

### 129. SelfVerifier — 커리큘럼 피드백 연동
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: 검증 결과 → AutoCurriculum에 자동 피드백. 성공 → 다음 단계 제안. 실패 → 현재 단계 반복 or 사전 단계 복귀.
- **상수**: 없음
- **의존**: 051, 091

### 130. SelfVerifier — CompanionBrain 통합
- **파일**: dialogue/verify/SelfVerifier.java
- **작업**: CompanionBrain에서 SelfVerifier 인스턴스 관리. 스킬 실행 후 자동 verify() 호출 체인. 검증 결과 로깅.
- **상수**: 없음
- **의존**: 091

---

## D. 코드 자동 생성 — LLM 기반 (131-160)

### 131. CodeGenerator — 코어 클래스
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: LLM에게 상황 설명 → Java 코드 생성 요청. generateCode(String situation, String objective) → GeneratedCode. gpt-4o-mini 사용. 비동기 실행.
- **상수**: `CODE_GEN_MODEL = "gpt-4o-mini"`
- **의존**: 없음

### 132. GeneratedCode — 생성 코드 래퍼
- **파일**: dialogue/codegen/GeneratedCode.java
- **작업**: record. String sourceCode, String methodName, List<String> requiredItems, List<String> requiredTools, boolean validated. 코드 + 메타데이터.
- **상수**: 없음
- **의존**: 없음

### 133. CodeGenerator — 프롬프트 빌더
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: LLM 프롬프트 구성. 현재 인벤토리, 주변 환경, 사용 가능 API 목록, 제약조건 포함. "Java 메서드로 작성해" 지시. RegistryLexicon 사용 강제.
- **상수**: 없음
- **의존**: 131

### 134. CodeGenerator — 사용 가능 API 목록
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: LLM에게 제공할 API 목록 정의. companion.moveTo(), companion.attack(), companion.placeBlock() 등. 안전한 API만 허용 목록.
- **상수**: 없음
- **의존**: 133

### 135. CodeValidator — 코드 유효성 검증
- **파일**: dialogue/codegen/CodeValidator.java
- **작업**: 생성된 코드 실행 전 검증. 1) 문법 체크 (정규식 기반 기본 구조). 2) 금지 API 호출 없음. 3) RegistryLexicon으로 아이템/블록 존재 확인.
- **상수**: 없음
- **의존**: 132

### 136. CodeValidator — 금지 API 필터
- **파일**: dialogue/codegen/CodeValidator.java
- **작업**: 위험한 API 호출 차단. System.exit(), Runtime.exec(), File IO, 네트워크 호출, 리플렉션 금지. 허용 목록 외 API → 거부.
- **상수**: 없음
- **의존**: 135

### 137. CodeValidator — 아이템 존재 확인
- **파일**: dialogue/codegen/CodeValidator.java
- **작업**: 코드에서 참조하는 아이템/블록 이름 추출 → RegistryLexicon.exists() 확인. "netherite_hoe" 같은 오타/환각 아이템 차단.
- **상수**: 없음
- **의존**: 135

### 138. CodeValidator — 무한 루프 방지
- **파일**: dialogue/codegen/CodeValidator.java
- **작업**: while/for 루프에 iteration limit 삽입. 최대 1000회 반복. 루프 없는 코드도 전체 실행 시간 제한 (5초).
- **상수**: `MAX_LOOP_ITERATIONS = 1000`, `EXECUTION_TIMEOUT_MS = 5000`
- **의존**: 135

### 139. CodeExecutor — 코드 실행 엔진
- **파일**: dialogue/codegen/CodeExecutor.java
- **작업**: 검증 통과된 코드를 안전하게 실행. 별도 스레드에서 비동기 실행 → 게임 틱 블로킹 없음. 실행 결과 SkillResult로 반환.
- **상수**: 없음
- **의존**: 135

### 140. CodeExecutor — 비동기 실행 래퍼
- **파일**: dialogue/codegen/CodeExecutor.java
- **작업**: CompletableFuture<SkillResult> 반환. 메인 스레드에서 결과 폴링 (틱당 1회 체크). 완료 시 메인 스레드에서 결과 처리.
- **상수**: 없음
- **의존**: 139

### 141. CodeExecutor — 실행 실패 처리
- **파일**: dialogue/codegen/CodeExecutor.java
- **작업**: 실행 중 예외 → catch → SkillResult.failure() 반환. 예외 메시지를 LLM에게 전달하여 코드 수정 요청. 스택트레이스 요약.
- **상수**: 없음
- **의존**: 139

### 142. CodeGenerator — 코드 수정 요청
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: 실행 실패 시 에러 메시지 + 원본 코드 → LLM에게 수정 요청. "이 에러를 수정해" 프롬프트. 최대 2회 수정 시도.
- **상수**: `MAX_FIX_ATTEMPTS = 2`
- **의존**: 141

### 143. CodeGenerator — 성공 코드 → 스킬 변환
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: 실행 성공한 코드 → DynamicSkill 객체 생성 → SkillLibrary에 등록. 다음에 같은 상황 → LLM 없이 즉시 실행 ($0).
- **상수**: 없음
- **의존**: 001, 132

### 144. DynamicSkill — 동적 스킬 클래스
- **파일**: dialogue/codegen/DynamicSkill.java
- **작업**: AbstractSkill 확장. 생성된 코드를 실행하는 스킬. sourceCode 필드. execute() 시 CodeExecutor로 실행. 직렬화 시 소스 코드 포함.
- **상수**: 없음
- **의존**: 006, 139

### 145. DynamicSkill — 파라미터 바인딩
- **파일**: dialogue/codegen/DynamicSkill.java
- **작업**: 코드 실행 시 현재 환경 파라미터 바인딩. companion, world, targetEntity, inventory 등을 코드 컨텍스트에 주입.
- **상수**: 없음
- **의존**: 144

### 146. CodeGenerator — 상황 분석기
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: 현재 상황을 LLM에게 설명할 텍스트 생성. 근처 엔티티, 블록, 인벤토리, 시간, 바이옴, 체력 등 구조화된 상황 설명.
- **상수**: 없음
- **의존**: 131

### 147. CodeGenerator — 캐시 관리
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: 유사한 상황 → 이전 생성 코드 캐시 히트. 상황 해시 → 코드 매핑. 캐시 히트 시 LLM 호출 스킵. 비용 $0.
- **상수**: `CODE_CACHE_SIZE = 100`
- **의존**: 131

### 148. CodeGenerator — 비용 추적
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: LLM 호출 비용 추적. 토큰 수 기반 비용 계산. 일일/세션별 비용 집계. 예산 초과 시 코드 생성 비활성화.
- **상수**: `DAILY_BUDGET_CENTS = 50`
- **의존**: 131

### 149. CodeGenerator — 전투 코드 생성 템플릿
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: 전투 상황용 코드 생성 템플릿. 적 타입별 기본 구조 제공. LLM이 세부 전략만 채우도록. 안전한 코드 구조 보장.
- **상수**: 없음
- **의존**: 133

### 150. CodeGenerator — 대화 코드 생성 템플릿
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: 대화 상황용 코드 생성 템플릿. ResponseTemplateLoader 사용 강제. 감정 상태 반영. 하드코딩 방지 가이드라인 프롬프트에 포함.
- **상수**: 없음
- **의존**: 133

### 151. CodeGenerator — 생성 코드 로깅
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: 모든 생성 코드 로그 파일 기록. 시각, 상황, 프롬프트, 생성 코드, 실행 결과. 디버깅/분석용. 로그 파일 크기 제한.
- **상수**: `MAX_LOG_ENTRIES = 200`
- **의존**: 131

### 152. CodeGenerator — 스킬 라이브러리 검색 우선
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: 코드 생성 전 SkillLibrary 검색. 유사 스킬 존재 시 기존 스킬 실행 → LLM 호출 불필요. 유사도 80% 이상 → 기존 스킬 사용.
- **상수**: `SKILL_MATCH_THRESHOLD = 0.8`
- **의존**: 032

### 153. CodeGenerator — 코드 생성 트리거
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: 언제 코드 생성하는지 결정. SkillLibrary에 매칭 스킬 없음 + 새로운 상황 감지 + 자동 커리큘럼 학습 목표 → 코드 생성 트리거.
- **상수**: 없음
- **의존**: 152, 051

### 154. CodeGenerator — 코드 품질 점수
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: 생성 코드 품질 평가. 코드 길이, 복잡도(분기 수), API 사용 적절성, 에러 핸들링 존재 여부. 품질 낮으면 재생성.
- **상수**: `MIN_QUALITY_SCORE = 0.6`
- **의존**: 135

### 155. CodeGenerator — 코드 생성 히스토리
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: 생성된 코드 이력 관리. 성공/실패 통계. 자주 생성되는 패턴 식별 → 기본 스킬로 승격 제안. 최근 100건.
- **상수**: `MAX_HISTORY = 100`
- **의존**: 131

### 156. CodeGenerator — 다단계 코드 생성
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: 복잡한 행동 → 여러 단계로 분해 → 각 단계 코드 생성 → CompositeSkill로 조합. "집 짓기" = 재료 수집 + 기초 + 벽 + 지붕.
- **상수**: `MAX_STEPS = 5`
- **의존**: 035, 131

### 157. CodeGenerator — 안전 모드 실행
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: 처음 생성된 코드는 안전 모드 실행. 블록 파괴/설치 1틱 1개 제한. 이동 범위 32블록 제한. 3회 성공 후 제한 해제.
- **상수**: `SAFE_MODE_RANGE = 32`, `SAFE_MODE_GRADUATIONS = 3`
- **의존**: 139

### 158. CodeGenerator — 코드 생성 비활성화 옵션
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: CompanionConfig에서 코드 생성 on/off. off 시 기존 스킬만 사용. LLM API 키 없으면 자동 비활성화. 수동 비활성화도 가능.
- **상수**: 없음
- **의존**: 131

### 159. CodeGenerator — NBT 직렬화
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: 코드 캐시 + 생성 히스토리 + 비용 통계 NBT 저장. 월드 저장 시 보존. 로드 시 캐시 복원.
- **상수**: 없음
- **의존**: 147, 155

### 160. CodeGenerator — CompanionBrain 통합
- **파일**: dialogue/codegen/CodeGenerator.java
- **작업**: CompanionBrain에서 CodeGenerator 초기화. 새로운 상황 감지 → 스킬 검색 → 미매칭 시 코드 생성 → 실행 → 검증 → 스킬 저장. 전체 파이프라인.
- **상수**: 없음
- **의존**: 131, 152, 153

---

## E. 감정/관계 기반 학습 (161-180)

### 161. EmotionLearningModifier — 감정 기반 학습 속도 조절
- **파일**: ai/emotion/EmotionLearningModifier.java
- **작업**: 감정 상태별 학습 속도 배율. HAPPY → 1.5배. NEUTRAL → 1.0배. SAD → 0.5배. AFRAID → 0.3배. EXCITED → 2.0배. AutoCurriculum에 배율 적용.
- **상수**: HAPPY=1.5, SAD=0.5, AFRAID=0.3, EXCITED=2.0
- **의존**: 051

### 162. EmotionLearningModifier — 학습 중 감정 변화
- **파일**: ai/emotion/EmotionLearningModifier.java
- **작업**: 연속 성공 → HAPPY/EXCITED 전이. 연속 실패 → SAD/FRUSTRATED 전이. EmotionController에 학습 결과 이벤트 전달.
- **상수**: `SUCCESS_STREAK_FOR_HAPPY = 3`, `FAIL_STREAK_FOR_SAD = 3`
- **의존**: 161

### 163. EmotionLearningModifier — BORED 시 자발적 학습
- **파일**: ai/emotion/EmotionLearningModifier.java
- **작업**: BORED 감정 상태 + 할 일 없음 → AutoCurriculum에서 새 학습 목표 요청 → 자발적 학습 시작. BORED 해소 + 스킬 향상.
- **상수**: `BORED_LEARNING_TRIGGER_TICKS = 600`
- **의존**: 051

### 164. RelationshipLearningModifier — 관계 기반 학습 범위
- **파일**: relationship/RelationshipLearningModifier.java
- **작업**: 관계 레벨별 자율 학습 범위 제한. STRANGER → 지시된 것만. ACQUAINTANCE → 기본 자율. FRIENDLY → 확장 자율. TRUSTED → 전체 자율 + 과감한 실험.
- **상수**: 없음
- **의존**: 051

### 165. RelationshipLearningModifier — 높은 신뢰 → 실험 허용
- **파일**: relationship/RelationshipLearningModifier.java
- **작업**: TRUSTED 이상 → 새 전략 실험 허용. 검증 안 된 스킬 시도 가능. 실패 위험 감수. 코드 생성 범위 확대.
- **상수**: 없음
- **의존**: 164

### 166. RelationshipLearningModifier — 낮은 신뢰 → 보수적 행동
- **파일**: relationship/RelationshipLearningModifier.java
- **작업**: STRANGER/ACQUAINTANCE → 검증된 스킬만 사용. 코드 생성 비활성. 안전한 행동만. 실패 시 즉시 중단.
- **상수**: 없음
- **의존**: 164

### 167. PlayerTeachingDetector — 플레이어 교육 감지
- **파일**: dialogue/skill/PlayerTeachingDetector.java
- **작업**: "이렇게 해" "이건 이렇게 하는 거야" 패턴 감지 (RegistryLexicon.matchesTeaching()). 교육 내용 파싱 → 즉시 스킬 등록 시도.
- **상수**: 없음
- **의존**: 001

### 168. PlayerTeachingDetector — 교육 내용 → 스킬 변환
- **파일**: dialogue/skill/PlayerTeachingDetector.java
- **작업**: 플레이어 교육 텍스트 → LLM에게 스킬 코드 생성 요청 → 검증 → SkillLibrary 등록. "크리퍼는 활로 잡아" → CreeperBowSkill 생성.
- **상수**: 없음
- **의존**: 131, 167

### 169. PlayerTeachingDetector — 교육 확인 응답
- **파일**: dialogue/skill/PlayerTeachingDetector.java
- **작업**: 교육 감지 시 ResponseTemplateLoader.get("teaching_acknowledged") 응답. 학습 완료 후 ResponseTemplateLoader.get("teaching_learned").
- **상수**: 없음
- **의존**: 167

### 170. PlayerTeachingDetector — 교육 거부 감지
- **파일**: dialogue/skill/PlayerTeachingDetector.java
- **작업**: "하지 마" "그만해" 패턴 → RegistryLexicon.matchesProhibition(). 해당 행동 영구 금지 목록에 추가. 스킬 비활성화.
- **상수**: 없음
- **의존**: 167

### 171. EmotionLearningModifier — ANGRY 시 공격적 학습
- **파일**: ai/emotion/EmotionLearningModifier.java
- **작업**: ANGRY 상태 → 전투 스킬 학습 가속 (1.3배). 대화 스킬 학습 억제 (0.5배). 공격적 전략 우선 선택.
- **상수**: `ANGRY_COMBAT_MULTIPLIER = 1.3`, `ANGRY_DIALOGUE_MULTIPLIER = 0.5`
- **의존**: 161

### 172. EmotionLearningModifier — TIRED 시 학습 일시 중단
- **파일**: ai/emotion/EmotionLearningModifier.java
- **작업**: TIRED 상태 → 새 학습 목표 생성 중단. 기존 스킬만 사용. 에너지 회복 후(감정 전이) 학습 재개.
- **상수**: 없음
- **의존**: 161

### 173. RelationshipLearningModifier — 관계 레벨 변화 시 학습 범위 재평가
- **파일**: relationship/RelationshipLearningModifier.java
- **작업**: 관계 레벨 변경 이벤트 수신 → 학습 범위 재계산. 레벨 상승 → ResponseTemplateLoader.get("trust_expanded"). 하락 → 범위 축소.
- **상수**: 없음
- **의존**: 164

### 174. EmotionLearningModifier — 감정 안정화 학습
- **파일**: ai/emotion/EmotionLearningModifier.java
- **작업**: 극단적 감정 빈도 추적. 잦은 AFRAID → 생존 스킬 우선 학습. 잦은 ANGRY → 감정 조절 대화 스킬 학습. 감정 안정화.
- **상수**: `EXTREME_EMOTION_THRESHOLD = 5`
- **의존**: 161

### 175. EmotionLearningModifier — 학습 결과 → 감정 피드백 루프
- **파일**: ai/emotion/EmotionLearningModifier.java
- **작업**: 학습 성공 → HAPPY → 학습 가속 → 더 많은 성공 → 선순환. 학습 실패 → SAD → 학습 감속 → 쉬운 목표 → 성공 → HAPPY → 복구. 자동 회복 루프.
- **상수**: 없음
- **의존**: 162

### 176. RelationshipLearningModifier — 협동 학습 보너스
- **파일**: relationship/RelationshipLearningModifier.java
- **작업**: 플레이어와 같이 행동 (근처 16블록 + 같은 활동) → 학습 경험치 1.3배 보너스. cooperation 점수도 증가.
- **상수**: `COOP_LEARNING_BONUS = 1.3`, `COOP_RANGE = 16.0`
- **의존**: 164

### 177. EmotionLearningModifier — NBT 직렬화
- **파일**: ai/emotion/EmotionLearningModifier.java
- **작업**: 감정-학습 상태 NBT 저장. 현재 감정 배율, 연속 성공/실패 카운트, 극단 감정 빈도 직렬화.
- **상수**: 없음
- **의존**: 161

### 178. RelationshipLearningModifier — NBT 직렬화
- **파일**: relationship/RelationshipLearningModifier.java
- **작업**: 관계-학습 상태 NBT 저장. 현재 학습 범위, 실험 허용 여부, 협동 보너스 이력 직렬화.
- **상수**: 없음
- **의존**: 164

### 179. EmotionLearningModifier — CompanionBrain 통합
- **파일**: ai/emotion/EmotionLearningModifier.java
- **작업**: CompanionBrain에서 EmotionLearningModifier 초기화. AutoCurriculum 학습 시 감정 배율 자동 적용. 감정 변화 이벤트 리스너 등록.
- **상수**: 없음
- **의존**: 161, 051

### 180. RelationshipLearningModifier — CompanionBrain 통합
- **파일**: relationship/RelationshipLearningModifier.java
- **작업**: CompanionBrain에서 RelationshipLearningModifier 초기화. 관계 레벨 변화 리스너 등록. 학습 범위 동적 업데이트.
- **상수**: 없음
- **의존**: 164, 051

---

## F. 음성/대화 스킬 진화 (181-200)

### 181. DialoguePatternSkill — 대화 패턴 → 스킬 자동 저장
- **파일**: dialogue/skill/DialoguePatternSkill.java
- **작업**: 성공한 대화 패턴(상황+응답+플레이어 반응) → 자동으로 스킬 등록. 같은 상황 재발 시 검증된 패턴 재사용. SkillLibrary DIALOGUE 카테고리.
- **상수**: `PATTERN_SUCCESS_THRESHOLD = 3`
- **의존**: 001, 100

### 182. DialoguePatternSkill — 패턴 매칭 로직
- **파일**: dialogue/skill/DialoguePatternSkill.java
- **작업**: 현재 상황과 저장된 패턴 매칭. 상황 태그 (시간대, 감정, 관계, 활동) 비교. 유사도 70% 이상 → 패턴 사용.
- **상수**: `PATTERN_MATCH_THRESHOLD = 0.7`
- **의존**: 181

### 183. SituationalResponseOptimizer — 상황별 최적 응답 학습
- **파일**: dialogue/skill/SituationalResponseOptimizer.java
- **작업**: 같은 상황에서 여러 응답 시도 → 플레이어 반응 비교 → 최적 응답 선택. A/B 테스트 방식. 우승 응답 우선 사용.
- **상수**: `MIN_SAMPLES_FOR_OPTIMIZATION = 5`
- **의존**: 100

### 184. SituationalResponseOptimizer — 응답 변형 풀 관리
- **파일**: dialogue/skill/SituationalResponseOptimizer.java
- **작업**: ResponseTemplateLoader의 변형 풀에서 각 변형 성공률 추적. 높은 성공률 변형 가중치 증가. 낮은 성공률 변형 가중치 감소.
- **상수**: 없음
- **의존**: 183

### 185. HumorTracker — 유머 성공률 추적
- **파일**: dialogue/skill/HumorTracker.java
- **작업**: 유머 시도마다 플레이어 반응 기록. 긍정 반응 → 해당 유머 타입 성공률 +1. 부정 → -1. 유머 타입별 랭킹 유지.
- **상수**: 없음
- **의존**: 027

### 186. HumorTracker — 잘 먹히는 농담 재사용
- **파일**: dialogue/skill/HumorTracker.java
- **작업**: 성공률 상위 3개 유머 패턴 → 재사용 빈도 증가. 단, 같은 농담 연속 방지 (최소 30분 간격). 시간 기반 쿨다운.
- **상수**: `HUMOR_REUSE_COOLDOWN_TICKS = 36000`, `TOP_HUMOR_COUNT = 3`
- **의존**: 185

### 187. HumorTracker — 실패 유머 학습
- **파일**: dialogue/skill/HumorTracker.java
- **작업**: 성공률 20% 이하 유머 → 비활성. 새로운 유머 시도 장려. 실패 유머 패턴 분석 (시간대? 감정? 상황?) → 조건부 비활성.
- **상수**: `HUMOR_DISABLE_THRESHOLD = 0.2`
- **의존**: 185

### 188. PlayerPreferenceTracker — 플레이어 대화 선호 학습
- **파일**: dialogue/skill/PlayerPreferenceTracker.java
- **작업**: 플레이어 대화 패턴 분석. 짧은 대답 선호 → 간결 모드. 긴 대화 선호 → 상세 모드. 반응 길이/빈도 기반 판단.
- **상수**: `PREFERENCE_ANALYSIS_WINDOW = 50`
- **의존**: 없음

### 189. PlayerPreferenceTracker — 선호 주제 추적
- **파일**: dialogue/skill/PlayerPreferenceTracker.java
- **작업**: 플레이어가 자주 대화하는 주제 추적. 전투 이야기? 건축 이야기? 탐색? 해당 주제 대화 스킬 우선 사용.
- **상수**: 없음
- **의존**: 188

### 190. PlayerPreferenceTracker — 대화 시간대 선호
- **파일**: dialogue/skill/PlayerPreferenceTracker.java
- **작업**: 플레이어가 많이 대화하는 시간대 추적. 해당 시간대에 자발적 대화 증가. 대화 적은 시간대에는 조용히.
- **상수**: 없음
- **의존**: 188

### 191. VoiceSkillEvolution — 음성 패턴 학습
- **파일**: voice/VoiceSkillEvolution.java
- **작업**: 음성 인식 정확도 추적. 자주 오인식되는 단어 → 보정 매핑 등록. 플레이어 음성 특성 적응.
- **상수**: `MISRECOGNITION_THRESHOLD = 3`
- **의존**: 없음

### 192. VoiceSkillEvolution — 음성 명령 패턴 학습
- **파일**: voice/VoiceSkillEvolution.java
- **작업**: 플레이어 자주 사용하는 음성 명령 패턴 추적. 비표준 명령 → 표준 의도 매핑 학습. "저거 줘" → GIVE_ITEM 매핑.
- **상수**: 없음
- **의존**: 191

### 193. VoiceSkillEvolution — TTS 톤 최적화
- **파일**: voice/VoiceSkillEvolution.java
- **작업**: 감정 상태별 TTS 파라미터 최적화. HAPPY → 높은 피치+빠른 속도. SAD → 낮은 피치+느린 속도. 학습 결과로 파라미터 미세 조정.
- **상수**: 없음
- **의존**: 191

### 194. DialogueSkillEvolutionManager — 대화 스킬 진화 관리
- **파일**: dialogue/skill/DialogueSkillEvolutionManager.java
- **작업**: 대화 스킬 전체 진화 관리. 패턴 저장(181) + 최적화(183) + 유머(185) + 선호(188) + 음성(191) 통합 관리. 틱당 업데이트.
- **상수**: `EVOLUTION_UPDATE_INTERVAL_TICKS = 6000`
- **의존**: 181, 183, 185, 188, 191

### 195. DialogueSkillEvolutionManager — 진화 보고
- **파일**: dialogue/skill/DialogueSkillEvolutionManager.java
- **작업**: 대화 스킬 진화 상태 보고. 학습된 패턴 수, 최적화된 응답 수, 유머 성공률, 선호 프로파일. ResponseTemplateLoader.get("dialogue_evolution_report").
- **상수**: 없음
- **의존**: 194

### 196. DialogueSkillEvolutionManager — SocialStyle 연동
- **파일**: dialogue/skill/DialogueSkillEvolutionManager.java
- **작업**: SocialStyle에 따라 진화 방향 조절. PLAYFUL → 유머 스킬 우선 진화. QUIET → 간결 응답 최적화. ADAPTIVE → 플레이어 선호 우선.
- **상수**: 없음
- **의존**: 194

### 197. DialogueSkillEvolutionManager — 대화 스킬 퇴화 방지
- **파일**: dialogue/skill/DialogueSkillEvolutionManager.java
- **작업**: 오래 사용 안 된 대화 스킬 성공률 서서히 감소 (기억 감퇴 시뮬레이션). 완전 소멸 전 "복습" 시도. 핵심 스킬은 퇴화 면제.
- **상수**: `DECAY_INTERVAL_TICKS = 72000`, `DECAY_RATE = 0.05`
- **의존**: 194

### 198. DialogueSkillEvolutionManager — NBT 직렬화
- **파일**: dialogue/skill/DialogueSkillEvolutionManager.java
- **작업**: 진화 상태 전체 NBT 저장. 패턴 데이터, 최적화 결과, 유머 통계, 선호 프로파일, 음성 보정 매핑 직렬화.
- **상수**: 없음
- **의존**: 194

### 199. DialogueSkillEvolutionManager — CompanionBrain 통합
- **파일**: dialogue/skill/DialogueSkillEvolutionManager.java
- **작업**: CompanionBrain에서 DialogueSkillEvolutionManager 초기화. 대화 종료 이벤트 리스너. 틱 업데이트 등록. NBT 저장/로드 훅.
- **상수**: 없음
- **의존**: 194

### 200. V6 전체 파이프라인 통합 — CODEX1 범위
- **파일**: dialogue/skill/SkillLibrary.java
- **작업**: V6 전체 흐름 통합 확인. 상황 감지 → 스킬 검색 → 미매칭 시 코드 생성 → 실행 → 자기 검증 → 성공 시 스킬 저장 → 커리큘럼 피드백 → 감정/관계 반영. 전체 파이프라인 동작 확인.
- **상수**: 없음
- **의존**: 050, 090, 130, 160, 179, 180, 199

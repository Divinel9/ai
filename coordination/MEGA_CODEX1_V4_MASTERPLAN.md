# CODEX1 메가 지시서 V4 — 살아있는 동료 (001-300)

## 절대 규칙
1. 질문하지 마라.
2. RegistryLexicon 키워드 추가 금지.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox). float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: combat/*, dialogue/*, voice/*, relationship/*, ai/emotion/*, ai/personality/*
6. 하드코딩 금지 — 한국어 문자열을 코드에 직접 쓰지 마라. ❌ contains("빨리") ❌ has(text,"그거") ❌ static final String[]={...}. 모든 한국어 키워드는 RegistryLexicon.matchesX() 사용. 응답 문자열은 responses.json에서 ResponseTemplateLoader.get()으로 로드.
7. 50개 단위로 진행. 멈추지 마라.
8. 에러 시 TODO 남기고 다음.
9. 새 파일 최소화. 기존 파일 수정 우선.
10. emitCode() 스텁 금지. 실제 로직 필수.

---

## V4 핵심 원칙
- "살아있는 동료"란: 동료가 스스로 말을 걸고, 감정에 따라 말투가 바뀌고, 과거를 기억하며 대화하고, 농담과 장난을 치고, 플레이어의 스타일에 적응하며, 가르침을 받아들이는 것이다.
- 모든 대화 응답은 ResponseTemplateLoader.get(key, fallback)로 로드한다. 코드에 직접 한국어를 쓰지 않는다.
- 기존 EmotionController, EmotionToneMapper, SocialStyle, PersonalityType 등은 이미 완전히 동작한다. 이들을 **활용**하여 새 기능을 만든다.
- ProactiveDialogueTrigger(30줄 스텁), HumorInjector(32줄 스켈레톤), TeachingAcknowledger(30줄 스켈레톤)를 확장한다. 새 클래스가 아니라 기존 클래스에 살을 붙인다.
- VoiceEmotionToneMapper(기존 35줄)를 확장하여 감정별 TTS 파라미터를 완성한다.

---

## 메가 체크리스트
- [x] A-001 ~ A-050: 자발적 대화 시스템 (ProactiveDialogueTrigger 확장)
- [x] B-051 ~ B-095: 감정 대화 톤 & 음성 변조 (EmotionToneMapper + VoiceEmotionToneMapper 확장)
- [x] C-096 ~ C-140: 기억 활용 대화 (MemorySystem 기반 회상/참조)
- [x] D-141 ~ D-195: 장난기/유머 시스템 (HumorInjector 확장 + 장난/과장/겁쟁이)
- [x] E-196 ~ E-240: SocialStyle 통합 & 플레이어 적응 (PlayerStyleMirror)
- [x] F-241 ~ F-275: 교육 시스템 (TeachingAcknowledger 확장)
- [x] G-276 ~ G-300: responses.json 템플릿 채우기
- [x] H-301 ~ H-340: 추가 기능 (통계/성장/이름변경/사망메시지)
- [x] I-341 ~ I-380: WOW 기능 (선물/복수/기념일/꽃/취향/주크박스)
- [x] J-381 ~ J-400: 대화 디테일 (전투중대답/거리반응/생각딜레이/등돌림감지)
- [x] K-401 ~ K-430: 리얼리즘 (공격쿨다운/방패/크리퍼회피/응답최적화/사운드/공격면역)

---

## A. 자발적 대화 시스템 (001-050)

### 001. ProactiveDialogueTrigger — 트리거 엔진 리팩토링
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: 기존 스텁 리팩토링. tick(CompanionEntity, long currentTick) 메서드, TriggerCandidate record(String type, double priority, String contextCode), evaluateAll() → 모든 check* 호출 후 최고 우선순위 후보 반환. canTrigger() 쿨다운 검증.
- **상수**: `PROACTIVE_COOLDOWN_TICKS = 6000`, `MAX_CANDIDATES = 10`
- **의존**: CompanionEntity

### 002. ProactiveDialogueTrigger — 쿨다운 관리
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: lastTriggerTick 필드, canTrigger(long currentTick) → 쿨다운 체크, resetCooldown(long currentTick) 호출 후 리셋. 같은 타입 recentTriggerTypes 맵 관리 — 동일 타입 3분 내 반복 금지.
- **상수**: `MIN_INTERVAL_TICKS = 3000`, `SAME_TYPE_COOLDOWN_TICKS = 3600`
- **의존**: 001

### 003. ProactiveDialogueTrigger — 거리 기반 필터
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: adjustByDistance(double distToPlayer) — 20블록 초과 시 비활성, 10블록 이내 시 쿨다운 0.7배. 메서드가 쿨다운 배수 double 반환.
- **상수**: `TALK_MAX_DIST = 20.0`, `TALK_CLOSE_DIST = 10.0`, `CLOSE_DIST_MULT = 0.7`
- **의존**: 001

### 004. ProactiveDialogueTrigger — 전투/수면 억제
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: shouldSuppress(CompanionEntity) — 전투 중이면 ENEMY_WARNING/DANGER만 허용, 수면 중이면 전체 억제. boolean 반환.
- **상수**: 없음
- **의존**: 001

### 005. ProactiveDialogueTrigger — 적 경고 트리거
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkEnemyWarning(CompanionEntity) — 반경 24블록 내 적대몹 감지 시 TriggerCandidate("enemy_warning", 0.99, 몹이름+수 코드). world.getEntitiesByClass로 HostileEntity 스캔.
- **상수**: `ENEMY_SCAN_RADIUS = 24.0`, `ENEMY_TRIGGER_PRIORITY = 0.99`
- **의존**: 001

### 006. ProactiveDialogueTrigger — 밤 알림 트리거
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkNightApproach(CompanionEntity) — 게임 시간 12000~13000 사이 진입 시 1회 트리거. 하루 1회 플래그.
- **상수**: `DUSK_START = 12000L`, `DUSK_END = 13000L`, `NIGHT_TRIGGER_PRIORITY = 0.7`
- **의존**: 001

### 007. ProactiveDialogueTrigger — 배고픔/체력 경고 트리거
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkHealthWarning(CompanionEntity) — 동료 HP 50% 이하 시 음식 보유 여부 확인 후 트리거.
- **상수**: `HEALTH_WARNING_THRESHOLD = 0.5`, `HEALTH_TRIGGER_PRIORITY = 0.85`
- **의존**: 001

### 008. ProactiveDialogueTrigger — 할 일 없음(지루함) 트리거
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkIdleBoredom(CompanionEntity, long currentTick) — IDLE 상태 60초 이상 시 트리거. companion.getTaskQueue() 비어있는지 확인.
- **상수**: `IDLE_BOREDOM_TICKS = 1200`, `BOREDOM_PRIORITY = 0.4`
- **의존**: 001

### 009. ProactiveDialogueTrigger — 다이아/희귀 아이템 발견 트리거
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkRareItemPickup(CompanionEntity) — 인벤 스냅샷 이전/이후 비교. 다이아, 에메랄드, 네더라이트, 인챈트 아이템 감지 시 흥분 트리거. 이전 인벤 해시를 필드로 유지.
- **상수**: `RARE_ITEM_PRIORITY = 0.92`
- **의존**: 001

### 010. ProactiveDialogueTrigger — 날씨 변화 트리거
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkWeatherChange(CompanionEntity) — 이전 날씨 상태 캐시. 맑음→비, 비→천둥, 천둥→맑음 전환 감지.
- **상수**: `WEATHER_TRIGGER_PRIORITY = 0.5`
- **의존**: 001

### 011. ProactiveDialogueTrigger — 새 바이옴 진입 트리거
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkBiomeChange(CompanionEntity) — 현재 바이옴 ID 캐시, 변경 시 트리거.
- **상수**: `BIOME_TRIGGER_PRIORITY = 0.65`
- **의존**: 001

### 012. ProactiveDialogueTrigger — 플레이어 귀환 트리거
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkPlayerReturn(CompanionEntity) — 플레이어가 50블록 이상 떠났다가 10블록 이내로 돌아올 때 인사 트리거. maxDistSeen 필드 추적.
- **상수**: `PLAYER_AWAY_DIST = 50.0`, `RETURN_CLOSE_DIST = 10.0`, `RETURN_PRIORITY = 0.8`
- **의존**: 001

### 013. ProactiveDialogueTrigger — 전투 후 감상 트리거
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkPostCombatReflection(CompanionEntity, long currentTick) — CombatController.isInCombat() false 전환 후 10초 경과 시 감상 트리거. 전투 중 처치 수 컨텍스트 포함.
- **상수**: `POST_COMBAT_DELAY_TICKS = 200`, `POST_COMBAT_PRIORITY = 0.75`
- **의존**: combat/CombatController

### 014. ProactiveDialogueTrigger — 새벽 인사 트리거
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkMorningGreeting(CompanionEntity) — 게임 시간 0~1000 범위에서 하루 1회 인사 트리거. lastMorningDay 필드로 중복 방지.
- **상수**: `MORNING_START = 0L`, `MORNING_END = 1000L`, `MORNING_PRIORITY = 0.55`
- **의존**: 001

### 015. ProactiveDialogueTrigger — 위험 지역 경고 트리거
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkDangerZone(CompanionEntity) — 반경 8블록 내 용암/높은 절벽(Y차이 10+) 감지 시 경고 트리거.
- **상수**: `DANGER_SCAN_RADIUS = 8.0`, `CLIFF_HEIGHT = 10`, `DANGER_PRIORITY = 0.92`
- **의존**: 001

### 016. ProactiveDialogueTrigger — 플레이어 사망 반응 트리거
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: onPlayerDeath(CompanionEntity) — 플레이어 사망 이벤트 감지 시 걱정 트리거. 쿨다운 무시 강제 발동.
- **상수**: `PLAYER_DEATH_PRIORITY = 0.98`
- **의존**: 001

### 017. ProactiveDialogueTrigger — 인벤토리 풀 알림
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkInventoryFull(CompanionEntity) — 인벤 슬롯 90% 이상 사용 시 정리 제안 트리거.
- **상수**: `INV_FULL_THRESHOLD = 0.9`, `INV_FULL_PRIORITY = 0.6`
- **의존**: 001

### 018. ProactiveDialogueTrigger — 첫 만남 특수 대화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkFirstMeeting(CompanionEntity) — RelationshipState trust==0이면 자기소개 트리거. 1회만. hasIntroduced 필드.
- **상수**: `FIRST_MEETING_PRIORITY = 1.0`
- **의존**: relationship/RelationshipState

### 019. ProactiveDialogueTrigger — 관계 마일스톤 축하
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkRelationshipMilestone(CompanionEntity) — RelationshipMilestoneTracker에서 최근 마일스톤 확인, 새 마일스톤이면 축하 트리거. 마지막 확인 마일스톤 캐시.
- **상수**: `MILESTONE_PRIORITY = 0.85`
- **의존**: relationship/RelationshipMilestoneTracker

### 020. ProactiveDialogueTrigger — 채굴 중 잡담
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkMiningChatter(CompanionEntity, long currentTick) — 채굴 작업 30초 이상 지속 시 잡담 트리거. 작업 시작 틱 추적.
- **상수**: `MINING_CHATTER_TICKS = 600`, `MINING_CHATTER_PRIORITY = 0.35`
- **의존**: 001

### 021. ProactiveDialogueTrigger — 구조물 발견 트리거
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkStructureDiscovery(CompanionEntity) — world.getStructureAccessor() 사용하여 마을/사원/요새 등 근처 진입 시 보고. 이미 보고한 구조물 좌표 세트로 중복 방지.
- **상수**: `STRUCTURE_SCAN_RADIUS = 48.0`, `STRUCTURE_PRIORITY = 0.75`
- **의존**: 001

### 022. ProactiveDialogueTrigger — 음식 공유 제안
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkFoodOffer(CompanionEntity) — 동료가 음식 보유 + 플레이어 HP 60% 이하 시 음식 제안 트리거.
- **상수**: `PLAYER_HP_OFFER_THRESHOLD = 0.6`, `FOOD_OFFER_PRIORITY = 0.7`
- **의존**: 001

### 023. ProactiveDialogueTrigger — 함께한 시간 감상
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkTimeTogether(CompanionEntity) — 게임 내 3일(72000틱) 경과마다 감상 트리거. daysTogether 카운터.
- **상수**: `DAYS_TOGETHER_INTERVAL_TICKS = 72000L`, `TIME_REFLECT_PRIORITY = 0.45`
- **의존**: 001

### 024. ProactiveDialogueTrigger — 스킬 레벨업 자랑
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkSkillLevelUp(CompanionEntity) — LearningEpisodeTracker에서 최근 레벨업 확인, 새 레벨업이면 자랑 트리거.
- **상수**: `LEVELUP_PRIORITY = 0.65`
- **의존**: memory/LearningEpisodeTracker

### 025. ProactiveDialogueTrigger — LLM 분위기 대화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkMoodConversation(CompanionEntity, long currentTick) — 특별 이벤트 없고 12000틱 이상 쿨다운 경과 시 LLM 기반 자유 대화 트리거. EmotionController에서 현재 감정 가져와 컨텍스트에 포함.
- **상수**: `MOOD_TRIGGER_PRIORITY = 0.3`, `MOOD_COOLDOWN_TICKS = 12000`
- **의존**: ai/emotion/EmotionController

### 026. ProactiveDialogueTrigger — 기억 참조 대화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkMemoryRecall(CompanionEntity) — MemorySystem에서 현재 바이옴/위치와 관련된 과거 이벤트 조회. 결과 있으면 회상 트리거.
- **상수**: `MEMORY_TRIGGER_PRIORITY = 0.6`
- **의존**: memory/MemorySystem

### 027. ProactiveDialogueTrigger — 응답 선택기
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: selectResponse(TriggerCandidate) — 규칙 기반 트리거는 ResponseTemplateLoader.get("proactive." + candidate.type(), fallback) 호출. LLM 기반은 buildProactivePrompt() 호출.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 028. ProactiveDialogueTrigger — LLM 프롬프트 빌더
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: buildProactivePrompt(TriggerCandidate, EmotionState, SocialStyle) — 현재 감정+상황+성격 키를 조합하여 LLM 시스템 프롬프트 문자열 생성. 200토큰 이내.
- **상수**: `MAX_PROMPT_TOKENS = 200`
- **의존**: 025

### 029. ProactiveDialogueTrigger — 관계 레벨별 빈도 조절
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: adjustByRelationship(int trustLevel) — trust 높으면 쿨다운 0.7배, 낮으면 1.5배. double 배수 반환.
- **상수**: `HIGH_TRUST_COOLDOWN_MULT = 0.7`, `LOW_TRUST_COOLDOWN_MULT = 1.5`, `HIGH_TRUST_THRESHOLD = 60`
- **의존**: relationship/RelationshipState

### 030. ProactiveDialogueTrigger — 감정 기반 트리거 가중치
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: adjustByEmotion(EmotionState) — HAPPY면 대화 빈도 1.3배, TIRED면 0.5배, AFRAID면 경고 트리거만 활성화. double 배수 반환.
- **상수**: `HAPPY_WEIGHT_BOOST = 1.3`, `TIRED_WEIGHT_PENALTY = 0.5`
- **의존**: ai/emotion/EmotionController

### 031. ProactiveDialogueTrigger — SocialStyle 빈도 조절
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: adjustByStyle(SocialStyle) — SocialStyle.dialogueFrequencyMultiplier()를 쿨다운 제수로 사용. QUIET는 쿨다운 3.3배, PLAYFUL은 0.67배.
- **상수**: 없음
- **의존**: ai/personality/SocialStyle

### 032. ProactiveDialogueTrigger — 중요도 기반 강제 트리거
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: forceIfCritical(TriggerCandidate) — priority 0.95 이상이면 쿨다운 무시하고 즉시 발동.
- **상수**: `CRITICAL_PRIORITY_THRESHOLD = 0.95`
- **의존**: 001

### 033. ProactiveDialogueTrigger — 트리거 로그
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: logTrigger(TriggerCandidate, long tick) — ArrayDeque에 최근 10개 발동 기록 저장. getRecentTriggers() → List<String> 반환.
- **상수**: `TRIGGER_LOG_SIZE = 10`
- **의존**: 001

### 034. ProactiveDialogueTrigger — NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: writeNbt(NbtCompound) / readNbt(NbtCompound) — lastTriggerTick, hasIntroduced, lastMorningDay, daysTogether 저장/로드.
- **상수**: 없음
- **의존**: 002

### 035. ProactiveDialogueTrigger — 건축 완료 감상
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: checkBuildCompletion(CompanionEntity) — 태스크 큐에서 BUILD 타입 완료 이벤트 감지 시 자랑/감상 트리거.
- **상수**: `BUILD_COMPLETE_PRIORITY = 0.7`
- **의존**: 001

### 036. ProactiveDialogueTrigger — 통계 수집
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: getStats() — 트리거 타입별 발동 횟수 Map<String,Integer>, 마지막 발동 틱 Map<String,Long> 반환.
- **상수**: 없음
- **의존**: 033

### 037. ProactiveDialogueTrigger — tick 통합 메서드
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: tick(CompanionEntity, long currentTick) → Optional<String> 반환. 전체 파이프라인 실행: 억제 체크 → 거리 체크 → evaluateAll() → 빈도 조절 → forceIfCritical → selectResponse. 이것이 외부 호출 인터페이스.
- **상수**: 없음
- **의존**: 001-036

### 038. ProactiveReportTrigger — 이벤트 타입 확장
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveReportTrigger.java
- **작업**: 기존 ReportPriority에 INFORMATIONAL 추가. getReportPriority에 rare_item, biome_change, structure_found 등 이벤트 타입 지원 추가. 각 타입별 쿨다운 분리.
- **상수**: `INFORMATIONAL_COOLDOWN_TICKS = 1200L`
- **의존**: 없음

### 039. ProactiveReportTrigger — 보고 포맷팅
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveReportTrigger.java
- **작업**: formatReport(String eventType, String contextCode) → String. ResponseTemplateLoader에서 "report." + eventType 키로 템플릿 로드 후 contextCode 치환.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 040. ProactiveReportTrigger — 보고 빈도 제어기
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveReportTrigger.java
- **작업**: Map<String,Long> lastReportByType 관리. shouldReport 오버로드: shouldReport(String eventType, long currentTick) — 타입별 개별 쿨다운 체크.
- **상수**: 없음
- **의존**: 038

### 041. ProactiveReportTrigger — 억제 조건
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveReportTrigger.java
- **작업**: shouldSuppress(boolean inCombat, boolean sleeping) — 수면 중 전체 억제, 전투 중 CRITICAL만 허용.
- **상수**: 없음
- **의존**: 038

### 042. ProactiveReportTrigger — NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveReportTrigger.java
- **작업**: writeNbt(NbtCompound) / readNbt(NbtCompound) — lastReportByType 맵 저장/로드.
- **상수**: 없음
- **의존**: 040

### 043. ResponseTemplateLoader — getWithEmotion 메서드
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ResponseTemplateLoader.java
- **작업**: getWithEmotion(String key, String fallback, EmotionState emotion) — key + "." + emotion.name().toLowerCase() 시도, 없으면 key 시도, 없으면 fallback.
- **상수**: 없음
- **의존**: ai/emotion/EmotionState

### 044. ResponseTemplateLoader — getWithRelation 메서드
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ResponseTemplateLoader.java
- **작업**: getWithRelation(String key, String fallback, int trustLevel) — trust 80+ → key+".friendly", 60+ → key+".casual", 기본 → key+".formal". 없으면 fallback.
- **상수**: `TRUST_CASUAL_THRESHOLD = 60`, `TRUST_FRIENDLY_THRESHOLD = 80`
- **의존**: 없음

### 045. ResponseTemplateLoader — getWithStyle 메서드
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ResponseTemplateLoader.java
- **작업**: getWithStyle(String key, String fallback, SocialStyle style) — key + "." + style.promptKey() 시도, 없으면 key 시도.
- **상수**: 없음
- **의존**: ai/personality/SocialStyle

### 046. ResponseTemplateLoader — reload 메서드
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ResponseTemplateLoader.java
- **작업**: reload() — TEMPLATES 클리어, loaded=false, ensureLoaded() 재호출. 핫 리로드 지원.
- **상수**: 없음
- **의존**: 없음

### 047. ResponseTemplateLoader — 키 존재 확인
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ResponseTemplateLoader.java
- **작업**: hasKey(String key) → boolean. getAll(String key) → List<String> (빈 리스트 안전 반환).
- **상수**: 없음
- **의존**: 없음

### 048. ResponseTemplateLoader — 변형 카운트
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ResponseTemplateLoader.java
- **작업**: variantCount(String key) → int. 디버그 명령어에서 등록된 응답 수 확인용.
- **상수**: 없음
- **의존**: 없음

### 049. ResponseTemplateLoader — 중복 방지 선택
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ResponseTemplateLoader.java
- **작업**: getAvoidingRecent(String key, String fallback, String lastUsed) — lastUsed와 다른 변형 반환. 변형 1개뿐이면 그대로 반환.
- **상수**: 없음
- **의존**: 없음

### 050. ProactiveDialogueTrigger — 테스트 데이터 검증
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ProactiveDialogueTrigger.java
- **작업**: selfTest() — 각 트리거 타입 TriggerCandidate 수동 생성, selectResponse 호출 확인, 쿨다운 리셋/재평가 검증. 실제 월드 없이 동작하는 단위 검증용.
- **상수**: 없음
- **의존**: 037

---

## B. 감정 대화 톤 & 음성 변조 (051-095)

### 051. EmotionToneMapper — 톤별 응답 길이 배수
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/EmotionToneMapper.java
- **작업**: getResponseLengthMultiplier(EmotionState) → double. HAPPY=1.2, EXCITED=1.3, SAD=0.8, TIRED=0.6, AFRAID=0.5, ALERT=0.4, BORED=0.7, CALM=1.0.
- **상수**: 위 값들을 static final double로 정의
- **의존**: 없음

### 052. EmotionToneMapper — 톤별 문장 속도 배수
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/EmotionToneMapper.java
- **작업**: getSpeechSpeedMultiplier(EmotionState) → double. ALERT=1.4, EXCITED=1.3, HAPPY=1.1, CALM=1.0, SAD=0.85, TIRED=0.75, BORED=0.9, AFRAID=1.2.
- **상수**: 위 값들을 static final double로 정의
- **의존**: 없음

### 053. EmotionToneMapper — 톤별 감탄사 확률
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/EmotionToneMapper.java
- **작업**: getExclamationRate(EmotionState) → double. HAPPY=0.3, EXCITED=0.5, AFRAID=0.4, ALERT=0.2, SAD=0.05, TIRED=0.02, BORED=0.05, CALM=0.1.
- **상수**: 위 값들을 static final double로 정의
- **의존**: 없음

### 054. EmotionToneMapper — 톤별 LLM 프롬프트 지시어
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/EmotionToneMapper.java
- **작업**: getLlmToneInstruction(EmotionState) → String. 각 감정별 영문 지시어 반환 (예: HAPPY→"Respond with warm, upbeat energy", AFRAID→"Respond with caution and worry"). 영문이므로 하드코딩 가능.
- **상수**: 없음
- **의존**: 없음

### 055. EmotionToneMapper — 복합 감정 톤 매핑
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/EmotionToneMapper.java
- **작업**: mapCompoundTone(EmotionState primary, EmotionState secondary) → String toneCode. 두 감정 조합 시 혼합 톤 코드 반환. 예: HAPPY+TIRED → "dialogue:tone:gentle".
- **상수**: 없음
- **의존**: ai/emotion/CompoundEmotionState

### 056. EmotionToneMapper — 감정 강도별 톤 단계
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/EmotionToneMapper.java
- **작업**: getToneLevel(EmotionState emotion, double intensity) → int (1~3). intensity 0.0~0.33=1(약), 0.33~0.66=2(중), 0.66~1.0=3(강). LLM 프롬프트에서 강도 표현에 사용.
- **상수**: `LEVEL_MID_THRESHOLD = 0.33`, `LEVEL_HIGH_THRESHOLD = 0.66`
- **의존**: 없음

### 057. EmotionToneMapper — 감정→SocialStyle 톤 보정
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/EmotionToneMapper.java
- **작업**: adjustToneForStyle(EmotionState emotion, SocialStyle style) → String toneCode. PLAYFUL 스타일이면 SAD→"dialogue:tone:mellow"(덜 슬픔), QUIET 스타일이면 EXCITED→"dialogue:tone:calm_happy"(절제됨).
- **상수**: 없음
- **의존**: ai/personality/SocialStyle

### 058. EmotionDialogueToneMapper — 새 클래스 생성
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/EmotionDialogueToneMapper.java
- **작업**: 새 클래스. EmotionToneMapper의 고수준 래퍼. buildToneContext(EmotionState, double intensity, SocialStyle) → ToneContext record 반환. ToneContext(String toneCode, double lengthMult, double speedMult, double exclamationRate, String llmInstruction, int toneLevel).
- **상수**: 없음
- **의존**: 051-057

### 059. EmotionDialogueToneMapper — 대화 생성 시 톤 적용
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/EmotionDialogueToneMapper.java
- **작업**: applyToneToResponse(String rawResponse, ToneContext tone) → String. 길이 배수에 따라 응답 자르기(maxLength = 기본길이*lengthMult), 톤레벨3이면 감탄사 코드 앞에 추가.
- **상수**: `BASE_RESPONSE_LENGTH = 100`
- **의존**: 058

### 060. EmotionDialogueToneMapper — 시간대별 톤 보정
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/EmotionDialogueToneMapper.java
- **작업**: adjustToneForTimeOfDay(ToneContext base, long gameTime) → ToneContext. 밤(13000~23000) TIRED 성향 가중, 새벽(0~2000) CALM 성향 가중.
- **상수**: `NIGHT_START = 13000L`, `NIGHT_END = 23000L`, `NIGHT_TIRED_BOOST = 0.15`
- **의존**: 058

### 061. EmotionDialogueToneMapper — 전투 중 톤 오버라이드
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/EmotionDialogueToneMapper.java
- **작업**: overrideToneForCombat(ToneContext base, boolean inCombat) → ToneContext. 전투 중이면 speedMult 최소 1.2, lengthMult 최대 0.6, toneCode를 "dialogue:tone:urgent"로 오버라이드.
- **상수**: `COMBAT_MIN_SPEED = 1.2`, `COMBAT_MAX_LENGTH = 0.6`
- **의존**: 058

### 062. EmotionDialogueToneMapper — 위험도별 톤 조정
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/EmotionDialogueToneMapper.java
- **작업**: adjustToneForDanger(ToneContext base, double dangerLevel) → ToneContext. dangerLevel 0.0~1.0. 0.7+ 이면 urgent 방향, 0.3 이하면 relaxed 방향.
- **상수**: `HIGH_DANGER_THRESHOLD = 0.7`, `LOW_DANGER_THRESHOLD = 0.3`
- **의존**: 058

### 063. EmotionDialogueToneMapper — 관계별 톤 조정
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/EmotionDialogueToneMapper.java
- **작업**: adjustToneForRelationship(ToneContext base, int trustLevel) → ToneContext. trust 높으면 exclamationRate 약간 증가(친근), trust 낮으면 감소(격식).
- **상수**: `TRUST_EXCLAMATION_BONUS = 0.1`, `TRUST_EXCLAMATION_PENALTY = -0.05`
- **의존**: 058

### 064. VoiceEmotionToneMapper — 감정별 pitch 매핑
- **파일**: src/main/java/dev/aicompanion/mod/voice/VoiceEmotionToneMapper.java
- **작업**: mapPitch(EmotionState) → double. HAPPY=1.1, EXCITED=1.2, SAD=0.9, TIRED=0.85, AFRAID=1.15, ALERT=1.1, BORED=0.95, CALM=1.0.
- **상수**: 위 값들을 static final double로 정의
- **의존**: 없음

### 065. VoiceEmotionToneMapper — 감정별 volume 매핑
- **파일**: src/main/java/dev/aicompanion/mod/voice/VoiceEmotionToneMapper.java
- **작업**: mapVolume(EmotionState) → double. ALERT=1.3, EXCITED=1.2, HAPPY=1.1, CALM=1.0, SAD=0.8, TIRED=0.7, BORED=0.85, AFRAID=0.9.
- **상수**: 위 값들을 static final double로 정의
- **의존**: 없음

### 066. VoiceEmotionToneMapper — 감정별 pause 길이
- **파일**: src/main/java/dev/aicompanion/mod/voice/VoiceEmotionToneMapper.java
- **작업**: mapPauseDuration(EmotionState) → int (밀리초). SAD=800, TIRED=1000, CALM=500, HAPPY=300, EXCITED=200, ALERT=150, AFRAID=250, BORED=700.
- **상수**: 위 값들을 static final int로 정의
- **의존**: 없음

### 067. VoiceEmotionToneMapper — 감정별 TTS instruction 빌더
- **파일**: src/main/java/dev/aicompanion/mod/voice/VoiceEmotionToneMapper.java
- **작업**: buildTtsInstruction(EmotionState, double intensity) → String. VoiceEmotionTone.instructionSuffix()에 강도 수식어 추가. intensity 0.7+ → "very", 0.4~0.7 → "", 0.4 미만 → "slightly".
- **상수**: `HIGH_INTENSITY_THRESHOLD = 0.7`, `LOW_INTENSITY_THRESHOLD = 0.4`
- **의존**: voice/VoiceEmotionTone

### 068. VoiceEmotionToneMapper — 복합 감정 음성 파라미터
- **파일**: src/main/java/dev/aicompanion/mod/voice/VoiceEmotionToneMapper.java
- **작업**: mapCompoundVoice(EmotionState primary, EmotionState secondary) → VoiceParams record(double speed, double pitch, double volume, String voice, String instruction). 두 감정의 파라미터를 0.7:0.3 비율로 혼합.
- **상수**: `PRIMARY_WEIGHT = 0.7`, `SECONDARY_WEIGHT = 0.3`
- **의존**: 064-066

### 069. EmotionVoiceModifier — 새 클래스 생성
- **파일**: src/main/java/dev/aicompanion/mod/voice/EmotionVoiceModifier.java
- **작업**: 새 클래스. modify(VoiceReplyRequest request, EmotionState emotion, double intensity) → VoiceReplyRequest. 기존 request를 감정 파라미터가 적용된 새 VoiceReplyRequest로 복사 생성.
- **상수**: 없음
- **의존**: voice/VoiceReplyRequest, voice/VoiceEmotionToneMapper

### 070. EmotionVoiceModifier — 강도별 음성 스케일링
- **파일**: src/main/java/dev/aicompanion/mod/voice/EmotionVoiceModifier.java
- **작업**: scaleByIntensity(double baseValue, double intensity, double maxDeviation) → double. intensity가 높을수록 baseValue에서 멀어짐. clamp(baseValue*(1 + (intensity-0.5)*maxDeviation), 0.5, 2.0).
- **상수**: `MIN_SCALE = 0.5`, `MAX_SCALE = 2.0`
- **의존**: 069

### 071. EmotionVoiceModifier — SocialStyle별 음성 보정
- **파일**: src/main/java/dev/aicompanion/mod/voice/EmotionVoiceModifier.java
- **작업**: adjustForStyle(VoiceReplyRequest request, SocialStyle style) → VoiceReplyRequest. PLAYFUL이면 pitch 약간 높게(+0.05), QUIET면 volume 약간 낮게(-0.1).
- **상수**: `PLAYFUL_PITCH_BONUS = 0.05`, `QUIET_VOLUME_PENALTY = -0.1`
- **의존**: ai/personality/SocialStyle

### 072. EmotionVoiceModifier — 전투 음성 오버라이드
- **파일**: src/main/java/dev/aicompanion/mod/voice/EmotionVoiceModifier.java
- **작업**: overrideForCombat(VoiceReplyRequest request) → VoiceReplyRequest. 전투 중이면 emotionTone을 URGENT로, speed 최소 1.3으로 강제.
- **상수**: `COMBAT_MIN_SPEED = 1.3`
- **의존**: 069

### 073. EmotionVoiceModifier — 감정 전환 시 음성 페이드
- **파일**: src/main/java/dev/aicompanion/mod/voice/EmotionVoiceModifier.java
- **작업**: calculateTransitionFade(EmotionState prev, EmotionState current, long ticksSinceTransition) → double (0.0~1.0). 전환 직후 0.0, 200틱 후 1.0. 현재 감정 파라미터에 fade 비율 적용.
- **상수**: `TRANSITION_FADE_TICKS = 200`
- **의존**: 069

### 074. EmotionVoiceModifier — 위스퍼/외침 모드
- **파일**: src/main/java/dev/aicompanion/mod/voice/EmotionVoiceModifier.java
- **작업**: applyVolumeMode(VoiceReplyRequest request, EmotionState emotion) → VoiceReplyRequest. AFRAID+highIntensity → 위스퍼(volume 0.4, speed 0.8), EXCITED+highIntensity → 외침(volume 1.5, speed 1.4).
- **상수**: `WHISPER_VOLUME = 0.4`, `SHOUT_VOLUME = 1.5`
- **의존**: 069

### 075. CombatDialogueEmitter — 감정 톤 연동
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java
- **작업**: 기존 emitDialogue 메서드에 EmotionState 파라미터 추가. EmotionToneMapper.getTone(emotion)을 대화 코드에 접미사로 붙이기.
- **상수**: 없음
- **의존**: dialogue/EmotionToneMapper

### 076. CombatDialogueEmitter — HP 기반 감정 자동 선택
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java
- **작업**: resolveEmotionFromCombat(double companionHpRatio, int enemyCount) → EmotionState. HP 30%이하→AFRAID, 적 3+→ALERT, HP높고 적1→EXCITED, 기본→CALM.
- **상수**: `LOW_HP_THRESHOLD = 0.3`, `MANY_ENEMIES_THRESHOLD = 3`
- **의존**: ai/emotion/EmotionState

### 077. CombatDialogueEmitter — 승리/패배 감정 이벤트
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java
- **작업**: emitVictoryEmotion() — EmotionController에 HAPPY/EXCITED 트리거. emitDefeatEmotion() — SAD/AFRAID 트리거. 전투 결과에 따라 감정 시스템과 연동.
- **상수**: `VICTORY_HAPPY_DURATION = 600`, `DEFEAT_SAD_DURATION = 1200`
- **의존**: ai/emotion/EmotionController

### 078. CombatDialogueEmitter — 보스 전투 특수 대화
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java
- **작업**: emitBossEncounter(String bossName) — 보스 감지 시 특수 대화 코드 emit. ResponseTemplateLoader.get("combat.boss_encounter", fallback) 사용.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 079. CombatDialogueEmitter — 연속 처치 흥분 대화
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java
- **작업**: emitKillStreak(int killCount) — 연속 처치 3, 5, 10 시 점점 흥분하는 대화 코드 emit. 처치 수에 따라 다른 키 사용.
- **상수**: `STREAK_LEVELS = new int[]{3, 5, 10}`
- **의존**: dialogue/ResponseTemplateLoader

### 080. CombatDialogueEmitter — 동료 피격 반응 대화
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java
- **작업**: emitDamageTaken(double damageRatio) — 큰 피해(20%+ HP 손실) 시 놀람 대화 emit, 작은 피해면 무시.
- **상수**: `SIGNIFICANT_DAMAGE_THRESHOLD = 0.2`
- **의존**: 없음

### 081. CombatDialogueEmitter — 전투 대화 쿨다운
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatDialogueEmitter.java
- **작업**: canEmitDialogue(long currentTick) — 전투 대화 쿨다운 관리. lastEmitTick 필드 + 100틱 쿨다운. 스팸 방지.
- **상수**: `COMBAT_DIALOGUE_COOLDOWN = 100`
- **의존**: 없음

### 082. RelationshipDialogue — 감정 톤 연동
- **파일**: src/main/java/dev/aicompanion/mod/relationship/RelationshipDialogue.java
- **작업**: 기존 메서드들에 EmotionState 파라미터 추가. ResponseTemplateLoader.getWithEmotion() 사용하여 감정별 관계 대화 변형 선택.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader, dialogue/EmotionToneMapper

### 083. RelationshipDialogue — trust 레벨별 말투 분기
- **파일**: src/main/java/dev/aicompanion/mod/relationship/RelationshipDialogue.java
- **작업**: getDialogueForTrust(String key, int trust) — ResponseTemplateLoader.getWithRelation() 활용. trust 높으면 친근, 낮으면 격식.
- **상수**: 없음
- **의존**: 044

### 084. RelationshipDialogue — 선물 반응 대화
- **파일**: src/main/java/dev/aicompanion/mod/relationship/RelationshipDialogue.java
- **작업**: emitGiftReaction(String itemId, int trustDelta) — 선물 받았을 때 감사/기쁨 대화. trustDelta 크면 더 강한 반응.
- **상수**: `GIFT_HIGH_TRUST_DELTA = 5`
- **의존**: relationship/GiftMemory

### 085. RelationshipDialogue — 배신 감지 반응 대화
- **파일**: src/main/java/dev/aicompanion/mod/relationship/RelationshipDialogue.java
- **작업**: emitBetrayalReaction(int severity) — BetrayalDetector 연동. 심각도에 따라 슬픔/분노 대화 코드 emit.
- **상수**: `SEVERE_BETRAYAL_THRESHOLD = 3`
- **의존**: relationship/BetrayalDetector

### 086. RelationshipDialogue — 사과 수용 대화
- **파일**: src/main/java/dev/aicompanion/mod/relationship/RelationshipDialogue.java
- **작업**: emitForgivenessReaction(boolean accepted) — ApologyForgivenessCycle 연동. 용서/거절 대화 코드 emit.
- **상수**: 없음
- **의존**: relationship/ApologyForgivenessCycle

### 087. RelationshipDialogue — 닉네임 사용 대화
- **파일**: src/main/java/dev/aicompanion/mod/relationship/RelationshipDialogue.java
- **작업**: insertNickname(String response, String nickname) — 관계 레벨 높을 때 응답에 닉네임 치환 마커({nickname}) 처리.
- **상수**: `NICKNAME_MARKER = "{nickname}"`
- **의존**: relationship/NicknameGenerator

### 088. RelationshipDialogue — 감정 공유 대화
- **파일**: src/main/java/dev/aicompanion/mod/relationship/RelationshipDialogue.java
- **작업**: emitEmotionShare(EmotionState companionEmotion, int trustLevel) — trust 50+ 일 때 동료가 자기 감정을 표현하는 대화 emit. "나 좀 피곤해" 같은.
- **상수**: `EMOTION_SHARE_TRUST_THRESHOLD = 50`
- **의존**: ai/emotion/EmotionState

### 089. RelationshipDialogue — 일일 호감도 변화 보고
- **파일**: src/main/java/dev/aicompanion/mod/relationship/RelationshipDialogue.java
- **작업**: emitDailyRelationshipSummary(int trustDelta) — 게임 1일 끝날 때 호감도 변화량 기반 요약 대화. +면 긍정, -면 반성, 0이면 안정.
- **상수**: 없음
- **의존**: relationship/RelationshipStatsTracker

### 090. PersonalityDialogueStyle — 감정+성격 복합 스타일
- **파일**: src/main/java/dev/aicompanion/mod/ai/personality/PersonalityDialogueStyle.java
- **작업**: getCompositeStyle(PersonalityType personality, EmotionState emotion, SocialStyle social) → String styleKey. 세 축 조합하여 LLM 프롬프트용 스타일 키 생성.
- **상수**: 없음
- **의존**: ai/personality/PersonalityType, ai/emotion/EmotionState, ai/personality/SocialStyle

### 091. PersonalityDialogueStyle — 성격별 응답 길이 보정
- **파일**: src/main/java/dev/aicompanion/mod/ai/personality/PersonalityDialogueStyle.java
- **작업**: getResponseLengthModifier(PersonalityType type) → double. BRAVE=0.9(짧고 단호), CAUTIOUS=1.1(설명적), CURIOUS=1.2(질문 포함), LOYAL=1.0, INDEPENDENT=0.8.
- **상수**: 위 값들을 static final double로 정의
- **의존**: 없음

### 092. PersonalityDialogueStyle — 성격별 대화 개시율
- **파일**: src/main/java/dev/aicompanion/mod/ai/personality/PersonalityDialogueStyle.java
- **작업**: getInitiationRate(PersonalityType type) → double. ProactiveDialogueTrigger에서 사용. CURIOUS=1.3(자주 말 걸기), LOYAL=1.0, INDEPENDENT=0.6(혼자 있기 선호).
- **상수**: 위 값들을 static final double로 정의
- **의존**: 없음

### 093. PersonalityDialogueStyle — 성격별 감정 표현 강도
- **파일**: src/main/java/dev/aicompanion/mod/ai/personality/PersonalityDialogueStyle.java
- **작업**: getEmotionExpressiveness(PersonalityType type) → double. BRAVE=0.6(감정 억제), CAUTIOUS=0.8, CURIOUS=1.2(감정 풍부), LOYAL=1.0, INDEPENDENT=0.5.
- **상수**: 위 값들을 static final double로 정의
- **의존**: 없음

### 094. PersonalityDialogueStyle — LLM 프롬프트 성격 설명
- **파일**: src/main/java/dev/aicompanion/mod/ai/personality/PersonalityDialogueStyle.java
- **작업**: getLlmPersonalityDescription(PersonalityType type, SocialStyle style) → String. 영문 프롬프트 삽입용 성격 설명 (예: "You are a brave and faithful companion who speaks concisely").
- **상수**: 없음
- **의존**: 없음

### 095. PersonalityDialogueStyle — NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/ai/personality/PersonalityDialogueStyle.java
- **작업**: writeNbt(NbtCompound) / readNbt(NbtCompound) — 현재 compositeStyle 키 저장. 세션 간 스타일 유지.
- **상수**: 없음
- **의존**: 090

---

## C. 기억 활용 대화 (096-140)

### 096. MemoryDialogueAdapter — 새 클래스 생성
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: 새 클래스. MemorySystem을 대화에 활용하는 어댑터. queryRelevantMemories(String context, int maxResults) → List<MemoryEvent>. MemorySystem.query() 래핑.
- **상수**: `DEFAULT_MAX_RESULTS = 5`, `RELEVANCE_THRESHOLD = 0.5`
- **의존**: memory/MemorySystem, memory/MemoryEvent

### 097. MemoryDialogueAdapter — 위치 기반 기억 조회
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: queryByLocation(BlockPos pos, int radius) → List<MemoryEvent>. 현재 위치 반경 내 기억 이벤트 필터링.
- **상수**: `LOCATION_QUERY_RADIUS = 64`
- **의존**: 096

### 098. MemoryDialogueAdapter — 시간 기반 기억 조회
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: queryRecent(int maxAgeTicks) → List<MemoryEvent>. 최근 N틱 이내 기억만 반환.
- **상수**: `RECENT_MEMORY_TICKS = 72000` (게임 3일)
- **의존**: 096

### 099. MemoryDialogueAdapter — 이벤트 타입별 기억 조회
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: queryByType(MemoryEventType type, int maxResults) → List<MemoryEvent>. 전투/탐색/건축 등 특정 타입 기억만 필터.
- **상수**: 없음
- **의존**: memory/MemoryEventType

### 100. MemoryDialogueAdapter — 기억 요약 생성
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: summarizeMemories(List<MemoryEvent> events) → String. 기억 목록을 LLM 프롬프트에 삽입할 수 있는 요약 문자열로 변환. "fought 3 zombies at cave, found diamonds near river" 형식.
- **상수**: `MAX_SUMMARY_LENGTH = 300`
- **의존**: 096

### 101. MemoryDialogueAdapter — 감정 기억 필터
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: queryEmotionalMemories(EmotionState emotion) → List<MemoryEvent>. EmotionalMemory 연동하여 특정 감정과 연관된 기억만 반환.
- **상수**: 없음
- **의존**: ai/emotion/EmotionalMemory

### 102. MemoryDialogueAdapter — 플레이어 관련 기억 필터
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: queryPlayerRelated(String playerName) → List<MemoryEvent>. 특정 플레이어와 관련된 기억만 반환 (함께 전투, 선물, 대화 등).
- **상수**: 없음
- **의존**: 096

### 103. MemoryDialogueAdapter — 기억 중요도 스코어링
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: scoreImportance(MemoryEvent event) → double (0.0~1.0). 이벤트 타입(전투 0.8, 발견 0.7, 일상 0.2), 감정 강도, 경과 시간으로 중요도 계산.
- **상수**: `COMBAT_IMPORTANCE = 0.8`, `DISCOVERY_IMPORTANCE = 0.7`, `ROUTINE_IMPORTANCE = 0.2`
- **의존**: 096

### 104. MemoryDialogueAdapter — 기억 선택기
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: selectBestMemory(List<MemoryEvent> candidates) → Optional<MemoryEvent>. 중요도 스코어 기반 정렬 후 최고 스코어 반환. 최근 언급한 기억 제외.
- **상수**: `RECENT_MENTION_COOLDOWN_TICKS = 24000`
- **의존**: 103

### 105. MemoryDialogueAdapter — 기억 참조 대화 생성
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: generateMemoryReference(MemoryEvent memory) → String statusCode. "dialogue:memory:recall:" + memory.type().name().toLowerCase() 형태의 코드 반환. ResponseTemplateLoader에서 매칭 템플릿 사용.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 106. MemoryDialogueAdapter — 기억 기반 LLM 프롬프트 삽입
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: buildMemoryPromptSection(List<MemoryEvent> memories) → String. LLM 프롬프트에 "You remember: ..." 섹션 생성. 영문 요약.
- **상수**: `MAX_MEMORY_PROMPT_ENTRIES = 3`
- **의존**: 100

### 107. MemoryDialogueAdapter — 바이옴 기억 회상
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: recallBiomeMemory(String biomeId) → Optional<String>. 해당 바이옴에서의 과거 이벤트 회상 코드 생성. "여기서 전에 다이아 찾았잖아" 같은 트리거.
- **상수**: 없음
- **의존**: 097

### 108. MemoryDialogueAdapter — 전투 기억 회상
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: recallCombatMemory(String enemyType) → Optional<String>. 같은 적과 싸운 기억이 있으면 회상 코드 생성.
- **상수**: 없음
- **의존**: 099

### 109. MemoryDialogueAdapter — 플레이어 습관 기억
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: recallPlayerHabit(String habitKey) → Optional<String>. HabitProfile에서 플레이어 습관 조회, 대화에 활용할 코드 생성.
- **상수**: 없음
- **의존**: memory/HabitProfile

### 110. MemoryDialogueAdapter — 기억 대화 쿨다운
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: canMentionMemory(long currentTick) → boolean. lastMemoryMentionTick + 쿨다운 체크. 기억 언급이 너무 자주 안 되게.
- **상수**: `MEMORY_MENTION_COOLDOWN_TICKS = 6000`
- **의존**: 096

### 111. MemoryDialogueAdapter — 기억 실패 시 폴백
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: getMemoryFallback() → String. 기억이 없거나 조회 실패 시 기본 대화 코드 반환.
- **상수**: `MEMORY_FALLBACK_CODE = "dialogue:memory:none"`
- **의존**: 096

### 112. PlayerConversationHistory — 대화 기록 저장
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PlayerConversationHistory.java
- **작업**: 기존 파일 확장. recordExchange(String playerMessage, String companionResponse, long tick) — 대화 교환 기록. 최근 20개 유지.
- **상수**: `MAX_CONVERSATION_HISTORY = 20`
- **의존**: 없음

### 113. PlayerConversationHistory — 대화 기록 LLM 컨텍스트 변환
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PlayerConversationHistory.java
- **작업**: toPromptContext(int maxEntries) → String. 최근 N개 대화를 "Player: ... Companion: ..." 형태의 LLM 프롬프트 문자열로 변환.
- **상수**: `DEFAULT_CONTEXT_ENTRIES = 5`
- **의존**: 112

### 114. PlayerConversationHistory — 대화 주제 추출
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PlayerConversationHistory.java
- **작업**: extractRecentTopics(int maxTopics) → List<String>. 최근 대화에서 주제 키워드 추출. RegistryLexicon 엔티티/블록/아이템 매칭 기반.
- **상수**: `MAX_TOPICS = 5`
- **의존**: dialogue/RegistryLexicon

### 115. PlayerConversationHistory — 대화 빈도 추적
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PlayerConversationHistory.java
- **작업**: getConversationFrequency(long windowTicks) → int. 지정 기간 내 대화 횟수 반환. ProactiveDialogueTrigger 빈도 조절에 사용.
- **상수**: 없음
- **의존**: 112

### 116. PlayerConversationHistory — NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PlayerConversationHistory.java
- **작업**: writeNbt(NbtCompound) / readNbt(NbtCompound) — 최근 대화 기록 저장/로드. 세션 간 유지.
- **상수**: 없음
- **의존**: 112

### 117. NluContextWindowManager — 기억 컨텍스트 주입
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/NluContextWindowManager.java
- **작업**: 기존 파일에 injectMemoryContext(String prompt, MemoryDialogueAdapter adapter, BlockPos currentPos) 추가. 현재 위치 기반 기억을 LLM 프롬프트에 자동 삽입.
- **상수**: 없음
- **의존**: 096

### 118. NluContextWindowManager — 대화 히스토리 컨텍스트 주입
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/NluContextWindowManager.java
- **작업**: injectConversationContext(String prompt, PlayerConversationHistory history) 추가. 최근 대화 컨텍스트를 LLM 프롬프트에 삽입.
- **상수**: `MAX_HISTORY_TOKENS = 150`
- **의존**: 113

### 119. NluContextWindowManager — 감정 컨텍스트 주입
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/NluContextWindowManager.java
- **작업**: injectEmotionContext(String prompt, EmotionState emotion, double intensity) 추가. 현재 감정 상태를 LLM 프롬프트에 삽입.
- **상수**: 없음
- **의존**: ai/emotion/EmotionState

### 120. NluContextWindowManager — 관계 컨텍스트 주입
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/NluContextWindowManager.java
- **작업**: injectRelationshipContext(String prompt, int trustLevel, String nickname) 추가. 관계 정보를 LLM 프롬프트에 삽입.
- **상수**: 없음
- **의존**: 없음

### 121. DialogueContext — 기억 필드 추가
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DialogueContext.java
- **작업**: relevantMemories 필드(List<String>) 추가. withMemories(List<String>) 빌더 메서드. 대화 컨텍스트에 기억 정보 포함.
- **상수**: 없음
- **의존**: 없음

### 122. DialogueContext — 감정 필드 추가
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DialogueContext.java
- **작업**: emotionState, emotionIntensity 필드 추가. withEmotion(EmotionState, double intensity) 빌더 메서드.
- **상수**: 없음
- **의존**: ai/emotion/EmotionState

### 123. DialogueContext — SocialStyle 필드 추가
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DialogueContext.java
- **작업**: socialStyle 필드 추가. withSocialStyle(SocialStyle) 빌더 메서드.
- **상수**: 없음
- **의존**: ai/personality/SocialStyle

### 124. DialogueContext — 관계 필드 추가
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DialogueContext.java
- **작업**: trustLevel, playerNickname 필드 추가. withRelationship(int trust, String nickname) 빌더 메서드.
- **상수**: 없음
- **의존**: 없음

### 125. DynamicResponseGenerationAdapter — 기억 활용
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DynamicResponseGenerationAdapter.java
- **작업**: 기존 generate 메서드에서 DialogueContext.relevantMemories가 비어있지 않으면 MemoryDialogueAdapter.buildMemoryPromptSection() 결과를 LLM 프롬프트에 추가.
- **상수**: 없음
- **의존**: 106, 121

### 126. DynamicResponseGenerationAdapter — 감정 톤 적용
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DynamicResponseGenerationAdapter.java
- **작업**: 기존 generate 메서드에서 DialogueContext.emotionState 기반으로 EmotionDialogueToneMapper.buildToneContext() 호출, LLM 프롬프트에 톤 지시어 추가.
- **상수**: 없음
- **의존**: 058, 122

### 127. DynamicResponseGenerationAdapter — SocialStyle 적용
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DynamicResponseGenerationAdapter.java
- **작업**: 기존 generate 메서드에서 DialogueContext.socialStyle 기반으로 PersonalityDialogueStyle.getLlmPersonalityDescription() 호출, LLM 프롬프트에 성격 설명 추가.
- **상수**: 없음
- **의존**: 094, 123

### 128. DynamicResponseGenerationAdapter — 응답 톤 후처리
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DynamicResponseGenerationAdapter.java
- **작업**: postProcessTone(String rawResponse, ToneContext tone) 메서드 추가. EmotionDialogueToneMapper.applyToneToResponse() 호출하여 응답 길이/감탄사 조정.
- **상수**: 없음
- **의존**: 059

### 129. IntentDrivenDialogueSystem — 기억 컨텍스트 파이프라인
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/IntentDrivenDialogueSystem.java
- **작업**: 기존 processMessage 흐름에서 MemoryDialogueAdapter.selectBestMemory() 호출. 관련 기억 있으면 DialogueContext에 주입.
- **상수**: 없음
- **의존**: 104, 121

### 130. IntentDrivenDialogueSystem — 감정 컨텍스트 파이프라인
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/IntentDrivenDialogueSystem.java
- **작업**: 기존 processMessage 흐름에서 EmotionController.getCurrentEmotion() 호출. DialogueContext에 감정 주입.
- **상수**: 없음
- **의존**: 122, ai/emotion/EmotionController

### 131. IntentDrivenDialogueSystem — 관계 컨텍스트 파이프라인
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/IntentDrivenDialogueSystem.java
- **작업**: 기존 processMessage 흐름에서 RelationshipState.getTrustLevel() 호출. DialogueContext에 관계 정보 주입.
- **상수**: 없음
- **의존**: 124, relationship/RelationshipState

### 132. IntentDrivenDialogueSystem — 위치 기억 자동 조회
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/IntentDrivenDialogueSystem.java
- **작업**: autoQueryLocationMemory(CompanionEntity companion) — 현재 위치에서 기억 조회, 관련 기억 있으면 대화 컨텍스트에 추가. 틱 기반 주기적 실행 (6000틱).
- **상수**: `LOCATION_MEMORY_CHECK_INTERVAL = 6000`
- **의존**: 097

### 133. CompanionInteractionRuntime — 기억 기반 인사
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/CompanionInteractionRuntime.java
- **작업**: 기존 인사 로직에서 MemoryDialogueAdapter.queryPlayerRelated() 호출. 과거 함께한 기억이 있으면 "지난번에 같이 ..." 류 인사 코드 선택.
- **상수**: 없음
- **의존**: 102

### 134. CompanionInteractionRuntime — 감정 기반 인사 변형
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/CompanionInteractionRuntime.java
- **작업**: 기존 인사 로직에서 EmotionState 확인. HAPPY면 밝은 인사, TIRED면 짧은 인사, SAD면 조용한 인사 코드 선택.
- **상수**: 없음
- **의존**: ai/emotion/EmotionController

### 135. CompanionInteractionRuntime — 관계 기반 인사 변형
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/CompanionInteractionRuntime.java
- **작업**: 기존 인사 로직에서 trust 레벨 확인. 높으면 친근 인사, 낮으면 격식 인사, 매우 높으면 닉네임 사용.
- **상수**: 없음
- **의존**: 044, 087

### 136. MemoryDialogueAdapter — 교훈 기억 조회
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: queryTeachingMemories() → List<MemoryEvent>. TeachingAcknowledger가 저장한 교훈 기억만 필터.
- **상수**: 없음
- **의존**: dialogue/TeachingAcknowledger

### 137. MemoryDialogueAdapter — 교훈 적용 대화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: applyTeachingInDialogue(String situation) → Optional<String>. 현재 상황과 매칭되는 교훈 기억이 있으면 "전에 가르쳐준 대로..." 류 대화 코드 반환.
- **상수**: 없음
- **의존**: 136

### 138. MemoryDialogueAdapter — 좋아하는/싫어하는 기억 활용
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: applyPreferenceMemory(String itemId) → Optional<String>. PlayerPreferenceModel에서 플레이어가 좋아하는/싫어하는 아이템 확인, 관련 대화 코드 생성.
- **상수**: 없음
- **의존**: memory/PlayerPreferenceModel

### 139. MemoryDialogueAdapter — POI 기억 활용
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: recallNearbyPoi(BlockPos pos) → Optional<String>. PointOfInterestMemory에서 근처 POI 조회, 관련 대화 코드 생성 ("여기 근처에 마을 있었잖아" 류).
- **상수**: `POI_RECALL_RADIUS = 100`
- **의존**: memory/PointOfInterestMemory

### 140. MemoryDialogueAdapter — NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MemoryDialogueAdapter.java
- **작업**: writeNbt(NbtCompound) / readNbt(NbtCompound) — lastMemoryMentionTick, recentlyMentionedMemoryIds 저장/로드.
- **상수**: 없음
- **의존**: 110

---

## D. 장난기/유머 시스템 (141-195)

### 141. HumorInjector — 농담 카테고리 시스템
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/HumorInjector.java
- **작업**: 기존 클래스 확장. HumorCategory enum 추가: WORDPLAY, SITUATIONAL, SELF_DEPRECATING, CALLBACK, TEASING. 각 카테고리별 status code 접두사.
- **상수**: `CATEGORY_PREFIX = "dialogue:humor:"`
- **의존**: 없음

### 142. HumorInjector — 상황 감지 유머
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/HumorInjector.java
- **작업**: selectSituationalHumor(String situationCode) → String humorCode. 상황에 맞는 유머 코드 선택. 채굴 중 → mining 유머, 전투 후 → combat 유머. ResponseTemplateLoader에서 로드.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 143. HumorInjector — 자기비하 유머
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/HumorInjector.java
- **작업**: selectSelfDeprecatingHumor(String failureContext) → String. 실패 후 자기비하 유머. "나 왜 이러지" 류. 실패 컨텍스트(작업 실패, 전투 패배)에 맞는 코드 선택.
- **상수**: `SELF_DEPRECATING_CHANCE = 0.15`
- **의존**: dialogue/ResponseTemplateLoader

### 144. HumorInjector — 콜백 유머 (기억 참조)
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/HumorInjector.java
- **작업**: selectCallbackHumor(List<String> recentTopics) → Optional<String>. 최근 대화 주제를 참조하는 콜백 유머. "아까 그거 또 할 거야?" 류 코드.
- **상수**: `CALLBACK_CHANCE = 0.08`
- **의존**: 114

### 145. HumorInjector — 놀림 유머
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/HumorInjector.java
- **작업**: selectTeasingHumor(int trustLevel) → Optional<String>. trust 70+ 일 때만 활성. 플레이어 놀리기 유머 코드. trust 낮으면 Optional.empty().
- **상수**: `TEASING_TRUST_THRESHOLD = 70`, `TEASING_CHANCE = 0.1`
- **의존**: 없음

### 146. HumorInjector — 감정 기반 유머 필터
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/HumorInjector.java
- **작업**: isAppropriateForEmotion(EmotionState emotion) → boolean. SAD/AFRAID면 유머 비활성. HAPPY/EXCITED면 확률 2배. BORED면 유머 확률 1.5배.
- **상수**: `HAPPY_HUMOR_BOOST = 2.0`, `BORED_HUMOR_BOOST = 1.5`
- **의존**: ai/emotion/EmotionState

### 147. HumorInjector — SocialStyle 기반 유머 필터
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/HumorInjector.java
- **작업**: adjustHumorChanceForStyle(double baseChance, SocialStyle style) → double. PLAYFUL=baseChance*3.0, FAITHFUL=baseChance*0.5, QUIET=0.0, FREEBIRD=baseChance*2.0, ADAPTIVE=baseChance*1.0.
- **상수**: 없음
- **의존**: ai/personality/SocialStyle

### 148. HumorInjector — 유머 쿨다운
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/HumorInjector.java
- **작업**: HumorInjector를 인스턴스 기반으로 리팩토링(static → instance). lastHumorTick 필드, canInjectHumor(long currentTick) → boolean. 3분 쿨다운.
- **상수**: `HUMOR_COOLDOWN_TICKS = 3600`
- **의존**: 없음

### 149. HumorInjector — 유머 반복 방지
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/HumorInjector.java
- **작업**: recentHumorCodes Set<String> 필드(최대 10개). inject 시 중복 확인. ArrayDeque로 FIFO 관리.
- **상수**: `MAX_RECENT_HUMOR = 10`
- **의존**: 148

### 150. HumorInjector — 통합 inject 메서드
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/HumorInjector.java
- **작업**: inject(String response, EmotionState emotion, SocialStyle style, int trustLevel, String situationCode, long currentTick) → String. 전체 파이프라인: 쿨다운→감정 체크→스타일 체크→카테고리 선택→중복 방지→코드 삽입.
- **상수**: 없음
- **의존**: 141-149

### 151. MischiefSystem — 장난 시스템 새 클래스
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MischiefSystem.java
- **작업**: 새 클래스. SocialStyle.mischiefChance() 기반 장난 발동 시스템. tick(CompanionEntity, long) → Optional<String> mischiefCode.
- **상수**: `MISCHIEF_COOLDOWN_TICKS = 12000`
- **의존**: ai/personality/SocialStyle

### 152. MischiefSystem — 아이템 숨기기 장난
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MischiefSystem.java
- **작업**: checkItemHidePrank(CompanionEntity) → Optional<String>. PLAYFUL 스타일 + trust 60+ 일 때 인벤 아이템 "숨기기" 대화 코드 emit (실제로 숨기진 않음, 대화만).
- **상수**: `ITEM_HIDE_TRUST_THRESHOLD = 60`
- **의존**: 없음

### 153. MischiefSystem — 거짓 경고 장난
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MischiefSystem.java
- **작업**: checkFakeAlert(CompanionEntity) → Optional<String>. 매우 낮은 확률로 "뒤에 크리퍼!" 류 거짓 경고 대화 코드. 직후 "장난이야" 코드 추가.
- **상수**: `FAKE_ALERT_CHANCE = 0.02`, `FAKE_ALERT_TRUST_THRESHOLD = 75`
- **의존**: 없음

### 154. MischiefSystem — 과장 반응 장난
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MischiefSystem.java
- **작업**: checkExaggeration(String eventCode) → Optional<String>. 작은 이벤트를 과장하는 대화 코드. 닭 1마리 잡은 걸 "대전투" 라고 하는 류.
- **상수**: `EXAGGERATION_CHANCE = 0.1`
- **의존**: 없음

### 155. MischiefSystem — 겁쟁이 모먼트
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MischiefSystem.java
- **작업**: checkCowardMoment(CompanionEntity, int enemyCount) → Optional<String>. 적 다수 시 겁먹은 대화 코드. "나 좀 무서워" 류. PLAYFUL/FREEBIRD 스타일에서만 활성.
- **상수**: `COWARD_ENEMY_THRESHOLD = 3`, `COWARD_CHANCE = 0.15`
- **의존**: 없음

### 156. MischiefSystem — 욕심부리기 장난
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MischiefSystem.java
- **작업**: checkGreedMoment(CompanionEntity) → Optional<String>. 다이아/에메랄드 발견 시 "이거 내 거!" 류 대화 코드. PLAYFUL만.
- **상수**: `GREED_CHANCE = 0.12`
- **의존**: 없음

### 157. MischiefSystem — 장난 후 관계 영향
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MischiefSystem.java
- **작업**: applyMischiefRelationshipEffect(String mischiefType, int currentTrust) → int trustDelta. 대부분 장난은 trust±0, 과한 장난은 -1, 플레이어가 웃으면(칭찬 감지) +1.
- **상수**: `HARSH_MISCHIEF_PENALTY = -1`, `LAUGH_MISCHIEF_BONUS = 1`
- **의존**: 없음

### 158. MischiefSystem — 장난 빈도 적응
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MischiefSystem.java
- **작업**: adaptFrequency(boolean playerLaughed) — PlayerFeedbackLearning 연동. 플레이어가 장난에 긍정 반응하면 빈도 증가, 부정이면 감소. mischiefMultiplier 필드.
- **상수**: `POSITIVE_ADAPT_STEP = 0.1`, `NEGATIVE_ADAPT_STEP = -0.2`
- **의존**: memory/PlayerFeedbackLearning

### 159. MischiefSystem — 장난 억제 조건
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MischiefSystem.java
- **작업**: shouldSuppressMischief(boolean inCombat, boolean sleeping, EmotionState emotion) → boolean. 전투/수면/SAD/AFRAID 시 장난 억제.
- **상수**: 없음
- **의존**: 없음

### 160. MischiefSystem — NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MischiefSystem.java
- **작업**: writeNbt/readNbt — lastMischiefTick, mischiefMultiplier 저장/로드.
- **상수**: 없음
- **의존**: 151

### 161. BanterSystem — 새 클래스 생성
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/BanterSystem.java
- **작업**: 새 클래스. 동료가 혼잣말하거나 상황에 대한 코멘트를 하는 시스템. tick(CompanionEntity, long) → Optional<String> banterCode.
- **상수**: `BANTER_COOLDOWN_TICKS = 4800`, `BANTER_CHANCE = 0.05`
- **의존**: 없음

### 162. BanterSystem — 채굴 중 혼잣말
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/BanterSystem.java
- **작업**: checkMiningBanter(CompanionEntity) → Optional<String>. 채굴 중 "이 돌 진짜 단단하다" 류 혼잣말 코드.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 163. BanterSystem — 전투 중 코멘트
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/BanterSystem.java
- **작업**: checkCombatBanter(CompanionEntity) → Optional<String>. 전투 중 "이 녀석 질긴데" 류 코멘트 코드.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 164. BanterSystem — 탐험 중 감상
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/BanterSystem.java
- **작업**: checkExplorationBanter(CompanionEntity) → Optional<String>. 새 지역/높은 곳/깊은 곳에서 감상 코드.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 165. BanterSystem — 날씨 코멘트
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/BanterSystem.java
- **작업**: checkWeatherBanter(CompanionEntity) → Optional<String>. 비/눈/천둥에 대한 코멘트 코드. 날씨 변화 트리거와 별개 — 이건 이미 비가 내리는 중 혼잣말.
- **상수**: 없음
- **의존**: 없음

### 166. BanterSystem — 대기 중 독백
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/BanterSystem.java
- **작업**: checkIdleBanter(CompanionEntity) → Optional<String>. IDLE 상태에서 혼잣말/노래 흥얼거리기 코드.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 167. BanterSystem — 감정 기반 코멘트
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/BanterSystem.java
- **작업**: checkEmotionBanter(EmotionState emotion) → Optional<String>. 현재 감정에 대한 혼잣말 코드. HAPPY→"기분 좋다" 류, BORED→"심심하다" 류.
- **상수**: 없음
- **의존**: ai/emotion/EmotionState

### 168. BanterSystem — SocialStyle 기반 빈도
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/BanterSystem.java
- **작업**: adjustBanterChance(double baseChance, SocialStyle style) → double. QUIET=0.0, PLAYFUL=baseChance*2.5, FAITHFUL=baseChance*0.7, FREEBIRD=baseChance*2.0, ADAPTIVE=baseChance*1.0.
- **상수**: 없음
- **의존**: ai/personality/SocialStyle

### 169. BanterSystem — 반복 방지
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/BanterSystem.java
- **작업**: recentBanterCodes ArrayDeque(최대 8개) 관리. 중복 코드 방지.
- **상수**: `MAX_RECENT_BANTER = 8`
- **의존**: 161

### 170. BanterSystem — NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/BanterSystem.java
- **작업**: writeNbt/readNbt — lastBanterTick 저장/로드.
- **상수**: 없음
- **의존**: 161

### 171. FailureResponseVariator — 감정 기반 실패 반응
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/FailureResponseVariator.java
- **작업**: 기존 파일 확장. getFailureResponse(String taskType, EmotionState emotion, SocialStyle style) → String. 감정+스타일별 다양한 실패 반응 코드. PLAYFUL+SAD→자기비하, FAITHFUL+ALERT→사과+재시도.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 172. SuccessResponseVariator — 감정 기반 성공 반응
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/SuccessResponseVariator.java
- **작업**: 기존 파일 확장. getSuccessResponse(String taskType, EmotionState emotion, SocialStyle style) → String. PLAYFUL+HAPPY→자랑+과장, QUIET+CALM→간결한 보고.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 173. GreetingGenerator — 감정/관계 기반 인사
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/GreetingGenerator.java
- **작업**: 기존 파일 확장. generateGreeting(EmotionState emotion, int trustLevel, SocialStyle style, long gameTime) → String. 시간+감정+관계+스타일 조합 인사 코드.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 174. GreetingGenerator — 첫 만남 인사
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/GreetingGenerator.java
- **작업**: generateFirstMeetingGreeting(SocialStyle style) → String. SocialStyle별 첫 인사 변형.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 175. GreetingGenerator — 재회 인사
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/GreetingGenerator.java
- **작업**: generateReunionGreeting(long ticksApart, int trust) → String. 떨어져 있던 시간에 따라 다른 인사. 짧으면 가벼운 인사, 길면 걱정/반가움.
- **상수**: `SHORT_ABSENCE_TICKS = 1200`, `LONG_ABSENCE_TICKS = 24000`
- **의존**: dialogue/ResponseTemplateLoader

### 176. FarewellContextDetector — 감정 기반 작별
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/FarewellContextDetector.java
- **작업**: 기존 파일 확장. detectFarewell(String message, EmotionState emotion, int trust) → Optional<String>. 감정+관계 기반 작별 인사 코드.
- **상수**: 없음
- **의존**: 없음

### 177. MonologueGenerator — 감정 기반 독백
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MonologueGenerator.java
- **작업**: 기존 파일 확장. generateMonologue(EmotionState emotion, SocialStyle style, String situationCode) → String. 감정+스타일+상황 기반 독백 코드 생성.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 178. MonologueGenerator — 밤 독백
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MonologueGenerator.java
- **작업**: generateNightMonologue(EmotionState emotion) → String. 밤 시간대 전용 독백 코드. AFRAID→무서움 표현, CALM→별 감상, TIRED→졸림.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 179. MonologueGenerator — 작업 중 독백
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MonologueGenerator.java
- **작업**: generateWorkMonologue(String taskType, double progress) → String. 작업 진행도에 따른 독백. 10%→시작 열의, 50%→중간 코멘트, 90%→거의 끝남.
- **상수**: `PROGRESS_START = 0.1`, `PROGRESS_MID = 0.5`, `PROGRESS_NEAR_END = 0.9`
- **의존**: dialogue/ResponseTemplateLoader

### 180. MonologueGenerator — NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/MonologueGenerator.java
- **작업**: writeNbt/readNbt — lastMonologueTick 저장/로드.
- **상수**: 없음
- **의존**: 177

### 181. SilenceHandler — 감정 기반 침묵 해석
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/SilenceHandler.java
- **작업**: 기존 파일 확장. interpretSilence(long silenceDuration, EmotionState emotion, SocialStyle style) → Optional<String>. 침묵 지속 시 반응 코드. PLAYFUL→"왜 말 안 해?" QUIET→침묵 유지. FAITHFUL→"뭐 할까?"
- **상수**: `SILENCE_THRESHOLD_TICKS = 1200`
- **의존**: 없음

### 182. SilenceHandler — 침묵 후 자발적 대화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/SilenceHandler.java
- **작업**: suggestAfterSilence(EmotionState emotion) → Optional<String>. 긴 침묵 후 대화 제안. BORED→활동 제안, HAPPY→잡담 시작.
- **상수**: `LONG_SILENCE_THRESHOLD_TICKS = 3600`
- **의존**: 없음

### 183. PraiseDetector — 감정 반응 연동
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PraiseDetector.java
- **작업**: 기존 파일 확장. onPraiseDetected(EmotionState currentEmotion) → EmotionState. 칭찬 감지 시 HAPPY 감정 트리거 요청 코드 반환.
- **상수**: `PRAISE_HAPPY_DURATION = 600`
- **의존**: ai/emotion/EmotionState

### 184. CriticismDetector — 감정 반응 연동
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/CriticismDetector.java
- **작업**: 기존 파일 확장. onCriticismDetected(EmotionState currentEmotion, int trustLevel) → EmotionState. 비판 감지 시 SAD/ALERT 감정 트리거. trust 높으면 SAD, 낮으면 ALERT.
- **상수**: `CRITICISM_SAD_TRUST_THRESHOLD = 50`
- **의존**: ai/emotion/EmotionState

### 185. PraiseDetector — SocialStyle별 반응 변형
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PraiseDetector.java
- **작업**: getPraiseResponse(SocialStyle style) → String responseCode. PLAYFUL→기쁨+과장, FAITHFUL→감사+더 노력, QUIET→짧은 감사.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 186. CriticismDetector — SocialStyle별 반응 변형
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/CriticismDetector.java
- **작업**: getCriticismResponse(SocialStyle style, int trust) → String responseCode. PLAYFUL→장난+반성, FAITHFUL→진지한 사과, FREEBIRD→약간 반항적.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 187. RepeatCommandDetector — 짜증 반응
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/RepeatCommandDetector.java
- **작업**: 기존 파일 확장. getAnnoyanceResponse(int repeatCount, SocialStyle style) → String. 반복 명령 횟수에 따른 반응. 2회→확인, 3회→약간 짜증, 5회→노골적 짜증. QUIET는 짜증 덜 표현.
- **상수**: `ANNOYANCE_THRESHOLD_2 = 2`, `ANNOYANCE_THRESHOLD_3 = 3`, `ANNOYANCE_THRESHOLD_5 = 5`
- **의존**: dialogue/ResponseTemplateLoader

### 188. RepeatCommandDetector — 감정 영향
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/RepeatCommandDetector.java
- **작업**: getEmotionFromRepeat(int repeatCount) → EmotionState. 반복 명령 시 감정 변화: 3회→BORED, 5회→ALERT.
- **상수**: 없음
- **의존**: ai/emotion/EmotionState

### 189. AlternativeSuggestionEngine — 감정/스타일 기반 제안
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/AlternativeSuggestionEngine.java
- **작업**: 기존 파일 확장. suggestAlternative(String failedTask, EmotionState emotion, SocialStyle style) → String. 실패 시 대안 제안. PLAYFUL→유머 섞인 제안, FAITHFUL→진지한 대안.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 190. CommandConfirmationGenerator — 감정 기반 확인
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/CommandConfirmationGenerator.java
- **작업**: 기존 파일 확장. generateConfirmation(String command, EmotionState emotion, SocialStyle style) → String. HAPPY→열정적 확인, TIRED→느릿한 확인, PLAYFUL→장난스러운 확인.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 191. DialogueTimingController — 감정 기반 타이밍
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DialogueTimingController.java
- **작업**: 기존 파일 확장. adjustTimingForEmotion(long baseDelay, EmotionState emotion) → long. EXCITED→지연 0.5배(빠른 응답), TIRED→지연 1.5배, SAD→지연 1.3배.
- **상수**: `EXCITED_TIMING_MULT = 0.5`, `TIRED_TIMING_MULT = 1.5`, `SAD_TIMING_MULT = 1.3`
- **의존**: 없음

### 192. DialogueTimingController — SocialStyle 기반 타이밍
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DialogueTimingController.java
- **작업**: adjustTimingForStyle(long baseDelay, SocialStyle style) → long. PLAYFUL→0.7배(빠른 반응), QUIET→1.3배, FAITHFUL→1.0배.
- **상수**: `PLAYFUL_TIMING_MULT = 0.7`, `QUIET_TIMING_MULT = 1.3`
- **의존**: 없음

### 193. DialoguePriorityQueue — 감정 기반 우선순위
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DialoguePriorityQueue.java
- **작업**: 기존 파일 확장. adjustPriorityForEmotion(double basePriority, EmotionState emotion) → double. AFRAID면 위험 관련 대화 우선순위 상승, HAPPY면 유머 대화 우선순위 상승.
- **상수**: `AFRAID_DANGER_BOOST = 0.2`, `HAPPY_HUMOR_BOOST = 0.15`
- **의존**: ai/emotion/EmotionState

### 194. DialogueCooldownManager — 감정별 쿨다운 조정
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DialogueCooldownManager.java
- **작업**: 기존 파일 확장. adjustCooldownForEmotion(long baseCooldown, EmotionState emotion) → long. EXCITED→0.6배, TIRED→1.5배, BORED→0.8배.
- **상수**: `EXCITED_COOLDOWN_MULT = 0.6`, `TIRED_COOLDOWN_MULT = 1.5`, `BORED_COOLDOWN_MULT = 0.8`
- **의존**: ai/emotion/EmotionState

### 195. DialogueCooldownManager — SocialStyle별 쿨다운 조정
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DialogueCooldownManager.java
- **작업**: adjustCooldownForStyle(long baseCooldown, SocialStyle style) → long. style.dialogueFrequencyMultiplier() 역수를 쿨다운에 적용.
- **상수**: 없음
- **의존**: ai/personality/SocialStyle

---

## E. SocialStyle 통합 & 플레이어 적응 (196-240)

### 196. SocialStyleDialogueIntegrator — 새 클래스 생성
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/SocialStyleDialogueIntegrator.java
- **작업**: 새 클래스. SocialStyle에 따른 전체 대화 행동 통합 제어. getDialogueBehavior(SocialStyle) → DialogueBehavior record(double talkFreq, double humorChance, double mischiefChance, double banterChance, double silenceThreshold).
- **상수**: 없음
- **의존**: ai/personality/SocialStyle

### 197. SocialStyleDialogueIntegrator — PLAYFUL 프로파일
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/SocialStyleDialogueIntegrator.java
- **작업**: PLAYFUL 스타일 DialogueBehavior: talkFreq=1.5, humorChance=0.3, mischiefChance=0.2, banterChance=0.15, silenceThreshold=600.
- **상수**: 위 값들을 static final double로 정의
- **의존**: 196

### 198. SocialStyleDialogueIntegrator — FAITHFUL 프로파일
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/SocialStyleDialogueIntegrator.java
- **작업**: FAITHFUL 스타일 DialogueBehavior: talkFreq=1.0, humorChance=0.05, mischiefChance=0.0, banterChance=0.03, silenceThreshold=1200.
- **상수**: 위 값들을 static final double로 정의
- **의존**: 196

### 199. SocialStyleDialogueIntegrator — QUIET 프로파일
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/SocialStyleDialogueIntegrator.java
- **작업**: QUIET 스타일 DialogueBehavior: talkFreq=0.3, humorChance=0.0, mischiefChance=0.0, banterChance=0.0, silenceThreshold=6000.
- **상수**: 위 값들을 static final double로 정의
- **의존**: 196

### 200. SocialStyleDialogueIntegrator — FREEBIRD 프로파일
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/SocialStyleDialogueIntegrator.java
- **작업**: FREEBIRD 스타일 DialogueBehavior: talkFreq=1.3, humorChance=0.15, mischiefChance=0.15, banterChance=0.1, silenceThreshold=900.
- **상수**: 위 값들을 static final double로 정의
- **의존**: 196

### 201. SocialStyleDialogueIntegrator — ADAPTIVE 프로파일
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/SocialStyleDialogueIntegrator.java
- **작업**: ADAPTIVE 스타일 DialogueBehavior: PlayerStyleMirror 결과에 따라 동적 결정. 기본값은 FAITHFUL과 동일.
- **상수**: 없음
- **의존**: 196

### 202. SocialStyleDialogueIntegrator — 통합 apply 메서드
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/SocialStyleDialogueIntegrator.java
- **작업**: applyStyle(SocialStyle style, ProactiveDialogueTrigger trigger, HumorInjector humor, MischiefSystem mischief, BanterSystem banter) — 각 서브시스템에 스타일 파라미터 주입.
- **상수**: 없음
- **의존**: 197-201

### 203. PlayerStyleMirror — 새 클래스 생성
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PlayerStyleMirror.java
- **작업**: 새 클래스. 플레이어의 행동 패턴을 감지하여 ADAPTIVE SocialStyle의 파라미터를 조정. tick(CompanionEntity, long) 메서드.
- **상수**: `OBSERVATION_WINDOW_TICKS = 72000` (게임 3일)
- **의존**: 없음

### 204. PlayerStyleMirror — 전투 빈도 추적
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PlayerStyleMirror.java
- **작업**: trackCombatFrequency(long currentTick) — 전투 이벤트 카운터. combatEventsInWindow 필드. 전투 많으면 BRAVE 성향으로 적응.
- **상수**: `HIGH_COMBAT_THRESHOLD = 10`
- **의존**: 203

### 205. PlayerStyleMirror — 대화 빈도 추적
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PlayerStyleMirror.java
- **작업**: trackDialogueFrequency(long currentTick) — 플레이어 대화 이벤트 카운터. dialogueEventsInWindow 필드. 대화 많으면 PLAYFUL 성향으로 적응.
- **상수**: `HIGH_DIALOGUE_THRESHOLD = 20`
- **의존**: 203

### 206. PlayerStyleMirror — 탐험 빈도 추적
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PlayerStyleMirror.java
- **작업**: trackExplorationFrequency(long currentTick) — 바이옴 변경 횟수 카운터. 탐험 많으면 FREEBIRD 성향으로 적응.
- **상수**: `HIGH_EXPLORATION_THRESHOLD = 8`
- **의존**: 203

### 207. PlayerStyleMirror — 건축 빈도 추적
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PlayerStyleMirror.java
- **작업**: trackBuildFrequency(long currentTick) — 블록 설치 이벤트 카운터. 건축 많으면 FAITHFUL 성향으로 적응.
- **상수**: `HIGH_BUILD_THRESHOLD = 100`
- **의존**: 203

### 208. PlayerStyleMirror — 침묵 빈도 추적
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PlayerStyleMirror.java
- **작업**: trackSilenceFrequency(long currentTick) — 대화 없는 기간 추적. 침묵 많으면 QUIET 성향으로 적응.
- **상수**: `SILENCE_WINDOW_TICKS = 12000`
- **의존**: 203

### 209. PlayerStyleMirror — 적응 스타일 계산
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PlayerStyleMirror.java
- **작업**: calculateAdaptedStyle() → SocialStyle. 추적된 행동 빈도를 기반으로 가장 어울리는 SocialStyle 결정. 모든 빈도가 평균이면 FAITHFUL.
- **상수**: 없음
- **의존**: 204-208

### 210. PlayerStyleMirror — 점진적 적응
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PlayerStyleMirror.java
- **작업**: blendBehavior(DialogueBehavior current, DialogueBehavior target, double blendRate) → DialogueBehavior. 현재와 목표 행동을 blendRate로 보간. 급격한 변화 방지.
- **상수**: `DEFAULT_BLEND_RATE = 0.1`
- **의존**: 196

### 211. PlayerStyleMirror — 피드백 기반 조정
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PlayerStyleMirror.java
- **작업**: onPlayerFeedback(PlayerFeedbackSignal signal) — 칭찬→현재 스타일 강화, 비판→반대 방향 조정.
- **상수**: `FEEDBACK_ADJUST_STEP = 0.05`
- **의존**: memory/PlayerFeedbackSignal

### 212. PlayerStyleMirror — NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PlayerStyleMirror.java
- **작업**: writeNbt/readNbt — 모든 빈도 카운터, 현재 적응 스타일, blendedBehavior 저장/로드.
- **상수**: 없음
- **의존**: 203

### 213. PlayerStyleMirror — 디버그 정보
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PlayerStyleMirror.java
- **작업**: getDebugInfo() → String. 현재 추적 중인 빈도, 결정된 스타일, 블렌드 상태 반환.
- **상수**: 없음
- **의존**: 209

### 214. PersonalityContextProvider — SocialStyle 컨텍스트
- **파일**: src/main/java/dev/aicompanion/mod/ai/personality/PersonalityContextProvider.java
- **작업**: 기존 파일 확장. getSocialStyleContext(SocialStyle style) → String. LLM 프롬프트에 삽입할 SocialStyle 설명.
- **상수**: 없음
- **의존**: ai/personality/SocialStyle

### 215. PersonalityContextProvider — PlayerStyleMirror 컨텍스트
- **파일**: src/main/java/dev/aicompanion/mod/ai/personality/PersonalityContextProvider.java
- **작업**: getAdaptiveContext(PlayerStyleMirror mirror) → String. ADAPTIVE 모드일 때 현재 적응 상태를 LLM 프롬프트에 삽입.
- **상수**: 없음
- **의존**: 203

### 216. PersonalityEvolution — SocialStyle 진화
- **파일**: src/main/java/dev/aicompanion/mod/ai/personality/PersonalityEvolution.java
- **작업**: 기존 파일 확장. evolveSocialStyle(SocialStyle current, PlayerStyleMirror mirror, long gameDays) → SocialStyle. 게임 7일마다 적응 결과 반영하여 SocialStyle 변경 제안.
- **상수**: `EVOLUTION_INTERVAL_DAYS = 7`
- **의존**: 209

### 217. PersonalityEvolution — 진화 이벤트 대화
- **파일**: src/main/java/dev/aicompanion/mod/ai/personality/PersonalityEvolution.java
- **작업**: emitEvolutionDialogue(SocialStyle oldStyle, SocialStyle newStyle) → String statusCode. 성격 변화 시 대화 코드 emit.
- **상수**: 없음
- **의존**: 없음

### 218. SocialStyleDialogueIntegrator — 전투 행동 보정
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/SocialStyleDialogueIntegrator.java
- **작업**: adjustCombatDialogue(SocialStyle style) → CombatDialogueConfig record(double calloutFreq, double tauntChance, boolean retreatWarning). 스타일별 전투 대화 설정.
- **상수**: 없음
- **의존**: 196

### 219. SocialStyleDialogueIntegrator — 작업 보고 빈도 보정
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/SocialStyleDialogueIntegrator.java
- **작업**: adjustReportFrequency(SocialStyle style) → double. FAITHFUL=1.5(자주 보고), QUIET=0.3(최소 보고), PLAYFUL=1.0, FREEBIRD=0.7.
- **상수**: 위 값들을 static final double로 정의
- **의존**: 196

### 220. SocialStyleDialogueIntegrator — 응답 길이 보정
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/SocialStyleDialogueIntegrator.java
- **작업**: adjustResponseLength(SocialStyle style) → double. QUIET=0.5(짧게), PLAYFUL=1.3(길게), FAITHFUL=1.0, FREEBIRD=1.1.
- **상수**: 위 값들을 static final double로 정의
- **의존**: 196

### 221. SocialStyleDialogueIntegrator — 감탄사 사용 빈도
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/SocialStyleDialogueIntegrator.java
- **작업**: adjustExclamationRate(SocialStyle style) → double. PLAYFUL=0.4, QUIET=0.02, FAITHFUL=0.1, FREEBIRD=0.3, ADAPTIVE=0.15.
- **상수**: 위 값들을 static final double로 정의
- **의존**: 196

### 222. PlayerCareDialogue — 감정 기반 돌봄 대화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PlayerCareDialogue.java
- **작업**: 기존 파일 확장. getCareDialogue(String careType, EmotionState emotion, int trust) → String. 돌봄 상황(체력 낮음, 배고픔, 위험)에서 감정+관계 기반 대화.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 223. PlayerCareDialogue — SocialStyle별 돌봄 변형
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PlayerCareDialogue.java
- **작업**: adjustCareForStyle(String careCode, SocialStyle style) → String. PLAYFUL→걱정+장난, FAITHFUL→진지한 걱정, QUIET→행동으로 표현.
- **상수**: 없음
- **의존**: ai/personality/SocialStyle

### 224. SituationalDialogue — 감정/스타일 기반 상황 대화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/SituationalDialogue.java
- **작업**: 기존 파일 확장. getSituationalDialogue(String situation, EmotionState emotion, SocialStyle style, int trust) → String. 모든 상황 대화에 감정+스타일+관계 통합.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 225. CombatDialogue — 감정/스타일 기반 전투 대화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/CombatDialogue.java
- **작업**: 기존 파일 확장. getCombatDialogue(String combatEvent, EmotionState emotion, SocialStyle style) → String. PLAYFUL→도발/장난, QUIET→짧은 보고, FAITHFUL→진지한 전술.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 226. CombatDialogue — 보스 전투 특수 대화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/CombatDialogue.java
- **작업**: getBossFightDialogue(String bossType, EmotionState emotion) → String. 보스 전투 시 특수 대화 코드. 감정에 따라 두려움/흥분 변형.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 227. RelationshipDialogue — 비밀 공유 대화
- **파일**: src/main/java/dev/aicompanion/mod/relationship/RelationshipDialogue.java
- **작업**: emitSecretShare(int trustLevel) → Optional<String>. trust 90+ 일 때 비밀 공유 대화 코드. "사실 나..." 류.
- **상수**: `SECRET_SHARE_TRUST_THRESHOLD = 90`
- **의존**: dialogue/ResponseTemplateLoader

### 228. RelationshipDialogue — 약속 대화
- **파일**: src/main/java/dev/aicompanion/mod/relationship/RelationshipDialogue.java
- **작업**: emitPromise(int trustLevel, String context) → Optional<String>. trust 70+ 일 때 약속 대화 코드. "내가 꼭 지킬게" 류.
- **상수**: `PROMISE_TRUST_THRESHOLD = 70`
- **의존**: dialogue/ResponseTemplateLoader

### 229. ResponseLengthAdapter — SocialStyle 연동
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ResponseLengthAdapter.java
- **작업**: 기존 파일 확장. adaptLength(String response, SocialStyle style) → String. style 기반 응답 길이 조정.
- **상수**: 없음
- **의존**: 220

### 230. ResponseLengthAdapter — 감정 연동
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ResponseLengthAdapter.java
- **작업**: adaptLengthForEmotion(String response, EmotionState emotion) → String. 감정 기반 응답 길이 조정. ALERT→짧게, HAPPY→길게.
- **상수**: 없음
- **의존**: 051

### 231. ConversationStateMachine — 감정 상태 전환
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ConversationStateMachine.java
- **작업**: 기존 파일 확장. onEmotionChange(EmotionState oldEmotion, EmotionState newEmotion) — 감정 변화 시 대화 상태 머신 전환. 예: CALM→EXCITED면 활발한 대화 모드 진입.
- **상수**: 없음
- **의존**: ai/emotion/EmotionState

### 232. ConversationStateMachine — SocialStyle 상태 영향
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ConversationStateMachine.java
- **작업**: adjustStateForStyle(SocialStyle style) — QUIET면 대화 상태 빠르게 IDLE로 전환, PLAYFUL면 ACTIVE 상태 오래 유지.
- **상수**: `QUIET_IDLE_SPEEDUP = 2.0`, `PLAYFUL_ACTIVE_EXTENSION = 1.5`
- **의존**: ai/personality/SocialStyle

### 233. ConversationInterruptHandler — 감정 기반 인터럽트 반응
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ConversationInterruptHandler.java
- **작업**: 기존 파일 확장. handleInterrupt(EmotionState emotion, SocialStyle style) → String responseCode. PLAYFUL→"야 말하는 중이잖아" 류, QUIET→묵묵히 중단.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 234. NluFeedbackTracker — 감정/스타일 피드백 수집
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/NluFeedbackTracker.java
- **작업**: 기존 파일 확장. recordStyleFeedback(SocialStyle style, boolean positive) — 스타일별 긍정/부정 피드백 카운터. PlayerStyleMirror에 전달.
- **상수**: 없음
- **의존**: 211

### 235. DialogueSystemIntegrator — ProactiveDialogueTrigger 연결
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DialogueSystemIntegrator.java
- **작업**: 기존 파일 확장. integrateProactiveTrigger(ProactiveDialogueTrigger trigger, CompanionEntity companion, long tick) 메서드. tick마다 trigger.tick() 호출, 결과가 있으면 대화 큐에 삽입.
- **상수**: 없음
- **의존**: 037

### 236. DialogueSystemIntegrator — HumorInjector 연결
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DialogueSystemIntegrator.java
- **작업**: integrateHumor(HumorInjector humor, String response, EmotionState emotion, SocialStyle style, long tick) 메서드. humor.inject() 호출하여 응답에 유머 주입.
- **상수**: 없음
- **의존**: 150

### 237. DialogueSystemIntegrator — MischiefSystem 연결
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DialogueSystemIntegrator.java
- **작업**: integrateMischief(MischiefSystem mischief, CompanionEntity companion, long tick) 메서드. tick마다 mischief.tick() 호출, 결과가 있으면 대화 큐에 삽입.
- **상수**: 없음
- **의존**: 151

### 238. DialogueSystemIntegrator — BanterSystem 연결
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DialogueSystemIntegrator.java
- **작업**: integrateBanter(BanterSystem banter, CompanionEntity companion, long tick) 메서드. tick마다 banter.tick() 호출, 결과가 있으면 대화 큐에 삽입.
- **상수**: 없음
- **의존**: 161

### 239. DialogueSystemIntegrator — EmotionVoiceModifier 연결
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DialogueSystemIntegrator.java
- **작업**: integrateVoiceEmotion(EmotionVoiceModifier modifier, VoiceReplyRequest request, EmotionState emotion) 메서드. 음성 요청에 감정 파라미터 적용.
- **상수**: 없음
- **의존**: 069

### 240. DialogueSystemIntegrator — 전체 파이프라인 tick
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DialogueSystemIntegrator.java
- **작업**: tickDialoguePipeline(CompanionEntity companion, long currentTick) 메서드. 모든 서브시스템(proactive, humor, mischief, banter, memory) 통합 tick. 우선순위 기반 대화 선택.
- **상수**: 없음
- **의존**: 235-239

---

## F. 교육 시스템 (241-275)

### 241. TeachingAcknowledger — 교육 주제 파서
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingAcknowledger.java
- **작업**: 기존 클래스 확장. parseTeachingTopic(String message) → String topic. RegistryLexicon 엔티티/블록/아이템 매칭으로 주제 추출. 매칭 없으면 "general".
- **상수**: 없음
- **의존**: dialogue/RegistryLexicon

### 242. TeachingAcknowledger — 교육 내용 파서
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingAcknowledger.java
- **작업**: parseTeachingContent(String message, String topic) → String content. 주제 이후 나머지 텍스트를 내용으로 추출. 최대 200자.
- **상수**: `MAX_CONTENT_LENGTH = 200`
- **의존**: 241

### 243. TeachingAcknowledger — 교육 확인 응답
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingAcknowledger.java
- **작업**: generateAcknowledgment(String topic, SocialStyle style) → String statusCode. ResponseTemplateLoader에서 스타일별 확인 응답 로드. PLAYFUL→"오 몰랐는데!", FAITHFUL→"기억하겠습니다", QUIET→짧은 확인.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 244. TeachingAcknowledger — 교육 기억 저장 개선
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingAcknowledger.java
- **작업**: 기존 storeTeaching 개선. MemoryEventType.TEACHING 전용 타입 사용 (없으면 OBSERVATION). 주제+내용+가르친 플레이어 이름+틱 저장.
- **상수**: 없음
- **의존**: memory/MemorySystem

### 245. TeachingAcknowledger — 교육 충돌 감지
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingAcknowledger.java
- **작업**: detectConflict(String topic, String newContent, MemorySystem memory) → boolean. 같은 주제에 대해 이전 교육과 다른 내용이면 충돌. 충돌 시 "전에는 다르게 배웠는데..." 코드 반환.
- **상수**: 없음
- **의존**: memory/MemorySystem

### 246. TeachingAcknowledger — 교육 적용 확인
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingAcknowledger.java
- **작업**: confirmApplication(String topic) → String statusCode. 교육받은 내용을 실제로 적용했을 때 "가르쳐준 대로 했어!" 류 확인 코드.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 247. TeachingAcknowledger — 교육 수준 추적
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingAcknowledger.java
- **작업**: Map<String,Integer> topicMastery 필드. 같은 주제 교육 반복 시 mastery 증가. mastery 높으면 "이건 이미 잘 알고 있어" 코드.
- **상수**: `MAX_MASTERY = 5`
- **의존**: 없음

### 248. TeachingAcknowledger — 교육 요청 반응
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingAcknowledger.java
- **작업**: requestTeaching(String topic) → String statusCode. 동료가 모르는 주제에 대해 "이건 잘 모르겠는데, 가르쳐줄 수 있어?" 류 요청 코드.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 249. TeachingAcknowledger — 감정 기반 학습 반응
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingAcknowledger.java
- **작업**: getEmotionalLearningResponse(EmotionState emotion, String topic) → String. HAPPY→열정적 학습, TIRED→"나중에 다시 가르쳐줘", BORED→"오 재밌겠다".
- **상수**: 없음
- **의존**: ai/emotion/EmotionState

### 250. TeachingAcknowledger — SocialStyle 기반 학습 반응
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingAcknowledger.java
- **작업**: getStyledLearningResponse(SocialStyle style, String topic) → String. PLAYFUL→과장된 감탄, FAITHFUL→진지한 메모, QUIET→묵묵히 기억.
- **상수**: 없음
- **의존**: ai/personality/SocialStyle

### 251. TeachingAcknowledger — NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingAcknowledger.java
- **작업**: writeNbt(NbtCompound) / readNbt(NbtCompound) — topicMastery 맵 저장/로드.
- **상수**: 없음
- **의존**: 247

### 252. TeachingApplicator — 새 클래스 생성
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingApplicator.java
- **작업**: 새 클래스. 교육받은 내용을 실제 행동에 적용하는 시스템. canApply(String topic, String situation) → boolean. 현재 상황에서 교육 내용이 적용 가능한지 확인.
- **상수**: 없음
- **의존**: memory/MemorySystem

### 253. TeachingApplicator — 전투 교육 적용
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingApplicator.java
- **작업**: applyCombatTeaching(String topic) → Optional<String> actionCode. "크리퍼 조심해" 류 교육이 있으면 크리퍼 감지 시 거리 유지 행동 제안 코드.
- **상수**: 없음
- **의존**: 252

### 254. TeachingApplicator — 수집 교육 적용
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingApplicator.java
- **작업**: applyGatherTeaching(String topic) → Optional<String> actionCode. "다이아는 Y=11에서 나와" 류 교육 적용.
- **상수**: 없음
- **의존**: 252

### 255. TeachingApplicator — 위험 교육 적용
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingApplicator.java
- **작업**: applyDangerTeaching(String topic) → Optional<String> actionCode. "용암 근처 조심해" 류 교육 적용.
- **상수**: 없음
- **의존**: 252

### 256. TeachingApplicator — 교육 적용 성공 보고
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingApplicator.java
- **작업**: reportApplication(String topic) → String statusCode. 교육 적용 성공 시 "가르쳐준 대로 했더니 됐어!" 류 대화 코드.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 257. TeachingApplicator — 교육 적용 실패 보고
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingApplicator.java
- **작업**: reportFailure(String topic) → String statusCode. 교육 적용 실패 시 "가르쳐준 대로 했는데 안 됐어" 류 대화 코드.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 258. TeachingApplicator — 교육 이력 조회
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingApplicator.java
- **작업**: getTeachingHistory() → List<String>. MemorySystem에서 교육 관련 기억 조회. 주제 목록 반환.
- **상수**: 없음
- **의존**: memory/MemorySystem

### 259. TeachingApplicator — 교육 관련 질문 생성
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingApplicator.java
- **작업**: generateQuestion(String situation) → Optional<String> questionCode. 모르는 상황에서 "이건 어떻게 하는 거야?" 류 질문 코드 생성.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 260. TeachingApplicator — 자기 학습 보고
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingApplicator.java
- **작업**: reportSelfLearning(String topic, String discovery) → String statusCode. 교육 없이 스스로 발견한 것 보고. "나 혼자 알아냈는데..." 류.
- **상수**: 없음
- **의존**: dialogue/ResponseTemplateLoader

### 261. TeachingApplicator — 교육 요약 보고
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingApplicator.java
- **작업**: generateTeachingSummary(int maxTopics) → String statusCode. 배운 것 요약 보고. "지금까지 배운 건: ..." 류.
- **상수**: `DEFAULT_SUMMARY_TOPICS = 5`
- **의존**: 258

### 262. TeachingApplicator — NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/TeachingApplicator.java
- **작업**: writeNbt/readNbt — 교육 적용 이력 저장/로드.
- **상수**: 없음
- **의존**: 252

### 263. DialogueSystemIntegrator — TeachingAcknowledger 연결
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DialogueSystemIntegrator.java
- **작업**: integrateTeaching(TeachingAcknowledger acknowledger, String playerMessage, EmotionState emotion, SocialStyle style) 메서드. 교육 감지→저장→확인 응답 파이프라인.
- **상수**: 없음
- **의존**: 241-251

### 264. DialogueSystemIntegrator — TeachingApplicator 연결
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/DialogueSystemIntegrator.java
- **작업**: integrateTeachingApplication(TeachingApplicator applicator, CompanionEntity companion, String situation) 메서드. 교육 적용 가능 여부 확인→적용→보고.
- **상수**: 없음
- **의존**: 252-262

### 265. IntentDrivenDialogueSystem — 교육 인텐트 처리
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/IntentDrivenDialogueSystem.java
- **작업**: 기존 processMessage에서 TeachingAcknowledger.detectTeaching() true면 교육 파이프라인 진입. 인텐트 분류 전에 교육 감지 우선.
- **상수**: 없음
- **의존**: 241

### 266. IntentDrivenDialogueSystem — 교육 질문 처리
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/IntentDrivenDialogueSystem.java
- **작업**: 플레이어의 "왜?" "어떻게?" 류 질문에 대해 TeachingApplicator.getTeachingHistory()에서 관련 교육 조회, 있으면 "전에 가르쳐줬잖아" 코드, 없으면 "모르겠는데" 코드.
- **상수**: 없음
- **의존**: 258

### 267. PreciseAnswerGenerator — 교육 기반 답변
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PreciseAnswerGenerator.java
- **작업**: 기존 파일 확장. answerFromTeaching(String question, MemorySystem memory) → Optional<String>. 교육 기억에서 답변 가능한 내용 조회.
- **상수**: 없음
- **의존**: memory/MemorySystem

### 268. QuantitativeAnswerBuilder — 교육 기반 수량 답변
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/QuantitativeAnswerBuilder.java
- **작업**: 기존 파일 확장. answerQuantityFromTeaching(String topic, MemorySystem memory) → Optional<String>. "다이아 몇 개 필요해?" 류 질문에 교육 기반 답변.
- **상수**: 없음
- **의존**: memory/MemorySystem

### 269. LlmClientFactory — 교육 컨텍스트 주입
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/LlmClientFactory.java
- **작업**: 기존 파일 확장. injectTeachingContext(String prompt, List<String> teachings) → String. 교육 내용을 LLM 프롬프트에 "You have been taught: ..." 형태로 삽입.
- **상수**: `MAX_TEACHING_CONTEXT_ENTRIES = 5`
- **의존**: 없음

### 270. PreparedDialogueRequest — 교육 필드 추가
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/PreparedDialogueRequest.java
- **작업**: teachings 필드(List<String>) 추가. withTeachings(List<String>) 빌더 메서드.
- **상수**: 없음
- **의존**: 없음

### 271. CompanionBrain — ProactiveDialogueTrigger 통합
- **파일**: src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java
- **작업**: 기존 tick 메서드에서 ProactiveDialogueTrigger.tick() 호출 추가. 결과가 있으면 DialogueSystemIntegrator를 통해 대화 큐에 삽입.
- **상수**: 없음
- **의존**: 037, 235

### 272. CompanionBrain — BanterSystem 통합
- **파일**: src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java
- **작업**: 기존 tick 메서드에서 BanterSystem.tick() 호출 추가.
- **상수**: 없음
- **의존**: 161, 238

### 273. CompanionBrain — MischiefSystem 통합
- **파일**: src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java
- **작업**: 기존 tick 메서드에서 MischiefSystem.tick() 호출 추가.
- **상수**: 없음
- **의존**: 151, 237

### 274. CompanionBrain — PlayerStyleMirror 통합
- **파일**: src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java
- **작업**: 기존 tick 메서드에서 PlayerStyleMirror.tick() 호출 추가. ADAPTIVE SocialStyle일 때만 활성.
- **상수**: 없음
- **의존**: 203

### 275. CompanionBrain — EmotionVoiceModifier 통합
- **파일**: src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java
- **작업**: 음성 응답 생성 시 EmotionVoiceModifier.modify() 호출하여 감정 파라미터 적용.
- **상수**: 없음
- **의존**: 069

---

## G. responses.json 템플릿 채우기 (276-300)

### 276. responses.json — 자발적 대화: 기본
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "proactive.enemy_warning", "proactive.night_approach", "proactive.health_warning", "proactive.idle_boredom", "proactive.rare_item" 각 5개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 277. responses.json — 자발적 대화: 환경
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "proactive.weather_change", "proactive.biome_enter", "proactive.morning_greeting", "proactive.danger_zone", "proactive.structure_found" 각 5개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 278. responses.json — 자발적 대화: 관계
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "proactive.player_return", "proactive.player_death", "proactive.first_meeting", "proactive.milestone", "proactive.time_together" 각 5개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 279. responses.json — 자발적 대화: 활동
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "proactive.post_combat", "proactive.mining_chatter", "proactive.build_complete", "proactive.food_offer", "proactive.inventory_full" 각 5개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 280. responses.json — 유머: 상황별
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "humor.mining", "humor.combat", "humor.idle", "humor.exploration", "humor.night" 각 5개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 281. responses.json — 유머: 자기비하/콜백/놀림
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "humor.self_deprecating", "humor.callback", "humor.teasing" 각 5개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 282. responses.json — 장난: 장난 반응
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "mischief.item_hide", "mischief.fake_alert", "mischief.fake_alert_reveal", "mischief.exaggeration", "mischief.coward", "mischief.greed" 각 3개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 283. responses.json — 혼잣말/독백
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "banter.mining", "banter.combat", "banter.exploration", "banter.weather", "banter.idle", "banter.emotion.happy", "banter.emotion.sad", "banter.emotion.bored" 각 5개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 284. responses.json — 독백: 밤/작업
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "monologue.night.afraid", "monologue.night.calm", "monologue.night.tired", "monologue.work.start", "monologue.work.mid", "monologue.work.near_end" 각 3개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 285. responses.json — 전투: 감정별
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "combat.boss_encounter", "combat.kill_streak.3", "combat.kill_streak.5", "combat.kill_streak.10", "combat.damage_taken" 각 3개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 286. responses.json — 관계: 감정별
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "relationship.gift.high", "relationship.gift.normal", "relationship.betrayal", "relationship.forgiveness.accept", "relationship.forgiveness.reject" 각 3개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 287. responses.json — 관계: 특수
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "relationship.emotion_share.happy", "relationship.emotion_share.sad", "relationship.emotion_share.tired", "relationship.secret_share", "relationship.promise", "relationship.daily_summary.positive", "relationship.daily_summary.negative", "relationship.daily_summary.neutral" 각 3개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 288. responses.json — 교육: 확인/반응
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "teaching.acknowledge.playful", "teaching.acknowledge.faithful", "teaching.acknowledge.quiet", "teaching.acknowledge.freebird", "teaching.conflict", "teaching.already_known" 각 3개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 289. responses.json — 교육: 적용/실패
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "teaching.applied", "teaching.apply_failed", "teaching.request", "teaching.self_learned", "teaching.summary" 각 3개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 290. responses.json — 인사: 감정별
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "greeting.happy", "greeting.tired", "greeting.sad", "greeting.first_meeting.playful", "greeting.first_meeting.faithful", "greeting.first_meeting.quiet", "greeting.reunion.short", "greeting.reunion.long" 각 3개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 291. responses.json — 작별: 감정별
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "farewell.happy", "farewell.sad", "farewell.tired", "farewell.formal", "farewell.friendly" 각 3개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 292. responses.json — 침묵 반응
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "silence.playful", "silence.faithful", "silence.bored_suggest", "silence.happy_chat" 각 3개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 293. responses.json — 칭찬/비판 반응 확장
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "praise.playful", "praise.faithful", "praise.quiet", "criticism.playful", "criticism.faithful", "criticism.freebird" 각 3개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 294. responses.json — 반복 명령 짜증
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "repeat_command.confirm", "repeat_command.mild_annoy", "repeat_command.strong_annoy" 각 3개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 295. responses.json — 성공/실패 감정별
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "success.happy.playful", "success.calm.faithful", "failure.sad.playful", "failure.alert.faithful" 각 3개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 296. responses.json — 기억 회상
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "memory.recall.combat", "memory.recall.discovery", "memory.recall.location", "memory.recall.player", "memory.recall.teaching", "memory.none" 각 3개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 297. responses.json — 돌봄 대화 확장
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "care.low_health.playful", "care.low_health.faithful", "care.hunger.playful", "care.hunger.faithful", "care.danger.playful", "care.danger.faithful" 각 3개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 298. responses.json — 성격 진화 대화
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "personality.evolution.playful_to_faithful", "personality.evolution.quiet_to_playful", "personality.evolution.faithful_to_freebird", "personality.evolution.general" 각 3개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 299. responses.json — 보고 템플릿 확장
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "report.rare_item", "report.biome_change", "report.structure_found", "report.task_progress", "report.combat_result" 각 3개 변형 추가.
- **상수**: 없음
- **의존**: 없음

### 300. responses.json — 대안 제안/확인 확장
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "alternative.playful", "alternative.faithful", "confirmation.happy", "confirmation.tired", "confirmation.playful", "interruption.playful", "interruption.quiet" 각 3개 변형 추가.
- **상수**: 없음
- **의존**: 없음

---

## K. 리얼리즘 수정 (401-430)

### 401. [공격 쿨다운 확인]
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatController.java
- **작업**: companion.getAttackCooldownProgress() 확인. 쿨다운 < 1.0이면 공격 안 함
- **상수**: 없음
- **의존**: 없음

### 402. [쿨다운 시각 반영]
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatController.java
- **작업**: 쿨다운 완료 시점에 swingHand(Hand.MAIN_HAND) 호출. 타이밍 정확히 맞추기
- **상수**: 없음
- **의존**: 401

### 403. [쿨다운 진행도 추적]
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatController.java
- **작업**: tick()에서 매 틱 쿨다운 진행도 갱신. 공격 가능 시점 판단 로직
- **상수**: 없음
- **의존**: 401

### 404. [쿨다운 도구별 차이]
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatController.java
- **작업**: 무기별 공격 속도(getAttackSpeed) 반영. 검 vs 도끼 쿨다운 차이
- **상수**: 없음
- **의존**: 401, 403

### 405. [쿨다운 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatController.java
- **작업**: 쿨다운 전체 파이프라인 검증. 쿨다운 확인→대기→swingHand→공격 흐름 확인
- **상수**: 없음
- **의존**: 401-404

### 406. [방패 블로킹 감지]
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatController.java
- **작업**: 위험 감지 시 companion.setCurrentHand(Hand.OFF_HAND) → 방패 올림
- **상수**: 없음
- **의존**: 없음

### 407. [화살 방패 블로킹]
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatController.java
- **작업**: 원거리 투사체(화살) 감지 시 방패 블로킹 활성화
- **상수**: ARROW_DETECT_RANGE = 8.0
- **의존**: 406

### 408. [크리퍼 폭발 방패]
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatController.java
- **작업**: 크리퍼 폭발 임박 시 방패 블로킹. getFuse() 기반 타이밍
- **상수**: CREEPER_SHIELD_FUSE_THRESHOLD = 20
- **의존**: 406

### 409. [방패 내구도 소모]
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatController.java
- **작업**: 방패 블로킹 성공 시 방패 내구도 감소. shield.damage(1, companion, EquipmentSlot.OFFHAND)
- **상수**: 없음
- **의존**: 406

### 410. [방패 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatController.java
- **작업**: 방패 전체 파이프라인 검증. 위험감지→방패올림→블로킹→내구도 흐름 확인
- **상수**: 없음
- **의존**: 406-409

### 411. [크리퍼 회피 등록]
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatController.java
- **작업**: FleeEntityGoal(CreeperEntity) 등록. 크리퍼 감지 시 후퇴
- **상수**: CREEPER_FLEE_DISTANCE = 8.0
- **의존**: 없음

### 412. [크리퍼 안전 거리 확보]
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatController.java
- **작업**: 안전 거리 확보 후 원거리 공격 전환. 활 있으면 활 사용
- **상수**: CREEPER_SAFE_DISTANCE = 10.0
- **의존**: 411

### 413. [크리퍼 감지 범위]
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatController.java
- **작업**: 크리퍼 감지 범위 설정. 크리퍼 fuse 상태에 따라 긴급도 조절
- **상수**: CREEPER_DETECT_RANGE = 12.0
- **의존**: 411

### 414. [크리퍼 원거리 공격]
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatController.java
- **작업**: 안전 거리에서 활/크로스보우로 크리퍼 공격. 없으면 회피만
- **상수**: 없음
- **의존**: 412

### 415. [크리퍼 회피 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/combat/CombatController.java
- **작업**: 크리퍼 회피 전체 파이프라인 검증. 감지→후퇴→안전거리→원거리공격 흐름 확인
- **상수**: 없음
- **의존**: 411-414

### 416. [AgentLoop 스트리밍 모드]
- **파일**: src/main/java/dev/aicompanion/mod/ai/AgentLoop.java
- **작업**: AgentLoop에 스트리밍 모드 추가. 첫 토큰 즉시 표시
- **상수**: 없음
- **의존**: 없음

### 417. [즉시 반응 먼저 전송]
- **파일**: src/main/java/dev/aicompanion/mod/ai/AgentLoop.java
- **작업**: 즉시 반응("응!", "알겠어") 먼저 전송 → 상세 응답 뒤에
- **상수**: 없음
- **의존**: 416

### 418. [instant_ack responses.json]
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "instant_ack" 변형 추가. 성격별 즉시 반응 템플릿
- **상수**: 없음
- **의존**: 417

### 419. [VoiceSystem TTS 청크 스트리밍]
- **파일**: src/main/java/dev/aicompanion/mod/voice/VoiceSystem.java
- **작업**: TTS 청크 스트리밍. 전체 기다리지 않고 첫 청크 즉시 재생
- **상수**: 없음
- **의존**: 416

### 420. [응답 지연 최적화 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/ai/AgentLoop.java
- **작업**: 스트리밍→즉시반응→상세응답→TTS 전체 파이프라인 검증
- **상수**: 없음
- **의존**: 416-419

### 421. [getAmbientSound 오버라이드]
- **파일**: src/main/java/dev/aicompanion/mod/companion/CompanionEntity.java
- **작업**: getAmbientSound() 오버라이드 — 가끔 흥얼거림 사운드 재생
- **상수**: 없음
- **의존**: 없음

### 422. [getHurtSound 오버라이드]
- **파일**: src/main/java/dev/aicompanion/mod/companion/CompanionEntity.java
- **작업**: getHurtSound() 오버라이드 — 맞을 때 "앗!" 사운드
- **상수**: 없음
- **의존**: 없음

### 423. [getDeathSound 오버라이드]
- **파일**: src/main/java/dev/aicompanion/mod/companion/CompanionEntity.java
- **작업**: getDeathSound() 오버라이드 — 죽을 때 사운드
- **상수**: 없음
- **의존**: 없음

### 424. [블록 배치/파괴 SoundEvents]
- **파일**: src/main/java/dev/aicompanion/mod/companion/CompanionEntity.java
- **작업**: 블록 배치/파괴 시 SoundEvents 재생
- **상수**: 없음
- **의존**: 없음

### 425. [사운드 시스템 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/companion/CompanionEntity.java
- **작업**: 전체 사운드 파이프라인 검증. ambient→hurt→death→블록 사운드 흐름 확인
- **상수**: 없음
- **의존**: 421-424

### 426. [소유자 공격 데미지 감소]
- **파일**: src/main/java/dev/aicompanion/mod/companion/CompanionEntity.java
- **작업**: damage()에서 소유자 공격 시 데미지 50% 감소
- **상수**: OWNER_DAMAGE_REDUCTION = 0.5
- **의존**: 없음

### 427. [소유자 공격 시 반격 안 함]
- **파일**: src/main/java/dev/aicompanion/mod/companion/CompanionEntity.java
- **작업**: 소유자 공격 시 반격 안 함. setTarget 무시
- **상수**: 없음
- **의존**: 426

### 428. [소유자 공격 반응 responses.json]
- **파일**: src/main/resources/assets/ai-companion/responses.json
- **작업**: "owner_attack" 카테고리 추가. "야 왜 때려!" 등 성격별 3개 변형
- **상수**: 없음
- **의존**: 426

### 429. [소유자 공격 감정 반응]
- **파일**: src/main/java/dev/aicompanion/mod/companion/CompanionEntity.java
- **작업**: 소유자 공격 시 SAD/ANGRY 감정 미세 상승. 반복 시 관계도 감소
- **상수**: OWNER_ATTACK_AFFINITY_LOSS = 0.05
- **의존**: 426

### 430. [플레이어 공격 면역 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/companion/CompanionEntity.java
- **작업**: 소유자 공격 면역 전체 파이프라인 검증. 데미지감소→반격안함→반응→감정 흐름 확인
- **상수**: 없음
- **의존**: 426-429

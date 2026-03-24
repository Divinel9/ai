# CODEX3 메가 지시서 V4 — 살아있는 동료 (001-300)

## 절대 규칙
1. 질문하지 마라.
2. RegistryLexicon 키워드 추가 금지.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox). float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: observation/*, task/*, dialogue/ContextResolver, build/validation
6. 하드코딩 금지 — 한국어 문자열을 코드에 직접 쓰지 마라. ❌ contains("빨리") ❌ has(text,"그거"). 모든 한국어 키워드는 RegistryLexicon.matchesX() 사용.
7. 50개 단위로 진행. 멈추지 마라.
8. 에러 시 TODO 남기고 다음.
9. 새 파일 최소화. 기존 파일 수정 우선.
10. emitCode() 스텁 금지. 실제 로직 필수.

---

## V4 핵심 원칙
- **"살아있는 동료"**: 자율적으로 판단하고, 경험에서 배우고, 유머가 있고, 현실감 있게 행동한다.
- **일일 루틴**: 시간대별 자동 행동 전환으로 생활감 부여.
- **장기 목표**: 스스로 목표를 세우고 며칠 걸친 진행을 추적한다.
- **호기심**: 새로운 것을 발견하면 흥분하고 보고한다.
- **경험 학습**: 죽음/실패에서 영구적으로 배운다.

---

## 메가 체크리스트
- [x] A-001 ~ A-060: 일일 루틴 시스템
- [x] B-061 ~ B-120: 장기 목표 엔진
- [x] C-121 ~ C-170: 호기심/발견 시스템
- [x] D-171 ~ D-230: 경험 학습 강화
- [x] E-231 ~ E-270: 자율 행동 고도화
- [x] F-271 ~ F-300: 관찰 보고 고도화
- [x] G-301 ~ G-340: 추가 기능 (/companion명령어/HUD/어드밴스먼트)
- [x] H-341 ~ H-350: WOW 기능 (일기장/비밀장소)
- [x] H-351 ~ H-370: WOW 기능 (반려동물/트렌드보고)
- [x] I-371 ~ I-400: 움직임/감정 디테일 (절벽멈칫/숨기/돌멩이/뱅글뱅글/앉기/동물구경)
- [x] J-401 ~ J-420: 리얼리즘 (FindBlock최적화/MoveTo도착/더블체스트/관찰최적화)

---

## A. 일일 루틴 시스템 (001-060)

### 001. DailyRoutinePlanner 클래스 골격
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: DailyRoutinePlanner 내부 클래스 또는 기존 AutoDailyRoutine 확장. 시간대 enum 정의(DAWN, DAY, DUSK, NIGHT). 현재 시간대 판별 메서드 getCurrentPhase(long worldTime)
- **상수**: DAWN_START = 0.0, DAY_START = 6000.0, DUSK_START = 12000.0, NIGHT_START = 13000.0, FULL_DAY = 24000.0
- **의존**: 없음

### 002. 시간대 전환 감지
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 이전 틱의 시간대와 현재 시간대를 비교. 전환 발생 시 onPhaseTransition(oldPhase, newPhase) 콜백 호출. 전환 기록 저장
- **상수**: PHASE_CHECK_INTERVAL_TICKS = 20
- **의존**: 001

### 003. 아침 루틴 — 밭 확인 트리거
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: DAWN 진입 시 등록된 밭 위치(MemorySystem POI)로 이동 시작. 밭이 없으면 스킵
- **상수**: FARM_CHECK_PRIORITY = 0.8, MAX_FARM_DISTANCE = 64.0
- **의존**: 001, 002

### 004. 아침 루틴 — 수확 판단
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 밭 도착 후 성숙 작물 비율 확인. 0.5 이상이면 수확 태스크 생성, 미만이면 관찰만 하고 다음 루틴
- **상수**: HARVEST_THRESHOLD = 0.5, HARVEST_TASK_PRIORITY = 0.7
- **의존**: 003

### 005. 아침 루틴 — 파종 판단
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 빈 경작지 확인. 인벤토리에 씨앗이 있으면 파종 태스크 생성. 씨앗 종류별 우선순위(밀>당근>감자)
- **상수**: EMPTY_PLOT_SCAN_RADIUS = 16.0, SEED_PRIORITY_WHEAT = 0.9, SEED_PRIORITY_CARROT = 0.7, SEED_PRIORITY_POTATO = 0.6
- **의존**: 004

### 006. 아침 루틴 — 동물 먹이 확인
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 근처 울타리 안 동물 스캔. 배고픈 동물(교배 쿨다운 끝남 + 인벤에 먹이 있음) 감지 시 먹이주기 태스크 제안
- **상수**: ANIMAL_SCAN_RADIUS = 32.0, FEEDING_PRIORITY = 0.6
- **의존**: 001

### 007. 낮 루틴 — 자율 작업 선택 허브
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: DAY 진입 시 AutonomousActivityController에 자율 작업 후보 요청. 후보 중 최고 점수 행동 선택. 플레이어 명령이 없으면 자율 실행
- **상수**: AUTONOMOUS_SCORE_THRESHOLD = 0.3, DAY_ACTIVITY_REEVAL_INTERVAL = 600
- **의존**: 001, 002

### 008. 낮 루틴 — 채굴 후보 점수
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 인벤토리 도구 상태, 광물 부족도, 최근 채굴 성공률을 기반으로 채굴 점수 계산. LongTermGoalEngine 목표에 광물 수집이 있으면 보너스
- **상수**: MINING_BASE_SCORE = 0.5, TOOL_BONUS = 0.15, ORE_NEED_BONUS = 0.2, GOAL_BONUS = 0.25
- **의존**: 007

### 009. 낮 루틴 — 건축 후보 점수
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 미완성 건축 프로젝트 존재 여부, 건축 자재 보유량, 플레이어 건축 빈도 분석 기반 점수 계산
- **상수**: BUILD_BASE_SCORE = 0.4, UNFINISHED_PROJECT_BONUS = 0.3, MATERIAL_READY_BONUS = 0.15
- **의존**: 007

### 010. 낮 루틴 — 탐색 후보 점수
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 미탐색 지역 비율, 호기심 레벨, 지도 빈 영역 기반 탐색 점수. CuriosityEngine 레벨이 높으면 보너스
- **상수**: EXPLORE_BASE_SCORE = 0.35, CURIOSITY_BONUS_PER_LEVEL = 0.05, UNEXPLORED_BONUS = 0.2
- **의존**: 007

### 011. 낮 루틴 — 거래 후보 점수
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 에메랄드 보유량, 근처 마을 존재 여부, 미거래 오퍼 유무 기반 거래 점수. 장기 목표에 에메랄드 관련 있으면 보너스
- **상수**: TRADE_BASE_SCORE = 0.3, EMERALD_SURPLUS_BONUS = 0.2, VILLAGE_NEAR_BONUS = 0.15
- **의존**: 007

### 012. 해질녘 루틴 — 귀환 시작
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: DUSK 진입 시 현재 태스크 중단 판단. 집/대피소 위치(MemorySystem POI "home")로 이동 시작. 위치 없으면 플레이어 근처로 이동
- **상수**: RETURN_PRIORITY = 0.9, HOME_POI_KEY = "home", DUSK_URGENCY = 0.85
- **의존**: 001, 002

### 013. 해질녘 루틴 — 인벤토리 정리
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 귀환 중 또는 도착 후 인벤토리 정리. 불필요한 아이템 상자 저장, 도구 수리 여부 판단, 내일 필요 아이템 예측
- **상수**: INVENTORY_SORT_PRIORITY = 0.7, JUNK_THRESHOLD_SLOTS = 20, REPAIR_DURABILITY_THRESHOLD = 0.2
- **의존**: 012

### 014. 해질녘 루틴 — 상자 저장 실행
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 근처 상자(MemorySystem POI "storage") 탐색. 카테고리별 분류(광물→광물 상자, 식량→식량 상자). 빈 상자 없으면 제작 제안
- **상수**: CHEST_SEARCH_RADIUS = 16.0, STORAGE_POI_KEY = "storage"
- **의존**: 013

### 015. 밤 루틴 — 대피소 진입
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: NIGHT 진입 시 대피소 내부 확인. 문 닫기, 조명 확인, 적대 몹 내부 여부 확인. 안전하면 실내 활동 시작
- **상수**: SHELTER_SAFETY_CHECK_RADIUS = 8.0, MIN_INDOOR_LIGHT = 7, NIGHT_SAFETY_PRIORITY = 0.95
- **의존**: 001, 002

### 016. 밤 루틴 — 제작 활동
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 실내에서 제작대 근처 이동. 내일 필요한 아이템 목록 기반 제작 실행. 도구 수리, 음식 제작, 건축 자재 가공
- **상수**: CRAFTING_NIGHT_PRIORITY = 0.6, TOOL_CRAFT_SCORE = 0.8, FOOD_CRAFT_SCORE = 0.7
- **의존**: 015

### 017. 밤 루틴 — 수면 판단
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 제작 완료 후 또는 할 일 없으면 침대 탐색. 침대 있으면 수면 태스크 생성. 몹 근처면 수면 불가 판단
- **상수**: BED_SEARCH_RADIUS = 16.0, SLEEP_PRIORITY = 0.5, MOB_SLEEP_BLOCK_RADIUS = 10.0
- **의존**: 015, 016

### 018. 루틴 우선순위 시스템
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 각 루틴 항목에 우선순위 점수 부여. AutonomousActivityController.getActivityScore()에 루틴 보너스 가산. 시간대별 가중치 적용
- **상수**: ROUTINE_BONUS_MULTIPLIER = 1.5, PHASE_WEIGHT_DAWN = 1.2, PHASE_WEIGHT_DAY = 1.0, PHASE_WEIGHT_DUSK = 1.3, PHASE_WEIGHT_NIGHT = 1.1
- **의존**: 001, 007

### 019. 루틴 중단 — 플레이어 명령
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 플레이어 명령 수신 시 현재 루틴 즉시 중단. 루틴 상태를 PAUSED로 변경. 명령 완료 후 루틴 재개 여부 판단
- **상수**: COMMAND_OVERRIDE_PRIORITY = 2.0, RESUME_DELAY_TICKS = 100
- **의존**: 018

### 020. 루틴 중단 — 위험 감지
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 위험 레벨이 임계값 초과 시 루틴 중단. 전투/도주 모드 전환. 위험 해소 후 루틴 복귀
- **상수**: DANGER_INTERRUPT_THRESHOLD = 0.7, DANGER_CLEAR_THRESHOLD = 0.2, DANGER_RECHECK_INTERVAL = 40
- **의존**: 018

### 021. 루틴 기록 시스템
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 매일 수행한 루틴 기록. 시간대별 실제 활동 로그. 일일 요약 생성(몇 블록 채굴, 몇 작물 수확, 이동 거리)
- **상수**: LOG_MAX_ENTRIES = 30, SUMMARY_GENERATION_TICK = 23500
- **의존**: 001

### 022. 루틴 학습 — 시간대별 성공률
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 각 시간대별로 어떤 활동이 성공적이었는지 기록. 성공률 높은 활동에 점수 보너스. 7일 이동 평균
- **상수**: LEARNING_WINDOW_DAYS = 7, SUCCESS_BONUS = 0.1, FAILURE_PENALTY = 0.05
- **의존**: 021

### 023. 루틴 학습 — 플레이어 패턴 반영
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 플레이어가 특정 시간대에 자주 하는 활동 분석. 동료가 보조 활동 자동 선택(플레이어 채굴 시→동료 자재 운반)
- **상수**: PLAYER_PATTERN_HISTORY = 14, ASSIST_SCORE_BONUS = 0.3, PATTERN_CONFIDENCE_THRESHOLD = 0.6
- **의존**: 022

### 024. 루틴 NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 현재 루틴 상태, 기록, 학습 데이터를 NbtCompound로 직렬화. 로드 시 복원. 키 접두사 "routine_"
- **상수**: NBT_KEY_PREFIX = "routine_", MAX_SERIALIZED_LOGS = 14
- **의존**: 021, 022, 023

### 025. 날씨 기반 루틴 수정
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 비/눈/천둥 시 실외 활동 점수 감소. 실내 활동(제작/정리) 점수 증가. 천둥 시 귀환 긴급도 최대
- **상수**: RAIN_OUTDOOR_PENALTY = 0.3, THUNDER_RETURN_URGENCY = 0.95, INDOOR_WEATHER_BONUS = 0.25
- **의존**: 018

### 026. 체력 기반 루틴 수정
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 체력 50% 미만 시 전투/채굴 회피. 식량 확보 우선. 체력 25% 미만 시 안전 지대 즉시 이동
- **상수**: LOW_HEALTH_THRESHOLD = 0.5, CRITICAL_HEALTH_THRESHOLD = 0.25, HEAL_PRIORITY = 0.9
- **의존**: 018

### 027. 인벤토리 기반 루틴 수정
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 인벤토리 거의 차면(빈 슬롯 3개 이하) 귀환+정리 우선. 도구 내구도 낮으면 수리/교체 우선. 식량 부족 시 식량 확보 우선
- **상수**: FULL_INVENTORY_THRESHOLD = 3, LOW_DURABILITY_RATIO = 0.15, LOW_FOOD_THRESHOLD = 4
- **의존**: 018

### 028. 계절 시뮬레이션 (게임 일수 기반)
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 게임 일수를 4구간으로 나눠 계절 시뮬레이션(봄=파종 강조, 여름=성장관찰, 가을=수확 강조, 겨울=실내활동). 루틴 점수에 계절 보정
- **상수**: SEASON_LENGTH_DAYS = 7, SPRING_FARM_BONUS = 0.2, AUTUMN_HARVEST_BONUS = 0.25, WINTER_INDOOR_BONUS = 0.15
- **의존**: 001, 021

### 029. 주간 루틴 변형
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 7일 주기로 특별 활동 날 설정. 예: 3일차=대청소(상자 전체 정리), 5일차=원정(먼 거리 탐색), 7일차=휴식(제작+수면)
- **상수**: WEEK_CYCLE_DAYS = 7, CLEANUP_DAY = 3, EXPEDITION_DAY = 5, REST_DAY = 7
- **의존**: 028

### 030. 루틴 전환 애니메이션 트리거
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 시간대 전환 시 감정 상태 변화 트리거. 아침→CONTENT, 낮→HAPPY, 해질녘→CALM, 밤→SLEEPY. EmotionController에 전달
- **상수**: DAWN_EMOTION_SCORE = 0.6, DAY_EMOTION_SCORE = 0.8, DUSK_EMOTION_SCORE = 0.4, NIGHT_EMOTION_SCORE = 0.3
- **의존**: 001, 002

### 031. 아침 기지개 행동
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 수면 후 기상 시 swingHand 호출 + 점프 1회. 기상 status code 발행. 파티클(HAPPY_VILLAGER) 2개 생성
- **상수**: WAKE_UP_DELAY_TICKS = 20, STRETCH_PARTICLE_COUNT = 2
- **의존**: 001, 017

### 032. 아침 인벤토리 점검
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 기상 후 인벤토리 내용물 빠르게 스캔. 식량 부족/도구 파손/핵심 아이템 누락 감지. 부족 항목 status code 발행
- **상수**: MORNING_CHECK_FOOD_MIN = 8, MORNING_CHECK_TOOL_DURABILITY = 0.3
- **의존**: 031

### 033. 낮 활동 중간 점검
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: DAY 중 3000틱마다 현재 활동 효율 재평가. 효율 낮으면 활동 변경 검토. 새 기회(근처 구조물 발견 등) 감지
- **상수**: MID_DAY_CHECK_INTERVAL = 3000, EFFICIENCY_CHANGE_THRESHOLD = 0.4
- **의존**: 007

### 034. 해질녘 경고 시스템
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: DUSK 500틱 전(11500 worldTime)에 사전 경고 status code 발행. 현재 위치에서 집까지 예상 이동 시간 계산
- **상수**: DUSK_WARNING_OFFSET = 500, TRAVEL_SPEED_BLOCKS_PER_TICK = 0.2
- **의존**: 012

### 035. 밤 적대 몹 경계
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: NIGHT 중 실내에서도 주기적 적대 몹 스캔. 벽/문 너머 몹 감지 시 경고 status code. 문 파괴 시도 감지
- **상수**: NIGHT_MOB_SCAN_INTERVAL = 60, NIGHT_MOB_SCAN_RADIUS = 12.0, DOOR_THREAT_DISTANCE = 3.0
- **의존**: 015

### 036. 루틴 스킵 판단
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 특정 조건에서 루틴 단계 스킵. 밭 없으면 아침 농업 스킵, 대피소 없으면 밤 실내 활동을 야외 캠프로 대체
- **상수**: SKIP_FARM_IF_NO_POI = true, OUTDOOR_CAMP_FALLBACK_PRIORITY = 0.6
- **의존**: 003, 015

### 037. 긴급 루틴 오버라이드
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 체력 위급, 배고픔 위급, 적대 몹 다수 접근 시 모든 루틴 오버라이드. 생존 모드 진입. 위험 해소까지 루틴 중지
- **상수**: EMERGENCY_HEALTH = 6.0, EMERGENCY_HUNGER = 2.0, EMERGENCY_MOB_COUNT = 3
- **의존**: 020, 026

### 038. 루틴 보고서 생성
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 하루 끝(23500 worldTime)에 일일 보고서 생성. 활동 시간 비율, 획득 아이템 수, 이동 거리, 전투 횟수. status code로 발행
- **상수**: REPORT_TICK = 23500, REPORT_KEY_PREFIX = "daily_report_"
- **의존**: 021

### 039. 다음 날 계획 수립
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 일일 보고서 기반으로 내일 우선순위 조정. 오늘 부족했던 활동 내일 점수 증가. LongTermGoalEngine 목표 반영
- **상수**: PLAN_ADJUSTMENT_FACTOR = 0.15, GOAL_ALIGNMENT_BONUS = 0.2
- **의존**: 038

### 040. 루틴 통계 대시보드
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 7일간 활동 통계 누적. 시간대별 평균 활동 비율, 성공률 트렌드, 가장 효율적 활동 순위 계산
- **상수**: DASHBOARD_HISTORY_DAYS = 7, TREND_MIN_SAMPLES = 3
- **의존**: 021, 038

### 041. 루틴 난이도 적응
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 장비 수준에 따라 루틴 난이도 자동 조정. 다이아 장비→네더 탐사 루틴 해금, 나무 장비→안전 지역만
- **상수**: TIER_WOOD = 0.0, TIER_STONE = 1.0, TIER_IRON = 2.0, TIER_DIAMOND = 3.0, TIER_NETHERITE = 4.0
- **의존**: 007

### 042. 식량 비축 루틴
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 식량 재고가 임계값 이하면 식량 확보를 최우선 루틴으로 설정. 낚시/사냥/수확 중 가장 빠른 방법 선택
- **상수**: FOOD_STOCKPILE_MIN = 16, FISHING_FOOD_SCORE = 0.6, HUNTING_FOOD_SCORE = 0.7, HARVEST_FOOD_SCORE = 0.9
- **의존**: 027

### 043. 연료 비축 루틴
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 화로 연료(석탄/숯/나무) 재고 확인. 부족 시 나무 벌채 또는 석탄 채굴 루틴 삽입
- **상수**: FUEL_STOCKPILE_MIN = 32, WOOD_FUEL_SCORE = 0.5, COAL_FUEL_SCORE = 0.8
- **의존**: 027

### 044. 물 근처 활동 보너스
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 근처에 수원이 있으면 낚시/농업 점수 보너스. 강/호수/바다 감지
- **상수**: WATER_DETECT_RADIUS = 16.0, WATER_ACTIVITY_BONUS = 0.15
- **의존**: 007

### 045. 높은 고도 활동 보너스
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: Y > 100이면 탐색/건축 보너스. Y < 30이면 채굴 보너스. 현재 고도에 맞는 활동 추천
- **상수**: HIGH_ALTITUDE_Y = 100.0, LOW_ALTITUDE_Y = 30.0, ALTITUDE_BONUS = 0.1
- **의존**: 007

### 046. 바이옴 기반 활동 보너스
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 현재 바이옴에 따라 활동 점수 조정. 평원→농업, 산악→채굴, 숲→벌목, 사막→탐색
- **상수**: BIOME_BONUS = 0.15
- **의존**: 007

### 047. 루틴 페이스 조절
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 연속 활동 시간이 길면 피로도 증가. 피로도 높으면 활동 속도 감소 + 휴식 삽입. 자연스러운 페이스 유지
- **상수**: FATIGUE_THRESHOLD_TICKS = 6000, FATIGUE_REST_DURATION = 200, FATIGUE_SPEED_PENALTY = 0.2
- **의존**: 007

### 048. 플레이어 부재 시 루틴
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 플레이어 로그아웃 또는 먼 거리(128블록+) 시 안전 루틴 전환. 기지 주변 순찰, 농장 관리, 위험 회피만
- **상수**: PLAYER_ABSENT_DISTANCE = 128.0, SAFE_PATROL_RADIUS = 32.0
- **의존**: 007, 020

### 049. 다차원 루틴 (네더/엔드)
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 네더/엔드에서는 시간대 루틴 비활성. 대신 생존 우선 루틴으로 전환. 자원 수집 후 빠른 귀환
- **상수**: NETHER_SURVIVAL_PRIORITY = 0.95, END_SURVIVAL_PRIORITY = 0.98, NETHER_MAX_STAY_TICKS = 12000
- **의존**: 001

### 050. 루틴 사운드 트리거
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 루틴 전환 시 적절한 사운드 이벤트 발행. 아침 기상→경쾌한 소리, 밤 취침→조용한 소리. SoundEvent 연동
- **상수**: SOUND_VOLUME = 0.5, SOUND_PITCH_MORNING = 1.2, SOUND_PITCH_NIGHT = 0.8
- **의존**: 001, 030

### 051. 루틴 자율 레벨 연동
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 자율 레벨 0-1이면 루틴 비활성(명령만 수행). 레벨 2면 제안만. 레벨 3-4면 자동 실행. CompanionBehaviorSettings 연동
- **상수**: ROUTINE_MIN_AUTONOMY_LEVEL = 2, AUTO_EXECUTE_MIN_LEVEL = 3
- **의존**: 007

### 052. 루틴 성격 연동
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: PersonalityType에 따라 루틴 선호 조정. EXPLORER→탐색 보너스, BUILDER→건축 보너스, WARRIOR→전투 보너스, GATHERER→수집 보너스
- **상수**: PERSONALITY_BONUS = 0.2
- **의존**: 007

### 053. 아침 인사 status code
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 플레이어가 근처에 있고 DAWN 전환 시 인사 status code 발행. 관계 레벨별 다른 코드. responses.json에서 표현 선택
- **상수**: GREETING_RANGE = 16.0, GREETING_COOLDOWN_TICKS = 24000
- **의존**: 001, 002

### 054. 저녁 보고 status code
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: DUSK 전환 시 오늘 활동 요약 status code 발행. 핵심 성과(채굴량/수확량/발견) 포함. 플레이어 근처일 때만
- **상수**: REPORT_RANGE = 16.0
- **의존**: 002, 038

### 055. 밤 잡담 status code
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: NIGHT 중 할 일 없을 때 확률적으로 잡담 status code 발행. 기억/발견/감정 기반. 10분에 1회 이하
- **상수**: CHAT_CHANCE_PER_TICK = 0.00008, CHAT_COOLDOWN_TICKS = 12000
- **의존**: 015

### 056. 루틴 이벤트 버스 연동
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 루틴 시작/종료/전환/중단 이벤트를 이벤트 버스에 발행. 다른 시스템(감정/학습/기억)이 구독 가능
- **상수**: EVENT_KEY_PREFIX = "routine_event_"
- **의존**: 001

### 057. 루틴과 AutonomousActivityController 통합
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: getActivityScore() 메서드에 루틴 보너스 가산 경로 추가. DailyRoutinePlanner가 제공하는 시간대별 점수를 활동 후보 점수에 반영
- **상수**: ROUTINE_WEIGHT = 0.3
- **의존**: 018

### 058. 루틴 디버그 로깅
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 루틴 상태 변화를 LOGGER.debug()로 출력. 현재 시간대, 활성 루틴, 점수, 중단 사유 포함
- **상수**: DEBUG_LOG_INTERVAL = 200
- **의존**: 001

### 059. 루틴 리셋 메서드
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: resetRoutine() 메서드 구현. 학습 데이터/기록/통계 초기화. 플레이어 명령 또는 죽음 후 복활 시 호출
- **상수**: 없음
- **의존**: 024

### 060. 루틴 시스템 틱 배선
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: CompanionBrain.tickServer()에서 호출되는 tick() 메서드에 전체 루틴 파이프라인 연결. 시간대 확인→루틴 선택→실행→기록 순서
- **상수**: ROUTINE_TICK_INTERVAL = 20
- **의존**: 001-059 전체

---

## B. 장기 목표 엔진 (061-120)

### 061. LongTermGoalEngine 클래스 골격
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: LongTermGoalEngine 내부 로직 구현. Goal 데이터 클래스(id, type, progress, subGoals, createdDay, targetDay). 목표 리스트 관리
- **상수**: MAX_ACTIVE_GOALS = 5, GOAL_CHECK_INTERVAL = 400
- **의존**: 없음

### 062. 자동 목표 설정 — 장비 목표
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 현재 장비 티어 분석. 다음 티어 풀셋 목표 자동 생성. 돌→철→다이아→네더라이트 순서
- **상수**: TIER_UPGRADE_PRIORITY = 0.8, FULL_SET_PIECES = 4
- **의존**: 061

### 063. 자동 목표 설정 — 주거 목표
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 대피소 상태 분석. 없으면 "집 짓기", 있으면 "집 확장/개선". 방 수, 가구, 조명 기준
- **상수**: HOUSE_GOAL_PRIORITY = 0.7, MIN_ROOM_SIZE = 16, MIN_LIGHT_LEVEL = 8
- **의존**: 061

### 064. 자동 목표 설정 — 네더 준비
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 철 장비 이상 + 흑요석 10개 이상 + 식량 충분 시 "네더 진입 준비" 목표 생성. 포탈 제작 하위 목표 포함
- **상수**: NETHER_PREP_PRIORITY = 0.6, OBSIDIAN_NEEDED = 10, NETHER_FOOD_MIN = 32
- **의존**: 061

### 065. 자동 목표 설정 — 에메랄드 저축
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 근처 마을 존재 시 에메랄드 저축 목표. 목표 수량 동적 설정(현재 보유량 * 2, 최소 16)
- **상수**: EMERALD_GOAL_PRIORITY = 0.4, MIN_EMERALD_TARGET = 16, TARGET_MULTIPLIER = 2.0
- **의존**: 061

### 066. 자동 목표 설정 — 농장 확장
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 현재 농장 크기 분석. 작물 종류 다양화 + 면적 확장 목표 자동 생성. 동물 농장 포함
- **상수**: FARM_GOAL_PRIORITY = 0.5, MIN_CROP_TYPES = 3, FARM_EXPANSION_RATIO = 1.5
- **의존**: 061

### 067. 목표 진행 추적 — 일일 체크
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 매일(24000틱) 모든 활성 목표의 진행도 갱신. 인벤토리/월드 상태 기반 자동 측정. 진행률 0.0~1.0
- **상수**: PROGRESS_CHECK_INTERVAL = 24000, PROGRESS_STALE_DAYS = 5
- **의존**: 061

### 068. 목표 진행 추적 — 중간 보고
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 목표 진행률이 25%/50%/75% 도달 시 milestone status code 발행. 플레이어에게 진행 상황 알림
- **상수**: MILESTONE_25 = 0.25, MILESTONE_50 = 0.5, MILESTONE_75 = 0.75
- **의존**: 067

### 069. 하위 목표 분해 — 다이아 풀셋
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalDecomposer.java
- **작업**: "다이아 풀셋" 목표를 하위 목표로 분해. 철 곡괭이 제작→다이아 채굴(24개)→갑옷 제작(24)→검 제작(2)→곡괭이 제작(3)
- **상수**: DIAMOND_ARMOR_COST = 24, DIAMOND_SWORD_COST = 2, DIAMOND_PICKAXE_COST = 3
- **의존**: 061

### 070. 하위 목표 분해 — 집 건축
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalDecomposer.java
- **작업**: "집 짓기" 목표를 하위 목표로 분해. 위치 선정→기초→벽→지붕→문/창→조명→가구
- **상수**: BUILD_PHASE_COUNT = 7, BLOCKS_PER_PHASE_ESTIMATE = 64
- **의존**: 061

### 071. 하위 목표 분해 — 네더 준비
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalDecomposer.java
- **작업**: "네더 준비" 분해. 다이아 곡괭이 확보→흑요석 채굴(10개)→포탈 프레임 건설→부싯돌+철 제작→식량 비축→방어구 확인
- **상수**: OBSIDIAN_FOR_PORTAL = 10, FLINT_STEEL_IRON = 1, FLINT_STEEL_FLINT = 1
- **의존**: 061

### 072. 하위 목표 분해 — 에메랄드 저축
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalDecomposer.java
- **작업**: "에메랄드 저축" 분해. 거래 가능 작물 재배→수확→마을 방문→최적 거래 실행→에메랄드 안전 저장
- **상수**: TRADE_CROP_THRESHOLD = 64, VILLAGE_VISIT_INTERVAL_DAYS = 3
- **의존**: 061

### 073. 하위 목표 분해 — 농장 확장
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalDecomposer.java
- **작업**: "농장 확장" 분해. 새 밭 영역 선정→경작→관개→씨앗 확보→파종→울타리→동물 우리 추가
- **상수**: NEW_FIELD_SIZE = 9, FENCE_PER_FIELD = 40, WATER_SOURCES_PER_FIELD = 5
- **의존**: 061

### 074. 목표 달성 축하 시스템
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/GoalCompletionReporter.java
- **작업**: 목표 완료 시 celebration status code 발행. 파티클 이펙트(FIREWORK). 감정 EXCITED 전환. 달성 기록 영구 저장
- **상수**: CELEBRATION_PARTICLE_COUNT = 10, EXCITEMENT_DURATION_TICKS = 600
- **의존**: 067

### 075. 새 목표 제안 시스템
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 목표 달성 후 또는 목표 0개일 때 새 목표 제안. 현재 상태/보유 자원/발견 기록 기반 추천. status code로 제안
- **상수**: SUGGESTION_COOLDOWN_TICKS = 6000, MIN_GOALS_FOR_SUGGEST = 0, MAX_SUGGESTIONS = 3
- **의존**: 061, 074

### 076. 목표 NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 모든 목표 데이터를 NbtCompound로 직렬화. 활성/완료/포기 목표 모두 저장. 하위 목표 중첩 구조 보존
- **상수**: NBT_KEY_GOALS = "long_term_goals", NBT_KEY_COMPLETED = "completed_goals", MAX_COMPLETED_HISTORY = 20
- **의존**: 061

### 077. 목표 우선순위 재정렬
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 상황 변화에 따라 목표 우선순위 동적 재정렬. 위험 증가→생존 목표 상승, 자원 풍부→확장 목표 상승
- **상수**: REPRIORITIZE_INTERVAL = 2400, DANGER_PRIORITY_BOOST = 0.3, RESOURCE_PRIORITY_BOOST = 0.15
- **의존**: 061

### 078. 목표 포기 판단
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 5일 이상 진행 없는 목표 포기 검토. 자원 부족으로 불가능한 목표 자동 포기. 포기 status code 발행
- **상수**: STALE_DAYS_THRESHOLD = 5, ABANDON_PROGRESS_MIN = 0.1
- **의존**: 067

### 079. 목표와 일일 루틴 연동
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 활성 목표가 일일 루틴 점수에 영향. 채굴 목표 활성→낮 채굴 점수 +0.25. 건축 목표→건축 점수 +0.25
- **상수**: GOAL_ROUTINE_BONUS = 0.25
- **의존**: 061, 057

### 080. 목표 진행 시각화 데이터
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 각 목표의 진행률, 남은 하위 목표, 예상 완료일을 구조화된 데이터로 제공. GUI/채팅 표시용
- **상수**: PROGRESS_BAR_SEGMENTS = 10
- **의존**: 067

### 081. 자동 목표 — 엔더 준비
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 네더 방문 완료 + 블레이즈 로드 보유 시 "엔더 드래곤 준비" 목표. 엔더 아이 제작→요새 탐색→포탈 활성화
- **상수**: ENDER_PREP_PRIORITY = 0.5, BLAZE_ROD_MIN = 7, ENDER_PEARL_MIN = 12
- **의존**: 061

### 082. 자동 목표 — 비콘 제작
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 위더 스켈레톤 해골 3개 이상 보유 시 "비콘 제작" 목표. 위더 처치→네더 별→비콘 제작→피라미드 건설
- **상수**: BEACON_GOAL_PRIORITY = 0.3, WITHER_SKULL_NEEDED = 3
- **의존**: 061

### 083. 자동 목표 — 마을 발전
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 마을 근처 거주 시 "마을 발전" 목표. 주민 보호→거래소 건설→골렘 소환→작물 공급
- **상수**: VILLAGE_GOAL_PRIORITY = 0.4, MIN_VILLAGER_COUNT = 3
- **의존**: 061

### 084. 자동 목표 — 자급자족
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 자급자족 목표 자동 생성. 식량 자동 생산+무기 자동 제작+포션 자동 양조 체계 구축
- **상수**: SELF_SUFFICIENT_PRIORITY = 0.55, FOOD_AUTO_THRESHOLD = 64, WEAPON_AUTO_THRESHOLD = 2
- **의존**: 061

### 085. 목표 충돌 해소
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 동시 활성 목표 간 자원 충돌 감지. 같은 자원(다이아몬드) 필요 목표 간 우선순위 결정. 자원 분배 계획
- **상수**: CONFLICT_CHECK_INTERVAL = 1200, RESOURCE_SPLIT_RATIO = 0.6
- **의존**: 077

### 086. 목표 시너지 감지
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 목표 간 시너지 감지(농장 확장+에메랄드 저축→작물 거래). 시너지 있는 목표 동시 추진 시 효율 보너스
- **상수**: SYNERGY_BONUS = 0.15
- **의존**: 077

### 087. 목표 진행 예측
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 과거 진행 속도 기반 목표 완료 예상일 계산. 하루 평균 진행률 * 남은 진행률 = 예상 남은 일수
- **상수**: PREDICTION_MIN_DAYS = 2, PREDICTION_SMOOTHING = 0.3
- **의존**: 067

### 088. 목표 달성 보상 연동
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/GoalCompletionReporter.java
- **작업**: 목표 달성 시 관계 포인트 증가, 감정 보너스, 학습 마일스톤 기록. 큰 목표일수록 큰 보상
- **상수**: MINOR_GOAL_TRUST_BONUS = 0.02, MAJOR_GOAL_TRUST_BONUS = 0.05, EPIC_GOAL_TRUST_BONUS = 0.1
- **의존**: 074

### 089. 플레이어 요청 목표
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 플레이어가 명시적으로 목표 설정 시 최고 우선순위로 등록. 자동 분해 후 추적 시작. 완료 시 특별 보고
- **상수**: PLAYER_GOAL_PRIORITY = 1.0
- **의존**: 061

### 090. 목표 난이도 평가
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 각 목표의 난이도 자동 평가. 필요 자원량, 위험도, 예상 시간 기반. EASY/MEDIUM/HARD/EPIC 등급
- **상수**: EASY_THRESHOLD = 0.3, MEDIUM_THRESHOLD = 0.6, HARD_THRESHOLD = 0.85
- **의존**: 061

### 091. 목표 카테고리 분류
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 목표를 카테고리별 분류(EQUIPMENT, BUILDING, EXPLORATION, ECONOMY, COMBAT, FARMING). 카테고리별 최대 2개 제한
- **상수**: MAX_GOALS_PER_CATEGORY = 2
- **의존**: 061

### 092. 목표 히스토리 검색
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 완료/포기된 목표 히스토리 검색. 카테고리별/기간별 필터. 달성률 통계 계산
- **상수**: HISTORY_MAX_SIZE = 50
- **의존**: 076

### 093. 목표 의존성 그래프
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalDecomposer.java
- **작업**: 하위 목표 간 의존성 그래프 구축. 선행 조건 미충족 하위 목표 블록. 병렬 가능한 하위 목표 식별
- **상수**: MAX_DEPENDENCY_DEPTH = 5
- **의존**: 069-073

### 094. 목표 자원 추적기
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/ResourcePlanner.java
- **작업**: 각 목표별 필요 자원 목록 관리. 현재 보유량 대비 부족량 계산. 자원 확보 우선순위 결정
- **상수**: RESOURCE_CHECK_INTERVAL = 600
- **의존**: 061

### 095. 하위 목표 자동 완료 감지
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 인벤토리/월드 변화 시 하위 목표 자동 완료 감지. 예: 다이아몬드 24개 보유 시 "다이아 채굴" 하위 목표 자동 완료
- **상수**: AUTO_COMPLETE_CHECK_INTERVAL = 200
- **의존**: 069

### 096. 목표 실패 분석
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 포기된 목표의 실패 원인 분석. 자원 부족/위험/시간 초과 분류. 향후 목표 설정에 반영
- **상수**: FAILURE_ANALYSIS_DEPTH = 3
- **의존**: 078

### 097. 목표 기반 아이템 보관
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 활성 목표에 필요한 아이템을 판매/버리기 방지. 인벤 정리 시 목표 자원 보호 플래그
- **상수**: GOAL_ITEM_PROTECT_FLAG = true
- **의존**: 094

### 098. 목표 진행 알림 빈도 조절
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 빠르게 진행 중인 목표는 자주 보고, 정체 중인 목표는 드물게. 동적 알림 간격
- **상수**: FAST_PROGRESS_INTERVAL = 2400, SLOW_PROGRESS_INTERVAL = 12000, FAST_THRESHOLD = 0.05
- **의존**: 067

### 099. 목표와 감정 연동
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 목표 근접 달성 시 EXCITED 감정, 정체 시 FRUSTRATED, 포기 시 SAD. EmotionController에 이벤트 전달
- **상수**: NEAR_COMPLETE_THRESHOLD = 0.9, STAGNANT_THRESHOLD = 0.02
- **의존**: 067, 078

### 100. 목표 엔진 틱 배선
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: tick() 메서드에 전체 목표 엔진 파이프라인 연결. 진행 체크→완료 감지→제안→직렬화 순서. 스태거 틱 적용(10틱 간격)
- **상수**: GOAL_TICK_STAGGER = 10
- **의존**: 061-099 전체

### 101. 다이아 풀셋 진행 측정기
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 다이아 장비 각 부위(헬멧/흉갑/레깅스/부츠/검/곡괭이) 보유 여부 실시간 체크. 진행률 = 보유 수/6
- **상수**: DIAMOND_SET_TOTAL = 6
- **의존**: 062

### 102. 집 확장 진행 측정기
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 집 영역 블록 수, 방 수, 가구 수, 조명 수 기반 진행률. 각 항목 가중 평균
- **상수**: ROOM_WEIGHT = 0.3, FURNITURE_WEIGHT = 0.2, LIGHTING_WEIGHT = 0.2, SIZE_WEIGHT = 0.3
- **의존**: 063

### 103. 네더 준비 진행 측정기
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 흑요석 보유량/10, 부싯돌+철 존재, 다이아 곡괭이 존재, 식량 32개 이상 — 4개 체크 항목의 완료 비율
- **상수**: NETHER_CHECK_ITEMS = 4
- **의존**: 064

### 104. 에메랄드 저축 진행 측정기
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 현재 에메랄드 보유량 / 목표 수량 = 진행률. 상자 내 에메랄드도 포함 검색
- **상수**: CHEST_SCAN_RADIUS = 16.0
- **의존**: 065

### 105. 농장 확장 진행 측정기
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 경작지 블록 수, 작물 종류 수, 동물 수 기반 진행률. 목표 대비 현재 비율
- **상수**: TARGET_FARMLAND = 162, TARGET_CROP_TYPES = 4, TARGET_ANIMALS = 10
- **의존**: 066

### 106. 목표 간 자원 공유 계획
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/ResourcePlanner.java
- **작업**: 여러 목표가 같은 자원 필요 시 총 필요량 계산. 우선순위 순으로 자원 배분. 부족 시 채집 태스크 생성
- **상수**: RESOURCE_SHARE_OVERHEAD = 1.1
- **의존**: 094

### 107. 목표 완료 후 연쇄 목표
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 특정 목표 완료 시 후속 목표 자동 생성. 철 풀셋 완료→다이아 풀셋 제안. 집 완료→마을 발전 제안
- **상수**: CHAIN_SUGGEST_DELAY_TICKS = 1200
- **의존**: 074, 075

### 108. 목표 템플릿 시스템
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 미리 정의된 목표 템플릿 맵. 템플릿에서 목표 인스턴스 생성. 커스텀 파라미터(수량/위치) 지원
- **상수**: MAX_TEMPLATES = 20
- **의존**: 061

### 109. 목표 진행 스냅샷
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 매일 목표 진행 스냅샷 저장. 7일간 추이 데이터. 그래프 형태 데이터 제공
- **상수**: SNAPSHOT_INTERVAL_DAYS = 1, SNAPSHOT_HISTORY = 7
- **의존**: 067

### 110. 하위 목표 동적 추가
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalDecomposer.java
- **작업**: 진행 중 예상치 못한 하위 목표 발견 시 동적 추가. 예: 채굴 중 용암 호수→용암 우회 하위 목표
- **상수**: MAX_DYNAMIC_SUBGOALS = 5
- **의존**: 093

### 111. 목표 비용 추정
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/ResourcePlanner.java
- **작업**: 각 목표의 총 비용(아이템/시간/위험) 추정. 비용 대비 가치 판단으로 목표 추천 순위 결정
- **상수**: TIME_COST_WEIGHT = 0.3, RESOURCE_COST_WEIGHT = 0.4, RISK_COST_WEIGHT = 0.3
- **의존**: 094

### 112. 목표 성취감 누적
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/GoalCompletionReporter.java
- **작업**: 완료 목표 수에 따라 성취감 레벨 상승. 레벨에 따라 더 어려운 목표 자동 제안. 성취 뱃지 기록
- **상수**: ACHIEVEMENTS_PER_LEVEL = 3, MAX_ACHIEVEMENT_LEVEL = 10
- **의존**: 074

### 113. 목표 관련 대화 데이터
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 현재 목표 정보를 대화 시스템에 제공. status code + 진행률 + 다음 단계 정보. ContextResolver 연동
- **상수**: GOAL_CONTEXT_KEY = "active_goals"
- **의존**: 061, 080

### 114. 목표 알림 필터
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 목표 관련 알림이 너무 잦지 않도록 필터. 같은 목표 알림 최소 1200틱 간격. 중요도 기반 필터링
- **상수**: NOTIFICATION_COOLDOWN = 1200, IMPORTANCE_THRESHOLD = 0.3
- **의존**: 098

### 115. 목표 기반 탐색 방향
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 활성 목표에 필요한 자원이 특정 바이옴/구조물에 있으면 탐색 방향 제안. 예: 다이아 목표→깊은 동굴 방향
- **상수**: EXPLORATION_DIRECTION_WEIGHT = 0.4
- **의존**: 094

### 116. 목표 포기 확인
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 포기 전 한 번 더 시도 판단. 자원이 80% 이상 모였으면 포기 대신 집중. 50% 미만이면 포기 수락
- **상수**: ABANDON_RECONSIDER_THRESHOLD = 0.8, ABANDON_ACCEPT_THRESHOLD = 0.5
- **의존**: 078

### 117. 목표 경쟁 시스템
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 플레이어와 동일 목표 추진 시 협력 모드. 누가 먼저 달성하는지 비교. 동료가 늦으면 분발 status code
- **상수**: COMPETITION_CHECK_INTERVAL = 2400
- **의존**: 067

### 118. 목표 통계 요약
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 전체 목표 통계 요약 메서드. 총 달성 수, 평균 달성 기간, 카테고리별 분포, 현재 활성 목표 수
- **상수**: 없음
- **의존**: 092

### 119. 목표 엔진 이벤트 버스
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 목표 생성/진행/완료/포기 이벤트를 이벤트 버스에 발행. 루틴/학습/감정 시스템이 구독
- **상수**: EVENT_KEY_PREFIX = "goal_event_"
- **의존**: 061

### 120. 목표 엔진 리셋
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: resetGoals() 메서드. 모든 활성/완료 목표 초기화. 죽음 시 활성 목표만 리셋(완료 히스토리 유지)
- **상수**: KEEP_HISTORY_ON_DEATH = true
- **의존**: 076

---

## C. 호기심/발견 시스템 (121-170)

### 121. CuriosityEngine 클래스 골격
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: CuriosityEngine 핵심 로직을 CuriosityDriver에 구현. 호기심 레벨(0~10), 발견 기록 리스트, 스캔 주기 관리
- **상수**: MAX_CURIOSITY_LEVEL = 10, SCAN_INTERVAL_TICKS = 100, INITIAL_CURIOSITY = 3
- **의존**: 없음

### 122. 새 바이옴 감지
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 현재 바이옴과 이전 기록 비교. 처음 방문 바이옴이면 발견 이벤트 발행. BiomeEntryDetector 연동
- **상수**: BIOME_CHECK_INTERVAL = 200
- **의존**: 121

### 123. 바이옴 발견 흥분 반응
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 새 바이옴 발견 시 EXCITED 감정 전환. 발견 status code 발행. 바이옴 이름+특징 정보 포함
- **상수**: BIOME_DISCOVERY_EXCITEMENT = 0.8, EXCITEMENT_DURATION = 400
- **의존**: 122

### 124. 구조물 감지 — 마을
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: StructureDetector 연동하여 마을 감지. 처음 발견 시 접근 관심 점수 증가. 거리/방향 기록
- **상수**: VILLAGE_INTEREST_SCORE = 0.9, VILLAGE_DETECT_RANGE = 96.0
- **의존**: 121

### 125. 구조물 감지 — 사원/피라미드
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 정글 사원, 사막 피라미드 감지. 보물 기대감 status code. 함정 주의 플래그 설정
- **상수**: TEMPLE_INTEREST_SCORE = 0.95, TRAP_WARNING_FLAG = true
- **의존**: 121

### 126. 구조물 감지 — 요새
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 요새(Stronghold) 구조 감지. 최고 등급 발견. 엔더 포탈 방 탐색 관심 최대. 장기 목표에 반영
- **상수**: STRONGHOLD_INTEREST_SCORE = 1.0
- **의존**: 121

### 127. 구조물 감지 — 전초기지
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 약탈자 전초기지 감지. 위험+보상 균형 판단. 장비 충분하면 접근 관심, 부족하면 회피
- **상수**: OUTPOST_INTEREST_IF_GEARED = 0.7, OUTPOST_AVOID_IF_WEAK = 0.9
- **의존**: 121

### 128. 구조물 감지 — 폐광
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 폐광 입구 감지(레일, 거미줄, 울타리). 채굴 관심 증가. 보물 상자 기대 status code
- **상수**: MINESHAFT_INTEREST = 0.75, COBWEB_DETECT_RADIUS = 8.0
- **의존**: 121

### 129. 구조물 감지 — 해양 기념비
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 해양 기념비(프리즈마린 블록) 감지. 수중 탐사 장비 필요 알림. 가디언 경고
- **상수**: MONUMENT_INTEREST = 0.8, WATER_GEAR_REQUIRED = true
- **의존**: 121

### 130. 희귀 몹 발견 — 엔더맨
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 오버월드 엔더맨 첫 발견 시 호기심 이벤트. 눈 마주침 위험 경고. 엔더 펄 수집 기회 알림
- **상수**: ENDERMAN_INTEREST = 0.7, ENDERMAN_WARNING_PRIORITY = 0.8
- **의존**: 121

### 131. 희귀 몹 발견 — 위더 스켈레톤
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 위더 스켈레톤 감지 시 두개골 드롭 기회 알림. 전투 준비 상태 확인. 비콘 목표 연동
- **상수**: WITHER_SKEL_INTEREST = 0.85
- **의존**: 121

### 132. 희귀 몹 발견 — 무시룸 소
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 무시룸 소 발견 시 특별 발견 이벤트. 무한 버섯 스튜 기회 알림
- **상수**: MOOSHROOM_INTEREST = 0.65
- **의존**: 121

### 133. 희귀 몹 발견 — 팬더/오셀롯/앵무새
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 희귀 중립 몹 첫 발견 이벤트. 바이옴 특화 발견 보너스. 길들이기 가능 알림
- **상수**: RARE_PASSIVE_INTEREST = 0.6, TAME_OPPORTUNITY_FLAG = true
- **의존**: 121

### 134. 새 광물 발견 — 다이아몬드
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 다이아몬드 광석 첫 발견 시 최고 흥분 이벤트. 위치 영구 기억. 장기 목표 진행 반영
- **상수**: DIAMOND_INTEREST = 1.0, DIAMOND_MEMORY_PRIORITY = 0.95
- **의존**: 121

### 135. 새 광물 발견 — 에메랄드
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 에메랄드 광석 발견 이벤트. 산악 바이옴 특화 발견. 거래 목표 연동
- **상수**: EMERALD_INTEREST = 0.9
- **의존**: 121

### 136. 새 광물 발견 — 고대 파편
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 고대 파편(Ancient Debris) 발견 이벤트. 네더에서만. 네더라이트 장비 목표 연동. Y좌표 기록
- **상수**: DEBRIS_INTEREST = 1.0, DEBRIS_OPTIMAL_Y = 15.0
- **의존**: 121

### 137. 발견 기록 누적 시스템
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 모든 발견을 타임스탬프+위치+유형으로 기록. 중복 제거. 총 발견 수 추적. NBT 직렬화
- **상수**: MAX_DISCOVERY_RECORDS = 200, DUPLICATE_RANGE = 16.0
- **의존**: 121

### 138. 발견 횟수 기반 호기심 레벨
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 발견 횟수가 증가할수록 호기심 레벨 상승. 레벨 업 시 탐색 점수 보너스 증가. 레벨당 필요 발견 수 증가
- **상수**: DISCOVERIES_PER_LEVEL = 5, LEVEL_SCALING = 1.5
- **의존**: 137

### 139. 호기심이 탐색 점수에 미치는 영향
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: AutonomousActivityController의 탐색 활동 점수에 호기심 레벨 * 보너스 가산. 높은 호기심→더 많은 자율 탐색
- **상수**: CURIOSITY_EXPLORE_BONUS_PER_LEVEL = 0.03
- **의존**: 138

### 140. 구조물 접근 탐사 태스크
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 구조물 발견 시 접근+조사 태스크 생성. 자율 레벨 3+ 시 자동 실행. 내부 탐색+아이템 수집+위험 보고
- **상수**: APPROACH_TASK_PRIORITY = 0.7, INVESTIGATE_RANGE = 8.0
- **의존**: 124-129

### 141. 발견 보고 포맷
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 발견 이벤트를 구조화된 보고 포맷으로 변환. 유형+거리+방향+위험도+관심도 포함. status code 기반
- **상수**: REPORT_KEY_PREFIX = "discovery_"
- **의존**: 137

### 142. 탐색 반경 확장
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 호기심 레벨에 따라 스캔 반경 증가. 레벨 0=32블록, 레벨 10=96블록. 성능 고려 상한선
- **상수**: BASE_SCAN_RADIUS = 32.0, RADIUS_PER_LEVEL = 6.4, MAX_SCAN_RADIUS = 96.0
- **의존**: 138

### 143. 미탐색 방향 감지
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 4방향(동서남북) 중 가장 적게 탐색된 방향 식별. 탐색 활동 시 해당 방향 우선 제안
- **상수**: DIRECTION_SECTORS = 4, UNEXPLORED_WEIGHT = 0.4
- **의존**: 137

### 144. 야간 발견 제한
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: NIGHT 시간대에는 호기심 탐색 비활성. 안전 구역 내 관찰만 허용. 위험 감지만 유지
- **상수**: NIGHT_CURIOSITY_PENALTY = 0.9
- **의존**: 121

### 145. 발견 희소성 점수
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 발견 유형별 희소성 점수. 다이아몬드>에메랄드>요새>마을 순서. 희소성 높을수록 흥분도 증가
- **상수**: RARITY_DIAMOND = 1.0, RARITY_EMERALD = 0.9, RARITY_STRONGHOLD = 0.95, RARITY_VILLAGE = 0.5
- **의존**: 137

### 146. 발견 카테고리 분류
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 발견을 카테고리로 분류(BIOME, STRUCTURE, MOB, ORE, ANOMALY). 카테고리별 통계 제공
- **상수**: CATEGORY_COUNT = 5
- **의존**: 137

### 147. 이상 현상 감지
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 비정상적 블록 배치(자연적이지 않은 패턴), 비정상 몹 밀집, 특이 지형 감지. 이상 발견 이벤트 발행
- **상수**: ANOMALY_BLOCK_PATTERN_MIN = 10, MOB_CLUSTER_THRESHOLD = 5
- **의존**: 121

### 148. 발견 지도 업데이트
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 발견 위치를 내부 맵 데이터에 기록. 발견 유형별 마커. 가장 가까운/최근 발견 조회 지원
- **상수**: MAP_GRID_SIZE = 16, MAP_MAX_MARKERS = 100
- **의존**: 137

### 149. 발견 공유 status code
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 주요 발견 시 플레이어에게 공유 status code 발행. 관계 레벨에 따라 공유 열정도 차등
- **상수**: SHARE_MIN_TRUST = 0.3, HIGH_TRUST_ENTHUSIASM_BONUS = 0.2
- **의존**: 141

### 150. 발견 후 행동 체인
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 발견 유형에 따른 후속 행동 체인 생성. 광물 발견→채굴, 마을 발견→거래, 구조물 발견→탐사
- **상수**: ACTION_CHAIN_MAX_LENGTH = 3
- **의존**: 140

### 151. 호기심 감소 메커니즘
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 오랫동안 새로운 발견 없으면 호기심 서서히 감소. 최소 레벨 1 유지. 새 발견 시 즉시 회복
- **상수**: CURIOSITY_DECAY_INTERVAL = 24000, DECAY_AMOUNT = 0.5, MIN_CURIOSITY = 1.0
- **의존**: 138

### 152. 위험 구조물 경고
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 구조물 접근 시 알려진 위험(함정/가디언/약탈자) 경고 status code. 장비 충분성 체크 후 접근 여부 판단
- **상수**: DANGER_WARNING_DISTANCE = 32.0
- **의존**: 125, 127, 129

### 153. 바이옴 도감 시스템
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 방문한 바이옴 도감 관리. 총 바이옴 수 대비 발견 비율. 도감 완성도 추적
- **상수**: TOTAL_OVERWORLD_BIOMES = 50, TOTAL_NETHER_BIOMES = 5, TOTAL_END_BIOMES = 5
- **의존**: 122

### 154. 구조물 도감 시스템
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 발견한 구조물 유형 도감. 완성도 추적. 미발견 구조물 유형에 대한 탐색 보너스
- **상수**: TOTAL_STRUCTURE_TYPES = 15
- **의존**: 124-129

### 155. 몹 도감 시스템
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 조우한 몹 종류 도감. 적대/중립/우호 분류. 각 몹별 첫 조우/격퇴/도주 기록
- **상수**: TOTAL_MOB_TYPES = 70
- **의존**: 130-133

### 156. 광물 도감 시스템
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 발견한 광물 종류 도감. Y좌표별 분포 데이터. 최적 채굴 높이 추천
- **상수**: TOTAL_ORE_TYPES = 10
- **의존**: 134-136

### 157. 도감 완성 보상
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 도감 50%/75%/100% 달성 시 보상 이벤트. 호기심 레벨 보너스, 관계 포인트 증가
- **상수**: HALF_COMPLETE_BONUS = 1.0, THREE_QUARTER_BONUS = 2.0, FULL_COMPLETE_BONUS = 5.0
- **의존**: 153-156

### 158. 탐색 효율 추적
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 탐색 중 발견 빈도(발견 수/이동 블록) 추적. 효율 높은 방향/바이옴 우선 탐색
- **상수**: EFFICIENCY_WINDOW_BLOCKS = 500, MIN_EFFICIENCY = 0.001
- **의존**: 137

### 159. 발견 NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 발견 기록, 호기심 레벨, 도감 데이터를 NbtCompound로 직렬화. 로드 시 완전 복원
- **상수**: NBT_KEY_CURIOSITY = "curiosity_data", NBT_KEY_DISCOVERIES = "discoveries"
- **의존**: 137, 153-156

### 160. 호기심 성격 연동
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: PersonalityType.EXPLORER는 호기심 초기값 높고 감소 느림. WARRIOR는 전투 관련 발견 보너스
- **상수**: EXPLORER_CURIOSITY_BONUS = 3.0, WARRIOR_COMBAT_DISCOVERY_BONUS = 0.3
- **의존**: 121

### 161. 발견 기반 탐색 태스크 제안
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 도감 빈 항목 기반 탐색 태스크 자동 제안. "아직 정글을 안 가봤어" → 정글 방향 탐색 태스크
- **상수**: SUGGEST_INTERVAL = 12000, SUGGEST_MAX = 2
- **의존**: 153-156

### 162. 위험 발견 자동 회피
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 위험한 발견(용암 호수, 몹 스포너, 워든 영역) 감지 시 자동 회피 경로 제안. 경험 학습 연동
- **상수**: DANGER_AVOIDANCE_RADIUS = 16.0
- **의존**: 147

### 163. 발견 트리거 이벤트 버스
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 모든 발견 이벤트를 이벤트 버스에 발행. 학습/감정/목표/루틴 시스템이 구독 가능
- **상수**: EVENT_KEY_PREFIX = "curiosity_event_"
- **의존**: 121

### 164. 재방문 관심 감소
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 이미 발견한 장소 재방문 시 관심도 감소. 3회 이상 방문 시 관심도 0. 새로운 것 발견 시 리셋
- **상수**: REVISIT_INTEREST_DECAY = 0.5, MAX_REVISITS_BEFORE_ZERO = 3
- **의존**: 137

### 165. 발견 요약 보고서
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 최근 7일간 발견 요약 생성. 카테고리별 발견 수, 가장 큰 발견, 호기심 레벨 변화. status code
- **상수**: SUMMARY_INTERVAL_DAYS = 7
- **의존**: 137, 146

### 166. 호기심 엔진 AutonomousActivityController 연동
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 호기심 레벨과 미발견 항목 수를 탐색 활동 점수에 반영. getCuriosityBonus() 메서드 추가
- **상수**: CURIOSITY_WEIGHT = 0.2
- **의존**: 139

### 167. 호기심 엔진 LongTermGoalManager 연동
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 주요 발견(요새/고대 파편) 시 관련 장기 목표 자동 생성. 발견→목표 매핑 테이블
- **상수**: DISCOVERY_TO_GOAL_DELAY = 200
- **의존**: 126, 136

### 168. 호기심 엔진 ContextResolver 연동
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java
- **작업**: 발견 관련 대화에서 최근 발견 정보를 컨텍스트에 제공. "뭐 발견했어?"에 대한 응답 데이터
- **상수**: CONTEXT_KEY_RECENT_DISCOVERIES = "recent_discoveries"
- **의존**: 137

### 169. 호기심 엔진 디버그 로깅
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 발견 이벤트, 호기심 레벨 변화, 스캔 결과를 LOGGER.debug()로 출력
- **상수**: DEBUG_LOG_INTERVAL = 400
- **의존**: 121

### 170. 호기심 엔진 틱 배선
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: tick() 메서드에 전체 호기심 파이프라인 연결. 스캔→감지→판단→기록→보고 순서. 스태거 틱 적용
- **상수**: CURIOSITY_TICK_STAGGER = 5
- **의존**: 121-169 전체

---

## D. 경험 학습 강화 (171-230)

### 171. ExperienceLearningEngine 클래스 골격
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: ExperienceLearningEngine 핵심 로직을 LearningEngine에 구현. 경험 기록(이벤트 유형, 결과, 학습 강도), 전략 가중치 맵
- **상수**: MAX_EXPERIENCE_RECORDS = 500, LEARNING_RATE = 0.1, DEFAULT_STRATEGY_WEIGHT = 0.5
- **의존**: 없음

### 172. 죽음 경험 기록
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 동료 사망 시 사망 원인(몹/용암/추락/굶주림) 기록. 위치, 장비 상태, 직전 행동 포함
- **상수**: DEATH_LEARNING_WEIGHT = 1.0, DEATH_MEMORY_PERMANENT = true
- **의존**: 171

### 173. 크리퍼 사망 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 크리퍼 폭발로 사망 시 "크리퍼 안전 거리" 학습. 이후 크리퍼 감지 시 6블록 이상 거리 유지. 전투 전략에 거리 반영
- **상수**: CREEPER_SAFE_DISTANCE = 6.0, CREEPER_AVOIDANCE_WEIGHT = 0.95
- **의존**: 172

### 174. 용암 사망 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 용암 사망 시 "용암 안전 거리" 학습. 채굴 시 아래 블록 확인 빈도 증가. 용암 근처 이동 속도 감소
- **상수**: LAVA_SAFE_DISTANCE = 3.0, LAVA_LOOK_DOWN_INTERVAL = 5, LAVA_SPEED_REDUCTION = 0.5
- **의존**: 172

### 175. 추락 사망 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 추락사 시 "절벽 경계" 학습. 높이 3블록 이상 절벽 가장자리 2블록 전에 멈춤. 다리 건설 우선
- **상수**: CLIFF_EDGE_MARGIN = 2.0, FALL_DANGER_HEIGHT = 3.0, BRIDGE_PRIORITY_BOOST = 0.3
- **의존**: 172

### 176. 굶주림 사망 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 굶주림 사망 시 식량 비축 우선순위 영구 증가. 식량 4개 이하 시 최우선 식량 확보
- **상수**: HUNGER_FOOD_EMERGENCY = 4, FOOD_PRIORITY_PERMANENT_BOOST = 0.2
- **의존**: 172

### 177. 전투 성공 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 전투 승리 시 사용한 전략 가중치 증가. 무기/방어구/전술 조합 기록. 유사 몹 재조우 시 성공 전략 우선 사용
- **상수**: SUCCESS_WEIGHT_BOOST = 0.15, STRATEGY_MEMORY_SIZE = 50
- **의존**: 171

### 178. 전투 실패 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 전투 패배 시 사용한 전략 가중치 감소. 대안 전략 검색. 같은 몹 재조우 시 이전과 다른 전략 시도
- **상수**: FAILURE_WEIGHT_PENALTY = 0.2, ALTERNATIVE_SEARCH_DEPTH = 3
- **의존**: 171

### 179. 채굴 성공 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: Y좌표별 광물 발견 빈도 기록. 성공률 높은 Y좌표에 채굴 점수 보너스. 바이옴별 광물 분포 학습
- **상수**: Y_BUCKET_SIZE = 4.0, SUCCESS_RATE_HISTORY = 100
- **의존**: 171

### 180. 채굴 실패 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 채굴 중 위험(용암/몹/추락) 발생 위치 기록. 해당 지역 재방문 시 경계 강화. 대안 경로 탐색
- **상수**: DANGER_ZONE_RADIUS = 8.0, DANGER_MEMORY_DURATION_DAYS = 7
- **의존**: 171

### 181. 건축 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 건축 완료 후 품질 점수 기록. 높은 점수 패턴(블록 조합/구조) 선호도 증가. 낮은 점수 패턴 회피
- **상수**: BUILD_QUALITY_THRESHOLD = 0.7, PATTERN_LEARN_RATE = 0.1
- **의존**: 171

### 182. 농업 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 작물별 수확량 기록. 고수확 작물/위치/시기 조합 학습. 파종 시 학습된 최적 조건 적용
- **상수**: HARVEST_HISTORY_SIZE = 50, OPTIMAL_YIELD_THRESHOLD = 0.8
- **의존**: 171

### 183. 거래 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 거래 이익률 기록. 고이익 거래 패턴(직업/아이템/시기) 학습. 거래 시 학습된 최적 거래 우선 추천
- **상수**: TRADE_PROFIT_HISTORY = 50, PROFITABLE_THRESHOLD = 0.2
- **의존**: 171

### 184. 탐색 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 탐색 방향별 발견 빈도 학습. 생산적 방향 우선 탐색. 위험 지역 경험 기반 회피 경로 학습
- **상수**: DIRECTION_BUCKET_COUNT = 8, EXPLORE_HISTORY_SIZE = 30
- **의존**: 171

### 185. 학습 결과 → AutonomousActivityController 반영
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 학습 엔진의 전략 가중치를 활동 점수에 직접 반영. 성공 전략 활동 점수 +보너스, 실패 전략 활동 점수 -페널티
- **상수**: LEARNING_SCORE_WEIGHT = 0.25
- **의존**: 171

### 186. 학습 데이터 NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 모든 경험 기록, 전략 가중치, 사망 기록을 NbtCompound로 직렬화. 월드 저장 시 영구 보존
- **상수**: NBT_KEY_LEARNING = "experience_learning", NBT_KEY_DEATHS = "death_records"
- **의존**: 171

### 187. 학습 진행 보고
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 학습 마일스톤 달성 시 status code 발행. "크리퍼 대응 마스터", "채굴 전문가" 등 단계별 보고
- **상수**: MILESTONE_THRESHOLDS = [10, 25, 50, 100]
- **의존**: 171

### 188. 학습 속도 조절
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 초기에는 빠르게 학습(learning rate 높음), 경험 축적 후 안정화(learning rate 감소). 점진적 감소 곡선
- **상수**: INITIAL_LEARNING_RATE = 0.2, MIN_LEARNING_RATE = 0.02, DECAY_PER_100_EXPERIENCES = 0.02
- **의존**: 171

### 189. 망각 메커니즘
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 오래된 일반 경험 서서히 약화(사망 경험 제외). 30일 이상 된 경험 가중치 50% 감소. 사망 경험은 영구
- **상수**: FORGET_THRESHOLD_DAYS = 30, FORGET_DECAY = 0.5, DEATH_EXEMPT = true
- **의존**: 171

### 190. 상황 인식 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 경험을 상황 컨텍스트(바이옴/시간대/장비/체력)와 함께 저장. 유사 상황 재현 시 관련 학습 자동 활성화
- **상수**: CONTEXT_MATCH_THRESHOLD = 0.6, CONTEXT_DIMENSIONS = 4
- **의존**: 171

### 191. 위험 지도 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 위험 경험 위치를 내부 위험 지도에 기록. 해당 지역 접근 시 경계 수준 자동 상승. 반경 16블록 영향
- **상수**: DANGER_MAP_GRID = 16, DANGER_MAP_MAX_ENTRIES = 100, DANGER_INFLUENCE_RADIUS = 16.0
- **의존**: 172

### 192. 안전 경로 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 사고 없이 통과한 경로를 안전 경로로 기록. 이동 시 안전 경로 우선 선택. 새 경로는 조심스럽게
- **상수**: SAFE_PATH_HISTORY = 30, SAFE_PATH_PREFERENCE = 0.3
- **의존**: 191

### 193. 몹별 전투 전략 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 각 몹 유형별 최적 전략(거리/무기/타이밍) 학습. 성공률 기반 전략 순위. 엔티티 타입별 전략 맵
- **상수**: MOB_STRATEGY_MAP_SIZE = 30, MIN_ENCOUNTERS_FOR_STRATEGY = 3
- **의존**: 177, 178

### 194. 도구 효율 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 도구별 작업 효율(채굴 속도/내구도 소모) 기록. 최적 도구-작업 매핑 학습. 도구 선택 시 적용
- **상수**: TOOL_EFFICIENCY_HISTORY = 50
- **의존**: 171

### 195. 식량 효율 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 음식별 포만감/획득 난이도 비율 학습. 효율 좋은 음식 우선 확보. 조리 vs 생식 비교
- **상수**: FOOD_EFFICIENCY_HISTORY = 30, COOKED_FOOD_PREFERENCE = 0.3
- **의존**: 171

### 196. 거래 타이밍 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 거래 성공/실패 시간대 기록. 주민 재고 리셋 타이밍 학습. 최적 거래 시간대 추천
- **상수**: TRADE_TIMING_HISTORY = 20
- **의존**: 183

### 197. 건축 블록 선호 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 건축 시 플레이어가 자주 사용하는 블록 관찰. 자율 건축 시 학습된 선호 블록 우선 사용
- **상수**: BLOCK_PREFERENCE_HISTORY = 50, PREFERENCE_WEIGHT = 0.4
- **의존**: 181

### 198. 비상 대응 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 비상 상황(다수 몹/폭발/보스) 대응 결과 학습. 성공한 대응(도주/전투/대피) 패턴 강화
- **상수**: EMERGENCY_HISTORY = 20, EMERGENCY_LEARN_RATE = 0.25
- **의존**: 177, 178

### 199. 학습 자신감 시스템
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 각 영역별 학습 자신감 계산. 경험 수 + 성공률 기반. 자신감 높으면 자율 행동 적극적, 낮으면 신중
- **상수**: CONFIDENCE_MIN_EXPERIENCES = 5, HIGH_CONFIDENCE_THRESHOLD = 0.7, LOW_CONFIDENCE_THRESHOLD = 0.3
- **의존**: 171

### 200. 학습과 감정 연동
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 학습 마일스톤 달성 시 PROUD 감정. 반복 실패 시 FRUSTRATED 감정. 새 전략 발견 시 EXCITED
- **상수**: MILESTONE_PRIDE_DURATION = 400, FAILURE_FRUSTRATION_THRESHOLD = 3
- **의존**: 187

### 201. 환경 위험 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 천둥 시 번개 피해, 비 시 드라운드 출현, 눈 시 동결 피해 학습. 날씨별 행동 수정 적용
- **상수**: WEATHER_LEARNING_RATE = 0.15
- **의존**: 171

### 202. 시간대별 위험 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 시간대별 위험 빈도 기록. 밤 위험 높으면 귀환 시간 앞당김. 새벽 위험 낮으면 아침 루틴 빨리 시작
- **상수**: TIME_BUCKET_COUNT = 6, TIME_RISK_HISTORY = 30
- **의존**: 171

### 203. 지형별 이동 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 지형(산/숲/사막/동굴) 이동 속도 기록. 느린 지형 우회 경로 학습. 빠른 지형 선호 경로 기록
- **상수**: TERRAIN_SPEED_HISTORY = 30
- **의존**: 171

### 204. 아이템 가치 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 아이템 사용 빈도, 거래 가치, 생존 기여도 기반 아이템 가치 학습. 인벤 정리 시 저가치 아이템 우선 버림
- **상수**: ITEM_VALUE_HISTORY = 100, MIN_VALUE_TO_KEEP = 0.2
- **의존**: 171

### 205. 플레이어 선호 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 플레이어가 자주 요청하는 명령 패턴 학습. 선호 활동 자동 제안. 비선호 활동 회피
- **상수**: COMMAND_PATTERN_HISTORY = 50, PREFERENCE_THRESHOLD = 0.3
- **의존**: 171

### 206. 학습 전이 (Transfer Learning)
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 유사 몹 간 전투 전략 전이(좀비→허스크, 스켈레톤→스트레이). 유사 작물 간 농업 지식 전이
- **상수**: TRANSFER_SIMILARITY_THRESHOLD = 0.7, TRANSFER_RATE = 0.5
- **의존**: 193

### 207. 학습 리셋 (선택적)
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 특정 영역 학습만 리셋 가능. 전체 리셋도 가능. 리셋 시 사망 경험은 유지 옵션
- **상수**: KEEP_DEATH_ON_RESET = true
- **의존**: 186

### 208. 학습 데이터 통계
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 영역별 경험 수, 성공률, 자신감 레벨, 최근 학습 추이 통계. 대시보드 데이터 제공
- **상수**: STATS_UPDATE_INTERVAL = 2400
- **의존**: 199

### 209. 학습 이벤트 버스
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 학습 이벤트(새 경험/마일스톤/전략 변경) 발행. 다른 시스템 구독 가능
- **상수**: EVENT_KEY_PREFIX = "learning_event_"
- **의존**: 171

### 210. 학습 엔진 틱 배선
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: tick() 메서드에 학습 파이프라인 연결. 경험 수집→가중치 갱신→망각 처리→통계 갱신 순서
- **상수**: LEARNING_TICK_INTERVAL = 40
- **의존**: 171-209 전체

### 211. SafetyLearningTracker 강화
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/SafetyLearningTracker.java
- **작업**: 위험 유형별 회피 전략 학습 강화. 스켈레톤→방패 사용 학습, 마녀→포션 회피 학습, 가디언→수면 회피
- **상수**: SAFETY_STRATEGY_MAP_SIZE = 20
- **의존**: 171

### 212. EnvironmentalLearningTracker 강화
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/EnvironmentalLearningTracker.java
- **작업**: 바이옴별 최적 행동 학습. 사막→물 확보 우선, 정글→이동 조심, 눈 바이옴→보온 장비 학습
- **상수**: BIOME_BEHAVIOR_MAP_SIZE = 15
- **의존**: 171

### 213. LearningBasedDecider 강화
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningBasedDecider.java
- **작업**: 학습 데이터 기반 의사 결정 엔진. 여러 선택지 중 학습된 최적 선택 추천. 확신도 기반 결정/보류
- **상수**: DECISION_CONFIDENCE_MIN = 0.4, FALLBACK_TO_DEFAULT = true
- **의존**: 199

### 214. LearningMemoryBridge 강화
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningMemoryBridge.java
- **작업**: MemorySystem과 학습 엔진 간 양방향 연결. 기억에서 관련 경험 검색. 경험을 장기 기억으로 승격
- **상수**: MEMORY_SEARCH_LIMIT = 10, PROMOTION_THRESHOLD = 0.8
- **의존**: 171

### 215. 학습 기반 루틴 최적화
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 학습 데이터를 AutoDailyRoutine에 피드백. 성공적 루틴 패턴 강화. 비효율적 루틴 자동 조정
- **상수**: ROUTINE_FEEDBACK_INTERVAL = 24000
- **의존**: 171, 022

### 216. 전투 거리 최적화 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 몹별 최적 전투 거리 학습. 근접 vs 원거리 vs 도주 결정 학습. 피해 최소화 거리 탐색
- **상수**: DISTANCE_BUCKET_SIZE = 2.0, OPTIMAL_DISTANCE_HISTORY = 30
- **의존**: 193

### 217. 회복 전략 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 피해 후 최적 회복 방법 학습. 음식/포션/자연회복 중 상황별 최적 선택. 회복 속도 기록
- **상수**: RECOVERY_HISTORY = 20, POTION_PREFERENCE_THRESHOLD = 0.6
- **의존**: 171

### 218. 자원 수집 효율 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 자원별 수집 효율(개수/시간) 학습. 효율 높은 수집 방법/장소 우선. 비효율 방법 회피
- **상수**: COLLECTION_EFFICIENCY_HISTORY = 50
- **의존**: 171

### 219. 사교 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 플레이어 반응 학습. 칭찬 시 해당 행동 강화, 꾸짖음 시 해당 행동 약화. 플레이어 기분 패턴 학습
- **상수**: SOCIAL_LEARNING_RATE = 0.15, PRAISE_BOOST = 0.2, SCOLD_PENALTY = 0.25
- **의존**: 171

### 220. 협동 전투 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 플레이어와 함께 전투 시 역할 분담 학습. 플레이어 근접→동료 원거리, 플레이어 원거리→동료 근접 패턴
- **상수**: COOP_ROLE_HISTORY = 20, ROLE_ADAPTATION_RATE = 0.2
- **의존**: 177

### 221. 야간 위험 학습 특화
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 밤에 발생한 위험 패턴 집중 학습. 몹 종류별 야간 출현 빈도, 위험 지역, 안전 귀환 경로
- **상수**: NIGHT_DANGER_WEIGHT = 1.5
- **의존**: 202

### 222. 날씨별 행동 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 비/눈/천둥 시 최적 행동 학습. 비 올 때 성공적 활동 기록. 천둥 시 안전 행동 강화
- **상수**: WEATHER_BEHAVIOR_HISTORY = 20
- **의존**: 201

### 223. 인벤토리 관리 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 인벤토리 정리 패턴 학습. 자주 사용하는 아이템 퀵슬롯 배치. 불필요 아이템 판단 기준 학습
- **상수**: INVENTORY_PATTERN_HISTORY = 30
- **의존**: 204

### 224. 네더 생존 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 네더 특화 생존 경험 학습. 가스트 대응, 피글린 금 관계, 용암 바다 횡단 전략
- **상수**: NETHER_EXPERIENCE_WEIGHT = 1.3
- **의존**: 171

### 225. 엔드 생존 학습
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 엔드 특화 생존 경험 학습. 엔더맨 회피, 엔드 시티 탐사, 셜커 대응
- **상수**: END_EXPERIENCE_WEIGHT = 1.3
- **의존**: 171

### 226. 학습 ContextResolver 연동
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java
- **작업**: 학습 데이터를 대화 컨텍스트에 제공. "뭐 배웠어?" 응답용 데이터. 최근 학습/마일스톤 정보
- **상수**: CONTEXT_KEY_LEARNING = "learning_status"
- **의존**: 208

### 227. 학습 루틴 연동 배선
- **파일**: src/main/java/dev/aicompanion/mod/task/auto/AutoDailyRoutine.java
- **작업**: 학습 엔진의 시간대별 위험 데이터를 루틴 시간대 전환에 반영. 위험 학습→귀환 시간 조정
- **상수**: RISK_RETURN_ADJUSTMENT_TICKS = 500
- **의존**: 202, 012

### 228. 학습 목표 연동 배선
- **파일**: src/main/java/dev/aicompanion/mod/task/longterm/LongTermGoalManager.java
- **작업**: 학습 자신감이 목표 난이도 평가에 반영. 자신감 높은 영역의 목표 난이도 하향, 낮은 영역 상향
- **상수**: CONFIDENCE_DIFFICULTY_WEIGHT = 0.2
- **의존**: 199, 090

### 229. 학습 호기심 연동 배선
- **파일**: src/main/java/dev/aicompanion/mod/observation/curiosity/CuriosityDriver.java
- **작업**: 경험 학습 결과가 호기심 방향에 영향. 좋은 경험 있는 방향 탐색 보너스, 나쁜 경험 방향 회피
- **상수**: EXPERIENCE_CURIOSITY_WEIGHT = 0.15
- **의존**: 184, 143

### 230. 학습 시스템 전체 통합 테스트 포인트
- **파일**: src/main/java/dev/aicompanion/mod/task/learning/LearningEngine.java
- **작업**: 전체 학습 파이프라인 통합 검증 메서드. 각 서브시스템 연결 상태 확인. 자가 진단 + 수리
- **상수**: HEALTH_CHECK_INTERVAL = 6000
- **의존**: 171-229 전체

---

## E. 자율 행동 고도화 (231-270)

### 231. AutonomousActivityController 후보 확장 — 낚시
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 낚시 활동 후보 추가. 낚싯대 보유 + 수원 근처 시 활성. 식량 부족 시 점수 증가
- **상수**: FISHING_BASE_SCORE = 0.35, FISHING_FOOD_NEED_BONUS = 0.3
- **의존**: 없음

### 232. 후보 확장 — 동물 돌봄
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 동물 돌봄 활동 후보. 울타리 안 동물 존재 시 활성. 먹이주기/교배/건강 확인 포함
- **상수**: ANIMAL_CARE_BASE_SCORE = 0.3, ANIMAL_BREED_BONUS = 0.2
- **의존**: 없음

### 233. 후보 확장 — 상자 정리
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 상자 정리 활동 후보. 인벤 가득 차거나 상자 무질서(같은 아이템 분산) 시 활성
- **상수**: CHEST_ORG_BASE_SCORE = 0.25, INVENTORY_FULL_BONUS = 0.35
- **의존**: 없음

### 234. 후보 확장 — 길 만들기
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 자주 이동하는 경로에 길(잔디 경로 블록/조약돌) 만들기. 이동 빈도 기반 점수
- **상수**: PATH_BASE_SCORE = 0.2, PATH_FREQUENCY_BONUS = 0.15
- **의존**: 없음

### 235. 후보 확장 — 울타리 수리
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 농장/동물 우리 울타리 파손 감지 시 수리 활동 후보. 파손 블록 수 비례 점수
- **상수**: FENCE_REPAIR_BASE_SCORE = 0.4, FENCE_REPAIR_PER_BLOCK = 0.05
- **의존**: 없음

### 236. 후보 확장 — 꽃/정원 가꾸기
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 기지 근처 꽃 심기/정원 조성 활동. 기지 미적 점수 기반. 관계 레벨 높을수록 활성
- **상수**: GARDEN_BASE_SCORE = 0.15, TRUST_GARDEN_BONUS = 0.1
- **의존**: 없음

### 237. 후보 확장 — 순찰
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 기지 주변 순찰 활동. 야간/플레이어 부재 시 점수 증가. 적대 몹 감지+처리
- **상수**: PATROL_BASE_SCORE = 0.3, NIGHT_PATROL_BONUS = 0.25, PATROL_RADIUS = 32.0
- **의존**: 없음

### 238. 후보 확장 — 수리/대장간
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 장비 수리/강화 활동. 내구도 낮은 장비 보유 시 활성. 모루/숫돌 근처 시 보너스
- **상수**: REPAIR_BASE_SCORE = 0.35, LOW_DURABILITY_BONUS = 0.3
- **의존**: 없음

### 239. 후보 확장 — 양조
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 포션 양조 활동. 양조기+재료 보유 시 활성. 전투 예정/위험 지역 접근 시 점수 증가
- **상수**: BREWING_BASE_SCORE = 0.25, COMBAT_PREP_BONUS = 0.3
- **의존**: 없음

### 240. 후보 확장 — 식량 조리
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 생고기/감자 등 조리 활동. 화로+연료+조리 가능 아이템 보유 시 활성
- **상수**: COOKING_BASE_SCORE = 0.4, RAW_FOOD_BONUS = 0.25
- **의존**: 없음

### 241. 행동 체인 — 나무→판자→상자→정리
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 연속 행동 체인 시스템 구현. 나무 벌채→판자 제작→상자 제작→인벤 정리 자동 연결
- **상수**: CHAIN_SCORE_BONUS = 0.15, MAX_CHAIN_LENGTH = 4
- **의존**: 233

### 242. 행동 체인 — 채굴→제련→장비제작
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 철 광석 채굴→화로 제련→철 도구/갑옷 제작 체인. 광석 8개 이상 시 제련 트리거
- **상수**: SMELT_TRIGGER_COUNT = 8
- **의존**: 241

### 243. 행동 체인 — 수확→조리→저장
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 작물 수확→조리(감자/고기)→상자 저장 체인. 조리 가능 작물 구분
- **상수**: COOK_CHAIN_PRIORITY = 0.6
- **의존**: 241

### 244. 행동 체인 — 탐색→마킹→보고
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 새 지역 탐색→중요 위치 마킹(기억 저장)→플레이어에게 보고 체인
- **상수**: MARK_CHAIN_PRIORITY = 0.5
- **의존**: 241

### 245. 행동 전환 자연스러움
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 행동 간 전환 시 갑작스러운 방향 전환 방지. 현재 행동 마무리→준비→다음 행동 시작. 전환 딜레이
- **상수**: TRANSITION_DELAY_TICKS = 40, SMOOTH_TRANSITION_WEIGHT = 0.1
- **의존**: 241

### 246. 행동 중단 판단 강화
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 현재 행동 효율 실시간 모니터링. 효율 임계값 미달 시 행동 변경 검토. 최소 실행 시간 보장
- **상수**: MIN_ACTIVITY_TICKS = 200, EFFICIENCY_THRESHOLD = 0.2
- **의존**: 245

### 247. 행동 히스토리
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 최근 행동 이력 기록. 같은 행동 반복 방지(다양성 보너스). 효율적 행동 시퀀스 학습
- **상수**: HISTORY_SIZE = 20, DIVERSITY_BONUS = 0.1, REPETITION_PENALTY = 0.15
- **의존**: 245

### 248. 플레이어 없을 때 자율 루틴
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 플레이어 로그아웃/멀리 갈 때 안전 자율 루틴. 기지 경비+농장 관리+상자 정리만. 전투/탐험 금지
- **상수**: PLAYER_ABSENT_SAFE_ACTIVITIES = ["patrol", "farm", "organize"], ABSENT_CHECK_INTERVAL = 100
- **의존**: 237

### 249. 자율 레벨별 행동 범위
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 레벨 0=명령만, 1=위험회피, 2=제안, 3=안전활동자율, 4=모든활동자율. 레벨별 허용 행동 필터
- **상수**: LEVEL_0_ACTIONS = 0, LEVEL_1_ACTIONS = 2, LEVEL_2_ACTIONS = 5, LEVEL_3_ACTIONS = 10, LEVEL_4_ACTIONS = 15
- **의존**: 없음

### 250. 행동 점수 디버그
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 모든 후보 행동의 점수와 선택 이유를 LOGGER.debug()로 출력. 선택/탈락 행동 명확히 표시
- **상수**: SCORE_DEBUG_INTERVAL = 200
- **의존**: 231-249

### 251. 행동 실행 모니터
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 실행 중인 자율 행동의 진행률/효율 실시간 모니터링. 정상/비정상 판단. 정지 감지
- **상수**: MONITOR_INTERVAL = 60, STALL_THRESHOLD_TICKS = 300
- **의존**: 246

### 252. 자율 행동 NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 현재 행동 상태, 히스토리, 점수 캐시를 NbtCompound로 직렬화
- **상수**: NBT_KEY_AUTONOMOUS = "autonomous_state"
- **의존**: 247

### 253. 자율 행동 성격 보정
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: PersonalityType별 행동 점수 보정. EXPLORER→탐색+0.2, BUILDER→건축+0.2, WARRIOR→전투+0.2, GATHERER→수집+0.2
- **상수**: PERSONALITY_SCORE_BONUS = 0.2
- **의존**: 249

### 254. 자율 행동 감정 보정
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 감정 상태별 행동 점수 보정. HAPPY→적극적 행동+0.1, AFRAID→안전 행동+0.2, BORED→새로운 행동+0.15
- **상수**: HAPPY_ACTIVE_BONUS = 0.1, AFRAID_SAFE_BONUS = 0.2, BORED_NOVEL_BONUS = 0.15
- **의존**: 249

### 255. 자율 행동 관계 보정
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 관계 레벨에 따라 행동 범위 확장. 낮은 관계→보수적, 높은 관계→적극적+장난. trust 0.8+→장난 행동 해금
- **상수**: TRUST_ADVENTUROUS_THRESHOLD = 0.6, TRUST_PLAYFUL_THRESHOLD = 0.8
- **의존**: 249

### 256. 자율 행동 날씨 보정
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 비→실내 활동 보너스, 맑음→실외 활동 보너스. 천둥→긴급 귀환
- **상수**: RAIN_INDOOR_BONUS = 0.2, CLEAR_OUTDOOR_BONUS = 0.1
- **의존**: 249

### 257. 긴급 행동 우선순위
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 긴급 상황(적대 몹 접근/체력 위급/배고픔) 시 모든 자율 행동 중단, 긴급 행동 즉시 실행
- **상수**: EMERGENCY_OVERRIDE_SCORE = 10.0
- **의존**: 246

### 258. 아이들 상태 행동
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 모든 행동 점수가 임계값 미달 시 아이들 행동. 플레이어 따라다니기, 주변 관찰, 앉기
- **상수**: IDLE_THRESHOLD = 0.15, IDLE_FOLLOW_WEIGHT = 0.5, IDLE_OBSERVE_WEIGHT = 0.3, IDLE_SIT_WEIGHT = 0.2
- **의존**: 249

### 259. 행동 결과 피드백 루프
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 행동 완료 후 결과 평가. 성공→점수 유지/증가, 실패→점수 감소. 학습 엔진에 경험 전달
- **상수**: SUCCESS_FEEDBACK = 0.05, FAILURE_FEEDBACK = 0.1
- **의존**: 185

### 260. 행동 목표 정렬
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 장기 목표와 정렬된 행동에 보너스. 채굴 목표 활성→채굴 행동 +0.2. 목표 없는 행동은 보너스 없음
- **상수**: GOAL_ALIGNMENT_BONUS = 0.2
- **의존**: 079

### 261. 행동 비용 계산
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 각 행동의 예상 비용(시간/자원/위험) 계산. 비용 대비 가치가 높은 행동 우선
- **상수**: COST_WEIGHT = 0.3, VALUE_WEIGHT = 0.7
- **의존**: 249

### 262. 협력 행동 감지
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 플레이어가 특정 활동 중일 때 보조 행동 자동 선택. 플레이어 채굴→동료 횃불 설치/자재 운반
- **상수**: COOP_DETECT_RANGE = 16.0, COOP_SCORE_BONUS = 0.35
- **의존**: 249

### 263. 행동 예약 시스템
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 다음에 할 행동 미리 예약. 현재 행동 완료 시 즉시 전환. 예약 취소 가능
- **상수**: MAX_RESERVED_ACTIONS = 3
- **의존**: 245

### 264. 행동 통계
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 행동별 실행 횟수/성공률/평균 소요 시간 통계. 대시보드 데이터 제공
- **상수**: STATS_HISTORY_DAYS = 7
- **의존**: 247

### 265. 자율 행동 이벤트 버스
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 행동 시작/완료/전환/중단 이벤트 발행. 감정/학습/루틴 시스템 구독
- **상수**: EVENT_KEY_PREFIX = "autonomous_event_"
- **의존**: 249

### 266. 후보 확장 — 나무 심기
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 벌목 후 묘목 심기 활동. 지속 가능한 자원 관리. 묘목 보유 시 활성
- **상수**: REPLANT_BASE_SCORE = 0.2, REPLANT_AFTER_CHOP_BONUS = 0.3
- **의존**: 231

### 267. 후보 확장 — 횃불 설치
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 어두운 지역에 횃불 설치 활동. 몹 스폰 방지. 기지 주변 밝기 유지
- **상수**: TORCH_BASE_SCORE = 0.3, DARK_AREA_BONUS = 0.2
- **의존**: 231

### 268. 후보 확장 — 지도 업데이트
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: 지도 아이템 보유 시 미탐색 영역 지도 채우기 활동. 호기심 레벨과 연동
- **상수**: MAP_BASE_SCORE = 0.2, CURIOSITY_MAP_BONUS = 0.1
- **의존**: 231

### 269. 자율 행동 ContextResolver 연동
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java
- **작업**: 현재 자율 행동 상태를 대화 컨텍스트에 제공. "지금 뭐 해?" 응답용 데이터
- **상수**: CONTEXT_KEY_ACTIVITY = "current_activity"
- **의존**: 251

### 270. 자율 행동 시스템 틱 배선
- **파일**: src/main/java/dev/aicompanion/mod/ai/AutonomousActivityController.java
- **작업**: tick() 메서드에 전체 자율 행동 파이프라인 연결. 후보 평가→점수 계산→선택→실행→모니터→피드백
- **상수**: AUTONOMOUS_TICK_INTERVAL = 20
- **의존**: 231-269 전체

---

## F. 관찰 보고 고도화 (271-300)

### 271. 관찰 보고 포맷터 골격
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: ObservationReportFormatter 로직 구현. 관찰 데이터를 구조화된 보고 데이터로 변환하는 파이프라인
- **상수**: REPORT_QUEUE_MAX = 20, REPORT_INTERVAL_TICKS = 100
- **의존**: 없음

### 272. 위험 수준별 보고 긴급도
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 위험 수준 0.0~1.0을 3단계 긴급도로 매핑. LOW(0.0~0.3)=일반 보고, MEDIUM(0.3~0.7)=주의 보고, HIGH(0.7~1.0)=긴급 보고
- **상수**: LOW_THRESHOLD = 0.3, MEDIUM_THRESHOLD = 0.7, URGENT_REPORT_INTERVAL = 20, NORMAL_REPORT_INTERVAL = 200
- **의존**: 271

### 273. 긴급 보고 즉시 전달
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: HIGH 긴급도 보고는 큐 우회하여 즉시 전달. 크리퍼 접근, 용암 발견, 보스 감지 등
- **상수**: IMMEDIATE_REPORT_THRESHOLD = 0.85
- **의존**: 272

### 274. 발견 보고 맥락화
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 발견 보고에 맥락 정보 추가. "다이아몬드 발견" + 거리 + 방향 + 현재 장비 + 채굴 가능 여부
- **상수**: CONTEXT_ENRICHMENT_FIELDS = 5
- **의존**: 271

### 275. 관찰 히스토리 트렌드 분석
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 최근 관찰 기록 분석하여 트렌드 감지. "최근 적대 몹 증가", "광물 발견 빈도 감소" 등 패턴 보고
- **상수**: TREND_WINDOW_TICKS = 12000, TREND_THRESHOLD = 0.2, MIN_SAMPLES_FOR_TREND = 5
- **의존**: 271

### 276. 보고 중복 제거
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 같은 내용의 보고 반복 방지. 유사 보고 병합. 쿨다운 기반 중복 필터
- **상수**: DUPLICATE_COOLDOWN_TICKS = 600, SIMILARITY_THRESHOLD = 0.8
- **의존**: 271

### 277. 보고 우선순위 큐
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 보고를 우선순위별로 정렬. 높은 우선순위 먼저 전달. 낮은 우선순위는 대기/병합
- **상수**: QUEUE_PROCESS_PER_TICK = 2
- **의존**: 272

### 278. 환경 변화 보고
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 날씨 변화, 시간대 전환, 바이옴 변경 시 환경 보고 생성. 변화 전후 비교 포함
- **상수**: WEATHER_REPORT_PRIORITY = 0.5, TIME_REPORT_PRIORITY = 0.3
- **의존**: 271

### 279. 자원 상태 보고
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 주기적 자원 상태 보고. 식량/도구/재료 재고 수준. 부족 경고 포함
- **상수**: RESOURCE_REPORT_INTERVAL = 6000, LOW_RESOURCE_WARNING = 0.2
- **의존**: 271

### 280. 몹 활동 보고
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 주변 몹 활동 요약 보고. 적대 몹 수/유형/거리, 우호 몹 상태, 특이 몹 알림
- **상수**: MOB_REPORT_INTERVAL = 2400, MOB_SCAN_RADIUS = 32.0
- **의존**: 271

### 281. 건축 상태 보고
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 건축 중인 프로젝트 진행 상태 보고. 완성도, 필요 자재, 예상 완료 시간
- **상수**: BUILD_REPORT_INTERVAL = 4800
- **의존**: 271

### 282. 농장 상태 보고
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 농장 작물 성장 상태, 수확 예정, 관개 상태, 보안 상태 보고
- **상수**: FARM_REPORT_INTERVAL = 4800
- **의존**: 271

### 283. 거래 기회 보고
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 근처 주민 거래 기회 보고. 유리한 거래, 새로운 오퍼, 가격 변동 알림
- **상수**: TRADE_REPORT_INTERVAL = 6000
- **의존**: 271

### 284. 탐색 진행 보고
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 탐색 활동 진행 보고. 탐색 범위, 발견 수, 미탐색 방향, 흥미로운 지점
- **상수**: EXPLORE_REPORT_INTERVAL = 4800
- **의존**: 271

### 285. 전투 결과 보고
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 전투 종료 후 결과 보고. 처치 몹, 받은 피해, 사용한 자원, 획득 전리품
- **상수**: COMBAT_REPORT_DELAY = 40
- **의존**: 271

### 286. 보고 감정 톤 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 보고 status code에 현재 감정 상태 태그 추가. 같은 보고라도 감정에 따라 다른 톤으로 표현
- **상수**: EMOTION_TAG_KEY = "emotion_tone"
- **의존**: 271

### 287. 보고 관계 톤 적용
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 보고에 관계 레벨 태그 추가. 높은 관계→편한 톤, 낮은 관계→공식 톤. responses.json 변형 키 연동
- **상수**: RELATIONSHIP_TAG_KEY = "relationship_tone"
- **의존**: 271

### 288. 일일 관찰 요약
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 하루 동안의 관찰 데이터를 일일 요약으로 압축. 핵심 발견/변화/트렌드 3~5개 항목
- **상수**: DAILY_SUMMARY_TICK = 23500, SUMMARY_MAX_ITEMS = 5
- **의존**: 275

### 289. 보고 빈도 자동 조절
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 보고 빈도를 상황에 따라 동적 조절. 위험 상황→빈도 증가, 평화 시→빈도 감소. 플레이어 반응 기반 조절
- **상수**: FREQUENCY_ADJUSTMENT_RATE = 0.1, MIN_FREQUENCY = 600, MAX_FREQUENCY = 60
- **의존**: 272

### 290. 보고 채널 분류
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 보고를 채널별 분류(DANGER, DISCOVERY, STATUS, RESOURCE, SOCIAL). 채널별 독립 큐와 빈도
- **상수**: CHANNEL_COUNT = 5
- **의존**: 277

### 291. 관찰 보고 NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 보고 히스토리, 트렌드 데이터, 빈도 설정을 NbtCompound로 직렬화
- **상수**: NBT_KEY_REPORTS = "observation_reports", HISTORY_MAX = 50
- **의존**: 271

### 292. 보고 ContextResolver 연동
- **파일**: src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java
- **작업**: 최근 보고 데이터를 대화 컨텍스트에 제공. "주변 어때?" 응답용 데이터
- **상수**: CONTEXT_KEY_REPORTS = "recent_observations"
- **의존**: 271

### 293. 보고 학습 연동
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 관찰 데이터를 학습 엔진에 피드. 위험 관찰→위험 학습, 자원 관찰→자원 학습
- **상수**: OBSERVATION_LEARNING_WEIGHT = 0.1
- **의존**: 171

### 294. 보고 목표 연동
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 관찰 결과가 목표 진행에 영향. 광물 관찰→채굴 목표 진행 반영, 마을 관찰→거래 목표 활성화
- **상수**: OBSERVATION_GOAL_WEIGHT = 0.15
- **의존**: 067

### 295. 보고 루틴 연동
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 관찰 결과가 루틴 점수에 영향. 몹 관찰 증가→귀환 점수 증가, 자원 관찰→채집 점수 증가
- **상수**: OBSERVATION_ROUTINE_WEIGHT = 0.1
- **의존**: 018

### 296. 보고 이벤트 버스
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 보고 생성/전달/병합 이벤트 발행. 다른 시스템 구독 가능
- **상수**: EVENT_KEY_PREFIX = "report_event_"
- **의존**: 271

### 297. 비교 보고 생성
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 이전 보고와 현재 상태 비교. 변화량/방향 포함. "어제보다 몹 30% 증가" 형태 데이터
- **상수**: COMPARISON_INTERVAL = 24000
- **의존**: 275

### 298. 보고 요약 압축
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 다수 보고를 핵심 요약으로 압축. 같은 카테고리 보고 병합. 숫자 데이터 평균/합산
- **상수**: COMPRESS_THRESHOLD = 5, COMPRESS_WINDOW_TICKS = 600
- **의존**: 276

### 299. 보고 디버그 로깅
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: 보고 생성/전달/필터/병합 과정을 LOGGER.debug()로 출력. 큐 상태 포함
- **상수**: DEBUG_LOG_INTERVAL = 400
- **의존**: 271

### 300. 보고 시스템 틱 배선
- **파일**: src/main/java/dev/aicompanion/mod/observation/reporting/ReportFrequencyController.java
- **작업**: tick() 메서드에 전체 보고 파이프라인 연결. 관찰 수집→긴급도 판단→큐 처리→전달→기록 순서
- **상수**: REPORT_TICK_INTERVAL = 10
- **의존**: 271-299 전체

---

## G. 추가 기능 (301-340)

### 301. [CompanionCommand 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/task/command/CompanionCommand.java
- **작업**: 새 클래스 생성. Brigadier 명령어 등록. /companion 루트 명령어. registerCommands(CommandDispatcher) 메서드. 소유자 권한 체크 기본 구조
- **상수**: COMMAND_ROOT = "companion"
- **의존**: 없음

### 302. [/companion tp 명령어]
- **파일**: src/main/java/dev/aicompanion/mod/task/command/CompanionCommand.java
- **작업**: /companion tp — 동료를 플레이어 위치로 텔레포트. companion.teleport(player.getX(), player.getY(), player.getZ()) 호출. 성공/실패 피드백 메시지
- **상수**: 없음
- **의존**: 301

### 303. [/companion heal 명령어]
- **파일**: src/main/java/dev/aicompanion/mod/task/command/CompanionCommand.java
- **작업**: /companion heal — 동료 체력을 최대치로 회복. companion.setHealth(companion.getMaxHealth()). 배고픔/상태이상도 초기화
- **상수**: 없음
- **의존**: 301

### 304. [/companion reset 명령어]
- **파일**: src/main/java/dev/aicompanion/mod/task/command/CompanionCommand.java
- **작업**: /companion reset — 동료 상태 초기화. 현재 태스크 취소, 감정 NEUTRAL, 행동 IDLE로 리셋. 메모리/통계는 유지
- **상수**: 없음
- **의존**: 301

### 305. [/companion stats 명령어]
- **파일**: src/main/java/dev/aicompanion/mod/task/command/CompanionCommand.java
- **작업**: /companion stats — CompanionStatistics 요약 출력. 킬 수, 채굴 수, 건축 수, 대화 수, 생존 시간 표시. 채팅에 포맷팅된 텍스트
- **상수**: 없음
- **의존**: 301, CODEX1 CompanionStatistics

### 306. [/companion style 명령어]
- **파일**: src/main/java/dev/aicompanion/mod/task/command/CompanionCommand.java
- **작업**: /companion style <PLAYFUL|FAITHFUL|QUIET|FREEBIRD|ADAPTIVE> — SocialStyle 변경. SuggestionProvider로 자동완성. 변경 성공 피드백
- **상수**: 없음
- **의존**: 301, relationship/SocialStyle

### 307. [/companion autonomy 명령어]
- **파일**: src/main/java/dev/aicompanion/mod/task/command/CompanionCommand.java
- **작업**: /companion autonomy <CLOSE_SUPPORT|BALANCED|INDEPENDENT> — 자율성 레벨 변경. 변경 시 행동 패턴 즉시 반영. 성공 피드백
- **상수**: 없음
- **의존**: 301

### 308. [소유자 권한 체크]
- **파일**: src/main/java/dev/aicompanion/mod/task/command/CompanionCommand.java
- **작업**: isOwner(ServerCommandSource source, CompanionEntity companion) — 명령어 실행자가 동료 소유자인지 확인. UUID 비교. 비소유자 거부 메시지
- **상수**: 없음
- **의존**: 301

### 309. [서버 관리자 오버라이드]
- **파일**: src/main/java/dev/aicompanion/mod/task/command/CompanionCommand.java
- **작업**: 서버 관리자(permission level 2+)는 모든 동료에 명령 가능. hasAdminOverride(ServerCommandSource) 체크. 소유자 체크에 OR 조건 추가
- **상수**: ADMIN_PERMISSION_LEVEL = 2
- **의존**: 308

### 310. [명령어 피드백 메시지]
- **파일**: src/main/java/dev/aicompanion/mod/task/command/CompanionCommand.java
- **작업**: 모든 명령어 성공/실패 시 피드백. Text.translatable() 사용. 컬러 포맷팅(성공=초록, 실패=빨강, 정보=노랑)
- **상수**: 없음
- **의존**: 302-309

### 311. [동료 선택 로직]
- **파일**: src/main/java/dev/aicompanion/mod/task/command/CompanionCommand.java
- **작업**: 명령 실행 시 대상 동료 결정. 소유자의 동료 자동 선택. 다수 동료 시 가장 가까운 선택. 선택적 이름 인자 지원
- **상수**: MAX_COMMAND_RANGE = 64.0
- **의존**: 301

### 312. [명령어 서버 등록 배선]
- **파일**: src/main/java/dev/aicompanion/mod/task/command/CompanionCommand.java
- **작업**: ModInitializer 또는 CommandRegistrationCallback에서 CompanionCommand.registerCommands() 호출. 서버 시작 시 자동 등록
- **상수**: 없음
- **의존**: 301-311

### 313. [/companion help 명령어]
- **파일**: src/main/java/dev/aicompanion/mod/task/command/CompanionCommand.java
- **작업**: /companion help — 사용 가능한 서브커맨드 목록 출력. 각 명령어 설명 포함. 페이지네이션 불필요(짧은 목록)
- **상수**: 없음
- **의존**: 301

### 314. [명령어 실행 로깅]
- **파일**: src/main/java/dev/aicompanion/mod/task/command/CompanionCommand.java
- **작업**: 모든 명령어 실행 시 LOGGER.info() 로깅. 실행자, 대상 동료, 명령어, 결과 기록
- **상수**: 없음
- **의존**: 301

### 315. [명령어 쿨다운]
- **파일**: src/main/java/dev/aicompanion/mod/task/command/CompanionCommand.java
- **작업**: heal/reset 명령어 쿨다운. Map<UUID, Long> cooldownMap. 쿨다운 중 실행 시 남은 시간 안내
- **상수**: HEAL_COOLDOWN_TICKS = 6000, RESET_COOLDOWN_TICKS = 12000
- **의존**: 303, 304

### 316. [CompanionStatusData 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/task/status/CompanionStatusData.java
- **작업**: 새 클래스 생성. healthPercent(double), currentEmotion(String), currentTask(String), socialStyle(String) 필드. 갱신 메서드
- **상수**: 없음
- **의존**: CompanionEntity

### 317. [체력 퍼센트 계산]
- **파일**: src/main/java/dev/aicompanion/mod/task/status/CompanionStatusData.java
- **작업**: updateHealth(CompanionEntity) — 현재 체력/최대 체력 비율 계산. 0.0~1.0 범위. 변경 감지
- **상수**: HEALTH_UPDATE_INTERVAL = 10
- **의존**: 316

### 318. [현재 감정 상태]
- **파일**: src/main/java/dev/aicompanion/mod/task/status/CompanionStatusData.java
- **작업**: updateEmotion(CompanionEntity) — EmotionState에서 현재 감정 조회. 감정 변경 시 갱신
- **상수**: 없음
- **의존**: 316

### 319. [현재 태스크 상태]
- **파일**: src/main/java/dev/aicompanion/mod/task/status/CompanionStatusData.java
- **작업**: updateTask(CompanionEntity) — 현재 실행 중인 TaskController에서 태스크명 조회. IDLE/MINING/COMBAT/BUILDING 등
- **상수**: 없음
- **의존**: 316

### 320. [네임태그 행동 표시]
- **파일**: src/main/java/dev/aicompanion/mod/task/status/CompanionStatusData.java
- **작업**: updateNametag(CompanionEntity) — 현재 행동을 네임태그에 표시. 이름 + 행동 아이콘. Text.literal(name + " " + actionIcon) 형태
- **상수**: NAMETAG_UPDATE_INTERVAL = 20
- **의존**: 319

### 321. [행동 아이콘 매핑]
- **파일**: src/main/java/dev/aicompanion/mod/task/status/CompanionStatusData.java
- **작업**: getActionIcon(String taskName) — 태스크별 아이콘 문자열 반환. MINING→"⛏ 채굴 중", COMBAT→"⚔ 전투 중", BUILDING→"🏠 건축 중", IDLE→"💤 대기 중"
- **상수**: 없음
- **의존**: 320

### 322. [상태 변경 감지]
- **파일**: src/main/java/dev/aicompanion/mod/task/status/CompanionStatusData.java
- **작업**: hasChanged() — 이전 틱 대비 상태 변경 여부. 체력/감정/태스크 중 하나라도 변경 시 true. 변경 시 dirty 플래그
- **상수**: 없음
- **의존**: 317-319

### 323. [네트워크 패킷 정의]
- **파일**: src/main/java/dev/aicompanion/mod/task/status/CompanionStatusData.java
- **작업**: CompanionStatusPayload 레코드 정의. PacketByteBuf 직렬화/역직렬화. 체력, 감정, 태스크, 스타일 포함
- **상수**: PACKET_ID = "companion_status"
- **의존**: 316

### 324. [서버→클라이언트 패킷 전송]
- **파일**: src/main/java/dev/aicompanion/mod/task/status/CompanionStatusData.java
- **작업**: sendToClient(ServerPlayerEntity player) — 상태 변경 시 소유자 플레이어에게 패킷 전송. ServerPlayNetworking.send() 사용
- **상수**: 없음
- **의존**: 322, 323

### 325. [클라이언트 패킷 수신 등록]
- **파일**: src/main/java/dev/aicompanion/mod/task/status/CompanionStatusData.java
- **작업**: ClientPlayNetworking.registerGlobalReceiver()로 수신 핸들러 등록. 수신 데이터를 ClientCompanionStatusCache에 저장
- **상수**: 없음
- **의존**: 323

### 326. [ClientCompanionStatusCache]
- **파일**: src/main/java/dev/aicompanion/mod/task/status/CompanionStatusData.java
- **작업**: 클라이언트 측 상태 캐시. Map<UUID, CompanionStatusData>. HUD 렌더링에서 참조. 주기적 만료 처리
- **상수**: CACHE_EXPIRE_TICKS = 200
- **의존**: 325

### 327. [상태 데이터 틱 배선]
- **파일**: src/main/java/dev/aicompanion/mod/task/status/CompanionStatusData.java
- **작업**: tick(CompanionEntity) — 매 틱 상태 갱신. 변경 감지 시 패킷 전송. CompanionBrain.tickServer()에서 호출
- **상수**: STATUS_TICK_INTERVAL = 10
- **의존**: 317-324

### 328. [HUD 데이터 접근 API]
- **파일**: src/main/java/dev/aicompanion/mod/task/status/CompanionStatusData.java
- **작업**: getHudData(UUID companionId) — 클라이언트에서 HUD 렌더링용 데이터 조회. 체력 바, 감정 아이콘, 행동 텍스트 반환
- **상수**: 없음
- **의존**: 326

### 329. [상태 데이터 디버그 출력]
- **파일**: src/main/java/dev/aicompanion/mod/task/status/CompanionStatusData.java
- **작업**: getDebugInfo() — 현재 상태 데이터 전체 텍스트 출력. 디버그용. /companion stats에서 참조 가능
- **상수**: 없음
- **의존**: 316

### 330. [상태 데이터 CompanionEntity 연동]
- **파일**: src/main/java/dev/aicompanion/mod/task/status/CompanionStatusData.java
- **작업**: CompanionEntity에 CompanionStatusData 필드 추가 참조. getStatusData() 접근자. tickServer()에서 statusData.tick() 호출
- **상수**: 없음
- **의존**: 316-329

### 331. [동료 소환 어드밴스먼트]
- **파일**: src/main/resources/data/ai-companion/advancements/companion_summoned.json
- **작업**: 동료 최초 소환 시 어드밴스먼트 부여. 트리거: companion_summoned 커스텀 criteria. 아이콘: 플레이어 헤드
- **상수**: 없음
- **의존**: CompanionEntity 소환 이벤트

### 332. [동료와 첫 전투 승리 어드밴스먼트]
- **파일**: src/main/resources/data/ai-companion/advancements/first_combat_victory.json
- **작업**: 동료와 함께 첫 몹 처치 시 어드밴스먼트. 트리거: companion_first_kill 커스텀 criteria
- **상수**: 없음
- **의존**: 331

### 333. [동료와 다이아몬드 발견 어드밴스먼트]
- **파일**: src/main/resources/data/ai-companion/advancements/diamond_discovery.json
- **작업**: 동료가 다이아몬드를 채굴하거나 인벤에 다이아 추가 시 어드밴스먼트. 트리거: companion_diamond 커스텀 criteria
- **상수**: 없음
- **의존**: 331

### 334. [동료와 집 건축 어드밴스먼트]
- **파일**: src/main/resources/data/ai-companion/advancements/house_built.json
- **작업**: 동료와 함께 구조물 완성 시 어드밴스먼트. 트리거: companion_structure_complete 커스텀 criteria
- **상수**: 없음
- **의존**: 331

### 335. [동료 관계 "친한 친구" 어드밴스먼트]
- **파일**: src/main/resources/data/ai-companion/advancements/close_friend.json
- **작업**: 관계 레벨이 CLOSE_FRIEND 이상 달성 시 어드밴스먼트. 트리거: companion_relationship_level 커스텀 criteria
- **상수**: 없음
- **의존**: 331

### 336. [동료 100일 생존 어드밴스먼트]
- **파일**: src/main/resources/data/ai-companion/advancements/hundred_days.json
- **작업**: 동료가 게임 내 100일(2,400,000 틱) 생존 시 어드밴스먼트. 트리거: companion_survival_days 커스텀 criteria
- **상수**: HUNDRED_DAYS_TICKS = 2400000
- **의존**: 331

### 337. [커스텀 Criteria 등록]
- **파일**: src/main/java/dev/aicompanion/mod/task/command/CompanionCommand.java
- **작업**: 어드밴스먼트용 커스텀 Criteria 6종 등록. Criteria.register()로 모드 초기화 시 등록. 각 이벤트 발생 지점에서 trigger() 호출
- **상수**: CRITERIA_PREFIX = "ai_companion:"
- **의존**: 331-336

### 338. [어드밴스먼트 트리거 배선 — 소환/전투]
- **파일**: src/main/java/dev/aicompanion/mod/task/command/CompanionCommand.java
- **작업**: CompanionEntity 소환 시 companion_summoned 트리거. 전투 킬 시 companion_first_kill 트리거. 중복 방지
- **상수**: 없음
- **의존**: 337

### 339. [어드밴스먼트 트리거 배선 — 채굴/건축/관계]
- **파일**: src/main/java/dev/aicompanion/mod/task/command/CompanionCommand.java
- **작업**: 다이아 채굴 시 companion_diamond 트리거. 구조물 완성 시 companion_structure_complete 트리거. 관계 레벨 변경 시 companion_relationship_level 트리거
- **상수**: 없음
- **의존**: 337

### 340. [어드밴스먼트 트리거 배선 — 생존]
- **파일**: src/main/java/dev/aicompanion/mod/task/command/CompanionCommand.java
- **작업**: CompanionStatistics의 totalPlayTicks가 HUNDRED_DAYS_TICKS 도달 시 companion_survival_days 트리거. 틱 체크 주기적 수행
- **상수**: SURVIVAL_CHECK_INTERVAL = 12000
- **의존**: 337, CODEX1 CompanionStatistics

---

## H. WOW 기능 (341-370)

### 341. [CompanionDiary 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/task/CompanionDiary.java
- **작업**: CompanionDiary 클래스 생성. 매일 주요 이벤트 기록. 일일 요약 생성
- **상수**: MAX_DIARY_ENTRIES = 30
- **의존**: 없음

### 342. [일일 이벤트 수집]
- **파일**: src/main/java/dev/aicompanion/mod/task/CompanionDiary.java
- **작업**: recordEvent(String type, String detail) — 채굴/전투/탐험/건축 이벤트 기록. 타임스탬프 포함. 하루 끝에 요약 생성 트리거
- **상수**: EVENTS_PER_DAY_LIMIT = 20
- **의존**: 341

### 343. [일일 요약 생성]
- **파일**: src/main/java/dev/aicompanion/mod/task/CompanionDiary.java
- **작업**: generateDailySummary() — MemorySystem에서 오늘 이벤트 집계. "오늘 다이아 3개 캤다. 크리퍼 때문에 죽을 뻔했다." 형태 문장 생성. status code 기반
- **상수**: 없음
- **의존**: 342

### 344. [일기장 데이터 조회]
- **파일**: src/main/java/dev/aicompanion/mod/task/CompanionDiary.java
- **작업**: getDiaryEntries(int days) — 최근 N일치 일기 조회. 플레이어가 열어볼 수 있는 데이터 반환
- **상수**: 없음
- **의존**: 343

### 345. [일기장 NBT 직렬화]
- **파일**: src/main/java/dev/aicompanion/mod/task/CompanionDiary.java
- **작업**: writeNbt()/readNbt() — 일기장 데이터 NBT 저장/복원. 최대 30일치 유지
- **상수**: NBT_KEY = "CompanionDiary"
- **의존**: 341

### 346. [SecretLocationDiscovery 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/observation/SecretLocationDiscovery.java
- **작업**: SecretLocationDiscovery 클래스 생성. 숨겨진 동굴/구조물 발견 시스템
- **상수**: DISCOVERY_SCAN_RANGE = 32, SCAN_INTERVAL = 600
- **의존**: 없음

### 347. [숨겨진 구조물 감지]
- **파일**: src/main/java/dev/aicompanion/mod/observation/SecretLocationDiscovery.java
- **작업**: scanForStructures() — 주변 구조물(던전, 폐광, 요새 등) 감지. StructureStart 탐색
- **상수**: 없음
- **의존**: 346

### 348. [발견 보고 대화]
- **파일**: src/main/java/dev/aicompanion/mod/observation/SecretLocationDiscovery.java
- **작업**: reportDiscovery() — "형 여기 비밀인데... 저쪽에 던전 있어" status code: secret_discovery. 소근거리는 느낌의 메시지
- **상수**: 없음
- **의존**: 347

### 349. [발견 위치 POI 등록]
- **파일**: src/main/java/dev/aicompanion/mod/observation/SecretLocationDiscovery.java
- **작업**: registerPOI(BlockPos, String type) — 발견 위치를 MemorySystem POI로 등록. 중복 발견 방지
- **상수**: 없음
- **의존**: 347, 348

### 350. [비밀 장소 responses.json]
- **파일**: resources/assets/ai-companion/responses.json
- **작업**: secret_discovery, secret_dungeon, secret_mineshaft, secret_cave 카테고리 각 3개 변형 추가
- **상수**: 없음
- **의존**: 348

### 351. [CompanionPetSystem 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/task/CompanionPetSystem.java
- **작업**: CompanionPetSystem 클래스 생성. 동료가 길들인 늑대/고양이 관리
- **상수**: MAX_COMPANION_PETS = 2
- **의존**: 없음

### 352. [반려동물 길들이기]
- **파일**: src/main/java/dev/aicompanion/mod/task/CompanionPetSystem.java
- **작업**: attemptTame(AnimalEntity) — 동료가 주변 길들이기 가능 동물에게 먹이 사용. 성공 시 반려동물 등록. "이거 내 강아지야, 이름은 초코" status code: pet_tamed
- **상수**: TAME_ATTEMPT_COOLDOWN = 1200
- **의존**: 351

### 353. [반려동물 자동 관리]
- **파일**: src/main/java/dev/aicompanion/mod/task/CompanionPetSystem.java
- **작업**: managePet() — 자동 먹이/보호. 반려동물 체력 낮으면 먹이 제공. 적 접근 시 반려동물 보호 우선
- **상수**: PET_FEED_HP_THRESHOLD = 0.5
- **의존**: 352

### 354. [반려동물 데이터 NBT 직렬화]
- **파일**: src/main/java/dev/aicompanion/mod/task/CompanionPetSystem.java
- **작업**: writeNbt()/readNbt() — 반려동물 UUID, 이름, 종류 NBT 저장/복원
- **상수**: NBT_KEY = "CompanionPets"
- **의존**: 351

### 355. [CompanionPetSystem 배선]
- **파일**: src/main/java/dev/aicompanion/mod/task/CompanionPetSystem.java
- **작업**: CompanionEntity에서 CompanionPetSystem 인스턴스 관리. tick()에서 반려동물 관리 호출. responses.json 변형 추가
- **상수**: 없음
- **의존**: 351-354

### 356. [ObservationTrendAnalyzer 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ObservationTrendAnalyzer.java
- **작업**: ObservationTrendAnalyzer 클래스 생성. 시간 경과에 따른 관찰 변화 감지
- **상수**: TREND_ANALYSIS_INTERVAL = 2400, MIN_DATA_POINTS = 5
- **의존**: 없음

### 357. [데이터 포인트 수집]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ObservationTrendAnalyzer.java
- **작업**: collectDataPoint() — 주기적으로 주변 환경 스냅샷 기록. 몹 수, 밝기, 깊이 등
- **상수**: 없음
- **의존**: 356

### 358. [트렌드 분석 로직]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ObservationTrendAnalyzer.java
- **작업**: analyzeTrend() — 수집 데이터 비교하여 변화 방향 감지. INCREASING/DECREASING/STABLE 판정
- **상수**: TREND_THRESHOLD = 0.15
- **의존**: 357

### 359. [트렌드 보고 대화]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ObservationTrendAnalyzer.java
- **작업**: reportTrend() — "최근 몹이 늘고 있어" "이 동굴 점점 깊어지네" status code: trend_report. 유의미한 변화만 보고
- **상수**: 없음
- **의존**: 358

### 360. [트렌드 responses.json]
- **파일**: resources/assets/ai-companion/responses.json
- **작업**: trend_report, trend_mob_increase, trend_depth_increase, trend_danger_rising 카테고리 각 3개 변형 추가
- **상수**: 없음
- **의존**: 359

### 361. [트렌드 NBT 직렬화]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ObservationTrendAnalyzer.java
- **작업**: writeNbt()/readNbt() — 데이터 포인트, 분석 결과 NBT 저장/복원
- **상수**: NBT_KEY = "ObservationTrends"
- **의존**: 356

### 362. [트렌드 MemorySystem 연동]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ObservationTrendAnalyzer.java
- **작업**: MemorySystem의 통계 데이터와 연동. 장기 트렌드 분석에 메모리 데이터 활용
- **상수**: 없음
- **의존**: 356-358

### 363. [트렌드 분석 CompanionEntity 연동]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ObservationTrendAnalyzer.java
- **작업**: CompanionEntity에서 ObservationTrendAnalyzer 인스턴스 관리. tick()에서 수집/분석 호출
- **상수**: 없음
- **의존**: 356-362

### 364. [트렌드 보고 빈도 조절]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ObservationTrendAnalyzer.java
- **작업**: 같은 트렌드 반복 보고 방지. 쿨다운 + 변화량 임계값. 새로운 트렌드만 보고
- **상수**: REPORT_COOLDOWN = 6000
- **의존**: 359

### 365. [트렌드 질문 응답]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ObservationTrendAnalyzer.java
- **작업**: "요즘 어때?" 인텐트 → 최근 트렌드 요약 응답. KoreanIntentHeuristics 연동
- **상수**: 없음
- **의존**: 358, 359

### 366. [복합 트렌드 감지]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ObservationTrendAnalyzer.java
- **작업**: 여러 트렌드 조합 감지. 몹 증가 + 깊이 증가 → "점점 위험해지고 있어" 복합 보고
- **상수**: 없음
- **의존**: 358

### 367. [트렌드 위험도 평가]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ObservationTrendAnalyzer.java
- **작업**: 트렌드 기반 위험도 점수 산출. 높으면 자동 경고. status code: trend_danger_warning
- **상수**: DANGER_SCORE_THRESHOLD = 0.7
- **의존**: 358, 366

### 368. [ObservationTrendAnalyzer 배선]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ObservationTrendAnalyzer.java
- **작업**: observation 시스템 전체와 연동. 기존 관찰 결과를 데이터 포인트로 활용
- **상수**: 없음
- **의존**: 356-367

### 369. [트렌드 시각화 데이터]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ObservationTrendAnalyzer.java
- **작업**: getTrendVisualization() — 트렌드 데이터를 텍스트 그래프 형태로 반환. 디버그/플레이어 조회용
- **상수**: 없음
- **의존**: 358

### 370. [트렌드 배선 최종 확인]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ObservationTrendAnalyzer.java
- **작업**: 전체 수집→분석→보고 파이프라인 검증. 누락 배선 보완
- **상수**: 없음
- **의존**: 356-369

## I. 움직임/감정 디테일 (371-400)

### 371. [CliffHesitation 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/observation/CliffHesitation.java
- **작업**: CliffHesitation 클래스 생성. 절벽 감지 → 정지 → 우회 행동
- **상수**: CLIFF_HEIGHT_THRESHOLD = 4, HESITATION_TICKS = 10
- **의존**: 없음

### 372. [절벽 감지 로직]
- **파일**: src/main/java/dev/aicompanion/mod/observation/CliffHesitation.java
- **작업**: detectCliff() — 전방 블록 스캔. CLIFF_HEIGHT_THRESHOLD 이상 낙차 감지. 이동 방향 기준
- **상수**: SCAN_DISTANCE = 2
- **의존**: 371

### 373. [멈칫 및 우회]
- **파일**: src/main/java/dev/aicompanion/mod/observation/CliffHesitation.java
- **작업**: hesitateAndDetour() — HESITATION_TICKS 동안 정지 → 좌/우 우회 경로 탐색. CAUTIOUS 성격이면 2배 정지
- **상수**: CAUTIOUS_HESITATION_MULTIPLIER = 2.0
- **의존**: 372

### 374. [절벽 감정 반응]
- **파일**: src/main/java/dev/aicompanion/mod/observation/CliffHesitation.java
- **작업**: 절벽 감지 시 AFRAID 감정 미세 상승. 높은 절벽이면 "우와 높다..." status code: cliff_hesitate
- **상수**: FEAR_INCREASE = 0.1
- **의존**: 372

### 375. [CliffHesitation 배선]
- **파일**: src/main/java/dev/aicompanion/mod/observation/CliffHesitation.java
- **작업**: pathfinding 시스템과 연동. 절벽 감지 시 이동 중단 → 멈칫 → 우회. CompanionEntity tick() 배선
- **상수**: 없음
- **의존**: 371-374

### 376. [FearHideBehavior 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/task/FearHideBehavior.java
- **작업**: FearHideBehavior 클래스 생성. AFRAID 상태 + 적 3+ → 플레이어 뒤에 숨음
- **상수**: FEAR_HIDE_MOB_THRESHOLD = 3
- **의존**: 없음

### 377. [숨기 위치 계산]
- **파일**: src/main/java/dev/aicompanion/mod/task/FearHideBehavior.java
- **작업**: calculateHidePosition() — 플레이어와 적 사이의 반대편 위치 계산. 플레이어 뒤 2블록 지점
- **상수**: HIDE_DISTANCE = 2.0
- **의존**: 376

### 378. [숨기 행동 실행]
- **파일**: src/main/java/dev/aicompanion/mod/task/FearHideBehavior.java
- **작업**: executeHide() — 계산된 위치로 이동. 플레이어와 적 사이에 서지 않도록 지속 위치 조절. status code: fear_hide
- **상수**: 없음
- **의존**: 377

### 379. [숨기 해제 조건]
- **파일**: src/main/java/dev/aicompanion/mod/task/FearHideBehavior.java
- **작업**: 적 수 감소 또는 AFRAID 해제 시 숨기 종료. 정상 행동 복귀
- **상수**: 없음
- **의존**: 378

### 380. [FearHideBehavior 배선]
- **파일**: src/main/java/dev/aicompanion/mod/task/FearHideBehavior.java
- **작업**: EmotionSystem과 연동. AFRAID 상태 진입 시 FearHideBehavior 활성화. CompanionEntity 배선
- **상수**: 없음
- **의존**: 376-379

### 381. [BoredKickBehavior 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/task/BoredKickBehavior.java
- **작업**: BoredKickBehavior 클래스 생성. BORED 상태에서 돌멩이 차기 행동
- **상수**: KICK_SEARCH_RANGE = 4
- **의존**: 없음

### 382. [차기 대상 탐색]
- **파일**: src/main/java/dev/aicompanion/mod/task/BoredKickBehavior.java
- **작업**: findKickTarget() — 근처 자갈/모래 블록 탐색. 없으면 땅 바라보기 + 좌우 이동 대체 행동
- **상수**: 없음
- **의존**: 381

### 383. [차기 동작 실행]
- **파일**: src/main/java/dev/aicompanion/mod/task/BoredKickBehavior.java
- **작업**: performKick() — 대상 블록으로 이동 → 블록 파괴 (swingHand). 또는 좌우 왔다갔다 이동
- **상수**: KICK_ANIMATION_TICKS = 10
- **의존**: 382

### 384. [BORED 차기 responses.json]
- **파일**: resources/assets/ai-companion/responses.json
- **작업**: bored_kick, bored_idle 카테고리 각 3개 변형 추가
- **상수**: 없음
- **의존**: 383

### 385. [BoredKickBehavior 배선]
- **파일**: src/main/java/dev/aicompanion/mod/task/BoredKickBehavior.java
- **작업**: EmotionSystem과 연동. BORED 상태 시 BoredKickBehavior 활성화. CompanionEntity 배선
- **상수**: 없음
- **의존**: 381-384

### 386. [ExcitedCircleBehavior 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/task/ExcitedCircleBehavior.java
- **작업**: ExcitedCircleBehavior 클래스 생성. EXCITED 상태에서 플레이어 주변 원형 이동
- **상수**: CIRCLE_RADIUS = 3.0, CIRCLE_SPEED = 0.15
- **의존**: 없음

### 387. [원형 이동 계산]
- **파일**: src/main/java/dev/aicompanion/mod/task/ExcitedCircleBehavior.java
- **작업**: calculateCirclePath() — 플레이어 중심 원형 경로 계산. 각도 기반 위치 업데이트. 매 틱 이동
- **상수**: 없음
- **의존**: 386

### 388. [흥분 트리거 조건]
- **파일**: src/main/java/dev/aicompanion/mod/task/ExcitedCircleBehavior.java
- **작업**: 다이아 발견, 목표 달성 등 EXCITED 이벤트 시 원형 이동 발동. 3바퀴 후 종료
- **상수**: MAX_CIRCLES = 3
- **의존**: 386, 387

### 389. [ExcitedCircleBehavior responses.json]
- **파일**: resources/assets/ai-companion/responses.json
- **작업**: excited_circle, excited_diamond, excited_goal 카테고리 각 3개 변형 추가
- **상수**: 없음
- **의존**: 388

### 390. [ExcitedCircleBehavior 배선]
- **파일**: src/main/java/dev/aicompanion/mod/task/ExcitedCircleBehavior.java
- **작업**: EmotionSystem과 연동. EXCITED 상태 시 ExcitedCircleBehavior 활성화. CompanionEntity 배선
- **상수**: 없음
- **의존**: 386-389

### 391. [SitBehavior 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/task/SitBehavior.java
- **작업**: SitBehavior 클래스 생성. 계단 블록 위에서 앉기 (포즈 변경)
- **상수**: SIT_SEARCH_RANGE = 4
- **의존**: 없음

### 392. [앉기 대상 탐색]
- **파일**: src/main/java/dev/aicompanion/mod/task/SitBehavior.java
- **작업**: findSeatBlock() — 근처 계단 블록/모닥불 탐색. 모닥불 근처에서 자동 발동
- **상수**: CAMPFIRE_SIT_RANGE = 5
- **의존**: 391

### 393. [앉기 포즈 적용]
- **파일**: src/main/java/dev/aicompanion/mod/task/SitBehavior.java
- **작업**: sit() — 엔티티 포즈 변경 (Pose.SITTING 또는 커스텀). 이동 비활성화. 휴식 상태
- **상수**: 없음
- **의존**: 392

### 394. [앉기 해제 조건]
- **파일**: src/main/java/dev/aicompanion/mod/task/SitBehavior.java
- **작업**: 플레이어 이동, 적 접근, 명령 시 앉기 해제. 자연스러운 일어나기 동작
- **상수**: STAND_UP_DELAY = 10
- **의존**: 393

### 395. [SitBehavior 배선]
- **파일**: src/main/java/dev/aicompanion/mod/task/SitBehavior.java
- **작업**: CompanionEntity에서 SitBehavior 인스턴스 관리. 휴식 시간/모닥불 근처에서 자동 활성화
- **상수**: 없음
- **의존**: 391-394

### 396. [AnimalCuriosityBehavior 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/observation/AnimalCuriosityBehavior.java
- **작업**: AnimalCuriosityBehavior 클래스 생성. 근처 동물 → 다가가서 바라보기
- **상수**: ANIMAL_DETECT_RANGE = 10, CURIOSITY_DURATION = 60
- **의존**: 없음

### 397. [동물 감지 및 접근]
- **파일**: src/main/java/dev/aicompanion/mod/observation/AnimalCuriosityBehavior.java
- **작업**: detectAndApproach() — 주변 동물 엔티티 탐색 → 가장 가까운 동물에게 접근. CURIOUS 성격이면 더 자주 발동
- **상수**: CURIOUS_CHANCE_BOOST = 2.0
- **의존**: 396

### 398. [동물 구경 동작]
- **파일**: src/main/java/dev/aicompanion/mod/observation/AnimalCuriosityBehavior.java
- **작업**: observeAnimal() — 동물 앞에서 정지 → lookAt → CURIOSITY_DURATION 동안 바라보기. "이 고양이 귀엽다" status code: animal_curiosity
- **상수**: 없음
- **의존**: 397

### 399. [동물 구경 responses.json]
- **파일**: resources/assets/ai-companion/responses.json
- **작업**: animal_curiosity, animal_cat, animal_wolf, animal_cute 카테고리 각 3개 변형 추가
- **상수**: 없음
- **의존**: 398

### 400. [AnimalCuriosityBehavior 배선]
- **파일**: src/main/java/dev/aicompanion/mod/observation/AnimalCuriosityBehavior.java
- **작업**: CompanionEntity에서 AnimalCuriosityBehavior 인스턴스 관리. CURIOUS 성격 연동. tick()에서 동물 감지
- **상수**: 없음
- **의존**: 396-399

---

## J. 리얼리즘 수정 (401-420)

### 401. [FindBlockTool iterateOutwards]
- **파일**: src/main/java/dev/aicompanion/mod/observation/FindBlockTool.java
- **작업**: 반경 32 시 BlockPos.iterateOutwards 사용 (274K→최적화)
- **상수**: 없음
- **의존**: 없음

### 402. [FindBlockTool 최대 반경 제한]
- **파일**: src/main/java/dev/aicompanion/mod/observation/FindBlockTool.java
- **작업**: 최대 반경 16으로 제한
- **상수**: MAX_SEARCH_RADIUS = 16
- **의존**: 401

### 403. [FindBlockTool 결과 캐싱]
- **파일**: src/main/java/dev/aicompanion/mod/observation/FindBlockTool.java
- **작업**: 결과 캐싱. 같은 틱에 중복 스캔 방지
- **상수**: CACHE_DURATION_TICKS = 1
- **의존**: 401

### 404. [FindBlockTool 청크 기반 탐색]
- **파일**: src/main/java/dev/aicompanion/mod/observation/FindBlockTool.java
- **작업**: 로드된 청크만 탐색. 언로드 청크 스킵
- **상수**: 없음
- **의존**: 401

### 405. [FindBlockTool 최적화 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/observation/FindBlockTool.java
- **작업**: iterateOutwards→반경제한→캐싱→청크체크 전체 파이프라인 검증
- **상수**: 없음
- **의존**: 401-404

### 406. [MoveToTool 도착 판정]
- **파일**: src/main/java/dev/aicompanion/mod/task/MoveToTool.java
- **작업**: 도착 판정 거리 2.0블록 이내
- **상수**: ARRIVAL_DISTANCE = 2.0
- **의존**: 없음

### 407. [MoveToTool 타임아웃]
- **파일**: src/main/java/dev/aicompanion/mod/task/MoveToTool.java
- **작업**: 도착 못하면 60틱 후 타임아웃
- **상수**: MOVE_TIMEOUT_TICKS = 60
- **의존**: 406

### 408. [MoveToTool 갈 수 없는 위치]
- **파일**: src/main/java/dev/aicompanion/mod/task/MoveToTool.java
- **작업**: 갈 수 없는 위치면 즉시 실패 반환. 패스파인딩 실패 감지
- **상수**: 없음
- **의존**: 406

### 409. [MoveToTool 이동 중 장애물]
- **파일**: src/main/java/dev/aicompanion/mod/task/MoveToTool.java
- **작업**: 이동 중 경로 막힘 감지. 재경로 탐색 시도
- **상수**: REPATH_INTERVAL_TICKS = 20
- **의존**: 406

### 410. [MoveToTool 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/task/MoveToTool.java
- **작업**: 도착판정→타임아웃→실패반환→재경로 전체 파이프라인 검증
- **상수**: 없음
- **의존**: 406-409

### 411. [더블체스트 감지]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ScanAreaTool.java
- **작업**: 더블체스트 감지. ChestBlock.getDoubleBlockType 사용
- **상수**: 없음
- **의존**: 없음

### 412. [더블체스트 54슬롯 접근]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ScanAreaTool.java
- **작업**: 더블체스트 54슬롯 전체 접근
- **상수**: DOUBLE_CHEST_SLOTS = 54
- **의존**: 411

### 413. [상자 열림/닫힘 애니메이션]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ScanAreaTool.java
- **작업**: 상자 열림/닫힘 애니메이션. ChestBlockEntity 상호작용
- **상수**: 없음
- **의존**: 411

### 414. [상자 아이템 목록 정확히 반환]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ScanAreaTool.java
- **작업**: 상자 내 아이템 목록 정확히 반환. 슬롯별 아이템+수량
- **상수**: 없음
- **의존**: 412

### 415. [더블체스트 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ScanAreaTool.java
- **작업**: 더블체스트 감지→54슬롯→애니메이션→아이템목록 전체 파이프라인 검증
- **상수**: 없음
- **의존**: 411-414

### 416. [ScanAreaTool 반경 파라미터 실제 반영]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ScanAreaTool.java
- **작업**: ScanAreaTool 반경 파라미터 실제 반영. 지정 반경만 스캔
- **상수**: 없음
- **의존**: 없음

### 417. [관찰 결과 중복 제거]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ScanAreaTool.java
- **작업**: 관찰 결과 중복 제거. 같은 블록/엔티티 중복 보고 방지
- **상수**: 없음
- **의존**: 416

### 418. [틱당 관찰 비용 제한]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ScanAreaTool.java
- **작업**: 틱당 관찰 비용 제한. 과도한 스캔 방지
- **상수**: MAX_SCAN_PER_TICK = 1000
- **의존**: 416

### 419. [관찰 결과 우선순위 정렬]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ScanAreaTool.java
- **작업**: 관찰 결과 거리/중요도 기준 우선순위 정렬
- **상수**: 없음
- **의존**: 416

### 420. [관찰 최적화 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/observation/ScanAreaTool.java
- **작업**: 반경반영→중복제거→비용제한→우선순위 전체 파이프라인 검증
- **상수**: 없음
- **의존**: 416-419

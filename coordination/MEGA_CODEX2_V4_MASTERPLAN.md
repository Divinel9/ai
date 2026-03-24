# CODEX2 메가 지시서 V4 — 살아있는 동료 (001-300)

## 절대 규칙
1. 질문하지 마라.
2. RegistryLexicon 키워드 추가 금지.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox). float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: build/*, gather/GatherController, memory/MemorySystem
6. 하드코딩 금지 — 한국어 문자열을 코드에 직접 쓰지 마라. ❌ contains("빨리") ❌ has(text,"그거") ❌ static final String[]={...}. 모든 한국어 키워드는 RegistryLexicon.matchesX() 사용. 응답 문자열은 responses.json에서 ResponseTemplateLoader.get()으로 로드.
7. 50개 단위로 진행. 멈추지 마라.
8. 에러 시 TODO 남기고 다음.
9. 새 파일 최소화. 기존 파일 수정 우선.
10. emitCode() 스텁 금지. 실제 로직 필수.

---

## 메가 체크리스트
- [x] A-001 ~ A-060: 블록 상호작용 리얼리즘
- [x] B-061 ~ B-100: 메모리 기억 활용 강화
- [x] C-101 ~ C-150: 건축 리얼리즘
- [x] D-151 ~ D-200: 채굴 리얼리즘
- [x] E-201 ~ E-240: 수집 리얼리즘
- [x] F-241 ~ F-260: 횃불 실제 설치
- [x] G-261 ~ G-300: 메모리 장기 목표 지원
- [x] H-301 ~ H-330: 추가 기능 (인벤토리시스템/메모리통계)
- [x] I-331 ~ I-360: WOW 기능 (건축학습/표지판/지도/단독임무)
- [x] J-361 ~ J-390: 채굴/건축 디테일 (채굴쉼/건축감상/인벤확인/실수수정/안전확인)
- [x] K-391 ~ K-430: 리얼리즘 (DigController/BuildController/제련/횃불/인벤NBT/아이템줍기)

---

## A. 블록 상호작용 리얼리즘 (001-060)

### 001. [DigController — swingHand 추가]
- **파일**: build/DigController.java
- **작업**: 채굴 시 `companion.swingHand(Hand.MAIN_HAND)` 호출 추가. 매 채굴 틱마다
- **상수**: 없음
- **의존**: 없음

### 002. [DigController — 블록 파괴 이펙트]
- **파일**: build/DigController.java
- **작업**: `world.setBlockBreakingInfo(companion.getId(), targetPos, breakProgress)` 호출. breakProgress 0~9 단계
- **상수**: `BREAK_PROGRESS_STAGES = 10`
- **의존**: 001

### 003. [DigController — 도구별 채굴 시간 계산]
- **파일**: build/DigController.java
- **작업**: `calculateBreakTime(BlockState block, ItemStack tool)` — 바닐라 채굴 속도 공식 적용. hardness * speedMultiplier
- **상수**: `BASE_BREAK_MULTIPLIER = 1.5`
- **의존**: 없음

### 004. [DigController — 나무 도구 채굴 속도]
- **파일**: build/DigController.java
- **작업**: 나무 곡괭이/도끼 등 도구 티어별 속도 배수. WOOD=2.0, STONE=4.0
- **상수**: `WOOD_SPEED = 2.0`, `STONE_SPEED = 4.0`
- **의존**: 003

### 005. [DigController — 철 도구 채굴 속도]
- **파일**: build/DigController.java
- **작업**: IRON=6.0, GOLD=12.0 속도 배수
- **상수**: `IRON_SPEED = 6.0`, `GOLD_SPEED = 12.0`
- **의존**: 003

### 006. [DigController — 다이아/네더라이트 채굴 속도]
- **파일**: build/DigController.java
- **작업**: DIAMOND=8.0, NETHERITE=9.0 속도 배수
- **상수**: `DIAMOND_SPEED = 8.0`, `NETHERITE_SPEED = 9.0`
- **의존**: 003

### 007. [DigController — 맨손 채굴 속도]
- **파일**: build/DigController.java
- **작업**: 도구 없이 채굴 시 속도 1.0. 적절한 도구 없으면 5배 느림
- **상수**: `HAND_SPEED = 1.0`, `WRONG_TOOL_PENALTY = 5.0`
- **의존**: 003

### 008. [DigController — 채굴 진행도 추적]
- **파일**: build/DigController.java
- **작업**: breakProgressTicks 필드 추가. 매 틱 증가, 목표 도달 시 블록 파괴. 중단 시 리셋
- **상수**: 없음
- **의존**: 003

### 009. [DigController — 채굴 중단 시 이펙트 제거]
- **파일**: build/DigController.java
- **작업**: 채굴 중단 시 `world.setBlockBreakingInfo(id, pos, -1)` 호출하여 금 이펙트 제거
- **상수**: 없음
- **의존**: 002

### 010. [DigController — 블록 파괴 시 드롭 처리]
- **파일**: build/DigController.java
- **작업**: 채굴 완료 시 `Block.dropStacks(state, world, pos, null, companion, tool)` 호출. 실제 아이템 드롭
- **상수**: 없음
- **의존**: 008

### 011. [DigController — 효율 인챈트 적용]
- **파일**: build/DigController.java
- **작업**: 효율 인챈트 레벨별 속도 보너스. level^2 + 1 추가 속도
- **상수**: `EFFICIENCY_BASE_BONUS = 1.0`
- **의존**: 003

### 012. [DigController — 성급함 포션 적용]
- **파일**: build/DigController.java
- **작업**: Haste 상태 효과 시 채굴 속도 20%/레벨 증가
- **상수**: `HASTE_SPEED_BONUS = 0.2`
- **의존**: 003

### 013. [DigController — 피로 포션 적용]
- **파일**: build/DigController.java
- **작업**: Mining Fatigue 시 채굴 속도 30%^레벨 감소
- **상수**: `FATIGUE_SPEED_PENALTY = 0.3`
- **의존**: 003

### 014. [DigController — 수중 채굴 페널티]
- **파일**: build/DigController.java
- **작업**: 물속 채굴 시 5배 느림. Aqua Affinity 있으면 페널티 없음
- **상수**: `UNDERWATER_PENALTY = 5.0`
- **의존**: 003

### 015. [DigController — 공중 채굴 페널티]
- **파일**: build/DigController.java
- **작업**: 발이 땅에 안 닿으면 5배 느림
- **상수**: `AIRBORNE_PENALTY = 5.0`
- **의존**: 003

### 016. [DigController — 실크터치 감지]
- **파일**: build/DigController.java
- **작업**: 실크터치 인챈트 도구 사용 시 블록 자체 드롭. dropStacks 대신 직접 아이템 생성
- **상수**: 없음
- **의존**: 010

### 017. [DigController — 행운 인챈트 감지]
- **파일**: build/DigController.java
- **작업**: Fortune 인챈트 시 드롭 수량 증가 로직. 바닐라 공식 적용
- **상수**: 없음
- **의존**: 010

### 018. [DigController — 채굴 사운드 재생]
- **파일**: build/DigController.java
- **작업**: 채굴 시작/진행/완료 사운드 재생. `world.playSound()` 블록 타입별 적절한 사운드
- **상수**: 없음
- **의존**: 001

### 019. [DigController — 채굴 파티클]
- **파일**: build/DigController.java
- **작업**: 채굴 중 블록 파편 파티클 스폰. `world.addBlockBreakParticles(pos, state)`
- **상수**: 없음
- **의존**: 002

### 020. [BuildController — 블록 설치 1틱 1개 제한]
- **파일**: build/BuildController.java
- **작업**: placeSingleBlock에 틱당 1개 제한. 블록 큐에서 매 틱 1개씩 꺼내 설치. BUILD_TICK_BUDGET 재정의
- **상수**: `BLOCKS_PER_TICK = 1`
- **의존**: 없음

### 021. [BuildController — 설치 시 swingHand]
- **파일**: build/BuildController.java
- **작업**: 블록 설치마다 `companion.swingHand(Hand.MAIN_HAND)` 호출
- **상수**: 없음
- **의존**: 020

### 022. [BuildController — 설치 사운드 재생]
- **파일**: build/BuildController.java
- **작업**: 블록 설치 시 해당 블록 사운드 재생. `world.playSound()` 사용
- **상수**: 없음
- **의존**: 020

### 023. [BuildController — 설치 도달 범위 체크]
- **파일**: build/BuildController.java
- **작업**: 설치 위치까지 거리 체크. MAX_PLACE_REACH 초과 시 해당 위치로 이동 후 설치
- **상수**: `MAX_PLACE_REACH = 5`
- **의존**: 020

### 024. [BuildController — 설치 전 블록 존재 확인]
- **파일**: build/BuildController.java
- **작업**: 이미 블록 존재하면 설치 스킵. 공기/물만 교체 가능
- **상수**: 없음
- **의존**: 020

### 025. [BuildController — 설치 방향 바라보기]
- **파일**: build/BuildController.java
- **작업**: 블록 설치 전 해당 방향으로 고개 돌림. `companion.lookAt()` 또는 yaw/pitch 설정
- **상수**: 없음
- **의존**: 020

### 026. [BuildController — 재료 인벤 확인]
- **파일**: build/BuildController.java
- **작업**: 설치 전 인벤토리에 해당 블록 존재 확인. 없으면 설치 중단 + 재료 부족 상태 코드
- **상수**: 없음
- **의존**: 020

### 027. [BuildController — 재료 인벤 차감]
- **파일**: build/BuildController.java
- **작업**: 블록 설치 성공 시 인벤에서 해당 아이템 1개 차감
- **상수**: 없음
- **의존**: 026

### 028. [BuildController — 연속 설치 이동 경로]
- **파일**: build/BuildController.java
- **작업**: 블록 큐 순서를 이동 최소화하도록 정렬. 현재 위치에서 가까운 순
- **상수**: `REORDER_INTERVAL = 10`
- **의존**: 020

### 029. [BuildController — 건축 시 주변 엔티티 밀치기 방지]
- **파일**: build/BuildController.java
- **작업**: 블록 설치 위치에 엔티티 있으면 1틱 대기
- **상수**: 없음
- **의존**: 020

### 030. [BuildController — 점프 설치]
- **파일**: build/BuildController.java
- **작업**: 발 아래 블록 설치 시 점프 + 설치. 타이밍 조절 (점프 정점에서 설치)
- **상수**: `JUMP_PLACE_DELAY_TICKS = 4`
- **의존**: 020

### 031. [DigController — 연속 채굴 최적화]
- **파일**: build/DigController.java
- **작업**: 같은 블록 타입 연속 채굴 시 이동 최소화. 인접 블록 우선
- **상수**: 없음
- **의존**: 008

### 032. [DigController — 도구 내구도 체크]
- **파일**: build/DigController.java
- **작업**: 채굴 전 도구 내구도 확인. 3 이하면 교체 또는 중단
- **상수**: `TOOL_DURABILITY_WARNING = 3`
- **의존**: 003

### 033. [DigController — 도구 자동 교체]
- **파일**: build/DigController.java
- **작업**: 현재 도구 내구도 소진 시 인벤에서 같은 타입 도구 자동 장착
- **상수**: 없음
- **의존**: 032

### 034. [DigController — 채굴 대상 블록 유효성]
- **파일**: build/DigController.java
- **작업**: 기반암, 엔드 포탈 등 파괴 불가 블록 감지 → 스킵
- **상수**: `UNBREAKABLE_HARDNESS = -1.0`
- **의존**: 003

### 035. [BuildController — 지지 블록 확인]
- **파일**: build/BuildController.java
- **작업**: 설치 위치 아래 지지 블록 존재 확인. 없으면 지지 블록 먼저 설치
- **상수**: 없음
- **의존**: 020

### 036. [BuildController — 중력 블록 처리]
- **파일**: build/BuildController.java
- **작업**: 모래/자갈 설치 시 낙하 고려. 아래가 비면 낙하 위치 계산
- **상수**: 없음
- **의존**: 035

### 037. [BuildController — 물/용암 인접 블록 설치]
- **파일**: build/BuildController.java
- **작업**: 물/용암 인접 설치 시 유체 흐름 방향 고려. 흐름 차단 순서 최적화
- **상수**: 없음
- **의존**: 020

### 038. [DigController — 중력 블록 채굴 안전]
- **파일**: build/DigController.java
- **작업**: 위에 모래/자갈 있을 때 채굴 시 낙하 위험 경고. 옆으로 빠져나오기
- **상수**: `GRAVITY_CHECK_HEIGHT = 3`
- **의존**: 008

### 039. [DigController — 물 뒤 블록 채굴 안전]
- **파일**: build/DigController.java
- **작업**: 채굴 대상 뒤에 물/용암 감지 시 경고. 인접 6방향 스캔
- **상수**: 없음
- **의존**: 008

### 040. [BuildController — 레드스톤 블록 방향 설정]
- **파일**: build/BuildController.java
- **작업**: 레드스톤 관련 블록(리피터, 비교기 등) 설치 시 방향 BlockState 속성 설정
- **상수**: 없음
- **의존**: 020

### 041. [BuildController — 계단/반블록 방향 설정]
- **파일**: build/BuildController.java
- **작업**: 계단/반블록 설치 시 위/아래/방향 BlockState 속성 올바르게 설정
- **상수**: 없음
- **의존**: 020

### 042. [BuildController — 문/침대 설치]
- **파일**: build/BuildController.java
- **작업**: 2블록 높이(문) 또는 2블록 너비(침대) 설치 시 양쪽 블록 동시 처리
- **상수**: 없음
- **의존**: 020

### 043. [DigController — 채굴 방향 최적화]
- **파일**: build/DigController.java
- **작업**: 터널 채굴 시 진행 방향 유지. 좌우 번갈아 아닌 직선 우선
- **상수**: 없음
- **의존**: 031

### 044. [BuildController — 설치 실패 재시도]
- **파일**: build/BuildController.java
- **작업**: setBlockState 실패 시 3회 재시도. 여전히 실패면 큐에서 제거 + 로그
- **상수**: `MAX_PLACE_RETRIES = 3`
- **의존**: 020

### 045. [DigController — NBT 직렬화]
- **파일**: build/DigController.java
- **작업**: writeNbt/readNbt — 현재 채굴 대상, 진행도, 사용 도구 직렬화
- **상수**: 없음
- **의존**: 008

### 046. [BuildController — 설치 애니메이션 타이밍]
- **파일**: build/BuildController.java
- **작업**: 블록 설치 사이 최소 2틱 간격. 자연스러운 건축 속도
- **상수**: `PLACE_INTERVAL_TICKS = 2`
- **의존**: 020

### 047. [DigController — 채굴 시 lookAt]
- **파일**: build/DigController.java
- **작업**: 채굴 중 대상 블록 바라보기. yaw/pitch 설정
- **상수**: 없음
- **의존**: 001

### 048. [BuildController — 블록 설치 순서 최적화 (층별)]
- **파일**: build/BuildController.java
- **작업**: 건축 큐를 Y축 기준 아래→위 순서로 정렬. 구조적 안정성
- **상수**: 없음
- **의존**: 028

### 049. [DigController — 채굴 통계 업데이트]
- **파일**: build/DigController.java
- **작업**: 기존 MiningStatisticsTracker에 채굴 시간, 도구 사용량, 블록 타입별 카운트 업데이트
- **상수**: 없음
- **의존**: build/MiningStatisticsTracker

### 050. [BuildController — 건축 통계 업데이트]
- **파일**: build/BuildController.java
- **작업**: 블록 설치 수, 재료 사용량, 건축 시간 통계 기록
- **상수**: 없음
- **의존**: build/BuildQualityScorer

### 051. [DigController — 채굴 속도 디버그]
- **파일**: build/DigController.java
- **작업**: getBreakTimeDebug(BlockPos) — 대상 블록의 계산된 채굴 시간, 도구 보너스, 인챈트 보너스 정보 반환
- **상수**: 없음
- **의존**: 003

### 052. [BuildController — 건축 진행률 계산]
- **파일**: build/BuildController.java
- **작업**: getProgress() — 설치된 블록 / 전체 블록 비율 반환. 0.0~1.0
- **상수**: 없음
- **의존**: 020

### 053. [DigController — 연속 채굴 쿨다운]
- **파일**: build/DigController.java
- **작업**: 동일 블록 파괴 직후 다음 블록 채굴 시작까지 1틱 대기. 자연스러움
- **상수**: `DIG_COOLDOWN_TICKS = 1`
- **의존**: 008

### 054. [BuildController — 스캐폴딩 자동 설치]
- **파일**: build/BuildController.java
- **작업**: 높은 곳 건축 시 발판 블록 임시 설치 → 건축 완료 후 제거
- **상수**: `SCAFFOLD_HEIGHT_THRESHOLD = 4`
- **의존**: 030

### 055. [DigController — 크리에이티브 모드 즉시 파괴 방지]
- **파일**: build/DigController.java
- **작업**: 서바이벌 모드에서만 채굴 시간 적용. 크리에이티브면 기존 즉시 파괴 유지
- **상수**: 없음
- **의존**: 003

### 056. [BuildController — 블록 교체 (파괴+설치)]
- **파일**: build/BuildController.java
- **작업**: replaceBlock(pos, newBlock) — 기존 블록 파괴 후 새 블록 설치. DigController 연동
- **상수**: 없음
- **의존**: 020, 001

### 057. [DigController — 채굴 취소 정리]
- **파일**: build/DigController.java
- **작업**: cancelDig() — 채굴 중단 시 이펙트 제거, 진행도 리셋, 상태 IDLE 전이
- **상수**: 없음
- **의존**: 009

### 058. [BuildController — 건축 일시정지/재개]
- **파일**: build/BuildController.java
- **작업**: pauseBuild/resumeBuild — 전투/위험 시 건축 일시정지, 안전 시 재개. 큐 유지
- **상수**: 없음
- **의존**: 020

### 059. [블록 상호작용 통합 테스트]
- **파일**: build/DigController.java + build/BuildController.java
- **작업**: selfTest() — 채굴 시간 계산, 도구 속도, swingHand 호출, 설치 제한 검증
- **상수**: 없음
- **의존**: 001-058

### 060. [블록 상호작용 디버그 커맨드]
- **파일**: build/DigController.java
- **작업**: getDebugInfo() — 현재 채굴 상태, 도구, 속도, 진행도, 블록 정보 반환
- **상수**: 없음
- **의존**: 001

---

## B. 메모리 기억 활용 강화 (061-100)

### 061. [MemorySystem — 장소별 위험 기억 인덱스]
- **파일**: memory/MemorySystem.java
- **작업**: dangerZoneIndex Map<ChunkPos, List<MemoryEvent>> 필드 추가. 위험 이벤트 발생 시 자동 인덱싱
- **상수**: `DANGER_INDEX_RADIUS = 3`
- **의존**: 없음

### 062. [MemorySystem — 위험 등급 계산]
- **파일**: memory/MemorySystem.java
- **작업**: getDangerLevel(BlockPos) — 해당 위치 반경 위험 이벤트 수/강도 기반 위험 등급 0.0~1.0
- **상수**: `DANGER_DECAY_PER_DAY = 0.1`
- **의존**: 061

### 063. [MemorySystem — 위험 유형 분류]
- **파일**: memory/MemorySystem.java
- **작업**: classifyDanger(MemoryEvent) — LAVA, FALL, MOB, CREEPER, WATER 등 위험 유형 enum 분류
- **상수**: 없음
- **의존**: 061

### 064. [MemorySystem — 성공 패턴 메모리]
- **파일**: memory/MemorySystem.java
- **작업**: recordSuccess(String actionType, BlockPos, Map<String, Object> context) — 성공한 행동 패턴 저장
- **상수**: `MAX_SUCCESS_PATTERNS = 50`
- **의존**: 없음

### 065. [MemorySystem — 실패 패턴 메모리]
- **파일**: memory/MemorySystem.java
- **작업**: recordFailure(String actionType, BlockPos, String reason) — 실패한 행동 패턴 저장. 같은 실수 방지
- **상수**: `MAX_FAILURE_PATTERNS = 50`
- **의존**: 없음

### 066. [MemorySystem — 패턴 매칭 검색]
- **파일**: memory/MemorySystem.java
- **작업**: findSimilarPattern(String actionType, Map<String, Object> context) → Optional<MemoryEvent> — 유사 상황 패턴 검색
- **상수**: `PATTERN_SIMILARITY_THRESHOLD = 0.6`
- **의존**: 064, 065

### 067. [MemorySystem — 기억 기반 행동 예측]
- **파일**: memory/prediction/MemoryBehaviorPredictor.java
- **작업**: predict(String actionType, BlockPos pos) → PredictionResult — 성공 확률, 위험 요소, 권장 사항 반환
- **상수**: `MIN_DATA_POINTS = 3`
- **의존**: 064, 065, 066

### 068. [MemoryBehaviorPredictor — 전투 예측]
- **파일**: memory/prediction/MemoryBehaviorPredictor.java
- **작업**: predictCombat(String mobType) — 과거 전투 기억 기반 승률/권장 장비/거리 예측
- **상수**: `COMBAT_PREDICTION_WEIGHT = 0.7`
- **의존**: 067

### 069. [MemoryBehaviorPredictor — 채굴 예측]
- **파일**: memory/prediction/MemoryBehaviorPredictor.java
- **작업**: predictMining(BlockPos pos) — 해당 영역 과거 채굴 성과(광물 발견율, 위험도) 예측
- **상수**: `MINING_PREDICTION_WEIGHT = 0.6`
- **의존**: 067

### 070. [MemoryBehaviorPredictor — 탐색 예측]
- **파일**: memory/prediction/MemoryBehaviorPredictor.java
- **작업**: predictExploration(BlockPos target) — 목표 방향 과거 탐색 기억 기반 위험/보상 예측
- **상수**: `EXPLORATION_PREDICTION_WEIGHT = 0.5`
- **의존**: 067

### 071. [MemorySystem — 기억 검색 최적화 (공간 인덱스)]
- **파일**: memory/MemorySystem.java
- **작업**: spatialIndex Map<Long, List<MemoryEvent>> 추가. ChunkPos 기반 공간 인덱싱. 위치 검색 O(1)
- **상수**: `SPATIAL_INDEX_REBUILD_INTERVAL = 12000`
- **의존**: 없음

### 072. [MemorySystem — 기억 검색 최적화 (시간 인덱스)]
- **파일**: memory/MemorySystem.java
- **작업**: timeIndex TreeMap<Long, List<MemoryEvent>> 추가. 시간순 정렬 인덱스. 범위 검색 최적화
- **상수**: 없음
- **의존**: 없음

### 073. [MemorySystem — 기억 검색 최적화 (타입 인덱스)]
- **파일**: memory/MemorySystem.java
- **작업**: typeIndex Map<MemoryEventType, List<MemoryEvent>> 추가. 타입별 빠른 검색
- **상수**: 없음
- **의존**: 없음

### 074. [MemorySystem — 복합 검색 쿼리]
- **파일**: memory/query/MemoryQuery.java
- **작업**: 기존 클래스에 and/or 조건 체이닝 강화. nearPos(pos, radius).ofType(type).since(tick).limit(n)
- **상수**: 없음
- **의존**: 071, 072, 073

### 075. [MemorySystem — 기억 중요도 재계산]
- **파일**: memory/importance/MemoryImportanceScorer.java
- **작업**: recalculateAll() — 시간 경과에 따른 중요도 재계산. 최근 참조된 기억 중요도 유지, 참조 안 된 기억 감소
- **상수**: `RECALC_INTERVAL = 24000`, `ACCESS_BOOST = 0.1`, `DECAY_RATE = 0.05`
- **의존**: 없음

### 076. [MemoryImportanceScorer — 감정 가중치]
- **파일**: memory/importance/MemoryImportanceScorer.java
- **작업**: 감정 태그 있는 기억 중요도 보너스. 강렬한 감정일수록 높은 보너스
- **상수**: `EMOTION_IMPORTANCE_BOOST = 0.2`, `STRONG_EMOTION_BOOST = 0.4`
- **의존**: 075

### 077. [MemoryImportanceScorer — 교육 가중치]
- **파일**: memory/importance/MemoryImportanceScorer.java
- **작업**: 교육(Teaching) 관련 기억 최고 중요도. 절대 감소하지 않음
- **상수**: `TEACHING_IMPORTANCE = 1.0`
- **의존**: 075

### 078. [MemoryImportanceScorer — 생존 가중치]
- **파일**: memory/importance/MemoryImportanceScorer.java
- **작업**: 사망/근접 사망 기억 높은 중요도. 안전 관련 기억 유지
- **상수**: `DEATH_IMPORTANCE = 0.95`, `NEAR_DEATH_IMPORTANCE = 0.85`
- **의존**: 075

### 079. [MemorySystem — 교육 메모리 저장소 지원]
- **파일**: memory/MemorySystem.java
- **작업**: storeTeaching(TeachingEntry) — CODEX1의 TeachingMemoryStore 교육 데이터를 MemoryEvent로 변환 저장
- **상수**: 없음
- **의존**: 없음

### 080. [MemorySystem — 교육 메모리 검색]
- **파일**: memory/MemorySystem.java
- **작업**: findTeachings(String context) → List<MemoryEvent> — 교육 타입 기억만 필터 검색
- **상수**: 없음
- **의존**: 079

### 081. [MemorySystem — 기억 통합 (중복 제거)]
- **파일**: memory/MemorySystem.java
- **작업**: consolidateMemories() — 유사 기억 통합. 같은 위치+타입 기억 3개 이상이면 요약 기억으로 병합
- **상수**: `CONSOLIDATION_THRESHOLD = 3`, `SIMILARITY_RADIUS = 16`
- **의존**: memory/compression/MemoryConsolidator

### 082. [MemorySystem — 기억 용량 관리]
- **파일**: memory/MemorySystem.java
- **작업**: enforceCapacity() — 기억 수 상한 초과 시 중요도 최저 기억 삭제. 교육 기억 보호
- **상수**: `MAX_MEMORIES = 500`, `PROTECTED_TYPES = [TEACHING, DEATH]`
- **의존**: memory/management/MemoryCapacityManager

### 083. [MemorySystem — 기억 만료 처리]
- **파일**: memory/MemorySystem.java
- **작업**: expireOldMemories() — 30일 이상 + 중요도 0.2 이하 기억 자동 삭제. 주기적 실행
- **상수**: `EXPIRY_AGE_TICKS = 720000`, `EXPIRY_IMPORTANCE_THRESHOLD = 0.2`
- **의존**: memory/cleanup/MemoryDecayManager

### 084. [MemorySystem — 기억 백업]
- **파일**: memory/MemorySystem.java
- **작업**: backup() — 현재 기억 전체를 별도 NBT 파일로 백업. 1일 1회
- **상수**: `BACKUP_INTERVAL = 24000`
- **의존**: memory/MemoryBackupManager

### 085. [MemorySystem — 기억 복원]
- **파일**: memory/MemorySystem.java
- **작업**: restoreFromBackup() — 백업에서 기억 복원. DataChip 부활 시 사용
- **상수**: 없음
- **의존**: 084

### 086. [MemorySystem — POI 위험 태그]
- **파일**: memory/MemorySystem.java
- **작업**: tagPOIDanger(BlockPos poi, String dangerType) — POI에 위험 태그 추가. 접근 시 경고
- **상수**: 없음
- **의존**: 061

### 087. [MemorySystem — POI 자원 태그]
- **파일**: memory/MemorySystem.java
- **작업**: tagPOIResource(BlockPos poi, String resourceType) — POI에 자원 태그 추가. 수집 시 참조
- **상수**: 없음
- **의존**: 없음

### 088. [MemorySystem — 연관 기억 그래프 강화]
- **파일**: memory/graph/MemoryLinkGraph.java
- **작업**: 기존 그래프에 가중치 엣지 추가. link(memA, memB, weight). 연관도 높은 기억 클러스터링
- **상수**: `MAX_LINKS_PER_MEMORY = 5`, `MIN_LINK_WEIGHT = 0.3`
- **의존**: 없음

### 089. [MemoryLinkGraph — 자동 연관 감지]
- **파일**: memory/graph/MemoryLinkGraph.java
- **작업**: autoLink(MemoryEvent newEvent) — 새 기억 추가 시 시간/공간/타입 유사 기존 기억과 자동 연결
- **상수**: `AUTO_LINK_TIME_WINDOW = 1200`, `AUTO_LINK_SPACE_RADIUS = 32`
- **의존**: 088

### 090. [MemoryLinkGraph — 클러스터 추출]
- **파일**: memory/graph/MemoryLinkGraph.java
- **작업**: getClusters() — 연결된 기억 클러스터 반환. 에피소드 단위 기억 그룹
- **상수**: `MIN_CLUSTER_SIZE = 2`
- **의존**: 088

### 091. [MemorySystem — 시맨틱 태깅 강화]
- **파일**: memory/tagging/MemoryTagIndex.java
- **작업**: 기존 태깅에 계층 태그 추가. "combat.mob.creeper", "resource.ore.diamond" 형식
- **상수**: `MAX_TAGS_PER_MEMORY = 8`
- **의존**: 없음

### 092. [MemorySystem — 태그 기반 검색]
- **파일**: memory/tagging/MemoryTagIndex.java
- **작업**: findByTag(String tagPattern) — 와일드카드 태그 검색. "combat.*" → 모든 전투 기억
- **상수**: 없음
- **의존**: 091

### 093. [MemorySystem — 최근 N개 기억 빠른 접근]
- **파일**: memory/MemorySystem.java
- **작업**: recentMemories 순환 버퍼 추가. 최근 20개 기억 O(1) 접근
- **상수**: `RECENT_BUFFER_SIZE = 20`
- **의존**: 없음

### 094. [MemorySystem — 기억 접근 통계]
- **파일**: memory/MemorySystem.java
- **작업**: trackAccess(MemoryEvent) — 기억 접근 횟수/마지막 접근 시간 추적. 중요도 재계산에 사용
- **상수**: 없음
- **의존**: 075

### 095. [MemorySystem — 기억 이벤트 버스]
- **파일**: memory/MemorySystem.java
- **작업**: onMemoryAdded, onMemoryRemoved 리스너 인터페이스. 다른 시스템이 기억 변화 감지
- **상수**: `MAX_LISTENERS = 10`
- **의존**: 없음

### 096. [MemorySystem — 기억 누수 방지]
- **파일**: memory/MemorySystem.java
- **작업**: 모든 보조 맵(dangerZoneIndex, spatialIndex 등) 크기 상한 설정. 초과 시 오래된 항목 제거
- **상수**: `MAX_INDEX_SIZE = 1000`
- **의존**: 061, 071

### 097. [MemorySystem — 기억 직렬화 최적화]
- **파일**: memory/MemorySystem.java
- **작업**: writeNbt 최적화 — 인덱스는 저장 안 함 (로드 시 재구축). 기억 데이터만 저장
- **상수**: 없음
- **의존**: 없음

### 098. [MemorySystem — 로드 시 인덱스 재구축]
- **파일**: memory/MemorySystem.java
- **작업**: readNbt 후 rebuildIndices() — 공간/시간/타입/위험 인덱스 전부 재구축
- **상수**: 없음
- **의존**: 071, 072, 073, 061

### 099. [MemorySystem — 통합 테스트]
- **파일**: memory/MemorySystem.java
- **작업**: selfTest() — 인덱싱, 검색, 예측, 통합, 직렬화 파이프라인 전체 검증
- **상수**: 없음
- **의존**: 061-098

### 100. [MemorySystem — 디버그 커맨드]
- **파일**: memory/MemorySystem.java
- **작업**: getDebugInfo() — 총 기억 수, 인덱스 크기, 위험 영역 수, 교육 수, 용량 상태 반환
- **상수**: 없음
- **의존**: 061

---

## C. 건축 리얼리즘 (101-150)

### 101. [BuildController — 블록 설치 애니메이션 타이머]
- **파일**: build/BuildController.java
- **작업**: placeAnimationTick 카운터. 설치 전 2틱 준비 모션(블록 바라보기+접근), 설치, 1틱 후속 모션
- **상수**: `PLACE_PREP_TICKS = 2`, `PLACE_POST_TICKS = 1`
- **의존**: 046

### 102. [BuildController — 재료 부족 감지 및 보고]
- **파일**: build/BuildController.java
- **작업**: checkMaterialShortage() — 남은 큐 대비 인벤 재료 확인. 부족 시 상태 코드 발행 + 건축 일시정지
- **상수**: `MATERIAL_CHECK_INTERVAL = 20`
- **의존**: 026

### 103. [BuildController — 재료 부족 목록 생성]
- **파일**: build/BuildController.java
- **작업**: getMissingMaterials() → Map<String, Integer> — 부족 블록 타입별 필요 수량 반환
- **상수**: 없음
- **의존**: 102

### 104. [BuildController — 재료 수집 요청]
- **파일**: build/BuildController.java
- **작업**: requestMaterials(Map<String, Integer> missing) — 재료 부족 시 GatherController에 수집 요청 또는 상태 코드
- **상수**: 없음
- **의존**: 103

### 105. [BuildController — 건축 중 주변 확인]
- **파일**: build/BuildController.java
- **작업**: scanSurroundings() — 10틱마다 주변 적대몹 스캔. 발견 시 건축 일시정지 + 경고
- **상수**: `BUILD_SCAN_INTERVAL = 10`, `BUILD_SCAN_RADIUS = 16.0`
- **의존**: 058

### 106. [BuildController — 건축 진행률 자연스러운 보고]
- **파일**: build/BuildController.java
- **작업**: reportProgress() — 25%, 50%, 75%, 100% 시점에서 진행률 상태 코드. 과도한 보고 방지
- **상수**: `REPORT_MILESTONES = [0.25, 0.5, 0.75, 1.0]`
- **의존**: 052

### 107. [BuildController — 건축 시작 보고]
- **파일**: build/BuildController.java
- **작업**: 건축 시작 시 구조물 타입, 예상 블록 수, 예상 시간 상태 코드 발행
- **상수**: 없음
- **의존**: 052

### 108. [BuildController — 건축 완료 축하]
- **파일**: build/BuildController.java
- **작업**: 건축 완료 시 상태 코드 발행. BuildCelebration 연동
- **상수**: 없음
- **의존**: build/BuildCelebration

### 109. [BuildController — 건축 실수 시스템 (잘못된 블록)]
- **파일**: build/BuildController.java
- **작업**: tryMistake() — 2% 확률로 잘못된 블록 설치. 5틱 후 자동 감지 → 수정
- **상수**: `MISTAKE_CHANCE = 0.02`, `MISTAKE_DETECT_DELAY = 5`
- **의존**: 020

### 110. [BuildController — 건축 실수 수정]
- **파일**: build/BuildController.java
- **작업**: fixMistake(BlockPos pos, BlockState correct) — 잘못된 블록 파괴 → 올바른 블록 설치. 상태 코드 발행
- **상수**: 없음
- **의존**: 109

### 111. [BuildController — 건축 실수 반응]
- **파일**: build/BuildController.java
- **작업**: 실수 발생 시 MischiefController의 excuse 시스템 연동 (CODEX1). 상태 코드로 트리거
- **상수**: 없음
- **의존**: 109

### 112. [BuildController — 블록 설치 시 고개 움직임]
- **파일**: build/BuildController.java
- **작업**: 설치 전 대상 위치 lookAt. 자연스러운 고개 회전 (즉시 아닌 보간)
- **상수**: `HEAD_TURN_SPEED = 0.2`
- **의존**: 025

### 113. [BuildController — 높은 곳 건축 시 올라가기]
- **파일**: build/BuildController.java
- **작업**: 설치 높이 > 현재 위치 + 2이면 스캐폴딩 또는 점프 경로 계산
- **상수**: `MAX_REACH_HEIGHT = 2`
- **의존**: 054

### 114. [BuildController — 건축 중 체력 확인]
- **파일**: build/BuildController.java
- **작업**: 체력 30% 이하 시 건축 일시정지. 음식 섭취 또는 안전 이동
- **상수**: `BUILD_HEALTH_THRESHOLD = 0.3`
- **의존**: 058

### 115. [BuildController — 야간 건축 횃불 설치]
- **파일**: build/BuildController.java
- **작업**: 밤에 건축 시 자동 횃불 설치. 밝기 8 이하 지점에 횃불 배치
- **상수**: `BUILD_LIGHT_THRESHOLD = 8`
- **의존**: F섹션 횃불 설치

### 116. [BuildController — 비/천둥 시 건축 주의]
- **파일**: build/BuildController.java
- **작업**: 천둥 시 높은 곳 건축 위험. 낙뢰 위험 경고 상태 코드
- **상수**: `THUNDER_BUILD_HEIGHT_RISK = 80`
- **의존**: 058

### 117. [BuildController — 건축 스타일 일관성]
- **파일**: build/BuildController.java
- **작업**: checkStyleConsistency(BlockState placed, MaterialPalette palette) — 설치 블록이 팔레트에 맞는지 확인
- **상수**: 없음
- **의존**: build/MaterialPalette

### 118. [BuildController — 대칭 검증]
- **파일**: build/BuildController.java
- **작업**: checkSymmetry(BuildingData) — 건축물 대칭성 검증. 비대칭이면 수정 큐 추가
- **상수**: `SYMMETRY_TOLERANCE = 1`
- **의존**: build/BuildQualityScorer

### 119. [BuildController — 내부 공간 확보]
- **파일**: build/BuildController.java
- **작업**: ensureInteriorSpace(BuildingData) — 건축 완료 후 내부 블록 잔여물 제거. 걸을 수 있는 공간 확보
- **상수**: `MIN_INTERIOR_HEIGHT = 3`
- **의존**: 없음

### 120. [BuildController — 지형 평탄화]
- **파일**: build/BuildController.java
- **작업**: flattenTerrain(BlockPos center, int radius) — 건축 전 지형 평탄화. 높은 곳 파괴, 낮은 곳 채우기
- **상수**: `FLATTEN_RADIUS = 3`
- **의존**: 001

### 121. [BuildController — 기초 공사]
- **파일**: build/BuildController.java
- **작업**: layFoundation(BuildingData) — 건축물 기초 층 설치. 조약돌/석재 자동 선택
- **상수**: `FOUNDATION_DEPTH = 1`
- **의존**: 020

### 122. [BuildController — 벽 건설 순서]
- **파일**: build/BuildController.java
- **작업**: 벽 건설 시 아래→위, 한 면씩 순서. 구조적 안정성 유지
- **상수**: 없음
- **의존**: 048

### 123. [BuildController — 지붕 건설 순서]
- **파일**: build/BuildController.java
- **작업**: 지붕은 벽 완료 후. 가장자리→중심 순서. 비를 피하도록 우선
- **상수**: 없음
- **의존**: 048

### 124. [BuildController — 출입구 설치]
- **파일**: build/BuildController.java
- **작업**: 문 설치 위치 자동 결정. 벽 중앙 하단. 플레이어 방향 기반
- **상수**: `DOOR_HEIGHT = 2`
- **의존**: 042

### 125. [BuildController — 창문 설치]
- **파일**: build/BuildController.java
- **작업**: 벽 중앙 높이에 유리 블록 설치. 방 크기에 비례한 창 크기
- **상수**: `WINDOW_HEIGHT_OFFSET = 2`
- **의존**: 020

### 126. [BuildController — 조명 자동 배치]
- **파일**: build/BuildController.java
- **작업**: 내부 밝기 계산 → 횃불/랜턴 배치 위치 결정. 5블록 간격
- **상수**: `LIGHT_SPACING = 5`
- **의존**: F섹션

### 127. [BuildController — 건축 큐 시각화 데이터]
- **파일**: build/BuildController.java
- **작업**: getQueueVisualization() — 남은 블록 위치 리스트 반환. 디버그/미리보기용
- **상수**: 없음
- **의존**: 020

### 128. [BuildController — 건축 예상 시간 계산]
- **파일**: build/BuildController.java
- **작업**: estimateTime() — 남은 블록 수 * PLACE_INTERVAL_TICKS로 예상 완료 시간 계산
- **상수**: 없음
- **의존**: 046, 052

### 129. [BuildController — 건축 히스토리]
- **파일**: build/BuildController.java
- **작업**: recordBuildHistory(BuildingData) — 완료된 건축물 정보 기록. 위치, 타입, 크기, 소요시간
- **상수**: `MAX_BUILD_HISTORY = 20`
- **의존**: 050

### 130. [BuildController — 건축 경험 학습]
- **파일**: build/BuildController.java
- **작업**: learnFromBuild(BuildingData, BuildQualityScore) — 건축 품질 점수 기반 학습. 다음 건축에 반영
- **상수**: 없음
- **의존**: build/BuildStyleLearner

### 131. [BuildController — 재건축 감지]
- **파일**: build/BuildController.java
- **작업**: detectRebuild(BlockPos pos) — 이전에 건축한 위치에 재건축 시 이전 설계 참조 제안
- **상수**: `REBUILD_DETECT_RADIUS = 8`
- **의존**: 129

### 132. [BuildController — 확장 건축 제안]
- **파일**: build/BuildController.java
- **작업**: suggestExpansion(BuildingData existing) — 기존 건물에 방 추가/확장 제안. 자율 행동용
- **상수**: 없음
- **의존**: build/BuildExpansionPlanner

### 133. [BuildController — 건축 인벤토리 관리]
- **파일**: build/BuildController.java
- **작업**: organizeForBuild(BuildingData) — 건축 시작 전 필요 재료 인벤 정리. 불필요 아이템 상자에 보관
- **상수**: 없음
- **의존**: 026

### 134. [BuildController — 재료 대체]
- **파일**: build/BuildController.java
- **작업**: findSubstitute(String blockId) — 지정 블록 없을 때 유사 블록 대체. 오크→자작나무 등
- **상수**: 없음
- **의존**: build/MaterialPalette

### 135. [BuildController — 건축 품질 자기 평가]
- **파일**: build/BuildController.java
- **작업**: selfEvaluate(BuildingData) — 완성 건축물 품질 점수 계산. 대칭성, 재료 일관성, 내부 공간
- **상수**: 없음
- **의존**: build/BuildQualityScorer

### 136. [BuildController — 건축 중 먹기]
- **파일**: build/BuildController.java
- **작업**: 장시간 건축 시 중간에 음식 섭취 행동. 30초마다 체력 체크
- **상수**: `BUILD_EAT_CHECK_INTERVAL = 600`
- **의존**: 114

### 137. [BuildController — 건축 물 근처 조심]
- **파일**: build/BuildController.java
- **작업**: 물 인접 건축 시 방수벽 우선 설치. 물 유입 방지
- **상수**: `WATER_CHECK_RADIUS = 2`
- **의존**: 037

### 138. [BuildController — 건축 중 아이템 줍기]
- **파일**: build/BuildController.java
- **작업**: 건축 중 인벤 부족 재료가 근처 드롭 아이템에 있으면 줍기 행동
- **상수**: `PICKUP_SCAN_RADIUS = 5.0`
- **의존**: 102

### 139. [BuildController — 다층 건축 엘리베이터]
- **파일**: build/BuildController.java
- **작업**: 2층 이상 건축 시 내부 계단/사다리 자동 설치. 이동 경로 확보
- **상수**: `MULTI_FLOOR_HEIGHT = 4`
- **의존**: 048

### 140. [BuildController — 건축 템플릿 저장]
- **파일**: build/BuildController.java
- **작업**: saveTemplate(BuildingData, String name) — 완성 건축물을 템플릿으로 저장. 재사용 가능
- **상수**: `MAX_TEMPLATES = 10`
- **의존**: build/StructureTemplate

### 141. [BuildController — 건축 템플릿 로드]
- **파일**: build/BuildController.java
- **작업**: loadTemplate(String name) → Optional<BuildingData> — 저장된 템플릿 로드
- **상수**: 없음
- **의존**: 140

### 142. [BuildController — 건축 방향 자동 결정]
- **파일**: build/BuildController.java
- **작업**: determineBuildDirection(BlockPos pos) — 플레이어 위치 기준 건축 방향 자동 결정. 입구가 플레이어 향
- **상수**: 없음
- **의존**: build/BuildOrientationPolicy

### 143. [BuildController — 건축 NBT 직렬화 강화]
- **파일**: build/BuildController.java
- **작업**: writeNbt/readNbt 강화 — 현재 건축 큐, 진행도, 일시정지 상태, 실수 기록 직렬화
- **상수**: 없음
- **의존**: 020

### 144. [BuildController — 건축 지형 적응]
- **파일**: build/BuildController.java
- **작업**: adaptToTerrain(BuildingData, TerrainScanner) — 경사면에 건축 시 자동 높이 조절
- **상수**: `MAX_TERRAIN_ADAPT = 3`
- **의존**: build/TerrainScanner

### 145. [BuildController — 건축 큐 최적화]
- **파일**: build/BuildController.java
- **작업**: optimizeQueue() — 이동 거리 최소화, 구조적 순서 유지, 위험 영역 후순위 정렬
- **상수**: 없음
- **의존**: 028, 048

### 146. [BuildController — 건축 중 대화 감소]
- **파일**: build/BuildController.java
- **작업**: 건축 집중 모드 시 자발적 대화 빈도 감소 플래그. 상태 코드 발행
- **상수**: `BUILD_FOCUS_TALK_MULT = 0.3`
- **의존**: 없음

### 147. [BuildController — 건축 소음 제한 (워든 지역)]
- **파일**: build/BuildController.java
- **작업**: Deep Dark 바이옴 감지 시 건축 속도 감소 (소음 최소화)
- **상수**: `DEEP_DARK_BUILD_SPEED = 0.3`
- **의존**: 046

### 148. [BuildController — 건축 통계 리포트]
- **파일**: build/BuildController.java
- **작업**: getBuildReport() — 현재 건축 상태, 진행률, 재료, 실수 수, 예상 시간 문자열 반환
- **상수**: 없음
- **의존**: 052, 128

### 149. [건축 리얼리즘 통합 테스트]
- **파일**: build/BuildController.java
- **작업**: selfTest() — 블록 설치 순서, 재료 확인, 실수, 진행률, NBT 파이프라인 검증
- **상수**: 없음
- **의존**: 101-148

### 150. [건축 리얼리즘 디버그 커맨드]
- **파일**: build/BuildController.java
- **작업**: getDebugInfo() — 현재 건축 큐 크기, 다음 블록, 재료 상태, 일시정지 여부 반환
- **상수**: 없음
- **의존**: 020

---

## D. 채굴 리얼리즘 (151-200)

### 151. [DigController — 광맥 감지]
- **파일**: build/DigController.java
- **작업**: detectVein(BlockPos pos) — 인접 6방향 + 대각선 스캔. 같은 광물 블록 그룹 감지
- **상수**: `MAX_VEIN_SCAN = 20`
- **의존**: build/VeinTracker

### 152. [DigController — 광맥 따라 캐기]
- **파일**: build/DigController.java
- **작업**: mineVein(List<BlockPos> veinBlocks) — 광맥 블록 리스트 받아 순서대로 채굴. 가까운 순 정렬
- **상수**: 없음
- **의존**: 151

### 153. [VeinTracker — 광맥 크기 추적]
- **파일**: build/VeinTracker.java
- **작업**: trackVein(BlockPos start) — 광맥 발견 시 전체 크기 추적. 채굴 진행도 관리
- **상수**: `MAX_VEIN_SIZE = 64`
- **의존**: 없음

### 154. [VeinTracker — 광맥 완료 감지]
- **파일**: build/VeinTracker.java
- **작업**: isVeinComplete() — 광맥 모든 블록 채굴 완료 감지. 상태 코드 발행
- **상수**: 없음
- **의존**: 153

### 155. [DigController — 채굴 중 주변 확인 (5틱)]
- **파일**: build/DigController.java
- **작업**: scanDuringMining() — 5틱마다 주변 스캔. 적대몹, 용암, 물, 빈 공간 감지
- **상수**: `MINING_SCAN_INTERVAL = 5`, `MINING_SCAN_RADIUS = 8.0`
- **의존**: 없음

### 156. [DigController — 용암 감지 경고]
- **파일**: build/DigController.java
- **작업**: 채굴 대상 뒤 용암 감지 시 채굴 중단 + 경고 상태 코드. 후퇴
- **상수**: `LAVA_DANGER_DIST = 2`
- **의존**: 155

### 157. [DigController — 물 감지 대응]
- **파일**: build/DigController.java
- **작업**: 물 감지 시 차단 블록 준비. 물 유입 방지 전략
- **상수**: 없음
- **의존**: 155

### 158. [DigController — 빈 공간(동굴) 감지]
- **파일**: build/DigController.java
- **작업**: 채굴 중 동굴 발견 시 보고 상태 코드. 위험 평가 후 계속/중단 결정
- **상수**: `CAVE_AIR_THRESHOLD = 5`
- **의존**: 155

### 159. [DigController — 적대몹 감지 채굴 중단]
- **파일**: build/DigController.java
- **작업**: 채굴 중 적대몹 감지 시 자동 중단. 전투 모드 전환 상태 코드
- **상수**: `MOB_DETECT_RADIUS = 12.0`
- **의존**: 155

### 160. [DigController — 도구 교체 모션]
- **파일**: build/DigController.java
- **작업**: 도구 교체 시 2틱 교체 애니메이션 딜레이. 즉시 교체 방지
- **상수**: `TOOL_SWAP_DELAY = 2`
- **의존**: 033

### 161. [DigController — 최적 도구 자동 선택]
- **파일**: build/DigController.java
- **작업**: selectBestTool(BlockState target) — 대상 블록에 최적 도구 자동 선택. 곡괭이/도끼/삽 등
- **상수**: 없음
- **의존**: 003

### 162. [DigController — 도구 인챈트 우선순위]
- **파일**: build/DigController.java
- **작업**: 같은 타입 도구 중 인챈트 좋은 것 우선. Fortune > Efficiency > 무인챈트
- **상수**: 없음
- **의존**: 161

### 163. [DigController — 채굴 진행 보고 (자연스러운)]
- **파일**: build/DigController.java
- **작업**: 광맥 25%, 50%, 75%, 100% 채굴 시 진행 상태 코드. 광물 수량 포함
- **상수**: `MINE_REPORT_MILESTONES = [0.25, 0.5, 0.75, 1.0]`
- **의존**: 153

### 164. [DigController — 채굴 시작 보고]
- **파일**: build/DigController.java
- **작업**: 채굴 시작 시 대상 광물, 예상 크기, 사용 도구 상태 코드 발행
- **상수**: 없음
- **의존**: 151

### 165. [DigController — 채굴 완료 요약]
- **파일**: build/DigController.java
- **작업**: 광맥 완료 시 총 획득 아이템, 소요 시간, 도구 내구도 소모 요약 상태 코드
- **상수**: 없음
- **의존**: 154

### 166. [DigController — 희귀 광물 흥분 반응]
- **파일**: build/DigController.java
- **작업**: 다이아/에메랄드/네더라이트 발견 시 특별 상태 코드 발행. 감정 EXCITED 트리거
- **상수**: 없음
- **의존**: 151

### 167. [DigController — 채굴 경로 최적화]
- **파일**: build/DigController.java
- **작업**: optimizeMiningPath(List<BlockPos> targets) — 채굴 대상 리스트를 이동 최소화 순서로 정렬
- **상수**: 없음
- **의존**: 031

### 168. [DigController — 스트립 마이닝 패턴]
- **파일**: build/DigController.java
- **작업**: stripMine(Direction dir, int length) — 직선 터널 채굴. 2x1 터널, 지정 길이
- **상수**: `STRIP_MINE_HEIGHT = 2`, `STRIP_MINE_WIDTH = 1`
- **의존**: build/MiningPatternSelector

### 169. [DigController — 브랜치 마이닝 패턴]
- **파일**: build/DigController.java
- **작업**: branchMine(BlockPos center) — 중앙 터널에서 양옆 3블록 간격 분기 터널
- **상수**: `BRANCH_SPACING = 3`, `BRANCH_LENGTH = 16`
- **의존**: 168

### 170. [DigController — 채굴 깊이 최적화]
- **파일**: build/DigController.java
- **작업**: getOptimalDepth(String oreType) — 광물별 최적 채굴 깊이. 다이아 Y=-59~-64
- **상수**: `DIAMOND_OPTIMAL_Y = -59`, `IRON_OPTIMAL_Y = 16`, `GOLD_OPTIMAL_Y = -16`
- **의존**: build/OreDepthOptimizer

### 171. [DigController — 채굴 중 횃불 설치]
- **파일**: build/DigController.java
- **작업**: 터널 채굴 중 8블록 간격 횃불 설치. 밝기 기반 자동 판단
- **상수**: `TORCH_INTERVAL = 8`
- **의존**: F섹션 횃불

### 172. [DigController — 채굴 중 물/용암 차단]
- **파일**: build/DigController.java
- **작업**: 물/용암 유입 감지 시 즉시 조약돌로 차단. 인벤에서 차단 블록 사용
- **상수**: 없음
- **의존**: 157

### 173. [DigController — 채굴 중 낙하 방지]
- **파일**: build/DigController.java
- **작업**: 아래 채굴 시 발 아래 빈 공간 감지 → 사다리/블록 설치 후 하강
- **상수**: `FALL_CHECK_DEPTH = 3`
- **의존**: 155

### 174. [DigController — 채굴 중 산소 관리 (수중)]
- **파일**: build/DigController.java
- **작업**: 수중 채굴 시 에어 포켓 만들기. 문/표지판으로 공기 확보
- **상수**: `AIR_POCKET_INTERVAL = 10`
- **의존**: 014

### 175. [DigController — 채굴 귀환 경로]
- **파일**: build/DigController.java
- **작업**: 채굴 완료 후 입구까지 귀환 경로 계산. 이전 이동 경로 역추적
- **상수**: `MAX_RETURN_PATH = 200`
- **의존**: build/CaveWaypointSystem

### 176. [DigController — 채굴 인벤 풀 처리]
- **파일**: build/DigController.java
- **작업**: 인벤 풀 시 불필요 아이템(조약돌, 흙) 버리기 또는 상자 설치 + 보관
- **상수**: `INV_FULL_THRESHOLD = 0.9`
- **의존**: 없음

### 177. [DigController — 채굴 피로 시스템]
- **파일**: build/DigController.java
- **작업**: 장시간 채굴 시 속도 미세 감소. 10분 채굴 후 5% 감소. 최대 20% 감소
- **상수**: `FATIGUE_START_TICKS = 12000`, `FATIGUE_PER_INTERVAL = 0.05`, `MAX_FATIGUE = 0.2`
- **의존**: 003

### 178. [DigController — 채굴 휴식]
- **파일**: build/DigController.java
- **작업**: 피로 누적 시 5초 휴식 행동. 음식 섭취. 피로 리셋
- **상수**: `REST_DURATION_TICKS = 100`, `REST_FATIGUE_RESET = 0.0`
- **의존**: 177

### 179. [DigController — 채굴 중 음식 섭취]
- **파일**: build/DigController.java
- **작업**: 체력 낮으면 채굴 일시 중단 + 음식 섭취. 인벤 음식 확인
- **상수**: `MINING_EAT_HP_THRESHOLD = 0.5`
- **의존**: 178

### 180. [DigController — 위험 광물 특수 처리]
- **파일**: build/DigController.java
- **작업**: TNT, 스포너 인접 블록 채굴 시 특수 주의. 스포너는 채굴 전 확인
- **상수**: `SPAWNER_WARN_RADIUS = 3`
- **의존**: 155

### 181. [DigController — 네더 채굴 특수 규칙]
- **파일**: build/DigController.java
- **작업**: 네더 차원에서 위로 채굴 금지(베드록 위 용암 바다). 옆으로만 채굴
- **상수**: `NETHER_CEILING_Y = 120`
- **의존**: 155

### 182. [DigController — 엔드 채굴 특수 규칙]
- **파일**: build/DigController.java
- **작업**: 엔드 차원에서 가장자리 채굴 금지(보이드 낙하). 안전 거리 유지
- **상수**: `END_EDGE_SAFETY = 3`
- **의존**: 155

### 183. [DigController — 채굴 소리 기반 광물 감지]
- **파일**: build/DigController.java
- **작업**: 채굴 중 인접 블록 타입 확인하여 광물 존재 알림. 벽 너머 광물 감지
- **상수**: `ADJACENT_SCAN_DEPTH = 2`
- **의존**: 151

### 184. [DigController — 채굴 효율 통계]
- **파일**: build/DigController.java
- **작업**: getMiningEfficiency() — 블록당 평균 채굴 시간, 시간당 광물 획득량, 도구 효율 통계
- **상수**: 없음
- **의존**: 049

### 185. [DigController — 연속 채굴 세션 관리]
- **파일**: build/DigController.java
- **작업**: MiningSession 내부 클래스. 시작/종료 시간, 획득 아이템, 사용 도구, 위험 이벤트 기록
- **상수**: 없음
- **의존**: 049

### 186. [DigController — 채굴 세션 요약 리포트]
- **파일**: build/DigController.java
- **작업**: getSessionReport() — 현재 세션 요약. 시간, 블록 수, 광물, 위험, 효율 문자열 반환
- **상수**: 없음
- **의존**: 185

### 187. [DigController — 채굴 학습]
- **파일**: build/DigController.java
- **작업**: learnMiningPattern() — 성공적인 채굴 패턴(깊이, 방향, 도구) 기억. 다음 채굴에 적용
- **상수**: 없음
- **의존**: memory/MemorySystem

### 188. [DigController — 광물 가치 우선순위]
- **파일**: build/DigController.java
- **작업**: getOrePriority(Block block) — 광물별 채굴 우선순위. 다이아>에메랄드>금>철>석탄
- **상수**: `DIAMOND_PRIORITY = 1.0`, `EMERALD_PRIORITY = 0.9`, `GOLD_PRIORITY = 0.7`, `IRON_PRIORITY = 0.5`
- **의존**: 없음

### 189. [DigController — 다중 광맥 처리]
- **파일**: build/DigController.java
- **작업**: 여러 광맥 동시 감지 시 우선순위 높은 것 먼저 채굴. 나머지 큐에 보관
- **상수**: 없음
- **의존**: 151, 188

### 190. [DigController — 채굴 중 경험치 오브 수집]
- **파일**: build/DigController.java
- **작업**: 광물 채굴 시 경험치 오브 드롭 인지. 가까이 이동하여 수집 보장
- **상수**: `XP_COLLECT_RADIUS = 3.0`
- **의존**: 010

### 191. [DigController — 채굴 정리 (조약돌 처리)]
- **파일**: build/DigController.java
- **작업**: 조약돌/자갈 등 부산물 처리 정책. 버리기/보관/무시 설정 가능
- **상수**: `COBBLE_KEEP_STACK = 64`
- **의존**: 176

### 192. [DigController — 채굴 안전 점수]
- **파일**: build/DigController.java
- **작업**: getSafetyScore(BlockPos) — 현재 위치 안전 점수. 용암/물/몹/높이 기반 0.0~1.0
- **상수**: 없음
- **의존**: build/MiningSafetyGuard

### 193. [DigController — 안전 점수 기반 속도 조절]
- **파일**: build/DigController.java
- **작업**: 안전 점수 낮으면 채굴 속도 감소. 더 자주 주변 확인
- **상수**: `DANGER_SPEED_MULT = 0.7`, `DANGER_SCAN_MULT = 2.0`
- **의존**: 192

### 194. [DigController — 채굴 중 체력 감시]
- **파일**: build/DigController.java
- **작업**: 체력 20% 이하 시 즉시 채굴 중단. 안전 위치로 이동
- **상수**: `CRITICAL_HP_THRESHOLD = 0.2`
- **의존**: 155

### 195. [DigController — 채굴 포기 조건]
- **파일**: build/DigController.java
- **작업**: shouldAbandon() — 도구 없음, 체력 위험, 인벤 풀, 위험 과다 시 채굴 포기 판단
- **상수**: 없음
- **의존**: 194, 176, 032

### 196. [DigController — 채굴 NBT 직렬화 강화]
- **파일**: build/DigController.java
- **작업**: writeNbt/readNbt 강화 — 현재 광맥, 채굴 세션, 피로, 학습 데이터 직렬화
- **상수**: 없음
- **의존**: 045

### 197. [DigController — 채굴 컨텍스트 LLM 주입]
- **파일**: build/DigController.java
- **작업**: buildMiningContext() — 현재 채굴 상태/성과/위험을 LLM 프롬프트 컨텍스트 문자열로 변환
- **상수**: 없음
- **의존**: 186

### 198. [DigController — 채굴 통계 리포트]
- **파일**: build/DigController.java
- **작업**: getMiningReport() — 누적 채굴 통계. 총 블록, 광물별 획득량, 평균 효율, 위험 횟수
- **상수**: 없음
- **의존**: build/MiningStatisticsTracker

### 199. [채굴 리얼리즘 통합 테스트]
- **파일**: build/DigController.java
- **작업**: selfTest() — 광맥 감지, 도구 선택, 안전 체크, 보고, NBT 파이프라인 검증
- **상수**: 없음
- **의존**: 151-198

### 200. [채굴 리얼리즘 디버그 커맨드]
- **파일**: build/DigController.java
- **작업**: getDebugInfo() — 현재 채굴 대상, 광맥 크기, 도구, 피로, 안전 점수 정보 반환
- **상수**: 없음
- **의존**: 151

---

## E. 수집 리얼리즘 (201-240)

### 201. [GatherController — 아이템 줍기 걸어가기]
- **파일**: gather/GatherController.java
- **작업**: 아이템 엔티티 감지 시 해당 위치로 pathfind 이동. 텔레포트 아닌 실제 걷기
- **상수**: `ITEM_DETECT_RADIUS = 8.0`
- **의존**: 없음

### 202. [GatherController — 아이템 줍기 우선순위]
- **파일**: gather/GatherController.java
- **작업**: 여러 아이템 드롭 시 가치 높은 것 우선 줍기. 다이아>금>철>기타
- **상수**: 없음
- **의존**: 201

### 203. [GatherController — 아이템 줍기 범위 제한]
- **파일**: gather/GatherController.java
- **작업**: 플레이어 20블록 이내 아이템만 줍기. 너무 멀리 가지 않음
- **상수**: `MAX_PICKUP_DIST_FROM_PLAYER = 20.0`
- **의존**: 201

### 204. [GatherController — 아이템 줍기 swingHand]
- **파일**: gather/GatherController.java
- **작업**: 아이템 줍는 순간 swingHand 애니메이션. 자연스러운 줍기 모션
- **상수**: 없음
- **의존**: 201

### 205. [GatherController — 줍기 쿨다운]
- **파일**: gather/GatherController.java
- **작업**: 아이템 줍기 사이 2틱 쿨다운. 한 번에 모든 아이템 흡수 방지
- **상수**: `PICKUP_COOLDOWN_TICKS = 2`
- **의존**: 201

### 206. [GatherController — 인벤토리 정리 행동]
- **파일**: gather/GatherController.java
- **작업**: organizeInventory() — 같은 아이템 스택 합치기, 도구/무기/음식/자재 분류 정렬
- **상수**: `ORGANIZE_INTERVAL = 6000`
- **의존**: 없음

### 207. [GatherController — 인벤 정리 시 동작]
- **파일**: gather/GatherController.java
- **작업**: 인벤 정리 중 약간의 멈춤 (5틱). 정리 중임을 나타내는 행동
- **상수**: `ORGANIZE_PAUSE_TICKS = 5`
- **의존**: 206

### 208. [GatherController — 불필요 아이템 판별]
- **파일**: gather/GatherController.java
- **작업**: isJunkItem(ItemStack) — 흙, 자갈, 씨앗(과잉) 등 불필요 아이템 판별. 교육 데이터 참조
- **상수**: `JUNK_ITEM_THRESHOLD = 128`
- **의존**: 206

### 209. [GatherController — 상자에 넣기 행동]
- **파일**: gather/GatherController.java
- **작업**: storeInChest(BlockPos chestPos) — 상자 위치로 이동 → 상자 열기 → 아이템 넣기 → 닫기
- **상수**: `CHEST_INTERACT_RANGE = 4.0`
- **의존**: 없음

### 210. [GatherController — 상자 탐색]
- **파일**: gather/GatherController.java
- **작업**: findNearestChest(BlockPos from, int radius) — 근처 상자 탐색. 빈 슬롯 있는 상자 우선
- **상수**: `CHEST_SEARCH_RADIUS = 16`
- **의존**: 209

### 211. [GatherController — 상자 내용물 기억]
- **파일**: gather/GatherController.java
- **작업**: rememberChestContent(BlockPos, List<ItemStack>) — 상자 내용 기억. 필요 아이템 찾을 때 참조
- **상수**: `MAX_CHEST_MEMORIES = 20`
- **의존**: memory/MemorySystem

### 212. [GatherController — 상자에서 꺼내기]
- **파일**: gather/GatherController.java
- **작업**: retrieveFromChest(BlockPos, String itemId) — 필요 아이템을 기억된 상자에서 꺼내기
- **상수**: 없음
- **의존**: 211

### 213. [GatherController — 플레이어에게 전달]
- **파일**: gather/GatherController.java
- **작업**: giveToPlayer(ItemStack) — 플레이어 근처로 이동 → 아이템 드롭. 2블록 거리에서
- **상수**: `GIVE_DISTANCE = 2.0`
- **의존**: 없음

### 214. [GatherController — 전달 시 swingHand]
- **파일**: gather/GatherController.java
- **작업**: 아이템 전달 시 swingHand 애니메이션. 건네주는 모션
- **상수**: 없음
- **의존**: 213

### 215. [GatherController — 전달 실패 재시도]
- **파일**: gather/GatherController.java
- **작업**: 플레이어 인벤 풀이면 전달 실패. 3초 후 재시도. 3회 실패 시 바닥에 드롭
- **상수**: `GIVE_RETRY_TICKS = 60`, `GIVE_MAX_RETRIES = 3`
- **의존**: 213

### 216. [GatherController — 수집 우선순위 교육 반영]
- **파일**: gather/GatherController.java
- **작업**: TeachingMemoryStore에서 수집 우선순위 로드. 교육된 아이템 우선/금지 반영
- **상수**: 없음
- **의존**: CODEX1 TeachingMemoryStore

### 217. [GatherController — 수집 대상 필터링]
- **파일**: gather/GatherController.java
- **작업**: shouldGather(ItemStack) — 인벤 상황, 교육 데이터, 현재 작업 기반 수집 여부 결정
- **상수**: 없음
- **의존**: 216

### 218. [GatherController — 자원 스캔]
- **파일**: gather/GatherController.java
- **작업**: scanResources(BlockPos center, int radius) — 주변 수집 가능 자원 스캔 (작물, 드롭, 블록)
- **상수**: `RESOURCE_SCAN_RADIUS = 16`
- **의존**: 없음

### 219. [GatherController — 작물 수확 행동]
- **파일**: gather/GatherController.java
- **작업**: harvestCrop(BlockPos) — 성숙 작물 수확. 블록 파괴 + 아이템 줍기 + 재파종
- **상수**: 없음
- **의존**: 201

### 220. [GatherController — 작물 수확 swingHand]
- **파일**: gather/GatherController.java
- **작업**: 수확 시 swingHand 애니메이션
- **상수**: 없음
- **의존**: 219

### 221. [GatherController — 나무 벌목 행동]
- **파일**: gather/GatherController.java
- **작업**: chopTree(BlockPos trunkBase) — 나무 줄기 아래→위 순서 벌목. 잎은 자연 소멸 대기
- **상수**: `MAX_TREE_HEIGHT = 30`
- **의존**: 001

### 222. [GatherController — 벌목 후 묘목 재식]
- **파일**: gather/GatherController.java
- **작업**: 벌목 완료 후 인벤에 묘목 있으면 자동 재식
- **상수**: 없음
- **의존**: 221

### 223. [GatherController — 꽃/풀 수집]
- **파일**: gather/GatherController.java
- **작업**: 염료용 꽃, 키 큰 풀 등 수집. 필요 시에만 (인벤 여유 + 교육 데이터)
- **상수**: 없음
- **의존**: 217

### 224. [GatherController — 수집 경로 최적화]
- **파일**: gather/GatherController.java
- **작업**: optimizeGatherPath(List<BlockPos> targets) — 여러 수집 대상 이동 최소화 순서 정렬
- **상수**: 없음
- **의존**: 218

### 225. [GatherController — 수집 중 위험 감지]
- **파일**: gather/GatherController.java
- **작업**: 수집 이동 중 적대몹 감지 시 중단. 전투 또는 회피 판단
- **상수**: `GATHER_DANGER_RADIUS = 12.0`
- **의존**: 없음

### 226. [GatherController — 수집 보고]
- **파일**: gather/GatherController.java
- **작업**: 수집 완료 시 획득 아이템 목록 상태 코드 발행. 요약 형태
- **상수**: 없음
- **의존**: 없음

### 227. [GatherController — 수집 인벤 풀 처리]
- **파일**: gather/GatherController.java
- **작업**: 수집 중 인벤 풀 시 가장 가까운 상자에 보관 후 계속 수집
- **상수**: 없음
- **의존**: 209, 210

### 228. [GatherController — 수집 중 플레이어 거리 유지]
- **파일**: gather/GatherController.java
- **작업**: 수집 이동 시 플레이어 30블록 이내 유지. 초과 시 수집 중단 귀환
- **상수**: `MAX_GATHER_RANGE = 30.0`
- **의존**: 없음

### 229. [GatherController — 경험치 오브 수집]
- **파일**: gather/GatherController.java
- **작업**: 근처 경험치 오브 감지 시 이동하여 수집. 플레이어에게 양보 (플레이어 가까우면 스킵)
- **상수**: `XP_ORB_RADIUS = 5.0`, `PLAYER_XP_PRIORITY_DIST = 3.0`
- **의존**: 201

### 230. [GatherController — 수집 통계]
- **파일**: gather/GatherController.java
- **작업**: getGatherStats() — 총 수집 아이템 수, 타입별 카운트, 상자 보관 횟수 통계
- **상수**: 없음
- **의존**: 없음

### 231. [GatherController — 수집 NBT 직렬화]
- **파일**: gather/GatherController.java
- **작업**: writeNbt/readNbt — 상자 기억, 수집 통계, 교육 반영 우선순위 직렬화
- **상수**: 없음
- **의존**: 211

### 232. [GatherController — 수집 학습]
- **파일**: gather/GatherController.java
- **작업**: 수집 패턴 학습. 자주 사용되는 아이템 우선순위 자동 상향
- **상수**: 없음
- **의존**: memory/MemorySystem

### 233. [GatherController — 자동 분류 상자]
- **파일**: gather/GatherController.java
- **작업**: 여러 상자에 카테고리별 분류 보관. 광물 상자, 음식 상자, 건축 상자 등
- **상수**: `MAX_CATEGORY_CHESTS = 5`
- **의존**: 209

### 234. [GatherController — 아이템 교환 제안]
- **파일**: gather/GatherController.java
- **작업**: 플레이어 필요 아이템 감지 시 자발적 전달 제안. 상태 코드 발행
- **상수**: 없음
- **의존**: 213

### 235. [GatherController — 수집 중 음식 섭취]
- **파일**: gather/GatherController.java
- **작업**: 수집 중 체력 낮으면 음식 섭취 후 계속
- **상수**: `GATHER_EAT_HP = 0.5`
- **의존**: 없음

### 236. [GatherController — 수집 컨텍스트 LLM 주입]
- **파일**: gather/GatherController.java
- **작업**: buildGatherContext() — 현재 수집 상태/인벤을 LLM 프롬프트 컨텍스트 문자열로 변환
- **상수**: 없음
- **의존**: 230

### 237. [GatherController — 수집 일시정지/재개]
- **파일**: gather/GatherController.java
- **작업**: pauseGather/resumeGather — 전투/위험 시 수집 일시정지, 안전 시 재개
- **상수**: 없음
- **의존**: 225

### 238. [GatherController — 수집 리포트]
- **파일**: gather/GatherController.java
- **작업**: getGatherReport() — 현재 수집 상태, 대상, 인벤 여유, 통계 문자열 반환
- **상수**: 없음
- **의존**: 230

### 239. [수집 리얼리즘 통합 테스트]
- **파일**: gather/GatherController.java
- **작업**: selfTest() — 아이템 줍기, 상자 보관, 전달, 인벤 정리, NBT 파이프라인 검증
- **상수**: 없음
- **의존**: 201-238

### 240. [수집 리얼리즘 디버그 커맨드]
- **파일**: gather/GatherController.java
- **작업**: getDebugInfo() — 수집 상태, 감지 아이템, 상자 기억, 우선순위 정보 반환
- **상수**: 없음
- **의존**: 201

---

## F. 횃불 실제 설치 (241-260)

### 241. [TorchPlacer 골격]
- **파일**: build/TorchPlacer.java
- **작업**: 새 클래스(또는 기존 파일). placeTorch(BlockPos pos) — world.setBlockState(pos, Blocks.TORCH.getDefaultState()) 실제 호출
- **상수**: 없음
- **의존**: 없음

### 242. [TorchPlacer — 벽 횃불 설치]
- **파일**: build/TorchPlacer.java
- **작업**: placeWallTorch(BlockPos pos, Direction face) — Blocks.WALL_TORCH 방향별 설치. 벽면 감지
- **상수**: 없음
- **의존**: 241

### 243. [TorchPlacer — 설치 가능 위치 확인]
- **파일**: build/TorchPlacer.java
- **작업**: canPlace(BlockPos pos) — 아래 블록 고체, 현재 위치 공기/물 확인. 벽 횃불은 벽면 확인
- **상수**: 없음
- **의존**: 241

### 244. [TorchPlacer — 인벤토리 횃불 확인]
- **파일**: build/TorchPlacer.java
- **작업**: hasTorches() — 인벤에 횃불 수량 확인. 없으면 설치 불가 상태 코드
- **상수**: `MIN_TORCH_RESERVE = 1`
- **의존**: 241

### 245. [TorchPlacer — 인벤토리 횃불 차감]
- **파일**: build/TorchPlacer.java
- **작업**: 횃불 설치 성공 시 인벤에서 1개 차감
- **상수**: 없음
- **의존**: 244

### 246. [TorchPlacer — 어두운 곳 감지]
- **파일**: build/TorchPlacer.java
- **작업**: isDark(BlockPos pos) — 밝기 레벨 7 이하면 어두움 판정. 몹 스폰 가능
- **상수**: `DARK_LIGHT_LEVEL = 7`
- **의존**: 없음

### 247. [TorchPlacer — 자동 설치 트리거]
- **파일**: build/TorchPlacer.java
- **작업**: autoPlaceTick(CompanionEntity) — 이동 중 발밑 밝기 확인 → 어두우면 자동 설치
- **상수**: `AUTO_PLACE_INTERVAL = 20`
- **의존**: 246

### 248. [TorchPlacer — 터널 간격 설치]
- **파일**: build/TorchPlacer.java
- **작업**: placeTunnelTorches(Direction dir, int spacing) — 터널 채굴 중 지정 간격으로 횃불 설치
- **상수**: `DEFAULT_TUNNEL_SPACING = 8`
- **의존**: 241

### 249. [TorchPlacer — 방 조명 설치]
- **파일**: build/TorchPlacer.java
- **작업**: lightRoom(BlockPos min, BlockPos max) — 방 내부 밝기 계산 후 필요 위치에 횃불 설치
- **상수**: `ROOM_LIGHT_TARGET = 10`
- **의존**: 246

### 250. [TorchPlacer — 외부 경계 횃불]
- **파일**: build/TorchPlacer.java
- **작업**: lightPerimeter(BlockPos center, int radius) — 건물/거점 외부 경계에 횃불 설치. 몹 스폰 방지
- **상수**: `PERIMETER_SPACING = 6`
- **의존**: 241

### 251. [TorchPlacer — swingHand 설치 모션]
- **파일**: build/TorchPlacer.java
- **작업**: 횃불 설치 시 swingHand 애니메이션
- **상수**: 없음
- **의존**: 241

### 252. [TorchPlacer — 횃불 설치 사운드]
- **파일**: build/TorchPlacer.java
- **작업**: 횃불 설치 시 블록 설치 사운드 재생
- **상수**: 없음
- **의존**: 241

### 253. [TorchPlacer — 횃불 부족 경고]
- **파일**: build/TorchPlacer.java
- **작업**: 횃불 5개 이하 시 경고 상태 코드. 횃불 제작 제안
- **상수**: `TORCH_LOW_WARNING = 5`
- **의존**: 244

### 254. [TorchPlacer — 횃불 제작]
- **파일**: build/TorchPlacer.java
- **작업**: craftTorches() — 석탄+막대 인벤에 있으면 자동 제작. 작업대 불필요 (2x2)
- **상수**: `CRAFT_BATCH_SIZE = 4`
- **의존**: 253

### 255. [TorchPlacer — 설치 위치 최적화]
- **파일**: build/TorchPlacer.java
- **작업**: findBestTorchPos(BlockPos area) — 주변 밝기 맵 기반 최적 횃불 위치 계산
- **상수**: 없음
- **의존**: 246

### 256. [TorchPlacer — 기존 횃불 감지]
- **파일**: build/TorchPlacer.java
- **작업**: hasNearbyTorch(BlockPos pos, int radius) — 근처 이미 횃불 있으면 설치 스킵
- **상수**: `TORCH_DUPLICATE_RADIUS = 6`
- **의존**: 241

### 257. [TorchPlacer — NBT 직렬화]
- **파일**: build/TorchPlacer.java
- **작업**: writeNbt/readNbt — 마지막 설치 위치, 자동 설치 모드 ON/OFF 직렬화
- **상수**: 없음
- **의존**: 241

### 258. [TorchPlacer — 네더 소울 횃불]
- **파일**: build/TorchPlacer.java
- **작업**: 네더 차원에서 소울 횃불 우선 설치 (피글린 방지). 인벤 확인
- **상수**: 없음
- **의존**: 241

### 259. [횃불 설치 통합 테스트]
- **파일**: build/TorchPlacer.java
- **작업**: selfTest() — 밝기 감지, 위치 최적화, 인벤 확인, 실제 설치 파이프라인 검증
- **상수**: 없음
- **의존**: 241-258

### 260. [횃불 설치 디버그 커맨드]
- **파일**: build/TorchPlacer.java
- **작업**: getDebugInfo() — 횃불 인벤 수량, 자동 모드, 마지막 설치 위치, 주변 밝기 정보 반환
- **상수**: 없음
- **의존**: 241

---

## G. 메모리 장기 목표 지원 (261-300)

### 261. [LongTermGoalStore 골격]
- **파일**: memory/LongTermGoalStore.java
- **작업**: 새 클래스. 장기 목표 데이터 저장/관리. addGoal(GoalEntry), getActiveGoals()
- **상수**: `MAX_ACTIVE_GOALS = 5`
- **의존**: 없음

### 262. [GoalEntry 레코드]
- **파일**: memory/LongTermGoalStore.java
- **작업**: 내부 레코드 — type(GEAR/BUILD/EXPLORE/RESOURCE/CUSTOM), description, progress, startTick, targetTick
- **상수**: 없음
- **의존**: 261

### 263. [GoalEntry — 다이아 풀셋 목표]
- **파일**: memory/LongTermGoalStore.java
- **작업**: createDiamondFullSet() — 다이아 투구/갑옷/레깅스/부츠 목표. 각 부위 진행도 추적
- **상수**: `DIAMOND_SET_PARTS = 4`
- **의존**: 262

### 264. [GoalEntry — 집 확장 목표]
- **파일**: memory/LongTermGoalStore.java
- **작업**: createHouseExpansion() — 기존 집에 방 추가 목표. 재료 수집 + 건축 진행도
- **상수**: 없음
- **의존**: 262

### 265. [GoalEntry — 네더 준비 목표]
- **파일**: memory/LongTermGoalStore.java
- **작업**: createNetherPrep() — 네더 진입 준비. 다이아 곡괭이, 흑요석 10개, 부싯돌, 음식
- **상수**: `OBSIDIAN_NEEDED = 10`
- **의존**: 262

### 266. [GoalEntry — 농장 확장 목표]
- **파일**: memory/LongTermGoalStore.java
- **작업**: createFarmExpansion() — 농장 크기 확장. 씨앗/작물 다양화. 진행도 추적
- **상수**: 없음
- **의존**: 262

### 267. [GoalEntry — 자원 비축 목표]
- **파일**: memory/LongTermGoalStore.java
- **작업**: createResourceStockpile(String resource, int amount) — 특정 자원 목표 수량 비축
- **상수**: 없음
- **의존**: 262

### 268. [GoalEntry — 탐험 목표]
- **파일**: memory/LongTermGoalStore.java
- **작업**: createExploration(String targetBiome) — 특정 바이옴 발견 목표. 이동 거리 추적
- **상수**: 없음
- **의존**: 262

### 269. [목표 진행도 업데이트]
- **파일**: memory/LongTermGoalStore.java
- **작업**: updateProgress(GoalEntry goal, double newProgress) — 진행도 업데이트. 이벤트 기반
- **상수**: 없음
- **의존**: 262

### 270. [목표 진행도 자동 감지]
- **파일**: memory/LongTermGoalStore.java
- **작업**: autoDetectProgress(CompanionEntity) — 인벤/건축/위치 기반 목표 진행도 자동 업데이트
- **상수**: `PROGRESS_CHECK_INTERVAL = 1200`
- **의존**: 269

### 271. [목표 달성 이벤트]
- **파일**: memory/LongTermGoalStore.java
- **작업**: checkCompletion() — 진행도 1.0 도달 시 달성 이벤트 발생. 상태 코드 발행
- **상수**: `COMPLETION_THRESHOLD = 1.0`
- **의존**: 269

### 272. [목표 달성 축하]
- **파일**: memory/LongTermGoalStore.java
- **작업**: celebrateCompletion(GoalEntry) — 달성 시 축하 상태 코드. 감정 EXCITED 트리거
- **상수**: 없음
- **의존**: 271

### 273. [새 목표 자동 설정]
- **파일**: memory/LongTermGoalStore.java
- **작업**: suggestNextGoal(CompanionEntity) — 달성 후 현재 상태 기반 다음 목표 제안
- **상수**: 없음
- **의존**: 271

### 274. [목표 변경 기록]
- **파일**: memory/LongTermGoalStore.java
- **작업**: recordGoalChange(GoalEntry, String changeType) — 추가/수정/포기/달성 변경 이력 기록
- **상수**: `MAX_HISTORY = 30`
- **의존**: 261

### 275. [목표 포기 판단]
- **파일**: memory/LongTermGoalStore.java
- **작업**: shouldAbandon(GoalEntry) — 진행도 0인 채 3일 경과 시 포기 제안. 플레이어 확인
- **상수**: `ABANDON_NO_PROGRESS_TICKS = 72000`
- **의존**: 262

### 276. [목표 우선순위 관리]
- **파일**: memory/LongTermGoalStore.java
- **작업**: prioritizeGoals(List<GoalEntry>) — 활성 목표 우선순위 정렬. 진행도 높은 것, 긴급한 것 우선
- **상수**: 없음
- **의존**: 261

### 277. [목표 기반 행동 제안]
- **파일**: memory/LongTermGoalStore.java
- **작업**: suggestAction(GoalEntry) → String — 목표 진행을 위한 다음 행동 제안 (채굴 가자, 자재 모으자)
- **상수**: 없음
- **의존**: 262

### 278. [목표 NBT 직렬화]
- **파일**: memory/LongTermGoalStore.java
- **작업**: writeNbt(NbtCompound) — 모든 활성/완료/포기 목표 NBT 저장
- **상수**: 없음
- **의존**: 261

### 279. [목표 NBT 역직렬화]
- **파일**: memory/LongTermGoalStore.java
- **작업**: readNbt(NbtCompound) — NBT에서 목표 데이터 로드. 안전한 파싱
- **상수**: 없음
- **의존**: 278

### 280. [교육 데이터 영구 저장 — MemorySystem 통합]
- **파일**: memory/MemorySystem.java
- **작업**: persistTeachingData() — 교육 데이터를 MemorySystem NBT에 포함하여 영구 저장
- **상수**: 없음
- **의존**: 079

### 281. [교육 데이터 로드]
- **파일**: memory/MemorySystem.java
- **작업**: loadTeachingData() — NBT에서 교육 데이터 로드. TeachingMemoryStore 복원
- **상수**: 없음
- **의존**: 280

### 282. [목표 진행률 마일스톤 알림]
- **파일**: memory/LongTermGoalStore.java
- **작업**: 25%, 50%, 75% 마일스톤에서 상태 코드 발행. 동기부여 대화 트리거
- **상수**: `GOAL_MILESTONES = [0.25, 0.5, 0.75]`
- **의존**: 269

### 283. [목표 간 의존성]
- **파일**: memory/LongTermGoalStore.java
- **작업**: setDependency(GoalEntry goal, GoalEntry prerequisite) — 선행 목표 미완성이면 대기
- **상수**: 없음
- **의존**: 261

### 284. [목표 자동 생성 — 장비 기반]
- **파일**: memory/LongTermGoalStore.java
- **작업**: autoGoalFromGear(CompanionEntity) — 현재 장비 분석 → 업그레이드 목표 자동 생성
- **상수**: 없음
- **의존**: 273

### 285. [목표 자동 생성 — 건축 기반]
- **파일**: memory/LongTermGoalStore.java
- **작업**: autoGoalFromBuilds(CompanionEntity) — 건축 히스토리 분석 → 확장/수리 목표
- **상수**: 없음
- **의존**: 273

### 286. [목표 자동 생성 — 탐험 기반]
- **파일**: memory/LongTermGoalStore.java
- **작업**: autoGoalFromExploration(CompanionEntity) — 미방문 바이옴/구조물 목표
- **상수**: 없음
- **의존**: 273

### 287. [목표 충돌 해결]
- **파일**: memory/LongTermGoalStore.java
- **작업**: resolveConflict(GoalEntry a, GoalEntry b) — 자원 경쟁 목표 간 우선순위 결정
- **상수**: 없음
- **의존**: 276

### 288. [목표 LLM 컨텍스트 주입]
- **파일**: memory/LongTermGoalStore.java
- **작업**: buildGoalContext() — 활성 목표 목록 + 진행도를 LLM 시스템 프롬프트 컨텍스트로 변환
- **상수**: `MAX_GOAL_CONTEXT_LENGTH = 150`
- **의존**: 261

### 289. [목표 플레이어 동기화]
- **파일**: memory/LongTermGoalStore.java
- **작업**: syncWithPlayer(String playerGoal) — 플레이어가 명시한 목표를 동료 목표에 추가
- **상수**: 없음
- **의존**: 261

### 290. [목표 통계 리포트]
- **파일**: memory/LongTermGoalStore.java
- **작업**: getGoalReport() — 활성/완료/포기 목표 수, 평균 달성 시간, 성공률 문자열 반환
- **상수**: 없음
- **의존**: 274

### 291. [목표 달성 기념 기억]
- **파일**: memory/LongTermGoalStore.java
- **작업**: recordAchievement(GoalEntry) — 달성 목표를 MemorySystem에 중요 기억으로 저장
- **상수**: `ACHIEVEMENT_IMPORTANCE = 0.9`
- **의존**: memory/MemorySystem

### 292. [목표 진행 방해 감지]
- **파일**: memory/LongTermGoalStore.java
- **작업**: detectBlocker(GoalEntry) — 목표 진행 방해 요인 분석 (자원 부족, 위험, 도구 없음)
- **상수**: 없음
- **의존**: 270

### 293. [목표 대체 경로 탐색]
- **파일**: memory/LongTermGoalStore.java
- **작업**: findAlternativePath(GoalEntry) — 방해 시 대안 행동 제안
- **상수**: 없음
- **의존**: 292

### 294. [목표 기간 추정]
- **파일**: memory/LongTermGoalStore.java
- **작업**: estimateTimeToComplete(GoalEntry) — 현재 진행 속도 기반 완료 예상 시간 계산
- **상수**: `MIN_DATA_FOR_ESTIMATE = 3`
- **의존**: 269

### 295. [목표 CompanionBrain 연동]
- **파일**: memory/LongTermGoalStore.java
- **작업**: tick(CompanionEntity, long currentTick) — 주기적 진행도 확인 + 행동 제안 + 달성 확인
- **상수**: 없음
- **의존**: 261

### 296. [목표 커스텀 생성 (플레이어 입력)]
- **파일**: memory/LongTermGoalStore.java
- **작업**: createCustomGoal(String description) — 플레이어가 자유 텍스트로 목표 설정. LLM으로 파싱
- **상수**: 없음
- **의존**: 262

### 297. [목표 삭제/수정 명령]
- **파일**: memory/LongTermGoalStore.java
- **작업**: removeGoal(String goalId), modifyGoal(String goalId, String newTarget) — 목표 관리 명령
- **상수**: 없음
- **의존**: 261

### 298. [목표 목록 조회 명령]
- **파일**: memory/LongTermGoalStore.java
- **작업**: listGoals() — 현재 활성 목표 전체 목록. 진행도 포함 문자열 반환
- **상수**: 없음
- **의존**: 261

### 299. [장기 목표 통합 테스트]
- **파일**: memory/LongTermGoalStore.java
- **작업**: selfTest() — 목표 생성, 진행도, 달성, 포기, NBT 직렬화, 자동 생성 파이프라인 검증
- **상수**: 없음
- **의존**: 261-298

### 300. [장기 목표 디버그 커맨드]
- **파일**: memory/LongTermGoalStore.java
- **작업**: getDebugInfo() — 활성 목표, 진행도, 방해 요인, 예상 시간, 히스토리 정보 반환
- **상수**: 없음
- **의존**: 261

---

## H. 추가 기능 (301-330)

### 301. [CompanionInventoryHolder 인터페이스 골격]
- **파일**: build/CompanionInventoryHolder.java
- **작업**: 새 인터페이스 생성. Inventory 구현. 36슬롯(INVENTORY_SIZE) 정의. getStack(int slot), setStack(int slot, ItemStack), removeStack(int slot, int amount) 추상 메서드
- **상수**: INVENTORY_SIZE = 36
- **의존**: 없음

### 302. [CompanionInventoryHolder 기본 구현]
- **파일**: build/CompanionInventoryHolder.java
- **작업**: DefaultCompanionInventory 구현 클래스. DefaultedList<ItemStack> items 필드. size(), isEmpty(), canPlayerUse() 구현
- **상수**: 없음
- **의존**: 301

### 303. [아이템 삽입 메서드]
- **파일**: build/CompanionInventoryHolder.java
- **작업**: insertItem(ItemStack stack) — 빈 슬롯 또는 동일 아이템 스택에 삽입. 삽입 실패 시 남은 아이템 반환. 스택 크기 제한 준수
- **상수**: 없음
- **의존**: 302

### 304. [아이템 제거 메서드]
- **파일**: build/CompanionInventoryHolder.java
- **작업**: removeItem(Item item, int count) — 지정 아이템을 count만큼 제거. 여러 슬롯에서 순차 제거. 실제 제거 수 반환
- **상수**: 없음
- **의존**: 302

### 305. [아이템 이동 메서드]
- **파일**: build/CompanionInventoryHolder.java
- **작업**: moveItem(int fromSlot, int toSlot) — 슬롯 간 아이템 이동. 같은 아이템이면 병합. 다른 아이템이면 교환
- **상수**: 없음
- **의존**: 302

### 306. [인벤토리 NBT 직렬화 — 저장]
- **파일**: build/CompanionInventoryHolder.java
- **작업**: writeNbt(NbtCompound nbt) — 36슬롯 전체를 NbtList로 저장. 빈 슬롯 건너뛰기. 슬롯 인덱스 포함
- **상수**: NBT_KEY = "CompanionInventory"
- **의존**: 302

### 307. [인벤토리 NBT 직렬화 — 로드]
- **파일**: build/CompanionInventoryHolder.java
- **작업**: readNbt(NbtCompound nbt) — NBT에서 인벤토리 복원. 누락 슬롯 방어. 아이템 ID 변경 대응
- **상수**: 없음
- **의존**: 306

### 308. [인벤토리 변경 이벤트]
- **파일**: build/CompanionInventoryHolder.java
- **작업**: InventoryChangeListener 콜백 인터페이스. 아이템 추가/제거/이동 시 onInventoryChanged(int slot, ItemStack oldStack, ItemStack newStack) 호출
- **상수**: 없음
- **의존**: 302

### 309. [상자↔동료 인벤토리 이동]
- **파일**: build/CompanionInventoryHolder.java
- **작업**: transferToChest(Inventory chest) — 동료 인벤에서 상자로 아이템 이동. transferFromChest(Inventory chest) — 상자에서 동료로. 빈 슬롯 기준 이동
- **상수**: TRANSFER_RANGE = 3.0
- **의존**: 302, 303, 304

### 310. [최적 도구 자동 장착]
- **파일**: build/CompanionInventoryHolder.java
- **작업**: equipBestTool(BlockState targetBlock) — 인벤에서 대상 블록에 최적 도구 탐색. 도구 티어/인챈트 고려. 메인핸드에 장착
- **상수**: 없음
- **의존**: 302

### 311. [음식 자동 소비]
- **파일**: build/CompanionInventoryHolder.java
- **작업**: autoEat(float healthThreshold) — 체력이 임계값 이하 시 인벤에서 음식 탐색. 최적 음식(포만감 기준) 선택. 소비 애니메이션
- **상수**: AUTO_EAT_THRESHOLD = 0.5, EAT_DURATION_TICKS = 32
- **의존**: 302

### 312. [인벤토리 꽉 참 감지]
- **파일**: build/CompanionInventoryHolder.java
- **작업**: isInventoryFull() — 모든 슬롯 사용 중 여부. getEmptySlotCount() — 빈 슬롯 수. isFull 상태 변경 시 이벤트 발행
- **상수**: 없음
- **의존**: 302

### 313. [인벤토리 자동 정리]
- **파일**: build/CompanionInventoryHolder.java
- **작업**: autoOrganize() — 인벤토리 꽉 찼을 때 근처 상자 탐색(GatherController 연동). 불필요 아이템(조약돌 등) 우선 정리. 상자에 이동
- **상수**: CHEST_SCAN_RADIUS = 16.0, JUNK_PRIORITY_ITEMS = "cobblestone,dirt,gravel"
- **의존**: 309, 312

### 314. [인벤토리 요약 status code]
- **파일**: build/CompanionInventoryHolder.java
- **작업**: getInventorySummary() — 아이템 종류별 수량 요약. 빈 슬롯 수, 도구 내구도, 음식 보유량 포함. status code 반환
- **상수**: STATUS_PREFIX = "companion_inventory_"
- **의존**: 302

### 315. [인벤토리 CompanionEntity 연동]
- **파일**: build/CompanionInventoryHolder.java
- **작업**: CompanionEntity에 CompanionInventoryHolder 필드 추가 참조. getInventory() 접근자. writeCustomDataToNbt/readCustomDataFromNbt에서 인벤토리 직렬화 호출
- **상수**: 없음
- **의존**: 301-314

### 316. [메모리 통계 기록 — 채굴]
- **파일**: memory/MemorySystem.java
- **작업**: recordMiningStat(Block block, int count) — 채굴 통계를 MemorySystem에 기록. 블록별 누적 카운트. 일일 카운트 별도 추적
- **상수**: STAT_KEY_MINING = "mining_stats"
- **의존**: MemorySystem

### 317. [메모리 통계 기록 — 전투]
- **파일**: memory/MemorySystem.java
- **작업**: recordCombatStat(EntityType mob, boolean killed, double damageTaken) — 전투 통계 기록. 몹별 킬 수, 받은 피해 누적
- **상수**: STAT_KEY_COMBAT = "combat_stats"
- **의존**: MemorySystem

### 318. [메모리 통계 기록 — 건축]
- **파일**: memory/MemorySystem.java
- **작업**: recordBuildingStat(Block block, int count) — 건축 통계 기록. 블록별 설치 수 누적. 구조물 완성 이벤트 별도 기록
- **상수**: STAT_KEY_BUILDING = "building_stats"
- **의존**: MemorySystem

### 319. [일일 통계 집계]
- **파일**: memory/MemorySystem.java
- **작업**: aggregateDailyStats(long worldDay) — 일일 채굴/전투/건축 통계 합산. 일일 요약 생성. 이전 일일 데이터 보존
- **상수**: DAILY_AGGREGATE_INTERVAL = 24000, MAX_DAILY_HISTORY = 30
- **의존**: 316-318

### 320. [주간 통계 집계]
- **파일**: memory/MemorySystem.java
- **작업**: aggregateWeeklyStats() — 7일치 일일 통계 합산. 주간 트렌드(증가/감소) 계산. 주간 하이라이트 추출
- **상수**: WEEKLY_DAYS = 7, MAX_WEEKLY_HISTORY = 8
- **의존**: 319

### 321. [통계 NBT 직렬화 — 저장]
- **파일**: memory/MemorySystem.java
- **작업**: writeStatsNbt(NbtCompound nbt) — 채굴/전투/건축 통계 + 일일/주간 집계 데이터 NBT 저장
- **상수**: NBT_KEY = "MemoryStatistics"
- **의존**: 316-320

### 322. [통계 NBT 직렬화 — 로드]
- **파일**: memory/MemorySystem.java
- **작업**: readStatsNbt(NbtCompound nbt) — NBT에서 통계 복원. 누락 키 방어. 버전 마이그레이션 고려
- **상수**: 없음
- **의존**: 321

### 323. [통계 검색 API — 단일 조회]
- **파일**: memory/MemorySystem.java
- **작업**: getStat(String category, String key) — 특정 통계 값 조회. 없으면 0 반환. 카테고리: mining, combat, building
- **상수**: 없음
- **의존**: 316-318

### 324. [통계 검색 API — 랭킹 조회]
- **파일**: memory/MemorySystem.java
- **작업**: getTopStats(String category, int limit) — 카테고리별 상위 N개 통계 반환. 정렬된 리스트
- **상수**: DEFAULT_TOP_LIMIT = 5
- **의존**: 323

### 325. [통계 검색 API — 기간 조회]
- **파일**: memory/MemorySystem.java
- **작업**: getStatsForPeriod(String category, long fromDay, long toDay) — 기간별 통계 조회. 일일 집계 데이터 활용
- **상수**: 없음
- **의존**: 319, 323

### 326. [통계 검색 API — 트렌드 조회]
- **파일**: memory/MemorySystem.java
- **작업**: getStatTrend(String category, String key) — 최근 7일 트렌드 반환. INCREASING/DECREASING/STABLE enum
- **상수**: TREND_THRESHOLD = 0.1
- **의존**: 320, 323

### 327. [통계 status code 보고]
- **파일**: memory/MemorySystem.java
- **작업**: getMemoryStatsSummary() — 메모리 통계 요약 status code 반환. 오늘 하이라이트, 주간 트렌드 포함
- **상수**: STATUS_PREFIX = "memory_stats_"
- **의존**: 319, 320

### 328. [통계 기록 배선 — 채굴]
- **파일**: memory/MemorySystem.java
- **작업**: build/DigController에서 블록 파괴 시 recordMiningStat() 호출 지점 확인. 누락 시 배선 추가
- **상수**: 없음
- **의존**: 316

### 329. [통계 기록 배선 — 전투]
- **파일**: memory/MemorySystem.java
- **작업**: combat 시스템에서 킬/피해 이벤트 시 recordCombatStat() 호출 지점 확인. 누락 시 배선 추가
- **상수**: 없음
- **의존**: 317

### 330. [통계 기록 배선 — 건축]
- **파일**: memory/MemorySystem.java
- **작업**: build/PlaceController에서 블록 설치 시 recordBuildingStat() 호출 지점 확인. 누락 시 배선 추가
- **상수**: 없음
- **의존**: 318

---

## I. WOW 기능 (331-360)

### 331. [BuildObservationLearner 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/build/learning/BuildObservationLearner.java
- **작업**: BuildObservationLearner 클래스 생성. 플레이어 블록 설치 관찰 → 패턴 기록. 학습 데이터 구조 정의
- **상수**: OBSERVATION_RANGE = 16
- **의존**: 없음

### 332. [플레이어 설치 이벤트 감지]
- **파일**: src/main/java/dev/aicompanion/mod/build/learning/BuildObservationLearner.java
- **작업**: onBlockPlaced(BlockPos, BlockState) — 플레이어 블록 설치 시 호출. 설치 위치, 블록 종류, 시간 기록. 근처 블록 컨텍스트 수집
- **상수**: CONTEXT_RADIUS = 3
- **의존**: 331

### 333. [건축 패턴 분석]
- **파일**: src/main/java/dev/aicompanion/mod/build/learning/BuildObservationLearner.java
- **작업**: analyzePattern() — 누적된 설치 데이터에서 패턴 추출. 재료 빈도, 크기, 스타일(벽/기둥/지붕) 분류. 최소 20블록 이상 시 분석
- **상수**: MIN_BLOCKS_FOR_PATTERN = 20
- **의존**: 332

### 334. [학습 패턴 저장]
- **파일**: src/main/java/dev/aicompanion/mod/build/learning/BuildObservationLearner.java
- **작업**: saveLearnedPattern(BuildPattern) — 분석된 패턴을 학습 데이터로 저장. 최대 5개 패턴 유지. NBT 직렬화
- **상수**: MAX_LEARNED_PATTERNS = 5, NBT_KEY = "LearnedBuildPatterns"
- **의존**: 333

### 335. [학습 기반 자율 건축]
- **파일**: src/main/java/dev/aicompanion/mod/build/learning/BuildObservationLearner.java
- **작업**: buildFromPattern(BuildPattern) — 학습한 패턴으로 비슷한 건물 자율 건축. PlaceController 연동. "형이 짓는 거 보고 배웠어!" status code: build_learned
- **상수**: 없음
- **의존**: 334

### 336. [학습 건축 대화]
- **파일**: resources/assets/ai-companion/responses.json
- **작업**: build_learned, build_observing, build_pattern_saved 카테고리 각 3개 변형 추가
- **상수**: 없음
- **의존**: 335

### 337. [관찰 시작/종료 트리거]
- **파일**: src/main/java/dev/aicompanion/mod/build/learning/BuildObservationLearner.java
- **작업**: 플레이어 건축 시작 감지(연속 설치) → 관찰 모드 진입. 건축 중단 감지 → 패턴 분석 트리거
- **상수**: BUILD_IDLE_TIMEOUT = 200
- **의존**: 332

### 338. [학습 데이터 NBT 직렬화]
- **파일**: src/main/java/dev/aicompanion/mod/build/learning/BuildObservationLearner.java
- **작업**: writeNbt()/readNbt() — 학습 패턴, 관찰 데이터 NBT 저장/복원. BuildPattern 직렬화 포함
- **상수**: 없음
- **의존**: 334

### 339. [BuildObservationLearner CompanionEntity 연동]
- **파일**: src/main/java/dev/aicompanion/mod/build/learning/BuildObservationLearner.java
- **작업**: CompanionEntity에서 BuildObservationLearner 인스턴스 관리. 블록 설치 이벤트 배선
- **상수**: 없음
- **의존**: 331-338

### 340. [학습 건축 배선 최종 확인]
- **파일**: src/main/java/dev/aicompanion/mod/build/learning/BuildObservationLearner.java
- **작업**: 전체 관찰→학습→건축 파이프라인 검증. 누락 배선 보완
- **상수**: 없음
- **의존**: 331-339

### 341. [SignMemoPlacer 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/build/SignMemoPlacer.java
- **작업**: SignMemoPlacer 클래스 생성. 중요 장소에 표지판 자동 설치. 판단 로직 정의
- **상수**: SIGN_PLACE_COOLDOWN = 6000
- **의존**: 없음

### 342. [표지판 내용 결정]
- **파일**: src/main/java/dev/aicompanion/mod/build/SignMemoPlacer.java
- **작업**: determineSignContent(BlockPos) — 위치 컨텍스트 기반 표지판 내용 결정. status code 기반 (하드코딩 금지). "여기 다이아 많음" "위험! 크리퍼" "집 방향 →"
- **상수**: STATUS_PREFIX = "sign_memo_"
- **의존**: 341

### 343. [표지판 설치 실행]
- **파일**: src/main/java/dev/aicompanion/mod/build/SignMemoPlacer.java
- **작업**: placeSign(BlockPos, String) — 표지판 블록 설치 + 텍스트 기록. 인벤토리에 표지판 있는지 확인. 없으면 건너뜀
- **상수**: 없음
- **의존**: 342

### 344. [표지판 설치 트리거]
- **파일**: src/main/java/dev/aicompanion/mod/build/SignMemoPlacer.java
- **작업**: 광물 발견, 위험 지역, 집 근처 등 트리거 조건 정의. MemorySystem POI 연동
- **상수**: 없음
- **의존**: 341, 342

### 345. [SignMemoPlacer 배선]
- **파일**: src/main/java/dev/aicompanion/mod/build/SignMemoPlacer.java
- **작업**: CompanionEntity에서 SignMemoPlacer 인스턴스 관리. tick()에서 트리거 체크. 표지판 내용 status code 매핑
- **상수**: 없음
- **의존**: 341-344

### 346. [CompanionMapCreator 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/build/CompanionMapCreator.java
- **작업**: CompanionMapCreator 클래스 생성. 탐험한 곳을 지도 아이템으로 생성
- **상수**: MAP_CREATE_THRESHOLD = 1000 (탐험 블록 수)
- **의존**: 없음

### 347. [탐험 범위 기록]
- **파일**: src/main/java/dev/aicompanion/mod/build/CompanionMapCreator.java
- **작업**: recordExploration(BlockPos) — 동료 이동 경로 기반 탐험 범위 기록. 청크 단위 방문 체크
- **상수**: EXPLORATION_RECORD_INTERVAL = 100
- **의존**: 346

### 348. [지도 아이템 생성]
- **파일**: src/main/java/dev/aicompanion/mod/build/CompanionMapCreator.java
- **작업**: createMap() — 탐험 범위 기반 지도 아이템 생성. FilledMapItem 활용. 인벤에 빈 지도 필요
- **상수**: 없음
- **의존**: 347

### 349. [지도 전달 행동]
- **파일**: src/main/java/dev/aicompanion/mod/build/CompanionMapCreator.java
- **작업**: deliverMap() — "내가 그린 지도야" status code: map_deliver. 플레이어에게 접근 → 아이템 드롭
- **상수**: 없음
- **의존**: 348

### 350. [CompanionMapCreator 배선]
- **파일**: src/main/java/dev/aicompanion/mod/build/CompanionMapCreator.java
- **작업**: CompanionEntity 연동. 탐험 기록 → 지도 생성 → 전달 파이프라인 배선. responses.json 변형 추가
- **상수**: 없음
- **의존**: 346-349

### 351. [SoloMissionController 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/build/SoloMissionController.java
- **작업**: SoloMissionController 클래스 생성. 단독 임무 수행 시스템. 임무 상태 관리 (IDLE/TRAVELING/EXPLORING/RETURNING)
- **상수**: MAX_MISSION_DISTANCE = 128, MISSION_TIMEOUT = 12000
- **의존**: 없음

### 352. [임무 명령 파싱]
- **파일**: src/main/java/dev/aicompanion/mod/build/SoloMissionController.java
- **작업**: parseMissionCommand(String) — "저기 동굴 탐색하고 와" 인텐트 파싱. 목적지/목표 추출. KoreanIntentHeuristics 연동
- **상수**: 없음
- **의존**: 351

### 353. [단독 이동 및 탐색]
- **파일**: src/main/java/dev/aicompanion/mod/build/SoloMissionController.java
- **작업**: executeMission() — 목적지로 pathfinding 이동. 도착 후 주변 탐색 (블록/몹/구조물 스캔). 발견 내용 기록
- **상수**: SCAN_RADIUS = 32
- **의존**: 352

### 354. [임무 위험 판단 및 귀환]
- **파일**: src/main/java/dev/aicompanion/mod/build/SoloMissionController.java
- **작업**: assessDanger() — 체력 50% 이하 또는 적 3+ 감지 시 임무 중단 → 귀환. status code: mission_abort
- **상수**: DANGER_HP_THRESHOLD = 0.5, DANGER_MOB_COUNT = 3
- **의존**: 353

### 355. [임무 보고]
- **파일**: src/main/java/dev/aicompanion/mod/build/SoloMissionController.java
- **작업**: generateReport() — 귀환 후 "동굴 안에 다이아 2개, 좀비 스포너 1개 있었어" 보고. MemorySystem에 결과 기록. status code: mission_report
- **상수**: 없음
- **의존**: 353, 354

### 356. [임무 보고 responses.json]
- **파일**: resources/assets/ai-companion/responses.json
- **작업**: mission_report, mission_abort, mission_start, mission_return 카테고리 각 3개 변형 추가
- **상수**: 없음
- **의존**: 355

### 357. [임무 결과 MemorySystem 기록]
- **파일**: src/main/java/dev/aicompanion/mod/build/SoloMissionController.java
- **작업**: saveMissionResult() — 임무 결과를 MemorySystem에 POI/이벤트로 기록. 발견 광물, 몹 정보 포함
- **상수**: MEMORY_KEY = "solo_mission_result"
- **의존**: 355

### 358. [임무 상태 NBT 직렬화]
- **파일**: src/main/java/dev/aicompanion/mod/build/SoloMissionController.java
- **작업**: writeNbt()/readNbt() — 임무 상태, 목적지, 발견 내용 NBT 저장/복원
- **상수**: NBT_KEY = "SoloMissionData"
- **의존**: 351

### 359. [SoloMissionController CompanionEntity 연동]
- **파일**: src/main/java/dev/aicompanion/mod/build/SoloMissionController.java
- **작업**: CompanionEntity에서 SoloMissionController 인스턴스 관리. 임무 중 follow 비활성화
- **상수**: 없음
- **의존**: 351-358

### 360. [단독 임무 배선 최종 확인]
- **파일**: src/main/java/dev/aicompanion/mod/build/SoloMissionController.java
- **작업**: 전체 명령→이동→탐색→귀환→보고 파이프라인 검증. 누락 배선 보완
- **상수**: 없음
- **의존**: 351-359

## J. 채굴/건축 디테일 (361-390)

### 361. [DigPacingController 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/build/DigPacingController.java
- **작업**: DigPacingController 클래스 생성. 블록 캐고 0.5초 쉼 → 다음 블록. 자연스러운 채굴 페이스
- **상수**: DIG_PAUSE_TICKS = 10
- **의존**: 없음

### 362. [채굴 페이스 로직]
- **파일**: src/main/java/dev/aicompanion/mod/build/DigPacingController.java
- **작업**: onBlockMined() — 블록 파괴 후 DIG_PAUSE_TICKS 동안 대기. 다음 블록 채굴 지연. DigController 연동
- **상수**: 없음
- **의존**: 361

### 363. [채굴 중 안전 확인 연동]
- **파일**: src/main/java/dev/aicompanion/mod/build/DigPacingController.java
- **작업**: 쉬는 동안 뒤돌아서 안전 확인. headTracker 연동하여 yaw 180도 회전 후 복귀
- **상수**: LOOKBACK_DURATION = 15
- **의존**: 361, 362

### 364. [DigPacingController 배선]
- **파일**: src/main/java/dev/aicompanion/mod/build/DigPacingController.java
- **작업**: DigController에서 DigPacingController 호출. 블록 파괴 이벤트 후 페이스 적용
- **상수**: 없음
- **의존**: 361-363

### 365. [채굴 페이스 성격 연동]
- **파일**: src/main/java/dev/aicompanion/mod/build/DigPacingController.java
- **작업**: ENERGETIC 성격이면 쉼 시간 50% 감소. CAUTIOUS면 쉼 시간 50% 증가
- **상수**: ENERGETIC_MODIFIER = 0.5, CAUTIOUS_MODIFIER = 1.5
- **의존**: 361

### 366. [BuildAdmirationPause 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildAdmirationPause.java
- **작업**: BuildAdmirationPause 클래스 생성. 건축 중 가끔 뒤로 물러서서 바라보기 (40틱 정지)
- **상수**: ADMIRATION_DURATION = 40, ADMIRATION_CHANCE = 0.05
- **의존**: 없음

### 367. [감상 동작 실행]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildAdmirationPause.java
- **작업**: performAdmiration() — 한 발 뒤로 이동 → 건축물 방향 lookAt → 40틱 정지. "음... 이게 맞나?" status code: build_admire
- **상수**: STEP_BACK_DISTANCE = 2.0
- **의존**: 366

### 368. [건축 감상 트리거]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildAdmirationPause.java
- **작업**: 매 블록 설치 시 ADMIRATION_CHANCE 확률로 감상 발동. PlaceController 연동
- **상수**: 없음
- **의존**: 366, 367

### 369. [건축 감상 responses.json]
- **파일**: resources/assets/ai-companion/responses.json
- **작업**: build_admire 카테고리 3개 변형 추가
- **상수**: 없음
- **의존**: 367

### 370. [BuildAdmirationPause 배선]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildAdmirationPause.java
- **작업**: PlaceController에서 BuildAdmirationPause 호출. 감상 중 건축 일시 중단
- **상수**: 없음
- **의존**: 366-369

### 371. [InventoryCheckPause 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/build/InventoryCheckPause.java
- **작업**: InventoryCheckPause 클래스 생성. 가끔 멈칫하면서 인벤토리 확인하는 듯한 행동. 3초 정지
- **상수**: PAUSE_DURATION = 60, PAUSE_CHANCE = 0.02
- **의존**: 없음

### 372. [인벤 확인 동작 실행]
- **파일**: src/main/java/dev/aicompanion/mod/build/InventoryCheckPause.java
- **작업**: performInventoryCheck() — 정지 + 아래 바라보기 (head pitch 조절). status code: inventory_check. 3초 후 재개
- **상수**: LOOK_DOWN_PITCH = 45.0f
- **의존**: 371

### 373. [인벤 확인 트리거]
- **파일**: src/main/java/dev/aicompanion/mod/build/InventoryCheckPause.java
- **작업**: 건축/채굴 중 PAUSE_CHANCE 확률로 발동. 아이템 부족 시 더 자주 발동
- **상수**: LOW_ITEM_MULTIPLIER = 3.0
- **의존**: 371, 372

### 374. [인벤 확인 responses.json]
- **파일**: resources/assets/ai-companion/responses.json
- **작업**: inventory_check 카테고리 3개 변형 추가. status code 기반
- **상수**: 없음
- **의존**: 372

### 375. [InventoryCheckPause 배선]
- **파일**: src/main/java/dev/aicompanion/mod/build/InventoryCheckPause.java
- **작업**: DigController/PlaceController에서 InventoryCheckPause 호출. 확인 중 작업 일시 중단
- **상수**: 없음
- **의존**: 371-374

### 376. [BuildMistakeAnimation 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildMistakeAnimation.java
- **작업**: BuildMistakeAnimation 클래스 생성. 2% 확률로 잘못된 블록 설치 → 수정 애니메이션
- **상수**: MISTAKE_CHANCE = 0.02
- **의존**: 없음

### 377. [잘못 놓기 시뮬레이션]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildMistakeAnimation.java
- **작업**: simulateMistake() — 올바른 블록 대신 인벤토리의 다른 블록 설치. "앗" status code: build_mistake. swingHand 포함
- **상수**: 없음
- **의존**: 376

### 378. [실수 수정 동작]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildMistakeAnimation.java
- **작업**: correctMistake() — 잘못된 블록 파괴 → 올바른 블록 설치. 10틱 딜레이로 자연스러운 수정
- **상수**: CORRECTION_DELAY = 10
- **의존**: 377

### 379. [실수 responses.json]
- **파일**: resources/assets/ai-companion/responses.json
- **작업**: build_mistake 카테고리 3개 변형 추가
- **상수**: 없음
- **의존**: 377

### 380. [BuildMistakeAnimation 배선]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildMistakeAnimation.java
- **작업**: PlaceController에서 BuildMistakeAnimation 호출. 실수→수정 흐름 배선
- **상수**: 없음
- **의존**: 376-379

### 381. [MiningLookbackBehavior 클래스 골격]
- **파일**: src/main/java/dev/aicompanion/mod/build/MiningLookbackBehavior.java
- **작업**: MiningLookbackBehavior 클래스 생성. 5블록마다 뒤돌아보기 안전 확인
- **상수**: LOOKBACK_INTERVAL = 5, LOOKBACK_DURATION_TICKS = 20
- **의존**: 없음

### 382. [뒤돌아보기 동작]
- **파일**: src/main/java/dev/aicompanion/mod/build/MiningLookbackBehavior.java
- **작업**: performLookback() — head yaw 180도 회전 → LOOKBACK_DURATION_TICKS 후 복귀. 부드러운 회전 보간
- **상수**: ROTATION_SPEED = 18.0f
- **의존**: 381

### 383. [어둡기 기반 빈도 조절]
- **파일**: src/main/java/dev/aicompanion/mod/build/MiningLookbackBehavior.java
- **작업**: 주변 밝기 레벨 확인. 어두운 곳(lightLevel < 7)에서 LOOKBACK_INTERVAL 절반으로 감소
- **상수**: DARK_LIGHT_THRESHOLD = 7, DARK_INTERVAL_MODIFIER = 0.5
- **의존**: 381, 382

### 384. [채굴 블록 카운터]
- **파일**: src/main/java/dev/aicompanion/mod/build/MiningLookbackBehavior.java
- **작업**: onBlockMined() — 채굴 블록 수 카운트. LOOKBACK_INTERVAL 도달 시 뒤돌아보기 트리거
- **상수**: 없음
- **의존**: 381

### 385. [MiningLookbackBehavior 배선]
- **파일**: src/main/java/dev/aicompanion/mod/build/MiningLookbackBehavior.java
- **작업**: DigController에서 MiningLookbackBehavior 호출. 채굴 중 안전 확인 파이프라인 배선
- **상수**: 없음
- **의존**: 381-384

### 386. [CAUTIOUS 성격 뒤돌아보기 강화]
- **파일**: src/main/java/dev/aicompanion/mod/build/MiningLookbackBehavior.java
- **작업**: CAUTIOUS 성격이면 LOOKBACK_INTERVAL 3블록으로 감소. 뒤돌아보기 시간 50% 증가
- **상수**: CAUTIOUS_INTERVAL = 3, CAUTIOUS_DURATION_MODIFIER = 1.5
- **의존**: 381

### 387. [위험 감지 시 경고]
- **파일**: src/main/java/dev/aicompanion/mod/build/MiningLookbackBehavior.java
- **작업**: 뒤돌아보기 중 적 감지 시 "뒤에 뭔가 있어!" status code: mining_danger_behind. 채굴 중단 → 전투 모드
- **상수**: DANGER_DETECT_RANGE = 8.0
- **의존**: 382

### 388. [채굴 안전 확인 responses.json]
- **파일**: resources/assets/ai-companion/responses.json
- **작업**: mining_danger_behind, mining_lookback 카테고리 각 3개 변형 추가
- **상수**: 없음
- **의존**: 387

### 389. [MiningLookbackBehavior CompanionEntity 연동]
- **파일**: src/main/java/dev/aicompanion/mod/build/MiningLookbackBehavior.java
- **작업**: CompanionEntity에서 MiningLookbackBehavior 인스턴스 관리. 채굴 모드 진입/종료 배선
- **상수**: 없음
- **의존**: 381-388

### 390. [채굴 안전 확인 배선 최종 확인]
- **파일**: src/main/java/dev/aicompanion/mod/build/MiningLookbackBehavior.java
- **작업**: 전체 채굴 안전 확인 파이프라인 검증. 카운트→뒤돌아보기→위험감지→경고 흐름 확인
- **상수**: 없음
- **의존**: 381-389

---

## K. 리얼리즘 수정 (391-430)

### 391. [DigController swingHand 호출]
- **파일**: src/main/java/dev/aicompanion/mod/build/DigController.java
- **작업**: swingHand(Hand.MAIN_HAND) 매 채굴 틱 호출
- **상수**: 없음
- **의존**: 없음

### 392. [DigController 금 가는 이펙트]
- **파일**: src/main/java/dev/aicompanion/mod/build/DigController.java
- **작업**: setBlockBreakingInfo() 금 가는 이펙트 (0~9 진행)
- **상수**: 없음
- **의존**: 391

### 393. [도구 경도별 채굴 시간]
- **파일**: src/main/java/dev/aicompanion/mod/build/DigController.java
- **작업**: getHardness()/getMiningSpeedMultiplier() 기반 채굴 시간 계산
- **상수**: 없음
- **의존**: 391

### 394. [맨손 흑요석 불가]
- **파일**: src/main/java/dev/aicompanion/mod/build/DigController.java
- **작업**: isSuitableFor 체크. 맨손으로 흑요석 등 불가
- **상수**: 없음
- **의존**: 393

### 395. [채굴 이펙트 초기화]
- **파일**: src/main/java/dev/aicompanion/mod/build/DigController.java
- **작업**: 채굴 완료 후 setBlockBreakingInfo(-1) 초기화
- **상수**: 없음
- **의존**: 392

### 396. [채굴 리얼리즘 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/build/DigController.java
- **작업**: swingHand→breakingInfo→경도계산→도구체크→초기화 전체 파이프라인 검증
- **상수**: 없음
- **의존**: 391-395

### 397. [채굴 진행도 UI]
- **파일**: src/main/java/dev/aicompanion/mod/build/DigController.java
- **작업**: 채굴 진행도 0~9단계 시각적 반영. 파괴 직전 파티클 표시
- **상수**: BREAK_STAGES = 10
- **의존**: 392

### 398. [채굴 도구 내구도 연동]
- **파일**: src/main/java/dev/aicompanion/mod/build/DigController.java
- **작업**: 채굴 완료 시 도구 내구도 1 소모. 도구 파괴 시 빈손 전환
- **상수**: 없음
- **의존**: 393

### 399. [채굴 속도 인챈트 반영]
- **파일**: src/main/java/dev/aicompanion/mod/build/DigController.java
- **작업**: 효율 인챈트 채굴 속도 반영. getMiningSpeedMultiplier에 인챈트 보너스 적용
- **상수**: 없음
- **의존**: 393

### 400. [DigController 리얼리즘 최종 검증]
- **파일**: src/main/java/dev/aicompanion/mod/build/DigController.java
- **작업**: DigController 채굴 리얼리즘 전체 최종 검증. 바닐라 채굴과 동일 동작 확인
- **상수**: 없음
- **의존**: 391-399

### 401. [BuildController swingHand]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildController.java
- **작업**: swingHand 매 블록 설치 시 호출
- **상수**: 없음
- **의존**: 없음

### 402. [블록 설치 지지면 확인]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildController.java
- **작업**: 블록 설치 전 지지면 확인. canPlaceAt 또는 인접 솔리드 블록 체크
- **상수**: 없음
- **의존**: 401

### 403. [방향 블록 올바른 설치]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildController.java
- **작업**: 방향 블록 올바른 방향 설치. 계단/반블록/문 facing 계산
- **상수**: 없음
- **의존**: 401

### 404. [블록 배치 소리 재생]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildController.java
- **작업**: 블록 배치 소리 재생. SoundEvents.BLOCK_*.PLACE 호출
- **상수**: 없음
- **의존**: 401

### 405. [건축 2% 실수]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildController.java
- **작업**: 건축 2% 실수 → 파괴 후 재설치. 자연스러운 실수 연출
- **상수**: BUILD_MISTAKE_CHANCE = 0.02
- **의존**: 401

### 406. [BuildController 리얼리즘 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildController.java
- **작업**: swingHand→지지면→방향→소리→실수 전체 파이프라인 검증
- **상수**: 없음
- **의존**: 401-405

### 407. [건축 블록 소비 확인]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildController.java
- **작업**: 블록 설치 시 인벤토리에서 해당 블록 차감. 없으면 설치 안 함
- **상수**: 없음
- **의존**: 401

### 408. [건축 속도 제한]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildController.java
- **작업**: 블록 설치 간 최소 간격 설정. 틱당 1블록 제한
- **상수**: PLACE_INTERVAL_TICKS = 4
- **의존**: 401

### 409. [건축 방향 바라보기]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildController.java
- **작업**: 블록 설치 시 해당 위치를 바라보기. lookAt() 호출
- **상수**: 없음
- **의존**: 401

### 410. [BuildController 리얼리즘 최종 검증]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildController.java
- **작업**: BuildController 건축 리얼리즘 전체 최종 검증. 바닐라 건축과 동일 동작 확인
- **상수**: 없음
- **의존**: 401-409

### 411. [SmeltItemTool 제련 시간 추적]
- **파일**: src/main/java/dev/aicompanion/mod/build/SmeltItemTool.java
- **작업**: 즉시 완료 대신 furnace 진행 추적. 투입 후 200틱 대기
- **상수**: SMELT_DURATION_TICKS = 200
- **의존**: 없음

### 412. [제련 시작/완료 보고]
- **파일**: src/main/java/dev/aicompanion/mod/build/SmeltItemTool.java
- **작업**: 투입 후 "제련 시작했어" → 200틱 후 "제련 완료!" 보고
- **상수**: 없음
- **의존**: 411

### 413. [연료 종류 확장]
- **파일**: src/main/java/dev/aicompanion/mod/build/SmeltItemTool.java
- **작업**: 연료 종류 확장. 석탄, 목탄, 나무, 용암 양동이 등 지원
- **상수**: 없음
- **의존**: 411

### 414. [제련 대기 중 다른 작업]
- **파일**: src/main/java/dev/aicompanion/mod/build/SmeltItemTool.java
- **작업**: 제련 대기 중 다른 작업 수행 가능. 비동기 제련 추적
- **상수**: 없음
- **의존**: 411

### 415. [제련 리얼리즘 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/build/SmeltItemTool.java
- **작업**: 투입→대기→완료→보고 전체 파이프라인 검증
- **상수**: 없음
- **의존**: 411-414

### 416. [횃불 인벤토리 차감]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildController.java
- **작업**: 횃불 설치 전 인벤토리에서 횃불 차감
- **상수**: 없음
- **의존**: 없음

### 417. [횃불 없음 보고]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildController.java
- **작업**: 횃불 없으면 "횃불이 없어" 보고 → 자동 제작 시도 (석탄+나무)
- **상수**: 없음
- **의존**: 416

### 418. [횃불 0 설치 방지]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildController.java
- **작업**: 횃불 인벤 0이면 설치 안 함
- **상수**: 없음
- **의존**: 416

### 419. [횃불 자동 제작]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildController.java
- **작업**: 석탄+나무 있으면 횃불 자동 제작. CraftItemTool 연동
- **상수**: 없음
- **의존**: 417

### 420. [횃불 소비 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/build/BuildController.java
- **작업**: 횃불 확인→차감→없음보고→자동제작 전체 파이프라인 검증
- **상수**: 없음
- **의존**: 416-419

### 421. [InventoryController writeNbt]
- **파일**: src/main/java/dev/aicompanion/mod/build/InventoryController.java
- **작업**: writeNbt() 구현. 인벤토리 36슬롯 NBT 직렬화
- **상수**: 없음
- **의존**: 없음

### 422. [InventoryController readNbt]
- **파일**: src/main/java/dev/aicompanion/mod/build/InventoryController.java
- **작업**: readNbt() 구현. NBT에서 인벤토리 복원
- **상수**: 없음
- **의존**: 421

### 423. [CompanionEntity NBT 연동]
- **파일**: src/main/java/dev/aicompanion/mod/companion/CompanionEntity.java
- **작업**: writeCustomDataToNbt에서 InventoryController.writeNbt 호출. readCustomDataFromNbt에서 readNbt 호출
- **상수**: 없음
- **의존**: 421, 422

### 424. [서버 재시작 인벤토리 유지 검증]
- **파일**: src/main/java/dev/aicompanion/mod/build/InventoryController.java
- **작업**: 서버 재시작 시 인벤토리 유지 검증. 저장→종료→로드→복원 흐름 확인
- **상수**: 없음
- **의존**: 423

### 425. [인벤토리 NBT 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/build/InventoryController.java
- **작업**: writeNbt→readNbt→CompanionEntity연동→재시작유지 전체 파이프라인 검증
- **상수**: 없음
- **의존**: 421-424

### 426. [PickUpItemTool companion 인벤]
- **파일**: src/main/java/dev/aicompanion/mod/build/PickUpItemTool.java
- **작업**: PickUpItemTool이 companion 인벤토리에 넣도록 수정
- **상수**: 없음
- **의존**: 없음

### 427. [CheckInventoryTool companion 인벤]
- **파일**: src/main/java/dev/aicompanion/mod/build/CheckInventoryTool.java
- **작업**: CheckInventoryTool이 companion 인벤토리를 확인하도록 수정
- **상수**: 없음
- **의존**: 426

### 428. [아이템 줍기 범위 확인]
- **파일**: src/main/java/dev/aicompanion/mod/build/PickUpItemTool.java
- **작업**: 아이템 줍기 시 companion 위치에서 2블록 이내 확인
- **상수**: PICKUP_RANGE = 2.0
- **의존**: 426

### 429. [줍기 인벤 가득 참 처리]
- **파일**: src/main/java/dev/aicompanion/mod/build/PickUpItemTool.java
- **작업**: companion 인벤 가득 차면 줍기 실패. "인벤이 가득 찼어" 보고
- **상수**: 없음
- **의존**: 426

### 430. [아이템 줍기 경로 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/build/PickUpItemTool.java
- **작업**: companion인벤→범위확인→가득참처리 전체 파이프라인 검증
- **상수**: 없음
- **의존**: 426-429

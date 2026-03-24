# CODEX2 메가 지시서 V5 — 최고 수준 패스파인딩 + 시야 리얼리즘 + 명령 우선 (001-200)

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

## V5 핵심 원칙
- **텔레포트 완전 제거**: StuckRecovery 텔레포트, CompanionFollowOwnerGoal 긴급 텔레포트 모두 제거. 모든 이동은 실제 경로로.
- **막히면 길 뚫기**: 블록 파괴, 점프+설치, 수영, 우회로 해결. 텔레포트 대신 물리적 해결.
- **경로 캐싱**: 반복 이동 경로 기억. 즉시 이동.
- **X-ray 채굴 금지**: 벽 뒤 광맥 모름. 인접 블록만 확인.

---

## 메가 체크리스트
- [x] A-001 ~ A-050: 텔레포트 제거 + 길 뚫기
- [x] B-051 ~ B-080: 채굴 중 시야 제한
- [x] C-081 ~ C-110: 건축 중 경로
- [x] D-111 ~ D-140: 경로 캐싱
- [x] E-141 ~ E-170: 수상 이동
- [x] F-171 ~ F-200: 아이템 줍기/인벤 통합

---

## A. 텔레포트 제거 + 길 뚫기 (001-050)

### 001. StuckRecovery — 텔레포트 호출 제거
- **파일**: build/StuckRecovery.java (또는 해당 위치)
- **작업**: teleportTo()/requestTeleport() 등 모든 텔레포트 호출 제거. 대신 attemptPhysicalRecovery() 호출로 교체.
- **상수**: 없음
- **의존**: 없음

### 002. StuckRecovery — attemptPhysicalRecovery() 메서드
- **파일**: build/StuckRecovery.java
- **작업**: 막힌 상황 판별 → 1블록 벽이면 파괴 → 2블록 절벽이면 점프+설치 → 물이면 수영 → 용암이면 우회 순서로 시도.
- **상수**: 없음
- **의존**: 001

### 003. StuckRecovery — 1블록 벽 파괴
- **파일**: build/StuckRecovery.java
- **작업**: 전방 1블록 벽 감지 → 파괴 가능한 블록이면 DigController.breakBlock() 호출. 베드록/흑요석은 파괴 불가 판정.
- **상수**: `MAX_HARDNESS_BREAKABLE = 50.0`
- **의존**: 002, DigController

### 004. StuckRecovery — 2블록 높이 장애물 점프+설치
- **파일**: build/StuckRecovery.java
- **작업**: 전방 2블록 높이 장애물 → 인벤에서 설치 가능 블록 선택 → 발밑에 1블록 설치 → 점프 → 장애물 넘기.
- **상수**: 없음
- **의존**: 002

### 005. StuckRecovery — 설치 블록 선택
- **파일**: build/StuckRecovery.java
- **작업**: 인벤에서 조약돌/흙/네더랙 등 일반 블록 선택. 희귀 블록(다이아 블록 등) 사용 금지. 우선순위: 조약돌 > 흙 > 네더랙.
- **상수**: 없음
- **의존**: 004

### 006. StuckRecovery — 물 감지 수영 전환
- **파일**: build/StuckRecovery.java
- **작업**: 전방에 물 블록 감지 → 수영 모드 전환. companion.setSwimming(true). 수면 위로 유지.
- **상수**: 없음
- **의존**: 002

### 007. StuckRecovery — 용암 감지 우회
- **파일**: build/StuckRecovery.java
- **작업**: 전방에 용암 감지 → 좌/우 5블록씩 우회 경로 탐색. 양쪽 다 용암이면 뒤로 후퇴.
- **상수**: `LAVA_DETOUR_RANGE = 5`
- **의존**: 002

### 008. StuckRecovery — 3회 시도 후 포기 보고
- **파일**: build/StuckRecovery.java
- **작업**: 물리적 해결 3회 시도 실패 → recoveryAttempts 카운터 → 3 도달 시 "못 가겠어" 상태 코드 반환 + 대기.
- **상수**: `MAX_RECOVERY_ATTEMPTS = 3`
- **의존**: 002

### 009. StuckRecovery — 포기 후 플레이어 보고
- **파일**: build/StuckRecovery.java
- **작업**: 포기 시 ResponseTemplateLoader.get("pathfinding_failed") 응답 전송. 현재 위치 + 목적지 정보 포함.
- **상수**: 없음
- **의존**: 008

### 010. CompanionFollowOwnerGoal — 긴급 텔레포트 제거
- **파일**: build/CompanionFollowOwnerGoal.java (또는 해당 위치)
- **작업**: canTeleportTo()/teleportToOwner() 등 텔레포트 메서드 제거. 대신 장거리 경로 탐색 시작.
- **상수**: 없음
- **의존**: 없음

### 011. CompanionFollowOwnerGoal — 장거리 따라가기 경로
- **파일**: build/CompanionFollowOwnerGoal.java
- **작업**: 플레이어와 48블록+ 거리 시 장거리 경로 계산 시작. A* 기반 경로 탐색. 청크 단위 분할.
- **상수**: `LONG_DISTANCE_THRESHOLD = 48.0`
- **의존**: 010

### 012. CompanionFollowOwnerGoal — 따라가기 중 장애물 처리
- **파일**: build/CompanionFollowOwnerGoal.java
- **작업**: 따라가기 중 막히면 StuckRecovery.attemptPhysicalRecovery() 호출. 텔레포트 없이 물리적 해결.
- **상수**: 없음
- **의존**: 002, 010

### 013. StuckRecovery — 좁은 공간 감지
- **파일**: build/StuckRecovery.java
- **작업**: 1x1 공간에 갇힌 경우 감지. 위/앞/좌/우 블록 체크. 가장 약한 블록 방향으로 파괴.
- **상수**: 없음
- **의존**: 003

### 014. StuckRecovery — 수직 탈출 (위로 파기)
- **파일**: build/StuckRecovery.java
- **작업**: 수평 이동 불가 시 위로 파기 시도. 머리 위 블록 파괴 → 점프 → 반복. 지표면까지.
- **상수**: `MAX_VERTICAL_DIG = 20`
- **의존**: 003

### 015. StuckRecovery — 수직 탈출 (아래로 파기)
- **파일**: build/StuckRecovery.java
- **작업**: 위로도 못 갈 때 아래로 파기. 단, 용암/공허 체크 필수. 아래 2블록 안전 확인 후 파기.
- **상수**: 없음
- **의존**: 003

### 016. StuckRecovery — 막힘 감지 개선
- **파일**: build/StuckRecovery.java
- **작업**: 5틱 연속 위치 변화 < 0.1블록이면 "막힘" 판정. previousPositions 큐(5개) 비교. isStuck() boolean 반환.
- **상수**: `STUCK_POSITION_THRESHOLD = 0.1`, `STUCK_CHECK_TICKS = 5`
- **의존**: 없음

### 017. StuckRecovery — 막힘 원인 분석
- **파일**: build/StuckRecovery.java
- **작업**: isStuck() true 시 원인 분석. 전방 블록 → WALL, 아래 공기 → FALL, 물 → WATER, 용암 → LAVA, 엔티티 → ENTITY. enum StuckReason.
- **상수**: 없음
- **의존**: 016

### 018. StuckRecovery — 엔티티 막힘 처리
- **파일**: build/StuckRecovery.java
- **작업**: 다른 엔티티(동물/주민)에 의해 막힌 경우 → 좌/우로 회피 이동. 밀기 시도. 5초 후에도 막히면 점프로 넘기.
- **상수**: `ENTITY_STUCK_TIMEOUT_TICKS = 100`
- **의존**: 017

### 019. StuckRecovery — 문 열기
- **파일**: build/StuckRecovery.java
- **작업**: 전방에 나무문 감지 → companion.interact(doorBlock) 호출로 문 열기. 철문은 열 수 없음 (레드스톤 필요).
- **상수**: 없음
- **의존**: 017

### 020. StuckRecovery — 울타리 문 열기
- **파일**: build/StuckRecovery.java
- **작업**: 전방에 울타리 문 감지 → interact() 호출로 열기. 통과 후 닫기.
- **상수**: 없음
- **의존**: 019

### 021. StuckRecovery — 사다리 올라가기
- **파일**: build/StuckRecovery.java
- **작업**: 전방/위에 사다리 블록 감지 → 사다리 방향으로 이동 + 점프 입력. 사다리 타고 올라가기.
- **상수**: 없음
- **의존**: 017

### 022. StuckRecovery — 덩굴 올라가기
- **파일**: build/StuckRecovery.java
- **작업**: 전방에 덩굴 감지 → 사다리와 동일 로직. 점프 입력으로 올라가기.
- **상수**: 없음
- **의존**: 021

### 023. StuckRecovery — 물속 탈출
- **파일**: build/StuckRecovery.java
- **작업**: 물속에 빠진 경우 → 수면 방향(위)으로 수영. 수면 도달 후 가장 가까운 육지로 이동.
- **상수**: 없음
- **의존**: 006

### 024. StuckRecovery — 거미줄 탈출
- **파일**: build/StuckRecovery.java
- **작업**: 거미줄에 갇힌 경우 감지 → 검/도구로 거미줄 파괴. 도구 없으면 느린 이동으로 탈출.
- **상수**: 없음
- **의존**: 003

### 025. StuckRecovery — 발판 설치 후 회수
- **파일**: build/StuckRecovery.java
- **작업**: 장애물 넘기 위해 설치한 블록을 넘은 후 뒤돌아서 회수. 자원 낭비 방지. 안전할 때만 회수.
- **상수**: 없음
- **의존**: 004

### 026. StuckRecovery — 파괴 불가 블록 우회
- **파일**: build/StuckRecovery.java
- **작업**: 베드록/흑요석/강화 딥슬레이트 등 파괴 불가 블록 감지 → 즉시 우회 경로 탐색. 파괴 시도 낭비 금지.
- **상수**: 없음
- **의존**: 003

### 027. StuckRecovery — 낙하 감지 + 안전 착지
- **파일**: build/StuckRecovery.java
- **작업**: 이동 중 절벽(3블록+ 낙하) 감지 → 정지. 물 있으면 다이빙 허용. 없으면 우회.
- **상수**: `FALL_DANGER_HEIGHT = 3`
- **의존**: 017

### 028. StuckRecovery — 물 다이빙
- **파일**: build/StuckRecovery.java
- **작업**: 아래에 물 2블록+ 있으면 다이빙 허용. 착지 대미지 0. 물 아래 2블록 이상 확인 후 점프.
- **상수**: `MIN_WATER_DEPTH_FOR_DIVE = 2`
- **의존**: 027

### 029. StuckRecovery — 빙판 이동
- **파일**: build/StuckRecovery.java
- **작업**: 빙판 블록 감지 → 미끄러짐 보정. 이동 방향 보정 로직. 빙판 위에서 정밀 이동.
- **상수**: 없음
- **의존**: 017

### 030. StuckRecovery — 소울샌드 이동 보정
- **파일**: build/StuckRecovery.java
- **작업**: 소울샌드 감지 → 느린 이동 예상. 경로 비용 계산에 소울샌드 페널티 적용. 소울 스피드 인챈트 확인.
- **상수**: `SOUL_SAND_SPEED_PENALTY = 0.4`
- **의존**: 없음

### 031. GatherController — 텔레포트 제거
- **파일**: gather/GatherController.java
- **작업**: GatherController 내 모든 텔레포트 호출 제거. 자원 위치까지 걸어서 이동. navigation.startMovingTo() 사용.
- **상수**: 없음
- **의존**: 없음

### 032. GatherController — 이동 경로 계산 후 수집
- **파일**: gather/GatherController.java
- **작업**: 자원 위치까지 경로 계산 → 이동 → 도착 확인 → 수집 시작. 이동 중 경로 이탈 감지.
- **상수**: 없음
- **의존**: 031

### 033. GatherController — 수집 중 막힘 처리
- **파일**: gather/GatherController.java
- **작업**: 자원 위치로 이동 중 막히면 StuckRecovery.attemptPhysicalRecovery() 호출. 해결 후 수집 재개.
- **상수**: 없음
- **의존**: 002, 031

### 034. StuckRecovery — 터널 파기
- **파일**: build/StuckRecovery.java
- **작업**: 목적지 방향으로 2x1 터널 파기. 장거리 막힘 시 최후 수단. 10블록 터널 후 재계산.
- **상수**: `TUNNEL_MAX_LENGTH = 10`
- **의존**: 003

### 035. StuckRecovery — 터널 파기 중 안전 체크
- **파일**: build/StuckRecovery.java
- **작업**: 터널 파기 중 용암/물/공허 감지 시 즉시 중단. 앞 1블록 안전 확인 후 파기 진행.
- **상수**: 없음
- **의존**: 034

### 036. StuckRecovery — 다리 건설
- **파일**: build/StuckRecovery.java
- **작업**: 넓은 빈 공간(절벽) 감지 시 조약돌 다리 건설. 인벤에 블록 10개+ 있을 때만. 1블록 폭 다리.
- **상수**: `BRIDGE_MIN_BLOCKS = 10`, `BRIDGE_MAX_LENGTH = 20`
- **의존**: 005, 027

### 037. StuckRecovery — 다리 건설 중 낙하 방지
- **파일**: build/StuckRecovery.java
- **작업**: 다리 건설 시 웅크리기(sneaking) 활성. 가장자리에서 떨어지지 않도록. companion.setSneaking(true).
- **상수**: 없음
- **의존**: 036

### 038. StuckRecovery — 경사면 처리
- **파일**: build/StuckRecovery.java
- **작업**: 45도 이상 경사 감지 → 계단식 이동(점프+전진). 또는 계단 건설.
- **상수**: 없음
- **의존**: 004

### 039. StuckRecovery — 웅크리기 통과
- **파일**: build/StuckRecovery.java
- **작업**: 1.5블록 높이 공간 감지 → companion.setSneaking(true) + 웅크려서 통과. 통과 후 해제.
- **상수**: 없음
- **의존**: 017

### 040. StuckRecovery — 폭포 통과
- **파일**: build/StuckRecovery.java
- **작업**: 전방 폭포(위에서 떨어지는 물) 감지 → 수영 모드로 통과. 밀림 보정.
- **상수**: 없음
- **의존**: 006

### 041. StuckRecovery — 네더 포탈 통과
- **파일**: build/StuckRecovery.java
- **작업**: 경로에 네더 포탈 있으면 포탈 블록으로 이동 → 4초 대기 → 차원 전환. 차원 전환 후 경로 재계산.
- **상수**: `PORTAL_WAIT_TICKS = 80`
- **의존**: 없음

### 042. StuckRecovery — 엔드 포탈 통과
- **파일**: build/StuckRecovery.java
- **작업**: 엔드 포탈 프레임 감지 → 활성화 확인 → 통과. 비활성이면 우회.
- **상수**: 없음
- **의존**: 없음

### 043. StuckRecovery — 이동 중 체력 관리
- **파일**: build/StuckRecovery.java
- **작업**: 이동 중 체력 30% 이하 시 정지 + 음식 섭취. 음식 없으면 플레이어에게 보고. 안전 확보 후 이동 재개.
- **상수**: `TRAVEL_HP_THRESHOLD = 0.3`
- **의존**: 없음

### 044. StuckRecovery — 이동 중 배고픔 관리
- **파일**: build/StuckRecovery.java
- **작업**: 이동 중 허기 6 이하 시 음식 자동 섭취. 허기 관리 후 이동 재개.
- **상수**: `TRAVEL_HUNGER_THRESHOLD = 6`
- **의존**: 없음

### 045. StuckRecovery — 이동 중 적 회피
- **파일**: build/StuckRecovery.java
- **작업**: 이동 중 적대 몹 감지(canSee) 시 전투 or 회피 판단. 이동 목적 우선이면 우회 경로로 회피.
- **상수**: 없음
- **의존**: 없음

### 046. StuckRecovery — 안전 경로 선호
- **파일**: build/StuckRecovery.java
- **작업**: 경로 비용 계산에 안전 가중치 추가. 밝은 곳 +0, 어두운 곳 +5, 용암 근처 +20, 절벽 +10. 안전 경로 우선.
- **상수**: `DARK_PATH_COST = 5`, `LAVA_PATH_COST = 20`, `CLIFF_PATH_COST = 10`
- **의존**: 없음

### 047. StuckRecovery — 이동 진행률 추적
- **파일**: build/StuckRecovery.java
- **작업**: 목적지까지 진행률 0-100% 계산. getProgressPercent() 반환. 대화 시스템 연동 (132번 태스크).
- **상수**: 없음
- **의존**: 없음

### 048. StuckRecovery — 반복 막힘 패턴 감지
- **파일**: build/StuckRecovery.java
- **작업**: 같은 위치에서 3회 막히면 해당 위치 블랙리스트. 경로 재계산 시 해당 위치 회피.
- **상수**: `STUCK_BLACKLIST_THRESHOLD = 3`
- **의존**: 016

### 049. StuckRecovery — 경로 없음 최종 보고
- **파일**: build/StuckRecovery.java
- **작업**: 모든 방법 실패 시 최종 보고. 현재 위치, 목적지, 시도한 방법, 실패 원인 포함. status code PATHFINDING_IMPOSSIBLE.
- **상수**: 없음
- **의존**: 008

### 050. StuckRecovery — 텔레포트 제거 검증
- **파일**: build/StuckRecovery.java
- **작업**: 모든 teleport 관련 메서드에 @Deprecated + 로그 경고. 호출 시 IllegalStateException 던지기. 완전 제거 검증.
- **상수**: 없음
- **의존**: 001, 010

---

## B. 채굴 중 시야 제한 (051-080)

### 051. GatherController — X-ray 채굴 제거
- **파일**: gather/GatherController.java
- **작업**: 광석 스캔 시 벽 뒤 블록 감지 제거. 인접 블록(상하좌우앞뒤 6방향)만 확인. getAdjacentBlocks() 사용.
- **상수**: 없음
- **의존**: 없음

### 052. GatherController — 인접 블록만 광석 확인
- **파일**: gather/GatherController.java
- **작업**: 현재 위치에서 인접 6방향 + 대각 확장 총 26블록만 광석 스캔. 그 외는 모름.
- **상수**: `ORE_SCAN_RADIUS = 1`
- **의존**: 051

### 053. GatherController — 광맥 추적 인접만
- **파일**: gather/GatherController.java
- **작업**: 광석 발견 후 광맥 추적 시 인접 블록만 확인. 연결된 광맥을 1블록씩 따라가기. BFS 인접만.
- **상수**: 없음
- **의존**: 052

### 054. GatherController — 채굴 후 새 블록 노출 확인
- **파일**: gather/GatherController.java
- **작업**: 블록 파괴 후 새로 노출된 6면 블록 확인. 광석 있으면 다음 채굴 대상 추가.
- **상수**: 없음
- **의존**: 052

### 055. GatherController — 시야 범위 블록 스캔
- **파일**: gather/GatherController.java
- **작업**: 동굴 안에서 횃불 빛 범위(14블록) 내 보이는 블록만 스캔. 레이캐스트 기반 가시 블록 판별.
- **상수**: `TORCH_LIGHT_RANGE = 14`
- **의존**: 051

### 056. GatherController — 어두운 곳 스캔 불가
- **파일**: gather/GatherController.java
- **작업**: 밝기 0인 곳 블록은 스캔 불가. 횃불 설치 후 밝아지면 스캔 가능. 야간투시 있으면 예외.
- **상수**: `MIN_LIGHT_FOR_SCAN = 1`
- **의존**: 055

### 057. GatherController — 채굴 방향 선택 리얼리즘
- **파일**: gather/GatherController.java
- **작업**: "다이아 있는 방향" 직감 없음. 랜덤 방향 or 분기점 선택 시 인접 블록 정보만 사용.
- **상수**: 없음
- **의존**: 051

### 058. GatherController — 광석 발견 확률 시스템
- **파일**: gather/GatherController.java
- **작업**: 현실적 채굴 — y 레벨에 따른 광석 기대치만 알고, 정확한 위치는 모름. 경험 기반 "여기쯤 있을 거야" 수준.
- **상수**: 없음
- **의존**: 051

### 059. GatherController — 스트립 마이닝 패턴
- **파일**: gather/GatherController.java
- **작업**: 효율적 스트립 마이닝 패턴 구현. 2블록 간격 터널. 인접 블록 확인으로 광맥 놓침 최소화.
- **상수**: `STRIP_MINE_SPACING = 2`
- **의존**: 052

### 060. GatherController — 브랜치 마이닝 패턴
- **파일**: gather/GatherController.java
- **작업**: 메인 터널 + 브랜치 터널 패턴. 브랜치 간격 3블록. 각 브랜치 20블록 길이.
- **상수**: `BRANCH_SPACING = 3`, `BRANCH_LENGTH = 20`
- **의존**: 059

### 061. GatherController — 채굴 중 동굴 발견
- **파일**: gather/GatherController.java
- **작업**: 채굴 중 빈 공간(동굴) 만나면 동굴 탐색 모드 전환. 동굴 벽면 광석 시각적 확인.
- **상수**: 없음
- **의존**: 054

### 062. GatherController — 동굴 탐색 시 횃불 설치
- **파일**: gather/GatherController.java
- **작업**: 동굴 진입 시 8블록마다 횃불 설치. 밝기 확보 + 길찾기 마커. 횃불 인벤 확인.
- **상수**: `TORCH_INTERVAL = 8`
- **의존**: 061

### 063. GatherController — 채굴 중 용암 안전
- **파일**: gather/GatherController.java
- **작업**: 블록 파괴 전 앞 블록 뒤에 용암 있는지 확인 불가(시야 제한). 파괴 후 용암 노출 시 즉시 후퇴 + 물 양동이 사용.
- **상수**: 없음
- **의존**: 054

### 064. GatherController — 채굴 중 물 유입 처리
- **파일**: gather/GatherController.java
- **작업**: 블록 파괴 후 물 유입 시 물 흐름 방향 확인 → 수영으로 탈출 or 블록으로 막기.
- **상수**: 없음
- **의존**: 054

### 065. GatherController — 채굴 중 모래/자갈 낙하
- **파일**: gather/GatherController.java
- **작업**: 위 블록 파괴 시 모래/자갈 낙하 감지 → 후퇴. 매립 방지. 낙하 블록 감지 후 대기.
- **상수**: 없음
- **의존**: 054

### 066. GatherController — 나무 채집 시야 제한
- **파일**: gather/GatherController.java
- **작업**: 나무 벌목 시 시야 내 나무만 인지. 벽/언덕 뒤 나무 모름. 가장 가까운 보이는 나무 우선.
- **상수**: 없음
- **의존**: 055

### 067. GatherController — 표면 자원 시야 스캔
- **파일**: gather/GatherController.java
- **작업**: 지표면 자원(꽃/버섯/사탕수수 등) 스캔 시 시야 내만. 언덕 뒤 자원 모름.
- **상수**: `SURFACE_SCAN_RANGE = 16`
- **의존**: 055

### 068. GatherController — 채굴 깊이 추적
- **파일**: gather/GatherController.java
- **작업**: 현재 채굴 깊이(y 레벨) 추적. "지금 y=11이야" 보고 가능. 목표 깊이 도달 시 횡방향 전환.
- **상수**: 없음
- **의존**: 없음

### 069. GatherController — 귀환 경로 기억
- **파일**: gather/GatherController.java
- **작업**: 채굴 시작 위치(입구) 기억. 인벤 가득 차면 입구로 귀환 경로 추적. 와본 길 따라 복귀.
- **상수**: 없음
- **의존**: 없음

### 070. GatherController — 채굴 중 도구 교체
- **파일**: gather/GatherController.java
- **작업**: 현재 도구 내구도 10% 이하 시 인벤에서 다음 곡괭이 자동 교체. 없으면 채굴 중단 보고.
- **상수**: `TOOL_SWAP_DURABILITY = 0.1`
- **의존**: 없음

### 071. GatherController — 적정 도구 선택
- **파일**: gather/GatherController.java
- **작업**: 블록 경도에 맞는 최소 도구 티어 선택. 돌을 다이아 곡괭이로 안 캠. 낭비 방지.
- **상수**: 없음
- **의존**: 없음

### 072. GatherController — 채굴 인벤 관리
- **파일**: gather/GatherController.java
- **작업**: 인벤 80% 차면 조약돌 등 저가치 아이템 버리기 결정. 가치 낮은 것부터 드롭.
- **상수**: `INVENTORY_FULL_THRESHOLD = 0.8`
- **의존**: 없음

### 073. GatherController — 동굴 미니맵 구축
- **파일**: gather/GatherController.java
- **작업**: 탐색한 동굴 구조를 MemorySystem에 기록. 분기점, 막다른 길, 광맥 위치 기억.
- **상수**: 없음
- **의존**: MemorySystem

### 074. GatherController — 채굴 효율 통계
- **파일**: gather/GatherController.java
- **작업**: 광석별 채굴량 통계. "다이아 3개, 철 15개 캤어" 보고. 세션별 통계 추적.
- **상수**: 없음
- **의존**: 없음

### 075. GatherController — 채굴 중 경계
- **파일**: gather/GatherController.java
- **작업**: 채굴 중 매 40틱마다 주변 몹 시야 체크. 적 발견 시 채굴 중단 + 전투 or 경계.
- **상수**: `MINING_ALERT_INTERVAL = 40`
- **의존**: 055

### 076. GatherController — 자원 위치 기억
- **파일**: gather/GatherController.java
- **작업**: 발견한 광맥 위치 MemorySystem에 POI로 저장. "여기에 다이아 있었어" 기억. 나중에 재방문 가능.
- **상수**: 없음
- **의존**: MemorySystem

### 077. GatherController — 시야 밖 소리로 동굴 감지
- **파일**: gather/GatherController.java
- **작업**: 채굴 중 물 소리/바람 소리 감지 → 인접에 동굴 추정. "근처에 동굴이 있는 것 같아" 보고.
- **상수**: 없음
- **의존**: 061

### 078. GatherController — 네더 채굴 특수 규칙
- **파일**: gather/GatherController.java
- **작업**: 네더에서 채굴 시 용암 확률 높음. 매 블록 파괴 전 안전 확인 강화. 네더라이트 탐색용.
- **상수**: 없음
- **의존**: 063

### 079. GatherController — 채굴 세션 관리
- **파일**: gather/GatherController.java
- **작업**: 채굴 세션 시작/종료 관리. 세션 시작 위치, 경과 시간, 획득 아이템 기록. 세션 종료 시 요약 보고.
- **상수**: 없음
- **의존**: 074

### 080. GatherController — 광석 우선순위 (시야 기반)
- **파일**: gather/GatherController.java
- **작업**: 시야 내 여러 광석 보이면 가치 높은 것 우선. 다이아 > 에메랄드 > 금 > 철 > 석탄. 보이는 것만.
- **상수**: 없음
- **의존**: 052

---

## C. 건축 중 경로 (081-110)

### 081. BuildController — 건축 이동 경로 계산
- **파일**: build/BuildController.java
- **작업**: 블록 설치 위치마다 companion이 도달할 수 있는 경로 계산. 도달 불가면 발판 만들기.
- **상수**: 없음
- **의존**: 없음

### 082. BuildController — 높은 곳 발판 만들기
- **파일**: build/BuildController.java
- **작업**: 설치 위치가 현재 높이+2 이상이면 발판 설치. 조약돌/흙 발판 → 올라가기 → 블록 설치.
- **상수**: `SCAFFOLD_BLOCK_PRIORITY = ["cobblestone", "dirt", "netherrack"]`
- **의존**: 081

### 083. BuildController — 발판 제거 후 하강
- **파일**: build/BuildController.java
- **작업**: 높은 곳 건축 완료 후 발판 블록 회수하면서 하강. 위에서부터 한 블록씩 파괴 + 낙하.
- **상수**: 없음
- **의존**: 082

### 084. BuildController — 아래로 건축 시 안전
- **파일**: build/BuildController.java
- **작업**: 아래 방향 건축(지하실 등) 시 발밑 블록 유지. 자기가 서 있는 블록 파괴 금지. 옆에서 작업.
- **상수**: 없음
- **의존**: 081

### 085. BuildController — 건축 순서 최적화
- **파일**: build/BuildController.java
- **작업**: 블록 설치 순서를 이동 최소화 기준으로 정렬. 가까운 블록부터. TSP 근사 알고리즘.
- **상수**: 없음
- **의존**: 081

### 086. BuildController — 건축 중 이동 경로 갱신
- **파일**: build/BuildController.java
- **작업**: 블록 설치로 지형 변경 시 경로 재계산. 새 블록이 경로 차단 or 새 경로 생성 반영.
- **상수**: 없음
- **의존**: 081

### 087. BuildController — 건축 중 재료 부족 처리
- **파일**: build/BuildController.java
- **작업**: 건축 중 재료 소진 → 건축 일시중지 → 근처 상자에서 보충 or 플레이어에게 보고.
- **상수**: 없음
- **의존**: 없음

### 088. BuildController — 건축 중 웅크리기
- **파일**: build/BuildController.java
- **작업**: 건물 가장자리에서 블록 설치 시 웅크리기 활성. 낙하 방지. companion.setSneaking(true).
- **상수**: 없음
- **의존**: 081

### 089. BuildController — 수중 건축
- **파일**: build/BuildController.java
- **작업**: 수중 블록 설치 시 수영 + 설치. 산소 관리 (수면 호흡 주기적). 소울샌드 기포 기둥 활용.
- **상수**: `WATER_BREATH_INTERVAL_TICKS = 200`
- **의존**: 081

### 090. BuildController — 천장 건축
- **파일**: build/BuildController.java
- **작업**: 위쪽 블록 설치 시 점프 + 설치. 점프 최고점에서 설치 타이밍 맞추기. 2블록 높이까지 점프 설치.
- **상수**: 없음
- **의존**: 081

### 091. BuildController — 대형 건축 경로 분할
- **파일**: build/BuildController.java
- **작업**: 100블록+ 건축물은 구역별 분할. 각 구역 완료 후 다음 구역으로 이동. 진행률 추적.
- **상수**: `BUILD_SECTION_SIZE = 100`
- **의존**: 085

### 092. BuildController — 건축 중 장애물 처리
- **파일**: build/BuildController.java
- **작업**: 건축 위치에 기존 블록 있으면 파괴 후 설치. 나무/잡초 등 자동 제거.
- **상수**: 없음
- **의존**: 081

### 093. BuildController — 건축 미리보기 (마커)
- **파일**: build/BuildController.java
- **작업**: 건축 시작 전 설치 위치에 파티클 마커. 플레이어에게 건축 범위 시각화. 확인 후 시작.
- **상수**: 없음
- **의존**: 없음

### 094. BuildController — 건축 일시중지/재개
- **파일**: build/BuildController.java
- **작업**: 플레이어 명령 or 적 출현 시 건축 일시중지. 상태 저장 (완료 블록 목록, 남은 블록 목록). 재개 시 이어서.
- **상수**: 없음
- **의존**: 없음

### 095. BuildController — 건축 진행률 보고
- **파일**: build/BuildController.java
- **작업**: 건축 진행률 0-100% 추적. 25%/50%/75% 마일스톤 보고. ResponseTemplateLoader.get("build_progress_*").
- **상수**: 없음
- **의존**: 091

### 096. BuildController — 건축 검증
- **파일**: build/BuildController.java
- **작업**: 건축 완료 후 설계도와 실제 블록 비교. 누락/잘못된 블록 감지 → 수정. 검증 통과 시 완료 보고.
- **상수**: 없음
- **의존**: 없음

### 097. BuildController — 건축 재료 사전 확인
- **파일**: build/BuildController.java
- **작업**: 건축 시작 전 필요 재료 목록 계산. 인벤 + 근처 상자 확인. 부족하면 목록 보고.
- **상수**: 없음
- **의존**: 없음

### 098. BuildController — 계단 건축 경로
- **파일**: build/BuildController.java
- **작업**: 계단 건축 시 위로 올라가면서 설치. 설치 순서: 아래→위. 내려올 때 옆면 활용.
- **상수**: 없음
- **의존**: 082

### 099. BuildController — 지붕 건축 경로
- **파일**: build/BuildController.java
- **작업**: 지붕 건축 시 발판 설치 → 가장자리부터 중앙으로. 발판 활용하여 높은 곳 접근.
- **상수**: 없음
- **의존**: 082

### 100. BuildController — 벽 건축 경로
- **파일**: build/BuildController.java
- **작업**: 벽 건축 시 아래층부터 위로. 한 층 완료 → 발판 → 다음 층. 층별 순서 관리.
- **상수**: 없음
- **의존**: 082

### 101. BuildController — 건축 후 정리
- **파일**: build/BuildController.java
- **작업**: 건축 완료 후 남은 발판 블록 회수. 주변 잔해 정리. 깔끔한 완성.
- **상수**: 없음
- **의존**: 083

### 102. BuildController — 건축 중 블록 줍기
- **파일**: build/BuildController.java
- **작업**: 건축 중 떨어진 블록(파괴 시 드롭) 자동 줍기. 인벤으로 수집.
- **상수**: 없음
- **의존**: 없음

### 103. BuildController — 건축 중 시야 범위 확인
- **파일**: build/BuildController.java
- **작업**: 건축 위치가 시야 내인지 확인. 시야 밖 블록은 이동 후 설치. X-ray 건축 금지.
- **상수**: 없음
- **의존**: 없음

### 104. BuildController — 대칭 건축 보조
- **파일**: build/BuildController.java
- **작업**: 대칭 건축물 시 한쪽 완료 → 반대편 미러. 이동 경로도 미러 패턴.
- **상수**: 없음
- **의존**: 085

### 105. BuildController — 건축 중 도구 관리
- **파일**: build/BuildController.java
- **작업**: 건축 중 도구(곡괭이 for 파괴, 없음 for 설치) 자동 전환. 파괴할 때 곡괭이, 설치할 때 블록.
- **상수**: 없음
- **의존**: 없음

### 106. BuildController — 건축 중 야간 처리
- **파일**: build/BuildController.java
- **작업**: 야간 건축 시 횃불 설치 병행. 어두운 곳 작업 시 밝기 확보. 몹 스폰 방지.
- **상수**: 없음
- **의존**: 없음

### 107. BuildController — 건축 중 비/눈 처리
- **파일**: build/BuildController.java
- **작업**: 비 오는 날 건축 중 특별 처리 없음. 단 눈 바이옴에서 눈 쌓임 위 블록 설치 시 눈 제거.
- **상수**: 없음
- **의존**: 없음

### 108. BuildController — 건축 거리 제한
- **파일**: build/BuildController.java
- **작업**: companion 위치에서 5블록 이내만 블록 설치 가능. 먼 곳은 이동 후 설치. 팔 길이 제한.
- **상수**: `BUILD_REACH_DIST = 5.0`
- **의존**: 081

### 109. BuildController — 건축 속도 제한
- **파일**: build/BuildController.java
- **작업**: 블록 설치 속도 4틱에 1개. 동시 설치 금지. 리얼리즘 유지.
- **상수**: `BLOCK_PLACE_INTERVAL = 4`
- **의존**: 없음

### 110. BuildController — 건축 완료 감상
- **파일**: build/BuildController.java
- **작업**: 건축 완료 후 5블록 뒤로 물러서서 2초 바라보기. 감상 동작. ResponseTemplateLoader.get("build_complete_admire").
- **상수**: `ADMIRE_DIST = 5.0`, `ADMIRE_TICKS = 40`
- **의존**: 없음

---

## D. 경로 캐싱 (111-140)

### 111. MemorySystem — 경로 캐시 구조체
- **파일**: memory/MemorySystem.java
- **작업**: CachedRoute record(BlockPos start, BlockPos end, List<BlockPos> waypoints, long createdTick, int useCount) 추가. 경로 캐시 저장.
- **상수**: `MAX_CACHED_ROUTES = 20`
- **의존**: 없음

### 112. MemorySystem — 경로 캐시 저장
- **파일**: memory/MemorySystem.java
- **작업**: cacheRoute(BlockPos start, BlockPos end, List<BlockPos> waypoints) — 새 경로 캐시 저장. 최대 20개, LRU 제거.
- **상수**: 없음
- **의존**: 111

### 113. MemorySystem — 경로 캐시 조회
- **파일**: memory/MemorySystem.java
- **작업**: getCachedRoute(BlockPos start, BlockPos end) — 시작/끝 5블록 이내 매칭. 캐시 히트 시 useCount++.
- **상수**: `ROUTE_MATCH_TOLERANCE = 5`
- **의존**: 111

### 114. MemorySystem — 경로 캐시 무효화
- **파일**: memory/MemorySystem.java
- **작업**: invalidateRoute(BlockPos near) — 해당 위치 10블록 이내 경로 캐시 무효화. 블록 변경 시 호출.
- **상수**: `ROUTE_INVALIDATE_RADIUS = 10`
- **의존**: 111

### 115. MemorySystem — 자주 가는 경로 자동 캐싱
- **파일**: memory/MemorySystem.java
- **작업**: 같은 시작-끝 구간 3회 이동 시 자동 캐싱. frequentRouteCounter 맵 관리.
- **상수**: `AUTO_CACHE_THRESHOLD = 3`
- **의존**: 112

### 116. MemorySystem — 경로 캐시 NBT 저장
- **파일**: memory/MemorySystem.java
- **작업**: CachedRoute를 NBT로 저장/로드. 게임 재시작 후에도 경로 기억 유지.
- **상수**: 없음
- **의존**: 111

### 117. MemorySystem — 집↔광산 경로 캐싱
- **파일**: memory/MemorySystem.java
- **작업**: "집" POI와 "광산" POI 사이 경로 자동 캐싱. POI 등록 시 경로 계산 + 캐싱.
- **상수**: 없음
- **의존**: 112

### 118. MemorySystem — 집↔농장 경로 캐싱
- **파일**: memory/MemorySystem.java
- **작업**: "집" POI와 "농장" POI 사이 경로 자동 캐싱. 농업 시스템 연동.
- **상수**: 없음
- **의존**: 112

### 119. MemorySystem — 경로 변경 감지
- **파일**: memory/MemorySystem.java
- **작업**: 캐시된 경로 사용 시 웨이포인트마다 블록 변경 확인. 변경 감지 시 캐시 무효화 + 재계산.
- **상수**: 없음
- **의존**: 114

### 120. MemorySystem — 경로 캐시 통계
- **파일**: memory/MemorySystem.java
- **작업**: 캐시 히트율, 무효화 횟수, 평균 경로 길이 통계. getRouteCacheStats() 반환.
- **상수**: 없음
- **의존**: 113

### 121. GatherController — 캐시 경로 사용
- **파일**: gather/GatherController.java
- **작업**: 이동 시작 전 MemorySystem.getCachedRoute() 조회. 히트 시 캐시 웨이포인트 따라 이동. 미스 시 새 경로 계산.
- **상수**: 없음
- **의존**: 113

### 122. BuildController — 캐시 경로 사용
- **파일**: build/BuildController.java
- **작업**: 건축 현장 이동 시 캐시 경로 조회. 자주 왕복하는 건축현장↔상자 경로 캐싱.
- **상수**: 없음
- **의존**: 113

### 123. MemorySystem — 위험 경로 마킹
- **파일**: memory/MemorySystem.java
- **작업**: 경로 중 위험 구간(용암/몹 스포너/절벽) 마킹. 다음 사용 시 경고 or 회피 옵션 제공.
- **상수**: 없음
- **의존**: 111

### 124. MemorySystem — 경로 최적화 (단축 발견)
- **파일**: memory/MemorySystem.java
- **작업**: 캐시 경로 사용 중 더 짧은 경로 발견 시 캐시 업데이트. 점진적 경로 최적화.
- **상수**: 없음
- **의존**: 112

### 125. MemorySystem — 차원별 경로 분리
- **파일**: memory/MemorySystem.java
- **작업**: 오버월드/네더/엔드 경로 캐시 분리. 차원 전환 시 해당 차원 캐시 사용.
- **상수**: 없음
- **의존**: 111

### 126. MemorySystem — 경로 만료
- **파일**: memory/MemorySystem.java
- **작업**: 48000틱(게임 내 2일) 미사용 경로 자동 만료. 오래된 캐시 정리.
- **상수**: `ROUTE_EXPIRE_TICKS = 48000`
- **의존**: 111

### 127. MemorySystem — 경로 라벨링
- **파일**: memory/MemorySystem.java
- **작업**: 자동 라벨 부여. "집→광산", "집→농장", "집→마을" 등. POI 이름 기반 라벨.
- **상수**: 없음
- **의존**: 117, 118

### 128. MemorySystem — 경로 공유 (보고)
- **파일**: memory/MemorySystem.java
- **작업**: 플레이어 질문 "광산 어디야?" 시 캐시 경로 기반 방향 + 거리 보고. status code ROUTE_INFO.
- **상수**: 없음
- **의존**: 113

### 129. GatherController — 귀환 시 캐시 경로
- **파일**: gather/GatherController.java
- **작업**: 채굴/수집 후 귀환 시 캐시된 귀환 경로 사용. 없으면 역방향 경로 생성.
- **상수**: 없음
- **의존**: 113

### 130. MemorySystem — 경로 위 POI 기록
- **파일**: memory/MemorySystem.java
- **작업**: 이동 중 발견한 POI(상자/화로/수원지 등)를 경로에 태깅. "이 길에 상자 있어" 기억.
- **상수**: 없음
- **의존**: 111

### 131. MemorySystem — 블록 변경 리스너
- **파일**: memory/MemorySystem.java
- **작업**: 플레이어/companion이 블록 변경 시 해당 위치 근처 캐시 무효화 트리거. onBlockChanged(BlockPos) 콜백.
- **상수**: 없음
- **의존**: 114

### 132. MemorySystem — 경로 캐시 용량 제한
- **파일**: memory/MemorySystem.java
- **작업**: 캐시 전체 웨이포인트 합계 10000개 제한. 초과 시 가장 오래된 경로 제거. 메모리 관리.
- **상수**: `MAX_TOTAL_WAYPOINTS = 10000`
- **의존**: 111

### 133. MemorySystem — 경로 난이도 기록
- **파일**: memory/MemorySystem.java
- **작업**: 경로 사용 시 StuckRecovery 호출 횟수 기록. 난이도 점수. 어려운 경로는 대안 탐색.
- **상수**: 없음
- **의존**: 111

### 134. MemorySystem — 야간 전용 경로
- **파일**: memory/MemorySystem.java
- **작업**: 야간에 안전한(횃불 있는) 경로 별도 캐싱. 밤에는 야간 경로 우선 사용.
- **상수**: 없음
- **의존**: 111

### 135. MemorySystem — 경로 즐겨찾기
- **파일**: memory/MemorySystem.java
- **작업**: 사용 횟수 10회 이상 경로는 "즐겨찾기" 표시. 만료 면제. 영구 보존.
- **상수**: `FAVORITE_USE_COUNT = 10`
- **의존**: 126

### 136. MemorySystem — 경로 캐시 디버그
- **파일**: memory/MemorySystem.java
- **작업**: 디버그 모드에서 캐시된 경로 파티클 시각화. 경로 확인용. 릴리즈에서는 비활성.
- **상수**: 없음
- **의존**: 111

### 137. GatherController — 이동 시 경로 기록
- **파일**: gather/GatherController.java
- **작업**: 모든 이동 시 경로 웨이포인트 기록. 이동 완료 후 MemorySystem.cacheRoute() 후보 등록.
- **상수**: 없음
- **의존**: 112, 115

### 138. MemorySystem — 네더 경유 경로
- **파일**: memory/MemorySystem.java
- **작업**: 오버월드 500블록+ 거리 시 네더 경유 경로 계산. 1:8 비율. 네더 포탈 위치 기반.
- **상수**: `NETHER_SHORTCUT_THRESHOLD = 500`
- **의존**: 125

### 139. MemorySystem — 포탈 위치 기록
- **파일**: memory/MemorySystem.java
- **작업**: 발견한 네더 포탈 위치 오버월드/네더 양쪽 좌표 저장. 경로 계산에 활용.
- **상수**: 없음
- **의존**: 138

### 140. MemorySystem — 경로 캐시 요약
- **파일**: memory/MemorySystem.java
- **작업**: getRouteCacheSummary() — 캐시된 경로 수, 즐겨찾기 수, 총 웨이포인트 수, 히트율 요약 반환.
- **상수**: 없음
- **의존**: 120

---

## E. 수상 이동 (141-170)

### 141. StuckRecovery — 물 감지 시스템
- **파일**: build/StuckRecovery.java
- **작업**: 전방 경로에 물 블록 감지. 물 폭(블록 수), 깊이(블록 수) 계산. waterWidth, waterDepth 반환.
- **상수**: 없음
- **의존**: 없음

### 142. StuckRecovery — 수영 vs 보트 판단
- **파일**: build/StuckRecovery.java
- **작업**: 물 폭 5블록 이하 → 수영. 5블록 초과 → 보트 인벤 확인. 보트 있으면 보트, 없으면 수영.
- **상수**: `SWIM_MAX_WIDTH = 5`
- **의존**: 141

### 143. StuckRecovery — 보트 배치
- **파일**: build/StuckRecovery.java
- **작업**: 보트 인벤에서 꺼내기 → 물 위에 배치(companion.interact) → 탑승(startRiding).
- **상수**: 없음
- **의존**: 142

### 144. StuckRecovery — 보트 조향
- **파일**: build/StuckRecovery.java
- **작업**: 보트 탑승 중 목적지 방향으로 조향. companion.setYaw() + 전진 입력. 직선 이동.
- **상수**: 없음
- **의존**: 143

### 145. StuckRecovery — 보트 하차
- **파일**: build/StuckRecovery.java
- **작업**: 목적지 근처 육지 도달 시 보트 하차. companion.stopRiding(). 보트 회수(인벤으로).
- **상수**: 없음
- **의존**: 144

### 146. StuckRecovery — 보트 없을 때 수영
- **파일**: build/StuckRecovery.java
- **작업**: 보트 없고 물 폭 넓으면 수영으로 도하. 수면 유지 + 전진. 산소 관리 불필요(수면 이동).
- **상수**: 없음
- **의존**: 142

### 147. StuckRecovery — 깊은 물 수영
- **파일**: build/StuckRecovery.java
- **작업**: 깊이 5블록+ 물에서 수면 수영. 물속 잠수 시 산소 관리. 산소 부족 시 수면으로 올라가기.
- **상수**: `DEEP_WATER_THRESHOLD = 5`
- **의존**: 141

### 148. StuckRecovery — 강 횡단
- **파일**: build/StuckRecovery.java
- **작업**: 강 감지 → 가장 좁은 지점 찾기 → 해당 지점에서 수영/보트 횡단. 우회보다 횡단 효율 비교.
- **상수**: 없음
- **의존**: 141, 142

### 149. StuckRecovery — 바다 횡단
- **파일**: build/StuckRecovery.java
- **작업**: 바다 감지 → 보트 필수. 보트 없으면 해안선 따라 우회. 바다 수영은 위험(익사).
- **상수**: 없음
- **의존**: 142

### 150. StuckRecovery — 수중 이동 속도
- **파일**: build/StuckRecovery.java
- **작업**: 수영 속도 = 지상 속도 × 0.4. 깊은 호흡 인챈트 시 0.6. 경로 비용 계산에 반영.
- **상수**: `SWIM_SPEED_MULT = 0.4`, `DEPTH_STRIDER_SPEED_MULT = 0.6`
- **의존**: 없음

### 151. StuckRecovery — 물 흐름 대응
- **파일**: build/StuckRecovery.java
- **작업**: 물 흐름 방향 감지 → 흐름 반대 방향 보정. 강한 물살에 밀리지 않도록 이동 보정.
- **상수**: 없음
- **의존**: 146

### 152. StuckRecovery — 폭포 등반
- **파일**: build/StuckRecovery.java
- **작업**: 위에서 떨어지는 물(폭포) → 수영으로 올라가기 불가. 옆으로 우회해서 올라가기.
- **상수**: 없음
- **의존**: 141

### 153. StuckRecovery — 수중 장애물 회피
- **파일**: build/StuckRecovery.java
- **작업**: 수중 이동 중 켈프/해초/산호 장애물 우회 or 통과. 이동 경로 보정.
- **상수**: 없음
- **의존**: 146

### 154. StuckRecovery — 수면 위 점프
- **파일**: build/StuckRecovery.java
- **작업**: 물에서 육지로 올라갈 때 수면 위 점프. 1블록 높이 육지는 점프로 올라가기.
- **상수**: 없음
- **의존**: 146

### 155. StuckRecovery — 보트 제작 판단
- **파일**: build/StuckRecovery.java
- **작업**: 보트 없고 물 많은 경로 → 나무 판자 인벤에 있으면 보트 제작 제안. status code SUGGEST_CRAFT_BOAT.
- **상수**: 없음
- **의존**: 142

### 156. StuckRecovery — 얼음 위 이동
- **파일**: build/StuckRecovery.java
- **작업**: 얼어있는 물(빙판) 위 이동. 미끄러짐 보정. 보트 배치 시 얼음 깨짐 주의.
- **상수**: 없음
- **의존**: 029

### 157. StuckRecovery — 용암 바다 처리
- **파일**: build/StuckRecovery.java
- **작업**: 네더 용암 바다 → 절대 수영 금지. 블록 다리 or 우회만. 화염 저항 포션 있으면 건넘 허용.
- **상수**: 없음
- **의존**: 007

### 158. StuckRecovery — 수중 호흡 장비 확인
- **파일**: build/StuckRecovery.java
- **작업**: 잠수 전 수중 호흡 인챈트/포션 확인. 있으면 잠수 허용 시간 연장. 없으면 수면 이동만.
- **상수**: `BASE_BREATH_TICKS = 300`
- **의존**: 147

### 159. StuckRecovery — 수중 동굴 진입
- **파일**: build/StuckRecovery.java
- **작업**: 수중 동굴 진입은 수중 호흡 장비 있을 때만. 없으면 진입 거부 + "수중 호흡이 필요해" 보고.
- **상수**: 없음
- **의존**: 158

### 160. StuckRecovery — 수상 이동 통계
- **파일**: build/StuckRecovery.java
- **작업**: 수영/보트 이동 거리 통계. 보트 사용 횟수. 물 횡단 성공/실패 기록.
- **상수**: 없음
- **의존**: 없음

### 161. StuckRecovery — 보트 파손 처리
- **파일**: build/StuckRecovery.java
- **작업**: 보트 타고 이동 중 보트 파손(릴리/선인장 충돌) 시 즉시 수영 전환. 보트 잔해 수거.
- **상수**: 없음
- **의존**: 144

### 162. StuckRecovery — 조류(해류) 활용
- **파일**: build/StuckRecovery.java
- **작업**: 물 흐름 방향이 목적지 방향과 같으면 흐름에 맡기기. 에너지 절약. 흐름 속도 활용.
- **상수**: 없음
- **의존**: 151

### 163. StuckRecovery — 수중 위험 감지 (가디언)
- **파일**: build/StuckRecovery.java
- **작업**: 수중 이동 중 가디언/엘더가디언 감지 시 수면으로 탈출. 해양 사원 근처 경계.
- **상수**: 없음
- **의존**: 147

### 164. StuckRecovery — 익사 좀비 경계
- **파일**: build/StuckRecovery.java
- **작업**: 수중/수변 이동 중 익사 좀비(Drowned) 감지 시 경계. canSee() 기반 수중 시야 활용.
- **상수**: 없음
- **의존**: 146

### 165. StuckRecovery — 수상 이동 경로 비용
- **파일**: build/StuckRecovery.java
- **작업**: 경로 계산에 수상 이동 비용 반영. 수영 = 2.5배, 보트 = 1.5배. 육지 = 1.0배. 경로 선택 기준.
- **상수**: `SWIM_PATH_COST_MULT = 2.5`, `BOAT_PATH_COST_MULT = 1.5`
- **의존**: 없음

### 166. StuckRecovery — 수상 이동 중 명령 처리
- **파일**: build/StuckRecovery.java
- **작업**: 수영/보트 이동 중에도 플레이어 명령 즉시 처리. 보트 하차 → 명령 실행.
- **상수**: 없음
- **의존**: 144, 145

### 167. StuckRecovery — 보트 위에서 전투
- **파일**: build/StuckRecovery.java
- **작업**: 보트 탑승 중 적 감지 시 보트 위에서 원거리 전투 or 하차 후 근접 전투 판단.
- **상수**: 없음
- **의존**: 143

### 168. StuckRecovery — 수중 블록 파괴
- **파일**: build/StuckRecovery.java
- **작업**: 수중에서 블록 파괴 시 속도 5배 느림. 수중 채굴 인챈트(아쿠아 어피니티) 있으면 정상 속도.
- **상수**: `UNDERWATER_MINE_PENALTY = 5.0`
- **의존**: 없음

### 169. StuckRecovery — 물속 시야 제한
- **파일**: build/StuckRecovery.java
- **작업**: 물속 시야 8블록 제한. 수중 호흡 포션 있으면 약간 개선(12블록). 경로 탐색에 반영.
- **상수**: `UNDERWATER_SIGHT = 8`, `UNDERWATER_POTION_SIGHT = 12`
- **의존**: 없음

### 170. StuckRecovery — 수상 이동 보고
- **파일**: build/StuckRecovery.java
- **작업**: 수상 이동 시작/종료 시 보고. "물 건너야 해", "보트 타고 갈게", "물 건넜어" 등 status code.
- **상수**: 없음
- **의존**: 142

---

## F. 아이템 줍기/인벤 통합 (171-200)

### 171. GatherController — PickUpItemTool companion 인벤 수정
- **파일**: gather/GatherController.java
- **작업**: PickUpItemTool 결과가 companion 인벤토리로 들어가도록 수정. 에이전트 인벤이 아닌 companion.getInventory() 사용.
- **상수**: 없음
- **의존**: 없음

### 172. GatherController — CheckInventoryTool companion 인벤 확인
- **파일**: gather/GatherController.java
- **작업**: CheckInventoryTool이 companion.getInventory() 조회하도록 수정. 에이전트 인벤이 아닌 실제 companion 인벤.
- **상수**: 없음
- **의존**: 없음

### 173. GatherController — 아이템 줍기 범위
- **파일**: gather/GatherController.java
- **작업**: 아이템 엔티티 감지 범위 = 3블록 (바닐라 동일). 범위 내 아이템 자동 수집. companion 위치 기준.
- **상수**: `ITEM_PICKUP_RANGE = 3.0`
- **의존**: 171

### 174. GatherController — 아이템 줍기 우선순위
- **파일**: gather/GatherController.java
- **작업**: 여러 아이템 있으면 가치 높은 것 우선 줍기. 다이아 > 철 > 식량 > 일반. 인벤 여유 확인 후.
- **상수**: 없음
- **의존**: 173

### 175. GatherController — 인벤 가득 시 줍기 거부
- **파일**: gather/GatherController.java
- **작업**: 인벤 36슬롯 모두 차면 아이템 줍기 불가. "인벤이 가득 찼어" 보고. 자동 정리 제안.
- **상수**: `MAX_INVENTORY_SLOTS = 36`
- **의존**: 173

### 176. GatherController — 인벤 스택 합치기
- **파일**: gather/GatherController.java
- **작업**: 같은 아이템 스택 합치기. 인벤 공간 최적화. mergeStacks() — 전체 인벤 순회하여 동일 아이템 합침.
- **상수**: 없음
- **의존**: 172

### 177. GatherController — 인벤 정리 (자동)
- **파일**: gather/GatherController.java
- **작업**: 인벤 80% 차면 자동 정리 트리거. 저가치 아이템(조약돌 64개+ 등) 드롭. 근처 상자 있으면 상자에 넣기.
- **상수**: `AUTO_CLEANUP_THRESHOLD = 0.8`
- **의존**: 176

### 178. GatherController — 상자에 아이템 넣기
- **파일**: gather/GatherController.java
- **작업**: 근처(8블록) 상자 감지 → 걸어가서 → 상자 열기(interact) → 아이템 이동 → 상자 닫기. 실제 행동.
- **상수**: `CHEST_INTERACT_RANGE = 8.0`
- **의존**: 177

### 179. GatherController — 상자에서 아이템 꺼내기
- **파일**: gather/GatherController.java
- **작업**: 필요 아이템이 근처 상자에 있으면 걸어가서 → 상자 열기 → 꺼내기 → 상자 닫기.
- **상수**: 없음
- **의존**: 178

### 180. GatherController — 인벤 아이템 플레이어에게 주기
- **파일**: gather/GatherController.java
- **작업**: 플레이어 요청 or 자발적으로 아이템 제공. companion → 플레이어 근처(2블록) 이동 → 아이템 드롭.
- **상수**: `GIVE_ITEM_RANGE = 2.0`
- **의존**: 172

### 181. GatherController — 플레이어에게서 아이템 받기
- **파일**: gather/GatherController.java
- **작업**: 플레이어가 아이템 던지면 companion이 주워서 인벤에 저장. 자동 감지 + 줍기.
- **상수**: 없음
- **의존**: 173

### 182. GatherController — 도구 자동 장착
- **파일**: gather/GatherController.java
- **작업**: 상황에 맞는 도구 자동 장착. 채굴 시 곡괭이, 벌목 시 도끼, 전투 시 검. setMainHandItem() 호출.
- **상수**: 없음
- **의존**: 172

### 183. GatherController — 방어구 자동 장착
- **파일**: gather/GatherController.java
- **작업**: 더 좋은 방어구 획득 시 자동 장착. 기존 방어구와 비교. 보호 수치 높은 것 우선.
- **상수**: 없음
- **의존**: 172

### 184. GatherController — 음식 자동 섭취
- **파일**: gather/GatherController.java
- **작업**: 허기 6 이하 + 인벤에 음식 → 자동 섭취. 최고 회복량 음식 우선. 전투 중에는 안전 확보 후.
- **상수**: `AUTO_EAT_HUNGER_THRESHOLD = 6`
- **의존**: 172

### 185. GatherController — 인벤 요약 보고
- **파일**: gather/GatherController.java
- **작업**: "인벤에 뭐 있어?" 질문 시 아이템 목록 + 수량 요약. 주요 아이템 위주. status code INVENTORY_SUMMARY.
- **상수**: 없음
- **의존**: 172

### 186. GatherController — 에이전트 도구 인벤 연동
- **파일**: gather/GatherController.java
- **작업**: AgentLoop 도구(CheckInventoryTool, EquipTool 등)가 companion 실제 인벤과 동기화. 에이전트 결과 = 실제 상태.
- **상수**: 없음
- **의존**: 171, 172

### 187. GatherController — 아이템 드롭 시 위치 기억
- **파일**: gather/GatherController.java
- **작업**: 의도적 아이템 드롭 시 위치 기억. 나중에 회수 가능. MemorySystem에 POI 등록.
- **상수**: 없음
- **의존**: MemorySystem

### 188. GatherController — 아이템 손실 방지
- **파일**: gather/GatherController.java
- **작업**: 사망 시 인벤 아이템 드롭 위치 기억. 부활 후 아이템 회수 이동. 5분 디스폰 타이머 인지.
- **상수**: `ITEM_DESPAWN_TICKS = 6000`
- **의존**: MemorySystem

### 189. GatherController — 인벤 공간 예약
- **파일**: gather/GatherController.java
- **작업**: 채굴/수집 시작 전 예상 수집량 확인. 인벤 여유 5슬롯 미만이면 정리 먼저.
- **상수**: `MIN_FREE_SLOTS = 5`
- **의존**: 172

### 190. GatherController — 셜커 상자 활용
- **파일**: gather/GatherController.java
- **작업**: 셜커 상자 인벤에 있으면 확장 저장소로 활용. 셜커 상자 열기 → 아이템 이동 → 닫기.
- **상수**: 없음
- **의존**: 172

### 191. GatherController — 엔더 상자 활용
- **파일**: gather/GatherController.java
- **작업**: 근처 엔더 상자 감지 시 엔더 상자 인벤 활용. 원격 저장소 개념.
- **상수**: 없음
- **의존**: 178

### 192. GatherController — 아이템 분류 기준
- **파일**: gather/GatherController.java
- **작업**: 아이템 카테고리 분류. WEAPON, TOOL, ARMOR, FOOD, BLOCK, ORE, MISC. 정리/보관 기준.
- **상수**: 없음
- **의존**: 없음

### 193. GatherController — 불필요 아이템 판별
- **파일**: gather/GatherController.java
- **작업**: 조약돌 128개+, 흙 64개+, 자갈 64개+ 등 과잉 아이템 판별. 초과분 드롭/상자 보관 대상.
- **상수**: `COBBLE_KEEP = 128`, `DIRT_KEEP = 64`, `GRAVEL_KEEP = 64`
- **의존**: 192

### 194. GatherController — 화로 재료 넣기
- **파일**: gather/GatherController.java
- **작업**: 근처 화로 감지 → 걸어가기 → 화로 열기(interact) → 광석+연료 넣기 → 닫기. 실제 행동.
- **상수**: 없음
- **의존**: 178

### 195. GatherController — 화로에서 결과물 꺼내기
- **파일**: gather/GatherController.java
- **작업**: 화로 제련 완료 감지 → 걸어가기 → 결과물 꺼내기 → 인벤에 저장.
- **상수**: 없음
- **의존**: 194

### 196. GatherController — 제작대 사용
- **파일**: gather/GatherController.java
- **작업**: 제작 필요 시 근처 제작대 → 걸어가기 → 상호작용 → 레시피 실행 → 결과물 인벤.
- **상수**: 없음
- **의존**: 178

### 197. GatherController — 인벤 NBT 동기화
- **파일**: gather/GatherController.java
- **작업**: companion 인벤 변경 시 NBT 즉시 동기화. 게임 저장 시 인벤 상태 보존. writeNbt()/readNbt() 확장.
- **상수**: 없음
- **의존**: 없음

### 198. GatherController — 아이템 사용 로그
- **파일**: gather/GatherController.java
- **작업**: 아이템 사용/소모/획득 로그 기록. MemorySystem에 아이템 이벤트 저장. 통계 분석용.
- **상수**: 없음
- **의존**: MemorySystem

### 199. GatherController — 인벤 비교 (이전 vs 현재)
- **파일**: gather/GatherController.java
- **작업**: 세션 시작 인벤 스냅샷 저장. 현재와 비교하여 획득/손실 아이템 계산. 세션 보고용.
- **상수**: 없음
- **의존**: 172

### 200. GatherController — 인벤 통합 검증
- **파일**: gather/GatherController.java
- **작업**: 에이전트 도구 인벤 ↔ companion 실제 인벤 ↔ NBT 저장 인벤 3중 일치 검증. 불일치 시 companion 인벤 기준으로 동기화.
- **상수**: 없음
- **의존**: 186, 197

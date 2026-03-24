# CODEX3 메가 지시서 V5 — 최고 수준 패스파인딩 + 시야 리얼리즘 + 명령 우선 (001-200)

## 절대 규칙
1. 질문하지 마라.
2. RegistryLexicon 키워드 추가 금지.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox). float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: observation/*, task/*, dialogue/ContextResolver, build/validation
6. 하드코딩 금지 — 한국어 문자열을 코드에 직접 쓰지 마라. ❌ contains("빨리") ❌ has(text,"그거") ❌ static final String[]={...}. 모든 한국어 키워드는 RegistryLexicon.matchesX() 사용. 응답 문자열은 responses.json에서 ResponseTemplateLoader.get()으로 로드.
7. 50개 단위로 진행. 멈추지 마라.
8. 에러 시 TODO 남기고 다음.
9. 새 파일 최소화. 기존 파일 수정 우선.
10. emitCode() 스텁 금지. 실제 로직 필수.

---

## V5 핵심 원칙
- **시야 리얼리즘**: CompanionPerceptionSystem에 canSee() 필터. 벽 뒤 엔티티/블록 감지 불가. 시야각 120도. X-ray 완전 제거.
- **최고 수준 패스파인딩**: 100블록+ A*/JPS 경로 계산. 청크 단위 분할. 동적 재계산. Baritone 이상 목표.
- **장애물 대응**: 벽 파괴, 점프, 우회, 웅크리기, 사다리, 문 열기 — 모든 장애물 물리적 해결.
- **플레이어 명령 최우선**: 모든 태스크에서 명령 감지 시 즉시 중단 + 실행.

---

## 메가 체크리스트
- [x] A-001 ~ A-050: 시야 리얼리즘
- [x] B-051 ~ B-100: 장거리 경로 탐색
- [x] C-101 ~ C-140: 장애물 대응
- [x] D-141 ~ D-170: 위험 회피 경로
- [x] E-171 ~ E-200: 플레이어 명령 최우선

---

## A. 시야 리얼리즘 (001-050)

### 001. CompanionPerceptionSystem — canSee() 필터 추가
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: getVisibleEntities() 메서드에서 companion.canSee(entity) 필터 추가. 벽 뒤 엔티티 제외. 기존 getOtherEntities(expand(16))에 필터 적용.
- **상수**: 없음
- **의존**: 없음

### 002. CompanionPerceptionSystem — 시야각 제한 구현
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: isInFieldOfView(Entity target) — companion yaw 기준 전방 ±60도(총 120도) 내에 있는 엔티티만 감지. atan2 기반 각도 계산.
- **상수**: `PERCEPTION_FOV_DEGREES = 120.0`
- **의존**: 001

### 003. CompanionPerceptionSystem — 시야 레이캐스트 구현
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: hasLineOfSight(Entity target) — companion 눈 높이에서 target 중심까지 레이캐스트. 블록 충돌 시 false. world.raycast() 사용.
- **상수**: 없음
- **의존**: 001

### 004. CompanionPerceptionSystem — 엔티티 감지 통합 파이프라인
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: perceiveEntities() — 1) 범위 내 엔티티 스캔 → 2) 시야각 필터 → 3) 레이캐스트 필터 → 4) 최종 가시 엔티티 목록 반환.
- **상수**: `PERCEPTION_RANGE = 24.0`
- **의존**: 001, 002, 003

### 005. CompanionPerceptionSystem — 뒤에서 접근하는 엔티티
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 시야각 밖(후방) 엔티티는 시각적 감지 불가. 5블록 이내까지 모름. 소리 시스템으로만 감지 가능.
- **상수**: `BEHIND_BLIND_DIST = 5.0`
- **의존**: 002

### 006. CompanionPerceptionSystem — 블록 스캔 시야 제한
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: scanNearbyBlocks() 수정. 벽 뒤 블록(상자/화로/스포너) 감지 제거. 레이캐스트로 가시 블록만 반환.
- **상수**: 없음
- **의존**: 003

### 007. CompanionPerceptionSystem — 상자 감지 시야 제한
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 상자 블록 스캔 시 canSeeBlock(pos) 필터. 벽 뒤 상자 못 봄. 방 안에 있어야 방 안 상자 인지.
- **상수**: 없음
- **의존**: 006

### 008. CompanionPerceptionSystem — 화로 감지 시야 제한
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 화로 블록 스캔 시 시야 내만. 벽 건너편 화로 모름.
- **상수**: 없음
- **의존**: 006

### 009. CompanionPerceptionSystem — 스포너 감지 시야 제한
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 몹 스포너 감지 시야 내만. 벽 뒤 스포너 모름. 동굴 진입해야 감지.
- **상수**: 없음
- **의존**: 006

### 010. CompanionPerceptionSystem — canSeeBlock() 메서드
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: canSeeBlock(BlockPos pos) — companion 눈 높이에서 블록 중심까지 레이캐스트. 중간에 불투명 블록 없으면 true.
- **상수**: 없음
- **의존**: 003

### 011. CompanionPerceptionSystem — 시야 범위 환경별 조절
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: getEffectiveSightRange() — 지상 밝은 곳 24블록, 어두운 곳 12블록, 수중 8블록, 네더 16블록. 환경별 시야 범위.
- **상수**: `SIGHT_BRIGHT = 24.0`, `SIGHT_DARK = 12.0`, `SIGHT_UNDERWATER = 8.0`, `SIGHT_NETHER = 16.0`
- **의존**: 없음

### 012. CompanionPerceptionSystem — 야간투시 포션 효과
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 야간투시 포션 활성 시 어두운 곳에서도 시야 24블록 유지. StatusEffects.NIGHT_VISION 체크.
- **상수**: 없음
- **의존**: 011

### 013. CompanionPerceptionSystem — 투명 엔티티 감지 제한
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 투명 포션 적용 엔티티는 시야 범위 50% 감소로 감지. 완전 투명(파티클 없음) 시 감지 불가.
- **상수**: `INVISIBLE_SIGHT_REDUCTION = 0.5`
- **의존**: 001

### 014. CompanionPerceptionSystem — 플레이어 항상 감지
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 소유자(플레이어)는 canSee() 무관하게 항상 위치 인지. 소유자는 특별 예외. 이름태그 기반.
- **상수**: 없음
- **의존**: 001

### 015. CompanionPerceptionSystem — 감지 이벤트 발행
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 새 엔티티 감지/기존 엔티티 소실 시 이벤트 발행. onEntityDetected(Entity), onEntityLost(Entity) 콜백.
- **상수**: 없음
- **의존**: 004

### 016. CompanionPerceptionSystem — 감지 목록 캐싱
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: perceiveEntities() 결과를 5틱간 캐싱. 매 틱 레이캐스트 비용 절감. 캐시 만료 시 재계산.
- **상수**: `PERCEPTION_CACHE_TICKS = 5`
- **의존**: 004

### 017. CompanionPerceptionSystem — 동물 감지 시야 제한
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 동물(소/돼지/양 등) 감지도 시야 내만. 벽 뒤 동물 모름. 농장 동물도 시야 필요.
- **상수**: 없음
- **의존**: 004

### 018. CompanionPerceptionSystem — 주민 감지 시야 제한
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 주민 감지도 시야 내만. 건물 안 주민은 건물 진입해야 감지.
- **상수**: 없음
- **의존**: 004

### 019. CompanionPerceptionSystem — 아이템 엔티티 감지
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 드롭 아이템(ItemEntity) 감지도 시야 내만. 벽 뒤 드롭 아이템 모름.
- **상수**: 없음
- **의존**: 004

### 020. CompanionPerceptionSystem — 경험치 구슬 감지
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 경험치 구슬은 시야 무관 자동 흡수(바닐라 동작). 감지 목록에는 포함 안 함.
- **상수**: 없음
- **의존**: 없음

### 021. SoundDetectionSystem — 소리 감지 시스템 생성
- **파일**: observation/SoundDetectionSystem.java
- **작업**: 새 클래스 생성. 시야 밖 소리 이벤트 수집. SoundEvent record(SoundCategory, BlockPos approxSource, long tick, double volume). 최근 20개 유지.
- **상수**: `MAX_SOUND_EVENTS = 20`
- **의존**: 없음

### 022. SoundDetectionSystem — 소리 방향 추정
- **파일**: observation/SoundDetectionSystem.java
- **작업**: estimateDirection(SoundEvent) — 소리 원점에서 companion까지 방향 계산 + ±30도 랜덤 오프셋. 정확한 위치 모름.
- **상수**: `DIRECTION_ACCURACY_DEGREES = 30.0`
- **의존**: 021

### 023. SoundDetectionSystem — 소리 감쇠 계산
- **파일**: observation/SoundDetectionSystem.java
- **작업**: calculateAttenuation(BlockPos source) — 거리 + 벽 수에 따른 소리 감쇠. 벽 1개당 50% 감쇠. 3블록 벽 → 거의 안 들림.
- **상수**: `WALL_ATTENUATION_FACTOR = 0.5`, `MAX_SOUND_RANGE = 24.0`
- **의존**: 021

### 024. SoundDetectionSystem — 적대 몹 소리 분류
- **파일**: observation/SoundDetectionSystem.java
- **작업**: 소리 이벤트를 HOSTILE_FOOTSTEP, HOSTILE_ATTACK, EXPLOSION, AMBIENT, PLAYER 등으로 분류. SoundCategory enum.
- **상수**: 없음
- **의존**: 021

### 025. SoundDetectionSystem — 소리 히스토리 분석
- **파일**: observation/SoundDetectionSystem.java
- **작업**: 최근 소리 히스토리에서 패턴 분석. 같은 방향 반복 소리 → 확신도 증가. analyzeSoundPattern() 반환.
- **상수**: 없음
- **의존**: 021, 022

### 026. SoundDetectionSystem — 크리퍼 점화 소리 특수 처리
- **파일**: observation/SoundDetectionSystem.java
- **작업**: 크리퍼 점화(primed) 소리 감지 시 CRITICAL 우선순위. 즉시 전달. 다른 소리보다 최우선.
- **상수**: 없음
- **의존**: 024

### 027. SoundDetectionSystem — 폭발 소리 특수 처리
- **파일**: observation/SoundDetectionSystem.java
- **작업**: 폭발 소리 감지 시 HIGH 우선순위. 방향 + 거리 추정. 32블록 감지 범위.
- **상수**: `EXPLOSION_DETECT_RANGE = 32.0`
- **의존**: 024

### 028. SoundDetectionSystem — 수중 소리 감쇠
- **파일**: observation/SoundDetectionSystem.java
- **작업**: companion 수중이면 소리 감지 90% 감소. 수중에서는 거의 못 들음.
- **상수**: `UNDERWATER_SOUND_PENALTY = 0.9`
- **의존**: 023

### 029. SoundDetectionSystem — getRecentSounds() API
- **파일**: observation/SoundDetectionSystem.java
- **작업**: 외부 시스템(CombatController 등)에서 호출하는 API. 최근 소리 목록 반환. 필터(카테고리/방향/시간) 지원.
- **상수**: 없음
- **의존**: 021

### 030. CompanionPerceptionSystem — 소리+시야 통합 인지
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: perceive() 통합 메서드 — 시야 엔티티 + 소리 이벤트 합산. PerceptionResult record(visibleEntities, soundEvents) 반환.
- **상수**: 없음
- **의존**: 004, 029

### 031. CompanionPerceptionSystem — 벽 투과 감지 방지 검증
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 테스트/검증용 — 벽 뒤 엔티티가 감지 목록에 없는지 assertion. 디버그 모드에서 X-ray 감지 시 로그 경고.
- **상수**: 없음
- **의존**: 004

### 032. CompanionPerceptionSystem — 유리/철창 시야 통과
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 유리/유리판/철창은 시야 통과. 레이캐스트에서 투명 블록 통과 허용. 블록 투명도 체크.
- **상수**: 없음
- **의존**: 003

### 033. CompanionPerceptionSystem — 반블록/계단 시야
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 반블록/계단 블록은 부분 차단. 반블록 위 엔티티는 보임. 시야 높이에 따른 판정.
- **상수**: 없음
- **의존**: 003

### 034. CompanionPerceptionSystem — 잎 블록 시야
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 잎 블록은 부분 투과. 잎 1개 → 시야 통과. 잎 3개+ → 시야 차단. 숲 속 시야 제한.
- **상수**: `LEAVES_BLOCK_THRESHOLD = 3`
- **의존**: 003

### 035. CompanionPerceptionSystem — 물 속 시야
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 물 블록 시야 통과하되 8블록 제한. 수중 호흡 포션 시 12블록. 물 밖에서 물 속은 3블록만.
- **상수**: `WATER_SIGHT_FROM_AIR = 3.0`, `WATER_SIGHT_IN_WATER = 8.0`
- **의존**: 011

### 036. CompanionPerceptionSystem — 네더 포탈 뒤 감지 불가
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 네더 포탈 블록은 시야 완전 차단. 포탈 뒤 엔티티 감지 불가.
- **상수**: 없음
- **의존**: 003

### 037. CompanionPerceptionSystem — 높이 차이 시야
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: companion보다 10블록+ 높은/낮은 엔티티는 시야각 밖일 수 있음. 수직 시야각 ±60도.
- **상수**: `VERTICAL_FOV_DEGREES = 60.0`
- **의존**: 002

### 038. CompanionPerceptionSystem — 감지 이벤트 로그
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 새 엔티티 감지 시 로그 기록. "[Perception] Detected: Zombie at (x,y,z)". 디버그용.
- **상수**: 없음
- **의존**: 015

### 039. CompanionPerceptionSystem — 감지 범위 디버그 시각화
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 디버그 모드에서 시야 범위/각도를 파티클로 시각화. 시야 원뿔 표시.
- **상수**: 없음
- **의존**: 002

### 040. CompanionPerceptionSystem — 적 타입별 감지 우선순위
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 감지 목록 정렬 우선순위. 크리퍼 > 스켈레톤 > 좀비 > 거미 > 기타. 위험 순위.
- **상수**: 없음
- **의존**: 004

### 041. CompanionPerceptionSystem — 감지 쿨다운 (중복 방지)
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 같은 엔티티 반복 감지 이벤트 방지. 한번 감지 후 30틱간 재감지 이벤트 억제.
- **상수**: `DETECT_COOLDOWN_TICKS = 30`
- **의존**: 015

### 042. CompanionPerceptionSystem — 밝기 기반 감지 확률
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 밝기 4 이하 + 정적 엔티티(숨은 적) → 50% 확률로 놓침. 움직이는 엔티티는 100% 감지.
- **상수**: `DARK_STATIC_MISS_CHANCE = 0.5`, `DARK_THRESHOLD = 4`
- **의존**: 011

### 043. CompanionPerceptionSystem — 시야 업데이트 틱 간격
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 전체 시야 스캔 10틱 간격. 매틱 스캔 금지 (성능). 긴급 상황(피격) 시 즉시 재스캔.
- **상수**: `PERCEPTION_UPDATE_INTERVAL = 10`
- **의존**: 016

### 044. CompanionPerceptionSystem — 구조물 감지
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 시야 내 구조물(마을/사원/요새 등) 감지. 특징 블록(에메랄드 블록/황금 블록 등) 기반 식별.
- **상수**: 없음
- **의존**: 006

### 045. CompanionPerceptionSystem — 지형 분석
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 시야 내 지형 분석. 절벽/물/용암/평지 감지. 이동 경로 판단에 활용. getVisibleTerrain() 반환.
- **상수**: 없음
- **의존**: 006

### 046. CompanionPerceptionSystem — 날씨 시야 영향
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 비 오면 시야 20% 감소. 천둥번개 시 30% 감소. 눈보라 시 40% 감소. 날씨 기반 시야 보정.
- **상수**: `RAIN_SIGHT_PENALTY = 0.8`, `THUNDER_SIGHT_PENALTY = 0.7`, `BLIZZARD_SIGHT_PENALTY = 0.6`
- **의존**: 011

### 047. CompanionPerceptionSystem — 머리 회전 시뮬레이션
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: companion 머리 회전 속도 제한. 순간 180도 회전 금지. 초당 90도. 자연스러운 시야 전환.
- **상수**: `HEAD_TURN_SPEED_PER_TICK = 4.5`
- **의존**: 002

### 048. CompanionPerceptionSystem — 감지 통계
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 감지 통계 기록. 시야 내 감지 수, 소리 감지 수, 놓친 적 수(사후 분석). getPerceptionStats() 반환.
- **상수**: 없음
- **의존**: 030

### 049. CompanionPerceptionSystem — 화살/투사체 감지
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 시야 내 날아오는 화살/트라이던트 감지. 회피 가능 거리에서 감지 시 회피 이벤트 발행.
- **상수**: `PROJECTILE_DETECT_RANGE = 16.0`
- **의존**: 004

### 050. CompanionPerceptionSystem — X-ray 완전 제거 검증
- **파일**: observation/CompanionPerceptionSystem.java
- **작업**: 모든 엔티티/블록 감지 메서드에 canSee/canSeeBlock 필터 적용 확인. 레거시 코드 X-ray 경로 모두 제거.
- **상수**: 없음
- **의존**: 001, 006

---

## B. 장거리 경로 탐색 (051-100)

### 051. PathfindingEngine — A* 알고리즘 구현
- **파일**: task/PathfindingEngine.java (기존 파일 확장 or 신규)
- **작업**: A* 경로 탐색 구현. Node(pos, gCost, hCost, parent). openSet(PriorityQueue), closedSet. 3D 그리드 기반.
- **상수**: `MAX_NODES_EXPANDED = 10000`
- **의존**: 없음

### 052. PathfindingEngine — 휴리스틱 함수
- **파일**: task/PathfindingEngine.java
- **작업**: heuristic(BlockPos a, BlockPos b) — 맨해튼 거리 + 수직 페널티. 수직 이동은 1.5배 비용.
- **상수**: `VERTICAL_COST_MULTIPLIER = 1.5`
- **의존**: 051

### 053. PathfindingEngine — 이웃 노드 생성
- **파일**: task/PathfindingEngine.java
- **작업**: getNeighbors(Node) — 6방향(상하좌우앞뒤) + 대각 4방향. 걸을 수 있는 노드만. 머리 공간 확인(2블록 높이).
- **상수**: 없음
- **의존**: 051

### 054. PathfindingEngine — 걸을 수 있는 블록 판정
- **파일**: task/PathfindingEngine.java
- **작업**: isWalkable(BlockPos) — 발밑 고체 + 발 위치 공기 + 머리 위치 공기. 3블록 조건 확인.
- **상수**: 없음
- **의존**: 053

### 055. PathfindingEngine — 점프 노드
- **파일**: task/PathfindingEngine.java
- **작업**: 1블록 높이 차이 → 점프 노드 생성. 비용 1.5배. 2블록 높이 → 점프 불가(발판 필요).
- **상수**: `JUMP_COST_MULTIPLIER = 1.5`
- **의존**: 053

### 056. PathfindingEngine — 낙하 노드
- **파일**: task/PathfindingEngine.java
- **작업**: 아래로 1-3블록 낙하 허용. 4블록+ → 대미지 있으므로 회피(물 있으면 허용). 낙하 비용 = 높이 × 2.
- **상수**: `MAX_SAFE_FALL = 3`, `FALL_COST_PER_BLOCK = 2.0`
- **의존**: 053

### 057. PathfindingEngine — 수영 노드
- **파일**: task/PathfindingEngine.java
- **작업**: 물 블록 이동 허용. 비용 2.5배. 수면 수영 우선, 잠수는 산소 비용 추가.
- **상수**: `SWIM_COST_MULTIPLIER = 2.5`
- **의존**: 053

### 058. PathfindingEngine — 사다리/덩굴 노드
- **파일**: task/PathfindingEngine.java
- **작업**: 사다리/덩굴 블록 → 수직 이동 허용. 비용 1.2배. 올라가기/내려가기 모두.
- **상수**: `LADDER_COST_MULTIPLIER = 1.2`
- **의존**: 053

### 059. PathfindingEngine — 문 통과 노드
- **파일**: task/PathfindingEngine.java
- **작업**: 나무문 → 통과 가능. 비용 1.1배 (열기 시간). 철문 → 통과 불가(레드스톤 없으면).
- **상수**: `DOOR_COST_MULTIPLIER = 1.1`
- **의존**: 053

### 060. PathfindingEngine — 울타리문 통과
- **파일**: task/PathfindingEngine.java
- **작업**: 울타리문 → 통과 가능. 비용 1.1배. 울타리 → 통과 불가(1.5블록 높이).
- **상수**: 없음
- **의존**: 059

### 061. PathfindingEngine — 위험 블록 비용
- **파일**: task/PathfindingEngine.java
- **작업**: 용암 → 통과 불가(무한 비용). 선인장 → 비용 +50. 마그마 블록 → 비용 +20. 파우더스노우 → 비용 +10.
- **상수**: `CACTUS_COST = 50.0`, `MAGMA_COST = 20.0`, `POWDER_SNOW_COST = 10.0`
- **의존**: 053

### 062. PathfindingEngine — 청크 단위 경로 분할
- **파일**: task/PathfindingEngine.java
- **작업**: 100블록+ 경로는 청크 단위(16블록) 웨이포인트 먼저 계산. 각 청크 간 세부 경로는 도착 시 계산.
- **상수**: `CHUNK_WAYPOINT_INTERVAL = 16`
- **의존**: 051

### 063. PathfindingEngine — 청크 간 경로 연결
- **파일**: task/PathfindingEngine.java
- **작업**: 청크 웨이포인트 도달 시 다음 청크까지 세부 경로 계산. 이전 청크 경로 데이터 해제 (메모리).
- **상수**: 없음
- **의존**: 062

### 064. PathfindingEngine — 중간 웨이포인트 설정
- **파일**: task/PathfindingEngine.java
- **작업**: 장거리 경로에 중간 웨이포인트(방향 전환점, 높이 변화점) 자동 설정. 경로 시각화 + 진행 추적용.
- **상수**: 없음
- **의존**: 062

### 065. PathfindingEngine — 동적 경로 재계산
- **파일**: task/PathfindingEngine.java
- **작업**: 이동 중 장애물 감지 시 현재 위치에서 목적지까지 경로 재계산. recalculatePath(currentPos, destination).
- **상수**: 없음
- **의존**: 051

### 066. PathfindingEngine — 부분 경로 재계산
- **파일**: task/PathfindingEngine.java
- **작업**: 전체 재계산 대신 장애물 근처 20블록만 재계산. 효율적 부분 업데이트. 나머지 경로 유지.
- **상수**: `PARTIAL_RECALC_RANGE = 20`
- **의존**: 065

### 067. PathfindingEngine — 경로 스무딩
- **파일**: task/PathfindingEngine.java
- **작업**: A* 결과 경로 스무딩. 불필요한 지그재그 제거. 직선 가능 구간은 직선으로 단축.
- **상수**: 없음
- **의존**: 051

### 068. PathfindingEngine — 경로 유효성 검증
- **파일**: task/PathfindingEngine.java
- **작업**: 계산된 경로의 모든 노드가 실제 통과 가능한지 검증. 불가능 노드 있으면 해당 구간 재계산.
- **상수**: 없음
- **의존**: 054

### 069. PathfindingEngine — 비동기 경로 계산
- **파일**: task/PathfindingEngine.java
- **작업**: 장거리 경로 계산을 별도 스레드에서 실행. 메인 스레드 블로킹 방지. CompletableFuture<Path> 반환.
- **상수**: `PATH_CALC_TIMEOUT_MS = 500`
- **의존**: 051

### 070. PathfindingEngine — 경로 계산 타임아웃
- **파일**: task/PathfindingEngine.java
- **작업**: 500ms 내 경로 계산 못하면 부분 경로 반환. 나머지는 이동하면서 계산. 타임아웃 시 최선 노드까지 경로.
- **상수**: 없음
- **의존**: 069

### 071. PathfindingEngine — JPS (Jump Point Search) 옵션
- **파일**: task/PathfindingEngine.java
- **작업**: 평탄 지형에서 JPS 활성화. A*보다 빠른 경로 탐색. isFlat(region) true 시 JPS 사용.
- **상수**: 없음
- **의존**: 051

### 072. PathfindingEngine — 3D 파쿠르 노드
- **파일**: task/PathfindingEngine.java
- **작업**: 1블록 갭 점프 노드 추가. 전방 1블록 빈 공간 + 착지 가능 → 점프 노드. 비용 2.0배.
- **상수**: `GAP_JUMP_COST = 2.0`
- **의존**: 055

### 073. PathfindingEngine — 블록 파괴 노드
- **파일**: task/PathfindingEngine.java
- **작업**: 파괴 가능 블록 → 파괴 후 통과 노드. 비용 = 파괴 시간 × 5. 최후 수단.
- **상수**: `BREAK_COST_MULTIPLIER = 5.0`
- **의존**: 053

### 074. PathfindingEngine — 블록 설치 노드
- **파일**: task/PathfindingEngine.java
- **작업**: 빈 공간에 블록 설치 후 이동 노드. 인벤에 설치 블록 필요. 비용 = 3.0.
- **상수**: `PLACE_COST = 3.0`
- **의존**: 053

### 075. PathfindingEngine — 대안 경로 생성
- **파일**: task/PathfindingEngine.java
- **작업**: 1차 경로 실패 시 2차 경로 시도. 1차 실패 구간 회피 제약 추가. 3차까지 시도 후 포기.
- **상수**: `MAX_ALTERNATIVE_PATHS = 3`
- **의존**: 065

### 076. PathfindingEngine — 경로 비용 요약
- **파일**: task/PathfindingEngine.java
- **작업**: 경로의 총 비용, 예상 이동 시간, 위험 구간 수 요약. getPathSummary() 반환.
- **상수**: 없음
- **의존**: 051

### 077. PathfindingEngine — 경로 진행 추적
- **파일**: task/PathfindingEngine.java
- **작업**: 현재 경로 진행 상태 추적. 다음 웨이포인트, 진행률%, 남은 거리. getProgress() 반환.
- **상수**: 없음
- **의존**: 064

### 078. PathfindingEngine — 경로 이탈 감지
- **파일**: task/PathfindingEngine.java
- **작업**: 현재 위치가 경로에서 5블록 이상 벗어나면 경로 이탈 판정. 즉시 재계산 트리거.
- **상수**: `PATH_DEVIATION_THRESHOLD = 5.0`
- **의존**: 077

### 079. PathfindingEngine — 이동 명령 발행
- **파일**: task/PathfindingEngine.java
- **작업**: 경로 웨이포인트를 companion.getNavigation().startMovingTo() 호출로 변환. 웨이포인트 순서대로 이동.
- **상수**: 없음
- **의존**: 064

### 080. PathfindingEngine — 웨이포인트 도달 판정
- **파일**: task/PathfindingEngine.java
- **작업**: 현재 위치와 웨이포인트 거리 1.5블록 이내 → 도달. 다음 웨이포인트로 전환.
- **상수**: `WAYPOINT_REACH_DIST = 1.5`
- **의존**: 079

### 081. PathfindingEngine — 네더 경유 경로 판단
- **파일**: task/PathfindingEngine.java
- **작업**: 오버월드 400블록+ 거리 → 네더 경유 계산. 네더 포탈 위치 확인. 1:8 비율. 직행 vs 네더 비교.
- **상수**: `NETHER_SHORTCUT_THRESHOLD = 400`
- **의존**: 051

### 082. PathfindingEngine — 네더 경유 경로 계산
- **파일**: task/PathfindingEngine.java
- **작업**: 현재→포탈A→네더이동→포탈B→목적지. 4구간 경로 연결. 총 비용 비교 후 최적 선택.
- **상수**: 없음
- **의존**: 081

### 083. PathfindingEngine — 수직 이동 최적화
- **파일**: task/PathfindingEngine.java
- **작업**: 큰 높이 차이 시 사다리/계단 경로 우선. 나선형 계단 패턴. 수직 이동 효율화.
- **상수**: 없음
- **의존**: 058

### 084. PathfindingEngine — 다리/터널 경로 포함
- **파일**: task/PathfindingEngine.java
- **작업**: 경로에 다리 건설/터널 파기 필요 구간 포함. 비용에 블록 소모 반영. 인벤 확인 후 결정.
- **상수**: 없음
- **의존**: 073, 074

### 085. PathfindingEngine — 경로 메모리 제한
- **파일**: task/PathfindingEngine.java
- **작업**: 노드 확장 10000개 제한. 초과 시 현재 최선 경로 반환. 메모리 폭발 방지.
- **상수**: 없음
- **의존**: 051

### 086. PathfindingEngine — 이동 속도 보정
- **파일**: task/PathfindingEngine.java
- **작업**: 지형별 이동 속도 보정. 소울샌드 0.4x, 빙판 1.2x, 물 0.4x, 경사면 0.7x. 경로 시간 추정 정확도 향상.
- **상수**: 없음
- **의존**: 053

### 087. PathfindingEngine — 좁은 공간 경로
- **파일**: task/PathfindingEngine.java
- **작업**: 1블록 폭 통로 통과 노드. 웅크리기 필요한 1.5블록 높이 통로. 좁은 공간 이동 비용 1.3배.
- **상수**: `NARROW_PATH_COST = 1.3`
- **의존**: 054

### 088. PathfindingEngine — 경로 캐시 연동
- **파일**: task/PathfindingEngine.java
- **작업**: 경로 계산 전 MemorySystem 캐시 조회. 히트 시 캐시 경로 사용. 미스 시 새 계산 + 캐시 저장.
- **상수**: 없음
- **의존**: MemorySystem (CODEX2)

### 089. PathfindingEngine — 경로 시각화 (디버그)
- **파일**: task/PathfindingEngine.java
- **작업**: 디버그 모드에서 계산된 경로를 파티클로 시각화. 웨이포인트마다 다른 색상. 위험 구간 빨간색.
- **상수**: 없음
- **의존**: 064

### 090. PathfindingEngine — 동적 장애물 (엔티티) 회피
- **파일**: task/PathfindingEngine.java
- **작업**: 경로 위에 엔티티(주민/동물/적) 있으면 경로 우회. 동적 장애물 감지 + 실시간 경로 보정.
- **상수**: 없음
- **의존**: 065

### 091. PathfindingEngine — 경로 실행 상태 머신
- **파일**: task/PathfindingEngine.java
- **작업**: enum PathState { IDLE, CALCULATING, MOVING, STUCK, RECALCULATING, ARRIVED, FAILED }. 상태 전이 관리.
- **상수**: 없음
- **의존**: 079

### 092. PathfindingEngine — STUCK 상태 처리
- **파일**: task/PathfindingEngine.java
- **작업**: MOVING 중 5틱 정지 → STUCK. StuckRecovery 호출 → 해결 시 MOVING → 실패 시 RECALCULATING.
- **상수**: 없음
- **의존**: 091, StuckRecovery (CODEX2)

### 093. PathfindingEngine — FAILED 상태 처리
- **파일**: task/PathfindingEngine.java
- **작업**: 3회 재계산 실패 → FAILED. 호출자에게 실패 콜백. "못 가겠어" 상태 코드 반환.
- **상수**: `MAX_RECALC_ATTEMPTS = 3`
- **의존**: 091

### 094. PathfindingEngine — 이동 중 적 감지 대응
- **파일**: task/PathfindingEngine.java
- **작업**: 이동 중 시야 내 적 감지 → 전투 or 회피 판단. 전투 후 경로 재개. 회피 시 우회 경로.
- **상수**: 없음
- **의존**: CompanionPerceptionSystem

### 095. PathfindingEngine — 목적지 변경
- **파일**: task/PathfindingEngine.java
- **작업**: 이동 중 목적지 변경 요청 시 현재 위치에서 새 목적지로 즉시 재계산. 이전 경로 폐기.
- **상수**: 없음
- **의존**: 065

### 096. PathfindingEngine — 경로 비용 비교
- **파일**: task/PathfindingEngine.java
- **작업**: 여러 경로 중 최적 선택. comparePaths(Path a, Path b) — 비용, 위험도, 시간 종합 비교.
- **상수**: 없음
- **의존**: 076

### 097. PathfindingEngine — 이동 애니메이션 연동
- **파일**: task/PathfindingEngine.java
- **작업**: 이동 중 상태에 따른 애니메이션 트리거. 걷기/달리기/수영/점프/웅크리기. companion 상태 설정.
- **상수**: 없음
- **의존**: 079

### 098. PathfindingEngine — 장거리 이동 체력/배고픔 예측
- **파일**: task/PathfindingEngine.java
- **작업**: 경로 길이로 소모 체력/배고픔 예측. 음식 필요량 계산. 부족하면 이동 전 경고.
- **상수**: `HUNGER_PER_BLOCK = 0.005`
- **의존**: 076

### 099. PathfindingEngine — 경로 API (통합)
- **파일**: task/PathfindingEngine.java
- **작업**: findPath(BlockPos from, BlockPos to, PathOptions options) — 통합 API. 옵션: avoidDanger, allowBreak, allowPlace, maxCost.
- **상수**: 없음
- **의존**: 051

### 100. PathfindingEngine — 성능 벤치마크
- **파일**: task/PathfindingEngine.java
- **작업**: 경로 계산 시간 측정. 100블록/500블록/1000블록 벤치마크. 목표: 100블록 < 50ms, 500블록 < 200ms.
- **상수**: `TARGET_100_MS = 50`, `TARGET_500_MS = 200`
- **의존**: 099

---

## C. 장애물 대응 (101-140)

### 101. PathfindingEngine — 1블록 벽 파괴 통과
- **파일**: task/PathfindingEngine.java
- **작업**: 경로 상 1블록 벽 → 파괴 후 통과. DigController 호출. 파괴 가능 블록만. 베드록/흑요석 제외.
- **상수**: 없음
- **의존**: 073

### 102. PathfindingEngine — 2블록 절벽 점프
- **파일**: task/PathfindingEngine.java
- **작업**: 2블록 높이 장애물 → 점프로 넘기. 점프 높이 1.25블록. 1블록 정밀 점프.
- **상수**: `MAX_JUMP_HEIGHT = 1.25`
- **의존**: 055

### 103. PathfindingEngine — 3블록+ 우회
- **파일**: task/PathfindingEngine.java
- **작업**: 3블록+ 높이 장애물 → 파괴/점프 불가 → 좌/우/뒤 우회 경로 탐색. 20블록 반경 내 우회.
- **상수**: `DETOUR_SEARCH_RADIUS = 20`
- **의존**: 075

### 104. PathfindingEngine — 웅크리기 통과
- **파일**: task/PathfindingEngine.java
- **작업**: 1.5블록 높이 공간 → 웅크리기 통과. companion.setSneaking(true). 통과 후 해제.
- **상수**: 없음
- **의존**: 087

### 105. PathfindingEngine — 사다리 올라가기
- **파일**: task/PathfindingEngine.java
- **작업**: 사다리 블록 감지 → 사다리 방향으로 이동 + 점프 홀드. 연속 올라가기.
- **상수**: 없음
- **의존**: 058

### 106. PathfindingEngine — 사다리 내려가기
- **파일**: task/PathfindingEngine.java
- **작업**: 사다리에서 아래로 이동. 웅크리기로 천천히 내려가기. 떨어짐 방지.
- **상수**: 없음
- **의존**: 058

### 107. PathfindingEngine — 문 열고 통과
- **파일**: task/PathfindingEngine.java
- **작업**: 나무문 감지 → interact() 열기 → 통과 → 뒤에서 interact() 닫기. 문 상태 확인 후 조건부.
- **상수**: 없음
- **의존**: 059

### 108. PathfindingEngine — 울타리문 열고 통과
- **파일**: task/PathfindingEngine.java
- **작업**: 울타리문 감지 → interact() 열기 → 통과 → 닫기. 동물 탈출 방지를 위해 항상 닫기.
- **상수**: 없음
- **의존**: 060

### 109. PathfindingEngine — 트랩도어 통과
- **파일**: task/PathfindingEngine.java
- **작업**: 열린 트랩도어 → 낙하 or 사다리 대용. 닫힌 트랩도어 → interact() 열기. 수직 이동 활용.
- **상수**: 없음
- **의존**: 059

### 110. PathfindingEngine — 겹친 블록(눈/카펫) 통과
- **파일**: task/PathfindingEngine.java
- **작업**: 눈 레이어/카펫 위 이동. 높이 보정. 경로 비용에 반영.
- **상수**: 없음
- **의존**: 054

### 111. PathfindingEngine — 침대/하프블록 올라가기
- **파일**: task/PathfindingEngine.java
- **작업**: 반블록 높이 올라가기. 점프 없이 자연 올라가기. 침대 위 이동.
- **상수**: 없음
- **의존**: 054

### 112. PathfindingEngine — 현수식 다리 만들기
- **파일**: task/PathfindingEngine.java
- **작업**: 넓은 빈 공간 → 블록 다리 건설. 웅크리기 + 뒤로 설치. 최대 20블록 길이.
- **상수**: `MAX_BRIDGE_LENGTH = 20`
- **의존**: 074

### 113. PathfindingEngine — 물 건너기 판단
- **파일**: task/PathfindingEngine.java
- **작업**: 경로에 물 → 수영/보트/다리 중 최적 선택. 폭/깊이/인벤 기반 판단.
- **상수**: 없음
- **의존**: 057

### 114. PathfindingEngine — 용암 우회
- **파일**: task/PathfindingEngine.java
- **작업**: 용암 블록 2블록 여유 우회. 화염 저항 포션 있으면 근접 통과 허용.
- **상수**: `LAVA_SAFETY_MARGIN = 2`
- **의존**: 061

### 115. PathfindingEngine — 절벽 가장자리 안전
- **파일**: task/PathfindingEngine.java
- **작업**: 3블록+ 낙하 절벽 가장자리에서 1블록 여유 유지. 가장자리 통과 시 웅크리기.
- **상수**: `CLIFF_SAFETY_MARGIN = 1`
- **의존**: 056

### 116. PathfindingEngine — 거미줄 통과
- **파일**: task/PathfindingEngine.java
- **작업**: 거미줄 블록 → 통과 가능하지만 매우 느림(비용 ×10). 검 있으면 파괴 후 통과(비용 ×3).
- **상수**: `COBWEB_COST = 10.0`, `COBWEB_CUT_COST = 3.0`
- **의존**: 053

### 117. PathfindingEngine — 베리 덤불 통과
- **파일**: task/PathfindingEngine.java
- **작업**: 달콤한 열매 덤불 → 통과 시 대미지. 비용 +5. 우회 가능하면 우회 우선.
- **상수**: `BERRY_BUSH_COST = 5.0`
- **의존**: 061

### 118. PathfindingEngine — 파우더 스노우 감지
- **파일**: task/PathfindingEngine.java
- **작업**: 파우더 스노우 → 가죽 부츠 있으면 통과. 없으면 빠짐. 비용 +10 or 회피.
- **상수**: 없음
- **의존**: 061

### 119. PathfindingEngine — 레일 위 이동
- **파일**: task/PathfindingEngine.java
- **작업**: 레일 블록 위 걷기 허용. 마인카트 인벤에 있으면 마인카트 사용 제안.
- **상수**: 없음
- **의존**: 054

### 120. PathfindingEngine — 피스톤/이동 블록 대응
- **파일**: task/PathfindingEngine.java
- **작업**: 피스톤 작동 감지 → 경로 재계산. 이동 블록 경로 차단/생성 반영.
- **상수**: 없음
- **의존**: 065

### 121. PathfindingEngine — 다중 장애물 복합 처리
- **파일**: task/PathfindingEngine.java
- **작업**: 연속 장애물(벽+물+절벽) 복합 처리. 장애물 시퀀스 분석 후 최적 해결 순서 결정.
- **상수**: 없음
- **의존**: 101-120

### 122. PathfindingEngine — 장애물 해결 실패 시 대안
- **파일**: task/PathfindingEngine.java
- **작업**: 장애물 해결 실패 → 즉시 대안 경로 탐색. 해당 장애물 위치 비용 무한으로 설정 후 재계산.
- **상수**: 없음
- **의존**: 075

### 123. PathfindingEngine — 장애물 통과 시간 추정
- **파일**: task/PathfindingEngine.java
- **작업**: 각 장애물 통과 예상 시간 계산. 벽 파괴 = 도구 기반 시간, 다리 = 블록 수 × 4틱, 점프 = 5틱.
- **상수**: 없음
- **의존**: 076

### 124. PathfindingEngine — 인벤 기반 장애물 판단
- **파일**: task/PathfindingEngine.java
- **작업**: 곡괭이 없으면 벽 파괴 불가. 블록 없으면 다리/발판 불가. 인벤 확인 후 가능한 방법만 시도.
- **상수**: 없음
- **의존**: 073, 074

### 125. PathfindingEngine — 장애물 해결 보고
- **파일**: task/PathfindingEngine.java
- **작업**: 장애물 해결 시 보고. "벽 부쉈어", "다리 만들었어", "돌아가야 해" 등. status code OBSTACLE_RESOLVED.
- **상수**: 없음
- **의존**: 121

### 126. PathfindingEngine — 엘리베이터(워터) 활용
- **파일**: task/PathfindingEngine.java
- **작업**: 소울샌드+물 기포 기둥(엘리베이터) 감지 → 수직 이동에 활용. 빠른 상승.
- **상수**: 없음
- **의존**: 057

### 127. PathfindingEngine — 엘리베이터(마그마) 감지
- **파일**: task/PathfindingEngine.java
- **작업**: 마그마 블록+물 기포 기둥 → 하강에 활용. 빠른 하강.
- **상수**: 없음
- **의존**: 057

### 128. PathfindingEngine — 계단 블록 이동
- **파일**: task/PathfindingEngine.java
- **작업**: 계단 블록 올라가기/내려가기. 반블록 높이 올라가기 자연스럽게. 점프 불필요.
- **상수**: 없음
- **의존**: 111

### 129. PathfindingEngine — 반블록 경로 최적화
- **파일**: task/PathfindingEngine.java
- **작업**: 반블록이 연속된 계단 구조 감지 → 계단 이동 모드. 점프 없이 자연 올라가기.
- **상수**: 없음
- **의존**: 128

### 130. PathfindingEngine — 네더 지형 특수 처리
- **파일**: task/PathfindingEngine.java
- **작업**: 네더의 복잡한 지형(용암 호수, 절벽, 기둥) 특수 처리. 용암 회피 강화. 다리 건설 빈번.
- **상수**: 없음
- **의존**: 114

### 131. PathfindingEngine — 엔드 지형 특수 처리
- **파일**: task/PathfindingEngine.java
- **작업**: 엔드 보이드 회피. 엔드스톤 섬 간 이동 불가(엔더 진주 없으면). 보이드 낙하 = 사망.
- **상수**: `END_VOID_Y = 0`
- **의존**: 056

### 132. PathfindingEngine — 동굴 지형 탐색
- **파일**: task/PathfindingEngine.java
- **작업**: 동굴 내 복잡한 3D 지형 경로 탐색. 수직 이동 빈번. 좁은 통로. 분기점 기억.
- **상수**: 없음
- **의존**: 087

### 133. PathfindingEngine — 심층 암석 지형
- **파일**: task/PathfindingEngine.java
- **작업**: y=0 이하 심층 암석 지형 특수 처리. 딥슬레이트 파괴 시간 증가. 경로 비용 보정.
- **상수**: 없음
- **의존**: 073

### 134. PathfindingEngine — 바이옴별 이동 보정
- **파일**: task/PathfindingEngine.java
- **작업**: 정글 → 밀림 통과 느림. 사막 → 선인장 회피. 늪 → 물 많음. 바이옴별 경로 비용 보정.
- **상수**: 없음
- **의존**: 086

### 135. PathfindingEngine — 눈/빙판 바이옴 처리
- **파일**: task/PathfindingEngine.java
- **작업**: 빙판 미끄러짐 보정. 눈 1블록 높이 걸림. 파우더 스노우 주의. 겨울 바이옴 특수.
- **상수**: 없음
- **의존**: 118

### 136. PathfindingEngine — 나무 위 이동
- **파일**: task/PathfindingEngine.java
- **작업**: 정글 나무 등 큰 나무 위에서 이동. 잎 블록 위 걷기. 나무 간 점프(1블록 갭).
- **상수**: 없음
- **의존**: 072

### 137. PathfindingEngine — 지붕 위 이동
- **파일**: task/PathfindingEngine.java
- **작업**: 건물 지붕 위 이동 허용. 계단 블록 지붕 경사 이동. 낙하 주의.
- **상수**: 없음
- **의존**: 128

### 138. PathfindingEngine — 장애물 해결 통계
- **파일**: task/PathfindingEngine.java
- **작업**: 장애물 종류별 해결 횟수/실패 횟수 통계. getObstacleStats() 반환. 학습 시스템 연동.
- **상수**: 없음
- **의존**: 121

### 139. PathfindingEngine — 경로 품질 점수
- **파일**: task/PathfindingEngine.java
- **작업**: 경로 품질 0-100 점수. 직선성, 안전도, 속도, 장애물 수 종합. getPathQuality() 반환.
- **상수**: 없음
- **의존**: 076

### 140. PathfindingEngine — Baritone 수준 벤치마크
- **파일**: task/PathfindingEngine.java
- **작업**: Baritone과 동일 시나리오 벤치마크. 평탄지 500블록, 동굴 200블록, 네더 300블록. 경로 품질+속도 비교 목표.
- **상수**: 없음
- **의존**: 100

---

## D. 위험 회피 경로 (141-170)

### 141. PathfindingEngine — 용암 주변 2블록 회피
- **파일**: task/PathfindingEngine.java
- **작업**: 용암 블록 주변 2블록을 위험 존으로 마킹. 경로 비용 +50. 용암 근처 이동 최소화.
- **상수**: `LAVA_DANGER_ZONE = 2`, `LAVA_ZONE_COST = 50.0`
- **의존**: 061

### 142. PathfindingEngine — 선인장 1블록 회피
- **파일**: task/PathfindingEngine.java
- **작업**: 선인장 블록 인접 1블록 회피. 경로 비용 +20. 접촉 대미지 방지.
- **상수**: `CACTUS_DANGER_ZONE = 1`, `CACTUS_ZONE_COST = 20.0`
- **의존**: 061

### 143. PathfindingEngine — 절벽 가장자리 1블록 여유
- **파일**: task/PathfindingEngine.java
- **작업**: 4블록+ 낙하 절벽 가장자리에서 1블록 안쪽으로 경로 설정. 가장자리 비용 +30.
- **상수**: `CLIFF_EDGE_COST = 30.0`
- **의존**: 115

### 144. PathfindingEngine — 깊은 물 우회 (보트 없으면)
- **파일**: task/PathfindingEngine.java
- **작업**: 수심 3블록+ 물 → 보트 없으면 우회 경로 선호. 익사 위험. 보트 있으면 정상 비용.
- **상수**: `DEEP_WATER_THRESHOLD = 3`, `DEEP_WATER_COST = 40.0`
- **의존**: 057

### 145. PathfindingEngine — 몹 스포너 경계
- **파일**: task/PathfindingEngine.java
- **작업**: 몹 스포너 감지(시야 내) 시 주변 8블록 경계 구역. 경로 비용 +15. 전투 준비 상태로 통과.
- **상수**: `SPAWNER_DANGER_ZONE = 8`, `SPAWNER_ZONE_COST = 15.0`
- **의존**: 없음

### 146. PathfindingEngine — 마그마 블록 회피
- **파일**: task/PathfindingEngine.java
- **작업**: 마그마 블록 위 이동 시 대미지. 웅크리기로 대미지 방지 가능. 비용 +10.
- **상수**: `MAGMA_BLOCK_COST = 10.0`
- **의존**: 061

### 147. PathfindingEngine — 캠프파이어 회피
- **파일**: task/PathfindingEngine.java
- **작업**: 캠프파이어 블록 위 이동 시 대미지. 1블록 회피. 비용 +15.
- **상수**: `CAMPFIRE_COST = 15.0`
- **의존**: 061

### 148. PathfindingEngine — 위더 장미 회피
- **파일**: task/PathfindingEngine.java
- **작업**: 위더 장미(네더) 1블록 회피. 위더 효과 위험. 비용 +25.
- **상수**: `WITHER_ROSE_COST = 25.0`
- **의존**: 061

### 149. PathfindingEngine — 어둠 구간 경계
- **파일**: task/PathfindingEngine.java
- **작업**: 밝기 0 구간은 몹 스폰 위험. 비용 +5. 횃불 설치 가능하면 설치 후 통과.
- **상수**: `DARK_ZONE_COST = 5.0`
- **의존**: 없음

### 150. PathfindingEngine — TNT 감지 우회
- **파일**: task/PathfindingEngine.java
- **작업**: TNT 블록 감지 시 10블록 우회. 레드스톤 연결 확인. 폭발 위험.
- **상수**: `TNT_DANGER_ZONE = 10`
- **의존**: 없음

### 151. PathfindingEngine — 트립와이어 감지
- **파일**: task/PathfindingEngine.java
- **작업**: 트립와이어 훅 감지 → 트립와이어 우회. 함정 회피. 비용 +20.
- **상수**: `TRIPWIRE_COST = 20.0`
- **의존**: 없음

### 152. PathfindingEngine — 압력판 주의
- **파일**: task/PathfindingEngine.java
- **작업**: 압력판 감지 → 연결 장치 불명이면 우회. 알려진 안전 압력판만 통과.
- **상수**: `PRESSURE_PLATE_COST = 10.0`
- **의존**: 없음

### 153. PathfindingEngine — 보이드 근접 경고
- **파일**: task/PathfindingEngine.java
- **작업**: y=0 이하(엔드) 또는 y=-64 이하(오버월드 버그) 근처에서 경고. 절대 보이드 진입 금지.
- **상수**: 없음
- **의존**: 131

### 154. PathfindingEngine — 전투 중 안전 경로
- **파일**: task/PathfindingEngine.java
- **작업**: 전투 중 후퇴 경로 계산 시 안전 우선. 절벽/용암 방향 후퇴 금지. 안전한 방향만.
- **상수**: 없음
- **의존**: 141, 143

### 155. PathfindingEngine — 야간 안전 경로
- **파일**: task/PathfindingEngine.java
- **작업**: 밤에는 밝은 구간(횃불/글로우스톤 있는) 경로 우선. 어둠 구간 비용 증가.
- **상수**: `NIGHT_DARK_EXTRA_COST = 10.0`
- **의존**: 149

### 156. PathfindingEngine — 비 오는 날 경로
- **파일**: task/PathfindingEngine.java
- **작업**: 비 오면 미끄러짐 없음(MC에서는). 단 천둥 시 번개 위험. 높은 곳 회피 옵션.
- **상수**: 없음
- **의존**: 없음

### 157. PathfindingEngine — 적대 영역 회피
- **파일**: task/PathfindingEngine.java
- **작업**: 최근 적대 몹 다수 발견 구역 기억 → 경로 비용 증가. MemorySystem 연동.
- **상수**: `HOSTILE_AREA_COST = 15.0`
- **의존**: MemorySystem

### 158. PathfindingEngine — 위험 회피 레벨 설정
- **파일**: task/PathfindingEngine.java
- **작업**: DangerAvoidance enum { NONE, LOW, MEDIUM, HIGH }. 레벨별 위험 비용 배수. 플레이어 설정 가능.
- **상수**: `LOW_MULT = 1.0`, `MEDIUM_MULT = 2.0`, `HIGH_MULT = 5.0`
- **의존**: 없음

### 159. PathfindingEngine — 성격별 위험 회피
- **파일**: task/PathfindingEngine.java
- **작업**: PersonalityType에 따라 위험 회피 레벨 자동 설정. CAUTIOUS → HIGH, BRAVE → LOW, BALANCED → MEDIUM.
- **상수**: 없음
- **의존**: 158

### 160. PathfindingEngine — 위험 구간 보고
- **파일**: task/PathfindingEngine.java
- **작업**: 경로에 위험 구간 포함 시 이동 전 보고. "용암 근처 지나가야 해", "어두운 곳 있어" 등.
- **상수**: 없음
- **의존**: 076

### 161. PathfindingEngine — 위험 구간 통과 중 경계
- **파일**: task/PathfindingEngine.java
- **작업**: 위험 구간 통과 중 시야 스캔 빈도 2배. 이동 속도 70%. 준비 상태 유지.
- **상수**: `DANGER_ZONE_SPEED_MULT = 0.7`, `DANGER_SCAN_MULTIPLIER = 2`
- **의존**: 없음

### 162. PathfindingEngine — 낙하 대미지 계산
- **파일**: task/PathfindingEngine.java
- **작업**: 낙하 높이별 대미지 계산. 4블록 = 1HP, 5블록 = 2HP... 현재 HP와 비교하여 허용 여부 판단.
- **상수**: `FALL_DAMAGE_START = 4`
- **의존**: 056

### 163. PathfindingEngine — 페더 폴링 인챈트 확인
- **파일**: task/PathfindingEngine.java
- **작업**: 부츠에 페더 폴링 인챈트 → 낙하 대미지 감소. 더 높은 낙하 허용. 인챈트 레벨별 보정.
- **상수**: 없음
- **의존**: 162

### 164. PathfindingEngine — 안전한 낙하 지점 찾기
- **파일**: task/PathfindingEngine.java
- **작업**: 높은 곳에서 내려갈 때 물/건초 더미/슬라임 블록 착지 지점 탐색. 안전 착지 우선.
- **상수**: 없음
- **의존**: 056

### 165. PathfindingEngine — 포탈 근처 경계
- **파일**: task/PathfindingEngine.java
- **작업**: 네더 포탈 근처에서 좀비 피글린/가스트 경계. 포탈 근처 5블록 경계 구역.
- **상수**: `PORTAL_DANGER_ZONE = 5`
- **의존**: 없음

### 166. PathfindingEngine — 가디언 빔 회피
- **파일**: task/PathfindingEngine.java
- **작업**: 해양 사원 근처에서 가디언 빔 공격 경계. 물속 이동 시 가디언 시야 밖 이동 시도.
- **상수**: 없음
- **의존**: 없음

### 167. PathfindingEngine — 워든 소리 지역 회피
- **파일**: task/PathfindingEngine.java
- **작업**: 딥다크 바이옴(스컬크 센서 주변) → 웅크리기 + 천천히 이동. 소리 최소화. 워든 소환 방지.
- **상수**: `SCULK_SNEAK_ZONE = 8`
- **의존**: 없음

### 168. PathfindingEngine — 위험 회피 통계
- **파일**: task/PathfindingEngine.java
- **작업**: 회피한 위험 종류/횟수 통계. 대미지 방지량 추정. getDangerAvoidanceStats() 반환.
- **상수**: 없음
- **의존**: 141-167

### 169. PathfindingEngine — 위험 지도 구축
- **파일**: task/PathfindingEngine.java
- **작업**: 탐색한 영역의 위험 블록 위치 기억. MemorySystem에 위험 POI 저장. 재방문 시 활용.
- **상수**: 없음
- **의존**: MemorySystem

### 170. PathfindingEngine — 안전 경로 최적화
- **파일**: task/PathfindingEngine.java
- **작업**: 위험 회피와 경로 효율 균형. 10% 더 긴 경로가 훨씬 안전하면 안전 경로 선택. 비용/안전 트레이드오프.
- **상수**: `SAFETY_PREFERENCE_THRESHOLD = 1.1`
- **의존**: 096

---

## E. 플레이어 명령 최우선 (171-200)

### 171. TaskController — PlayerCommandDetector 구현
- **파일**: task/PlayerCommandDetector.java (기존 확장 or 신규)
- **작업**: hasPendingCommand(CompanionEntity) — 플레이어 채팅/음성 명령 큐 확인. 미처리 명령 있으면 true.
- **상수**: 없음
- **의존**: 없음

### 172. TaskController — 모든 태스크 시작부 명령 체크
- **파일**: task/TaskController.java
- **작업**: 모든 태스크 tick() 시작부에 PlayerCommandDetector.hasPendingCommand() 체크. true면 interruptCurrentTask() 호출.
- **상수**: 없음
- **의존**: 171

### 173. TaskController — interruptCurrentTask() 메서드
- **파일**: task/TaskController.java
- **작업**: 현재 실행 중 태스크 상태 저장 → 태스크 일시중지 → 플레이어 명령 실행 모드 전환.
- **상수**: 없음
- **의존**: 172

### 174. TaskController — 태스크 상태 저장
- **파일**: task/TaskController.java
- **작업**: SavedTaskState record(TaskType type, BlockPos location, int progress, Map<String,Object> context). 현재 태스크 상태 스냅샷.
- **상수**: 없음
- **의존**: 173

### 175. TaskController — 채굴 태스크 중단
- **파일**: task/TaskController.java
- **작업**: 채굴 중 명령 → 채굴 위치/깊이/방향/인벤 상태 저장 → 즉시 중단 → 플레이어에게 이동.
- **상수**: 없음
- **의존**: 174

### 176. TaskController — 건축 태스크 중단
- **파일**: task/TaskController.java
- **작업**: 건축 중 명령 → 완료 블록 목록/남은 블록 목록 저장 → 즉시 중단 → 플레이어에게 이동.
- **상수**: 없음
- **의존**: 174

### 177. TaskController — 농사 태스크 중단
- **파일**: task/TaskController.java
- **작업**: 수확/파종 중 명령 → 완료 밭/남은 밭 저장 → 즉시 중단.
- **상수**: 없음
- **의존**: 174

### 178. TaskController — 탐색 태스크 중단
- **파일**: task/TaskController.java
- **작업**: 탐색/이동 중 명령 → 현재 위치/목적지/진행률 저장 → 즉시 중단.
- **상수**: 없음
- **의존**: 174

### 179. TaskController — 전투 태스크 중단
- **파일**: task/TaskController.java
- **작업**: CombatController와 연동. 전투 중 명령 → 전투 상태 저장 → 안전 후퇴 → 명령 실행.
- **상수**: 없음
- **의존**: 174, CombatController (CODEX1)

### 180. TaskController — 명령 실행 후 이전 태스크 재개 판단
- **파일**: task/TaskController.java
- **작업**: 명령 완료 후 savedTaskState 확인. 재개 가능하면 "아까 하던 거 이어서 할까?" 제안. 불가능하면 대기.
- **상수**: 없음
- **의존**: 174

### 181. TaskController — 자동 재개 판단 기준
- **파일**: task/TaskController.java
- **작업**: 중단 후 30초 내 명령 완료 → 자동 재개 제안. 30초 이상 → "다시 할까?" 질문. 5분 이상 → 태스크 폐기.
- **상수**: `AUTO_RESUME_TICKS = 600`, `ASK_RESUME_TICKS = 6000`
- **의존**: 180

### 182. TaskController — 플레이어에게 이동
- **파일**: task/TaskController.java
- **작업**: 명령 수신 후 플레이어 3블록 이내로 이동. 도착 후 명령 실행 시작. 이동 중에도 명령 해석 시작.
- **상수**: `COMMAND_APPROACH_DIST = 3.0`
- **의존**: 173

### 183. TaskController — "이리와" 명령 즉시 처리
- **파일**: task/TaskController.java
- **작업**: "이리와"/"와"/"오세요" 등 호출 명령 감지 시 모든 작업 즉시 중단 + 플레이어에게 달려가기. sprint 활성.
- **상수**: 없음
- **의존**: 172

### 184. TaskController — "멈춰" 명령 즉시 처리
- **파일**: task/TaskController.java
- **작업**: "멈춰"/"스톱"/"그만" 등 정지 명령 감지 시 모든 행동 즉시 정지. 제자리 대기.
- **상수**: 없음
- **의존**: 172

### 185. TaskController — "따라와" 명령 처리
- **파일**: task/TaskController.java
- **작업**: "따라와" 명령 시 현재 태스크 중단 → 따라가기 모드 전환. 이전 태스크 상태 저장.
- **상수**: 없음
- **의존**: 173

### 186. TaskController — AutonomousActivityController 명령 중단
- **파일**: task/TaskController.java
- **작업**: 자율 행동(일일 루틴/장기 목표) 중에도 플레이어 명령 즉시 중단. 자율 활동은 항상 명령보다 후순위.
- **상수**: 없음
- **의존**: 172

### 187. TaskController — ActionRegistry 명령 인터럽트
- **파일**: task/TaskController.java
- **작업**: ActionRegistry 실행 중인 액션에 interrupt() 시그널. 액션이 clean shutdown 후 명령 실행.
- **상수**: 없음
- **의존**: 173

### 188. TaskController — 명령 큐 우선순위
- **파일**: task/TaskController.java
- **작업**: CommandPriority enum { IMMEDIATE, HIGH, NORMAL, LOW }. 플레이어 직접 명령 = IMMEDIATE. 자율 제안 = LOW.
- **상수**: 없음
- **의존**: 171

### 189. TaskController — 명령 충돌 해결
- **파일**: task/TaskController.java
- **작업**: 연속 명령 시 최신 명령 우선. "채굴해" → (3초 후) "건축해" → 채굴 취소 + 건축 실행.
- **상수**: 없음
- **의존**: 188

### 190. TaskController — 명령 응답 시간 측정
- **파일**: task/TaskController.java
- **작업**: 명령 수신 → 실행 시작까지 시간 측정. 목표: 10틱(0.5초) 이내. 느리면 로그 경고.
- **상수**: `TARGET_RESPONSE_TICKS = 10`
- **의존**: 172

### 191. TaskController — "잠깐만" 응답 금지
- **파일**: task/TaskController.java
- **작업**: 어떤 상황에서도 "잠깐만", "나중에", "바빠서" 등 명령 지연 응답 금지. 즉시 수락 강제.
- **상수**: 없음
- **의존**: 172

### 192. TaskController — 명령 중단 로그
- **파일**: task/TaskController.java
- **작업**: 명령으로 인한 태스크 중단 로그 기록. 중단된 태스크 타입, 진행률, 명령 내용 기록.
- **상수**: 없음
- **의존**: 173

### 193. TaskController — 명령 실행 확인 응답
- **파일**: task/TaskController.java
- **작업**: 명령 수신 즉시 확인 응답 발송. status code COMMAND_ACKNOWLEDGED. ResponseTemplateLoader.get("command_ack_*") 변형.
- **상수**: 없음
- **의존**: 172

### 194. TaskController — 명령 실행 완료 보고
- **파일**: task/TaskController.java
- **작업**: 명령 실행 완료 시 보고. "다 했어", "완료" 등. ResponseTemplateLoader.get("command_done_*").
- **상수**: 없음
- **의존**: 없음

### 195. TaskController — 명령 실행 실패 보고
- **파일**: task/TaskController.java
- **작업**: 명령 실행 실패 시 사유 보고. "못 하겠어, 도구가 없어", "길이 막혔어" 등 구체적 사유.
- **상수**: 없음
- **의존**: 없음

### 196. TaskController — 복합 명령 처리
- **파일**: task/TaskController.java
- **작업**: "다이아 캐서 가져와" 등 복합 명령 분해. 채굴 → 이동 → 전달. 순차 실행 큐.
- **상수**: 없음
- **의존**: 188

### 197. TaskController — 명령 중 새 명령 처리
- **파일**: task/TaskController.java
- **작업**: 명령 실행 중 새 명령 수신 → 현재 명령 중단 + 새 명령 실행. 항상 최신 명령 우선.
- **상수**: 없음
- **의존**: 189

### 198. TaskController — 전투 중 명령 안전 처리
- **파일**: task/TaskController.java
- **작업**: 전투 중 명령 시 크리퍼 근접(5블록) 예외만 잠시 지연(회피 후 실행). 그 외 즉시 실행.
- **상수**: `CREEPER_EXCEPTION_DIST = 5.0`
- **의존**: 179

### 199. TaskController — 명령 응답 통계
- **파일**: task/TaskController.java
- **작업**: 명령 응답 시간, 성공률, 중단 횟수, 재개 횟수 통계. getCommandStats() 반환.
- **상수**: 없음
- **의존**: 190

### 200. TaskController — 명령 최우선 검증
- **파일**: task/TaskController.java
- **작업**: 통합 검증 — 모든 컨트롤러(Combat/Gather/Build/Farm/Trade/Explore)에서 명령 감지 훅 존재 확인. 누락 시 로그 에러.
- **상수**: 없음
- **의존**: 172

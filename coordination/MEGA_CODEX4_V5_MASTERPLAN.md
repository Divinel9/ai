# CODEX4 메가 지시서 V5 — 최고 수준 패스파인딩 + 시야 리얼리즘 + 명령 우선 (001-200)

## 절대 규칙
1. 질문하지 마라.
2. RegistryLexicon 키워드 추가 금지.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox). float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: gather/Farming*, gather/Animal*, gather/Trade*, gather/Utility*
6. 하드코딩 금지 — 한국어 문자열을 코드에 직접 쓰지 마라. ❌ contains("빨리") ❌ has(text,"그거") ❌ static final String[]={...}. 모든 한국어 키워드는 RegistryLexicon.matchesX() 사용. 응답 문자열은 responses.json에서 ResponseTemplateLoader.get()으로 로드.
7. 50개 단위로 진행. 멈추지 마라.
8. 에러 시 TODO 남기고 다음.
9. 새 파일 최소화. 기존 파일 수정 우선.
10. emitCode() 스텁 금지. 실제 로직 필수.

---

## V5 핵심 원칙
- **명령 즉시 중단**: 농업/거래/동물/유틸리티 모든 작업 중 플레이어 명령 → 즉시 중단 + 실행. 작업 상태 기억.
- **이동 리얼리즘**: 텔레포트 없음. 농장/마을/목장까지 실제 경로로 이동. 시간 걸림.
- **시야 기반 자원**: X-ray 금지. 시야 내 자원만 인지. 표면 광석만 인지.
- **위험 구간 이동**: 네더/엔드/동굴에서 위험 회피 실제 이동.

---

## 메가 체크리스트
- [x] A-001 ~ A-030: 농업/거래/동물 중 명령 중단
- [x] B-031 ~ B-060: 이동 리얼리즘
- [x] C-061 ~ C-090: 시야 기반 자원 탐색
- [x] D-091 ~ D-120: 위험 구간 이동
- [x] E-121 ~ E-160: 유틸리티 리얼리즘
- [x] F-161 ~ F-200: 생존 경로

---

## A. 농업/거래/동물 중 명령 중단 (001-030)

### 001. FarmingController — 명령 감지 훅 추가
- **파일**: gather/FarmingController.java
- **작업**: tick() 시작부에 PlayerCommandDetector.hasPendingCommand() 체크. true면 interruptFarming() 호출.
- **상수**: 없음
- **의존**: PlayerCommandDetector (CODEX3)

### 002. FarmingController — interruptFarming() 메서드
- **파일**: gather/FarmingController.java
- **작업**: 현재 농업 상태 저장. SavedFarmState record(FarmType type, BlockPos fieldPos, int harvestedCount, int totalCount). 즉시 중단.
- **상수**: 없음
- **의존**: 001

### 003. FarmingController — 수확 중 중단
- **파일**: gather/FarmingController.java
- **작업**: 작물 수확 중 명령 → 수확 완료 블록/남은 블록 저장 → 중단. 수확 중인 블록은 마저 수확(1틱).
- **상수**: 없음
- **의존**: 002

### 004. FarmingController — 파종 중 중단
- **파일**: gather/FarmingController.java
- **작업**: 파종 중 명령 → 파종 완료 밭/남은 밭 저장 → 중단. 씨앗 인벤 상태 보존.
- **상수**: 없음
- **의존**: 002

### 005. FarmingController — 관개 중 중단
- **파일**: gather/FarmingController.java
- **작업**: 물 양동이 사용 중 명령 → 물 설치 완료/미완료 저장 → 중단.
- **상수**: 없음
- **의존**: 002

### 006. FarmingController — 농업 재개
- **파일**: gather/FarmingController.java
- **작업**: 명령 완료 후 savedFarmState 존재 시 resumeFarming() 호출. 저장된 위치로 이동 → 이어서 작업.
- **상수**: 없음
- **의존**: 002

### 007. FarmingController — 재개 시 밭 상태 확인
- **파일**: gather/FarmingController.java
- **작업**: 재개 시 밭 블록 변경 확인. 다른 사람이 수확했으면 상태 갱신. 밭 파괴됐으면 재개 취소.
- **상수**: 없음
- **의존**: 006

### 008. TradeController — 명령 감지 훅 추가
- **파일**: gather/TradeController.java
- **작업**: tick() 시작부에 PlayerCommandDetector.hasPendingCommand() 체크. true면 interruptTrading() 호출.
- **상수**: 없음
- **의존**: PlayerCommandDetector (CODEX3)

### 009. TradeController — interruptTrading() 메서드
- **파일**: gather/TradeController.java
- **작업**: 거래 화면 닫기. 진행 중 거래 롤백(교환 전이면). SavedTradeState 저장(주민 ID, 거래 목적, 진행도).
- **상수**: 없음
- **의존**: 008

### 010. TradeController — 거래 중 중단
- **파일**: gather/TradeController.java
- **작업**: 아이템 교환 중 명령 → 현재 교환 완료(원자적) → 다음 교환 안 함 → 중단. 부분 거래 상태 보존.
- **상수**: 없음
- **의존**: 009

### 011. TradeController — 거래 재개
- **파일**: gather/TradeController.java
- **작업**: 명령 완료 후 savedTradeState → 주민에게 다시 이동 → 거래 화면 열기 → 이어서 거래.
- **상수**: 없음
- **의존**: 009

### 012. TradeController — 주민 이동 확인
- **파일**: gather/TradeController.java
- **작업**: 재개 시 주민이 이동했으면 새 위치로 이동. 주민 사망했으면 재개 취소 + 보고.
- **상수**: 없음
- **의존**: 011

### 013. AnimalController — 명령 감지 훅 추가
- **파일**: gather/AnimalController.java
- **작업**: tick() 시작부에 PlayerCommandDetector.hasPendingCommand() 체크. true면 interruptAnimalTask() 호출.
- **상수**: 없음
- **의존**: PlayerCommandDetector (CODEX3)

### 014. AnimalController — interruptAnimalTask() 메서드
- **파일**: gather/AnimalController.java
- **작업**: 교배/양털 깎기/우유 짜기 중 즉시 중단. SavedAnimalState(AnimalTaskType, targetAnimalId, progress) 저장.
- **상수**: 없음
- **의존**: 013

### 015. AnimalController — 교배 중 중단
- **파일**: gather/AnimalController.java
- **작업**: 동물 교배 시도 중 명령 → 교배 완료 안 했으면 음식 인벤 복귀 → 중단. 교배 성공했으면 상태 기록.
- **상수**: 없음
- **의존**: 014

### 016. AnimalController — 양털 깎기 중 중단
- **파일**: gather/AnimalController.java
- **작업**: 가위로 양털 깎는 중 명령 → 현재 양 완료 → 다음 양 안 함 → 중단.
- **상수**: 없음
- **의존**: 014

### 017. AnimalController — 우유 짜기 중 중단
- **파일**: gather/AnimalController.java
- **작업**: 양동이로 소 우유 짜는 중 명령 → 완료 or 중단 → 양동이 상태 보존.
- **상수**: 없음
- **의존**: 014

### 018. AnimalController — 동물 태스크 재개
- **파일**: gather/AnimalController.java
- **작업**: savedAnimalState → 동물 아직 근처에 있으면 재개. 동물 이동했으면 새 위치로 이동 or 취소.
- **상수**: 없음
- **의존**: 014

### 019. FarmingController — 비료(뼛가루) 사용 중 중단
- **파일**: gather/FarmingController.java
- **작업**: 뼛가루 사용 중 명령 → 현재 블록 완료 → 중단. 남은 뼛가루 수량 보존.
- **상수**: 없음
- **의존**: 002

### 020. FarmingController — 밭 확장 중 중단
- **파일**: gather/FarmingController.java
- **작업**: 새 밭 만들기(괭이질) 중 명령 → 완료 블록/남은 블록 저장 → 중단.
- **상수**: 없음
- **의존**: 002

### 021. TradeController — 가격 비교 중 중단
- **파일**: gather/TradeController.java
- **작업**: 여러 주민 가격 비교 탐색 중 명령 → 현재까지 비교 결과 저장 → 중단.
- **상수**: 없음
- **의존**: 009

### 022. AnimalController — 동물 유인 중 중단
- **파일**: gather/AnimalController.java
- **작업**: 음식 들고 동물 유인(펜으로 이동) 중 명령 → 유인 중단 → 음식 인벤 유지.
- **상수**: 없음
- **의존**: 014

### 023. FarmingController — 명령 응답 후 농업 보고
- **파일**: gather/FarmingController.java
- **작업**: 명령으로 농업 중단 시 "수확 중이었는데 중단할게" 등 status code. ResponseTemplateLoader.get("farming_interrupted").
- **상수**: 없음
- **의존**: 002

### 024. TradeController — 명령 응답 후 거래 보고
- **파일**: gather/TradeController.java
- **작업**: 거래 중단 시 "거래 중이었는데 중단할게" status code. 거래 진행 상황 간략 보고.
- **상수**: 없음
- **의존**: 009

### 025. AnimalController — 명령 응답 후 동물 보고
- **파일**: gather/AnimalController.java
- **작업**: 동물 작업 중단 시 보고. "양털 깎다가 멈출게" 등 status code.
- **상수**: 없음
- **의존**: 014

### 026. UtilityController — 명령 감지 훅 추가
- **파일**: gather/UtilityController.java
- **작업**: tick() 시작부에 PlayerCommandDetector.hasPendingCommand() 체크. 요리/제련/인챈트/양조 등 중 즉시 중단.
- **상수**: 없음
- **의존**: PlayerCommandDetector (CODEX3)

### 027. UtilityController — 유틸리티 태스크 상태 저장
- **파일**: gather/UtilityController.java
- **작업**: SavedUtilityState record(UtilityTaskType type, BlockPos stationPos, ItemStack[] materials, int progress). 상태 저장.
- **상수**: 없음
- **의존**: 026

### 028. UtilityController — 유틸리티 태스크 재개
- **파일**: gather/UtilityController.java
- **작업**: savedUtilityState → 작업대/화로 위치로 이동 → 이어서 작업. 재료 상태 확인 후 재개.
- **상수**: 없음
- **의존**: 027

### 029. FarmingController — 사탕수수/대나무 수확 중 중단
- **파일**: gather/FarmingController.java
- **작업**: 사탕수수/대나무 등 특수 작물 수확 중 명령 → 현재 줄기 완료 → 중단.
- **상수**: 없음
- **의존**: 002

### 030. AnimalController — 낚시 중 중단
- **파일**: gather/AnimalController.java
- **작업**: 낚시 중 명령 → 낚싯줄 회수 → 중단. 물고기 잡는 중이면 완료 후 중단(2초 이내).
- **상수**: 없음
- **의존**: 014

---

## B. 이동 리얼리즘 (031-060)

### 031. FarmingController — 농장까지 실제 이동
- **파일**: gather/FarmingController.java
- **작업**: 농장 위치까지 PathfindingEngine.findPath() 사용. 텔레포트 없음. 걸어서 이동 후 작업 시작.
- **상수**: 없음
- **의존**: PathfindingEngine (CODEX3)

### 032. FarmingController — 농장 이동 시간 예측
- **파일**: gather/FarmingController.java
- **작업**: 농장까지 예상 이동 시간 계산. "농장까지 한 30초 걸릴 것 같아" 보고. 블록 수 기반.
- **상수**: `BLOCKS_PER_SECOND = 4.3`
- **의존**: 031

### 033. TradeController — 마을까지 실제 이동
- **파일**: gather/TradeController.java
- **작업**: 마을 위치까지 PathfindingEngine.findPath() 사용. 마을이 멀면 시간 걸림. 이동 중 상황 보고.
- **상수**: 없음
- **의존**: PathfindingEngine (CODEX3)

### 034. TradeController — 마을 내 주민 찾기 이동
- **파일**: gather/TradeController.java
- **작업**: 마을 도착 후 원하는 직업 주민 찾기. 시야 내 주민 스캔 → 없으면 마을 내 이동하며 탐색.
- **상수**: `VILLAGER_SEARCH_RANGE = 32.0`
- **의존**: 033

### 035. TradeController — 주민에게 걸어가기
- **파일**: gather/TradeController.java
- **작업**: 원하는 주민 찾으면 2블록 이내로 걸어가기. 도착 후 interact() 호출하여 거래 시작.
- **상수**: `TRADE_INTERACT_RANGE = 2.0`
- **의존**: 034

### 036. AnimalController — 목장까지 실제 이동
- **파일**: gather/AnimalController.java
- **작업**: 목장/동물 위치까지 PathfindingEngine.findPath() 사용. 텔레포트 없음.
- **상수**: 없음
- **의존**: PathfindingEngine (CODEX3)

### 037. AnimalController — 동물에게 걸어가기
- **파일**: gather/AnimalController.java
- **작업**: 대상 동물 2블록 이내로 이동. 동물이 움직이면 추적. 도착 후 interact() 호출.
- **상수**: `ANIMAL_INTERACT_RANGE = 2.0`
- **의존**: 036

### 038. FarmingController — 여러 밭 사이 이동
- **파일**: gather/FarmingController.java
- **작업**: 여러 농장 구역 있으면 구역 간 걸어서 이동. 가까운 구역부터. 이동 경로 최적화.
- **상수**: 없음
- **의존**: 031

### 039. TradeController — 여러 주민 사이 이동
- **파일**: gather/TradeController.java
- **작업**: 가격 비교 위해 여러 주민 방문 시 걸어서 이동. 주민 간 거리 기반 방문 순서 최적화.
- **상수**: 없음
- **의존**: 035

### 040. AnimalController — 여러 동물 사이 이동
- **파일**: gather/AnimalController.java
- **작업**: 여러 동물 작업(양 3마리 깎기 등) 시 동물 사이 걸어서 이동. 가까운 동물부터.
- **상수**: 없음
- **의존**: 037

### 041. FarmingController — 이동 중 장애물 처리
- **파일**: gather/FarmingController.java
- **작업**: 농장 이동 중 울타리/문/수로 등 장애물 → PathfindingEngine 장애물 대응 활용.
- **상수**: 없음
- **의존**: 031

### 042. TradeController — 마을 내 문 열기
- **파일**: gather/TradeController.java
- **작업**: 마을 건물 문 열고 진입. 주민 찾기. 문 닫고 나오기. 자연스러운 건물 출입.
- **상수**: 없음
- **의존**: 033

### 043. AnimalController — 울타리문 열고 닫기
- **파일**: gather/AnimalController.java
- **작업**: 목장 울타리문 열고 진입 → 작업 → 나올 때 반드시 닫기. 동물 탈출 방지.
- **상수**: 없음
- **의존**: 036

### 044. FarmingController — 물 근처 농장 접근
- **파일**: gather/FarmingController.java
- **작업**: 수로가 있는 농장에서 물에 빠지지 않도록 경로 보정. 물가 1블록 여유.
- **상수**: 없음
- **의존**: 031

### 045. TradeController — 이동 중 자원 소모
- **파일**: gather/TradeController.java
- **작업**: 먼 마을 이동 시 배고픔 소모 예측. 음식 충분한지 확인. 부족하면 이동 전 보고.
- **상수**: 없음
- **의존**: 033

### 046. AnimalController — 동물 추적 이동
- **파일**: gather/AnimalController.java
- **작업**: 야생 동물(길들이지 않은) 추적 시 동물 이동에 맞춰 경로 갱신. 동물 속도에 맞추기.
- **상수**: 없음
- **의존**: 037

### 047. FarmingController — 귀환 이동
- **파일**: gather/FarmingController.java
- **작업**: 농업 완료 후 집/플레이어에게 귀환. PathfindingEngine 사용. 수확물 인벤 보고.
- **상수**: 없음
- **의존**: 031

### 048. TradeController — 귀환 이동
- **파일**: gather/TradeController.java
- **작업**: 거래 완료 후 귀환. 거래 결과 보고. 획득 아이템 목록 알림.
- **상수**: 없음
- **의존**: 033

### 049. AnimalController — 귀환 이동
- **파일**: gather/AnimalController.java
- **작업**: 동물 작업 완료 후 귀환. 양털/우유/고기 등 획득물 보고.
- **상수**: 없음
- **의존**: 036

### 050. UtilityController — 작업대/화로까지 이동
- **파일**: gather/UtilityController.java
- **작업**: 작업대/화로/인챈트 테이블 등까지 걸어서 이동. 텔레포트 없음. 도착 후 interact().
- **상수**: 없음
- **의존**: PathfindingEngine (CODEX3)

### 051. FarmingController — 이동 중 경로 보고
- **파일**: gather/FarmingController.java
- **작업**: 장거리 이동 시 진행 보고. "농장으로 가는 중... 거의 다 왔어" 등. 30초 간격.
- **상수**: `TRAVEL_REPORT_INTERVAL = 600`
- **의존**: 031

### 052. TradeController — 이동 중 위험 감지
- **파일**: gather/TradeController.java
- **작업**: 마을 이동 중 적대 몹 → 전투 or 회피. 이동 재개 판단.
- **상수**: 없음
- **의존**: 033

### 053. AnimalController — 동물 유인 이동 속도
- **파일**: gather/AnimalController.java
- **작업**: 음식 들고 동물 유인 시 동물 속도에 맞춰 느리게 이동. 너무 빠르면 동물 놓침.
- **상수**: `LURE_SPEED_MULT = 0.6`
- **의존**: 037

### 054. FarmingController — 이동 실패 시 보고
- **파일**: gather/FarmingController.java
- **작업**: 농장까지 경로 없음 → "농장에 갈 수 없어" 보고. 이유(장애물/너무 멀음) 포함.
- **상수**: 없음
- **의존**: 031

### 055. TradeController — 마을 위치 모름 처리
- **파일**: gather/TradeController.java
- **작업**: 마을 위치 기억에 없으면 "마을 위치를 몰라" 보고. 탐색 제안. MemorySystem POI 확인.
- **상수**: 없음
- **의존**: MemorySystem (CODEX2)

### 056. AnimalController — 동물 없음 처리
- **파일**: gather/AnimalController.java
- **작업**: 시야 내 대상 동물 없으면 "주변에 양이 없어" 등 보고. 탐색 범위 확장 제안.
- **상수**: 없음
- **의존**: 036

### 057. UtilityController — 장비 위치 기억
- **파일**: gather/UtilityController.java
- **작업**: 화로/작업대/인챈트테이블 위치 MemorySystem에 POI 저장. 다음에 빠르게 이동.
- **상수**: 없음
- **의존**: MemorySystem (CODEX2)

### 058. FarmingController — 밭 경계 따라 이동
- **파일**: gather/FarmingController.java
- **작업**: 밭 작업 시 행(row) 단위로 이동. 끝 도달 → 다음 행으로 이동. 체계적 이동 패턴.
- **상수**: 없음
- **의존**: 031

### 059. TradeController — 거래 후 상자에 정리 이동
- **파일**: gather/TradeController.java
- **작업**: 거래 완료 후 집 상자에 아이템 정리하러 이동. 상자까지 걸어서.
- **상수**: 없음
- **의존**: 048

### 060. AnimalController — 도축 후 아이템 수집 이동
- **파일**: gather/AnimalController.java
- **작업**: 동물 도축 후 드롭 아이템(고기/가죽) 위치로 이동하여 수집. 시야 내 아이템만.
- **상수**: 없음
- **의존**: 049

---

## C. 시야 기반 자원 탐색 (061-090)

### 061. FarmingController — 작물 시야 내 스캔
- **파일**: gather/FarmingController.java
- **작업**: 수확 가능 작물 스캔 시 시야 내만. 벽 뒤/언덕 뒤 작물 모름. canSeeBlock() 필터.
- **상수**: 없음
- **의존**: CompanionPerceptionSystem (CODEX3)

### 062. FarmingController — 농장 전체 파악 불가
- **파일**: gather/FarmingController.java
- **작업**: 농장 도착 시 한눈에 전체 밭 파악 불가. 이동하면서 밭 발견. 큰 농장은 돌아다녀야.
- **상수**: 없음
- **의존**: 061

### 063. AnimalController — 동물 시야 내 스캔
- **파일**: gather/AnimalController.java
- **작업**: 동물 감지 시 시야 내만. 우리 안 동물은 울타리 너머 보이면 감지. 건물 안 동물 모름.
- **상수**: 없음
- **의존**: CompanionPerceptionSystem (CODEX3)

### 064. AnimalController — 동물 수 시야 기반 추정
- **파일**: gather/AnimalController.java
- **작업**: 시야 내 동물 수만 파악. "양이 3마리 보여" (실제 5마리지만 뒤에 2마리 숨음). 부정확 보고.
- **상수**: 없음
- **의존**: 063

### 065. TradeController — 주민 시야 내 스캔
- **파일**: gather/TradeController.java
- **작업**: 주민 감지 시야 내만. 건물 안 주민은 문 열고 들어가야 발견. 거리 기반 직업 확인.
- **상수**: 없음
- **의존**: CompanionPerceptionSystem (CODEX3)

### 066. TradeController — 주민 직업 시각적 확인
- **파일**: gather/TradeController.java
- **작업**: 주민 직업은 시야 내에서 의상으로 확인. canSee(villager) true일 때만 직업 판별.
- **상수**: 없음
- **의존**: 065

### 067. FarmingController — 표면 자원만 인지
- **파일**: gather/FarmingController.java
- **작업**: 땅 속 뿌리 작물(감자/당근)은 지상부 식물만 인지. 지하 상태 모름. 수확해봐야 알음.
- **상수**: 없음
- **의존**: 061

### 068. AnimalController — 동물 상태 시각적 확인
- **파일**: gather/AnimalController.java
- **작업**: 동물 건강 상태는 시야 내에서만. canSee() 기반. 양 털 유무 시각 확인. 소 아기/성체 구분.
- **상수**: 없음
- **의존**: 063

### 069. FarmingController — 작물 성장 단계 확인
- **파일**: gather/FarmingController.java
- **작업**: 시야 내 작물 성장 단계 확인. 완전 성장 작물만 수확 대상. 미성숙 작물 패스.
- **상수**: 없음
- **의존**: 061

### 070. UtilityController — 상자 내용 시야 제한
- **파일**: gather/UtilityController.java
- **작업**: 상자 내용물은 열어봐야 알음. 벽 뒤 상자 존재도 모름. 열린 상자만 내용 확인.
- **상수**: 없음
- **의존**: CompanionPerceptionSystem (CODEX3)

### 071. FarmingController — 수원지 시야 확인
- **파일**: gather/FarmingController.java
- **작업**: 관개용 수원지(물 블록) 시야 내에서만 확인. 지하 수원 모름.
- **상수**: 없음
- **의존**: 061

### 072. AnimalController — 야생 동물 시야 탐색
- **파일**: gather/AnimalController.java
- **작업**: 야생 동물(목장 밖) 탐색 시 시야 내만. 이동하면서 탐색 범위 확장. 360도 둘러보기.
- **상수**: 없음
- **의존**: 063

### 073. TradeController — 마을 규모 파악
- **파일**: gather/TradeController.java
- **작업**: 마을 규모는 시야로 점진적 파악. 전체 주민 수 즉시 모름. 이동하면서 카운트.
- **상수**: 없음
- **의존**: 065

### 074. FarmingController — 비 확인 (농업 관련)
- **파일**: gather/FarmingController.java
- **작업**: 비 오는지 시야로 확인(하늘 보기). 비 오면 관개 불필요 보고. 날씨 인지.
- **상수**: 없음
- **의존**: 없음

### 075. AnimalController — 몹 vs 동물 구분
- **파일**: gather/AnimalController.java
- **작업**: 시야 내 엔티티 중 동물과 적대 몹 구분. 동물만 작업 대상. 적대 몹은 경계.
- **상수**: 없음
- **의존**: 063

### 076. FarmingController — 잡초/꽃 감지
- **파일**: gather/FarmingController.java
- **작업**: 밭 위 잡초(키 큰 풀) 감지 → 제거. 시야 내만. 작물과 잡초 구분.
- **상수**: 없음
- **의존**: 061

### 077. UtilityController — 화로 불 상태 시각 확인
- **파일**: gather/UtilityController.java
- **작업**: 화로가 활성(불 있음) 상태 시야로 확인. 연기/빛으로 판단. canSeeBlock() 기반.
- **상수**: 없음
- **의존**: CompanionPerceptionSystem (CODEX3)

### 078. AnimalController — 벌집 시야 감지
- **파일**: gather/AnimalController.java
- **작업**: 벌집/벌통 시야 내 감지. 꿀 수확 가능 여부 시각 확인 (꿀 레벨). 벌 근처 경계.
- **상수**: 없음
- **의존**: 063

### 079. FarmingController — 호박/수박 시야 수확
- **파일**: gather/FarmingController.java
- **작업**: 호박/수박은 줄기 옆에 생성. 시야 내에서 생성된 호박/수박 감지 후 수확.
- **상수**: 없음
- **의존**: 061

### 080. TradeController — 작업대/블록 감지
- **파일**: gather/TradeController.java
- **작업**: 주민 직업 블록(제도대/화살 과녁 등) 시야 내 감지. 직업 블록 근처 주민 = 해당 직업.
- **상수**: 없음
- **의존**: 065

### 081. FarmingController — 수확물 드롭 시야 내 수집
- **파일**: gather/FarmingController.java
- **작업**: 작물 파괴 후 드롭 아이템 시야 내에서만 인지. 멀리 튄 아이템은 이동해서 수집.
- **상수**: 없음
- **의존**: 061

### 082. AnimalController — 알 줍기 시야 기반
- **파일**: gather/AnimalController.java
- **작업**: 닭이 낳은 알은 시야 내에서만 감지. 풀 속/벽 뒤 알 모름.
- **상수**: 없음
- **의존**: 063

### 083. UtilityController — 모루 감지 시야 기반
- **파일**: gather/UtilityController.java
- **작업**: 모루/그라인드스톤 등 유틸리티 블록 시야 내 감지. 수리/인챈트 제거 가능 장비 탐색.
- **상수**: 없음
- **의존**: CompanionPerceptionSystem (CODEX3)

### 084. FarmingController — 컴포스터 감지
- **파일**: gather/FarmingController.java
- **작업**: 컴포스터 시야 내 감지. 여분 씨앗/잡초 넣기 위해. 뼛가루 수확 가능 여부 확인.
- **상수**: 없음
- **의존**: 061

### 085. AnimalController — 리드(끈) 연결 시각 확인
- **파일**: gather/AnimalController.java
- **작업**: 동물에 리드 연결 상태 시야로 확인. 리드 끊긴 동물 감지 → 재연결 제안.
- **상수**: 없음
- **의존**: 063

### 086. TradeController — 방랑 상인 시야 감지
- **파일**: gather/TradeController.java
- **작업**: 방랑 상인 시야 내 감지. 라마 동반 여부 확인. 거래 가능 보고.
- **상수**: 없음
- **의존**: 065

### 087. FarmingController — 나무 농장 시야 수확
- **파일**: gather/FarmingController.java
- **작업**: 나무 농장(묘목→나무) 시야 내 성장 완료 나무 감지. 벌목 대상 식별.
- **상수**: 없음
- **의존**: 061

### 088. UtilityController — 침대 위치 시야 확인
- **파일**: gather/UtilityController.java
- **작업**: 침대 블록 시야 내 감지. 밤에 수면 위치 파악. 건물 안 침대는 진입 후 확인.
- **상수**: 없음
- **의존**: CompanionPerceptionSystem (CODEX3)

### 089. AnimalController — 둥지(거북이) 시야 감지
- **파일**: gather/AnimalController.java
- **작업**: 거북이 알/둥지 시야 내 감지. 보호 행동 트리거. 몹이 밟지 않도록 경계.
- **상수**: 없음
- **의존**: 063

### 090. FarmingController — 자원 탐색 보고
- **파일**: gather/FarmingController.java
- **작업**: 시야 기반 자원 스캔 결과 보고. "밀 12개 보이고, 감자 8개 보여" 등. 시야 내 기준 명시.
- **상수**: 없음
- **의존**: 061

---

## D. 위험 구간 이동 (091-120)

### 091. UtilityController — 네더 이동 안전
- **파일**: gather/UtilityController.java
- **작업**: 네더에서 이동 시 용암 호수 2블록 여유 회피. 가스트 화염구 경계. 안전 경로 우선.
- **상수**: `NETHER_LAVA_MARGIN = 2`
- **의존**: PathfindingEngine (CODEX3)

### 092. UtilityController — 네더 용암 낙하 방지
- **파일**: gather/UtilityController.java
- **작업**: 네더 이동 중 발밑 용암 확인. 네더랙 다리 위에서만 이동. 불안정한 지형 회피.
- **상수**: 없음
- **의존**: 091

### 093. UtilityController — 네더 가스트 회피
- **파일**: gather/UtilityController.java
- **작업**: 가스트 시야/소리 감지 → 벽 뒤로 숨기. 개방 지형 이동 최소화. 터널 경로 우선.
- **상수**: 없음
- **의존**: 091

### 094. UtilityController — 네더 요새 진입
- **파일**: gather/UtilityController.java
- **작업**: 네더 요새 진입 시 블레이즈/위더스켈레톤 경계. 전투 준비 상태 유지. 경로 기억.
- **상수**: 없음
- **의존**: 091

### 095. UtilityController — 엔드 이동 안전
- **파일**: gather/UtilityController.java
- **작업**: 엔드에서 보이드 근처 이동 금지. 엔드스톤 가장자리 2블록 여유. 엔더맨 시선 회피.
- **상수**: `END_VOID_MARGIN = 2`
- **의존**: PathfindingEngine (CODEX3)

### 096. UtilityController — 엔드 시티 이동
- **파일**: gather/UtilityController.java
- **작업**: 엔드 시티 내 이동. 셜커 경계. 좁은 통로 웅크리기. 셜커 탄환 회피.
- **상수**: 없음
- **의존**: 095

### 097. UtilityController — 동굴 이동 안전
- **파일**: gather/UtilityController.java
- **작업**: 동굴 이동 시 횃불 설치 + 어두운 곳 몹 경계. 좁은 길 웅크리기. 낙하 주의.
- **상수**: `CAVE_TORCH_INTERVAL = 8`
- **의존**: PathfindingEngine (CODEX3)

### 098. UtilityController — 동굴 횃불 부족 처리
- **파일**: gather/UtilityController.java
- **작업**: 횃불 소진 시 어두운 곳 진입 꺼림. "횃불이 없어서 더 못 가겠어" 보고. 귀환 제안.
- **상수**: 없음
- **의존**: 097

### 099. UtilityController — 광산 깊은 곳 위험
- **파일**: gather/UtilityController.java
- **작업**: y=-30 이하 딥다크 바이옴 경계. 스컬크 센서 회피. 웅크리기 이동. 소리 최소화.
- **상수**: `DEEP_DARK_Y = -30`
- **의존**: 097

### 100. UtilityController — 폐광 이동
- **파일**: gather/UtilityController.java
- **작업**: 폐광 내 거미줄 제거하며 이동. 동굴 거미 경계. 레일/마인카트 활용 가능.
- **상수**: 없음
- **의존**: 097

### 101. FarmingController — 야간 농업 위험
- **파일**: gather/FarmingController.java
- **작업**: 밤에 야외 농업 시 몹 스폰 경계. 조명 없는 밭에서 작업 시 주기적 주변 확인.
- **상수**: 없음
- **의존**: 031

### 102. TradeController — 야간 마을 이동 위험
- **파일**: gather/TradeController.java
- **작업**: 밤에 마을 이동 시 좀비/스켈레톤 경계. 밝은 길 우선. 습격 이벤트 감지.
- **상수**: 없음
- **의존**: 033

### 103. AnimalController — 야간 목장 위험
- **파일**: gather/AnimalController.java
- **작업**: 밤에 목장 이동 시 늑대/좀비 경계. 동물 보호 행동.
- **상수**: 없음
- **의존**: 036

### 104. UtilityController — 사막 이동 주의
- **파일**: gather/UtilityController.java
- **작업**: 사막 이동 시 선인장 회피. 허스크(사막 좀비) 경계. 사원 함정 주의.
- **상수**: 없음
- **의존**: PathfindingEngine (CODEX3)

### 105. UtilityController — 정글 이동 주의
- **파일**: gather/UtilityController.java
- **작업**: 정글 이동 시 밀림 통과 느림. 오셀롯 감지. 사원 함정 주의.
- **상수**: 없음
- **의존**: PathfindingEngine (CODEX3)

### 106. UtilityController — 늪 이동 주의
- **파일**: gather/UtilityController.java
- **작업**: 늪 이동 시 슬라임 경계. 얕은 물 많음. 마녀 오두막 주의.
- **상수**: 없음
- **의존**: PathfindingEngine (CODEX3)

### 107. UtilityController — 바다 이동 주의
- **파일**: gather/UtilityController.java
- **작업**: 해양 이동 시 익사 좀비 경계. 보트 필수. 가디언 감지. 해양 사원 주의.
- **상수**: 없음
- **의존**: PathfindingEngine (CODEX3)

### 108. UtilityController — 산악 이동 주의
- **파일**: gather/UtilityController.java
- **작업**: 산악 이동 시 낙하 주의. 경사면 미끄러짐. 염소 돌진 경계. 파우더 스노우.
- **상수**: 없음
- **의존**: PathfindingEngine (CODEX3)

### 109. UtilityController — 위험 감지 시 이동 중단 판단
- **파일**: gather/UtilityController.java
- **작업**: 이동 중 위험 레벨 HIGH → 중단 + 안전 장소 이동. MEDIUM → 경계 유지 이동. LOW → 정상 이동.
- **상수**: 없음
- **의존**: 091-108

### 110. UtilityController — 위험 구간 횃불 소지 확인
- **파일**: gather/UtilityController.java
- **작업**: 위험 구간 진입 전 횃불 수 확인. 10개 미만이면 "횃불이 부족해" 경고. 준비 제안.
- **상수**: `MIN_TORCHES_FOR_DANGER = 10`
- **의존**: 097

### 111. UtilityController — 위험 구간 음식 확인
- **파일**: gather/UtilityController.java
- **작업**: 위험 구간 진입 전 음식 수 확인. 10개 미만이면 "음식이 부족해" 경고.
- **상수**: `MIN_FOOD_FOR_DANGER = 10`
- **의존**: 없음

### 112. UtilityController — 위험 구간 무기 확인
- **파일**: gather/UtilityController.java
- **작업**: 위험 구간 진입 전 무기/방어구 확인. 없으면 "무기가 없어서 위험해" 경고.
- **상수**: 없음
- **의존**: 없음

### 113. UtilityController — 포탈 진입 전 준비 확인
- **파일**: gather/UtilityController.java
- **작업**: 네더/엔드 포탈 진입 전 장비/음식/횃불 종합 확인. 부족하면 준비 필요 보고.
- **상수**: 없음
- **의존**: 110, 111, 112

### 114. UtilityController — 안전 지점 기억
- **파일**: gather/UtilityController.java
- **작업**: 이동 중 안전 지점(밝은 곳, 몹 없는 곳, 벽으로 막힌 곳) 발견 시 기억. 위험 시 복귀 지점.
- **상수**: 없음
- **의존**: MemorySystem (CODEX2)

### 115. UtilityController — 위험 구간 이동 속도 조절
- **파일**: gather/UtilityController.java
- **작업**: 위험 구간에서 이동 속도 70%. 주변 확인 빈도 증가. 조심스러운 이동.
- **상수**: `DANGER_SPEED_MULT = 0.7`
- **의존**: 109

### 116. UtilityController — 동료 사망 시 위험 경로 기억
- **파일**: gather/UtilityController.java
- **작업**: 사망 위치 MemorySystem에 위험 POI 등록. 부활 후 해당 구역 회피. 비용 +100.
- **상수**: `DEATH_AREA_COST = 100.0`
- **의존**: MemorySystem (CODEX2)

### 117. UtilityController — 이동 중 체력 모니터링
- **파일**: gather/UtilityController.java
- **작업**: 이동 중 체력 실시간 모니터링. 50% → 주의, 25% → 음식 섭취, 10% → 즉시 안전 지점 복귀.
- **상수**: `HP_CAUTION = 0.5`, `HP_EAT = 0.25`, `HP_FLEE = 0.1`
- **의존**: 114

### 118. UtilityController — 이동 중 산소 모니터링
- **파일**: gather/UtilityController.java
- **작업**: 수중 이동 시 산소 버블 모니터링. 50% → 수면 복귀 시작. 25% → 즉시 수면 상승.
- **상수**: `OXYGEN_WARNING = 0.5`, `OXYGEN_CRITICAL = 0.25`
- **의존**: 없음

### 119. UtilityController — 위험 구간 보고
- **파일**: gather/UtilityController.java
- **작업**: 위험 구간 진입/통과/탈출 시 보고. "네더 진입", "용암 구간 통과 중", "안전 구역 도착" 등.
- **상수**: 없음
- **의존**: 109

### 120. UtilityController — 위험 이동 통계
- **파일**: gather/UtilityController.java
- **작업**: 위험 구간 이동 횟수, 대미지 받은 횟수, 회피 성공 횟수 통계. getDangerTravelStats() 반환.
- **상수**: 없음
- **의존**: 091-119

---

## E. 유틸리티 리얼리즘 (121-160)

### 121. UtilityController — 상자 정리 실제 이동
- **파일**: gather/UtilityController.java
- **작업**: 상자 정리 명령 → 상자까지 걸어가기 → 상자 열기(interact) → 아이템 정리 → 닫기.
- **상수**: 없음
- **의존**: 050

### 122. UtilityController — 화로 재료 넣기 실제 이동
- **파일**: gather/UtilityController.java
- **작업**: 화로에 재료 넣기 → 화로까지 걸어가기 → 열기 → 광석+연료 넣기 → 닫기. 실제 행동.
- **상수**: 없음
- **의존**: 050

### 123. UtilityController — 화로에서 결과물 꺼내기
- **파일**: gather/UtilityController.java
- **작업**: 제련 완료 알림 → 화로까지 걸어가기 → 열기 → 결과물 꺼내기 → 인벤 저장.
- **상수**: 없음
- **의존**: 122

### 124. UtilityController — 침대 수면 실제 이동
- **파일**: gather/UtilityController.java
- **작업**: 밤 → 침대까지 걸어가기 → 침대 interact() → 수면. 침대 없으면 "침대가 없어" 보고.
- **상수**: 없음
- **의존**: 050, 088

### 125. UtilityController — 제작대 사용 실제 이동
- **파일**: gather/UtilityController.java
- **작업**: 아이템 제작 → 제작대까지 걸어가기 → interact() → 레시피 실행 → 결과물 인벤.
- **상수**: 없음
- **의존**: 050

### 126. UtilityController — 인챈트 테이블 사용
- **파일**: gather/UtilityController.java
- **작업**: 인챈트 → 인챈트 테이블까지 걸어가기 → interact() → 인챈트 실행. 라피스 라줄리 확인.
- **상수**: 없음
- **의존**: 050

### 127. UtilityController — 모루 사용
- **파일**: gather/UtilityController.java
- **작업**: 수리/이름 변경 → 모루까지 걸어가기 → interact() → 작업 실행. 경험치/재료 확인.
- **상수**: 없음
- **의존**: 050

### 128. UtilityController — 양조대 사용
- **파일**: gather/UtilityController.java
- **작업**: 포션 양조 → 양조대까지 걸어가기 → 재료 넣기 → 블레이즈 가루 연료 → 양조 시작.
- **상수**: 없음
- **의존**: 050

### 129. UtilityController — 훈연기 사용
- **파일**: gather/UtilityController.java
- **작업**: 음식 조리 → 훈연기까지 걸어가기 → 재료+연료 넣기 → 조리 완료 대기 → 꺼내기.
- **상수**: 없음
- **의존**: 122

### 130. UtilityController — 용광로 사용
- **파일**: gather/UtilityController.java
- **작업**: 광석 제련 → 용광로까지 걸어가기 → 재료+연료 넣기 → 제련 대기 → 꺼내기.
- **상수**: 없음
- **의존**: 122

### 131. UtilityController — 대장간 테이블 사용
- **파일**: gather/UtilityController.java
- **작업**: 네더라이트 업그레이드 → 대장간 테이블까지 이동 → interact() → 업그레이드 실행.
- **상수**: 없음
- **의존**: 050

### 132. UtilityController — 그라인드스톤 사용
- **파일**: gather/UtilityController.java
- **작업**: 인챈트 제거 → 그라인드스톤까지 이동 → interact() → 인챈트 제거 + 경험치 획득.
- **상수**: 없음
- **의존**: 050

### 133. UtilityController — 지도 작성대 사용
- **파일**: gather/UtilityController.java
- **작업**: 지도 확장/복제 → 지도 작성대까지 이동 → interact() → 작업 실행.
- **상수**: 없음
- **의존**: 050

### 134. UtilityController — 베틀 사용
- **파일**: gather/UtilityController.java
- **작업**: 배너 제작 → 베틀까지 이동 → interact() → 패턴 적용.
- **상수**: 없음
- **의존**: 050

### 135. UtilityController — 돌 절단기 사용
- **파일**: gather/UtilityController.java
- **작업**: 돌 가공 → 돌 절단기까지 이동 → interact() → 블록 변환.
- **상수**: 없음
- **의존**: 050

### 136. UtilityController — 물양동이 사용 실제 동작
- **파일**: gather/UtilityController.java
- **작업**: 물양동이 사용 → 목표 블록까지 이동 → 물 설치(world.setBlockState). 실제 MC API 호출.
- **상수**: 없음
- **의존**: 050

### 137. UtilityController — 양털 깎기 실제 동작
- **파일**: gather/UtilityController.java
- **작업**: 가위 장착 → 양에게 걸어가기 → interact() → 양털 드롭 → 수집. 실제 MC API.
- **상수**: 없음
- **의존**: 050

### 138. UtilityController — 우유 짜기 실제 동작
- **파일**: gather/UtilityController.java
- **작업**: 양동이 장착 → 소에게 걸어가기 → interact() → 우유 양동이 인벤. 실제 MC API.
- **상수**: 없음
- **의존**: 050

### 139. UtilityController — 수면 실제 동작
- **파일**: gather/UtilityController.java
- **작업**: 침대 블록 위치 이동 → interact() → 수면 상태 진입. 낮이면 "아직 밤이 아니야" 보고.
- **상수**: 없음
- **의존**: 124

### 140. UtilityController — 거래 실제 동작
- **파일**: gather/UtilityController.java
- **작업**: 주민 interact() → 거래 화면 → TradeOffer.use() 호출. 실제 아이템 교환. MC API 연동.
- **상수**: 없음
- **의존**: 035

### 141. UtilityController — 낚시 실제 동작
- **파일**: gather/UtilityController.java
- **작업**: 낚싯대 장착 → 물가 이동 → 사용(캐스트) → 찌 대기 → 물고기 걸림 감지 → 회수.
- **상수**: `FISHING_TIMEOUT_TICKS = 600`
- **의존**: 050

### 142. UtilityController — 횃불 설치 실제 동작
- **파일**: gather/UtilityController.java
- **작업**: 횃불 인벤 확인 → 설치 위치 이동 → world.setBlockState(pos, Blocks.TORCH). 벽 횃불 판별.
- **상수**: 없음
- **의존**: 050

### 143. UtilityController — 유틸리티 작업 큐
- **파일**: gather/UtilityController.java
- **작업**: 여러 유틸리티 작업 큐 관리. 화로 넣기 → 제작 → 상자 정리 순서. 이동 최소화 순서 정렬.
- **상수**: 없음
- **의존**: 121-142

### 144. UtilityController — 작업대 부족 시 제작
- **파일**: gather/UtilityController.java
- **작업**: 근처 작업대 없으면 인벤에 나무 판자 있으면 작업대 제작 + 설치 후 사용.
- **상수**: 없음
- **의존**: 125

### 145. UtilityController — 화로 부족 시 제작
- **파일**: gather/UtilityController.java
- **작업**: 근처 화로 없으면 인벤에 조약돌 8개 있으면 화로 제작 + 설치 후 사용.
- **상수**: 없음
- **의존**: 122

### 146. UtilityController — 연료 부족 시 처리
- **파일**: gather/UtilityController.java
- **작업**: 화로 연료 부족 → 인벤에서 석탄/나무 확인. 없으면 "연료가 없어" 보고.
- **상수**: 없음
- **의존**: 122

### 147. UtilityController — 제련 대기 행동
- **파일**: gather/UtilityController.java
- **작업**: 제련 대기 중 근처에서 다른 작업 수행 or 대기. 제련 완료 시 알림 + 회수.
- **상수**: 없음
- **의존**: 122

### 148. UtilityController — 양조 대기 행동
- **파일**: gather/UtilityController.java
- **작업**: 양조 대기 중 근처 대기 or 다른 작업. 양조 완료 시 회수.
- **상수**: 없음
- **의존**: 128

### 149. UtilityController — 상자 정리 기준
- **파일**: gather/UtilityController.java
- **작업**: 상자 정리 시 카테고리별 분류. 도구/무기/방어구/음식/광석/블록/기타. 상자별 라벨 기억.
- **상수**: 없음
- **의존**: 121

### 150. UtilityController — 여러 상자 순회 정리
- **파일**: gather/UtilityController.java
- **작업**: 여러 상자 있으면 걸어다니며 순회 정리. 상자 간 이동. 가까운 상자부터.
- **상수**: 없음
- **의존**: 149

### 151. UtilityController — 상자 내용물 기억
- **파일**: gather/UtilityController.java
- **작업**: 열어본 상자 내용물 MemorySystem에 기억. "저 상자에 다이아 있어" 기억. 다음에 활용.
- **상수**: 없음
- **의존**: MemorySystem (CODEX2)

### 152. UtilityController — 도구 수리 판단
- **파일**: gather/UtilityController.java
- **작업**: 도구 내구도 20% 이하 → 수리 가능하면 모루로 이동 수리. 재료 확인 후 판단.
- **상수**: `REPAIR_DURABILITY_THRESHOLD = 0.2`
- **의존**: 127

### 153. UtilityController — 인챈트 판단
- **파일**: gather/UtilityController.java
- **작업**: 인챈트 안 된 도구 + 경험치 충분 + 라피스 있으면 인챈트 제안. 자율 모드에서 자동 인챈트.
- **상수**: 없음
- **의존**: 126

### 154. UtilityController — 음식 조리 판단
- **파일**: gather/UtilityController.java
- **작업**: 날음식(생 쇠고기 등) 인벤에 있으면 화로/훈연기로 조리 제안. 조리된 음식이 더 효율적.
- **상수**: 없음
- **의존**: 129

### 155. UtilityController — 포션 양조 판단
- **파일**: gather/UtilityController.java
- **작업**: 위험 구간 진입 전 유용한 포션 양조 제안. 화염 저항(네더), 수중 호흡(해양) 등.
- **상수**: 없음
- **의존**: 128

### 156. UtilityController — 블록 변환 효율 판단
- **파일**: gather/UtilityController.java
- **작업**: 돌 → 벽돌, 목재 → 판자 등 변환 필요 시 돌 절단기/작업대 활용. 건축 재료 준비.
- **상수**: 없음
- **의존**: 135

### 157. UtilityController — 유틸리티 작업 보고
- **파일**: gather/UtilityController.java
- **작업**: 유틸리티 작업 시작/완료 보고. "화로에 철 넣었어", "포션 완성!" 등. status code.
- **상수**: 없음
- **의존**: 143

### 158. UtilityController — 레시피 지식
- **파일**: gather/UtilityController.java
- **작업**: 알려진 레시피 목록 관리. 제작 가능 아이템 판단. 미지 레시피는 시도 안 함.
- **상수**: 없음
- **의존**: 125

### 159. UtilityController — 배치 제작
- **파일**: gather/UtilityController.java
- **작업**: 같은 아이템 여러 개 제작 시 배치 처리. 한번에 여러 개. 제작대 왕복 최소화.
- **상수**: 없음
- **의존**: 125

### 160. UtilityController — 유틸리티 통계
- **파일**: gather/UtilityController.java
- **작업**: 제련 횟수, 제작 횟수, 인챈트 횟수, 양조 횟수 통계. getUtilityStats() 반환.
- **상수**: 없음
- **의존**: 143

---

## F. 생존 경로 (161-200)

### 161. UtilityController — 위험 감지 → 안전 장소 이동
- **파일**: gather/UtilityController.java
- **작업**: 체력 20% 이하 + 적 근처 → 안전 장소(집/밝은 곳)로 이동 경로 계산. 텔레포트 아닌 실제 이동.
- **상수**: `CRITICAL_HP = 0.2`
- **의존**: PathfindingEngine (CODEX3)

### 162. UtilityController — 후퇴 경로 계산
- **파일**: gather/UtilityController.java
- **작업**: 전투 중 체력 낮으면 후퇴 경로 즉시 계산. 적 반대 방향 + 안전 지형. 절벽/용암 방향 후퇴 금지.
- **상수**: 없음
- **의존**: 161

### 163. UtilityController — 후퇴 중 음식 섭취
- **파일**: gather/UtilityController.java
- **작업**: 후퇴 이동 중 음식 자동 섭취. 달리면서 먹기. 체력 회복 + 도주 동시.
- **상수**: 없음
- **의존**: 162

### 164. UtilityController — 밤 → 집 귀환 경로
- **파일**: gather/UtilityController.java
- **작업**: 해질녘(게임 시간 12000) → 집 위치 POI 확인 → 귀환 경로 계산 → 실제 이동. 시간 내 도착 판단.
- **상수**: `DUSK_TIME = 12000`
- **의존**: PathfindingEngine (CODEX3), MemorySystem (CODEX2)

### 165. UtilityController — 귀환 시간 부족 시 대피
- **파일**: gather/UtilityController.java
- **작업**: 집까지 시간 부족(밤 전 못 도착) → 현장 대피소 구축. 3x3x3 조약돌 방 + 횃불.
- **상수**: `SHELTER_SIZE = 3`
- **의존**: 164

### 166. UtilityController — 대피소 내 수면
- **파일**: gather/UtilityController.java
- **작업**: 대피소에 침대 있으면 수면. 없으면 밤새 대기. 아침에 대피소 해체 + 이동 재개.
- **상수**: 없음
- **의존**: 165

### 167. UtilityController — 물에 빠졌을 때 탈출
- **파일**: gather/UtilityController.java
- **작업**: 의도치 않게 물에 빠졌을 때 가장 가까운 육지로 수영. 수면 유지. 익사 방지.
- **상수**: 없음
- **의존**: 없음

### 168. UtilityController — 용암 근처 탈출
- **파일**: gather/UtilityController.java
- **작업**: 용암에 닿으면 즉시 반대 방향 도주. 물 양동이 있으면 용암 위에 물 설치. 화염 저항 포션 사용.
- **상수**: 없음
- **의존**: 없음

### 169. UtilityController — 낙하 중 대응
- **파일**: gather/UtilityController.java
- **작업**: 높은 곳에서 떨어질 때 물 양동이 사용(MLG). 인벤에 물 양동이 있을 때만. 착지 직전 설치.
- **상수**: 없음
- **의존**: 없음

### 170. UtilityController — 불 꺼짐 대응
- **파일**: gather/UtilityController.java
- **작업**: 화염 상태 → 물 찾아서 들어가기. 물 없으면 구르기(실제 MC에서는 웅크리기). 화염 저항 포션 사용.
- **상수**: 없음
- **의존**: 없음

### 171. UtilityController — 독 상태 대응
- **파일**: gather/UtilityController.java
- **작업**: 독 상태이상 → 우유 인벤에 있으면 음용. 없으면 체력 모니터링 강화. 음식 섭취 빈도 증가.
- **상수**: 없음
- **의존**: 없음

### 172. UtilityController — 허기 0 대응
- **파일**: gather/UtilityController.java
- **작업**: 허기 0 → 이동 불가(달리기/점프 불가). 걷기만. 음식 자원 탐색 시작. "배고파서 움직이기 힘들어" 보고.
- **상수**: 없음
- **의존**: 없음

### 173. UtilityController — 체력 위기 시 플레이어 호출
- **파일**: gather/UtilityController.java
- **작업**: 체력 15% 이하 + 음식 없음 → 플레이어에게 긴급 호출. "도와줘! 죽을 것 같아!" status code.
- **상수**: `EMERGENCY_HP = 0.15`
- **의존**: 없음

### 174. UtilityController — 안전한 후퇴 방향 판단
- **파일**: gather/UtilityController.java
- **작업**: 적 위치 기반 후퇴 방향 계산. 적 반대 방향 + 밝은 곳 + 평탄 지형 복합 판단. 최적 후퇴 벡터.
- **상수**: 없음
- **의존**: 162

### 175. UtilityController — 다중 위협 탈출 경로
- **파일**: gather/UtilityController.java
- **작업**: 여러 방향에서 적 접근 → 가장 적은 적 방향으로 돌파. 또는 벽 등지고 방어.
- **상수**: 없음
- **의존**: 174

### 176. UtilityController — 크리퍼 폭발 후 회복
- **파일**: gather/UtilityController.java
- **작업**: 크리퍼 폭발로 대미지 → 즉시 음식 섭취 + 추가 크리퍼 확인 + 안전 거리 확보.
- **상수**: 없음
- **의존**: 163

### 177. UtilityController — 엔더맨 도발 후 대응
- **파일**: gather/UtilityController.java
- **작업**: 실수로 엔더맨 시선 마주침 → 물 속으로 이동(엔더맨 물 싫어함). 물 없으면 2블록 높이 아래로.
- **상수**: 없음
- **의존**: 없음

### 178. UtilityController — 위더 효과 대응
- **파일**: gather/UtilityController.java
- **작업**: 위더 상태이상 → 우유 음용. 없으면 체력 모니터링. 위더 스켈레톤 회피 강화.
- **상수**: 없음
- **의존**: 171

### 179. UtilityController — 레이드(습격) 대응
- **파일**: gather/UtilityController.java
- **작업**: 마을 습격 이벤트 감지 → 플레이어에게 보고. 전투 참여 or 마을 이탈 판단. 자율 레벨 기반.
- **상수**: 없음
- **의존**: 없음

### 180. UtilityController — 번개 회피
- **파일**: gather/UtilityController.java
- **작업**: 천둥번개 시 높은 곳(산꼭대기, 나무 위) 회피. 실내 또는 낮은 곳으로 이동.
- **상수**: 없음
- **의존**: 없음

### 181. UtilityController — 사망 위치 기억
- **파일**: gather/UtilityController.java
- **작업**: companion 사망 시 위치 + 사인 + 인벤 상태 MemorySystem에 저장. 부활 후 복구 이동 가능.
- **상수**: 없음
- **의존**: MemorySystem (CODEX2)

### 182. UtilityController — 사망 후 아이템 복구
- **파일**: gather/UtilityController.java
- **작업**: 부활 후 사망 위치로 이동 → 드롭 아이템 수집. 5분 타이머 인지. 서두르기.
- **상수**: `ITEM_DESPAWN_TICKS = 6000`
- **의존**: 181

### 183. UtilityController — 체력 회복 행동
- **파일**: gather/UtilityController.java
- **작업**: 전투 후/피격 후 체력 회복 우선. 음식 섭취 → 안전 장소 대기 → 체력 만회 후 활동 재개.
- **상수**: 없음
- **의존**: 163

### 184. UtilityController — 방어구 내구도 관리
- **파일**: gather/UtilityController.java
- **작업**: 방어구 내구도 10% 이하 → "방어구 거의 다 닳았어" 경고. 수리 or 교체 제안.
- **상수**: `ARMOR_DURABILITY_WARNING = 0.1`
- **의존**: 없음

### 185. UtilityController — 도구 내구도 관리
- **파일**: gather/UtilityController.java
- **작업**: 도구 내구도 10% 이하 → 경고 + 예비 도구 교체. 도구 없으면 "곡괭이 다 닳았어" 보고.
- **상수**: `TOOL_DURABILITY_WARNING = 0.1`
- **의존**: 없음

### 186. UtilityController — 비상 식량 관리
- **파일**: gather/UtilityController.java
- **작업**: 항상 음식 최소 5개 유지. 5개 이하 시 식량 수집 우선순위 상승. "음식이 떨어져가" 보고.
- **상수**: `MIN_FOOD_RESERVE = 5`
- **의존**: 없음

### 187. UtilityController — 비상 블록 관리
- **파일**: gather/UtilityController.java
- **작업**: 항상 조약돌 최소 16개 유지. 다리/발판/대피소 용. 부족 시 주변 돌 채굴.
- **상수**: `MIN_BLOCK_RESERVE = 16`
- **의존**: 없음

### 188. UtilityController — 비상 횃불 관리
- **파일**: gather/UtilityController.java
- **작업**: 항상 횃불 최소 8개 유지. 부족 시 석탄+나무막대로 제작. 석탄 없으면 나무 숯으로.
- **상수**: `MIN_TORCH_RESERVE = 8`
- **의존**: 없음

### 189. UtilityController — 생존 상태 종합 판단
- **파일**: gather/UtilityController.java
- **작업**: getSurvivalStatus() — 체력/배고픔/도구내구도/방어구/음식/블록/횃불 종합 판단. SAFE/CAUTION/DANGER/CRITICAL.
- **상수**: 없음
- **의존**: 161-188

### 190. UtilityController — CRITICAL 상태 행동
- **파일**: gather/UtilityController.java
- **작업**: 생존 CRITICAL → 모든 자율 활동 중단 → 생존 행동만 (음식/치료/안전이동). 플레이어 명령은 여전히 최우선.
- **상수**: 없음
- **의존**: 189

### 191. UtilityController — 생존 경로 우선순위
- **파일**: gather/UtilityController.java
- **작업**: 생존 위기 시 경로 선택 기준 변경. 최단 거리보다 최안전 경로. 위험 비용 3배.
- **상수**: `SURVIVAL_DANGER_COST_MULT = 3.0`
- **의존**: 189

### 192. UtilityController — 안전 지점 도착 후 행동
- **파일**: gather/UtilityController.java
- **작업**: 안전 지점 도착 → 문 닫기/횃불 설치 → 음식 섭취 → 체력 회복 대기 → 정상 활동 재개 판단.
- **상수**: 없음
- **의존**: 161

### 193. UtilityController — 생존 보고
- **파일**: gather/UtilityController.java
- **작업**: 생존 위기 시 플레이어에게 상태 보고. "체력이 위험해", "음식이 없어", "도구가 다 닳았어" 등.
- **상수**: 없음
- **의존**: 189

### 194. UtilityController — 자동 회복 루틴
- **파일**: gather/UtilityController.java
- **작업**: 전투 종료 후 자동 회복 루틴. 안전 확인 → 음식 섭취 → 방어구 수리 → 인벤 정리 → 활동 재개.
- **상수**: 없음
- **의존**: 183

### 195. UtilityController — 비상 탈출 경로 캐싱
- **파일**: gather/UtilityController.java
- **작업**: 위험 지역 진입 시 비상 탈출 경로 미리 계산 + 캐싱. 위기 시 즉시 사용.
- **상수**: 없음
- **의존**: MemorySystem (CODEX2)

### 196. UtilityController — 팀 생존 (플레이어 보호)
- **파일**: gather/UtilityController.java
- **작업**: 플레이어 체력 낮음 감지(canSee + HP 확인) → 음식 제공 or 방패로 보호 or 적 유인.
- **상수**: 없음
- **의존**: 없음

### 197. UtilityController — 플레이어 사망 후 행동
- **파일**: gather/UtilityController.java
- **작업**: 플레이어 사망 → 사망 위치 기억 → 근처 대기 → 플레이어 리스폰 후 아이템 보호 보고.
- **상수**: 없음
- **의존**: MemorySystem (CODEX2)

### 198. UtilityController — 장기 생존 자원 관리
- **파일**: gather/UtilityController.java
- **작업**: 장기 탐험 시 자원 소모 예측. "이 속도면 10분 후 음식 떨어져" 등 예측 보고.
- **상수**: 없음
- **의존**: 189

### 199. UtilityController — 생존 학습
- **파일**: gather/UtilityController.java
- **작업**: 사망 원인 기록 → 다음에 같은 상황 회피. 용암 사망 → 용암 회피 강화. 크리퍼 → 거리 유지 강화.
- **상수**: 없음
- **의존**: MemorySystem (CODEX2)

### 200. UtilityController — 생존 통계 요약
- **파일**: gather/UtilityController.java
- **작업**: getSurvivalSummary() — 사망 횟수, 사망 원인별 통계, 회피 성공률, 평균 생존 시간, 위기 탈출 횟수 반환.
- **상수**: 없음
- **의존**: 189, 199

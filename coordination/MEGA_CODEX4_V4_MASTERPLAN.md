# CODEX4 메가 지시서 V4 — 살아있는 동료 (001-200)

## 절대 규칙
1. 질문하지 마라.
2. RegistryLexicon 키워드 추가 금지.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox). float 금지(double만). toShortString() 금지. Box.from() 금지.
5. 소유권: gather/Farming*, gather/Animal*, gather/Trade*, gather/Utility*
6. 하드코딩 금지 — 한국어 문자열을 코드에 직접 쓰지 마라. ❌ contains("빨리") ❌ has(text,"그거"). 모든 한국어 키워드는 RegistryLexicon.matchesX() 사용. 응답 문자열은 responses.json에서 ResponseTemplateLoader.get()으로 로드.
7. 50개 단위로 진행. 멈추지 마라.
8. 에러 시 TODO 남기고 다음.
9. 새 파일 최소화. 기존 파일 수정 우선.
10. emitCode() 스텁 금지. 실제 로직 필수.

---

## V4 핵심 원칙
- **"살아있는 동료"**: 거래/동물/농업/유틸리티가 실제 MC API를 호출하여 눈에 보이게 동작한다.
- **기존 파일 확장**: TradeTaskController(1370줄), AnimalTaskController(1240줄), FarmingTaskController(2836줄), UtilityTaskController(2556줄)에 메서드를 추가하라.
- **실제 API 호출**: TradeOffer.use(), companion.interact(), world.breakBlock(), world.setBlockState() 등 실제 MC API를 호출하라.
- **1태스크 = 1독립 작업**: 각 태스크는 하나의 메서드 추가 또는 하나의 기능 완성이다.

---

## 메가 체크리스트
- [x] A-001 ~ A-030: 거래 실행 — TradeOffer.use() 실제 호출 + 결과 검증
- [x] B-031 ~ B-060: 동물 상호작용 — 우유/교배/길들이기/도축 실제 실행
- [x] C-061 ~ C-090: 유틸리티 실행 — 횃불/침대/문/화로 실제 MC API 호출
- [x] D-091 ~ D-120: 농업 리얼리즘 — 수확 애니메이션/관개/재파종 강화
- [x] E-121 ~ E-150: 거래 리얼리즘 — 가격 추적/직업별 전략/마을 기억
- [x] F-151 ~ F-180: 생존 자동화 — 자동 식사/비상 포션/위험 대응
- [x] G-181 ~ G-200: 시스템 통합 — 4개 컨트롤러 배선 + NBT + 이벤트
- [x] H-301 ~ H-330: 추가 기능 (ModMenu/인벤토리GUI)
- [x] I-331 ~ I-350: WOW 기능 (비피하기/눈놀이/꽃구경/모닥불)
- [x] J-351 ~ J-370: 디테일 동작 (문열닫/아이템프레임/웅크리기/무기집어넣기)
- [x] K-371 ~ K-400: 리얼리즘 (거래XP/동물쿨다운/밭갈기/수확수거/먹기/침대)

---

## A. 거래 실행 — 실제 TradeOffer 호출 (001-030)

### A 진행 체크
- [x] 001. TradeTaskController — 주민 interact() 호출로 거래 UI 열기
- [x] 002. TradeTaskController — TradeOffer.use() 실제 호출
- [x] 003. TradeTaskController — 거래 전 인벤토리 입력 아이템 확인
- [x] 004. TradeTaskController — 거래 후 인벤토리 결과 검증
- [x] 005. TradeTaskController — TradeOffer.isDisabled() 체크 후 스킵
- [x] 006. TradeTaskController — 연속 거래 루프
- [x] 007. TradeTaskController — 거래 중 주민 거리 체크
- [x] 008. TradeTaskController — swingHand 거래 애니메이션
- [x] 009. TradeTaskController — 떠돌이 상인(WanderingTraderEntity) 거래 지원
- [x] 010. TradeTaskController — 거래 세션 에메랄드 수지 계산
- [x] 011. TradeMarketPriceMemory — 가격 변동 기록 메서드 구현
- [x] 012. TradePriceTrendAnalyzer — 가격 트렌드 분석 구현
- [x] 013. TradeDecisionEngine — 최적 오퍼 선택 로직 구현
- [x] 014. TradeStrategyFarmer / TradeTaskController — 농부 전략 구현
- [x] 015. TradeStrategyLibrarian / TradeTaskController — 사서 전략 구현
- [x] 016. TradeStrategyToolsmith / TradeStrategyWeaponsmith / TradeStrategyArmorer / TradeTaskController — 대장장이 3종 통합 전략
- [x] 017. TradeStrategyCleric / TradeTaskController — 성직자 전략 구현
- [x] 018. TradeStrategyButcher / TradeStrategyFletcher / TradeTaskController — 정육점/어부/지도제작자 전략 구현
- [x] 019. TradeTaskController — 영웅 할인(Hero of the Village) 감지
- [x] 020. TradeTaskController — 주민 경험치 레벨업 감지
- [x] 021. TradeTaskController — 거래 위치 POI 저장
- [x] 022. TradeTaskController — 거래 블랙리스트 관리
- [x] 023. TradeTaskController — 거래 로그 NBT 직렬화
- [x] 024. TradeTaskController — 피글린 물물교환 실행
- [x] 025. TradeTaskController — 거래 이벤트 발행
- [x] 026. TradeTaskController — 거래 감정 연동
- [x] 027. TradeTaskController — 거래 통계 대시보드
- [x] 028. TradeTaskController — 거래 ContextResolver 연동
- [x] 029. TradeTaskController — 거래 건강 체크
- [x] 030. TradeTaskController — 거래 실행 틱 배선

### 001. TradeTaskController — 주민 interact() 호출로 거래 UI 열기
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: openTradeSession(VillagerEntity) 메서드 추가. companion.interact(villager, Hand.MAIN_HAND) 호출하여 거래 화면 열기. villager.getOffers() 반환값 캐시
- **상수**: TRADE_INTERACT_DELAY_TICKS = 10
- **의존**: 없음

### 002. TradeTaskController — TradeOffer.use() 실제 호출
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: executeTradeOffer(TradeOffer, VillagerEntity) 메서드 추가. 입력 아이템 인벤토리에서 제거(companion.getInventory().removeStack). TradeOffer.use() 호출. 출력 아이템 인벤에 추가
- **상수**: MAX_TRADES_PER_SESSION = 8
- **의존**: 001

### 003. TradeTaskController — 거래 전 인벤토리 입력 아이템 확인
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: hasTradeInputItems(TradeOffer) 메서드 추가. offer.getAdjustedFirstBuyItem()과 getSecondBuyItem() 수량을 인벤에서 확인. 부족 시 false 반환
- **상수**: 없음
- **의존**: 없음

### 004. TradeTaskController — 거래 후 인벤토리 결과 검증
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: verifyTradeResult(TradeOffer, int prevCount) 메서드 추가. 출력 아이템(offer.getSellItem()) 수량이 prevCount보다 증가했는지 확인. 성공/실패 status code
- **상수**: RESULT_VERIFY_DELAY_TICKS = 5
- **의존**: 002

### 005. TradeTaskController — TradeOffer.isDisabled() 체크 후 스킵
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: filterAvailableOffers(TradeOfferList) 메서드 추가. isDisabled()==true인 오퍼 필터링. 사용 가능 오퍼만 반환
- **상수**: 없음
- **의존**: 001

### 006. TradeTaskController — 연속 거래 루프
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: runTradeLoop() 메서드를 tick()에서 호출. 상태머신: SCANNING→APPROACHING→INTERACTING→TRADING→VERIFYING→DONE. 틱당 1단계 진행
- **상수**: TRADE_STATE_TIMEOUT_TICKS = 200
- **의존**: 001, 002, 003, 004

### 007. TradeTaskController — 거래 중 주민 거리 체크
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: checkVillagerDistance() — 거래 중 주민이 3블록 이상 멀어지면 거래 중단, 재접근 시도. 3회 실패 시 포기
- **상수**: TRADE_RANGE = 3.0, MAX_REAPPROACH = 3
- **의존**: 006

### 008. TradeTaskController — swingHand 거래 애니메이션
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: 거래 실행 시 companion.swingHand(Hand.MAIN_HAND) 호출. 거래 간 딜레이(30틱)로 자연스러움
- **상수**: BETWEEN_TRADE_DELAY_TICKS = 30
- **의존**: 002

### 009. TradeTaskController — 떠돌이 상인(WanderingTraderEntity) 거래 지원
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: scanWanderingTrader() — 반경 내 WanderingTraderEntity 탐색. 발견 시 일반 주민과 동일한 interact→trade 흐름 적용. 재입고 없음 주의
- **상수**: WANDERING_SCAN_RADIUS = 48.0, WANDERING_SCAN_INTERVAL = 200
- **의존**: 001, 002

### 010. TradeTaskController — 거래 세션 에메랄드 수지 계산
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: calculateSessionProfit() — 세션 시작 시 에메랄드 수 스냅샷, 세션 종료 시 비교. 순이익 계산 후 로그
- **상수**: 없음
- **의존**: 002

### 011. TradePriceHistory — 가격 변동 기록 메서드 구현
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradePriceHistory.java
- **작업**: recordPrice(Identifier itemId, int price, long gametime) 메서드에 실제 LinkedList 기반 가격 이력 저장 로직 구현. 최근 20개 유지
- **상수**: PRICE_HISTORY_MAX = 20
- **의존**: 없음
  - **V4 구현 메모**: 현재 저장소에서는 `TradeMarketPriceMemory.java` 로 대응 구현

### 012. TradePriceHistory — 가격 트렌드 분석 구현
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradePriceHistory.java
- **작업**: analyzeTrend(Identifier itemId) — 최근 5개 가격 이동평균 비교. RISING/FALLING/STABLE enum 반환. 10% 이상 변동 시 트렌드 전환
- **상수**: TREND_WINDOW = 5, TREND_THRESHOLD = 0.1
- **의존**: 011
  - **V4 구현 메모**: 현재 저장소에서는 `TradePriceTrendAnalyzer.java` 로 대응 구현

### 013. TradeDecisionEngine — 최적 오퍼 선택 로직 구현
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeDecisionEngine.java
- **작업**: selectBestOffer(TradeOfferList, SimpleInventory) — 각 오퍼에 대해 (출력가치/입력가치) 비율 계산. 인벤 보유 기반 실행 가능 필터. 최고 비율 오퍼 반환
- **상수**: MIN_PROFIT_RATIO = 1.1
- **의존**: 003

### 014. TradeProfessionStrategy — 농부 전략 구현
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeProfessionStrategy.java
- **작업**: getFarmerStrategy() — 밀 20개→1에메랄드, 감자 26개→1에메랄드 등 농부 거래 비율 기반 최적 작물 선택. 인벤 내 작물 수량으로 최대 거래 횟수 계산
- **상수**: WHEAT_PER_EMERALD = 20, POTATO_PER_EMERALD = 26, CARROT_PER_EMERALD = 22
- **의존**: 013

### 015. TradeProfessionStrategy — 사서 전략 구현
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeProfessionStrategy.java
- **작업**: getLibrarianStrategy() — 인챈트 책 출력 오퍼 가치 평가. Mending=1.0, Fortune=0.95, Protection=0.9 등 가치 점수 맵. 최고 가치 인챈트 우선 구매
- **상수**: MENDING_VALUE = 1.0, FORTUNE_VALUE = 0.95, PROTECTION_VALUE = 0.9
- **의존**: 013

### 016. TradeProfessionStrategy — 대장장이 3종 통합 전략
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeProfessionStrategy.java
- **작업**: getSmithStrategy(VillagerProfession) — 무기/갑옷/도구 대장장이 공통 전략. companion의 현재 장비 방어력/공격력 확인 후 업그레이드 필요 여부 판단. 다이아/네더라이트 장비 오퍼 우선
- **상수**: EQUIPMENT_UPGRADE_THRESHOLD = 0.5
- **의존**: 013

### 017. TradeProfessionStrategy — 성직자 전략 구현
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeProfessionStrategy.java
- **작업**: getClericStrategy() — 썩은 고기→에메랄드(입력 저가치), 에메랄드→엔더펄/레드스톤/글로우스톤(출력 고가치) 평가. 양조 계획 연동
- **상수**: ENDER_PEARL_VALUE = 0.85, GLOWSTONE_VALUE = 0.7
- **의존**: 013

### 018. TradeProfessionStrategy — 정육점/어부/지도제작자 전략
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeProfessionStrategy.java
- **작업**: getButcherStrategy(), getFishermanStrategy(), getCartographerStrategy() 각각 구현. 정육점=고기→에메랄드, 어부=생선→에메랄드, 지도제작자=종이→탐험지도
- **상수**: BUTCHER_MEAT_MIN = 14, FISHERMAN_FISH_MIN = 6
- **의존**: 013
  - **V4 구현 메모**: 현재 저장소에서는 `TradeStrategyButcher.java` 와 `TradeStrategyFletcher.java` 로 분리 대응 구현

### 019. TradeTaskController — 영웅 할인(Hero of the Village) 감지
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: detectHeroDiscount() — companion에 StatusEffects.HERO_OF_THE_VILLAGE 이펙트가 있는지 확인. 있으면 집중 거래 모드(거래 횟수 2배). 할인 잔여 시간 추적
- **상수**: HERO_TRADE_MULTIPLIER = 2.0
- **의존**: 006

### 020. TradeTaskController — 주민 경험치 레벨업 감지
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: checkVillagerLevelUp(VillagerEntity, int prevLevel) — 거래 후 getVillagerData().getLevel() 비교. 레벨업 시 새 오퍼 해금 알림 status code 발행
- **상수**: 없음
- **의존**: 002

### 021. TradeTaskController — 거래 위치 POI 저장
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: saveTradeLocation(VillagerEntity) — 성공 거래 후 주민 직업+위치를 MemorySystem.addPointOfInterest()로 저장. 다음 거래 시 참조
- **상수**: TRADE_POI_EXPIRY_DAYS = 14
- **의존**: 004

### 022. TradeTaskController — 거래 블랙리스트 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: addToBlacklist(UUID villagerUuid) — 3회 연속 실패 주민 블랙리스트. isBlacklisted(UUID) 체크. 7일(168000틱) 후 자동 해제
- **상수**: BLACKLIST_FAIL_THRESHOLD = 3, BLACKLIST_EXPIRY_TICKS = 168000
- **의존**: 004

### 023. TradeTaskController — 거래 로그 NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: writeTradeNbt(NbtCompound) / readTradeNbt(NbtCompound) — 거래 히스토리(최근 100건), 블랙리스트, 주민 위치 캐시를 NBT로 저장/로드
- **상수**: NBT_KEY_TRADE = "trade_data", TRADE_LOG_MAX = 100
- **의존**: 021, 022

### 024. TradeTaskController — 피글린 물물교환 실행
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: executePiglinBarter(PiglinEntity) — 금괴를 ItemEntity로 드롭(world.spawnEntity). 피글린이 줍는 것 대기(200틱). 교환 아이템 ItemEntity 스캔+수집
- **상수**: PIGLIN_BARTER_WAIT_TICKS = 200, PIGLIN_APPROACH_DISTANCE = 4.0
- **의존**: 없음

### 025. TradeTaskController — 거래 이벤트 발행
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: emitTradeEvent(String eventType, Map<String,Object> data) — 거래 시작/완료/실패/이익 이벤트를 CompanionBrain의 이벤트 시스템에 발행
- **상수**: 없음
- **의존**: 002

### 026. TradeTaskController — 거래 감정 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: updateTradeEmotion(double profitRatio) — 이익률 0.3 이상→HAPPY, 손해→ANNOYED, 대박(에메랄드 10개 이상)→EXCITED. 감정 status code 발행
- **상수**: GOOD_DEAL_RATIO = 0.3, JACKPOT_EMERALDS = 10
- **의존**: 010

### 027. TradeTaskController — 거래 통계 대시보드
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: getTradeStats() — 총 거래 횟수, 총 이익, 직업별 거래 비율, 최고 이익 거래를 Map으로 반환. 2400틱마다 갱신
- **상수**: STATS_UPDATE_INTERVAL = 2400
- **의존**: 023

### 028. TradeTaskController — 거래 ContextResolver 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: getTradeContextForDialogue() — 현재 거래 상태(거래 중/대기/이동 중), 최근 거래 결과, 에메랄드 잔고를 String 맵으로 반환. 대화 시스템에서 "거래 어때?" 응답용
- **상수**: 없음
- **의존**: 027

### 029. TradeTaskController — 거래 건강 체크
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: performTradeHealthCheck() — 캐시 유효성, 블랙리스트 만료 정리, 주민 생존 확인(world.getEntityById). 6000틱마다 자동 실행
- **상수**: HEALTH_CHECK_INTERVAL = 6000
- **의존**: 022, 023

### 030. TradeTaskController — 거래 실행 틱 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: tick() 메서드 내에 거래 실행 파이프라인 연결. tickTrade() 내부 메서드에서 runTradeLoop()+healthCheck+statsUpdate 호출 경로 완성
- **상수**: TRADE_TICK_INTERVAL = 10
- **의존**: 006, 029

---

## B. 동물 상호작용 — 실제 MC API 호출 (031-060)

### B 진행 체크
- [x] 031. AnimalTaskController — 소 우유짜기 실행
- [x] 032. AnimalTaskController — 우유짜기 결과 검증
- [x] 033. AnimalTaskController — 교배 먹이 매핑 구현
- [x] 034. AnimalTaskController — 교배 실행 (먹이 주기)
- [x] 035. AnimalTaskController — 교배 결과 확인
- [x] 036. AnimalTaskController — 동물 유인 (먹이 들고 이동)
- [x] 037. AnimalTaskController — 울타리 게이트 열기/닫기 연동
- [x] 038. AnimalTaskController — 늑대 길들이기 실행
- [x] 039. AnimalTaskController — 고양이 길들이기 실행
- [x] 040. AnimalTaskController — 말 길들이기 실행
- [x] 041. AnimalTaskController — 동물 도축 실행
- [x] 042. AnimalTaskController — 닭 알 수집
- [x] 043. AnimalTaskController — 닭 알 던져 부화
- [x] 044. AnimalTaskController — 양 염색 실행
- [x] 045. AnimalTaskController — 벌집 꿀 수확
- [x] 046. AnimalTaskController — 양털 드롭 수집 강화
- [x] 047. AnimalTaskController — 동물 관리 상태머신
- [x] 048. AnimalTaskController — 동물 개체수 카운팅
- [x] 049. AnimalTaskController — 과잉 개체 자동 도축 판단
- [x] 050. AnimalTaskController — 동물 이벤트 발행
- [x] 051. AnimalTaskController — 동물 감정 연동
- [x] 052. AnimalTaskController — 동물 통계 수집
- [x] 053. AnimalTaskController — 동물 NBT 직렬화
- [x] 054. AnimalTaskController — 동물 건강 모니터링
- [x] 055. AnimalTaskController — 동물 탈출 감지
- [x] 056. AnimalTaskController — 동물 농장 보호
- [x] 057. AnimalTaskController — 동물 먹이 재고 확인
- [x] 058. AnimalTaskController — 동물 관리 ContextResolver 연동
- [x] 059. AnimalTaskController — 동물 건강 체크
- [x] 060. AnimalTaskController — 동물 실행 틱 배선

### 031. AnimalTaskController — 소 우유짜기 실행
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: executeMilking(CowEntity) — 인벤에서 Items.BUCKET 찾아 메인 핸드 장착. companion.interact(cow, Hand.MAIN_HAND) 호출. 인벤에 MILK_BUCKET 추가 확인. swingHand 호출
- **상수**: MILK_DELAY_TICKS = 15
- **의존**: 없음

### 032. AnimalTaskController — 우유짜기 결과 검증
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: verifyMilkResult() — 인벤에 MILK_BUCKET 수량 증가 확인. 실패 시 재시도(최대 2회). 성공/실패 status code
- **상수**: MAX_MILK_RETRIES = 2
- **의존**: 031

### 033. AnimalTaskController — 교배 먹이 매핑 구현
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: getBreedingFood(EntityType) — 소→밀, 돼지→당근, 닭→씨앗(WHEAT_SEEDS), 양→밀, 토끼→당근 매핑 반환. 인벤에서 해당 아이템 보유 확인
- **상수**: BREEDING_FOOD_MIN = 2
- **의존**: 없음

### 034. AnimalTaskController — 교배 실행 (먹이 주기)
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: executeBreeding(AnimalEntity, AnimalEntity) — 교배 먹이를 메인 핸드 장착. 첫 번째 동물에게 interact→20틱 대기→두 번째 동물에게 interact. swingHand 호출
- **상수**: BREED_FEED_DELAY_TICKS = 20, BREED_PAIR_DELAY_TICKS = 40
- **의존**: 033

### 035. AnimalTaskController — 교배 결과 확인
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: verifyBreedingResult(BlockPos area) — 100틱 후 반경 8블록 내 아기 동물(isBaby()==true) 스캔. 발견 시 성공. 미발견 시 실패 원인 분석(쿨다운/공간)
- **상수**: BREED_RESULT_CHECK_DELAY = 100, BABY_SCAN_RADIUS = 8.0
- **의존**: 034

### 036. AnimalTaskController — 동물 유인 (먹이 들고 이동)
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: executeLure(AnimalEntity, BlockPos destination) — 교배 먹이 메인 핸드 장착 후 목적지로 천천히 이동(speed 0.6). 20틱마다 동물이 따라오는지 거리 체크
- **상수**: LURE_SPEED = 0.6, LURE_CHECK_INTERVAL = 20, LURE_MAX_DISTANCE = 10.0
- **의존**: 033

### 037. AnimalTaskController — 울타리 게이트 열기/닫기 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: operateFenceGate(BlockPos gatePos, boolean open) — FenceGateBlock의 open 프로퍼티 확인 후 world.setBlockState()로 토글. 유인 후 자동 닫기
- **상수**: GATE_CLOSE_DELAY_TICKS = 60
- **의존**: 036

### 038. AnimalTaskController — 늑대 길들이기 실행
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: executeTameWolf(WolfEntity) — Items.BONE을 메인 핸드 장착. companion.interact(wolf, Hand.MAIN_HAND) 반복 호출(최대 10회). wolf.isTamed() 확인
- **상수**: MAX_WOLF_TAME_ATTEMPTS = 10, TAME_ATTEMPT_DELAY = 20
- **의존**: 없음

### 039. AnimalTaskController — 고양이 길들이기 실행
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: executeTameCat(CatEntity) — Items.COD/SALMON 메인 핸드 장착. 천천히 접근(speed 0.3). 도망가면 멈추고 60틱 대기 후 재접근. interact 호출. 최대 15회
- **상수**: CAT_APPROACH_SPEED = 0.3, CAT_WAIT_TICKS = 60, MAX_CAT_TAME_ATTEMPTS = 15
- **의존**: 없음

### 040. AnimalTaskController — 말 길들이기 실행
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: executeTameHorse(HorseEntity) — companion.interact(horse, Hand.MAIN_HAND)로 탑승 시도. 떨어져도 재시도(최대 20회). horse.isTamed() 확인 후 안장 장착
- **상수**: MAX_HORSE_MOUNT_ATTEMPTS = 20, MOUNT_DELAY_TICKS = 40
- **의존**: 없음

### 041. AnimalTaskController — 동물 도축 실행
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: executeSlaughter(AnimalEntity) — 인벤에서 검/도끼 장착. companion.attack(animal) 호출(2~3회). 드롭 아이템 수집. 최소 2마리 유지 확인 후 실행
- **상수**: SLAUGHTER_MIN_KEEP = 2, SLAUGHTER_HIT_DELAY_TICKS = 10
- **의존**: 없음

### 042. AnimalTaskController — 닭 알 수집
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: collectEggs() — 반경 16블록 내 Items.EGG인 ItemEntity 스캔. 가까운 순 접근+수집. 200틱 간격 실행
- **상수**: EGG_SCAN_RADIUS = 16.0, EGG_COLLECT_INTERVAL = 200
- **의존**: 없음

### 043. AnimalTaskController — 닭 알 던져 부화
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: throwEggForHatch() — 인벤에 알 보유 + 닭 울타리 안일 때 알 던지기(EggEntity 생성, world.spawnEntity). 40틱 간격
- **상수**: EGG_THROW_INTERVAL = 40
- **의존**: 042

### 044. AnimalTaskController — 양 염색 실행
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: executeDyeSheep(SheepEntity, DyeItem) — 염료를 메인 핸드 장착. companion.interact(sheep, Hand.MAIN_HAND) 호출. 양의 색상 변경 확인
- **상수**: DYE_DELAY_TICKS = 10
- **의존**: 없음

### 045. AnimalTaskController — 벌집 꿀 수확
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: harvestHoney(BlockPos beehivePos) — 벌집 블록의 honey_level 프로퍼티 == 5 확인. 아래 모닥불 확인(벌 공격 방지). 유리병 interact→꿀 병 획득 / 가위 interact→벌집 조각 획득
- **상수**: HONEY_HARVEST_LEVEL = 5, CAMPFIRE_CHECK_RANGE = 5.0
- **의존**: 없음

### 046. AnimalTaskController — 양털 드롭 수집 강화
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: collectWoolDrops() — 양털 깎기 후 반경 4블록 내 양털 ItemEntity 스캔. 자동 접근+수집. 60틱 타임아웃
- **상수**: WOOL_DROP_COLLECT_RADIUS = 4.0, WOOL_COLLECT_TIMEOUT = 60
- **의존**: 없음

### 047. AnimalTaskController — 동물 관리 상태머신
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: enum AnimalActionState { IDLE, SCANNING, APPROACHING, INTERACTING, COLLECTING, DONE } 추가. runAnimalLoop()에서 상태별 분기. 틱당 1단계 진행
- **상수**: ANIMAL_STATE_TIMEOUT_TICKS = 200
- **의존**: 031-046

### 048. AnimalTaskController — 동물 개체수 카운팅
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: countAnimals(EntityType type, BlockPos center, double radius) — Box 영역 내 해당 타입 동물 수 반환. 교배/도축 판단에 사용
- **상수**: ANIMAL_COUNT_RADIUS = 24.0
- **의존**: 없음

### 049. AnimalTaskController — 과잉 개체 자동 도축 판단
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: shouldSlaughter(EntityType type) — countAnimals() 결과가 OVERPOP_THRESHOLD(8) 초과 시 true. MIN_KEEP(2) 이하 시 false. 자동 도축 태스크 생성
- **상수**: OVERPOP_THRESHOLD = 8, MIN_KEEP_COUNT = 2
- **의존**: 048

### 050. AnimalTaskController — 동물 이벤트 발행
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: emitAnimalEvent(String type, Map<String,Object> data) — 교배/출생/도축/탈출/길들이기 이벤트 발행. CompanionBrain 이벤트 시스템에 전달
- **상수**: 없음
- **의존**: 035, 041

### 051. AnimalTaskController — 동물 감정 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: updateAnimalEmotion(String eventType) — 아기 출생→HAPPY, 동물 사망→SAD, 길들이기 성공→PROUD, 전부 탈출→FRUSTRATED. 감정 status code 발행
- **상수**: 없음
- **의존**: 050

### 052. AnimalTaskController — 동물 통계 수집
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: getAnimalStats() — 종류별 개체수, 교배 횟수, 도축 횟수, 양털/우유/알 획득량을 Map으로 반환
- **상수**: STATS_UPDATE_INTERVAL = 2400
- **의존**: 048

### 053. AnimalTaskController — 동물 NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: writeAnimalNbt(NbtCompound) / readAnimalNbt(NbtCompound) — 교배 기록, 길들인 동물 UUID 리스트, 울타리 위치, 통계를 NBT 저장/로드
- **상수**: NBT_KEY_ANIMALS = "animal_data"
- **의존**: 052

### 054. AnimalTaskController — 동물 건강 모니터링
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: checkAnimalHealth() — 울타리 안 동물 체력 스캔. 50% 미만 체력 동물 감지. 적대 몹 침입 확인. 100틱 간격
- **상수**: HEALTH_CHECK_INTERVAL = 100, LOW_HEALTH_RATIO = 0.5
- **의존**: 048

### 055. AnimalTaskController — 동물 탈출 감지
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: detectEscapedAnimals() — 이전에 등록된 울타리 영역 밖으로 나간 동물 감지. 탈출 동물 목록 반환. 유인 복귀 태스크 생성
- **상수**: ESCAPE_CHECK_INTERVAL = 200
- **의존**: 036

### 056. AnimalTaskController — 동물 농장 보호
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: defendAnimalFarm() — 울타리 근처 16블록 내 적대 몹 감지 시 전투 모드 전환. CombatController에 타겟 전달
- **상수**: DEFENSE_SCAN_RADIUS = 16.0, DEFENSE_PRIORITY = 0.85
- **의존**: 054

### 057. AnimalTaskController — 동물 먹이 재고 확인
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: checkFeedStock() — 교배 먹이(밀/당근/씨앗) 인벤 재고 확인. 16개 미만 시 보충 태스크 생성 제안
- **상수**: FEED_STOCKPILE_MIN = 16, FEED_CHECK_INTERVAL = 2400
- **의존**: 033

### 058. AnimalTaskController — 동물 관리 ContextResolver 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: getAnimalContextForDialogue() — 현재 동물 관리 상태, 개체수, 최근 이벤트를 String 맵 반환. "동물 어때?" 응답용
- **상수**: 없음
- **의존**: 052

### 059. AnimalTaskController — 동물 건강 체크
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: performAnimalSystemHealthCheck() — 길들인 동물 UUID 유효성, 울타리 영역 블록 유효성, 통계 정합성 검사. 6000틱마다 실행
- **상수**: SYSTEM_HEALTH_CHECK_INTERVAL = 6000
- **의존**: 053

### 060. AnimalTaskController — 동물 실행 틱 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: tick() 메서드 내에 동물 실행 파이프라인 연결. tickAnimal() 내부 메서드에서 runAnimalLoop()+healthCheck+statsUpdate 호출 경로 완성
- **상수**: ANIMAL_TICK_INTERVAL = 20
- **의존**: 047, 059

---

## C. 유틸리티 실행 — 실제 MC API 호출 (061-090)

- [x] 061. UtilityTaskController — 횃불 설치 실행
- [x] 062. UtilityTaskController — 어두운 지역 자동 횃불
- [x] 063. UtilityTaskController — 침대 탐색 + 수면 실행
- [x] 064. UtilityTaskController — 문 열기/닫기 실행
- [x] 065. UtilityTaskController — 다락문/울타리게이트 상호작용
- [x] 066. UtilityTaskController — 레버/버튼 상호작용
- [x] 067. UtilityTaskController — 화로 연료 투입 실행
- [x] 068. UtilityTaskController — 화로 제련 투입 + 결과 수집
- [x] 069. UtilityTaskController — 물 양동이 설치/회수
- [x] 070. UtilityTaskController — 상자 아이템 인출/저장
- [x] 071. UtilityTaskController — 낚시 실행 (캐스트/대기/당기기)
- [x] 073. UtilityTaskController — 모닥불 음식 조리
- [x] 072. UtilityTaskController — 퇴비통 사용
- [x] 074. UtilityTaskController — 갑옷 자동 장착
- [x] 075. UtilityTaskController — 무기/도구 자동 선택
- [x] 076. UtilityTaskController — 도구 내구도 모니터링
- [x] 077. UtilityTaskController — 횃불 재고 관리
- [x] 078. UtilityTaskController — 리스폰 포인트 관리
- [x] 079. UtilityTaskController — 유틸리티 이벤트 발행
- [x] 080. UtilityTaskController — 유틸리티 NBT 직렬화
- [x] 081. UtilityTaskController — 유틸리티 통계
- [x] 082. UtilityTaskController — 유틸리티 ContextResolver 연동
- [x] 083. UtilityTaskController — 유틸리티 에러 공통 핸들러
- [x] 084. UtilityTaskController — 인챈트 테이블 사용
- [x] 085. UtilityTaskController — 양조기 사용
- [x] 086. UtilityTaskController — 모루 수리/합치기
- [x] 087. UtilityTaskController — 숫돌/대장간 테이블/석재 절단기 사용
- [x] 088. UtilityTaskController — 유틸리티 건강 체크
- [x] 089. UtilityTaskController — 유틸리티 감정 연동
- [x] 090. UtilityTaskController — 유틸리티 실행 틱 배선

### 061. UtilityTaskController — 횃불 설치 실행
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: placeTorch(BlockPos) — 인벤에 Items.TORCH 확인. world.setBlockState(pos, Blocks.TORCH.getDefaultState()) 호출. 인벤에서 횃불 1개 소모. swingHand 호출
- **상수**: TORCH_PLACE_DELAY_TICKS = 5
- **의존**: 없음

### 062. UtilityTaskController — 어두운 지역 자동 횃불
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: autoPlaceTorch() — 이동 중 현재 위치 밝기 world.getLightLevel(LightType.BLOCK, pos) < 4 감지 시 placeTorch() 자동 호출. 8블록 간격 유지
- **상수**: AUTO_TORCH_LIGHT_THRESHOLD = 4, AUTO_TORCH_SPACING = 8
- **의존**: 061

### 063. UtilityTaskController — 침대 탐색 + 수면 실행
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: executeSleep() — 반경 32블록 내 BedBlock 탐색(world.getBlockState().getBlock() instanceof BedBlock). occupied==false 필터. 접근 후 companion.interact(bedPos) 호출. 수면 실패(몹/낮) 처리
- **상수**: BED_SCAN_RADIUS = 32.0, SLEEP_ATTEMPT_DELAY_TICKS = 20
- **의존**: 없음

### 064. UtilityTaskController — 문 열기/닫기 실행
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: operateDoor(BlockPos doorPos, boolean open) — DoorBlock의 open 프로퍼티 확인. 원하는 상태와 다르면 world.setBlockState()로 토글. 통과 후 40틱 뒤 자동 닫기
- **상수**: DOOR_INTERACT_RANGE = 2.0, DOOR_AUTO_CLOSE_DELAY = 40
- **의존**: 없음

### 065. UtilityTaskController — 다락문/울타리게이트 상호작용
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: operateTrapdoor(BlockPos) / operateFenceGate(BlockPos) — TrapdoorBlock, FenceGateBlock의 open 프로퍼티 토글. world.setBlockState() 사용
- **상수**: TRAPDOOR_RANGE = 2.0
- **의존**: 064

### 066. UtilityTaskController — 레버/버튼 상호작용
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: operateLever(BlockPos) / operateButton(BlockPos) — LeverBlock powered 토글, ButtonBlock 상호작용. world.setBlockState() 사용
- **상수**: LEVER_INTERACT_RANGE = 2.0
- **의존**: 없음

### 067. UtilityTaskController — 화로 연료 투입 실행
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: loadFurnaceFuel(BlockPos furnacePos) — FurnaceBlockEntity 접근. getFuelSlot() 확인. 인벤에서 석탄/숯/나무 아이템을 연료 슬롯에 투입(setStack)
- **상수**: FURNACE_SCAN_RADIUS = 16.0, FUEL_SLOT = 1
- **의존**: 없음

### 068. UtilityTaskController — 화로 제련 투입 + 결과 수집
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: loadFurnaceInput(BlockPos, ItemStack) — 입력 슬롯(0)에 광석/생고기 투입. collectFurnaceOutput(BlockPos) — 출력 슬롯(2)에서 완성 아이템 인벤으로 수집
- **상수**: INPUT_SLOT = 0, OUTPUT_SLOT = 2, SMELT_CHECK_INTERVAL = 100
- **의존**: 067

### 069. UtilityTaskController — 물 양동이 설치/회수
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: placeWater(BlockPos) — world.setBlockState(pos, Blocks.WATER.getDefaultState()). 인벤 WATER_BUCKET→BUCKET. collectWater(BlockPos) — 역순. Blocks.AIR 설치
- **상수**: WATER_PLACE_DELAY_TICKS = 10
- **의존**: 없음

### 070. UtilityTaskController — 상자 아이템 인출/저장
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: withdrawFromChest(BlockPos, Item, int count) — ChestBlockEntity에서 아이템 인출→인벤 추가. depositToChest(BlockPos, Item, int count) — 인벤에서 상자로 이동
- **상수**: CHEST_INTERACT_RANGE = 2.0
- **의존**: 없음

### 071. UtilityTaskController — 낚시 실행 (캐스트/대기/당기기)
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: executeFishing() — 낚싯대 장착→useItem 호출(캐스트). FishingBobberEntity 감지 루프. 찌가 잠기면 즉시 useItem(당기기). 획득 아이템 수집. 재캐스트 판단
- **상수**: BOBBER_CHECK_INTERVAL = 5, MAX_FISH_WAIT_TICKS = 1200, FISH_RECAST_DELAY = 40
- **의존**: 없음

### 072. UtilityTaskController — 퇴비통 사용
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: useComposter(BlockPos) — ComposterBlock에 잉여 작물/씨앗 투입. composter_level 프로퍼티 확인. 레벨 7 도달 시 뼛가루 수집
- **상수**: COMPOSTER_MAX_LEVEL = 7
- **의존**: 없음

### 073. UtilityTaskController — 모닥불 음식 조리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: cookOnCampfire(BlockPos) — CampfireBlockEntity에 생고기 배치(4슬롯). 600틱 대기 후 완성 아이템 수집
- **상수**: CAMPFIRE_COOK_TIME_TICKS = 600, CAMPFIRE_SLOTS = 4
- **의존**: 없음

### 074. UtilityTaskController — 갑옷 자동 장착
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: autoEquipArmor() — 인벤 내 갑옷 아이템 스캔. 현재 장착 갑옷보다 방어력 높으면 자동 교체. ArmorItem.getProtection() 비교. 600틱 간격
- **상수**: ARMOR_CHECK_INTERVAL = 600
- **의존**: 없음

### 075. UtilityTaskController — 무기/도구 자동 선택
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: autoSelectTool(Block targetBlock) — 블록 타입에 맞는 최적 도구 인벤에서 선택+장착. SwordItem→전투, PickaxeItem→채굴, AxeItem→벌목, HoeItem→경작
- **상수**: TOOL_SWITCH_DELAY_TICKS = 5
- **의존**: 없음

### 076. UtilityTaskController — 도구 내구도 모니터링
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: monitorDurability() — 장비 내구도 매 200틱 확인. getMaxDamage()-getDamage() / getMaxDamage() < 0.15 시 경고. < 0.05 시 사용 중지+교체
- **상수**: DURABILITY_WARN_RATIO = 0.15, DURABILITY_STOP_RATIO = 0.05, DURABILITY_CHECK_INTERVAL = 200
- **의존**: 없음

### 077. UtilityTaskController — 횃불 재고 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: manageTorchStock() — 횃불 수량 < 32이면 석탄+막대기 보유 시 CraftingTaskController에 제작 요청. 없으면 상자에서 인출
- **상수**: TORCH_MIN_STOCK = 32
- **의존**: 061

### 078. UtilityTaskController — 리스폰 포인트 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: manageRespawnPoint() — 침대 위치 추적. 6000틱마다 침대 블록 존재 확인(world.getBlockState). 파괴 시 새 침대 탐색 태스크
- **상수**: RESPAWN_CHECK_INTERVAL = 6000
- **의존**: 063

### 079. UtilityTaskController — 유틸리티 이벤트 발행
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: emitUtilityEvent(String type, Map<String,Object> data) — 횃불 설치/수면/화로 사용/낚시 등 이벤트 발행
- **상수**: 없음
- **의존**: 없음

### 080. UtilityTaskController — 유틸리티 NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: writeUtilityNbt(NbtCompound) / readUtilityNbt(NbtCompound) — 상자 라벨, 횃불 설치 위치, 수면 기록, 화로 사용 기록 NBT 저장/로드
- **상수**: NBT_KEY_UTILITY = "utility_data"
- **의존**: 없음

### 081. UtilityTaskController — 유틸리티 통계
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: getUtilityStats() — 횃불 설치 수, 화로 사용 횟수, 낚시 횟수, 수면 횟수 등 통계 Map 반환
- **상수**: STATS_UPDATE_INTERVAL = 2400
- **의존**: 080

### 082. UtilityTaskController — 유틸리티 ContextResolver 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: getUtilityContextForDialogue() — 현재 유틸리티 상태, 횃불 재고, 도구 내구도 등을 String 맵 반환
- **상수**: 없음
- **의존**: 081

### 083. UtilityTaskController — 유틸리티 에러 공통 핸들러
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: handleUtilityError(String operation, Exception e) — 모든 유틸리티 상호작용의 공통 에러 처리. 블록 파괴됨/접근 불가/아이템 부족. 3회 재시도 후 포기
- **상수**: MAX_UTILITY_RETRIES = 3, RETRY_DELAY_TICKS = 60
- **의존**: 없음

### 084. UtilityTaskController — 인챈트 테이블 사용
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: executeEnchant(BlockPos tablePos, ItemStack target) — 인챈트 테이블 접근+상호작용. 주변 책장 수 계산. 라피스 라줄리 확인. 최적 인챈트 옵션 선택
- **상수**: ENCHANT_TABLE_SCAN_RADIUS = 32.0, LAPIS_MIN = 3
- **의존**: 없음

### 085. UtilityTaskController — 양조기 사용
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: executeBrewing(BlockPos brewPos, Item ingredient) — BrewingStandBlockEntity에 물병+재료+블레이즈 가루 배치. 400틱 대기. 포션 수집
- **상수**: BREWING_TIME_TICKS = 400, BREWING_SCAN_RADIUS = 32.0
- **의존**: 없음

### 086. UtilityTaskController — 모루 수리/합치기
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: executeAnvilRepair(BlockPos anvilPos, ItemStack damaged, ItemStack material) — 모루 접근+상호작용. 수리 비용(경험치) 확인. 실행
- **상수**: ANVIL_SCAN_RADIUS = 16.0, MAX_REPAIR_COST = 30
- **의존**: 없음

### 087. UtilityTaskController — 숫돌/대장간 테이블/석재 절단기 사용
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: useGrindstone(BlockPos), useSmithingTable(BlockPos), useStonecutter(BlockPos) — 각 작업대 접근+상호작용. 인챈트 제거/네더라이트 업그레이드/돌 가공
- **상수**: WORKSTATION_SCAN_RADIUS = 16.0
- **의존**: 없음

### 088. UtilityTaskController — 유틸리티 건강 체크
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: performUtilityHealthCheck() — 상자 라벨 유효성, 횃불 위치 블록 유효성, 도구 상태 정합성 검사. 6000틱마다
- **상수**: UTILITY_HEALTH_CHECK_INTERVAL = 6000
- **의존**: 080

### 089. UtilityTaskController — 유틸리티 감정 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: updateUtilityEmotion(String eventType) — 좋은 인챈트 획득→EXCITED, 도구 파손→SAD, 낚시 보물→SURPRISED. 감정 status code
- **상수**: 없음
- **의존**: 079

### 090. UtilityTaskController — 유틸리티 실행 틱 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: tick() 메서드 내에 유틸리티 실행 파이프라인 연결. tickUtility() 내부 메서드에서 autoTorch+durabilityCheck+sleepCheck+fishCheck 호출
- **상수**: UTILITY_TICK_INTERVAL = 10
- **의존**: 062, 076, 083, 088

---

## D. 농업 리얼리즘 — 수확/파종/관개 강화 (091-120)

### D 진행 체크
- [x] 091. FarmingTaskController — 수확 시 swingHand 애니메이션
- [x] 092. FarmingTaskController — 수확 시 블록 파괴 이펙트
- [x] 093. FarmingTaskController — 파종 시 swingHand + 사운드
- [x] 094. FarmingTaskController — 관개 상태 확인 메서드
- [x] 095. FarmingTaskController — 수원 보충 실행
- [x] 096. FarmingTaskController — 성숙 작물만 수확 필터
- [x] 097. FarmingTaskController — 수확 후 자동 재파종 강화
- [x] 098. FarmingTaskController — 수확 드롭 아이템 수집
- [x] 099. FarmingTaskController — 수박/호박 줄기 보호 수확
- [x] 100. FarmingTaskController — 사탕수수/선인장/대나무 높이 수확
- [x] 101. FarmingTaskController — 네더 와트 수확/파종
- [x] 102. FarmingTaskController — 코코아 콩 수확/파종
- [x] 103. FarmingTaskController — 밭 경작 실행 (괭이 사용)
- [x] 104. FarmingTaskController — 뼛가루 사용 실행
- [x] 105. FarmingTaskController — 울타리 점검 실행
- [x] 106. FarmingTaskController — 농장 조명 관리
- [x] 107. FarmingTaskController — 수확물 자동 저장
- [x] 108. FarmingTaskController — 농업 날씨 대응
- [x] 109. FarmingTaskController — 동물 먹이용 작물 분리
- [x] 110. FarmingTaskController — 거래용 작물 비축
- [x] 111. FarmingTaskController — 농업 통계 수집
- [x] 112. FarmingTaskController — 농업 이벤트 발행
- [x] 113. FarmingTaskController — 농업 감정 연동
- [x] 114. FarmingTaskController — 농업 NBT 직렬화
- [x] 115. FarmingTaskController — 농업 ContextResolver 연동
- [x] 116. FarmingTaskController — 씨앗 재고 관리
- [x] 117. FarmingTaskController — 농업 건강 체크
- [x] 118. FarmingTaskController — 자동 수확 루틴
- [x] 119. FarmingTaskController — 농업 에러 핸들러
- [x] 120. FarmingTaskController — 농업 실행 틱 배선

### 091. FarmingTaskController — 수확 시 swingHand 애니메이션
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: 수확 메서드에 companion.swingHand(Hand.MAIN_HAND) 호출 추가. 블록 파괴 전 매번 실행
- **상수**: 없음
- **의존**: 없음

### 092. FarmingTaskController — 수확 시 블록 파괴 이펙트
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: 수확 시 world.setBlockBreakingInfo(companion.getId(), pos, progress) 호출. 0→9 단계 진행. 완료 시 world.breakBlock(pos, true)
- **상수**: HARVEST_BREAK_STAGES = 10, HARVEST_TICKS_PER_STAGE = 2
- **의존**: 091

### 093. FarmingTaskController — 파종 시 swingHand + 사운드
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: 파종 메서드에 swingHand + world.playSound(null, pos, SoundEvents.ITEM_CROP_PLANT, SoundCategory.BLOCKS) 호출 추가
- **상수**: PLANT_DELAY_PER_BLOCK_TICKS = 10
- **의존**: 없음

### 094. FarmingTaskController — 관개 상태 확인 메서드
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: checkIrrigation(BlockPos farmlandPos) — FarmlandBlock의 moisture 프로퍼티 확인(getProperties에서 "moisture" IntProperty). 건조(moisture==0) 목록 생성
- **상수**: IRRIGATION_CHECK_INTERVAL = 400
- **의존**: 없음

### 095. FarmingTaskController — 수원 보충 실행
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: placeIrrigationWater(BlockPos dryArea) — 건조 지역 중심에 물 양동이로 수원 설치(4블록 간격 최적). world.setBlockState(waterPos, Blocks.WATER.getDefaultState())
- **상수**: WATER_SPACING = 4
- **의존**: 094

### 096. FarmingTaskController — 성숙 작물만 수확 필터
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: isCropMature(BlockPos) — CropBlock.getAge(state) == CropBlock.getMaxAge() 확인. 미성숙 작물 수확 방지 로직 강화
- **상수**: 없음
- **의존**: 없음

### 097. FarmingTaskController — 수확 후 자동 재파종 강화
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: autoReplant(BlockPos, BlockState harvested) — 수확 직후 같은 위치에 재파종. 밀→밀씨앗, 당근→당근, 감자→감자. 씨앗 부족 시 스킵 로그
- **상수**: REPLANT_DELAY_TICKS = 5
- **의존**: 096

### 098. FarmingTaskController — 수확 드롭 아이템 수집
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: collectHarvestDrops(BlockPos center) — 수확 후 반경 4블록 내 ItemEntity 스캔. 작물/씨앗 아이템 자동 수집. 60틱 타임아웃
- **상수**: HARVEST_DROP_RADIUS = 4.0, COLLECT_TIMEOUT_TICKS = 60
- **의존**: 092

### 099. FarmingTaskController — 수박/호박 줄기 보호 수확
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: harvestGourd(BlockPos gourdPos) — 수박/호박 블록만 파괴. 줄기(StemBlock/AttachedStemBlock) 보호. 줄기 옆 열매만 수확
- **상수**: 없음
- **의존**: 096

### 100. FarmingTaskController — 사탕수수/선인장/대나무 높이 수확
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: harvestTallCrop(BlockPos base, int keepHeight) — 아래에서 keepHeight(1) 블록 유지, 위 블록만 파괴. 사탕수수/선인장 뿌리 보존
- **상수**: SUGARCANE_KEEP_HEIGHT = 1, CACTUS_KEEP_HEIGHT = 1, BAMBOO_KEEP_HEIGHT = 1
- **의존**: 없음

### 101. FarmingTaskController — 네더 와트 수확/파종
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: harvestNetherWart(BlockPos) — 소울 샌드 위 네더 와트 age==3 확인. 수확 후 재파종. 네더 환경 감지
- **상수**: NETHER_WART_MAX_AGE = 3
- **의존**: 096

### 102. FarmingTaskController — 코코아 콩 수확/파종
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: harvestCocoa(BlockPos) — 정글 나무 옆면 코코아 age==2 확인. 수확 후 재파종. 나무 방향(facing) 유지
- **상수**: COCOA_MAX_AGE = 2
- **의존**: 096

### 103. FarmingTaskController — 밭 경작 실행 (괭이 사용)
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: tillSoil(BlockPos dirtPos) — 괭이 인벤 확인+장착. companion.interact로 흙→경작지 변환. swingHand. 1틱 1블록 페이스
- **상수**: TILL_DELAY_PER_BLOCK_TICKS = 10
- **의존**: 없음

### 104. FarmingTaskController — 뼛가루 사용 실행
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: useBoneMeal(BlockPos cropPos) — Items.BONE_MEAL 메인 핸드 장착. companion.interact로 작물에 사용. 성장 촉진. 뼛가루 1개 소모
- **상수**: BONE_MEAL_RESERVE = 8
- **의존**: 096

### 105. FarmingTaskController — 울타리 점검 실행
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: checkFarmFence(BlockPos farmCenter, int radius) — 농장 경계 스캔. 울타리 빈곳(gap) 감지. 울타리 재료 보유 시 world.setBlockState로 설치
- **상수**: FENCE_CHECK_INTERVAL = 600
- **의존**: 없음

### 106. FarmingTaskController — 농장 조명 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: manageFarmLighting(BlockPos farmCenter) — 농장 내 밝기 7 미만 블록 탐색. 횃불 설치 위치 계산(6블록 간격). placeTorch 호출
- **상수**: MIN_FARM_LIGHT = 7, FARM_TORCH_SPACING = 6
- **의존**: 061

### 107. FarmingTaskController — 수확물 자동 저장
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: autoStoreHarvest() — 인벤 작물 수량 > 32 시 근처 상자 탐색+저장. 작물 종류별 상자 분류 시도. UtilityTaskController.depositToChest() 호출
- **상수**: AUTO_STORE_THRESHOLD = 32, STORAGE_CHEST_RANGE = 32.0
- **의존**: 070

### 108. FarmingTaskController — 농업 날씨 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: handleFarmWeather() — world.isRaining() 시 관개 스킵. world.isThundering() 시 농장 방어 우선. 건조 시 관개 긴급
- **상수**: 없음
- **의존**: 094

### 109. FarmingTaskController — 동물 먹이용 작물 분리
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: reserveAnimalFeed() — 밀/당근/씨앗 각 32개를 동물 먹이용으로 비축. 비축 초과분만 거래/저장에 사용
- **상수**: ANIMAL_FEED_RESERVE = 32
- **의존**: 107

### 110. FarmingTaskController — 거래용 작물 비축
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: reserveTradeCrops() — 식량+동물 먹이 확보 후 잉여 작물을 거래용으로 비축. 목표 비축량 64개
- **상수**: TRADE_CROP_RESERVE = 64
- **의존**: 109

### 111. FarmingTaskController — 농업 통계 수집
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: getFarmStats() — 총 수확량, 작물별 수확 횟수, 밭 수, 관개 상태를 Map으로 반환
- **상수**: FARM_STATS_INTERVAL = 2400
- **의존**: 없음

### 112. FarmingTaskController — 농업 이벤트 발행
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: emitFarmEvent(String type, Map<String,Object> data) — 파종/수확/관개/확장 이벤트 발행
- **상수**: 없음
- **의존**: 없음

### 113. FarmingTaskController — 농업 감정 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: updateFarmEmotion(String eventType, int quantity) — 대풍작(64+)→HAPPY, 작물 전멸→SAD, 첫 수확→PROUD. 감정 status code
- **상수**: BUMPER_HARVEST_THRESHOLD = 64
- **의존**: 112

### 114. FarmingTaskController — 농업 NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: writeFarmNbt(NbtCompound) / readFarmNbt(NbtCompound) — 밭 위치, 작물 기록, 수확 히스토리, 관개 맵 NBT 저장/로드
- **상수**: NBT_KEY_FARMING = "farming_data"
- **의존**: 111

### 115. FarmingTaskController — 농업 ContextResolver 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: getFarmContextForDialogue() — 현재 농업 상태, 성숙 비율, 밭 수, 최근 수확량을 String 맵 반환
- **상수**: 없음
- **의존**: 111

### 116. FarmingTaskController — 씨앗 재고 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: manageSeedStock() — 씨앗 종류별 인벤 수량 확인. < 16이면 잔디 파괴(씨앗 드롭) 또는 상자 인출 태스크 생성
- **상수**: SEED_MIN_STOCK = 16
- **의존**: 097

### 117. FarmingTaskController — 농업 건강 체크
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: performFarmHealthCheck() — 밭 등록 블록 유효성(아직 경작지인지), 관개 상태, 통계 정합성 검사. 6000틱마다
- **상수**: FARM_HEALTH_CHECK_INTERVAL = 6000
- **의존**: 114

### 118. FarmingTaskController — 자동 수확 루틴
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: autoHarvestRoutine() — 성숙 작물 비율 > 0.7 시 자동 시작. 밭 전체 순회: 수확→재파종→저장. 완료 후 DONE status code
- **상수**: AUTO_HARVEST_TRIGGER_RATIO = 0.7
- **의존**: 092, 097, 107

### 119. FarmingTaskController — 농업 에러 핸들러
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: handleFarmError(String operation, Exception e) — 수확/파종/관개 공통 에러 처리. 블록 변경됨/인벤 가득 참/도구 없음. 3회 재시도 후 포기
- **상수**: MAX_FARM_RETRIES = 3
- **의존**: 없음

### 120. FarmingTaskController — 농업 실행 틱 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: tick() 메서드 내에 농업 리얼리즘 파이프라인 연결. tickFarming() 내부에서 irrigationCheck+autoHarvest+seedStock+statsUpdate 호출
- **상수**: FARMING_TICK_INTERVAL = 20
- **의존**: 094, 118, 116, 111

---

## E. 거래 리얼리즘 — 가격 추적 / 전략 / 마을 기억 (121-150)

### E 진행 체크
- [x] 121. TradeTaskController — 마을 위치 POI 영구 저장
- [x] 122. TradeTaskController — 마을 방문 루틴 (재방문 스케줄)
- [x] 123. TradeTaskController — 마을 간 가격 비교
- [x] 124. TradeTaskController — 에메랄드 비상 비축 관리
- [x] 125. TradeTaskController — 에메랄드 투자 판단
- [x] 126. TradeTaskController — 거래 아이템 자동 생산 루프
- [x] 127. TradeTaskController — 주민 보호 행동
- [x] 128. TradeTaskController — 습격(Raid) 감지 + 대응
- [x] 129. TradeTaskController — 주민 직업 할당 유도
- [x] 130. TradeTaskController — 거래 대안 비교 (거래 vs 직접 수집)
- [x] 131. TradeTaskController — 거래 자동화 레벨 시스템
- [x] 132. TradeTaskController — 거래 성격(PersonalityType) 연동
- [x] 133. TradeTaskController — 거래 보고서 생성
- [x] 134. TradeTaskController — 거래 아이템 가치 데이터베이스
- [x] 135. TradeTaskController — 대량 거래 최적화
- [x] 136. TradeTaskController — 거래 기회 알림
- [x] 137. TradeTaskController — 거래 히스토리 필터 검색
- [x] 138. TradeTaskController — 피글린 물물교환 결과 분석
- [x] 139. TradeTaskController — 거래 목표 연동
- [x] 140. TradeTaskController — 거래 안전 체크 (사기 방지)
- [x] 141. TradeTaskController — 주민 기분(가격 영향) 추적
- [x] 142. TradeTaskController — 주민 이동 방지 관리
- [x] 143. TradeTaskController — 거래 계절성 전략
- [x] 144. TradeTaskController — 거래 학습 연동
- [x] 145. TradeTaskController — 거래 예산 시스템
- [x] 146. TradeTaskController — 주민 레벨업 투자
- [x] 147. TradeTaskController — 거래 디버그 로깅
- [x] 148. TradeTaskController — 거래 리셋
- [x] 149. TradeTaskController — 거래 실패 복구 전략
- [x] 150. TradeTaskController — 거래 리얼리즘 틱 배선

### 121. TradeTaskController — 마을 위치 POI 영구 저장
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: saveVillageLocation(BlockPos villageCenter, int villagerCount) — MemorySystem.addPointOfInterest()로 마을 위치+규모 영구 저장. 최대 10개 마을 기억
- **상수**: VILLAGE_MEMORY_MAX = 10
- **의존**: 021

### 122. TradeTaskController — 마을 방문 루틴 (재방문 스케줄)
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: scheduleVillageVisit() — 최근 방문일 추적. 재입고 대기(2일=48000틱) 후 재방문 가능. 일일 루틴에 통합
- **상수**: RESTOCK_WAIT_TICKS = 48000, VILLAGE_VISIT_INTERVAL_TICKS = 72000
- **의존**: 121

### 123. TradePriceHistory — 마을 간 가격 비교
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradePriceHistory.java
- **작업**: compareVillagePrices(Identifier item) — 기록된 마을별 가격 비교. 최저가 마을+위치 반환. 이동 비용 대비 절약 금액 계산
- **상수**: MIN_VILLAGES_FOR_COMPARE = 2
- **의존**: 011, 121

### 124. TradeTaskController — 에메랄드 비상 비축 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: manageEmeraldReserve() — 에메랄드 16개 이하이면 거래에 사용하지 않음. 비축 초과분만 거래. 비축 부족 시 경고 status code
- **상수**: EMERALD_RESERVE_MIN = 16
- **의존**: 010

### 125. TradeTaskController — 에메랄드 투자 판단
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: evaluateInvestment(TradeOffer) — 잉여 에메랄드로 인챈트 책/다이아 장비 구매 판단. 투자 수익률(ROI) 계산. 0.2 이상이면 구매 추천
- **상수**: INVESTMENT_THRESHOLD = 32, MIN_ROI = 0.2
- **의존**: 124

### 126. TradeTaskController — 거래 아이템 자동 생산 루프
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: autoProduceTradeGoods() — 거래용 아이템(밀/종이/철괴) 재고 확인. 부족 시 농업→수확→가공→저장→거래 체인 태스크 생성
- **상수**: PRODUCTION_CHECK_INTERVAL = 2400
- **의존**: 110

### 127. TradeTaskController — 주민 보호 행동
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: protectVillager(VillagerEntity) — 거래 대상 주민 근처 16블록 내 적대 몹 감지 시 전투 모드. CombatController에 타겟 전달. 주민 사망 방지 우선
- **상수**: VILLAGER_PROTECT_RADIUS = 16.0, PROTECT_PRIORITY = 0.85
- **의존**: 없음

### 128. TradeTaskController — 습격(Raid) 감지 + 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: detectRaid() — 마을 내 Raid 이벤트 감지. 약탈자 처치 우선. 거래 일시 중단. 습격 종료 후 재개
- **상수**: RAID_DETECT_RANGE = 48.0, RAID_DEFENSE_PRIORITY = 0.95
- **의존**: 127

### 129. TradeTaskController — 주민 직업 할당 유도
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: assignVillagerProfession(VillagerEntity, VillagerProfession target) — 무직 주민 근처에 직업 블록 설치. world.setBlockState(nearPos, jobSiteBlock). 원하는 직업 부여
- **상수**: JOB_SITE_PLACE_RANGE = 3.0
- **의존**: 없음

### 130. TradeTaskController — 거래 대안 비교 (거래 vs 직접 수집)
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: compareTradeVsCollect(Item targetItem) — 거래로 획득 비용 vs 직접 수집/제작 비용 비교. 더 효율적인 방법 추천
- **상수**: ALTERNATIVE_CHECK_DEPTH = 3
- **의존**: 013

### 131. TradeTaskController — 거래 자동화 레벨 시스템
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: setTradeAutomationLevel(int level) — 레벨 1=수동, 2=제안만, 3=간단 자동(농부 거래만), 4=완전 자동. CompanionBehaviorSettings 연동
- **상수**: TRADE_AUTO_MIN = 2, TRADE_FULL_AUTO = 4
- **의존**: 006

### 132. TradeTaskController — 거래 성격(PersonalityType) 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: applyPersonalityToTrade() — PersonalityType에 따른 거래 스타일. GATHERER→적극적(거래 빈도 UP), WARRIOR→무기 구매 우선, BUILDER→건축 자재 우선
- **상수**: GATHERER_TRADE_BONUS = 0.2
- **의존**: 013

### 133. TradeTaskController — 거래 보고서 생성
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: generateTradeReport() — 주간 거래 요약. 총 거래액, 순이익, 최고 거래, 방문 마을 수, 주민 레벨업 현황. status code 발행
- **상수**: WEEKLY_REPORT_INTERVAL_TICKS = 168000
- **의존**: 027

### 134. TradeTaskController — 거래 아이템 가치 데이터베이스
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: updateItemValueMap() — 모든 거래 가능 아이템의 에메랄드 기준 가치 맵 동적 갱신. 거래 히스토리 기반. 6000틱마다 업데이트
- **상수**: VALUE_DB_UPDATE_INTERVAL = 6000
- **의존**: 011

### 135. TradeTaskController — 대량 거래 최적화
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: optimizeBatchTrade(TradeOffer, int maxTimes) — 같은 오퍼 반복 거래 시 인벤 공간/자원 한도 내 최대 거래 횟수 계산. 일괄 실행
- **상수**: BATCH_MAX_SIZE = 12
- **의존**: 002, 003

### 136. TradeTaskController — 거래 기회 알림
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: detectTradeOpportunity() — 특별히 유리한 거래(이익률 > 0.3) 감지 시 이벤트 발행. 할인/신규 오퍼/레어 아이템
- **상수**: OPPORTUNITY_THRESHOLD = 0.3
- **의존**: 013

### 137. TradeTaskController — 거래 히스토리 필터 검색
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: searchTradeHistory(Predicate<TradeRecord> filter) — 거래 기록 필터 검색. 주민별/아이템별/기간별 조회. 최대 50건
- **상수**: HISTORY_SEARCH_MAX = 50
- **의존**: 023

### 138. TradeTaskController — 피글린 물물교환 결과 분석
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: analyzePiglinBarterResult(List<ItemStack> received) — 피글린 교환 결과 아이템 가치 평가. 유용/쓸모없음 분류. 다음 교환 판단
- **상수**: 없음
- **의존**: 024

### 139. TradeTaskController — 거래 목표 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: setTradeGoal(String goalType, int target) — 장기 목표(에메랄드 100개 저축/인챈트 책 확보)와 거래 전략 연동. 목표 달성 필요 거래 우선
- **상수**: GOAL_TRADE_BONUS = 0.3
- **의존**: 013

### 140. TradeTaskController — 거래 안전 체크 (사기 방지)
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: isScam(TradeOffer) — 비정상적으로 비싼 거래 감지. 입력 가치/출력 가치 > 3.0 이면 거부. 의심 거래 경고
- **상수**: SCAM_RATIO_THRESHOLD = 3.0
- **의존**: 013

### 141. TradeTaskController — 주민 기분(가격 영향) 추적
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: trackVillagerMood(VillagerEntity) — 습격 방어 후 할인, 과다 거래 시 가격 인상 등 주민 가격 변동 요소 추적. 600틱마다
- **상수**: MOOD_CHECK_INTERVAL = 600
- **의존**: 011

### 142. TradeTaskController — 주민 이동 방지 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: preventVillagerWander(VillagerEntity) — 거래 대상 주민이 16블록 이상 이동하지 않도록 관찰. 멀어지면 재접근. 필요 시 보트 탑승 제안
- **상수**: VILLAGER_WANDER_LIMIT = 16.0
- **의존**: 007

### 143. TradeTaskController — 거래 계절성 전략
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: adjustSeasonalStrategy(long gameDays) — 초기(7일)=기본 거래, 중기(21일)=효율 거래, 후기=투자 거래. 게임 진행도에 따른 전략 전환
- **상수**: EARLY_GAME_DAYS = 7, MID_GAME_DAYS = 21
- **의존**: 013

### 144. TradeTaskController — 거래 학습 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: learnFromTradeResult(TradeRecord record) — 이익 거래 패턴 강화, 손실 거래 패턴 약화. PlayerFeedbackLearning에 경험 전달
- **상수**: TRADE_LEARN_RATE = 0.1
- **의존**: 023

### 145. TradeTaskController — 거래 예산 시스템
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: setSessionBudget(int maxEmeralds) — 세션별 거래 예산 한도 설정. 예산 초과 시 거래 중단. 비상 에메랄드(8개) 보호
- **상수**: DEFAULT_SESSION_BUDGET = 32, EMERGENCY_RESERVE = 8
- **의존**: 124

### 146. TradeTaskController — 주민 레벨업 투자
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: investInLevelUp(VillagerEntity) — 주민 경험치 채우기 위한 의도적 거래. 레벨업 후 해금 오퍼 가치 평가. 투자 대비 수익(ROI) > 0.3이면 실행
- **상수**: LEVELUP_INVESTMENT_MAX = 20, LEVELUP_ROI_THRESHOLD = 0.3
- **의존**: 020

### 147. TradeTaskController — 거래 디버그 로깅
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: logTradeDebug(String phase, String detail) — 거래 과정 상세 로깅. 주민 탐색/접근/오퍼 스캔/실행/결과 각 단계. LOGGER.debug() 사용
- **상수**: 없음
- **의존**: 없음

### 148. TradeTaskController — 거래 리셋
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: resetTradeData(boolean keepLocations) — 캐시/히스토리/블랙리스트/통계 초기화. keepLocations=true면 마을 위치 기억 유지
- **상수**: 없음
- **의존**: 023

### 149. TradeTaskController — 거래 실패 복구 전략
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: recoverFromTradeFailure(String failureType) — 주민 사망→다른 주민 탐색, 마을 파괴→다른 마을 방문, 자원 부족→수집 태스크 생성. 3단계 복구 깊이
- **상수**: RECOVERY_DEPTH = 3
- **의존**: 022

### 150. TradeTaskController — 거래 리얼리즘 틱 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: tickTradeRealism() — 마을 방문 루틴+가격 추적+전략 실행+건강 체크를 틱 루프에 연결. tick()에서 40틱 간격 호출
- **상수**: TRADE_REALISM_TICK_INTERVAL = 40
- **의존**: 122, 134, 143, 029

---

## F. 생존 자동화 — 자동 식사 / 비상 대응 / 장비 관리 (151-180)

### F 진행 체크
- [x] 151. UtilityTaskController — 자동 음식 섭취
- [x] 152. UtilityTaskController — 식량 비축 모니터링
- [x] 153. UtilityTaskController — 음식 조리 자동화
- [x] 154. UtilityTaskController — 체력 위급 시 포션 자동 사용
- [x] 155. UtilityTaskController — 불사의 토템 오프핸드 자동 장착
- [x] 156. UtilityTaskController — 위험 대응: 도주
- [x] 157. UtilityTaskController — 위험 대응: 물양동이 낙하 방지
- [x] 158. UtilityTaskController — 위험 대응: 방패 사용
- [x] 159. UtilityTaskController — 위험 대응: 화재/용암/독 대응
- [x] 160. UtilityTaskController — 위험 대응: 질식/공허 탈출
- [x] 161. UtilityTaskController — 생존 우선순위 매트릭스
- [x] 162. UtilityTaskController — 야간 루틴: 문 닫기+조명+수면
- [x] 163. UtilityTaskController — 야간 경계 시스템
- [x] 164. UtilityTaskController — 탐험 전 장비 체크리스트
- [x] 165. UtilityTaskController — 비상 식량 제작
- [x] 166. UtilityTaskController — 양동이/화살 재고 관리
- [x] 167. UtilityTaskController — 생존 이벤트 발행
- [x] 168. UtilityTaskController — 생존 감정 연동
- [x] 169. UtilityTaskController — 생존 학습 연동
- [x] 170. UtilityTaskController — 생존 NBT 직렬화
- [x] 171. UtilityTaskController — 생존 통계
- [x] 172. UtilityTaskController — 생존 목표 연동
- [x] 173. UtilityTaskController — 추락 방지 (절벽 감지)
- [x] 174. UtilityTaskController — 수중 산소 관리
- [x] 175. UtilityTaskController — 동결 대응 (분말 눈)
- [x] 176. UtilityTaskController — 치유 포션 비상 비축
- [x] 177. UtilityTaskController — 생존 루틴 연동
- [x] 178. UtilityTaskController — 생존 디버그 로깅
- [x] 179. UtilityTaskController — 생존 건강 체크
- [x] 180. UtilityTaskController — 생존 자동화 틱 배선

### 151. UtilityTaskController — 자동 음식 섭취
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: autoEat() — companion.getHungerManager().getFoodLevel() < 14 시 인벤에서 최적 음식 선택(포만감/비축량 균형). 메인 핸드 장착+useItem. 32틱 섭취 시간
- **상수**: HUNGER_EAT_THRESHOLD = 14, EAT_DURATION_TICKS = 32
- **의존**: 없음

### 152. UtilityTaskController — 식량 비축 모니터링
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: monitorFoodStock() — 인벤 내 음식 아이템 총량 400틱마다 확인. < 16이면 확보 태스크 생성. < 4이면 CRITICAL 경고
- **상수**: FOOD_CHECK_INTERVAL = 400, FOOD_LOW = 16, FOOD_CRITICAL = 4
- **의존**: 없음

### 153. UtilityTaskController — 음식 조리 자동화
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: autoCookFood() — 생고기/생감자 인벤에 8개 이상이면 화로/모닥불 탐색+조리. 조리된 음식이 포만감 높음
- **상수**: RAW_FOOD_COOK_THRESHOLD = 8
- **의존**: 067, 073

### 154. UtilityTaskController — 체력 위급 시 포션 자동 사용
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: emergencyPotionUse() — companion.getHealth()/companion.getMaxHealth() < 0.25 시 즉시 치유 포션(INSTANT_HEALTH) 인벤에서 사용. 없으면 황금 사과
- **상수**: EMERGENCY_HEALTH_RATIO = 0.25
- **의존**: 없음

### 155. UtilityTaskController — 불사의 토템 오프핸드 자동 장착
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: autoEquipTotem() — 인벤에 Items.TOTEM_OF_UNDYING 발견 시 오프핸드(EquipmentSlot.OFFHAND)에 자동 장착. 사용(소모) 시 알림
- **상수**: 없음
- **의존**: 없음

### 156. UtilityTaskController — 위험 대응: 도주
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: executeFlee() — 체력 30% 미만 + 적대 몹 8블록 이내 시 반대 방향 스프린트. 안전 지점(밝고 지붕)까지 이동
- **상수**: FLEE_HEALTH_RATIO = 0.3, FLEE_MOB_RANGE = 8.0, FLEE_SPEED = 1.3
- **의존**: 없음

### 157. UtilityTaskController — 위험 대응: 물양동이 낙하 방지
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: waterBucketClutch() — 4블록 이상 낙하 감지(velocity.y < -0.5 + 아래 공기 블록). 착지 직전 물 양동이 사용. 착지 후 물 회수
- **상수**: FALL_HEIGHT_THRESHOLD = 4.0
- **의존**: 069

### 158. UtilityTaskController — 위험 대응: 방패 사용
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: raiseShield() — 원거리 공격(화살/파이어볼) ProjectileEntity 8블록 이내 감지 시 오프핸드 방패 들기(useItem). 40틱 방어 유지
- **상수**: SHIELD_RAISE_DISTANCE = 8.0, SHIELD_DURATION_TICKS = 40
- **의존**: 없음

### 159. UtilityTaskController — 위험 대응: 화재/용암/독 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: handleStatusEmergency() — 불 붙음→물 탐색/스프린트, 용암→가장자리 이동+내화 포션, 독/위더→우유 양동이 사용. StatusEffects 확인
- **상수**: FIRE_RESPONSE_PRIORITY = 0.95
- **의존**: 069, 154

### 160. UtilityTaskController — 위험 대응: 질식/공허 탈출
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: handleSuffocationOrVoid() — 블록 안 끼임(눈높이 블록 solid) → 위로 파기. Y < 0 → 엔더 펄 긴급 투척. 산소 < 50 → 수면 상승
- **상수**: VOID_Y_THRESHOLD = 0.0, AIR_LOW_THRESHOLD = 50
- **의존**: 없음

### 161. UtilityTaskController — 생존 우선순위 매트릭스
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: evaluateSurvivalPriority() — 여러 위험 동시 발생 시 우선순위 결정. 용암(10)>추락(9)>몹(7)>독(5)>배고픔(3). 가장 긴급한 것 먼저 대응
- **상수**: P_LAVA = 10.0, P_FALL = 9.0, P_MOB = 7.0, P_POISON = 5.0, P_HUNGER = 3.0
- **의존**: 156-160

### 162. UtilityTaskController — 야간 루틴: 문 닫기+조명+수면
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: nightRoutine() — 밤(worldTime > 13000) 감지 시 시퀀스: 대피소 문 닫기→내부 조명 확인→침대 탐색→수면 시도
- **상수**: NIGHT_START_TIME = 13000
- **의존**: 063, 064, 062

### 163. UtilityTaskController — 야간 경계 시스템
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: nightWatch() — 밤에 대피소 내에서 60틱마다 외부 16블록 적대 몹 스캔. 위험 감지 시 경고 이벤트. 문 파괴 시도 대응
- **상수**: NIGHT_SCAN_INTERVAL = 60, NIGHT_WATCH_RADIUS = 16.0
- **의존**: 없음

### 164. UtilityTaskController — 탐험 전 장비 체크리스트
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: checkExplorationKit() — 탐험 태스크 시작 전 필수 장비 확인. 식량 >= 16, 횃불 >= 32, 양동이 >= 1, 무기. 부족 시 보충 후 출발
- **상수**: KIT_FOOD = 16, KIT_TORCHES = 32, KIT_BUCKETS = 1
- **의존**: 077

### 165. UtilityTaskController — 비상 식량 제작
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: craftEmergencyFood() — 식량 위급 시 주변 자원 활용. 잔디 파괴→씨앗, 나무잎→사과, 생선 확보→조리. 최소 생존 식량 확보
- **상수**: EMERGENCY_FOOD_PRIORITY = 0.85
- **의존**: 152

### 166. UtilityTaskController — 양동이/화살 재고 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: manageConsumableStock() — 빈 양동이 최소 1개(철괴 3개로 제작). 활 보유 시 화살 최소 16개(부싯돌+막대기+깃털 제작). 부족 시 태스크 생성
- **상수**: BUCKET_MIN = 1, ARROW_MIN = 16
- **의존**: 없음

### 167. UtilityTaskController — 생존 이벤트 발행
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: emitSurvivalEvent(String type, Map<String,Object> data) — 위험 감지/대응/회복/사망 이벤트 발행. 학습/감정/보고 시스템 구독
- **상수**: 없음
- **의존**: 161

### 168. UtilityTaskController — 생존 감정 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: updateSurvivalEmotion(String eventType) — 위험 회피 성공→RELIEVED, 근소 생존(체력 10% 이하 복구)→EXCITED, 반복 위험→AFRAID
- **상수**: NARROW_ESCAPE_RATIO = 0.1
- **의존**: 167

### 169. UtilityTaskController — 생존 학습 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: learnFromSurvival(String situation, boolean survived) — 생존 경험을 PlayerFeedbackLearning에 전달. 위험 회피 전략 강화/약화
- **상수**: SURVIVAL_LEARN_RATE = 0.2
- **의존**: 167

### 170. UtilityTaskController — 생존 NBT 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: writeSurvivalNbt(NbtCompound) / readSurvivalNbt(NbtCompound) — 위험 기록, 비상 재고 상태, 학습된 위험 위치를 NBT 저장/로드
- **상수**: NBT_KEY_SURVIVAL = "survival_data"
- **의존**: 169

### 171. UtilityTaskController — 생존 통계
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: getSurvivalStats() — 위험 조우 횟수, 생존 성공률, 사용 소모품, 가장 빈번한 위험 유형 Map 반환
- **상수**: SURVIVAL_STATS_INTERVAL = 12000
- **의존**: 170

### 172. UtilityTaskController — 생존 목표 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: createSurvivalGoal(int deathCount) — 반복 사망(3회+) 시 생존 장기 목표 자동 생성. 더 좋은 갑옷/포션 비축/안전 기지 건설
- **상수**: DEATH_GOAL_TRIGGER = 3
- **의존**: 171

### 173. UtilityTaskController — 추락 방지 (절벽 감지)
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: detectCliff() — 이동 방향 2블록 앞 3블록 이상 낙차 감지. 감지 시 정지+안전 경로 탐색. 패스파인딩 우회
- **상수**: CLIFF_SCAN_RANGE = 2.0, CLIFF_HEIGHT = 3.0
- **의존**: 없음

### 174. UtilityTaskController — 수중 산소 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: manageAir() — 수중 활동 시 companion.getAir() 모니터링. < 50이면 수면 상승. 소울 샌드 기포 탐색(BubbleColumnBlock)
- **상수**: AIR_WARNING = 50
- **의존**: 없음

### 175. UtilityTaskController — 동결 대응 (분말 눈)
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: handleFreezing() — companion.getFrozenTicks() > 0 감지 시 탈출. 가죽 부츠 장착 확인. 따뜻한 지역으로 이동
- **상수**: FREEZE_ESCAPE_PRIORITY = 0.8
- **의존**: 없음

### 176. UtilityTaskController — 치유 포션 비상 비축
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: maintainHealingPotionStock() — 즉시 치유 포션 최소 2개 비축 유지. 부족 시 양조 태스크 생성. 전투 전 보충 확인
- **상수**: HEALING_POTION_MIN = 2, POTION_CHECK_INTERVAL = 2400
- **의존**: 085

### 177. UtilityTaskController — 생존 루틴 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: survivalRoutine() — 일일 루틴에 생존 체크 통합. 출발 전 장비 점검(164), 귀환 시 비상 재고 보충(176). 밤 경계(163)
- **상수**: SURVIVAL_ROUTINE_PRIORITY = 0.7
- **의존**: 162, 163, 164

### 178. UtilityTaskController — 생존 디버그 로깅
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: logSurvivalDebug(String phase, String detail) — 위험 감지/대응 과정 상세 로깅. LOGGER.debug() 사용
- **상수**: 없음
- **의존**: 없음

### 179. UtilityTaskController — 생존 건강 체크
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: performSurvivalHealthCheck() — 비상 재고 유효성, 위험 기록 정합성, 학습 데이터 검사. 6000틱마다
- **상수**: SURVIVAL_HEALTH_CHECK_INTERVAL = 6000
- **의존**: 170

### 180. UtilityTaskController — 생존 자동화 틱 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: tickSurvival() — 생존 자동화 파이프라인 연결. autoEat+emergencyResponse+durabilityCheck+nightRoutine+survivalStats를 tick()에서 10틱 간격 호출
- **상수**: SURVIVAL_TICK_INTERVAL = 10
- **의존**: 151, 161, 162, 171

---

## G. 시스템 통합 — 4개 컨트롤러 배선 + 통합 관리 (181-200)

### G 진행 체크
- [x] 181. FarmingTaskController — 농업 실행 배선 통합
- [x] 182. TradeTaskController — 거래 실행 배선 통합
- [x] 183. AnimalTaskController — 동물 실행 배선 통합
- [x] 184. UtilityTaskController — 유틸+생존 실행 배선 통합
- [x] 185. GatherController — 4개 컨트롤러 틱 스태거링
- [x] 186. GatherController — 농업-동물 자원 연동
- [x] 187. GatherController — 농업-거래 자원 연동
- [x] 188. GatherController — 동물-거래 자원 연동
- [x] 189. GatherController — 유틸-농업 연동
- [x] 190. GatherController — 시스템 간 우선순위 중재
- [x] 191. GatherController — 자원 수요/공급 통합 대시보드
- [x] 192. GatherController — 이벤트 버스 통합
- [x] 193. GatherController — NBT 통합 직렬화
- [x] 194. GatherController — 에러 카운터 통합
- [x] 195. GatherController — 건강 상태 통합
- [x] 196. GatherController — 통합 보고서 생성
- [x] 197. GatherController — 통합 학습 피드백
- [x] 198. GatherController — 통합 감정 피드백
- [x] 199. GatherController — 통합 ContextResolver 연동
- [x] 200. GatherController — 시스템 통합 최종 배선

### 181. FarmingTaskController — 농업 실행 배선 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: tick()에서 harvest/plant/irrigate 명령 시 실제 MC API(breakBlock/setBlockState/interact) 호출 경로 연결. tickFarming()→수확→재파종→저장 순서
- **상수**: FARM_EXECUTE_STAGGER = 5
- **의존**: 120

### 182. TradeTaskController — 거래 실행 배선 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: tick()에서 trade 명령 시 실제 MC API(interact/TradeOffer.use()) 호출 경로 연결. tickTrade()+tickTradeRealism() 순서
- **상수**: TRADE_EXECUTE_STAGGER = 5
- **의존**: 030, 150

### 183. AnimalTaskController — 동물 실행 배선 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: tick()에서 shear/milk/breed/lure/tame 명령 시 실제 MC API(interact/attack) 호출 경로 연결. tickAnimal() 호출
- **상수**: ANIMAL_EXECUTE_STAGGER = 5
- **의존**: 060

### 184. UtilityTaskController — 유틸+생존 실행 배선 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: tick()에서 유틸리티+생존 파이프라인 통합. tickUtility()+tickSurvival()를 순서대로 호출. 생존이 유틸리티보다 우선
- **상수**: UTILITY_EXECUTE_STAGGER = 5
- **의존**: 090, 180

### 185. GatherController — 4개 컨트롤러 틱 스태거링
- **파일**: src/main/java/dev/aicompanion/mod/gather/GatherController.java
- **작업**: tick()에서 Farming/Trade/Animal/Utility 4개 컨트롤러가 매 틱 번갈아 실행되도록 스태거. tick % 4 == offset별 실행. 성능 최적화
- **상수**: STAGGER_FARMING = 0, STAGGER_TRADE = 1, STAGGER_ANIMAL = 2, STAGGER_UTILITY = 3
- **의존**: 181, 182, 183, 184

### 186. GatherController — 농업-동물 자원 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/GatherController.java
- **작업**: linkFarmToAnimal() — 농업 수확물을 동물 먹이로 자동 배분. 밀→소/양, 당근→돼지, 씨앗→닭. 30% 할당
- **상수**: ANIMAL_FEED_RATIO = 0.3
- **의존**: 109

### 187. GatherController — 농업-거래 자원 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/GatherController.java
- **작업**: linkFarmToTrade() — 잉여 농업 수확물을 거래용으로 전환. 식량+먹이 충분 시에만 잉여분 사용
- **상수**: TRADE_SURPLUS_ONLY = true
- **의존**: 110

### 188. GatherController — 동물-거래 자원 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/GatherController.java
- **작업**: linkAnimalToTrade() — 동물 산물(양털/가죽/고기) 잉여분을 거래 시스템에 공급. 정육점 거래 연동
- **상수**: ANIMAL_TRADE_SURPLUS_RATIO = 0.5
- **의존**: 052

### 189. GatherController — 유틸-농업 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/GatherController.java
- **작업**: linkUtilityToFarm() — 퇴비통→뼛가루→농업, 화로→구운감자→식량. 유틸리티 결과물을 농업에 피드백
- **상수**: UTILITY_FARM_LINK_INTERVAL = 2400
- **의존**: 072, 068

### 190. GatherController — 시스템 간 우선순위 중재
- **파일**: src/main/java/dev/aicompanion/mod/gather/GatherController.java
- **작업**: arbitratePriority() — 4개 시스템이 동시에 자원/시간 요청 시 중재. 생존(4)>거래(3)>농업(2)>동물(1). 상황별 동적 조정
- **상수**: PRIORITY_SURVIVAL = 4.0, PRIORITY_TRADE = 3.0, PRIORITY_FARMING = 2.0, PRIORITY_ANIMAL = 1.0
- **의존**: 185

### 191. GatherController — 자원 수요/공급 통합 대시보드
- **파일**: src/main/java/dev/aicompanion/mod/gather/GatherController.java
- **작업**: getResourceDashboard() — 4개 시스템의 자원 수요/공급 통합 뷰. 부족 자원 하이라이트. 생산 우선순위 결정. Map 반환
- **상수**: DASHBOARD_UPDATE_INTERVAL = 6000
- **의존**: 186, 187, 188, 189

### 192. GatherController — 이벤트 버스 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/GatherController.java
- **작업**: processSystemEvents() — 4개 시스템의 이벤트 버스 통합 수집. 크로스 시스템 이벤트 전달(예: 수확 완료→거래 재고 갱신). 20틱마다
- **상수**: EVENT_PROCESS_INTERVAL = 20
- **의존**: 025, 050, 079, 112

### 193. GatherController — NBT 통합 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/gather/GatherController.java
- **작업**: writeGatherNbt(NbtCompound) / readGatherNbt(NbtCompound) — 4개 시스템의 NBT 데이터를 "gather_systems" 루트 키 아래 통합 저장/로드
- **상수**: NBT_ROOT_KEY = "gather_systems"
- **의존**: 023, 053, 080, 114

### 194. GatherController — 에러 카운터 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/GatherController.java
- **작업**: trackSystemErrors() — 4개 시스템의 에러 카운터 통합. 시스템별 에러율 추적. 에러 10회 초과 시 해당 시스템 6000틱 쿨다운+재시작
- **상수**: ERROR_THRESHOLD = 10, AUTO_RESTART_COOLDOWN = 6000
- **의존**: 083, 119

### 195. GatherController — 건강 상태 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/GatherController.java
- **작업**: getSystemHealthStatus() — 4개 시스템의 건강 상태 통합. HEALTHY/WARNING/CRITICAL 3단계. 각 시스템 healthCheck 결과 종합
- **상수**: HEALTH_CHECK_INTERVAL = 6000
- **의존**: 029, 059, 088, 117

### 196. GatherController — 통합 보고서 생성
- **파일**: src/main/java/dev/aicompanion/mod/gather/GatherController.java
- **작업**: generateIntegratedReport() — 4개 시스템 종합 상태. 일일(24000틱) 단위. 핵심 지표(수확량/거래이익/개체수/도구상태) 요약
- **상수**: INTEGRATED_REPORT_INTERVAL = 24000
- **의존**: 191

### 197. GatherController — 통합 학습 피드백
- **파일**: src/main/java/dev/aicompanion/mod/gather/GatherController.java
- **작업**: feedLearningSystem() — 4개 시스템의 성과 데이터를 PlayerFeedbackLearning에 통합 전달. 시스템 간 학습 전이. 12000틱마다
- **상수**: LEARNING_FEEDBACK_INTERVAL = 12000
- **의존**: 144, 169

### 198. GatherController — 통합 감정 피드백
- **파일**: src/main/java/dev/aicompanion/mod/gather/GatherController.java
- **작업**: feedEmotionSystem() — 4개 시스템 종합 성과→감정. 전체 순조→CONTENT, 문제 다수→STRESSED, 대성공→PROUD. 6000틱마다
- **상수**: EMOTION_FEEDBACK_INTERVAL = 6000
- **의존**: 026, 051, 089, 113

### 199. GatherController — 통합 ContextResolver 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/GatherController.java
- **작업**: getGatherContextForDialogue() — 4개 시스템의 ContextResolver 결과 통합. "뭐 하고 있어?" 응답용 종합 현황 String 반환
- **상수**: 없음
- **의존**: 028, 058, 082, 115

### 200. GatherController — 시스템 통합 최종 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/GatherController.java
- **작업**: tick()에 모든 통합 로직 연결. 스태거→이벤트→자원연동→건강→보고서→학습→감정. 누락 배선 보완. 최종 검증
- **상수**: FINAL_WIRING_CHECK = true
- **의존**: 185-199 전체

---

## K. 리얼리즘 수정 (371-400)

### 371. [거래 바닐라 경험치 반영]
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeController.java
- **작업**: TradeOffer.use() 후 주민 경험치 증가 확인
- **상수**: 없음
- **의존**: 없음

### 372. [주민 레벨업 대응]
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeController.java
- **작업**: 주민 레벨업 대응. 새 거래 옵션 갱신
- **상수**: 없음
- **의존**: 371

### 373. [거래 횟수 제한 반영]
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeController.java
- **작업**: 거래 횟수 제한 반영. 재입고 대기
- **상수**: 없음
- **의존**: 371

### 374. [거래 재입고 타이밍]
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeController.java
- **작업**: 주민 재입고 시점 추적. 재입고 완료 시 거래 재개
- **상수**: RESTOCK_CHECK_INTERVAL = 1200
- **의존**: 373

### 375. [거래 리얼리즘 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeController.java
- **작업**: 경험치→레벨업→횟수제한→재입고 전체 파이프라인 검증
- **상수**: 없음
- **의존**: 371-374

### 376. [교배 쿨다운 체크]
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalController.java
- **작업**: 교배 후 5분 쿨다운 체크. getBreedingAge() > 0이면 교배 안 함
- **상수**: BREEDING_COOLDOWN_TICKS = 6000
- **의존**: 없음

### 377. [먹이 주기 실패 보고]
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalController.java
- **작업**: 먹이 주기 실패 시 사유 보고. "이미 교배함", "먹이 없음" 등
- **상수**: 없음
- **의존**: 376

### 378. [양 깎기 양모 수거]
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalController.java
- **작업**: 양 깎기 후 양모 실제 수거. 드롭 아이템 companion 인벤에 넣기
- **상수**: 없음
- **의존**: 없음

### 379. [동물 상호작용 애니메이션]
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalController.java
- **작업**: 동물 상호작용 시 swingHand 호출. 먹이주기/깎기 동작
- **상수**: 없음
- **의존**: 376

### 380. [동물 상호작용 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalController.java
- **작업**: 쿨다운→먹이주기→깎기→수거 전체 파이프라인 검증
- **상수**: 없음
- **의존**: 376-379

### 381. [밭 갈기 swingHand]
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingController.java
- **작업**: 밭 갈기 시 swingHand 호출
- **상수**: 없음
- **의존**: 없음

### 382. [괭이 내구도 소모]
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingController.java
- **작업**: 괭이 내구도 소모. hoe.damage(1, companion, EquipmentSlot.MAINHAND)
- **상수**: 없음
- **의존**: 381

### 383. [물 근처 확인]
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingController.java
- **작업**: 물 근처 확인. 8블록 이내 물 필요. 없으면 경고
- **상수**: WATER_RANGE = 8
- **의존**: 381

### 384. [밭 갈기 리얼리즘 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingController.java
- **작업**: swingHand→내구도→물확인 전체 파이프라인 검증
- **상수**: 없음
- **의존**: 381-383

### 385. [밭 갈기 도구 확인]
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingController.java
- **작업**: 괭이 없으면 밭 갈기 안 함. "괭이가 없어" 보고
- **상수**: 없음
- **의존**: 381

### 386. [HarvestCropTool 드롭 수거]
- **파일**: src/main/java/dev/aicompanion/mod/gather/HarvestCropTool.java
- **작업**: HarvestCropTool 수확 후 드롭 아이템 직접 수거
- **상수**: 없음
- **의존**: 없음

### 387. [수확 바닥 잔류 방지]
- **파일**: src/main/java/dev/aicompanion/mod/gather/HarvestCropTool.java
- **작업**: 바닥에 남지 않게. 수확 즉시 아이템 엔티티 수거
- **상수**: HARVEST_PICKUP_RANGE = 3.0
- **의존**: 386

### 388. [수확 수거 인벤 연동]
- **파일**: src/main/java/dev/aicompanion/mod/gather/HarvestCropTool.java
- **작업**: 수거 아이템 companion 인벤토리에 넣기. 인벤 가득 차면 보고
- **상수**: 없음
- **의존**: 386

### 389. [수확 씨앗 자동 재파종]
- **파일**: src/main/java/dev/aicompanion/mod/gather/HarvestCropTool.java
- **작업**: 수확 후 씨앗 1개 자동 재파종. 인벤에서 씨앗 차감
- **상수**: 없음
- **의존**: 386

### 390. [수확 리얼리즘 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/gather/HarvestCropTool.java
- **작업**: 드롭수거→바닥잔류방지→인벤연동→재파종 전체 파이프라인 검증
- **상수**: 없음
- **의존**: 386-389

### 391. [허기 감지 음식 선택]
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityController.java
- **작업**: 허기 낮을 때 인벤에서 음식 선택. FoodComponent 기반 최적 음식
- **상수**: HUNGER_THRESHOLD = 14
- **의존**: 없음

### 392. [먹기 애니메이션]
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityController.java
- **작업**: useItem() 호출 → 먹기 애니메이션 (32틱)
- **상수**: EAT_DURATION_TICKS = 32
- **의존**: 391

### 393. [포만감 회복]
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityController.java
- **작업**: 포만감 회복. FoodComponent.getHunger()/getSaturationModifier() 반영
- **상수**: 없음
- **의존**: 392

### 394. [먹기 우선순위]
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityController.java
- **작업**: 허기 6 이하 시 현재 작업 중단하고 먹기 우선. 긴급 행동
- **상수**: CRITICAL_HUNGER = 6
- **의존**: 391

### 395. [먹기 시스템 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityController.java
- **작업**: 허기감지→음식선택→먹기→포만감회복 전체 파이프라인 검증
- **상수**: 없음
- **의존**: 391-394

### 396. [밤 침대 찾기]
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityController.java
- **작업**: 밤에 침대 찾기. FindBlockTool로 근처 침대 탐색
- **상수**: BED_SEARCH_RANGE = 16
- **의존**: 없음

### 397. [침대 상호작용 눕기]
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityController.java
- **작업**: 침대 상호작용 → 실제 눕기. interact() 호출
- **상수**: 없음
- **의존**: 396

### 398. [아침 일어나기]
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityController.java
- **작업**: 아침에 일어나기. 해 뜨면 wakeUp() 호출
- **상수**: 없음
- **의존**: 397

### 399. [팬텀 스폰 방지]
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityController.java
- **작업**: 수면으로 팬텀 스폰 방지. 수면 카운터 리셋
- **상수**: 없음
- **의존**: 397

### 400. [침대 사용 배선 검증]
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityController.java
- **작업**: 밤감지→침대찾기→눕기→아침일어나기→팬텀방지 전체 파이프라인 검증
- **상수**: 없음
- **의존**: 396-399

### K 진행 체크
- [x] 371. 거래 바닐라 경험치 반영
- [x] 372. 주민 레벨업 대응
- [x] 373. 거래 횟수 제한 반영
- [x] 374. 거래 재입고 타이밍
- [x] 375. 거래 리얼리즘 배선 검증
- [x] 376. 교배 쿨다운 체크
- [x] 377. 먹이 주기 실패 보고
- [x] 378. 양 깎기 양모 수거
- [x] 379. 동물 상호작용 애니메이션
- [x] 380. 동물 상호작용 배선 검증
- [x] 381. 밭 갈기 swingHand
- [x] 382. 괭이 내구도 소모
- [x] 383. 물 근처 확인
- [x] 384. 밭 갈기 리얼리즘 배선 검증
- [x] 385. 밭 갈기 도구 확인
- [x] 386. HarvestCropTool 드롭 수거
- [x] 387. 수확 바닥 잔류 방지
- [x] 388. 수확 수거 인벤 연동
- [x] 389. 수확 씨앗 자동 재파종
- [x] 390. 수확 리얼리즘 배선 검증
- [x] 391. 허기 감지 음식 선택
- [x] 392. 먹기 애니메이션
- [x] 393. 포만감 회복
- [x] 394. 먹기 우선순위
- [x] 395. 먹기 시스템 배선 검증
- [x] 396. 밤 침대 찾기
- [x] 397. 침대 상호작용 눕기
- [x] 398. 아침 일어나기
- [x] 399. 팬텀 스폰 방지
- [x] 400. 침대 사용 배선 검증

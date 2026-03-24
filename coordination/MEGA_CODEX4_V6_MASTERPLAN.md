# CODEX4 메가 지시서 V6 — Voyager 초월: 스킬 라이브러리 + 자동 커리큘럼 + 자기 검증 + 코드 자동 생성 (001-200)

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

## V6 핵심 원칙
- **스킬 라이브러리 — 농업/동물/거래/유틸**: 모든 농업/동물/거래/유틸 행동을 스킬로 코드화+저장+재사용. LLM 없이 즉시 실행.
- **자동 커리큘럼 — 생존/경제**: 생존(식량→장비→기지→네더→엔드) + 경제(거래→에메랄드→인챈트) 커리큘럼 자동 생성.
- **자기 검증 — 농업/거래**: 수확량/수익률/개체수 목표 검증. 실패 원인 분석(날씨/재료/위치).
- **코드 자동 생성**: "자동 사탕수수 농장" → LLM 코드 생성 → 건축+레드스톤. 새 전략 자동 생성.
- **크로스 도메인**: 농업+거래+동물+유틸 연합 스킬. 도메인 간 자원 흐름 최적화.

---

## 메가 체크리스트
- [x] A-001 ~ A-060: 스킬 라이브러리 — 농업/동물/거래/유틸 스킬
- [x] B-061 ~ B-100: 자동 커리큘럼 — 생존/경제
- [x] C-101 ~ C-130: 자기 검증 — 농업/거래
- [x] D-131 ~ D-160: 코드 자동 생성 — 농업/거래
- [x] E-161 ~ E-180: 크로스 도메인 스킬
- [x] F-181 ~ F-200: 스킬 적응/진화

---

## A. 스킬 라이브러리 — 농업/동물/거래/유틸 스킬 (001-060)

### 001. FarmingSkillSet — 밀 재배 스킬
- **파일**: gather/FarmingSkillSet.java
- **작업**: class FarmingSkillSet. createWheatFarmingSkill() — 밭 갈기 → 밀 씨앗 파종 → 성장 대기 → 수확 → 인벤토리 저장. SkillRecord 생성 + SkillLibrary 등록.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 002. FarmingSkillSet — 감자 재배 스킬
- **파일**: gather/FarmingSkillSet.java
- **작업**: createPotatoFarmingSkill() — 감자 파종 → 성장 확인 → 수확 → 독감자 분리. 밀 대비 수확량 차이 고려.
- **상수**: 없음
- **의존**: 001

### 003. FarmingSkillSet — 당근 재배 스킬
- **파일**: gather/FarmingSkillSet.java
- **작업**: createCarrotFarmingSkill() — 당근 파종 → 수확. 동물 사육 연계(당근 → 돼지/토끼 유인).
- **상수**: 없음
- **의존**: 001

### 004. FarmingSkillSet — 비트루트 재배 스킬
- **파일**: gather/FarmingSkillSet.java
- **작업**: createBeetrootFarmingSkill() — 비트루트 씨앗 파종 → 수확 → 비트루트 수프 제작 연계. 씨앗 4개 필요 레시피 인지.
- **상수**: 없음
- **의존**: 001

### 005. FarmingSkillSet — 사탕수수 재배 스킬
- **파일**: gather/FarmingSkillSet.java
- **작업**: createSugarCaneFarmingSkill() — 물가 탐색 → 사탕수수 설치 → 성장 대기 → 하단 보존 수확. 3블록 높이 수확 최적화.
- **상수**: `SUGAR_CANE_MAX_HEIGHT = 3`
- **의존**: 001

### 006. FarmingSkillSet — 호박 재배 스킬
- **파일**: gather/FarmingSkillSet.java
- **작업**: createPumpkinFarmingSkill() — 호박 씨앗 파종 → 줄기 성장 → 인접 블록 호박 생성 대기 → 호박만 수확(줄기 보존).
- **상수**: 없음
- **의존**: 001

### 007. FarmingSkillSet — 수박 재배 스킬
- **파일**: gather/FarmingSkillSet.java
- **작업**: createMelonFarmingSkill() — 수박 씨앗 파종 → 수박 블록 생성 → 수박 조각 수확. 줄기 보존으로 반복 수확.
- **상수**: 없음
- **의존**: 001

### 008. FarmingSkillSet — 네더 와트 재배 스킬
- **파일**: gather/FarmingSkillSet.java
- **작업**: createNetherWartFarmingSkill() — 소울 샌드 위 파종 → 4단계 성장 → 수확. 네더 전용. 양조 재료 수집 연계.
- **상수**: 없음
- **의존**: 001

### 009. FarmingSkillSet — 코코아 재배 스킬
- **파일**: gather/FarmingSkillSet.java
- **작업**: createCocoaFarmingSkill() — 정글 나무 측면에 코코아 콩 설치 → 3단계 성장 → 수확. 정글 바이옴 필수.
- **상수**: 없음
- **의존**: 001

### 010. FarmingSkillSet — 자동 농장 레이아웃 스킬
- **파일**: gather/FarmingSkillSet.java
- **작업**: createAutoFarmLayoutSkill() — 9x9 농장 설계(중앙 물+주변 경작지). 호미로 밭 갈기. 물 설치. 최적 레이아웃 자동 적용.
- **상수**: `FARM_SIZE = 9`
- **의존**: 001

### 011. FarmingSkillSet — 작물 성장 예측 스킬
- **파일**: gather/FarmingSkillSet.java
- **작업**: createCropGrowthPredictionSkill() — 현재 작물 상태 + 빛 레벨 + 수분 → 수확까지 남은 틱 예측. 최적 수확 시점 알림.
- **상수**: 없음
- **의존**: 001

### 012. FarmingSkillSet — 비료(뼛가루) 사용 스킬
- **파일**: gather/FarmingSkillSet.java
- **작업**: createBoneMealSkill() — 인벤토리 뼛가루 확인 → 성장 중인 작물에 사용 → 즉시 성장. 뼛가루 효율 계산(작물별 필요량).
- **상수**: 없음
- **의존**: 001

### 013. FarmingSkillSet — 밭 확장 스킬
- **파일**: gather/FarmingSkillSet.java
- **작업**: createFarmExpansionSkill() — 기존 농장 옆에 새 9x9 구획 추가. 물 공유. 작물 종류 다양화. 점진적 확장.
- **상수**: 없음
- **의존**: 010

### 014. FarmingSkillSet — 작물 순환 스킬
- **파일**: gather/FarmingSkillSet.java
- **작업**: createCropRotationSkill() — 수확 후 다른 작물 파종. 밀→감자→당근→밀 순환. 다양한 식량 확보.
- **상수**: 없음
- **의존**: 001-003

### 015. FarmingSkillSet — 수확+재파종 통합 스킬
- **파일**: gather/FarmingSkillSet.java
- **작업**: createHarvestAndReplantSkill() — 성숙 작물 수확 → 즉시 재파종. 씨앗 부족 시 수확물에서 씨앗 분리. 연속 운영.
- **상수**: 없음
- **의존**: 001

### 016. AnimalSkillSet — 소 교배 스킬
- **파일**: gather/AnimalSkillSet.java
- **작업**: class AnimalSkillSet. createCowBreedingSkill() — 밀 인벤토리 확인 → 소 2마리 탐색 → 밀로 유인 → 교배. 쿨다운(5분) 관리.
- **상수**: `BREEDING_COOLDOWN_TICKS = 6000`
- **의존**: SkillLibrary (CODEX3)

### 017. AnimalSkillSet — 양 교배 스킬
- **파일**: gather/AnimalSkillSet.java
- **작업**: createSheepBreedingSkill() — 밀 기반 교배. 양털 색상 유전 인지. 흰색 양 우선 교배(가장 유용).
- **상수**: 없음
- **의존**: 016

### 018. AnimalSkillSet — 돼지 교배 스킬
- **파일**: gather/AnimalSkillSet.java
- **작업**: createPigBreedingSkill() — 당근/감자/비트루트로 교배. 음식 종류별 유인 범위 인지.
- **상수**: 없음
- **의존**: 016

### 019. AnimalSkillSet — 닭 교배 스킬
- **파일**: gather/AnimalSkillSet.java
- **작업**: createChickenBreedingSkill() — 씨앗(밀/호박/수박/비트루트)으로 교배. 달걀 던지기로 추가 생성. 달걀 수집 스킬 연계.
- **상수**: 없음
- **의존**: 016

### 020. AnimalSkillSet — 토끼 교배 스킬
- **파일**: gather/AnimalSkillSet.java
- **작업**: createRabbitBreedingSkill() — 당근/민들레로 교배. 토끼 가죽/토끼고기 수집 연계.
- **상수**: 없음
- **의존**: 016

### 021. AnimalSkillSet — 양털 수확 스킬
- **파일**: gather/AnimalSkillSet.java
- **작업**: createSheepShearingSkill() — 가위 인벤토리 확인 → 양 탐색 → 양털 깎기 → 수집. 양 entity.sheared() + 아이템 드롭 실제 API.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 022. AnimalSkillSet — 우유 수집 스킬
- **파일**: gather/AnimalSkillSet.java
- **작업**: createMilkCollectionSkill() — 빈 양동이 확인 → 소 탐색 → 상호작용 → 우유 양동이 획득. 실제 MC API 호출.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 023. AnimalSkillSet — 달걀 수집 스킬
- **파일**: gather/AnimalSkillSet.java
- **작업**: createEggCollectionSkill() — 닭 주변 지면 아이템 스캔 → 달걀 수집. 주기적 수집 루트.
- **상수**: `EGG_SCAN_RADIUS = 10`
- **의존**: SkillLibrary (CODEX3)

### 024. AnimalSkillSet — 목장 건설 스킬
- **파일**: gather/AnimalSkillSet.java
- **작업**: createPastureSkill() — 울타리 설치(16x16) → 울타리 문 설치 → 동물 유인 → 가두기. 동물 종류별 목장 분리.
- **상수**: `PASTURE_SIZE = 16`
- **의존**: SkillLibrary (CODEX3)

### 025. AnimalSkillSet — 동물 유인 스킬
- **파일**: gather/AnimalSkillSet.java
- **작업**: createAnimalLuringSkill() — 동물 종류별 유인 아이템 선택(소=밀, 돼지=당근, 닭=씨앗). 8블록 이내 접근 → 아이템 들고 이동.
- **상수**: `LURE_RANGE = 8.0`
- **의존**: SkillLibrary (CODEX3)

### 026. AnimalSkillSet — 교배 프로그램 매니저
- **파일**: gather/AnimalSkillSet.java
- **작업**: createBreedingProgramSkill() — 동물 개체 수 카운트 → 목표 개체 수 미만이면 교배 → 목표 도달 시 중단. 종별 목표 관리.
- **상수**: `DEFAULT_TARGET_POPULATION = 10`
- **의존**: 016-020

### 027. AnimalSkillSet — 동물 도축 스킬
- **파일**: gather/AnimalSkillSet.java
- **작업**: createAnimalSlaughterSkill() — 목표 개체 수 초과분 도축. 최소 2마리 보존(교배용). 식량/자원 수집. 칼 사용(더 많은 드롭).
- **상수**: `MIN_KEEP_ALIVE = 2`
- **의존**: 026

### 028. AnimalSkillSet — 자동 목장 관리 스킬
- **파일**: gather/AnimalSkillSet.java
- **작업**: createAutoRanchSkill() — 교배 → 개체 수 확인 → 초과분 도축 → 식량 수확 → 양털/우유/달걀 수집 사이클. 전자동 목장 운영.
- **상수**: 없음
- **의존**: 016-027

### 029. TradeSkillSet — 주민 탐색 스킬
- **파일**: gather/TradeSkillSet.java
- **작업**: class TradeSkillSet. createVillagerSearchSkill() — 마을 탐색 → 주민 위치 기록 → 직업별 분류(농부/사서/무기장인/성직자 등). POI 메모리에 저장.
- **상수**: `VILLAGE_SEARCH_RADIUS = 64`
- **의존**: SkillLibrary (CODEX3)

### 030. TradeSkillSet — 거래 오퍼 스캔 스킬
- **파일**: gather/TradeSkillSet.java
- **작업**: createOfferScanSkill() — 주민 접근 → 거래 화면 열기 → 모든 오퍼 스캔(아이템, 가격, 재고) → 데이터 저장 → 거래 화면 닫기.
- **상수**: 없음
- **의존**: 029

### 031. TradeSkillSet — 최적 거래 계산 스킬
- **파일**: gather/TradeSkillSet.java
- **작업**: createOptimalTradeSkill() — 보유 자원 대비 최고 가치 거래 계산. 에메랄드/아이템 비율 분석. 목표 아이템 획득 최적 경로.
- **상수**: 없음
- **의존**: 030

### 032. TradeSkillSet — 거래 실행 스킬
- **파일**: gather/TradeSkillSet.java
- **작업**: createTradeExecutionSkill() — 계산된 최적 거래 실제 실행. TradeOffer.use() MC API 호출. 아이템 교환 확인. 재고 소진 처리.
- **상수**: 없음
- **의존**: 031

### 033. TradeSkillSet — 에메랄드 농사 스킬
- **파일**: gather/TradeSkillSet.java
- **작업**: createEmeraldFarmingSkill() — 농부 주민에게 밀/감자/당근 대량 판매 → 에메랄드 축적. 가장 효율적 작물 자동 선택.
- **상수**: 없음
- **의존**: 032, 001

### 034. TradeSkillSet — 인챈트 북 사냥 스킬
- **파일**: gather/TradeSkillSet.java
- **작업**: createEnchantBookHuntSkill() — 사서 주민 탐색 → 인챈트 북 오퍼 스캔 → 원하는 인챈트(효율/내구/날카로움 등) 있으면 거래. 없으면 다른 사서 탐색.
- **상수**: 없음
- **의존**: 030, 032

### 035. TradeSkillSet — 주민 레벨업 스킬
- **파일**: gather/TradeSkillSet.java
- **작업**: createVillagerLevelUpSkill() — 특정 주민과 반복 거래 → 경험치 축적 → 레벨업(신규 거래 해금). 목표 레벨까지 거래 계획.
- **상수**: `MAX_VILLAGER_LEVEL = 5`
- **의존**: 032

### 036. TradeSkillSet — 주민 직업 배정 스킬
- **파일**: gather/TradeSkillSet.java
- **작업**: createJobAssignmentSkill() — 무직 주민 탐색 → 원하는 직업대(작업대/서견대/용광로 등) 설치 → 직업 배정 유도.
- **상수**: 없음
- **의존**: 029

### 037. TradeSkillSet — 거래 루트 최적화 스킬
- **파일**: gather/TradeSkillSet.java
- **작업**: createTradeRouteSkill() — 여러 주민 순회 최적 경로. TSP(외판원 문제) 근사 알고리즘. 이동 시간 최소화.
- **상수**: 없음
- **의존**: 029

### 038. TradeSkillSet — 가격 비교 스킬
- **파일**: gather/TradeSkillSet.java
- **작업**: createPriceComparisonSkill() — 같은 아이템을 파는 주민들 비교 → 최저가 선택. 할인(영웅 효과/수요-공급) 반영.
- **상수**: 없음
- **의존**: 030

### 039. TradeSkillSet — 재고 관리 스킬
- **파일**: gather/TradeSkillSet.java
- **작업**: createStockManagementSkill() — 주민 거래 재고 추적. 재고 소진 시 재입고 시간(MC 시간 기준) 기록. 재입고 타이밍에 재방문.
- **상수**: `RESTOCK_CHECK_INTERVAL_TICKS = 24000`
- **의존**: 030

### 040. UtilitySkillSet — 상자 정리 스킬
- **파일**: gather/UtilitySkillSet.java
- **작업**: class UtilitySkillSet. createChestOrganizationSkill() — 상자 탐색 → 아이템 종류별 분류(무기/도구/식량/자원/기타) → 라벨링(표지판). 체계적 보관.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 041. UtilitySkillSet — 화로 관리 스킬
- **파일**: gather/UtilitySkillSet.java
- **작업**: createFurnaceManagementSkill() — 화로 탐색 → 연료 투입(석탄/나무) → 재료 투입 → 완료 대기 → 결과물 수집. 다중 화로 순환.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 042. UtilitySkillSet — 인챈트 전략 스킬
- **파일**: gather/UtilitySkillSet.java
- **작업**: createEnchantingSkill() — 인챈트 테이블 탐색 → 라피스 라줄리 확인 → 레벨별 비용 분석 → 최적 인챈트 선택 → 실행. EnchantingTableBlockEntity 상호작용.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 043. UtilitySkillSet — 수면 스킬
- **파일**: gather/UtilitySkillSet.java
- **작업**: createSleepSkill() — 밤 감지 → 침대 탐색/제작 → 침대로 이동 → 상호작용 → 수면. 몬스터 근처면 제거 후 수면. 실제 MC 수면 API.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 044. UtilitySkillSet — 음식 조리 스킬
- **파일**: gather/UtilitySkillSet.java
- **작업**: createFoodCookingSkill() — 생고기 인벤토리 스캔 → 화로에 투입 → 구운 고기 수집. 생고기 종류별 자동 분류.
- **상수**: 없음
- **의존**: 041

### 045. UtilitySkillSet — 도구 수리 스킬
- **파일**: gather/UtilitySkillSet.java
- **작업**: createToolRepairSkill() — 내구도 낮은 도구 감지 → 모루 탐색/제작 → 동일 재료로 수리 또는 2개 합성. 비용 효율 계산.
- **상수**: `LOW_DURABILITY_THRESHOLD = 0.2`
- **의존**: SkillLibrary (CODEX3)

### 046. UtilitySkillSet — 양조 스킬
- **파일**: gather/UtilitySkillSet.java
- **작업**: createBrewingSkill() — 양조기 탐색/제작 → 물병 준비 → 네더 와트 투입(기본 포션) → 재료 투입(특수 포션) → 결과 수집. BrewingStandBlockEntity 상호작용.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 047. UtilitySkillSet — 낚시 스킬
- **파일**: gather/UtilitySkillSet.java
- **작업**: createFishingSkill() — 낚싯대 확인 → 물가 탐색 → 캐스팅 → 찌 감지 → 회수 타이밍 판단 → 아이템 수집. FishingBobberEntity 관리.
- **상수**: `FISHING_TIMEOUT_TICKS = 600`
- **의존**: SkillLibrary (CODEX3)

### 048. UtilitySkillSet — 물양동이 사용 스킬
- **파일**: gather/UtilitySkillSet.java
- **작업**: createWaterBucketSkill() — 물양동이 확인 → 목표 위치에 물 설치(world.setBlockState) → 빈 양동이 회수. 농업/소화/낙하 감속 용도.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 049. UtilitySkillSet — 레드스톤 기초 스킬
- **파일**: gather/UtilitySkillSet.java
- **작업**: createRedstoneBasicSkill() — 레버/버튼 상호작용 → 피스톤 활용 → 레드스톤 더스트 배선 기초. 간단한 자동화 장치 구축.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 050. UtilitySkillSet — 횃불 관리 스킬
- **파일**: gather/UtilitySkillSet.java
- **작업**: createTorchManagementSkill() — 어두운 구역 감지 → 횃불 인벤토리 확인 → 적절 간격(7블록)으로 횃불 설치. world.setBlockState(TORCH) 실제 API.
- **상수**: `TORCH_SPACING = 7`
- **의존**: SkillLibrary (CODEX3)

### 051. UtilitySkillSet — 모루 사용 스킬
- **파일**: gather/UtilitySkillSet.java
- **작업**: createAnvilSkill() — 모루 탐색/제작 → 아이템 이름 변경/합성/인챈트 결합. 레벨 비용 계산. 모루 내구도 관리.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 052. UtilitySkillSet — 지도 제작 스킬
- **파일**: gather/UtilitySkillSet.java
- **작업**: createMapCraftingSkill() — 종이+나침반 → 빈 지도 제작. 지도 확장(종이 8장). 탐색 후 지도 업데이트.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 053. UtilitySkillSet — 책장 배치 스킬
- **파일**: gather/UtilitySkillSet.java
- **작업**: createBookshelfPlacementSkill() — 인챈트 테이블 주변에 책장 15개 최적 배치. 인챈트 레벨 30 달성 레이아웃. 자동 건설.
- **상수**: `REQUIRED_BOOKSHELVES = 15`
- **의존**: 042

### 054. FarmingSkillSet — 관개 시스템 스킬
- **파일**: gather/FarmingSkillSet.java
- **작업**: createIrrigationSkill() — 농장 물 배치 최적화. 4블록 범위 수분 계산. 최소 물 블록으로 최대 경작지 커버.
- **상수**: `WATER_HYDRATION_RANGE = 4`
- **의존**: 010

### 055. FarmingSkillSet — 다층 농장 스킬
- **파일**: gather/FarmingSkillSet.java
- **작업**: createMultiLayerFarmSkill() — 수직 농장 설계. 층간 물+조명+경작지 배치. 공간 효율 최대화. 사다리 접근.
- **상수**: `MAX_FARM_LAYERS = 5`
- **의존**: 010

### 056. AnimalSkillSet — 벌 사육 스킬
- **파일**: gather/AnimalSkillSet.java
- **작업**: createBeeKeepingSkill() — 벌집 탐색 → 꽃 배치(교배 유도) → 꿀 수확(모닥불로 안전 수확). 꿀 병/벌집 조각 수집.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 057. AnimalSkillSet — 말 길들이기 스킬
- **파일**: gather/AnimalSkillSet.java
- **작업**: createHorseTamingSkill() — 말 탐색 → 반복 탑승 시도(길들이기) → 안장/말 갑옷 장착. 체력/속도 좋은 말 선별.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 058. AnimalSkillSet — 늑대 길들이기 스킬
- **파일**: gather/AnimalSkillSet.java
- **작업**: createWolfTamingSkill() — 뼈 인벤토리 확인 → 늑대 탐색 → 뼈 사용(길들이기) → 동행 설정. 전투 보조 연계.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 059. AnimalSkillSet — 고양이 길들이기 스킬
- **파일**: gather/AnimalSkillSet.java
- **작업**: createCatTamingSkill() — 생 대구/연어 확인 → 길고양이 탐색 → 느리게 접근(웅크리기) → 물고기 사용(길들이기). 크리퍼/팬텀 방지 효과.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 060. UtilitySkillSet — 포탈 건설 스킬
- **파일**: gather/UtilitySkillSet.java
- **작업**: createNetherPortalSkill() — 흑요석 10개 확인 → 4x5 프레임 건설 → 부싯돌과 부시 사용(점화). 흑요석 부족 시 채굴 스킬 연계.
- **상수**: `PORTAL_OBSIDIAN_REQUIRED = 10`
- **의존**: SkillLibrary (CODEX3)

---

## B. 자동 커리큘럼 — 생존/경제 (061-100)

### 061. SurvivalCurriculum — 기본 구조
- **파일**: gather/curriculum/SurvivalCurriculum.java
- **작업**: class SurvivalCurriculum. 생존 단계별 커리큘럼 관리. Stage enum(NAKED, WOODEN, STONE, IRON, DIAMOND, NETHER, END). 현재 단계 자동 판별.
- **상수**: 없음
- **의존**: AutoCurriculumEngine (CODEX3)

### 062. SurvivalCurriculum — 초기 단계 (NAKED)
- **파일**: gather/curriculum/SurvivalCurriculum.java
- **작업**: generateNakedStage() — 나무 채집 → 작업대 제작 → 나무 도구 → 임시 은신처 → 식량 확보. 첫 밤 생존 목표.
- **상수**: 없음
- **의존**: 061

### 063. SurvivalCurriculum — 나무 단계 (WOODEN)
- **파일**: gather/curriculum/SurvivalCurriculum.java
- **작업**: generateWoodenStage() — 돌 도구 업그레이드 → 석탄 채굴 → 횃불 제작 → 간이 집 건축 → 농장 시작.
- **상수**: 없음
- **의존**: 061

### 064. SurvivalCurriculum — 돌 단계 (STONE)
- **파일**: gather/curriculum/SurvivalCurriculum.java
- **작업**: generateStoneStage() — 철 채굴 → 철 도구/갑옷 → 방패 제작 → 양/소 목장 → 안정적 식량 확보.
- **상수**: 없음
- **의존**: 061

### 065. SurvivalCurriculum — 철 단계 (IRON)
- **파일**: gather/curriculum/SurvivalCurriculum.java
- **작업**: generateIronStage() — 다이아 채굴 → 인챈트 테이블 → 다이아 도구 → 양조기 준비 → 네더 포탈 건설 준비.
- **상수**: 없음
- **의존**: 061

### 066. SurvivalCurriculum — 다이아 단계 (DIAMOND)
- **파일**: gather/curriculum/SurvivalCurriculum.java
- **작업**: generateDiamondStage() — 네더 포탈 건설 → 네더 진입 → 블레이즈 로드 수집 → 요새 탐색 → 엔더 아이 제작.
- **상수**: 없음
- **의존**: 061

### 067. SurvivalCurriculum — 네더 단계 (NETHER)
- **파일**: gather/curriculum/SurvivalCurriculum.java
- **작업**: generateNetherStage() — 네더라이트 업그레이드 → 포션 양조(내화/힘/재생) → 위더 소환 준비 → 엔드 포탈 활성화.
- **상수**: 없음
- **의존**: 061

### 068. SurvivalCurriculum — 엔드 단계 (END)
- **파일**: gather/curriculum/SurvivalCurriculum.java
- **작업**: generateEndStage() — 엔더 드래곤 전투 준비 → 엔드 진입 → 드래곤 전투 → 엔드시티 탐색 → 엘리트라 획득.
- **상수**: 없음
- **의존**: 061

### 069. SurvivalCurriculum — 현재 단계 자동 판별
- **파일**: gather/curriculum/SurvivalCurriculum.java
- **작업**: detectCurrentStage(CompanionEntity companion) — 인벤토리/장비/스킬 분석 → 현재 단계 판별. 다이아 갑옷 있으면 DIAMOND. 네더 아이템 있으면 NETHER.
- **상수**: 없음
- **의존**: 061

### 070. SurvivalCurriculum — 단계 전환 이벤트
- **파일**: gather/curriculum/SurvivalCurriculum.java
- **작업**: onStageAdvance(Stage from, Stage to) — 단계 진행 시 이벤트 발행. 축하 메시지 트리거. 다음 단계 목표 안내.
- **상수**: 없음
- **의존**: 069

### 071. EconomyCurriculum — 기본 구조
- **파일**: gather/curriculum/EconomyCurriculum.java
- **작업**: class EconomyCurriculum. 경제 단계별 커리큘럼. EconStage enum(BARTER, TRADE, EMERALD_FARM, ENCHANT_HUNT, ECONOMY_MASTER). 현재 단계 자동 판별.
- **상수**: 없음
- **의존**: AutoCurriculumEngine (CODEX3)

### 072. EconomyCurriculum — 물물교환 단계 (BARTER)
- **파일**: gather/curriculum/EconomyCurriculum.java
- **작업**: generateBarterStage() — 주민 마을 탐색 → 주민 직업 파악 → 기본 거래(밀→에메랄드). 거래 시스템 이해.
- **상수**: 없음
- **의존**: 071

### 073. EconomyCurriculum — 거래 단계 (TRADE)
- **파일**: gather/curriculum/EconomyCurriculum.java
- **작업**: generateTradeStage() — 여러 주민 거래 → 최적 거래 발견 → 에메랄드 축적 시작. 거래 오퍼 비교.
- **상수**: 없음
- **의존**: 071

### 074. EconomyCurriculum — 에메랄드 농사 단계
- **파일**: gather/curriculum/EconomyCurriculum.java
- **작업**: generateEmeraldFarmStage() — 대량 작물 재배 → 농부 주민에게 판매 → 에메랄드 대량 축적. 시간당 에메랄드 수입 최적화.
- **상수**: 없음
- **의존**: 071

### 075. EconomyCurriculum — 인챈트 북 사냥 단계
- **파일**: gather/curriculum/EconomyCurriculum.java
- **작업**: generateEnchantHuntStage() — 사서 주민 탐색 → 원하는 인챈트 북 거래 → 모루로 장비 인챈트. 효율/내구/날카로움 우선.
- **상수**: 없음
- **의존**: 071

### 076. EconomyCurriculum — 경제 마스터 단계
- **파일**: gather/curriculum/EconomyCurriculum.java
- **작업**: generateMasterStage() — 완전 자동화 경제 루프. 농장→수확→거래→에메랄드→인챈트. 자급자족 시스템 구축.
- **상수**: 없음
- **의존**: 071

### 077. EconomyCurriculum — 현재 경제 단계 판별
- **파일**: gather/curriculum/EconomyCurriculum.java
- **작업**: detectEconStage(CompanionEntity companion) — 에메랄드 보유량, 거래 횟수, 인챈트 장비 유무 → 현재 경제 단계 판별.
- **상수**: 없음
- **의존**: 071

### 078. FarmingCurriculum — 농업 커리큘럼
- **파일**: gather/curriculum/FarmingCurriculum.java
- **작업**: class FarmingCurriculum. FarmStage enum(WHEAT, DIVERSE_CROPS, IRRIGATION, AUTO_FARM, MULTI_LAYER). 밀부터 시작 → 다양한 작물 → 자동 농장.
- **상수**: 없음
- **의존**: AutoCurriculumEngine (CODEX3)

### 079. FarmingCurriculum — 밀 단계
- **파일**: gather/curriculum/FarmingCurriculum.java
- **작업**: generateWheatStage() — 밀 씨앗 수집 → 첫 밭 갈기 → 파종 → 수확 경험. 농업 기초.
- **상수**: 없음
- **의존**: 078

### 080. FarmingCurriculum — 다양한 작물 단계
- **파일**: gather/curriculum/FarmingCurriculum.java
- **작업**: generateDiverseCropStage() — 감자/당근/비트루트/사탕수수/호박/수박 순차 학습. 각 작물 특성 이해.
- **상수**: 없음
- **의존**: 078

### 081. FarmingCurriculum — 관개 단계
- **파일**: gather/curriculum/FarmingCurriculum.java
- **작업**: generateIrrigationStage() — 물 배치 최적화 → 수분 범위 이해 → 효율적 밭 설계.
- **상수**: 없음
- **의존**: 078

### 082. FarmingCurriculum — 자동 농장 단계
- **파일**: gather/curriculum/FarmingCurriculum.java
- **작업**: generateAutoFarmStage() — 물 흐름 기반 자동 수확 → 호퍼 수집 → 반자동 파종. 레드스톤 기초 활용.
- **상수**: 없음
- **의존**: 078

### 083. FarmingCurriculum — 다층 농장 단계
- **파일**: gather/curriculum/FarmingCurriculum.java
- **작업**: generateMultiLayerStage() — 수직 농장 설계+건축 → 대규모 생산 → 거래 연계 대량 판매. 최종 농업 단계.
- **상수**: 없음
- **의존**: 078

### 084. CurriculumProgressDisplay — 진행도 데이터 수집
- **파일**: gather/curriculum/CurriculumProgressDisplay.java
- **작업**: class CurriculumProgressDisplay. collectAllProgress(SurvivalCurriculum, EconomyCurriculum, FarmingCurriculum) — 모든 커리큘럼 진행도 수집. ProgressData 반환.
- **상수**: 없음
- **의존**: 061, 071, 078

### 085. CurriculumProgressDisplay — 진행률 백분율 계산
- **파일**: gather/curriculum/CurriculumProgressDisplay.java
- **작업**: calculatePercentage(CurriculumType type) — 각 커리큘럼 완료/전체 비율 계산. 0~100%. 세부 단계별 진행률도.
- **상수**: 없음
- **의존**: 084

### 086. CurriculumProgressDisplay — 다음 목표 안내 데이터
- **파일**: gather/curriculum/CurriculumProgressDisplay.java
- **작업**: getNextMilestone() — 가장 가까운 다음 마일스톤. "철 갑옷까지 60%", "에메랄드 50개까지 30%" 등. 대화 시스템에 데이터 제공.
- **상수**: 없음
- **의존**: 084

### 087. CurriculumIntegrator — 커리큘럼 통합 관리
- **파일**: gather/curriculum/CurriculumIntegrator.java
- **작업**: class CurriculumIntegrator. 생존/경제/농업 커리큘럼 간 우선순위 조정. 위험 시 생존 우선. 안전 시 경제/농업 진행.
- **상수**: 없음
- **의존**: 061, 071, 078

### 088. CurriculumIntegrator — 상황별 커리큘럼 전환
- **파일**: gather/curriculum/CurriculumIntegrator.java
- **작업**: selectActiveCurriculum() — 체력 낮음 → 생존 우선. 식량 풍부 → 경제 진행. 마을 근처 → 거래 활성화. 동적 전환.
- **상수**: 없음
- **의존**: 087

### 089. CurriculumIntegrator — 커리큘럼 충돌 해결
- **파일**: gather/curriculum/CurriculumIntegrator.java
- **작업**: resolveConflict(CurriculumGoal a, CurriculumGoal b) — 두 커리큘럼 목표 충돌 시 우선순위 규칙. 생존 > 경제 > 농업. 긴급도 가중치.
- **상수**: 없음
- **의존**: 087

### 090. CurriculumIntegrator — 플레이어 지시 오버라이드
- **파일**: gather/curriculum/CurriculumIntegrator.java
- **작업**: applyPlayerOverride(String command) — "농사에 집중해" → 농업 커리큘럼 최우선. "돈 벌어" → 경제 우선. 플레이어 지시가 자동 커리큘럼보다 우선.
- **상수**: 없음
- **의존**: 087

### 091. CurriculumIntegrator — 일일 요약 생성
- **파일**: gather/curriculum/CurriculumIntegrator.java
- **작업**: generateDailySummary() — 하루 커리큘럼 진행 요약. "오늘: 밀 수확 3회, 거래 5회, 에메랄드 +12". 대화 시스템 연동.
- **상수**: 없음
- **의존**: 084

### 092. SurvivalCurriculum — 장비 점수 계산
- **파일**: gather/curriculum/SurvivalCurriculum.java
- **작업**: calculateGearScore(CompanionEntity companion) — 무기/갑옷/도구 재질 점수. 나무=1, 돌=2, 철=3, 다이아=4, 네더라이트=5. 인챈트 보너스.
- **상수**: 없음
- **의존**: 069

### 093. SurvivalCurriculum — 식량 안정도 평가
- **파일**: gather/curriculum/SurvivalCurriculum.java
- **작업**: evaluateFoodSecurity(CompanionEntity companion) — 보유 식량 종류/수량 + 농장 유무 + 동물 목장 유무 → 식량 안정도 점수 0~100.
- **상수**: 없음
- **의존**: 069

### 094. SurvivalCurriculum — 기지 안전도 평가
- **파일**: gather/curriculum/SurvivalCurriculum.java
- **작업**: evaluateBaseSafety(CompanionEntity companion) — 조명 레벨, 울타리, 침대, 상자, 화로 유무 → 기지 안전 점수. 몬스터 스폰 가능 여부.
- **상수**: 없음
- **의존**: 069

### 095. EconomyCurriculum — 시간당 에메랄드 수입 계산
- **파일**: gather/curriculum/EconomyCurriculum.java
- **작업**: calculateEmeraldPerHour() — 최근 거래 히스토리 기반 시간당 에메랄드 수입. 효율 개선 목표 설정.
- **상수**: 없음
- **의존**: 077

### 096. EconomyCurriculum — 최적 거래 루프 추천
- **파일**: gather/curriculum/EconomyCurriculum.java
- **작업**: recommendTradeLoop() — 보유 자원 + 주변 주민 → 최고 수익 거래 루프 계산. "밀 재배 → 빵 → 농부 판매" vs "감자 → 농부 판매" 비교.
- **상수**: 없음
- **의존**: 077

### 097. CurriculumNbtSerializer — 통합 NBT 직렬화
- **파일**: gather/curriculum/GatherCurriculumNbtSerializer.java
- **작업**: NbtCompound serialize(SurvivalCurriculum, EconomyCurriculum, FarmingCurriculum) — 3개 커리큘럼 상태 + 진행도 + 단계 전체 직렬화.
- **상수**: 없음
- **의존**: 061, 071, 078

### 098. CurriculumNbtSerializer — 통합 NBT 역직렬화
- **파일**: gather/curriculum/GatherCurriculumNbtSerializer.java
- **작업**: void deserialize(NbtCompound nbt, SurvivalCurriculum, EconomyCurriculum, FarmingCurriculum) — NBT에서 3개 커리큘럼 상태 복원.
- **상수**: 없음
- **의존**: 097

### 099. CurriculumIntegrator — 커리큘럼 리셋
- **파일**: gather/curriculum/CurriculumIntegrator.java
- **작업**: resetAll() — 모든 커리큘럼 초기화. 히스토리 유지. 플레이어 "처음부터 다시" 요청 시. 단계 NAKED/BARTER/WHEAT로 리셋.
- **상수**: 없음
- **의존**: 087

### 100. CurriculumIntegrator — tick() 통합
- **파일**: gather/curriculum/CurriculumIntegrator.java
- **작업**: tick() — 매 60틱마다 활성 커리큘럼 선택 → 현재 목표 체크 → 단계 전환 감지 → 진행도 갱신. CompanionBrain에 연결.
- **상수**: `TICK_INTERVAL = 60`
- **의존**: 087-099

---

## C. 자기 검증 — 농업/거래 (101-130)

### 101. FarmingVerifier — 수확량 검증
- **파일**: gather/verification/FarmingVerifier.java
- **작업**: class FarmingVerifier. verifyHarvestYield(CropType crop, int expected, int actual) — 목표 수확량 대비 실제 수확량 비교. 80%+ 성공, 50-80% 부분, 50% 미만 실패.
- **상수**: `SUCCESS_THRESHOLD = 0.8`, `PARTIAL_THRESHOLD = 0.5`
- **의존**: SelfVerificationEngine (CODEX3)

### 102. FarmingVerifier — 작물 성장률 검증
- **파일**: gather/verification/FarmingVerifier.java
- **작업**: verifyGrowthRate(CropType crop, int plantedCount, int grownCount, long elapsedTicks) — 예상 성장률 대비 실제. 빛/수분/비료 영향 고려.
- **상수**: 없음
- **의존**: 101

### 103. FarmingVerifier — 농장 건설 검증
- **파일**: gather/verification/FarmingVerifier.java
- **작업**: verifyFarmConstruction(BlockPos center, int expectedSize) — 밭 크기, 물 배치, 경작지 상태 확인. 설계대로 건설되었는지.
- **상수**: 없음
- **의존**: 101

### 104. FarmingVerifier — 관개 검증
- **파일**: gather/verification/FarmingVerifier.java
- **작업**: verifyIrrigation(BlockPos farmCenter) — 모든 경작지가 수분 공급 범위 내인지. 건조 경작지 감지. 물 부족 구역 보고.
- **상수**: 없음
- **의존**: 101

### 105. FarmingVerifier — 자동 수확 검증
- **파일**: gather/verification/FarmingVerifier.java
- **작업**: verifyAutoHarvest(int cycleCount, List<Integer> yields) — 자동 수확 사이클별 수확량 추적. 감소 추세 시 문제 감지(작물 미재파종, 밭 훼손).
- **상수**: 없음
- **의존**: 101

### 106. FarmingVerifier — 실패 원인 분석 (농업)
- **파일**: gather/verification/FarmingVerifier.java
- **작업**: analyzeFarmingFailure(VerificationResult result) — FarmFailureCause enum(LOW_LIGHT, NO_WATER, WRONG_BIOME, TRAMPLED, MOB_DAMAGE, MISSING_SEEDS). 환경 점검.
- **상수**: 없음
- **의존**: 101

### 107. FarmingVerifier — 빛 레벨 검증
- **파일**: gather/verification/FarmingVerifier.java
- **작업**: verifyLightLevel(BlockPos farmArea) — 농장 영역 빛 레벨 스캔. 9 미만 구역 감지 → 횃불 설치 추천. 작물별 최소 빛 레벨.
- **상수**: `MIN_CROP_LIGHT_LEVEL = 9`
- **의존**: 106

### 108. FarmingVerifier — 계절/바이옴 영향 검증
- **파일**: gather/verification/FarmingVerifier.java
- **작업**: verifyBiomeCompatibility(CropType crop, Biome biome) — 바이옴별 작물 적합성. 사막에서 밀 성장 가능 여부. 네더/엔드 불가 작물.
- **상수**: 없음
- **의존**: 106

### 109. TradeVerifier — 수익률 검증
- **파일**: gather/verification/TradeVerifier.java
- **작업**: class TradeVerifier. verifyProfitability(TradeRecord trade) — 투입 자원 가치 대비 획득 자원 가치. 이익률 계산. 손해 거래 감지.
- **상수**: `MIN_PROFIT_RATIO = 1.0`
- **의존**: SelfVerificationEngine (CODEX3)

### 110. TradeVerifier — 목표 아이템 획득 검증
- **파일**: gather/verification/TradeVerifier.java
- **작업**: verifyTargetAcquisition(Item targetItem, int targetCount, int actualCount) — 목표 아이템 필요 수량 대비 실제 획득. 달성률 계산.
- **상수**: 없음
- **의존**: 109

### 111. TradeVerifier — 에메랄드 수지 검증
- **파일**: gather/verification/TradeVerifier.java
- **작업**: verifyEmeraldBalance(int emeraldsBefore, int emeraldsAfter, int expectedGain) — 에메랄드 증감 확인. 예상 대비 실제 차이 분석.
- **상수**: 없음
- **의존**: 109

### 112. TradeVerifier — 거래 효율 검증
- **파일**: gather/verification/TradeVerifier.java
- **작업**: verifyTradeEfficiency(long timeTaken, int tradesCompleted) — 시간당 거래 횟수. 이동 시간 대비 거래 시간 비율. 루트 최적화 필요 여부.
- **상수**: 없음
- **의존**: 109

### 113. TradeVerifier — 주민 레벨업 검증
- **파일**: gather/verification/TradeVerifier.java
- **작업**: verifyLevelUp(UUID villagerId, int expectedLevel, int actualLevel) — 목표 레벨 도달 여부. 필요 거래 횟수 추정 정확도.
- **상수**: 없음
- **의존**: 109

### 114. TradeVerifier — 실패 원인 분석 (거래)
- **파일**: gather/verification/TradeVerifier.java
- **작업**: analyzeTradeFailure(VerificationResult result) — TradeFailureCause enum(VILLAGER_DEAD, VILLAGER_MOVED, OUT_OF_STOCK, INSUFFICIENT_PAYMENT, WRONG_VILLAGER). 원인 특정.
- **상수**: 없음
- **의존**: 109

### 115. TradeVerifier — 재고 소진 감지
- **파일**: gather/verification/TradeVerifier.java
- **작업**: detectStockDepletion(UUID villagerId, int offerIndex) — 거래 재고 소진 감지. 재입고 시간 예측. 대안 주민 추천.
- **상수**: 없음
- **의존**: 114

### 116. AnimalVerifier — 개체 수 검증
- **파일**: gather/verification/AnimalVerifier.java
- **작업**: class AnimalVerifier. verifyPopulation(AnimalType type, int targetCount, int actualCount) — 목표 개체 수 대비 실제. 교배 프로그램 효과 측정.
- **상수**: 없음
- **의존**: SelfVerificationEngine (CODEX3)

### 117. AnimalVerifier — 생산량 검증
- **파일**: gather/verification/AnimalVerifier.java
- **작업**: verifyProduction(AnimalType type, ProductType product, int expectedYield, int actualYield) — 양털/우유/달걀/고기 생산량 목표 대비 실제.
- **상수**: 없음
- **의존**: 116

### 118. AnimalVerifier — 목장 무결성 검증
- **파일**: gather/verification/AnimalVerifier.java
- **작업**: verifyPastureIntegrity(BlockPos pastureCenter) — 울타리 완전성, 문 존재, 동물 탈출 여부, 목장 크기 적정성 확인.
- **상수**: 없음
- **의존**: 116

### 119. AnimalVerifier — 실패 원인 분석 (동물)
- **파일**: gather/verification/AnimalVerifier.java
- **작업**: analyzeAnimalFailure(VerificationResult result) — AnimalFailureCause enum(FENCE_BROKEN, ANIMAL_ESCAPED, NO_FOOD, MOB_KILLED, OVERCROWDED, LIGHTNING). 원인 특정.
- **상수**: 없음
- **의존**: 116

### 120. AnimalVerifier — 교배 성공률 추적
- **파일**: gather/verification/AnimalVerifier.java
- **작업**: trackBreedingSuccess(AnimalType type) — 교배 시도 대비 성공률. 쿨다운 계산 정확성. 음식 종류별 효과.
- **상수**: 없음
- **의존**: 116

### 121. UtilityVerifier — 인챈트 결과 검증
- **파일**: gather/verification/UtilityVerifier.java
- **작업**: class UtilityVerifier. verifyEnchantResult(Item item, Enchantment expected) — 기대 인챈트 vs 실제 결과. 레벨/종류 일치 여부.
- **상수**: 없음
- **의존**: SelfVerificationEngine (CODEX3)

### 122. UtilityVerifier — 양조 결과 검증
- **파일**: gather/verification/UtilityVerifier.java
- **작업**: verifyBrewingResult(PotionType expected, Item actual) — 목표 포션 vs 실제 결과. 재료 순서 오류 감지.
- **상수**: 없음
- **의존**: 121

### 123. UtilityVerifier — 화로 효율 검증
- **파일**: gather/verification/UtilityVerifier.java
- **작업**: verifyFurnaceEfficiency(int inputCount, int outputCount, long timeTaken) — 투입 대비 산출 비율. 연료 효율. 시간 효율.
- **상수**: 없음
- **의존**: 121

### 124. UtilityVerifier — 낚시 수확 검증
- **파일**: gather/verification/UtilityVerifier.java
- **작업**: verifyFishingYield(int attempts, int catches, List<Item> items) — 시도 대비 성공률. 획득 아이템 가치. 보물 아이템 확률.
- **상수**: 없음
- **의존**: 121

### 125. GatherVerificationIntegrator — 통합 검증
- **파일**: gather/verification/GatherVerificationIntegrator.java
- **작업**: class GatherVerificationIntegrator. verify(GatherAction action) — 농업/거래/동물/유틸 검증기 라우팅. 액션 종류별 적절한 검증기 호출.
- **상수**: 없음
- **의존**: 101, 109, 116, 121

### 126. GatherVerificationIntegrator — 검증 통계 수집
- **파일**: gather/verification/GatherVerificationIntegrator.java
- **작업**: collectStats() — GatherVerificationStats(농업 성공률, 거래 이익률, 동물 증가율, 유틸 효율). 대시보드 데이터.
- **상수**: 없음
- **의존**: 125

### 127. GatherVerificationIntegrator — 검증 결과 → 커리큘럼 피드백
- **파일**: gather/verification/GatherVerificationIntegrator.java
- **작업**: feedbackToCurriculum(VerificationResult result, CurriculumIntegrator integrator) — 검증 결과를 커리큘럼 난이도/방향에 반영.
- **상수**: 없음
- **의존**: 087, 125

### 128. GatherVerificationIntegrator — NBT 직렬화
- **파일**: gather/verification/GatherVerificationNbtSerializer.java
- **작업**: NbtCompound serialize(GatherVerificationIntegrator integrator) — 검증 통계, 최근 결과 NBT 직렬화.
- **상수**: 없음
- **의존**: 126

### 129. GatherVerificationIntegrator — NBT 역직렬화
- **파일**: gather/verification/GatherVerificationNbtSerializer.java
- **작업**: void deserialize(NbtCompound nbt, GatherVerificationIntegrator integrator) — NBT에서 검증 상태 복원.
- **상수**: 없음
- **의존**: 128

### 130. GatherVerificationIntegrator — tick() 통합
- **파일**: gather/verification/GatherVerificationIntegrator.java
- **작업**: tick() — 완료된 농업/거래/동물/유틸 액션 감지 → 검증 실행 → 결과 처리 → 커리큘럼 피드백 → 통계 갱신. CompanionBrain에 연결.
- **상수**: `TICK_INTERVAL = 40`
- **의존**: 125-129

---

## D. 코드 자동 생성 — 농업/거래 (131-160)

### 131. GatherCodeGenerator — 기본 구조
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: class GatherCodeGenerator. 농업/거래/동물/유틸 영역 전용 코드 생성기. CodeGenerationEngine(CODEX3)에 도메인 특화 프롬프트 제공.
- **상수**: 없음
- **의존**: CodeGenerationEngine (CODEX3)

### 132. GatherCodeGenerator — 자동 농장 코드 생성
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: generateAutoFarmCode(CropType crop, int size) — "자동 사탕수수 농장" → LLM에 프롬프트(작물 종류, 크기, 물 배치, 호퍼 위치) → 건축+레드스톤 코드 생성.
- **상수**: 없음
- **의존**: 131

### 133. GatherCodeGenerator — 자동 수확기 코드 생성
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: generateAutoHarvesterCode(CropType crop) — 물 흐름 기반 자동 수확 시스템 코드. 피스톤 활용 사탕수수/호박/수박 자동 수확기.
- **상수**: 없음
- **의존**: 131

### 134. GatherCodeGenerator — 거래 최적화 코드 생성
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: generateTradeOptimizationCode(List<TradeOffer> offers) — "에메랄드 무한 루프 거래" → 최적 거래 순서 코드 생성. 할인/영웅 효과 고려.
- **상수**: 없음
- **의존**: 131

### 135. GatherCodeGenerator — 주민 농장 코드 생성
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: generateVillagerFarmCode() — 주민 기반 자동 농장(농부 주민이 수확 → 호퍼 수집) 설계+건축 코드. 최적 레이아웃.
- **상수**: 없음
- **의존**: 131

### 136. GatherCodeGenerator — 교배 시설 코드 생성
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: generateBreedingFacilityCode(AnimalType type) — 동물별 최적 교배 시설 설계. 소: 밀 디스펜서+울타리. 닭: 달걀 수집+호퍼.
- **상수**: 없음
- **의존**: 131

### 137. GatherCodeGenerator — 도축 시설 코드 생성
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: generateSlaughterhouseCode(AnimalType type) — 자동 도축 시설. 용암/높이 기반 자동 처리. 아이템 수집 호퍼.
- **상수**: 없음
- **의존**: 131

### 138. GatherCodeGenerator — 낚시 시설 코드 생성
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: generateFishingFacilityCode() — AFK 낚시 시설 설계+건축 코드. 트립와이어 기반 자동 낚시(서버 규칙 내).
- **상수**: 없음
- **의존**: 131

### 139. GatherCodeGenerator — 양조 자동화 코드 생성
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: generateBrewingAutomationCode(PotionType target) — 양조기+호퍼 기반 자동 양조. 재료 자동 투입. 결과물 자동 수집.
- **상수**: 없음
- **의존**: 131

### 140. GatherCodeGenerator — 인챈트 최적화 코드 생성
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: generateEnchantOptimizationCode(Item target, Enchantment desired) — 최적 인챈트 전략. 레벨 조절 기법(리셋+재시도). 비용 최소화.
- **상수**: 없음
- **의존**: 131

### 141. GatherCodeGenerator — 농업 프롬프트 템플릿
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: buildFarmingPrompt(CropType crop, int size, Biome biome) — 농업 코드 생성 전용 프롬프트. 작물 특성, 바이옴 제약, 물 배치 규칙 포함.
- **상수**: 없음
- **의존**: 131

### 142. GatherCodeGenerator — 거래 프롬프트 템플릿
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: buildTradePrompt(List<TradeOffer> offers, int emeralds) — 거래 코드 생성 프롬프트. 현재 오퍼, 보유 자원, 목표 아이템 포함.
- **상수**: 없음
- **의존**: 131

### 143. GatherCodeGenerator — 동물 프롬프트 템플릿
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: buildAnimalPrompt(AnimalType type, int population) — 동물 관리 코드 생성 프롬프트. 현재 개체 수, 목표, 시설 상태 포함.
- **상수**: 없음
- **의존**: 131

### 144. GatherCodeGenerator — 유틸리티 프롬프트 템플릿
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: buildUtilityPrompt(String utilityType, Map<String,Object> context) — 범용 유틸 프롬프트. 인챈트/양조/화로/정리 등.
- **상수**: 없음
- **의존**: 131

### 145. GatherCodeGenerator — RegistryLexicon 연동
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: enrichWithRegistry(String prompt) — 작물/동물/거래 관련 아이템/블록 정보를 RegistryLexicon에서 추출 → 프롬프트에 포함. 환각 방지.
- **상수**: 없음
- **의존**: RegistryLexicon

### 146. GatherCodeGenerator — 새 작물 전략 자동 생성
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: generateNewCropStrategy(CropType crop) — 기존 스킬에 없는 작물 전략 자동 생성. LLM에게 작물 특성 전달 → 재배 코드 생성.
- **상수**: 없음
- **의존**: 131

### 147. GatherCodeGenerator — 새 동물 전략 자동 생성
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: generateNewAnimalStrategy(AnimalType type) — 기존 스킬에 없는 동물 관리 전략 생성. 교배/수확/시설 코드 자동 생성.
- **상수**: 없음
- **의존**: 131

### 148. GatherCodeGenerator — 새 거래 전략 자동 생성
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: generateNewTradeStrategy(VillagerProfession profession) — 직업별 최적 거래 전략 생성. 새 직업 발견 시 전략 자동 생성.
- **상수**: 없음
- **의존**: 131

### 149. GatherCodeGenerator — 코드 안전성 추가 검증
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: validateGatherCode(String code) — 농업/거래 특화 검증. 무한 교배 방지, 과도한 블록 파괴 방지, 거래 횟수 제한. 도메인 규칙 검증.
- **상수**: `MAX_TRADES_PER_CYCLE = 100`, `MAX_BREED_PER_CYCLE = 20`
- **의존**: 131

### 150. GatherCodeGenerator — 레드스톤 코드 검증
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: validateRedstoneCode(String code) — 레드스톤 배선 유효성. 신호 거리 제한(15블록), 리피터 필요 여부, 레드스톤 루프 감지.
- **상수**: `MAX_REDSTONE_SIGNAL = 15`
- **의존**: 149

### 151. GatherCodeGenerator — 생성 코드 테스트 실행
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: testExecution(String code, Map<String,Object> mockContext) — 생성된 코드를 모의 컨텍스트로 테스트. 실제 월드 변경 없이 논리 검증.
- **상수**: 없음
- **의존**: 131

### 152. GatherCodeGenerator — 코드 → 스킬 자동 등록
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: autoRegisterSkill(String code, String taskDescription) — 생성+검증+테스트 통과 코드를 SkillLibrary에 자동 등록. 카테고리 자동 분류.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 153. GatherCodeGenerator — 기존 스킬 개선 요청
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: improveExistingSkill(SkillRecord skill) — 성공률 낮은 농업/거래 스킬 → LLM에 개선 요청. 실패 원인+환경 정보 포함.
- **상수**: 없음
- **의존**: 131

### 154. GatherCodeGenerator — 계절 적응 코드 생성
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: generateSeasonalAdaptation(CropType crop, Biome currentBiome) — 바이옴 변경 시 작물 전략 자동 재생성. 사막→숲 이동 시 적합 작물 변경.
- **상수**: 없음
- **의존**: 131

### 155. GatherCodeGenerator — 다중 작물 코드 생성
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: generateMultiCropFarm(List<CropType> crops, int totalSize) — 여러 작물 동시 재배 농장 코드. 구획 분리, 물 공유, 수확 순서.
- **상수**: 없음
- **의존**: 132

### 156. GatherCodeGenerator — 식량 자급자족 코드 생성
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: generateFoodSelfSufficiency() — 농장+목장+낚시 통합 식량 시스템 코드. 다양한 식량원 확보. 배고픔 관리.
- **상수**: 없음
- **의존**: 131

### 157. GatherCodeGenerator — 비용 제어
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: checkCostBudget() — GatherCodeGenerator 전용 비용 한도. 시간당 $0.20 제한. 캐시 우선. 유사 기존 스킬 있으면 생성 건너뛰기.
- **상수**: `GATHER_HOURLY_COST_LIMIT = 0.20`
- **의존**: 131

### 158. GatherCodeGenerator — NBT 직렬화
- **파일**: gather/codegen/GatherCodeGenNbtSerializer.java
- **작업**: NbtCompound serialize(GatherCodeGenerator generator) — 캐시, 비용, 생성 로그 NBT 직렬화.
- **상수**: 없음
- **의존**: 131

### 159. GatherCodeGenerator — NBT 역직렬화
- **파일**: gather/codegen/GatherCodeGenNbtSerializer.java
- **작업**: void deserialize(NbtCompound nbt, GatherCodeGenerator generator) — NBT에서 캐시, 비용 상태 복원.
- **상수**: 없음
- **의존**: 158

### 160. GatherCodeGenerator — tick() 통합
- **파일**: gather/codegen/GatherCodeGenerator.java
- **작업**: tick() — 비동기 코드 생성 완료 체크 → 검증 → 등록. 개선 요청 큐 처리. 비용 리셋(시간별). CompanionBrain에 연결.
- **상수**: `TICK_INTERVAL = 40`
- **의존**: 131-159

---

## E. 크로스 도메인 스킬 (161-180)

### 161. CrossDomainSkillEngine — 기본 구조
- **파일**: gather/crossdomain/CrossDomainSkillEngine.java
- **작업**: class CrossDomainSkillEngine. 농업+거래+동물+유틸 도메인 간 연합 스킬 생성 및 관리. 자원 흐름 최적화.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 162. CrossDomainSkillEngine — 밀→빵→거래 연합 스킬
- **파일**: gather/crossdomain/CrossDomainSkillEngine.java
- **작업**: createWheatBreadTradeSkill() — 밀 수확 → 작업대에서 빵 제작 → 농부 주민에게 빵 판매 → 에메랄드 획득. 전체 체인 단일 스킬.
- **상수**: 없음
- **의존**: 001, 032

### 163. CrossDomainSkillEngine — 감자→농부거래 연합 스킬
- **파일**: gather/crossdomain/CrossDomainSkillEngine.java
- **작업**: createPotatoTradeSkill() — 감자 대량 수확 → 농부 주민에게 직접 판매. 빵보다 제작 불필요. 효율 비교 데이터.
- **상수**: 없음
- **의존**: 002, 032

### 164. CrossDomainSkillEngine — 양 사육→양털→침대 연합
- **파일**: gather/crossdomain/CrossDomainSkillEngine.java
- **작업**: createSheepWoolBedSkill() — 양 교배 → 양털 수확 → 침대 제작 → 수면 기지 구축. 초반 생존 필수 체인.
- **상수**: 없음
- **의존**: 017, 021, 043

### 165. CrossDomainSkillEngine — 소 사육→가죽→갑옷 연합
- **파일**: gather/crossdomain/CrossDomainSkillEngine.java
- **작업**: createCowLeatherArmorSkill() — 소 사육 → 도축 → 가죽 수집 → 가죽 갑옷 제작. 초반 방어구 확보.
- **상수**: 없음
- **의존**: 016, 027

### 166. CrossDomainSkillEngine — 전투→전리품→장비 강화 연합
- **파일**: gather/crossdomain/CrossDomainSkillEngine.java
- **작업**: createCombatLootUpgradeSkill() — 몹 사냥 → 전리품(뼈/화약/끈 등) 수집 → 유용 아이템 제작(화살/TNT/리드). 전투 이익 극대화.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 167. CrossDomainSkillEngine — 농업+동물 식량 안정 연합
- **파일**: gather/crossdomain/CrossDomainSkillEngine.java
- **작업**: createFoodSecuritySkill() — 작물 다양화 + 동물 사육 + 음식 조리 통합. 다양한 식량원 확보. 배고픔 항상 충분.
- **상수**: 없음
- **의존**: 001, 016, 044

### 168. CrossDomainSkillEngine — 사탕수수→종이→인챈트 연합
- **파일**: gather/crossdomain/CrossDomainSkillEngine.java
- **작업**: createSugarCaneToEnchantSkill() — 사탕수수 재배 → 종이 제작 → 책 제작 → 책장 → 인챈트 테이블 레벨 30. 인챈트 인프라 구축.
- **상수**: 없음
- **의존**: 005, 053

### 169. CrossDomainSkillEngine — 에메랄드→인챈트 북→장비 강화
- **파일**: gather/crossdomain/CrossDomainSkillEngine.java
- **작업**: createEmeraldToEnchantSkill() — 에메랄드 축적 → 사서 주민에서 인챈트 북 구매 → 모루로 장비 인챈트. 최종 장비 강화 루프.
- **상수**: 없음
- **의존**: 033, 034, 051

### 170. CrossDomainSkillEngine — 네더 와트→포션→전투 강화
- **파일**: gather/crossdomain/CrossDomainSkillEngine.java
- **작업**: createPotionCombatSkill() — 네더 와트 재배 → 포션 양조(힘/재생/내화) → 전투 전 포션 사용. 전투력 극대화.
- **상수**: 없음
- **의존**: 008, 046

### 171. CrossDomainSkillEngine — 자원 흐름 최적화
- **파일**: gather/crossdomain/CrossDomainSkillEngine.java
- **작업**: optimizeResourceFlow() — 도메인 간 자원 의존성 그래프 분석. 병목 자원 식별. "밀 부족이 거래+식량 모두 제한" → 밀 생산 증가 우선.
- **상수**: 없음
- **의존**: 161

### 172. CrossDomainSkillEngine — 자원 의존성 그래프
- **파일**: gather/crossdomain/CrossDomainSkillEngine.java
- **작업**: buildDependencyGraph() — Map<Item, List<SkillRecord>> 자원→스킬 매핑. 자원 부족 시 영향받는 스킬 체인 계산.
- **상수**: 없음
- **의존**: 171

### 173. CrossDomainSkillEngine — 병목 자원 식별
- **파일**: gather/crossdomain/CrossDomainSkillEngine.java
- **작업**: identifyBottleneck() — 자원 의존성 그래프에서 가장 많은 스킬이 의존하는 부족 자원. 우선 수집 대상.
- **상수**: 없음
- **의존**: 172

### 174. CrossDomainSkillEngine — 연합 스킬 자동 발견
- **파일**: gather/crossdomain/CrossDomainSkillEngine.java
- **작업**: discoverCrossDomainSkills() — 기존 스킬의 입출력 분석 → 자동 체인 발견. "A의 출력이 B의 입력" → 연합 스킬 제안.
- **상수**: 없음
- **의존**: 161

### 175. CrossDomainSkillEngine — 연합 스킬 효율 평가
- **파일**: gather/crossdomain/CrossDomainSkillEngine.java
- **작업**: evaluateChainEfficiency(List<String> skillChain) — 연합 스킬 체인의 시간/자원 효율 계산. 개별 실행 대비 통합 실행 이점.
- **상수**: 없음
- **의존**: 174

### 176. CrossDomainSkillEngine — 연합 스킬 실패 시 롤백
- **파일**: gather/crossdomain/CrossDomainSkillEngine.java
- **작업**: handleChainFailure(String failedStep, List<String> completedSteps) — 체인 중간 실패 시 완료된 단계 상태 보존. 실패 단계부터 재시도 또는 대안.
- **상수**: 없음
- **의존**: 161

### 177. CrossDomainSkillEngine — 경제 루프 최적화
- **파일**: gather/crossdomain/CrossDomainSkillEngine.java
- **작업**: optimizeEconomyLoop() — 재배→수확→제작→거래→구매 전체 경제 루프 최적화. 시간당 에메랄드 수입 최대화.
- **상수**: 없음
- **의존**: 171

### 178. CrossDomainSkillEngine — 식량 루프 최적화
- **파일**: gather/crossdomain/CrossDomainSkillEngine.java
- **작업**: optimizeFoodLoop() — 재배+사육+조리 통합 식량 루프. 다양성+수량+영양 밸런스(포만도/포화도).
- **상수**: 없음
- **의존**: 171

### 179. CrossDomainSkillEngine — NBT 직렬화
- **파일**: gather/crossdomain/CrossDomainNbtSerializer.java
- **작업**: NbtCompound serialize(CrossDomainSkillEngine engine) — 연합 스킬 목록, 자원 그래프, 최적화 상태 직렬화.
- **상수**: 없음
- **의존**: 172

### 180. CrossDomainSkillEngine — tick() 통합
- **파일**: gather/crossdomain/CrossDomainSkillEngine.java
- **작업**: tick() — 매 120틱마다 자원 그래프 갱신 → 병목 식별 → 연합 스킬 발견 → 효율 재평가. CompanionBrain에 연결.
- **상수**: `TICK_INTERVAL = 120`
- **의존**: 161-179

---

## F. 스킬 적응/진화 (181-200)

### 181. SkillAdaptationEngine — 기본 구조
- **파일**: gather/adaptation/SkillAdaptationEngine.java
- **작업**: class SkillAdaptationEngine. 환경 변화 감지 → 기존 스킬 자동 적응 → 새 스킬 확장 → 효율 추적. 스킬 진화 관리.
- **상수**: 없음
- **의존**: SkillLibrary (CODEX3)

### 182. SkillAdaptationEngine — 바이옴 변경 감지
- **파일**: gather/adaptation/SkillAdaptationEngine.java
- **작업**: detectBiomeChange(Biome previous, Biome current) — 바이옴 전환 감지 → 해당 바이옴 전용 스킬 활성화. 부적합 스킬 비활성화.
- **상수**: 없음
- **의존**: 181

### 183. SkillAdaptationEngine — 바이옴별 스킬 적응
- **파일**: gather/adaptation/SkillAdaptationEngine.java
- **작업**: adaptSkillsToBiome(Biome biome) — 사막: 선인장 농사 활성화, 밀 비효율 표시. 타이가: 베리 수확 추가. 바이옴별 스킬 세트 전환.
- **상수**: 없음
- **의존**: 182

### 184. SkillAdaptationEngine — 새 자원 발견 시 확장
- **파일**: gather/adaptation/SkillAdaptationEngine.java
- **작업**: onNewResourceDiscovered(Item resource) — 처음 보는 자원 발견 → 관련 스킬 존재 확인 → 없으면 코드 생성 요청. "다이아 처음 발견 → 다이아 채굴 스킬 생성".
- **상수**: 없음
- **의존**: 131

### 185. SkillAdaptationEngine — 플레이어 피드백 스킬 튜닝
- **파일**: gather/adaptation/SkillAdaptationEngine.java
- **작업**: applyPlayerFeedback(String skillName, String feedback) — "이 농장 더 크게" → 크기 파라미터 조정. "양 더 많이" → 목표 개체 수 증가. 스킬 파라미터 실시간 조정.
- **상수**: 없음
- **의존**: 181

### 186. SkillAdaptationEngine — 스킬 효율 시간 추적
- **파일**: gather/adaptation/SkillAdaptationEngine.java
- **작업**: trackEfficiencyOverTime(String skillName) — 스킬 효율(시간당 자원, 성공률) 시계열 데이터. 효율 하락 추세 감지 → 개선 트리거.
- **상수**: `EFFICIENCY_WINDOW_SIZE = 20`
- **의존**: 181

### 187. SkillAdaptationEngine — 효율 하락 시 자동 개선
- **파일**: gather/adaptation/SkillAdaptationEngine.java
- **작업**: autoOptimize(String skillName) — 효율 20% 이상 하락 감지 → 원인 분석(자원 고갈? 환경 변화?) → 코드 재생성 또는 파라미터 조정.
- **상수**: `EFFICIENCY_DROP_THRESHOLD = 0.2`
- **의존**: 186

### 188. SkillAdaptationEngine — 최적 스킬 자동 선택
- **파일**: gather/adaptation/SkillAdaptationEngine.java
- **작업**: selectBestSkill(String task) — 동일 목표 달성 가능 스킬 중 현재 환경에서 최적 선택. 성공률+효율+비용 종합 점수.
- **상수**: 없음
- **의존**: 181

### 189. SkillAdaptationEngine — 차원 이동 시 스킬 전환
- **파일**: gather/adaptation/SkillAdaptationEngine.java
- **작업**: onDimensionChange(String dimension) — 오버월드→네더: 네더 전용 스킬 활성화. 네더→엔드: 엔드 전용. 차원별 스킬 프리셋.
- **상수**: 없음
- **의존**: 182

### 190. SkillAdaptationEngine — 스킬 진화 히스토리
- **파일**: gather/adaptation/SkillAdaptationEngine.java
- **작업**: List<SkillEvolutionRecord> evolutionHistory. 스킬 변경/적응/개선 이력 기록. 어떤 환경에서 어떤 변경이 효과적이었는지 학습.
- **상수**: `MAX_EVOLUTION_HISTORY = 300`
- **의존**: 181

### 191. SkillAdaptationEngine — 진화 패턴 학습
- **파일**: gather/adaptation/SkillAdaptationEngine.java
- **작업**: learnEvolutionPatterns() — 히스토리에서 "사막 진입 → 관개 스킬 파라미터 변경 → 성공" 패턴 학습. 같은 상황 재발 시 즉시 적용.
- **상수**: 없음
- **의존**: 190

### 192. SkillAdaptationEngine — 스킬 추천
- **파일**: gather/adaptation/SkillAdaptationEngine.java
- **작업**: recommendSkills() — 현재 환경+보유 자원+목표 기반 학습 추천 스킬 목록. "이 바이옴에서는 이 스킬을 배우면 좋겠어" 제안.
- **상수**: 없음
- **의존**: 181

### 193. SkillAdaptationEngine — 스킬 퇴화 방지
- **파일**: gather/adaptation/SkillAdaptationEngine.java
- **작업**: preventSkillDecay(List<String> coreSkills) — 핵심 스킬(식량 확보, 기본 전투, 제작) 목록 유지. 이 스킬들은 decay 면제. 항상 사용 가능.
- **상수**: 없음
- **의존**: SkillLifecycleManager (CODEX3)

### 194. SkillAdaptationEngine — 날씨 적응
- **파일**: gather/adaptation/SkillAdaptationEngine.java
- **작업**: adaptToWeather(Weather weather) — 비: 실내 작업 우선. 천둥: 안전 우선. 맑음: 농업/탐색 우선. 날씨별 활동 우선순위 조정.
- **상수**: 없음
- **의존**: 181

### 195. SkillAdaptationEngine — 시간대 적응
- **파일**: gather/adaptation/SkillAdaptationEngine.java
- **작업**: adaptToTimeOfDay(long gameTime) — 낮: 야외 활동(농업/채굴/탐색). 밤: 실내 활동(제작/정리/인챈트). 일출/일몰 전환.
- **상수**: 없음
- **의존**: 181

### 196. SkillAdaptationEngine — 위험 레벨 적응
- **파일**: gather/adaptation/SkillAdaptationEngine.java
- **작업**: adaptToDangerLevel(double dangerScore) — 위험 높음: 전투/방어 스킬 우선. 위험 낮음: 경제/건축 스킬 우선. 동적 위험 평가.
- **상수**: `HIGH_DANGER_THRESHOLD = 0.7`
- **의존**: 181

### 197. SkillAdaptationEngine — 인벤토리 기반 적응
- **파일**: gather/adaptation/SkillAdaptationEngine.java
- **작업**: adaptToInventory(Map<Item,Integer> inventory) — 식량 부족 → 농업/사냥 우선. 자원 풍부 → 건축/인챈트 우선. 인벤토리 상태 기반 활동 조정.
- **상수**: 없음
- **의존**: 181

### 198. SkillAdaptationEngine — NBT 직렬화
- **파일**: gather/adaptation/AdaptationNbtSerializer.java
- **작업**: NbtCompound serialize(SkillAdaptationEngine engine) — 진화 히스토리, 효율 데이터, 적응 상태 NBT 직렬화.
- **상수**: 없음
- **의존**: 190

### 199. SkillAdaptationEngine — NBT 역직렬화
- **파일**: gather/adaptation/AdaptationNbtSerializer.java
- **작업**: void deserialize(NbtCompound nbt, SkillAdaptationEngine engine) — NBT에서 진화 히스토리, 효율 데이터 복원.
- **상수**: 없음
- **의존**: 198

### 200. SkillAdaptationEngine — tick() 통합
- **파일**: gather/adaptation/SkillAdaptationEngine.java
- **작업**: tick() — 매 100틱마다 환경 변화 체크 → 바이옴/차원/날씨/시간 적응 → 효율 추적 → 자동 개선 체크. CompanionBrain에 연결.
- **상수**: `TICK_INTERVAL = 100`
- **의존**: 181-199

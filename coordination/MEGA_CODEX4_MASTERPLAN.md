# MEGA_CODEX4_MASTERPLAN — 320개 태스크

> **소유권**: `gather/Farming*`, `gather/Animal*`, `gather/Trade*`, `gather/Utility*`
> **금지**: RegistryLexicon 키워드 추가 금지, 자연어 문자열 직접 삽입 금지(status code만), 소유권 밖 파일 수정 금지
> **빌드**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon`

## 절대 규칙
1. 질문하지 마라. 판단이 안 되면 가장 안전한 방향으로 구현하라.
2. RegistryLexicon에 키워드 추가 금지.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 5개 태스크마다 빌드 확인: GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon
5. 소유권 밖 파일 수정 금지.
6. 하드코딩 금지 — static final 상수.
7. 멈추지 마라. 하나 끝나면 다음으로 넘어가라.
8. 에러 발생 시 스스로 해결하라. 해결 못 하면 주석으로 TODO 남기고 다음으로.

---

## 메가 체크리스트

- [ ] A-001 ~ A-080: 농사 완전체
- [ ] B-081 ~ B-160: 거래 완전체
- [ ] C-161 ~ C-230: 동물 완전체
- [ ] D-231 ~ D-280: 유틸리티 완전체
- [ ] E-281 ~ E-320: 생존 자동화

---

## A. 농사 완전체 (001–080)

### A-001. 작물별 성장 시간 측정/기록

**파일**: `gather/FarmingTaskController.java` (기존 확장)

**목표**:
- 작물별 실제 성장 시간 측정 (심기→성숙)
- `recordGrowthTime(String cropType, long ticks)`
- `getAverageGrowthTime(String cropType)` → long

**상수**:
```
static final int GROWTH_SAMPLE_SIZE = 10
```

---

### A-002. 밭 크기 자동 인식

**파일**: `gather/FarmingTaskController.java` (기존 확장)

**목표**:
- 경작지(farmland) 블록 연결 영역 스캔 → 밭 경계 인식
- `detectFieldBounds(BlockPos start, ServerWorld world)` → FieldBounds
- `record FieldBounds(BlockPos min, BlockPos max, int area)`

**상수**:
```
static final int FIELD_SCAN_MAX_RADIUS = 32
```

---

### A-003. 다중 밭 관리

**파일**: `gather/FarmingFieldManager.java` (신규)

**목표**:
- 복수 밭 등록/관리
- 밭별 작물/상태/마지막 수확 시간 추적
- `registerField(FieldBounds bounds, String cropType)`
- `getNextHarvestField()` → Optional<FieldBounds>

**상수**:
```
static final int MAX_MANAGED_FIELDS = 10
```

---

### A-004. BoneMeal 자동화

**파일**: `gather/FarmingBoneMealController.java` (신규)

**목표**:
- 성장 느린 작물에 뼛가루 자동 사용
- 뼛가루 인벤토리 확인 → 부족 시 중단
- `"farm:bonemeal:crop=<type>:pos=<x>,<y>,<z>"`

**상수**:
```
static final int BONEMEAL_MIN_STOCK = 5
```

---

### A-005. 수확 후 자동 재식

**파일**: `gather/FarmingTaskController.java` (기존 확장)

**목표**:
- 수확 완료 → 같은 위치에 같은 씨앗 자동 심기
- 씨앗 부족 시 `"farm:replant:no_seeds:crop=<type>"`

---

### A-006. 성장 예측 스케줄

**파일**: `gather/FarmingGrowthPredictor.java` (신규)

**목표**:
- 학습된 성장 시간 기반 수확 가능 시점 예측
- `predictHarvestTime(String cropType, long plantedTick)` → long
- `"farm:predict:crop=<type>:harvest_at=<tick>"`

---

### A-007. 씨앗 부족 대응

**파일**: `gather/FarmingSeedManager.java` (신규)

**목표**:
- 씨앗 재고 모니터링
- 부족 시 경보 + 수확물에서 씨앗 추출 우선
- `"farm:seed_low:type=<crop>:remaining=<N>"`

**상수**:
```
static final int SEED_LOW_THRESHOLD = 10
static final int SEED_CRITICAL_THRESHOLD = 3
```

---

### A-008. 수확량 통계

**파일**: `gather/FarmingStatsCollector.java` (신규)

**목표**:
- 작물별 수확량 통계 (회당/일당/총계)
- `getYieldPerHarvest(String cropType)` → float
- `"farm:stats:crop=<type>:avg_yield=<N>:total=<M>"`

---

### A-009. 작물 다양화

**파일**: `gather/FarmingCropDiversifier.java` (신규)

**목표**:
- 단일 작물 의존도 감소 → 최소 3종 유지
- `getDiversityScore()` → float (0.0~1.0)
- `suggestCrop()` → String (부족한 작물 추천)

**상수**:
```
static final int MIN_CROP_TYPES = 3
static final float DIVERSITY_TARGET = 0.6f
```

---

### A-010. 밭 경계 탐지

**파일**: `gather/FarmingTaskController.java` (기존 확장)

**목표**:
- farmland 끝 → 울타리/길/비경작지 경계 인식
- `detectBoundary(FieldBounds field, ServerWorld world)` → List<BlockPos>

---

### A-011. 수확 경로 최적화

**파일**: `gather/FarmingPathOptimizer.java` (신규)

**목표**:
- 밭 내 수확 순서 최적화 (지그재그 패턴)
- 이동 거리 최소화
- `optimizePath(FieldBounds field, BlockPos start)` → List<BlockPos>

---

### A-012. 자동 밭 확장

**파일**: `gather/AutoFieldExpander.java` (기존 확장)

**목표**:
- 수요 증가 시 밭 자동 확장 계획
- 인접 빈 공간 탐색
- `"farm:expand:direction=<dir>:blocks=<N>"`

**상수**:
```
static final int EXPANSION_SIZE = 4
```

---

### A-013. 작물 순환 스케줄러

**파일**: `gather/CropRotationScheduler.java` (기존 확장)

**목표**:
- 밭별 작물 순환 스케줄 관리
- 같은 작물 연속 3회 → 순환 권장
- `getNextCrop(String currentCrop, int consecutiveCount)` → String

**상수**:
```
static final int MAX_CONSECUTIVE_SAME_CROP = 3
```

---

### A-014. 관개 시스템 (물 블록)

**파일**: `gather/FarmingIrrigationChecker.java` (신규)

**목표**:
- farmland 수분 상태 확인
- 건조 블록 감지 → 물 배치 계획
- `"farm:irrigation:dry_blocks=<N>:water_needed=<M>"`

**상수**:
```
static final int WATER_RANGE = 4
```

---

### A-015. 밭 보호 (울타리)

**파일**: `gather/FarmingFenceChecker.java` (신규)

**목표**:
- 밭 주변 울타리 존재 확인
- 미설치 → 울타리 설치 태스크 제안
- `"farm:fence:missing_sides=<N>"`

---

### A-016. 수확 예측 달력

**파일**: `gather/HarvestCalendar.java` (기존 확장)

**목표**:
- 모든 밭의 예상 수확 시점 달력
- `getUpcomingHarvests(int lookAheadTicks)` → List<HarvestEvent>

---

### A-017. 씨앗 은행

**파일**: `gather/FarmingSeedBank.java` (신규)

**목표**:
- 씨앗 종류별 저장소 관리
- 자동 보충/분배
- `deposit(String seedType, int count)` / `withdraw(String seedType, int count)` → int

**상수**:
```
static final int SEED_BANK_MAX_PER_TYPE = 128
```

---

### A-018. 비료 자동화

**파일**: `gather/FarmingFertilizer.java` (신규)

**목표**:
- 컴포스터 활용 뼛가루 생산 자동화
- 잉여 작물 → 컴포스터 투입
- `"farm:compost:input=<item>:bonemeal=<N>"`

---

### A-019. 다층 농장

**파일**: `gather/FarmingMultiLevelPlanner.java` (신규)

**목표**:
- 수직 다층 농장 설계/관리
- 층별 관개/조명 확인
- `"farm:multilevel:floors=<N>:total_area=<M>"`

**상수**:
```
static final int FLOOR_HEIGHT = 4
static final int MAX_FLOORS = 5
```

---

### A-020. 농장 효율 대시보드

**파일**: `gather/FarmEfficiencyDashboard.java` (기존 확장)

**목표**:
- 농장 전체 효율 종합 보고
- 밭별 수확률, 성장 속도, 자원 효율
- `"farm:dashboard:fields=<N>:efficiency=<pct>:yield_per_tick=<f>"`

---

### A-021. 에메랄드 사이클 자동화 — 작물→거래→에메랄드

**파일**: `gather/FarmingEmeraldCycle.java` (신규)

**목표**:
- 농산물 → 상인 거래 → 에메랄드 자동 사이클
- 최적 작물 선택 (에메랄드 교환 비율 기준)
- `"farm:emerald_cycle:crop=<type>:emeralds_per_stack=<N>"`

---

### A-022. 작물 성장 단계 모니터링

**파일**: `gather/FarmingGrowthMonitor.java` (신규)

**목표**:
- 각 작물의 현재 성장 단계 추적
- `getGrowthStage(BlockPos cropPos, ServerWorld world)` → int
- `"farm:growth:pos=<x>,<y>,<z>:stage=<N>/<max>"`

---

### A-023. 자동 잡초 제거

**파일**: `gather/FarmingWeedRemover.java` (신규)

**목표**:
- 밭 내 잡풀(tall_grass, dandelion 등) 자동 제거
- `"farm:weed_removed:count=<N>"`

---

### A-024. 밭 토양 품질 분석

**파일**: `gather/FarmingSoilAnalyzer.java` (신규)

**목표**:
- farmland 습윤 상태/바이옴/고도 기반 품질 점수
- `analyzeSoil(BlockPos pos, ServerWorld world)` → int (0-100)

---

### A-025. 수확물 자동 분류

**파일**: `gather/FarmingHarvestSorter.java` (신규)

**목표**:
- 수확물 자동 분류: 씨앗/식량/거래용
- `sort(ItemStack harvest)` → HarvestCategory

**enum**:
```
enum HarvestCategory { SEED, FOOD, TRADE, CRAFT_MATERIAL }
```

---

### A-026. 밭 작물 성숙도 맵

**파일**: `gather/FarmingMaturityMap.java` (신규)

**목표**:
- 밭 전체 성숙도 맵 (각 블록별 성숙 여부)
- `getMatureCount(FieldBounds field)` → int
- `"farm:maturity:field=<id>:mature=<N>:total=<M>"`

---

### A-027. 계절 기반 작물 추천

**파일**: `gather/FarmingSeasonAdvisor.java` (신규)

**목표**:
- 바이옴/날씨 기반 작물 추천
- `recommendCrop(String biome, String weather)` → String

---

### A-028. 수확량 예측 모델

**파일**: `gather/FarmingYieldPredictor.java` (신규)

**목표**:
- 밭 크기 × 예상 수확률 → 수확량 예측
- `predictYield(FieldBounds field, String cropType)` → int

---

### A-029. 밭 관리 우선순위

**파일**: `gather/FarmingFieldPrioritizer.java` (신규)

**목표**:
- 복수 밭 중 관리 우선순위 결정
- 성숙도/긴급도/거리 가중
- `prioritize(List<FieldBounds> fields, BlockPos companionPos)` → List<FieldBounds>

---

### A-030. 자동 밭 생성

**파일**: `gather/FarmingFieldCreator.java` (신규)

**목표**:
- 빈 땅에 새 밭 자동 생성 (밭갈기→물→울타리→씨앗)
- `"farm:field_created:size=<WxD>:crop=<type>"`

**상수**:
```
static final int DEFAULT_FIELD_WIDTH = 9
static final int DEFAULT_FIELD_DEPTH = 9
```

---

### A-031. 밭 피해 감지

**파일**: `gather/FarmingDamageDetector.java` (신규)

**목표**:
- 몹 답밭, 물 침식, 작물 파괴 감지
- `"farm:damage:type=<t>:affected=<N>"`

---

### A-032. 밭 복구

**파일**: `gather/FarmingFieldRepair.java` (신규)

**목표**:
- 피해 밭 복구 (재경작, 재파종)
- `"farm:repair:blocks=<N>:seeds=<M>"`

---

### A-033. 수확 축제

**파일**: `gather/HarvestCelebration.java` (기존 확장)

**목표**:
- 대량 수확 시 축하 이벤트
- 감정 EXCITED 전이
- `"farm:celebration:yield=<N>:crop=<type>"`

**상수**:
```
static final int CELEBRATION_THRESHOLD = 64
```

---

### A-034. 농사 보고서 생성

**파일**: `gather/FarmReportGenerator.java` (기존 확장)

**목표**:
- 농사 종합 보고서 (밭 수, 작물 종류, 수확량, 효율)
- `"farm:report:fields=<N>:crops=<M>:total_yield=<Y>"`

---

### A-035. 작물 가격표 (거래 연동)

**파일**: `gather/FarmingTradePrice.java` (신규)

**목표**:
- 각 작물의 에메랄드 교환 비율 조회/캐시
- `getPrice(String cropType)` → Optional<TradeRatio>

---

### A-036. 최적 밭 레이아웃 계산

**파일**: `gather/FarmingLayoutOptimizer.java` (신규)

**목표**:
- 물 블록 위치 최적화 (9x9 패턴 등)
- `calculateOptimalLayout(int width, int depth)` → FieldLayout

---

### A-037. 밤 농사 가능 여부

**파일**: `gather/FarmingNightPolicy.java` (신규)

**목표**:
- 야간 농사 안전성 판단
- 조명 충분 + 울타리 → 야간 가능
- `canFarmAtNight(FieldBounds field, ServerWorld world)` → boolean

---

### A-038. 씨앗 교환 전략

**파일**: `gather/FarmingSeedTradeStrategy.java` (신규)

**목표**:
- 잉여 씨앗 ↔ 부족 씨앗 상인 거래
- `"farm:seed_trade:give=<type>:<N>:get=<type>:<M>"`

---

### A-039. 작물 위험 감지

**파일**: `gather/FarmingCropRiskDetector.java` (신규)

**목표**:
- 작물 근처 용암/물/몹 위험 감지
- `"farm:crop_risk:type=<risk>:field=<id>"`

---

### A-040. 밭 조명 관리

**파일**: `gather/FarmingLightManager.java` (신규)

**목표**:
- 밭 조명 부족 → 횃불 설치 계획
- `"farm:lighting:dark_spots=<N>:torches_needed=<M>"`

---

### A-041 ~ A-050. 작물별 전문 관리

**파일**: 각각 신규 또는 FarmingTaskController 확장

- A-041. 밀(wheat) 전문 — 파종→성장→수확→씨앗 순환
- A-042. 감자(potato) 전문 — 독감자 분류
- A-043. 당근(carrot) 전문 — 동물 먹이 연동
- A-044. 비트(beetroot) 전문 — 씨앗 소모 많음 대응
- A-045. 수박(melon) 전문 — 줄기/열매 분리 수확
- A-046. 호박(pumpkin) 전문 — 줄기/열매 + 조각 활용
- A-047. 사탕수수(sugar_cane) 전문 — 수변 밭 관리
- A-048. 선인장(cactus) 전문 — 사막 밭 + 모래 기반
- A-049. 카카오(cocoa) 전문 — 정글 나무 의존
- A-050. 네더 와트(nether_wart) 전문 — 소울샌드 밭

각 작물: 전용 성장 시간/씨앗 관리/수확 방법/특수 조건 처리

---

### A-051. 자동 파종 패턴

**파일**: `gather/FarmingPlantingPattern.java` (신규)

**목표**:
- 줄파종/교차파종/혼작 패턴
- `getPattern(String cropType, FieldBounds field)` → List<PlantingInstruction>

---

### A-052. 수확 후 토양 회복

**파일**: `gather/FarmingSoilRecovery.java` (신규)

**목표**:
- 수확 후 farmland 상태 확인/복구
- 밟힘 → 재경작

---

### A-053. 밭 물 흐름 분석

**파일**: `gather/FarmingWaterFlowAnalyzer.java` (신규)

**목표**:
- 물 배치 후 흐름 방향/범위 분석
- 관개 효율 계산

---

### A-054. 잉여 작물 저장소

**파일**: `gather/FarmingSurplusStorage.java` (신규)

**목표**:
- 잉여 수확물 지정 상자에 저장
- 상자 위치 MemorySystem POI 등록
- `"farm:stored:item=<type>:count=<N>:chest=<x>,<y>,<z>"`

---

### A-055. 밭 자동 순찰

**파일**: `gather/FarmingPatrol.java` (신규)

**목표**:
- 등록된 밭 주기적 순찰
- 피해/성숙/문제 감지
- `"farm:patrol:fields_checked=<N>:issues=<M>"`

**상수**:
```
static final int PATROL_INTERVAL_TICKS = 2400
```

---

### A-056 ~ A-060. 농사 자동화 파이프라인

- A-056. 밭생성→파종 파이프라인
- A-057. 성장모니터→수확 파이프라인
- A-058. 수확→분류→저장 파이프라인
- A-059. 잉여→거래→에메랄드 파이프라인
- A-060. 씨앗부족→상인구매→파종 파이프라인

각 파이프라인: 단계별 자동 진행, 실패 시 재시도

---

### A-061. 밭 효율 비교

**파일**: `gather/FarmingFieldComparator.java` (신규)

**목표**:
- 복수 밭 효율 비교 (수확량/면적, 관개율 등)
- `compare(FieldBounds a, FieldBounds b)` → ComparisonResult

---

### A-062. 밭 폐쇄 판단

**파일**: `gather/FarmingFieldRetirement.java` (신규)

**목표**:
- 효율 낮은 밭 폐쇄 판단
- `shouldRetire(FieldBounds field)` → boolean

**상수**:
```
static final float RETIREMENT_EFFICIENCY_THRESHOLD = 0.3f
```

---

### A-063. 작물 성장 촉진 전략

**파일**: `gather/FarmingGrowthAccelerator.java` (신규)

**목표**:
- 뼛가루/조명/관개 최적화로 성장 촉진
- `"farm:accelerate:strategy=<s>:estimated_speedup=<pct>"`

---

### A-064. 밭 보안 시스템

**파일**: `gather/FarmingSecuritySystem.java` (신규)

**목표**:
- 울타리+조명+감시 종합 보안
- `getSecurityScore(FieldBounds field)` → int (0-100)

---

### A-065. 자동 퇴비 생산

**파일**: `gather/FarmingCompostManager.java` (신규)

**목표**:
- 잡풀/잉여 작물 → 컴포스터 → 뼛가루
- `"farm:compost:produced=<N>"`

---

### A-066. 밭 날씨 대비

**파일**: `gather/FarmingWeatherPrep.java` (신규)

**목표**:
- 비 예보 → 관개 불필요 판단
- 가뭄 → 추가 물 배치

---

### A-067. 밭 동물 피해 방지

**파일**: `gather/FarmingAnimalProofing.java` (신규)

**목표**:
- 동물 밭 침입 방지 (울타리+문)
- `"farm:animal_proof:fenced=<bool>:gated=<bool>"`

---

### A-068. 농장 일지

**파일**: `gather/FarmingJournal.java` (신규)

**목표**:
- 농사 활동 일지 기록
- 파종/수확/비료/문제 이력

**상수**:
```
static final int MAX_JOURNAL_ENTRIES = 100
```

---

### A-069. 밭 면적 최적화

**파일**: `gather/FarmingAreaOptimizer.java` (신규)

**목표**:
- 수요 대비 최적 밭 면적 계산
- `calculateOptimalArea(int dailyDemand, float yieldPerBlock)` → int

---

### A-070. 농사 AI 총괄 매니저

**파일**: `gather/FarmingAIManager.java` (신규)

**목표**:
- 모든 농사 하위 시스템 통합 관리
- 틱마다 밭 상태 확인, 수확/파종/관개 자동 실행
- `tick(CompanionEntity companion, ServerWorld world)` → List<String>

---

### A-071 ~ A-080. 특수 농업 시스템

- A-071. 버섯 농장 — 어두운 환경 + 균사체
- A-072. 나무 농장 — 묘목→나무→벌목 자동화
- A-073. 꽃 농장 — 장식/염료용 꽃 재배
- A-074. 켈프(해조류) 농장 — 수중 농업
- A-075. 대나무 농장 — 빠른 성장 활용
- A-076. 베리 농장 — 달콤한 베리 수확 (가시 주의)
- A-077. 드립리프 농장 — 동굴 특수 작물
- A-078. 글로우 베리 농장 — 동굴 조명+식량
- A-079. 이끼 농장 — 뼛가루 기반 확산
- A-080. 농사 시스템 건강 체크 — 전체 시스템 진단

---

## B. 거래 완전체 (081–160)

### B-081. 가격 학습 (상인별 비교)

**파일**: `gather/TradeTaskController.java` (기존 확장)

**목표**:
- 상인별 아이템 가격 기록/비교
- `recordPrice(String merchantId, String item, int price)`
- `getBestPrice(String item)` → Optional<TradeOffer>

---

### B-082. 재고 추적

**파일**: `gather/TradeInventoryTracker.java` (신규)

**목표**:
- 상인별 재고/쿨다운 상태 추적
- `isAvailable(String merchantId, String item)` → boolean
- `"trade:stock:merchant=<id>:item=<item>:available=<bool>"`

---

### B-083. 이익률 계산

**파일**: `gather/TradeProfitCalculator.java` (기존 확장)

**목표**:
- 거래별 이익률 계산
- 원가(수집 비용) vs 판매가
- `calculateProfit(String item, int buyPrice, int sellPrice)` → float

---

### B-084. 일괄 거래 최적화

**파일**: `gather/TradeBatchOptimizer.java` (신규)

**목표**:
- 복수 아이템 일괄 거래 시 최적 순서/조합
- `optimizeBatch(List<TradeOffer> offers, int budget)` → List<TradeOffer>

---

### B-085. 거래 실패 원인 세분화

**파일**: `gather/TradeFailureAnalyzer.java` (신규)

**목표**:
- 실패 유형: NO_STOCK, NO_EMERALDS, MERCHANT_GONE, COOLDOWN, INVENTORY_FULL
- `"trade:failed:reason=<r>:merchant=<id>:item=<item>"`

**enum**:
```
enum TradeFailureReason { NO_STOCK, NO_EMERALDS, MERCHANT_GONE, COOLDOWN, INVENTORY_FULL, UNKNOWN }
```

---

### B-086. 상인 위치 갱신

**파일**: `gather/TradeTaskController.java` (기존 확장)

**목표**:
- 상인 이동 시 위치 갱신
- MemorySystem POI 업데이트
- `"trade:merchant_moved:id=<id>:new_pos=<x>,<y>,<z>"`

---

### B-087. 쿨다운 추적

**파일**: `gather/TradeCooldownTracker.java` (신규)

**목표**:
- 상인별 거래 쿨다운 추적
- `getCooldownRemaining(String merchantId)` → int (ticks)
- `"trade:cooldown:merchant=<id>:remaining=<ticks>"`

**상수**:
```
static final int DEFAULT_TRADE_COOLDOWN = 6000
```

---

### B-088. 에메랄드 수급 계획

**파일**: `gather/TradeEmeraldPlanner.java` (신규)

**목표**:
- 에메랄드 수입/지출 예측
- 부족 시 수입원(농산물 거래/채굴) 추천
- `"trade:emerald_plan:current=<N>:projected=<M>:action=<a>"`

---

### B-089. 아이템 우선순위

**파일**: `gather/TradeItemPrioritizer.java` (신규)

**목표**:
- 구매 희망 아이템 우선순위 관리
- 긴급도(장비 부족)+유용도 가중
- `getPurchasePriority()` → List<String>

---

### B-090. 오퍼 스캔

**파일**: `gather/TradeOfferScanner.java` (신규)

**목표**:
- 상인 접근 → 전체 오퍼 스캔/기록
- `scanOffers(String merchantId)` → List<TradeOffer>
- `"trade:scan:merchant=<id>:offers=<N>"`

---

### B-091. 인벤토리 최적화 (거래 전)

**파일**: `gather/TradeInventoryOptimizer.java` (신규)

**목표**:
- 거래 전 인벤토리 정리 (불필요 아이템 저장)
- 거래 후 인벤토리 정리

---

### B-092. 특수 거래 감지 (마법 도서)

**파일**: `gather/TradeSpecialOfferDetector.java` (신규)

**목표**:
- 인챈트 도서, 다이아 장비 등 특수 거래 감지
- `"trade:special:item=<id>:enchantment=<e>:price=<N>"`

---

### B-093. 거래 통계 요약

**파일**: `gather/TradeStatsCollector.java` (신규)

**목표**:
- 총 거래 횟수, 총 수입/지출, 이익률 통계
- `"trade:stats:total=<N>:profit=<M>:best_deal=<item>"`

---

### B-094. 거래 목표 설정

**파일**: `gather/TradeGoalManager.java` (신규)

**목표**:
- 거래 목표 (에메랄드 100개, 다이아 장비 구매 등)
- `setGoal(String goalType, int target)`
- `"trade:goal:type=<t>:progress=<N>/<M>"`

---

### B-095. 상인 신뢰도 시스템

**파일**: `gather/TradeReliabilityTracker.java` (신규)

**목표**:
- 상인별 신뢰도 (거래 성공률, 가격 안정성)
- `getReliability(String merchantId)` → float (0.0~1.0)

---

### B-096. 시장 분석 (가격 트렌드)

**파일**: `gather/MarketAnalyzer.java` (기존 확장)

**목표**:
- 아이템별 가격 추이 분석
- 상승/하락/안정 트렌드
- `"trade:market:item=<id>:trend=<up|down|stable>"`

---

### B-097. 거래 네트워크

**파일**: `gather/TradeNetworkManager.java` (신규)

**목표**:
- 복수 상인 간 연쇄 거래 (A에서 사서 B에게 팔기)
- `findArbitrage()` → Optional<List<TradeStep>>

---

### B-098. 거래 자동화 루프

**파일**: `gather/TradeAutomationLoop.java` (기존 확장)

**목표**:
- 수확→이동→거래→복귀 자동 루프
- `"trade:auto_loop:cycle=<N>:earned=<M>"`

---

### B-099. 리스크 관리

**파일**: `gather/TradeRiskManager.java` (기존 확장)

**목표**:
- 거래 리스크 평가 (상인 소실, 가격 변동)
- `assessRisk(TradeOffer offer)` → float

---

### B-100. 수익 보고서

**파일**: `gather/TradeProfitReport.java` (기존 확장)

**목표**:
- 일일/세션 수익 보고서
- `"trade:profit_report:period=<p>:revenue=<R>:cost=<C>:net=<N>"`

---

### B-101. 상인 직업별 분류

**파일**: `gather/TradeProfessionCatalog.java` (신규)

**목표**:
- 상인 직업별(farmer, librarian, toolsmith 등) 카탈로그
- 직업별 주요 거래 아이템 매핑

---

### B-102. 상인 레벨 추적

**파일**: `gather/TradeMerchantLevelTracker.java` (신규)

**목표**:
- 상인 거래 레벨 추적 (Novice→Master)
- 레벨업 시 새 오퍼 알림

---

### B-103. 거래 예약 시스템

**파일**: `gather/TradeReservationSystem.java` (신규)

**목표**:
- 쿨다운 끝나면 자동 거래 예약
- `reserve(String merchantId, String item, int count)`

---

### B-104. 에메랄드 저축 계획

**파일**: `gather/TradeEmeraldSavings.java` (신규)

**목표**:
- 에메랄드 저축 목표 + 지출 한도
- `"trade:savings:target=<N>:current=<M>:budget=<B>"`

**상수**:
```
static final int DEFAULT_SAVINGS_TARGET = 64
static final float SPENDING_LIMIT_PCT = 0.3f
```

---

### B-105. 거래소 위치 등록

**파일**: `gather/TradeLocationRegistry.java` (신규)

**목표**:
- 거래 자주 하는 위치(마을) 등록
- `registerTradePost(BlockPos pos, String villageName)`

---

### B-106. 상인 재보충 예측

**파일**: `gather/TradeRestockPredictor.java` (신규)

**목표**:
- 상인 재보충 시점 예측
- `predictRestock(String merchantId)` → long (ticks)

---

### B-107. 거래 효율 비교 (상인 간)

**파일**: `gather/TradeEfficiencyComparator.java` (신규)

**목표**:
- 같은 아이템 → 가장 효율적인 상인 선택
- 거리+가격+재고 종합

---

### B-108. 대량 거래 전략

**파일**: `gather/TradeBulkStrategy.java` (신규)

**목표**:
- 대량 거래 시 가격 할인/상인 분산
- `planBulkTrade(String item, int count)` → List<TradeStep>

---

### B-109. 거래 일지

**파일**: `gather/TradeJournal.java` (신규)

**목표**:
- 모든 거래 기록 일지
- `logTrade(String merchantId, String item, int price, boolean success)`

**상수**:
```
static final int MAX_JOURNAL_SIZE = 200
```

---

### B-110. 화폐 관리 (에메랄드 + 아이템 가치)

**파일**: `gather/TradeCurrencyManager.java` (신규)

**목표**:
- 에메랄드 + 아이템 총 자산 가치 계산
- `getNetWorth()` → int (에메랄드 환산)

---

### B-111 ~ B-120. 직업별 거래 전략

**파일**: 각각 신규

- B-111. `gather/TradeStrategyFarmer.java` — 농부 (작물↔에메랄드)
- B-112. `gather/TradeStrategyLibrarian.java` — 사서 (인챈트 도서)
- B-113. `gather/TradeStrategyToolsmith.java` — 도구공 (도구)
- B-114. `gather/TradeStrategyWeaponsmith.java` — 무기공 (무기)
- B-115. `gather/TradeStrategyArmorer.java` — 갑옷공 (갑옷)
- B-116. `gather/TradeStrategyCleric.java` — 성직자 (물약 재료)
- B-117. `gather/TradeStrategyButcher.java` — 정육점 (고기)
- B-118. `gather/TradeStrategyLeatherworker.java` — 가죽공 (가죽)
- B-119. `gather/TradeStrategyShepherd.java` — 목양업자 (양모)
- B-120. `gather/TradeStrategyFletcher.java` — 화살공 (화살)

각 전략: 해당 직업 최적 거래 루프, 이익 극대화

---

### B-121. 상인 발견 알림

**파일**: `gather/TradeAlertSystem.java` (기존 확장)

**목표**:
- 새 상인/방랑 상인 발견 즉시 알림
- `"trade:alert:new_merchant:profession=<p>:pos=<x>,<y>,<z>"`

---

### B-122. 거래 실패 복구

**파일**: `gather/TradeFailureRecovery.java` (신규)

**목표**:
- 거래 실패 시 자동 복구 (재시도/대체 상인)
- `recover(TradeFailureReason reason)` → Optional<TradeStep>

---

### B-123. 상인 보호 시스템

**파일**: `gather/TradeMerchantProtector.java` (신규)

**목표**:
- 중요 상인 주변 적 몹 경계
- 상인 위험 감지 → 알림

---

### B-124. 거래 자동 완료 감지

**파일**: `gather/TradeCompletionDetector.java` (신규)

**목표**:
- 거래 목표 달성 감지
- `"trade:goal_complete:type=<t>:achieved=<N>"`

---

### B-125. 거래 최적 타이밍

**파일**: `gather/TradeTimingOptimizer.java` (신규)

**목표**:
- 상인 쿨다운/재보충 타이밍 맞춤 거래
- 대기 vs 다른 작업 판단

---

### B-126. 생산→거래 파이프라인

**파일**: `gather/ProductionTradePipeline.java` (기존 확장)

**목표**:
- 생산(농사/채굴) → 거래 자동 연결
- 가장 이익 높은 생산물 우선

---

### B-127. 투자 포트폴리오

**파일**: `gather/InvestmentPortfolio.java` (기존 확장)

**목표**:
- 에메랄드 투자 포트폴리오 (장비/자원/저축 배분)
- `"trade:portfolio:equipment=<pct>:resources=<pct>:savings=<pct>"`

---

### B-128. 거래 보험

**파일**: `gather/TradeInsurance.java` (기존 확장)

**목표**:
- 거래 손실 방지 (최소 이익 보장)
- 손실 거래 자동 회피

---

### B-129. 경제 보고서 생성기

**파일**: `gather/EconomyReportGenerator.java` (기존 확장)

**목표**:
- 종합 경제 보고서 (자산/수입/지출/투자)
- `"trade:economy_report:net_worth=<N>:daily_income=<M>"`

---

### B-130. 거래 전략 선택기

**파일**: `gather/TradeStrategySelector.java` (기존 확장)

**목표**:
- 상황별 최적 거래 전략 자동 선택
- `selectStrategy(TradeContext context)` → TradeStrategy

---

### B-131 ~ B-140. 거래 시나리오 핸들러

- B-131. 첫 거래 시나리오 (상인 발견→접근→오퍼 확인→거래)
- B-132. 에메랄드 부족 시나리오 (수입원 탐색→수집→거래)
- B-133. 장비 업그레이드 시나리오 (현재 장비→필요 장비→거래 계획)
- B-134. 대량 구매 시나리오 (건축 자재 등)
- B-135. 방랑 상인 시나리오 (제한 시간 내 거래)
- B-136. 상인 레벨업 시나리오 (반복 거래→새 오퍼 해금)
- B-137. 가격 하락 대응 시나리오 (매도 타이밍)
- B-138. 희귀 아이템 발견 시나리오 (인챈트 도서 등)
- B-139. 복수 마을 연계 시나리오 (마을 간 차익 거래)
- B-140. 긴급 구매 시나리오 (식량/장비 긴급 조달)

각 핸들러: 시나리오 감지 → 자동 전략 실행

---

### B-141 ~ B-150. 거래 유틸리티

- B-141. 가격 기록 직렬화/역직렬화 (NBT)
- B-142. 상인 ID 생성/관리
- B-143. 거래 로그 압축
- B-144. 거래 알림 빈도 조절
- B-145. 거래 안전 검사 (사기 거래 감지)
- B-146. 에메랄드 분산 저장
- B-147. 거래 통계 시각화 데이터
- B-148. 거래 시스템 건강 체크
- B-149. 거래 설정 관리
- B-150. 거래 실패 보고서

---

### B-151 ~ B-160. 거래 고급 기능

- B-151. 거래 AI 의사결정 엔진 (`gather/TradeDecisionEngine.java`)
- B-152. 상인 관계 관리 (거래 빈도 기반)
- B-153. 마을 경제 시뮬레이션
- B-154. 거래 달력 (최적 거래 시점)
- B-155. 아이템 가치 평가 엔진
- B-156. 거래 루트 최적화 (마을 순회)
- B-157. 거래 퀘스트 생성 (자동 목표)
- B-158. 거래 학습 데이터 공유
- B-159. 거래 경쟁 분석 (다른 동반자와)
- B-160. 거래 시스템 총괄 매니저 (`gather/TradeSystemManager.java`)

---

## C. 동물 완전체 (161–230)

### C-161. 개체수 목표 관리

**파일**: `gather/AnimalTaskController.java` (기존 확장)

**목표**:
- 동물 종류별 목표 개체수 설정
- 목표 미달 → 번식 우선, 초과 → 도축 판단
- `setTargetCount(String animalType, int target)`

**상수**:
```
static final int DEFAULT_TARGET_COUNT = 8
```

---

### C-162. 번식 스케줄

**파일**: `gather/AnimalBreedingScheduler.java` (신규)

**목표**:
- 번식 쿨다운 기반 스케줄링
- `getNextBreedTime(String animalType)` → long
- `"animal:breed:type=<type>:next=<tick>"`

**상수**:
```
static final int BREEDING_COOLDOWN_TICKS = 6000
```

---

### C-163. 먹이 부족 예측

**파일**: `gather/FeedStockManager.java` (기존 확장)

**목표**:
- 먹이 소비 속도 기반 부족 시점 예측
- `predictFeedShortage(String feedType)` → long
- `"animal:feed_low:type=<feed>:remaining=<N>:depletes_in=<ticks>"`

---

### C-164. 동물 분류 (번식/식용/자원)

**파일**: `gather/AnimalClassifier.java` (신규)

**목표**:
- 동물별 역할 분류
- cow → {milk, leather, beef}, sheep → {wool, mutton}, chicken → {egg, feather, chicken}
- `classify(String animalType)` → Set<AnimalRole>

**enum**:
```
enum AnimalRole { BREEDING, FOOD, RESOURCE, PET }
```

---

### C-165. 새끼 성장 추적

**파일**: `gather/AnimalGrowthTracker.java` (신규)

**목표**:
- 새끼 동물 성장 시간 추적
- `getTimeToAdult(Entity baby)` → long
- `"animal:baby:type=<type>:adult_in=<ticks>"`

**상수**:
```
static final int BABY_GROWTH_TICKS = 24000
```

---

### C-166. 탈출 감지

**파일**: `gather/AnimalEscapeDetector.java` (신규)

**목표**:
- 울타리 밖 동물 감지
- `"animal:escaped:type=<type>:count=<N>:pen=<id>"`

---

### C-167. 최적 번식 시기

**파일**: `gather/BreedingOptimizer.java` (기존 확장)

**목표**:
- 먹이 여유+공간+개체수 기반 최적 번식 판단
- `shouldBreed(String animalType)` → boolean

---

### C-168. 건강 모니터링

**파일**: `gather/AnimalHealthMonitor.java` (신규)

**목표**:
- 동물 체력 모니터링
- 낮은 체력 → 위험 경보
- `"animal:health_low:type=<type>:hp=<N>:pos=<x>,<y>,<z>"`

**상수**:
```
static final float ANIMAL_HEALTH_WARNING_PCT = 0.3f
```

---

### C-169. 울타리 감지/상태 확인

**파일**: `gather/AnimalPenDetector.java` (신규)

**목표**:
- 울타리 영역 감지 → 사육장 인식
- 울타리 파손 감지
- `"animal:pen:pos=<x>,<y>,<z>:intact=<bool>:size=<N>"`

---

### C-170. 동물 통계

**파일**: `gather/AnimalStatsDashboard.java` (기존 확장)

**목표**:
- 종류별 개체수/번식횟수/생산물 통계
- `"animal:stats:type=<type>:count=<N>:bred=<M>:produced=<P>"`

---

### C-171. 자동 사육장 설계

**파일**: `gather/PenDesigner.java` (기존 확장)

**목표**:
- 동물 수 기반 최적 사육장 크기 계산
- 울타리+문+먹이통 배치 계획

**상수**:
```
static final int BLOCKS_PER_ANIMAL = 4
static final int MIN_PEN_SIZE = 16
```

---

### C-172. 양모 수확 자동화

**파일**: `gather/AnimalProductHarvester.java` (기존 확장)

**목표**:
- 양 가위질 자동화
- 성장 완료 양 감지 → 가위질
- `"animal:shear:count=<N>:wool=<M>"`

---

### C-173. 우유 수확 자동화

**파일**: `gather/AnimalProductHarvester.java` (기존 확장)

**목표**:
- 소 우유 수확 (빈 양동이 필요)
- `"animal:milk:count=<N>"`

---

### C-174. 달걀 수집 자동화

**파일**: `gather/AnimalProductHarvester.java` (기존 확장)

**목표**:
- 닭 주변 달걀 아이템 자동 수집
- `"animal:eggs:collected=<N>"`

---

### C-175. 세대 관리

**파일**: `gather/GenerationTracker.java` (기존 확장)

**목표**:
- 동물 세대 수 추적
- 오래된 개체 → 도축 우선

---

### C-176. 동물 교역

**파일**: `gather/AnimalTradeAdvisor.java` (신규)

**목표**:
- 동물 관련 거래 조언 (양모→에메랄드 등)
- `getAnimalTradeAdvice()` → List<String>

---

### C-177. 동물 보호

**파일**: `gather/AnimalProtectionSystem.java` (기존 확장)

**목표**:
- 적 몹으로부터 동물 보호
- 위협 감지 → 사육장 주변 순찰 우선순위 상승

---

### C-178 ~ C-190. 동물별 전문 관리

- C-178. 소(cow) — 우유+가죽+번식+도축 종합
- C-179. 양(sheep) — 양모 색상별 관리
- C-180. 닭(chicken) — 달걀 수집+깃털+도축
- C-181. 돼지(pig) — 당근 먹이+안장
- C-182. 토끼(rabbit) — 가죽+고기+행운의 발
- C-183. 말(horse) — 길들이기+안장+갑옷
- C-184. 라마(llama) — 대상 운송
- C-185. 고양이(cat) — 크리퍼 퇴치
- C-186. 늑대(wolf) — 전투 동반
- C-187. 앵무새(parrot) — 근처 몹 경보
- C-188. 꿀벌(bee) — 벌집+꿀+수분
- C-189. 여우(fox) — 아이템 수집
- C-190. 거북(turtle) — 거북 등딱지

각 동물: 전용 먹이/번식/생산물/특수 능력 관리

---

### C-191. 사육장 조명 관리

**파일**: `gather/AnimalPenLightingManager.java` (신규)

**목표**:
- 사육장 조명 부족 → 횃불 설치
- 적 스폰 방지

---

### C-192. 사육장 확장

**파일**: `gather/AnimalPenExpander.java` (신규)

**목표**:
- 개체수 증가 → 사육장 확장 계획
- `"animal:pen_expand:direction=<dir>:blocks=<N>"`

---

### C-193. 동물 이동 (사육장→사육장)

**파일**: `gather/AnimalRelocator.java` (신규)

**목표**:
- 동물을 한 사육장에서 다른 곳으로 유인 이동
- 먹이 유인 방식

---

### C-194. 먹이 자동 보충

**파일**: `gather/AnimalAutoFeeder.java` (신규)

**목표**:
- 먹이통/농장에서 사육장으로 먹이 자동 운반
- `"animal:auto_feed:type=<feed>:delivered=<N>"`

---

### C-195. 동물 인구 성장 모델

**파일**: `gather/AnimalPopulationModel.java` (신규)

**목표**:
- 번식률/사망률 기반 개체수 예측
- `predictPopulation(String type, int ticks)` → int

---

### C-196. 도축 판단 엔진

**파일**: `gather/AnimalSlaughterDecider.java` (신규)

**목표**:
- 목표 초과 + 먹이 부족 → 도축 대상 선정
- 늙은/여분 개체 우선
- `selectForSlaughter(String type, int excess)` → List<Entity>

---

### C-197. 동물 생산물 저장

**파일**: `gather/AnimalProductStorage.java` (신규)

**목표**:
- 양모/우유/달걀/고기 지정 상자 저장
- `"animal:stored:product=<p>:count=<N>:chest=<x>,<y>,<z>"`

---

### C-198. 동물 축제

**파일**: `gather/AnimalFestival.java` (기존 확장)

**목표**:
- 목표 개체수 달성 축하
- `"animal:festival:type=<type>:count=<N>"`

---

### C-199. 사육장 보안 점검

**파일**: `gather/AnimalPenSecurityChecker.java` (신규)

**목표**:
- 울타리 완전성 + 조명 + 문 상태 종합
- `"animal:security:pen=<id>:score=<N>"`

---

### C-200. 동물 일지

**파일**: `gather/AnimalJournal.java` (신규)

**목표**:
- 번식/도축/생산/탈출 이력 기록
- `"animal:journal:entries=<N>"`

**상수**:
```
static final int MAX_JOURNAL_SIZE = 100
```

---

### C-201 ~ C-210. 동물 자동화 파이프라인

- C-201. 먹이 수집→번식→개체수 관리 파이프라인
- C-202. 양모 수확→염색→저장 파이프라인
- C-203. 우유 수확→저장→요리 파이프라인
- C-204. 달걀 수집→요리/번식 파이프라인
- C-205. 도축→고기→요리→저장 파이프라인
- C-206. 가죽 수집→갑옷 제작 파이프라인
- C-207. 꿀벌 관리→벌꿀→설탕 파이프라인
- C-208. 말 길들이기→장비→운송 파이프라인
- C-209. 늑대 길들이기→전투 동반 파이프라인
- C-210. 동물 거래 파이프라인 (생산물→상인)

---

### C-211 ~ C-220. 동물 유틸리티

- C-211. 동물 소리 감지 (고통/배고픔 추정)
- C-212. 동물 행동 분석 (이동 패턴)
- C-213. 사육장 효율 비교
- C-214. 동물 먹이 효율 분석
- C-215. 동물 생산성 순위
- C-216. 사육장 청소 (아이템 정리)
- C-217. 동물 이름표 관리
- C-218. 동물 수송 계획 (먼 거리)
- C-219. 동물 스트레스 시뮬레이션 (과밀 → 효율 하락)
- C-220. 동물 다양성 점수

---

### C-221 ~ C-230. 동물 시스템 완성

- C-221. 동물 시스템 NBT 직렬화
- C-222. 동물 알림 시스템 (탄생/탈출/도축)
- C-223. 동물 시스템 건강 체크
- C-224. 동물 설정 관리
- C-225. 동물 학습 데이터 (번식 성공률 등)
- C-226. 동물 위치 추적기
- C-227. 동물 보고서 생성기
- C-228. 동물 목표 관리자
- C-229. 동물 이벤트 버스
- C-230. 동물 시스템 총괄 매니저 (`gather/AnimalSystemManager.java`)

---

## D. 유틸리티 완전체 (231–280)

### D-231. 침대 수면 전 안전 확인

**파일**: `gather/UtilityTaskController.java` (기존 확장)

**목표**:
- 수면 전 주변 적 확인
- `"utility:sleep:safe=<bool>:nearby_hostiles=<N>"`

**상수**:
```
static final int SLEEP_SAFETY_RADIUS = 16
```

---

### D-232. 수면 후 확인

**파일**: `gather/UtilityTaskController.java` (기존 확장)

**목표**:
- 수면 후 시간/상태 확인
- `"utility:woke_up:time=<tick>:health=<hp>"`

---

### D-233. 화로 연료 자동 보충

**파일**: `gather/UtilityFurnaceManager.java` (신규)

**목표**:
- 화로 연료 잔량 확인 → 자동 보충
- `"utility:furnace:fuel_added=<item>:count=<N>"`

**상수**:
```
static final int FUEL_LOW_THRESHOLD = 2
```

---

### D-234. 제련 완료 감지/회수

**파일**: `gather/UtilityFurnaceManager.java` (신규)

**목표**:
- 화로 제련 완료 아이템 자동 회수
- `"utility:furnace:retrieved=<item>:count=<N>"`

---

### D-235. 레버/버튼 기억

**파일**: `gather/UtilityInteractionMemory.java` (신규)

**목표**:
- 레버/버튼/문 위치 + 상태 기억
- `"utility:interaction:type=<t>:pos=<x>,<y>,<z>:state=<on|off>"`

---

### D-236. 주크박스 음반 관리

**파일**: `gather/UtilityJukeboxManager.java` (신규)

**목표**:
- 주크박스 위치 + 음반 상태 관리
- `"utility:jukebox:pos=<x>,<y>,<z>:disc=<id>"`

---

### D-237. POI 자동 등록

**파일**: `gather/UtilityPoiAutoRegister.java` (신규)

**목표**:
- 중요 블록(작업대/화로/모루/인챈트 테이블) 발견 → POI 등록
- `"utility:poi:type=<block>:pos=<x>,<y>,<z>"`

---

### D-238. 실패 대안 탐색

**파일**: `gather/UtilityFallbackFinder.java` (신규)

**목표**:
- 유틸리티 동작 실패 시 대안 탐색
- 화로 없음 → 제작 or 가장 가까운 화로 탐색

---

### D-239. 원위치 복귀

**파일**: `gather/UtilityReturnNavigator.java` (신규)

**목표**:
- 작업 완료 후 원래 위치로 복귀
- `"utility:return:from=<x1>,<y1>,<z1>:to=<x2>,<y2>,<z2>"`

---

### D-240. 연쇄 작업

**파일**: `gather/UtilityChainExecutor.java` (신규)

**목표**:
- 유틸리티 작업 연쇄 실행 (화로 보충→제련 시작→회수)
- `chain(List<UtilityTask> tasks)` → UtilityChain

---

### D-241. 인챈트 테이블 활용

**파일**: `gather/UtilityEnchantController.java` (신규)

**목표**:
- 인챈트 테이블 위치 기억 + 인챈트 실행
- `"utility:enchant:item=<id>:enchantment=<e>:level=<N>"`

---

### D-242. 모루 수리

**파일**: `gather/UtilityAnvilController.java` (신규)

**목표**:
- 모루 위치 기억 + 도구 수리 실행
- `"utility:anvil:repaired=<item>:cost=<levels>"`

---

### D-243. 양조대 활용

**파일**: `gather/UtilityBrewingController.java` (신규)

**목표**:
- 양조대 위치 기억 + 물약 제조
- `"utility:brewing:potion=<id>:count=<N>"`

---

### D-244. 작업대 제작 최적화

**파일**: `gather/UtilityCraftingOptimizer.java` (신규)

**목표**:
- 가장 가까운 작업대 탐색 + 제작 실행
- 작업대 없으면 제작 가능 여부 확인

---

### D-245. 상자 정리 시스템

**파일**: `gather/UtilityChestOrganizer.java` (신규)

**목표**:
- 상자 내용물 카테고리별 정리
- `"utility:organize:chests=<N>:items_moved=<M>"`

---

### D-246. 아이템 수리 판단

**파일**: `gather/UtilityRepairAdvisor.java` (신규)

**목표**:
- 도구/장비 내구도 확인 → 수리/교체 판단
- `shouldRepair(ItemStack item)` → boolean

**상수**:
```
static final float REPAIR_THRESHOLD = 0.2f
```

---

### D-247. 블록 상호작용 자동화

**파일**: `gather/UtilityBlockInteractor.java` (신규)

**목표**:
- 문 열기/닫기, 레버 당기기, 버튼 누르기 자동화
- `"utility:interact:block=<type>:pos=<x>,<y>,<z>:action=<a>"`

---

### D-248. 조명 설치 자동화

**파일**: `gather/UtilityLightPlacer.java` (신규)

**목표**:
- 어두운 영역 횃불 자동 설치
- `"utility:light:placed=<N>:radius=<R>"`

---

### D-249. 표지판 읽기/쓰기

**파일**: `gather/UtilitySignManager.java` (신규)

**목표**:
- 표지판 내용 읽기 → 메모리 저장
- `"utility:sign:pos=<x>,<y>,<z>:text=<t>"`

---

### D-250. 날씨 대비 행동

**파일**: `gather/UtilityWeatherResponse.java` (신규)

**목표**:
- 비 → 실내 작업 우선, 번개 → 안전 장소
- `getWeatherAction(String weather)` → String

---

### D-251. 경험치 관리

**파일**: `gather/UtilityXpManager.java` (신규)

**목표**:
- 경험치 레벨 추적
- 인챈트/수리 필요 레벨 계산
- `"utility:xp:level=<N>:needed=<M>:for=<action>"`

---

### D-252. 지도 활용

**파일**: `gather/UtilityMapManager.java` (신규)

**목표**:
- 지도 아이템 발견/활용
- 탐험 영역 추적

---

### D-253. 나침반 활용

**파일**: `gather/UtilityCompassManager.java` (신규)

**목표**:
- 나침반 → 스폰/로드스톤 방향 확인
- `"utility:compass:target=<type>:direction=<dir>"`

---

### D-254. 시계 활용

**파일**: `gather/UtilityClockManager.java` (신규)

**목표**:
- 시계 아이템 → 정확한 시간 확인
- 실내/지하에서도 시간 인식

---

### D-255. 엔더 체스트 활용

**파일**: `gather/UtilityEnderChestManager.java` (신규)

**목표**:
- 엔더 체스트 귀중품 저장/회수
- `"utility:ender_chest:stored=<item>:count=<N>"`

---

### D-256 ~ D-260. 레드스톤 유틸리티

- D-256. 레드스톤 장치 감지/기억
- D-257. 디스펜서/드로퍼 활용
- D-258. 호퍼 시스템 활용
- D-259. 피스톤 장치 활용
- D-260. 레드스톤 회로 간단 구축

---

### D-261 ~ D-270. 유틸리티 자동화

- D-261. 아침 루틴 (기상→확인→계획)
- D-262. 저녁 루틴 (정리→수면 준비→수면)
- D-263. 인벤토리 정리 루틴
- D-264. 장비 점검 루틴
- D-265. 거점 순찰 루틴
- D-266. 자원 보충 루틴
- D-267. 건물 점검 루틴
- D-268. 밭 점검 루틴
- D-269. 사육장 점검 루틴
- D-270. 일일 보고 루틴

---

### D-271 ~ D-280. 유틸리티 시스템 완성

- D-271. 유틸리티 작업 우선순위
- D-272. 유틸리티 NBT 직렬화
- D-273. 유틸리티 알림 시스템
- D-274. 유틸리티 설정 관리
- D-275. 유틸리티 이력 관리
- D-276. 유틸리티 실패 보고서
- D-277. 유틸리티 건강 체크
- D-278. 유틸리티 학습 데이터
- D-279. 유틸리티 이벤트 버스
- D-280. 유틸리티 시스템 총괄 매니저 (`gather/UtilitySystemManager.java`)

---

## E. 생존 자동화 (281–320)

### E-281. 식량 수급 예측

**파일**: `gather/FoodConsumptionPredictor.java` (기존 확장)

**목표**:
- 현재 식량 소비 속도 기반 고갈 시점 예측
- `predictStarvation()` → long (ticks)
- `"survival:food:depletes_in=<ticks>"`

---

### E-282. 식량 부족 자동 농사

**파일**: `gather/FarmEmergencyHandler.java` (기존 확장)

**목표**:
- 식량 부족 감지 → 자동 농사 태스크 생성
- `"survival:food_emergency:action=farm"`

---

### E-283. 식량 종류 다양화

**파일**: `gather/FoodDiversityManager.java` (기존 확장)

**목표**:
- 단일 식량 의존 방지
- 최소 3종 식량 유지
- `"survival:food_diversity:types=<N>:score=<pct>"`

---

### E-284. 요리 레시피 활용

**파일**: `gather/AutoCookingController.java` (기존 확장)

**목표**:
- 원재료 → 요리 자동 변환 (포만감 향상)
- 스테이크, 빵, 파이 등 레시피 우선순위

---

### E-285. 식량 저장소 관리

**파일**: `gather/FoodStorageManager.java` (신규)

**목표**:
- 식량 전용 상자 관리
- 종류별 분류 저장
- `"survival:food_stored:types=<N>:total=<M>"`

---

### E-286. 식량 공유

**파일**: `gather/FoodSharingController.java` (신규)

**목표**:
- 플레이어 배고픔 감지 → 식량 제공
- `"survival:food_shared:item=<id>:count=<N>"`

---

### E-287. 식량 품질 순위

**파일**: `gather/FoodQualityRanker.java` (신규)

**목표**:
- 식량별 포만감/포화도 순위
- 고품질 식량 우선 사용/생산
- `rankFood(String foodItem)` → int

---

### E-288. 도축 판단

**파일**: `gather/FoodSlaughterDecider.java` (신규)

**목표**:
- 식량 부족 + 동물 과잉 → 도축 판단
- 동물 시스템 연동

---

### E-289. 식량 긴급 조달

**파일**: `gather/EmergencyFoodReserve.java` (기존 확장)

**목표**:
- 긴급 식량 조달 (사냥/낚시/베리 수집)
- `"survival:emergency_food:source=<s>:gathered=<N>"`

---

### E-290. 식량 비축 목표

**파일**: `gather/FoodStockTarget.java` (신규)

**목표**:
- 최소 식량 비축량 목표 설정
- 미달 시 자동 수집
- `"survival:food_target:current=<N>:target=<M>"`

**상수**:
```
static final int DEFAULT_FOOD_TARGET = 32
```

---

### E-291. 장비 자동 수리/교체

**파일**: `gather/EquipmentManager.java` (기존 확장)

**목표**:
- 장비 내구도 → 자동 수리 (모루) 또는 교체
- `"survival:equipment:item=<id>:action=<repair|replace>"`

---

### E-292. 체력 자동 회복

**파일**: `gather/HealthRecoveryRoutine.java` (기존 확장)

**목표**:
- 체력 저하 → 식량 사용/안전 지역 이동
- `"survival:health:action=<eat|retreat>:hp=<N>"`

---

### E-293. 위험 자동 대피

**파일**: `gather/AutoEvacuation.java` (기존 확장)

**목표**:
- 생명 위험 → 가장 가까운 안전 장소로 대피
- `"survival:evacuate:reason=<r>:destination=<x>,<y>,<z>"`

---

### E-294. 야간 자동 수면

**파일**: `gather/NightRoutineController.java` (기존 확장)

**목표**:
- 야간 → 가장 가까운 침대 탐색 → 수면
- 침대 없으면 안전 장소 대기

---

### E-295. 물약 자동 제조

**파일**: `gather/UtilityBrewingAutoController.java` (신규)

**목표**:
- 재료 보유 시 유용한 물약 자동 제조
- 치유/재생/힘 물약 우선

---

### E-296. 경험치 관리

**파일**: `gather/UtilityXpController.java` (신규)

**목표**:
- 경험치 레벨 유지 (인챈트/수리 위해)
- 경험치 농장 활용

---

### E-297. 자원 순환 경제

**파일**: `gather/ResourceCycleManager.java` (기존 확장)

**목표**:
- 생산→소비→재생산 순환 관리
- 자급자족 달성률 추적
- `"survival:cycle:self_sufficiency=<pct>"`

---

### E-298. 자급자족 보고

**파일**: `gather/SelfSufficiencyReporter.java` (기존 확장)

**목표**:
- 자급자족 종합 보고서
- 식량/자원/장비/에메랄드 자급률
- `"survival:report:food=<pct>:resource=<pct>:equipment=<pct>"`

---

### E-299. 생존 보고서 종합

**파일**: `gather/SurvivalReport.java` (기존 확장)

**목표**:
- 생존 현황 종합 보고
- 체력/배고픔/장비/식량/위험 종합 점수

---

### E-300. 환경 장비 추천

**파일**: `gather/EnvironmentGearRecommender.java` (기존 확장)

**목표**:
- 바이옴/날씨/시간 기반 장비 추천
- 네더 → 화염 방호, 수중 → 수중 호흡 등

---

### E-301. 비상 키트 준비

**파일**: `gather/EmergencyKitPreparer.java` (기존 확장)

**목표**:
- 탐험 전 비상 키트 준비 (식량, 횃불, 블록, 양동이)
- `"survival:emergency_kit:items=<N>:ready=<bool>"`

---

### E-302. 사망 방지 시스템

**파일**: `gather/UtilityDeathPrevention.java` (신규)

**목표**:
- 체력 < CRITICAL → 모든 작업 중단 + 회복 우선
- `"survival:death_prevention:hp=<N>:action=<a>"`

**상수**:
```
static final float DEATH_PREVENTION_HP = 4.0f
```

---

### E-303. 리스폰 준비

**파일**: `gather/UtilityRespawnPrep.java` (신규)

**목표**:
- 침대 설정 확인
- 중요 아이템 상자 보관 (사망 대비)

---

### E-304. 갈증 시뮬레이션 (선택적)

**파일**: `gather/UtilityThirstSimulator.java` (신규)

**목표**:
- 사막 바이옴 → 물 소비 시뮬레이션
- 물양동이 휴대 권장

---

### E-305. 체온 시뮬레이션 (선택적)

**파일**: `gather/UtilityTemperatureSimulator.java` (신규)

**목표**:
- 바이옴 기온 시뮬레이션 (눈 → 추위, 사막 → 더위)
- 적절한 대비 권장

---

### E-306. 야간 생존 전략

**파일**: `gather/UtilityNightSurvival.java` (신규)

**목표**:
- 야간 행동 패턴 (실내 작업, 수면, 순찰)
- `"survival:night:strategy=<s>"`

---

### E-307. 식량 자동 섭취 판단

**파일**: `gather/UtilityAutoEat.java` (신규)

**목표**:
- 배고픔 < 임계값 → 자동 식사
- 최적 식량 선택
- `"survival:auto_eat:item=<id>:hunger_restored=<N>"`

**상수**:
```
static final int AUTO_EAT_HUNGER_THRESHOLD = 14
```

---

### E-308. 자원 재고 경보

**파일**: `gather/UtilityResourceAlert.java` (신규)

**목표**:
- 주요 자원(목재/돌/철/식량) 재고 경보
- `"survival:resource_low:item=<id>:count=<N>"`

---

### E-309. 일일 생존 루틴

**파일**: `gather/UtilityDailyRoutine.java` (신규)

**목표**:
- 하루 루틴: 기상→식사→장비점검→작업→식사→수면
- `"survival:routine:phase=<p>:time=<tick>"`

---

### E-310. 주간 계획 생성

**파일**: `gather/UtilityWeeklyPlanner.java` (신규)

**목표**:
- 7일 계획 (채굴→건축→농사→거래→탐험 등)
- `"survival:weekly_plan:day=<N>:focus=<f>"`

---

### E-311. 계절 적응 전략

**파일**: `gather/UtilitySeasonAdapter.java` (신규)

**목표**:
- 바이옴별 "계절" 시뮬레이션 + 적응 전략
- 눈 → 실내/땔감, 사막 → 야간 활동 등

---

### E-312. 멀티 거점 관리

**파일**: `gather/UtilityMultiBaseManager.java` (신규)

**목표**:
- 복수 거점 등록/관리
- 최적 거점 추천 (작업별)

---

### E-313. 탐험 준비 체크리스트

**파일**: `gather/UtilityExplorationChecklist.java` (신규)

**목표**:
- 탐험 전 필수 아이템 체크
- `"survival:explore_prep:ready=<bool>:missing=<items>"`

---

### E-314. 귀환 안전 보장

**파일**: `gather/UtilitySafeReturn.java` (신규)

**목표**:
- 귀환 경로 식량/안전 확인
- `"survival:safe_return:distance=<N>:food_enough=<bool>"`

---

### E-315. 생존 학습 데이터

**파일**: `gather/UtilitySurvivalLearner.java` (신규)

**목표**:
- 사망/위기 원인 학습
- 반복 실수 방지

---

### E-316. 생존 점수 시스템

**파일**: `gather/UtilitySurvivalScorer.java` (신규)

**목표**:
- 생존 상태 종합 점수 (0-100)
- 체력/식량/장비/거점/자원 가중 평균
- `"survival:score=<N>"`

---

### E-317. 식량 안전 보고서

**파일**: `gather/FoodSecurityReporter.java` (기존 확장)

**목표**:
- 식량 보안 종합 보고
- `"survival:food_security:level=<safe|warning|critical>"`

---

### E-318. 생존 자동화 설정

**파일**: `gather/UtilitySurvivalConfig.java` (신규)

**목표**:
- 생존 시스템 전역 설정 (임계값, 활성화 여부)
- `setThreshold(String key, float value)`

---

### E-319. 생존 이벤트 버스

**파일**: `gather/UtilitySurvivalEventBus.java` (신규)

**목표**:
- 생존 관련 이벤트 발행/구독
- `subscribe(String eventType, SurvivalEventListener listener)`

---

### E-320. 생존 시스템 총괄 매니저

**파일**: `gather/UtilitySurvivalManager.java` (신규)

**목표**:
- 모든 생존 하위 시스템 통합 관리
- 틱마다 생존 상태 확인/자동 행동
- `tick(CompanionEntity companion, ServerWorld world)` → List<String>

---

## 완료 기준

- [ ] 320개 태스크 전부 구현
- [ ] 빌드 통과: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build -x test --no-parallel --no-daemon`
- [ ] RegistryLexicon 미수정
- [ ] 자연어 문자열 미사용 (status code만)
- [ ] 소유권 밖 파일 미수정
- [ ] 하드코딩 없음 (static final 상수만)

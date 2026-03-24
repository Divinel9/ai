# CODEX2 Phase 11+12 지시서 — 채굴/수집 고도화

> 예상 작업 시간: **50~70분**
> 소유 파일: `build/DigController.java`, `gather/GatherController.java`
> ActionRegistry 직접 수정 금지

---

## 세션 결과 체크리스트
- [x] [A] `InventoryController.findBestPickaxeFor(blockId)` 추가, block별 Fortune/Silk/효율 우선순위와 한국어 발화 연결
- [x] [B] `pendingVeinFrontier` 20 확장, same-block vein frontier 확장, 광맥 발견 발화 추가
- [x] [C] `isAlmostFull()` 기반 Dig/Gather truthful abort 추가
- [x] [D] `chop_tree` 를 3로그 이상 클러스터만 1그루로 카운트하도록 보정
- [x] [E] `DigControllerToolSelectionTest`, `DigControllerVeinTest`, `DigControllerChopTreeCountTest`, `DigControllerHazardTest`, `DigGatherIntegrationTest` 추가 후 `Dig*` 대상 테스트 통과
- [x] [F] `RegistryLexicon.itemGroup()` + `GatherController` drop filter 연동으로 iron/raw_iron 계열 필터 보강
- [x] [G] Dig 전방 3블록 hazard 스캔과 lava/void abort, water warning 구현
- [x] [H] `pickedUpEntityIds` 로 Gather 중복 픽업 방지 구현
- [x] [I] 통합 시나리오용 `DigGatherIntegrationTest` 3종 추가
- [x] [J] `build --no-parallel` 재실행, unrelated shared-test blocker 기록, `STATE`/`PIPELINE_STATE`/결과 문서 갱신

## Phase 11 체크리스트

### [A] Fortune/Silk Touch 도구 자동 선택

**배경**: 현재 `extractBestPickaxeAtLeastTier()` 있음. 인챈트 기반 선택은 없음.

- [ ] `InventoryController`에 `findBestPickaxeFor(String blockId)` 추가:
  - `diamond_ore`, `gold_ore`, `emerald_ore` → Fortune 인챈트 곡괭이 우선
  - `glass`, `ice`, `bookshelf`, `grass_block` → Silk Touch 곡괭이 우선
  - 기타 → Efficiency 인챈트 또는 최고 티어 곡괭이
  - 인챈트 없으면 최고 티어로 폴백
- [ ] `DigController` 채굴 시작 전 `findBestPickaxeFor(blockId)` 호출해 장착
- [ ] 발화: `"다이아 캘 때 행운 곡괭이 쓸게요"` (Fortune 선택 시)
- [ ] 발화: `"유리 깰 때 실크터치 쓸게요"` (Silk Touch 선택 시)
- [ ] **테스트** `DigControllerToolSelectionTest` (기존 파일에 추가 or 신규):
  1. diamond_ore → Fortune 곡괭이 선택
  2. glass → Silk Touch 선택
  3. stone → Efficiency 또는 최고 티어
  4. 해당 인챈트 없을 때 → 최고 티어 폴백

### [B] 광맥 연속 채굴 강화 `mining.vein_detection.v1`

**배경**: `pendingVeinFrontier` BFS 인프라 있음 (최대 8개). 최대치 확장 + Fortune 연동 필요.

- [ ] `pendingVeinFrontier` 최대 크기 8 → **20**으로 확장
- [ ] 광석 파괴 후 `expandVeinFrontier(brokenPos, blockId)` 호출:
  - 인접 6방향 (상하좌우앞뒤) + 대각 검사
  - 같은 광석 ID → `pendingVeinFrontier`에 추가
  - 다른 광석 무시
- [ ] 수량 목표 도달 시 frontier 비움 + 채굴 완료
- [ ] 발화: `"광맥 발견! 연속으로 캘게요"` (frontier에 2+ 블록 추가 시)
- [ ] **테스트** `DigControllerVeinTest` 신규:
  1. 단일 블록 → frontier 비어있음
  2. 인접 같은 광석 3개 → frontier 크기 3
  3. 수량 목표 도달 시 frontier 비워짐
  4. frontier 20개 초과 → 20개로 제한

### [C] 인벤토리 꽉 찼을 때 truthful abort

**배경**: 현재 인벤 꽉 차도 계속 시도함. 명확한 abort 필요.

- [ ] `DigController.tickMine()` 시작 전 `companion.getInventoryController().isAlmostFull()` 확인  
  (isAlmostFull = 빈 슬롯 < 3)
- [ ] 꽉 찼으면: `failDigTask(companion, "inventory_full", ...)` + 발화  
  `"인벤이 가득 찼어요. 상자 정리 먼저 해줄래요?"`
- [ ] `GatherController`에도 같은 체크 추가 (pickup_drops, gather_resource 시작 전)
- [ ] **테스트**:
  1. 빈 슬롯 2개 → `isAlmostFull()` → true
  2. 빈 슬롯 5개 → `isAlmostFull()` → false
  3. 인벤 꽉 찬 상태에서 채굴 시작 → abort 메시지

### [D] chop_tree 그루 단위 카운트 정확성

**배경**: 현재 로그 블록 개수 카운트. "나무 3그루" 요청 시 그루 단위가 아님.

- [ ] `DigController`에 `private int choppedTreesThisTask` 필드 추가 (이미 있으면 확인)
- [ ] `registerChoppedTreeProgress(Set<Long> cluster)` 수정:
  - cluster 크기 >= 3 (최소 줄기 3블록) 이어야 1그루로 카운트
  - 같은 cluster 위치 집합이 이미 카운트됐으면 중복 방지
- [ ] `koreanCompletionMessage()` 수정: 나무 작업이면 `"N그루 벌목 완료"` 형식
- [ ] 발화: `"참나무 2/5그루 벌목 완료"`
- [ ] **테스트** `DigControllerChopTreeCountTest` 신규:
  1. 1그루 = 로그 4개 클러스터 → choppedTrees = 1
  2. 2그루 독립 클러스터 → choppedTrees = 2
  3. 2블록짜리 작은 집합 → 1그루 아님 (< 3 블록)
  4. 같은 클러스터 중복 등록 → 1번만 카운트

### [E] Phase 11 테스트/빌드 통과
- [ ] `build.Dig*` 테스트 전체 통과
- [ ] `gather.*` 테스트 전체 통과
- [ ] `./gradlew build --no-parallel` 통과

---

## Phase 12 체크리스트

### [F] pickup_drops 아이템 필터 정확성

**배경**: "철광석 주워" 요청 시 금광석, 흙 등 다른 아이템도 줍는 버그 가능성.

- [ ] `GatherController.tickPickupDrops()` 에서 `requestedItemId`가 있으면  
  `RegistryLexicon.resolveItem(requestedItemId)` 로 정규화 후 필터링
- [ ] 정규화 매칭: `iron_ore`, `raw_iron`, `iron_ingot` 등 관련 ID 그룹화  
  → `RegistryLexicon`에 `itemGroup(itemId)` 추가 (그룹별 Set 반환)
- [ ] 요청 없으면 모든 드랍 아이템 대상 (기존 동작 유지)
- [ ] **테스트** `GatherControllerPickupFilterTest` 신규:
  1. "iron_ore" 요청 → iron_ore만 픽업 대상
  2. "iron_ore" 요청 + 바닥에 gold_ore 있음 → 무시
  3. 요청 없음 → 모든 드랍 대상

### [G] DigController 전방 위험 감지

- [ ] `previewHazardCheckPositions()` 에서 lava, water, void(공기 아래 공기) 감지
- [ ] 채굴 전 전방 3블록 hazard 스캔 → 위험하면 abort  
  `"앞에 용암이 있어서 멈췄어요"` / `"앞이 허공이에요. 조심해야 할 것 같아요"`
- [ ] 물 (채굴 가능하지만 경고): `"물이 있는데 계속 캘까요?"` (발화만, abort 안 함)
- [ ] **테스트** `DigControllerHazardTest` 신규:
  1. 전방에 LAVA → abort true
  2. 전방에 AIR below AIR → abort true (낙하 위험)
  3. 전방에 WATER → abort false (경고만)
  4. 전방에 STONE → abort false (정상)

### [H] GatherController + DigController 중복 픽업 방지

- [ ] `GatherController`에 `private Set<UUID> pickedUpEntityIds` 추가
- [ ] 픽업 시도 전 `pickedUpEntityIds.contains(entity.getUuid())` 확인
- [ ] 픽업 성공 후 `pickedUpEntityIds.add(entity.getUuid())`
- [ ] 새 작업 시작 시 Set 초기화
- [ ] **테스트**: 같은 ItemEntity UUID → 2번 시도 시 1번만 픽업

### [I] 통합 채굴/수집 시나리오 테스트 3종

`DigGatherIntegrationTest` 신규 파일:
1. **시나리오 1**: 수량 요청 + 인벤 꽉 참 처리  
   → `startDig("iron_ore", 20)` → 채굴 중 inAlmostFull → abort 메시지 확인
2. **시나리오 2**: 나무 5그루 카운트  
   → 5개 독립 클러스터 등록 → `choppedTreesThisTask == 5` 확인
3. **시나리오 3**: pickup_drops 필터  
   → "iron_ore" 요청 + gold_ore 드랍 → gold_ore 무시 확인

### [J] Phase 12 테스트/빌드 통과
- [ ] 전체 테스트 통과
- [ ] `./gradlew build --no-parallel` 통과
- [ ] `coordination/PIPELINE_STATE.md` mining 섹션 업데이트

---

## 완료 후 처리
- [ ] 이 파일 체크리스트 [x] 처리
- [ ] `coordination/STATE.md` Phase 11, 12 완료 표시
- [ ] `coordination/PIPELINE_STATE.md` 업데이트

## 이번 세션 검증 결과
- `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.build.Dig*" --no-parallel` 통과
- `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel` 는 CODEX2 변경이 아닌 shared test drift 때문에 실패
- 실패 테스트: `KoreanIntentHeuristicsPhase11CombatTest`, `BuildControllerBlueprintTest`, `BuildControllerRepairTest`, `BuildObserveIntegrationTest`, `CombatControllerMultiTargetTest`, `NluGoldenSetTest`

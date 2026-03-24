# CODEX2 메가 지시서 V7 — 실제 동작 보장 (001-050)

> CODEX2 소유권: build/*, gather/GatherController, memory/MemorySystem

---

## 절대 규칙
1. 모든 태스크는 게임에서 눈에 보이는 행동이어야 한다.
2. status code만 생성하는 코드는 금지. 실제 MC API 호출 필수.
3. 행동 루프: 주변 스캔 → 판단 → 이동 → 행동 → 다시 스캔.
4. 의존 클래스 없으면 스텁 만들고 다음으로.
5. 하드코딩 금지. RegistryLexicon + ResponseTemplateLoader.
6. float 금지(double). toShortString() 금지. Box.from() 금지.
7. 빌드 시도 금지 (sandbox).
8. 50번까지 멈추지 마라.

## 태스크 완료 기준
태스크가 완료되려면:
1. NLU에서 의도 인식됨 (RegistryLexicon 키워드 확인)
2. ActionRegistry에서 핸들러 호출됨
3. Controller에서 directive 체크 → 실행
4. 실행에 MC API 호출 포함 (setTarget, breakBlock, setBlockState, navigate 등)
5. 행동 후 다시 주변 스캔하여 다음 행동 결정

---

## A. 채굴 실제 동작 (001-020)

### 001. "나무 캐" → 주변 나무 찾기 → 걸어가기 → 원목 캐기 → 반복
- **전체 체인**: "나무 캐" → KoreanIntentHeuristics(chop_tree) → GATHER_RESOURCE(target=oak_log) → GatherController.startGather() → 주변 LOG 블록 스캔 → navigate(logPos) → breakBlock(logPos) → swingHand → 드롭 줍기
- **행동 루프**: scan(주변 16블록 내 LOG 태그 블록) → move(가장 가까운 원목) → act(breakBlock + swingHand) → scan(드롭 줍기 + 다음 원목 탐색) → repeat
- **실패 시**: "나무가 안 보여" (`gather.target_not_found`)
- **의존**: GatherController, RegistryLexicon BLOCK map (oak_log 등)

### 002. "철 캐줘" → 주변 철광석 찾기 → 캐기 → 반복
- **전체 체인**: "철 캐줘" → KoreanIntentHeuristics(mining_digging, mine_ore) → DIG_TERRAIN(target=iron_ore) → DigController.startDig() → 주변 iron_ore 스캔 → navigate → breakBlock → 드롭 줍기
- **행동 루프**: scan(주변 iron_ore 블록) → move(가장 가까운 철광석) → act(breakBlock + swingHand + setBlockBreakingInfo) → scan(다음 철광석) → repeat
- **실패 시**: "철광석이 안 보여" (`dig.target_not_found`)
- **의존**: DigController, RegistryLexicon BLOCK("철"→"iron_ore")

### 003. "석탄 캐줘" → 동일 루프
- **전체 체인**: "석탄 캐줘" → RegistryLexicon("석탄"→"coal_ore") → DIG_TERRAIN → DigController → scan coal_ore → navigate → breakBlock → repeat
- **행동 루프**: scan(coal_ore) → move → act(breakBlock) → scan(다음) → repeat
- **실패 시**: "석탄이 안 보여" (`dig.target_not_found`)
- **의존**: 002와 동일

### 004. "다이아 캐줘" → 동일 루프
- **전체 체인**: "다이아 캐줘" → RegistryLexicon("다이아"→"diamond_ore") → DIG_TERRAIN → DigController → scan diamond_ore → navigate → breakBlock → repeat
- **행동 루프**: scan(diamond_ore) → move → act(breakBlock) → scan(다음) → repeat
- **실패 시**: "다이아가 안 보여" (`dig.target_not_found`)
- **의존**: 002와 동일

### 005. "돌 캐줘" → 동일 루프
- **전체 체인**: "돌 캐줘" → RegistryLexicon("돌"→"stone") → DIG_TERRAIN → DigController → scan stone → navigate → breakBlock → repeat
- **행동 루프**: scan(stone) → move → act(breakBlock) → scan(다음) → repeat
- **실패 시**: "돌이 안 보여" (`dig.target_not_found`)
- **의존**: 002와 동일

### 006. 채굴 중 도구 없으면 → "도구가 없어" 보고
- **전체 체인**: DigController.tick() → 캘 블록의 적합 도구 확인 → InventoryController.findTool(requiredType) → 없으면 → ResponseTemplateLoader.load("dig.no_tool") → speak → 채굴 중단
- **행동 루프**: decide(도구 확인) → 없으면 respond("도구가 없어") → 중단
- **실패 시**: 없음 (이것 자체가 실패 보고)
- **의존**: InventoryController, ResponseTemplateLoader

### 007. 채굴 중 도구 내구도 낮으면 → 자동 교체
- **전체 체인**: DigController.tick() → companion.getMainHandStack().getDamage() 체크 → 내구도 10% 이하 → InventoryController.findBestTool(blockType) → equipItem(newTool)
- **행동 루프**: act(채굴 중 매 블록마다 내구도 체크) → decide(10% 이하면 교체) → act(장비 교체) → continue
- **실패 시**: 교체할 도구 없으면 "도구가 곧 부서져" (`dig.tool_low_durability`)
- **의존**: InventoryController

### 008. 채굴 중 인벤 가득 → "인벤이 가득 찼어" 보고
- **전체 체인**: DigController.tick() → companion.getInventory() 빈 슬롯 확인 → 0개면 → ResponseTemplateLoader.load("dig.inventory_full") → speak → 채굴 중단
- **행동 루프**: act(블록 캐기) → scan(인벤 확인) → 가득 차면 respond("인벤이 가득 찼어") → 중단
- **실패 시**: 없음
- **의존**: InventoryController, ResponseTemplateLoader

### 009. "채굴 중단" → 즉시 멈춤
- **전체 체인**: "채굴 중단"/"그만 캐" → KoreanIntentHeuristics(cancel) → DigController.stop() → 현재 breakBlock 취소 → idle 전환
- **행동 루프**: 즉시 act(중단) → idle
- **실패 시**: 없음
- **의존**: DigController.stop()

### 010. 채굴 중 swingHand + setBlockBreakingInfo 애니메이션
- **전체 체인**: DigController.tick() → breakBlock 진행 중 → companion.swingHand(Hand.MAIN_HAND) → world.setBlockBreakingInfo(companion.getId(), blockPos, breakProgress) → 클라이언트에서 파괴 크랙 표시
- **행동 루프**: act(매 틱 swingHand + breakProgress 갱신)
- **실패 시**: 없음
- **의존**: ServerWorld.setBlockBreakingInfo()

### 011. 한 블록 캐고 → 주변 다시 스캔 → 다음 블록 (미리 경로 안 짬)
- **전체 체인**: DigController.tick() → 블록 파괴 완료 → clearTarget → scan(같은 타입 블록 16블록 내) → 가장 가까운 것 선택 → navigate → breakBlock
- **행동 루프**: act(블록 파괴) → scan(주변 재탐색, 미리 큐 안 만듦) → decide(가장 가까운 것) → move → act → repeat
- **실패 시**: 더 이상 없으면 "다 캤어" (`dig.complete`)
- **의존**: DigController

### 012. 채굴 중 용암 감지 → 중단 + 경고
- **전체 체인**: DigController.tick() → 캘 블록 인접 6면 확인 → lava 블록 감지 → ResponseTemplateLoader.load("dig.lava_warning") → speak → 해당 블록 건너뛰기
- **행동 루프**: scan(인접 블록) → decide(용암 있으면 스킵) → respond("용암이 있어! 위험해!") → scan(다음 안전한 블록)
- **실패 시**: 없음
- **의존**: DangerAnalyzer, ResponseTemplateLoader

### 013. 채굴 중 적대몹 감지 → 중단 + 경고
- **전체 체인**: DigController.tick() → DangerAnalyzer → 적대몹 감지 → ResponseTemplateLoader.load("dig.hostile_warning") → speak → 채굴 일시 중단 → CombatController로 전환 또는 회피
- **행동 루프**: scan(적대몹) → decide(전투/회피) → act(전투 또는 후퇴) → scan(안전 확인 후 채굴 재개)
- **실패 시**: 없음
- **의존**: DangerAnalyzer, CombatController

### 014. 채굴 중 낙하 위험 감지 → 경고
- **전체 체인**: DigController.tick() → 아래 블록이 공기/용암 → ResponseTemplateLoader.load("dig.fall_warning") → speak → 해당 방향 채굴 중단
- **행동 루프**: scan(채굴 방향 아래 블록) → decide(위험하면 스킵) → respond("아래가 위험해!")
- **실패 시**: 없음
- **의존**: DangerAnalyzer

### 015. 채굴 중 산소(수중) 확인
- **전체 체인**: DigController.tick() → companion.getAir() 체크 → 낮으면 수면으로 이동 → 호흡 후 재개
- **행동 루프**: scan(산소량) → decide(낮으면 수면 이동) → move(수면) → scan(산소 회복) → move(채굴 지점) → act(재개)
- **실패 시**: 산소 위험시 강제 수면 이동
- **의존**: CompanionEntity.getAir()

### 016. 채굴 진행 보고 — "3개 캤어"
- **전체 체인**: DigController → minedCount 추적 → 매 5개마다 → ResponseTemplateLoader.load("dig.progress", count=N) → speak
- **행동 루프**: act(블록 파괴) → count++ → 5개마다 respond
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `dig.progress`

### 017. 채굴 완료 보고 — "다 캤어"
- **전체 체인**: DigController → 목표 수량 도달 또는 더 이상 없음 → ResponseTemplateLoader.load("dig.complete") → speak → idle 전환
- **행동 루프**: act(마지막 블록) → respond("다 캤어") → idle
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `dig.complete`

### 018. 채굴 시작 보고 — "캐기 시작할게"
- **전체 체인**: DigController.startDig() → ResponseTemplateLoader.load("dig.start") → speak → 채굴 시작
- **행동 루프**: respond → scan → move → act
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `dig.start`

### 019. 채굴 중 희귀 블록 발견 → 보고
- **전체 체인**: DigController.tick() → scan 중 diamond_ore/emerald_ore/ancient_debris 발견 → ResponseTemplateLoader.load("dig.rare_found") → speak
- **행동 루프**: scan(주변 블록) → decide(희귀 블록 감지) → respond("다이아 찾았어!")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `dig.rare_found`

### 020. 채굴 수량 지정 — "철 10개만 캐줘"
- **전체 체인**: "철 10개만 캐줘" → KoreanIntentHeuristics → slots: {item_type: iron_ore, item_count: 10} → DigController.startDig(iron_ore, 10) → 10개 캐면 자동 중단
- **행동 루프**: scan → move → act → count 체크 → 10개면 완료
- **실패 시**: 10개 전에 더 이상 없으면 "N개만 캤어" (`dig.partial_complete`)
- **의존**: DIG_COUNT_DIGIT_PATTERN, SlotExtractor

---

## B. 건축 실제 동작 (021-035)

### 021. "집 지어" → 위치 선정 → 블록 하나씩 설치
- **전체 체인**: "집 지어" → KoreanIntentHeuristics(building, build_structure) → BUILD_STRUCTURE → BuildController.startBuild(HOUSE) → ProceduralHouseGenerator.generate(HOUSE, origin, palette) → 블록 리스트 → 매 틱 1개씩 설치
- **행동 루프**: decide(다음 설치할 블록) → move(블록 위치 근처로) → act(world.setBlockState(pos, state) + swingHand) → scan(설치 확인) → repeat
- **실패 시**: 위치 부적합 → "여기 못 짓겠어" (`build.invalid_location`)
- **의존**: BuildController, ProceduralHouseGenerator, BuildOrientationDecider

### 022. 블록 설치 시 swingHand + 소리
- **전체 체인**: BuildController.tick() → world.setBlockState(pos, state) → companion.swingHand(Hand.MAIN_HAND) → world.playSound(null, pos, blockSoundGroup.getPlaceSound(), SoundCategory.BLOCKS, 1.0, 1.0)
- **행동 루프**: act(setBlockState + swingHand + playSound)
- **실패 시**: 없음
- **의존**: ServerWorld.setBlockState(), SoundEvent

### 023. 블록 설치 1개 → 주변 확인 → 다음 블록
- **전체 체인**: BuildController.tick() → 블록 1개 설치 → 주변 안전 확인 (DangerAnalyzer) → 다음 블록 위치 계산 → 이동 → 설치
- **행동 루프**: act(1블록 설치) → scan(주변 안전 + 재료 확인) → decide(다음 블록) → move → act → repeat
- **실패 시**: 없음
- **의존**: BuildController

### 024. 재료 부족 → "재료가 모자라" 보고
- **전체 체인**: BuildController.tick() → 다음 블록 재료 확인 → InventoryController.hasItem(blockType) → 없으면 → ResponseTemplateLoader.load("build.no_material") → speak → 건축 일시 중단
- **행동 루프**: decide(재료 확인) → 없으면 respond("재료가 모자라") → 중단
- **실패 시**: 없음
- **의존**: InventoryController, ResponseTemplateLoader

### 025. "횃불 놔" → 어두운 곳에 설치
- **전체 체인**: "횃불 놔" → KoreanIntentHeuristics(place_utility, light_area) → TOGGLE_BLOCK → InventoryController.hasItem(torch) 확인 → 주변 밝기 7 이하 위치 스캔 → navigate → placeBlock(torch)
- **행동 루프**: scan(밝기 낮은 위치) → move(해당 위치) → act(placeBlock(torch) + swingHand) → scan(다음 어두운 곳)
- **실패 시**: "횃불이 없어" (`build.no_torch`)
- **의존**: TOGGLE_BLOCK action, world.getLightLevel()

### 026. "건축 중단" → 즉시 멈춤
- **전체 체인**: "건축 중단"/"그만 지어" → KoreanIntentHeuristics(cancel) → BuildController.stop() → 현재 설치 중단 → idle 전환
- **행동 루프**: 즉시 act(중단) → idle
- **실패 시**: 없음
- **의존**: BuildController.stop()

### 027. 건축 중 적대몹 감지 → 중단 + 경고
- **전체 체인**: BuildController.tick() → DangerAnalyzer → 적대몹 감지 → ResponseTemplateLoader.load("build.hostile_warning") → speak → 건축 일시 중단
- **행동 루프**: scan(적대몹) → respond("적이 왔어!") → decide(전투/회피)
- **실패 시**: 없음
- **의존**: DangerAnalyzer, ResponseTemplateLoader

### 028. 건축 중 낙하 위험 → 경고
- **전체 체인**: BuildController.tick() → 높은 곳 건축 시 발 아래 확인 → 위험하면 → ResponseTemplateLoader.load("build.fall_danger") → speak
- **행동 루프**: scan(높이 체크) → respond("높아서 위험해")
- **실패 시**: 없음
- **의존**: DangerAnalyzer

### 029. 건축 중 밤 → 경고
- **전체 체인**: BuildController.tick() → world.getTimeOfDay() → 밤(13000+) → ResponseTemplateLoader.load("build.night_warning") → speak
- **행동 루프**: scan(시간 체크) → respond("밤이야 조심해")
- **실패 시**: 건축 계속 (중단 안 함)
- **의존**: ResponseTemplateLoader

### 030. 건축 중 비 → 반응
- **전체 체인**: BuildController.tick() → world.isRaining() → ResponseTemplateLoader.load("build.rain_reaction") → speak (한번만)
- **행동 루프**: scan(날씨 체크) → respond("비 온다...")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader

### 031. 건축 시작 보고 — "짓기 시작할게"
- **전체 체인**: BuildController.startBuild() → ResponseTemplateLoader.load("build.start") → speak
- **행동 루프**: respond → build 시작
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `build.start`

### 032. 건축 진행 보고 — "짓고 있어 (45/120)"
- **전체 체인**: BuildController.tick() → 매 20블록마다 → ResponseTemplateLoader.load("build.progress", placed=N, total=M) → speak
- **행동 루프**: act(20블록 설치) → respond("짓고 있어")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `build.progress`

### 033. 건축 완료 보고 — "다 지었어"
- **전체 체인**: BuildController → 모든 블록 설치 완료 → ResponseTemplateLoader.load("build.complete") → speak → idle 전환
- **행동 루프**: act(마지막 블록) → respond("다 지었어!") → idle
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `build.complete`

### 034. 건축 스타일 선택 — "나무 집 지어"
- **전체 체인**: "나무 집 지어" → slots: {material: wood} → BuildController → MaterialPalette(OAK) 선택 → ProceduralHouseGenerator.generate(HOUSE, palette=OAK)
- **행동 루프**: 021과 동일 (팔레트만 다름)
- **실패 시**: 재료 없으면 기본 팔레트
- **의존**: MaterialPalette, ProceduralHouseGenerator

### 035. 건축 크기 선택 — "큰 집 지어"
- **전체 체인**: "큰 집 지어" → slots: {structure_size: large} → BuildController → ProceduralHouseGenerator.generate(HOUSE, size=9x6x9)
- **행동 루프**: 021과 동일 (크기만 다름)
- **실패 시**: 공간 부족 시 작은 크기로 대체
- **의존**: ProceduralHouseGenerator

---

## C. 수집 실제 동작 (036-050)

### 036. 아이템 줍기 → 주변 ItemEntity 스캔 → 걸어가기 → 줍기
- **전체 체인**: "아이템 주워" → KoreanIntentHeuristics(pickup_drops) → PICKUP_DROPS → GatherController → 주변 ItemEntity 스캔(8블록) → navigate(itemPos) → 접근(1블록 이내) → 자동 줍기
- **행동 루프**: scan(ItemEntity 목록) → move(가장 가까운 아이템) → act(1블록 이내 접근 → 자동 픽업) → scan(다음 아이템) → repeat
- **실패 시**: "주울 게 없어" (`gather.no_drops`)
- **의존**: PICKUP_DROPS action, GatherController

### 037. 나무 캐면 드롭 아이템 자동 줍기
- **전체 체인**: GatherController → 나무 파괴 완료 → 주변 ItemEntity 탐색(5블록) → navigate → 자동 줍기 → 다음 나무로
- **행동 루프**: act(breakBlock) → scan(드롭 ItemEntity) → move(드롭 위치) → act(줍기) → scan(다음 나무)
- **실패 시**: 드롭 없으면 바로 다음 나무
- **의존**: GatherController

### 038. "아이템 줘" → 플레이어에게 아이템 전달
- **전체 체인**: "아이템 줘" → KoreanIntentHeuristics(give) → DELIVER_ITEMS_TO_PLAYER → navigate(owner 위치, 2블록 이내) → companion.dropItem(stack, toward=owner)
- **행동 루프**: decide(아이템 선택) → move(owner에게 접근) → act(dropItem) → respond("여기" from responses.json)
- **실패 시**: "줄 게 없어" (`inventory.nothing_to_give`)
- **의존**: DELIVER_ITEMS_TO_PLAYER action, InventoryController

### 039. "상자에 넣어" → 근처 상자 찾기 → 걸어가기 → 넣기
- **전체 체인**: "상자에 넣어" → KoreanIntentHeuristics(store) → STORE_ITEMS_IN_CONTAINER → RegistryLexicon INTERACTABLE("상자"→"chest") → 주변 chest 블록 스캔 → navigate(chestPos) → interact(chest) → transferItems
- **행동 루프**: scan(chest 블록, 16블록) → move(chest 위치) → act(interact + transferItems) → respond("넣었어")
- **실패 시**: "상자가 안 보여" (`storage.container_not_found`)
- **의존**: STORE_ITEMS_IN_CONTAINER action, InventoryController

### 040. "상자에서 꺼내" → 근처 상자 → 꺼내기
- **전체 체인**: "상자에서 꺼내" → KoreanIntentHeuristics(retrieve) → RETRIEVE_ITEMS_FROM_CONTAINER → 주변 chest 스캔 → navigate → interact → retrieveItems
- **행동 루프**: scan(chest) → move(chest 위치) → act(interact + retrieveItems) → respond("꺼냈어")
- **실패 시**: "상자가 안 보여" (`storage.container_not_found`)
- **의존**: RETRIEVE_ITEMS_FROM_CONTAINER action

### 041. "인벤 정리해" → 인벤토리 정렬
- **전체 체인**: "인벤 정리해" → KoreanIntentHeuristics(sort_inventory) → SORT_INVENTORY → InventoryController.sortInventory() → 같은 종류 합치기 + 빈 슬롯 정리
- **행동 루프**: act(인벤토리 슬롯 재배치)
- **실패 시**: "인벤이 비어있어" (`inventory.empty`)
- **의존**: SORT_INVENTORY action, InventoryController

### 042. "이거 버려" → 아이템 버리기
- **전체 체인**: "이거 버려" → KoreanIntentHeuristics(drop) → DROP_ITEMS → companion.dropItem(stack) → 아이템 월드에 드롭
- **행동 루프**: act(dropItem)
- **실패 시**: "뭘 버려?" (`inventory.drop_what`)
- **의존**: DROP_ITEMS action

### 043. "철 검 장착해" → 아이템 장착
- **전체 체인**: "철 검 장착해" → KoreanIntentHeuristics(equip) → EQUIP_ITEM → InventoryController.findItem("iron_sword") → equipToMainHand
- **행동 루프**: act(장비 장착)
- **실패 시**: "철 검이 없어" (`inventory.item_not_found`)
- **의존**: EQUIP_ITEM action, RegistryLexicon ITEM("철 검"→"iron_sword")

### 044. "갑옷 입어" → 방어구 장착
- **전체 체인**: "갑옷 입어" → KoreanIntentHeuristics(equip) → EQUIP_ITEM → InventoryController.findBestArmor() → 각 슬롯에 장착
- **행동 루프**: act(헬멧/흉갑/각반/부츠 순서로 장착)
- **실패 시**: "갑옷이 없어" (`inventory.no_armor`)
- **의존**: EQUIP_ITEM action, InventoryController

### 045. 수집 보고 — "주웠어"
- **전체 체인**: GatherController → 아이템 줍기 완료 → ResponseTemplateLoader.load("gather.picked_up", item=itemName) → speak
- **행동 루프**: act(줍기) → respond("주웠어")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `gather.picked_up`

### 046. 수집 보고 — "상자에 넣었어"
- **전체 체인**: InventoryController → 상자 전송 완료 → ResponseTemplateLoader.load("storage.stored") → speak
- **행동 루프**: act(저장) → respond("넣었어")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `storage.stored`

### 047. 수집 보고 — "상자에서 꺼냈어"
- **전체 체인**: InventoryController → 상자에서 꺼내기 완료 → ResponseTemplateLoader.load("storage.retrieved") → speak
- **행동 루프**: act(꺼내기) → respond("꺼냈어")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `storage.retrieved`

### 048. 수집 보고 — "장착했어"
- **전체 체인**: InventoryController → 장비 장착 완료 → ResponseTemplateLoader.load("inventory.equipped") → speak
- **행동 루프**: act(장착) → respond("장착했어")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `inventory.equipped`

### 049. 메모리에 상자 위치 기록
- **전체 체인**: 상자 상호작용 시 → MemorySystem.addPointOfInterest(POIType.container, chestPos) → 나중에 "상자에 넣어" 시 기억된 위치 우선 탐색
- **행동 루프**: act(상자 사용) → memory(위치 기록)
- **실패 시**: 없음
- **의존**: MemorySystem, PointOfInterestMemory

### 050. 메모리에 채굴 위치 기록
- **전체 체인**: 채굴 완료 시 → MemorySystem.addPointOfInterest(POIType.resource, minePos) → "다시 캐줘" 시 기억된 위치 우선
- **행동 루프**: act(채굴) → memory(위치 기록)
- **실패 시**: 없음
- **의존**: MemorySystem, PointOfInterestMemory

## 완료 체크리스트
- [x] 001
- [x] 002
- [x] 003
- [x] 004
- [x] 005
- [x] 006
- [x] 007
- [x] 008
- [x] 009
- [x] 010
- [x] 011
- [x] 012
- [x] 013
- [x] 014
- [x] 015
- [x] 016
- [x] 017
- [x] 018
- [x] 019
- [x] 020
- [x] 021
- [x] 022
- [x] 023
- [x] 024
- [x] 025
- [x] 026
- [x] 027
- [x] 028
- [x] 029
- [x] 030
- [x] 031
- [x] 032
- [x] 033
- [x] 034
- [x] 035
- [x] 036
- [x] 037
- [x] 038
- [x] 039
- [x] 040
- [x] 041
- [x] 042
- [x] 043
- [x] 044
- [x] 045
- [x] 046
- [x] 047
- [x] 048
- [x] 049
- [x] 050

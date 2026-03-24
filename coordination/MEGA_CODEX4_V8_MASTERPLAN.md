# CODEX4 메가 지시서 V8 — 잔여 갭 완전 충족 (001-050)

> CODEX4 소유권: gather/Farming*, gather/Animal*, gather/Trade*, gather/Utility*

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

## A. 작업대/블록 상호작용 (001-020)

### 001. 숫돌 사용 — 인챈트 제거
- **전체 체인**: "인챈트 제거해" → KoreanIntentHeuristics(DISENCHANT_MARKERS) → USE_GRINDSTONE → GrindstoneController.start() → scan(grindstone 16블록) → navigate(grindstonePos) → companion.interact(grindstonePos) → 아이템 넣기 → 인챈트 제거 → 경험치 회수 → 아이템 꺼내기
- **행동 루프**: scan(숫돌) → move(숫돌) → act(interact → 아이템 넣기 → 인챈트 제거) → respond("인챈트 제거했어!")
- **실패 시**: "숫돌이 안 보여" (`grindstone.not_found`)
- **의존**: GrindstoneController(스텁 생성), InventoryController

### 002. 석재절단기 — 블록 변환
- **전체 체인**: "돌 잘라"/"계단 만들어" → KoreanIntentHeuristics(STONECUTTER_MARKERS) → USE_STONECUTTER → StonecutterController.start() → scan(stonecutter 16블록) → navigate → companion.interact → 돌 블록 넣기 → 변환 옵션 선택 → 결과물 꺼내기
- **행동 루프**: scan(석재절단기) → move → act(interact → 변환) → respond("잘랐어!")
- **실패 시**: "석재절단기가 안 보여" (`stonecutter.not_found`)
- **의존**: StonecutterController(스텁 생성)

### 003. 베틀 — 배너 디자인
- **전체 체인**: "배너 꾸며줘" → KoreanIntentHeuristics(LOOM_MARKERS ["배너","베틀"]) → USE_LOOM → LoomController.start() → scan(loom 16블록) → navigate → companion.interact → 배너 + 염료 + 패턴 넣기 → 결과물 꺼내기
- **행동 루프**: scan(베틀) → move → act(interact → 재료 넣기 → 디자인) → respond("배너 만들었어!")
- **실패 시**: "베틀이 안 보여" (`loom.not_found`)
- **의존**: LoomController(스텁 생성)

### 004. 지도 제작대 — 지도 확대/복사
- **전체 체인**: "지도 확대해"/"지도 복사해" → KoreanIntentHeuristics(CARTOGRAPHY_MARKERS) → USE_CARTOGRAPHY_TABLE → CartographyController.start() → scan(cartography_table 16블록) → navigate → companion.interact → 지도 + 종이 넣기 → 확대/복사 → 결과물 꺼내기
- **행동 루프**: scan(지도 제작대) → move → act(interact → 지도+종이 → 확대) → respond("지도 확대했어!")
- **실패 시**: "지도 제작대가 안 보여" (`cartography.not_found`)
- **의존**: CartographyController(스텁 생성)

### 005. 대장장이 작업대 — 네더라이트 업그레이드
- **전체 체인**: "네더라이트 업그레이드해" → KoreanIntentHeuristics(SMITHING_MARKERS ["네더라이트","업그레이드"]) → USE_SMITHING_TABLE → SmithingController.start() → scan(smithing_table 16블록) → navigate → companion.interact → 다이아 장비 + 네더라이트 주괴 + 대장장이 형판 넣기 → 업그레이드 → 결과물 꺼내기
- **행동 루프**: scan(대장장이 작업대) → move → act(interact → 재료 넣기 → 업그레이드) → respond("네더라이트로 업그레이드했어!")
- **실패 시**: "대장장이 작업대가 안 보여" (`smithing.not_found`), "네더라이트 주괴가 없어" (`smithing.no_netherite`)
- **의존**: SmithingController(스텁 생성)

### 006. 호퍼 아이템 넣기
- **전체 체인**: "호퍼에 넣어" → KoreanIntentHeuristics(HOPPER_MARKERS) → USE_HOPPER → HopperController.start() → scan(hopper 8블록) → navigate → companion.interact(hopperPos) → InventoryController.transferItem(item, hopper) → 보고
- **행동 루프**: scan(호퍼) → move → act(interact → 아이템 넣기) → respond("넣었어!")
- **실패 시**: "호퍼가 안 보여" (`hopper.not_found`)
- **의존**: HopperController(스텁 생성)

### 007. 호퍼 아이템 빼기
- **전체 체인**: "호퍼에서 빼" → USE_HOPPER → HopperController → scan(hopper) → navigate → companion.interact → 아이템 꺼내기 → InventoryController.addItem
- **행동 루프**: scan(호퍼) → move → act(interact → 아이템 빼기) → respond("꺼냈어!")
- **실패 시**: "호퍼가 비어있어" (`hopper.empty`)
- **의존**: HopperController

### 008. 발사기 아이템 넣기 — 화살/물약 충전
- **전체 체인**: "발사기에 넣어" → KoreanIntentHeuristics(DISPENSER_MARKERS) → USE_DISPENSER → DispenserController.start() → scan(dispenser 8블록) → navigate → companion.interact → 화살/물약 등 넣기
- **행동 루프**: scan(발사기) → move → act(interact → 아이템 넣기) → respond("넣었어!")
- **실패 시**: "발사기가 안 보여" (`dispenser.not_found`)
- **의존**: DispenserController(스텁 생성)

### 009. 투척기 아이템 넣기
- **전체 체인**: "투척기에 넣어" → KoreanIntentHeuristics(DROPPER_MARKERS) → USE_DROPPER → DropperController.start() → scan(dropper 8블록) → navigate → companion.interact → 아이템 넣기
- **행동 루프**: scan(투척기) → move → act(interact → 넣기) → respond("넣었어!")
- **실패 시**: "투척기가 안 보여" (`dropper.not_found`)
- **의존**: DropperController(스텁 생성)

### 010. 배럴(상자 대안) 사용 — 아이템 넣기/빼기
- **전체 체인**: "배럴에 넣어"/"배럴에서 빼" → KoreanIntentHeuristics(BARREL_MARKERS) → USE_BARREL → BarrelController.start() → scan(barrel 8블록) → navigate → companion.interact → 아이템 넣기/빼기
- **행동 루프**: scan(배럴) → move → act(interact → 아이템 이동) → respond("넣었어!" / "꺼냈어!")
- **실패 시**: "배럴이 안 보여" (`barrel.not_found`)
- **의존**: BarrelController(스텁 생성)

### 011. 서랍장(lectern) 책 넣기
- **전체 체인**: "책 올려놔" → KoreanIntentHeuristics(LECTERN_MARKERS) → USE_LECTERN → LecternController.start() → scan(lectern 8블록) → navigate → InventoryController.findItem(writable_book/written_book) → companion.interact(lecternPos) → 책 넣기
- **행동 루프**: scan(서랍장) → move → act(interact → 책 넣기) → respond("책 올려놨어!")
- **실패 시**: "서랍장이 안 보여" (`lectern.not_found`), "책이 없어" (`lectern.no_book`)
- **의존**: LecternController(스텁 생성)

### 012. 상자에 아이템 넣기 — "상자에 넣어"
- **전체 체인**: "상자에 넣어" → KoreanIntentHeuristics(CHEST_MARKERS) → USE_CHEST(action=deposit) → ChestController.start() → scan(chest 8블록) → navigate → companion.interact → 지정 아이템 또는 전부 넣기
- **행동 루프**: scan(상자) → move → act(interact → 아이템 넣기) → respond("넣었어!")
- **실패 시**: "상자가 안 보여" (`chest.not_found`), "상자가 가득 찼어" (`chest.full`)
- **의존**: ChestController(스텁 생성)

### 013. 상자에서 아이템 빼기 — "상자에서 빼"
- **전체 체인**: "상자에서 빼"/"상자에서 꺼내" → USE_CHEST(action=withdraw) → ChestController → scan(chest) → navigate → companion.interact → 아이템 꺼내기
- **행동 루프**: scan(상자) → move → act(interact → 아이템 빼기) → respond("꺼냈어!")
- **실패 시**: "상자가 비어있어" (`chest.empty`)
- **의존**: ChestController

### 014. 상자 내용물 보고 — "상자에 뭐 있어?"
- **전체 체인**: "상자에 뭐 있어?" → USE_CHEST(action=inspect) → ChestController → scan(chest) → navigate → companion.interact → 내용물 읽기 → ResponseTemplateLoader.load("chest.contents") → speak("상자에 OO, OO이 있어")
- **행동 루프**: scan(상자) → move → act(interact → 내용물 확인) → respond("OO이 있어")
- **실패 시**: "상자가 비어있어" (`chest.empty`)
- **의존**: ChestController

### 015. 엔더 상자 사용
- **전체 체인**: "엔더 상자 열어" → KoreanIntentHeuristics(ENDER_CHEST_MARKERS) → USE_ENDER_CHEST → scan(ender_chest 16블록) → navigate → companion.interact → 엔더 상자 GUI → 아이템 넣기/빼기
- **행동 루프**: scan(엔더 상자) → move → act(interact → 아이템 이동) → respond
- **실패 시**: "엔더 상자가 안 보여" (`ender_chest.not_found`)
- **의존**: ChestController

### 016. 화로 연료 자동 보충
- **전체 체인**: SmeltController.tick() → 화로 연료 슬롯 비어있음 + 제련 중 → InventoryController.findFuel() → 자동으로 연료 넣기 → 제련 계속
- **행동 루프**: scan(연료 슬롯 확인) → decide(비어있으면 보충) → act(연료 넣기)
- **실패 시**: "연료가 다 떨어졌어" (`smelt.fuel_ran_out`)
- **의존**: SmeltController, InventoryController

### 017. 캠프파이어 사용 — 고기 굽기
- **전체 체인**: "캠프파이어에 구워" → KoreanIntentHeuristics(CAMPFIRE_MARKERS) → USE_CAMPFIRE → scan(campfire 16블록) → navigate → companion.interact → 생고기 넣기(최대 4개) → 30초 대기 → 구운 고기 자동 드롭 → 줍기
- **행동 루프**: scan(캠프파이어) → move → act(interact → 고기 넣기) → scan(대기 → 완료) → act(줍기) → respond("구워졌어!")
- **실패 시**: "캠프파이어가 안 보여" (`campfire.not_found`)
- **의존**: CampfireController(스텁 생성)

### 018. 훈연기 사용 — 빠른 음식 제련
- **전체 체인**: "훈연기로 구워" → KoreanIntentHeuristics(SMOKER_MARKERS) → USE_SMOKER → scan(smoker 16블록) → navigate → companion.interact → 음식+연료 넣기 → 100틱(일반 화로 절반) → 꺼내기
- **행동 루프**: scan(훈연기) → move → act(interact → 넣기) → scan(완료) → act(꺼내기) → respond("다 구워졌어!")
- **실패 시**: "훈연기가 안 보여" (`smoker.not_found`)
- **의존**: SmokerController(스텁 생성)

### 019. 용광로 사용 — 빠른 광석 제련
- **전체 체인**: "용광로로 구워" → KoreanIntentHeuristics(BLAST_FURNACE_MARKERS) → USE_BLAST_FURNACE → scan(blast_furnace 16블록) → navigate → companion.interact → 광석+연료 넣기 → 100틱 → 꺼내기
- **행동 루프**: scan(용광로) → move → act(interact → 넣기) → scan(완료) → act(꺼내기) → respond("다 구워졌어!")
- **실패 시**: "용광로가 안 보여" (`blast_furnace.not_found`)
- **의존**: BlastFurnaceController(스텁 생성)

### 020. 블록 상호작용 시 swingHand 통일
- **전체 체인**: 모든 BlockInteractionController → companion.interact(blockPos) 호출 시 → companion.swingHand(Hand.MAIN_HAND) 자동 호출 → 클라이언트에서 팔 휘두르기 표시
- **행동 루프**: act(모든 블록 상호작용에 swingHand 포함)
- **실패 시**: 없음
- **의존**: CompanionEntity.swingHand()

---

## B. 피글린 거래 (021-030)

### 021. "피글린이랑 거래" → 네더에서 피글린 찾기
- **전체 체인**: "피글린이랑 거래" → KoreanIntentHeuristics(RegistryLexicon ENTITY "피글린"→"piglin" + BARTER_MARKERS ["거래","바터"]) → BARTER_PIGLIN → BarterController.startBarter() → companion.getWorld().getRegistryKey() == NETHER 확인 → scan(piglin 32블록, 성인만, zombified 제외) → navigate(piglinPos)
- **행동 루프**: scan(피글린 탐색) → move(피글린 위치)
- **실패 시**: "네더에 있어야 해" (`barter.not_in_nether`), "피글린이 안 보여" (`barter.piglin_not_found`)
- **의존**: BarterController(스텁 생성)

### 022. 금 인곳 던지기 — 피글린에게
- **전체 체인**: BarterController.tick() → 피글린 도착 → InventoryController.findItem(gold_ingot) → equipItem → companion.dropStack(goldIngotStack, false) → ItemEntity 생성(피글린 앞에 드롭) → 피글린이 금 인곳 줍기
- **행동 루프**: act(금 인곳 장비 → dropStack) → scan(피글린 금 줍기 확인)
- **실패 시**: "금 인곳이 없어" (`barter.no_gold`)
- **의존**: BarterController, InventoryController

### 023. 바터 대기 → 피글린이 아이템 던질 때까지
- **전체 체인**: BarterController.tick() → 피글린 금 줍기 감지 → 6초(120틱) 대기 → 피글린이 바터 아이템 드롭 → ItemEntity 생성
- **행동 루프**: scan(피글린 금 줍기) → act(대기 6초) → scan(바터 아이템 드롭 감지)
- **실패 시**: 타임아웃 10초 → "피글린이 아무것도 안 줘" (`barter.timeout`)
- **의존**: BarterController

### 024. 바터 아이템 줍기
- **전체 체인**: 023 이후 → scan(주변 ItemEntity) → navigate(itemPos) → pickup → InventoryController.addItem → ResponseTemplateLoader.load("barter.received", item=itemName) → speak("OO을 받았어!")
- **행동 루프**: scan(ItemEntity) → move → act(줍기) → respond("OO을 받았어!")
- **실패 시**: 아이템 못 찾으면 무시
- **의존**: BarterController, GatherController

### 025. 바터 결과 보고
- **전체 체인**: BarterController → 바터 완료 → 받은 아이템 목록 → ResponseTemplateLoader.load("barter.result", items=itemList) → speak("피글린한테 OO을 받았어")
- **행동 루프**: act(바터 완료) → respond("OO 받았어")
- **실패 시**: 없음
- **의존**: BarterController, ResponseTemplateLoader

### 026. 반복 바터 — "계속 거래해"
- **전체 체인**: "계속 거래해" → BarterController.setRepeat(true) → 금 인곳 있는 동안 반복: 던지기 → 대기 → 줍기 → 보고 → repeat
- **행동 루프**: act(던지기) → scan(대기) → act(줍기) → decide(금 남았으면 repeat) → respond("N번 거래했어")
- **실패 시**: "금 인곳 다 썼어" (`barter.no_more_gold`)
- **의존**: BarterController

### 027. 피글린 어그로 관리 — 금 갑옷 착용 확인
- **전체 체인**: BarterController.startBarter() → companion 갑옷 확인 → 금 갑옷 미착용 시 → 피글린 적대 가능 경고 → ResponseTemplateLoader.load("barter.no_gold_armor") → speak("금 갑옷이 없어서 피글린이 공격할 수도 있어")
- **행동 루프**: decide(금 갑옷 확인) → respond(경고)
- **실패 시**: 없음 (경고만)
- **의존**: BarterController, InventoryController

### 028. 피글린 공격 시 → 전투 전환
- **전체 체인**: BarterController.tick() → 피글린이 적대 상태 감지(piglin.getTarget() == companion) → BarterController.stop() → CombatController.engageTarget(piglin) → 전투 시작
- **행동 루프**: scan(피글린 적대 감지) → decide(전투 전환) → act(전투)
- **실패 시**: 없음
- **의존**: BarterController, CombatController

### 029. "거래 중단" → 바터 즉시 중단
- **전체 체인**: "거래 중단" → KoreanIntentHeuristics(cancel) → BarterController.stop() → idle
- **행동 루프**: act(중단) → idle
- **실패 시**: 없음
- **의존**: BarterController.stop()

### 030. 주민 거래 — "주민이랑 거래"
- **전체 체인**: "주민이랑 거래" → KoreanIntentHeuristics(RegistryLexicon ENTITY "주민"→"villager" + TRADE_MARKERS) → TRADE_VILLAGER → TradeController.startTrade() → scan(villager 32블록) → navigate → companion.interact(villager) → 거래 GUI → 거래 항목 확인 → 에메랄드/아이템 교환 → 결과물 꺼내기
- **행동 루프**: scan(주민) → move → act(interact → 거래 항목 확인 → 교환) → respond("거래했어!")
- **실패 시**: "주민이 안 보여" (`trade.villager_not_found`), "에메랄드가 없어" (`trade.no_emerald`)
- **의존**: TradeController(스텁 생성)

---

## C. 추가 농업/동물 (031-040)

### 031. 양봉 — 꿀 수확
- **전체 체인**: "꿀 수확해" → KoreanIntentHeuristics(HONEY_MARKERS ["꿀","양봉","벌집"]) → HARVEST_HONEY → HoneyController.start() → scan(bee_nest/beehive 16블록, honey_level=5) → navigate → InventoryController.findItem(glass_bottle) → equipItem → companion.interact(hivePos) → honey_bottle 획득
- **행동 루프**: scan(벌집 honey_level 확인) → move(벌집) → act(interact → 꿀 수확) → respond("꿀 수확했어!")
- **실패 시**: "벌집이 안 보여" (`honey.no_hive`), "꿀이 아직 안 찼어" (`honey.not_full`)

---

## V8 완료 체크
- [x] 001-050
- **의존**: HoneyController(스텁 생성), InventoryController

### 032. 양봉 — 벌집 캠프파이어로 안전 수확
- **전체 체인**: HoneyController.tick() → 수확 전 벌집 아래 campfire 확인 → 없으면 → ResponseTemplateLoader.load("honey.no_campfire") → speak("캠프파이어 없으면 벌이 화나") → 캠프파이어 설치 가능하면 설치 → 수확
- **행동 루프**: scan(벌집 아래 campfire) → decide(없으면 경고/설치) → act(수확)
- **실패 시**: "캠프파이어가 없어, 벌이 공격할 수 있어" (`honey.no_campfire`)
- **의존**: HoneyController

### 033. 벌집에서 벌집 조각 수확 — 가위 사용
- **전체 체인**: "벌집 조각 수확" → HoneyController → scan(beehive, honey_level=5) → InventoryController.findItem(shears) → equipItem → companion.interact(hivePos) → honeycomb 드롭 → 줍기
- **행동 루프**: scan(벌집) → move → act(가위로 interact → 조각 드롭) → act(줍기)
- **실패 시**: "가위가 없어" (`honey.no_shears`)
- **의존**: HoneyController, InventoryController

### 034. 목장 울타리 점검 — 빈 곳 보고
- **전체 체인**: "울타리 점검해" → KoreanIntentHeuristics(FENCE_CHECK_MARKERS) → CHECK_FENCE → FenceController.check() → scan(주변 fence 블록 32블록) → 연결 상태 확인 → 빈 곳(fence_gate open 또는 gap) 감지 → ResponseTemplateLoader.load("fence.gap_found") → speak("울타리에 빈 곳이 있어!")
- **행동 루프**: scan(울타리 블록) → act(연결 상태 분석) → respond("빈 곳이 있어!" 또는 "울타리 괜찮아!")
- **실패 시**: "울타리가 안 보여" (`fence.not_found`)
- **의존**: FenceController(스텁 생성)

### 035. 동물 유인 — 먹이로 이동시키기
- **전체 체인**: "소 데려와"/"동물 유인해" → KoreanIntentHeuristics(LURE_MARKERS ["유인","데려와"]) → LURE_ANIMAL → LureController.start() → scan(target animal 32블록) → InventoryController.findItem(적합 먹이: cow→wheat, pig→carrot, chicken→seeds) → equipItem → navigate(동물 근처) → 동물이 먹이 보고 따라옴 → 원하는 위치까지 이동
- **행동 루프**: scan(동물) → act(먹이 장비) → move(동물 근처 → 유인 → 목적지로 이동) → scan(동물 따라오는지 확인)
- **실패 시**: "OO이 안 보여" (`lure.animal_not_found`), "먹이가 없어" (`lure.no_food`)
- **의존**: LureController(스텁 생성), InventoryController

### 036. 도축 → 고기 자동 줍기
- **전체 체인**: "소 잡아" → CombatController(HUNT_ANIMAL) → attack(cow) → 사망 → 드롭(raw_beef + leather) → scan(ItemEntity) → navigate → pickup → respond("소고기 얻었어!")
- **행동 루프**: act(공격 → 사망) → scan(드롭) → move → act(줍기) → respond
- **실패 시**: 없음
- **의존**: CombatController, GatherController

### 037. 양털 깎기 — "양털 깎아"
- **전체 체인**: "양털 깎아" → KoreanIntentHeuristics(SHEAR_MARKERS ["깎아","양털"]) → SHEAR_SHEEP → ShearController.start() → scan(sheep 16블록) → navigate → InventoryController.findItem(shears) → equipItem → companion.interact(sheep) → 양털 드롭 → 줍기
- **행동 루프**: scan(양) → move → act(가위로 interact → 양털 드롭) → act(줍기) → scan(다음 양) → repeat
- **실패 시**: "양이 안 보여" (`shear.no_sheep`), "가위가 없어" (`shear.no_shears`)
- **의존**: ShearController(스텁 생성), InventoryController

### 038. 동물 번식 — "번식시켜"
- **전체 체인**: "소 번식시켜" → KoreanIntentHeuristics(BREED_MARKERS ["번식","교배"]) → BREED_ANIMAL → BreedController.start() → scan(같은 종 동물 2마리 이상) → navigate(animal1) → InventoryController.findItem(적합 먹이) → equipItem → companion.interact(animal1) → 하트 파티클 → navigate(animal2) → interact → 번식 시작
- **행동 루프**: scan(같은 종 2마리) → move(첫째) → act(먹이 주기) → move(둘째) → act(먹이 주기) → scan(아기 동물 생성 확인) → respond("번식시켰어!")
- **실패 시**: "같은 동물 2마리가 필요해" (`breed.not_enough`), "먹이가 없어" (`breed.no_food`)
- **의존**: BreedController(스텁 생성), InventoryController

### 039. 동물 번식 쿨다운 확인
- **전체 체인**: BreedController.tick() → 대상 동물 breedingAge > 0 (쿨다운 중) → ResponseTemplateLoader.load("breed.cooldown") → speak("아직 번식 쿨다운이야")
- **행동 루프**: scan(번식 쿨다운 확인) → respond("쿨다운이야")
- **실패 시**: 없음
- **의존**: BreedController, AnimalEntity.getBreedingAge()

### 040. 우유 짜기 — "우유 짜"
- **전체 체인**: "우유 짜" → KoreanIntentHeuristics(MILK_MARKERS ["우유","짜"]) → MILK_COW → MilkController.start() → scan(cow 16블록) → navigate → InventoryController.findItem(bucket) → equipItem → companion.interact(cow) → bucket→milk_bucket 변환
- **행동 루프**: scan(소) → move → act(빈 양동이로 interact → 우유 양동이) → respond("우유 짰어!")
- **실패 시**: "소가 안 보여" (`milk.no_cow`), "양동이가 없어" (`milk.no_bucket`)
- **의존**: MilkController(스텁 생성), InventoryController

---

## D. 생존 자동화 실행 (041-050)

### 041. 배고프면 자동으로 먹기 (tick에서 체크)
- **전체 체인**: SurvivalAutomation.tick() → companion.getHungerManager().getFoodLevel() < 8 → InventoryController.findBestFood() → equipItem → companion.startUsingItem(Hand.MAIN_HAND) → 32틱 먹기 → 배고픔 회복 → ResponseTemplateLoader.load("survival.ate") → speak("밥 먹었어")
- **행동 루프**: scan(매 틱 배고픔 체크) → decide(< 8이면 먹기) → act(먹기) → respond("밥 먹었어")
- **실패 시**: "먹을 게 없어" (`survival.no_food`)
- **의존**: SurvivalAutomation(스텁 생성), InventoryController, HungerManager

### 042. 밤에 자동으로 침대 (명령 없어도)
- **전체 체인**: SurvivalAutomation.tick() → world.getTimeOfDay() >= 13000 + companion.isIdle() → scan(bed 16블록) → navigate(bedPos) → companion.interact(bedPos) → companion.sleep(bedPos) → 아침까지 대기 → "잘 잤어" 보고
- **행동 루프**: scan(밤 + idle + 침대) → move(침대) → act(interact → sleep) → scan(아침) → respond("잘 잤어")
- **실패 시**: "침대가 안 보여" (`survival.no_bed`)
- **의존**: SurvivalAutomation, CompanionEntity.sleep()

### 043. 체력 낮으면 안전한 곳으로 이동
- **전체 체인**: SurvivalAutomation.tick() → companion.getHealth() < companion.getMaxHealth() * 0.3 + 전투 중 아님 → RecoveryTargeting.findSafePosition() → navigate(safePos) → ResponseTemplateLoader.load("survival.retreating") → speak("체력이 위험해, 피할게")
- **행동 루프**: scan(체력 30% 이하 + 비전투) → move(안전 위치) → respond("체력이 위험해")
- **실패 시**: 안전 위치 없으면 제자리 대기
- **의존**: SurvivalAutomation, RecoveryTargeting

### 044. 인벤 가득 → 자동으로 상자 정리
- **전체 체인**: SurvivalAutomation.tick() → companion.getInventory() 빈 슬롯 == 0 + 명령 없음 → scan(chest 16블록) → navigate(chestPos) → companion.interact(chestPos) → 가치 낮은 아이템(dirt, cobblestone 과잉분) 상자에 넣기 → ResponseTemplateLoader.load("survival.inventory_sorted") → speak("인벤 정리했어")
- **행동 루프**: scan(인벤 가득 + 상자) → move(상자) → act(interact → 아이템 이동) → respond("정리했어")
- **실패 시**: "상자가 없어, 인벤이 가득 찼어" (`survival.inventory_full_no_chest`)
- **의존**: SurvivalAutomation, InventoryController, ChestController

### 045. 횃불 자동 설치 (어두운 곳 지나갈 때)
- **전체 체인**: SurvivalAutomation.tick() → world.getLightLevel(LightType.BLOCK, companion.getBlockPos()) < 4 + companion.isMoving() → InventoryController.findItem(torch) → equipItem → companion.interactBlock(groundPos, Direction.UP) → placeBlock(torch) → 밝아짐
- **행동 루프**: scan(이동 중 빛 레벨 < 4) → decide(횃불 있으면 설치) → act(placeBlock torch)
- **실패 시**: 횃불 없으면 무시
- **의존**: SurvivalAutomation, InventoryController

### 046. 위험 자동 회피 (용암/선인장/낙하)
- **전체 체인**: SurvivalAutomation.tick() → DangerAnalyzer.scanImmediate() → 인접 2블록 내 lava/cactus/절벽 감지 → navigate(위험 반대 방향 3블록) → ResponseTemplateLoader.load("survival.danger_avoided") → speak("위험해!")
- **행동 루프**: scan(인접 위험) → decide(회피) → move(반대 방향) → respond("위험해!")
- **실패 시**: 없음
- **의존**: SurvivalAutomation, DangerAnalyzer

### 047. 날씨 대응 (비→지붕, 천둥→실내)
- **전체 체인**: SurvivalAutomation.tick() → world.isRaining() + companion.isIdle() → scan(roof 위치) → navigate(roofPos) → isThundering()이면 실내 추가 탐색
- **행동 루프**: scan(날씨 + idle) → move(지붕/실내) → respond("비 피할게" / "번개 피할게")
- **실패 시**: 지붕 없으면 무시
- **의존**: SurvivalAutomation, WeatherObserver

### 048. 적 자동 감지 → 전투 또는 도주 판단
- **전체 체인**: SurvivalAutomation.tick() → DangerAnalyzer.scanHostiles() → 적대몹 감지 → companion.getHealth()/getMaxHealth() 비율 확인 → 50% 이상 → CombatController.engageTarget() → 50% 미만 → RecoveryTargeting.flee() → navigate(반대 방향)
- **행동 루프**: scan(적대몹) → decide(체력 50%+ → 전투, 50%- → 도주) → act(전투 또는 도주)
- **실패 시**: 없음
- **의존**: SurvivalAutomation, DangerAnalyzer, CombatController

### 049. 아이템 자동 줍기 (3블록 이내)
- **전체 체인**: SurvivalAutomation.tick() → scan(ItemEntity 3블록 이내) → companion.isIdle() → navigate(itemPos) → 접근 → 자동 pickup → InventoryController.addItem
- **행동 루프**: scan(근처 아이템 + idle) → move(아이템) → act(줍기)
- **실패 시**: 인벤 가득이면 무시
- **의존**: SurvivalAutomation, GatherController

### 050. 도구 자동 장착 — 상황별 최적 도구
- **전체 체인**: SurvivalAutomation.tick() → 현재 작업 타입 확인 → 채굴 중: 블록에 맞는 최적 도구(pickaxe for stone, axe for wood, shovel for dirt) → InventoryController.findBestTool(blockType) → equipItem(bestTool) → 자동 장착
- **행동 루프**: scan(현재 작업 + 대상 블록) → decide(최적 도구 선택) → act(도구 교체)
- **실패 시**: 최적 도구 없으면 현재 도구 유지
- **의존**: SurvivalAutomation, InventoryController, ToolSelector(스텁 생성)

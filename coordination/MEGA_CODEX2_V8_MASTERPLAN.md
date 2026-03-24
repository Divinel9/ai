# CODEX2 메가 지시서 V8 — 잔여 갭 완전 충족 (001-050)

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

## A. 제작 실제 동작 (001-020)

### [x] 001. "곡괭이 만들어" → 전체 제작 체인
- **전체 체인**: "곡괭이 만들어" → KoreanIntentHeuristics(RegistryLexicon ITEM "곡괭이"→"pickaxe" + CRAFT_MARKERS) → CRAFT_ITEM(item=wooden_pickaxe) → CraftController.startCraft() → scan(주변 crafting_table) → navigate(tablePos) → companion.interact(tablePos) → RecipeManager.getRecipe(wooden_pickaxe) → 재료 확인(판자3+막대2) → craftItem() → 보고
- **행동 루프**: scan(작업대 16블록 내 탐색) → move(작업대) → act(interact → 레시피 확인 → 재료 확인 → 제작) → scan(제작 결과 확인)
- **실패 시**: "작업대가 안 보여" (`craft.no_crafting_table`), "재료가 모자라" (`craft.missing_materials`)
- **의존**: CraftController(스텁 생성), RecipeManager, InventoryController

### [x] 002. "막대 만들어" → 2x2 제작 (작업대 불필요)
- **전체 체인**: "막대 만들어" → RegistryLexicon ITEM("막대"→"stick") → CRAFT_ITEM(item=stick) → CraftController → RecipeManager.getRecipe(stick) → 2x2 레시피 → 작업대 불필요 → 인벤 내 크래프팅 그리드 사용 → 판자 2개 확인 → craftItem(stick)
- **행동 루프**: decide(2x2 레시피 → 작업대 불필요) → act(인벤 내 제작) → respond("막대 만들었어!")
- **실패 시**: "판자가 없어" (`craft.missing_materials`)
- **의존**: CraftController, RecipeManager

### [x] 003. "횃불 만들어" → 석탄+막대 확인 → 제작
- **전체 체인**: "횃불 만들어" → RegistryLexicon ITEM("횃불"→"torch") → CRAFT_ITEM(item=torch) → CraftController → RecipeManager.getRecipe(torch) → 재료: coal+stick → InventoryController.hasItems([coal, stick]) → craftItem(torch)
- **행동 루프**: decide(재료 확인) → act(제작) → respond("횃불 만들었어!")
- **실패 시**: "석탄이 없어" / "막대가 없어" (`craft.missing_materials`)
- **의존**: CraftController, RecipeManager

### [x] 004. "빵 만들어" → 밀 3개 확인 → 작업대 → 제작
- **전체 체인**: "빵 만들어" → RegistryLexicon ITEM("빵"→"bread") → CRAFT_ITEM(item=bread) → CraftController → RecipeManager.getRecipe(bread) → 재료: wheat×3 → scan(crafting_table) → navigate → interact → craftItem(bread)
- **행동 루프**: scan(작업대) → move(작업대) → act(interact → 제작) → respond("빵 만들었어!")
- **실패 시**: "밀이 부족해. 밀 3개가 필요해" (`craft.missing_materials`)
- **의존**: CraftController, RecipeManager

### [x] 005. "상자 만들어" → 판자 8개 → 작업대 → 제작
- **전체 체인**: "상자 만들어" → RegistryLexicon ITEM("상자"→"chest") → CRAFT_ITEM(item=chest) → CraftController → 재료: planks×8 → scan(crafting_table) → navigate → interact → craftItem(chest)
- **행동 루프**: scan(작업대) → move(작업대) → act(제작) → respond("상자 만들었어!")
- **실패 시**: "판자가 부족해. 판자 8개가 필요해" (`craft.missing_materials`)
- **의존**: CraftController, RecipeManager

### [x] 006. "화로 만들어" → 돌 8개 → 작업대 → 제작
- **전체 체인**: "화로 만들어" → RegistryLexicon ITEM("화로"→"furnace") → CRAFT_ITEM(item=furnace) → CraftController → 재료: cobblestone×8 → scan(crafting_table) → navigate → interact → craftItem(furnace)
- **행동 루프**: scan(작업대) → move(작업대) → act(제작) → respond("화로 만들었어!")
- **실패 시**: "조약돌이 부족해. 돌 8개가 필요해" (`craft.missing_materials`)
- **의존**: CraftController, RecipeManager

### [x] 007. 재료 부족 시 → 부족 재료 구체적 보고
- **전체 체인**: CraftController.startCraft() → RecipeManager.getRecipe(item) → InventoryController.checkMaterials(recipe) → 부족 재료 목록 생성 → ResponseTemplateLoader.load("craft.missing_materials", missing=missingList) → speak("재료가 모자라. OO이 N개 필요해")
- **행동 루프**: decide(재료 체크) → respond("재료가 모자라. OO이 N개 필요해")
- **실패 시**: 없음 (이것 자체가 보고)
- **의존**: RecipeManager, InventoryController

### [x] 008. 작업대 없으면 → 자동 제작 (판자 4개로)
- **전체 체인**: CraftController.startCraft() → scan(crafting_table) → 없음 → InventoryController.hasItems([planks×4]) → 있으면 → craftItem(crafting_table) → placeBlock(companion.getPos() 앞) → ResponseTemplateLoader.load("craft.made_table") → speak("작업대 만들었어")
- **행동 루프**: scan(작업대 없음) → decide(판자 4개 있으면 자동 제작) → act(작업대 제작 → 설치) → scan(작업대 확인) → 원래 제작 계속
- **실패 시**: "작업대가 없고, 판자도 없어" (`craft.no_table_no_planks`)
- **의존**: CraftController, InventoryController

### [x] 009. RecipeManager API 사용하여 레시피 검색
- **전체 체인**: CraftController.startCraft(itemId) → world.getRecipeManager().listAllOfType(RecipeType.CRAFTING) → 해당 아이템 output 매칭 → CraftingRecipe 반환 → 필요 재료 목록 추출
- **행동 루프**: act(RecipeManager 쿼리 → 레시피 찾기 → 재료 목록 반환)
- **실패 시**: "레시피를 모르겠어" (`craft.unknown_recipe`)
- **의존**: RecipeManager, RecipeType.CRAFTING

### [x] 010. 제작 완료 → "만들었어!" 보고
- **전체 체인**: CraftController → craftItem() 성공 → 인벤토리에 아이템 추가 확인 → ResponseTemplateLoader.load("craft.success", item=itemName) → speak("만들었어!")
- **행동 루프**: act(제작) → scan(인벤 확인) → respond("만들었어!")
- **실패 시**: 없음
- **의존**: CraftController, ResponseTemplateLoader

### [x] 011. "철 곡괭이 만들어" → 상위 등급 제작
- **전체 체인**: "철 곡괭이 만들어" → RegistryLexicon("철 곡괭이"→"iron_pickaxe") → CRAFT_ITEM(item=iron_pickaxe) → RecipeManager → 재료: iron_ingot×3 + stick×2 → scan(crafting_table) → navigate → interact → craftItem
- **행동 루프**: scan(작업대) → move → act(제작) → respond("철 곡괭이 만들었어!")
- **실패 시**: "철 주괴가 부족해" (`craft.missing_materials`)
- **의존**: CraftController, RecipeManager

### [x] 012. "다이아 검 만들어" → 다이아몬드 등급 제작
- **전체 체인**: "다이아 검 만들어" → RegistryLexicon("다이아 검"→"diamond_sword") → CRAFT_ITEM(item=diamond_sword) → RecipeManager → 재료: diamond×2 + stick×1 → scan(crafting_table) → navigate → craftItem
- **행동 루프**: scan(작업대) → move → act(제작) → respond("다이아 검 만들었어!")
- **실패 시**: "다이아몬드가 부족해" (`craft.missing_materials`)
- **의존**: CraftController, RecipeManager

### [x] 013. "갑옷 만들어" → 갑옷 세트 제작
- **전체 체인**: "철 갑옷 만들어" → RegistryLexicon("철 갑옷"→"iron_chestplate") → CRAFT_ITEM(item=iron_chestplate) → RecipeManager → 재료: iron_ingot×8 → scan(crafting_table) → navigate → craftItem
- **행동 루프**: scan(작업대) → move → act(제작) → respond("갑옷 만들었어!")
- **실패 시**: "철 주괴가 부족해. 8개 필요해" (`craft.missing_materials`)
- **의존**: CraftController, RecipeManager

### [x] 014. "양동이 만들어" → 양동이 제작
- **전체 체인**: "양동이 만들어" → RegistryLexicon ITEM("양동이"→"bucket") → CRAFT_ITEM(item=bucket) → RecipeManager → 재료: iron_ingot×3 → scan(crafting_table) → navigate → craftItem
- **행동 루프**: scan(작업대) → move → act(제작) → respond("양동이 만들었어!")
- **실패 시**: "철 주괴가 부족해" (`craft.missing_materials`)
- **의존**: CraftController, RecipeManager

### [x] 015. "침대 만들어" → 침대 제작
- **전체 체인**: "침대 만들어" → RegistryLexicon ITEM("침대"→"bed") → CRAFT_ITEM(item=white_bed) → RecipeManager → 재료: wool×3 + planks×3 → scan(crafting_table) → navigate → craftItem
- **행동 루프**: scan(작업대) → move → act(제작) → respond("침대 만들었어!")
- **실패 시**: "양털이 부족해" (`craft.missing_materials`)
- **의존**: CraftController, RecipeManager

### [x] 016. "문 만들어" → 문 제작
- **전체 체인**: "문 만들어" → RegistryLexicon ITEM("문"→"oak_door") → CRAFT_ITEM(item=oak_door) → RecipeManager → 재료: planks×6 → scan(crafting_table) → navigate → craftItem
- **행동 루프**: scan(작업대) → move → act(제작) → respond("문 만들었어!")
- **실패 시**: "판자가 부족해" (`craft.missing_materials`)
- **의존**: CraftController, RecipeManager

### [x] 017. "사다리 만들어" → 사다리 제작
- **전체 체인**: "사다리 만들어" → RegistryLexicon ITEM("사다리"→"ladder") → CRAFT_ITEM(item=ladder) → RecipeManager → 재료: stick×7 → scan(crafting_table) → navigate → craftItem
- **행동 루프**: scan(작업대) → move → act(제작) → respond("사다리 만들었어!")
- **실패 시**: "막대가 부족해" (`craft.missing_materials`)
- **의존**: CraftController, RecipeManager

### [x] 018. "울타리 만들어" → 울타리 제작
- **전체 체인**: "울타리 만들어" → RegistryLexicon ITEM("울타리"→"oak_fence") → CRAFT_ITEM(item=oak_fence) → RecipeManager → 재료: planks×4 + stick×2 → scan(crafting_table) → navigate → craftItem
- **행동 루프**: scan(작업대) → move → act(제작) → respond("울타리 만들었어!")
- **실패 시**: "재료가 부족해" (`craft.missing_materials`)
- **의존**: CraftController, RecipeManager

### [x] 019. 대량 제작 — "횃불 16개 만들어"
- **전체 체인**: "횃불 16개 만들어" → KoreanIntentHeuristics(CRAFT_MARKERS + 수량 파싱) → CRAFT_ITEM(item=torch, count=16) → CraftController → 재료: coal×4 + stick×4 확인 → craftItem(torch) × 4번(레시피 당 4개) → 보고
- **행동 루프**: decide(수량 계산 → 제작 횟수) → act(반복 제작) → scan(매 제작 후 재료 확인) → repeat → respond("횃불 16개 만들었어!")
- **실패 시**: "재료가 N개밖에 안 되서 M개만 만들었어" (`craft.partial_success`)
- **의존**: CraftController, 수량 파싱

### [x] 020. "뭐 만들 수 있어?" → 현재 재료로 가능한 제작 목록 보고
- **전체 체인**: "뭐 만들 수 있어?" → KoreanIntentHeuristics(CRAFT_QUERY_MARKERS) → QUERY_CRAFTABLE → CraftController.listCraftable() → RecipeManager.listAllOfType(CRAFTING) → InventoryController로 각 레시피 재료 체크 → 가능한 아이템 목록 → ResponseTemplateLoader.load("craft.available_list") → speak
- **행동 루프**: act(레시피 전체 스캔 → 재료 매칭) → respond("지금은 OO, OO을 만들 수 있어")
- **실패 시**: "만들 수 있는 게 없어" (`craft.nothing_craftable`)
- **의존**: CraftController, RecipeManager, InventoryController

---

## B. 제련 완전 동작 (021-030)

### [x] 021. "철 구워" → 화로 찾기 → 걸어가기 → 원석+연료 넣기 → 대기 → 꺼내기
- **전체 체인**: "철 구워" → KoreanIntentHeuristics(RegistryLexicon ITEM "철"→"raw_iron" + SMELT_MARKERS) → SMELT_ITEM(item=raw_iron) → SmeltController.startSmelt() → scan(furnace 16블록) → navigate(furnacePos) → companion.interact(furnacePos) → 원석 넣기(slot 0) + 연료 넣기(slot 1) → 대기(200틱/10초 per item) → 결과물 꺼내기(slot 2)
- **행동 루프**: scan(화로) → move(화로) → act(interact → 원석/연료 넣기) → scan(제련 진행 체크, 매 틱) → act(완료 시 꺼내기)
- **실패 시**: "화로가 안 보여" (`smelt.no_furnace`)
- **의존**: SmeltController(스텁 생성), InventoryController

### [x] 022. "금 구워" → 금 원석 제련
- **전체 체인**: "금 구워" → RegistryLexicon("금"→"raw_gold") → SMELT_ITEM(item=raw_gold) → SmeltController → 021과 동일 로직
- **행동 루프**: 021과 동일
- **실패 시**: "금 원석이 없어" (`smelt.missing_material`)
- **의존**: SmeltController

### [x] 023. "모래 구워" → 유리 제련
- **전체 체인**: "모래 구워" → RegistryLexicon("모래"→"sand") → SMELT_ITEM(item=sand) → SmeltController → scan(furnace) → navigate → interact → sand 넣기 + 연료 → 대기 → glass 꺼내기
- **행동 루프**: 021과 동일
- **실패 시**: "모래가 없어" (`smelt.missing_material`)
- **의존**: SmeltController

### [x] 024. 연료 자동 선택 (석탄 > 목탄 > 나무)
- **전체 체인**: SmeltController.selectFuel() → InventoryController.findItem(coal) → 없으면 charcoal → 없으면 planks → 없으면 실패 → 선택된 연료를 화로 slot 1에 넣기
- **행동 루프**: decide(석탄 확인 → 없으면 목탄 → 없으면 나무) → act(연료 넣기)
- **실패 시**: "연료가 없어" (`smelt.no_fuel`)
- **의존**: SmeltController, InventoryController

### [x] 025. 연료 없으면 → "연료가 없어" 보고
- **전체 체인**: SmeltController.selectFuel() → 모든 연료 탐색 실패 → ResponseTemplateLoader.load("smelt.no_fuel") → speak("연료가 없어")
- **행동 루프**: decide(연료 없음) → respond("연료가 없어")
- **실패 시**: 없음 (이것 자체가 보고)
- **의존**: SmeltController, ResponseTemplateLoader

### [x] 026. 제련 진행 보고 ("굽고 있어")
- **전체 체인**: SmeltController.tick() → 제련 진행 중 → 첫 번째 아이템 시작 시 ResponseTemplateLoader.load("smelt.in_progress") → speak("굽고 있어, 잠깐 기다려")
- **행동 루프**: act(제련 시작) → respond("굽고 있어") → scan(매 틱 진행 확인)
- **실패 시**: 없음
- **의존**: SmeltController, ResponseTemplateLoader

### [x] 027. 제련 완료 → 꺼내기 → "다 구워졌어" 보고
- **전체 체인**: SmeltController.tick() → 화로 slot 2에 결과물 감지 → companion.interact(furnacePos) → 결과물 꺼내기 → InventoryController.addItem(result) → ResponseTemplateLoader.load("smelt.complete") → speak("다 구워졌어!")
- **행동 루프**: scan(화로 출력 슬롯) → act(꺼내기) → respond("다 구워졌어!")
- **실패 시**: 없음
- **의존**: SmeltController, ResponseTemplateLoader

### [x] 028. 대량 제련 — 여러 개 연속 제련
- **전체 체인**: SMELT_ITEM(item=raw_iron, count=8) → SmeltController → 연료 충분 확인 → 원석 8개 순차 넣기 → 200틱×8 대기 → 매 완료마다 꺼내기 → 전체 완료 보고
- **행동 루프**: act(원석 넣기) → scan(제련 완료) → act(꺼내기 + 다음 원석 넣기) → repeat → respond("철 주괴 8개 다 구워졌어!")
- **실패 시**: "중간에 연료가 떨어졌어" (`smelt.fuel_ran_out`)
- **의존**: SmeltController

### [x] 029. "고기 구워" → 화로에서 고기 굽기
- **전체 체인**: "고기 구워" → RegistryLexicon("고기"→"raw_beef"/"raw_porkchop"/"raw_chicken"/"raw_mutton") → SMELT_ITEM → SmeltController → scan(furnace) → navigate → 생고기+연료 넣기 → 대기 → 구운 고기 꺼내기
- **행동 루프**: 021과 동일 (생고기 자동 선택)
- **실패 시**: "생고기가 없어" (`smelt.missing_material`)
- **의존**: SmeltController, RegistryLexicon

### [x] 030. 제련 중단 → "그만 구워" 처리
- **전체 체인**: "그만 구워"/"제련 중단" → KoreanIntentHeuristics(cancel) → SmeltController.stop() → 화로에서 남은 재료 회수 → idle 전환
- **행동 루프**: act(제련 중단 → 재료 회수) → idle
- **실패 시**: 없음
- **의존**: SmeltController.stop()

---

## C. 인챈트/양조/수리 (031-040)

### [x] 031. "검 인챈트해" → 인챈팅 테이블 찾기 → 인챈트
- **전체 체인**: "검 인챈트해" → KoreanIntentHeuristics(ENCHANT_MARKERS) → ENCHANT_ITEM(item=sword) → EnchantController.startEnchant() → scan(enchanting_table 16블록) → navigate(tablePos) → companion.interact(tablePos) → InventoryController.hasItem(lapis_lazuli) 확인 → 검+라피스 넣기 → 인챈트 선택(가장 높은 레벨) → 인챈트 실행
- **행동 루프**: scan(인챈팅 테이블) → move(테이블) → act(interact → 아이템/라피스 넣기 → 인챈트) → respond("인챈트했어!")
- **실패 시**: "인챈팅 테이블이 없어" (`enchant.no_table`), "라피스가 없어" (`enchant.no_lapis`)
- **의존**: EnchantController(스텁 생성), InventoryController

### [x] 032. 인챈트 레벨 선택 — 최적 인챈트 자동 선택
- **전체 체인**: EnchantController → 인챈팅 테이블 GUI → 3개 옵션 중 가장 높은 레벨 선택 (경험치 충분 시) → 경험치 부족 시 가능한 최고 레벨
- **행동 루프**: decide(경험치 확인 → 가능한 최고 레벨) → act(해당 레벨 인챈트)
- **실패 시**: "경험치가 부족해" (`enchant.no_xp`)
- **의존**: EnchantController

### [x] 033. 인챈트 완료 보고 — "날카로움 III 붙었어!"
- **전체 체인**: EnchantController → 인챈트 완료 → 적용된 인챈트 읽기 → ResponseTemplateLoader.load("enchant.success", enchant=enchantName, level=level) → speak("날카로움 III 붙었어!")
- **행동 루프**: act(인챈트) → respond("OO 인챈트 붙었어!")
- **실패 시**: 없음
- **의존**: EnchantController, ResponseTemplateLoader

### [x] 034. "물약 만들어" → 양조기 찾기 → 재료 넣기 → 대기 → 꺼내기
- **전체 체인**: "힘 물약 만들어" → KoreanIntentHeuristics(BREW_MARKERS) → BREW_POTION(potion=strength) → BrewController.startBrew() → scan(brewing_stand 16블록) → navigate → companion.interact → 물병 넣기(하단 3슬롯) + 재료 넣기(상단 슬롯) + 블레이즈 가루(연료 슬롯) → 400틱 대기 → 결과물 꺼내기
- **행동 루프**: scan(양조기) → move(양조기) → act(interact → 재료 넣기) → scan(양조 진행) → act(완료 시 꺼내기) → respond("물약 만들었어!")
- **실패 시**: "양조기가 없어" (`brew.no_stand`), "재료가 없어" (`brew.missing_ingredient`)
- **의존**: BrewController(스텁 생성), InventoryController

### [x] 035. 양조 재료 자동 매칭
- **전체 체인**: BrewController.startBrew(potionType) → PotionRecipeMap.getRecipe(potionType) → 필요 재료 확인(예: strength → blaze_powder+nether_wart+water_bottle) → InventoryController.checkMaterials()
- **행동 루프**: decide(레시피 확인 → 재료 매칭) → act(재료 준비)
- **실패 시**: "OO이 없어" (`brew.missing_ingredient`)
- **의존**: BrewController, PotionRecipeMap(스텁 생성)

### [x] 036. "곡괭이 수리해" → 모루 찾기 → 수리
- **전체 체인**: "곡괭이 수리해" → KoreanIntentHeuristics(REPAIR_MARKERS) → REPAIR_ITEM(item=pickaxe) → RepairController.startRepair() → scan(anvil 16블록) → navigate(anvilPos) → companion.interact(anvilPos) → 수리할 아이템 + 같은 재료/같은 아이템 넣기 → 경험치 소비 → 수리 완료
- **행동 루프**: scan(모루) → move(모루) → act(interact → 아이템 넣기 → 수리) → respond("수리했어!")
- **실패 시**: "모루가 없어" (`repair.no_anvil`), "수리 재료가 없어" (`repair.no_material`)
- **의존**: RepairController(스텁 생성), InventoryController

### [x] 037. "인챈트 제거해" → 숫돌 찾기 → 사용
- **전체 체인**: "인챈트 제거해" → KoreanIntentHeuristics(DISENCHANT_MARKERS) → DISENCHANT_ITEM → DisenchantController → scan(grindstone 16블록) → navigate → companion.interact → 아이템 넣기 → 인챈트 제거 → 경험치 회수
- **행동 루프**: scan(숫돌) → move(숫돌) → act(interact → 인챈트 제거) → respond("인챈트 제거했어!")
- **실패 시**: "숫돌이 없어" (`disenchant.no_grindstone`)
- **의존**: DisenchantController(스텁 생성)

### [x] 038. "돌 잘라" → 석재절단기 찾기 → 사용
- **전체 체인**: "돌 잘라"/"석재 절단" → KoreanIntentHeuristics(STONECUTTER_MARKERS) → USE_STONECUTTER → StonecutterController → scan(stonecutter 16블록) → navigate → companion.interact → 돌 넣기 → 변환 선택 → 결과물 꺼내기
- **행동 루프**: scan(석재절단기) → move → act(interact → 돌 넣기 → 변환) → respond("잘랐어!")
- **실패 시**: "석재절단기가 없어" (`stonecutter.not_found`)
- **의존**: StonecutterController(스텁 생성)

### [x] 039. 제작 시 swingHand 애니메이션
- **전체 체인**: CraftController/SmeltController/EnchantController → 작업 시작 시 → companion.swingHand(Hand.MAIN_HAND) → 작업대/화로/인챈팅 테이블 상호작용 시각 효과
- **행동 루프**: act(상호작용 시 swingHand)
- **실패 시**: 없음
- **의존**: CompanionEntity.swingHand()

### [x] 040. 제작/제련 중 인터럽트 처리 — 새 명령 오면 즉시 중단
- **전체 체인**: CraftController/SmeltController.tick() → interruptCheck() → 새 playerCommand → 현재 작업 일시중단 → 재료 안전 회수 → 새 명령 처리
- **행동 루프**: scan(인터럽트 플래그) → decide(중단) → act(재료 회수 → 새 명령)
- **실패 시**: 없음
- **의존**: CompanionBrain.pendingPlayerCommand

---

## D. 탑승/이동 (041-050)

### [x] 041. "말 타" → 말 찾기 → 걸어가기 → 안장 확인 → startRiding()
- **전체 체인**: "말 타" → KoreanIntentHeuristics(RegistryLexicon ENTITY "말"→"horse" + RIDE_MARKERS) → RIDE_ENTITY(entity=horse) → RideController.startRide() → scan(horse 32블록) → navigate(horsePos) → InventoryController.hasItem(saddle) 확인 → companion.interact(horse) → companion.startRiding(horse)
- **행동 루프**: scan(말 탐색) → move(말 위치) → act(안장 확인 → interact → startRiding) → respond("말 탔어!")
- **실패 시**: "말이 안 보여" (`ride.entity_not_found`), "안장이 없어" (`ride.no_saddle`)
- **의존**: RideController(스텁 생성), InventoryController

### [x] 042. "보트 타" → 보트 설치 → startRiding() → 조향
- **전체 체인**: "보트 타" → RegistryLexicon ITEM("보트"→"oak_boat") → RIDE_ENTITY(entity=boat) → RideController → scan(주변 물) → InventoryController.findItem(boat) → navigate(waterPos) → placeBlock(boat on water) → companion.startRiding(boatEntity)
- **행동 루프**: scan(물 탐색) → move(물가) → act(보트 설치 → startRiding) → respond("보트 탔어!")
- **실패 시**: "보트가 없어" (`ride.no_boat`), "물이 없어" (`ride.no_water`)
- **의존**: RideController, InventoryController

### [x] 043. "내려" → stopRiding() — 탑승 해제
- **전체 체인**: "내려"/"내려줘" → KoreanIntentHeuristics(DISMOUNT_MARKERS ["내려","하차"]) → DISMOUNT → companion.stopRiding() → 탑승 해제
- **행동 루프**: act(stopRiding) → scan(안전 착지 확인)
- **실패 시**: 없음
- **의존**: CompanionEntity.stopRiding()

### [x] 044. 탑승 중 조향 — 플레이어 방향으로 이동
- **전체 체인**: RideController.tick() → companion.hasVehicle() == true → 플레이어 이동 방향 또는 명령 방향으로 vehicle 조향 → vehicle.setVelocity(direction)
- **행동 루프**: scan(플레이어 방향/명령) → act(vehicle 조향) → scan(경로 확인)
- **실패 시**: 없음
- **의존**: RideController, CompanionEntity.hasVehicle()

### [x] 045. "네더 가자" → 포탈 찾기 → 걸어가기 → 진입
- **전체 체인**: "네더 가자" → KoreanIntentHeuristics(PORTAL_MARKERS) → ENTER_PORTAL(dimension=nether) → PortalController.startPortal() → scan(nether_portal 64블록) → navigate(portalPos) → 포탈 블록 위에 서기 → 4초 대기 → 차원 이동
- **행동 루프**: scan(네더 포탈 블록) → move(포탈 위치) → act(포탈 위에 서기 → 4초 대기) → scan(차원 변경 확인)
- **실패 시**: "네더 포탈이 안 보여" (`portal.not_found`)
- **의존**: PortalController(스텁 생성)

### [x] 046. 네더 도착 후 → "네더에 왔어" 보고 + 화염 저항 확인
- **전체 체인**: PortalController.tick() → 차원 변경 감지(NETHER) → ResponseTemplateLoader.load("portal.nether_arrived") → speak("네더에 왔어!") → StatusEffectMonitor에 화염 저항 체크 요청
- **행동 루프**: scan(차원 확인) → respond("네더에 왔어!") → decide(화염 저항 확인)
- **실패 시**: 없음
- **의존**: PortalController, ResponseTemplateLoader

### [x] 047. "엔드 가자" → 엔드 포탈 찾기 → 진입
- **전체 체인**: "엔드 가자" → KoreanIntentHeuristics(PORTAL_MARKERS) → ENTER_PORTAL(dimension=end) → PortalController → scan(end_portal 64블록) → navigate(portalPos) → 포탈 프레임 위에 서기 → 즉시 차원 이동
- **행동 루프**: scan(엔드 포탈) → move(포탈) → act(포탈 진입) → scan(엔드 도착 확인)
- **실패 시**: "엔드 포탈이 안 보여" (`portal.not_found`)
- **의존**: PortalController

### [x] 048. 엔드 도착 후 → "엔드에 왔어" 보고
- **전체 체인**: PortalController.tick() → 차원 변경 감지(END) → ResponseTemplateLoader.load("portal.end_arrived") → speak("엔드에 왔어!")
- **행동 루프**: scan(차원 확인) → respond("엔드에 왔어!")
- **실패 시**: 없음
- **의존**: PortalController, ResponseTemplateLoader

### [x] 049. "돌아가자" → 오버월드로 복귀
- **전체 체인**: "돌아가자"/"오버월드 가자" → KoreanIntentHeuristics(PORTAL_MARKERS) → ENTER_PORTAL(dimension=overworld) → PortalController → 현재 차원 확인 → 네더면 nether_portal 탐색, 엔드면 end_gateway/end_portal 탐색 → navigate → 진입
- **행동 루프**: scan(귀환 포탈) → move(포탈) → act(진입) → scan(오버월드 도착 확인)
- **실패 시**: "돌아갈 포탈이 안 보여" (`portal.return_not_found`)
- **의존**: PortalController

### [x] 050. 차원 이동 중 로딩 대기 + 안전 확인
- **전체 체인**: PortalController.tick() → 차원 이동 완료 감지 → 새 차원에서 scan(주변 안전 확인) → 위험 있으면 경고 → 안전하면 "안전해" 보고
- **행동 루프**: act(차원 이동) → scan(새 차원 주변 확인) → decide(안전/위험) → respond("여긴 안전해" 또는 "조심해!")
- **실패 시**: 없음
- **의존**: PortalController, DangerAnalyzer

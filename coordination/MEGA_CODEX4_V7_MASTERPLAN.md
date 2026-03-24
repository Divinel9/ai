# CODEX4 메가 지시서 V7 — 실제 동작 보장 (001-050)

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

## A. 농업 실제 동작 (001-015)

### 001. "밀 심어" → 밭 찾기 → 걸어가기 → 씨앗 심기
- **전체 체인**: "밀 심어" → KoreanIntentHeuristics(plant) → PLANT_CROPS → slots: {crop_type: wheat_seeds} → 주변 farmland 블록 스캔 → navigate(farmlandPos) → placeBlock(wheat_seeds on farmland) → swingHand
- **행동 루프**: scan(주변 16블록 farmland 중 비어있는 것) → move(가장 가까운 빈 farmland) → act(placeBlock + swingHand) → scan(다음 빈 farmland) → repeat
- **실패 시**: "밭이 안 보여" (`farm.no_farmland`), "씨앗이 없어" (`farm.no_seeds`)
- **의존**: PLANT_CROPS action, RegistryLexicon BLOCK("밀"→"wheat"), ITEM("씨앗"→"wheat_seeds")

### 002. "수확해" → 익은 작물 찾기 → 걸어가기 → 수확
- **전체 체인**: "수확해" → KoreanIntentHeuristics(harvest) → HARVEST_RIPE_CROPS → 주변 age=7(밀)/age=3(당근,감자) 작물 스캔 → navigate(cropPos) → breakBlock(cropPos) → 드롭 줍기
- **행동 루프**: scan(익은 작물, BlockState age 확인) → move(가장 가까운 익은 작물) → act(breakBlock + swingHand) → scan(드롭 줍기 + 다음 익은 작물) → repeat
- **실패 시**: "수확할 게 없어" (`farm.nothing_to_harvest`)
- **의존**: HARVEST_RIPE_CROPS action, CropBlock.getAge()

### 003. "밭 갈아" → 흙 찾기 → 괭이로 경작
- **전체 체인**: "밭 갈아" → KoreanIntentHeuristics(till) → PREPARE_FARMLAND → InventoryController.findItem(hoe) 확인 → 주변 grass_block/dirt 스캔 → navigate → companion.interactBlock(pos, Direction.UP) → 흙→farmland 변환
- **행동 루프**: scan(grass_block/dirt) → move(가장 가까운 흙) → act(interactBlock with hoe + swingHand) → scan(다음 흙) → repeat
- **실패 시**: "괭이가 없어" (`farm.no_hoe`)
- **의존**: PREPARE_FARMLAND action, HoeItem interactBlock

### 004. 수확 후 자동 재파종
- **전체 체인**: HARVEST_RIPE_CROPS 실행 후 → breakBlock 완료 → InventoryController.hasItem(seeds) 확인 → 같은 위치에 placeBlock(seeds on farmland) → 자동 재파종
- **행동 루프**: act(수확) → decide(씨앗 있으면 재파종) → act(placeBlock seeds) → scan(다음 익은 작물)
- **실패 시**: 씨앗 없으면 재파종 생략
- **의존**: InventoryController

### 005. 농사 중 swingHand 애니메이션
- **전체 체인**: 농업 행동(심기/수확/경작) 시 → companion.swingHand(Hand.MAIN_HAND) → 클라이언트에서 팔 휘두르기 표시
- **행동 루프**: 매 act에서 swingHand 호출
- **실패 시**: 없음
- **의존**: CompanionEntity.swingHand()

### 006. "당근 심어" → 당근 심기
- **전체 체인**: "당근 심어" → RegistryLexicon ITEM("당근"→"carrot") → PLANT_CROPS → slots: {crop_type: carrot} → 빈 farmland 스캔 → navigate → placeBlock(carrot on farmland)
- **행동 루프**: scan(빈 farmland) → move → act(placeBlock) → scan(다음) → repeat
- **실패 시**: "당근이 없어" (`farm.no_seeds`)
- **의존**: 001과 동일

### 007. "감자 심어" → 감자 심기
- **전체 체인**: "감자 심어" → RegistryLexicon ITEM("감자"→"potato") → PLANT_CROPS → slots: {crop_type: potato} → 빈 farmland 스캔 → navigate → placeBlock
- **행동 루프**: 006과 동일
- **실패 시**: "감자가 없어" (`farm.no_seeds`)
- **의존**: 001과 동일

### 008. "사탕수수 심어" → 물가에 심기
- **전체 체인**: "사탕수수 심어" → RegistryLexicon ITEM("사탕수수"→"sugar_cane") → PLANT_CROPS → 물 인접 sand/dirt 블록 스캔 → navigate → placeBlock(sugar_cane)
- **행동 루프**: scan(물 인접 모래/흙, 물과 인접 확인) → move → act(placeBlock) → scan(다음) → repeat
- **실패 시**: "심을 곳이 없어 (물가가 필요해)" (`farm.no_water_adjacent`)
- **의존**: PLANT_CROPS action, 물 인접 판정

### 009. "호박 심어" → 호박씨 심기
- **전체 체인**: "호박 심어" → RegistryLexicon ITEM("호박"→"pumpkin_seeds") → PLANT_CROPS → 빈 farmland + 옆 빈 공간 확인 → navigate → placeBlock
- **행동 루프**: scan(빈 farmland + 옆 공간) → move → act(placeBlock) → scan(다음) → repeat
- **실패 시**: "호박씨가 없어" (`farm.no_seeds`)
- **의존**: 001과 동일

### 010. 물뿌리기 — 밭 근처 물 확인
- **전체 체인**: 밭 경작 시 → 주변 4블록 내 물 블록 확인 → 없으면 → ResponseTemplateLoader.load("farm.no_water_nearby") → speak("물이 없어, 작물이 안 자랄 수 있어")
- **행동 루프**: scan(물 블록 4블록 내) → decide(없으면 경고) → respond
- **실패 시**: 없음 (경고만)
- **의존**: ResponseTemplateLoader

### 011. 농사 보고 — "심었어"
- **전체 체인**: PLANT_CROPS 완료 → ResponseTemplateLoader.load("farm.planted", crop=cropName, count=N) → speak
- **행동 루프**: act(심기) → respond("심었어")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `farm.planted`

### 012. 농사 보고 — "수확했어"
- **전체 체인**: HARVEST_RIPE_CROPS 완료 → ResponseTemplateLoader.load("farm.harvested", crop=cropName, count=N) → speak
- **행동 루프**: act(수확) → respond("수확했어")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `farm.harvested`

### 013. 농사 보고 — "밭 갈았어"
- **전체 체인**: PREPARE_FARMLAND 완료 → ResponseTemplateLoader.load("farm.tilled", count=N) → speak
- **행동 루프**: act(경작) → respond("밭 갈았어")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `farm.tilled`

### 014. 농사 진행 보고 — "5개 심었어"
- **전체 체인**: 농업 Controller → plantedCount 추적 → 매 5개마다 → ResponseTemplateLoader.load("farm.progress", count=N) → speak
- **행동 루프**: act → count++ → 5개마다 respond
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader

### 015. "농사 중단" → 즉시 멈춤
- **전체 체인**: "농사 중단"/"그만 심어" → KoreanIntentHeuristics(cancel) → 농업 Controller.stop() → idle 전환
- **행동 루프**: 즉시 중단 → idle
- **실패 시**: 없음
- **의존**: 농업 Controller.stop()

---

## B. 거래 실제 동작 (016-025)

### 016. "거래해" → 주민 찾기 → 걸어가기 → interact
- **전체 체인**: "거래해" → KoreanIntentHeuristics(trade) → OPEN_VILLAGER_TRADE → 주변 VillagerEntity 스캔(16블록) → navigate(villagerPos) → companion.interact(villager, Hand.MAIN_HAND) → 거래 UI 열기
- **행동 루프**: scan(VillagerEntity) → move(주민 위치, 2블록 이내) → act(interact) → 거래 수행
- **실패 시**: "주민이 안 보여" (`trade.no_villager`)
- **의존**: OPEN_VILLAGER_TRADE action, VillagerEntity.interact()

### 017. TradeOffer.use() 실제 호출
- **전체 체인**: 거래 UI 열림 → VillagerEntity.getOffers() → 원하는 거래 선택 → TradeOffer.use() → 아이템 교환 → companion 인벤토리 업데이트
- **행동 루프**: act(TradeOffer.use() → 인벤토리 변경)
- **실패 시**: 재료 부족 "거래할 재료가 없어" (`trade.no_materials`)
- **의존**: VillagerEntity, TradeOffer

### 018. 거래 후 결과 보고
- **전체 체인**: TradeOffer.use() 완료 → ResponseTemplateLoader.load("trade.complete", item=tradedItem) → speak("거래했어!")
- **행동 루프**: act(거래) → respond("거래했어")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `trade.complete`

### 019. 주민 없으면 "주민이 안 보여"
- **전체 체인**: OPEN_VILLAGER_TRADE → scan → VillagerEntity 없음 → ResponseTemplateLoader.load("trade.no_villager") → speak
- **행동 루프**: scan(VillagerEntity 없음) → respond("주민이 안 보여")
- **실패 시**: 없음 (이것이 실패 보고)
- **의존**: ResponseTemplateLoader

### 020. 농부 주민 거래
- **전체 체인**: "농부랑 거래해" → slots: {villager_profession: farmer} → 주변 VillagerEntity 중 profession==FARMER 필터 → navigate → interact → 농산물 거래
- **행동 루프**: scan(farmer VillagerEntity) → move → act(interact + trade)
- **실패 시**: "농부가 안 보여" (`trade.no_farmer`)
- **의존**: VillagerEntity.getVillagerData().getProfession()

### 021. 사서 주민 거래
- **전체 체인**: "사서랑 거래해" → slots: {villager_profession: librarian} → LIBRARIAN 필터 → navigate → interact → 인챈트 북 등 거래
- **행동 루프**: scan(librarian) → move → act(interact + trade)
- **실패 시**: "사서가 안 보여" (`trade.no_librarian`)
- **의존**: 020과 동일

### 022. 무기상 주민 거래
- **전체 체인**: "무기상이랑 거래해" → slots: {villager_profession: weaponsmith} → WEAPONSMITH 필터 → navigate → interact → 무기 거래
- **행동 루프**: scan(weaponsmith) → move → act(interact + trade)
- **실패 시**: "무기상이 안 보여" (`trade.no_weaponsmith`)
- **의존**: 020과 동일

### 023. 거래 가능 확인 — 재료 체크
- **전체 체인**: 거래 전 → VillagerEntity.getOffers() → 각 offer의 firstBuyItem/secondBuyItem → companion 인벤토리에 있는지 확인 → 가능한 거래 목록 반환
- **행동 루프**: act(인벤토리 대조) → decide(가능한 거래 선택)
- **실패 시**: 가능한 거래 없으면 "거래할 재료가 없어"
- **의존**: InventoryController

### 024. 거래 최적화 — 가장 유리한 거래 선택
- **전체 체인**: getOffers() → 각 offer 평가 (에메랄드 비용 대비 가치) → 가장 유리한 것 선택 → use()
- **행동 루프**: decide(최적 거래 선택) → act(use)
- **실패 시**: 기본은 첫 번째 가능한 거래
- **의존**: TradeOffer 평가 로직

### 025. 거래 보고 — 거래 내역
- **전체 체인**: 거래 완료 → ResponseTemplateLoader.load("trade.summary", given=materials, received=items) → speak("에메랄드 3개 주고 빵 6개 받았어")
- **행동 루프**: act(거래) → respond(내역)
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `trade.summary`

---

## C. 유틸리티 실제 동작 (026-040)

### 026. "상자 정리해" → 상자 찾기 → 정리
- **전체 체인**: "상자 정리해" → KoreanIntentHeuristics(sort) → SORT_INVENTORY(target=container) → 주변 chest 스캔 → navigate(chestPos) → interact(chest) → 같은 종류 합치기 + 빈 슬롯 정리
- **행동 루프**: scan(chest) → move(chest 위치) → act(interact + 정리) → respond("정리했어")
- **실패 시**: "상자가 안 보여" (`storage.container_not_found`)
- **의존**: SORT_INVENTORY action, InventoryController

### 027. "자러 가" → 침대 찾기 → 걸어가기 → 눕기
- **전체 체인**: "자러 가" → KoreanIntentHeuristics(sleep) → TOGGLE_BLOCK(target=bed) → RegistryLexicon INTERACTABLE("침대"→"bed") → 주변 bed 블록 스캔 → navigate(bedPos) → companion.interact(bedBlock) → 취침
- **행동 루프**: scan(bed 블록, 16블록) → move(침대 위치) → act(interact → trySleep)
- **실패 시**: "침대가 없어" (`utility.no_bed`), 밤이 아닌 경우 "아직 밤이 아냐" (`utility.not_night`)
- **의존**: TOGGLE_BLOCK action, BedBlock, world.isNight()

### 028. "화로에 넣어" → 화로 찾기 → 아이템 넣기
- **전체 체인**: "화로에 넣어" → KoreanIntentHeuristics(smelt) → SMELT_ITEMS → RegistryLexicon INTERACTABLE("화로"→"furnace") → 주변 furnace 스캔 → navigate(furnacePos) → interact(furnace) → 아이템 투입
- **행동 루프**: scan(furnace) → move(화로 위치) → act(interact + 아이템 넣기)
- **실패 시**: "화로가 없어" (`utility.no_furnace`), "넣을 게 없어" (`utility.nothing_to_smelt`)
- **의존**: SMELT_ITEMS action, FurnaceBlockEntity

### 029. "먹어" → 인벤에서 음식 찾기 → 먹기
- **전체 체인**: "먹어" → KoreanIntentHeuristics(eat) → InventoryController.findFood() → companion.setCurrentHand(Hand.MAIN_HAND) → companion.eatFood() → 배고픔 회복
- **행동 루프**: decide(음식 찾기) → act(equipFood → startUsingItem → 섭취 완료)
- **실패 시**: "먹을 게 없어" (`utility.no_food`)
- **의존**: InventoryController, FoodComponent

### 030. "횃불 놔" → 어두운 곳에 횃불 설치
- **전체 체인**: "횃불 놔" → KoreanIntentHeuristics(light_area) → TOGGLE_BLOCK → InventoryController.hasItem(torch) → 주변 밝기 7 이하 위치 스캔 → navigate → placeBlock(torch)
- **행동 루프**: scan(밝기 낮은 위치) → move → act(placeBlock torch + swingHand) → scan(다음 어두운 곳)
- **실패 시**: "횃불이 없어" (`utility.no_torch`)
- **의존**: TOGGLE_BLOCK action, world.getLightLevel()

### 031. "문 열어" → 문 찾기 → 상호작용
- **전체 체인**: "문 열어" → KoreanIntentHeuristics(toggle) → TOGGLE_BLOCK(target=door) → 주변 door 블록 스캔 → navigate(doorPos) → interact(door) → 문 열림/닫힘 토글
- **행동 루프**: scan(door) → move(문 위치) → act(interact)
- **실패 시**: "문이 없어" (`utility.no_door`)
- **의존**: TOGGLE_BLOCK action, DoorBlock

### 032. "종 쳐" → 종 찾기 → 울리기
- **전체 체인**: "종 쳐" → KoreanIntentHeuristics(ring_bell) → RING_BELL → 주변 bell 블록 스캔 → navigate(bellPos) → interact(bell) → 종소리
- **행동 루프**: scan(bell) → move(종 위치) → act(interact)
- **실패 시**: "종이 없어" (`utility.no_bell`)
- **의존**: RING_BELL action, BellBlock

### 033. "음악 틀어" → 주크박스 찾기 → 레코드 넣기
- **전체 체인**: "음악 틀어" → KoreanIntentHeuristics(jukebox) → PLAY_JUKEBOX → 주변 jukebox 스캔 → navigate → InventoryController.findItem(music_disc) → interact(jukebox with disc)
- **행동 루프**: scan(jukebox) → move(주크박스 위치) → act(interact with disc)
- **실패 시**: "주크박스가 없어" (`utility.no_jukebox`), "레코드가 없어" (`utility.no_disc`)
- **의존**: PLAY_JUKEBOX action, JukeboxBlock

### 034. "앉아" → 앉기 동작
- **전체 체인**: "앉아" → KoreanIntentHeuristics(sit) → SIT → companion.setSitting(true) → 앉기 포즈
- **행동 루프**: act(setSitting(true))
- **실패 시**: 없음
- **의존**: SIT action, CompanionEntity

### 035. "일어나" → 일어나기 동작
- **전체 체인**: "일어나" → KoreanIntentHeuristics(stand) → STAND → companion.setSitting(false) → 서기 포즈
- **행동 루프**: act(setSitting(false))
- **실패 시**: 없음
- **의존**: STAND action, CompanionEntity

### 036. 유틸리티 행동에 걸어가기 포함 확인
- **전체 체인**: 모든 유틸리티 행동(침대/화로/상자/문/종/주크박스) → 반드시 scan → move(대상 위치까지) → act(interact) 순서 → 텔레포트 금지
- **행동 루프**: scan → move → act (모든 유틸리티에 적용)
- **실패 시**: 접근 불가 시 "못 가겠어"
- **의존**: Navigation

### 037. 유틸리티 보고 — "잤어"
- **전체 체인**: 취침 완료 → ResponseTemplateLoader.load("utility.slept") → speak
- **행동 루프**: act(취침) → respond("잘 잤어")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `utility.slept`

### 038. 유틸리티 보고 — "화로에 넣었어"
- **전체 체인**: 화로 투입 완료 → ResponseTemplateLoader.load("utility.smelting") → speak
- **행동 루프**: act(투입) → respond("넣었어")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `utility.smelting`

### 039. 유틸리티 보고 — "먹었어"
- **전체 체인**: 음식 섭취 완료 → ResponseTemplateLoader.load("utility.ate") → speak
- **행동 루프**: act(먹기) → respond("먹었어")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `utility.ate`

### 040. 유틸리티 보고 — "횃불 놨어"
- **전체 체인**: 횃불 설치 완료 → ResponseTemplateLoader.load("utility.torch_placed") → speak
- **행동 루프**: act(설치) → respond("횃불 놨어")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `utility.torch_placed`

---

## D. 동물 관리 실제 동작 (041-050)

### 041. "양 깎아" → 양 찾기 → 걸어가기 → shear
- **전체 체인**: "양 깎아" → KoreanIntentHeuristics(shear) → SHEAR_SHEEP → RegistryLexicon ENTITY("양"→"sheep") → InventoryController.hasItem(shears) 확인 → 주변 SheepEntity(hasWool) 스캔 → navigate(sheepPos) → companion.interact(sheep, Hand.MAIN_HAND with shears) → 양모 드롭 → 줍기
- **행동 루프**: scan(SheepEntity with wool) → move(양 위치, 2블록 이내) → act(interact with shears + swingHand) → scan(양모 ItemEntity 줍기 + 다음 양) → repeat
- **실패 시**: "가위가 없어" (`animal.no_shears`), "양이 안 보여" (`animal.no_sheep`)
- **의존**: SHEAR_SHEEP action, SheepEntity, ShearsItem

### 042. "소 젖 짜" → 소 찾기 → 양동이로 착유
- **전체 체인**: "소 젖 짜" → KoreanIntentHeuristics(milk) → MILK_COW → RegistryLexicon ENTITY("소"→"cow") → InventoryController.hasItem(bucket) 확인 → 주변 CowEntity 스캔 → navigate(cowPos) → companion.interact(cow, Hand.MAIN_HAND with bucket) → 우유 양동이 획득
- **행동 루프**: scan(CowEntity) → move(소 위치, 2블록 이내) → act(interact with bucket) → respond("젖 짰어")
- **실패 시**: "양동이가 없어" (`animal.no_bucket`), "소가 안 보여" (`animal.no_cow`)
- **의존**: MILK_COW action, CowEntity, BucketItem

### 043. "동물 먹여" → 동물 찾기 → 먹이 주기
- **전체 체인**: "동물 먹여" → KoreanIntentHeuristics(feed) → FEED_ANIMALS → 주변 AnimalEntity 스캔 → 동물 종류에 맞는 먹이 확인 (양=밀, 소=밀, 돼지=당근, 닭=씨앗) → navigate(animalPos) → companion.interact(animal, Hand.MAIN_HAND with food)
- **행동 루프**: scan(AnimalEntity) → decide(먹이 매칭) → move(동물 위치) → act(interact with food + swingHand) → scan(다음 동물) → repeat
- **실패 시**: "먹이가 없어" (`animal.no_food`), "동물이 안 보여" (`animal.no_animal`)
- **의존**: FEED_ANIMALS action, AnimalEntity.isBreedingItem()

### 044. "교배해" → 동물 2마리 찾기 → 각각 먹이
- **전체 체인**: "교배해" → KoreanIntentHeuristics(breed) → BREED_ANIMALS → 같은 종 AnimalEntity 2마리 이상 스캔 → 먹이 확인 → navigate(animal1) → interact(food) → navigate(animal2) → interact(food) → 교배 시작
- **행동 루프**: scan(같은 종 2마리) → move(animal1) → act(feed) → move(animal2) → act(feed) → scan(새끼 생성 확인)
- **실패 시**: "동물이 2마리 이상 필요해" (`animal.need_pair`), "먹이가 없어" (`animal.no_food`)
- **의존**: BREED_ANIMALS action, AnimalEntity.canEat()

### 045. 동물 보고 — "양 깎았어"
- **전체 체인**: SHEAR_SHEEP 완료 → ResponseTemplateLoader.load("animal.sheared") → speak
- **행동 루프**: act(깎기) → respond("양 깎았어")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `animal.sheared`

### 046. 동물 보고 — "젖 짰어"
- **전체 체인**: MILK_COW 완료 → ResponseTemplateLoader.load("animal.milked") → speak
- **행동 루프**: act(착유) → respond("젖 짰어")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `animal.milked`

### 047. 동물 보고 — "먹였어"
- **전체 체인**: FEED_ANIMALS 완료 → ResponseTemplateLoader.load("animal.fed") → speak
- **행동 루프**: act(먹이기) → respond("먹였어")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `animal.fed`

### 048. 동물 보고 — "교배했어"
- **전체 체인**: BREED_ANIMALS 완료 → ResponseTemplateLoader.load("animal.bred") → speak
- **행동 루프**: act(교배) → respond("교배했어")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `animal.bred`

### 049. 동물 관리 중 동물 도주 → 추적
- **전체 체인**: 동물 interact 시도 중 동물이 도망 → 동물 위치 재추적 → navigate(newAnimalPos) → 재시도 (최대 3회)
- **행동 루프**: act(interact 실패) → scan(동물 새 위치) → move(추적) → act(재시도)
- **실패 시**: 3회 실패 시 "잡을 수가 없어" (`animal.chase_failed`)
- **의존**: Navigation, AnimalEntity 위치 추적

### 050. 동물 관리 중 위험 감지 → 중단
- **전체 체인**: 동물 관리 중 → DangerAnalyzer → 적대몹 감지 → ResponseTemplateLoader.load("animal.interrupted_danger") → speak → 동물 관리 중단 → 회피/전투 전환
- **행동 루프**: scan(적대몹) → respond("적이 왔어!") → decide(전투/회피)
- **실패 시**: 없음
- **의존**: DangerAnalyzer, ResponseTemplateLoader

---

## Completion
- [x] A. 농업 실제 동작 (001-015)
- [x] B. 거래 실제 동작 (016-025)
- [x] C. 유틸리티 실제 동작 (026-040)
- [x] D. 동물 관리 실제 동작 (041-050)

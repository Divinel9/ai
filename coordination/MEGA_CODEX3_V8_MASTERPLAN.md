# CODEX3 메가 지시서 V8 — 잔여 갭 완전 충족 (001-050)

> CODEX3 소유권: observation/*, task/*, dialogue/ContextResolver, build/validation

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

## A. 낚시 실제 동작 (001-010)

### [x] 001. "낚시해" → 물 찾기 → 걸어가기 → 낚싯대 장착 → 던지기
- **전체 체인**: "낚시해" → KoreanIntentHeuristics(FISH_MARKERS ["낚시","물고기 잡"]) → FISH → FishController.startFish() → InventoryController.findItem(fishing_rod) → equipItem → scan(water 16블록) → navigate(water 가장자리, 물에서 2블록) → companion.startUsingItem(Hand.MAIN_HAND) → FishingBobberEntity 생성(캐스팅)
- **행동 루프**: scan(물 탐색) → move(물가) → act(낚싯대 장착 → startUsingItem → 캐스팅) → scan(찌 상태 대기)
- **실패 시**: "낚싯대가 없어" (`fish.no_rod`), "물이 안 보여" (`fish.no_water`)
- **의존**: FishController(스텁 생성), InventoryController

### [x] 002. 낚시 대기 → 입질 감지 → 당기기
- **전체 체인**: FishController.tick() → companion.fishHook 존재 확인 → fishHook.isCaughtFish() == true (물 튀김 파티클 + 찌 잠김 감지) → companion.stopUsingItem() → 물고기 아이템 생성 → FishingBobberEntity 제거
- **행동 루프**: scan(매 틱 fishHook.isCaughtFish() 체크) → decide(입질 감지) → act(stopUsingItem → 당기기)
- **실패 시**: 타임아웃(60초 입질 없음) → 재캐스팅
- **의존**: FishController, FishingBobberEntity.isCaughtFish()

### [x] 003. 낚시 결과 줍기 + 보고
- **전체 체인**: 002 이후 → 물고기 ItemEntity 생성 → scan(주변 ItemEntity) → navigate(itemPos) → pickup → ResponseTemplateLoader.load("fish.caught", item=fishName) → speak("물고기 잡았어!")
- **행동 루프**: scan(ItemEntity) → move(아이템 위치) → act(줍기) → respond("물고기 잡았어!")
- **실패 시**: 없음
- **의존**: FishController, GatherController(아이템 줍기)

### [x] 004. 낚싯대 없으면 → 보고
- **전체 체인**: FishController.startFish() → InventoryController.findItem(fishing_rod) → 없음 → ResponseTemplateLoader.load("fish.no_rod") → speak("낚싯대가 없어")
- **행동 루프**: decide(낚싯대 없음) → respond("낚싯대가 없어")
- **실패 시**: 없음 (이것 자체가 보고)
- **의존**: FishController, InventoryController

### [x] 005. 물 없으면 → 보고
- **전체 체인**: FishController.startFish() → scan(water 32블록) → 없음 → ResponseTemplateLoader.load("fish.no_water") → speak("물이 안 보여")
- **행동 루프**: scan(물 없음) → respond("물이 안 보여")
- **실패 시**: 없음
- **의존**: FishController

### [x] 006. 반복 낚시 — 명령까지 계속
- **전체 체인**: FishController.tick() → 물고기 줍기 완료 → 자동 재캐스팅 → companion.startUsingItem(Hand.MAIN_HAND) → 다시 대기 → 입질 → 당기기 → 줍기 → repeat (취소 명령까지)
- **행동 루프**: act(당기기 → 줍기) → act(재캐스팅) → scan(입질 대기) → repeat
- **실패 시**: 없음 (무한 반복)
- **의존**: FishController

### [x] 007. 낚시 진행 보고 — "3마리 잡았어"
- **전체 체인**: FishController → caughtCount 추적 → 매 3마리마다 → ResponseTemplateLoader.load("fish.progress", count=N) → speak("3마리 잡았어!")
- **행동 루프**: act(낚시) → count++ → 3마리마다 respond
- **실패 시**: 없음
- **의존**: FishController, ResponseTemplateLoader

### [x] 008. "낚시 중단" → 즉시 멈춤
- **전체 체인**: "낚시 중단"/"그만 낚시해" → KoreanIntentHeuristics(cancel) → FishController.stop() → fishHook 제거 → idle 전환
- **행동 루프**: act(중단 → fishHook 제거) → idle
- **실패 시**: 없음
- **의존**: FishController.stop()

### [x] 009. 낚시 중 위험 감지 → 중단 + 경고
- **전체 체인**: FishController.tick() → DangerAnalyzer.check() → 적대몹 감지 → FishController.pause() → ResponseTemplateLoader.load("fish.danger") → speak("적이 왔어!") → CombatController 전환
- **행동 루프**: scan(적대몹) → decide(낚시 중단 + 전투) → act(전투) → scan(안전 확인) → act(낚시 재개)
- **실패 시**: 없음
- **의존**: FishController, DangerAnalyzer, CombatController

### [x] 010. 낚시 중 낚싯대 내구도 확인
- **전체 체인**: FishController.tick() → companion.getMainHandStack().getDamage() 체크 → 내구도 10% 이하 → ResponseTemplateLoader.load("fish.rod_low") → speak("낚싯대가 곧 부서져") → 여분 확인 → 있으면 교체
- **행동 루프**: scan(내구도 체크) → decide(10% 이하 → 경고) → act(교체 가능하면 교체)
- **실패 시**: 여분 없으면 경고만
- **의존**: FishController, InventoryController

---

## B. 길들이기 실제 동작 (011-025)

### [x] 011. "늑대 길들여" → 늑대 찾기 → 걸어가기 → 뼈 주기
- **전체 체인**: "늑대 길들여" → KoreanIntentHeuristics(RegistryLexicon ENTITY "늑대"→"wolf" + TAME_MARKERS) → TAME_ENTITY(entity=wolf) → TameController.startTame() → scan(wolf 32블록) → navigate(wolfPos) → InventoryController.findItem(bone) → equipItem(bone) → companion.interact(wolf) → 길들이기 시도
- **행동 루프**: scan(늑대 탐색) → move(늑대 위치) → act(뼈 장비 → interact) → scan(길들이기 성공 여부 - 하트 파티클)
- **실패 시**: "늑대가 안 보여" (`tame.entity_not_found`), "뼈가 없어" (`tame.no_tame_item`)
- **의존**: TameController(스텁 생성), InventoryController

### [x] 012. 늑대 길들이기 반복 시도
- **전체 체인**: TameController.tick() → wolf.isTamed() == false → 뼈 1개 소비 → companion.interact(wolf) → 실패(연기 파티클) → 다시 시도 → repeat (성공 또는 뼈 소진까지)
- **행동 루프**: act(interact → 뼈 주기) → scan(isTamed 확인) → 실패면 repeat → 성공 시 완료
- **실패 시**: "뼈를 다 썼는데 안 됐어" (`tame.failed_no_items`)
- **의존**: TameController, WolfEntity.isTamed()

### [x] 013. 길들이기 성공 → "길들였어!" 보고
- **전체 체인**: TameController.tick() → wolf.isTamed() == true → ResponseTemplateLoader.load("tame.success", entity=entityName) → speak("늑대를 길들였어!") → EmotionController.trigger(HAPPY, 0.8)
- **행동 루프**: scan(isTamed == true) → respond("길들였어!")
- **실패 시**: 없음
- **의존**: TameController, ResponseTemplateLoader

### [x] 014. "고양이 길들여" → 고양이 찾기 → 생선 주기
- **전체 체인**: "고양이 길들여" → RegistryLexicon ENTITY("고양이"→"cat") → TAME_ENTITY(entity=cat) → TameController → scan(cat 32블록) → navigate → InventoryController.findItem(raw_cod/raw_salmon) → equipItem → 천천히 접근(sneaking) → companion.interact(cat)
- **행동 루프**: scan(고양이) → move(천천히 접근, setSneaking(true)) → act(생선 주기 → interact) → scan(길들이기 확인)
- **실패 시**: "고양이가 안 보여" (`tame.entity_not_found`), "생선이 없어" (`tame.no_tame_item`)
- **의존**: TameController, CatEntity

### [x] 015. "말 길들여" → 말 찾기 → 올라타기 → 떨어짐 → 반복
- **전체 체인**: "말 길들여" → RegistryLexicon ENTITY("말"→"horse") → TAME_ENTITY(entity=horse) → TameController → scan(horse 32블록) → navigate → companion.interact(horse) → companion.startRiding(horse) → 말이 들썩임 → companion.stopRiding()(떨어짐) → 재시도 → 반복(하트 파티클 나올 때까지)
- **행동 루프**: scan(말) → move(말 위치) → act(startRiding) → scan(길들이기 확인) → 실패 시 act(재시도) → repeat
- **실패 시**: "말이 안 보여" (`tame.entity_not_found`)
- **의존**: TameController, HorseEntity

### [x] 016. "앵무새 길들여" → 씨앗 주기
- **전체 체인**: "앵무새 길들여" → RegistryLexicon ENTITY("앵무새"→"parrot") → TAME_ENTITY(entity=parrot) → TameController → scan(parrot 32블록) → navigate → InventoryController.findItem(wheat_seeds/melon_seeds/pumpkin_seeds/beetroot_seeds) → equipItem → companion.interact(parrot)
- **행동 루프**: scan(앵무새) → move → act(씨앗 주기 → interact) → scan(길들이기 확인)
- **실패 시**: "앵무새가 안 보여" (`tame.entity_not_found`), "씨앗이 없어" (`tame.no_tame_item`)
- **의존**: TameController, ParrotEntity

### [x] 017. "라마 길들여" → 올라타기 반복
- **전체 체인**: "라마 길들여" → RegistryLexicon ENTITY("라마"→"llama") → TAME_ENTITY(entity=llama) → TameController → 015(말)과 동일 로직 → startRiding → 떨어짐 → 반복
- **행동 루프**: 015와 동일
- **실패 시**: "라마가 안 보여" (`tame.entity_not_found`)
- **의존**: TameController, LlamaEntity

### [x] 018. 길들이기 실패 → "아직 안 됐어, 다시 해볼게" 보고
- **전체 체인**: TameController.tick() → 시도 실패(연기 파티클) → ResponseTemplateLoader.load("tame.retry") → speak("아직 안 됐어, 다시 해볼게")
- **행동 루프**: act(시도) → scan(실패) → respond("다시 해볼게") → repeat
- **실패 시**: 없음
- **의존**: TameController, ResponseTemplateLoader

### [x] 019. 길들인 동물에게 이름표 사용 — "이름 지어줘"
- **전체 체인**: "이름 지어줘" → KoreanIntentHeuristics(NAME_MARKERS) → NAME_ENTITY → InventoryController.findItem(name_tag) → 모루에서 이름 설정 → 길들인 동물에게 companion.interact(entity, nameTag) → 이름 표시
- **행동 루프**: decide(이름표 확인) → act(모루에서 이름 설정 → interact) → respond("이름 지어줬어!")
- **실패 시**: "이름표가 없어" (`name.no_name_tag`)
- **의존**: InventoryController, AnvilScreen

### [x] 020. 길들인 늑대 "앉아" / "서" 명령
- **전체 체인**: "앉아" → TameController → scan(길들인 wolf) → companion.interact(wolf) → wolf.setSitting(true) → 늑대 앉음. "서" → interact → setSitting(false)
- **행동 루프**: scan(길들인 늑대) → act(interact → 앉기/서기 토글)
- **실패 시**: "길들인 늑대가 없어" (`tame.no_tamed_entity`)
- **의존**: TameController, TameableEntity.setSitting()

---

## C. 상황 자동 대응 (026-040)

### [x] 021. 길들인 동물 체력 낮으면 → 먹이 주기
- **전체 체인**: TameController.tick() → 길들인 동물 체력 < 50% → InventoryController.findItem(적합 먹이) → equipItem → navigate(동물) → companion.interact(동물) → 체력 회복
- **행동 루프**: scan(길들인 동물 체력) → decide(50% 이하 → 먹이 주기) → move(동물) → act(interact)
- **실패 시**: "먹이가 없어" (`tame.no_food`)
- **의존**: TameController, InventoryController

### [x] 022. 길들인 동물 사망 → "OO이 죽었어..." 슬픔 보고
- **전체 체인**: TameController.tick() → 길들인 동물 death 이벤트 → ResponseTemplateLoader.load("tame.pet_died", name=petName) → speak("OO이 죽었어...") → EmotionController.trigger(SAD, 0.9)
- **행동 루프**: scan(길들인 동물 상태) → decide(사망 감지) → respond("OO이 죽었어...")
- **실패 시**: 없음
- **의존**: TameController, EmotionController

### [x] 023. 길들인 늑대 전투 지원 — "공격해" 명령 시 같이 공격
- **전체 체인**: CombatController 전투 시작 → 길들인 wolf 감지 → wolf.setTarget(combatTarget) → 늑대가 같이 공격
- **행동 루프**: scan(전투 중 + 길들인 늑대 근처) → act(늑대에게 타겟 설정)
- **실패 시**: 늑대 없으면 무시
- **의존**: TameController, CombatController

### [x] 024. 길들인 동물 텔레포트 — 멀어지면 자동 소환
- **전체 체인**: TameController.tick() → 길들인 동물과 거리 > 12블록 → 동물.teleport(companion.getPos()) → 자동 순간이동
- **행동 루프**: scan(거리 체크) → act(텔레포트)
- **실패 시**: 없음
- **의존**: TameController, TameableEntity

### [x] 025. "OO 데려와" → 길들인 동물 소환
- **전체 체인**: "늑대 데려와" → KoreanIntentHeuristics(SUMMON_PET_MARKERS) → SUMMON_PET → scan(길들인 wolf) → wolf.teleport(companion.getPos()) → respond("데려왔어!")
- **행동 루프**: scan(길들인 동물) → act(텔레포트) → respond("데려왔어!")
- **실패 시**: "길들인 OO이 없어" (`tame.no_tamed_entity`)
- **의존**: TameController

### [x] 026. 비 오면 → 지붕 아래 이동 (명령 없을 때)
- **전체 체인**: WeatherObserver.tick() → world.isRaining() + companion.isIdle() → scan(주변 roof 블록 = 위에 solid 블록 있는 위치) → navigate(roofPos) → ResponseTemplateLoader.load("weather.rain_shelter") → speak("비 온다, 지붕 밑으로 갈게")
- **행동 루프**: scan(비 감지 + idle) → move(지붕 아래) → respond("비 온다")
- **실패 시**: 지붕 없으면 그냥 서 있기
- **의존**: WeatherObserver(스텁 생성), CompanionBrain.isIdle()

### [x] 027. 천둥 → "번개 조심!" + 건물 안으로
- **전체 체인**: WeatherObserver.tick() → world.isThundering() → ResponseTemplateLoader.load("weather.thunder_warning") → speak("번개 조심!") → scan(enclosed space = 4면+천장 있는 공간) → navigate(enclosedPos)
- **행동 루프**: scan(천둥 감지) → respond("번개 조심!") → move(건물 안)
- **실패 시**: 건물 없으면 가능한 지붕 아래로
- **의존**: WeatherObserver

### [x] 028. 밤 되면 → 자동으로 근처 안전한 곳으로 (명령 없을 때)
- **전체 체인**: TimeObserver.tick() → world.getTimeOfDay() >= 13000(밤) + companion.isIdle() → scan(주변 lit area = light level > 7) → navigate(safeLitPos) → ResponseTemplateLoader.load("time.night_shelter") → speak("밤이야, 안전한 곳으로 갈게")
- **행동 루프**: scan(밤 + idle) → move(밝은 곳) → respond("밤이야")
- **실패 시**: 안전한 곳 없으면 횃불 설치 가능하면 설치
- **의존**: TimeObserver(스텁 생성), CompanionBrain.isIdle()

### [x] 029. 아침 되면 → "아침이야!" + 활동 시작
- **전체 체인**: TimeObserver.tick() → world.getTimeOfDay() >= 0 && < 1000(아침) + 이전 틱이 밤이었음 → ResponseTemplateLoader.load("time.morning") → speak("아침이야!")
- **행동 루프**: scan(아침 감지) → respond("아침이야!")
- **실패 시**: 없음
- **의존**: TimeObserver

### [x] 030. 주변 크리퍼 → 자동 경고 + 거리 유지
- **전체 체인**: DangerAnalyzer.tick() → scan(CreeperEntity 8블록 이내) → ResponseTemplateLoader.load("hazard.creeper_nearby") → speak("크리퍼다!") → navigate(크리퍼 반대 방향 7블록) → 거리 유지
- **행동 루프**: scan(크리퍼 감지) → respond("크리퍼다!") → move(반대 방향) → scan(거리 확인)
- **실패 시**: 없음
- **의존**: DangerAnalyzer

### [x] 031. 용암 근처 → 자동 우회
- **전체 체인**: DangerAnalyzer.tick() → scan(인접 2블록 내 lava) → navigate(용암 반대 방향) → ResponseTemplateLoader.load("hazard.lava_nearby") → speak("용암이 있어, 돌아갈게")
- **행동 루프**: scan(용암 감지) → move(우회) → respond("용암이 있어")
- **실패 시**: 없음
- **의존**: DangerAnalyzer

### [x] 032. 높은 곳 → 절벽 감지 + 경고
- **전체 체인**: DangerAnalyzer.tick() → 이동 방향 앞 블록이 공기 + 아래 4블록 이상 낙차 → navigate(뒤로 1블록) → ResponseTemplateLoader.load("hazard.cliff") → speak("절벽이야!")
- **행동 루프**: scan(이동 방향 앞 낙차 확인) → decide(4블록+ 낙차 → 경고) → move(뒤로) → respond("절벽이야!")
- **실패 시**: 없음
- **의존**: DangerAnalyzer

### [x] 033. 물 깊은 곳 → 자동 수면 위 수영
- **전체 체인**: DangerAnalyzer.tick() → companion.isTouchingWater() + companion.getAir() < 150 → companion.setJumping(true) → 수면 이동 → scan(육지) → navigate(landPos)
- **행동 루프**: scan(수중 + 산소 부족) → act(setJumping → 수면) → move(육지) → scan(안전)
- **실패 시**: 계속 수영
- **의존**: CompanionEntity.isTouchingWater(), setJumping()

### [x] 034. 어두운 곳 → 횃불 자동 설치 (있으면)
- **전체 체인**: LightObserver.tick() → world.getLightLevel(LightType.BLOCK, companion.getBlockPos()) < 4 + companion.isIdle() → InventoryController.findItem(torch) → equipItem → companion.interactBlock(groundPos, Direction.UP) → placeBlock(torch)
- **행동 루프**: scan(빛 레벨 < 4) → decide(횃불 있으면 설치) → act(placeBlock torch) → scan(빛 확인)
- **실패 시**: 횃불 없으면 무시
- **의존**: LightObserver(스텁 생성), InventoryController

### [x] 035. 몹 스포너 발견 → 경고
- **전체 체인**: ObservationSystem.tick() → scan(주변 spawner 블록 8블록) → ResponseTemplateLoader.load("observation.spawner_found") → speak("몹 스포너가 있어!") → MemorySystem.savePOI("spawner", spawnerPos)
- **행동 루프**: scan(spawner 블록) → respond("몹 스포너가 있어!") → act(위치 저장)
- **실패 시**: 없음
- **의존**: ObservationSystem, MemorySystem

---

## D. 기억/내비게이션 (036-050)

### [x] 036. "여기를 집으로 기억해" → POI 저장
- **전체 체인**: "여기를 집으로 기억해" → KoreanIntentHeuristics(MEMORY_MARKERS ["기억해","저장해","표시해"]) → SAVE_POI(name="home") → MemorySystem.savePOI("home", companion.getPos()) → ResponseTemplateLoader.load("memory.saved_poi") → speak("여기를 집으로 기억할게!")
- **행동 루프**: act(위치 저장) → respond("기억할게!")
- **실패 시**: 없음
- **의존**: MemorySystem, SAVE_POI action

### [x] 037. "집 어디야?" → 기억된 위치 보고
- **전체 체인**: "집 어디야?" → KoreanIntentHeuristics(QUERY_POI_MARKERS ["어디야","어디였지","위치"]) → QUERY_POI(name="home") → MemorySystem.getPOI("home") → 거리/방향 계산 → ResponseTemplateLoader.load("memory.poi_location", name="집", distance=N, direction=dir) → speak("집은 저쪽으로 N블록이야")
- **행동 루프**: act(POI 조회 → 거리/방향 계산) → respond("집은 저쪽으로 N블록이야")
- **실패 시**: "집 위치를 모르겠어" (`memory.poi_not_found`)
- **의존**: MemorySystem, QUERY_POI action

### [x] 038. "광산 어디였지?" → 기억된 광산 위치
- **전체 체인**: "광산 어디였지?" → QUERY_POI(name="mine") → MemorySystem.getPOI("mine") → 거리/방향 → respond("광산은 저쪽으로 N블록이야")
- **행동 루프**: 037과 동일
- **실패 시**: "광산 위치를 모르겠어" (`memory.poi_not_found`)
- **의존**: MemorySystem

### [x] 039. 사망 위치 기억 → "아까 죽은 곳은 저쪽이야"
- **전체 체인**: "어디서 죽었어?"/"죽은 곳 어디야?" → QUERY_POI(name="death_location") → MemorySystem.getPOI("death_location") → 거리/방향 → respond("아까 죽은 곳은 저쪽으로 N블록이야")
- **행동 루프**: act(사망 위치 조회) → respond("저쪽이야")
- **실패 시**: "어디서 죽었는지 모르겠어" (`memory.poi_not_found`)
- **의존**: MemorySystem

### [x] 040. 자주 가는 길 경로 기억
- **전체 체인**: NavigationTracker.tick() → 같은 경로(A→B) 3회 이상 이동 감지 → MemorySystem.saveRoute("frequent_path", [A, B]) → 나중에 해당 경로 이동 시 최적화된 경로 사용
- **행동 루프**: scan(이동 기록) → decide(반복 경로 감지) → act(경로 저장)
- **실패 시**: 없음
- **의존**: NavigationTracker(스텁 생성), MemorySystem

### [x] 041. "여기 표시해" → 커스텀 POI 저장
- **전체 체인**: "여기 표시해"/"여기 기억해" → KoreanIntentHeuristics(MEMORY_MARKERS) → SAVE_POI(name=custom) → MemorySystem.savePOI(customName, companion.getPos()) → respond("여기를 OO으로 표시했어!")
- **행동 루프**: act(위치 저장) → respond("표시했어!")
- **실패 시**: 없음
- **의존**: MemorySystem, SAVE_POI action

### [x] 042. "OO으로 가" → 기억된 POI로 내비게이션
- **전체 체인**: "집으로 가"/"광산으로 가" → KoreanIntentHeuristics(NAVIGATE_POI_MARKERS) → NAVIGATE_TO_POI(name=target) → MemorySystem.getPOI(target) → navigate(poiPos) → 도착 → respond("도착했어!")
- **행동 루프**: decide(POI 조회) → move(POI 위치) → scan(도착 확인) → respond("도착했어!")
- **실패 시**: "OO 위치를 모르겠어" (`memory.poi_not_found`)
- **의존**: MemorySystem, NAVIGATE_TO_POI action

### [x] 043. 지도 보기 → 탐험 범위 보고
- **전체 체인**: "지도 봐" → KoreanIntentHeuristics(MAP_MARKERS) → VIEW_MAP → InventoryController.findItem(filled_map) → equipItem → MapState 읽기 → 탐험 비율 계산 → ResponseTemplateLoader.load("map.explored", percent=N) → speak("이 지도의 N%를 탐험했어")
- **행동 루프**: act(지도 확인) → respond("N% 탐험했어")
- **실패 시**: "지도가 없어" (`map.no_map`)
- **의존**: VIEW_MAP action, MapState

### [x] 044. 나침반 → 스폰 방향 보고
- **전체 체인**: "나침반 봐"/"스폰 어디야" → KoreanIntentHeuristics(COMPASS_MARKERS) → VIEW_COMPASS → InventoryController.findItem(compass) → world.getSpawnPos() → 방향/거리 계산 → respond("스폰은 저쪽으로 N블록이야")
- **행동 루프**: act(나침반 확인 → 스폰 방향 계산) → respond("저쪽이야")
- **실패 시**: "나침반이 없어" (`compass.no_compass`)
- **의존**: VIEW_COMPASS action, World.getSpawnPos()

### [x] 045. "뭐가 보여?" → 주변 관찰 보고
- **전체 체인**: "뭐가 보여?"/"주변에 뭐 있어?" → KoreanIntentHeuristics(OBSERVE_MARKERS) → OBSERVE_SURROUNDINGS → ScanPhase.execute(16블록) → 엔티티+주요 블록 목록 생성 → ResponseTemplateLoader.load("observation.surroundings") → speak("주변에 OO, OO이 있어")
- **행동 루프**: scan(16블록 전체) → act(결과 정리) → respond("주변에 OO이 있어")
- **실패 시**: "아무것도 안 보여" (`observation.nothing`)
- **의존**: ScanPhase, OBSERVE_SURROUNDINGS action

### [x] 046. "어디야?" → 현재 좌표 보고
- **전체 체인**: "어디야?"/"좌표 알려줘" → KoreanIntentHeuristics(LOCATION_MARKERS) → REPORT_LOCATION → companion.getPos() → ResponseTemplateLoader.load("observation.location", x=X, y=Y, z=Z) → speak("지금 X, Y, Z에 있어")
- **행동 루프**: act(좌표 읽기) → respond("X, Y, Z에 있어")
- **실패 시**: 없음
- **의존**: REPORT_LOCATION action

### [x] 047. "바이옴 뭐야?" → 현재 바이옴 보고
- **전체 체인**: "바이옴 뭐야?"/"여기 어떤 곳이야?" → KoreanIntentHeuristics(BIOME_MARKERS) → REPORT_BIOME → world.getBiome(companion.getBlockPos()) → 바이옴 이름 → respond("여기는 OO 바이옴이야")
- **행동 루프**: act(바이옴 조회) → respond("여기는 OO이야")
- **실패 시**: 없음
- **의존**: REPORT_BIOME action, World.getBiome()

### [x] 048. "시간 몇 시야?" → 게임 내 시간 보고
- **전체 체인**: "몇 시야?"/"시간 알려줘" → KoreanIntentHeuristics(TIME_MARKERS) → REPORT_TIME → world.getTimeOfDay() → 시간 변환(0=06:00, 6000=12:00, 12000=18:00, 18000=00:00) → respond("지금 OO시야")
- **행동 루프**: act(시간 읽기 → 변환) → respond("지금 OO시야")
- **실패 시**: 없음
- **의존**: REPORT_TIME action

### [x] 049. "날씨 어때?" → 현재 날씨 보고
- **전체 체인**: "날씨 어때?" → KoreanIntentHeuristics(WEATHER_MARKERS) → REPORT_WEATHER → world.isRaining()/isThundering() → respond("지금 비 와" / "맑아" / "천둥 치고 있어")
- **행동 루프**: act(날씨 확인) → respond
- **실패 시**: 없음
- **의존**: REPORT_WEATHER action

### [x] 050. "기억한 거 다 알려줘" → 저장된 POI 전체 목록
- **전체 체인**: "기억한 거 알려줘"/"POI 목록" → KoreanIntentHeuristics(MEMORY_LIST_MARKERS) → LIST_POI → MemorySystem.getAllPOIs() → 목록 생성 → ResponseTemplateLoader.load("memory.poi_list") → speak("집: X,Y,Z / 광산: X,Y,Z / ...")
- **행동 루프**: act(POI 전체 조회) → respond("기억하고 있는 곳: ...")
- **실패 시**: "기억한 곳이 없어" (`memory.no_pois`)
- **의존**: MemorySystem, LIST_POI action

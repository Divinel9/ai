# CODEX1 메가 지시서 V8 — 잔여 갭 완전 충족 (001-050)

> CODEX1 소유권: combat/*, dialogue/*, voice/*, relationship/*, ai/emotion/*, ai/personality/*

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

## 진행 체크리스트
- [x] A. 추가 무기/방어 (001-015)
- [x] B. 상태이상 대응 (016-030)
- [x] C. 사망/부활 대응 (031-040)
- [x] D. 대화 확장 (041-050)

---

## A. 추가 무기/방어 (001-015)

### 001. 쇠뇌(crossbow) 장전 — startUsingItem → 장전 완료 대기
- **전체 체인**: CombatController.tick() → companion.getMainHandStack().getItem() instanceof CrossbowItem → companion.startUsingItem(Hand.MAIN_HAND) → 장전 틱 대기(25틱) → CrossbowItem.isCharged() == true
- **행동 루프**: scan(적 존재 확인) → decide(쇠뇌 보유 + 미장전 → 장전 시작) → act(startUsingItem → 25틱 장전 대기) → scan(장전 완료 확인)
- **실패 시**: "화살이 없어" (`combat.no_arrows`)
- **의존**: CombatController, CrossbowItem, CompanionEntity.startUsingItem()

### 002. 쇠뇌(crossbow) 발사 — 장전 상태에서 stopUsingItem → 발사
- **전체 체인**: CombatController.tick() → CrossbowItem.isCharged() == true → aim(targetEntity) → companion.stopUsingItem() → 화살 발사 → ProjectileEntity 생성
- **행동 루프**: scan(적 위치) → decide(장전 완료 → 발사) → act(stopUsingItem → 발사) → scan(적중 확인 + 재장전 필요 여부)
- **실패 시**: 미적중 시 재장전 → 재발사
- **의존**: 001, CrossbowItem.isCharged()

### 003. 삼지창(trident) 근접 공격
- **전체 체인**: CombatController.tick() → companion.getMainHandStack().getItem() instanceof TridentItem → engageTarget() → navigate(target, 3블록) → companion.attack(target) + swingHand()
- **행동 루프**: scan(적 탐색) → move(3블록 이내 접근) → act(attack + swingHand) → scan(적 상태)
- **실패 시**: 적 없으면 idle (`combat.target_not_found`)
- **의존**: CombatController, TridentItem

### 004. 삼지창(trident) 던지기 — startUsingItem → 차징 → 발사
- **전체 체인**: CombatController.tick() → TridentItem 보유 + 적 원거리 → companion.startUsingItem(Hand.MAIN_HAND) → 차징(20틱) → aim(target) → companion.stopUsingItem() → TridentEntity 발사
- **행동 루프**: scan(적 위치, 8블록 이상) → decide(원거리 → 삼지창 던지기) → act(startUsingItem → 차징 → stopUsingItem) → scan(적중 + 삼지창 회수 필요)
- **실패 시**: 삼지창 잃어버리면 "삼지창이 없어졌어" (`combat.trident_lost`)
- **의존**: CombatController, TridentItem

### 005. 삼지창 회수 — 던진 삼지창 줍기
- **전체 체인**: 004 이후 → TridentEntity 착지 위치 추적 → navigate(tridentPos) → pickup → 인벤토리 복귀
- **행동 루프**: scan(TridentEntity 위치) → move(착지 위치) → act(접근하여 줍기) → scan(인벤 확인)
- **실패 시**: 못 찾으면 "삼지창을 못 찾겠어" (`combat.trident_not_found`)
- **의존**: 004, GatherController(아이템 줍기)

### 006. 엔더 진주 던지기 — "엔더 진주 던져"
- **전체 체인**: "엔더 진주 던져" → KoreanIntentHeuristics(RegistryLexicon ITEM "엔더 진주"→"ender_pearl") → USE_ITEM → InventoryController.findItem(ender_pearl) → equipItem → companion.startUsingItem(Hand.MAIN_HAND) → 조준(플레이어 시선 방향 또는 지정 방향) → stopUsingItem → EnderPearlEntity 생성
- **행동 루프**: decide(엔더 진주 보유 확인) → act(장비 → 던지기) → scan(텔레포트 위치 확인)
- **실패 시**: "엔더 진주가 없어" (`item.not_found`)
- **의존**: USE_ITEM action, InventoryController, EnderPearlEntity

### 007. 엔더 진주 텔레포트 — 던진 후 착지 지점으로 순간이동
- **전체 체인**: 006 이후 → EnderPearlEntity 착지 이벤트 → companion.teleport(landingPos) → 착지 피해(5HP) 적용 → 새 위치에서 scan
- **행동 루프**: act(던지기 → 텔레포트) → scan(새 위치 주변 확인)
- **실패 시**: 없음 (텔레포트는 항상 성공)
- **의존**: 006, CompanionEntity.teleport()

### 008. "방패 들어" → 오프핸드 방패 장착 + 블로킹 시작
- **전체 체인**: "방패 들어" → KoreanIntentHeuristics(RegistryLexicon ITEM "방패"→"shield") → EQUIP_SHIELD → InventoryController.findItem(shield) → equipToOffhand(shield) → companion.startUsingItem(Hand.OFF_HAND) → 블로킹 상태
- **행동 루프**: decide(방패 보유 확인) → act(오프핸드 장착 + startUsingItem) → scan(적 공격 대기)
- **실패 시**: "방패가 없어" (`combat.no_shield`)
- **의존**: InventoryController, EQUIP_SHIELD action

### 009. "방패 내려" → 블로킹 해제
- **전체 체인**: "방패 내려"/"블로킹 해제" → KoreanIntentHeuristics(stop_blocking) → companion.stopUsingItem() → 블로킹 해제
- **행동 루프**: act(stopUsingItem) → scan(전투 상태 확인)
- **실패 시**: 없음
- **의존**: CompanionEntity.stopUsingItem()

### 010. 활 차징 레벨 — "약하게 쏴" (약/중/강)
- **전체 체인**: "약하게 쏴"/"강하게 쏴" → KoreanIntentHeuristics(bow_power) → RANGED_ATTACK(power=WEAK/MEDIUM/STRONG) → CombatController → startUsingItem → 차징 시간 조절(WEAK:5틱, MEDIUM:10틱, STRONG:20틱) → stopUsingItem → 발사
- **행동 루프**: scan(적 위치) → decide(차징 레벨 결정) → act(startUsingItem → N틱 대기 → stopUsingItem) → scan(적중)
- **실패 시**: 화살 없으면 "화살이 없어" (`combat.no_arrows`)
- **의존**: CombatController, BowItem 차징 로직

### 011. 활 "중간 쏴" — 중간 차징 발사
- **전체 체인**: "중간 쏴"/"보통으로 쏴" → RANGED_ATTACK(power=MEDIUM) → startUsingItem → 10틱 → stopUsingItem → 발사
- **행동 루프**: scan(적) → act(10틱 차징 → 발사) → scan(적중)
- **실패 시**: 010과 동일
- **의존**: 010과 동일

### 012. 활 "풀차징 쏴" — 최대 차징 발사
- **전체 체인**: "풀차징"/"강하게 쏴"/"꽉 당겨 쏴" → RANGED_ATTACK(power=STRONG) → startUsingItem → 20틱(풀차징) → stopUsingItem → 최대 피해 발사
- **행동 루프**: scan(적) → act(20틱 차징 → 발사) → scan(적중)
- **실패 시**: 010과 동일
- **의존**: 010과 동일

### 013. 적 유형별 무기 자동 선택 — 크리퍼→활, 좀비→검
- **전체 체인**: CombatController.tick() → CombatTargeting.selectTarget() → 적 타입 판별 → WeaponSelector.selectBestWeapon(targetType) → 크리퍼→활(원거리 유지), 스켈레톤→방패+검, 좀비→검 → InventoryController.equipItem(weapon)
- **행동 루프**: scan(적 타입) → decide(최적 무기) → act(무기 교체 → 전투) → scan(다음 적 타입 변경 시 재선택)
- **실패 시**: 최적 무기 없으면 현재 무기 유지
- **의존**: CombatController, WeaponSelector(스텁 생성), InventoryController

### 014. 적 유형별 전투 전략 — 크리퍼: 히트앤런, 스켈레톤: 지그재그 접근
- **전체 체인**: CombatController.tick() → targetType별 전략 분기 → CREEPER: 접근(7블록)→공격→즉시후퇴, SKELETON: 지그재그 이동→접근→공격, ENDERMAN: 시선 회피→공격
- **행동 루프**: scan(적 타입) → decide(전략 선택) → move(전략별 이동 패턴) → act(공격) → scan(상태)
- **실패 시**: 전략 실패 시 기본 근접 전투
- **의존**: CombatController, EvasionStrategy

### 015. 투척용 물약 던지기 — "물약 던져"
- **전체 체인**: "물약 던져" → KoreanIntentHeuristics(RegistryLexicon ITEM "물약"→"splash_potion") → USE_ITEM → InventoryController.findItem(splash_potion) → equipItem → companion.startUsingItem(Hand.MAIN_HAND) → 던지기 → SplashPotionEntity 생성
- **행동 루프**: decide(투척 물약 보유 확인) → act(장비 → 조준 → 던지기) → scan(효과 적용 확인)
- **실패 시**: "투척 물약이 없어" (`item.not_found`)
- **의존**: USE_ITEM action, InventoryController

---

## B. 상태이상 대응 (016-030)

### 016. 불 붙으면 → 물 찾아서 뛰어들기
- **전체 체인**: CombatController.tick() / StatusEffectMonitor.tick() → companion.isOnFire() == true → scan(주변 16블록 water 블록) → navigate(waterPos) → 도착 → 불 꺼짐
- **행동 루프**: scan(매 틱 isOnFire 체크) → decide(불 붙으면 물 탐색) → move(가장 가까운 물) → act(물에 진입) → scan(불 꺼짐 확인)
- **실패 시**: 물 없으면 "물이 없어! 불이야!" (`status.on_fire_no_water`) + 계속 뛰어다니기
- **의존**: StatusEffectMonitor(스텁 생성), CompanionEntity.isOnFire()

### 017. 독 효과 → 우유 마시기
- **전체 체인**: StatusEffectMonitor.tick() → companion.hasStatusEffect(StatusEffects.POISON) → InventoryController.findItem(milk_bucket) → equipItem → companion.startUsingItem(Hand.MAIN_HAND) → 32틱 마시기 → 효과 해제
- **행동 루프**: scan(매 틱 POISON 체크) → decide(우유 있으면 마시기) → act(startUsingItem → 32틱 → 효과 제거) → scan(효과 해제 확인)
- **실패 시**: "우유가 없어" (`status.no_milk`) + 독 대기
- **의존**: StatusEffectMonitor, InventoryController, StatusEffects.POISON

### 018. 위더 효과 → 우유 또는 대기
- **전체 체인**: StatusEffectMonitor.tick() → companion.hasStatusEffect(StatusEffects.WITHER) → InventoryController.findItem(milk_bucket) → 있으면 마시기 → 없으면 ResponseTemplateLoader.load("status.wither_wait") → speak("위더 효과... 버텨야 해")
- **행동 루프**: scan(WITHER 체크) → decide(우유 있으면 마시기, 없으면 안전지대 이동) → act(마시기 또는 대기)
- **실패 시**: "위더 효과야... 버텨볼게" (`status.wither_wait`)
- **의존**: StatusEffectMonitor, StatusEffects.WITHER

### 019. 물에 빠짐 → 수면 위 수영
- **전체 체인**: StatusEffectMonitor.tick() → companion.isTouchingWater() + companion.getAir() < 100 → companion.setJumping(true) → 수면 위로 이동 → 가장 가까운 육지 탐색 → navigate(landPos)
- **행동 루프**: scan(물속 확인 + 산소량) → decide(수면으로) → act(setJumping(true) → 수면 이동) → move(육지로) → scan(안전 확인)
- **실패 시**: "물에 빠졌어!" (`status.drowning`)
- **의존**: CompanionEntity.isTouchingWater(), setJumping()

### 020. 배고프면 → 자동으로 음식 먹기
- **전체 체인**: StatusEffectMonitor.tick() → companion.getHungerManager().getFoodLevel() < 8 → InventoryController.findBestFood() → equipItem(food) → companion.startUsingItem(Hand.MAIN_HAND) → 32틱 먹기 → 배고픔 회복
- **행동 루프**: scan(매 틱 배고픔 체크) → decide(foodLevel < 8 → 먹기) → act(음식 장비 → startUsingItem → 32틱) → scan(배고픔 회복 확인)
- **실패 시**: "먹을 게 없어" (`status.no_food`)
- **의존**: StatusEffectMonitor, HungerManager, InventoryController

### 021. 체력 위험 → 치유 물약 마시기
- **전체 체인**: StatusEffectMonitor.tick() → companion.getHealth() < companion.getMaxHealth() * 0.3 → InventoryController.findItem(potion of healing) → equipItem → companion.startUsingItem(Hand.MAIN_HAND) → 32틱 → 체력 회복
- **행동 루프**: scan(체력 30% 이하) → decide(치유 물약 확인) → act(마시기) → scan(체력 확인)
- **실패 시**: "치유 물약이 없어" (`status.no_healing_potion`) + 안전 지대 후퇴
- **의존**: StatusEffectMonitor, InventoryController

### 022. 화염 저항 물약 네더에서 자동 사용
- **전체 체인**: DimensionMonitor.tick() → companion.getWorld().getRegistryKey() == NETHER → !companion.hasStatusEffect(FIRE_RESISTANCE) → InventoryController.findItem(potion of fire resistance) → equipItem → startUsingItem → 32틱 → 효과 적용
- **행동 루프**: scan(네더 차원 진입 감지) → decide(화염 저항 없으면 물약 사용) → act(마시기) → scan(효과 확인)
- **실패 시**: "화염 저항 물약이 없어, 조심해야 해" (`status.no_fire_resistance`)
- **의존**: DimensionMonitor(스텁 생성), StatusEffects.FIRE_RESISTANCE

### 023. 낙하 중 → 물양동이 MLG
- **전체 체인**: StatusEffectMonitor.tick() → companion.fallDistance > 5.0 + companion.isOnGround() == false → InventoryController.findItem(water_bucket) → equipItem → 착지 직전(fallDistance > 10 + 지면까지 3블록) → companion.interactBlock(아래 블록, Direction.UP) → 물 설치 → 낙하 피해 방지
- **행동 루프**: scan(매 틱 fallDistance 체크) → decide(낙하 거리 > 10 + 물양동이 보유) → act(착지 직전 물 설치) → scan(착지 확인 → 물 회수)
- **실패 시**: 물양동이 없으면 그대로 낙하 + "아야!" (`status.fall_damage`)
- **의존**: StatusEffectMonitor, CompanionEntity.fallDistance, InventoryController

### 024. 낙하 후 물 회수
- **전체 체인**: 023 이후 → 착지 성공 → companion.interactBlock(waterPos, Direction.UP) with empty_bucket → 물 회수 → water_bucket 인벤 복귀
- **행동 루프**: act(물 설치) → scan(착지 확인) → act(물 회수) → scan(완료)
- **실패 시**: 없음
- **의존**: 023

### 025. 길 잃음 감지 → "길을 잃은 것 같아" + 집 방향 탐색
- **전체 체인**: NavigationMonitor.tick() → 현재 위치와 홈 POI 거리 > 200블록 + 명령 없음 + idle 상태 → ResponseTemplateLoader.load("status.lost") → speak("길을 잃은 것 같아") → MemorySystem.getPOI("home") → 방향 계산 → speak("집은 저쪽이야")
- **행동 루프**: scan(현재 위치 vs 홈 위치) → decide(거리 > 200 + idle → 길 잃음) → respond("길을 잃은 것 같아, 집은 저쪽이야")
- **실패 시**: 홈 POI 없으면 "집 위치를 모르겠어" (`status.no_home`)
- **의존**: NavigationMonitor(스텁 생성), MemorySystem

### 026. 슬로우 효과 → "느려졌어" 보고
- **전체 체인**: StatusEffectMonitor.tick() → companion.hasStatusEffect(StatusEffects.SLOWNESS) → ResponseTemplateLoader.load("status.slowness") → speak("느려졌어...") → 우유 있으면 마시기
- **행동 루프**: scan(SLOWNESS 체크) → decide(우유 확인) → act(있으면 마시기) → respond("느려졌어")
- **실패 시**: 우유 없으면 효과 대기
- **의존**: StatusEffectMonitor

### 027. 실명 효과 → "앞이 안 보여!" + 제자리 대기
- **전체 체인**: StatusEffectMonitor.tick() → companion.hasStatusEffect(StatusEffects.BLINDNESS) → 현재 이동/작업 중단 → ResponseTemplateLoader.load("status.blindness") → speak("앞이 안 보여!") → 우유 있으면 마시기 → 없으면 제자리 대기
- **행동 루프**: scan(BLINDNESS) → decide(모든 행동 중단) → act(우유 마시기 또는 대기) → respond("앞이 안 보여!")
- **실패 시**: 없음
- **의존**: StatusEffectMonitor

### 028. 공중 부양 효과 → "뜨고 있어!" + 대응
- **전체 체인**: StatusEffectMonitor.tick() → companion.hasStatusEffect(StatusEffects.LEVITATION) → ResponseTemplateLoader.load("status.levitation") → speak("몸이 떠올라!") → 우유 있으면 마시기 → 없으면 낙하 대비(물양동이 준비)
- **행동 루프**: scan(LEVITATION) → decide(우유 확인 → 없으면 물양동이 준비) → act(우유 마시기 또는 MLG 대비) → scan(효과 해제 후 낙하 대비)
- **실패 시**: "계속 떠올라..." (`status.levitation`)
- **의존**: StatusEffectMonitor, 023(MLG)

### 029. 굶주림 효과 → "너무 배고파" + 긴급 음식 탐색
- **전체 체인**: StatusEffectMonitor.tick() → companion.getHungerManager().getFoodLevel() <= 0 → ResponseTemplateLoader.load("status.starving") → speak("너무 배고파...") → InventoryController.findAnyFood() → 있으면 먹기 → 없으면 주변 동물/작물 탐색
- **행동 루프**: scan(배고픔 0) → decide(긴급) → act(음식 먹기) → 없으면 scan(동물/작물) → move → act(사냥/수확)
- **실패 시**: "먹을 게 아무것도 없어..." (`status.starving_no_food`)
- **의존**: StatusEffectMonitor, HungerManager, InventoryController

### 030. 나쁜 징조 효과 → "나쁜 징조가 있어, 마을 조심!" 경고
- **전체 체인**: StatusEffectMonitor.tick() → companion.hasStatusEffect(StatusEffects.BAD_OMEN) → ResponseTemplateLoader.load("status.bad_omen") → speak("나쁜 징조가 있어! 마을에 가면 습격이 올 수 있어!") → 마을 방향 회피
- **행동 루프**: scan(BAD_OMEN) → decide(마을 접근 경고) → respond("마을 조심!")
- **실패 시**: 없음
- **의존**: StatusEffectMonitor, StatusEffects.BAD_OMEN

---

## C. 사망/부활 대응 (031-040)

### 031. 토템 오브 언다잉 자동 오프핸드 장착
- **전체 체인**: InventoryMonitor.tick() → InventoryController.findItem(totem_of_undying) → companion.getOffHandStack().isEmpty() 또는 방패 아닌 경우 → equipToOffhand(totem) → 오프핸드에 토템 상시 유지
- **행동 루프**: scan(인벤토리 토템 확인) → decide(오프핸드 비었으면 장착) → act(equipToOffhand)
- **실패 시**: 토템 없으면 무시
- **의존**: InventoryController, InventoryMonitor(스텁 생성)

### 032. 토템 발동 시 → "살았다!" + 즉시 후퇴
- **전체 체인**: StatusEffectMonitor.tick() → 토템 발동 감지(companion.getHealth() == companion.getMaxHealth() + TOTEM 이펙트) → ResponseTemplateLoader.load("combat.totem_activated") → speak("살았다!") → 즉시 안전 지대 후퇴
- **행동 루프**: scan(토템 발동 감지) → respond("살았다!") → move(안전 지대) → scan(적 추격 확인)
- **실패 시**: 없음
- **의존**: StatusEffectMonitor, RecoveryTargeting

### 033. 사망 시 위치 기억
- **전체 체인**: CompanionEntity.onDeath() → MemorySystem.savePOI("death_location", companion.getPos()) → deathInventory에 현재 인벤토리 스냅샷 저장
- **행동 루프**: act(사망 → 위치 저장 + 인벤 스냅샷)
- **실패 시**: 없음
- **의존**: MemorySystem, CompanionEntity.onDeath()

### 034. 사망 시 아이템 드롭 처리
- **전체 체인**: CompanionEntity.onDeath() → companion.dropInventory() → 아이템 ItemEntity로 월드에 드롭 → deathDrops 위치 기록
- **행동 루프**: act(사망 → 아이템 드롭 → 위치 기록)
- **실패 시**: 없음
- **의존**: CompanionEntity.onDeath(), dropInventory()

### 035. 부활 후 "다시 살아났어" 보고
- **전체 체인**: CompanionEntity.onRespawn() → ResponseTemplateLoader.load("death.respawned") → speak("다시 살아났어!") → EmotionController.trigger(SAD, 0.5)
- **행동 루프**: act(부활) → respond("다시 살아났어!")
- **실패 시**: 없음
- **의존**: CompanionEntity.onRespawn(), ResponseTemplateLoader

### 036. 부활 후 사망 위치로 복귀 시도
- **전체 체인**: CompanionEntity.onRespawn() → MemorySystem.getPOI("death_location") → navigate(deathPos) → ResponseTemplateLoader.load("death.returning") → speak("아이템 찾으러 가볼게")
- **행동 루프**: decide(사망 위치 기억 있으면 복귀) → move(deathPos) → scan(도착 확인)
- **실패 시**: 위치 없으면 "어디서 죽었는지 모르겠어" (`death.location_unknown`)
- **의존**: MemorySystem, CompanionEntity.onRespawn()

### 037. 사망 위치 도착 후 아이템 회수
- **전체 체인**: 036 도착 후 → scan(주변 8블록 ItemEntity) → navigate(itemPos) → pickup → 반복 → 완료 → ResponseTemplateLoader.load("death.items_recovered") → speak("아이템 다 찾았어!")
- **행동 루프**: scan(ItemEntity) → move(아이템 위치) → act(줍기) → scan(다음 아이템) → repeat → respond("아이템 찾았어!")
- **실패 시**: 아이템 없으면 "아이템이 사라졌어..." (`death.items_gone`)
- **의존**: 036, GatherController(아이템 줍기)

### 038. 사망 위치 도착 후 적 여전히 있으면 → 경고 + 전투 또는 대기
- **전체 체인**: 036 도착 → scan(주변 적대몹) → 있으면 ResponseTemplateLoader.load("death.danger_at_death") → speak("아직 위험해!") → decide(전투 가능 → 전투, 불가 → 대기)
- **행동 루프**: scan(적대몹) → decide(전투/대기) → act(전투 또는 안전 거리 대기)
- **실패 시**: 없음
- **의존**: 036, CombatController, DangerAnalyzer

### 039. 사망 원인 기억 + 보고
- **전체 체인**: CompanionEntity.onDeath(DamageSource) → DamageSource 분석(불/낙하/몹/용암) → MemorySystem.save("death_cause", cause) → 부활 후 "아까 OO 때문에 죽었어" 보고
- **행동 루프**: act(사망 원인 기록) → 부활 후 respond("아까 OO 때문에 죽었어")
- **실패 시**: 원인 불명이면 "왜 죽었는지 모르겠어"
- **의존**: CompanionEntity.onDeath(DamageSource), MemorySystem

### 040. 같은 원인으로 연속 사망 → 전략 변경
- **전체 체인**: CompanionEntity.onRespawn() → MemorySystem.get("death_cause") → 같은 원인 2회 연속 → 전략 변경(용암→우회, 크리퍼→원거리, 낙하→조심) → ResponseTemplateLoader.load("death.strategy_change") → speak("이번엔 다르게 해볼게")
- **행동 루프**: decide(사망 원인 분석 → 전략 변경) → act(변경된 전략 적용)
- **실패 시**: 없음
- **의존**: MemorySystem, 039

---

## D. 대화 확장 (041-050)

### 041. "만들어줘" → 제작 의도 인식 (NLU)
- **전체 체인**: "곡괭이 만들어줘" → KoreanIntentHeuristics(RegistryLexicon ITEM "곡괭이"→"pickaxe" + CRAFT_MARKERS ["만들어","제작"]) → CRAFT_ITEM(item=pickaxe) → CraftController.startCraft() → 작업대 찾기 → navigate → craft → 보고
- **행동 루프**: NLU(의도 인식) → ActionRegistry(CRAFT_ITEM) → Controller(CraftController) → MC API(craft)
- **실패 시**: "뭘 만들까?" (`craft.what_to_craft`)
- **의존**: CRAFT_ITEM action(CODEX2), RegistryLexicon CRAFT_MARKERS

### 042. "구워줘" → 제련 의도 인식
- **전체 체인**: "철 구워줘" → KoreanIntentHeuristics(RegistryLexicon ITEM "철"→"raw_iron" + SMELT_MARKERS ["구워","제련"]) → SMELT_ITEM(item=raw_iron) → SmeltController.startSmelt() → 화로 찾기 → navigate → smelt → 보고
- **행동 루프**: NLU(의도 인식) → ActionRegistry(SMELT_ITEM) → Controller(SmeltController) → MC API(화로 interact)
- **실패 시**: "뭘 구울까?" (`smelt.what_to_smelt`)
- **의존**: SMELT_ITEM action(CODEX2), RegistryLexicon SMELT_MARKERS

### 043. "인챈트해" → 인챈트 의도 인식
- **전체 체인**: "검 인챈트해" → KoreanIntentHeuristics(RegistryLexicon ITEM "검"→"sword" + ENCHANT_MARKERS ["인챈트","마법부여"]) → ENCHANT_ITEM(item=sword) → EnchantController.startEnchant() → 인챈팅 테이블 찾기 → navigate → enchant
- **행동 루프**: NLU(의도 인식) → ActionRegistry(ENCHANT_ITEM) → Controller → MC API(인챈팅 테이블 interact)
- **실패 시**: "뭘 인챈트할까?" (`enchant.what_to_enchant`)
- **의존**: ENCHANT_ITEM action(CODEX2), RegistryLexicon ENCHANT_MARKERS

### 044. "물약 만들어" → 양조 의도 인식
- **전체 체인**: "힘 물약 만들어" → KoreanIntentHeuristics(BREW_MARKERS ["물약 만들","양조"]) → BREW_POTION(potion=strength) → BrewController.startBrew() → 양조기 찾기 → navigate → brew
- **행동 루프**: NLU(의도 인식) → ActionRegistry(BREW_POTION) → Controller → MC API(양조기 interact)
- **실패 시**: "어떤 물약을 만들까?" (`brew.what_to_brew`)
- **의존**: BREW_POTION action(CODEX2), RegistryLexicon BREW_MARKERS

### 045. "낚시해" → 낚시 의도 인식
- **전체 체인**: "낚시해"/"물고기 잡아" → KoreanIntentHeuristics(FISH_MARKERS ["낚시","물고기 잡"]) → FISH → FishController.startFish() → 물 찾기 → navigate → 낚싯대 장착 → cast
- **행동 루프**: NLU(의도 인식) → ActionRegistry(FISH) → Controller(FishController) → MC API(startUsingItem + cast)
- **실패 시**: "낚싯대가 없어" (`fish.no_rod`)
- **의존**: FISH action(CODEX3), RegistryLexicon FISH_MARKERS

### 046. "말 타" → 탑승 의도 인식
- **전체 체인**: "말 타"/"말 타줘" → KoreanIntentHeuristics(RegistryLexicon ENTITY "말"→"horse" + RIDE_MARKERS ["타","올라타"]) → RIDE_ENTITY(entity=horse) → RideController.startRide() → 말 찾기 → navigate → startRiding
- **행동 루프**: NLU(의도 인식) → ActionRegistry(RIDE_ENTITY) → Controller → MC API(startRiding)
- **실패 시**: "말이 안 보여" (`ride.entity_not_found`)
- **의존**: RIDE_ENTITY action(CODEX2), RegistryLexicon RIDE_MARKERS

### 047. "네더 가자" → 포탈 이동 의도 인식
- **전체 체인**: "네더 가자"/"네더 포탈" → KoreanIntentHeuristics(PORTAL_MARKERS ["네더 가","네더 포탈"]) → ENTER_PORTAL(dimension=nether) → PortalController.startPortal() → 포탈 찾기 → navigate → 진입
- **행동 루프**: NLU(의도 인식) → ActionRegistry(ENTER_PORTAL) → Controller → MC API(navigate + portal enter)
- **실패 시**: "네더 포탈이 안 보여" (`portal.not_found`)
- **의존**: ENTER_PORTAL action(CODEX2), RegistryLexicon PORTAL_MARKERS

### 048. "길들여" → 길들이기 의도 인식
- **전체 체인**: "늑대 길들여" → KoreanIntentHeuristics(RegistryLexicon ENTITY "늑대"→"wolf" + TAME_MARKERS ["길들여","길들이"]) → TAME_ENTITY(entity=wolf) → TameController.startTame() → 늑대 찾기 → navigate → 뼈 주기
- **행동 루프**: NLU(의도 인식) → ActionRegistry(TAME_ENTITY) → Controller(TameController) → MC API(interact with bone)
- **실패 시**: "뭘 길들일까?" (`tame.what_to_tame`)
- **의존**: TAME_ENTITY action(CODEX3), RegistryLexicon TAME_MARKERS

### 049. "수리해" → 수리 의도 인식
- **전체 체인**: "곡괭이 수리해" → KoreanIntentHeuristics(RegistryLexicon ITEM "곡괭이"→"pickaxe" + REPAIR_MARKERS ["수리","고쳐"]) → REPAIR_ITEM(item=pickaxe) → RepairController.startRepair() → 모루 찾기 → navigate → repair
- **행동 루프**: NLU(의도 인식) → ActionRegistry(REPAIR_ITEM) → Controller → MC API(모루 interact)
- **실패 시**: "뭘 수리할까?" (`repair.what_to_repair`)
- **의존**: REPAIR_ITEM action(CODEX2), RegistryLexicon REPAIR_MARKERS

### 050. "지도 봐" → 지도 의도 인식
- **전체 체인**: "지도 봐"/"지도 확인" → KoreanIntentHeuristics(MAP_MARKERS ["지도 봐","지도 확인","탐험 범위"]) → VIEW_MAP → MapController.viewMap() → companion.getMainHandStack()에 map 확인 → 탐험 범위 계산 → 보고
- **행동 루프**: NLU(의도 인식) → ActionRegistry(VIEW_MAP) → Controller → respond("이 근처는 이만큼 탐험했어")
- **실패 시**: "지도가 없어" (`map.no_map`)
- **의존**: VIEW_MAP action(CODEX3), RegistryLexicon MAP_MARKERS

# CODEX1 메가 지시서 V7 — 실제 동작 보장 (001-050)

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

## 체크리스트
- [x] A-001~020 전투 실제 동작
- [x] B-021~035 대화 즉시 응답
- [x] C-036~050 이동 명령

---

## A. 전투 실제 동작 (001-020)

### 001. "양 잡아" 전체 체인 검증
- **전체 체인**: "양 잡아" → KoreanIntentHeuristics(RegistryLexicon ENTITY "양"→"sheep") → HUNT_ANIMAL → CombatController.engageTarget() → companion.setTarget(sheepEntity) → swingHand() → attack → loot drops
- **행동 루프**: scan(주변 sheep 탐색) → move(sheep 위치로 pathfinding) → act(attack + swingHand) → scan(드롭 아이템 탐색) → move(아이템 위치) → act(줍기)
- **실패 시**: "양이 안 보여" (responses.json key: `hunt.target_not_found`)
- **의존**: CombatController, CombatTargeting, RegistryLexicon ENTITY map

### 002. "소 잡아" 전체 체인
- **전체 체인**: "소 잡아" → RegistryLexicon("소"→"cow") → HUNT_ANIMAL → CombatController.engageTarget() → setTarget(cowEntity) → swingHand → attack → loot
- **행동 루프**: scan(cow) → move → act(attack) → scan(drops) → move → act(pickup)
- **실패 시**: "소가 안 보여" (`hunt.target_not_found`)
- **의존**: 001과 동일

### 003. "돼지 잡아" 전체 체인
- **전체 체인**: "돼지 잡아" → RegistryLexicon("돼지"→"pig") → HUNT_ANIMAL → CombatController → setTarget(pigEntity) → attack → loot
- **행동 루프**: scan(pig) → move → act(attack) → scan(drops) → move → act(pickup)
- **실패 시**: "돼지가 안 보여" (`hunt.target_not_found`)
- **의존**: 001과 동일

### 004. "닭 잡아" 전체 체인
- **전체 체인**: "닭 잡아" → RegistryLexicon("닭"→"chicken") → HUNT_ANIMAL → CombatController → setTarget(chickenEntity) → attack → loot
- **행동 루프**: scan(chicken) → move → act(attack) → scan(drops) → move → act(pickup)
- **실패 시**: "닭이 안 보여" (`hunt.target_not_found`)
- **의존**: 001과 동일

### 005. "좀비 공격해" 체인 (적대몹)
- **전체 체인**: "좀비 공격해" → RegistryLexicon("좀비"→"zombie") → COMBAT_SUPPORT → CombatController.engageTarget() → setTarget(zombieEntity) → swingHand → attack → loot
- **행동 루프**: scan(zombie, 16블록) → move(zombie 위치, 공격 거리까지) → act(attack + swingHand) → scan(체력/다른 적 확인) → repeat
- **실패 시**: "좀비가 안 보여" (`combat.target_not_found`)
- **의존**: CombatController, COMBAT_SUPPORT action

### 006. "스켈레톤 공격해" 체인
- **전체 체인**: "스켈레톤 공격해" → RegistryLexicon("스켈레톤"→"skeleton") → COMBAT_SUPPORT → CombatController → setTarget(skeletonEntity) → attack
- **행동 루프**: scan(skeleton) → move(지그재그로 접근, 화살 회피) → act(attack) → scan(체력 체크)
- **실패 시**: "스켈레톤이 안 보여" (`combat.target_not_found`)
- **의존**: 005와 동일

### 007. "크리퍼 조심해서 잡아" — 히트앤런
- **전체 체인**: "크리퍼 조심해서 잡아" → RegistryLexicon("크리퍼"→"creeper") → COMBAT_SUPPORT → CombatController → engageTarget() with CREEPER_SAFE strategy
- **행동 루프**: scan(creeper) → move(7블록 거리까지 접근) → act(1~2회 공격) → move(즉시 후퇴 5블록) → scan(크리퍼 상태 확인, 부풀어 오르면 추가 후퇴) → repeat
- **실패 시**: "크리퍼가 안 보여" (`combat.target_not_found`)
- **의존**: CombatController, EvasionStrategy(크리퍼 폭발 거리 감지)

### 008. "전투 중단" — 즉시 전투 해제
- **전체 체인**: "전투 중단"/"그만 때려"/"공격 멈춰" → KoreanIntentHeuristics(stop_combat) → STOP_COMBAT → CombatController.disengage() → companion.setTarget(null) → 무기 집어넣기
- **행동 루프**: 즉시 act(setTarget(null), 현재 공격 중단) → scan(안전 확인)
- **실패 시**: 없음 (항상 성공)
- **의존**: STOP_COMBAT action, CombatController.disengage()

### 009. 전투 중 체력 30% 이하 → 자동 후퇴
- **전체 체인**: CombatController.tick() → companion.getHealth()/getMaxHealth() < 0.3 → RECOVER_TO_SAFETY → RecoveryTargeting.findSafePosition() → navigate(safePos) → 전투 해제
- **행동 루프**: scan(매 틱 체력 체크) → decide(30% 이하면 후퇴) → move(안전 위치로 이동) → act(전투 해제) → scan(적 추격 여부)
- **실패 시**: "위험해!" 경고 + 최대한 후퇴 (`combat.retreat_low_health`)
- **의존**: RecoveryTargeting, EmotionController(AFRAID 트리거)

### 010. 전투 후 자동 전리품 줍기
- **전체 체인**: CombatController → 적 사망 감지 → PICKUP_DROPS 자동 전환 → 주변 ItemEntity 스캔 → navigate(itemPos) → pickup
- **행동 루프**: scan(주변 8블록 ItemEntity 탐색) → move(가장 가까운 드롭) → act(접근하여 자동 줍기) → scan(다른 드롭 확인) → repeat until 없음
- **실패 시**: 드롭 없으면 무시
- **의존**: GatherController(아이템 줍기), PICKUP_DROPS action

### 011. 여러 적 중 가장 가까운 적 우선 타겟
- **전체 체인**: CombatController.tick() → CombatTargeting.selectTarget(nearbyHostiles) → 거리 기준 정렬 → 가장 가까운 적 setTarget
- **행동 루프**: scan(16블록 내 모든 적대몹) → decide(거리 + 위험도로 우선순위) → move(가장 가까운 적) → act(attack) → scan(적 처치 후 다음 타겟)
- **실패 시**: 적 없으면 전투 종료
- **의존**: CombatTargeting, PersonalityCombatBias(최대 교전 수 제한)

### 012. 적이 시야에서 사라지면 마지막 위치로 이동 → 포기
- **전체 체인**: CombatController.tick() → target.canSee() == false → lastKnownPos 기록 → navigate(lastKnownPos) → 도착 후 scan → 못 찾으면 disengage()
- **행동 루프**: scan(타겟 시야 확인) → decide(시야 밖이면 추적) → move(lastKnownPos) → scan(도착 후 8블록 탐색) → decide(없으면 포기)
- **실패 시**: "놓쳤어" (`combat.target_lost`)
- **의존**: CombatController, PerceptionSystem.canSee()

### 013. 전투 중 swingHand 애니메이션
- **전체 체인**: CombatController.performAttack() → companion.swingHand(Hand.MAIN_HAND) → companion.attack(target)
- **행동 루프**: act 페이즈에서 매 공격마다 swingHand() 호출 (서버→클라이언트 패킷 자동 전송)
- **실패 시**: 없음
- **의존**: CompanionEntity.swingHand()

### 014. 활 들었을 때 원거리 공격
- **전체 체인**: CombatController.tick() → companion.getMainHandStack().getItem() instanceof BowItem → aim(target) → startUsingItem() → 차징 대기 → stopUsingItem() → 발사
- **행동 루프**: scan(적 위치) → decide(활 보유 확인 → 원거리 모드) → act(조준 → 차징 → 발사) → scan(적중 확인)
- **실패 시**: 화살 없으면 근접으로 전환 (`combat.no_arrows`)
- **의존**: CombatController, BowItem 감지 로직

### 015. 방패 들었을 때 위험 감지 시 블로킹
- **전체 체인**: CombatController.tick() → companion.getOffHandStack().getItem() instanceof ShieldItem → 적 공격 모션 감지 → companion.startUsingItem(Hand.OFF_HAND) → 블로킹
- **행동 루프**: scan(적 공격 패턴 감지) → decide(방패 들고 있으면 블로킹) → act(startUsingItem → 블로킹 유지) → scan(적 공격 끝나면 해제)
- **실패 시**: 방패 없으면 회피
- **의존**: CombatController, ShieldItem 감지

### 016. 전투 중 자연스러운 대화 — "잡았다!"
- **전체 체인**: CombatController → 적 사망 이벤트 → ResponseTemplateLoader.load("combat.kill_success") → companion.speak(message)
- **행동 루프**: act(적 처치) → respond("잡았다!" from responses.json)
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `combat.kill_success`

### 017. 전투 중 자연스러운 대화 — "위험해!"
- **전체 체인**: CombatController → 체력 50% 이하 또는 적 3마리 이상 → ResponseTemplateLoader.load("combat.danger_warning") → companion.speak(message)
- **행동 루프**: scan(위험 상황 감지) → respond("위험해!" from responses.json)
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `combat.danger_warning`

### 018. 전투 중 자연스러운 대화 — "도망가자"
- **전체 체인**: CombatController → 체력 20% 이하 → ResponseTemplateLoader.load("combat.flee_suggestion") → companion.speak(message)
- **행동 루프**: scan(체력 위험) → respond("도망가자" from responses.json) → act(후퇴)
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `combat.flee_suggestion`

### 019. 전투 시작 대사
- **전체 체인**: CombatController.engageTarget() → ResponseTemplateLoader.load("combat.engage") → companion.speak(message)
- **행동 루프**: decide(전투 진입) → respond("가자!" from responses.json)
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `combat.engage`

### 020. 전투 종료 대사
- **전체 체인**: CombatController.disengage() → 모든 적 처치/도주 → ResponseTemplateLoader.load("combat.disengage") → companion.speak(message)
- **행동 루프**: scan(적 없음 확인) → respond("끝났다" from responses.json)
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `combat.disengage`

---

## B. 대화 즉시 응답 (021-035)

### 021. 규칙 기반 명령 → 0.1초 이내 응답 (LLM 안 탐)
- **전체 체인**: 채팅 수신 → AsyncDialogueOrchestrator → KoreanIntentHeuristics.infer() → intent 매칭 → ActionRegistry.compilePlan() → 즉시 실행 (LLM 경로 진입 안 함)
- **행동 루프**: 없음 (즉시 처리)
- **실패 시**: intent 매칭 실패 시에만 LLM 경로
- **의존**: KoreanIntentHeuristics, ActionRegistry

### 022. "뭐해?" → 현재 상태 즉시 대답
- **전체 체인**: "뭐해?" → KoreanIntentHeuristics(chat subaction) → 현재 CompanionDirective 확인 → ResponseTemplateLoader.load("status.current_activity") → 템플릿에 현재 directive 삽입 → speak
- **행동 루프**: 없음 (상태 조회만)
- **실패 시**: "그냥 있어" (`status.idle`)
- **의존**: CompanionDirective, ResponseTemplateLoader

### 023. "인벤 보여줘" → 인벤토리 내용 즉시 대답
- **전체 체인**: "인벤 보여줘" → KoreanIntentHeuristics → INVENTORY_REPORT → InventoryController.getSummary() → 아이템 목록 문자열 생성 → speak
- **행동 루프**: 없음 (데이터 조회)
- **실패 시**: "인벤이 비어있어" (`inventory.empty`)
- **의존**: INVENTORY_REPORT action, InventoryController

### 024. "체력 얼마야?" → 체력 수치 즉시 대답
- **전체 체인**: "체력 얼마야?" → KoreanIntentHeuristics → 상태 조회 → companion.getHealth() + companion.getMaxHealth() → ResponseTemplateLoader.load("status.health") → speak
- **행동 루프**: 없음 (데이터 조회)
- **실패 시**: 없음
- **의존**: CompanionEntity.getHealth()

### 025. LLM 필요한 대화 → "음..." 즉시 전송 후 LLM 응답
- **전체 체인**: 복잡한 질문 → KoreanIntentHeuristics 매칭 실패 → AsyncDialogueOrchestrator → 즉시 "음..." speak → AgentLoop.run() → LLM 응답 수신 → speak(응답)
- **행동 루프**: 없음 (대화)
- **실패 시**: API 키 없으면 "잘 모르겠어" (`chat.llm_unavailable`)
- **의존**: AgentLoop, API 키 환경변수

### 026. API 키 없을 때 LLM 경로 완전 차단
- **전체 체인**: LLM 필요 → API 키 체크 (OPENAI_API_KEY, CLAUDE_API_KEY) → 없으면 AgentLoop 진입하지 않음 → 즉시 "잘 모르겠어" 반환
- **행동 루프**: 없음
- **실패 시**: 없음 (이것 자체가 실패 처리)
- **의존**: AgentLoop, 환경변수 체크

### 027. 대화 쿨다운 동작 확인
- **전체 체인**: companion.speak() → 쿨다운 체크 (마지막 발화 후 3초 미경과 시 큐잉) → 분당 최대 8개 초과 시 드롭
- **행동 루프**: 없음
- **실패 시**: 초과 메시지 조용히 드롭
- **의존**: dialogue cooldown 시스템

### 028. 감정별 말투 — HAPPY → 밝은 말투
- **전체 체인**: EmotionController.getCurrentEmotion() == HAPPY → ResponseTemplateLoader.load(key, emotion=HAPPY) → 밝은 톤 템플릿 선택 → speak
- **행동 루프**: 없음 (말투 변환)
- **실패 시**: 기본 톤 사용
- **의존**: EmotionController, ResponseTemplateLoader(감정별 템플릿)

### 029. 감정별 말투 — TIRED → 짧은 말투
- **전체 체인**: EmotionController.getCurrentEmotion() == TIRED → ResponseTemplateLoader.load(key, emotion=TIRED) → 짧고 지친 톤 → speak
- **행동 루프**: 없음
- **실패 시**: 기본 톤 사용
- **의존**: 028과 동일

### 030. 감정별 말투 — AFRAID → 급한 말투
- **전체 체인**: EmotionController.getCurrentEmotion() == AFRAID → ResponseTemplateLoader.load(key, emotion=AFRAID) → 급박한 톤 → speak
- **행동 루프**: 없음
- **실패 시**: 기본 톤 사용
- **의존**: 028과 동일

### 031. 음성 TTS 출력 — 기본 동작
- **전체 체인**: companion.speak(text) → TTS 활성화 확인 → OpenAI TTS API 호출 (model=gpt-4o-mini-tts, voice=alloy, speed=1.0~1.2) → PCM 데이터 → 클라이언트 전송 → 스피커 재생
- **행동 루프**: 없음 (오디오 출력)
- **실패 시**: API 키 없으면 텍스트 채팅만 (`voice.tts_unavailable`)
- **의존**: VoiceOutputHandler, OpenAI TTS API

### 032. TTS 고정 속도 1.0~1.2
- **전체 체인**: TTS 호출 시 speed 파라미터 1.0 (기본) ~ 1.2 (EXCITED) 범위 고정 → 감정에 따라 미세 조정
- **행동 루프**: 없음
- **실패 시**: 기본 1.0
- **의존**: VoiceOutputHandler

### 033. TTS 고정 목소리 alloy
- **전체 체인**: TTS 호출 시 voice="alloy" 고정 → 변경 불가
- **행동 루프**: 없음
- **실패 시**: 없음
- **의존**: VoiceOutputHandler

### 034. STT 음성 입력 → 텍스트 변환 → NLU
- **전체 체인**: 플레이어 V키 → 마이크 → PCM → 서버 전송 → OpenAI STT (gpt-4o-transcribe, lang=ko) → 텍스트 → KoreanIntentHeuristics.infer() → ActionRegistry
- **행동 루프**: 없음 (입력 처리)
- **실패 시**: STT 실패 시 "못 들었어" (`voice.stt_failed`)
- **의존**: VoiceInputHandler, OpenAI STT API

### 035. 음성 입출력 전체 루프 (speak → listen → act)
- **전체 체인**: 플레이어 음성 → STT → 텍스트 → NLU → ActionRegistry → 행동 실행 → 결과 텍스트 → TTS → 플레이어에게 음성 출력
- **행동 루프**: listen → process → act → speak (전체 사이클)
- **실패 시**: 각 단계별 fallback
- **의존**: 034 + 031 + 021 통합

---

## C. 이동 명령 (036-050)

### 036. "따라와" → 즉시 따라오기
- **전체 체인**: "따라와" → KoreanIntentHeuristics(follow) → FOLLOW_PLAYER → CompanionDirective.FOLLOW → companion.getNavigation().startMovingTo(owner, 1.0) → 매 틱 owner 위치 갱신
- **행동 루프**: scan(owner 위치) → decide(2블록 이상 떨어졌으면 이동) → move(owner 위치로) → scan(거리 재확인)
- **실패 시**: owner null이면 무시
- **의존**: FOLLOW_PLAYER action, Navigation

### 037. "따라오지 마" → 즉시 멈춤
- **전체 체인**: "따라오지 마"/"그만 따라와" → KoreanIntentHeuristics(stop follow) → WAIT → CompanionDirective.IDLE → navigation.stop()
- **행동 루프**: 즉시 act(navigation.stop()) → idle 상태 전환
- **실패 시**: 없음
- **의존**: WAIT action

### 038. "여기서 기다려" → 멈추고 대기
- **전체 체인**: "여기서 기다려" → KoreanIntentHeuristics(wait) → WAIT → CompanionDirective.IDLE → navigation.stop() → 현재 위치 고정
- **행동 루프**: act(멈춤) → scan(주변 관찰만, 이동 안 함)
- **실패 시**: 없음
- **의존**: WAIT action

### 039. "저기 가봐" → 플레이어 시선 방향으로 이동
- **전체 체인**: "저기 가봐" → KoreanIntentHeuristics(move_to, deictic) → EXPLORE_AREA → owner.getRotationVector() → raycast(6블록) → targetPos → navigate(targetPos)
- **행동 루프**: decide(시선 방향 계산) → move(raycast 지점으로 이동) → scan(도착 확인)
- **실패 시**: raycast 실패 시 "어디?" (`movement.deictic_failed`)
- **의존**: EXPLORE_AREA action, BlockHitResult raycast

### 040. "집으로 가" → 기억된 집 위치로 이동
- **전체 체인**: "집으로 가" → KoreanIntentHeuristics(move_to, home) → MemorySystem.getHomePosition() → navigate(homePos)
- **행동 루프**: decide(집 위치 조회) → move(homePos로 이동) → scan(도착 확인)
- **실패 시**: 집 위치 없으면 "집을 모르겠어" (`movement.home_not_set`)
- **의존**: MemorySystem, PointOfInterestMemory

### 041. "이리 와" → 플레이어에게 이동
- **전체 체인**: "이리 와" → KoreanIntentHeuristics(move_to, player) → navigate(owner.getBlockPos()) → owner 2블록 이내까지 접근
- **행동 루프**: scan(owner 위치) → move(owner 위치로) → scan(2블록 이내 도착 확인)
- **실패 시**: owner null이면 무시
- **의존**: Navigation, owner reference

### 042. 이동 중 장애물 → 점프 또는 우회 (텔레포트 금지)
- **전체 체인**: Navigation.tick() → 경로 막힘 감지 → 1블록 높이면 companion.jump() → 2블록 이상이면 pathfinding 우회 → 텔레포트 절대 금지
- **행동 루프**: move(경로 따라 이동) → scan(장애물 감지) → decide(점프/우회) → move(새 경로)
- **실패 시**: 5초 이상 막히면 "못 가겠어" (`movement.path_blocked`)
- **의존**: Navigation pathfinding

### 043. 이동 중 위험 감지 → 경고 + 우회
- **전체 체인**: 이동 중 DangerAnalyzer.tick() → 위험 감지 (용암/낭떠러지/적대몹) → 경고 speak + 경로 재계산 (위험 회피)
- **행동 루프**: scan(경로상 위험) → decide(위험 회피 경로) → move(우회) → respond("위험해! 돌아갈게" from responses.json)
- **실패 시**: 회피 불가시 멈춤
- **의존**: DangerAnalyzer, ResponseTemplateLoader

### 044. 플레이어와 20블록 이상 떨어지면 달려서 따라잡기
- **전체 체인**: FOLLOW 상태에서 매 틱 거리 체크 → distance > 20 → companion.setSprinting(true) → navigate(owner) → distance < 5 → setSprinting(false)
- **행동 루프**: scan(거리 측정) → decide(20블록 초과면 스프린트) → move(owner에게 달리기) → scan(거리 5 이하면 걷기)
- **실패 시**: 50블록 이상이면 "너무 멀어!" (`movement.too_far`)
- **의존**: CompanionEntity.setSprinting()

### 045. 이동 응답 — "알겠어 갈게"
- **전체 체인**: 이동 명령 수신 → ResponseTemplateLoader.load("movement.acknowledge") → speak → 이동 시작
- **행동 루프**: respond → move
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `movement.acknowledge`

### 046. 이동 응답 — "어디야?"
- **전체 체인**: 플레이어가 멀리 있을 때 → FOLLOW 상태인데 owner 안 보이면 → ResponseTemplateLoader.load("movement.searching_owner") → speak → owner 마지막 위치로 이동
- **행동 루프**: scan(owner canSee 실패) → respond("어디야?") → move(lastKnownOwnerPos)
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `movement.searching_owner`

### 047. 이동 응답 — "기다릴게"
- **전체 체인**: WAIT 명령 수신 → ResponseTemplateLoader.load("movement.waiting") → speak → idle 전환
- **행동 루프**: respond → idle
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `movement.waiting`

### 048. 이동 도착 응답 — "도착했어"
- **전체 체인**: navigate 완료 → 목표 지점 2블록 이내 → ResponseTemplateLoader.load("movement.arrived") → speak
- **행동 루프**: move(완료) → respond("도착했어")
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `movement.arrived`

### 049. "돌아와" → 이전 위치로 복귀
- **전체 체인**: "돌아와" → KoreanIntentHeuristics(move_to, return) → MemorySystem.getLastStandPosition() → navigate(lastPos)
- **행동 루프**: decide(이전 위치 조회) → move(이전 위치) → scan(도착 확인)
- **실패 시**: 이전 위치 없으면 "어디로?" (`movement.return_unknown`)
- **의존**: MemorySystem

### 050. 이동 중 자연스러운 걷기 속도 조절
- **전체 체인**: 이동 중 상황별 속도 — 일반: 1.0, 위험: 1.3(EmotionSpeedModifier AFRAID), 피곤: 0.8(TIRED), 전투: 1.1(ALERT)
- **행동 루프**: scan(상황 감지) → decide(속도 결정) → move(해당 속도로)
- **실패 시**: 기본 속도 1.0
- **의존**: EmotionSpeedModifier, EmotionController

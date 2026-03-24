# CODEX3 메가 지시서 V7 — 실제 동작 보장 (001-050)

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

## A. 행동 루프 프레임워크 (001-020)

### [x] 001. CompanionActionLoop 클래스 — scan→decide→move→act→scan 루프
- **전체 체인**: CompanionBrain.tickServer() → CompanionActionLoop.tick(companion) → ScanPhase.execute() → DecidePhase.execute() → MovePhase.execute() → ActPhase.execute() → ScanPhase.execute()
- **행동 루프**: 이것이 행동 루프 자체. 매 틱 실행. 각 페이즈는 상태 머신으로 전이.
- **실패 시**: 어떤 페이즈든 실패하면 다음 틱에 scan부터 재시작
- **의존**: CompanionBrain, PerceptionSystem

### [x] 002. ScanPhase — 주변 8블록 엔티티+블록 스캔
- **전체 체인**: ScanPhase.execute(companion) → world.getEntitiesByClass(LivingEntity.class, scanBox, canSee filter) → 결과를 ScanResult에 저장 (엔티티 리스트 + 블록 리스트)
- **행동 루프**: scan(Box.expand(companion.getPos(), 8, 4, 8)) → 엔티티 필터링(canSee) → 블록 스캔(BlockPos.iterate) → ScanResult 반환
- **실패 시**: 빈 ScanResult 반환 (아무것도 안 보임)
- **의존**: ServerWorld.getEntitiesByClass(), BlockPos.iterate()

### [x] 003. DecidePhase — 스캔 결과로 다음 행동 결정
- **전체 체인**: DecidePhase.execute(scanResult, currentDirective) → 우선순위: 위험 회피 > 플레이어 명령 > 현재 태스크 > idle → ActionDecision 반환 (actionType + target)
- **행동 루프**: decide(scanResult 기반 우선순위 판단) → ActionDecision(ATTACK/MINE/BUILD/MOVE/IDLE + targetPos/targetEntity)
- **실패 시**: IDLE 결정
- **의존**: DangerAnalyzer, CompanionDirective

### [x] 004. MovePhase — 타겟까지 pathfinding 이동
- **전체 체인**: MovePhase.execute(companion, targetPos) → companion.getNavigation().startMovingTo(targetPos, speed) → 매 틱 경로 추적 → 도착(2블록 이내) 또는 타임아웃
- **행동 루프**: move(startMovingTo → 경로 따라 이동 → 도착 판정)
- **실패 시**: 5초 이상 못 도달하면 경로 재계산 → 3회 실패 시 포기
- **의존**: Navigation, MobNavigation

### [x] 005. ActPhase — 도착하면 행동 실행
- **전체 체인**: ActPhase.execute(companion, actionDecision) → switch(actionType): ATTACK→attack(target)+swingHand, MINE→breakBlock(pos)+swingHand, BUILD→setBlockState(pos)+swingHand, PICKUP→접근→자동줍기
- **행동 루프**: act(MC API 직접 호출) → 결과 확인
- **실패 시**: 행동 실패 시 scan으로 복귀
- **의존**: 각 Controller (Combat/Dig/Build/Gather)

### [x] 006. 행동 루프를 CombatController에 적용
- **전체 체인**: CombatController.tick() → CompanionActionLoop의 scan→decide→move→act 패턴 사용 → scan(적 탐색) → decide(타겟 선택) → move(적 접근) → act(attack) → scan(다음 적)
- **행동 루프**: CombatController 내부에서 ActionLoop.tick() 호출
- **실패 시**: 적 없으면 idle
- **의존**: CombatController, CompanionActionLoop

### [x] 007. 행동 루프를 DigController에 적용
- **전체 체인**: DigController.tick() → scan(광물 탐색) → decide(가장 가까운 것) → move(광물 위치) → act(breakBlock) → scan(다음 광물)
- **행동 루프**: DigController 내부에서 ActionLoop 패턴 사용
- **실패 시**: 광물 없으면 완료
- **의존**: DigController, CompanionActionLoop

### [x] 008. 행동 루프를 BuildController에 적용
- **전체 체인**: BuildController.tick() → decide(다음 설치 블록) → move(블록 위치 근처) → act(setBlockState) → scan(안전 확인) → repeat
- **행동 루프**: BuildController 내부에서 ActionLoop 패턴 사용
- **실패 시**: 재료 없으면 중단
- **의존**: BuildController, CompanionActionLoop

### [x] 009. 행동 루프를 GatherController에 적용
- **전체 체인**: GatherController.tick() → scan(대상 블록/아이템) → decide(가장 가까운 것) → move(위치) → act(breakBlock/pickup) → scan(다음)
- **행동 루프**: GatherController 내부에서 ActionLoop 패턴 사용
- **실패 시**: 대상 없으면 완료
- **의존**: GatherController, CompanionActionLoop

### [x] 010. 행동 루프를 FarmingController에 적용
- **전체 체인**: 농업 관련 Controller.tick() → scan(밭/작물) → decide(심기/수확) → move(작물 위치) → act(plant/harvest) → scan(다음)
- **행동 루프**: 농업 컨트롤러 내부에서 ActionLoop 패턴 사용
- **실패 시**: 작물 없으면 완료
- **의존**: 농업 컨트롤러, CompanionActionLoop

### [x] 011. 루프 중 인터럽트 — 플레이어 명령 즉시 중단
- **전체 체인**: CompanionActionLoop.tick() → 매 페이즈 시작 전 interruptCheck() → playerCommandPending == true → 현재 루프 즉시 중단 → 새 명령 처리
- **행동 루프**: 어떤 페이즈든 interrupt 플래그 확인 → true면 즉시 중단
- **실패 시**: 없음
- **의존**: CompanionBrain.pendingPlayerCommand

### [x] 012. 인터럽트 후 "알겠어" 응답
- **전체 체인**: interruptForPlayerCommand() → ResponseTemplateLoader.load("system.acknowledge") → speak("알겠어") → 이전 태스크 중단 → 새 태스크 시작
- **행동 루프**: interrupt → respond → 새 태스크
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader, responses.json `system.acknowledge`

### [x] 013. 인터럽트 후 이전 작업 기억
- **전체 체인**: interruptForPlayerCommand() → CompanionTaskQueue.pause(currentTask) → currentTask 상태 저장 (directive, progress, targetPos) → 나중에 "이어서 해" 명령 시 resume
- **행동 루프**: interrupt → save(currentTask) → 새 태스크
- **실패 시**: 저장 실패 시 이전 태스크 버림
- **의존**: CompanionTaskQueue

### [x] 014. "이어서 해" → 이전 작업 재개
- **전체 체인**: "이어서 해" → KoreanIntentHeuristics(RESUME_TASK_MARKERS) → CompanionTaskQueue.resume() → 저장된 태스크 복원 → 이전 진행 상태부터 계속
- **행동 루프**: decide(이전 태스크 복원) → scan → move → act (이전 위치/진행 상태부터)
- **실패 시**: 저장된 태스크 없으면 "이어서 할 게 없어" (`system.nothing_to_resume`)
- **의존**: RESUME_TASK_MARKERS, CompanionTaskQueue

### [x] 015. 루프 중 위험 감지 → 자동 중단 + 회피 (적대몹)
- **전체 체인**: CompanionActionLoop.tick() → ScanPhase → 적대몹 감지 → DecidePhase → 위험 우선순위 > 현재 태스크 → 현재 태스크 일시정지 → 회피/전투 전환
- **행동 루프**: scan(적대몹) → decide(위험 우선) → act(회피 또는 전투) → scan(안전 확인) → 이전 태스크 재개
- **실패 시**: 없음
- **의존**: DangerAnalyzer, CombatController

### [x] 016. 루프 중 위험 감지 → 자동 중단 + 회피 (용암)
- **전체 체인**: ScanPhase → 용암 인접 감지 → DecidePhase → 용암 방향 반대로 이동 → ResponseTemplateLoader.load("hazard.lava") → speak
- **행동 루프**: scan(용암) → decide(반대 방향) → move(안전 위치) → respond("용암이야!")
- **실패 시**: 없음
- **의존**: DangerAnalyzer

### [x] 017. 루프 중 위험 감지 → 자동 중단 + 회피 (낙하)
- **전체 체인**: ScanPhase → 이동 경로에 절벽 감지 → DecidePhase → 경로 재계산 (절벽 회피) → respond("앞이 절벽이야!")
- **행동 루프**: scan(절벽) → decide(우회) → move(안전 경로)
- **실패 시**: 없음
- **의존**: DangerAnalyzer

### [x] 018. 루프 실행 중 틱 예산 관리 (과부하 방지)
- **전체 체인**: CompanionActionLoop.tick() → System.nanoTime() 시작 → 각 페이즈 후 시간 체크 → 5ms 초과 시 나머지 페이즈 다음 틱으로 연기
- **행동 루프**: 매 틱 시간 예산 5ms → 초과 시 현재 상태 저장 후 다음 틱 계속
- **실패 시**: 없음 (성능 보호)
- **의존**: CompanionActionLoop

### [x] 019. 루프 stuck 감지 — 같은 위치 60틱 이상
- **전체 체인**: CompanionActionLoop → 매 틱 위치 기록 → 60틱(3초) 동안 2블록 이내 → stuck 판정 → 경로 재계산 또는 점프 시도 → 3회 실패 시 태스크 포기
- **행동 루프**: scan(위치 변화 없음) → decide(stuck) → act(점프/재경로) → scan(이동 확인)
- **실패 시**: "못 가겠어" (`movement.stuck`)
- **의존**: CompanionActionLoop

### [x] 020. 루프 상태 디버그 로깅
- **전체 체인**: CompanionActionLoop.tick() → 매 100틱마다 현재 상태 로깅 (현재 페이즈, 타겟, 진행률) → LOGGER.debug()
- **행동 루프**: 없음 (디버그용)
- **실패 시**: 없음
- **의존**: Logger

---

## B. 플레이어 명령 최우선 (021-035)

### [x] 021. 모든 작업 중 채팅 명령 → 즉시 중단
- **전체 체인**: 채팅 수신 → AsyncDialogueOrchestrator → KoreanIntentHeuristics → intent 판정 → CompanionBrain.setPendingPlayerCommand(intent) → 현재 Controller.interruptForPlayerCommand() → 즉시 중단
- **행동 루프**: 매 틱 pendingPlayerCommand 체크 → true면 현재 행동 즉시 중단
- **실패 시**: 없음
- **의존**: CompanionBrain, AsyncDialogueOrchestrator

### [x] 022. 중단 후 "알겠어" 응답
- **전체 체인**: interruptForPlayerCommand() → ResponseTemplateLoader.load("system.acknowledge") → speak("알겠어")
- **행동 루프**: interrupt → respond
- **실패 시**: 없음
- **의존**: ResponseTemplateLoader

### [x] 023. 새 명령 즉시 실행
- **전체 체인**: pendingPlayerCommand 처리 → ActionRegistry.compilePlan(newIntent) → Controller 시작 → 즉시 scan→decide→move→act 루프 진입
- **행동 루프**: 새 명령의 scan → decide → move → act
- **실패 시**: 명령 실패 시 에러 메시지
- **의존**: ActionRegistry

### [x] 024. 이전 작업 기억 (재개 가능)
- **전체 체인**: interruptForPlayerCommand() → CompanionTaskQueue.saveCurrent() → 태스크 상태(directive, progress, pos) 저장 → 큐에 보관 (최대 3개)
- **행동 루프**: 없음 (저장만)
- **실패 시**: 큐 가득 차면 가장 오래된 것 폐기
- **의존**: CompanionTaskQueue

### [x] 025. CombatController.interruptForPlayerCommand() 동작 확인
- **전체 체인**: 전투 중 플레이어 명령 → CombatController.interrupt() → setTarget(null) → disengage() → swingHand 중단 → 새 명령 대기
- **행동 루프**: act(전투 즉시 중단) → idle → 새 명령
- **실패 시**: 없음
- **의존**: CombatController

### [x] 026. DigController.interruptForPlayerCommand() 동작 확인
- **전체 체인**: 채굴 중 플레이어 명령 → DigController.interrupt() → setBlockBreakingInfo(-1) 초기화 → breakBlock 중단 → 새 명령 대기
- **행동 루프**: act(채굴 즉시 중단) → idle → 새 명령
- **실패 시**: 없음
- **의존**: DigController

### [x] 027. BuildController.interruptForPlayerCommand() 동작 확인
- **전체 체인**: 건축 중 플레이어 명령 → BuildController.interrupt() → 현재 블록 설치 완료 후 중단 (반만 설치 방지) → 진행 상태 저장 → 새 명령 대기
- **행동 루프**: act(현재 블록 완료) → save(진행률) → idle → 새 명령
- **실패 시**: 없음
- **의존**: BuildController

### [x] 028. GatherController.interruptForPlayerCommand() 동작 확인
- **전체 체인**: 수집 중 플레이어 명령 → GatherController.interrupt() → 현재 수집 중단 → 새 명령 대기
- **행동 루프**: act(수집 즉시 중단) → idle → 새 명령
- **실패 시**: 없음
- **의존**: GatherController

### [x] 029. 농업 Controller.interruptForPlayerCommand() 동작 확인
- **전체 체인**: 농사 중 플레이어 명령 → 농업 Controller.interrupt() → 현재 행동 중단 → 새 명령 대기
- **행동 루프**: act(농사 즉시 중단) → idle → 새 명령
- **실패 시**: 없음
- **의존**: 농업 컨트롤러

### [x] 030. 동물 Controller.interruptForPlayerCommand() 동작 확인
- **전체 체인**: 동물 관리 중 플레이어 명령 → 즉시 중단 → 새 명령 대기
- **행동 루프**: act(즉시 중단) → idle → 새 명령
- **실패 시**: 없음
- **의존**: 동물 관련 컨트롤러

### [x] 031. 명령 변경 테스트: "나무 캐" → "그만하고 따라와"
- **전체 체인**: "나무 캐" → GatherController(chop_tree) → 나무 캐는 중 → "그만하고 따라와" → interrupt → GatherController.stop() → FOLLOW_PLAYER → 즉시 따라가기
- **행동 루프**: [나무 캐기 루프] → interrupt → [따라가기 루프]
- **실패 시**: 없음
- **의존**: 021-028 전체

### [x] 032. 명령 변경 테스트: "따라와" → "저기 좀비 공격해"
- **전체 체인**: FOLLOW → 따라가는 중 → "저기 좀비 공격해" → interrupt → FOLLOW 중단 → COMBAT_SUPPORT → 좀비 공격
- **행동 루프**: [따라가기] → interrupt → [전투 루프]
- **실패 시**: 없음
- **의존**: 021-028 전체

### [x] 033. 명령 변경 테스트: "집 지어" → "잠깐 멈춰"
- **전체 체인**: BUILD → 건축 중 → "잠깐 멈춰" → PAUSE_TASK_MARKERS 감지 → BuildController.pause() → 진행 상태 저장 → idle
- **행동 루프**: [건축 루프] → pause → idle
- **실패 시**: 없음
- **의존**: PAUSE_TASK_MARKERS, CompanionTaskQueue

### [x] 034. "잠깐 멈춰" → "이어서 해" 재개 테스트
- **전체 체인**: pause 상태 → "이어서 해" → RESUME_TASK_MARKERS → CompanionTaskQueue.resume() → 저장된 BuildController 상태 복원 → 이전 진행 위치부터 건축 재개
- **행동 루프**: idle → resume → [건축 루프 이전 위치부터]
- **실패 시**: 저장 태스크 없으면 "이어서 할 게 없어"
- **의존**: RESUME_TASK_MARKERS, CompanionTaskQueue

### [x] 035. 연속 명령 3개 빠르게 → 마지막 명령만 실행
- **전체 체인**: "나무 캐" → 0.5초 → "돌 캐" → 0.5초 → "따라와" → 각각 interrupt → 최종적으로 FOLLOW_PLAYER만 실행 (이전 2개는 큐에 저장만)
- **행동 루프**: 마지막 명령인 "따라와"의 루프만 실행
- **실패 시**: 없음
- **의존**: PLAYER_COMMAND_HOLD_TICKS(240L)

---

## C. 관찰 실제 동작 (036-050)

### [x] 036. 주변 위험 감지 → 플레이어에게 경고 ("앞에 크리퍼 있어!")
- **전체 체인**: ObservationReportHandler.tick() → PerceptionSystem → 크리퍼 감지(16블록 내) → ResponseTemplateLoader.load("observation.creeper_alert", entity="크리퍼") → companion.speak(message) → 플레이어에게 경고
- **행동 루프**: scan(적대몹 감지) → respond(경고 메시지)
- **실패 시**: 없음
- **의존**: ObservationReportHandler, ResponseTemplateLoader, responses.json `observation.creeper_alert`

### [x] 037. 밤이 되면 → "밤이야, 조심해"
- **전체 체인**: ObservationReportHandler.tick() → world.getTimeOfDay() → 13000(밤 시작) → ResponseTemplateLoader.load("observation.night_start") → speak
- **행동 루프**: scan(시간 체크, 1회만) → respond("밤이야, 조심해")
- **실패 시**: 없음 (쿨다운으로 반복 방지)
- **의존**: ObservationReportHandler, ResponseTemplateLoader

### [x] 038. 주변 광물 발견 → "저기 철 있어!"
- **전체 체인**: ObservationReportHandler.tick() → ScanPhase → 희귀/유용 광물 감지 (iron_ore, diamond_ore, gold_ore) → ResponseTemplateLoader.load("observation.ore_found", ore=RegistryLexicon 한국어명) → speak
- **행동 루프**: scan(광물 블록) → respond("저기 철 있어!")
- **실패 시**: 없음
- **의존**: ObservationReportHandler, RegistryLexicon BLOCK map

### [x] 039. 체력 낮을 때 → "체력이 낮아..."
- **전체 체인**: ObservationReportHandler.tick() → companion.getHealth()/getMaxHealth() < 0.3 → ResponseTemplateLoader.load("observation.low_health") → speak → EmotionController.trigger(AFRAID)
- **행동 루프**: scan(체력 체크) → respond("체력이 낮아...")
- **실패 시**: 없음
- **의존**: ObservationReportHandler, EmotionController

### [x] 040. 배고플 때 → "배고파..."
- **전체 체인**: ObservationReportHandler.tick() → companion.getHungerManager().getFoodLevel() < 6 → ResponseTemplateLoader.load("observation.hungry") → speak
- **행동 루프**: scan(배고픔 수치) → respond("배고파...")
- **실패 시**: 없음
- **의존**: ObservationReportHandler, ResponseTemplateLoader

### [x] 041. 관찰: 주변에 주민 발견 → "주민이 있어"
- **전체 체인**: ObservationReportHandler.tick() → VillagerEntity 감지 → ResponseTemplateLoader.load("observation.villager_found") → speak
- **행동 루프**: scan(주민 엔티티) → respond("주민이 있어")
- **실패 시**: 없음
- **의존**: ObservationReportHandler

### [x] 042. 관찰: 아침이 되면 → "아침이야!"
- **전체 체인**: ObservationReportHandler.tick() → world.getTimeOfDay() → 0~1000(아침) → ResponseTemplateLoader.load("observation.morning") → speak
- **행동 루프**: scan(시간 체크, 1회만) → respond("아침이야!")
- **실패 시**: 없음
- **의존**: ObservationReportHandler

### [x] 043. 관찰: 비 시작 → "비 온다"
- **전체 체인**: ObservationReportHandler.tick() → world.isRaining() 상태 변화 감지 → ResponseTemplateLoader.load("observation.rain_start") → speak
- **행동 루프**: scan(날씨 변화) → respond("비 온다")
- **실패 시**: 없음
- **의존**: ObservationReportHandler

### [x] 044. 관찰: 플레이어 체력 낮음 → "체력 조심해!"
- **전체 체인**: ObservationReportHandler.tick() → owner.getHealth()/owner.getMaxHealth() < 0.3 → ResponseTemplateLoader.load("observation.owner_low_health") → speak
- **행동 루프**: scan(owner 체력) → respond("체력 조심해!")
- **실패 시**: owner null이면 무시
- **의존**: ObservationReportHandler

### [x] 045. 관찰: 드롭 아이템 발견 → "아이템 떨어져 있어"
- **전체 체인**: ObservationReportHandler.tick() → 주변 ItemEntity 감지(8블록) → ResponseTemplateLoader.load("observation.drops_found") → speak
- **행동 루프**: scan(ItemEntity) → respond("아이템 떨어져 있어")
- **실패 시**: 없음
- **의존**: ObservationReportHandler

### [x] 046. 관찰 쿨다운 — 같은 보고 60초 반복 방지
- **전체 체인**: ObservationReportHandler → reportCooldownMap(reportKey → lastReportTick) → 같은 key가 1200틱(60초) 이내면 무시
- **행동 루프**: scan → decide(쿨다운 체크) → 쿨다운 내면 skip
- **실패 시**: 없음
- **의존**: ObservationReportHandler

### [x] 047. 관찰 쿨다운 — 위험 보고는 20초로 단축
- **전체 체인**: 위험 관련 보고(creeper, lava, hostile) → 쿨다운 400틱(20초)으로 더 자주 경고
- **행동 루프**: scan → decide(위험=짧은 쿨다운) → respond
- **실패 시**: 없음
- **의존**: ObservationReportHandler

### [x] 048. 관찰: 새 바이옴 진입 → "여기 눈이 오네" 등
- **전체 체인**: ObservationReportHandler.tick() → world.getBiome(companion.getBlockPos()) 변화 감지 → ResponseTemplateLoader.load("observation.biome_change", biome=biomeName) → speak
- **행동 루프**: scan(바이옴 변화) → respond
- **실패 시**: 없음
- **의존**: ObservationReportHandler

### [x] 049. 관찰: 구조물 발견 → "마을이 보여!"
- **전체 체인**: ObservationReportHandler.tick() → 주변에 다수 VillagerEntity + 건물 블록 패턴 → ResponseTemplateLoader.load("observation.village_found") → speak
- **행동 루프**: scan(주민 3+ 감지) → respond("마을이 보여!")
- **실패 시**: 없음
- **의존**: ObservationReportHandler

### [x] 050. 관찰: 포탈 발견 → "포탈이 있어!"
- **전체 체인**: ObservationReportHandler.tick() → nether_portal/end_portal 블록 감지 → ResponseTemplateLoader.load("observation.portal_found") → speak
- **행동 루프**: scan(포탈 블록) → respond("포탈이 있어!")
- **실패 시**: 없음
- **의존**: ObservationReportHandler, RegistryLexicon BLOCK
